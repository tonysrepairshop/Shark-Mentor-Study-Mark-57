package com.example.sharkmentor.core.feynman

import android.content.Context
import android.util.Log
import androidx.compose.runtime.Immutable
import com.example.sharkmentor.core.ai.MultiProviderAiClient
import com.example.sharkmentor.core.flashcard.FlashcardSourceType
import com.example.sharkmentor.core.flashcard.SmartFlashcard
import com.example.sharkmentor.core.flashcard.SmartFlashcardDeck
import com.example.sharkmentor.core.flashcard.SmartFlashcardManager
import com.example.sharkmentor.core.util.ImportedPdfDocument
import com.example.sharkmentor.core.util.PdfBitmapConverter
import com.example.sharkmentor.data.local.SharkMentorDatabase
import com.example.sharkmentor.data.local.entity.NoteEntity
import com.example.sharkmentor.ui.screens.notes.NoteDetailViewModel
import com.example.sharkmentor.ui.screens.notes.NoteRichTextHelper
import com.example.sharkmentor.ui.screens.notes.drawing.DrawingSerializer
import com.google.gson.Gson
import com.google.gson.JsonParser
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest
import java.util.UUID
import kotlin.math.roundToInt

enum class FeynmanAudienceLevel(
    val id: String,
    val label: String,
    val subtitle: String,
    val promptGuidance: String
) {
    CHILD_12(
        id = "child_12",
        label = "12 Yaş / Sezgisel",
        subtitle = "Sıfır jargon, günlük benzetme",
        promptGuidance = "Kavramı ilk kez duyan meraklı bir ortaokul öğrencisine anlatılıyormuş gibi değerlendir. Açıklanmamış teknik jargon veya ezber cümle yakalarsan mutlaka sadeleştirme ve günlük analoji iste."
    ),
    PEER_STUDENT(
        id = "peer_student",
        label = "Sınıf Arkadaşı",
        subtitle = "Net mantık + örnek olay",
        promptGuidance = "Sınava hazırlanan bir sınıf arkadaşına dersi sıfırdan öğretiyormuş gibi değerlendir. Neden-sonuç ilişkilerini, temel formül veya kuralın hangi mantığa dayandığını ve somut örneği sorgula."
    ),
    ORAL_JURY(
        id = "oral_jury",
        label = "Sözlü Jüri / Zorlu",
        subtitle = "Sınır koşulu, istisna, ispat",
        promptGuidance = "Detayları sınayan bir sözlü sınav jürisi gibi değerlendir. Tanımların sınır koşullarını, istisnaları, karıştırılan kavram farklarını ve uç örnekleri özellikle hedefle."
    )
}

enum class FeynmanMasteryBand(
    val label: String,
    val minScore: Int,
    val summaryHint: String
) {
    MASTERED("Konuyu Özümsedin", 85, "Sade, tutarlı ve derinlikli anlatım. Kavram kalıcı hafızaya oturmuş."),
    SOLID("İyi Temel — İnce Ayar", 65, "Ana mantık sağlam; birkaç sınır koşulu veya örnekle kusursuzlaşır."),
    DEVELOPING("Boşlukları Kapat", 40, "Temel fikir var ama neden-sonuç halkalarında eksik noktalar görünüyor."),
    MEMORIZED("Ezberden Çıkalım", 0, "Tanım yüzeysel kalmış. Kendi cümlelerin ve günlük bir benzetmeyle tekrar anlat.")
    ;

    companion object {
        fun fromScore(score: Int): FeynmanMasteryBand {
            val s = score.coerceIn(0, 100)
            return entries.firstOrNull { s >= it.minScore } ?: MEMORIZED
        }
    }
}

enum class FeynmanStep {
    SETUP,
    EXPLAIN,
    PROBE,
    REPORT
}

@Immutable
data class FeynmanTurn(
    val id: String = UUID.randomUUID().toString(),
    val role: String, // "AI_PROBE" or "USER_ANSWER"
    val text: String,
    val targetGap: String = "",
    val timestampMillis: Long = System.currentTimeMillis()
)

@Immutable
data class FeynmanFlashcardSeed(
    val front: String,
    val back: String,
    val topic: String = ""
)

@Immutable
data class FeynmanReport(
    val clarityScore: Int,
    val depthScore: Int,
    val simplicityScore: Int,
    val overallScore: Int,
    val band: FeynmanMasteryBand,
    val strongPoints: List<String> = emptyList(),
    val gapsFound: List<String> = emptyList(),
    val simplifiedAnalogy: String = "",
    val actionAdvice: String = "",
    val cleanSummaryMarkdown: String = "",
    val flashcards: List<FeynmanFlashcardSeed> = emptyList(),
    val isOfflineFallback: Boolean = false
)

@Immutable
data class FeynmanProbeQuestion(
    val targetGap: String,
    val question: String
)

@Immutable
data class FeynmanProbeResult(
    val openingObservation: String,
    val questions: List<FeynmanProbeQuestion>,
    val readyForReport: Boolean = false,
    val isOfflineFallback: Boolean = false
)

@Immutable
data class FeynmanSessionRecord(
    val id: String = "fyn_${UUID.randomUUID().toString().take(12)}",
    val topic: String,
    val subject: String = "",
    val audienceLevel: FeynmanAudienceLevel = FeynmanAudienceLevel.PEER_STUDENT,
    val step: FeynmanStep = FeynmanStep.SETUP,
    val sourceLabel: String = "",
    val sourceContextExcerpt: String = "",
    val initialExplanation: String = "",
    val turns: List<FeynmanTurn> = emptyList(),
    val report: FeynmanReport? = null,
    val savedNoteId: String? = null,
    val savedDeckId: String? = null,
    val durationSeconds: Long = 0L,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

/**
 * Offline-first engine for the BETA Feynman Active Learning Studio under Stüdyo.
 * Zero extra Firestore reads/writes; stores sessions locally via SharedPreferences + Gson,
 * uses Unified MultiProviderAiClient for Socratic gap probing & mastery evaluation with
 * deterministic offline fallbacks, and integrates 1-tap with Notes & SmartFlashcardManager.
 */
object FeynmanStudioEngine {

    private const val TAG = "FeynmanStudioEngine"
    private const val PREFS_NAME = "shark_feynman_studio_v1"
    private const val KEY_SESSIONS_JSON = "sessions_json"
    private const val MAX_SAVED_SESSIONS = 25

    const val BETA_TAG_LABEL = "BETA"

    private val gson = Gson()
    private val lock = Any()
    @Volatile
    private var isLoaded = false

    private val _sessionsFlow = MutableStateFlow<List<FeynmanSessionRecord>>(emptyList())
    val sessionsFlow: StateFlow<List<FeynmanSessionRecord>> = _sessionsFlow.asStateFlow()

    fun ensureLoaded(context: Context) {
        if (isLoaded) return
        synchronized(lock) {
            if (isLoaded) return
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val raw = prefs.getString(KEY_SESSIONS_JSON, null)
            _sessionsFlow.value = deserializeSessions(raw)
            isLoaded = true
        }
    }

    fun saveOrUpdateSession(context: Context, session: FeynmanSessionRecord): FeynmanSessionRecord {
        ensureLoaded(context)
        val stamped = session.copy(updatedAtMillis = System.currentTimeMillis())
        synchronized(lock) {
            val updated = (listOf(stamped) + _sessionsFlow.value.filterNot { it.id == stamped.id })
                .sortedByDescending { it.updatedAtMillis }
                .take(MAX_SAVED_SESSIONS)
            _sessionsFlow.value = updated
            persistLocked(context, updated)
        }
        return stamped
    }

    fun deleteSession(context: Context, sessionId: String) {
        ensureLoaded(context)
        synchronized(lock) {
            val updated = _sessionsFlow.value.filterNot { it.id == sessionId }
            _sessionsFlow.value = updated
            persistLocked(context, updated)
        }
    }

    private fun persistLocked(context: Context, list: List<FeynmanSessionRecord>) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_SESSIONS_JSON, serializeSessions(list))
            .apply()
    }

    fun serializeSessions(list: List<FeynmanSessionRecord>): String {
        return runCatching { gson.toJson(list) }.getOrDefault("[]")
    }

    fun deserializeSessions(rawJson: String?): List<FeynmanSessionRecord> {
        if (rawJson.isNullOrBlank()) return emptyList()
        return runCatching {
            val type = object : TypeToken<List<FeynmanSessionRecord>>() {}.type
            val parsed: List<FeynmanSessionRecord>? = gson.fromJson(rawJson, type)
            (parsed ?: emptyList())
                .filter { it.id.isNotBlank() && it.topic.isNotBlank() }
                .sortedByDescending { it.updatedAtMillis }
                .take(MAX_SAVED_SESSIONS)
        }.getOrDefault(emptyList())
    }

    suspend fun extractSourceContext(
        context: Context,
        note: NoteEntity? = null,
        pdf: ImportedPdfDocument? = null
    ): Pair<String, String> = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        if (note != null) {
            val plainBody = runCatching {
                NoteRichTextHelper.toPlainText(NoteDetailViewModel.sanitizeNoteTextForAi(note.content)).trim()
            }.getOrDefault("")
            val textBoxes = runCatching {
                DrawingSerializer.loadNotePageTextBoxes(appCtx, note.id, 0)
                    .joinToString("\n") { NoteRichTextHelper.toPlainText(it.taggedContent) }
                    .trim()
            }.getOrDefault("")
            val combined = listOf(note.title.trim(), plainBody, textBoxes)
                .filter { it.isNotBlank() }
                .joinToString("\n\n")
                .take(3_500)
            val label = "Not: ${note.title.ifBlank { "Başlıksız Not" }.take(34)}"
            return@withContext label to combined
        }
        if (pdf != null) {
            val pdfFile = File(pdf.localFilePath)
            val text = if (pdfFile.exists()) {
                runCatching {
                    PdfBitmapConverter.extractPdfTextOnlyFast(
                        context = appCtx,
                        pdfFile = pdfFile,
                        maxPages = 12,
                        maxChars = 3_500
                    ).trim()
                }.getOrDefault("")
            } else ""
            val title = pdf.displayName.ifBlank { pdf.title }.ifBlank { "PDF Kaynağı" }
            return@withContext ("PDF: ${title.take(34)}") to text
        }
        return@withContext "" to ""
    }

    suspend fun requestSocraticProbes(
        context: Context,
        session: FeynmanSessionRecord
    ): FeynmanProbeResult = withContext(Dispatchers.IO) {
        val systemPrompt = buildProbeSystemPrompt(session.audienceLevel)
        val userPrompt = buildProbeUserPrompt(session)

        for (attempt in 0..1) {
            val raw = runCatching {
                MultiProviderAiClient.executeUnifiedTextPrompt(
                    context = context.applicationContext,
                    systemPrompt = systemPrompt,
                    userPrompt = userPrompt,
                    temperature = if (attempt == 0) 0.25f else 0.1f,
                    maxTokens = 1800,
                    responseJson = true,
                    timeoutMs = 35_000L
                )
            }.getOrNull()
            val parsed = raw?.let(::parseProbeResponseJson)
            if (parsed != null && parsed.questions.isNotEmpty()) {
                return@withContext parsed
            }
        }
        Log.w(TAG, "Using deterministic offline Socratic fallback for topic=${session.topic}")
        buildOfflineProbeFallback(session)
    }

    suspend fun evaluateFeynmanMastery(
        context: Context,
        session: FeynmanSessionRecord
    ): FeynmanReport = withContext(Dispatchers.IO) {
        val systemPrompt = buildEvaluationSystemPrompt(session.audienceLevel)
        val userPrompt = buildEvaluationUserPrompt(session)

        for (attempt in 0..1) {
            val raw = runCatching {
                MultiProviderAiClient.executeUnifiedTextPrompt(
                    context = context.applicationContext,
                    systemPrompt = systemPrompt,
                    userPrompt = userPrompt,
                    temperature = if (attempt == 0) 0.22f else 0.1f,
                    maxTokens = 3200,
                    responseJson = true,
                    timeoutMs = 45_000L
                )
            }.getOrNull()
            val parsed = raw?.let(::parseEvaluationJson)
            if (parsed != null) {
                return@withContext parsed
            }
        }
        Log.w(TAG, "Using deterministic offline mastery evaluation fallback for topic=${session.topic}")
        buildOfflineReportFallback(session)
    }

    private fun buildProbeSystemPrompt(audience: FeynmanAudienceLevel): String = """
        Sen Richard Feynman tekniğini kullanan Sokratik bir öğrenme koçusun. Öğrencinin bir konuyu gerçekten anlayıp anlamadığını, ezber kalıpların arkasına saklanıp saklanmadığını test ediyorsun.
        Hedef dinleyici seviyesi: ${audience.label} — ${audience.promptGuidance}

        Kurallar:
        1. Kesinlikle konuyu doğrudan kendin baştan anlatma. Öğrencinin kendi açıklamasındaki belirsizlik, atlanmış mekanizma ("neden böyle?"), tanımsız jargon veya sınır koşulu boşluklarını yakala.
        2. Yanıtını SADECE geçerli bir JSON nesnesi olarak ver, başka hiçbir metin ekleme.
        3. En az 1, en fazla 2 net ve düşündürücü Sokratik soru üret. Eğer öğrenci 2+ turda zaten çok sağlam yanıt verdiyse readyForReport=true yapabilirsin.

        JSON şeması:
        {
          "openingObservation": "1-2 cümlelik yapıcı gözlem",
          "questions": [
            {
              "targetGap": "Kısa boşluk etiketi (ör. 'Nedensellik', 'Günlük Anoloji', 'Sınır Koşulu')",
              "question": "Öğrenciye yöneltilecek Sokratik takip sorusu"
            }
          ],
          "readyForReport": false
        }
    """.trimIndent()

    private fun buildProbeUserPrompt(session: FeynmanSessionRecord): String = buildString {
        appendLine("Ders: ${session.subject.ifBlank { "Genel" }}")
        appendLine("Konu: ${session.topic}")
        appendLine("Dinleyici: ${session.audienceLevel.label}")
        if (session.sourceContextExcerpt.isNotBlank()) {
            appendLine("\n[REFERANS KAYNAK ÖZETİ — öğrencinin hatalı iddiasını kontrol için kullan, doğrudan sızdırma:]")
            appendLine(session.sourceContextExcerpt.take(2_500))
        }
        appendLine("\n[ÖĞRENCİNİN İLK ANLATIMI:]")
        appendLine(session.initialExplanation.trim())
        if (session.turns.isNotEmpty()) {
            appendLine("\n[ÖNCEKİ SOKRATİK DİYALOG:]")
            session.turns.forEach { t ->
                val who = if (t.role == "AI_PROBE") "Koç" else "Öğrenci"
                appendLine("$who: ${t.text}")
            }
        }
    }

    private fun buildEvaluationSystemPrompt(audience: FeynmanAudienceLevel): String = """
        Sen Feynman Aktif Öğrenme Değerlendiricisisin. Öğrencinin serbest anlatımını ve Sokratik takip sorularına verdiği cevapları puanlayıp kalıcı özet & aktif hatırlama kartları üreteceksin.
        Hedef dinleyici seviyesi: ${audience.label} (${audience.promptGuidance}).

        Puanlama rubriği (0–100):
        - clarityScore: Anlatımın mantıksal akışı, anlaşılırlık ve tutarlılık
        - depthScore: Neden-sonuç bağları, mekanizma bilgisi ve takip sorularına yanıt kalitesi (referans kaynak varsa bilimsel doğruluk)
        - simplicityScore: Jargonu sadeleştirme, kendi cümlelerini ve analoji kullanma gücü

        Yanıtını SADECE geçerli bir JSON nesnesi olarak ver:
        {
          "clarityScore": 0-100,
          "depthScore": 0-100,
          "simplicityScore": 0-100,
          "strongPoints": ["Madde 1", "Madde 2"],
          "gapsFound": ["Kapatılan veya kalan açık 1", "Açık 2"],
          "simplifiedAnalogy": "Konuyu 1-2 cümlede kristal netlikte anlatan günlük benzetme/özet",
          "actionAdvice": "Sonraki tekrar için tek net aksiyon önerisi",
          "cleanSummaryMarkdown": "## Ana Fikir\n...\n## Kritik Noktalar\n- ...",
          "flashcards": [
            {"front": "Kavramı yoklayan net soru", "back": "Kısa ve öz cevap", "topic": "Konu adı"}
          ]
        }
    """.trimIndent()

    private fun buildEvaluationUserPrompt(session: FeynmanSessionRecord): String = buildString {
        appendLine("Ders: ${session.subject.ifBlank { "Genel" }}")
        appendLine("Konu: ${session.topic}")
        appendLine("Dinleyici: ${session.audienceLevel.label}")
        if (session.sourceContextExcerpt.isNotBlank()) {
            appendLine("\n[REFERANS KAYNAK ÖZETİ:]")
            appendLine(session.sourceContextExcerpt.take(2_500))
        }
        appendLine("\n[ÖĞRENCİNİN İLK ANLATIMI:]")
        appendLine(session.initialExplanation.trim())
        if (session.turns.isNotEmpty()) {
            appendLine("\n[SOKRATİK DİYALOG TURLARI:]")
            session.turns.forEach { t ->
                val who = if (t.role == "AI_PROBE") "Koç" else "Öğrenci"
                appendLine("$who: ${t.text}")
            }
        }
    }

    fun extractCleanJsonObject(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.isBlank()) return null
        val unfenced = trimmed
            .replace(Regex("""^```(?:json)?\s*""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\s*```$"""), "")
            .trim()
        val firstBrace = unfenced.indexOf('{')
        val lastBrace = unfenced.lastIndexOf('}')
        if (firstBrace < 0 || lastBrace <= firstBrace) return null
        return unfenced.substring(firstBrace, lastBrace + 1)
    }

    fun parseProbeResponseJson(raw: String): FeynmanProbeResult? {
        val jsonSlice = extractCleanJsonObject(raw) ?: return null
        return runCatching {
            val obj = JsonParser.parseString(jsonSlice).asJsonObject
            val obs = obj.get("openingObservation")?.takeIf { !it.isJsonNull }?.asString?.trim().orEmpty()
            val ready = obj.get("readyForReport")?.takeIf { !it.isJsonNull }?.asBoolean ?: false
            val qArray = obj.getAsJsonArray("questions")
            val questions = buildList {
                if (qArray != null) {
                    for (el in qArray) {
                        if (!el.isJsonObject) continue
                        val qObj = el.asJsonObject
                        val qText = qObj.get("question")?.takeIf { !it.isJsonNull }?.asString?.trim().orEmpty()
                        if (qText.isBlank()) continue
                        val gap = qObj.get("targetGap")?.takeIf { !it.isJsonNull }?.asString?.trim().orEmpty()
                            .ifBlank { "Kavram Derinliği" }
                        add(FeynmanProbeQuestion(targetGap = gap, question = qText))
                    }
                }
            }.take(2)
            if (questions.isEmpty() && obs.isBlank()) return@runCatching null
            FeynmanProbeResult(
                openingObservation = obs.ifBlank { "Anlatımını inceledim. Şimdi kritik noktaları yoklayalım." },
                questions = questions,
                readyForReport = ready,
                isOfflineFallback = false
            )
        }.getOrNull()
    }

    fun parseEvaluationJson(raw: String): FeynmanReport? {
        val jsonSlice = extractCleanJsonObject(raw) ?: return null
        return runCatching {
            val obj = JsonParser.parseString(jsonSlice).asJsonObject
            val clarity = (obj.get("clarityScore")?.takeIf { !it.isJsonNull }?.asInt ?: return@runCatching null).coerceIn(0, 100)
            val depth = (obj.get("depthScore")?.takeIf { !it.isJsonNull }?.asInt ?: return@runCatching null).coerceIn(0, 100)
            val simplicity = (obj.get("simplicityScore")?.takeIf { !it.isJsonNull }?.asInt ?: return@runCatching null).coerceIn(0, 100)
            val overall = (clarity * 0.35 + depth * 0.35 + simplicity * 0.30).roundToInt().coerceIn(0, 100)

            val strongPoints = obj.getAsJsonArray("strongPoints")
                ?.mapNotNull { el -> el.takeIf { !it.isJsonNull }?.asString?.trim()?.takeIf { it.isNotBlank() } }
                ?.take(5)
                .orEmpty()
            val gapsFound = obj.getAsJsonArray("gapsFound")
                ?.mapNotNull { el -> el.takeIf { !it.isJsonNull }?.asString?.trim()?.takeIf { it.isNotBlank() } }
                ?.take(5)
                .orEmpty()
            val analogy = obj.get("simplifiedAnalogy")?.takeIf { !it.isJsonNull }?.asString?.trim().orEmpty()
            val advice = obj.get("actionAdvice")?.takeIf { !it.isJsonNull }?.asString?.trim().orEmpty()
            val summary = obj.get("cleanSummaryMarkdown")?.takeIf { !it.isJsonNull }?.asString?.trim().orEmpty()
            val flashcards = obj.getAsJsonArray("flashcards")
                ?.mapNotNull { el ->
                    if (!el.isJsonObject) return@mapNotNull null
                    val c = el.asJsonObject
                    val front = c.get("front")?.takeIf { !it.isJsonNull }?.asString?.trim().orEmpty()
                    val back = c.get("back")?.takeIf { !it.isJsonNull }?.asString?.trim().orEmpty()
                    val t = c.get("topic")?.takeIf { !it.isJsonNull }?.asString?.trim().orEmpty()
                    if (front.isNotBlank() && back.isNotBlank()) {
                        FeynmanFlashcardSeed(front = front, back = back, topic = t)
                    } else null
                }
                ?.take(6)
                .orEmpty()

            FeynmanReport(
                clarityScore = clarity,
                depthScore = depth,
                simplicityScore = simplicity,
                overallScore = overall,
                band = FeynmanMasteryBand.fromScore(overall),
                strongPoints = strongPoints,
                gapsFound = gapsFound,
                simplifiedAnalogy = analogy,
                actionAdvice = advice,
                cleanSummaryMarkdown = summary,
                flashcards = flashcards,
                isOfflineFallback = false
            )
        }.getOrNull()
    }

    fun buildOfflineProbeFallback(session: FeynmanSessionRecord): FeynmanProbeResult {
        val text = buildString {
            append(session.initialExplanation)
            session.turns.filter { it.role == "USER_ANSWER" }.forEach {
                append(' ').append(it.text)
            }
        }.lowercase()
        val words = text.split(Regex("""\s+""")).count { it.isNotBlank() }
        val hasCausal = listOf("çünkü", "nedeni", "bu yüzden", "sonucunda", "dolayı", "sebebi")
            .any { it in text }
        val hasExample = listOf("örneğin", "mesela", "örnek", "gibi düşün", "benzer")
            .any { it in text }

        val questions = mutableListOf<FeynmanProbeQuestion>()
        if (!hasCausal) {
            questions += FeynmanProbeQuestion(
                targetGap = "Nedensellik Zinciri",
                question = "'${session.topic}' konusunda bu kuralın veya mekanizmanın neden tam olarak bu şekilde işlediğini bir 'çünkü...' cümlesiyle açıklar mısın?"
            )
        }
        if (!hasExample || session.audienceLevel == FeynmanAudienceLevel.CHILD_12) {
            questions += FeynmanProbeQuestion(
                targetGap = "Günlük Benzetme / Somut Örnek",
                question = "Hiç teknik terim kullanmadan '${session.topic}' fikrini günlük hayattan tek bir somut örneğe benzetseydin neye benzetirdin?"
            )
        }
        if (questions.isEmpty()) {
            questions += FeynmanProbeQuestion(
                targetGap = "Sınır Koşulu & İstisna",
                question = "'${session.topic}' mantığının artık geçerli olmadığı bir uç durum veya öğrencilerin en sık yaptığı hata sence nedir?"
            )
        }

        val obs = if (words < 25) {
            "Çevrimdışı Sokratik mod devrede: Anlatımın henüz çok kısa ($words kelime). Ana fikri biraz daha açalım."
        } else {
            "Çevrimdışı Sokratik mod devrede: Temel akışı yazdın ($words kelime). Şimdi gerçek Feynman testi için boşlukları yoklayalım."
        }
        return FeynmanProbeResult(
            openingObservation = obs,
            questions = questions.take(2),
            readyForReport = session.turns.count { it.role == "USER_ANSWER" } >= 2,
            isOfflineFallback = true
        )
    }

    fun buildOfflineReportFallback(session: FeynmanSessionRecord): FeynmanReport {
        val combinedAnswer = buildString {
            append(session.initialExplanation.trim())
            session.turns.filter { it.role == "USER_ANSWER" }.forEach {
                append("\n").append(it.text.trim())
            }
        }.trim()
        val lower = combinedAnswer.lowercase()
        val words = combinedAnswer.split(Regex("""\s+""")).count { it.isNotBlank() }
        val userTurnsCount = session.turns.count { it.role == "USER_ANSWER" }
        val hasCausal = listOf("çünkü", "nedeni", "bu yüzden", "sonucunda", "dolayı", "dolayısıyla").any { it in lower }
        val hasExample = listOf("örneğin", "mesela", "örnek", "benzer", "gibi").any { it in lower }
        val hasContrast = listOf("ancak", "fakat", "aksine", "istisna", "eğer", "koşul").any { it in lower }

        val clarity = (38 + (words.coerceAtMost(140) / 3) + if (hasContrast) 10 else 0).coerceIn(25, 92)
        val depth = (32 + (userTurnsCount * 14) + if (hasCausal) 16 else 0 + if (hasContrast) 10 else 0).coerceIn(20, 92)
        val simplicity = (36 + if (hasExample) 24 else 0 + (words.coerceIn(20, 110) / 4)).coerceIn(25, 92)
        val overall = (clarity * 0.35 + depth * 0.35 + simplicity * 0.30).roundToInt().coerceIn(0, 100)

        val strengths = buildList {
            if (words >= 35) add("Konuyu kendi ifadelerinle ($words kelime) aktif olarak yeniden ürettin.")
            if (hasCausal) add("Sebep-sonuç bağlantısı kurarak ezber yerine mantığı açıkladın.")
            if (hasExample) add("Somut örnek veya benzetme kullanarak anlaşılırlığı artırdın.")
            if (userTurnsCount > 0) add("Sokratik takip sorularına $userTurnsCount tur yanıt vererek derinleştin.")
            if (isEmpty()) add("Konuyu kendi sözlerinle açıklamaya başlaman aktif hatırlama açısından güçlü bir ilk adım.")
        }
        val gaps = buildList {
            if (!hasCausal) add("Mekanizmanın arkasındaki 'neden böyle çalışıyor?' halkasını daha net vurgulamalısın.")
            if (!hasExample) add("Kavramı akılda tutacak günlük bir analoji veya somut örnek eklenmeli.")
            if (!hasContrast) add("İstisna, sınır koşulu veya sık yapılan hata noktaları henüz eksik.")
            if (words < 35) add("Açıklamayı en az 4-5 akıcı cümleye çıkarmak kalıcılığı belirgin artırır.")
        }

        val cleanSummary = buildString {
            appendLine("## ${session.topic} — Kişisel Feynman Özeti")
            appendLine()
            appendLine(session.initialExplanation.trim())
            val followUps = session.turns.filter { it.role == "USER_ANSWER" }
            if (followUps.isNotEmpty()) {
                appendLine()
                appendLine("## Derinleştirilen Noktalar")
                followUps.forEach { ans ->
                    appendLine("- ${ans.text.trim()}")
                }
            }
        }.trim()

        val cards = listOf(
            FeynmanFlashcardSeed(
                front = "${session.topic} kavramının temel mantığını tek cümlede nasıl özetlersin?",
                back = session.initialExplanation.trim().take(260).ifBlank { session.topic },
                topic = session.topic
            ),
            FeynmanFlashcardSeed(
                front = "${session.topic} konusunda dikkat edilmesi gereken kritik koşul veya örnek nedir?",
                back = session.turns.lastOrNull { it.role == "USER_ANSWER" }?.text?.trim()?.take(260)
                    ?: gaps.firstOrNull()
                    ?: "Sebep-sonuç ve günlük benzetmeyle tekrar et.",
                topic = session.topic
            )
        )

        return FeynmanReport(
            clarityScore = clarity,
            depthScore = depth,
            simplicityScore = simplicity,
            overallScore = overall,
            band = FeynmanMasteryBand.fromScore(overall),
            strongPoints = strengths,
            gapsFound = gaps,
            simplifiedAnalogy = if (hasExample) {
                "Kendi anlatımında kurduğun örnek üzerinden ana fikri tek cümlede sabitledin."
            } else {
                "İnternet/AI bağlıyken burası kavram için özel günlük analoji ile zenginleştirilir."
            },
            actionAdvice = gaps.firstOrNull()
                ?: "24 saat sonra hiç kaynağa bakmadan 60 saniyede tekrar sesli anlat.",
            cleanSummaryMarkdown = cleanSummary,
            flashcards = cards,
            isOfflineFallback = true
        )
    }

    fun buildStudyNoteTitle(session: FeynmanSessionRecord): String {
        val subjPrefix = session.subject.trim().takeIf { it.isNotBlank() }?.let { "$it • " }.orEmpty()
        return "Feynman: $subjPrefix${session.topic.trim()}".take(80)
    }

    fun buildStudyNoteMarkdown(session: FeynmanSessionRecord, report: FeynmanReport): String = buildString {
        appendLine("# Feynman Öğrenme Kartı (${BETA_TAG_LABEL})")
        appendLine("**Konu:** ${session.topic}")
        if (session.subject.isNotBlank()) appendLine("**Ders:** ${session.subject}")
        appendLine("**Hedef Dinleyici:** ${session.audienceLevel.label}")
        appendLine("**Ustalık Skoru:** ${report.overallScore}/100 (${report.band.label})")
        appendLine("Netlik: ${report.clarityScore} • Derinlik: ${report.depthScore} • Sadelik: ${report.simplicityScore}")
        appendLine()
        if (report.simplifiedAnalogy.isNotBlank()) {
            appendLine("## Tek Cümlelik Anoloji / Öz")
            appendLine(report.simplifiedAnalogy)
            appendLine()
        }
        if (report.cleanSummaryMarkdown.isNotBlank()) {
            appendLine(report.cleanSummaryMarkdown)
            appendLine()
        }
        if (report.strongPoints.isNotEmpty()) {
            appendLine("## Güçlü Yönlerin")
            report.strongPoints.forEach { appendLine("- $it") }
            appendLine()
        }
        if (report.gapsFound.isNotEmpty()) {
            appendLine("## Dikkat Edilecek Boşluklar")
            report.gapsFound.forEach { appendLine("- $it") }
            appendLine()
        }
        if (report.actionAdvice.isNotBlank()) {
            appendLine("## Sonraki Tekrar Adımı")
            appendLine(report.actionAdvice)
        }
    }.trim()

    suspend fun saveReportToNotes(
        context: Context,
        session: FeynmanSessionRecord
    ): Result<NoteEntity> = withContext(Dispatchers.IO) {
        val report = session.report ?: return@withContext Result.failure(
            IllegalStateException("Önce Feynman değerlendirme karnesi oluşturulmalı.")
        )
        runCatching {
            val noteId = session.savedNoteId ?: "note_feynman_${stableHash(session.id)}"
            val now = System.currentTimeMillis()
            val note = NoteEntity(
                id = noteId,
                title = buildStudyNoteTitle(session),
                content = buildStudyNoteMarkdown(session, report),
                colorHex = "#EEF6FF",
                isPinned = false,
                createdAt = now,
                updatedAt = now,
                isSynced = false
            )
            SharkMentorDatabase.getDatabase(context.applicationContext).noteDao().upsertNote(note)
            saveOrUpdateSession(context, session.copy(savedNoteId = note.id))
            note
        }
    }

    fun buildFlashcardsFromReport(
        session: FeynmanSessionRecord,
        report: FeynmanReport
    ): List<SmartFlashcard> {
        val seeds = report.flashcards.ifEmpty {
            listOf(
                FeynmanFlashcardSeed(
                    front = "${session.topic} nedir ve temel mantığı nasıl çalışır?",
                    back = report.simplifiedAnalogy.ifBlank { session.initialExplanation.take(260) },
                    topic = session.topic
                )
            )
        }
        return seeds.mapIndexed { idx, seed ->
            SmartFlashcard(
                id = "fc_feynman_${stableHash("${session.id}_${idx}_${seed.front}")}",
                sourceType = FlashcardSourceType.NOTE,
                sourceId = "feynman_${session.id}",
                sourceTitle = "Feynman: ${session.topic.take(36)}",
                subject = session.subject.trim(),
                topic = seed.topic.ifBlank { session.topic.trim() },
                front = seed.front.trim(),
                back = seed.back.trim()
            )
        }
    }

    suspend fun exportReportToFlashcardDeck(
        context: Context,
        session: FeynmanSessionRecord
    ): Result<SmartFlashcardDeck> = withContext(Dispatchers.IO) {
        val report = session.report ?: return@withContext Result.failure(
            IllegalStateException("Önce Feynman değerlendirme karnesi oluşturulmalı.")
        )
        val cards = buildFlashcardsFromReport(session, report)
        val deckName = "Feynman • ${session.topic.trim().take(32)}"
        val res = SmartFlashcardManager.importExternalDeck(
            context = context.applicationContext,
            deckName = deckName,
            cards = cards,
            customDeckId = session.savedDeckId ?: "deck_feynman_${stableHash(session.id)}"
        )
        res.onSuccess { deck ->
            saveOrUpdateSession(context, session.copy(savedDeckId = deck.id))
        }
        res
    }

    private fun stableHash(input: String): String {
        val md = MessageDigest.getInstance("SHA-256")
        return md.digest(input.toByteArray(Charsets.UTF_8))
            .take(8)
            .joinToString("") { "%02x".format(it) }
    }
}
