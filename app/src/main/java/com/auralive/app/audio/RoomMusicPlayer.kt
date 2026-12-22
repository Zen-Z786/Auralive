package com.auralive.app.audio

import android.content.ContentUris
import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.provider.MediaStore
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

    private var mediaPlayer: MediaPlayer? = null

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

    fun playSong(song: LocalSong) {
        releasePlayer()
        _currentSong.value = song
        _isPlaying.value = false

        try {
            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )
                setDataSource(context, song.uri)
                setVolume(_volume.value, _volume.value)
                setOnPreparedListener { mp ->
                    mp.start()
                    _isPlaying.value = true
                }
                setOnCompletionListener {
                    playNext()
                }
                setOnErrorListener { _, _, _ ->
                    _isPlaying.value = false
                    true
                }
                prepareAsync()
            }
            mediaPlayer = player
        } catch (_: Exception) {
            _isPlaying.value = false
        }
    }

    fun togglePlayPause() {
        val player = mediaPlayer ?: run {
            _currentSong.value?.let { playSong(it) }
            return
        }
        try {
            if (player.isPlaying) {
                player.pause()
                _isPlaying.value = false
            } else {
                player.start()
                _isPlaying.value = true
            }
        } catch (_: Exception) {
            _isPlaying.value = false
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
        val clamped = newVolume.coerceIn(0f, 1f)
        _volume.value = clamped
        try {
            mediaPlayer?.setVolume(clamped, clamped)
        } catch (_: Exception) {
        }
    }

    fun stopAndClear() {
        releasePlayer()
        _currentSong.value = null
        _isPlaying.value = false
    }

    private fun releasePlayer() {
        try {
            mediaPlayer?.stop()
        } catch (_: Exception) {
        }
        try {
            mediaPlayer?.release()
        } catch (_: Exception) {
        }
        mediaPlayer = null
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
