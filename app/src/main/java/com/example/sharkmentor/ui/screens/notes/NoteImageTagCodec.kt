package com.example.sharkmentor.ui.screens.notes

import java.io.File

/**
 * Mark 91 Wave 2 Zero-Migration Note Image Attachment Codec.
 *
 * Encodes per-page note image attachments inside [NoteEntity.content] as header lines:
 * `[NOTE_IMG:p<pageIndex>:<absoluteFilePath>]`
 *
 * Guarantees:
 * - Zero Room schema migration risk (preserves all existing notes & drawings).
 * - 100% compatible with existing `[PDF_FILE:...]` and `[PDF_PAGE:...]` header tags.
 * - Cleanly stripped from editor text, search, card previews, AI prompts, and PDF text export.
 */
object NoteImageTagCodec {

    private val NOTE_IMG_TAG_REGEX = Regex("""\[NOTE_IMG:p(\d+):([^\]]+)\]""")
    private val NOTE_IMG_LINE_REGEX = Regex("""\[NOTE_IMG:p\d+:[^\]]+\]\r?\n?""")

    fun formatTag(pageIndex: Int, filePath: String): String =
        "[NOTE_IMG:p${pageIndex.coerceAtLeast(0)}:${filePath.trim()}]"

    fun extractImagesByPage(
        rawContent: String,
        requireFileExists: Boolean = false,
    ): Map<Int, List<String>> {
        if (rawContent.isBlank()) return emptyMap()
        val grouped = linkedMapOf<Int, MutableList<String>>()
        NOTE_IMG_TAG_REGEX.findAll(rawContent).forEach { match ->
            val pageIdx = match.groupValues[1].toIntOrNull()?.coerceAtLeast(0) ?: 0
            val path = match.groupValues[2].trim()
            if (path.isBlank()) return@forEach
            if (requireFileExists && !File(path).exists()) return@forEach
            val list = grouped.getOrPut(pageIdx) { mutableListOf() }
            if (path !in list) list.add(path)
        }
        return grouped.mapValues { it.value.toList() }
    }

    fun extractAllImagePaths(
        rawContent: String,
        requireFileExists: Boolean = false,
    ): List<String> = extractImagesByPage(rawContent, requireFileExists)
        .toSortedMap()
        .values
        .flatten()
        .distinct()

    fun stripImageTags(rawContent: String): String {
        if (rawContent.isBlank()) return rawContent
        return rawContent.replace(NOTE_IMG_LINE_REGEX, "")
    }

    fun composeHeaderLines(imagesByPage: Map<Int, List<String>>): List<String> {
        if (imagesByPage.isEmpty()) return emptyList()
        return buildList {
            imagesByPage.toSortedMap().forEach { (pageIdx, paths) ->
                paths.asSequence()
                    .map { it.trim() }
                    .filter { it.isNotBlank() }
                    .distinct()
                    .forEach { path ->
                        add(formatTag(pageIdx, path))
                    }
            }
        }
    }

    fun addImage(
        current: Map<Int, List<String>>,
        pageIndex: Int,
        filePath: String,
    ): Map<Int, List<String>> {
        val cleanPath = filePath.trim()
        if (cleanPath.isBlank()) return current
        val safePage = pageIndex.coerceAtLeast(0)
        val mutable = current.mapValues { it.value.toMutableList() }.toMutableMap()
        val list = mutable.getOrPut(safePage) { mutableListOf() }
        if (cleanPath !in list) list.add(cleanPath)
        return mutable.mapValues { it.value.toList() }
    }

    fun removeImage(
        current: Map<Int, List<String>>,
        pageIndex: Int,
        filePath: String,
    ): Map<Int, List<String>> {
        val existing = current[pageIndex] ?: return current
        val filtered = existing.filterNot { it == filePath }
        val mutable = current.toMutableMap()
        if (filtered.isEmpty()) {
            mutable.remove(pageIndex)
        } else {
            mutable[pageIndex] = filtered
        }
        return mutable
    }

    /**
     * Extracts the portable filename segment (e.g. `note_img_abc.jpg`) regardless of device path prefix.
     */
    fun extractFileName(pathOrName: String): String {
        val clean = pathOrName.trim().replace('\\', '/')
        return clean.substringAfterLast('/').trim()
    }

    /**
     * Remaps cross-device absolute paths to the current device's `note_images` directory
     * when the original path does not exist locally (or always when [forceLocalDir] is true).
     */
    fun normalizePathsToLocalDir(
        imagesByPage: Map<Int, List<String>>,
        localNoteImagesDirPath: String,
        forceLocalDir: Boolean = false,
    ): Map<Int, List<String>> {
        if (imagesByPage.isEmpty()) return emptyMap()
        val normalizedDir = localNoteImagesDirPath.trimEnd('/', '\\')
        return imagesByPage.mapValues { (_, paths) ->
            paths.mapNotNull { raw ->
                val trimmed = raw.trim()
                if (trimmed.isBlank()) return@mapNotNull null
                if (!forceLocalDir && File(trimmed).exists()) {
                    trimmed
                } else {
                    val name = extractFileName(trimmed)
                    if (name.isBlank()) null else "$normalizedDir/$name"
                }
            }.distinct()
        }.filterValues { it.isNotEmpty() }
    }

    /**
     * Rewrites all `[NOTE_IMG:pN:...]` header paths in [rawContent] so cross-device synced notes
     * point to the current device's `filesDir/note_images/<fileName>` while preserving page indices.
     */
    fun rewriteContentPathsToLocalDir(
        rawContent: String,
        localNoteImagesDirPath: String,
    ): String {
        if (rawContent.isBlank() || !rawContent.contains("[NOTE_IMG:")) return rawContent
        val normalizedDir = localNoteImagesDirPath.trimEnd('/', '\\')
        return NOTE_IMG_TAG_REGEX.replace(rawContent) { match ->
            val pageIdx = match.groupValues[1].toIntOrNull()?.coerceAtLeast(0) ?: 0
            val fileName = extractFileName(match.groupValues[2])
            if (fileName.isBlank()) match.value else formatTag(pageIdx, "$normalizedDir/$fileName")
        }
    }

    fun countImages(rawContent: String): Int {
        if (rawContent.isBlank() || !rawContent.contains("[NOTE_IMG:")) return 0
        return NOTE_IMG_TAG_REGEX.findAll(rawContent).count()
    }

    /**
     * Keeps page-image bindings aligned when a page is deleted from a multi-page note.
     */
    fun shiftPagesAfterDelete(
        current: Map<Int, List<String>>,
        deletedPageIndex: Int,
    ): Map<Int, List<String>> {
        if (current.isEmpty()) return emptyMap()
        val shifted = linkedMapOf<Int, List<String>>()
        current.toSortedMap().forEach { (idx, paths) ->
            when {
                idx < deletedPageIndex -> shifted[idx] = paths
                idx > deletedPageIndex -> shifted[idx - 1] = paths
            }
        }
        return shifted
    }
}
