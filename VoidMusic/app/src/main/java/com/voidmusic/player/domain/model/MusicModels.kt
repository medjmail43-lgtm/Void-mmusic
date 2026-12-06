package com.voidmusic.player.domain.model

import android.net.Uri

data class Song(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val albumId: Long,
    val durationMs: Long,
    val uri: Uri,
    val artworkUri: Uri,
    val folderName: String,
    val folderPath: String,
    val genre: String,
    val dateAddedSec: Long,
    val trackNumber: Int,
    val year: Int,
    val sizeBytes: Long,
    val mimeType: String
) {
    val isPhonkVibe: Boolean
        get() {
            val hay = "$genre $title $artist $album $folderName".lowercase()
            return hay.contains("phonk") ||
                hay.contains("drift") ||
                hay.contains("memphis") ||
                hay.contains("cowbell") ||
                hay.contains("brazilian") ||
                hay.contains("rage") ||
                hay.contains("sigilkore")
        }
}

data class AudioFileMetadata(
    val songId: Long,
    val formatLabel: String,
    val mimeType: String,
    val bitrateKbps: Int,
    val sampleRateHz: Int,
    val channels: Int,
    val fileSizeBytes: Long,
    val filePath: String,
    val year: Int,
    val genre: String,
    val lyrics: SongLyrics?
)

data class LyricLine(
    val timestampMs: Long?,
    val text: String
)

data class SongLyrics(
    val isSynced: Boolean,
    val lines: List<LyricLine>,
    val source: String
)

data class Album(
    val id: Long,
    val name: String,
    val artist: String,
    val artworkUri: Uri,
    val songCount: Int,
    val songs: List<Song>
)

data class Artist(
    val name: String,
    val albumCount: Int,
    val songCount: Int,
    val artworkUri: Uri?,
    val songs: List<Song>
)

data class MusicFolder(
    val name: String,
    val path: String,
    val songCount: Int,
    val songs: List<Song>
)

data class Genre(
    val name: String,
    val songCount: Int,
    val artworkUri: Uri?,
    val songs: List<Song>
)

data class Playlist(
    val id: Long,
    val name: String,
    val createdAt: Long,
    val songs: List<Song>
)

data class SongWithPlayStats(
    val song: Song,
    val playCount: Int,
    val lastPlayedAt: Long
)

enum class SortOption(val label: String) {
    TITLE("Title"),
    ARTIST("Artist"),
    DURATION("Duration"),
    DATE_ADDED("Date Added"),
    FILE_SIZE("File Size")
}

enum class SortDirection {
    ASC, DESC
}

enum class RepeatModeOption {
    OFF, ALL, ONE
}

enum class LibraryTab(val label: String) {
    SONGS("Songs"),
    ALBUMS("Albums"),
    ARTISTS("Artists"),
    FOLDERS("Folders"),
    PLAYLISTS("Playlists"),
    GENRES("Genres")
}

enum class VoidThemePreset(val key: String, val label: String, val description: String) {
    AMOLED_BLACK("amoled_black", "AMOLED Black", "Pure #080808 black with electric violet"),
    PURPLE_NEON("purple_neon", "Purple Neon", "Deep ultraviolet void & neon purple"),
    CRIMSON_NIGHT("crimson_night", "Crimson Night", "Phonk-inspired dark obsidian & crimson"),
    MIDNIGHT_BLUE("midnight_blue", "Midnight Blue", "Deep cyber midnight & electric blue"),
    DYNAMIC_ARTWORK("dynamic_artwork", "Dynamic Artwork", "Adapts to current album cover palette"),
    LIGHT("light", "Light Mode", "Clean daylight surface with neon violet");

    companion object {
        fun fromKey(key: String): VoidThemePreset =
            entries.firstOrNull { it.key == key } ?: AMOLED_BLACK
    }
}

data class AccentSwatch(
    val key: String,
    val label: String,
    val colorHex: Long
)

object AccentSwatches {
    val presets = listOf(
        AccentSwatch("violet", "Electric Violet", 0xFF9D4EDD),
        AccentSwatch("neon_purple", "Neon Purple", 0xFFC084FC),
        AccentSwatch("crimson", "Phonk Crimson", 0xFFFF1744),
        AccentSwatch("cyber_cyan", "Cyber Cyan", 0xFF00E5FF),
        AccentSwatch("cobalt", "Midnight Blue", 0xFF3B82F6),
        AccentSwatch("emerald", "Acid Emerald", 0xFF10B981),
        AccentSwatch("amber", "Solar Amber", 0xFFF59E0B)
    )
}

enum class SleepTimerOption(val label: String, val minutes: Int?) {
    OFF("Off", null),
    MIN_10("10 min", 10),
    MIN_15("15 min", 15),
    MIN_30("30 min", 30),
    MIN_45("45 min", 45),
    MIN_60("60 min", 60),
    END_OF_TRACK("End of Track", -1)
}

enum class AppLanguage(val tag: String, val displayName: String) {
    SYSTEM("", "System Default"),
    ENGLISH("en", "English"),
    SPANISH("es", "Español"),
    FRENCH("fr", "Français"),
    ARABIC("ar", "العربية");

    companion object {
        fun fromTag(tag: String): AppLanguage =
            entries.firstOrNull { it.tag == tag } ?: SYSTEM
    }
}
