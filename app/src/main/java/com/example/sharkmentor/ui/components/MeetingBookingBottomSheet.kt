package com.example.sharkmentor.ui.components

import com.example.sharkmentor.ui.theme.sharkHapticClick
import com.example.sharkmentor.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.util.Date

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MeetingBookingBottomSheet(
    studentName: String,
    coachName: String,
    onDismiss: () -> Unit,
    onConfirmBooking: (appointmentDate: Date, note: String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var topic by remember { mutableStateOf("") }
    var isSubmitting by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(stringResource(R.string.hig_kocla_gorusme_talebi_cd84), style = MaterialTheme.typography.titleLarge)
            Text(text = stringResource(R.string.hig_f_egitim_kocunuz_e167, coachName))
            
            OutlinedTextField(
                value = topic,
                onValueChange = { topic = it },
                label = { Text(stringResource(R.string.hig_gorusme_konusu_orn_haftalik_5aa7)) },
                modifier = Modifier.fillMaxWidth()
            )
            
            Button(
                onClick = sharkHapticClick({
                    isSubmitting = true
                    onConfirmBooking(Date(), topic)
                }),
                modifier = Modifier.fillMaxWidth(),
                enabled = !isSubmitting
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp))
                } else {
                    Text(stringResource(R.string.hig_talebi_gonder_otomatik_onay_d6b1))
                }
            }
            
            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}
