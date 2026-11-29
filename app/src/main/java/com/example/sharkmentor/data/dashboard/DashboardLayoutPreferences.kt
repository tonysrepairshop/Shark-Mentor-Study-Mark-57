package com.example.sharkmentor.data.dashboard

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.max
import kotlin.math.min

/**
 * Tactile background canvas texture for the Study Board ("Çalışma Tahtası").
 */
enum class DashboardBoardSurface(val id: String, val label: String) {
    DOT_GRID("dot_grid", "Noktalı"),
    LINE_GRID("line_grid", "Izgara"),
    CLEAN("clean", "Düz");

    companion object {
        fun fromId(raw: String?): DashboardBoardSurface =
            entries.firstOrNull { it.id.equals(raw?.trim(), ignoreCase = true) } ?: DOT_GRID
    }
}

/**
 * Rich widget catalog available on the Blynk / Arduino Cloud style 2D Study Board (`Panel`).
 * Widgets with [requiresCoachingMode] == true are strictly hidden whenever Coaching Path is OFF.
 */
enum class DashboardWidgetType(
    val id: String,
    val title: String,
    val description: String,
    val defaultSize: DashboardWidgetSize,
    val defaultEnabled: Boolean = true,
    val requiresCoachingMode: Boolean = false
) {
    HERO_FOCUS(
        id = "hero_focus",
        title = "Odak Özeti & Seri",
        description = "Karşılama, günlük odak halkası ve Su Serisi",
        defaultSize = DashboardWidgetSize.CARD_2X2,
        defaultEnabled = true
    ),
    COACHING_ROADMAP(
        id = "coaching_roadmap",
        title = "Koçluk Yol Haritası",
        description = "Duolingo tarzı Koçluk Yolu, hedef ilerlemesi ve tek dokunuş geçiş",
        defaultSize = DashboardWidgetSize.STRIP_2X1,
        defaultEnabled = true,
        requiresCoachingMode = true
    ),
    LIVE_TIMER(
        id = "live_timer",
        title = "Canlı Kronometre & Sayaç",
        description = "Tahta üzerinden ders seçerek Kronometre, Pomodoro veya 90 dk başlat",
        defaultSize = DashboardWidgetSize.CARD_2X2,
        defaultEnabled = true
    ),
    ERROR_BANK(
        id = "error_bank",
        title = "Hata Bankası (1-3-7)",
        description = "1-3-7 tekrar vakti gelen sorular ve tek dokunuş hızlı antrenman",
        defaultSize = DashboardWidgetSize.TALL_1X2,
        defaultEnabled = true
    ),
    STUDIO_NOTES(
        id = "studio_notes",
        title = "Stüdyo (PDF & El Yazısı)",
        description = "Son notlar, kement AI ve el yazısı dönüştürme",
        defaultSize = DashboardWidgetSize.TALL_1X2,
        defaultEnabled = true
    ),
    LIBRARY_BOOKS(
        id = "library_books",
        title = "Kütüphane & Video Kamp",
        description = "Son videosu izlenen kitap ve doğrudan video oynatıcı başlatma",
        defaultSize = DashboardWidgetSize.MINI_1X1,
        defaultEnabled = true
    ),
    TODAY_PLAN(
        id = "today_plan",
        title = "Günün Planı & Net",
        description = "Sıradaki etüt bloğu veya TYT/AYT net projeksiyonu",
        defaultSize = DashboardWidgetSize.MINI_1X1,
        defaultEnabled = true
    ),
    NEXT_COACHING_TASK(
        id = "next_coaching_task",
        title = "Sıradaki Koçluk Görevi",
        description = "Günün sıradaki görevini gör ve tek dokunuşla odak seansını başlat",
        defaultSize = DashboardWidgetSize.CARD_2X2,
        defaultEnabled = true,
        requiresCoachingMode = true
    ),
    STICKY_NOTE(
        id = "sticky_note",
        title = "Yapışkan Tahta Notu",
        description = "Çalışma tahtana sabitleyebileceğin düzenlenebilir hızlı not",
        defaultSize = DashboardWidgetSize.STRIP_2X1,
        defaultEnabled = true
    ),
    SHARK_AI(
        id = "shark_ai",
        title = "Shark AI Komuta",
        description = "Grafikli çözüm (/detayli), Simülasyon Lab ve Plan Kur",
        defaultSize = DashboardWidgetSize.CARD_2X2,
        defaultEnabled = true
    ),
    QUICK_TOOLS(
        id = "quick_tools",
        title = "Hızlı Araçlar & Katalog",
        description = "Analiz, Lig, PACE/KEEP, Zen Odası ve Tümünü Gör kataloğu",
        defaultSize = DashboardWidgetSize.STRIP_2X1,
        defaultEnabled = true
    ),
    EXAM_COUNTDOWN(
        id = "exam_countdown",
        title = "Sınav Geri Sayım",
        description = "Hedef sınavına kalan süre ve geri sayım ayarları",
        defaultSize = DashboardWidgetSize.MINI_1X1,
        defaultEnabled = false
    ),
    WEATHER_AMBIENCE(
        id = "weather_ambience",
        title = "Hava & Ambiyans",
        description = "Canlı hava durumu ve tek dokunuş yağmur/kafe odak sesi",
        defaultSize = DashboardWidgetSize.MINI_1X1,
        defaultEnabled = false
    ),
    SHARK_LEAGUE(
        id = "shark_league",
        title = "Shark Ligi & Gruplar",
        description = "Haftalık sıralama, çalışma grupları ve arkadaş yarışı",
        defaultSize = DashboardWidgetSize.MINI_1X1,
        defaultEnabled = false
    ),
    PACE_KEEP(
        id = "pace_keep",
        title = "PACE / KEEP Hız Sayacı",
        description = "Soru başına süre takibi ve deneme hız antrenmanı",
        defaultSize = DashboardWidgetSize.MINI_1X1,
        defaultEnabled = false
    ),
    COMMUNITY_DISCOVER(
        id = "community_discover",
        title = "Keşfet",
        description = "Herkese açık notlar, PDF'ler, kartlar ve simülasyonlar; yıldızla puan/token/❄️ kazan",
        defaultSize = DashboardWidgetSize.MINI_1X1,
        defaultEnabled = false
    ),
    MUSIC_PLAYER(
        id = "music_player",
        title = "Müzik Çalar & Ambiyans",
        description = "Tüm müzik çalar özellikleri: kapak, kontrol, plak/kaset skin, kuyruk ve Zen odak sesleri",
        defaultSize = DashboardWidgetSize.CARD_2X2,
        defaultEnabled = false
    ),
    MOTIVATION_QUOTE(
        id = "motivation_quote",
        title = "Motivasyon Sözü",
        description = "Günlük & AI destekli motivasyon sözü kutusu, konu seçici ve Shark AI kısayolu",
        defaultSize = DashboardWidgetSize.STRIP_2X1,
        defaultEnabled = false
    ),
    TODAY_CALENDAR(
        id = "today_calendar",
        title = "Bugün & Takvim",
        description = "Cihaz takvimindeki sıradaki iş ve tek dokunuşla günün detaylı takvimi",
        defaultSize = DashboardWidgetSize.STRIP_2X1,
        defaultEnabled = true
    );

    companion object {
        fun fromId(raw: String?): DashboardWidgetType? =
            entries.firstOrNull { it.id.equals(raw?.trim(), ignoreCase = true) }
    }
}

/**
 * Pure JVM-testable responsive rendering tier so widgets adapt gracefully from true 1×1 micro tiles
 * up to full 4×5 / 6×5 expanded panels without ever clipping text, squashing shapes, or breaking controls.
 */
enum class WidgetLayoutTier {
    MICRO_1X1,
    NARROW_TALL,
    SLIM_STRIP,
    COMPACT_2X2,
    EXPANDED;

    companion object {
        fun resolve(
            colSpan: Int,
            rowSpan: Int,
            widthDp: Float,
            heightDp: Float
        ): WidgetLayoutTier {
            val narrow = colSpan <= 1 || widthDp < 126f
            val short = rowSpan <= 1 || heightDp < 118f
            return when {
                narrow && short -> MICRO_1X1
                narrow -> NARROW_TALL
                short -> SLIM_STRIP
                widthDp < 245f -> COMPACT_2X2
                else -> EXPANDED
            }
        }
    }
}

/**
 * Semantic widget presets mapped onto the 4-column phone / 6-column tablet Blynk 2D grid.
 * Note: Individual widgets can be freely dragged down to true 1×1 (`colSpan=1, rowSpan=1`) up to `gridCols×5`.
 */
enum class DashboardWidgetSize(
    val shortLabel: String,
    val label: String,
    val isHalfWidth: Boolean,
    val minHeightDp: Int,
    val defaultColSpan: Int,
    val defaultRowSpan: Int
) {
    MINI_1X1("1×1", "Mini Kare", isHalfWidth = true, minHeightDp = 86, defaultColSpan = 2, defaultRowSpan = 2),
    TALL_1X2("1×2", "Uzun Sütun", isHalfWidth = true, minHeightDp = 176, defaultColSpan = 2, defaultRowSpan = 3),
    STRIP_2X1("2×1", "İnce Şerit", isHalfWidth = false, minHeightDp = 86, defaultColSpan = 4, defaultRowSpan = 1),
    CARD_2X2("2×2", "Standart", isHalfWidth = false, minHeightDp = 176, defaultColSpan = 4, defaultRowSpan = 2),
    WIDE_2X3("2×3", "Geniş Vitrin", isHalfWidth = false, minHeightDp = 266, defaultColSpan = 4, defaultRowSpan = 3);

    fun next(): DashboardWidgetSize = when (this) {
        MINI_1X1 -> TALL_1X2
        TALL_1X2 -> STRIP_2X1
        STRIP_2X1 -> CARD_2X2
        CARD_2X2 -> WIDE_2X3
        WIDE_2X3 -> MINI_1X1
    }

    companion object {
        fun fromName(raw: String?): DashboardWidgetSize? {
            val cleaned = raw?.trim()?.uppercase() ?: return null
            return when (cleaned) {
                "SMALL" -> MINI_1X1
                "MEDIUM" -> CARD_2X2
                "LARGE" -> WIDE_2X3
                else -> entries.firstOrNull { it.name == cleaned }
            }
        }

        fun fromGridSpan(colSpan: Int, rowSpan: Int, gridCols: Int = 4): DashboardWidgetSize {
            val isHalf = colSpan <= (gridCols / 2)
            return when {
                isHalf && rowSpan <= 2 -> MINI_1X1
                isHalf -> TALL_1X2
                rowSpan <= 1 -> STRIP_2X1
                rowSpan == 2 -> CARD_2X2
                else -> WIDE_2X3
            }
        }
    }
}

data class DashboardWidgetPlacement(
    val type: DashboardWidgetType,
    val size: DashboardWidgetSize = type.defaultSize,
    val enabled: Boolean = type.defaultEnabled,
    val gridX: Int = 0,
    val gridY: Int = 0,
    val colSpan: Int = size.defaultColSpan,
    val rowSpan: Int = size.defaultRowSpan
)

/**
 * Pure JVM-testable Blynk / Arduino IoT Cloud style 2D Grid Layout Solver:
 * - Supports true 1×1 micro tiles all the way up to `gridCols × 5` full panels.
 * - Zero overlaps guaranteed after any add, drag-move, or corner drag-resize.
 * - Deterministic spring push-down when dropping/resizing over another widget.
 */
object GridBoardLayoutEngine {

    const val DEFAULT_GRID_COLS = 4
    const val MIN_COL_SPAN = 1
    const val MIN_ROW_SPAN = 1
    const val MAX_ROW_SPAN = 5

    fun rectsOverlap(
        ax: Int, ay: Int, aw: Int, ah: Int,
        bx: Int, by: Int, bw: Int, bh: Int
    ): Boolean {
        return ax < bx + bw && ax + aw > bx && ay < by + bh && ay + ah > by
    }

    fun overlaps(a: DashboardWidgetPlacement, b: DashboardWidgetPlacement): Boolean =
        rectsOverlap(a.gridX, a.gridY, a.colSpan, a.rowSpan, b.gridX, b.gridY, b.colSpan, b.rowSpan)

    fun clampSpan(colSpan: Int, rowSpan: Int, gridCols: Int = DEFAULT_GRID_COLS): Pair<Int, Int> {
        val safeCols = gridCols.coerceAtLeast(MIN_COL_SPAN)
        val clampedCol = colSpan.coerceIn(MIN_COL_SPAN, safeCols)
        val clampedRow = rowSpan.coerceIn(MIN_ROW_SPAN, MAX_ROW_SPAN)
        return clampedCol to clampedRow
    }

    fun findNextFreeSpot(
        occupied: List<DashboardWidgetPlacement>,
        colSpan: Int,
        rowSpan: Int,
        gridCols: Int = DEFAULT_GRID_COLS
    ): Pair<Int, Int> {
        val (w, h) = clampSpan(colSpan, rowSpan, gridCols)
        val maxX = (gridCols - w).coerceAtLeast(0)
        var y = 0
        while (y < 200) {
            for (x in 0..maxX) {
                val collides = occupied.any { o ->
                    rectsOverlap(x, y, w, h, o.gridX, o.gridY, o.colSpan, o.rowSpan)
                }
                if (!collides) return x to y
            }
            y++
        }
        val bottomY = occupied.maxOfOrNull { it.gridY + it.rowSpan } ?: 0
        return 0 to bottomY
    }

    /**
     * Resolves all overlaps among enabled widgets deterministically while pinning [anchorType]
     * at its exact requested `(gridX, gridY, colSpan, rowSpan)` position.
     */
    fun resolveCollisions(
        allPlacements: List<DashboardWidgetPlacement>,
        anchorType: DashboardWidgetType? = null,
        gridCols: Int = DEFAULT_GRID_COLS
    ): List<DashboardWidgetPlacement> {
        val safeCols = gridCols.coerceAtLeast(MIN_COL_SPAN)
        val disabled = allPlacements.filter { !it.enabled }
        val enabledRaw = allPlacements.filter { it.enabled }.map { p ->
            val (w, h) = clampSpan(p.colSpan, p.rowSpan, safeCols)
            val x = p.gridX.coerceIn(0, (safeCols - w).coerceAtLeast(0))
            val y = p.gridY.coerceAtLeast(0)
            p.copy(
                gridX = x,
                gridY = y,
                colSpan = w,
                rowSpan = h,
                size = DashboardWidgetSize.fromGridSpan(w, h, safeCols)
            )
        }

        val placed = mutableListOf<DashboardWidgetPlacement>()
        val anchor = anchorType?.let { t -> enabledRaw.firstOrNull { it.type == t } }
        if (anchor != null) {
            placed.add(anchor)
        }

        val others = enabledRaw
            .filter { it.type != anchorType }
            .sortedWith(compareBy<DashboardWidgetPlacement> { it.gridY }.thenBy { it.gridX })

        for (candidate in others) {
            var cur = candidate
            var guard = 0
            while (guard < 200) {
                val blocker = placed.firstOrNull { overlaps(cur, it) } ?: break
                cur = cur.copy(gridY = blocker.gridY + blocker.rowSpan)
                guard++
            }
            placed.add(cur)
        }

        val resolvedByType = (placed + disabled).associateBy { it.type }
        return allPlacements.map { resolvedByType[it.type] ?: it }
    }

    /**
     * Packs an unpositioned list of placements onto a clean non-overlapping 2D grid.
     */
    fun autoPack(
        placements: List<DashboardWidgetPlacement>,
        gridCols: Int = DEFAULT_GRID_COLS
    ): List<DashboardWidgetPlacement> {
        val safeCols = gridCols.coerceAtLeast(MIN_COL_SPAN)
        val occupied = mutableListOf<DashboardWidgetPlacement>()
        return placements.map { p ->
            val (w, h) = clampSpan(p.colSpan, p.rowSpan, safeCols)
            if (!p.enabled) {
                p.copy(colSpan = w, rowSpan = h, size = DashboardWidgetSize.fromGridSpan(w, h, safeCols))
            } else {
                val (fx, fy) = findNextFreeSpot(occupied, w, h, safeCols)
                val placed = p.copy(
                    gridX = fx,
                    gridY = fy,
                    colSpan = w,
                    rowSpan = h,
                    size = DashboardWidgetSize.fromGridSpan(w, h, safeCols)
                )
                occupied.add(placed)
                placed
            }
        }
    }

    fun moveWidget(
        placements: List<DashboardWidgetPlacement>,
        type: DashboardWidgetType,
        targetX: Int,
        targetY: Int,
        gridCols: Int = DEFAULT_GRID_COLS
    ): List<DashboardWidgetPlacement> {
        val safeCols = gridCols.coerceAtLeast(MIN_COL_SPAN)
        val updated = placements.map { p ->
            if (p.type == type) {
                val (w, h) = clampSpan(p.colSpan, p.rowSpan, safeCols)
                p.copy(
                    enabled = true,
                    gridX = targetX.coerceIn(0, (safeCols - w).coerceAtLeast(0)),
                    gridY = targetY.coerceAtLeast(0),
                    colSpan = w,
                    rowSpan = h
                )
            } else p
        }
        return resolveCollisions(updated, anchorType = type, gridCols = safeCols)
    }

    fun resizeWidget(
        placements: List<DashboardWidgetPlacement>,
        type: DashboardWidgetType,
        newColSpan: Int,
        newRowSpan: Int,
        gridCols: Int = DEFAULT_GRID_COLS
    ): List<DashboardWidgetPlacement> {
        val safeCols = gridCols.coerceAtLeast(MIN_COL_SPAN)
        val (w, h) = clampSpan(newColSpan, newRowSpan, safeCols)
        val updated = placements.map { p ->
            if (p.type == type) {
                val clampedX = p.gridX.coerceIn(0, (safeCols - w).coerceAtLeast(0))
                p.copy(
                    gridX = clampedX,
                    colSpan = w,
                    rowSpan = h,
                    size = DashboardWidgetSize.fromGridSpan(w, h, safeCols)
                )
            } else p
        }
        return resolveCollisions(updated, anchorType = type, gridCols = safeCols)
    }

    fun computeTotalGridRows(visible: List<DashboardWidgetPlacement>): Int {
        if (visible.isEmpty()) return 0
        return visible.maxOf { it.gridY + it.rowSpan }.coerceAtLeast(1)
    }
}

data class DashboardLayoutState(
    val placements: List<DashboardWidgetPlacement> = defaultPlacements(),
    val boardSurface: DashboardBoardSurface = DashboardBoardSurface.DOT_GRID,
    val stickyNoteText: String = DEFAULT_STICKY_NOTE
) {
    val visiblePlacements: List<DashboardWidgetPlacement>
        get() = normalizePlacements(placements).filter { it.enabled }

    val hiddenPlacements: List<DashboardWidgetPlacement>
        get() = normalizePlacements(placements).filter { !it.enabled }

    fun visiblePlacementsFor(coachingEnabled: Boolean): List<DashboardWidgetPlacement> =
        visiblePlacements
            .filter { coachingEnabled || !it.type.requiresCoachingMode }
            .sortedWith(compareBy<DashboardWidgetPlacement> { it.gridY }.thenBy { it.gridX })

    fun hiddenPlacementsFor(coachingEnabled: Boolean): List<DashboardWidgetPlacement> =
        hiddenPlacements.filter { coachingEnabled || !it.type.requiresCoachingMode }

    fun toggleWidget(
        type: DashboardWidgetType,
        gridCols: Int = GridBoardLayoutEngine.DEFAULT_GRID_COLS
    ): DashboardLayoutState {
        val norm = normalizePlacements(placements)
        val target = norm.firstOrNull { it.type == type } ?: return copy(placements = norm)
        return if (!target.enabled) {
            val occupied = norm.filter { it.enabled }
            val (w, h) = GridBoardLayoutEngine.clampSpan(target.colSpan, target.rowSpan, gridCols)
            val (fx, fy) = GridBoardLayoutEngine.findNextFreeSpot(occupied, w, h, gridCols)
            val next = norm.map { item ->
                if (item.type == type) {
                    item.copy(enabled = true, gridX = fx, gridY = fy, colSpan = w, rowSpan = h)
                } else item
            }
            copy(placements = GridBoardLayoutEngine.resolveCollisions(next, anchorType = type, gridCols = gridCols))
        } else {
            val next = norm.map { item ->
                if (item.type == type) item.copy(enabled = false) else item
            }
            copy(placements = next)
        }
    }

    fun setSize(
        type: DashboardWidgetType,
        size: DashboardWidgetSize,
        gridCols: Int = GridBoardLayoutEngine.DEFAULT_GRID_COLS
    ): DashboardLayoutState {
        val norm = normalizePlacements(placements)
        val updated = norm.map { item ->
            if (item.type == type) {
                item.copy(
                    size = size,
                    colSpan = size.defaultColSpan.coerceAtMost(gridCols),
                    rowSpan = size.defaultRowSpan
                )
            } else item
        }
        return copy(placements = GridBoardLayoutEngine.resolveCollisions(updated, anchorType = type, gridCols = gridCols))
    }

    fun moveOnGrid(
        type: DashboardWidgetType,
        targetX: Int,
        targetY: Int,
        gridCols: Int = GridBoardLayoutEngine.DEFAULT_GRID_COLS
    ): DashboardLayoutState {
        val norm = normalizePlacements(placements)
        return copy(placements = GridBoardLayoutEngine.moveWidget(norm, type, targetX, targetY, gridCols))
    }

    fun resizeOnGrid(
        type: DashboardWidgetType,
        colSpan: Int,
        rowSpan: Int,
        gridCols: Int = GridBoardLayoutEngine.DEFAULT_GRID_COLS
    ): DashboardLayoutState {
        val norm = normalizePlacements(placements)
        return copy(placements = GridBoardLayoutEngine.resizeWidget(norm, type, colSpan, rowSpan, gridCols))
    }

    fun cycleSize(type: DashboardWidgetType): DashboardLayoutState {
        val cur = normalizePlacements(placements).firstOrNull { it.type == type } ?: return this
        return setSize(type, cur.size.next())
    }

    fun moveUp(type: DashboardWidgetType): DashboardLayoutState {
        val list = normalizePlacements(placements).toMutableList()
        val idx = list.indexOfFirst { it.type == type }
        if (idx <= 0) return copy(placements = list)
        val targetIdx = ((idx - 1) downTo 0).firstOrNull { list[it].enabled == list[idx].enabled } ?: (idx - 1)
        val tmp = list[idx]
        list[idx] = list[targetIdx]
        list[targetIdx] = tmp
        return copy(placements = GridBoardLayoutEngine.autoPack(list))
    }

    fun moveDown(type: DashboardWidgetType): DashboardLayoutState {
        val list = normalizePlacements(placements).toMutableList()
        val idx = list.indexOfFirst { it.type == type }
        if (idx < 0 || idx >= list.lastIndex) return copy(placements = list)
        val targetIdx = ((idx + 1)..list.lastIndex).firstOrNull { list[it].enabled == list[idx].enabled } ?: (idx + 1)
        val tmp = list[idx]
        list[idx] = list[targetIdx]
        list[targetIdx] = tmp
        return copy(placements = GridBoardLayoutEngine.autoPack(list))
    }

    /**
     * Backward-compatible row-packing helper preserved for existing tests and compact layout fallbacks.
     */
    fun buildVisualRows(maxSmallPerRow: Int = 2): List<List<DashboardWidgetPlacement>> {
        val safeCols = maxSmallPerRow.coerceIn(1, 3)
        val rows = mutableListOf<List<DashboardWidgetPlacement>>()
        var halfBuffer = mutableListOf<DashboardWidgetPlacement>()

        fun flushBuffer() {
            if (halfBuffer.isNotEmpty()) {
                rows.add(halfBuffer.toList())
                halfBuffer = mutableListOf()
            }
        }

        for (item in visiblePlacements) {
            if (item.size.isHalfWidth) {
                halfBuffer.add(item)
                if (halfBuffer.size >= safeCols) {
                    flushBuffer()
                }
            } else {
                flushBuffer()
                rows.add(listOf(item))
            }
        }
        flushBuffer()
        return rows
    }

    companion object {
        const val DEFAULT_STICKY_NOTE = "Bugünün ana odağı: Zayıf konudan 1 test + Hata Bankası tekrarı."

        /**
         * Blank Study Board: all widgets start disabled so the student builds their own Blynk-style board.
         */
        fun emptyPlacements(): List<DashboardWidgetPlacement> =
            DashboardWidgetType.entries.map { type ->
                DashboardWidgetPlacement(
                    type = type,
                    size = type.defaultSize,
                    enabled = false,
                    gridX = 0,
                    gridY = 0,
                    colSpan = type.defaultSize.defaultColSpan,
                    rowSpan = type.defaultSize.defaultRowSpan
                )
            }

        /**
         * Curated starter template ("Hazır Şablon Yükle") with non-overlapping 2D grid coordinates.
         */
        fun defaultPlacements(): List<DashboardWidgetPlacement> {
            val base = DashboardWidgetType.entries.map { type ->
                DashboardWidgetPlacement(
                    type = type,
                    size = type.defaultSize,
                    enabled = type.defaultEnabled,
                    colSpan = type.defaultSize.defaultColSpan,
                    rowSpan = type.defaultSize.defaultRowSpan
                )
            }
            return GridBoardLayoutEngine.autoPack(base, GridBoardLayoutEngine.DEFAULT_GRID_COLS)
        }

        fun normalizePlacements(raw: List<DashboardWidgetPlacement>): List<DashboardWidgetPlacement> {
            val seen = LinkedHashSet<DashboardWidgetType>()
            val result = mutableListOf<DashboardWidgetPlacement>()
            for (item in raw) {
                if (seen.add(item.type)) {
                    result.add(item)
                }
            }
            for (type in DashboardWidgetType.entries) {
                if (seen.add(type)) {
                    result.add(
                        DashboardWidgetPlacement(
                            type = type,
                            size = type.defaultSize,
                            enabled = false,
                            colSpan = type.defaultSize.defaultColSpan,
                            rowSpan = type.defaultSize.defaultRowSpan
                        )
                    )
                }
            }
            return result
        }

        fun serialize(state: DashboardLayoutState): String =
            normalizePlacements(state.placements).joinToString(";") { p ->
                "${p.type.id}:${p.size.name}:${if (p.enabled) "1" else "0"}:${p.gridX}:${p.gridY}:${p.colSpan}:${p.rowSpan}"
            }

        fun deserialize(
            raw: String?,
            boardSurfaceRaw: String? = null,
            stickyNote: String? = null,
            emptyWhenBlank: Boolean = false
        ): DashboardLayoutState {
            val surface = DashboardBoardSurface.fromId(boardSurfaceRaw)
            val note = stickyNote ?: DEFAULT_STICKY_NOTE
            if (raw.isNullOrBlank()) {
                return DashboardLayoutState(
                    placements = if (emptyWhenBlank) emptyPlacements() else defaultPlacements(),
                    boardSurface = surface,
                    stickyNoteText = note
                )
            }
            var hasExplicitCoords = false
            val parsed = raw.split(";").mapNotNull { entry ->
                val parts = entry.split(":")
                if (parts.size < 3) return@mapNotNull null
                val type = DashboardWidgetType.fromId(parts[0]) ?: return@mapNotNull null
                val size = DashboardWidgetSize.fromName(parts[1]) ?: type.defaultSize
                val enabled = parts[2] == "1"
                if (parts.size >= 7) {
                    hasExplicitCoords = true
                    val gx = parts[3].toIntOrNull()?.coerceAtLeast(0) ?: 0
                    val gy = parts[4].toIntOrNull()?.coerceAtLeast(0) ?: 0
                    val cs = parts[5].toIntOrNull()?.coerceIn(GridBoardLayoutEngine.MIN_COL_SPAN, 6) ?: size.defaultColSpan
                    val rs = parts[6].toIntOrNull()?.coerceIn(GridBoardLayoutEngine.MIN_ROW_SPAN, GridBoardLayoutEngine.MAX_ROW_SPAN) ?: size.defaultRowSpan
                    DashboardWidgetPlacement(
                        type = type,
                        size = DashboardWidgetSize.fromGridSpan(cs, rs),
                        enabled = enabled,
                        gridX = gx,
                        gridY = gy,
                        colSpan = cs,
                        rowSpan = rs
                    )
                } else {
                    DashboardWidgetPlacement(
                        type = type,
                        size = size,
                        enabled = enabled,
                        colSpan = size.defaultColSpan,
                        rowSpan = size.defaultRowSpan
                    )
                }
            }
            val normalized = normalizePlacements(parsed)
            val finalPlacements = if (hasExplicitCoords) {
                GridBoardLayoutEngine.resolveCollisions(normalized)
            } else {
                GridBoardLayoutEngine.autoPack(normalized)
            }
            return DashboardLayoutState(
                placements = finalPlacements,
                boardSurface = surface,
                stickyNoteText = note
            )
        }
    }
}

class DashboardLayoutPreferences private constructor(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    // Mark 83+: Fresh Blynk-style Study Board starts BLANK so the student adds widgets they want.
    private val _layout = MutableStateFlow(
        DashboardLayoutState.deserialize(
            raw = prefs.getString(KEY_LAYOUT_V2, null),
            boardSurfaceRaw = prefs.getString(KEY_BOARD_SURFACE, null),
            stickyNote = prefs.getString(KEY_STICKY_NOTE, null),
            emptyWhenBlank = true
        )
    )
    val layout: StateFlow<DashboardLayoutState> = _layout.asStateFlow()

    private fun save(next: DashboardLayoutState) {
        val normalized = next.copy(
            placements = DashboardLayoutState.normalizePlacements(next.placements)
        )
        prefs.edit()
            .putString(KEY_LAYOUT_V2, DashboardLayoutState.serialize(normalized))
            .putString(KEY_BOARD_SURFACE, normalized.boardSurface.id)
            .putString(KEY_STICKY_NOTE, normalized.stickyNoteText)
            .apply()
        _layout.value = normalized
    }

    fun toggleWidget(type: DashboardWidgetType, gridCols: Int = GridBoardLayoutEngine.DEFAULT_GRID_COLS) =
        save(_layout.value.toggleWidget(type, gridCols))

    fun setWidgetSize(
        type: DashboardWidgetType,
        size: DashboardWidgetSize,
        gridCols: Int = GridBoardLayoutEngine.DEFAULT_GRID_COLS
    ) = save(_layout.value.setSize(type, size, gridCols))

    fun moveWidgetOnGrid(
        type: DashboardWidgetType,
        targetX: Int,
        targetY: Int,
        gridCols: Int = GridBoardLayoutEngine.DEFAULT_GRID_COLS
    ) = save(_layout.value.moveOnGrid(type, targetX, targetY, gridCols))

    fun resizeWidgetOnGrid(
        type: DashboardWidgetType,
        colSpan: Int,
        rowSpan: Int,
        gridCols: Int = GridBoardLayoutEngine.DEFAULT_GRID_COLS
    ) = save(_layout.value.resizeOnGrid(type, colSpan, rowSpan, gridCols))

    fun cycleWidgetSize(type: DashboardWidgetType) = save(_layout.value.cycleSize(type))
    fun moveWidgetUp(type: DashboardWidgetType) = save(_layout.value.moveUp(type))
    fun moveWidgetDown(type: DashboardWidgetType) = save(_layout.value.moveDown(type))
    fun setBoardSurface(surface: DashboardBoardSurface) = save(_layout.value.copy(boardSurface = surface))
    fun setStickyNoteText(text: String) = save(_layout.value.copy(stickyNoteText = text.take(280)))

    fun clearBoard() = save(
        DashboardLayoutState(
            placements = DashboardLayoutState.emptyPlacements(),
            boardSurface = _layout.value.boardSurface,
            stickyNoteText = _layout.value.stickyNoteText
        )
    )

    fun loadStarterTemplate() = save(
        DashboardLayoutState(
            placements = DashboardLayoutState.defaultPlacements(),
            boardSurface = _layout.value.boardSurface,
            stickyNoteText = _layout.value.stickyNoteText
        )
    )

    fun resetToDefault() = clearBoard()

    companion object {
        private const val PREFS_NAME = "shark_dashboard_layout_v1"
        private const val KEY_LAYOUT_V2 = "dashboard_layout_blynk_v2"
        private const val KEY_BOARD_SURFACE = "dashboard_board_surface"
        private const val KEY_STICKY_NOTE = "dashboard_sticky_note"

        @Volatile
        private var INSTANCE: DashboardLayoutPreferences? = null

        fun getInstance(context: Context): DashboardLayoutPreferences {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: DashboardLayoutPreferences(context.applicationContext).also { INSTANCE = it }
            }
        }
    }
}
