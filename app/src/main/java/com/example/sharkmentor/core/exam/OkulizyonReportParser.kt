package com.example.sharkmentor.core.exam

import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import java.util.Locale
import kotlin.math.round

/**
 * Mark 89 Okulizyon & Turkish Mock Exam Karne Parser.
 *
 * Pure-JVM testable parser that handles:
 * 1. Raw text copied or extracted from Okulizyon / Özdebir / 3D / Bilgi Sarmal PDF scorecards.
 * 2. Structured JSON returned by Gemini Vision when scanning a scorecard screenshot/photo.
 */
object OkulizyonReportParser {

    const val OKULIZYON_STUDENT_PORTAL_URL = "https://www.okulizyon.com/"

    private val KNOWN_PUBLISHERS = listOf(
        "Okulizyon", "Özdebir", "3D", "Bilgi Sarmal", "Toprak", "Paraf",
        "Aydın", "Palme", "Limit", "Apotemi", "Orijinal", "Hız ve Renk",
        "ÜçDörtBeş", "345", "Töder", "Karekök", "Birey", "Endemik"
    )

    private val SUBJECT_ALIASES: List<Pair<List<String>, String>> = listOf(
        listOf("türkçe", "turkce") to "Türkçe",
        listOf("matematik", "temel matematik", "mat") to "Matematik",
        listOf("geometri") to "Geometri",
        listOf("sosyal bilimler", "sosyal") to "Sosyal Bilimler",
        listOf("fen bilimleri", "fen") to "Fen Bilimleri",
        listOf("fizik") to "Fizik",
        listOf("kimya") to "Kimya",
        listOf("biyoloji") to "Biyoloji",
        listOf("edebiyat", "türk dili ve edebiyatı") to "Edebiyat",
        listOf("tarih-1", "tarih 1") to "Tarih-1",
        listOf("tarih-2", "tarih 2") to "Tarih-2",
        listOf("inkılap", "inkilap") to "İnkılap Tarihi",
        listOf("tarih") to "Tarih",
        listOf("coğrafya-1", "cografya 1") to "Coğrafya-1",
        listOf("coğrafya-2", "cografya 2") to "Coğrafya-2",
        listOf("coğrafya", "cografya") to "Coğrafya",
        listOf("felsefe") to "Felsefe Grubu",
        listOf("din kültürü", "din kulturu", "dkab") to "Din Kültürü",
        listOf("ingilizce", "yabancı dil") to "İngilizce",
        listOf("vatandaşlık", "vatandaslik") to "Vatandaşlık",
    )

    /**
     * Parses raw text extracted from an Okulizyon PDF scorecard or pasted summary.
     */
    fun parseScorecardText(
        rawText: String,
        source: ExamSource = ExamSource.OKULIZYON_PDF,
        nowMillis: Long = System.currentTimeMillis(),
    ): MockExamRecord {
        val lines = rawText.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val fullLower = rawText.lowercase(Locale("tr", "TR"))

        val category = detectCategory(fullLower)
        val publisher = KNOWN_PUBLISHERS.firstOrNull { pub ->
            fullLower.contains(pub.lowercase(Locale("tr", "TR")))
        } ?: if (source == ExamSource.OKULIZYON_PDF || source == ExamSource.OKULIZYON_SCREENSHOT) {
            "Okulizyon"
        } else {
            "Genel"
        }

        val title = detectTitle(lines, publisher, category)
        val subjectMap = LinkedHashMap<String, ExamSubjectScore>()
        val weakTopicsBySubject = LinkedHashMap<String, MutableList<String>>()

        // Pattern 1: "Türkçe  32  5  3  30,75" or "Matematik: 28D 6Y 6B" or "Tarih-1 8 2 0"
        val tabularRegex = Regex(
            """^([A-Za-zÇĞİÖŞÜçğıöşü][A-Za-zÇĞİÖŞÜçğıöşü\-\s]{1,27}?(?:-[12])?)[:\s]+(\d{1,2})\s*[dD]?\s+(\d{1,2})\s*[yY]?(?:\s+(\d{1,2})\s*[bB]?)?(?:\s+(-?\d{1,3}[.,]\d{1,2}))?\s*$"""
        )
        // Pattern 2: Weak topic / kazanım lines like "Yanlış Konu (Matematik): Fonksiyonlar, Polinomlar"
        val weakTopicLineRegex = Regex(
            """(?iu)(?:yanlış|yanlis|eksik|boş|bos|kazanım|kazanim)[^:\-]*[:\-]\s*(.+)"""
        )

        var lastDetectedSubject = "Genel"
        for (line in lines) {
            val matchedSubject = matchCanonicalSubject(line)
            if (matchedSubject != null) {
                lastDetectedSubject = matchedSubject
            }

            val weakMatch = weakTopicLineRegex.find(line)
            if (weakMatch != null) {
                val payload = weakMatch.groupValues[1]
                val subjForWeak = matchCanonicalSubject(line) ?: lastDetectedSubject
                val topics = payload.split(",", ";", "•", "|")
                    .map { it.trim() }
                    .filter { it.length in 3..64 }
                if (topics.isNotEmpty()) {
                    weakTopicsBySubject.getOrPut(subjForWeak) { mutableListOf() }.addAll(topics)
                }
                continue
            }

            val tabMatch = tabularRegex.find(line)
            if (tabMatch != null) {
                val rawLabel = tabMatch.groupValues[1].trim()
                val canonical = matchCanonicalSubject(rawLabel) ?: continue
                val correct = tabMatch.groupValues[2].toIntOrNull() ?: continue
                val wrong = tabMatch.groupValues[3].toIntOrNull() ?: 0
                val blankParsed = tabMatch.groupValues[4].toIntOrNull()
                val explicitNet = tabMatch.groupValues[5].replace(',', '.').toDoubleOrNull()

                val defaultQCount = category.defaultSubjects.firstOrNull { it.first == canonical }?.second
                    ?: (correct + wrong + (blankParsed ?: 0))
                val blank = blankParsed ?: (defaultQCount - correct - wrong).coerceAtLeast(0)
                val net = explicitNet ?: category.computeNet(correct, wrong)

                subjectMap[canonical] = ExamSubjectScore(
                    subject = canonical,
                    questionCount = defaultQCount.coerceAtLeast(correct + wrong + blank),
                    correct = correct,
                    wrong = wrong,
                    blank = blank,
                    net = round(net * 100.0) / 100.0,
                )
            }
        }

        // Attach detected weak topics to their subjects
        val finalSubjects = subjectMap.values.map { score ->
            val topics = weakTopicsBySubject[score.subject].orEmpty().distinct()
            score.copy(weakTopics = topics)
        }.toMutableList()

        // If weak topics were listed for a subject not in the numeric table, keep them cleanly
        weakTopicsBySubject.forEach { (subj, topics) ->
            if (finalSubjects.none { it.subject == subj } && topics.isNotEmpty()) {
                finalSubjects.add(
                    ExamSubjectScore(
                        subject = subj,
                        questionCount = 0,
                        correct = 0,
                        wrong = topics.size,
                        blank = 0,
                        net = 0.0,
                        weakTopics = topics.distinct(),
                    )
                )
            }
        }

        val totalNet = round(finalSubjects.sumOf { it.net } * 100.0) / 100.0
        return MockExamRecord(
            title = title,
            publisher = publisher,
            examDateMillis = nowMillis,
            category = category,
            source = source,
            subjects = finalSubjects,
            totalNet = totalNet,
        )
    }

    /**
     * Prompt template for Gemini Vision when the student uploads an Okulizyon screenshot or PDF page.
     */
    fun buildGeminiVisionExtractionPrompt(): String = """
        Bu görsel bir Türkiye deneme sınavı karnesidir (Okulizyon, Özdebir, 3D, Bilgi Sarmal veya benzeri).
        Sadece geçerli JSON döndür, başka açıklama yazma:
        {
          "title": "Sınav adı (ör: 3D TYT Deneme 4)",
          "publisher": "Yayınevi adı",
          "category": "TYT | AYT_SAY | AYT_EA | AYT_SOZ | LGS | KPSS",
          "subjects": [
            {
              "subject": "Türkçe",
              "questionCount": 40,
              "correct": 32,
              "wrong": 5,
              "blank": 3,
              "weakTopics": ["Paragrafta Ana Düşünce", "Yazım Kuralları"]
            }
          ]
        }
    """.trimIndent()

    /**
     * Parses Gemini Vision JSON output into a [MockExamRecord] using Gson (pure-JVM unit-test safe).
     */
    fun parseAiExtractedJson(
        jsonString: String,
        source: ExamSource = ExamSource.OKULIZYON_SCREENSHOT,
        nowMillis: Long = System.currentTimeMillis(),
    ): MockExamRecord? {
        return runCatching {
            val cleaned = jsonString
                .trim()
                .removePrefix("```json")
                .removePrefix("```")
                .removeSuffix("```")
                .trim()
            val root = JsonParser.parseString(cleaned).asJsonObject
            val category = runCatching {
                ExamCategory.valueOf(root.optString("category", "TYT").trim().uppercase(Locale.ROOT))
            }.getOrDefault(ExamCategory.TYT)
            val title = root.optString("title").ifBlank { "${category.displayName} Deneme Karnesi" }
            val publisher = root.optString("publisher").ifBlank { "Okulizyon" }
            val subjectsJson = root.get("subjects")?.takeIf { it.isJsonArray }?.asJsonArray
            val subjects = mutableListOf<ExamSubjectScore>()
            if (subjectsJson != null) {
                for (elem in subjectsJson) {
                    if (!elem.isJsonObject) continue
                    val obj = elem.asJsonObject
                    val subj = obj.optString("subject").trim().ifBlank { continue }
                    val c = obj.optInt("correct", 0).coerceAtLeast(0)
                    val w = obj.optInt("wrong", 0).coerceAtLeast(0)
                    val b = obj.optInt("blank", 0).coerceAtLeast(0)
                    val q = obj.optInt("questionCount", c + w + b).coerceAtLeast(c + w + b)
                    val weakArr = obj.get("weakTopics")?.takeIf { it.isJsonArray }?.asJsonArray
                    val weakTopics = mutableListOf<String>()
                    if (weakArr != null) {
                        for (wElem in weakArr) {
                            val t = wElem.optAsString().trim()
                            if (t.isNotEmpty()) weakTopics.add(t)
                        }
                    }
                    subjects.add(
                        ExamSubjectScore(
                            subject = subj,
                            questionCount = q,
                            correct = c,
                            wrong = w,
                            blank = b,
                            net = category.computeNet(c, w),
                            weakTopics = weakTopics.distinct(),
                        )
                    )
                }
            }
            val totalNet = round(subjects.sumOf { it.net } * 100.0) / 100.0
            MockExamRecord(
                title = title,
                publisher = publisher,
                examDateMillis = nowMillis,
                category = category,
                source = source,
                subjects = subjects,
                totalNet = totalNet,
            )
        }.getOrNull()
    }

    private fun JsonObject.optString(key: String, default: String = ""): String {
        val elem = get(key) ?: return default
        return elem.optAsString(default)
    }

    private fun JsonObject.optInt(key: String, default: Int = 0): Int {
        val elem = get(key) ?: return default
        return if (elem.isJsonPrimitive) runCatching { elem.asInt }.getOrDefault(default) else default
    }

    private fun JsonElement.optAsString(default: String = ""): String {
        return if (isJsonPrimitive) runCatching { asString }.getOrDefault(default) else default
    }

    internal fun detectCategory(lowerText: String): ExamCategory {
        return when {
            lowerText.contains("lgs") || lowerText.contains("inkılap") -> ExamCategory.LGS
            lowerText.contains("kpss") || lowerText.contains("vatandaşlık") -> ExamCategory.KPSS
            lowerText.contains("ayt") && (lowerText.contains("fizik") || lowerText.contains("biyoloji")) -> ExamCategory.AYT_SAY
            lowerText.contains("ayt") && lowerText.contains("edebiyat") && lowerText.contains("tarih-2") -> ExamCategory.AYT_SOZ
            lowerText.contains("ayt") && lowerText.contains("edebiyat") -> ExamCategory.AYT_EA
            lowerText.contains("ayt") -> ExamCategory.AYT_SAY
            else -> ExamCategory.TYT
        }
    }

    private fun detectTitle(lines: List<String>, publisher: String, category: ExamCategory): String {
        val candidate = lines.firstOrNull { line ->
            line.length in 5..64 &&
                (line.contains("deneme", ignoreCase = true) ||
                    line.contains("tyt", ignoreCase = true) ||
                    line.contains("ayt", ignoreCase = true) ||
                    line.contains("lgs", ignoreCase = true) ||
                    line.contains("kpss", ignoreCase = true))
        }
        return candidate ?: "$publisher ${category.displayName} Denemesi"
    }

    internal fun matchCanonicalSubject(raw: String): String? {
        val lower = raw.lowercase(Locale("tr", "TR"))
        for ((aliases, canonical) in SUBJECT_ALIASES) {
            if (aliases.any { lower.contains(it) }) return canonical
        }
        return null
    }
}
