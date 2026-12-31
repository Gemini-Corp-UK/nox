package chat.simplex.common.views.usersettings

import SectionBottomSpacer
import SectionDividerSpaced
import SectionTextFooter
import SectionView
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import chat.simplex.common.platform.ColumnWithScrollBar
import chat.simplex.common.platform.appPlatform
import chat.simplex.common.platform.chatModel
import chat.simplex.common.ui.theme.DEFAULT_PADDING
import chat.simplex.common.views.chat.CHAT_SHORTCUT_TEXT_LIMIT
import chat.simplex.common.views.chat.shortcutText
import chat.simplex.common.views.helpers.*
import chat.simplex.res.MR
import dev.icerock.moko.resources.compose.stringResource

@Composable
fun ChatShortcutsView() {
  val prefs = chatModel.controller.appPrefs
  val text = remember {
    val value = shortcutText(prefs.chatShortcutTextValue.get())
    mutableStateOf(TextFieldValue(value, selection = TextRange(value.length)))
  }
  ColumnWithScrollBar {
    AppBarTitle(stringResource(MR.strings.chat_shortcuts))
    SectionView {
      if (appPlatform.isAndroid) {
        SettingsPreferenceItem(null, stringResource(MR.strings.chat_shortcut_sos), prefs.chatShortcutSos)
        SettingsPreferenceItem(null, stringResource(MR.strings.chat_shortcut_location), prefs.chatShortcutLocation)
      }
      SettingsPreferenceItem(null, stringResource(MR.strings.chat_shortcut_text), prefs.chatShortcutText)
    }
    if (appPlatform.isAndroid) {
      SectionTextFooter(stringResource(MR.strings.chat_shortcut_sos_footer))
    }
    SectionDividerSpaced()
    SectionView(stringResource(MR.strings.chat_shortcut_text_label)) {
      DefaultConfigurableTextField(
        text,
        placeholder = stringResource(MR.strings.chat_shortcut_text_placeholder),
        modifier = Modifier.fillMaxWidth().padding(horizontal = DEFAULT_PADDING),
        isValid = { it.length <= CHAT_SHORTCUT_TEXT_LIMIT },
      )
    }
    SectionTextFooter(stringResource(MR.strings.chat_shortcut_text_footer))
    SectionBottomSpacer()
  }
  LaunchedEffect(text.value.text) {
    val next = shortcutText(text.value.text)
    if (next != shortcutText(prefs.chatShortcutTextValue.get())) {
      prefs.chatShortcutTextValue.set(next)
    }
  }
}
