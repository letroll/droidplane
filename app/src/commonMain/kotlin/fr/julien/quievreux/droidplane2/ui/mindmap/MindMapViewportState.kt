package fr.julien.quievreux.droidplane2.ui.mindmap

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset

/**
 * État d'affichage du canevas (zoom et décalage), hissé hors de
 * [MindMapCanvasScreen] pour être pilotable au clavier.
 *
 * Les bornes sont identiques à celles du geste de pincement existant.
 */
@Stable
class MindMapViewportState(
    initialZoom: Float = DEFAULT_ZOOM,
    initialPan: Offset = Offset.Zero,
) {
    var zoom by mutableFloatStateOf(initialZoom.coerceIn(MIN_ZOOM, MAX_ZOOM))
        private set

    var panOffset by mutableStateOf(initialPan)
        private set

    /** Augmente le zoom du pas clavier, sans jamais dépasser [MAX_ZOOM]. */
    fun zoomIn(step: Float = ZOOM_STEP) {
        zoom = (zoom + step).coerceIn(MIN_ZOOM, MAX_ZOOM)
    }

    /** Diminue le zoom du pas clavier, sans jamais descendre sous [MIN_ZOOM]. */
    fun zoomOut(step: Float = ZOOM_STEP) {
        zoom = (zoom - step).coerceIn(MIN_ZOOM, MAX_ZOOM)
    }

    /**
     * Reproduit exactement le comportement du geste de pincement :
     * le zoom est multiplié puis borné, le décalage est ajouté.
     */
    fun applyGesture(panDelta: Offset, zoomChange: Float) {
        zoom = (zoom * zoomChange).coerceIn(MIN_ZOOM, MAX_ZOOM)
        panOffset += panDelta
    }

    /** Décale le canevas (défilement automatique pendant un glisser-déposer). */
    fun panBy(delta: Offset) {
        panOffset += delta
    }

    /** Réinitialise le zoom et le décalage (double-tap sur le canevas). */
    fun reset() {
        zoom = DEFAULT_ZOOM
        panOffset = Offset.Zero
    }

    companion object {
        const val MIN_ZOOM = 0.25f
        const val MAX_ZOOM = 3.0f
        const val ZOOM_STEP = 0.25f
        const val DEFAULT_ZOOM = 1.0f
    }
}

@androidx.compose.runtime.Composable
fun rememberMindMapViewportState(): MindMapViewportState = remember { MindMapViewportState() }
