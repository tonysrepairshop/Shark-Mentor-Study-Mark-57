package com.example.sharkmentor.ui.screens.pdf

import kotlin.math.abs

/**
 * Pure-JVM viewport zoom & pan mathematics for [PdfReaderActivity].
 *
 * Supports:
 * - Zoom out below 100% down to [MIN_ZOOM] (45%) for multi-page overview
 * - Standard Fit-to-Width at [DEFAULT_ZOOM] (100%)
 * - Focal-point pinch-to-zoom up to [MAX_ZOOM] (400%)
 * - Seamless vertical scroll overflow into LazyColumn when panning zoomed pages
 * - Crisp DPI render tier calculation for sharp zoomed text
 */
object PdfViewportZoomMath {

    const val MIN_ZOOM: Float = 0.45f
    const val DEFAULT_ZOOM: Float = 1.0f
    const val MAX_ZOOM: Float = 4.0f
    const val ZOOM_EPSILON: Float = 0.01f

    val ZOOM_PRESETS: List<Float> = listOf(0.50f, 0.75f, 1.0f, 1.5f, 2.0f, 3.0f)

    fun clampZoom(scale: Float): Float = scale.coerceIn(MIN_ZOOM, MAX_ZOOM)

    fun isZoomedIn(scale: Float): Boolean = scale > DEFAULT_ZOOM + ZOOM_EPSILON

    fun isZoomedOut(scale: Float): Boolean = scale < DEFAULT_ZOOM - ZOOM_EPSILON

    /**
     * When zoomed out (< 100%), page cards narrow proportionally in layout so 2-3 pages
     * stay visible together inside LazyColumn with native scrolling and zero clipping.
     * When >= 100%, pages take full width and graphicsLayer handles focal magnification.
     */
    fun pageWidthFraction(zoomScale: Float): Float =
        clampZoom(zoomScale).coerceAtMost(DEFAULT_ZOOM)

    /**
     * Scale factor applied to graphicsLayer on top of layout width.
     * Always >= 1.0f because zoom-out (< 100%) is expressed via real layout width.
     */
    fun graphicsLayerScale(zoomScale: Float): Float =
        clampZoom(zoomScale).coerceAtLeast(DEFAULT_ZOOM)

    /**
     * Computes updated (panX, panY) keeping the two-finger centroid anchored while zooming.
     */
    fun computeFocalPan(
        currentScale: Float,
        newScale: Float,
        currentPanX: Float,
        currentPanY: Float,
        panDeltaX: Float,
        panDeltaY: Float,
        centroidX: Float,
        centroidY: Float,
        viewportWidth: Float,
        viewportHeight: Float,
    ): Pair<Float, Float> {
        val clampedNew = clampZoom(newScale)
        if (!isZoomedIn(clampedNew) || viewportWidth <= 0f || viewportHeight <= 0f) {
            return 0f to 0f
        }
        val oldLayerScale = graphicsLayerScale(currentScale)
        val newLayerScale = graphicsLayerScale(clampedNew)
        val scaleRatio = newLayerScale / oldLayerScale.coerceAtLeast(1f)

        val focalX = centroidX - viewportWidth * 0.5f
        val focalY = centroidY - viewportHeight * 0.5f

        val rawX = (currentPanX - focalX) * scaleRatio + focalX + panDeltaX
        val rawY = (currentPanY - focalY) * scaleRatio + focalY + panDeltaY

        val maxX = (viewportWidth * (newLayerScale - 1f)) * 0.5f
        val maxY = (viewportHeight * (newLayerScale - 1f)) * 0.5f
        return rawX.coerceIn(-maxX, maxX) to rawY.coerceIn(-maxY, maxY)
    }

    /**
     * Splits vertical pan when zoomed in into:
     * - first: clamped new panY within [-maxY, maxY]
     * - second: overflow deltaY that should be dispatched to LazyColumn so users can
     *   continuously scroll across pages while zoomed in.
     */
    fun applyVerticalPanWithOverflow(
        currentPanY: Float,
        deltaY: Float,
        scale: Float,
        viewportHeight: Float,
    ): Pair<Float, Float> {
        val layerScale = graphicsLayerScale(scale)
        if (layerScale <= 1.01f || viewportHeight <= 0f) {
            return 0f to deltaY
        }
        val maxY = (viewportHeight * (layerScale - 1f)) * 0.5f
        val unclamped = currentPanY + deltaY
        val clamped = unclamped.coerceIn(-maxY, maxY)
        val overflow = unclamped - clamped
        return clamped to overflow
    }

    fun nextDoubleTapZoom(currentZoom: Float): Float = when {
        currentZoom < 0.95f -> DEFAULT_ZOOM
        currentZoom > 1.15f -> DEFAULT_ZOOM
        else -> 2.0f
    }

    fun stepZoomOut(currentZoom: Float): Float {
        val step = if (currentZoom <= 1.01f) 0.15f else 0.25f
        val candidate = clampZoom(currentZoom - step)
        return if (abs(candidate - DEFAULT_ZOOM) < 0.04f) DEFAULT_ZOOM else candidate
    }

    fun stepZoomIn(currentZoom: Float): Float {
        val step = if (currentZoom < 0.99f) 0.15f else 0.25f
        val candidate = clampZoom(currentZoom + step)
        return if (abs(candidate - DEFAULT_ZOOM) < 0.04f) DEFAULT_ZOOM else candidate
    }

    /**
     * Computes crisp render width in pixels for the visible PDF page based on settled zoom.
     */
    fun targetRenderWidthPx(zoomScale: Float, baseWidthPx: Int = 1120): Int {
        val clamped = clampZoom(zoomScale)
        return when {
            clamped <= 1.20f -> baseWidthPx
            clamped <= 2.10f -> 1720
            else -> 2240
        }
    }
}
