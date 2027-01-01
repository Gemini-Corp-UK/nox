package chat.simplex.common.views.onboarding

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.desktop.ui.tooling.preview.Preview
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.TextLayoutResult
import dev.icerock.moko.resources.compose.painterResource
import dev.icerock.moko.resources.compose.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import chat.simplex.common.BuildConfigCommon
import chat.simplex.common.model.*
import chat.simplex.common.model.ChatController.appPrefs
import chat.simplex.common.platform.*
import chat.simplex.common.ui.theme.*
import chat.simplex.common.views.helpers.*
import chat.simplex.common.views.newchat.darkStops
import chat.simplex.common.views.newchat.gradientPoints
import chat.simplex.common.views.newchat.lightStops
import chat.simplex.common.views.migration.MigrateToDeviceView
import chat.simplex.common.views.migration.MigrationToState
import chat.simplex.res.*
import dev.icerock.moko.resources.StringResource
import kotlin.math.ceil
import kotlin.math.floor

@Composable
fun SimpleXInfo(chatModel: ChatModel, onboarding: Boolean = true) {
  if (onboarding) {
    if (appPlatform.isDesktop) {
      SimpleXInfoDesktop(chatModel)
    } else {
      CompositionLocalProvider(LocalAppBarHandler provides rememberAppBarHandler()) {
        ModalView({}, showClose = false, showAppBar = false) {
          SimpleXInfoLayout(
            user = chatModel.currentUser.value,
            onboardingStage = chatModel.controller.appPrefs.onboardingStage
          )
        }
      }
    }
  } else {
    SimpleXInfoLayout(
      user = chatModel.currentUser.value,
      onboardingStage = null
    )
  }
}

@Composable
private fun SimpleXInfoDesktop(chatModel: ChatModel) {
  val user = chatModel.currentUser.value
  val onboardingStage = chatModel.controller.appPrefs.onboardingStage
  CompositionLocalProvider(LocalAppBarHandler provides rememberAppBarHandler()) {
    ModalView({}, showClose = false) {
      NoxWelcomeContent(user, onboardingStage, showActions = true)
    }
  }
  LaunchedEffect(Unit) {
    if (chatModel.migrationState.value != null && !ModalManager.fullscreen.hasModalsOpen()) {
      ModalManager.fullscreen.showCustomModal(animated = false) { close -> MigrateToDeviceView(close) }
    }
  }
}

@Composable
fun SimpleXInfoLayout(
  user: User?,
  onboardingStage: SharedPreference<OnboardingStage>?
) {
  val onboarding = onboardingStage != null
  val content = @Composable {
    NoxWelcomeContent(user, onboardingStage, showActions = onboarding)
  }
  if (onboarding) {
    SimpleXThemeOverride(ThemeManager.ActiveTheme("Circle", DefaultTheme.LIGHT, LightColorPalette, LightColorPaletteApp)) {
      content()
    }
    if (appPlatform.isAndroid) {
      DisposableEffect(Unit) {
        platform.androidSetStatusAndNavigationBarAppearance(true, true)
        onDispose {
          val light = CurrentColors.value.colors.isLight
          platform.androidSetStatusAndNavigationBarAppearance(light, light)
        }
      }
    }
  } else {
    content()
  }
  LaunchedEffect(Unit) {
    if (chatModel.migrationState.value != null && !ModalManager.fullscreen.hasModalsOpen()) {
      ModalManager.fullscreen.showCustomModal(animated = false) { close -> MigrateToDeviceView(close) }
    }
  }
}

@Composable
private fun NoxWelcomeContent(
  user: User?,
  onboardingStage: SharedPreference<OnboardingStage>?,
  showActions: Boolean
) {
  val onboarding = onboardingStage != null
  val topBar = !onboarding && !appPrefs.oneHandUI.state.value
  val bottomBar = !onboarding && appPrefs.oneHandUI.state.value
  val barHeight = AppBarHeight * fontSizeSqrtMultiplier
  Box(
    Modifier
      .fillMaxSize()
      .background(MaterialTheme.colors.background)
      .systemBarsPadding()
  ) {
    Column(
      Modifier
        .fillMaxSize()
        .padding(horizontal = DEFAULT_ONBOARDING_HORIZONTAL_PADDING)
        .padding(top = if (topBar) barHeight else 0.dp, bottom = if (bottomBar) barHeight else 0.dp),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      Spacer(Modifier.weight(1f))
      CircleLockup(
        markSize = 176.dp,
        showTagline = true,
        wordmarkColor = MaterialTheme.colors.onBackground,
        taglineColor = CircleBlue,
        wordmarkSize = 48.sp,
      )
      if (!onboarding) {
        Text(
          String.format(stringResource(MR.strings.about_nox_version), NOX_PUBLIC_VERSION),
          color = MaterialTheme.colors.secondary,
          modifier = Modifier.padding(top = DEFAULT_PADDING, bottom = DEFAULT_PADDING)
        )
      }
      Spacer(Modifier.weight(1f))
      if (showActions && onboardingStage != null) {
        Column(
          Modifier
            .fillMaxWidth()
            .widthIn(max = if (appPlatform.isAndroid) 450.dp else 1000.dp)
            .padding(bottom = DEFAULT_PADDING * 2),
          horizontalAlignment = Alignment.CenterHorizontally
        ) {
          OnboardingActionButton(user, onboardingStage)
        }
      }
    }
  }
}

@Composable
fun SimpleXLogo() {
  CircleLockup(
    modifier = Modifier
      .padding(bottom = 10.dp)
      .fillMaxWidth(),
    markSize = 96.dp,
    showTagline = true,
  )
}

@Composable
expect fun OnboardingActionButton(user: User?, onboardingStage: SharedPreference<OnboardingStage>, onclick: (() -> Unit)? = null)

@Composable
fun OnboardingActionButton(
  modifier: Modifier = Modifier,
  labelId: StringResource,
  labelArg: String? = null,
  onboarding: OnboardingStage?,
  enabled: Boolean = true,
  icon: Painter? = null,
  iconColor: Color = Color.Unspecified,
  onclick: (() -> Unit)?
) {
  val label = if (labelArg != null) stringResource(labelId).format(labelArg) else stringResource(labelId)
  val contentColor = if (enabled) MaterialTheme.colors.onPrimary else MaterialTheme.colors.onBackground.copy(alpha = 0.55f)
  val resolvedIconColor = if (iconColor == Color.Unspecified) contentColor else iconColor
  Button(
    onClick = {
      onclick?.invoke()
      if (onboarding != null) {
        appPrefs.onboardingStage.set(onboarding)
      }
    },
    modifier = modifier,
    shape = RoundedCornerShape(28.dp),
    enabled = enabled,
    contentPadding = PaddingValues(horizontal = if (icon == null) DEFAULT_PADDING * 2 else DEFAULT_PADDING * 1.5f, vertical = 22.dp),
    colors = ButtonDefaults.buttonColors(
      backgroundColor = MaterialTheme.colors.primary,
      contentColor = MaterialTheme.colors.onPrimary,
      disabledBackgroundColor = MaterialTheme.colors.onBackground.copy(alpha = 0.12f),
      disabledContentColor = MaterialTheme.colors.onBackground.copy(alpha = 0.55f)
    )
  ) {
    if (icon != null) {
      Icon(icon, label, Modifier.padding(end = DEFAULT_PADDING_HALF).size(DEFAULT_ICON_SIZE), tint = resolvedIconColor)
    }
    Text(label, style = MaterialTheme.typography.h2, color = contentColor, fontSize = 20.sp, fontWeight = FontWeight.Medium)
  }
}

@Composable
fun TextButtonBelowOnboardingButton(text: String, onClick: (() -> Unit)?, icon: Painter? = null) {
  val state = getKeyboardState()
  val enabled = onClick != null
  val topPadding by animateDpAsState(if (appPlatform.isAndroid && state.value == KeyboardState.Opened) 0.dp else 7.5.dp)
  val bottomPadding by animateDpAsState(if (appPlatform.isAndroid && state.value == KeyboardState.Opened) 0.dp else 7.5.dp)
  if ((appPlatform.isAndroid && state.value == KeyboardState.Closed) || topPadding > 0.dp) {
    TextButton({ onClick?.invoke() }, Modifier.padding(top = topPadding, bottom = bottomPadding).clip(CircleShape), enabled = enabled) {
      if (icon != null) {
        Icon(icon, null, tint = MaterialTheme.colors.primary)
        Spacer(Modifier.width(4.dp))
      }
      Text(
        text,
        Modifier.padding(vertical = 5.dp),
        color = if (enabled) MaterialTheme.colors.primary else MaterialTheme.colors.secondary,
        fontWeight = FontWeight.Medium,
        textAlign = TextAlign.Center
      )
    }
  } else {
    // Hide from view when keyboard is open and move the view down
    Spacer(Modifier.height(DEFAULT_PADDING * 2))
  }
}

@Composable
fun OnboardingInformationButton(
  text: String,
  onClick: () -> Unit,
) {
  Box(
    modifier = Modifier
      .clip(CircleShape)
      .clickable { onClick() }
  ) {
    Row(Modifier.padding(8.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
      Icon(
        painterResource(MR.images.ic_info),
        null,
        tint = MaterialTheme.colors.primary
      )
      // https://issuetracker.google.com/issues/206039942#comment32
      var textLayoutResult: TextLayoutResult? by remember { mutableStateOf(null) }
      Text(
        text,
        Modifier
          .layout { measurable, constraints ->
            val placeable = measurable.measure(constraints)
            val newTextLayoutResult = textLayoutResult

            if (newTextLayoutResult == null || newTextLayoutResult.lineCount == 0) {
              // Default behavior if there is no text or the text layout is not measured yet
              layout(placeable.width, placeable.height) {
                placeable.placeRelative(0, 0)
              }
            } else {
              val minX = (0 until newTextLayoutResult.lineCount).minOf(newTextLayoutResult::getLineLeft)
              val maxX = (0 until newTextLayoutResult.lineCount).maxOf(newTextLayoutResult::getLineRight)

              layout(ceil(maxX - minX).toInt(), placeable.height) {
                placeable.place(-floor(minX).toInt(), 0)
              }
            }
          },
        onTextLayout = {
          textLayoutResult = it
        },
        style = MaterialTheme.typography.button,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colors.primary
      )
    }
  }
}

@Preview/*(
  uiMode = Configuration.UI_MODE_NIGHT_YES,
  showBackground = true,
  name = "Dark Mode"
)*/
@Composable
fun PreviewSimpleXInfo() {
  SimpleXTheme {
    SimpleXInfoLayout(
      user = null,
      onboardingStage = null
    )
  }
}

@Preview
@Composable
fun PreviewCircleWelcome() {
  SimpleXTheme {
    SimpleXThemeOverride(ThemeManager.ActiveTheme("Circle", DefaultTheme.LIGHT, LightColorPalette, LightColorPaletteApp)) {
      Box(
        Modifier
          .fillMaxSize()
          .background(CircleCream)
      ) {
        Column(
          Modifier
            .fillMaxSize()
            .padding(horizontal = DEFAULT_ONBOARDING_HORIZONTAL_PADDING),
          horizontalAlignment = Alignment.CenterHorizontally
        ) {
          Spacer(Modifier.weight(1f))
          CircleLockup(
            markSize = 176.dp,
            showTagline = true,
            wordmarkColor = CircleNavy,
            taglineColor = CircleBlue,
            wordmarkSize = 48.sp,
          )
          Spacer(Modifier.weight(1f))
          OnboardingActionButton(
            Modifier
              .fillMaxWidth()
              .padding(bottom = DEFAULT_PADDING * 2),
            labelId = MR.strings.get_started,
            onboarding = null,
            onclick = {},
          )
        }
      }
    }
  }
}
