package chat.simplex.common.views.helpers

/**
 * Circle child UI flags. The original connect, 1-time link, and NOX name flows stay in source;
 * these flags hide them from the screens children use.
 */
object CircleUi {
  val showConnectViaLink = false
  val showOneTimeLink = false
  val showSimplexName = false
  val addressQrDownloadOnly = true
}
