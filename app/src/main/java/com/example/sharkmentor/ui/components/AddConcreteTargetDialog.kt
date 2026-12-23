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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddConcreteTargetDialog(
    onDismiss: () -> Unit,
    onSave: (examType: String, targetTitle: String) -> Unit
) {
    var examType by remember { mutableStateOf("YKS") }
    var targetTitle by remember { mutableStateOf("") }
    
    val examTypes = listOf("YKS", "LGS", "KPSS", "DGS", "SAT", "AP", "IB", "IMAT", "ABITUR")
    var expanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.hig_somut_hedef_belirle_1da0), fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                ExposedDropdownMenuBox(
                    expanded = expanded,
                    onExpandedChange = { expanded = !expanded }
                ) {
                    OutlinedTextField(
                        value = examType,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(stringResource(R.string.hig_sinav_turu_bb9c)) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                        colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
                        modifier = Modifier.menuAnchor()
                    )
                    ExposedDropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false }
                    ) {
                        examTypes.forEach { selectionOption ->
                            DropdownMenuItem(
                                text = { Text(selectionOption) },
                                onClick = {
                                    examType = selectionOption
                                    expanded = false
                                }
                            )
                        }
                    }
                }
                
                OutlinedTextField(
                    value = targetTitle,
                    onValueChange = { targetTitle = it },
                    label = { Text(stringResource(R.string.hig_hedef_universite_bolum_derece_198d)) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(SharkScale.RadiusMD)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = sharkHapticClick({ onSave(examType, targetTitle) }),
                enabled = targetTitle.isNotBlank()
            ) {
                Text(stringResource(R.string.hig_yol_haritasini_ai_ile_95f3))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.hig_i_ptal_2517))
            }
        }
    )
}
