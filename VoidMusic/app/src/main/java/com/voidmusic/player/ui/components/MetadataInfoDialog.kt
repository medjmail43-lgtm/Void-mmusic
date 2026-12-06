package com.voidmusic.player.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.voidmusic.player.domain.model.AudioFileMetadata
import com.voidmusic.player.domain.model.Song
import com.voidmusic.player.utils.TimeFormatter

@Composable
fun MetadataInfoDialog(
    song: Song,
    metadata: AudioFileMetadata,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Audio Metadata") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MetaRow("Title", song.title)
                MetaRow("Artist", song.artist)
                MetaRow("Album", song.album)
                MetaRow("Genre", metadata.genre)
                if (metadata.year > 0) {
                    MetaRow("Year", metadata.year.toString())
                }
                MetaRow("Format", metadata.formatLabel)
                MetaRow("MIME Type", metadata.mimeType)
                if (metadata.bitrateKbps > 0) {
                    MetaRow("Bitrate", "${metadata.bitrateKbps} kbps")
                }
                if (metadata.sampleRateHz > 0) {
                    MetaRow("Sample Rate", "${metadata.sampleRateHz} Hz")
                }
                MetaRow("Duration", TimeFormatter.formatDuration(song.durationMs))
                MetaRow("File Size", TimeFormatter.formatFileSize(metadata.fileSizeBytes))
                MetaRow("Lyrics", if (metadata.lyrics != null) metadata.lyrics.source else "None embedded")
                MetaRow("Location", metadata.filePath)
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}

@Composable
private fun MetaRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.36f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(0.64f)
        )
    }
}
