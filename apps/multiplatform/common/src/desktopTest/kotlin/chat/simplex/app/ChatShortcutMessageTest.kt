package chat.simplex.app

import chat.simplex.common.views.chat.locationMessage
import chat.simplex.common.views.chat.shortcutText
import chat.simplex.common.views.chat.sosMessage
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ChatShortcutMessageTest {
  @Test
  fun locationMessageUsesDotDecimalsAndMapLink() {
    val text = locationMessage(51.5074, -0.1278, "My location")
    assertEquals(
      "My location\n51.50740, -0.12780\nhttps://www.openstreetmap.org/?mlat=51.50740&mlon=-0.12780#map=16/51.50740/-0.12780",
      text
    )
  }

  @Test
  fun sosMessageKeepsEmergencyTextWhenLocationIsMissing() {
    assertEquals("SOS. I need help.\nLocation unavailable.", sosMessage("SOS. I need help.", null, "Location unavailable."))
    val withLocation = sosMessage("SOS. I need help.", "My location\n1.00000, 2.00000", "Location unavailable.")
    assertTrue(withLocation.startsWith("SOS. I need help.\nMy location"))
  }

  @Test
  fun shortcutTextTrimsAndCapsLength() {
    assertEquals("I'm on my way", shortcutText("  I'm on my way  "))
    assertEquals(200, shortcutText("a".repeat(240)).length)
  }
}
