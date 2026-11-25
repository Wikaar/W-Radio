package de.wikaar.wikarradio

import android.content.ComponentName
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.MediaItem
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.MoreExecutors

private val Navy = Color(0xFF071525)
private val Panel = Color(0xFF102A45)
private val Cyan = Color(0xFF19BDEB)

class MainActivity : ComponentActivity() {
    private var controller: MediaController? = null
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val token = SessionToken(this, ComponentName(this, RadioPlaybackService::class.java))
        val future = MediaController.Builder(this, token).buildAsync()
        future.addListener({ controller = future.get() }, MoreExecutors.directExecutor())

        setContent {
            val repository = remember { RadioRepository() }
            var stations by remember { mutableStateOf<List<RadioStation>>(emptyList()) }
            var selected by remember { mutableStateOf<RadioStation?>(null) }
            var query by remember { mutableStateOf("") }
            var loading by remember { mutableStateOf(true) }
            var error by remember { mutableStateOf<String?>(null) }
            var favorites by remember { mutableStateOf(setOf<String>()) }
            var dark by remember { mutableStateOf(true) }

            LaunchedEffect(Unit) {
                try { stations = repository.popularStations() }
                catch (e: Exception) { error = e.localizedMessage ?: "Could not load stations" }
                loading = false
            }
            MaterialTheme(colorScheme = if (dark) darkColorScheme(primary = Cyan, background = Navy, surface = Panel)
                else lightColorScheme(primary = Color(0xFF078BC7))) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    Column(Modifier.fillMaxSize().padding(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Radio, null, tint = Cyan, modifier = Modifier.size(34.dp))
                            Spacer(Modifier.width(10.dp))
                            Text("Wikar ", fontSize = 26.sp, fontWeight = FontWeight.Bold)
                            Text("Radio", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Cyan)
                            Spacer(Modifier.weight(1f))
                            TextButton(onClick = { dark = !dark }) { Text(if (dark) "☀" else "☾") }
                        }
                        Spacer(Modifier.height(18.dp))
                        Card(shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(containerColor = Panel)) {
                            Column(Modifier.fillMaxWidth().padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("NOW PLAYING", color = Cyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(12.dp))
                                Text(selected?.name ?: "Choose your radio", fontSize = 21.sp, fontWeight = FontWeight.Bold)
                                Text(selected?.let { listOf(it.country, it.tags).filter(String::isNotBlank).joinToString(" · ") }
                                    ?: "Stations from around the world", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(Modifier.height(14.dp))
                                FilledIconButton(onClick = {
                                    val station = selected ?: stations.firstOrNull()
                                    if (station != null) {
                                        selected = station
                                        val item = MediaItem.Builder().setUri(station.streamUrl).setMediaId(station.id)
                                            .setMediaMetadata(androidx.media3.common.MediaMetadata.Builder()
                                                .setTitle(station.name).setArtist(station.country).build()).build()
                                        controller?.setMediaItem(item); controller?.prepare(); controller?.play()
                                    }
                                }, modifier = Modifier.size(58.dp)) { Icon(Icons.Default.PlayArrow, null) }
                                Text(if (selected?.streamUrl?.startsWith("https://") == true) "HTTPS stream"
                                    else if (selected != null) "HTTP fallback stream" else "Ready to play", color = Cyan, fontSize = 11.sp)
                            }
                        }
                        Spacer(Modifier.height(18.dp))
                        OutlinedTextField(value = query, onValueChange = { query = it }, modifier = Modifier.fillMaxWidth(),
                            singleLine = true, placeholder = { Text("Search radio stations") },
                            leadingIcon = { Icon(Icons.Default.Search, null) })
                        Spacer(Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Popular stations", fontSize = 19.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.weight(1f))
                            Text("${stations.size} stations", color = Cyan, fontSize = 12.sp)
                        }
                        if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())
                        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                        val shown = stations.filter { it.name.contains(query, true) || it.country.contains(query, true) }
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(vertical = 10.dp)) {
                            items(shown, key = { it.id }) { station ->
                                Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.fillMaxWidth().clickable {
                                        selected = station
                                        val item = MediaItem.Builder().setUri(station.streamUrl).setMediaId(station.id)
                                            .setMediaMetadata(androidx.media3.common.MediaMetadata.Builder()
                                                .setTitle(station.name).setArtist(station.country).build()).build()
                                        controller?.setMediaItem(item); controller?.prepare(); controller?.play()
                                    }) {
                                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.Radio, null, tint = Cyan, modifier = Modifier.size(30.dp))
                                        Spacer(Modifier.width(12.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(station.name, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                            Text(station.country.ifBlank { "Worldwide" },
                                                color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                                        }
                                        IconButton(onClick = {
                                            favorites = if (station.id in favorites) favorites - station.id else favorites + station.id
                                        }) {
                                            Icon(if (station.id in favorites) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                                null, tint = if (station.id in favorites) Color(0xFFFF6685) else Cyan)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    override fun onDestroy() { controller?.release(); super.onDestroy() }
}
