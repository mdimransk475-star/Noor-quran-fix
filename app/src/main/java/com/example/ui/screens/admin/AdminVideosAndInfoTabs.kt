package com.example.ui.screens.admin

import android.net.Uri
import android.os.Build
import android.view.TextureView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.VisibilityOff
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
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.DialogProperties
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import coil.compose.AsyncImage
import com.example.model.AmbienceType
import com.example.model.BackgroundVideoAsset
import com.example.model.PublicInfoItem
import com.example.ui.components.ImageCropEditorDialog
import com.example.ui.theme.LocalIslamicPalette
import com.example.utils.AudioUrlValidator
import com.example.utils.CropAspectPreset
import com.example.utils.UrlValidationResult

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminBackgroundVideosTab(
  videos: List<BackgroundVideoAsset>,
  onSaveVideo: (
    existingId: String,
    title: String,
    titleBn: String,
    description: String,
    category: String,
    suggestedAmbienceId: String,
    videoUri: Uri?,
    manualVideoUrl: String,
    thumbUri: Uri?,
    manualThumbUrl: String,
    isActive: Boolean,
    sortOrder: Int,
    hasAudio: Boolean,
    defaultMuted: Boolean,
    defaultVolume: Float,
  ) -> Unit,
  onDeleteVideo: (String) -> Unit,
) {
  val context = LocalContext.current
  var showDialog by remember { mutableStateOf(false) }
  var editing by remember { mutableStateOf<BackgroundVideoAsset?>(null) }
  var pickedVideoUri by remember { mutableStateOf<Uri?>(null) }
  var pickedThumbUri by remember { mutableStateOf<Uri?>(null) }
  var pendingThumbCropSource by remember { mutableStateOf<String?>(null) }

  val videoPicker =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
      if (uri != null) pickedVideoUri = uri
    }

  val thumbPicker =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri != null) pendingThumbCropSource = uri.toString()
    }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    item {
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
      ) {
        Text(
          text =
            "Manage muted scenic MP4 video loops for the Audio Player. Active videos appear in every reader's Scenic Video picker with offline thumbnail fallback.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onPrimaryContainer,
          modifier = Modifier.padding(12.dp),
        )
      }
    }

    item {
      Button(
        onClick = {
          pickedVideoUri = null
          pickedThumbUri = null
          editing = null
          showDialog = true
        },
        modifier = Modifier.fillMaxWidth().testTag("admin_add_bg_video_button"),
        shape = RoundedCornerShape(14.dp),
      ) {
        Icon(Icons.Filled.Add, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text("Add Background Video")
      }
    }

    if (videos.isEmpty()) {
      item {
        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
          Text(
            text = "No custom background videos configured yet.",
            modifier = Modifier.padding(18.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }

    items(videos.sortedWith(compareBy({ it.sortOrder }, { it.title })), key = { it.resolvedId() }) { vid ->
      Card(
        modifier = Modifier.fillMaxWidth().testTag("admin_bg_video_card_${vid.resolvedId()}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, LocalIslamicPalette.current.cardBorder),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(12.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          if (vid.thumbnailUrl.startsWith("https://", ignoreCase = true)) {
            AsyncImage(
              model = vid.thumbnailUrl,
              contentDescription = vid.title,
              contentScale = ContentScale.Crop,
              modifier = Modifier.size(60.dp).clip(RoundedCornerShape(12.dp)),
            )
          } else {
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.primaryContainer,
              modifier = Modifier.size(52.dp),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.Movie, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
              }
            }
          }
          Spacer(Modifier.width(12.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(vid.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
              text = "${vid.category} • #${vid.sortOrder} • ${if (vid.isActive) "Active" else "Hidden"}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              text = vid.videoUrl,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.primary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          IconButton(
            onClick = {
              pickedVideoUri = null
              pickedThumbUri = null
              editing = vid
              showDialog = true
            }
          ) {
            Icon(Icons.Filled.Edit, contentDescription = "Edit Video")
          }
          IconButton(
            onClick = { onDeleteVideo(vid.resolvedId()) },
            modifier = Modifier.testTag("admin_delete_bg_video_${vid.resolvedId()}"),
          ) {
            Icon(
              Icons.Filled.DeleteOutline,
              contentDescription = "Delete Video",
              tint = MaterialTheme.colorScheme.error,
            )
          }
        }
      }
    }
  }

  if (showDialog) {
    val existing = editing
    var title by remember(existing?.resolvedId()) { mutableStateOf(existing?.title ?: "") }
    var titleBn by remember(existing?.resolvedId()) { mutableStateOf(existing?.titleBn ?: "") }
    var description by remember(existing?.resolvedId()) { mutableStateOf(existing?.description ?: "") }
    var category by remember(existing?.resolvedId()) { mutableStateOf(existing?.category ?: "Nature") }
    var suggestedAmbienceId by remember(existing?.resolvedId()) {
      mutableStateOf(existing?.suggestedAmbienceId ?: AmbienceType.SERENE_DAWN.id)
    }
    var videoUrl by remember(existing?.resolvedId()) { mutableStateOf(existing?.videoUrl ?: "") }
    var thumbUrl by remember(existing?.resolvedId()) { mutableStateOf(existing?.thumbnailUrl ?: "") }
    var sortOrderText by remember(existing?.resolvedId()) {
      mutableStateOf((existing?.sortOrder ?: 50).toString())
    }
    var isActive by remember(existing?.resolvedId()) { mutableStateOf(existing?.isActive ?: true) }
    var hasAudio by remember(existing?.resolvedId()) { mutableStateOf(existing?.hasAudio ?: false) }
    var defaultMuted by remember(existing?.resolvedId()) { mutableStateOf(existing?.defaultMuted ?: true) }
    var defaultVolume by remember(existing?.resolvedId()) { mutableFloatStateOf(existing?.defaultVolume ?: 0.6f) }
    var showPreview by remember(existing?.resolvedId()) { mutableStateOf(false) }
    var validationError by remember(existing?.resolvedId()) { mutableStateOf<String?>(null) }

    AlertDialog(
      onDismissRequest = { showDialog = false },
      properties = DialogProperties(usePlatformDefaultWidth = false),
      modifier = Modifier.padding(horizontal = 24.dp),
      title = { Text(if (existing == null) "Add Background Video" else "Edit Background Video") },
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
            label = { Text("Video Title (English) *") },
            modifier = Modifier.fillMaxWidth().testTag("admin_bg_video_title_input"),
          )
          OutlinedTextField(
            value = titleBn,
            onValueChange = { titleBn = it },
            label = { Text("Video Title (Bengali)") },
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = description,
            onValueChange = { description = it },
            label = { Text("Short Description (optional)") },
            modifier = Modifier.fillMaxWidth(),
          )

          Text("Category:", style = MaterialTheme.typography.labelLarge)
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            listOf("Nature", "Rain", "Water", "Sky", "Mosque", "Fire").forEach { cat ->
              FilterChip(
                selected = category == cat,
                onClick = { category = cat },
                label = { Text(cat) },
              )
            }
          }

          Text("Suggested Ambience:", style = MaterialTheme.typography.labelLarge)
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            AmbienceType.entries.forEach { amb ->
              FilterChip(
                selected = suggestedAmbienceId == amb.id,
                onClick = { suggestedAmbienceId = amb.id },
                label = { Text(amb.titleEn) },
              )
            }
          }

          OutlinedButton(
            onClick = { videoPicker.launch(arrayOf("video/*")) },
            modifier = Modifier.fillMaxWidth().testTag("admin_bg_video_pick_file_button"),
          ) {
            Icon(Icons.Filled.Movie, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(
              if (pickedVideoUri != null)
                "Video: ${resolveUriDisplayName(context, pickedVideoUri!!)}"
              else "Pick MP4 Video from Device"
            )
          }
          OutlinedTextField(
            value = videoUrl,
            onValueChange = {
              videoUrl = it
              if (it.isNotBlank()) pickedVideoUri = null
              validationError = null
            },
            label = { Text("Or Direct HTTPS Video URL *") },
            placeholder = { Text("https://cdn.example.com/nature-loop.mp4") },
            modifier = Modifier.fillMaxWidth().testTag("admin_bg_video_url_input"),
          )

          val previewUri =
            pickedVideoUri
              ?: videoUrl.trim().takeIf { it.startsWith("https://", ignoreCase = true) }?.let { Uri.parse(it) }
          if (previewUri != null) {
            OutlinedButton(
              onClick = { showPreview = !showPreview },
              modifier = Modifier.fillMaxWidth(),
            ) {
              Icon(
                imageVector = if (showPreview) Icons.Filled.VisibilityOff else Icons.Filled.PlayArrow,
                contentDescription = null,
              )
              Spacer(Modifier.width(8.dp))
              Text(if (showPreview) "Hide Video Preview" else "Preview Muted Video Loop")
            }
            if (showPreview && !Build.FINGERPRINT.equals("robolectric", ignoreCase = true)) {
              val previewPlayer =
                remember(previewUri) {
                  ExoPlayer.Builder(context).build().apply {
                    volume = if (hasAudio && !defaultMuted) defaultVolume else 0f
                    repeatMode = Player.REPEAT_MODE_ALL
                    playWhenReady = true
                    setMediaItem(MediaItem.fromUri(previewUri))
                    prepare()
                  }
                }
              DisposableEffect(previewPlayer) {
                onDispose { previewPlayer.release() }
              }
              AndroidView(
                factory = { ctx -> TextureView(ctx).also { previewPlayer.setVideoTextureView(it) } },
                modifier = Modifier.fillMaxWidth().height(160.dp).clip(RoundedCornerShape(14.dp)),
              )
            }
          }

          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
              onClick = {
                thumbPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
              },
              modifier = Modifier.weight(1f),
            ) {
              Icon(Icons.Filled.PhotoLibrary, contentDescription = null)
              Spacer(Modifier.width(8.dp))
              Text(
                if (pickedThumbUri != null)
                  "Thumb: ${resolveUriDisplayName(context, pickedThumbUri!!)}"
                else "Pick & Crop Thumbnail"
              )
            }
            val cropTarget =
              pickedThumbUri?.toString()
                ?: thumbUrl.trim().takeIf { it.startsWith("https://", true) }
            if (cropTarget != null) {
              OutlinedButton(onClick = { pendingThumbCropSource = cropTarget }) {
                Icon(Icons.Filled.Crop, contentDescription = null, modifier = Modifier.size(18.dp))
              }
            }
          }
          OutlinedTextField(
            value = thumbUrl,
            onValueChange = {
              thumbUrl = it
              if (it.isNotBlank()) pickedThumbUri = null
              validationError = null
            },
            label = { Text("Or Thumbnail HTTPS URL (optional)") },
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = sortOrderText,
            onValueChange = { sortOrderText = it.filter { ch -> ch.isDigit() } },
            label = { Text("Sort Order (1 = First)") },
            modifier = Modifier.fillMaxWidth(),
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text("Video Contains Built-in Audio")
            Switch(
              checked = hasAudio,
              onCheckedChange = {
                hasAudio = it
                if (!it) defaultMuted = true
              },
              modifier = Modifier.testTag("admin_bg_video_has_audio_switch"),
            )
          }
          if (hasAudio) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text("Mute Video Audio by Default")
              Switch(
                checked = defaultMuted,
                onCheckedChange = { defaultMuted = it },
                modifier = Modifier.testTag("admin_bg_video_default_muted_switch"),
              )
            }
            Text("Default Video Sound Volume (${(defaultVolume * 100).toInt()}%)")
            Slider(
              value = defaultVolume,
              onValueChange = { defaultVolume = it },
              valueRange = 0f..1f,
            )
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text("Active for Listeners")
            Switch(checked = isActive, onCheckedChange = { isActive = it })
          }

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
            if (title.isBlank()) {
              validationError = "Video title is required."
              return@Button
            }
            val chosenVideo = pickedVideoUri
            val normalizedVideoUrl =
              if (chosenVideo != null) ""
              else {
                when (val check = AudioUrlValidator.validateHttpsVideoUrl(videoUrl)) {
                  is UrlValidationResult.Invalid -> {
                    validationError = check.reason
                    return@Button
                  }
                  is UrlValidationResult.Valid -> check.normalizedUrl
                }
              }
            val chosenThumb = pickedThumbUri
            val normalizedThumbUrl =
              if (chosenThumb != null) ""
              else {
                when (val check = AudioUrlValidator.validateOptionalHttpsUrl(thumbUrl)) {
                  is UrlValidationResult.Invalid -> {
                    validationError = check.reason
                    return@Button
                  }
                  is UrlValidationResult.Valid -> check.normalizedUrl
                }
              }
            onSaveVideo(
              existing?.resolvedId() ?: "",
              title.trim(),
              titleBn.trim(),
              description.trim(),
              category,
              suggestedAmbienceId,
              chosenVideo,
              normalizedVideoUrl,
              chosenThumb,
              normalizedThumbUrl,
              isActive,
              sortOrderText.toIntOrNull() ?: 50,
              hasAudio,
              if (hasAudio) defaultMuted else true,
              defaultVolume,
            )
            showDialog = false
          },
          modifier = Modifier.testTag("admin_bg_video_save_button"),
        ) {
          Text(if (pickedVideoUri != null || pickedThumbUri != null) "Upload & Save" else "Save")
        }
      },
      dismissButton = { TextButton(onClick = { showDialog = false }) { Text("Cancel") } },
    )
  }

  pendingThumbCropSource?.let { src ->
    ImageCropEditorDialog(
      sourceUriOrUrl = src,
      title = "Crop Video Thumbnail",
      initialAspect = CropAspectPreset.LANDSCAPE_16_9,
      onDismiss = { pendingThumbCropSource = null },
      onCropped = { uri ->
        pickedThumbUri = uri
        pendingThumbCropSource = null
      },
    )
  }
}

private val publicInfoTypeOptions =
  listOf("SUBSCRIPTION", "CHALLENGE", "INSTAGRAM", "WHATSAPP", "ANNOUNCEMENT", "LINK")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminPublicInfoTab(
  items: List<PublicInfoItem>,
  onSaveItem: (PublicInfoItem) -> Unit,
  onDeleteItem: (String) -> Unit,
  onMoveItem: (String, Boolean) -> Unit,
) {
  var showDialog by remember { mutableStateOf(false) }
  var editing by remember { mutableStateOf<PublicInfoItem?>(null) }

  val sortedItems = remember(items) {
    items.sortedWith(compareBy({ it.sortOrder }, { it.title }))
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    item {
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
      ) {
        Text(
          text =
            "Manage Public Profile Information displayed to all users on their Profile screen (Free Subscription, Challenges, Instagram, WhatsApp, Announcements, and Helpful Links). Regular users have read-only access.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onPrimaryContainer,
          modifier = Modifier.padding(12.dp),
        )
      }
    }

    item {
      Button(
        onClick = {
          editing = null
          showDialog = true
        },
        modifier = Modifier.fillMaxWidth().testTag("admin_add_public_info_button"),
        shape = RoundedCornerShape(14.dp),
      ) {
        Icon(Icons.Filled.Add, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text("Add Public Profile Item")
      }
    }

    if (sortedItems.isEmpty()) {
      item {
        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
          Text(
            text = "No public profile info cards added yet.",
            modifier = Modifier.padding(18.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }

    items(sortedItems, key = { it.resolvedId() }) { item ->
      val id = item.resolvedId()
      Card(
        modifier = Modifier.fillMaxWidth().testTag("admin_public_info_card_$id"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, LocalIslamicPalette.current.cardBorder),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(12.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            Icons.Filled.Public,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
          )
          Spacer(Modifier.width(12.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = item.title,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            if (item.description.isNotBlank()) {
              Text(
                text = item.description,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
            }
            Text(
              text = "${item.itemType} • Order #${item.sortOrder} • ${if (item.isActive) "Visible" else "Hidden"}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          IconButton(onClick = { onMoveItem(id, true) }) {
            Icon(Icons.Filled.ArrowUpward, contentDescription = "Move Up")
          }
          IconButton(onClick = { onMoveItem(id, false) }) {
            Icon(Icons.Filled.ArrowDownward, contentDescription = "Move Down")
          }
          IconButton(
            onClick = {
              editing = item
              showDialog = true
            }
          ) {
            Icon(Icons.Filled.Edit, contentDescription = "Edit")
          }
          IconButton(
            onClick = { onDeleteItem(id) },
            modifier = Modifier.testTag("admin_delete_public_info_$id"),
          ) {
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
    var itemType by remember(existing?.resolvedId()) { mutableStateOf(existing?.itemType ?: "LINK") }
    var title by remember(existing?.resolvedId()) { mutableStateOf(existing?.title ?: "") }
    var titleBn by remember(existing?.resolvedId()) { mutableStateOf(existing?.titleBn ?: "") }
    var description by remember(existing?.resolvedId()) { mutableStateOf(existing?.description ?: "") }
    var actionUrl by remember(existing?.resolvedId()) { mutableStateOf(existing?.actionUrl ?: "") }
    var contactValue by remember(existing?.resolvedId()) { mutableStateOf(existing?.contactValue ?: "") }
    var sortOrderText by remember(existing?.resolvedId()) {
      mutableStateOf((existing?.sortOrder ?: ((sortedItems.maxOfOrNull { it.sortOrder } ?: 0) + 10)).toString())
    }
    var isActive by remember(existing?.resolvedId()) { mutableStateOf(existing?.isActive ?: true) }
    var validationError by remember(existing?.resolvedId()) { mutableStateOf<String?>(null) }

    AlertDialog(
      onDismissRequest = { showDialog = false },
      properties = DialogProperties(usePlatformDefaultWidth = false),
      modifier = Modifier.padding(horizontal = 24.dp),
      title = { Text(if (existing == null) "Add Public Profile Item" else "Edit Public Profile Item") },
      text = {
        Column(
          modifier = Modifier.verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text("Item Type:", style = MaterialTheme.typography.labelLarge)
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            publicInfoTypeOptions.forEach { option ->
              FilterChip(
                selected = itemType == option,
                onClick = { itemType = option },
                label = { Text(option) },
                modifier = Modifier.testTag("admin_public_info_type_$option"),
              )
            }
          }
          OutlinedTextField(
            value = title,
            onValueChange = {
              title = it
              validationError = null
            },
            label = { Text("Title (English) *") },
            modifier = Modifier.fillMaxWidth().testTag("admin_public_info_title_input"),
          )
          OutlinedTextField(
            value = titleBn,
            onValueChange = { titleBn = it },
            label = { Text("Title (Bengali)") },
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = description,
            onValueChange = { description = it },
            label = { Text("Description / Subtitle") },
            minLines = 2,
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = actionUrl,
            onValueChange = {
              actionUrl = it
              validationError = null
            },
            label = { Text("Action HTTPS URL (optional)") },
            placeholder = { Text("https://instagram.com/...") },
            modifier = Modifier.fillMaxWidth().testTag("admin_public_info_url_input"),
          )
          OutlinedTextField(
            value = contactValue,
            onValueChange = { contactValue = it },
            label = { Text("Contact / Handle / Number (optional)") },
            placeholder = { Text("@noorquran or +8801...") },
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = sortOrderText,
            onValueChange = { sortOrderText = it.filter { ch -> ch.isDigit() } },
            label = { Text("Sort Order") },
            modifier = Modifier.fillMaxWidth(),
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text("Visible on User Profile")
            Switch(checked = isActive, onCheckedChange = { isActive = it })
          }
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
            if (title.isBlank()) {
              validationError = "Title is required."
              return@Button
            }
            val urlCheck = AudioUrlValidator.validateOptionalHttpsUrl(actionUrl)
            if (urlCheck is UrlValidationResult.Invalid) {
              validationError = urlCheck.reason
              return@Button
            }
            onSaveItem(
              PublicInfoItem(
                id = existing?.resolvedId() ?: "",
                title = title.trim(),
                titleBn = titleBn.trim(),
                description = description.trim(),
                itemType = itemType,
                actionUrl = (urlCheck as UrlValidationResult.Valid).normalizedUrl,
                contactValue = contactValue.trim(),
                sortOrder = sortOrderText.toIntOrNull() ?: 10,
                isActive = isActive,
              )
            )
            showDialog = false
          },
          modifier = Modifier.testTag("admin_public_info_save_button"),
        ) {
          Text("Save")
        }
      },
      dismissButton = { TextButton(onClick = { showDialog = false }) { Text("Cancel") } },
    )
  }
}
