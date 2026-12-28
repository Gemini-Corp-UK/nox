import assert from "node:assert/strict"
import test from "node:test"
import {
  PAIRING_TTL_MS,
  approvePairing,
  claimSession,
  createPairing,
  pairingStatus,
  readBrowserSession,
  resetPairingsForTests,
  revokeBrowserSession,
} from "./pairing.mjs"

test.beforeEach(() => resetPairingsForTests())

test("pairing credentials are single-use and expire", () => {
  const created = createPairing({ origin: "http://127.0.0.1:4173", now: 1_000 })
  assert.equal(created.qrPayload.includes(created.sessionId), true)
  const secret = created.qrPayload.split("/")[5].split("?")[0]
  const approved = approvePairing({ sessionId: created.sessionId, secret, now: 1_100 })
  assert.equal(approved.ok, true)
  const replay = approvePairing({ sessionId: created.sessionId, secret, now: 1_200 })
  assert.equal(replay.ok, false)

  const expired = createPairing({ origin: "http://127.0.0.1:4173", now: 5_000 })
  const expiredSecret = expired.qrPayload.split("/")[5].split("?")[0]
  const late = approvePairing({
    sessionId: expired.sessionId,
    secret: expiredSecret,
    now: 5_000 + PAIRING_TTL_MS,
  })
  assert.equal(late.error, "expired")
})

test("the browser origin cannot approve its own pairing", () => {
  const created = createPairing({ origin: "http://127.0.0.1:4173" })
  const secret = created.qrPayload.split("/")[5].split("?")[0]
  const denied = approvePairing({
    sessionId: created.sessionId,
    secret,
    originHeader: "http://127.0.0.1:4173",
  })
  assert.equal(denied.error, "browser_approval_rejected")
  const status = pairingStatus({ sessionId: created.sessionId, browserNonce: created.browserNonce })
  assert.equal(status.status, "pending")
})

test("session claim requires the browser nonce and can be revoked", () => {
  const created = createPairing({ origin: "http://192.168.1.20:4173" })
  const secret = created.qrPayload.split("/")[5].split("?")[0]
  approvePairing({ sessionId: created.sessionId, secret })
  const stolen = claimSession({ sessionId: created.sessionId, browserNonce: "wrong" })
  assert.equal(stolen.ok, false)
  const claimed = claimSession({ sessionId: created.sessionId, browserNonce: created.browserNonce })
  assert.equal(claimed.ok, true)
  const replayClaim = claimSession({ sessionId: created.sessionId, browserNonce: created.browserNonce })
  assert.equal(replayClaim.ok, false)
  const session = readBrowserSession(claimed.cookie)
  assert.equal(session.status, "authorised")
  assert.equal(session.hostConnected, false)
  assert.equal(revokeBrowserSession(claimed.cookie).ok, true)
  assert.equal(readBrowserSession(claimed.cookie), null)
})
