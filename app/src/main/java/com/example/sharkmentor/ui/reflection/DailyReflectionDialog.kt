package com.example.sharkmentor.ui.reflection

import com.example.sharkmentor.ui.theme.sharkHapticClick
import com.example.sharkmentor.R
import androidx.compose.ui.res.stringResource
import com.example.sharkmentor.ui.theme.SharkScale
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DailyReflectionDialog(
    onDismiss: () -> Unit,
    onSubmit: (score: Int, note: String, monthlyNet: String?) -> Unit
) {
    var score by remember { mutableStateOf(0) }
    var note by remember { mutableStateOf("") }
    var monthlyNet by remember { mutableStateOf("") }
    val maxChars = 400
    
    val calendar = Calendar.getInstance()
    val isLastDayOfMonth = calendar.get(Calendar.DAY_OF_MONTH) == calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
    var isMonthlyNetExpanded by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
                .padding(bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(R.string.hig_gunun_bilissel_degerlendirmesi_06e6),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                modifier = Modifier.padding(bottom = 16.dp)
            )

            Text(
                text = "Bugünkü çalışma odak ve verimini nasıl değerlendiriyorsun?",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(bottom = 24.dp)
            )

            // 1-10 Score Selector
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                items((1..10).toList()) { index ->
                    val isSelected = score == index
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(
                                if (isSelected) MaterialTheme.colorScheme.primary 
                                else MaterialTheme.colorScheme.surfaceVariant
                            )
                            .clickable { score = index },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = index.toString(),
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary 
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            OutlinedTextField(
                value = note,
                onValueChange = { if (it.length <= maxChars) note = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp),
                label = { Text("Bugün nasıldı?") },
                placeholder = { Text(stringResource(R.string.hig_zorlandigin_konular_hislerin_v_a449)) },
                supportingText = {
                    Text(
                        text = "${note.length} / $maxChars",
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = androidx.compose.ui.text.style.TextAlign.End
                    )
                },
                shape = RoundedCornerShape(SharkScale.RadiusMD)
            )

            Spacer(modifier = Modifier.height(16.dp))
            
            if (isLastDayOfMonth) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateContentSize()
                        .clickable { isMonthlyNetExpanded = !isMonthlyNetExpanded },
                    shape = RoundedCornerShape(SharkScale.RadiusMD),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = stringResource(R.string.hig_ay_sonu_deneme_netleri_414c),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        if (isMonthlyNetExpanded) {
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = monthlyNet,
                                onValueChange = { monthlyNet = it },
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text(stringResource(R.string.hig_net_ozeti_orn_tyt_c4ce)) },
                                shape = RoundedCornerShape(SharkScale.RadiusSM)
                            )
                        } else {
                            Text(stringResource(R.string.hig_aylik_deneme_netlerinizi_girme_f806), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }

            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = RoundedCornerShape(SharkScale.RadiusSM),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = stringResource(R.string.hig_not_bu_puan_sisteme_dd6d),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(12.dp)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = sharkHapticClick({ onSubmit(score, note, if (isLastDayOfMonth && monthlyNet.isNotBlank()) monthlyNet else null) }),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                enabled = score > 0 && note.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Text(stringResource(R.string.hig_degerlendirmeyi_tamamla_52ec), fontWeight = FontWeight.Bold)
            }
        }
    }
}
