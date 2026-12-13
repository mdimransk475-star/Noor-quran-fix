package com.example.ui.screens.admin

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.model.BackgroundAudioTrack
import com.example.model.BackgroundImageAsset
import com.example.model.GlobalAppSettings
import com.example.model.Qari
import com.example.model.SurahInfo
import com.example.model.UserProfileDoc
import com.example.ui.components.ImageCropEditorDialog
import com.example.ui.theme.LocalIslamicPalette
import com.example.utils.AudioUrlValidator
import com.example.utils.CropAspectPreset
import com.example.utils.UrlValidationResult

@Composable
fun AdminBackgroundAudioTab(
  tracks: List<BackgroundAudioTrack>,
  activePlayingId: String?,
  onSaveTrack: (String, String, String, String, Uri?, String, Boolean) -> Unit,
  onDelete: (String) -> Unit,
  onPreview: (BackgroundAudioTrack) -> Unit,
) {
  val context = LocalContext.current
  var showDialog by remember { mutableStateOf(false) }
  var editing by remember { mutableStateOf<BackgroundAudioTrack?>(null) }
  var pickedAudioUri by remember { mutableStateOf<Uri?>(null) }
  var pickedAudioDisplayName by remember { mutableStateOf("") }

  val audioPicker =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
      if (uri != null) {
        pickedAudioUri = uri
        pickedAudioDisplayName = resolveUriDisplayName(context, uri).substringBeforeLast('.')
      }
    }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    item {
      Button(
        onClick = {
          pickedAudioUri = null
          pickedAudioDisplayName = ""
          editing = null
          showDialog = true
        },
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
      ) {
        Icon(Icons.Filled.Add, contentDescription = null)
        Spacer(modifier = Modifier.width(8.dp))
        Text("Add Background Audio URL")
      }
    }

    items(tracks, key = { it.id }) { track ->
      val isPlaying = activePlayingId == track.id
      Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, LocalIslamicPalette.current.cardBorder),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(14.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            Icons.Filled.MusicNote,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
          )
          Spacer(modifier = Modifier.width(12.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(track.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
              text = "${track.category} • ${if (track.isActive) "Active" else "Hidden"}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              text = track.audioUrl,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.primary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          IconButton(onClick = { onPreview(track) }) {
            Icon(
              imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
              contentDescription = "Preview",
            )
          }
          IconButton(
            onClick = {
              pickedAudioUri = null
              pickedAudioDisplayName = ""
              editing = track
              showDialog = true
            }
          ) {
            Icon(Icons.Filled.Edit, contentDescription = "Edit")
          }
          IconButton(onClick = { onDelete(track.id) }) {
            Icon(
              Icons.Filled.DeleteOutline,
              contentDescription = "Delete",
              tint = MaterialTheme.colorScheme.error,
            )
          }
        }
      }
    }
  }

  if (showDialog) {
    val existing = editing
    var title by remember(existing?.id, pickedAudioDisplayName) {
      mutableStateOf(
        existing?.title?.ifBlank { null }
          ?: pickedAudioDisplayName.takeIf { it.isNotBlank() }
          ?: ""
      )
    }
    var titleBn by remember(existing?.id) { mutableStateOf(existing?.titleBn ?: "") }
    var category by remember(existing?.id) { mutableStateOf(existing?.category ?: "Serene Ambience") }
    var audioUrl by remember(existing?.id) { mutableStateOf(existing?.audioUrl ?: "") }
    var isActive by remember(existing?.id) { mutableStateOf(existing?.isActive ?: true) }
    var validationError by remember(existing?.id) { mutableStateOf<String?>(null) }

    AlertDialog(
      onDismissRequest = { showDialog = false },
      properties = DialogProperties(usePlatformDefaultWidth = false),
      modifier = Modifier.padding(horizontal = 24.dp),
      title = { Text(if (existing == null) "Upload / Add Background Audio" else "Edit Background Track") },
      text = {
        Column(
          modifier = Modifier.verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedTextField(
            value = title,
            onValueChange = {
              title = it
              validationError = null
            },
            label = { Text("Track Name (English) *") },
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = titleBn,
            onValueChange = { titleBn = it },
            label = { Text("Track Name (Bengali)") },
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = category,
            onValueChange = { category = it },
            label = { Text("Category") },
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedButton(
            onClick = { audioPicker.launch(arrayOf("audio/*")) },
            modifier = Modifier.fillMaxWidth().testTag("admin_bg_audio_pick_file_button"),
          ) {
            Icon(Icons.Filled.AudioFile, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              if (pickedAudioUri != null)
                "Audio File: ${resolveUriDisplayName(context, pickedAudioUri!!)}"
              else "Pick MP3 / Audio File from Device"
            )
          }
          OutlinedTextField(
            value = audioUrl,
            onValueChange = {
              audioUrl = it
              if (it.isNotBlank()) pickedAudioUri = null
              validationError = null
            },
            label = { Text("Or Direct HTTPS Audio URL *") },
            placeholder = { Text("https://cdn.example.com/ambience.mp3") },
            isError = validationError != null,
            modifier = Modifier.fillMaxWidth(),
          )
          if (validationError != null) {
            Text(
              text = validationError!!,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.error,
            )
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text("Visible in Audio Library")
            Switch(checked = isActive, onCheckedChange = { isActive = it })
          }
        }
      },
      confirmButton = {
        Button(
          onClick = {
            if (title.isBlank()) {
              validationError = "Track name cannot be empty."
              return@Button
            }
            val chosenUri = pickedAudioUri
            if (chosenUri != null) {
              onSaveTrack(
                existing?.id ?: "",
                title.trim(),
                titleBn.trim(),
                category.trim().ifBlank { "Serene Ambience" },
                chosenUri,
                "",
                isActive,
              )
              showDialog = false
            } else {
              when (val urlCheck = AudioUrlValidator.validateHttpsAudioUrl(audioUrl)) {
                is UrlValidationResult.Invalid -> validationError = urlCheck.reason
                is UrlValidationResult.Valid -> {
                  onSaveTrack(
                    existing?.id ?: "",
                    title.trim(),
                    titleBn.trim(),
                    category.trim().ifBlank { "Serene Ambience" },
                    null,
                    urlCheck.normalizedUrl,
                    isActive,
                  )
                  showDialog = false
                }
              }
            }
          }
        ) {
          Text(if (pickedAudioUri != null) "Upload & Save" else "Save")
        }
      },
      dismissButton = { TextButton(onClick = { showDialog = false }) { Text("Cancel") } },
    )
  }
}

@Composable
fun AdminBackgroundImagesTab(
  images: List<BackgroundImageAsset>,
  surahs: List<SurahInfo>,
  onSaveImage: (String, String, Int, Uri?, String) -> Unit,
  onDelete: (String) -> Unit,
) {
  val context = LocalContext.current
  var showDialog by remember { mutableStateOf(false) }
  var editing by remember { mutableStateOf<BackgroundImageAsset?>(null) }
  var pickedImageUri by remember { mutableStateOf<Uri?>(null) }
  var pendingImageCropSource by remember { mutableStateOf<String?>(null) }

  val imagePicker =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri != null) {
        pendingImageCropSource = uri.toString()
      }
    }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    item {
      Button(
        onClick = {
          pickedImageUri = null
          editing = null
          showDialog = true
        },
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
      ) {
        Icon(Icons.Filled.PhotoLibrary, contentDescription = null)
        Spacer(modifier = Modifier.width(8.dp))
        Text("Add Background Image URL & Assign to Surah")
      }
    }

    items(images, key = { it.id }) { img ->
      val assignedSurah = surahs.firstOrNull { it.number == img.assignedSurahNumber }
      Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, LocalIslamicPalette.current.cardBorder),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(12.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          AsyncImage(
            model = img.imageUrl,
            contentDescription = img.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(64.dp).clip(RoundedCornerShape(12.dp)),
          )
          Spacer(modifier = Modifier.width(12.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(img.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
              text =
                if (img.assignedSurahNumber > 0)
                  "Assigned: Surah #${img.assignedSurahNumber} (${assignedSurah?.englishName ?: ""})"
                else "General Peaceful Artwork",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          IconButton(
            onClick = {
              pickedImageUri = null
              editing = img
              showDialog = true
            }
          ) {
            Icon(Icons.Filled.Edit, contentDescription = "Edit")
          }
          IconButton(onClick = { onDelete(img.id) }) {
            Icon(
              Icons.Filled.DeleteOutline,
              contentDescription = "Delete",
              tint = MaterialTheme.colorScheme.error,
            )
          }
        }
      }
    }
  }

  if (showDialog) {
    val existing = editing
    var title by remember(existing?.id) { mutableStateOf(existing?.title ?: "") }
    var assignedSurahText by remember(existing?.id) {
      mutableStateOf((existing?.assignedSurahNumber ?: 1).toString())
    }
    var imageUrl by remember(existing?.id) { mutableStateOf(existing?.imageUrl ?: "") }
    var validationError by remember(existing?.id) { mutableStateOf<String?>(null) }

    AlertDialog(
      onDismissRequest = { showDialog = false },
      properties = DialogProperties(usePlatformDefaultWidth = false),
      modifier = Modifier.padding(horizontal = 24.dp),
      title = { Text(if (existing == null) "Upload / Add Background Image" else "Edit Image Assignment") },
      text = {
        Column(
          modifier = Modifier.verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          val previewModel: Any? =
            pickedImageUri ?: imageUrl.takeIf { it.startsWith("https://", ignoreCase = true) }
          if (previewModel != null) {
            AsyncImage(
              model = previewModel,
              contentDescription = "Preview",
              contentScale = ContentScale.Crop,
              modifier = Modifier.fillMaxWidth().height(130.dp).clip(RoundedCornerShape(12.dp)),
            )
          }
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
              onClick = {
                imagePicker.launch(
                  PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
              },
              modifier = Modifier.weight(1f).testTag("admin_bg_image_pick_file_button"),
            ) {
              Icon(Icons.Filled.PhotoLibrary, contentDescription = null)
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                if (pickedImageUri != null)
                  "Image Selected: ${resolveUriDisplayName(context, pickedImageUri!!)}"
                else "Pick & Crop Image from Gallery"
              )
            }
            val cropTarget =
              pickedImageUri?.toString()
                ?: imageUrl.trim().takeIf { it.startsWith("https://", true) }
            if (cropTarget != null) {
              OutlinedButton(
                onClick = { pendingImageCropSource = cropTarget },
                modifier = Modifier.testTag("admin_bg_image_crop_button"),
              ) {
                Icon(Icons.Filled.Crop, contentDescription = null, modifier = Modifier.size(18.dp))
              }
            }
          }
          OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("Image Title") },
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = assignedSurahText,
            onValueChange = { assignedSurahText = it.filter { c -> c.isDigit() } },
            label = { Text("Assign to Surah # (1-114, or 0 for General)") },
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = imageUrl,
            onValueChange = {
              imageUrl = it
              if (it.isNotBlank()) pickedImageUri = null
              validationError = null
            },
            label = { Text("Or Direct HTTPS Image URL *") },
            placeholder = { Text("https://cdn.example.com/islamic-art.jpg") },
            isError = validationError != null,
            modifier = Modifier.fillMaxWidth(),
          )
          if (validationError != null) {
            Text(
              text = validationError!!,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.error,
            )
          }
        }
      },
      confirmButton = {
        Button(
          onClick = {
            val surahNum = (assignedSurahText.toIntOrNull() ?: 0).coerceIn(0, 114)
            val resolvedTitle = title.trim().ifBlank { "Surah #$surahNum Backdrop" }
            val chosenUri = pickedImageUri
            if (chosenUri != null) {
              onSaveImage(existing?.id ?: "", resolvedTitle, surahNum, chosenUri, "")
              showDialog = false
            } else {
              if (imageUrl.isBlank()) {
                validationError = "Pick an image from your gallery or provide a direct https:// image URL."
                return@Button
              }
              when (val check = AudioUrlValidator.validateOptionalHttpsUrl(imageUrl)) {
                is UrlValidationResult.Invalid -> validationError = check.reason
                is UrlValidationResult.Valid -> {
                  onSaveImage(existing?.id ?: "", resolvedTitle, surahNum, null, check.normalizedUrl)
                  showDialog = false
                }
              }
            }
          }
        ) {
          Text(if (pickedImageUri != null) "Upload & Save" else "Save")
        }
      },
      dismissButton = { TextButton(onClick = { showDialog = false }) { Text("Cancel") } },
    )
  }

  pendingImageCropSource?.let { src ->
    ImageCropEditorDialog(
      sourceUriOrUrl = src,
      title = "Crop Background Artwork",
      initialAspect = CropAspectPreset.PORTRAIT_9_16,
      onDismiss = { pendingImageCropSource = null },
      onCropped = { uri ->
        pickedImageUri = uri
        pendingImageCropSource = null
      },
    )
  }
}

@Composable
fun AdminUsersTab(
  currentUid: String,
  users: List<UserProfileDoc>,
  onUpdateAccess: (UserProfileDoc, String, String) -> Unit,
) {
  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    item {
      Text(
        text = "Registered Users (${users.size})",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
      )
    }
    items(users, key = { it.uid }) { user ->
      val isSelf = user.uid == currentUid
      val isUserAdmin = user.role == "admin"
      val isActive = user.status == "active"
      Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, LocalIslamicPalette.current.cardBorder),
      ) {
        Column(modifier = Modifier.padding(14.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = user.displayName.ifBlank { "User" },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = user.email,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Surface(
              shape = RoundedCornerShape(8.dp),
              color =
                if (isUserAdmin) LocalIslamicPalette.current.goldSubtle
                else MaterialTheme.colorScheme.primaryContainer,
            ) {
              Text(
                text = "${user.role.uppercase()} • ${user.status.uppercase()}",
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
              )
            }
          }
          if (!isSelf) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              OutlinedButton(
                onClick = {
                  onUpdateAccess(user, if (isUserAdmin) "user" else "admin", user.status)
                },
                modifier = Modifier.weight(1f),
              ) {
                Text(if (isUserAdmin) "Revoke Admin" else "Make Admin")
              }
              OutlinedButton(
                onClick = {
                  onUpdateAccess(user, user.role, if (isActive) "disabled" else "active")
                },
                modifier = Modifier.weight(1f),
              ) {
                Text(if (isActive) "Disable" else "Activate")
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun AdminAppSettingsTab(
  settings: GlobalAppSettings,
  reciters: List<Qari>,
  onSave: (GlobalAppSettings) -> Unit,
) {
  var appTitle by remember(settings) { mutableStateOf(settings.appTitle) }
  var appTitleBn by remember(settings) { mutableStateOf(settings.appTitleBn) }
  var welcomeTitle by remember(settings) { mutableStateOf(settings.welcomeBannerTitle) }
  var welcomeSub by remember(settings) { mutableStateOf(settings.welcomeBannerSubtitle) }
  var announcement by remember(settings) { mutableStateOf(settings.announcementText) }
  var defaultReciterId by remember(settings) { mutableStateOf(settings.defaultReciterId) }
  var featuredSurahText by remember(settings) {
    mutableStateOf(settings.featuredSurahNumber.toString())
  }
  var enableBgAudio by remember(settings) { mutableStateOf(settings.enableBackgroundAudio) }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    item {
      OutlinedTextField(
        value = appTitle,
        onValueChange = { appTitle = it },
        label = { Text("App Display Title (English)") },
        modifier = Modifier.fillMaxWidth(),
      )
    }
    item {
      OutlinedTextField(
        value = appTitleBn,
        onValueChange = { appTitleBn = it },
        label = { Text("App Display Title (Bengali)") },
        modifier = Modifier.fillMaxWidth(),
      )
    }
    item {
      OutlinedTextField(
        value = welcomeTitle,
        onValueChange = { welcomeTitle = it },
        label = { Text("Home Welcome Banner Title") },
        modifier = Modifier.fillMaxWidth(),
      )
    }
    item {
      OutlinedTextField(
        value = welcomeSub,
        onValueChange = { welcomeSub = it },
        label = { Text("Home Welcome Subtitle") },
        modifier = Modifier.fillMaxWidth(),
      )
    }
    item {
      OutlinedTextField(
        value = announcement,
        onValueChange = { announcement = it },
        label = { Text("Global Announcement Banner (optional)") },
        modifier = Modifier.fillMaxWidth(),
      )
    }
    item {
      OutlinedTextField(
        value = featuredSurahText,
        onValueChange = { featuredSurahText = it.filter { c -> c.isDigit() } },
        label = { Text("Featured Surah # (1-114)") },
        modifier = Modifier.fillMaxWidth(),
      )
    }
    item {
      Text("Default Global Reciter:", style = MaterialTheme.typography.labelLarge)
      LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        items(reciters, key = { it.id }) { qari ->
          FilterChip(
            selected = defaultReciterId == qari.id,
            onClick = { defaultReciterId = qari.id },
            label = { Text(qari.nameEn.substringBefore(" ")) },
          )
        }
      }
    }
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("Enable Background Audio Library")
        Switch(checked = enableBgAudio, onCheckedChange = { enableBgAudio = it })
      }
    }
    item {
      Button(
        onClick = {
          onSave(
            settings.copy(
              appTitle = appTitle.ifBlank { "Noor Quran" },
              appTitleBn = appTitleBn.ifBlank { "নূর কুরআন" },
              welcomeBannerTitle = welcomeTitle,
              welcomeBannerSubtitle = welcomeSub,
              announcementText = announcement.trim(),
              defaultReciterId = defaultReciterId,
              featuredSurahNumber = (featuredSurahText.toIntOrNull() ?: 1).coerceIn(1, 114),
              enableBackgroundAudio = enableBgAudio,
            )
          )
        },
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
      ) {
        Text("Save Application Settings")
      }
    }
  }
}
