package chat.simplex.common.views.remote

import SectionBottomSpacer
import SectionItemView
import SectionView
import androidx.compose.foundation.layout.*
import androidx.compose.material.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import chat.simplex.common.platform.ColumnWithScrollBar
import chat.simplex.common.ui.theme.DEFAULT_PADDING
import chat.simplex.common.ui.theme.DEFAULT_PADDING_HALF
import chat.simplex.common.views.helpers.*
import chat.simplex.common.views.newchat.QRCodeScanner
import chat.simplex.res.*
import dev.icerock.moko.resources.compose.stringResource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class NoxWebPairing(
  val sessionId: String,
  val secret: String,
  val expiresAt: Long,
  val origin: String,
)

data class NoxWebSession(
  val sessionId: String,
  val origin: String,
  val revokeToken: String,
)

@Composable
fun NoxWebView(close: () -> Unit) {
  ModalView(close = close, cardScreen = true) {
    NoxWebLayout()
  }
}

@Composable
private fun NoxWebLayout() {
  val scope = rememberCoroutineScope()
  val pending = remember { mutableStateOf<NoxWebPairing?>(null) }
  val sessions = remember { mutableStateListOf<NoxWebSession>() }
  val status = remember { mutableStateOf("") }
  val scanner = remember { mutableStateOf(true) }

  ColumnWithScrollBar {
    AppBarTitle(stringResource(MR.strings.nox_web))
    Text(
      stringResource(MR.strings.nox_web_scan_instruction),
      Modifier.padding(horizontal = DEFAULT_PADDING, vertical = DEFAULT_PADDING_HALF),
      color = MaterialTheme.colors.secondary,
    )
    if (pending.value == null) {
      QRCodeScanner(showQRCodeScanner = scanner) { text ->
        val pairing = parseNoxWebPairing(text)
        if (pairing == null) {
          status.value = generalGetString(MR.strings.nox_web_bad_code)
          false
        } else if (pairing.expiresAt <= System.currentTimeMillis()) {
          status.value = generalGetString(MR.strings.nox_web_expired)
          false
        } else {
          pending.value = pairing
          status.value = ""
          true
        }
      }
    } else {
      val pairing = pending.value!!
      SectionView(stringResource(MR.strings.nox_web_approve_title)) {
        Text(
          stringResource(MR.strings.nox_web_approve_detail),
          Modifier.padding(horizontal = DEFAULT_PADDING, vertical = DEFAULT_PADDING_HALF),
        )
        SectionItemView({
          scope.launch {
            status.value = generalGetString(MR.strings.nox_web_approving)
            val result = approveNoxWebPairing(pairing)
            if (result == null) {
              status.value = generalGetString(MR.strings.nox_web_approve_failed)
            } else {
              sessions.add(result)
              pending.value = null
              status.value = generalGetString(MR.strings.nox_web_authorised)
            }
          }
        }) {
          Text(stringResource(MR.strings.nox_web_approve))
        }
        SectionItemView({
          pending.value = null
          scanner.value = true
          status.value = generalGetString(MR.strings.nox_web_rejected)
        }) {
          Text(stringResource(MR.strings.nox_web_reject))
        }
      }
    }
    if (status.value.isNotEmpty()) {
      Text(status.value, Modifier.padding(DEFAULT_PADDING), color = MaterialTheme.colors.primary)
    }
    SectionView(stringResource(MR.strings.nox_web_sessions)) {
      if (sessions.isEmpty()) {
        Text(
          stringResource(MR.strings.nox_web_no_sessions),
          Modifier.padding(DEFAULT_PADDING),
          color = MaterialTheme.colors.secondary,
        )
      } else {
        sessions.toList().forEach { session ->
          SectionItemView({
            scope.launch {
              val revoked = revokeNoxWebSession(session)
              if (revoked) {
                sessions.remove(session)
                status.value = generalGetString(MR.strings.nox_web_revoked)
              } else {
                status.value = generalGetString(MR.strings.nox_web_revoke_failed)
              }
            }
          }) {
            Text(stringResource(MR.strings.nox_web_revoke))
          }
        }
      }
    }
    Text(
      stringResource(MR.strings.nox_web_host_pending),
      Modifier.padding(DEFAULT_PADDING),
      color = MaterialTheme.colors.secondary,
    )
    SectionBottomSpacer()
  }
}

fun parseNoxWebPairing(text: String): NoxWebPairing? {
  if (!text.startsWith("noxweb://pair/v1/")) return null
  val rest = text.removePrefix("noxweb://pair/v1/")
  val path = rest.substringBefore("?")
  val query = rest.substringAfter("?", "")
  val parts = path.split("/")
  val token = Regex("^[A-Za-z0-9_-]+$")
  if (parts.size != 2 || !token.matches(parts[0]) || !token.matches(parts[1])) return null
  val params = query.split("&").mapNotNull {
    val key = it.substringBefore("=")
    val value = it.substringAfter("=", "")
    if (key.isEmpty()) null else key to value
  }.toMap()
  val expiresAt = params["exp"]?.toLongOrNull() ?: return null
  val origin = params["origin"]?.let { decodeURIComponent(it) } ?: return null
  if (!allowedNoxWebOrigin(origin)) return null
  return NoxWebPairing(parts[0], parts[1], expiresAt, origin)
}

private fun allowedNoxWebOrigin(origin: String): Boolean {
  if (!origin.startsWith("http://")) return false
  val hostPort = origin.removePrefix("http://")
  if (hostPort.contains("/") || hostPort.contains("@")) return false
  val host = hostPort.substringBefore(":")
  return host == "localhost" ||
    host == "127.0.0.1" ||
    host.startsWith("10.") ||
    host.startsWith("192.168.") ||
    host.matches(Regex("""172\.(1[6-9]|2[0-9]|3[0-1])\.\d+\.\d+"""))
}

private fun decodeURIComponent(value: String): String {
  val bytes = ArrayList<Byte>()
  var index = 0
  while (index < value.length) {
    val char = value[index]
    if (char == '%' && index + 2 < value.length) {
      val decoded = value.substring(index + 1, index + 3).toIntOrNull(16) ?: return value
      bytes.add(decoded.toByte())
      index += 3
    } else {
      bytes.add(char.code.toByte())
      index += 1
    }
  }
  return bytes.toByteArray().decodeToString()
}

private suspend fun approveNoxWebPairing(pairing: NoxWebPairing): NoxWebSession? = withContext(Dispatchers.Default) {
  val body = """{"sessionId":"${pairing.sessionId}","secret":"${pairing.secret}"}"""
  val response = postNoxWebJson(pairing.origin, "/api/pair/approve", body) ?: return@withContext null
  val token = jsonString(response, "revokeToken") ?: return@withContext null
  NoxWebSession(pairing.sessionId, pairing.origin, token)
}

private suspend fun revokeNoxWebSession(session: NoxWebSession): Boolean = withContext(Dispatchers.Default) {
  val body = """{"sessionId":"${session.sessionId}","revokeToken":"${session.revokeToken}"}"""
  postNoxWebJson(session.origin, "/api/pair/revoke-mobile", body) != null
}

private fun jsonString(json: String, key: String): String? {
  val marker = "\"$key\":\""
  val start = json.indexOf(marker)
  if (start < 0) return null
  val from = start + marker.length
  val end = json.indexOf('"', from)
  if (end < 0) return null
  return json.substring(from, end)
}

expect suspend fun postNoxWebJson(origin: String, path: String, body: String): String?
