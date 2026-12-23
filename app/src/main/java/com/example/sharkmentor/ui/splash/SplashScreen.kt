package com.example.sharkmentor.ui.splash

import com.example.sharkmentor.R
import androidx.compose.ui.res.stringResource
import com.example.sharkmentor.ui.theme.SharkScale
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.sharkmentor.core.data.ThemePreferences
import com.example.sharkmentor.core.util.AppIconManager
import com.example.sharkmentor.ui.theme.SharkProThemeAccess
import com.example.sharkmentor.ui.theme.ThemeSurfaceTexture
import com.example.sharkmentor.ui.theme.tactileThemeBackground

@Composable
fun SplashScreen(onTimeout: () -> Unit) {
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        AppIconManager.getActiveIcon(context)
        onTimeout()
    }

    val activeIcon by AppIconManager.activeIconFlow.collectAsStateWithLifecycle()
    val activePalette by remember(context) {
        ThemePreferences.initialize(context.applicationContext).palette
    }.collectAsStateWithLifecycle()
    val emblemRes = ThemeSurfaceTexture.logoEmblemRes(activePalette) ?: activeIcon.previewDrawableRes

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .tactileThemeBackground(activePalette),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 24.dp)
        ) {
            Surface(
                modifier = Modifier.size(96.dp),
                shape = RoundedCornerShape(SharkScale.RadiusXXL),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(
                    width = 0.5.dp,
                    color = SharkProThemeAccess.bottomBarBorderColor(
                        activePalette,
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                    )
                ),
                shadowElevation = 6.dp
            ) {
                Image(
                    painter = painterResource(id = emblemRes),
                    contentDescription = activeIcon.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(SharkScale.RadiusXXL))
                )
            }
            Spacer(modifier = Modifier.height(18.dp))
            Text(
                text = stringResource(R.string.hig_shark_mentor_515e),
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = SharkProThemeAccess.headingFontFamily(activePalette),
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                ),
                color = MaterialTheme.colorScheme.onBackground
            )
        }
    }
}
