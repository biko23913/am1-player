package com.prism.music.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.prism.music.AppContainer
import com.prism.music.data.AlbumSort
import com.prism.music.data.SongSort
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Settings tab: appearance, playback, library and about sections. */
@Composable
fun SettingsScreen(container: AppContainer) {
    val settings by container.settingsStore.settings.collectAsState()
    val library by container.musicRepository.library.collectAsState()
    val scope = rememberCoroutineScope()

    var showSongSortPicker by remember { mutableStateOf(false) }
    var showAlbumSortPicker by remember { mutableStateOf(false) }

    val dateFormat = remember { SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        Text(
            text = "Settings",
            style = MaterialTheme.typography.displayLarge,
            modifier = Modifier
                .statusBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
        )

        GroupHeader("Appearance")
        SettingsGroup {
            ToggleRow(
                icon = Icons.Rounded.Palette,
                title = "Adaptive accent color",
                subtitle = "Tint the app from the current album artwork",
                checked = settings.adaptiveAccent,
                onChange = { scope.launch { container.settingsStore.setAdaptiveAccent(it) } },
            )
            SettingNote("The app theme follows your system light/dark setting.")
        }

        GroupHeader("Playback")
        SettingsGroup {
            ToggleRow(
                icon = Icons.Rounded.Replay,
                title = "Resume playback on launch",
                subtitle = "Reopen the last queue where you left off",
                checked = settings.resumeOnLaunch,
                onChange = { scope.launch { container.settingsStore.setResumeOnLaunch(it) } },
            )
        }

        GroupHeader("Library")
        SettingsGroup {
            ValueRow(
                icon = Icons.Rounded.Sort,
                title = "Sort songs by",
                value = settings.songSort.label,
                onClick = { showSongSortPicker = true },
            )
            ValueRow(
                icon = Icons.Rounded.Sort,
                title = "Sort albums by",
                value = settings.albumSort.label,
                onClick = { showAlbumSortPicker = true },
            )
            ValueRow(
                icon = Icons.Rounded.Refresh,
                title = "Rescan library",
                value = if (library.updatedAt > 0) {
                    dateFormat.format(Date(library.updatedAt))
                } else {
                    "Not scanned yet"
                },
                onClick = { scope.launch { container.musicRepository.rescan() } },
            )
        }

        GroupHeader("Lyrics")
        SettingsGroup {
            SettingNote(
                "Synced lyrics load from a .lrc file with the same name as the audio file " +
                    "(e.g. Song.lrc next to Song.mp3). On Android 11+ shared folders may be " +
                    "restricted — you can also drop .lrc or .txt files into " +
                    "Android/data/com.prism.music/files/Lyrics/."
            )
        }

        GroupHeader("About")
        SettingsGroup {
            SettingNote(
                "Prism 1.0 — an offline music player. Design inspired by Apple Music's " +
                    "Liquid Glass interface; not affiliated with Apple Inc. All playback is " +
                    "local to your device."
            )
        }

        Spacer(modifier = Modifier.height(160.dp))
    }

    if (showSongSortPicker) {
        PickerDialog(
            title = "Sort songs by",
            options = SongSort.entries.toList(),
            selected = settings.songSort,
            label = { it.label },
            onSelect = {
                scope.launch { container.settingsStore.setSongSort(it) }
                showSongSortPicker = false
            },
            onDismiss = { showSongSortPicker = false },
        )
    }
    if (showAlbumSortPicker) {
        PickerDialog(
            title = "Sort albums by",
            options = AlbumSort.entries.toList(),
            selected = settings.albumSort,
            label = { it.label },
            onSelect = {
                scope.launch { container.settingsStore.setAlbumSort(it) }
                showAlbumSortPicker = false
            },
            onDismiss = { showAlbumSortPicker = false },
        )
    }
}

@Composable
private fun GroupHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
    )
}

@Composable
private fun SettingsGroup(content: @Composable () -> Unit) {
    val groupShape = RoundedCornerShape(16.dp)
    Column(
        modifier = Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .clip(groupShape)
            .background(MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.65f))
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                shape = groupShape,
            ),
    ) {
        content()
    }
}

@Composable
private fun ToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onChange(!checked) }
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(24.dp),
        )
        Column(modifier = Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun ValueRow(
    icon: ImageVector,
    title: String,
    value: String,
    onClick: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 14.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(24.dp),
        )
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun SettingNote(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
    )
}

@Composable
private fun <T> PickerDialog(
    title: String,
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
        title = { Text(title) },
        text = {
            Column {
                options.forEach { option ->
                    Text(
                        text = label(option) + if (option == selected) " ✓" else "",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = if (option == selected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (option == selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(option) }
                            .padding(vertical = 10.dp),
                    )
                }
            }
        },
    )
}
