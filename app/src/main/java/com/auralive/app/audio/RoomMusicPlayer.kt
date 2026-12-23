package com.auralive.app.audio

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class LocalSong(
    val id: Long,
    val title: String,
    val artist: String,
    val durationMs: Long,
    val uri: Uri
)

class RoomMusicPlayer(
    private val context: Context,
    private val scope: CoroutineScope
) {
    private val _songs = MutableStateFlow<List<LocalSong>>(emptyList())
    val songs: StateFlow<List<LocalSong>> = _songs.asStateFlow()

    private val _currentSong = MutableStateFlow<LocalSong?>(null)
    val currentSong: StateFlow<LocalSong?> = _currentSong.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _volume = MutableStateFlow(0.45f)
    val volume: StateFlow<Float> = _volume.asStateFlow()

    private val _isLoadingSongs = MutableStateFlow(false)
    val isLoadingSongs: StateFlow<Boolean> = _isLoadingSongs.asStateFlow()

    fun loadDeviceSongs() {
        scope.launch {
            _isLoadingSongs.value = true
            val list = withContext(Dispatchers.IO) {
                queryDeviceSongs()
            }
            _songs.value = list
            _isLoadingSongs.value = false
        }
    }

    /**
     * Selects the song for room playback. The actual audio is published into the Agora
     * channel by [VoiceEngine.startAudioMixing], never by a local-only MediaPlayer.
     */
    fun playSong(song: LocalSong) {
        _currentSong.value = song
        _isPlaying.value = true
    }

    fun togglePlayPause() {
        val song = _currentSong.value
        if (song == null) return
        _isPlaying.value = !_isPlaying.value
    }

    /** Copies a MediaStore/content song into app cache so Agora can read an absolute path. */
    suspend fun localFilePathFor(song: LocalSong): String? = withContext(Dispatchers.IO) {
        try {
            val ext = context.contentResolver.getType(song.uri)?.substringAfterLast('/') ?: "mp3"
            val dir = File(context.cacheDir, "room_music").apply { mkdirs() }
            val outFile = File(dir, "${song.id}.$ext")
            if (outFile.exists() && outFile.length() > 0L) return@withContext outFile.absolutePath
            val input = context.contentResolver.openInputStream(song.uri) ?: return@withContext null
            input.use { inStream ->
                outFile.outputStream().use { outStream ->
                    inStream.copyTo(outStream)
                }
            }
            outFile.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    fun playNext() {
        val all = _songs.value
        if (all.isEmpty()) return
        val current = _currentSong.value
        val nextIndex = if (current == null) {
            0
        } else {
            val idx = all.indexOfFirst { it.id == current.id }
            if (idx == -1) 0 else (idx + 1) % all.size
        }
        playSong(all[nextIndex])
    }

    fun playPrevious() {
        val all = _songs.value
        if (all.isEmpty()) return
        val current = _currentSong.value
        val prevIndex = if (current == null) {
            all.lastIndex
        } else {
            val idx = all.indexOfFirst { it.id == current.id }
            if (idx <= 0) all.lastIndex else idx - 1
        }
        playSong(all[prevIndex])
    }

    fun setVolume(newVolume: Float) {
        _volume.value = newVolume.coerceIn(0f, 1f)
    }

    fun stopAndClear() {
        _currentSong.value = null
        _isPlaying.value = false
    }

    private fun queryDeviceSongs(): List<LocalSong> {
        val result = mutableListOf<LocalSong>()
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.DURATION
        )
        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0"
        val sortOrder = "${MediaStore.Audio.Media.TITLE} ASC"

        try {
            context.contentResolver.query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                projection,
                selection,
                null,
                sortOrder
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val title = cursor.getString(titleCol).orEmpty().ifBlank { "Unknown Song" }
                    val artist = cursor.getString(artistCol).orEmpty().ifBlank { "Unknown Artist" }
                    val duration = cursor.getLong(durationCol)
                    if (duration > 5000L) {
                        val contentUri = ContentUris.withAppendedId(
                            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                            id
                        )
                        result.add(LocalSong(id, title, artist, duration, contentUri))
                    }
                }
            }
        } catch (_: Exception) {
        }
        return result
    }
}
