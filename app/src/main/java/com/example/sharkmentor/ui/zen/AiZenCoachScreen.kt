package com.example.sharkmentor.ui.zen

import com.example.sharkmentor.ui.theme.SharkSemantic
import com.example.sharkmentor.ui.theme.sharkHapticClick
import com.example.sharkmentor.R
import androidx.compose.ui.res.stringResource
import com.example.sharkmentor.ui.theme.SharkScale
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import java.util.Locale

@Composable
fun AiZenCoachScreen(
    viewModel: AiZenCoachViewModel = viewModel()
) {
    val messages by viewModel.messages.collectAsStateWithLifecycle()
    val remainingSeconds by viewModel.remainingCooldownSeconds.collectAsStateWithLifecycle()
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
    var inputText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0B1724))
    ) {
        // Header
        Surface(
            color = Color(0xFF112233),
            modifier = Modifier.fillMaxWidth(),
            shadowElevation = 2.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    com.example.sharkmentor.ui.components.SharkAiCoachAvatar(size = 40.dp)
                    Column {
                        Text(
                            text = stringResource(R.string.hig_ai_zen_kocu_9f8a),
                            fontWeight = FontWeight.Bold,
                            color = SharkSemantic.accentTeal,
                            fontSize = 18.sp
                        )
                        Text(
                            text = "Saatte 1 iç dökme & destek hakkı",
                            color = Color(0xFFAAAAAA),
                            fontSize = 12.sp
                        )
                    }
                }

                if (remainingSeconds > 0) {
                    val minutes = remainingSeconds / 60
                    val seconds = remainingSeconds % 60
                    Surface(
                        color = Color(0x22FF5A5F),
                        shape = RoundedCornerShape(SharkScale.RadiusXL),
                        border = BorderStroke(1.dp, Color(0xFFFF5A5F))
                    ) {
                        Text(
                            text = String.format(Locale.US, "%02d:%02d", minutes, seconds),
                            color = Color(0xFFFF5A5F),
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        // Messages List
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(messages) { msg ->
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = if (msg.isUser) Alignment.CenterEnd else Alignment.CenterStart
                ) {
                    Surface(
                        color = if (msg.isUser) SharkSemantic.accentTeal else Color(0xFF1B2B3B),
                        shape = RoundedCornerShape(
                            topStart = 14.dp,
                            topEnd = 14.dp,
                            bottomStart = if (msg.isUser) 14.dp else 2.dp,
                            bottomEnd = if (msg.isUser) 2.dp else 14.dp
                        ),
                        modifier = Modifier.widthIn(max = 280.dp)
                    ) {
                        Text(
                            text = msg.text,
                            color = if (msg.isUser) Color.Black else Color.White,
                            fontSize = 14.sp,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }
            if (isLoading) {
                item {
                    Text(
                        text = stringResource(R.string.hig_koc_seni_dinliyor_b17b),
                        color = SharkSemantic.accentTeal,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
            }
        }

        // Bottom Input Area
        Surface(
            color = Color(0xFF112233),
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                if (remainingSeconds > 0) {
                    val m = remainingSeconds / 60
                    val s = remainingSeconds % 60
                    Text(
                        text = stringResource(R.string.hig_f_yeni_seans_icin_bekleme_ad5f, m, s),
                        color = Color(0xFFAAAAAA),
                        fontSize = 12.sp,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        placeholder = { Text("Neler hissediyorsun, zihnini ne yoruyor?...", color = Color.Gray, fontSize = 13.sp) },
                        enabled = remainingSeconds == 0L && !isLoading,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = SharkSemantic.accentTeal,
                            unfocusedBorderColor = Color(0xFF334455),
                            disabledBorderColor = Color(0xFF223344)
                        ),
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(SharkScale.RadiusMD)
                    )

                    Button(
                        onClick = sharkHapticClick({
                            viewModel.sendQuestion(inputText)
                            inputText = ""
                        }),
                        enabled = remainingSeconds == 0L && inputText.isNotBlank() && !isLoading,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SharkSemantic.accentTeal,
                            disabledContainerColor = Color(0xFF223344)
                        ),
                        shape = RoundedCornerShape(SharkScale.RadiusMD)
                    ) {
                        Text(
                            text = if (remainingSeconds > 0) "Kilitli" else "Paylaş",
                            color = if (remainingSeconds > 0) Color.Gray else Color.Black,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
