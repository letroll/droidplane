package fr.julien.quievreux.droidplane2.shortcut

import androidx.compose.ui.geometry.Offset
import fr.julien.quievreux.droidplane2.ui.mindmap.MindMapViewportState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MindMapViewportStateTest {

    @Test
    fun initialStateIsNeutral() {
        val state = MindMapViewportState()
        assertEquals(1.0f, state.zoom)
        assertEquals(Offset.Zero, state.panOffset)
    }

    @Test
    fun keyboardZoomUsesQuarterSteps() {
        val state = MindMapViewportState()
        state.zoomIn()
        assertEquals(1.25f, state.zoom)
        state.zoomOut()
        state.zoomOut()
        assertEquals(0.75f, state.zoom)
    }

    @Test
    fun zoomIsBoundedAndIdempotent() {
        val state = MindMapViewportState()
        repeat(40) { state.zoomIn() }
        assertEquals(MindMapViewportState.MAX_ZOOM, state.zoom)
        state.zoomIn()
        assertEquals(MindMapViewportState.MAX_ZOOM, state.zoom)

        repeat(80) { state.zoomOut() }
        assertEquals(MindMapViewportState.MIN_ZOOM, state.zoom)
        state.zoomOut()
        assertEquals(MindMapViewportState.MIN_ZOOM, state.zoom)
    }

    @Test
    fun keyboardZoomNeverMovesTheCanvas() {
        val state = MindMapViewportState()
        state.zoomIn()
        state.zoomOut()
        assertEquals(Offset.Zero, state.panOffset)
    }

    @Test
    fun gestureReproducesPinchBehaviour() {
        val state = MindMapViewportState()
        state.applyGesture(panDelta = Offset(12f, -8f), zoomChange = 2.0f)
        assertEquals(2.0f, state.zoom)
        assertEquals(Offset(12f, -8f), state.panOffset)
    }

    @Test
    fun gestureZoomIsBounded() {
        val state = MindMapViewportState()
        state.applyGesture(panDelta = Offset.Zero, zoomChange = 100f)
        assertEquals(MindMapViewportState.MAX_ZOOM, state.zoom)
        state.applyGesture(panDelta = Offset.Zero, zoomChange = 0.0001f)
        assertEquals(MindMapViewportState.MIN_ZOOM, state.zoom)
    }

    @Test
    fun panByAddsToTheOffset() {
        val state = MindMapViewportState()
        state.panBy(Offset(4f, 5f))
        state.panBy(Offset(-1f, 2f))
        assertEquals(Offset(3f, 7f), state.panOffset)
    }

    @Test
    fun resetRestoresNeutralState() {
        val state = MindMapViewportState()
        state.zoomIn()
        state.panBy(Offset(20f, 20f))
        state.reset()
        assertEquals(1.0f, state.zoom)
        assertEquals(Offset.Zero, state.panOffset)
    }

    @Test
    fun initialZoomIsCoercedIntoBounds() {
        assertTrue(MindMapViewportState(initialZoom = 10f).zoom <= MindMapViewportState.MAX_ZOOM)
        assertTrue(MindMapViewportState(initialZoom = 0f).zoom >= MindMapViewportState.MIN_ZOOM)
    }
}
