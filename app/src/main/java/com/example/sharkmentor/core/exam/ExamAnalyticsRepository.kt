package com.example.sharkmentor.core.exam

import android.content.Context
import com.example.sharkmentor.data.local.SharkMentorDatabase
import com.example.sharkmentor.data.local.entity.ErrorQuestionEntity
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlin.math.round

/**
 * Mark 89 Mock Exam Repository & Closed Learning Loop Engine.
 *
 * Stores Okulizyon / home mock exams locally (SharedPreferences JSON via Gson),
 * computes net progression and Top-3 score-draining weak topics, and pushes
 * weak topics directly into the Room Error Bank + FSRS spaced-repetition queue.
 */
object ExamAnalyticsRepository {

    private const val PREFS_NAME = "shark_mark89_exam_analytics"
    private const val KEY_RECORDS_JSON = "mock_exam_records_v1"

    private val gson = Gson()
    private val _examsFlow = MutableStateFlow<List<MockExamRecord>>(emptyList())
    val examsFlow: StateFlow<List<MockExamRecord>> = _examsFlow.asStateFlow()

    @Volatile
    private var loaded = false

    fun ensureLoaded(context: Context) {
        if (loaded) return
        synchronized(this) {
            if (loaded) return
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val raw = prefs.getString(KEY_RECORDS_JSON, null)
            if (!raw.isNullOrBlank()) {
                val type = object : TypeToken<List<MockExamRecord>>() {}.type
                val parsed: List<MockExamRecord>? = runCatching {
                    gson.fromJson<List<MockExamRecord>>(raw, type)
                }.getOrNull()
                if (parsed != null) {
                    _examsFlow.value = parsed.sortedByDescending { it.examDateMillis }
                }
            }
            loaded = true
        }
    }

    fun saveExam(context: Context, record: MockExamRecord) {
        ensureLoaded(context)
        val updated = (_examsFlow.value.filterNot { it.id == record.id } + record)
            .sortedByDescending { it.examDateMillis }
        _examsFlow.value = updated
        persist(context, updated)
    }

    fun deleteExam(context: Context, examId: String) {
        ensureLoaded(context)
        val updated = _examsFlow.value.filterNot { it.id == examId }
        _examsFlow.value = updated
        persist(context, updated)
    }

    /**
     * Computes the Top-N score-draining weak topics across recent mock exams.
     */
    fun computeTopWeakTopics(
        records: List<MockExamRecord> = _examsFlow.value,
        limit: Int = 3,
    ): List<WeakTopicRadarItem> {
        data class Acc(var count: Int = 0, var lostNet: Double = 0.0)
        val map = LinkedHashMap<Pair<String, String>, Acc>()
        for (exam in records) {
            val penaltyPerWrong = 1.0 + (1.0 / exam.category.wrongPenaltyDivisor)
            for (subj in exam.subjects) {
                for (topic in subj.weakTopics) {
                    val key = subj.subject to topic.trim()
                    val acc = map.getOrPut(key) { Acc() }
                    acc.count += 1
                    acc.lostNet += penaltyPerWrong
                }
            }
        }
        return map.entries
            .map { (key, acc) ->
                WeakTopicRadarItem(
                    subject = key.first,
                    topic = key.second,
                    occurrences = acc.count,
                    estimatedLostNet = round(acc.lostNet * 100.0) / 100.0,
                )
            }
            .sortedWith(compareByDescending<WeakTopicRadarItem> { it.occurrences }.thenByDescending { it.estimatedLostNet })
            .take(limit)
    }

    /**
     * Closed Learning Loop:
     * Pushes all weak topics from a mock exam straight into Room ErrorQuestionDao
     * so they immediately enter the Hata Kumbarası + FSRS spaced-repetition queue.
     */
    suspend fun pushWeakTopicsToErrorBankAndFsrs(
        context: Context,
        record: MockExamRecord,
    ): Int = withContext(Dispatchers.IO) {
        if (record.syncedToErrorBank) return@withContext 0
        val dao = SharkMentorDatabase.getDatabase(context.applicationContext).errorQuestionDao()
        var inserted = 0
        val now = System.currentTimeMillis()
        for (subj in record.subjects) {
            for (topic in subj.weakTopics) {
                val cleanTopic = topic.trim()
                if (cleanTopic.isEmpty()) continue
                dao.insertQuestion(
                    ErrorQuestionEntity(
                        subject = subj.subject,
                        questionImageUri = "exam_topic://${record.id}/${subj.subject}/$cleanTopic",
                        topic = cleanTopic,
                        aiTopic = "${record.title} · $cleanTopic",
                        dueDateMillis = now,
                        createdAtMillis = now,
                        lastModifiedMillis = now,
                    )
                )
                inserted++
            }
        }
        if (inserted > 0) {
            saveExam(context, record.copy(syncedToErrorBank = true))
        }
        inserted
    }

    private fun persist(context: Context, records: List<MockExamRecord>) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_RECORDS_JSON, gson.toJson(records)).apply()
    }
}
