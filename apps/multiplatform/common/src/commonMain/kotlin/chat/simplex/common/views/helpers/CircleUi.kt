package chat.simplex.common.views.helpers

/**
 * Circle child UI flags. The original connect, 1-time link, NOX name, and public channel flows
 * stay in source; these flags hide them from the screens children use.
 */
object CircleUi {
  val showConnectViaLink = false
  val showOneTimeLink = false
  val showSimplexName = false
  val showPublicChannel = false
  val addressQrDownloadOnly = true
}
