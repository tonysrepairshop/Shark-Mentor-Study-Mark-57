package com.example.sharkmentor.ui.plans.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.sharkmentor.core.ai.ApiKeyRotator
import com.example.sharkmentor.core.ai.GeminiAiFactory
import com.example.sharkmentor.core.ai.GeminiRestClient
import com.example.sharkmentor.core.ai.UserAiPreferences
import com.example.sharkmentor.core.util.GoogleServicesHelper
import com.example.sharkmentor.data.local.SharkMentorDatabase
import com.example.sharkmentor.data.local.entity.InstitutionScheduleEntity
import com.example.sharkmentor.data.local.entity.PlanEntity
import com.example.sharkmentor.data.local.entity.TargetEntity
import com.example.sharkmentor.data.local.entity.TargetPeriod
import com.example.sharkmentor.data.local.entity.TargetType
import com.example.sharkmentor.data.remote.GeminiRepository
import com.example.sharkmentor.data.remote.ScannedTaskDto
import com.example.sharkmentor.data.repository.PlanRepository
import com.example.sharkmentor.data.repository.PlanRepositoryImpl
import com.example.sharkmentor.ui.plans.model.*
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import java.util.UUID

sealed interface PlannerUiState {
    object Idle : PlannerUiState
    object Loading : PlannerUiState
    data class Success(val summary: String) : PlannerUiState
    data class Error(val message: String) : PlannerUiState
}

class AiStudyPlannerViewModel(application: Application) : AndroidViewModel(application) {

    private val firestore get() = GoogleServicesHelper.getFirebaseFirestore(getApplication())
    private val auth get() = GoogleServicesHelper.getFirebaseAuth(getApplication())
    private val gson = Gson()

    private val database = SharkMentorDatabase.getDatabase(application)
    private val repository = PlanRepository(database.targetDao(), database.sessionDao(), database.planFolderDao())

    private val _uiState = MutableStateFlow<PlannerUiState>(PlannerUiState.Idle)
    val uiState: StateFlow<PlannerUiState> = _uiState.asStateFlow()

    private val _activePlans = MutableStateFlow<List<PlanItem>>(emptyList())
    val activePlans: StateFlow<List<PlanItem>> = _activePlans.asStateFlow()

    private val _isOrganizing = MutableStateFlow(false)
    val isOrganizing: StateFlow<Boolean> = _isOrganizing.asStateFlow()

    private var isPlanGenerationInProgress = false

    init {
        fetchActivePlans()
    }

    fun fetchActivePlans() {
        val uid = GoogleServicesHelper.getCurrentUser(auth, getApplication())?.uid ?: return
        firestore?.collection("students")?.document(uid)
            ?.collection("plans")
            ?.orderBy("dayOfWeek")
            ?.get()
            ?.addOnSuccessListener { snapshot ->
                if (snapshot == null) return@addOnSuccessListener
                val items = snapshot.documents.mapNotNull { it.toObject(PlanItem::class.java) }
                _activePlans.value = items
            }
    }

    fun togglePlanCompletion(planId: String, currentStatus: Boolean) {
        val nextStatus = !currentStatus
        val previousPlans = _activePlans.value
        _activePlans.value = previousPlans.map { item ->
            if (item.id == planId) item.copy(isCompleted = nextStatus) else item
        }
        val uid = GoogleServicesHelper.getCurrentUser(auth, getApplication())?.uid ?: return
        firestore?.collection("students")?.document(uid)
            ?.collection("plans")?.document(planId)
            ?.set(
                mapOf("completed" to nextStatus, "isCompleted" to nextStatus),
                com.google.firebase.firestore.SetOptions.merge()
            )
            ?.addOnSuccessListener {
                com.example.sharkmentor.core.coaching.StudentDossierManager.syncInBackground(getApplication())
            }
            ?.addOnFailureListener {
                _activePlans.value = previousPlans
            }
    }

    fun organizeWeeklyPlan() {
        viewModelScope.launch(Dispatchers.IO) {
            if (_isOrganizing.value) return@launch
            _isOrganizing.value = true

            val uid = GoogleServicesHelper.getCurrentUser(auth, getApplication())?.uid ?: run {
                _isOrganizing.value = false
                return@launch
            }
            val db = firestore ?: run {
                _isOrganizing.value = false
                return@launch
            }

            val currentPlans = _activePlans.value
            if (currentPlans.isEmpty()) {
                _isOrganizing.value = false
                return@launch
            }

            // Sort each subject's topics across the week in canonical curriculum order (e.g. Fonksiyonlar before Türev)
            val localTopicGoals = runCatching { database.goalsDao().getAllTopicsRaw() }.getOrDefault(emptyList())
            val gatedPlans = currentPlans.map { item ->
                val gate = com.example.sharkmentor.core.coaching.BookCampManager.enforcePrerequisiteFoundationGate(
                    subject = item.subject,
                    requestedTopic = item.topic,
                    studentTopicGoals = localTopicGoals
                )
                item.copy(topic = gate.effectiveTopic)
            }
            val curriculumReorderedBySubject = gatedPlans
                .groupBy { it.subject.lowercase() }
                .values
                .flatMap { subjectTasks ->
                    val sortedByDaySlots = subjectTasks.sortedWith(compareBy<PlanItem> { it.dayOfWeek }.thenBy { it.timeSlot })
                    val sortedTopics = subjectTasks.sortedBy {
                        com.example.sharkmentor.core.coaching.BookCampManager.canonicalTopicIndex(it.subject, it.topic)
                    }
                    sortedByDaySlots.mapIndexed { idx, slotItem ->
                        val topicSource = sortedTopics[idx]
                        slotItem.copy(
                            topic = topicSource.topic,
                            targetQuestions = topicSource.targetQuestions,
                            focusStrategy = topicSource.focusStrategy
                        )
                    }
                }

            val organized: List<PlanItem> = curriculumReorderedBySubject
                .groupBy { it.dayOfWeek }
                .toSortedMap()
                .flatMap { (_, dayTasks) ->
                    dayTasks
                        .sortedWith(
                            compareBy<PlanItem> { it.isCompleted }
                                .thenBy {
                                    com.example.sharkmentor.core.coaching.BookCampManager.canonicalTopicIndex(it.subject, it.topic)
                                }.thenByDescending { it.targetQuestions }
                                .thenBy { it.subject }
                        )
                        .map { item ->
                            item.copy(timeSlot = normalizeToFlexibleDurationSlot(item.timeSlot))
                        }
                }

            // 1. Instant local update
            _activePlans.value = organized

            // 2. Mirror organized flexible schedule into Room PlanDao & StudentDossier
            runCatching {
                val planRepoImpl = PlanRepositoryImpl(database.planDao(), database.pendingDeletionDao())
                val dtos = organized.map { item ->
                    ScannedTaskDto(
                        dayOfWeek = item.dayOfWeek.coerceIn(1, 7),
                        scheduledTime = normalizeToFlexibleDurationSlot(item.timeSlot),
                        subject = item.subject,
                        topic = item.topic,
                        targetQuestions = if (item.targetQuestions > 0) item.targetQuestions else 30
                    )
                }
                planRepoImpl.saveAiPlannerSchedule(dtos)
                com.example.sharkmentor.core.coaching.StudentDossierManager.syncInBackground(getApplication())
            }

            // 3. Persist to Firestore
            try {
                val plansCollection = db
                    .collection("students").document(uid)
                    .collection("plans")

                val batch = db.batch()

                // Delete current week's entries
                currentPlans.forEach { item ->
                    batch.delete(plansCollection.document(item.id))
                }

                // Write organized entries
                organized.forEach { item ->
                    batch.set(plansCollection.document(item.id), item)
                }

                batch.commit().await()
                com.example.sharkmentor.service.sync.SyncWorker.enqueueImmediateSync(getApplication())
                _uiState.value = PlannerUiState.Success("Plan esnek bloklarla başarıyla organize edildi.")
            } catch (e: Exception) {
                _uiState.value = PlannerUiState.Error("Plan organize edilirken hata: ${e.localizedMessage}")
            } finally {
                _isOrganizing.value = false
            }
        }
    }

    private suspend fun executeWithKeyRotation(promptText: String, systemPrompt: String): String {
        val raw = com.example.sharkmentor.core.ai.MultiProviderAiClient.executeUnifiedTextPrompt(
            context = getApplication(),
            systemPrompt = systemPrompt,
            userPrompt = promptText,
            temperature = 0.2f,
            maxTokens = 8192,
            responseJson = true,
            timeoutMs = 55_000L,
            forceBuiltInOnly = true
        )
        val cleanJson = GeminiRestClient.extractCleanJsonString(raw)
        if (cleanJson.isBlank()) {
            throw IllegalStateException("Yapay zeka boş plan yanıtı döndürdü.")
        }
        return cleanJson
    }

    fun generateWeeklyPlan(userCustomNote: String) {
        if (isPlanGenerationInProgress) {
            Log.w("AiStudyPlanner", "Plan generation already active. Ignoring duplicate request.")
            return
        }
        isPlanGenerationInProgress = true

        viewModelScope.launch(Dispatchers.IO) {
            try {
            _uiState.value = PlannerUiState.Loading
            val uid = GoogleServicesHelper.getCurrentUser(auth, getApplication())?.uid ?: run {
                _uiState.value = PlannerUiState.Error("Kullanıcı oturumu bulunamadı.")
                return@launch
            }
            val db = firestore ?: run {
                _uiState.value = PlannerUiState.Error("Veritabanına erişilemedi.")
                return@launch
            }

            UserAiPreferences.initialize(getApplication())
            // Real Coaching planner strictly uses built-in Shark AI keys + Firebase Proxy (gemini-3.6-flash / 3.5-flash-lite)
            if (com.example.sharkmentor.core.ai.GeminiAiFactory.resolveBuiltInOnlyKeys().isEmpty() &&
                !ApiKeyRotator.hasAnyGeminiKey(getApplication())
            ) {
                _uiState.value = PlannerUiState.Error("Yerleşik Shark AI anahtarı tanımlanmamış.")
                return@launch
            }

            try {
                // 1. Fetch competencies, local Room topic mastery, goal, live plan audit, and past schedules in parallel
                val appCtx = getApplication<Application>()
                val scheduleDao = database.institutionScheduleDao()
                val localTopicGoals = runCatching { database.goalsDao().getAllTopicsRaw() }.getOrDefault(emptyList())
                val (compDocs, goalDoc, currentSchedules) = coroutineScope {
                    val compDeferred = async {
                        db.collection("students").document(uid)
                            .collection("competencies").limit(80).get().await()
                    }
                    val goalDeferred = async {
                        db.collection("students").document(uid)
                            .collection("goals").document("active").get().await()
                    }
                    val schedulesDeferred = async { scheduleDao.getAllSchedules() }
                    Triple(compDeferred.await(), goalDeferred.await(), schedulesDeferred.await())
                }
                val remoteCompetencies = compDocs.documents.mapNotNull { it.toObject(TopicCompetency::class.java) }
                val localCompetencies = localTopicGoals.map {
                    TopicCompetency(subject = it.subject, topicName = it.topic, level = it.currentLevel)
                }
                val mergedCompetencies = (localCompetencies + remoteCompetencies)
                    .distinctBy { "${it.subject.lowercase()}_${it.topicName.lowercase()}" }

                // Filter to top 15 weak competencies (weakest scores first)
                val prunedCompetencies = mergedCompetencies
                    .filter { it.level <= 3 }
                    .sortedWith(
                        compareBy<TopicCompetency> { it.level }
                            .thenBy { com.example.sharkmentor.core.coaching.BookCampManager.canonicalTopicIndex(it.subject, it.topicName) }
                    )
                    .take(15)

                val activeGoal = goalDoc.toObject(UserGoal::class.java) ?: UserGoal()

                // Capture COMPLETE live plan completion audit (Room PlanDao / StudyPlanDao / Targets + fallback _activePlans)
                val rawRoomAudit = com.example.sharkmentor.core.coaching.PlanProgressAuditor.captureFromDatabase(appCtx)
                val effectivePlanAudit = if (rawRoomAudit.hasAnyTasks) {
                    rawRoomAudit
                } else if (_activePlans.value.isNotEmpty()) {
                    val fallbackEntities = _activePlans.value.mapIndexed { idx, p ->
                        PlanEntity(
                            id = p.id,
                            folderId = "active_plans_cloud",
                            title = p.topic.ifBlank { p.subject },
                            subject = p.subject,
                            topic = p.topic,
                            dayOfWeek = p.dayOfWeek.coerceIn(1, 7),
                            scheduledTime = p.timeSlot,
                            targetQuestions = p.targetQuestions,
                            isCompleted = p.isCompleted,
                            orderIndex = idx
                        )
                    }
                    com.example.sharkmentor.core.coaching.PlanProgressAuditor.auditPlanEntities(
                        folderTitle = "Aktif Çalışma Planı",
                        tasks = fallbackEntities
                    )
                } else {
                    rawRoomAudit
                }

                val scheduleConstraintsPrompt = (1..7).map { dayIndex ->
                    val dayName = getDayName(dayIndex)
                    val classes = currentSchedules.filter { it.dayOfWeek == dayIndex }
                    val blockedTimes = classes.map { "${it.startTime}-${it.endTime} (${it.subject})" }
                    "GÜN $dayIndex ($dayName): ${if (blockedTimes.isEmpty()) "Serbest Gün" else blockedTimes.joinToString(", ")}"
                }.joinToString("\n")

                com.example.sharkmentor.core.coaching.StudentDossierManager.ensureLoaded(appCtx)
                val targetCompassPrompt = runCatching {
                    if (com.example.sharkmentor.core.coaching.StudentDossierManager.shouldAttachDossier(
                            com.example.sharkmentor.core.coaching.DossierAiChannel.PLAN_ADD_AI
                        )
                    ) {
                        val baseDossier = com.example.sharkmentor.core.coaching.StudentDossierManager.dossier.value
                        val liveDossier = if (effectivePlanAudit.hasAnyTasks) {
                            baseDossier.copy(
                                activePlanTitle = effectivePlanAudit.folderTitle,
                                completedPlanTasks = effectivePlanAudit.completedTasks.take(60).map { item ->
                                    com.example.sharkmentor.core.coaching.DossierPlanTaskSnapshot(
                                        dayOfWeek = item.dayOfWeek,
                                        subject = item.subject,
                                        topic = item.topic,
                                        targetQuestions = item.targetQuestions,
                                        isCompleted = true
                                    )
                                },
                                incompletePlanTasks = effectivePlanAudit.incompleteTasks.take(60).map { item ->
                                    com.example.sharkmentor.core.coaching.DossierPlanTaskSnapshot(
                                        dayOfWeek = item.dayOfWeek,
                                        subject = item.subject,
                                        topic = item.topic,
                                        targetQuestions = item.targetQuestions,
                                        isCompleted = false
                                    )
                                }
                            )
                        } else baseDossier
                        com.example.sharkmentor.core.coaching.StudentDossierManager.buildAnonymizedDossierPrompt(liveDossier)
                    } else {
                        val compass = com.example.sharkmentor.core.coaching.CoachingEngine.buildAiSystemCompassPrompt(appCtx)
                        val auditBlock = com.example.sharkmentor.core.coaching.PlanProgressAuditor.buildAiPlanAuditPrompt(effectivePlanAudit)
                        if (auditBlock.isNotBlank()) "$compass\n\n$auditBlock" else compass
                    }
                }.getOrDefault("")

                val mark67CoachingContext = runCatching {
                    com.example.sharkmentor.core.coaching.BookCampManager.ensureLoaded(appCtx)
                    com.example.sharkmentor.core.coaching.BookCoachingRoleManager.ensureLoaded(appCtx)
                    com.example.sharkmentor.core.coaching.AiCoachLedgerManager.ensureLoaded(appCtx)
                    val allResources = database.goalsDao().getAllResourcesRaw()
                    val verifiedIds = com.example.sharkmentor.core.coaching.BookCampManager.bindingsByResourceId.value
                        .filterValues { it.hasVerifiedVideoSupport }.keys
                    val rolesPrompt = com.example.sharkmentor.core.coaching.BookCoachingRoleManager.buildAiBookRolesPrompt(
                        resources = allResources,
                        assignments = com.example.sharkmentor.core.coaching.BookCoachingRoleManager.assignmentsByResourceId.value,
                        verifiedVideoResourceIds = verifiedIds
                    )
                    val syncedLedger = com.example.sharkmentor.core.coaching.AiCoachLedgerManager.syncWithErrorBank(appCtx)
                    val ledgerPrompt = com.example.sharkmentor.core.coaching.AiCoachLedgerManager.buildAiLedgerPrompt(syncedLedger)
                    listOf(rolesPrompt, ledgerPrompt).filter { it.isNotBlank() }.joinToString("\n\n")
                }.getOrDefault("")

                val allResourcesForBalancer = runCatching { database.goalsDao().getAllResourcesRaw() }.getOrDefault(emptyList())
                val verifiedVideoIdsForBalancer = com.example.sharkmentor.core.coaching.BookCampManager.bindingsByResourceId.value
                    .filterValues { it.hasVerifiedVideoSupport }.keys
                val bookAssignmentsForBalancer = com.example.sharkmentor.core.coaching.BookCoachingRoleManager.assignmentsByResourceId.value
                val dueReviewsList = com.example.sharkmentor.core.coaching.AiCoachLedgerManager.getDueReviewTopics(
                    com.example.sharkmentor.core.coaching.AiCoachLedgerManager.ledger.value
                )
                val errorHintsForBalancer = runCatching {
                    val nowMs = System.currentTimeMillis()
                    database.errorQuestionDao().getAllQuestionsRaw()
                        .filter { it.dueDateMillis <= nowMs + 7L * 86_400_000L || it.reps < 3 }
                        .groupBy { "${it.subject}::${it.aiTopic?.takeIf { t -> t.isNotBlank() } ?: it.topic}" }
                        .values
                        .mapNotNull { list ->
                            val first = list.firstOrNull() ?: return@mapNotNull null
                            val resolvedTopic = first.aiTopic?.takeIf { it.isNotBlank() } ?: first.topic
                            com.example.sharkmentor.core.coaching.ErrorTopicHint(
                                subject = first.subject,
                                topic = resolvedTopic,
                                dueCount = list.size
                            )
                        }
                }.getOrDefault(emptyList())

                val prerequisiteMapPrompt = com.example.sharkmentor.core.coaching.TopicPrerequisiteGraph
                    .buildCompactPrerequisitePrompt(localTopicGoals)

                val wdGoalMins = com.example.sharkmentor.core.coaching.CoachingEngine.weekdayGoalMinutes.value
                val weGoalMins = com.example.sharkmentor.core.coaching.CoachingEngine.weekendGoalMinutes.value
                val promptHoursOverride = com.example.sharkmentor.core.coaching.PlanHourAndDiversityBalancer
                    .detectExplicitDailyHoursFromPrompt(userCustomNote)
                val effectiveWdMins = promptHoursOverride?.first ?: wdGoalMins
                val effectiveWeMins = promptHoursOverride?.second ?: weGoalMins
                val wdBlocksTarget = ((effectiveWdMins + 45) / 90).coerceIn(2, 12)
                val weBlocksTarget = ((effectiveWeMins + 45) / 90).coerceIn(2, 12)

                // 2. System Instruction
                val systemPrompt = """
                    Sen SharkMentor'un kıdemli pedagojik planlama motorusun.
                    GÖREV: Öğrencinin konu yetkinliklerine, anonim öğrenci dosyasına, ders bazlı kitap rollerine, 1-3-7/Aylık tekrar takvimine, mevcut plan tamamlama/eksik denetimine, hedef üniversite/bölüm/sıralama pusulasına ve seçtiği günlük çalışma saatine dayanarak 7 günlük (Pazartesi=1 .. Pazar=7) dengeli ve esnek çalışma planı hazırla.

                    $targetCompassPrompt

                    $mark67CoachingContext

                    $prerequisiteMapPrompt

                    ÖĞRENCİNİN KİLİTLİ OKUL/DERS SAATLERİ (Yalnızca yoğunluk dengelemesi için referans):
                    $scheduleConstraintsPrompt

                    KESİN TALİMATLAR:
                    1. ESNEK SÜRE ZORUNLULUĞU: 'timeSlot' alanına ASLA '09:00 - 10:30' veya '10:00 - 11:30' gibi katı saat aralığı YAZMA! Her görev için yalnızca esnek süre etiketi yaz: örn. "Esnek • 90 dk", "Esnek • 60 dk", "Esnek • 75 dk". Öğrenci gün içinde kendi müsait anında esnek olarak tamamlayabilsin.
                    2. SEÇİLEN HEDEF SAATİNE MUTLAK SAYGI: Öğrencinin günlük hedefi hafta içi ${effectiveWdMins / 60} saat (${effectiveWdMins} dk, ~$wdBlocksTarget etüt bloğu), hafta sonu ${effectiveWeMins / 60} saat (${effectiveWeMins} dk, ~$weBlocksTarget etüt bloğu). Her günün toplam dakikasını MUTLAKA bu hedefe tam doldur — ASLA 6-7 saatte kesme!
                    3. 7 GÜN & ÇOKLU DERS DENGESİ: Görevleri Pazartesi'den Pazar'a (1..7) tüm haftaya dengeli dağıt. Görevleri ASLA tek güne (örn. sadece Pazar) veya tek derse (örn. sadece Matematik) yığma! Kullanıcı açıkça "sadece tek ders" demedikçe her gün en az 2-3 farklı ders dengesi kur.
                    4. KÜMÜLATİF EKSİK DEVRİ, KİTAP ROLLERİ VE 1-3-7 TEKRAR DİSİPLİNİ:
                       - 'incompleteCarryOverTasks' listesindeki tamamlanmamış/eksik görevleri yeni haftanın ilk günlerine (Gün 1-3) öncelikli devret.
                       - Yeni bir konuyu o dersin #1 Konu/Video kaynağından verip AYNI HAFTA içinde #1 İlerleme/Soru kaynağından soru pekiştirmesi ekle (asla tüm haftayı tek video kitabıyla sorusuz doldurma).
                       - Vadesi gelen 1-3-7 ve Aylık tekrarları o dersin Tekrar Kaynakları (#1, #2, #3...) ve Hata Bankası soruları ile plana yerleştir.
                       - PASİF kitapları plana ASLA yazma; daha önce öğrenilmiş/tamamlanmış konuları (hakimiyet > 2/5) sıfırdan konu anlatımı gibi tekrar tekrar yazma.

                    EK KURALLAR (Müfredat Bütünlüğü, Ön Koşul Zemini ve Eksik Konu Takibi):
                    - MÜFREDAT SIRALAMASI VE DERS BÜTÜNLÜĞÜ: Konuları ders içindeki pedagojik sırasına göre temelden zora diz. Asla ilk güne Fonksiyonlar veya Limit'ten önce Türev/İntegral, Trigonometri oturmadan Atışlar/Harmonik, Logaritma oturmadan pH/Asit-Baz Dengesi yazma.
                    - EKSİK KONUNUN PEŞİNİ BIRAKMA: Konu hakimiyetinde seviyesi 1 veya 2 olan zayıf konulara hafta içinde birden fazla etüt bloğu vererek ağırlık tanı.
                    - ZEMİN OTURTMADAN GEÇİRTME: Temel ön koşul konunun hakimiyeti düşükse ileri konuyu yazma, önce ön koşulu sağlamlaştır.
                    - Her çalışma bloğunda kitap adı + net konu başlığı ve uygun soru hedefi belirt.

                    ÇIKTI FORMATI:
                    Yalnızca belirtilen JSON şemasında çıktı ver. Fazlalık metin ekleme.
                    JSON Şeması:
                    {
                      "weeklyFocusSummary": "Bu haftaki stratejik yönelim özeti",
                      "schedule": [
                        {
                          "dayOfWeek": 1,
                          "timeSlot": "Esnek • 90 dk",
                          "subject": "AYT Kimya",
                          "topic": "Ferrum AYT Kimya: Modern Atom Teorisi [Konu Anlatım]",
                          "targetQuestions": 25,
                          "focusStrategy": "Konu Anlatım ve Aynı Hafta Pekiştirme"
                        }
                      ]
                    }
                """.trimIndent()

                val dueReviewsPayload = dueReviewsList.take(16).map { rec ->
                    mapOf(
                        "subject" to rec.subject,
                        "topic" to rec.topic,
                        "interval" to rec.currentIntervalLabel(),
                        "linkedErrorCount" to rec.linkedErrorCount
                    )
                }

                // 3. Prepare payload context with FULL structured completed vs incomplete carry-over + 1-3-7 due reviews
                val promptPayload = mapOf(
                    "userGoal" to activeGoal,
                    "weekdayTargetMinutes" to effectiveWdMins,
                    "weekendTargetMinutes" to effectiveWeMins,
                    "competencies" to prunedCompetencies,
                    "planCompletionPercent" to effectivePlanAudit.completionPercent,
                    "dueSpacedRepetitionReviews" to dueReviewsPayload,
                    "incompleteCarryOverTasks" to effectivePlanAudit.incompleteTasks.take(40).map {
                        mapOf(
                            "dayOfWeek" to it.dayOfWeek,
                            "subject" to it.subject,
                            "topic" to it.topic,
                            "targetQuestions" to it.targetQuestions,
                            "isOverdueOrDueToday" to it.isOverdueOrDueToday
                        )
                    },
                    "completedPlanTasks" to effectivePlanAudit.completedTasks.take(40).map {
                        mapOf(
                            "dayOfWeek" to it.dayOfWeek,
                            "subject" to it.subject,
                            "topic" to it.topic
                        )
                    },
                    "institutionSchedules" to currentSchedules.map {
                        mapOf(
                            "dayOfWeek" to it.dayOfWeek,
                            "startTime" to it.startTime,
                            "endTime" to it.endTime,
                            "subject" to it.subject
                        )
                    },
                    "studentNote" to userCustomNote
                )

                // 4. Enforce 60-Second Network & Execution Timeout with Multi-Key Rotation
                val jsonString = withTimeout(60_000L) {
                    executeWithKeyRotation(gson.toJson(promptPayload), systemPrompt)
                }
                val parsedResponse = gson.fromJson(jsonString, AiWeeklyPlanResponse::class.java)

                // Mark 88 Deterministic Validation & Balancing:
                // (a) Multi-hop & cross-subject prerequisite gatekeeping + foundation-to-advanced ordering
                // (b) Exact daily target hour respect (8-14h+ never silently capped at 6-7h!)
                // (c) Multi-subject diversity enforcement (no accidental all-Math days!)
                val balancedItems = com.example.sharkmentor.core.coaching.PlanHourAndDiversityBalancer.balanceWeeklyPlan(
                    rawTasks = parsedResponse.schedule.map { task ->
                        com.example.sharkmentor.core.coaching.BalancedPlanItem(
                            dayOfWeek = task.dayOfWeek,
                            subject = task.subject,
                            topic = task.topic,
                            scheduledTime = normalizeToFlexibleDurationSlot(task.timeSlot),
                            targetQuestions = task.targetQuestions,
                            focusStrategy = task.focusStrategy
                        )
                    },
                    weekdayGoalMinutes = effectiveWdMins,
                    weekendGoalMinutes = effectiveWeMins,
                    userPromptText = userCustomNote,
                    studentTopicGoals = localTopicGoals,
                    dueReviews = dueReviewsList,
                    errorBankTopics = errorHintsForBalancer,
                    activeResources = allResourcesForBalancer,
                    bookAssignments = bookAssignmentsForBalancer,
                    verifiedVideoIds = verifiedVideoIdsForBalancer,
                    examType = com.example.sharkmentor.core.coaching.CoachingEngine.targetContext.value.examType.ifBlank { "YKS" }
                )

                val validatedSchedule = balancedItems.map { item ->
                    PlanItemResponse(
                        dayOfWeek = item.dayOfWeek,
                        timeSlot = item.scheduledTime,
                        subject = item.subject,
                        topic = item.topic,
                        targetQuestions = item.targetQuestions,
                        focusStrategy = item.focusStrategy
                    )
                }

                // 5. PRIMARY PERSISTENCE: Save generated items into Room Database for instant UI rendering
                val tasksToSave = validatedSchedule.map { raw ->
                    val safeQuestions = if (raw.targetQuestions > 0) raw.targetQuestions else 30
                    val targetEntity = TargetEntity(
                        title = "${raw.subject} (${raw.timeSlot})",
                        description = "${raw.topic} - ${raw.focusStrategy}",
                        type = TargetType.SHORT_TERM,
                        period = TargetPeriod.DAILY,
                        deadlineMillis = System.currentTimeMillis() + (raw.dayOfWeek - 1) * 86_400_000L,
                        targetQuestions = safeQuestions,
                        priority = "HIGH",
                        category = raw.subject
                    )
                    Pair(targetEntity, listOf("${raw.topic} - ${raw.focusStrategy} ($safeQuestions Soru)"))
                }
                
                // Route through PlanRepository's Ai-Planner root folder logic
                repository.saveAiGeneratedPlan(tasksToSave, forceNewFolder = false)

                // Save directly into PlanFolder & PlanEntity tables for the 2-level Plan Workspace
                val planDao = database.planDao()
                val planRepoImpl = PlanRepositoryImpl(planDao, database.pendingDeletionDao())
                val scannedTasks = validatedSchedule.map { raw ->
                    val safeDay = when {
                        raw.dayOfWeek in 1..7 -> raw.dayOfWeek
                        raw.dayOfWeek == 0 -> 1
                        else -> ((raw.dayOfWeek % 7) + 1).coerceIn(1, 7)
                    }
                    val timeStr = normalizeToFlexibleDurationSlot(raw.timeSlot)
                    val safeQuestions = if (raw.targetQuestions > 0) raw.targetQuestions else 30

                    ScannedTaskDto(
                        dayOfWeek = safeDay,
                        scheduledTime = timeStr,
                        subject = raw.subject,
                        topic = raw.topic,
                        targetQuestions = safeQuestions
                    )
                }
                planRepoImpl.saveAiPlannerSchedule(scannedTasks)

                // Mirror to StudyPlanDao for full cross-screen synchronization
                runCatching {
                    val activeStudyPlan = com.example.sharkmentor.data.local.entity.ActivePlanEntity(
                        id = "CURRENT_ACTIVE_PLAN",
                        title = "AI Haftalık Plan",
                        strategyNote = parsedResponse.weeklyFocusSummary,
                        totalTargetQuestions = scannedTasks.sumOf { it.targetQuestions },
                        updatedAtTimestamp = System.currentTimeMillis()
                    )
                    val studyTasks = scannedTasks.map { dto ->
                        com.example.sharkmentor.data.local.entity.StudyTaskEntity(
                            localId = 0,
                            planId = "CURRENT_ACTIVE_PLAN",
                            dayName = getDayName(dto.dayOfWeek),
                            dayIndex = (dto.dayOfWeek - 1).coerceIn(0, 6),
                            time = dto.scheduledTime,
                            subject = dto.subject,
                            topic = dto.topic.ifBlank { dto.subject },
                            goal = "${dto.targetQuestions} Soru Hedefi",
                            isCompleted = false
                        )
                    }
                    database.studyPlanDao().replaceActivePlanWithTasks(activeStudyPlan, studyTasks)
                }

                // 6. SECONDARY PERSISTENCE: Save to Firestore & update local activePlans StateFlow immediately
                val batch = db.batch()
                val plansCollection = db.collection("students").document(uid).collection("plans")

                // Clear outdated active Firestore plans
                _activePlans.value.forEach { item ->
                    batch.delete(plansCollection.document(item.id))
                }

                // Insert newly minted intelligent items into Firestore
                val newlyCreatedPlanItems = validatedSchedule.map { raw ->
                    val newId = UUID.randomUUID().toString()
                    val entity = PlanItem(
                        id = newId,
                        dayOfWeek = raw.dayOfWeek.coerceIn(1, 7),
                        timeSlot = normalizeToFlexibleDurationSlot(raw.timeSlot),
                        subject = raw.subject,
                        topic = raw.topic,
                        targetQuestions = if (raw.targetQuestions > 0) raw.targetQuestions else 30,
                        focusStrategy = raw.focusStrategy,
                        isCompleted = false
                    )
                    batch.set(plansCollection.document(newId), entity)
                    entity
                }
                _activePlans.value = newlyCreatedPlanItems
                batch.commit().await()

                runCatching {
                    com.example.sharkmentor.core.coaching.AiCoachLedgerManager.recordWeeklySnapshotAndRollup(
                        context = appCtx,
                        audit = effectivePlanAudit,
                        summaryNote = parsedResponse.weeklyFocusSummary
                    )
                }
                com.example.sharkmentor.core.coaching.StudentDossierManager.syncInBackground(appCtx)
                com.example.sharkmentor.core.coaching.CoachingEngine.refreshTargetAndLedgerAsync(appCtx)
                com.example.sharkmentor.service.sync.SyncWorker.enqueueImmediateSync(appCtx)

                _uiState.value = PlannerUiState.Success(parsedResponse.weeklyFocusSummary)

            } catch (e: Exception) {
                val userMessage = when {
                    e is TimeoutCancellationException -> {
                        "Yapay zeka yanıt süresi aşıldı (60s). Lütfen tekrar deneyin."
                    }
                    e.message?.contains("PERMISSION_DENIED", ignoreCase = true) == true ||
                    e.message?.contains("unregistered callers", ignoreCase = true) == true -> {
                        "API erişim yetkisi reddedildi. Lütfen Gemini API anahtarınızı ve internet bağlantınızı doğrulayın."
                    }
                    e.message?.contains("MissingFieldException", ignoreCase = true) == true -> {
                        "Yapay zeka sunucusu ile iletişim kurulurken bir doğrulama hatası oluştu."
                    }
                    else -> e.localizedMessage ?: "Plan oluşturulurken bilinmeyen bir hata oluştu."
                }
                _uiState.value = PlannerUiState.Error(userMessage)
            } // Closes inner try-catch

            } finally {
                isPlanGenerationInProgress = false
            } // Closes outer try-finally
        } // Closes launch
    } // Closes generateWeeklyPlan

    private fun getDayName(dayOfWeek: Int): String {
        return when (dayOfWeek) {
            1 -> "Pazartesi"
            2 -> "Salı"
            3 -> "Çarşamba"
            4 -> "Perşembe"
            5 -> "Cuma"
            6 -> "Cumartesi"
            7 -> "Pazar"
            else -> "Bilinmiyor"
        }
    }

    private fun calculateAvailableStudySlots(
        classes: List<InstitutionScheduleEntity>,
        dayStartTime: String = "08:30",
        dayEndTime: String = "22:30"
    ): List<String> {
        if (classes.isEmpty()) {
            return listOf("09:00 - 12:30 (Sabah Etüdü)", "13:30 - 17:00 (Öğleden Sonra)", "18:30 - 21:00 (Akşam Tekrarı)")
        }

        val sorted = classes.sortedBy { it.startTime }
        val freeSlots = mutableListOf<String>()

        // Check gap before first class
        val firstClassStart = sorted.first().startTime
        if (getMinutesBetween(dayStartTime, firstClassStart) >= 60) {
            freeSlots.add("$dayStartTime -$firstClassStart (Sabah Hazırlık & Paragraf)")
        }

        // Dismissal gap calculation
        val lastClassEnd = sorted.maxOf { it.endTime }
        
        // Add 30-45 minutes buffer after school for transit/lunch
        val effectiveStudyStart = when {
            lastClassEnd <= "13:00" -> "13:30"
            lastClassEnd <= "15:30" -> "16:00"
            else -> lastClassEnd
        }

        if (effectiveStudyStart < "17:00") {
            freeSlots.add("$effectiveStudyStart - 15:30 (Öğleden Sonra 1. Blok)")
            freeSlots.add("15:45 - 17:00 (Öğleden Sonra 2. Blok)")
            freeSlots.add("18:30 - 20:30 (Akşam Pekiştirme & Soru)")
            freeSlots.add("20:45 - 22:30 (Gece Kapanış & Deneme Analizi)")
        } else {
            freeSlots.add("$effectiveStudyStart - 20:30 (Akşam Etüdü)")
            freeSlots.add("20:45 - 22:30 (Gece Kapanış)")
        }

        return freeSlots
    }

    private fun getMinutesBetween(start: String, end: String): Int {
        return try {
            val (h1, m1) = start.split(":").map { it.toInt() }
            val (h2, m2) = end.split(":").map { it.toInt() }
            (h2 * 60 + m2) - (h1 * 60 + m1)
        } catch (e: Exception) {
            0
        }
    }

    private fun normalizeToFlexibleDurationSlot(rawSlot: String): String {
        val clean = rawSlot.trim()
        if (clean.isBlank()) return "Esnek • 90 dk"
        val rangeMatch = Regex("""(\d{1,2}:\d{2})\s*[-–—]\s*(\d{1,2}:\d{2})""").find(clean)
        if (rangeMatch != null) {
            val mins = getMinutesBetween(rangeMatch.groupValues[1], rangeMatch.groupValues[2])
                .let { if (it in 20..240) it else 90 }
            return "Esnek • $mins dk"
        }
        return clean
    }
}
