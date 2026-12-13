package com.example.ui.screens.admin

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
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
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Podcasts
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.audio.VoiceRecorderState
import com.example.audio.VoiceRecorderStatus
import com.example.model.StoryEpisodeDoc
import com.example.model.StorySeriesDoc
import com.example.ui.components.ImageCropEditorDialog
import com.example.ui.theme.LocalIslamicPalette
import com.example.utils.AudioUrlValidator
import com.example.utils.CropAspectPreset
import com.example.utils.UrlValidationResult
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val podcastCategories =
  listOf("Islamic Story", "Seerah", "Tafsir", "Quran Reflection", "Youth & Family", "Audio Lecture")

private val podcastLanguages = listOf("English", "Bengali", "Arabic", "Bilingual")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminPodcastStudioTab(
  seriesList: List<StorySeriesDoc>,
  episodesList: List<StoryEpisodeDoc>,
  recorderState: VoiceRecorderState,
  onStartRecording: () -> Unit,
  onPauseRecording: () -> Unit,
  onResumeRecording: () -> Unit,
  onStopRecording: () -> Unit,
  onToggleRecorderPreview: () -> Unit,
  onDiscardRecording: () -> Unit,
  onSaveSeries: (StorySeriesDoc, Uri?) -> Unit,
  onDeleteSeries: (String) -> Unit,
  onSaveEpisode: (StoryEpisodeDoc, Uri?, Uri?) -> Unit,
  onSetEpisodeStatus: (String, String) -> Unit,
  onDeleteEpisode: (String) -> Unit,
  onReorderEpisode: (String, String, Boolean) -> Unit,
) {
  val context = LocalContext.current
  val palette = LocalIslamicPalette.current

  var selectedSeriesId by remember(seriesList) {
    mutableStateOf(
      seriesList.firstOrNull()?.resolvedId().orEmpty()
    )
  }
  if (selectedSeriesId.isNotBlank() && seriesList.none { it.resolvedId() == selectedSeriesId }) {
    selectedSeriesId = seriesList.firstOrNull()?.resolvedId().orEmpty()
  }

  var showSeriesDialog by remember { mutableStateOf(false) }
  var editingSeries by remember { mutableStateOf<StorySeriesDoc?>(null) }
  var pickedSeriesCoverUri by remember { mutableStateOf<Uri?>(null) }
  var pendingSeriesCoverCropSource by remember { mutableStateOf<String?>(null) }

  var showEpisodeDialog by remember { mutableStateOf(false) }
  var editingEpisode by remember { mutableStateOf<StoryEpisodeDoc?>(null) }
  var pickedEpisodeAudioUri by remember { mutableStateOf<Uri?>(null) }
  var pickedEpisodeCoverUri by remember { mutableStateOf<Uri?>(null) }
  var pendingEpisodeCoverCropSource by remember { mutableStateOf<String?>(null) }

  var micPermissionDeniedMessage by remember { mutableStateOf<String?>(null) }

  val seriesCoverPicker =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri != null) pendingSeriesCoverCropSource = uri.toString()
    }

  val episodeCoverPicker =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri != null) pendingEpisodeCoverCropSource = uri.toString()
    }

  val episodeAudioPicker =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
      if (uri != null) {
        onDiscardRecording()
        pickedEpisodeAudioUri = uri
      }
    }

  val recordAudioPermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      if (granted) {
        micPermissionDeniedMessage = null
        pickedEpisodeAudioUri = null
        onStartRecording()
      } else {
        micPermissionDeniedMessage =
          "Microphone permission is required to record voice episodes directly inside Studio."
      }
    }

  val selectedSeries = seriesList.firstOrNull { it.resolvedId() == selectedSeriesId }
  val selectedEpisodes =
    remember(episodesList, selectedSeriesId) {
      episodesList
        .filter { it.seriesId == selectedSeriesId }
        .sortedWith(compareBy<StoryEpisodeDoc> { it.episodeNumber }.thenBy { it.createdAtMs })
    }

  LazyColumn(
    modifier = Modifier.fillMaxSize().testTag("admin_podcast_studio_tab"),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
      ) {
        Row(
          modifier = Modifier.padding(12.dp),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(Icons.Filled.Podcasts, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
          Text(
            text =
              "Create Podcast & Audio Story Series, upload episodes or record directly with the built-in Voice Recorder, schedule future releases, and organize playback order.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
          )
        }
      }
    }

    item {
      Button(
        onClick = {
          pickedSeriesCoverUri = null
          editingSeries = null
          showSeriesDialog = true
        },
        modifier = Modifier.fillMaxWidth().testTag("admin_add_series_button"),
        shape = RoundedCornerShape(14.dp),
      ) {
        Icon(Icons.Filled.Add, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text("Create Story / Podcast Series")
      }
    }

    if (seriesList.isEmpty()) {
      item {
        Card(
          modifier = Modifier.fillMaxWidth().testTag("admin_podcast_empty_state"),
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, palette.cardBorder),
        ) {
          Text(
            text =
              "No Audio Story or Podcast Series created yet. Create a series above to start publishing real episodes or recording voice narrations.",
            modifier = Modifier.padding(18.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    } else {
      item {
        Text(
          text = "Series Catalog (${seriesList.size})",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
      }

      items(seriesList, key = { it.resolvedId() }) { ser ->
        val sid = ser.resolvedId()
        val epCount = episodesList.count { it.seriesId == sid }
        val isSelected = sid == selectedSeriesId
        Card(
          onClick = { selectedSeriesId = sid },
          modifier = Modifier.fillMaxWidth().testTag("admin_series_card_$sid"),
          shape = RoundedCornerShape(16.dp),
          colors =
            CardDefaults.cardColors(
              containerColor =
                if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                else MaterialTheme.colorScheme.surface
            ),
          border =
            BorderStroke(
              if (isSelected) 1.5.dp else 1.dp,
              if (isSelected) palette.goldAccent else palette.cardBorder,
            ),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            if (ser.coverImageUrl.startsWith("https://", ignoreCase = true)) {
              AsyncImage(
                model = ser.coverImageUrl,
                contentDescription = ser.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(58.dp).clip(RoundedCornerShape(12.dp)),
              )
            } else {
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(58.dp),
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(Icons.Filled.Podcasts, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                }
              }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(ser.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
              Text(
                text = "${ser.creatorName.ifBlank { "Noor Studio" }} • $epCount episodes • ${ser.status}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            IconButton(
              onClick = {
                pickedSeriesCoverUri = null
                editingSeries = ser
                showSeriesDialog = true
              },
              modifier = Modifier.testTag("admin_edit_series_$sid"),
            ) {
              Icon(Icons.Filled.Edit, contentDescription = "Edit Series")
            }
            IconButton(
              onClick = { onDeleteSeries(sid) },
              modifier = Modifier.testTag("admin_delete_series_$sid"),
            ) {
              Icon(
                Icons.Filled.DeleteOutline,
                contentDescription = "Delete Series",
                tint = MaterialTheme.colorScheme.error,
              )
            }
          }
        }
      }

      if (selectedSeries != null) {
        item {
          Spacer(Modifier.height(6.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Episodes • ${selectedSeries.title}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = "${selectedEpisodes.size} episode(s) in this series",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Button(
              onClick = {
                onDiscardRecording()
                pickedEpisodeAudioUri = null
                pickedEpisodeCoverUri = null
                micPermissionDeniedMessage = null
                editingEpisode = null
                showEpisodeDialog = true
              },
              modifier = Modifier.testTag("admin_add_episode_button"),
              shape = RoundedCornerShape(12.dp),
            ) {
              Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(4.dp))
              Text("Add Episode")
            }
          }
        }

        if (selectedEpisodes.isEmpty()) {
          item {
            Card(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(14.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.dp, palette.cardBorder),
            ) {
              Text(
                text = "No episodes in \"${selectedSeries.title}\" yet. Tap Add Episode to upload MP3/M4A or record with your microphone.",
                modifier = Modifier.padding(16.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        } else {
          items(selectedEpisodes, key = { it.resolvedId() }) { ep ->
            val eid = ep.resolvedId()
            val nowMs = System.currentTimeMillis()
            val statusSummary =
              when {
                ep.isArchived() -> "Archived"
                ep.status.equals(StoryEpisodeDoc.STATUS_DRAFT, true) -> "Draft"
                ep.status.equals(StoryEpisodeDoc.STATUS_SCHEDULED, true) && ep.publishAtMs > nowMs -> {
                  val fmt = SimpleDateFormat("MMM d, HH:mm", Locale.US).format(Date(ep.publishAtMs))
                  "Scheduled ($fmt)"
                }
                else -> "Published"
              }
            Card(
              modifier = Modifier.fillMaxWidth().testTag("admin_episode_card_$eid"),
              shape = RoundedCornerShape(14.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.dp, palette.cardBorder),
            ) {
              Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                  ) {
                    Text(
                      text = "#${ep.episodeNumber}",
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                      style = MaterialTheme.typography.labelMedium,
                      fontWeight = FontWeight.Bold,
                      color = MaterialTheme.colorScheme.primary,
                    )
                  }
                  Spacer(Modifier.width(10.dp))
                  Column(modifier = Modifier.weight(1f)) {
                    Text(ep.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                      text = "$statusSummary • ${formatEpisodeDur(ep.durationSec)}",
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                  IconButton(
                    onClick = { onReorderEpisode(selectedSeriesId, eid, true) },
                    modifier = Modifier.testTag("admin_episode_up_$eid"),
                  ) {
                    Icon(Icons.Filled.ArrowUpward, contentDescription = "Move Up", modifier = Modifier.size(18.dp))
                  }
                  IconButton(
                    onClick = { onReorderEpisode(selectedSeriesId, eid, false) },
                    modifier = Modifier.testTag("admin_episode_down_$eid"),
                  ) {
                    Icon(Icons.Filled.ArrowDownward, contentDescription = "Move Down", modifier = Modifier.size(18.dp))
                  }
                }
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.End,
                ) {
                  TextButton(
                    onClick = {
                      val nextStatus =
                        if (ep.status.equals(StoryEpisodeDoc.STATUS_PUBLISHED, true))
                          StoryEpisodeDoc.STATUS_ARCHIVED
                        else StoryEpisodeDoc.STATUS_PUBLISHED
                      onSetEpisodeStatus(eid, nextStatus)
                    },
                    modifier = Modifier.testTag("admin_episode_toggle_status_$eid"),
                  ) {
                    Icon(
                      imageVector =
                        if (ep.status.equals(StoryEpisodeDoc.STATUS_PUBLISHED, true)) Icons.Filled.Archive
                        else Icons.Filled.Public,
                      contentDescription = null,
                      modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(if (ep.status.equals(StoryEpisodeDoc.STATUS_PUBLISHED, true)) "Archive" else "Publish")
                  }
                  TextButton(
                    onClick = {
                      onDiscardRecording()
                      pickedEpisodeAudioUri = null
                      pickedEpisodeCoverUri = null
                      micPermissionDeniedMessage = null
                      editingEpisode = ep
                      showEpisodeDialog = true
                    },
                    modifier = Modifier.testTag("admin_edit_episode_$eid"),
                  ) {
                    Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Edit")
                  }
                  TextButton(
                    onClick = { onDeleteEpisode(eid) },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("admin_delete_episode_$eid"),
                  ) {
                    Icon(Icons.Filled.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Delete")
                  }
                }
              }
            }
          }
        }
      }
    }
  }

  // Create / Edit Series Dialog
  if (showSeriesDialog) {
    val existing = editingSeries
    val eid = existing?.resolvedId().orEmpty()
    var title by remember(eid) { mutableStateOf(existing?.title ?: "") }
    var titleBn by remember(eid) { mutableStateOf(existing?.titleBn ?: "") }
    var creatorName by remember(eid) { mutableStateOf(existing?.creatorName ?: "Noor Studio") }
    var description by remember(eid) { mutableStateOf(existing?.description ?: "") }
    var category by remember(eid) { mutableStateOf(existing?.category ?: podcastCategories.first()) }
    var language by remember(eid) { mutableStateOf(existing?.language ?: podcastLanguages.first()) }
    var status by remember(eid) { mutableStateOf(existing?.status ?: StorySeriesDoc.STATUS_PUBLISHED) }
    var sortOrderText by remember(eid) { mutableStateOf((existing?.sortOrder ?: 50).toString()) }
    var isFeatured by remember(eid) { mutableStateOf(existing?.isFeatured ?: false) }
    var coverUrl by remember(eid) { mutableStateOf(existing?.coverImageUrl ?: "") }
    var validationError by remember(eid) { mutableStateOf<String?>(null) }

    AlertDialog(
      onDismissRequest = { showSeriesDialog = false },
      properties = DialogProperties(usePlatformDefaultWidth = false),
      modifier = Modifier.padding(horizontal = 24.dp),
      title = { Text(if (existing == null) "Create Story / Podcast Series" else "Edit Series") },
      text = {
        Column(
          modifier = Modifier.verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          val previewCover: Any? =
            pickedSeriesCoverUri ?: coverUrl.takeIf { it.startsWith("https://", true) }
          if (previewCover != null) {
            AsyncImage(
              model = previewCover,
              contentDescription = "Series cover preview",
              contentScale = ContentScale.Crop,
              modifier = Modifier.fillMaxWidth().height(140.dp).clip(RoundedCornerShape(14.dp)),
            )
          }
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
              onClick = {
                seriesCoverPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
              },
              modifier = Modifier.weight(1f).testTag("admin_series_pick_cover_button"),
            ) {
              Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text(if (pickedSeriesCoverUri != null) "Change Cover" else "Pick & Crop Cover")
            }
            val currentCropTarget =
              pickedSeriesCoverUri?.toString()
                ?: coverUrl.trim().takeIf { it.startsWith("https://", true) }
            if (currentCropTarget != null) {
              OutlinedButton(
                onClick = { pendingSeriesCoverCropSource = currentCropTarget },
                modifier = Modifier.testTag("admin_series_crop_existing_button"),
              ) {
                Icon(Icons.Filled.Crop, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Crop")
              }
            }
          }

          OutlinedTextField(
            value = title,
            onValueChange = {
              title = it
              validationError = null
            },
            label = { Text("Series Title *") },
            modifier = Modifier.fillMaxWidth().testTag("admin_series_title_input"),
          )
          OutlinedTextField(
            value = titleBn,
            onValueChange = { titleBn = it },
            label = { Text("Series Title (Bengali)") },
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = creatorName,
            onValueChange = { creatorName = it },
            label = { Text("Creator / Host Name") },
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = description,
            onValueChange = { description = it },
            label = { Text("Series Description") },
            minLines = 2,
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = coverUrl,
            onValueChange = {
              coverUrl = it
              if (it.isNotBlank()) pickedSeriesCoverUri = null
              validationError = null
            },
            label = { Text("Or Cover Image HTTPS URL (optional)") },
            modifier = Modifier.fillMaxWidth(),
          )

          Text("Category:", style = MaterialTheme.typography.labelLarge)
          FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            podcastCategories.forEach { cat ->
              FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
            }
          }

          Text("Language:", style = MaterialTheme.typography.labelLarge)
          FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            podcastLanguages.forEach { lang ->
              FilterChip(selected = language == lang, onClick = { language = lang }, label = { Text(lang) })
            }
          }

          Text("Status:", style = MaterialTheme.typography.labelLarge)
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(
              StorySeriesDoc.STATUS_PUBLISHED to "Published",
              StorySeriesDoc.STATUS_DRAFT to "Draft",
              StorySeriesDoc.STATUS_ARCHIVED to "Archived",
            ).forEach { (st, lbl) ->
              FilterChip(selected = status == st, onClick = { status = st }, label = { Text(lbl) })
            }
          }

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
            Text("Feature on Home Carousel")
            Switch(checked = isFeatured, onCheckedChange = { isFeatured = it })
          }

          if (validationError != null) {
            Text(validationError!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
          }
        }
      },
      confirmButton = {
        Button(
          onClick = {
            if (title.isBlank()) {
              validationError = "Series title is required."
              return@Button
            }
            val chosenCover = pickedSeriesCoverUri
            val resolvedCoverUrl =
              if (chosenCover != null) ""
              else {
                when (val check = AudioUrlValidator.validateOptionalHttpsUrl(coverUrl)) {
                  is UrlValidationResult.Invalid -> {
                    validationError = check.reason
                    return@Button
                  }
                  is UrlValidationResult.Valid -> check.normalizedUrl
                }
              }
            onSaveSeries(
              StorySeriesDoc(
                docId = eid,
                id = eid,
                title = title.trim(),
                titleBn = titleBn.trim().ifBlank { title.trim() },
                description = description.trim(),
                category = category,
                coverImageUrl = resolvedCoverUrl,
                creatorName = creatorName.trim().ifBlank { "Noor Studio" },
                language = language,
                status = status,
                sortOrder = sortOrderText.toIntOrNull() ?: 50,
                isFeatured = isFeatured,
                isActive = status != StorySeriesDoc.STATUS_ARCHIVED,
                createdAtMs = existing?.createdAtMs ?: 0L,
              ),
              chosenCover,
            )
            showSeriesDialog = false
          },
          modifier = Modifier.testTag("admin_series_save_button"),
        ) {
          Text(if (pickedSeriesCoverUri != null) "Upload & Save" else "Save Series")
        }
      },
      dismissButton = { TextButton(onClick = { showSeriesDialog = false }) { Text("Cancel") } },
    )
  }

  // Create / Edit Episode Dialog (Built-in Voice Recorder + Audio File Picker + Direct HTTPS URL)
  if (showEpisodeDialog && selectedSeries != null) {
    val existing = editingEpisode
    val epId = existing?.resolvedId().orEmpty()
    val defaultEpNumber = existing?.episodeNumber ?: ((selectedEpisodes.maxOfOrNull { it.episodeNumber } ?: 0) + 1)
    var title by remember(epId) { mutableStateOf(existing?.title ?: "") }
    var description by remember(epId) { mutableStateOf(existing?.description ?: "") }
    var episodeNumberText by remember(epId) { mutableStateOf(defaultEpNumber.toString()) }
    var durationSecText by remember(epId) { mutableStateOf((existing?.durationSec ?: 0).toString()) }
    var audioUrl by remember(epId) { mutableStateOf(existing?.audioUrl ?: "") }
    var coverUrl by remember(epId) { mutableStateOf(existing?.coverImageUrl ?: "") }
    var status by remember(epId) { mutableStateOf(existing?.status ?: StoryEpisodeDoc.STATUS_PUBLISHED) }
    var scheduleOffsetHours by remember(epId) { mutableIntStateOf(24) }
    var publishAtMs by remember(epId) { mutableLongStateOf(existing?.publishAtMs ?: 0L) }
    var validationError by remember(epId) { mutableStateOf<String?>(null) }

    val recordedUri = recorderState.recordedUri
    val activeAudioUri = pickedEpisodeAudioUri ?: recordedUri

    AlertDialog(
      onDismissRequest = {
        if (recorderState.status != VoiceRecorderStatus.RECORDING &&
          recorderState.status != VoiceRecorderStatus.PAUSED
        ) {
          onDiscardRecording()
          showEpisodeDialog = false
        }
      },
      properties = DialogProperties(usePlatformDefaultWidth = false),
      modifier = Modifier.padding(horizontal = 24.dp),
      title = { Text(if (existing == null) "Add Episode" else "Edit Episode") },
      text = {
        Column(
          modifier = Modifier.verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedTextField(
            value = episodeNumberText,
            onValueChange = { episodeNumberText = it.filter { ch -> ch.isDigit() } },
            label = { Text("Episode #") },
            modifier = Modifier.fillMaxWidth().testTag("admin_episode_number_input"),
          )
          OutlinedTextField(
            value = title,
            onValueChange = {
              title = it
              validationError = null
            },
            label = { Text("Episode Title *") },
            modifier = Modifier.fillMaxWidth().testTag("admin_episode_title_input"),
          )
          OutlinedTextField(
            value = description,
            onValueChange = { description = it },
            label = { Text("Episode Description / Show Notes") },
            minLines = 2,
            modifier = Modifier.fillMaxWidth(),
          )

          // Built-in Studio Voice Recorder Card
          Surface(
            modifier = Modifier.fillMaxWidth().testTag("admin_voice_recorder_panel"),
            shape = RoundedCornerShape(14.dp),
            color = Color(0xFF090C0B),
            border = BorderStroke(1.dp, palette.goldAccent.copy(alpha = 0.5f)),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(
                    Icons.Filled.Mic,
                    contentDescription = null,
                    tint =
                      if (recorderState.status == VoiceRecorderStatus.RECORDING) Color(0xFFFF5252)
                      else palette.goldAccent,
                  )
                  Spacer(Modifier.width(8.dp))
                  Text(
                    text = "Built-in Voice Recorder",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                  )
                }
                Text(
                  text = formatDurationMs(recorderState.elapsedMs),
                  style = MaterialTheme.typography.labelLarge,
                  color = palette.goldAccent,
                  modifier = Modifier.testTag("admin_recorder_timer_text"),
                )
              }

              if (recorderState.status == VoiceRecorderStatus.PLAYING_PREVIEW &&
                recorderState.previewDurationMs > 0L
              ) {
                LinearProgressIndicator(
                  progress = {
                    (recorderState.previewPositionMs.toFloat() / recorderState.previewDurationMs.toFloat())
                      .coerceIn(0f, 1f)
                  },
                  modifier = Modifier.fillMaxWidth(),
                  color = palette.goldAccent,
                )
              }

              if (micPermissionDeniedMessage != null) {
                Text(
                  text = micPermissionDeniedMessage!!,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.error,
                )
              }
              if (recorderState.errorMessage != null) {
                Text(
                  text = recorderState.errorMessage!!,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.error,
                )
              }

              when (recorderState.status) {
                VoiceRecorderStatus.IDLE,
                VoiceRecorderStatus.ERROR -> {
                  Button(
                    onClick = {
                      val granted =
                        ContextCompat.checkSelfPermission(
                          context,
                          Manifest.permission.RECORD_AUDIO,
                        ) == PackageManager.PERMISSION_GRANTED
                      if (granted) {
                        micPermissionDeniedMessage = null
                        pickedEpisodeAudioUri = null
                        onStartRecording()
                      } else {
                        recordAudioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                      }
                    },
                    modifier = Modifier.fillMaxWidth().testTag("admin_recorder_start_button"),
                  ) {
                    Icon(Icons.Filled.Mic, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Start Recording")
                  }
                }
                VoiceRecorderStatus.RECORDING -> {
                  Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                      onClick = onPauseRecording,
                      modifier = Modifier.weight(1f).testTag("admin_recorder_pause_button"),
                    ) {
                      Icon(Icons.Filled.Pause, contentDescription = null)
                      Spacer(Modifier.width(4.dp))
                      Text("Pause")
                    }
                    Button(
                      onClick = {
                        onStopRecording()
                        pickedEpisodeAudioUri = null
                      },
                      colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB91C1C)),
                      modifier = Modifier.weight(1f).testTag("admin_recorder_stop_button"),
                    ) {
                      Icon(Icons.Filled.Stop, contentDescription = null)
                      Spacer(Modifier.width(4.dp))
                      Text("Stop")
                    }
                  }
                }
                VoiceRecorderStatus.PAUSED -> {
                  Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                      onClick = onResumeRecording,
                      modifier = Modifier.weight(1f).testTag("admin_recorder_resume_button"),
                    ) {
                      Icon(Icons.Filled.Mic, contentDescription = null)
                      Spacer(Modifier.width(4.dp))
                      Text("Resume")
                    }
                    Button(
                      onClick = {
                        onStopRecording()
                        pickedEpisodeAudioUri = null
                      },
                      colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB91C1C)),
                      modifier = Modifier.weight(1f).testTag("admin_recorder_stop_button"),
                    ) {
                      Icon(Icons.Filled.Stop, contentDescription = null)
                      Spacer(Modifier.width(4.dp))
                      Text("Finish")
                    }
                  }
                }
                VoiceRecorderStatus.STOPPED,
                VoiceRecorderStatus.PLAYING_PREVIEW -> {
                  Text(
                    text = "Recorded audio ready (${formatDurationMs(recorderState.elapsedMs)} .m4a)",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.goldAccent,
                  )
                  Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                      onClick = onToggleRecorderPreview,
                      modifier = Modifier.weight(1f).testTag("admin_recorder_preview_button"),
                    ) {
                      Icon(
                        if (recorderState.status == VoiceRecorderStatus.PLAYING_PREVIEW) Icons.Filled.Pause
                        else Icons.Filled.PlayArrow,
                        contentDescription = null,
                      )
                      Spacer(Modifier.width(4.dp))
                      Text(
                        if (recorderState.status == VoiceRecorderStatus.PLAYING_PREVIEW) "Pause Preview"
                        else "Preview"
                      )
                    }
                    OutlinedButton(
                      onClick = {
                        onDiscardRecording()
                        onStartRecording()
                      },
                      modifier = Modifier.weight(1f).testTag("admin_recorder_rerecord_button"),
                    ) {
                      Icon(Icons.Filled.Refresh, contentDescription = null)
                      Spacer(Modifier.width(4.dp))
                      Text("Re-record")
                    }
                  }
                }
              }
            }
          }

          // Audio file picker + HTTPS URL fallback
          OutlinedButton(
            onClick = { episodeAudioPicker.launch(arrayOf("audio/*")) },
            modifier = Modifier.fillMaxWidth().testTag("admin_episode_pick_audio_button"),
          ) {
            Icon(Icons.Filled.AudioFile, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(
              if (pickedEpisodeAudioUri != null)
                "Picked: ${resolveUriDisplayName(context, pickedEpisodeAudioUri!!)}"
              else "Or Pick Audio File (MP3/M4A)"
            )
          }

          OutlinedTextField(
            value = audioUrl,
            onValueChange = {
              audioUrl = it
              if (it.isNotBlank()) pickedEpisodeAudioUri = null
              validationError = null
            },
            label = { Text("Or Direct HTTPS Audio URL *") },
            placeholder = { Text("https://cdn.example.com/episode01.mp3") },
            modifier = Modifier.fillMaxWidth().testTag("admin_episode_audio_url_input"),
          )

          OutlinedTextField(
            value = durationSecText,
            onValueChange = { durationSecText = it.filter { ch -> ch.isDigit() } },
            label = { Text("Duration (seconds, auto-filled for recordings)") },
            modifier = Modifier.fillMaxWidth(),
          )

          // Episode cover artwork + cropper
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
              onClick = {
                episodeCoverPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
              },
              modifier = Modifier.weight(1f).testTag("admin_episode_pick_cover_button"),
            ) {
              Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text(if (pickedEpisodeCoverUri != null) "Cover Selected" else "Episode Cover (optional)")
            }
            val epCropSrc =
              pickedEpisodeCoverUri?.toString()
                ?: coverUrl.trim().takeIf { it.startsWith("https://", true) }
            if (epCropSrc != null) {
              OutlinedButton(onClick = { pendingEpisodeCoverCropSource = epCropSrc }) {
                Icon(Icons.Filled.Crop, contentDescription = null, modifier = Modifier.size(18.dp))
              }
            }
          }
          OutlinedTextField(
            value = coverUrl,
            onValueChange = {
              coverUrl = it
              if (it.isNotBlank()) pickedEpisodeCoverUri = null
            },
            label = { Text("Or Episode Cover HTTPS URL (optional)") },
            modifier = Modifier.fillMaxWidth(),
          )

          Text("Publish Status:", style = MaterialTheme.typography.labelLarge)
          FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(
              StoryEpisodeDoc.STATUS_PUBLISHED to "Published",
              StoryEpisodeDoc.STATUS_DRAFT to "Draft",
              StoryEpisodeDoc.STATUS_SCHEDULED to "Scheduled",
              StoryEpisodeDoc.STATUS_ARCHIVED to "Archived",
            ).forEach { (st, lbl) ->
              FilterChip(
                selected = status == st,
                onClick = {
                  status = st
                  if (st == StoryEpisodeDoc.STATUS_SCHEDULED && publishAtMs <= System.currentTimeMillis()) {
                    publishAtMs = System.currentTimeMillis() + scheduleOffsetHours * 3600L * 1000L
                  }
                },
                label = { Text(lbl) },
                modifier = Modifier.testTag("admin_episode_status_$st"),
              )
            }
          }

          if (status == StoryEpisodeDoc.STATUS_SCHEDULED) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(Icons.Filled.Schedule, contentDescription = null, tint = palette.goldAccent, modifier = Modifier.size(18.dp))
              Text("Publish After:", style = MaterialTheme.typography.labelMedium)
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              listOf(1 to "+1h", 6 to "+6h", 24 to "+24h", 72 to "+3d", 168 to "+7d").forEach { (hrs, lbl) ->
                FilterChip(
                  selected = scheduleOffsetHours == hrs,
                  onClick = {
                    scheduleOffsetHours = hrs
                    publishAtMs = System.currentTimeMillis() + hrs * 3600L * 1000L
                  },
                  label = { Text(lbl) },
                )
              }
            }
            val fmt = SimpleDateFormat("MMM d, yyyy HH:mm", Locale.US).format(Date(publishAtMs))
            Text(
              text = "Scheduled for $fmt",
              style = MaterialTheme.typography.labelSmall,
              color = palette.goldAccent,
            )
          }

          if (validationError != null) {
            Text(validationError!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
          }
        }
      },
      confirmButton = {
        Button(
          onClick = {
            if (recorderState.status == VoiceRecorderStatus.RECORDING ||
              recorderState.status == VoiceRecorderStatus.PAUSED
            ) {
              validationError = "Please stop your active recording before saving."
              return@Button
            }
            if (title.isBlank()) {
              validationError = "Episode title is required."
              return@Button
            }
            val chosenAudio = activeAudioUri
            val resolvedAudioUrl =
              if (chosenAudio != null) ""
              else {
                when (val check = AudioUrlValidator.validateHttpsAudioUrl(audioUrl)) {
                  is UrlValidationResult.Invalid -> {
                    validationError = check.reason
                    return@Button
                  }
                  is UrlValidationResult.Valid -> check.normalizedUrl
                }
              }
            val chosenCover = pickedEpisodeCoverUri
            val resolvedCoverUrl =
              if (chosenCover != null) ""
              else {
                when (val check = AudioUrlValidator.validateOptionalHttpsUrl(coverUrl)) {
                  is UrlValidationResult.Invalid -> {
                    validationError = check.reason
                    return@Button
                  }
                  is UrlValidationResult.Valid -> check.normalizedUrl
                }
              }
            val autoDuration =
              (durationSecText.toIntOrNull() ?: 0).takeIf { it > 0 }
                ?: if (recordedUri != null) (recorderState.elapsedMs / 1000L).toInt().coerceAtLeast(1) else 0
            val finalPublishAt =
              if (status == StoryEpisodeDoc.STATUS_SCHEDULED) {
                publishAtMs.takeIf { it > System.currentTimeMillis() }
                  ?: (System.currentTimeMillis() + scheduleOffsetHours * 3600L * 1000L)
              } else {
                0L
              }
            onSaveEpisode(
              StoryEpisodeDoc(
                docId = epId,
                id = epId,
                seriesId = selectedSeriesId,
                title = title.trim(),
                description = description.trim(),
                audioUrl = resolvedAudioUrl,
                coverImageUrl = resolvedCoverUrl,
                episodeNumber = (episodeNumberText.toIntOrNull() ?: defaultEpNumber).coerceAtLeast(1),
                durationSec = autoDuration,
                publishAtMs = finalPublishAt,
                status = status,
                isActive = status != StoryEpisodeDoc.STATUS_ARCHIVED,
                createdAtMs = existing?.createdAtMs ?: 0L,
              ),
              chosenAudio,
              chosenCover,
            )
            onDiscardRecording()
            showEpisodeDialog = false
          },
          modifier = Modifier.testTag("admin_episode_save_button"),
        ) {
          Text(if (activeAudioUri != null || pickedEpisodeCoverUri != null) "Upload & Save" else "Save Episode")
        }
      },
      dismissButton = {
        TextButton(
          onClick = {
            onDiscardRecording()
            showEpisodeDialog = false
          }
        ) {
          Text("Cancel")
        }
      },
    )
  }

  pendingSeriesCoverCropSource?.let { src ->
    ImageCropEditorDialog(
      sourceUriOrUrl = src,
      title = "Crop Series Cover",
      initialAspect = CropAspectPreset.SQUARE_1_1,
      onDismiss = { pendingSeriesCoverCropSource = null },
      onCropped = { uri ->
        pickedSeriesCoverUri = uri
        pendingSeriesCoverCropSource = null
      },
    )
  }

  pendingEpisodeCoverCropSource?.let { src ->
    ImageCropEditorDialog(
      sourceUriOrUrl = src,
      title = "Crop Episode Cover",
      initialAspect = CropAspectPreset.SQUARE_1_1,
      onDismiss = { pendingEpisodeCoverCropSource = null },
      onCropped = { uri ->
        pickedEpisodeCoverUri = uri
        pendingEpisodeCoverCropSource = null
      },
    )
  }
}

private fun formatEpisodeDur(sec: Int): String {
  if (sec <= 0) return "--:--"
  val m = sec / 60
  val s = sec % 60
  return String.format(Locale.US, "%d:%02d", m, s)
}

private fun formatDurationMs(ms: Long): String {
  val totalSec = (ms / 1000L).coerceAtLeast(0L)
  val m = totalSec / 60L
  val s = totalSec % 60L
  return String.format(Locale.US, "%02d:%02d", m, s)
}
