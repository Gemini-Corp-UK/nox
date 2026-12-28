export type Pairing = {
  sessionId: string
  browserNonce: string
  expiresAt: number
  qrSvg: string
}

export type PairingStatus = {
  ok: boolean
  sessionId: string
  status: "pending" | "expired" | "authorised" | "revoked"
  expiresAt: number
  authorisedAt: number | null
  hostConnected: boolean
  claimed?: boolean
}

export type BrowserSession = {
  sessionId: string
  status: string
  expiresAt: number
  authorisedAt: number | null
  hostConnected: boolean
}

async function post<T>(path: string, body: unknown): Promise<T> {
  const response = await fetch(path, {
    method: "POST",
    credentials: "same-origin",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(body),
  })
  const data = (await response.json()) as T & { error?: string }
  if (!response.ok) throw new Error(data.error || "request_failed")
  return data
}

export function createPairing() {
  return post<Pairing>("/api/pair/create", {})
}

export function pairingStatus(sessionId: string, browserNonce: string) {
  return post<PairingStatus>("/api/pair/status", { sessionId, browserNonce })
}

export function refreshPairing(sessionId: string) {
  return post<{ ok: boolean }>("/api/pair/refresh", { sessionId })
}

export async function currentSession(): Promise<BrowserSession | null> {
  const response = await fetch("/api/session", { credentials: "same-origin" })
  if (response.status === 401) return null
  if (!response.ok) throw new Error("session_failed")
  return (await response.json()) as BrowserSession
}

export function revokeSession() {
  return post<{ ok: boolean }>("/api/session/revoke", {})
}
