package com.example.sharkmentor.core.coaching

import com.example.sharkmentor.core.ai.YksCurriculumCatalog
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

        val queryTokens = normQuery.split(" ").filter { it.length >= 2 || it.all { ch -> ch.isDigit() } }
        val distinctiveQueryTokens = stripFormatWords(queryTokens.filter { it !in GENERIC_BOOK_STOPWORDS })

        // 2. Containment match — ONLY allowed for conversational single-book progress updates (NEVER during bulk insert!)
        // During bulk insert, containment falsely merges sibling books like "Acil Matematik" and "Acil Matematik İlacı"
        // or "3D TYT Matematik" and "3D TYT Matematik Simülasyon"!
        if (!strictForBulkInsert && normQuery.length >= 5 && (distinctiveQueryTokens.isNotEmpty() || queryTokens.size >= 2)) {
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

        // 3. Distinctive brand/publisher token overlap
        // In strictForBulkInsert mode: require EXACT 1-to-1 distinctive token set equality (NO prefix startsWith!)
        // so sibling series / numbered editions / extra subtitle books NEVER collide and overwrite each other.
        if (distinctiveQueryTokens.isNotEmpty()) {
            val queryTokenSet = distinctiveQueryTokens.toSet()
            val scored = compatiblePool.mapNotNull { res ->
                val resTitleNorm = normalizeForMatch(res.title)
                val resTokens = resTitleNorm.split(" ").filter { it.length >= 2 || it.all { ch -> ch.isDigit() } }
                val distinctiveResTokens = stripFormatWords(resTokens.filter { it !in GENERIC_BOOK_STOPWORDS })
                if (distinctiveResTokens.isEmpty()) return@mapNotNull null

                if (strictForBulkInsert) {
                    val resTokenSet = distinctiveResTokens.toSet()
                    if (queryTokenSet != resTokenSet) return@mapNotNull null
                    val bonusAll = queryTokens.count { qt -> qt in resTokens }
                    return@mapNotNull res to (queryTokenSet.size * 100 + bonusAll)
                }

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

                val passes = if (distinctiveQueryTokens.size <= 2) {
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
     * Pure-JVM intent detector distinguishing a PDF/document book/resource import command
     * (e.g. "bunları ekle", "kitapları kütüphaneye kaydet", "52 kitabı ekle") from a question-solving photo/PDF.
     */
    fun isBulkBookImportIntent(
        userPrompt: String,
        extractedPdfText: String = "",
        hasPdfAttachment: Boolean = false
    ): Boolean {
        val p = userPrompt.lowercase(TR_LOCALE).trim()
        val solveVerbs = listOf("soruyu çöz", "soruyu coz", "çözüm", "cozum", "cevabı ne", "cevabi ne", "hangi şık", "hangi sik", "ikiz soru", "benzer soru")
        if (solveVerbs.any { p.contains(it) }) return false

        val addVerbs = listOf("ekle", "kaydet", "aktar", "yükle", "yukle", "tanımla", "tanimla", "geçir", "gecir", "işle", "isle")
        val bookNouns = listOf("kitap", "kaynak", "kütüphane", "kutuphane", "fasikül", "fasikul", "soru bankası", "soru bankasi", "deneme", "vdd")
        val hasAddVerb = addVerbs.any { p.contains(it) }
        val hasBookNoun = bookNouns.any { p.contains(it) }

        if (hasAddVerb && hasBookNoun) return true
        if (hasPdfAttachment && hasAddVerb) {
            // e.g. user attaches a 52-book PDF and writes just "bunları ekle" / "hepsini kaydet" / "ekle"
            val genericListRefs = listOf("bunlar", "hepsini", "tümünü", "tumunu", "listeyi", "listemi", "pdf", "dosya", "ekle", "kaydet", "aktar")
            if (genericListRefs.any { p.contains(it) }) {
                if (extractedPdfText.isBlank()) return true
                val docLower = extractedPdfText.lowercase(TR_LOCALE)
                val looksLikeQuestion = docLower.contains("a)") && docLower.contains("b)") && docLower.contains("c)") && docLower.contains("d)") && docLower.contains("e)")
                if (!looksLikeQuestion) return true
            }
        }
        if (extractedPdfText.isNotBlank() && hasAddVerb) {
            val parsedFromDoc = parseBulkBookLinesFromPrompt(extractedPdfText)
            if (parsedFromDoc.size >= 3) return true
        }
        return false
    }

    /**
     * Detects explicit total book counts stated inside a PDF or prompt (e.g. "Toplam 52 Kitap",
     * "Toplam Kaynak: 52", or sequential numbering up to "52.").
     */
    fun detectDeclaredBookCount(text: String): Int? {
        if (text.isBlank()) return null
        val explicitRegex = Regex(
            """(?:toplam|total)\s*:?\s*(\d{1,3})\s*(?:adet\s*)?(?:kitap|kaynak|eser|yayın|yayin)?|(\d{1,3})\s*(?:adet\s*)?(?:kitap|kaynak)\s*(?:listesi|var|bulunmaktadır|ekle)""",
            RegexOption.IGNORE_CASE
        )
        explicitRegex.find(text)?.let { m ->
            val n = (m.groupValues[1].ifBlank { m.groupValues[2] }).toIntOrNull()
            if (n != null && n in 2..300) return n
        }
        return null
    }

    /**
     * Resilient recovery parser for truncated `#ACTION:{"type":"INSERT_RESOURCES_BATCH","resources":[...`
     * blocks when LLM output runs out of tokens mid-array before emitting `]}#`.
     * Extracts EVERY complete `{...}` book entry without losing items 1..N.
     */
    fun extractBooksFromTruncatedBatchJson(rawActionTail: String): List<ParsedBulkBookItem> {
        val arrKeyRegex = Regex("""\"(?:resources|books|items)\"\s*:\s*\[""", RegexOption.IGNORE_CASE)
        val match = arrKeyRegex.find(rawActionTail) ?: return emptyList()
        var idx = match.range.last + 1
        val recovered = mutableListOf<ParsedBulkBookItem>()
        val gson = com.google.gson.Gson()

        while (idx < rawActionTail.length) {
            val objStart = rawActionTail.indexOf('{', idx)
            if (objStart == -1) break
            var depth = 0
            var inQuotes = false
            var escape = false
            var objEnd = -1
            for (i in objStart until rawActionTail.length) {
                val c = rawActionTail[i]
                if (escape) {
                    escape = false
                    continue
                }
                if (c == '\\') {
                    escape = true
                    continue
                }
                if (c == '"') {
                    inQuotes = !inQuotes
                    continue
                }
                if (!inQuotes) {
                    if (c == '{') depth++
                    else if (c == '}') {
                        depth--
                        if (depth == 0) {
                            objEnd = i
                            break
                        }
                    }
                }
            }
            if (objEnd == -1) break
            val objStr = rawActionTail.substring(objStart, objEnd + 1)
            runCatching {
                @Suppress("UNCHECKED_CAST")
                val rMap = gson.fromJson(objStr, Map::class.java) as? Map<*, *>
                if (rMap != null) {
                    val title = (rMap["title"] as? String ?: rMap["book"] as? String ?: rMap["name"] as? String ?: "").trim()
                    if (title.length >= 2) {
                        val rawSubj = (rMap["subject"] as? String ?: rMap["course"] as? String ?: "").trim()
                        val resolvedSubj = inferSubjectFromTitle(title, rawSubj)
                        val total = (rMap["totalUnits"] as? Number)?.toInt()?.coerceAtLeast(0) ?: 0
                        val completed = ((rMap["completedUnits"] as? Number)?.toInt()
                            ?: (rMap["currentUnits"] as? Number)?.toInt()
                            ?: (rMap["progress"] as? Number)?.toInt()
                            ?: 0).coerceAtLeast(0)
                        val unitType = (rMap["unitType"] as? String)?.trim()?.takeIf { it.isNotBlank() }
                            ?: inferUnitType(title)
                        recovered.add(
                            ParsedBulkBookItem(
                                title = title,
                                subject = resolvedSubj,
                                unitType = unitType,
                                totalUnits = total,
                                completedUnits = completed
                            )
                        )
                    }
                }
            }
            idx = objEnd + 1
        }
        return recovered
    }

    /**
     * Deterministic parser for pasted multi-line book lists AND PDFBox-extracted Gemini PDFs
     * (numbered lists, bullet lists, subject headers with counts, Markdown/PDF tables, and column rows).
     */
    fun parseBulkBookLinesFromPrompt(prompt: String): List<ParsedBulkBookItem> {
        val lines = prompt.lines().map { it.trim() }.filter { it.isNotBlank() }
        if (lines.size < 4) return emptyList()

        val headerSubjectRegex = Regex(
            """^(?:[#*•\-–—\s]*(?:\d{1,2}\s*[\.\)\-]\s*)?(?:bölüm\s*\d*\s*:?\s*)?)(tyt\s*-\s*ayt|tyt/ayt|tyt|ayt|lgs|kpss|ydt)?\s*(matematik|geometri|fizik|kimya|biyoloji|türkçe|turkce|edebiyat|tarih|coğrafya|cografya|felsefe|din kültürü(?:\s*ve\s*ahlak\s*bilgisi)?|ingilizce|fen bilimleri|sosyal bilimler|paragraf|problemler)(?:\s*[\(\[]?\s*\d{1,3}\s*(?:kitap|kaynak)?\s*[\)\]]?)?\s*:?\s*$""",
            RegexOption.IGNORE_CASE
        )
        val listItemPrefixRegex = Regex("""^(?:\[\s*[xX✓✔]?\s*\]\s*|[☐☑✓✔]\s*)?(?:\d{1,3}\s*[\.\)\-:]\s*|[•●▪▫◦\-–—*]\s*)+""")
        val instructionNoiseKeywords = listOf(
            "kitaplarımı ekle", "kitapları ekle", "kütüphaneme ekle", "kütüphaneye ekle",
            "kaynaklarımı ekle", "bunları ekle", "hepsini ekle", "listem şu", "listem bu",
            "kitap listem", "kaynak listem", "aşağıdaki kitap", "şu kitapları", "merhaba", "selam",
            "toplam kaynak", "toplam kitap", "hazırlanan", "hazırlayan", "kişisel çalışma",
            "yks kaynak listesi", "tyt-ayt kaynak listesi", "kitap envanteri", "kaynak envanteri"
        )
        val tableHeaderRegex = Regex(
            """^(?:sıra|sira|no|#)?\s*(?:\||,|\t|\s{2,})?\s*(?:ders|branş|brans|alan)?\s*(?:\||,|\t|\s{2,})?\s*(?:kitap\s*adı|kitap|kaynak\s*adı|kaynak|yayın|yayınevi)""",
            RegexOption.IGNORE_CASE
        )
        val pageFooterRegex = Regex("""^(?:sayfa\s*\d+(?:\s*/\s*\d+)?|\d+\s*/\s*\d+|[-_=|]{3,})$""", RegexOption.IGNORE_CASE)
        val statusNoiseTokens = setOf(
            "başlanmadı", "baslanmadi", "devam ediyor", "tamamlandı", "tamamlandi", "bitmedi", "bitti",
            "aktif", "pasif", "kolay", "orta", "zor", "ileri", "başlangıç", "baslangic", "temel",
            "orta-zor", "kolay-orta", "öncelikli", "oncelikli", "yüksek", "yuksek", "düşük", "dusuk"
        )

        var currentSectionSubject = ""
        val parsed = mutableListOf<ParsedBulkBookItem>()

        for (rawLine in lines) {
            val cleanLine = rawLine
                .replace("**", "")
                .replace("`", "")
                .trim()
            if (cleanLine.length < 3) continue
            if (pageFooterRegex.matches(cleanLine)) continue
            val lower = cleanLine.lowercase(TR_LOCALE)

            // Skip table column headers & separator rows (e.g. "| No | Ders | Kitap Adı | Tür | Durum |")
            val isPipeOrColHeader = (cleanLine.contains("|") || tableHeaderRegex.containsMatchIn(cleanLine)) &&
                (lower.contains("kitap adı") || lower.contains("kitap adi") || lower.contains("kaynak adı") || lower.contains("kaynak adi") ||
                    (lower.contains("ders") && (lower.contains("yayınevi") || lower.contains("yayinevi") || lower.contains("tür") || lower.contains("tur") || lower.contains("durum") || lower.contains("seviye"))))
            if (isPipeOrColHeader) {
                continue
            }
            // Skip pure summary lines like "Toplam: 52 kitap"
            if (Regex("""^(?:genel\s+)?toplam\s*:?\s*\d{1,3}\s*(?:adet\s*)?(?:kitap|kaynak).*$""", RegexOption.IGNORE_CASE).matches(cleanLine)) {
                continue
            }
            // Skip conversational intro/outro sentences
            if (instructionNoiseKeywords.any { lower.contains(it) } && !listItemPrefixRegex.containsMatchIn(cleanLine) && !cleanLine.contains("|")) {
                continue
            }

            // Detect section header like "TYT Matematik:", "## AYT Fizik (10 Kitap)", "1. TYT TÜRKÇE"
            val headerMatch = headerSubjectRegex.find(cleanLine)
            if (headerMatch != null && !cleanLine.contains("|")) {
                val examPrefix = headerMatch.groupValues[1].uppercase(Locale.ROOT).trim().replace(" ", "")
                val rawSubj = headerMatch.groupValues[2].trim()
                val combinedHeader = if (examPrefix.isNotBlank()) "$examPrefix $rawSubj" else rawSubj
                currentSectionSubject = inferSubjectFromTitle(combinedHeader, combinedHeader)
                continue
            }

            // Support pipe-delimited Markdown/PDF table rows (e.g. "| 1 | AYT Fizik | 3D AYT Fizik Soru Bankası | Zor |")
            if (cleanLine.count { it == '|' } >= 2) {
                val cells = cleanLine.split('|').map { it.trim() }.filter { it.isNotBlank() }
                if (cells.isEmpty() || cells.all { it.all { ch -> ch == '-' || ch == ':' } }) continue
                var rowSubject = currentSectionSubject
                val titleParts = mutableListOf<String>()
                for (cell in cells) {
                    val cellLower = cell.lowercase(TR_LOCALE)
                    if (Regex("""^\d{1,3}\.?$""").matches(cell)) continue
                    if (cellLower in statusNoiseTokens || Regex("""^%?\d{1,3}%$""").matches(cell)) continue
                    val cellHeader = headerSubjectRegex.find(cell)
                    if (cellHeader != null && titleParts.isEmpty()) {
                        rowSubject = inferSubjectFromTitle(cell, cell)
                        continue
                    }
                    val existingJoinedLower = titleParts.joinToString(" ").lowercase(TR_LOCALE)
                    if (titleParts.isNotEmpty() && existingJoinedLower.contains(cellLower)) {
                        continue
                    }
                    titleParts.add(cell)
                }
                val tableTitle = titleParts.joinToString(" ").replace(MULTI_SPACE, " ").trim()
                if (tableTitle.length in 3..130) {
                    val resolvedSubj = inferSubjectFromTitle(tableTitle, "").let { inf ->
                        if (inf != "Genel") inf else rowSubject.ifBlank { "Genel" }
                    }
                    val unitMatch = Regex("""(\d{1,4})\s*(sayfa|test|deneme|fasikül|fasikul|bölüm|bolum)""", RegexOption.IGNORE_CASE)
                        .find(tableTitle)
                    parsed.add(
                        ParsedBulkBookItem(
                            title = tableTitle,
                            subject = resolvedSubj,
                            unitType = unitMatch?.groupValues?.getOrNull(2)?.let { inferUnitType(it) } ?: inferUnitType(tableTitle),
                            totalUnits = unitMatch?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0,
                            completedUnits = 0
                        )
                    )
                }
                continue
            }

            val hasBulletOrNumber = listItemPrefixRegex.containsMatchIn(cleanLine)
            var stripped = cleanLine.replace(listItemPrefixRegex, "").trim()
            // Handle multi-column PDFBox rows separated by 2+ spaces or tabs (e.g. "TYT Matematik   3D Soru Bankası   Orta")
            var rowSubjectHint = ""
            if (stripped.contains('\t') || stripped.contains("  ")) {
                val cols = stripped.split(Regex("""\t|\s{2,}""")).map { it.trim() }.filter { it.isNotBlank() }
                if (cols.size >= 2) {
                    val keptCols = mutableListOf<String>()
                    for (col in cols) {
                        val colLower = col.lowercase(TR_LOCALE)
                        if (Regex("""^\d{1,3}\.?$""").matches(col)) continue
                        if (colLower in statusNoiseTokens || Regex("""^%?\d{1,3}%$""").matches(col)) continue
                        if (rowSubjectHint.isBlank() && headerSubjectRegex.matches(col)) {
                            rowSubjectHint = inferSubjectFromTitle(col, col)
                            continue
                        }
                        keptCols.add(col)
                    }
                    if (keptCols.isNotEmpty()) {
                        stripped = keptCols.joinToString(" ")
                    }
                }
            }

            // Strip trailing metadata tags like " — Zor", " - Başlanmadı", " (Orta Seviye)"
            stripped = stripped
                .replace(Regex("""\s*[—–\-]\s*(?:başlanmadı|baslanmadi|devam ediyor|tamamlandı|tamamlandi|kolay|orta|zor|orta-zor|kolay-orta|başlangıç|ileri seviye)\s*$""", RegexOption.IGNORE_CASE), "")
                .trim()

            if (stripped.length < 3 || stripped.length > 135) continue

            // Ignore pure question sentences unless numbered
            if (stripped.endsWith("?") && !hasBulletOrNumber) continue

            // Accept line if it has a bullet/number OR we are inside a detected subject header OR it looks like a book title
            val looksLikeBook = hasBulletOrNumber ||
                currentSectionSubject.isNotBlank() ||
                rowSubjectHint.isNotBlank() ||
                detectBookFormatKind(stripped) != BookFormatKind.OTHER ||
                inferSubjectFromTitle(stripped, "") != "Genel"

            if (!looksLikeBook) continue

            val resolvedSubject = inferSubjectFromTitle(stripped, rowSubjectHint).let { inferred ->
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
