package com.example.sharkmentor.core.coaching

import com.example.sharkmentor.core.curriculum.YksCurriculumCatalog
import com.example.sharkmentor.data.local.entity.ResourceEntity
import java.util.Locale

enum class BookFormatKind {
    QUESTION_BANK,
    MOCK_EXAM,
    CONCEPT_VDD,
    FASCICLE,
    LEAFLET_TEST,
    SUMMARY_HANDBOOK,
    OTHER
}

data class ParsedBulkBookItem(
    val title: String,
    val subject: String,
    val unitType: String = "Test",
    val totalUnits: Int = 0,
    val completedUnits: Int = 0
)

/**
 * Mark 88 High-Precision Book Matcher & Bulk Book List Parser.
 *
 * Fixes the "51 books given -> only 27 added" defect caused by:
 * 1. Stripping format words (`Soru Bankası`, `Deneme`, `VDD`, `Fasikül`, `Konu Anlatımı`, `El Kitabı`)
 *    so different books from the same publisher collided and overwrote each other.
 * 2. Different sub-series/subtopic books from the same publisher (e.g., `Apotemi Türev` vs `Apotemi İntegral`,
 *    `3D TYT Matematik` vs `3D Problemler`, `Bilgi Sarmal Paragraf` vs `Bilgi Sarmal Dil Bilgisi`) collapsing together.
 * 3. LLM output-token truncation when inserting 30-60+ books via separate single actions.
 */
object ResourceBookMatcher {

    private val TR_LOCALE = Locale("tr")
    private val NON_ALNUM_TR = Regex("""[^a-z0-9çğıöşü\s]""")
    private val MULTI_SPACE = Regex("""\s+""")

    // Intentionally excludes format & subtopic discriminator words so distinct book types NEVER merge!
    private val GENERIC_BOOK_STOPWORDS = setOf(
        "kitap", "kitabı", "kitabi", "yayınları", "yayinlari", "yayın", "yayin",
        "yayınlarının", "yayinlarinin", "serisi", "test", "sayfa",
        "tyt", "ayt", "yks", "lgs", "kpss", "ydt", "msü", "msu",
        "ve", "ile", "icin", "için", "genel", "ders", "yeni", "nesil",
        "matematik", "geometri", "fizik", "kimya", "biyoloji",
        "türkçe", "turkce", "edebiyat", "tarih", "coğrafya", "cografya",
        "felsefe", "din", "ingilizce", "fen", "sosyal", "bilimleri"
    )

    // Subtopic / volume / difficulty discriminators that distinguish sibling books by the same publisher
    private val BOOK_DISCRIMINATOR_GROUPS: List<Pair<String, List<String>>> = listOf(
        "problemler" to listOf("problem", "problemler", "problemleri"),
        "paragraf" to listOf("paragraf"),
        "dil_bilgisi" to listOf("dil bilgisi", "dilbilgisi"),
        "limit" to listOf("limit", "süreklilik"),
        "turev" to listOf("türev", "turev"),
        "integral" to listOf("integral"),
        "trigonometri" to listOf("trigonometri"),
        "fonksiyon" to listOf("fonksiyon", "fonksiyonlar"),
        "polinom" to listOf("polinom"),
        "logaritma" to listOf("logaritma"),
        "diziler" to listOf("diziler"),
        "perm_komb_olasilik" to listOf("permütasyon", "permutasyon", "kombinasyon", "olasılık", "olasilik", "pko"),
        "ilk_12_konu" to listOf("ilk 12", "ilk on iki", "temel matematik"),
        "ucgenler" to listOf("üçgen", "ucgen"),
        "analitik" to listOf("analitik"),
        "cember" to listOf("çember", "cember", "daire"),
        "kati_cisim" to listOf("katı cisim", "kati cisim"),
        "organik" to listOf("organik"),
        "modern_fizik" to listOf("modern fizik"),
        "mekanik" to listOf("mekanik"),
        "elektrik" to listOf("elektrik", "manyetizma"),
        "optik" to listOf("optik", "dalgalar"),
        "sistemler" to listOf("sistemler"),
        "bitki" to listOf("bitki"),
        "genetik" to listOf("genetik", "kalıtım"),
        "ekoloji" to listOf("ekoloji"),
        "cilt_1" to listOf("1. kitap", "1 kitap", "1. cilt", "cilt 1", "fasikül 1", "1. fasikül", "kitap 1", "i. kitap"),
        "cilt_2" to listOf("2. kitap", "2 kitap", "2. cilt", "cilt 2", "fasikül 2", "2. fasikül", "kitap 2", "ii. kitap"),
        "cilt_3" to listOf("3. kitap", "3 kitap", "3. cilt", "cilt 3", "fasikül 3", "3. fasikül", "kitap 3"),
        "seviye_baslangic" to listOf("başlangıç", "baslangic", "kolay", "sıfırdan", "sifirdan", "temel seviye", "mikro"),
        "seviye_orta" to listOf("orta seviye", "orta düzey"),
        "seviye_ileri" to listOf("ileri seviye", "zor", "derece", "barış", "orijinal zor", "olimpiyat", "simülasyon")
    )

    fun normalizeForMatch(input: String): String {
        return input.lowercase(TR_LOCALE)
            .replace(NON_ALNUM_TR, " ")
            .replace(MULTI_SPACE, " ")
            .trim()
    }

    /**
     * Classifies a book's structural format so e.g. `3D TYT Matematik Soru Bankası`,
     * `3D TYT Matematik VDD`, `3D TYT Matematik Deneme`, and `3D TYT Matematik Fasikül`
     * are ALWAYS treated as 4 distinct books.
     */
    fun detectBookFormatKind(title: String): BookFormatKind {
        val lower = normalizeForMatch(title)
        return when {
            lower.contains("deneme") || lower.contains("brans") || lower.contains("branş") -> BookFormatKind.MOCK_EXAM
            lower.contains("vdd") || lower.contains("video ders") || lower.contains("konu anlat") ||
                lower.contains("ders defter") || lower.contains("ders foy") || lower.contains("ders föy") ||
                lower.contains("kamp kitab") || lower.contains("kamp defter") -> BookFormatKind.CONCEPT_VDD
            lower.contains("yaprak test") -> BookFormatKind.LEAFLET_TEST
            lower.contains("fasikul") || lower.contains("fasikül") || Regex("""\bföy\b|\bfoy\b""").containsMatchIn(lower) -> BookFormatKind.FASCICLE
            lower.contains("el kitab") || lower.contains("cep kitab") || lower.contains("ozet") ||
                lower.contains("özet") || lower.contains("formul") || lower.contains("formül") -> BookFormatKind.SUMMARY_HANDBOOK
            lower.contains("soru bank") || Regex("""\bsb\b""").containsMatchIn(lower) ||
                lower.contains("soru kitab") || lower.contains("soru fasik") -> BookFormatKind.QUESTION_BANK
            else -> BookFormatKind.OTHER
        }
    }

    fun areBookFormatsCompatible(queryKind: BookFormatKind, existingKind: BookFormatKind): Boolean {
        if (queryKind == BookFormatKind.OTHER || existingKind == BookFormatKind.OTHER) return true
        return queryKind == existingKind
    }

    fun extractDiscriminators(title: String): Set<String> {
        val lower = normalizeForMatch(title)
        if (lower.isBlank()) return emptySet()
        val found = LinkedHashSet<String>()
        for ((tag, keywords) in BOOK_DISCRIMINATOR_GROUPS) {
            if (keywords.any { kw -> lower.contains(normalizeForMatch(kw)) }) {
                found.add(tag)
            }
        }
        return found
    }

    /**
     * Two books with DIFFERENT explicit discriminators (e.g. `Apotemi Türev` vs `Apotemi İntegral`,
     * or `Bilgi Sarmal Paragraf` vs `Bilgi Sarmal Dil Bilgisi`, or `1. Kitap` vs `2. Kitap`)
     * must NEVER match each other.
     */
    fun areDiscriminatorsCompatible(queryDisc: Set<String>, existingDisc: Set<String>): Boolean {
        if (queryDisc.isEmpty() && existingDisc.isEmpty()) return true
        // If one specifies a specialized subtopic/volume (e.g. "Problemler" or "Türev") and the other has
        // a DIFFERENT specialized subtopic or none (e.g. general "3D TYT Matematik" vs "3D Problemler"), do not merge!
        if (queryDisc != existingDisc) return false
        return true
    }

    private fun stripFormatWords(tokens: List<String>): List<String> {
        val formatWords = setOf(
            "soru", "bankası", "bankasi", "sb", "deneme", "denemesi", "denemeleri",
            "branş", "brans", "vdd", "video", "konu", "anlatımı", "anlatimi", "anlatımlı",
            "anlatimli", "defteri", "defter", "fasikül", "fasikul", "fasikülleri", "fasikulleri",
            "föy", "foy", "yaprak", "el", "özet", "ozet", "cep"
        )
        return tokens.filter { it !in formatWords }
    }

    /**
     * Strict, format-aware resource matcher that prevents sibling books from colliding while
     * still matching legitimate progress updates (e.g. `"3D TYT Matematik"` updating `"3D TYT Matematik Soru Bankası"`).
     */
    fun findMatchingResource(
        resources: List<ResourceEntity>,
        queryTitle: String,
        querySubject: String = "",
        strictForBulkInsert: Boolean = false,
        inferSubjectFn: (String, String) -> String = { t, s -> inferSubjectFromTitle(t, s) }
    ): ResourceEntity? {
        if (resources.isEmpty()) return null
        val normQuery = normalizeForMatch(queryTitle)
        val cleanSubject = querySubject.trim()
        val titleInferredSubject = inferSubjectFn(queryTitle, "")
        val effectiveSubject = when {
            cleanSubject.isNotBlank() && !cleanSubject.equals("Genel", ignoreCase = true) && !cleanSubject.equals("Ders", ignoreCase = true) ->
                cleanSubject
            titleInferredSubject != "Genel" -> titleInferredSubject
            else -> ""
        }

        val queryCombined = "$querySubject $queryTitle".lowercase(TR_LOCALE)
        val qHasTyt = Regex("""\btyt\b""").containsMatchIn(queryCombined)
        val qHasAyt = Regex("""\bayt\b""").containsMatchIn(queryCombined)
        val queryKind = detectBookFormatKind(queryTitle)
        val queryDisc = extractDiscriminators(queryTitle)

        val compatiblePool = resources.filter { res ->
            if (res.isDeleted) return@filter false
            val resEffectiveSubj = inferSubjectFn(res.title, res.subject)
            val subjOk = effectiveSubject.isBlank() || YksCurriculumCatalog.areSubjectsCompatible(resEffectiveSubj, effectiveSubject)
            val titleSubjOk = titleInferredSubject == "Genel" || YksCurriculumCatalog.areSubjectsCompatible(resEffectiveSubj, titleInferredSubject)
            val resCombined = "${res.subject} ${res.title}".lowercase(TR_LOCALE)
            val resHasTyt = Regex("""\btyt\b""").containsMatchIn(resCombined)
            val resHasAyt = Regex("""\bayt\b""").containsMatchIn(resCombined)
            val examOk = when {
                qHasTyt && !qHasAyt && resHasAyt && !resHasTyt -> false
                qHasAyt && !qHasTyt && resHasTyt && !resHasAyt -> false
                else -> true
            }
            val resKind = detectBookFormatKind(res.title)
            val formatOk = if (strictForBulkInsert) {
                // During bulk insertion, `3D Matematik` (OTHER) and `3D Matematik Deneme` (MOCK_EXAM)
                // or `3D Matematik VDD` (CONCEPT_VDD) should NOT collide if one is explicitly a non-SB special format.
                when {
                    queryKind == resKind -> true
                    queryKind == BookFormatKind.OTHER && resKind == BookFormatKind.QUESTION_BANK -> true
                    resKind == BookFormatKind.OTHER && queryKind == BookFormatKind.QUESTION_BANK -> true
                    else -> false
                }
            } else {
                areBookFormatsCompatible(queryKind, resKind)
            }
            val resDisc = extractDiscriminators(res.title)
            val discOk = areDiscriminatorsCompatible(queryDisc, resDisc)
            subjOk && titleSubjOk && examOk && formatOk && discOk
        }

        if (compatiblePool.isEmpty()) return null
        if (normQuery.isBlank()) {
            return if (!strictForBulkInsert && effectiveSubject.isNotBlank()) compatiblePool.singleOrNull() else null
        }

        // 1. Exact normalized title match
        compatiblePool.firstOrNull { normalizeForMatch(it.title) == normQuery }?.let { return it }

        val queryTokens = normQuery.split(" ").filter { it.length >= 2 }
        val distinctiveQueryTokens = stripFormatWords(queryTokens.filter { it !in GENERIC_BOOK_STOPWORDS })

        // 2. Containment match (guarded by format & discriminator compatibility already applied above)
        if (normQuery.length >= 5 && (distinctiveQueryTokens.isNotEmpty() || queryTokens.size >= 2)) {
            val containmentMatches = compatiblePool.filter { res ->
                val normRes = normalizeForMatch(res.title)
                normRes.contains(normQuery) || (normQuery.contains(normRes) && normRes.length >= 5)
            }
            if (containmentMatches.size == 1) return containmentMatches.first()
            if (containmentMatches.size > 1) {
                val scoredContainment = containmentMatches.map { res ->
                    val resNorm = normalizeForMatch(res.title)
                    res to distinctiveQueryTokens.count { tok -> resNorm.contains(tok) }
                }
                val topScore = scoredContainment.maxOf { it.second }
                val winners = scoredContainment.filter { it.second == topScore && topScore > 0 }.map { it.first }
                if (winners.size == 1) return winners.first()
            }
        }

        // 3. Distinctive brand/publisher token overlap (for bulk insert require symmetric match so extra brand words don't collide!)
        if (distinctiveQueryTokens.isNotEmpty()) {
            val scored = compatiblePool.mapNotNull { res ->
                val resTitleNorm = normalizeForMatch(res.title)
                val resTokens = resTitleNorm.split(" ").filter { it.length >= 2 }
                val distinctiveResTokens = stripFormatWords(resTokens.filter { it !in GENERIC_BOOK_STOPWORDS })
                if (distinctiveResTokens.isEmpty()) return@mapNotNull null

                val queryCovered = distinctiveQueryTokens.count { dt ->
                    distinctiveResTokens.any { rt ->
                        rt == dt || (dt.length >= 4 && rt.startsWith(dt)) || (rt.length >= 4 && dt.startsWith(rt))
                    }
                }
                val resCovered = distinctiveResTokens.count { rt ->
                    distinctiveQueryTokens.any { dt ->
                        rt == dt || (dt.length >= 4 && rt.startsWith(dt)) || (rt.length >= 4 && dt.startsWith(rt))
                    }
                }

                val passes = if (strictForBulkInsert) {
                    queryCovered == distinctiveQueryTokens.size && resCovered == distinctiveResTokens.size
                } else if (distinctiveQueryTokens.size <= 2) {
                    queryCovered == distinctiveQueryTokens.size && resCovered >= (distinctiveResTokens.size - 1).coerceAtLeast(1)
                } else {
                    queryCovered >= distinctiveQueryTokens.size - 1 &&
                        queryCovered * 10 >= distinctiveQueryTokens.size * 6 &&
                        resCovered * 10 >= distinctiveResTokens.size * 6
                }
                if (!passes) return@mapNotNull null
                val bonusAll = queryTokens.count { qt -> qt in resTokens }
                res to (queryCovered * 100 + bonusAll)
            }
            if (scored.isNotEmpty()) {
                val topScore = scored.maxOf { it.second }
                val winners = scored.filter { it.second == topScore }.map { it.first }
                if (winners.size == 1) return winners.first()
            }
        } else if (!strictForBulkInsert) {
            val genericMatches = compatiblePool.filter { res ->
                val resTokens = normalizeForMatch(res.title).split(" ").filter { it.length >= 2 }
                queryTokens.all { qt -> qt in resTokens }
            }
            return genericMatches.singleOrNull()
        }

        return null
    }

    fun inferSubjectFromTitle(title: String, rawSubject: String = ""): String {
        val cleanedRaw = rawSubject.trim()
            .removePrefix("Ders:")
            .removePrefix("ders:")
            .trim()
        val isGenericRaw = cleanedRaw.isBlank() ||
            cleanedRaw.equals("Genel", ignoreCase = true) ||
            cleanedRaw.equals("Ders", ignoreCase = true) ||
            cleanedRaw.equals("Tümü", ignoreCase = true) ||
            cleanedRaw.equals("Diğer", ignoreCase = true) ||
            cleanedRaw.equals("Soru Bankası", ignoreCase = true)

        if (!isGenericRaw) {
            return YksCurriculumCatalog.canonicalizeSubject(cleanedRaw, promptHint = title)
        }

        val lowerTitle = title.lowercase(TR_LOCALE)
        if (lowerTitle.isBlank()) return "Genel"

        val baseSubject = when {
            lowerTitle.contains("geometri") || Regex("""\bgeo\b""").containsMatchIn(lowerTitle) -> "Geometri"
            lowerTitle.contains("matematik") || Regex("""\bmat\b""").containsMatchIn(lowerTitle) ||
                lowerTitle.contains("problemler") || lowerTitle.contains("türev") ||
                lowerTitle.contains("integral") || lowerTitle.contains("trigonometri") -> "Matematik"
            lowerTitle.contains("fizik") -> "Fizik"
            lowerTitle.contains("kimya") -> "Kimya"
            lowerTitle.contains("biyoloji") -> "Biyoloji"
            lowerTitle.contains("edebiyat") -> "Edebiyat"
            lowerTitle.contains("türkçe") || lowerTitle.contains("turkce") ||
                lowerTitle.contains("paragraf") || lowerTitle.contains("dil bilgisi") -> "Türkçe"
            lowerTitle.contains("tarih") -> "Tarih"
            lowerTitle.contains("coğrafya") || lowerTitle.contains("cografya") -> "Coğrafya"
            lowerTitle.contains("felsefe") -> "Felsefe"
            lowerTitle.contains("din kültürü") || lowerTitle.contains("din kulturu") -> "Din Kültürü"
            lowerTitle.contains("ingilizce") || Regex("""\bydt\b""").containsMatchIn(lowerTitle) -> "İngilizce"
            lowerTitle.contains("fen bilimleri") || lowerTitle.contains("tyt fen") || lowerTitle.contains("ayt fen") -> "Fen Bilimleri"
            lowerTitle.contains("sosyal bilimler") || lowerTitle.contains("tyt sosyal") -> "Sosyal Bilimler"
            else -> null
        }
        if (baseSubject != null) {
            return YksCurriculumCatalog.canonicalizeSubject(baseSubject, promptHint = title)
        }
        return "Genel"
    }

    fun inferUnitType(text: String, fallback: String = "Test"): String {
        val lower = text.lowercase(TR_LOCALE)
        return when {
            lower.contains("deneme") -> "Deneme"
            lower.contains("sayfa") || Regex("""\bsf\.?\b""").containsMatchIn(lower) -> "Sayfa"
            lower.contains("fasikül") || lower.contains("fasikul") || lower.contains("föy") -> "Fasikül"
            lower.contains("bölüm") || lower.contains("bolum") || lower.contains("vdd") || lower.contains("video ders") -> "Bölüm"
            lower.contains("test") -> "Test"
            else -> fallback
        }
    }

    /**
     * Deterministic safety-net parser for pasted multi-line book lists (e.g. 51 books under
     * subject headers or numbered/bulleted lines).
     *
     * Used ONLY as a recovery complement when the user explicitly submits a bulk book list
     * and the AI output gets truncated (e.g. outputs only 27 of 51 items).
     */
    fun parseBulkBookLinesFromPrompt(prompt: String): List<ParsedBulkBookItem> {
        val lines = prompt.lines().map { it.trim() }.filter { it.isNotBlank() }
        if (lines.size < 4) return emptyList()

        val headerSubjectRegex = Regex(
            """^(?:[#*•\-–—\s]*)(tyt|ayt|lgs|kpss|ydt)?\s*(matematik|geometri|fizik|kimya|biyoloji|türkçe|turkce|edebiyat|tarih|coğrafya|cografya|felsefe|din kültürü|ingilizce|fen bilimleri|sosyal bilimler|paragraf|problemler)\s*:?\s*$""",
            RegexOption.IGNORE_CASE
        )
        val listItemPrefixRegex = Regex("""^(?:\d{1,3}\s*[\.\)\-:]\s*|[•\-–—*]\s*)""")
        val instructionNoiseKeywords = listOf(
            "kitaplarımı ekle", "kitapları ekle", "kütüphaneme ekle", "kütüphaneye ekle",
            "kaynaklarımı ekle", "bunları ekle", "hepsini ekle", "listem şu", "listem bu",
            "kitap listem", "kaynak listem", "aşağıdaki kitap", "şu kitapları", "merhaba", "selam"
        )

        var currentSectionSubject = ""
        val parsed = mutableListOf<ParsedBulkBookItem>()

        for (rawLine in lines) {
            val cleanLine = rawLine.replace("**", "").trim()
            if (cleanLine.length < 3) continue
            val lower = cleanLine.lowercase(TR_LOCALE)

            // Skip conversational intro/outro sentences
            if (instructionNoiseKeywords.any { lower.contains(it) } && !listItemPrefixRegex.containsMatchIn(cleanLine)) {
                continue
            }

            // Detect section header like "TYT Matematik:" or "## AYT Fizik"
            val headerMatch = headerSubjectRegex.find(cleanLine)
            if (headerMatch != null) {
                val examPrefix = headerMatch.groupValues[1].uppercase(Locale.ROOT).trim()
                val rawSubj = headerMatch.groupValues[2].trim()
                currentSectionSubject = inferSubjectFromTitle("$examPrefix $rawSubj", "$examPrefix $rawSubj")
                continue
            }

            val hasBulletOrNumber = listItemPrefixRegex.containsMatchIn(cleanLine)
            val stripped = cleanLine.replace(listItemPrefixRegex, "").trim()
            if (stripped.length < 3 || stripped.length > 110) continue

            // Ignore pure question sentences unless numbered
            if (stripped.endsWith("?") && !hasBulletOrNumber) continue

            // Accept line if it has a bullet/number OR we are inside a detected subject header OR it looks like a book title
            val looksLikeBook = hasBulletOrNumber ||
                currentSectionSubject.isNotBlank() ||
                detectBookFormatKind(stripped) != BookFormatKind.OTHER ||
                inferSubjectFromTitle(stripped, "") != "Genel"

            if (!looksLikeBook) continue

            val resolvedSubject = inferSubjectFromTitle(stripped, "").let { inferred ->
                if (inferred != "Genel") inferred else currentSectionSubject.ifBlank { "Genel" }
            }

            // Extract optional inline page/test counts like "(240 sayfa)" or "40 test"
            val unitMatch = Regex("""(\d{1,4})\s*(sayfa|test|deneme|fasikül|fasikul|bölüm|bolum)""", RegexOption.IGNORE_CASE)
                .find(stripped)
            val totalUnits = unitMatch?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0
            val unitType = unitMatch?.groupValues?.getOrNull(2)?.let { inferUnitType(it) }
                ?: inferUnitType(stripped)

            parsed.add(
                ParsedBulkBookItem(
                    title = stripped,
                    subject = resolvedSubject,
                    unitType = unitType,
                    totalUnits = totalUnits,
                    completedUnits = 0
                )
            )
        }

        // Deduplicate exact same normalized (subject + title + format) inside the parsed list itself
        val seen = LinkedHashSet<String>()
        return parsed.filter { item ->
            val key = "${normalizeForMatch(item.subject)}::${normalizeForMatch(item.title)}::${detectBookFormatKind(item.title).name}"
            seen.add(key)
        }
    }
}
