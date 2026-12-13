package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.model.AppLanguage
import com.example.model.BroadcastStoryDoc
import com.example.ui.components.IslamicGeometricOverlay
import com.example.ui.components.StoryViewerDialog
import com.example.ui.theme.LocalIslamicPalette
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StoriesLibraryScreen(
  stories: List<BroadcastStoryDoc>,
  seenIds: Set<String>,
  language: AppLanguage,
  onMarkStorySeen: (String) -> Unit,
  onPauseQuranForStory: () -> Unit,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalIslamicPalette.current
  val isBn = language == AppLanguage.BENGALI
  var searchQuery by rememberSaveable { mutableStateOf("") }
  var selectedType by rememberSaveable { mutableStateOf("ALL") }
  var viewingStory by remember { mutableStateOf<BroadcastStoryDoc?>(null) }

  val filteredStories =
    remember(stories, searchQuery, selectedType) {
      val now = System.currentTimeMillis()
      stories
        .filter { it.isVisibleToUsers(now) }
        .filter { story ->
          selectedType == "ALL" || story.mediaType.equals(selectedType, ignoreCase = true)
        }
        .filter { story ->
          if (searchQuery.isBlank()) true
          else {
            val q = searchQuery.trim().lowercase()
            story.title.lowercase().contains(q) ||
              story.caption.lowercase().contains(q) ||
              story.articleBody.lowercase().contains(q) ||
              story.contentKind.lowercase().contains(q) ||
              story.category.lowercase().contains(q)
          }
        }
    }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    topBar = {
      TopAppBar(
        title = {
          Text(
            text = if (isBn) "ইসলামিক স্টোরিজ ও আলোচনা" else "Islamic Stories & Discussions",
            fontWeight = FontWeight.Bold,
          )
        },
        navigationIcon = {
          IconButton(
            onClick = onBack,
            modifier = Modifier.testTag("stories_library_back_button"),
          ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
          }
        },
      )
    },
  ) { innerPadding ->
    Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
      IslamicGeometricOverlay(modifier = Modifier.fillMaxSize())

      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        item {
          OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            placeholder = {
              Text(if (isBn) "স্টোরি, তাযকিরা বা ক্যাটাগরি খুঁজুন..." else "Search stories, reminders, or categories...")
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth(),
          )
        }

        item {
          val types =
            listOf(
              "ALL" to (if (isBn) "সব" else "All"),
              "TEXT" to (if (isBn) "লেখা" else "Text"),
              "AUDIO" to (if (isBn) "অডিও" else "Audio"),
              "IMAGE" to (if (isBn) "ছবি" else "Image"),
              "VIDEO" to (if (isBn) "ভিডিও" else "Video"),
            )
          LazyRow(
            modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            items(types) { (key, label) ->
              FilterChip(
                selected = selectedType == key,
                onClick = { selectedType = key },
                label = { Text(label) },
                modifier = Modifier.testTag("stories_filter_$key"),
              )
            }
          }
        }

        if (filteredStories.isEmpty()) {
          item {
            Card(
              modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth(),
              shape = RoundedCornerShape(18.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.dp, palette.cardBorder),
            ) {
              Text(
                text =
                  if (isBn) "এই মুহূর্তে কোনো প্রকাশিত ইসলামিক স্টোরি বা আলোচনা নেই।"
                  else "No published Islamic stories or discussions match your filter right now.",
                modifier = Modifier.padding(20.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        } else {
          items(filteredStories, key = { it.resolvedId() }) { story ->
            val storyId = story.resolvedId()
            val isSeen = storyId in seenIds
            val icon =
              when (story.mediaType.uppercase()) {
                "IMAGE" -> Icons.Rounded.Image
                "VIDEO" -> Icons.Rounded.PlayCircle
                "AUDIO" -> Icons.Rounded.GraphicEq
                else -> Icons.Rounded.AutoAwesome
              }
            Card(
              modifier =
                Modifier.widthIn(max = 760.dp)
                  .fillMaxWidth()
                  .testTag("stories_library_card_$storyId")
                  .clickable {
                    onMarkStorySeen(storyId)
                    viewingStory = story
                  },
              shape = RoundedCornerShape(20.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border =
                BorderStroke(
                  1.dp,
                  if (!isSeen) palette.goldAccent.copy(alpha = 0.7f) else palette.cardBorder,
                ),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                if (story.mediaType.equals("IMAGE", ignoreCase = true) && story.mediaUrl.isNotBlank()) {
                  AsyncImage(
                    model = story.mediaUrl,
                    contentDescription = story.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(64.dp).clip(RoundedCornerShape(14.dp)),
                  )
                } else {
                  Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(56.dp),
                  ) {
                    Box(contentAlignment = Alignment.Center) {
                      Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                      )
                    }
                  }
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    Surface(
                      shape = RoundedCornerShape(6.dp),
                      color = palette.goldSubtle,
                    ) {
                      Text(
                        text =
                          if (story.isPermanent()) (if (isBn) "স্থায়ী" else "Permanent")
                          else (if (isBn) "অস্থায়ী" else "Story"),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                      )
                    }
                    if (story.contentKind.isNotBlank()) {
                      Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                      ) {
                        Text(
                          text = story.contentKind.lowercase().replaceFirstChar { it.uppercase() },
                          style = MaterialTheme.typography.labelSmall,
                          fontWeight = FontWeight.SemiBold,
                          color = MaterialTheme.colorScheme.onPrimaryContainer,
                          modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                      }
                    }
                    if (story.category.isNotBlank()) {
                      Text(
                        text = story.category,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                      )
                    }
                  }
                  Text(
                    text = story.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  val preview = story.displayBody()
                  if (preview.isNotBlank()) {
                    Text(
                      text = preview,
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      maxLines = 2,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                  if (story.createdAtMs > 0L) {
                    Text(
                      text = SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date(story.createdAtMs)),
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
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

  viewingStory?.let { story ->
    StoryViewerDialog(
      story = story,
      onDismiss = { viewingStory = null },
      onAudioOrVideoStart = onPauseQuranForStory,
    )
  }
}
