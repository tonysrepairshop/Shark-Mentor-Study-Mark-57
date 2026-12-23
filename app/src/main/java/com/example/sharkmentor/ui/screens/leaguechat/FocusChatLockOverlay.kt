package com.example.sharkmentor.ui.screens.leaguechat

import com.example.sharkmentor.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.sharkmentor.core.league.SharkLeagueTimeSyncHelper
import com.example.sharkmentor.core.service.FocusTimerService
import com.example.sharkmentor.core.util.SessionManager
import com.example.sharkmentor.data.focus.FocusSessionManager
import com.example.sharkmentor.ui.theme.SharkDesignTokens

/**
 * Full-screen overlay shown over chat screens strictly while [FocusTimerService] is actively
 * focusing (never during pause, break, or stale post-stop SharedPreferences leftovers).
 */
@Composable
fun FocusChatLockOverlay(
    onReturnToStudy: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val focusSessionManager = remember(context) { FocusSessionManager(context.applicationContext) }

    val timerState by FocusTimerService.timerStateFlow.collectAsStateWithLifecycle()
    val sessionManagerRunning by FocusSessionManager.isRunningFlow.collectAsStateWithLifecycle()
    val sessionTimerRunning by SessionManager.isTimerRunning.collectAsStateWithLifecycle()

    val lockState = remember(
        timerState,
        sessionManagerRunning,
        sessionTimerRunning
    ) {
        SharkLeagueTimeSyncHelper.resolveFocusChatLockState(
            timerState = timerState,
            isServiceRunning = FocusTimerService.isServiceRunning,
            fallbackManagerRunning = sessionManagerRunning,
            fallbackSessionTimerRunning = sessionTimerRunning,
            fallbackSubject = focusSessionManager.getActiveSubject()
        )
    }

    // Auto-heal stale SharedPreferences / SessionManager flags if service stopped or died
    LaunchedEffect(lockState.shouldClearStaleFallback) {
        if (lockState.shouldClearStaleFallback) {
            focusSessionManager.endSession()
            SessionManager.setTimerRunning(false)
        }
    }

    if (!lockState.isLocked) return

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.62f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = SharkDesignTokens.CardShape,
            color = SharkDesignTokens.groupedSurfaceColor(),
            border = SharkDesignTokens.cardBorder()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(60.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = "Sohbet Kilitli",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                }

                Text(
                    text = stringResource(R.string.hig_odak_kilidi_aktif_e6b2),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = stringResource(R.string.hig_odak_seansi_bitene_veya_0e76),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Surface(
                    shape = SharkDesignTokens.ButtonShape,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Timer,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "${lockState.subjectLabel} · ${lockState.formattedTime}",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Button(
                    onClick = onReturnToStudy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = SharkDesignTokens.ButtonShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.Timer,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.hig_calismaya_don_69f5), fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
