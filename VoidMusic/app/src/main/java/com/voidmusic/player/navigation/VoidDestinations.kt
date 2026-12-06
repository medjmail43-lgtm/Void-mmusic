package com.voidmusic.player.navigation

import android.net.Uri

sealed class VoidRoute(val route: String) {
    data object Home : VoidRoute("home")
    data object Library : VoidRoute("library")
    data object Playlists : VoidRoute("playlists")
    data object Equalizer : VoidRoute("equalizer")
    data object Settings : VoidRoute("settings")
    data object NowPlaying : VoidRoute("now_playing")

    data object AlbumDetail : VoidRoute("album/{albumId}") {
        fun create(albumId: Long) = "album/$albumId"
    }

    data object ArtistDetail : VoidRoute("artist/{artistName}") {
        fun create(artistName: String) = "artist/${Uri.encode(artistName)}"
    }

    data object FolderDetail : VoidRoute("folder/{folderPath}") {
        fun create(folderPath: String) = "folder/${Uri.encode(folderPath)}"
    }

    data object GenreDetail : VoidRoute("genre/{genreName}") {
        fun create(genreName: String) = "genre/${Uri.encode(genreName)}"
    }

    data object PlaylistDetail : VoidRoute("playlist/{playlistId}") {
        fun create(playlistId: Long) = "playlist/$playlistId"
    }

    data object RecentlyPlayed : VoidRoute("recently_played")
    data object MostPlayed : VoidRoute("most_played")
    data object Favorites : VoidRoute("favorites")
}
