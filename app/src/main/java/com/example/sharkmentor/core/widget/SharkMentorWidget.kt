package com.example.sharkmentor.core.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.example.sharkmentor.MainActivity
import com.example.sharkmentor.R
import com.example.sharkmentor.ui.navigation.SmartNavigationResolver

/**
 * Mark 87 Next-Gen Android Home Screen Command Widget:
 * - Header: Live Streak (`🔥 Xg`) + Freeze Shield (`❄️ Y`) + Refresh
 * - Middle Context Strip (Medium/Expanded): Today's Calendar Headline + Next Coaching Task (only when Coaching Path enabled)
 * - Action Row: Today Focus Time + One-Tap Start Focus + One-Tap Birlikte Çalış Odası
 * - Expanded Footer: Daily Goal Progress Bar + Error Bank Queue Badge
 */
class SharkMentorWidget : GlanceAppWidget() {

    companion object {
        private val SIZE_COMPACT = DpSize(180.dp, 84.dp)
        private val SIZE_MEDIUM = DpSize(250.dp, 130.dp)
        private val SIZE_EXPANDED = DpSize(300.dp, 185.dp)
    }

    override val sizeMode: SizeMode = SizeMode.Responsive(
        setOf(SIZE_COMPACT, SIZE_MEDIUM, SIZE_EXPANDED)
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = WidgetUpdateManager.loadSnapshot(context)

        provideContent {
            GlanceTheme {
                WidgetLayout(snapshot = snapshot)
            }
        }
    }

    @Composable
    private fun WidgetLayout(snapshot: WidgetSnapshot) {
        val context = LocalContext.current
        val size = LocalSize.current
        val isCompact = size.height < 115.dp
        val isExpanded = size.height >= 165.dp

        val openPanelIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("EXTRA_TARGET_ROUTE", "dashboard_home")
        }
        val openCoStudyIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("EXTRA_TARGET_ROUTE", SmartNavigationResolver.ROUTE_CO_STUDY_ROOM)
        }
        val openCoachingPathIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("EXTRA_TARGET_ROUTE", SmartNavigationResolver.ROUTE_COACHING_ROADMAP)
        }
        val openErrorBankIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("EXTRA_TARGET_ROUTE", "error_bank")
        }
        val startFocusIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("EXTRA_START_FOCUS", true)
            putExtra("EXTRA_TARGET_ROUTE", "home")
        }

        val hasPending = snapshot.pendingReviews > 0
        val goalProgress = (snapshot.todayFocusMinutes.toFloat() / snapshot.dailyGoalMinutes.toFloat())
            .coerceIn(0f, 1f)
        val isTimerRunning = snapshot.timerState.isRunning

        Box(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(WidgetThemeTokens.DeepOceanBg)
                .cornerRadius(24.dp)
                .padding(if (isCompact) 10.dp else 12.dp)
                .clickable(actionStartActivity(openPanelIntent))
        ) {
            Column(modifier = GlanceModifier.fillMaxSize()) {
                // ── Top Header: Brand + Streak + Freeze Shield + Refresh ─────
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "SharkMentor",
                        style = TextStyle(
                            color = WidgetThemeTokens.OffWhite,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1
                    )

                    Spacer(modifier = GlanceModifier.defaultWeight())

                    // Live Streak Pill
                    Row(
                        modifier = GlanceModifier
                            .background(WidgetThemeTokens.WaterDropBg)
                            .cornerRadius(10.dp)
                            .padding(horizontal = 7.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "🔥 ${snapshot.streakCount}g",
                            style = TextStyle(
                                color = WidgetThemeTokens.WaterDropAqua,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1
                        )
                        if (snapshot.streakFreezeAvailable > 0) {
                            Spacer(modifier = GlanceModifier.width(4.dp))
                            Text(
                                text = "❄️${snapshot.streakFreezeAvailable}",
                                style = TextStyle(
                                    color = WidgetThemeTokens.OffWhite,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                maxLines = 1
                            )
                        }
                    }

                    Spacer(modifier = GlanceModifier.width(6.dp))

                    // Refresh Action Button (0 network calls)
                    Box(
                        modifier = GlanceModifier
                            .size(24.dp)
                            .background(WidgetThemeTokens.ElevatedCardBg)
                            .cornerRadius(12.dp)
                            .clickable(actionRunCallback<RefreshWidgetAction>()),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            provider = ImageProvider(R.drawable.ic_widget_refresh),
                            contentDescription = "Yenile",
                            modifier = GlanceModifier.size(13.dp),
                            colorFilter = ColorFilter.tint(WidgetThemeTokens.IceBlue)
                        )
                    }
                }

                // ── Middle Context Strip (Medium & Expanded): Calendar + Coaching Task ──
                if (!isCompact) {
                    Spacer(modifier = GlanceModifier.height(6.dp))
                    val hasCalendar = snapshot.nextCalendarTitle.isNotBlank()
                    val hasCoachingTask = snapshot.coachingPathEnabled && snapshot.nextCoachingTaskTitle.isNotBlank()

                    Row(
                        modifier = GlanceModifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Today's Calendar Pill
                        Box(
                            modifier = GlanceModifier
                                .defaultWeight()
                                .background(
                                    if (snapshot.nextCalendarUrgent) WidgetThemeTokens.AlertAmberBg
                                    else WidgetThemeTokens.ElevatedCardBg
                                )
                                .cornerRadius(10.dp)
                                .padding(horizontal = 8.dp, vertical = 5.dp)
                                .clickable(actionStartActivity(openPanelIntent))
                        ) {
                            val calText = if (hasCalendar) {
                                val prefix = if (snapshot.nextCalendarTimeLabel.isNotBlank()) {
                                    "${snapshot.nextCalendarTimeLabel} • "
                                } else ""
                                "📅 $prefix${snapshot.nextCalendarTitle}"
                            } else {
                                "📅 Bugün takvim sakin"
                            }
                            Text(
                                text = calText,
                                style = TextStyle(
                                    color = if (snapshot.nextCalendarUrgent) WidgetThemeTokens.AlertAmber
                                    else WidgetThemeTokens.OffWhite,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                maxLines = 1
                            )
                        }

                        if (hasCoachingTask) {
                            Spacer(modifier = GlanceModifier.width(6.dp))
                            Box(
                                modifier = GlanceModifier
                                    .defaultWeight()
                                    .background(WidgetThemeTokens.SoftCardBg)
                                    .cornerRadius(10.dp)
                                    .padding(horizontal = 8.dp, vertical = 5.dp)
                                    .clickable(actionStartActivity(openCoachingPathIntent))
                            ) {
                                Text(
                                    text = "🎯 ${snapshot.nextCoachingTaskSubject}: ${snapshot.nextCoachingTaskTitle}",
                                    style = TextStyle(
                                        color = WidgetThemeTokens.IceBlue,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = GlanceModifier.height(7.dp))

                // ── Main 3-Card Action Row: Today Focus | Quick Focus | Birlikte Çalış ──
                Row(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .defaultWeight(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Card 1: Today Focus Duration
                    Box(
                        modifier = GlanceModifier
                            .defaultWeight()
                            .fillMaxHeight()
                            .background(WidgetThemeTokens.ElevatedCardBg)
                            .cornerRadius(14.dp)
                            .padding(6.dp)
                            .clickable(actionStartActivity(openPanelIntent)),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = WidgetUpdateManager.formatMinutesCompact(snapshot.todayFocusMinutes),
                                style = TextStyle(
                                    color = WidgetThemeTokens.OffWhite,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                maxLines = 1
                            )
                            Text(
                                text = "Bugün Odak",
                                style = TextStyle(
                                    color = WidgetThemeTokens.MutedBlue,
                                    fontSize = 10.sp
                                ),
                                maxLines = 1
                            )
                        }
                    }

                    Spacer(modifier = GlanceModifier.width(7.dp))

                    // Card 2: One-Tap Start / Resume Focus Timer
                    Box(
                        modifier = GlanceModifier
                            .defaultWeight()
                            .fillMaxHeight()
                            .background(
                                if (isTimerRunning) WidgetThemeTokens.OceanTeal else WidgetThemeTokens.SignaturePurple
                            )
                            .cornerRadius(14.dp)
                            .padding(6.dp)
                            .clickable(actionStartActivity(startFocusIntent)),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Image(
                                provider = ImageProvider(R.drawable.ic_widget_bolt),
                                contentDescription = "Sayaç",
                                modifier = GlanceModifier.size(15.dp),
                                colorFilter = ColorFilter.tint(
                                    if (isTimerRunning) WidgetThemeTokens.DarkOnAccent else WidgetThemeTokens.OffWhite
                                )
                            )
                            Spacer(modifier = GlanceModifier.height(2.dp))
                            Text(
                                text = if (isTimerRunning) "Aktif" else "Odaklan",
                                style = TextStyle(
                                    color = if (isTimerRunning) WidgetThemeTokens.DarkOnAccent else WidgetThemeTokens.OffWhite,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                maxLines = 1
                            )
                        }
                    }

                    Spacer(modifier = GlanceModifier.width(7.dp))

                    // Card 3: One-Tap Birlikte Çalış Odası
                    Box(
                        modifier = GlanceModifier
                            .defaultWeight()
                            .fillMaxHeight()
                            .background(WidgetThemeTokens.SoftCardBg)
                            .cornerRadius(14.dp)
                            .padding(6.dp)
                            .clickable(actionStartActivity(openCoStudyIntent)),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "🎧",
                                style = TextStyle(fontSize = 14.sp),
                                maxLines = 1
                            )
                            Spacer(modifier = GlanceModifier.height(1.dp))
                            Text(
                                text = "Birlikte",
                                style = TextStyle(
                                    color = WidgetThemeTokens.IceBlue,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                maxLines = 1
                            )
                        }
                    }
                }

                // ── Expanded Footer: Daily Goal Bar + Error Bank Badge ───────
                if (isExpanded) {
                    Spacer(modifier = GlanceModifier.height(7.dp))
                    Row(
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .background(WidgetThemeTokens.ElevatedCardBg)
                            .cornerRadius(12.dp)
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = GlanceModifier.defaultWeight()) {
                            Row(
                                modifier = GlanceModifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Günlük Hedef",
                                    style = TextStyle(
                                        color = WidgetThemeTokens.MutedBlue,
                                        fontSize = 10.sp
                                    ),
                                    maxLines = 1
                                )
                                Spacer(modifier = GlanceModifier.defaultWeight())
                                Text(
                                    text = "${snapshot.todayFocusMinutes}/${snapshot.dailyGoalMinutes} dk",
                                    style = TextStyle(
                                        color = WidgetThemeTokens.OffWhite,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    maxLines = 1
                                )
                            }
                            Spacer(modifier = GlanceModifier.height(4.dp))
                            LinearProgressIndicator(
                                progress = goalProgress,
                                modifier = GlanceModifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .cornerRadius(3.dp),
                                color = WidgetThemeTokens.IceBlue,
                                backgroundColor = WidgetThemeTokens.TrackBg
                            )
                        }

                        Spacer(modifier = GlanceModifier.width(8.dp))

                        Box(
                            modifier = GlanceModifier
                                .background(if (hasPending) WidgetThemeTokens.AlertAmberBg else WidgetThemeTokens.SuccessGreenBg)
                                .cornerRadius(10.dp)
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                .clickable(actionStartActivity(openErrorBankIntent))
                        ) {
                            Text(
                                text = if (hasPending) "${snapshot.pendingReviews} Tekrar" else "Temiz ✓",
                                style = TextStyle(
                                    color = if (hasPending) WidgetThemeTokens.AlertAmber else WidgetThemeTokens.SuccessGreen,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

class SharkMentorWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = SharkMentorWidget()
}
