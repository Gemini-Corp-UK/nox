package chat.simplex.common.views.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import chat.simplex.common.model.ChatInfo
import chat.simplex.common.platform.*
import chat.simplex.common.views.helpers.AlertManager
import chat.simplex.common.views.helpers.generalGetString
import chat.simplex.res.MR
import dev.icerock.moko.resources.compose.stringResource
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

const val CHAT_SHORTCUT_TEXT_LIMIT = 200
const val CHAT_SHORTCUT_SOS_HOLD_MS = 2000L

fun formatCoordinate(value: Double): String = String.format(Locale.US, "%.5f", value)

fun locationMessage(latitude: Double, longitude: Double, label: String): String {
  val lat = formatCoordinate(latitude)
  val lon = formatCoordinate(longitude)
  val link = "https://www.openstreetmap.org/?mlat=$lat&mlon=$lon#map=16/$lat/$lon"
  return "$label\n$lat, $lon\n$link"
}

fun sosMessage(sosText: String, locationBody: String?, unavailable: String): String =
  if (locationBody == null) "$sosText\n$unavailable" else "$sosText\n$locationBody"

fun shortcutText(value: String?): String =
  (value ?: "").trim().take(CHAT_SHORTCUT_TEXT_LIMIT)

@Composable
fun ChatShortcutBar(
  chatInfo: ChatInfo,
  enabled: Boolean,
  send: (String) -> Unit,
) {
  val prefs = chatModel.controller.appPrefs
  val sosOn = prefs.chatShortcutSos.state.value && appPlatform.isAndroid && chatInfo is ChatInfo.Direct
  val locationOn = prefs.chatShortcutLocation.state.value && appPlatform.isAndroid && chatInfo is ChatInfo.Direct
  val custom = shortcutText(prefs.chatShortcutTextValue.state.value)
  val textOn = prefs.chatShortcutText.state.value && custom.isNotEmpty()
  if (!enabled || (!sosOn && !locationOn && !textOn)) return

  val requestPermission = rememberLocationPermissionRequest()
  val busy = remember { mutableStateOf(false) }
  val scope = rememberCoroutineScope()

  fun withLocation(onFix: (LocationFix?) -> Unit) {
    if (busy.value) return
    busy.value = true
    val proceed = {
      scope.launch {
        val fix = currentLocationFix()
        busy.value = false
        onFix(fix)
      }
    }
    if (hasLocationPermission()) {
      proceed()
    } else {
      requestPermission { granted ->
        if (granted) proceed()
        else {
          busy.value = false
          onFix(null)
        }
      }
    }
  }

  fun sendLocation() {
    withLocation { fix ->
      if (fix == null) {
        AlertManager.shared.showAlertMsg(
          generalGetString(MR.strings.chat_shortcut_location_unavailable),
          generalGetString(MR.strings.chat_shortcut_location_unavailable_desc)
        )
      } else {
        val body = locationMessage(fix.latitude, fix.longitude, generalGetString(MR.strings.chat_shortcut_location_message))
        AlertManager.shared.showAlertDialog(
          title = generalGetString(MR.strings.chat_shortcut_send_location),
          text = body,
          confirmText = generalGetString(MR.strings.send_verb),
          onConfirm = { send(body) },
          parseHtml = false
        )
      }
    }
  }

  fun sendSos() {
    withLocation { fix ->
      val locationBody = fix?.let {
        locationMessage(it.latitude, it.longitude, generalGetString(MR.strings.chat_shortcut_location_message))
      }
      val body = sosMessage(
        generalGetString(MR.strings.chat_shortcut_sos_message),
        locationBody,
        generalGetString(MR.strings.chat_shortcut_location_not_included)
      )
      val sendNow = { send(body) }
      if (!prefs.chatShortcutSosNoticeShown.get()) {
        AlertManager.shared.showAlertDialog(
          title = generalGetString(MR.strings.chat_shortcut_sos),
          text = generalGetString(MR.strings.chat_shortcut_sos_notice) + "\n\n" + body,
          confirmText = generalGetString(MR.strings.send_verb),
          onConfirm = {
            prefs.chatShortcutSosNoticeShown.set(true)
            sendNow()
          },
          parseHtml = false
        )
      } else {
        sendNow()
      }
    }
  }

  Row(
    Modifier
      .fillMaxWidth()
      .horizontalScroll(rememberScrollState())
      .padding(horizontal = 8.dp, vertical = 6.dp),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    verticalAlignment = Alignment.CenterVertically
  ) {
    if (sosOn) {
      SosShortcutButton(enabled = !busy.value, onSend = ::sendSos)
    }
    if (locationOn) {
      ShortcutChip(
        label = stringResource(MR.strings.chat_shortcut_location),
        enabled = !busy.value,
        onClick = ::sendLocation
      )
    }
    if (textOn) {
      ShortcutChip(label = custom, enabled = !busy.value, onClick = { send(custom) })
    }
    if (busy.value) {
      Text(
        stringResource(MR.strings.chat_shortcut_getting_location),
        color = MaterialTheme.colors.secondary,
        fontSize = 13.sp
      )
    }
  }
}

@Composable
private fun ShortcutChip(label: String, enabled: Boolean, onClick: () -> Unit) {
  Text(
    label,
    Modifier
      .clip(RoundedCornerShape(16.dp))
      .background(MaterialTheme.colors.primary.copy(alpha = if (enabled) 0.12f else 0.06f))
      .clickable(enabled = enabled, onClick = onClick)
      .padding(horizontal = 12.dp, vertical = 8.dp)
      .widthIn(max = 180.dp),
    color = if (enabled) MaterialTheme.colors.primary else MaterialTheme.colors.secondary,
    fontSize = 14.sp,
    maxLines = 1,
    overflow = TextOverflow.Ellipsis
  )
}

@Composable
private fun SosShortcutButton(enabled: Boolean, onSend: () -> Unit) {
  var holding by remember { mutableStateOf(false) }
  var progress by remember { mutableStateOf(0f) }
  var completed by remember { mutableStateOf(false) }
  LaunchedEffect(holding) {
    if (!holding) {
      if (!completed) progress = 0f
      return@LaunchedEffect
    }
    completed = false
    val started = System.currentTimeMillis()
    while (holding) {
      val elapsed = System.currentTimeMillis() - started
      progress = (elapsed / CHAT_SHORTCUT_SOS_HOLD_MS.toFloat()).coerceAtMost(1f)
      if (progress >= 1f) {
        completed = true
        holding = false
        onSend()
        break
      }
      delay(30)
    }
  }
  Box(
    Modifier
      .clip(RoundedCornerShape(16.dp))
      .background(Color.Red.copy(alpha = if (!enabled) 0.4f else 0.75f + 0.25f * progress))
      .pointerInput(enabled) {
        if (!enabled) return@pointerInput
        awaitEachGesture {
          awaitFirstDown()
          holding = true
          val released = waitForUpOrCancellation()
          val finished = completed
          holding = false
          if (released != null && !finished) {
            AlertManager.shared.showAlertMsg(generalGetString(MR.strings.chat_shortcut_sos_hold))
          }
        }
      }
      .padding(horizontal = 14.dp, vertical = 8.dp),
    contentAlignment = Alignment.Center
  ) {
    Text(stringResource(MR.strings.chat_shortcut_sos), color = Color.White, fontSize = 14.sp)
  }
}
