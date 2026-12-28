import type { ReactNode } from "react"

type IconProps = { label: string }

function Icon({ label, children }: IconProps & { children: ReactNode }) {
  return (
    <svg className="icon" viewBox="0 0 24 24" aria-hidden="true" focusable="false">
      <title>{label}</title>
      {children}
    </svg>
  )
}

export function ProfileIcon() {
  return (
    <Icon label="Profile">
      <circle cx="12" cy="8" r="3.2" fill="none" stroke="currentColor" strokeWidth="1.6" />
      <path d="M5.5 19c1.4-3 3.6-4.5 6.5-4.5S17.1 16 18.5 19" fill="none" stroke="currentColor" strokeWidth="1.6" />
    </Icon>
  )
}

export function ChatIcon() {
  return (
    <Icon label="Chats">
      <path d="M5 6.5h14v9.2H9.2L5 19z" fill="none" stroke="currentColor" strokeWidth="1.6" />
    </Icon>
  )
}

export function ContactsIcon() {
  return (
    <Icon label="Contacts">
      <circle cx="9" cy="9" r="2.4" fill="none" stroke="currentColor" strokeWidth="1.6" />
      <path d="M4.8 17.5c.8-2.2 2.3-3.3 4.2-3.3s3.4 1.1 4.2 3.3" fill="none" stroke="currentColor" strokeWidth="1.6" />
      <circle cx="16.2" cy="9.4" r="2" fill="none" stroke="currentColor" strokeWidth="1.6" />
      <path d="M14.6 14.4c1.5.2 2.7 1.2 3.5 3.1" fill="none" stroke="currentColor" strokeWidth="1.6" />
    </Icon>
  )
}

export function GroupsIcon() {
  return (
    <Icon label="Groups">
      <circle cx="12" cy="8.2" r="2.3" fill="none" stroke="currentColor" strokeWidth="1.6" />
      <circle cx="6.4" cy="9.4" r="1.8" fill="none" stroke="currentColor" strokeWidth="1.6" />
      <circle cx="17.6" cy="9.4" r="1.8" fill="none" stroke="currentColor" strokeWidth="1.6" />
      <path d="M7.2 18c.7-2.2 2.4-3.4 4.8-3.4s4.1 1.2 4.8 3.4" fill="none" stroke="currentColor" strokeWidth="1.6" />
    </Icon>
  )
}

export function NewIcon() {
  return (
    <Icon label="New conversation">
      <path d="M12 6v12M6 12h12" fill="none" stroke="currentColor" strokeWidth="1.6" />
    </Icon>
  )
}

export function SettingsIcon() {
  return (
    <Icon label="Settings">
      <circle cx="12" cy="12" r="2.4" fill="none" stroke="currentColor" strokeWidth="1.6" />
      <path d="M12 4.5v2.1M12 17.4v2.1M4.5 12h2.1M17.4 12h2.1M6.4 6.4l1.5 1.5M16.1 16.1l1.5 1.5M17.6 6.4l-1.5 1.5M7.9 16.1l-1.5 1.5" fill="none" stroke="currentColor" strokeWidth="1.6" />
    </Icon>
  )
}

export function AttachIcon() {
  return (
    <Icon label="Attachment">
      <path d="M8.2 12.8 13 8a2.4 2.4 0 1 1 3.4 3.4l-6.2 6.2a3.4 3.4 0 0 1-4.8-4.8l6.4-6.4" fill="none" stroke="currentColor" strokeWidth="1.6" />
    </Icon>
  )
}

export function SendIcon() {
  return (
    <Icon label="Send">
      <path d="M5 12h12M13 7l5 5-5 5" fill="none" stroke="currentColor" strokeWidth="1.6" />
    </Icon>
  )
}
