package com.example.sharkmentor

import com.example.sharkmentor.core.community.CommunityDeckCodec
import com.example.sharkmentor.core.community.CommunityFlashcardPayload
import com.example.sharkmentor.core.community.CommunityItem
import com.example.sharkmentor.core.community.CommunityItemType
import com.example.sharkmentor.core.community.CommunityOriginalityGuard
import com.example.sharkmentor.data.dashboard.DashboardLayoutState
import com.example.sharkmentor.data.dashboard.DashboardWidgetType
import com.example.sharkmentor.data.dashboard.GridBoardLayoutEngine
import com.example.sharkmentor.data.dashboard.WidgetLayoutTier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class Mark84ResponsiveAndStudioTest {

    @Test
    fun gridBoardSupportsTrueOneByOneFourAcrossAndZeroOverlaps() {
        assertEquals(1, GridBoardLayoutEngine.MIN_COL_SPAN)
        assertEquals(1, GridBoardLayoutEngine.MIN_ROW_SPAN)
        assertTrue(GridBoardLayoutEngine.MAX_ROW_SPAN >= 5)

        var state = DashboardLayoutState(placements = DashboardLayoutState.emptyPlacements())
        val types = listOf(
            DashboardWidgetType.MUSIC_PLAYER,
            DashboardWidgetType.MOTIVATION_QUOTE,
            DashboardWidgetType.TODAY_CALENDAR,
            DashboardWidgetType.LIVE_TIMER
        )
        types.forEach { t ->
            state = state.toggleWidget(t, gridCols = 4)
            state = state.resizeOnGrid(t, colSpan = 1, rowSpan = 1, gridCols = 4)
        }
        // Place all 4 micro 1x1 widgets on row 0, columns 0..3
        types.forEachIndexed { idx, t ->
            state = state.moveOnGrid(t, targetX = idx, targetY = 0, gridCols = 4)
        }

        val visible = state.visiblePlacements
        assertEquals(4, visible.size)
        visible.forEach { p ->
            assertEquals(1, p.colSpan)
            assertEquals(1, p.rowSpan)
            assertEquals(0, p.gridY)
        }
        for (i in visible.indices) {
            for (j in (i + 1) until visible.size) {
                assertFalse(GridBoardLayoutEngine.overlaps(visible[i], visible[j]))
            }
        }
    }

    @Test
    fun widgetLayoutTierResolvesAllFiveBreakpointsAccurately() {
        assertEquals(WidgetLayoutTier.MICRO_1X1, WidgetLayoutTier.resolve(1, 1, 82f, 86f))
        assertEquals(WidgetLayoutTier.NARROW_TALL, WidgetLayoutTier.resolve(1, 2, 82f, 182f))
        assertEquals(WidgetLayoutTier.SLIM_STRIP, WidgetLayoutTier.resolve(2, 1, 174f, 86f))
        assertEquals(WidgetLayoutTier.SLIM_STRIP, WidgetLayoutTier.resolve(4, 1, 358f, 86f))
        assertEquals(WidgetLayoutTier.COMPACT_2X2, WidgetLayoutTier.resolve(2, 2, 174f, 182f))
        assertEquals(WidgetLayoutTier.EXPANDED, WidgetLayoutTier.resolve(4, 2, 358f, 182f))
        assertEquals(WidgetLayoutTier.EXPANDED, WidgetLayoutTier.resolve(4, 4, 358f, 374f))
    }

    @Test
    fun communityDeckCodecRoundTripsFlashcardDecksCleanly() {
        val sample = listOf(
            CommunityFlashcardPayload("Türevin geometrik yorumu nedir?", "Eğriye teğetin eğimi f'(x0).", "Matematik", "Türev"),
            CommunityFlashcardPayload("İdeal gaz denklemi?", "P · V = n · R · T", "Kimya", "Gazlar"),
            CommunityFlashcardPayload("   ", "Boş ön yüz atlanmalı")
        )
        val encoded = CommunityDeckCodec.encode(sample)
        val decoded = CommunityDeckCodec.decode(encoded)
        assertEquals(2, decoded.size)
        assertEquals("Türevin geometrik yorumu nedir?", decoded[0].front)
        assertEquals("P · V = n · R · T", decoded[1].back)
        assertEquals("Kimya", decoded[1].subject)
    }

    @Test
    fun originalityGuardBlocksForkedAndOtherAuthorDuplicatesWhileAllowingOriginalWork() {
        val rawBody = "İdeal gaz yasası: P*V = n*R*T ve sıcaklık Kelvin cinsinden alınır."
        val fp = CommunityOriginalityGuard.computeFingerprint(rawBody)
        assertTrue(fp.length == 24)

        val otherAuthorItem = CommunityItem(
            id = "note_other_1",
            type = CommunityItemType.NOTE,
            title = "Gaz Yasaları",
            subject = "Kimya",
            previewText = rawBody,
            contentOrHtml = rawBody,
            authorUid = "uid_alice",
            authorName = "Alice",
            contentHash = fp
        )

        // 1. Blocked if localId was recorded as forked
        assertNotNull(
            CommunityOriginalityGuard.isBlockedFromRepublishing(
                localId = "note_fork_99",
                title = "Benim Notum",
                contentFingerprint = "unique_hash_123456789012",
                rawContent = "Tamamen farklı metin içeriği burada.",
                actorUid = "uid_bob",
                forkedLocalIds = setOf("note_fork_99"),
                forkedContentHashes = emptySet(),
                existingCommunityItems = emptyList()
            )
        )

        // 2. Blocked if title/content carries Keşfet fork provenance tag
        assertNotNull(
            CommunityOriginalityGuard.isBlockedFromRepublishing(
                localId = "note_abc",
                title = "Türev Özeti (Keşfet)",
                contentFingerprint = "unique_hash_123456789012",
                rawContent = "İçerik",
                actorUid = "uid_bob",
                forkedLocalIds = emptySet(),
                forkedContentHashes = emptySet(),
                existingCommunityItems = emptyList()
            )
        )

        // 3. Blocked if another author already published identical content hash (even if Bob renamed title!)
        assertNotNull(
            CommunityOriginalityGuard.isBlockedFromRepublishing(
                localId = "bob_new_copy",
                title = "Benim Gazlar Notum",
                contentFingerprint = fp,
                rawContent = rawBody,
                actorUid = "uid_bob",
                forkedLocalIds = emptySet(),
                forkedContentHashes = emptySet(),
                existingCommunityItems = listOf(otherAuthorItem)
            )
        )

        // 4. Allowed for genuinely original content by Bob
        val originalText = "Biyoloji hücresel solunum glikoliz basamakları ve ATP verimi özeti."
        assertNull(
            CommunityOriginalityGuard.isBlockedFromRepublishing(
                localId = "bob_original_1",
                title = "Hücresel Solunum",
                contentFingerprint = CommunityOriginalityGuard.computeFingerprint(originalText),
                rawContent = originalText,
                actorUid = "uid_bob",
                forkedLocalIds = emptySet(),
                forkedContentHashes = emptySet(),
                existingCommunityItems = listOf(otherAuthorItem)
            )
        )
    }

    @Test
    fun mark84StructuralContracts_noDummyStartersFullCanvasPanelAndDiscoverFirst() {
        fun findSource(relPath: String): File {
            val f = listOf(File(relPath), File("app/$relPath")).firstOrNull { it.exists() }
            assertNotNull("Missing source file: $relPath", f)
            return f!!
        }

        val hubSrc = findSource("src/main/java/com/example/sharkmentor/core/community/CommunityHubManager.kt").readText()
        assertFalse("Fake CURATED_STARTER_ITEMS must be completely removed", hubSrc.contains("CURATED_STARTER_ITEMS"))

        val mainSrc = findSource("src/main/java/com/example/sharkmentor/ui/MainScreen.kt").readText()
        val topBarBlock = mainSrc.substringAfter("val topBarRoutes = remember").substringBefore(")")
        assertFalse("Panel (DashboardHome) must NOT show global TopAppBar", topBarBlock.contains("Screen.DashboardHome.route"))
        assertTrue("Other tabs like Focus must retain global TopAppBar", topBarBlock.contains("Screen.Focus.route"))
        assertTrue("Other tabs like Notes/Stüdyo must retain global TopAppBar", topBarBlock.contains("Screen.Notes.route"))

        val notesSrc = findSource("src/main/java/com/example/sharkmentor/ui/screens/notes/NotesScreen.kt").readText()
        assertTrue(
            "Stüdyo must open directly on DISCOVER (Keşfet)",
            notesSrc.contains("mutableStateOf(NotesLibraryTab.DISCOVER.name)")
        )
    }
}
