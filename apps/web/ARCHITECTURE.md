# NOX Web architecture

This assessment is based on the repository at the Android checkpoint `9fce76148`.

## Feasibility

NOX already has an encrypted linked-device design. The mobile application is the remote host. The desktop application is the remote controller. The host keeps the messaging database, cryptographic credentials, and the connection to the messaging network. The controller sends chat commands and receives chat events.

Relevant implementation:

- `src/Simplex/Chat/Remote.hs` starts a remote host, accepts a controller invitation, and switches command handling to the linked session.
- `src/Simplex/Chat/Remote/Protocol.hs` carries `RCSend`, `RCRecv`, and encrypted file transfer.
- `src/Simplex/Chat/Store/Remote.hs` stores host and controller pairings.
- `apps/multiplatform/common/src/commonMain/kotlin/chat/simplex/common/views/remote/ConnectDesktopView.kt` is the current mobile desktop-linking UI.
- `SimpleXAPI.kt` exposes `startRemoteHost`, `connectRemoteCtrl`, `confirmRemoteCtrl`, `verifyRemoteCtrlSession`, `listRemoteCtrls`, and `stopRemoteCtrl`.

The existing session uses an out-of-band signed invitation, a TLS connection, remote-control session keys, and a session code that the user verifies. While a desktop is connected, the mobile UI stops receiving ordinary core events.

That design is the correct starting point for NOX Web. A browser cannot join it directly.

The remote transport is a native TLS and HTTP/2 protocol implemented in Haskell (`Simplex.RemoteControl` in simplexmq). Browsers cannot open that socket, present the controller identity key, or speak the existing invitation handshake. The CLI WebSocket is a local chat-command endpoint. The remote-profile design notes that this WebSocket is not usable for remote UI, and it must not be exposed publicly. Using it as the browser transport would also create a separate local messaging client rather than a controller for the phone.

WebRTC data channels can carry the existing remote command and event payloads after a separate handshake. They do not replace the messaging protocol or the end-to-end encryption used with contacts. A signalling service would only exchange connection metadata. It must not receive message plaintext, contact lists, profiles, or private keys.

Internet-wide access is not part of this phase. A local-network proof of concept comes first.

## Proposed architecture

```mermaid
flowchart LR
  contacts[Contacts and groups]
  phone[NOX mobile host]
  core[Existing messaging core and database]
  channel[Encrypted linked-device channel]
  browser[NOX Web controller]
  signal[Optional local signalling or relay]

  contacts <-->|existing end-to-end encryption| phone
  phone --- core
  phone <--> channel
  channel <--> browser
  phone <-.->|connection metadata only| signal
  browser <-.->|connection metadata only| signal
```

Roles:

1. The phone remains the only holder of the message database, identity keys, and ratchet state.
2. The browser is a remote controller. It renders state supplied by the phone and sends user actions back to the phone.
3. The phone performs all contact encryption and network delivery.
4. A local pairing service may introduce the browser and phone. It stores pairing state in memory and never stores conversations.

Target transport:

1. The browser creates a time-limited pairing request and shows a QR code.
2. The phone scans the code and asks the user to approve or reject it.
3. After approval, the phone and browser establish an encrypted channel. On the local network this can begin as a direct connection. WebRTC is the candidate for a later browser-compatible channel because the existing native transport is unavailable to the browser.
4. Application payloads use the existing remote command and event protocol, additionally protected by the linked-device session keys.
5. Either side can disconnect. The phone can revoke the browser session.

The current development server implements only the pairing ceremony and the browser interface. It does not yet implement the encrypted host channel, so it cannot retrieve contacts, history, or messages.

## Pairing properties in this proof of concept

- The pairing secret is generated on the local server and placed only in the QR payload.
- The browser receives a QR image, a session id, and a browser nonce. It does not receive the approval secret in the JSON response.
- The code expires after two minutes.
- Approval consumes the secret. A second approval is rejected.
- A request whose `Origin` is the NOX Web page cannot approve a pairing. Approval is intended to come from the mobile application.
- After approval, the browser claims the session with the browser nonce. The claim is single-use.
- The browser session token is stored in an `HttpOnly`, `SameSite=Strict` cookie. It is not written to `localStorage`.
- Host APIs reject unauthenticated requests. An authorised browser still receives `host_not_connected` until the mobile host channel exists.
- The server binds to `127.0.0.1` by default. It logs only the listen address.

## Security implications

Preserved:

- Contact message encryption remains inside the existing mobile core.
- The pairing service has no message database and no private messaging keys.
- Desktop linking is unchanged.

Not yet satisfied for a real messaging session:

- The mobile-to-browser channel is not implemented, so there is not yet an encrypted path for commands or events.
- The current local pairing service uses HTTP. A LAN proof of concept that carries approvals off the device needs TLS or an equivalent authenticated channel before it is used beyond development.
- The installed Android application cannot yet scan the `noxweb://` pairing code. The feature branch adds that flow, but no Android package was built from it.
- Persistent browser sessions and internet signalling must not be enabled until the phone and browser authenticate each other with the existing linked-device identity model, session expiry, and revocation.
- XSS remains a browser risk. The development server sets a content security policy, sends no third-party scripts, and keeps the session cookie inaccessible to page scripts.
- Dependency risk is limited by keeping the web application small. Pairing tests cover expiry, replay, browser self-approval, nonce claim, and revocation.

## Out of scope for this checkpoint

- Replacing the Haskell remote-control protocol.
- Running a second messaging core inside the browser.
- Central storage of messages, contacts, profiles, or keys.
- Publishing the web application.
- Changing the stable Android branch, package id, signing, or release workflow.
