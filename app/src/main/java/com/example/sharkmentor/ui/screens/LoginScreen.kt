package com.example.sharkmentor.ui.screens

import com.example.sharkmentor.ui.theme.sharkHapticClick
import com.example.sharkmentor.R
import androidx.compose.ui.res.stringResource
import com.example.sharkmentor.ui.theme.SharkScale
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.sharkmentor.ui.viewmodel.AuthResultState
import com.example.sharkmentor.ui.viewmodel.AuthViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginScreen(
    onLoginSuccess: () -> Unit,
    authViewModel: AuthViewModel = viewModel()
) {
    var isSignUpMode by remember { mutableStateOf(false) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    val authState = authViewModel.authState
    val keyboardController = LocalSoftwareKeyboardController.current

    Scaffold(
        containerColor = com.example.sharkmentor.ui.theme.SharkDesignTokens.screenContainerColor(),
        topBar = {
            TopAppBar(
                expandedHeight = 50.dp,
                title = { Text(if (isSignUpMode) "Kayıt Ol" else "Giriş Yap", fontWeight = FontWeight.SemiBold) },
                colors = com.example.sharkmentor.ui.theme.SharkDesignTokens.topBarColors()
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 24.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = stringResource(R.string.hig_sharkmentor_0dde),
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                ),
                color = MaterialTheme.colorScheme.primary
            )

            Text(
                text = if (isSignUpMode) "Eğitim hesabınızı hemen oluşturun" else "Hesabınıza giriş yaparak devam edin",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Tab / Mode Selector
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier.fillMaxWidth()
            ) {
                SegmentedButton(
                    selected = !isSignUpMode,
                    onClick = {
                        isSignUpMode = false
                        authViewModel.resetAuthState()
                    },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                ) {
                    Text(stringResource(R.string.hig_giris_yap_aa9b))
                }

                SegmentedButton(
                    selected = isSignUpMode,
                    onClick = {
                        isSignUpMode = true
                        authViewModel.resetAuthState()
                    },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                ) {
                    Text(stringResource(R.string.hig_kayit_ol_8d15))
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Email Field
            OutlinedTextField(
                value = email,
                onValueChange = {
                    email = it
                    if (authState is AuthResultState.Error) authViewModel.resetAuthState()
                },
                label = { Text(stringResource(R.string.hig_e_posta_adresi_3fed)) },
                leadingIcon = {
                    Icon(Icons.Default.Email, contentDescription = "E-posta")
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Email,
                    imeAction = ImeAction.Next
                ),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(SharkScale.RadiusMD)
            )

            // Password Field
            OutlinedTextField(
                value = password,
                onValueChange = {
                    password = it
                    if (authState is AuthResultState.Error) authViewModel.resetAuthState()
                },
                label = { Text(stringResource(R.string.hig_sifre_d179)) },
                leadingIcon = {
                    Icon(Icons.Default.Lock, contentDescription = "Şifre")
                },
                trailingIcon = {
                    IconButton(onClick = sharkHapticClick({ passwordVisible = !passwordVisible })) {
                        Icon(
                            imageVector = if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = if (passwordVisible) "Şifreyi Gizle" else "Şifreyi Göster"
                        )
                    }
                },
                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        keyboardController?.hide()
                        if (isSignUpMode) {
                            authViewModel.signUpWithEmail(email, password, onLoginSuccess)
                        } else {
                            authViewModel.signInWithEmail(email, password, onLoginSuccess)
                        }
                    }
                ),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(SharkScale.RadiusMD)
            )

            // Error Message Card
            AnimatedVisibility(
                visible = authState is AuthResultState.Error,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                if (authState is AuthResultState.Error) {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer
                        ),
                        shape = RoundedCornerShape(SharkScale.RadiusMD),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Error,
                                contentDescription = "Hata",
                                tint = MaterialTheme.colorScheme.error
                            )
                            Text(
                                text = authState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Action Button
            Button(
                onClick = sharkHapticClick({
                    keyboardController?.hide()
                    if (isSignUpMode) {
                        authViewModel.signUpWithEmail(email, password, onLoginSuccess)
                    } else {
                        authViewModel.signInWithEmail(email, password, onLoginSuccess)
                    }
                }),
                enabled = authState !is AuthResultState.Loading,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(SharkScale.RadiusMD)
            ) {
                if (authState is AuthResultState.Loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.5.dp
                    )
                } else {
                    Text(
                        text = if (isSignUpMode) "Kayıt Ol" else "Giriş Yap",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Guest Continuation Option
            TextButton(
                onClick = sharkHapticClick({
                    keyboardController?.hide()
                    authViewModel.continueAsGuest(onLoginSuccess)
                }),
                enabled = authState !is AuthResultState.Loading,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = stringResource(R.string.hig_misafir_olarak_devam_et_1519),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}
