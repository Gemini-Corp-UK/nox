# NOX Web

Local development client for linking a browser to the NOX mobile application.

The current build provides the pairing screen, the messaging layout, and a local pairing service. It does not simulate contacts or messages. A browser session cannot send or receive messages until the mobile host transport is connected.

## Requirements

- Node.js 22 or later
- The repository branch `feature/nox-web`

## Launch

From `apps/web`:

```powershell
npm install
npm test
npm run dev
```

Open `http://127.0.0.1:4173`.

The server listens on `127.0.0.1` by default. To allow a phone on the same local network to reach the pairing service during development:

```powershell
$env:NOX_WEB_HOST = "0.0.0.0"
$env:NOX_WEB_ORIGIN = "http://<computer-lan-address>:4173"
npm run dev
```

Do not publish this server or forward its port to the internet.

## What works now

- A time-limited pairing QR code
- Refresh after expiry
- Single-use approval credentials
- Rejection of approval from the browser origin
- Browser session cookie after a successful mobile approval
- Disconnect and revocation
- Messaging layout with send disabled until a mobile host is connected

## What does not work yet

The installed Android application still links desktops through the existing native remote-control protocol. The browser cannot speak that protocol. Contact lists, conversation history, sending, and receiving remain unavailable until the phone provides an encrypted browser-compatible host channel.

See `ARCHITECTURE.md`.
