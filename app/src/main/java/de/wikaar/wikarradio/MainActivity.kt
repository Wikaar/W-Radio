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
import androidx.room.Room
import com.google.common.util.concurrent.MoreExecutors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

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

        val preferences = getSharedPreferences("wikar-radio-settings", MODE_PRIVATE)
        val database = FavoritesDatabase.get(this)

        setContent {
            val repository = remember { RadioRepository() }
            val scope = rememberCoroutineScope()
            val favoriteRows by database.favoritesDao().observeAll().collectAsState(initial = emptyList())
            val favoriteIds = remember(favoriteRows) { favoriteRows.map { it.id }.toSet() }
            var stations by remember { mutableStateOf<List<RadioStation>>(emptyList()) }
            var selected by remember { mutableStateOf<RadioStation?>(null) }
            var query by remember { mutableStateOf("") }
            var selectedCountry by remember { mutableStateOf("All countries") }
            var favoritesOnly by remember { mutableStateOf(false) }
            var countryMenuOpen by remember { mutableStateOf(false) }
            var loading by remember { mutableStateOf(true) }
            var error by remember { mutableStateOf<String?>(null) }
            var dark by remember { mutableStateOf(preferences.getBoolean("dark_theme", true)) }

            LaunchedEffect(query) {
                delay(450)
                loading = true
                error = null
                try {
                    stations = if (query.isBlank()) repository.popularStations()
                    else repository.search(query.trim())
                } catch (e: Exception) {
                    error = e.localizedMessage ?: "Could not load stations"
                    if (stations.isEmpty()) stations = emptyList()
                }
                loading = false
            }

            val availableCountries = remember(stations) {
                stations.map { it.country }.filter { it.isNotBlank() }.distinct().sorted()
            }
            val sourceStations = if (favoritesOnly) favoriteRows.map { it.toRadioStation() } else stations
            val shown = sourceStations.filter { station ->
                (selectedCountry == "All countries" || station.country == selectedCountry) &&
                    (query.isBlank() || station.name.contains(query, true) ||
                        station.country.contains(query, true) || station.tags.contains(query, true))
            }

            MaterialTheme(
                colorScheme = if (dark) darkColorScheme(primary = Cyan, background = Navy, surface = Panel)
                else lightColorScheme(primary = Color(0xFF078BC7))
            ) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    Column(Modifier.fillMaxSize().padding(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Radio, null, tint = Cyan, modifier = Modifier.size(34.dp))
                            Spacer(Modifier.width(10.dp))
                            Text("Wikar ", fontSize = 26.sp, fontWeight = FontWeight.Bold)
                            Text("Radio", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Cyan)
                            Spacer(Modifier.weight(1f))
                            TextButton(onClick = {
                                dark = !dark
                                preferences.edit().putBoolean("dark_theme", dark).apply()
                            }) { Text(if (dark) "☀" else "☾") }
                        }
                        Spacer(Modifier.height(18.dp))
                        Card(shape = RoundedCornerShape(24.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Column(Modifier.fillMaxWidth().padding(18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("NOW PLAYING", color = Cyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(12.dp))
                                Text(selected?.name ?: "Choose your radio", fontSize = 21.sp, fontWeight = FontWeight.Bold)
                                Text(selected?.let {
                                    listOf(it.country, it.tags).filter(String::isNotBlank).joinToString(" · ")
                                } ?: "Stations from around the world",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(Modifier.height(14.dp))
                                FilledIconButton(onClick = { selected?.let { playStation(it) } },
                                    modifier = Modifier.size(58.dp), enabled = selected != null) {
                                    Icon(Icons.Default.PlayArrow, null)
                                }
                                Text(if (selected?.streamUrl?.startsWith("https://") == true) "HTTPS stream"
                                    else if (selected != null) "HTTP fallback stream" else "Ready to play",
                                    color = Cyan, fontSize = 11.sp)
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                        OutlinedTextField(
                            value = query, onValueChange = { query = it },
                            modifier = Modifier.fillMaxWidth(), singleLine = true,
                            placeholder = { Text("Search stations worldwide") },
                            leadingIcon = { Icon(Icons.Default.Search, null) }
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box {
                                OutlinedButton(onClick = { countryMenuOpen = true }) {
                                    Text(if (selectedCountry == "All countries") "Country: all" else selectedCountry)
                                }
                                DropdownMenu(expanded = countryMenuOpen, onDismissRequest = { countryMenuOpen = false }) {
                                    DropdownMenuItem(text = { Text("All countries") }, onClick = {
                                        selectedCountry = "All countries"; countryMenuOpen = false
                                    })
                                    availableCountries.forEach { country ->
                                        DropdownMenuItem(text = { Text(country) }, onClick = {
                                            selectedCountry = country; countryMenuOpen = false
                                        })
                                    }
                                }
                            }
                            Spacer(Modifier.width(8.dp))
                            FilterChip(selected = favoritesOnly, onClick = { favoritesOnly = !favoritesOnly },
                                label = { Text("♥ Favorites") })
                            Spacer(Modifier.weight(1f))
                            Text("${shown.size}", color = Cyan, fontSize = 12.sp)
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(if (favoritesOnly) "Your favorites" else if (query.isBlank()) "Popular stations" else "Search results",
                                fontSize = 19.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.weight(1f))
                            Text("${favoriteIds.size} saved", color = Cyan, fontSize = 12.sp)
                        }
                        if (loading && !favoritesOnly) LinearProgressIndicator(Modifier.fillMaxWidth())
                        error?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp) }
                        if (shown.isEmpty() && !loading) {
                            Text(if (favoritesOnly) "No favorites yet. Tap ♥ on a station to save it."
                                else "No stations found.", modifier = Modifier.padding(16.dp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(vertical = 10.dp)) {
                            items(shown, key = { it.id }) { station ->
                                Card(colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surface),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.fillMaxWidth().clickable {
                                        selected = station
                                        playStation(station)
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
                                            scope.launch {
                                                if (station.id in favoriteIds) database.favoritesDao().remove(station.id)
                                                else database.favoritesDao().save(FavoriteStation.from(station))
                                            }
                                        }) {
                                            Icon(if (station.id in favoriteIds) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                                null, tint = if (station.id in favoriteIds) Color(0xFFFF6685) else Cyan)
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

    private fun playStation(station: RadioStation) {
        val item = MediaItem.Builder().setUri(station.streamUrl).setMediaId(station.id)
            .setMediaMetadata(androidx.media3.common.MediaMetadata.Builder()
                .setTitle(station.name).setArtist(station.country).build()).build()
        controller?.setMediaItem(item)
        controller?.prepare()
        controller?.play()
    }

    override fun onDestroy() {
        controller?.release()
        super.onDestroy()
    }
}
