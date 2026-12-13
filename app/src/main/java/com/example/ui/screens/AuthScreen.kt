package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.IslamicGeometricOverlay
import com.example.ui.components.OrnamentalDivider
import com.example.ui.localization.AppStrings
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalIslamicPalette

@Composable
fun AuthGateScreen(
  strings: AppStrings,
  isBusy: Boolean,
  errorMessage: String?,
  onSignInWithGoogle: (android.content.Context) -> Unit,
  onContinueOffline: () -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val palette = LocalIslamicPalette.current

  Box(
    modifier =
      modifier
        .fillMaxSize()
        .background(
          Brush.verticalGradient(
            listOf(palette.emeraldGradientStart, palette.emeraldGradientEnd, Color(0xFF061B14))
          )
        ),
    contentAlignment = Alignment.Center,
  ) {
    IslamicGeometricOverlay(
      modifier = Modifier.fillMaxSize(),
      tint = palette.goldAccent.copy(alpha = 0.08f),
    )

    Card(
      modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth().padding(24.dp),
      shape = RoundedCornerShape(28.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      border = BorderStroke(1.2.dp, palette.goldAccent.copy(alpha = 0.55f)),
      elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Surface(
          shape = CircleShape,
          border = BorderStroke(2.dp, palette.goldAccent),
          modifier = Modifier.size(88.dp),
        ) {
          Image(
            painter = painterResource(id = R.drawable.noor_quran_icon),
            contentDescription = strings.appTitle,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().clip(CircleShape),
          )
        }

        Spacer(modifier = Modifier.height(16.dp))
        Text(
          text = "نور القرآن",
          fontFamily = AmiriFontFamily,
          fontSize = 30.sp,
          color = palette.goldAccent,
        )
        Text(
          text = strings.appTitle,
          style = MaterialTheme.typography.headlineMedium,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = strings.greetingSubtitle,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
        )

        OrnamentalDivider()

        Surface(
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Filled.VerifiedUser,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
              text =
                "সাইন ইন করলে আপনার বুকমার্ক ও ক্লাউড রিসোর্স সিঙ্ক থাকবে; অথবা সম্পূর্ণ অফলাইন মোডেও ব্যবহার করতে পারবেন।",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
        }

        if (!errorMessage.isNullOrBlank()) {
          Spacer(modifier = Modifier.height(12.dp))
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.errorContainer,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = errorMessage,
              modifier = Modifier.padding(12.dp),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onErrorContainer,
              textAlign = TextAlign.Center,
            )
          }
        }

        Spacer(modifier = Modifier.height(20.dp))
        Button(
          onClick = { onSignInWithGoogle(context) },
          enabled = !isBusy,
          modifier =
            Modifier.fillMaxWidth().height(52.dp).testTag("google_sign_in_button"),
          shape = RoundedCornerShape(16.dp),
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
        ) {
          if (isBusy) {
            CircularProgressIndicator(
              modifier = Modifier.size(22.dp),
              color = Color.White,
              strokeWidth = 2.5.dp,
            )
          } else {
            Icon(Icons.AutoMirrored.Filled.Login, contentDescription = null)
            Spacer(modifier = Modifier.width(10.dp))
            Text(
              text = strings.signInWithGoogle,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.SemiBold,
            )
          }
        }

        Spacer(modifier = Modifier.height(10.dp))
        androidx.compose.material3.OutlinedButton(
          onClick = onContinueOffline,
          enabled = !isBusy,
          modifier =
            Modifier.fillMaxWidth().height(48.dp).testTag("auth_continue_offline_button"),
          shape = RoundedCornerShape(16.dp),
        ) {
          Text(
            text = strings.continueOffline,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
          )
        }
      }
    }
  }
}
