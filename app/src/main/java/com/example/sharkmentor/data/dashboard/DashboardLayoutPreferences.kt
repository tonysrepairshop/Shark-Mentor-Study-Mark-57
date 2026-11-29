package com.example.sharkmentor.data.dashboard

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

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
 * Rich widget catalog available on the Mark 79 Study Board Dashboard (`Panel`).
 */
enum class DashboardWidgetType(
    val id: String,
    val title: String,
    val description: String,
    val defaultSize: DashboardWidgetSize,
    val defaultEnabled: Boolean = true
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
        defaultEnabled = true
    ),
    LIVE_TIMER(
        id = "live_timer",
        title = "Canlı Kronometre & Sayaç",
        description = "Tahta üzerinden doğrudan Kronometre, Pomodoro veya 90 dk başlat",
        defaultSize = DashboardWidgetSize.CARD_2X2,
        defaultEnabled = true
    ),
    ERROR_BANK(
        id = "error_bank",
        title = "Hata Bankası (FSRS)",
        description = "Unutma eğrisi tekrar sayısı ve tek dokunuş hızlı antrenman",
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
        title = "Kütüphane & Kitaplar",
        description = "Aktif kitabın ilerleme çubuğu ve konu koçu",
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
    );

    companion object {
        fun fromId(raw: String?): DashboardWidgetType? =
            entries.firstOrNull { it.id.equals(raw?.trim(), ignoreCase = true) }
    }
}

/**
 * 5-step precision Study Board widget footprints (Width × Height):
 * - [MINI_1X1]: Half-width compact tile (2 per row on phones, 3 on wide screens)
 * - [TALL_1X2]: Half-width tall tile with extra detail & quick actions
 * - [STRIP_2X1]: Full-width sleek compact horizontal bar
 * - [CARD_2X2]: Full-width balanced bento card
 * - [WIDE_2X3]: Full-width expanded showcase card
 */
enum class DashboardWidgetSize(
    val shortLabel: String,
    val label: String,
    val isHalfWidth: Boolean,
    val minHeightDp: Int
) {
    MINI_1X1("1×1", "Mini Kare", isHalfWidth = true, minHeightDp = 116),
    TALL_1X2("1×2", "Uzun Sütun", isHalfWidth = true, minHeightDp = 176),
    STRIP_2X1("2×1", "İnce Şerit", isHalfWidth = false, minHeightDp = 68),
    CARD_2X2("2×2", "Standart", isHalfWidth = false, minHeightDp = 136),
    WIDE_2X3("2×3", "Geniş Vitrin", isHalfWidth = false, minHeightDp = 200);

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
                // Backward-compatibility migration from Mark 77/78 3-step sizes
                "SMALL" -> MINI_1X1
                "MEDIUM" -> CARD_2X2
                "LARGE" -> WIDE_2X3
                else -> entries.firstOrNull { it.name == cleaned }
            }
        }
    }
}

data class DashboardWidgetPlacement(
    val type: DashboardWidgetType,
    val size: DashboardWidgetSize = type.defaultSize,
    val enabled: Boolean = type.defaultEnabled
)

data class DashboardLayoutState(
    val placements: List<DashboardWidgetPlacement> = defaultPlacements(),
    val boardSurface: DashboardBoardSurface = DashboardBoardSurface.DOT_GRID,
    val stickyNoteText: String = DEFAULT_STICKY_NOTE
) {
    val visiblePlacements: List<DashboardWidgetPlacement>
        get() = normalizePlacements(placements).filter { it.enabled }

    val hiddenPlacements: List<DashboardWidgetPlacement>
        get() = normalizePlacements(placements).filter { !it.enabled }

    fun toggleWidget(type: DashboardWidgetType): DashboardLayoutState {
        val next = normalizePlacements(placements).map { item ->
            if (item.type == type) item.copy(enabled = !item.enabled) else item
        }
        return copy(placements = next)
    }

    fun setSize(type: DashboardWidgetType, size: DashboardWidgetSize): DashboardLayoutState {
        val next = normalizePlacements(placements).map { item ->
            if (item.type == type) item.copy(size = size) else item
        }
        return copy(placements = next)
    }

    fun cycleSize(type: DashboardWidgetType): DashboardLayoutState {
        val next = normalizePlacements(placements).map { item ->
            if (item.type == type) item.copy(size = item.size.next()) else item
        }
        return copy(placements = next)
    }

    fun moveUp(type: DashboardWidgetType): DashboardLayoutState {
        val list = normalizePlacements(placements).toMutableList()
        val idx = list.indexOfFirst { it.type == type }
        if (idx <= 0) return copy(placements = list)
        val targetIdx = ((idx - 1) downTo 0).firstOrNull { list[it].enabled == list[idx].enabled } ?: (idx - 1)
        val tmp = list[idx]
        list[idx] = list[targetIdx]
        list[targetIdx] = tmp
        return copy(placements = list)
    }

    fun moveDown(type: DashboardWidgetType): DashboardLayoutState {
        val list = normalizePlacements(placements).toMutableList()
        val idx = list.indexOfFirst { it.type == type }
        if (idx < 0 || idx >= list.lastIndex) return copy(placements = list)
        val targetIdx = ((idx + 1)..list.lastIndex).firstOrNull { list[it].enabled == list[idx].enabled } ?: (idx + 1)
        val tmp = list[idx]
        list[idx] = list[targetIdx]
        list[targetIdx] = tmp
        return copy(placements = list)
    }

    /**
     * Packs consecutive half-width tiles ([DashboardWidgetSize.MINI_1X1], [DashboardWidgetSize.TALL_1X2])
     * into multi-column rows (`maxHalfPerRow`, 2 on phones / 3 on wide screens) while giving full-width
     * tiles ([STRIP_2X1], [CARD_2X2], [WIDE_2X3]) full-width rows.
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

        fun defaultPlacements(): List<DashboardWidgetPlacement> =
            DashboardWidgetType.entries.map { type ->
                DashboardWidgetPlacement(
                    type = type,
                    size = type.defaultSize,
                    enabled = type.defaultEnabled
                )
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
                    result.add(DashboardWidgetPlacement(type, type.defaultSize, type.defaultEnabled))
                }
            }
            return result
        }

        fun serialize(state: DashboardLayoutState): String =
            normalizePlacements(state.placements).joinToString(";") { p ->
                "${p.type.id}:${p.size.name}:${if (p.enabled) "1" else "0"}"
            }

        fun deserialize(
            raw: String?,
            boardSurfaceRaw: String? = null,
            stickyNote: String? = null
        ): DashboardLayoutState {
            val surface = DashboardBoardSurface.fromId(boardSurfaceRaw)
            val note = stickyNote ?: DEFAULT_STICKY_NOTE
            if (raw.isNullOrBlank()) {
                return DashboardLayoutState(
                    placements = defaultPlacements(),
                    boardSurface = surface,
                    stickyNoteText = note
                )
            }
            val parsed = raw.split(";").mapNotNull { entry ->
                val parts = entry.split(":")
                if (parts.size < 3) return@mapNotNull null
                val type = DashboardWidgetType.fromId(parts[0]) ?: return@mapNotNull null
                val size = DashboardWidgetSize.fromName(parts[1]) ?: type.defaultSize
                val enabled = parts[2] == "1"
                DashboardWidgetPlacement(type = type, size = size, enabled = enabled)
            }
            return DashboardLayoutState(
                placements = normalizePlacements(parsed),
                boardSurface = surface,
                stickyNoteText = note
            )
        }
    }
}

class DashboardLayoutPreferences private constructor(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _layout = MutableStateFlow(
        DashboardLayoutState.deserialize(
            raw = prefs.getString(KEY_LAYOUT_V1, null),
            boardSurfaceRaw = prefs.getString(KEY_BOARD_SURFACE, null),
            stickyNote = prefs.getString(KEY_STICKY_NOTE, null)
        )
    )
    val layout: StateFlow<DashboardLayoutState> = _layout.asStateFlow()

    private fun save(next: DashboardLayoutState) {
        val normalized = next.copy(
            placements = DashboardLayoutState.normalizePlacements(next.placements)
        )
        prefs.edit()
            .putString(KEY_LAYOUT_V1, DashboardLayoutState.serialize(normalized))
            .putString(KEY_BOARD_SURFACE, normalized.boardSurface.id)
            .putString(KEY_STICKY_NOTE, normalized.stickyNoteText)
            .apply()
        _layout.value = normalized
    }

    fun toggleWidget(type: DashboardWidgetType) = save(_layout.value.toggleWidget(type))
    fun setWidgetSize(type: DashboardWidgetType, size: DashboardWidgetSize) = save(_layout.value.setSize(type, size))
    fun cycleWidgetSize(type: DashboardWidgetType) = save(_layout.value.cycleSize(type))
    fun moveWidgetUp(type: DashboardWidgetType) = save(_layout.value.moveUp(type))
    fun moveWidgetDown(type: DashboardWidgetType) = save(_layout.value.moveDown(type))
    fun setBoardSurface(surface: DashboardBoardSurface) = save(_layout.value.copy(boardSurface = surface))
    fun setStickyNoteText(text: String) = save(_layout.value.copy(stickyNoteText = text.take(280)))
    fun resetToDefault() = save(
        DashboardLayoutState(
            placements = DashboardLayoutState.defaultPlacements(),
            boardSurface = DashboardBoardSurface.DOT_GRID,
            stickyNoteText = _layout.value.stickyNoteText
        )
    )

    companion object {
        private const val PREFS_NAME = "shark_dashboard_layout_v1"
        private const val KEY_LAYOUT_V1 = "dashboard_layout_spec"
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
