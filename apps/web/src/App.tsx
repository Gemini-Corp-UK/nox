import { useEffect, useMemo, useState, type ReactNode } from "react"
import {
  createPairing,
  currentSession,
  pairingStatus,
  refreshPairing,
  revokeSession,
  type BrowserSession,
  type Pairing,
} from "./api"
import {
  AttachIcon,
  ChatIcon,
  ContactsIcon,
  GroupsIcon,
  NewIcon,
  ProfileIcon,
  SendIcon,
  SettingsIcon,
} from "./icons"

type NavId = "profile" | "chats" | "contacts" | "groups" | "new" | "settings"

const navItems: { id: NavId; label: string; icon: () => ReactNode }[] = [
  { id: "profile", label: "Profile", icon: ProfileIcon },
  { id: "chats", label: "Chats", icon: ChatIcon },
  { id: "contacts", label: "Contacts", icon: ContactsIcon },
  { id: "groups", label: "Groups", icon: GroupsIcon },
  { id: "new", label: "New conversation", icon: NewIcon },
  { id: "settings", label: "Settings", icon: SettingsIcon },
]

export function App() {
  const [session, setSession] = useState<BrowserSession | null>(null)
  const [ready, setReady] = useState(false)

  useEffect(() => {
    currentSession()
      .then(setSession)
      .finally(() => setReady(true))
  }, [])

  if (!ready) return <main className="pair-screen"><p className="muted">Checking browser session</p></main>
  if (!session) return <PairingScreen onAuthorised={setSession} />
  return <Messenger session={session} onRevoked={() => setSession(null)} />
}

function PairingScreen({ onAuthorised }: { onAuthorised: (session: BrowserSession) => void }) {
  const [pairing, setPairing] = useState<Pairing | null>(null)
  const [status, setStatus] = useState("Generating a pairing code")
  const [error, setError] = useState("")
  const [now, setNow] = useState(Date.now())

  async function startPairing(previous?: Pairing | null) {
    setError("")
    setStatus("Generating a pairing code")
    if (previous) await refreshPairing(previous.sessionId).catch(() => undefined)
    const next = await createPairing()
    setPairing(next)
    setStatus("Waiting for approval on the mobile device")
  }

  useEffect(() => {
    startPairing().catch(() => setError("The local pairing service is unavailable."))
  }, [])

  useEffect(() => {
    const timer = window.setInterval(() => setNow(Date.now()), 1000)
    return () => window.clearInterval(timer)
  }, [])

  useEffect(() => {
    if (!pairing) return
    const timer = window.setInterval(() => {
      pairingStatus(pairing.sessionId, pairing.browserNonce)
        .then(async (result) => {
          if (result.status === "expired") setStatus("Pairing code expired")
          if (result.status === "authorised") {
            const session = await currentSession()
            if (session) onAuthorised(session)
          }
        })
        .catch(() => setError("Pairing status could not be checked."))
    }, 1500)
    return () => window.clearInterval(timer)
  }, [pairing, onAuthorised])

  const expired = pairing ? now >= pairing.expiresAt || status === "Pairing code expired" : false
  const remaining = pairing ? Math.max(0, Math.ceil((pairing.expiresAt - now) / 1000)) : 0
  const qrUrl = useMemo(() => {
    if (!pairing) return ""
    return `data:image/svg+xml;charset=utf-8,${encodeURIComponent(pairing.qrSvg)}`
  }, [pairing])

  return (
    <main className="pair-screen">
      <img className="logo" src="/logo.png" alt="NOX" />
      <h1>Link this browser</h1>
      <p className="lede">
        Open NOX on your phone, choose NOX Web, and scan this code. The phone must approve the session before any messages can be requested.
      </p>
      <div className="qr-frame">
        {qrUrl && !expired ? <img src={qrUrl} alt="NOX Web pairing code" /> : <p>{expired ? "This pairing code has expired." : "Preparing code"}</p>}
      </div>
      <p className="status" role="status">{error || status}</p>
      <p className="muted">{pairing && !expired ? `Code expires in ${remaining} seconds` : "No active pairing code"}</p>
      <button className="primary" type="button" onClick={() => startPairing(pairing).catch(() => setError("A new pairing code could not be created."))}>
        Refresh pairing code
      </button>
      <p className="muted narrow">
        Pairing codes are single-use and expire after two minutes. NOX Web does not ask for a phone number or email address.
      </p>
    </main>
  )
}

function Messenger({ session, onRevoked }: { session: BrowserSession; onRevoked: () => void }) {
  const [nav, setNav] = useState<NavId>("chats")
  const [draft, setDraft] = useState("")
  const linked = session.hostConnected

  async function disconnect() {
    await revokeSession()
    onRevoked()
  }

  return (
    <div className="shell">
      <nav className="rail" aria-label="NOX Web">
        <img className="rail-logo" src="/logo.png" alt="" />
        {navItems.map((item) => (
          <button key={item.id} className={nav === item.id ? "rail-button active" : "rail-button"} type="button" onClick={() => setNav(item.id)}>
            {item.icon()}
            <span>{item.label}</span>
          </button>
        ))}
      </nav>
      <aside className="sidebar">
        <header className="sidebar-header">
          <h2>{nav === "contacts" ? "Contacts" : nav === "groups" ? "Groups" : "Chats"}</h2>
          <input aria-label="Search conversations" placeholder="Search" disabled={!linked} />
        </header>
        <div className="empty-list">
          <p>{linked ? "No conversations loaded." : "Conversations stay on the linked phone. This browser has not received a conversation list."}</p>
        </div>
      </aside>
      <section className="conversation">
        <header className="conversation-header">
          <div>
            <h2>{navItems.find((item) => item.id === nav)?.label}</h2>
            <p className="muted">{linked ? "Connected to mobile" : "Authorised, waiting for the mobile host"}</p>
          </div>
          <span className={linked ? "pill ok" : "pill"}>{linked ? "Connected" : "Not connected"}</span>
        </header>
        {nav === "settings" ? (
          <div className="settings-panel">
            <p>Browser session {session.sessionId}</p>
            <p className="muted">Session credentials are held in an HttpOnly cookie. They are not stored in local storage.</p>
            <button className="primary" type="button" onClick={() => disconnect().catch(() => undefined)}>Disconnect and revoke</button>
          </div>
        ) : (
          <div className="history">
            <p>No message history is available until the mobile application provides it over an encrypted linked-device channel.</p>
          </div>
        )}
        <form
          className="composer"
          onSubmit={(event) => {
            event.preventDefault()
          }}
        >
          <button className="icon-button" type="button" disabled aria-label="Attach file">
            <AttachIcon />
          </button>
          <input
            aria-label="Message"
            value={draft}
            onChange={(event) => setDraft(event.target.value)}
            placeholder={linked ? "Write a message" : "Linking required"}
            disabled={!linked}
          />
          <button className="send" type="submit" disabled={!linked || draft.trim().length === 0} aria-label="Send">
            <SendIcon />
          </button>
        </form>
      </section>
    </div>
  )
}
