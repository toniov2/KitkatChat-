package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.auth.attemptAutoSignIn
import com.example.auth.onGoogleSignInClicked
import com.example.ui.components.KitKatHeaderFrame
import com.example.ui.theme.WhatsAppLightGreen
import com.example.ui.theme.WhatsAppMediumTeal
import com.example.ui.theme.WhatsAppSurface
import com.example.ui.theme.WhatsAppTeal
import com.example.ui.theme.WhatsAppTextPrimary
import com.example.ui.theme.WhatsAppTextSecondary
import com.example.ui.theme.WhatsAppWallpaperBeige
import com.example.util.CompatUtils

@Composable
fun AuthScreen(onAuthSuccess: () -> Unit) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }

  var isLoading by remember { mutableStateOf(false) }
  var errorMessage by remember { mutableStateOf<String?>(null) }

  LaunchedEffect(Unit) {
    attemptAutoSignIn(
      context = context,
      credentialManager = credentialManager,
      onAuthSuccess = onAuthSuccess,
      onUnauthenticated = {},
      scope = scope,
    )
  }

  Column(
    modifier =
      Modifier.fillMaxSize()
        .background(WhatsAppWallpaperBeige)
        .navigationBarsPadding(),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    KitKatHeaderFrame {
      Box(
        modifier = Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 16.dp),
        contentAlignment = Alignment.CenterStart,
      ) {
        Text(
          text = stringResource(R.string.app_name),
          style = MaterialTheme.typography.titleLarge,
          color = Color.White,
        )
      }
    }

    Column(
      modifier =
        Modifier.weight(1f)
          .widthIn(max = 520.dp)
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 24.dp, vertical = 28.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
    ) {
      Surface(
        color = WhatsAppSurface,
        shape = RoundedCornerShape(6.dp),
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(horizontal = 24.dp, vertical = 28.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Text(
            text = stringResource(R.string.welcome_title),
            style = MaterialTheme.typography.headlineSmall,
            color = WhatsAppTeal,
            textAlign = TextAlign.Center,
          )

          Spacer(Modifier.height(20.dp))

          Image(
            painter = painterResource(id = R.drawable.img_welcome_hero),
            contentDescription = "Иллюстрация WhatsApp Classic",
            modifier = Modifier.size(196.dp).clip(CircleShape),
            contentScale = ContentScale.Crop,
          )

          Spacer(Modifier.height(20.dp))

          Text(
            text = stringResource(R.string.welcome_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = WhatsAppTextSecondary,
            textAlign = TextAlign.Center,
          )

          Spacer(Modifier.height(10.dp))

          Text(
            text = CompatUtils.apiCompatibilitySummary(),
            style = MaterialTheme.typography.labelMedium,
            color = WhatsAppMediumTeal,
            textAlign = TextAlign.Center,
          )

          if (!errorMessage.isNullOrBlank()) {
            Spacer(Modifier.height(16.dp))
            Surface(
              color = Color(0xFFFFEBEE),
              shape = RoundedCornerShape(4.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text = errorMessage ?: "",
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFFC62828),
                modifier = Modifier.padding(12.dp),
                textAlign = TextAlign.Center,
              )
            }
          }

          Spacer(Modifier.height(24.dp))

          Button(
            onClick = {
              errorMessage = null
              isLoading = true
              onGoogleSignInClicked(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {
                  isLoading = false
                  onAuthSuccess()
                },
                onAuthError = { msg ->
                  isLoading = false
                  errorMessage = msg
                },
                scope = scope,
                onAuthCancelled = { isLoading = false },
              )
            },
            enabled = !isLoading,
            colors =
              ButtonDefaults.buttonColors(
                containerColor = WhatsAppLightGreen,
                contentColor = Color.White,
              ),
            shape = RoundedCornerShape(4.dp),
            elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp),
            modifier =
              Modifier.fillMaxWidth()
                .height(48.dp)
                .testTag("google_sign_in_button"),
          ) {
            if (isLoading) {
              CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                color = Color.White,
                strokeWidth = 2.dp,
              )
            } else {
              Text(
                text = stringResource(R.string.sign_in_google).uppercase(),
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.labelMedium,
                color = Color.White,
              )
            }
          }

          Spacer(Modifier.height(12.dp))

          Text(
            text = "Авторизация защищает ваши чаты и синхронизирует контакты.",
            style = MaterialTheme.typography.labelSmall,
            color = WhatsAppTextPrimary.copy(alpha = 0.6f),
            textAlign = TextAlign.Center,
          )
        }
      }
    }
  }
}
