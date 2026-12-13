package com.example.ui.screens.admin

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material.icons.filled.Visibility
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.example.model.BroadcastStoryDoc
import com.example.ui.components.ImageCropEditorDialog
import com.example.ui.components.StoryViewerDialog
import com.example.ui.theme.LocalIslamicPalette
import com.example.utils.AudioUrlValidator
import com.example.utils.CropAspectPreset
import com.example.utils.UrlValidationResult

private val storyAccentSwatches =
  listOf("#1E6F5C", "#0E4D64", "#7C3AED", "#B45309", "#991B1B")

private val storyCategories =
  listOf("Reminder", "Ayah", "Hadith", "Ramadan", "AudioReminder", "Announcement")

private val storyContentKinds =
  listOf(
    BroadcastStoryDoc.KIND_STORY to "Story",
    BroadcastStoryDoc.KIND_DISCUSSION to "Discussion",
    BroadcastStoryDoc.KIND_ARTICLE to "Article",
    BroadcastStoryDoc.KIND_REMINDER to "Reminder",
    BroadcastStoryDoc.KIND_LESSON to "Lesson",
    BroadcastStoryDoc.KIND_ANNOUNCEMENT to "Announcement",
  )

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminStoriesTab(
  stories: List<BroadcastStoryDoc>,
  onSaveStory: (
    existingId: String,
    title: String,
    caption: String,
    contentKind: String,
    articleBody: String,
    mediaType: String,
    mediaUri: Uri?,
    manualMediaUrl: String,
    accentHex: String,
    category: String,
    status: String,
    isPermanent: Boolean,
    durationHours: Int,
    isActive: Boolean,
  ) -> Unit,
  onDeleteStory: (String) -> Unit,
  onSetStoryStatus: (String, String) -> Unit = { _, _ -> },
) {
  val context = LocalContext.current
  var showDialog by remember { mutableStateOf(false) }
  var editing by remember { mutableStateOf<BroadcastStoryDoc?>(null) }
  var pickedMediaUri by remember { mutableStateOf<Uri?>(null) }
  var pendingStoryCropSource by remember { mutableStateOf<String?>(null) }
  var previewStory by remember { mutableStateOf<BroadcastStoryDoc?>(null) }

  val imagePicker =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri != null) pendingStoryCropSource = uri.toString()
    }

  val videoPicker =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
      if (uri != null) pickedMediaUri = uri
    }

  val audioPicker =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
      if (uri != null) pickedMediaUri = uri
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
        Row(
          modifier = Modifier.padding(12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.Campaign,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
          )
          Text(
            text =
              "Publish Text, Image, Video, or Audio Islamic Stories & Content. Choose Permanent (no expiry) or Temporary duration, preview before publishing, and archive or unarchive anytime.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
          )
        }
      }
    }

    item {
      Button(
        onClick = {
          pickedMediaUri = null
          editing = null
          showDialog = true
        },
        modifier = Modifier.fillMaxWidth().testTag("admin_add_story_button"),
        shape = RoundedCornerShape(14.dp),
      ) {
        Icon(Icons.Filled.Add, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text("Publish Islamic Story / Content")
      }
    }

    if (stories.isEmpty()) {
      item {
        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
          Text(
            text = "No Islamic stories or content published yet.",
            modifier = Modifier.padding(18.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }

    items(stories, key = { it.resolvedId() }) { story ->
      val sid = story.resolvedId()
      val now = System.currentTimeMillis()
      val isArchived = story.isArchived()
      val isExpired = story.isExpired(now)
      val typeIcon =
        when (story.mediaType.uppercase()) {
          "IMAGE" -> Icons.Filled.Image
          "VIDEO" -> Icons.Filled.PlayCircle
          "AUDIO" -> Icons.Filled.GraphicEq
          else -> Icons.Filled.AutoAwesome
        }
      val lifecycleLabel =
        when {
          isArchived -> "Archived"
          !story.isActive -> "Hidden"
          isExpired -> "Expired"
          else -> "Published"
        }
      val durationLabel = if (story.isPermanent()) "Permanent" else "Temporary"

      Card(
        modifier = Modifier.fillMaxWidth().testTag("admin_story_card_$sid"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, LocalIslamicPalette.current.cardBorder),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(14.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = typeIcon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
          )
          Spacer(Modifier.width(12.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(story.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            if (story.caption.isNotBlank()) {
              Text(
                text = story.caption,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
            }
            Text(
              text = "${story.resolvedContentKind()} • ${story.mediaType} • ${story.category} • $durationLabel • $lifecycleLabel",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          IconButton(
            onClick = { previewStory = story },
            modifier = Modifier.testTag("admin_preview_story_$sid"),
          ) {
            Icon(Icons.Filled.Visibility, contentDescription = "Preview Story")
          }
          IconButton(
            onClick = {
              val nextStatus =
                if (isArchived) BroadcastStoryDoc.STATUS_PUBLISHED
                else BroadcastStoryDoc.STATUS_ARCHIVED
              onSetStoryStatus(sid, nextStatus)
            },
            modifier = Modifier.testTag("admin_archive_story_$sid"),
          ) {
            Icon(
              imageVector = if (isArchived) Icons.Filled.Unarchive else Icons.Filled.Archive,
              contentDescription = if (isArchived) "Unarchive Story" else "Archive Story",
            )
          }
          IconButton(
            onClick = {
              pickedMediaUri = null
              editing = story
              showDialog = true
            }
          ) {
            Icon(Icons.Filled.Edit, contentDescription = "Edit Story")
          }
          IconButton(
            onClick = { onDeleteStory(sid) },
            modifier = Modifier.testTag("admin_delete_story_$sid"),
          ) {
            Icon(
              Icons.Filled.DeleteOutline,
              contentDescription = "Delete Story",
              tint = MaterialTheme.colorScheme.error,
            )
          }
        }
      }
    }
  }

  if (showDialog) {
    val existing = editing
    val existingId = existing?.resolvedId() ?: ""
    var title by remember(existingId) { mutableStateOf(existing?.title ?: "") }
    var caption by remember(existingId) { mutableStateOf(existing?.caption ?: "") }
    var contentKind by remember(existingId) {
      mutableStateOf(existing?.resolvedContentKind() ?: BroadcastStoryDoc.KIND_STORY)
    }
    var articleBody by remember(existingId) { mutableStateOf(existing?.articleBody ?: "") }
    var mediaType by remember(existingId) { mutableStateOf(existing?.mediaType ?: "TEXT") }
    var mediaUrl by remember(existingId) { mutableStateOf(existing?.mediaUrl ?: "") }
    var accentHex by remember(existingId) { mutableStateOf(existing?.accentHex ?: "#1E6F5C") }
    var category by remember(existingId) { mutableStateOf(existing?.category ?: "Reminder") }
    var isPermanent by remember(existingId) { mutableStateOf(existing?.isPermanent() ?: false) }
    var durationHours by remember(existingId) { mutableIntStateOf(24) }
    var customHoursText by remember(existingId) { mutableStateOf("24") }
    var status by remember(existingId) {
      mutableStateOf(existing?.status ?: BroadcastStoryDoc.STATUS_PUBLISHED)
    }
    var isActive by remember(existingId) { mutableStateOf(existing?.isActive ?: true) }
    var validationError by remember(existingId) { mutableStateOf<String?>(null) }

    AlertDialog(
      onDismissRequest = { showDialog = false },
      properties = DialogProperties(usePlatformDefaultWidth = false),
      modifier = Modifier.padding(horizontal = 24.dp),
      title = { Text(if (existing == null) "Publish Islamic Story / Discussion" else "Edit Islamic Content") },
      text = {
        Column(
          modifier = Modifier.verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text("Format Kind:", style = MaterialTheme.typography.labelLarge)
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            storyContentKinds.forEach { (kindKey, kindLabel) ->
              FilterChip(
                selected = contentKind == kindKey,
                onClick = { contentKind = kindKey },
                label = { Text(kindLabel) },
                modifier = Modifier.testTag("admin_story_kind_$kindKey"),
              )
            }
          }

          OutlinedTextField(
            value = title,
            onValueChange = {
              title = it
              validationError = null
            },
            label = { Text("Headline / Title *") },
            modifier = Modifier.fillMaxWidth().testTag("admin_story_title_input"),
          )
          OutlinedTextField(
            value = caption,
            onValueChange = {
              caption = it
              validationError = null
            },
            label = {
              Text(if (mediaType == "TEXT") "Short Summary / Quote *" else "Caption / Notes (optional)")
            },
            minLines = 2,
            modifier = Modifier.fillMaxWidth().testTag("admin_story_caption_input"),
          )
          OutlinedTextField(
            value = articleBody,
            onValueChange = {
              articleBody = it
              validationError = null
            },
            label = { Text("Full Story / Discussion Article Body (optional)") },
            minLines = 3,
            modifier = Modifier.fillMaxWidth().testTag("admin_story_article_body_input"),
          )

          Text("Media Format:", style = MaterialTheme.typography.labelLarge)
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            listOf("TEXT", "AUDIO", "IMAGE", "VIDEO").forEach { option ->
              FilterChip(
                selected = mediaType == option,
                onClick = {
                  mediaType = option
                  pickedMediaUri = null
                  validationError = null
                },
                label = { Text(option) },
                modifier = Modifier.testTag("admin_story_type_$option"),
              )
            }
          }

          if (mediaType != "TEXT") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
              OutlinedButton(
                onClick = {
                  when (mediaType) {
                    "IMAGE" ->
                      imagePicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                      )
                    "VIDEO" -> videoPicker.launch(arrayOf("video/*"))
                    "AUDIO" -> audioPicker.launch(arrayOf("audio/*"))
                  }
                },
                modifier = Modifier.weight(1f).testTag("admin_story_pick_media_button"),
              ) {
                Icon(
                  imageVector = if (mediaType == "AUDIO") Icons.Filled.AudioFile else Icons.Filled.PhotoLibrary,
                  contentDescription = null,
                )
                Spacer(Modifier.width(8.dp))
                Text(
                  when {
                    pickedMediaUri != null ->
                      "Selected: ${resolveUriDisplayName(context, pickedMediaUri!!)}"
                    mediaType == "IMAGE" -> "Pick & Crop Image"
                    mediaType == "VIDEO" -> "Pick Video (MP4)"
                    else -> "Pick Audio (MP3/M4A)"
                  }
                )
              }
              val cropTarget =
                if (mediaType == "IMAGE") {
                  pickedMediaUri?.toString()
                    ?: mediaUrl.trim().takeIf { it.startsWith("https://", true) }
                } else null
              if (cropTarget != null) {
                OutlinedButton(
                  onClick = { pendingStoryCropSource = cropTarget },
                  modifier = Modifier.testTag("admin_story_crop_image_button"),
                ) {
                  Icon(Icons.Filled.Crop, contentDescription = null, modifier = Modifier.size(18.dp))
                }
              }
            }
            OutlinedTextField(
              value = mediaUrl,
              onValueChange = {
                mediaUrl = it
                if (it.isNotBlank()) pickedMediaUri = null
                validationError = null
              },
              label = { Text("Or Direct HTTPS ${mediaType.lowercase()} URL *") },
              placeholder = {
                Text(
                  when (mediaType) {
                    "VIDEO" -> "https://cdn.example.com/reel.mp4"
                    "AUDIO" -> "https://cdn.example.com/reminder.mp3"
                    else -> "https://cdn.example.com/poster.jpg"
                  }
                )
              },
              modifier = Modifier.fillMaxWidth().testTag("admin_story_media_url_input"),
            )
          }

          Text("Category:", style = MaterialTheme.typography.labelLarge)
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            storyCategories.forEach { cat ->
              FilterChip(
                selected = category == cat,
                onClick = { category = cat },
                label = { Text(cat) },
              )
            }
          }

          Text("Accent Theme Color:", style = MaterialTheme.typography.labelLarge)
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            storyAccentSwatches.forEach { hex ->
              val parsed =
                runCatching { Color(android.graphics.Color.parseColor(hex)) }
                  .getOrDefault(Color(0xFF1E6F5C))
              val selected = accentHex == hex
              Box(
                modifier =
                  Modifier.size(32.dp)
                    .clip(CircleShape)
                    .background(parsed)
                    .clickable { accentHex = hex },
                contentAlignment = Alignment.Center,
              ) {
                if (selected) {
                  Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(Color.White))
                }
              }
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text("Permanent Content (No Expiry)", fontWeight = FontWeight.Medium)
              Text(
                text =
                  if (isPermanent) "Stays permanently in Library until archived/deleted"
                  else "Temporary Story expires after selected hours",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Switch(
              checked = isPermanent,
              onCheckedChange = { isPermanent = it },
              modifier = Modifier.testTag("admin_story_permanent_switch"),
            )
          }

          if (!isPermanent) {
            Text("Temporary Duration:", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              listOf(12 to "12h", 24 to "24h", 72 to "3d", 168 to "7d").forEach { (hrs, lbl) ->
                FilterChip(
                  selected = durationHours == hrs,
                  onClick = {
                    durationHours = hrs
                    customHoursText = hrs.toString()
                  },
                  label = { Text(lbl) },
                )
              }
            }
            OutlinedTextField(
              value = customHoursText,
              onValueChange = { txt ->
                val digits = txt.filter { it.isDigit() }
                customHoursText = digits
                digits.toIntOrNull()?.takeIf { it > 0 }?.let { durationHours = it.coerceIn(1, 720) }
              },
              label = { Text("Custom Expiry Hours (1-720)") },
              modifier = Modifier.fillMaxWidth(),
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            listOf(
              BroadcastStoryDoc.STATUS_PUBLISHED to "Published",
              BroadcastStoryDoc.STATUS_ARCHIVED to "Archived",
            ).forEach { (st, lbl) ->
              FilterChip(
                selected = status == st,
                onClick = { status = st },
                label = { Text(lbl) },
                modifier = Modifier.testTag("admin_story_status_$st"),
              )
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text("Visible Immediately")
            Switch(checked = isActive, onCheckedChange = { isActive = it })
          }

          OutlinedButton(
            onClick = {
              val previewMedia = pickedMediaUri?.toString() ?: mediaUrl.trim()
              previewStory =
                BroadcastStoryDoc(
                  id = existingId.ifBlank { "preview" },
                  title = title.trim().ifBlank { "Story Preview" },
                  caption = caption.trim(),
                  contentKind = contentKind,
                  articleBody = articleBody.trim(),
                  mediaType = mediaType,
                  mediaUrl = previewMedia,
                  accentHex = accentHex,
                  category = category,
                  status = status,
                  createdAtMs = System.currentTimeMillis(),
                  expiresAtMs =
                    if (isPermanent) 0L
                    else System.currentTimeMillis() + durationHours * 3600L * 1000L,
                  isActive = isActive,
                )
            },
            modifier = Modifier.fillMaxWidth().testTag("admin_story_preview_button"),
          ) {
            Icon(Icons.Filled.Visibility, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Preview Before Publishing")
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
              validationError = "Headline / Title is required."
              return@Button
            }
            if (mediaType == "TEXT" && caption.isBlank() && articleBody.isBlank()) {
              validationError = "Message text or article body is required for TEXT content."
              return@Button
            }
            val chosenUri = pickedMediaUri
            if (mediaType != "TEXT" && chosenUri == null) {
              if (mediaUrl.isBlank()) {
                validationError = "Pick a file or paste an https:// URL for $mediaType stories."
                return@Button
              }
              val check =
                when (mediaType) {
                  "AUDIO" -> AudioUrlValidator.validateHttpsAudioUrl(mediaUrl)
                  "VIDEO" -> AudioUrlValidator.validateHttpsVideoUrl(mediaUrl)
                  else -> AudioUrlValidator.validateOptionalHttpsUrl(mediaUrl)
                }
              when (check) {
                is UrlValidationResult.Invalid -> {
                  validationError = check.reason
                  return@Button
                }
                is UrlValidationResult.Valid -> mediaUrl = check.normalizedUrl
              }
            }
            onSaveStory(
              existingId,
              title.trim(),
              caption.trim(),
              contentKind,
              articleBody.trim(),
              mediaType,
              chosenUri,
              if (chosenUri != null) "" else mediaUrl.trim(),
              accentHex,
              category,
              status,
              isPermanent,
              durationHours,
              isActive,
            )
            showDialog = false
          },
          modifier = Modifier.testTag("admin_story_save_button"),
        ) {
          Text(if (pickedMediaUri != null) "Upload & Save" else "Save")
        }
      },
      dismissButton = { TextButton(onClick = { showDialog = false }) { Text("Cancel") } },
    )
  }

  pendingStoryCropSource?.let { src ->
    ImageCropEditorDialog(
      sourceUriOrUrl = src,
      title = "Crop Story Image",
      initialAspect = CropAspectPreset.PORTRAIT_9_16,
      onDismiss = { pendingStoryCropSource = null },
      onCropped = { uri ->
        pickedMediaUri = uri
        pendingStoryCropSource = null
      },
    )
  }

  previewStory?.let { storyToPreview ->
    StoryViewerDialog(
      story = storyToPreview,
      onDismiss = { previewStory = null },
    )
  }
}
