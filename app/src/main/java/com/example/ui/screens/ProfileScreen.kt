package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Public
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import com.example.data.firebase.AuthSessionState
import com.example.data.repository.StorageStats
import com.example.model.AppLanguage
import com.example.model.AppThemeMode
import com.example.model.PublicInfoItem
import com.example.model.Qari
import com.example.model.UserPreferences
import com.example.ui.components.IslamicGeometricOverlay
import com.example.ui.localization.AppStrings
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalIslamicPalette
import java.util.Locale

private fun formatBytesLabel(bytes: Long): String {
  if (bytes < 1024L) return "$bytes B"
  val kb = bytes / 1024.0
  if (kb < 1024.0) return String.format(Locale.US, "%.1f KB", kb)
  val mb = kb / 1024.0
  return String.format(Locale.US, "%.2f MB", mb)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
  strings: AppStrings,
  authState: AuthSessionState,
  preferences: UserPreferences,
  reciters: List<Qari>,
  bookmarksCount: Int,
  storageStats: StorageStats = StorageStats(),
  isOnline: Boolean = true,
  activeSleepTimerMinutes: Int = 0,
  onOpenAdminPortal: () -> Unit,
  onOpenIslamicTools: () -> Unit,
  onOpenThemeGallery: () -> Unit = {},
  onOpenPlaylists: () -> Unit = {},
  onOpenOnboarding: () -> Unit = {},
  onSignInWithGoogle: (android.content.Context) -> Unit = {},
  onSignOut: () -> Unit,
  onUpdateDisplayName: (String) -> Unit = {},
  onLanguageChange: (AppLanguage) -> Unit,
  onThemeModeChange: (AppThemeMode) -> Unit,
  onScenicVideoChange: (Boolean) -> Unit = {},
  onArabicFontSizeChange: (Float) -> Unit,
  onTranslationFontSizeChange: (Float) -> Unit,
  onShowTafsirChange: (Boolean) -> Unit = {},
  onVerseSyncChange: (Boolean) -> Unit = {},
  onDefaultQariChange: (String) -> Unit,
  onDailyGoalChange: (Int) -> Unit,
  onPrayerNotificationsChange: (Boolean) -> Unit,
  onBroadcastNotificationsChange: (Boolean) -> Unit = {},
  onAudioQualityChange: (Boolean) -> Unit,
  onQuranVolumeChange: (Float) -> Unit = {},
  onAmbienceVolumeChange: (Float) -> Unit = {},
  onAllowAmbienceWithQuranChange: (Boolean) -> Unit = {},
  onSleepTimerChange: (Int) -> Unit = {},
  onClearTempCache: () -> Unit = {},
  modifier: Modifier = Modifier,
  publicInfoItems: List<PublicInfoItem> = emptyList(),
  onDailyListeningGoalChange: (Int) -> Unit = {},
  onScenicVideoSoundChange: (Boolean) -> Unit = {},
  onScenicVideoVolumeChange: (Float) -> Unit = {},
  onEpisodeNotificationsChange: (Boolean) -> Unit = {},
) {
  val palette = LocalIslamicPalette.current
  val context = LocalContext.current
  val clipboardManager = LocalClipboardManager.current
  val lang = preferences.language
  val isBn = lang == AppLanguage.BENGALI

  val signedIn = authState as? AuthSessionState.SignedIn
  val offlineGuest = authState as? AuthSessionState.OfflineGuest
  val displayName = signedIn?.displayName ?: offlineGuest?.displayName ?: "Noor Reader"
  val emailLabel =
    signedIn?.email ?: if (isBn) "অফলাইন রিডার মোড" else "Offline Guest Mode"
  val isAdmin = signedIn?.isAdmin == true
  val photoUrl = signedIn?.photoUrl.orEmpty()

  var showEditNameDialog by remember { mutableStateOf(false) }

  Box(modifier = modifier.fillMaxSize()) {
    IslamicGeometricOverlay(modifier = Modifier.fillMaxSize())

    LazyColumn(
      modifier = Modifier.fillMaxSize().testTag("profile_lazy_column"),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 108.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      // 1. Account & Profile Card
      item {
        Card(
          modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth(),
          shape = RoundedCornerShape(24.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, palette.goldAccent.copy(alpha = 0.55f)),
        ) {
          Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(1.5.dp, palette.goldAccent),
                modifier = Modifier.size(64.dp),
              ) {
                if (photoUrl.isNotBlank()) {
                  AsyncImage(
                    model = photoUrl,
                    contentDescription = displayName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().clip(CircleShape),
                  )
                } else {
                  Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    Icon(
                      Icons.Filled.Person,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.primary,
                      modifier = Modifier.size(32.dp),
                    )
                  }
                }
              }
              Spacer(modifier = Modifier.width(14.dp))
              Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Text(
                    text = displayName,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f, fill = false),
                  )
                  IconButton(
                    onClick = { showEditNameDialog = true },
                    modifier = Modifier.size(34.dp).testTag("edit_profile_name_button"),
                  ) {
                    Icon(
                      imageVector = Icons.Filled.Edit,
                      contentDescription = "Edit Name",
                      tint = MaterialTheme.colorScheme.primary,
                      modifier = Modifier.size(16.dp),
                    )
                  }
                }
                Text(
                  text = emailLabel,
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Surface(
                    shape = RoundedCornerShape(8.dp),
                    color =
                      when {
                        isAdmin -> palette.goldSubtle
                        signedIn != null -> MaterialTheme.colorScheme.primaryContainer
                        else -> MaterialTheme.colorScheme.surfaceVariant
                      },
                  ) {
                    Text(
                      text =
                        when {
                          isAdmin -> "ADMIN"
                          signedIn != null -> if (isBn) "সদস্য" else "READER"
                          else -> strings.offlineBadgeLabel
                        },
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                      style = MaterialTheme.typography.labelSmall,
                      fontWeight = FontWeight.Bold,
                    )
                  }
                  Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                  ) {
                    Text(
                      text = "${strings.bookmarks}: $bookmarksCount",
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                      style = MaterialTheme.typography.labelSmall,
                    )
                  }
                  Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                  ) {
                    Row(
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Icon(
                        imageVector = if (isOnline) Icons.Filled.CloudDone else Icons.Filled.CloudOff,
                        contentDescription = null,
                        tint = if (isOnline) MaterialTheme.colorScheme.primary else palette.goldAccent,
                        modifier = Modifier.size(12.dp),
                      )
                      Spacer(Modifier.width(4.dp))
                      Text(
                        text = if (isOnline) strings.onlineBadgeLabel else strings.offlineBadgeLabel,
                        style = MaterialTheme.typography.labelSmall,
                      )
                    }
                  }
                }
              }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              OutlinedButton(
                onClick = onOpenIslamicTools,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp),
              ) {
                Icon(Icons.Filled.Explore, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(strings.navTools)
              }
              if (signedIn != null) {
                OutlinedButton(
                  onClick = onSignOut,
                  modifier = Modifier.weight(1f).testTag("sign_out_button"),
                  shape = RoundedCornerShape(14.dp),
                ) {
                  Icon(
                    Icons.AutoMirrored.Filled.Logout,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(strings.signOut)
                }
              } else {
                Button(
                  onClick = { onSignInWithGoogle(context) },
                  modifier = Modifier.weight(1f).testTag("profile_google_sign_in_button"),
                  shape = RoundedCornerShape(14.dp),
                ) {
                  Icon(
                    Icons.AutoMirrored.Filled.Login,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(strings.signInWithGoogle, maxLines = 1)
                }
              }
            }
          }
        }
      }

      // 2. ADMIN PORTAL CARD — STRICTLY HIDDEN FROM NON-ADMINS
      if (isAdmin) {
        item {
          Card(
            modifier =
              Modifier.widthIn(max = 760.dp)
                .fillMaxWidth()
                .testTag("admin_portal_card")
                .clickable(onClick = onOpenAdminPortal),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = palette.emeraldGradientStart),
            border = BorderStroke(1.dp, palette.goldAccent),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(18.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Surface(
                shape = RoundedCornerShape(14.dp),
                color = palette.goldAccent.copy(alpha = 0.22f),
                modifier = Modifier.size(50.dp),
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(
                    imageVector = Icons.Filled.VerifiedUser,
                    contentDescription = strings.adminPortalTitle,
                    tint = palette.goldAccent,
                  )
                }
              }
              Spacer(modifier = Modifier.width(14.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = strings.adminDashboardTitle,
                  style = MaterialTheme.typography.titleMedium,
                  color = Color.White,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text =
                    "Manage Surahs, Reciters, Quran Audio, Background Tracks, Broadcast Stories & Users",
                  style = MaterialTheme.typography.bodySmall,
                  color = Color.White.copy(alpha = 0.82f),
                )
              }
              Button(
                onClick = onOpenAdminPortal,
                colors = ButtonDefaults.buttonColors(containerColor = palette.goldAccent),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("open_admin_portal_button"),
              ) {
                  Text(
                    text = "Open",
                    color = Color(0xFF0A241B),
                    fontWeight = FontWeight.Bold,
                  )
                }
              }
            }
          }
        }

      // 2B. Admin-Managed Public Profile Information (Strictly Read-Only for Regular Users)
      val activePublicInfo =
        publicInfoItems
          .filter { it.isActive }
          .sortedWith(compareBy({ it.sortOrder }, { it.title }))
      if (activePublicInfo.isNotEmpty()) {
        item {
          ProfileSectionCard(
            title = if (isBn) "কমিউনিটি ও তথ্য" else "Public Information & Updates",
            icon = Icons.Filled.Public,
            border = palette.goldAccent.copy(alpha = 0.55f),
            modifier = Modifier.testTag("profile_public_info_section"),
          ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              activePublicInfo.forEach { info ->
                val infoIcon =
                  when (info.itemType.uppercase()) {
                    "SUBSCRIPTION" -> Icons.Filled.VerifiedUser
                    "CHALLENGE" -> Icons.Filled.EmojiEvents
                    "INSTAGRAM" -> Icons.Filled.PhotoCamera
                    "WHATSAPP" -> Icons.Filled.Chat
                    "ANNOUNCEMENT" -> Icons.Filled.Campaign
                    else -> Icons.Filled.Link
                  }
                Surface(
                  modifier =
                    Modifier.fillMaxWidth()
                      .testTag("profile_public_info_item_${info.resolvedId()}")
                      .clickable {
                        val safeUrl = info.actionUrl.trim()
                        val contact = info.contactValue.trim()
                        val targetUri =
                          when {
                            safeUrl.startsWith("https://", ignoreCase = true) -> safeUrl
                            info.itemType.equals("WHATSAPP", ignoreCase = true) && contact.isNotBlank() ->
                              "https://wa.me/${contact.filter { it.isDigit() }}"
                            else -> ""
                          }
                        if (targetUri.isNotBlank()) {
                          runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(targetUri)))
                          }
                        } else if (contact.isNotBlank()) {
                          clipboardManager.setText(AnnotatedString(contact))
                          Toast.makeText(
                            context,
                            if (isBn) "কপি করা হয়েছে: $contact" else "Copied: $contact",
                            Toast.LENGTH_SHORT,
                          ).show()
                        }
                      },
                  shape = RoundedCornerShape(14.dp),
                  color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Icon(
                      imageVector = infoIcon,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.primary,
                      modifier = Modifier.size(22.dp),
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        text =
                          if (isBn && info.titleBn.isNotBlank()) info.titleBn else info.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                      )
                      if (info.description.isNotBlank()) {
                        Text(
                          text = info.description,
                          style = MaterialTheme.typography.bodySmall,
                          color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                      }
                      if (info.contactValue.isNotBlank()) {
                        Text(
                          text = info.contactValue,
                          style = MaterialTheme.typography.labelMedium,
                          color = MaterialTheme.colorScheme.primary,
                          fontWeight = FontWeight.SemiBold,
                        )
                      }
                    }
                  }
                }
              }
            }
          }
        }
      }

      // 3. Appearance & Themes (10-Theme Gallery + Scenic Video Toggle)
      item {
        ProfileSectionCard(
          title = if (isBn) "থিম ও ভিজ্যুয়াল" else "Appearance & Themes",
          icon = Icons.Filled.Palette,
          border = palette.cardBorder,
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = if (isBn) preferences.themeMode.titleBn else preferences.themeMode.titleEn,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
              )
              Text(
                text = if (isBn) "১০টি প্রিমিয়াম ইসলামিক থিম" else "10 curated theme modes",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Button(
              onClick = onOpenThemeGallery,
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.testTag("profile_open_themes_button"),
            ) {
              Text(if (isBn) "থিম গ্যালারি" else "Browse Themes")
            }
          }
          Spacer(modifier = Modifier.height(10.dp))
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            listOf(
              AppThemeMode.SYSTEM to strings.themeSystem,
              AppThemeMode.LIGHT to strings.themeLight,
              AppThemeMode.DARK to strings.themeDark,
              AppThemeMode.AMOLED_BLACK to "AMOLED",
              AppThemeMode.ISLAMIC_EMERALD to "Emerald",
              AppThemeMode.GOLD_BLACK to "Gold Black",
            ).forEach { (mode, label) ->
              FilterChip(
                selected = preferences.themeMode == mode,
                onClick = { onThemeModeChange(mode) },
                label = { Text(label) },
                modifier = Modifier.testTag("theme_chip_${mode.name}"),
              )
            }
          }
          Spacer(modifier = Modifier.height(8.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text =
                if (isBn) "প্লেয়ারে ভিডিও সিনারি চালান (অনলাইন)"
                else "Animated video backdrop in Player",
              style = MaterialTheme.typography.bodyMedium,
              modifier = Modifier.weight(1f).padding(end = 8.dp),
            )
            Switch(
              checked = preferences.scenicVideoEnabled,
              onCheckedChange = onScenicVideoChange,
            )
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = strings.scenicVideoSoundLabel,
              style = MaterialTheme.typography.bodyMedium,
              modifier = Modifier.weight(1f).padding(end = 8.dp),
            )
            Switch(
              checked = preferences.scenicVideoSoundEnabled,
              onCheckedChange = onScenicVideoSoundChange,
              modifier = Modifier.testTag("profile_scenic_video_sound_switch"),
            )
          }
          if (preferences.scenicVideoSoundEnabled) {
            Text(
              text = "${strings.scenicVideoVolumeLabel}: ${(preferences.scenicVideoVolume * 100).toInt()}%",
              style = MaterialTheme.typography.labelMedium,
            )
            Slider(
              value = preferences.scenicVideoVolume,
              onValueChange = onScenicVideoVolumeChange,
              valueRange = 0f..1f,
              modifier = Modifier.testTag("profile_scenic_video_volume_slider"),
            )
          }
        }
      }

      // 4. Audio Settings (Reciter, Quality, Simultaneous Mixing, Dual Volumes, Sleep Timer)
      item {
        ProfileSectionCard(
          title = if (isBn) "অডিও ও মিক্সিং সেটিংস" else "Audio Settings",
          icon = Icons.Filled.GraphicEq,
          border = palette.cardBorder,
        ) {
          Text(strings.defaultQariLabel, style = MaterialTheme.typography.labelLarge)
          Spacer(modifier = Modifier.height(6.dp))
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            reciters.take(6).forEach { qari ->
              FilterChip(
                selected = preferences.defaultQariId == qari.id,
                onClick = { onDefaultQariChange(qari.id) },
                label = {
                  Text(if (isBn) qari.nameBn else qari.nameEn)
                },
                modifier = Modifier.fillMaxWidth(),
              )
            }
          }

          Spacer(modifier = Modifier.height(10.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = strings.allowAmbienceWithQuran,
              style = MaterialTheme.typography.bodyMedium,
              modifier = Modifier.weight(1f).padding(end = 12.dp),
            )
            Switch(
              checked = preferences.allowAmbienceWithQuran,
              onCheckedChange = onAllowAmbienceWithQuranChange,
              modifier = Modifier.testTag("profile_mix_audio_switch"),
            )
          }

          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = "${strings.quranVolumeLabel}: ${(preferences.quranVolume * 100).toInt()}%",
            style = MaterialTheme.typography.labelMedium,
          )
          Slider(
            value = preferences.quranVolume,
            onValueChange = onQuranVolumeChange,
            valueRange = 0f..1f,
          )

          Text(
            text = "${strings.ambienceVolumeLabel}: ${(preferences.ambienceVolume * 100).toInt()}%",
            style = MaterialTheme.typography.labelMedium,
          )
          Slider(
            value = preferences.ambienceVolume,
            onValueChange = onAmbienceVolumeChange,
            valueRange = 0f..1f,
          )

          Spacer(modifier = Modifier.height(6.dp))
          Text(strings.audioQualityLabel, style = MaterialTheme.typography.labelLarge)
          Spacer(modifier = Modifier.height(6.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
              selected = preferences.audioQualityHigh,
              onClick = { onAudioQualityChange(true) },
              label = { Text(strings.qualityHigh) },
              modifier = Modifier.weight(1f),
            )
            FilterChip(
              selected = !preferences.audioQualityHigh,
              onClick = { onAudioQualityChange(false) },
              label = { Text(strings.qualityStandard) },
              modifier = Modifier.weight(1f),
            )
          }

          Spacer(modifier = Modifier.height(8.dp))
          Text(
            text =
              if (isBn) "দৈনিক শ্রবণ লক্ষ্য: ${preferences.dailyListeningGoalMinutes} মিনিট"
              else "Daily Listening Goal: ${preferences.dailyListeningGoalMinutes} min",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
          )
          Slider(
            value = preferences.dailyListeningGoalMinutes.toFloat(),
            onValueChange = { onDailyListeningGoalChange(it.toInt()) },
            valueRange = 5f..120f,
            modifier = Modifier.testTag("profile_listening_goal_slider"),
          )

          Spacer(modifier = Modifier.height(8.dp))
          Text(strings.sleepTimerLabel, style = MaterialTheme.typography.labelLarge)
          Spacer(modifier = Modifier.height(6.dp))
          FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(0 to "Off", 15 to "15m", 30 to "30m", 60 to "60m").forEach { (mins, label) ->
              FilterChip(
                selected = activeSleepTimerMinutes == mins,
                onClick = { onSleepTimerChange(mins) },
                label = { Text(label) },
              )
            }
          }
        }
      }

      // 5. Quran Reading (Fonts, Live Preview, Tafsir, Verse Sync, Daily Goal)
      item {
        ProfileSectionCard(
          title = if (isBn) "কুরআন পাঠ ও তাফসীর" else "Quran Reading",
          icon = Icons.Filled.MenuBook,
          border = palette.cardBorder,
        ) {
          Text(
            text = strings.arabicPreviewSample,
            fontFamily = AmiriFontFamily,
            fontSize = preferences.arabicFontSize.sp,
            lineHeight = (preferences.arabicFontSize * 1.6f).sp,
            textAlign = TextAlign.Right,
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.primary,
          )
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = strings.bengaliPreviewSample,
            fontSize = preferences.translationFontSize.sp,
            lineHeight = (preferences.translationFontSize * 1.5f).sp,
          )
          Spacer(modifier = Modifier.height(10.dp))
          Text(
            text = "${strings.arabicFontSizeLabel}: ${preferences.arabicFontSize.toInt()}sp",
            style = MaterialTheme.typography.labelLarge,
          )
          Slider(
            value = preferences.arabicFontSize,
            onValueChange = onArabicFontSizeChange,
            valueRange = 18f..42f,
          )
          Text(
            text = "${strings.translationFontSizeLabel}: ${preferences.translationFontSize.toInt()}sp",
            style = MaterialTheme.typography.labelLarge,
          )
          Slider(
            value = preferences.translationFontSize,
            onValueChange = onTranslationFontSizeChange,
            valueRange = 12f..24f,
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(strings.showTafsirLabel, style = MaterialTheme.typography.bodyMedium)
            Switch(checked = preferences.showTafsir, onCheckedChange = onShowTafsirChange)
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(strings.verseSyncLabel, style = MaterialTheme.typography.bodyMedium)
            Switch(checked = preferences.verseSyncEnabled, onCheckedChange = onVerseSyncChange)
          }
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = "${strings.dailyGoalLabel}: ${preferences.dailyGoalAyahs} ${strings.ayahsLabel}",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
          )
          Slider(
            value = preferences.dailyGoalAyahs.toFloat(),
            onValueChange = { onDailyGoalChange(it.toInt()) },
            valueRange = 5f..100f,
          )
        }
      }

      // 6. Downloads & Storage
      item {
        ProfileSectionCard(
          title = if (isBn) "ডাউনলোড ও স্টোরেজ" else "Downloads & Storage",
          icon = Icons.Filled.Storage,
          border = palette.cardBorder,
        ) {
          Text(
            text =
              if (isBn)
                "ডাউনলোডকৃত অডিও: ${storageStats.audioTrackCount}টি ফাইল (${formatBytesLabel(storageStats.totalAudioBytes)})"
              else
                "Offline Audio: ${storageStats.audioTrackCount} tracks (${formatBytesLabel(storageStats.totalAudioBytes)})",
            style = MaterialTheme.typography.bodyMedium,
          )
          Text(
            text =
              if (isBn)
                "অফলাইনে সংরক্ষিত আয়াত: ${storageStats.cachedSurahAyahCount}টি • টেম্প ক্যাশ: ${formatBytesLabel(storageStats.tempCacheBytes)}"
              else
                "Cached Surahs/Ayahs: ${storageStats.cachedSurahAyahCount} verses • Temp Cache: ${formatBytesLabel(storageStats.tempCacheBytes)}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Spacer(modifier = Modifier.height(10.dp))
          OutlinedButton(
            onClick = onClearTempCache,
            modifier = Modifier.fillMaxWidth().testTag("profile_clear_cache_button"),
            shape = RoundedCornerShape(12.dp),
          ) {
            Icon(Icons.Filled.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(if (isBn) "টেম্পোরারি ক্যাশ পরিষ্কার করুন" else "Clear Temporary Cache")
          }
        }
      }

      // 7. Notifications
      item {
        ProfileSectionCard(
          title = if (isBn) "নোটিফিকেশন" else "Notifications",
          icon = Icons.Filled.Notifications,
          border = palette.cardBorder,
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = strings.prayerNotificationsLabel,
              style = MaterialTheme.typography.bodyLarge,
            )
            Switch(
              checked = preferences.prayerNotificationsEnabled,
              onCheckedChange = onPrayerNotificationsChange,
            )
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = strings.broadcastNotificationsLabel,
              style = MaterialTheme.typography.bodyLarge,
            )
            Switch(
              checked = preferences.broadcastNotificationsEnabled,
              onCheckedChange = onBroadcastNotificationsChange,
            )
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = strings.episodeNotificationsLabel,
              style = MaterialTheme.typography.bodyLarge,
              modifier = Modifier.weight(1f).padding(end = 12.dp),
            )
            Switch(
              checked = preferences.episodeNotificationsEnabled,
              onCheckedChange = onEpisodeNotificationsChange,
              modifier = Modifier.testTag("profile_episode_notifications_switch"),
            )
          }
        }
      }

      // 8. Language Selection
      item {
        ProfileSectionCard(
          title = strings.languageLabel,
          icon = Icons.Filled.Language,
          border = palette.cardBorder,
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            AppLanguage.entries.forEach { option ->
              FilterChip(
                selected = preferences.language == option,
                onClick = { onLanguageChange(option) },
                label = { Text(option.nativeName) },
                modifier = Modifier.weight(1f).testTag("lang_chip_${option.code}"),
              )
            }
          }
        }
      }

      // 9. General & Personalization Shortcuts + About
      item {
        ProfileSectionCard(
          title = if (isBn) "সাধারণ ও পরিচিতি" else "General & About",
          icon = Icons.Filled.Info,
          border = palette.cardBorder,
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            OutlinedButton(
              onClick = onOpenPlaylists,
              modifier = Modifier.weight(1f),
              shape = RoundedCornerShape(12.dp),
            ) {
              Icon(Icons.Filled.LibraryMusic, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(6.dp))
              Text(strings.playlistsSectionTitle, maxLines = 1)
            }
            OutlinedButton(
              onClick = onOpenOnboarding,
              modifier = Modifier.weight(1f),
              shape = RoundedCornerShape(12.dp),
            ) {
              Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(6.dp))
              Text(if (isBn) "সেটআপ উইজার্ড" else "Setup Wizard", maxLines = 1)
            }
          }
          Spacer(modifier = Modifier.height(10.dp))
          Text(
            text =
              if (isBn)
                "নূর কুরআন v7.0 • পিওর AMOLED, কুরআন ও ব্যাকগ্রাউন্ড অডিও মিক্সার, অডিও স্টোরিজ ও ইসলামিক লাইফস্টাইল সঙ্গী।"
              else
                "Noor Quran v7.0 • Pure Black AMOLED, Triple Audio Mixer, Audio Stories & Islamic Companion.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
  }

  if (showEditNameDialog) {
    var nameDraft by remember(displayName) { mutableStateOf(displayName) }
    AlertDialog(
      onDismissRequest = { showEditNameDialog = false },
      properties = DialogProperties(usePlatformDefaultWidth = false),
      modifier = Modifier.padding(horizontal = 24.dp),
      title = { Text(if (isBn) "নাম পরিবর্তন করুন" else "Edit Display Name") },
      text = {
        OutlinedTextField(
          value = nameDraft,
          onValueChange = { nameDraft = it },
          label = { Text(if (isBn) "আপনার নাম" else "Display Name") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("edit_profile_name_input"),
        )
      },
      confirmButton = {
        Button(
          onClick = {
            if (nameDraft.isNotBlank()) {
              onUpdateDisplayName(nameDraft.trim())
            }
            showEditNameDialog = false
          },
          modifier = Modifier.testTag("edit_profile_name_save_button"),
        ) {
          Text(if (isBn) "সংরক্ষণ" else "Save")
        }
      },
      dismissButton = {
        TextButton(onClick = { showEditNameDialog = false }) {
          Text(if (isBn) "বাতিল" else "Cancel")
        }
      },
    )
  }
}

@Composable
private fun ProfileSectionCard(
  title: String,
  icon: ImageVector,
  border: Color,
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit,
) {
  Card(
    modifier = modifier.widthIn(max = 760.dp).fillMaxWidth(),
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, border),
  ) {
    Column(modifier = Modifier.padding(18.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = title,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.primary,
        )
      }
      Spacer(modifier = Modifier.height(10.dp))
      content()
    }
  }
}
