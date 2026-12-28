import { createHash, randomBytes, timingSafeEqual } from "node:crypto"

export const PAIRING_TTL_MS = 120_000
export const SESSION_TTL_MS = 8 * 60 * 60 * 1000

const sessions = new Map()

function id(bytes = 16) {
  return randomBytes(bytes).toString("base64url")
}

function hash(value) {
  return createHash("sha256").update(value).digest()
}

function sameHash(value, expected) {
  const actual = hash(value)
  return actual.length === expected.length && timingSafeEqual(actual, expected)
}

function publicSession(session) {
  return {
    sessionId: session.sessionId,
    status: session.status,
    expiresAt: session.expiresAt,
    authorisedAt: session.authorisedAt ?? null,
    hostConnected: false,
  }
}

function expireIfNeeded(session, now) {
  if (session.status === "pending" && now >= session.expiresAt) {
    session.status = "expired"
    session.secretHash = null
  }
  if (session.status === "authorised" && session.sessionExpiresAt && now >= session.sessionExpiresAt) {
    session.status = "expired"
    session.sessionTokenHash = null
    session.revokeHash = null
  }
  return session
}

export function createPairing({ origin, now = Date.now() }) {
  const sessionId = id()
  const secret = id(32)
  const browserNonce = id(24)
  const session = {
    sessionId,
    secretHash: hash(secret),
    browserNonceHash: hash(browserNonce),
    status: "pending",
    createdAt: now,
    expiresAt: now + PAIRING_TTL_MS,
    origin,
    claimed: false,
    authorisedAt: null,
    sessionTokenHash: null,
    sessionExpiresAt: null,
    revokeHash: null,
  }
  sessions.set(sessionId, session)
  const qrPayload = `noxweb://pair/v1/${sessionId}/${secret}?exp=${session.expiresAt}&origin=${encodeURIComponent(origin)}`
  return { sessionId, browserNonce, expiresAt: session.expiresAt, qrPayload }
}

export function pairingStatus({ sessionId, browserNonce, now = Date.now() }) {
  const session = sessions.get(sessionId)
  if (!session || !sameHash(browserNonce, session.browserNonceHash)) {
    return { ok: false, error: "unknown_pairing" }
  }
  expireIfNeeded(session, now)
  return { ok: true, ...publicSession(session) }
}

export function approvePairing({ sessionId, secret, originHeader, now = Date.now() }) {
  const session = sessions.get(sessionId)
  if (!session) return { ok: false, error: "unknown_pairing" }
  expireIfNeeded(session, now)
  if (originHeader && originHeader === session.origin) {
    return { ok: false, error: "browser_approval_rejected" }
  }
  if (session.status !== "pending" || !session.secretHash) {
    return { ok: false, error: session.status === "expired" ? "expired" : "pairing_not_pending" }
  }
  if (!sameHash(secret, session.secretHash)) {
    return { ok: false, error: "invalid_pairing" }
  }
  const revokeToken = id(32)
  session.secretHash = null
  session.status = "authorised"
  session.authorisedAt = now
  session.sessionExpiresAt = now + SESSION_TTL_MS
  session.revokeHash = hash(revokeToken)
  session.sessionToken = id(32)
  session.sessionTokenHash = hash(session.sessionToken)
  return { ok: true, revokeToken, sessionExpiresAt: session.sessionExpiresAt }
}

export function claimSession({ sessionId, browserNonce, now = Date.now() }) {
  const session = sessions.get(sessionId)
  if (!session || !sameHash(browserNonce, session.browserNonceHash)) {
    return { ok: false, error: "unknown_pairing" }
  }
  expireIfNeeded(session, now)
  if (session.status !== "authorised" || session.claimed || !session.sessionToken) {
    return { ok: false, error: "not_claimable" }
  }
  session.claimed = true
  const token = session.sessionToken
  session.sessionToken = null
  return { ok: true, cookie: `${sessionId}.${token}`, sessionExpiresAt: session.sessionExpiresAt }
}

export function readBrowserSession(cookie, now = Date.now()) {
  if (!cookie || !cookie.includes(".")) return null
  const split = cookie.indexOf(".")
  const sessionId = cookie.slice(0, split)
  const token = cookie.slice(split + 1)
  const session = sessions.get(sessionId)
  if (!session?.sessionTokenHash) return null
  expireIfNeeded(session, now)
  if (session.status !== "authorised" || !session.claimed || !sameHash(token, session.sessionTokenHash)) {
    return null
  }
  return publicSession(session)
}

export function revokeBrowserSession(cookie, now = Date.now()) {
  const current = readBrowserSession(cookie, now)
  if (!current) return { ok: false, error: "unauthenticated" }
  const session = sessions.get(current.sessionId)
  session.status = "revoked"
  session.sessionTokenHash = null
  session.revokeHash = null
  return { ok: true }
}

export function revokeFromMobile({ sessionId, revokeToken, now = Date.now() }) {
  const session = sessions.get(sessionId)
  if (!session?.revokeHash || !sameHash(revokeToken, session.revokeHash)) {
    return { ok: false, error: "unauthenticated" }
  }
  expireIfNeeded(session, now)
  session.status = "revoked"
  session.sessionTokenHash = null
  session.revokeHash = null
  return { ok: true }
}

export function refreshPairing(sessionId) {
  const session = sessions.get(sessionId)
  if (!session || session.status !== "pending") return
  session.status = "expired"
  session.secretHash = null
}

export function resetPairingsForTests() {
  sessions.clear()
}
