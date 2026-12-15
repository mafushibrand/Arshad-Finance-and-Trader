package com.example.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel8, sdk = [35])
class StudioEditorInteractionTest {
  @get:Rule val compose = createComposeRule()

  @Test fun tapOnImportedTextOpensEditorAndCommitsTheReplacement() {
    val block = StudioElement("reference-line-1", StudioElementKind.TEXT, "Sample name",
      x = .15f, y = .23f, width = .70f, height = .54f)
    val document = StudioCanvasDocument(StudioCanvasKind.BUSINESS_CARD, StudioCanvasSide.FRONT,
      800, 400, 0xFFFFFFFFL, listOf(block))
    val page = StudioLayoutPage(document)
    val edits = mutableStateMapOf<String, String>()
    compose.setContent {
      MaterialTheme {
        Column { StudioCanvasEditor(listOf(page), edits, false, { key, json -> edits[key] = json }) {} }
      }
    }
    compose.onNodeWithTag("studio_canvas_surface").performTouchInput { click(center) }
    compose.onNodeWithTag("studio_layer_text").performTextReplacement("Edited business")
    compose.onNodeWithText("Apply").performClick()
    compose.runOnIdle {
      val edited = StudioLayoutEdits.apply(page, edits.getValue(studioPageKey(page, 0)))
      assertEquals("Edited business", edited.document.elements.single().text)
    }
  }
}
