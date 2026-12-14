package com.example.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StudioCanvasModelTest {
    @Test fun movementAndResizeStayInsideNormalizedPage() {
        val source = StudioElement(
            id = "title", kind = StudioElementKind.TEXT,
            x = .80f, y = .85f, width = .30f, height = .25f
        )
        val moved = source.moveBy(.5f, .5f)
        assertTrue(moved.x >= 0f && moved.y >= 0f)
        assertTrue(moved.x + moved.width <= 1f)
        assertTrue(moved.y + moved.height <= 1f)
        val resized = moved.resizeBy(2f, 2f)
        assertEquals(1f, resized.width, .0001f)
        assertEquals(1f, resized.height, .0001f)
    }

    @Test fun editorOperationsAddUpdateDuplicateAndDeleteElements() {
        val doc = StudioCanvasDocument.starter(StudioCanvasKind.BUSINESS_CARD, StudioCanvasSide.FRONT)
        val moved = doc.update(doc.elements.first().moveBy(.08f, .04f))
        assertNotEquals(doc.elements.first().x, moved.elements.first().x)
        val duplicated = moved.duplicate(moved.elements.first().id, "logo-copy")
        assertTrue(duplicated.elements.any { it.id == "logo-copy" })
        val deleted = duplicated.remove("logo-copy")
        assertTrue(deleted.elements.none { it.id == "logo-copy" })
    }

    @Test fun eachDocumentTypeHasItsOwnCanvasCompositionAndDimensions() {
        val invoice = StudioCanvasDocument.starter(StudioCanvasKind.INVOICE)
        val quotation = StudioCanvasDocument.starter(StudioCanvasKind.QUOTATION)
        val bill = StudioCanvasDocument.starter(StudioCanvasKind.BILL)
        val letterhead = StudioCanvasDocument.starter(StudioCanvasKind.LETTERHEAD)
        assertEquals(2480, letterhead.pageWidth)
        assertEquals(3508, letterhead.pageHeight)
        assertNotEquals(invoice.elements.map { it.id }, letterhead.elements.map { it.id })
        assertEquals(StudioElementKind.TABLE, invoice.elements.first { it.id == "doc-items" }.kind)
        assertNotEquals(invoice.kind, quotation.kind)
        assertNotEquals(quotation.kind, bill.kind)
    }

    @Test fun canvasDocumentRoundTripsThroughJson() {
        val original = StudioCanvasDocument.starter(StudioCanvasKind.BUSINESS_CARD, StudioCanvasSide.BACK)
        val restored = StudioCanvasDocument.fromJson(original.toJson())
        assertEquals(original.kind, restored.kind)
        assertEquals(original.side, restored.side)
        assertEquals(original.pageWidth, restored.pageWidth)
        assertEquals(original.elements.map { it.id }, restored.elements.map { it.id })
        assertEquals(original.elements.first().x, restored.elements.first().x, .0001f)
    }
}
