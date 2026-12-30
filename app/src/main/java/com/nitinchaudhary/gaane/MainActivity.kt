package com.nitinchaudhary.gaane

import android.Manifest
import android.content.ContentUris
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer

data class Track(val title: String, val artist: String, val uri: android.net.Uri)

class MainActivity : ComponentActivity() {
    private lateinit var player: ExoPlayer
    private var tracks by mutableStateOf<List<Track>>(emptyList())
    private var current by mutableIntStateOf(-1)
    private var playing by mutableStateOf(false)

    private val permission = registerForActivityResult(ActivityResultContracts.RequestPermission()) {
        if (it) loadTracks()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        player = ExoPlayer.Builder(this).build()
        val p = if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO else Manifest.permission.READ_EXTERNAL_STORAGE
        if (checkSelfPermission(p) == PackageManager.PERMISSION_GRANTED) loadTracks() else permission.launch(p)
        setContent {
            GaaneScreen(tracks, current, playing, { play(it) }, {
                if (player.isPlaying) player.pause() else if (current >= 0) player.play()
                playing = player.isPlaying
            })
        }
    }

    private fun loadTracks() {
        val list = mutableListOf<Track>()
        val collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val projection = arrayOf(MediaStore.Audio.Media._ID, MediaStore.Audio.Media.TITLE, MediaStore.Audio.Media.ARTIST)
        contentResolver.query(collection, projection, "${MediaStore.Audio.Media.IS_MUSIC} != 0", null, "${MediaStore.Audio.Media.TITLE} ASC")?.use { c ->
            val idCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            while (c.moveToNext()) {
                val id = c.getLong(idCol)
                list += Track(c.getString(titleCol) ?: "Unknown track", c.getString(artistCol) ?: "Unknown artist", ContentUris.withAppendedId(collection, id))
            }
        }
        tracks = list
    }

    private fun play(index: Int) {
        if (index !in tracks.indices) return
        current = index
        player.setMediaItem(MediaItem.fromUri(tracks[index].uri))
        player.prepare()
        player.play()
        playing = true
    }

    override fun onDestroy() { player.release(); super.onDestroy() }
}

@Composable
fun GaaneScreen(tracks: List<Track>, current: Int, playing: Boolean, onSelect: (Int) -> Unit, onToggle: () -> Unit) {
    val bg = Color(0xFF07090F)
    val glass = Color(0xFF171B29).copy(alpha = .82f)
    MaterialTheme(colorScheme = darkColorScheme(background = bg, surface = glass, primary = Color(0xFF9B8CFF))) {
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF17132B), bg, Color(0xFF07151A))))) {
            Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
                Spacer(Modifier.height(24.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Gaane", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold, color = Color.White)
                        Text("Your music, your mood", color = Color(0xFF9EA5B8))
                    }
                    Surface(shape = CircleShape, color = Color.White.copy(alpha = .08f)) {
                        Icon(Icons.Default.GraphicEq, null, tint = Color(0xFFB8A9FF), modifier = Modifier.padding(13.dp).size(26.dp))
                    }
                }
                Spacer(Modifier.height(22.dp))
                Surface(shape = RoundedCornerShape(26.dp), color = glass, modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(54.dp).background(Brush.linearGradient(listOf(Color(0xFF8C72FF), Color(0xFF29C8B7))), RoundedCornerShape(17.dp)), contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.MusicNote, null, tint = Color.White, modifier = Modifier.size(28.dp))
                        }
                        Spacer(Modifier.width(13.dp))
                        Column(Modifier.weight(1f)) {
                            Text(tracks.getOrNull(current)?.title ?: "Nothing playing", color = Color.White, fontWeight = FontWeight.SemiBold, maxLines = 1)
                            Text(tracks.getOrNull(current)?.artist ?: "Choose a song to begin", color = Color(0xFFADB3C5), maxLines = 1)
                        }
                        IconButton(onClick = onToggle, enabled = current >= 0) {
                            Icon(if (playing) Icons.Default.Pause else Icons.Default.PlayArrow, "Play or pause", tint = Color.White, modifier = Modifier.size(30.dp))
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Your library", color = Color.White, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.weight(1f))
                    Text("${tracks.size} tracks", color = Color(0xFF9EA5B8))
                }
                Spacer(Modifier.height(10.dp))
                if (tracks.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("No audio found on this device", color = Color(0xFF9EA5B8)) }
                } else {
                    LazyColumn(contentPadding = PaddingValues(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        itemsIndexed(tracks) { index, track ->
                            Row(Modifier.fillMaxWidth().clickable { onSelect(index) }.background(if (index == current) Color.White.copy(alpha = .09f) else Color.Transparent, RoundedCornerShape(16.dp)).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text("%02d".format(index + 1), color = Color(0xFF8E96AA), modifier = Modifier.width(34.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(track.title, color = Color.White, maxLines = 1, fontWeight = if (index == current) FontWeight.Bold else FontWeight.Normal)
                                    Text(track.artist, color = Color(0xFF9EA5B8), maxLines = 1, style = MaterialTheme.typography.bodySmall)
                                }
                                if (index == current && playing) Icon(Icons.Default.Equalizer, null, tint = Color(0xFFB8A9FF))
                            }
                        }
                    }
                }
            }
        }
    }
}
