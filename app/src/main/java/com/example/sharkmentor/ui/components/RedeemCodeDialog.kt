package com.example.sharkmentor.ui.components

import com.example.sharkmentor.ui.theme.sharkHapticClick
import com.example.sharkmentor.R
import androidx.compose.ui.res.stringResource
import com.example.sharkmentor.ui.theme.SharkScale
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun RedeemCodeDialog(
    onDismiss: () -> Unit,
    onSubmit: (studentName: String, branchCode: String) -> Unit
) {
    var studentName by remember { mutableStateOf("") }
    var branchCode by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Kurum & Koç Bağlantısı", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.hig_kocunuzun_sizi_taniyabilmesi_i_4e43),
                    style = MaterialTheme.typography.bodySmall
                )
                
                OutlinedTextField(
                    value = studentName,
                    onValueChange = { studentName = it },
                    label = { Text(stringResource(R.string.hig_adiniz_soyadiniz_1927)) },
                    placeholder = { Text(stringResource(R.string.hig_orn_ahmet_yilmaz_0929)) },
                    singleLine = true,
                    shape = RoundedCornerShape(SharkScale.RadiusMD),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = branchCode,
                    onValueChange = { branchCode = it.uppercase() },
                    label = { Text(stringResource(R.string.hig_kurum_koc_kodu_5e07)) },
                    placeholder = { Text(stringResource(R.string.hig_orn_shk_102_86dd)) },
                    singleLine = true,
                    shape = RoundedCornerShape(SharkScale.RadiusMD),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = sharkHapticClick({
                    if (studentName.isNotBlank() && branchCode.isNotBlank()) {
                        onSubmit(studentName, branchCode)
                    }
                }),
                enabled = studentName.isNotBlank() && branchCode.isNotBlank()
            ) {
                Text(stringResource(R.string.hig_baglan_ve_kaydet_0c0d))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.hig_vazgec_bf81)) }
        }
    )
}
