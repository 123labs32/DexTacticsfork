package com.example.domain

/**
 * Pure Kotlin (zero Android imports) camera math for the Atlas map viewport.
 * Keeps pinch-to-zoom locked to the exact center-relative focal point under the user's fingers
 * and shares identical pan clamping between gesture transforms and focusTile jumps.
 */
object AtlasCameraMath {
    const val MIN_ZOOM = 1.0f
    const val MAX_ZOOM = 9.0f

    data class CameraTransform(val scale: Float, val panX: Float, val panY: Float)

    fun clampZoom(rawScale: Float): Float =
        if (rawScale.isNaN() || rawScale.isInfinite()) MIN_ZOOM else rawScale.coerceIn(MIN_ZOOM, MAX_ZOOM)

    /**
     * Maximum allowed pan offset from viewport center at [targetScale].
     * At 1× fit zoom, keeps the region cleanly centered (zero drift into empty sea).
     * When zoomed in, keeps edge towns reachable while blocking off-screen void jumps.
     */
    fun maxPan(baseDrawSize: Float, viewSize: Float, targetScale: Float): Float {
        if (targetScale <= 1.001f || baseDrawSize <= 0f || viewSize <= 0f) return 0f
        val overflow = ((baseDrawSize * targetScale - viewSize) * 0.5f).coerceAtLeast(0f)
        val edgeMargin = viewSize * 0.14f
        return overflow + edgeMargin
    }

    fun clampPan(
        panX: Float,
        panY: Float,
        baseDrawW: Float,
        baseDrawH: Float,
        viewW: Float,
        viewH: Float,
        targetScale: Float
    ): Pair<Float, Float> {
        val mx = maxPan(baseDrawW, viewW, targetScale)
        val my = maxPan(baseDrawH, viewH, targetScale)
        val sx = if (panX.isNaN() || panX.isInfinite()) 0f else panX.coerceIn(-mx, mx)
        val sy = if (panY.isNaN() || panY.isInfinite()) 0f else panY.coerceIn(-my, my)
        return sx to sy
    }

    /**
     * Computes the new clamped camera transform for a pinch/pan gesture.
     * Converts raw screen [centroidX]/[centroidY] to viewport-center-relative focal coordinates
     * so the exact map tile under the user's fingers remains pinned while zooming.
     */
    fun applyPinchPan(
        curScale: Float,
        curPanX: Float,
        curPanY: Float,
        centroidX: Float,
        centroidY: Float,
        gesturePanX: Float,
        gesturePanY: Float,
        zoomChange: Float,
        baseDrawW: Float,
        baseDrawH: Float,
        viewW: Float,
        viewH: Float
    ): CameraTransform {
        val safeCur = clampZoom(curScale)
        val newScale = clampZoom(safeCur * zoomChange)
        val appliedZoom = newScale / safeCur
        val focalX = centroidX - viewW * 0.5f
        val focalY = centroidY - viewH * 0.5f
        val rawX = (curPanX - focalX) * appliedZoom + focalX + gesturePanX
        val rawY = (curPanY - focalY) * appliedZoom + focalY + gesturePanY
        val (clampedX, clampedY) = clampPan(rawX, rawY, baseDrawW, baseDrawH, viewW, viewH, newScale)
        return CameraTransform(newScale, clampedX, clampedY)
    }

    /**
     * Computes a clamped camera transform that centers tile ([tileX], [tileY]) inside the viewport.
     */
    fun focusTileTransform(
        tileX: Int,
        tileY: Int,
        regionWidth: Int,
        regionHeight: Int,
        targetScale: Float,
        baseDrawW: Float,
        baseDrawH: Float,
        viewW: Float,
        viewH: Float
    ): CameraTransform {
        val safeW = regionWidth.coerceAtLeast(1)
        val safeH = regionHeight.coerceAtLeast(1)
        val tx = tileX.coerceIn(0, safeW - 1)
        val ty = tileY.coerceIn(0, safeH - 1)
        val newScale = clampZoom(targetScale)
        val rawX = -((tx + 0.5f) / safeW - 0.5f) * baseDrawW * newScale
        val rawY = -((ty + 0.5f) / safeH - 0.5f) * baseDrawH * newScale
        val (clampedX, clampedY) = clampPan(rawX, rawY, baseDrawW, baseDrawH, viewW, viewH, newScale)
        return CameraTransform(newScale, clampedX, clampedY)
    }
}
