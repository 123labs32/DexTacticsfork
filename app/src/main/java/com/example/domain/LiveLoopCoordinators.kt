package com.example.domain

import kotlin.math.PI
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * One-shot navigation request emitted by the Dex Locator when jumping to a specific habitat tile.
 */
data class PendingHabitatFocus(
    val regionId: String,
    val tileX: Int,
    val tileY: Int,
    val method: EncounterMethod,
    val window: DayWindow,
    val serial: Long
)

/**
 * Badge metadata attached to an active Gym Leader battle launched from an Atlas dossier.
 */
data class PendingGymBadge(
    val badgeId: String,
    val title: String,
    val type: PokeType,
    val leaderName: String,
    val regionName: String
)

/**
 * Resolved outcome computed once when a battle finishes.
 */
data class RecordedBattleOutcome(
    val won: Boolean,
    val opponentKos: Int,
    val unlockedBadge: PendingGymBadge?
)

/**
 * Pure Kotlin once-per-match guard ensuring W/L stats, KO deltas, and Gym badge unlocks
 * commit at most once per completed battle even across recompositions or tab switches.
 */
class MatchOutcomeTracker {
    private var currentMatchSerial: Long = 0L
    private var lastCommittedSerial: Long = -1L
    var activeGymBadge: PendingGymBadge? = null
        private set

    fun armGymBadge(badge: PendingGymBadge?) {
        activeGymBadge = badge
    }

    fun clearGymBadge() {
        activeGymBadge = null
    }

    fun onMatchStarted() {
        currentMatchSerial++
    }

    fun recordIfFirstCompletion(
        winner: BattleSideId?,
        opponentRoster: List<BattleUnit>
    ): RecordedBattleOutcome? {
        if (winner == null || lastCommittedSerial == currentMatchSerial) return null
        lastCommittedSerial = currentMatchSerial
        val won = (winner == BattleSideId.SIDE_A)
        val kos = opponentRoster.count { it.currentHp <= 0 }
        val unlocked = if (won) activeGymBadge else null
        if (unlocked != null) {
            activeGymBadge = null
        }
        return RecordedBattleOutcome(
            won = won,
            opponentKos = kos,
            unlockedBadge = unlocked
        )
    }
}

/**
 * Pure Kotlin deduplicating tracker for witnessed seasonal migration routes.
 */
class MigrationSightingTracker {
    private val seenIds = HashSet<String>()

    /** Returns true only the first time [arcId] is inspected in this session. */
    fun markSeen(arcId: String): Boolean {
        if (arcId.isBlank()) return false
        return seenIds.add(arcId)
    }

    fun count(): Int = seenIds.size
}

/**
 * Result of a screen-space hit-test against visible migration arcs and endemic stamp pins.
 */
sealed interface GlobeOverlayHit {
    data class MigrationHit(val arc: MigrationArc) : GlobeOverlayHit
    data class EndemicHit(val pin: EndemicStampPin) : GlobeOverlayHit
}

/**
 * Pure Kotlin screen-space proximity hit-tester for the 3D pixel globe migration overlay.
 */
object GlobeOverlayHitTester {

    fun findHit(
        tapX: Float,
        tapY: Float,
        snapshot: MigrationRouteSnapshot?,
        yawRad: Float,
        pitchRad: Float,
        radiusPx: Float,
        centerX: Float,
        centerY: Float,
        arcPhase: Float,
        reducedMotion: Boolean,
        hitRadiusPx: Float = 36f
    ): GlobeOverlayHit? {
        if (snapshot == null) return null
        val maxDistSq = hitRadiusPx * hitRadiusPx
        var bestDistSq = maxDistSq
        var bestHit: GlobeOverlayHit? = null

        // Check square endemic stamp pins first (offset matches PlanetGlobeOverview rendering)
        for (pin in snapshot.endemicPins) {
            val proj = PlanetAtlasEngine.projectPoint(
                pin.coord.latDeg, pin.coord.lonDeg, yawRad, pitchRad, radiusPx, centerX, centerY
            )
            if (!proj.visible) continue
            val sx = proj.x + 11f
            val sy = proj.y - 2f
            val dx = tapX - sx
            val dy = tapY - sy
            val dSq = dx * dx + dy * dy
            if (dSq <= bestDistSq) {
                bestDistSq = dSq
                bestHit = GlobeOverlayHit.EndemicHit(pin)
            }
        }

        // Check migration arc pulse head and every other waypoint along visible arches
        for (arc in snapshot.arcs) {
            val pts = arc.waypoints
            if (pts.isEmpty()) continue
            val pulseIdx = if (reducedMotion) pts.size / 2 else ((arcPhase * pts.size).toInt()) % pts.size
            val denom = (pts.size - 1).coerceAtLeast(1)
            for (idx in pts.indices) {
                if (idx != pulseIdx && (idx and 1) != 0) continue
                val coord = pts[idx]
                val alt = 1.0f + sin((idx.toFloat() / denom) * PI.toFloat()) * 0.10f
                val proj = PlanetAtlasEngine.projectPoint(
                    coord.latDeg, coord.lonDeg, yawRad, pitchRad, radiusPx, centerX, centerY, altitudeScale = alt
                )
                if (!proj.visible) continue
                val dx = tapX - proj.x
                val dy = tapY - proj.y
                val dSq = dx * dx + dy * dy
                // Slight priority bonus for the live pulse head marker
                val weighted = if (idx == pulseIdx) dSq * 0.8f else dSq
                if (dSq <= maxDistSq && weighted <= bestDistSq) {
                    bestDistSq = weighted
                    bestHit = GlobeOverlayHit.MigrationHit(arc)
                }
            }
        }
        return bestHit
    }

    fun distance(x0: Float, y0: Float, x1: Float, y1: Float): Float {
        val dx = x1 - x0
        val dy = y1 - y0
        return sqrt(dx * dx + dy * dy)
    }
}
