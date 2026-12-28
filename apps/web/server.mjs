import { createServer } from "node:http"
import { readFile } from "node:fs/promises"
import { extname, join, normalize } from "node:path"
import { fileURLToPath } from "node:url"
import QRCode from "qrcode"
import { createServer as createViteServer } from "vite"
import {
  approvePairing,
  claimSession,
  createPairing,
  pairingStatus,
  readBrowserSession,
  refreshPairing,
  revokeBrowserSession,
  revokeFromMobile,
} from "./pairing.mjs"

const root = fileURLToPath(new URL(".", import.meta.url))
const production = process.argv.includes("--production")
const port = Number(process.env.NOX_WEB_PORT || 4173)
const host = process.env.NOX_WEB_HOST || "127.0.0.1"

const csp = production
  ? "default-src 'self'; script-src 'self'; style-src 'self'; img-src 'self' data:; connect-src 'self'; object-src 'none'; base-uri 'self'; frame-ancestors 'none'; form-action 'self'"
  : "default-src 'self'; script-src 'self' 'unsafe-inline' 'unsafe-eval'; style-src 'self' 'unsafe-inline'; img-src 'self' data:; connect-src 'self' ws:; object-src 'none'; base-uri 'self'; frame-ancestors 'none'"

function send(res, status, body, headers = {}) {
  const payload = typeof body === "string" ? body : JSON.stringify(body)
  res.writeHead(status, {
    "Content-Type": typeof body === "string" ? "text/plain; charset=utf-8" : "application/json; charset=utf-8",
    "Cache-Control": "no-store",
    "X-Content-Type-Options": "nosniff",
    "Referrer-Policy": "no-referrer",
    "Content-Security-Policy": csp,
    ...headers,
  })
  res.end(payload)
}

function readCookie(req) {
  const header = req.headers.cookie || ""
  const match = header.split(";").map((part) => part.trim()).find((part) => part.startsWith("nox_web_session="))
  return match ? decodeURIComponent(match.slice("nox_web_session=".length)) : ""
}

function cookieHeader(value, maxAge) {
  return `nox_web_session=${encodeURIComponent(value)}; HttpOnly; SameSite=Strict; Path=/; Max-Age=${maxAge}`
}

async function readJson(req) {
  const chunks = []
  let size = 0
  for await (const chunk of req) {
    size += chunk.length
    if (size > 4096) throw new Error("too_large")
    chunks.push(chunk)
  }
  if (chunks.length === 0) return {}
  return JSON.parse(Buffer.concat(chunks).toString("utf8"))
}

function requestOrigin(req) {
  const configured = process.env.NOX_WEB_ORIGIN
  if (configured) return configured.replace(/\/$/, "")
  const hostHeader = req.headers.host || `${host}:${port}`
  if (!/^(localhost|127\.0\.0\.1|\[::1\]|10\.\d+\.\d+\.\d+|192\.168\.\d+\.\d+|172\.(1[6-9]|2\d|3[0-1])\.\d+\.\d+)(:\d+)?$/.test(hostHeader)) {
    return null
  }
  return `http://${hostHeader}`
}

function requireSession(req, res) {
  const session = readBrowserSession(readCookie(req))
  if (!session) {
    send(res, 401, { error: "unauthenticated" })
    return null
  }
  return session
}

async function handleApi(req, res) {
  const url = new URL(req.url || "/", "http://nox.local")
  try {
    if (req.method === "POST" && url.pathname === "/api/pair/create") {
      const origin = requestOrigin(req)
      if (!origin) return send(res, 400, { error: "invalid_host" })
      const pairing = createPairing({ origin })
      const qrSvg = await QRCode.toString(pairing.qrPayload, {
        type: "svg",
        margin: 1,
        color: { dark: "#000000", light: "#ffffff" },
      })
      return send(res, 200, {
        sessionId: pairing.sessionId,
        browserNonce: pairing.browserNonce,
        expiresAt: pairing.expiresAt,
        qrSvg,
      })
    }

    if (req.method === "POST" && url.pathname === "/api/pair/status") {
      const body = await readJson(req)
      const status = pairingStatus(body)
      if (!status.ok) return send(res, 404, status)
      if (status.status === "authorised") {
        const claimed = claimSession(body)
        if (claimed.ok) {
          const maxAge = Math.max(1, Math.floor((claimed.sessionExpiresAt - Date.now()) / 1000))
          return send(res, 200, { ...status, claimed: true }, { "Set-Cookie": cookieHeader(claimed.cookie, maxAge) })
        }
      }
      return send(res, 200, status)
    }

    if (req.method === "POST" && url.pathname === "/api/pair/refresh") {
      const body = await readJson(req)
      refreshPairing(body.sessionId)
      return send(res, 200, { ok: true })
    }

    if (req.method === "POST" && url.pathname === "/api/pair/approve") {
      const body = await readJson(req)
      const result = approvePairing({
        sessionId: body.sessionId,
        secret: body.secret,
        originHeader: req.headers.origin,
      })
      if (!result.ok) return send(res, 403, result)
      return send(res, 200, { ok: true, sessionExpiresAt: result.sessionExpiresAt, revokeToken: result.revokeToken })
    }

    if (req.method === "POST" && url.pathname === "/api/pair/revoke-mobile") {
      const body = await readJson(req)
      const result = revokeFromMobile(body)
      return send(res, result.ok ? 200 : 403, result)
    }

    if (req.method === "GET" && url.pathname === "/api/session") {
      const session = requireSession(req, res)
      if (!session) return
      return send(res, 200, session)
    }

    if (req.method === "POST" && url.pathname === "/api/session/revoke") {
      const result = revokeBrowserSession(readCookie(req))
      return send(res, result.ok ? 200 : 401, result, {
        "Set-Cookie": "nox_web_session=; HttpOnly; SameSite=Strict; Path=/; Max-Age=0",
      })
    }

    if (url.pathname.startsWith("/api/host/")) {
      const session = requireSession(req, res)
      if (!session) return
      return send(res, 409, {
        error: "host_not_connected",
        detail: "The browser session is authorised, but the mobile messaging host is not connected.",
      })
    }

    return send(res, 404, { error: "not_found" })
  } catch {
    return send(res, 400, { error: "bad_request" })
  }
}

const mime = {
  ".html": "text/html; charset=utf-8",
  ".js": "text/javascript; charset=utf-8",
  ".css": "text/css; charset=utf-8",
  ".svg": "image/svg+xml",
  ".png": "image/png",
  ".ico": "image/x-icon",
}

async function serveDist(req, res) {
  const url = new URL(req.url || "/", "http://nox.local")
  const relative = url.pathname === "/" ? "/index.html" : url.pathname
  const file = normalize(join(root, "dist", relative))
  if (!file.startsWith(join(root, "dist"))) return send(res, 403, "forbidden")
  try {
    const data = await readFile(file)
    res.writeHead(200, {
      "Content-Type": mime[extname(file)] || "application/octet-stream",
      "Content-Security-Policy": csp,
      "X-Content-Type-Options": "nosniff",
      "Referrer-Policy": "no-referrer",
    })
    res.end(data)
  } catch {
    const data = await readFile(join(root, "dist", "index.html"))
    res.writeHead(200, { "Content-Type": "text/html; charset=utf-8", "Content-Security-Policy": csp })
    res.end(data)
  }
}

const vite = production ? null : await createViteServer({ server: { middlewareMode: true }, appType: "spa" })

const server = createServer(async (req, res) => {
  if ((req.url || "").startsWith("/api/")) return handleApi(req, res)
  if (production) return serveDist(req, res)
  vite.middlewares(req, res, () => send(res, 404, "not found"))
})

server.listen(port, host, () => {
  console.log(`NOX Web development server listening on http://${host}:${port}`)
})
