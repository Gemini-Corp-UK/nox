package chat.simplex.common.platform

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import chat.simplex.common.BuildConfigCommon
import chat.simplex.common.model.*
import chat.simplex.common.ui.theme.DefaultTheme
import chat.simplex.common.views.helpers.AlertManager
import chat.simplex.common.views.helpers.generalGetString
import chat.simplex.res.*
import dev.icerock.moko.resources.ImageResource
import dev.icerock.moko.resources.StringResource
import java.util.*

enum class AppPlatform {
  ANDROID, DESKTOP;

  val isAndroid: Boolean
    get() = this == ANDROID

  val isDesktop: Boolean
    get() = this == DESKTOP
}

expect val appPlatform: AppPlatform

expect val deviceName: String

expect fun isAppVisibleAndFocused(): Boolean

expect fun appLinkSchemeRegistered(): Boolean

const val NOX_PUBLIC_VERSION = "1.01"
const val NOX_UPSTREAM_APP_VERSION = "7.1.10"

// Desktop has no QR scanner, so link-based connections stay available there.
val qrOnlyConnections: Boolean
  get() = appPlatform.isAndroid

fun connectString(qrOnly: StringResource, withLinks: StringResource): StringResource =
  if (qrOnlyConnections) qrOnly else withLinks

fun connectIcon(withLinks: ImageResource): ImageResource =
  if (qrOnlyConnections) MR.images.ic_qr_code else withLinks

fun showQROnlyConnectionAlert() {
  AlertManager.shared.showAlertMsg(MR.strings.nox_qr_only_title, MR.strings.nox_qr_only_desc)
}

val appVersionInfo: Pair<String, Int?> = if (appPlatform == AppPlatform.ANDROID)
  NOX_PUBLIC_VERSION to BuildConfigCommon.ANDROID_VERSION_CODE
else
  NOX_PUBLIC_VERSION to BuildConfigCommon.DESKTOP_VERSION_CODE

val databaseBackend: String = if (appPlatform == AppPlatform.ANDROID) "sqlite" else BuildConfigCommon.DATABASE_BACKEND

// Country of the Google Play account, only set in the google flavor of the Android app
val androidPlayStoreCountry: MutableState<String?> = mutableStateOf(null)

class FifoQueue<E>(private var capacity: Int) : LinkedList<E>() {
  override fun add(element: E): Boolean {
    if (size > capacity) removeFirstOrNull()
    return super.add(element)
  }
}

// LALAL VERSION CODE
fun runMigrations() {
  ChatController.appPrefs.oneHandUI.set(false)
  val lastMigration = ChatController.appPrefs.lastMigratedVersionCode
  if (lastMigration.get() < BuildConfigCommon.ANDROID_VERSION_CODE) {
    while (true) {
      if (lastMigration.get() < 117) {
        if (ChatController.appPrefs.currentTheme.get() == DefaultTheme.DARK.name) {
          ChatController.appPrefs.currentTheme.set(DefaultTheme.SIMPLEX.name)
        }
        lastMigration.set(117)
      } else if (lastMigration.get() < 203) {
        // Moving to a different key for storing themes as a List
        val oldOverrides = ChatController.appPrefs.themeOverridesOld.get().values.toList()
        ChatController.appPrefs.themeOverrides.set(oldOverrides)
        ChatController.appPrefs.currentThemeIds.set(oldOverrides.associate { it.base.themeName to it.themeId })
        lastMigration.set(203)
      } else {
        lastMigration.set(BuildConfigCommon.ANDROID_VERSION_CODE)
        break
      }
    }
  }
}

enum class AppUpdatesChannel {
  DISABLED,
  STABLE,
  BETA;

  val text: String
    get() = when (this) {
      DISABLED -> generalGetString(MR.strings.app_check_for_updates_disabled)
      STABLE -> generalGetString(MR.strings.app_check_for_updates_stable)
      BETA -> generalGetString(MR.strings.app_check_for_updates_beta)
    }
}
