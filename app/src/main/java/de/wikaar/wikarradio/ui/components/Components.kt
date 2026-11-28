package de.wikaar.wikarradio.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import coil.compose.SubcomposeAsyncImageContent
import de.wikaar.wikarradio.R
import de.wikaar.wikarradio.data.AmgRadio
import de.wikaar.wikarradio.data.RadioStation
import de.wikaar.wikarradio.data.SiteIcon
import de.wikaar.wikarradio.ui.theme.WikarShapes
import de.wikaar.wikarradio.ui.theme.WikarTheme

/**
 * Screen title. Nested screens get the design's bar "←  Title  [actions]"; top-level screens sit under the
 * global W Radio bar, so they only show a large title with optional actions.
 */
@Composable
fun ScreenHeader(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    val c = WikarTheme.colors
    if (onBack != null) {
        Column(Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 4.dp, bottom = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.heightIn(min = 56.dp)) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.action_back), tint = c.text)
                }
                Text(
                    title, style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp), color = c.text,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    modifier = Modifier.weight(1f).padding(horizontal = 4.dp).semantics { heading() },
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                Row(Modifier.widthIn(min = 48.dp), horizontalArrangement = Arrangement.End, content = actions)
            }
            if (!subtitle.isNullOrBlank()) {
                Text(
                    subtitle, style = MaterialTheme.typography.bodySmall, color = c.textSecondary,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                )
            }
        }
    } else {
        Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 6.dp, bottom = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(
                    title, style = MaterialTheme.typography.headlineMedium, color = c.text,
                    modifier = Modifier.weight(1f).semantics { heading() }, maxLines = 2, overflow = TextOverflow.Ellipsis
                )
                actions()
            }
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = c.textSecondary)
            }
        }
    }
}

/** Rounded square used for station artwork in lists and the player, as in the design. */
val ArtShape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp)

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier, action: (@Composable () -> Unit)? = null) {
    Row(
        modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 18.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text, style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp), color = WikarTheme.colors.text,
            modifier = Modifier.weight(1f).semantics { heading() }
        )
        action?.invoke()
    }
}

@Composable
fun SectionLabel(text: String) {
    Text(
        text.uppercase(), style = MaterialTheme.typography.labelMedium, color = WikarTheme.colors.accent,
        modifier = Modifier.padding(start = 26.dp, top = 18.dp, bottom = 8.dp).semantics { heading() }
    )
}

/** Rounded card container with the design's surface colour. */
@Composable
fun WikarCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    color: Color = WikarTheme.colors.card,
    content: @Composable () -> Unit
) {
    if (onClick != null) {
        Surface(onClick = onClick, modifier = modifier, shape = WikarShapes.card, color = color, content = content)
    } else {
        Surface(modifier = modifier, shape = WikarShapes.card, color = color, content = content)
    }
}

/** Non-editable search field that opens the search screen. */
@Composable
fun SearchLauncher(hint: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = WikarTheme.colors
    Surface(
        onClick = onClick, shape = WikarShapes.field, color = c.field,
        modifier = modifier.fillMaxWidth().padding(horizontal = 20.dp).height(52.dp)
    ) {
        Row(Modifier.padding(horizontal = 18.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Search, null, tint = c.textSecondary)
            Spacer(Modifier.width(10.dp))
            Text(hint, color = c.textSecondary, style = MaterialTheme.typography.bodyLarge, maxLines = 1)
        }
    }
}

@Composable
fun SearchField(
    value: String,
    onValueChange: (String) -> Unit,
    hint: String,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester? = null,
    onSearch: () -> Unit = {}
) {
    val c = WikarTheme.colors
    Surface(shape = WikarShapes.field, color = c.field, modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp).height(54.dp).border(1.dp, c.divider, WikarShapes.field)) {
        Row(Modifier.padding(start = 18.dp, end = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Search, null, tint = c.textSecondary)
            Spacer(Modifier.width(10.dp))
            Box(Modifier.weight(1f)) {
                if (value.isEmpty()) Text(hint, color = c.textSecondary, style = MaterialTheme.typography.bodyLarge, maxLines = 1)
                BasicTextField(
                    value = value, onValueChange = onValueChange, singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = c.text),
                    cursorBrush = SolidColor(c.accent),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSearch() }),
                    modifier = Modifier.fillMaxWidth().let { m -> focusRequester?.let { m.focusRequester(it) } ?: m }
                )
            }
            if (value.isNotEmpty()) {
                IconButton(onClick = { onValueChange("") }) {
                    Icon(Icons.Rounded.Close, stringResource(R.string.action_clear), tint = c.textSecondary)
                }
            }
        }
    }
}

/**
 * Station logo: tries the catalog favicon, then icons from the station website, then a branded fallback.
 * Logos are fitted (not cropped) on a white disc so wide wordmarks stay readable.
 */
@Composable
fun StationArt(station: RadioStation?, size: Dp, modifier: Modifier = Modifier, shape: Shape = CircleShape) {
    val c = WikarTheme.colors
    val direct = remember(station?.id, station?.favicon, station?.homepage) { station?.logoCandidates.orEmpty() }
    // Last resort: the icon the station's website declares in its HTML (looked up once per site).
    var siteIcon by remember(station?.id) { mutableStateOf<String?>(null) }
    var siteChecked by remember(station?.id) { mutableStateOf(false) }
    // AMG Radio stations (Ретро Хит, Русский Рок, …) often lack a catalog logo: amgradio.ru has them all.
    var amgLogo by remember(station?.id) { mutableStateOf<String?>(null) }
    var amgChecked by remember(station?.id) { mutableStateOf(station == null || !AmgRadio.looksLikeAmg(station)) }
    if (!amgChecked && station != null) {
        LaunchedEffect(station.id) {
            amgLogo = AmgRadio.logo(station)
            amgChecked = true
        }
    }
    val candidates = (listOfNotNull(amgLogo) + direct + listOfNotNull(siteIcon)).distinct()
    var index by remember(direct, amgChecked) { mutableIntStateOf(0) }
    val url = if (amgChecked) candidates.getOrNull(index) else null
    val homepage = station?.homepage.orEmpty()
    if (url == null && amgChecked && !siteChecked && homepage.startsWith("http", ignoreCase = true)) {
        LaunchedEffect(station?.id) {
            siteIcon = SiteIcon.find(homepage)
            siteChecked = true
        }
    }
    if (url == null) {
        Box(modifier.size(size).clip(shape).background(c.avatar), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.MusicNote, null, tint = Color.White, modifier = Modifier.size(size * 0.5f))
        }
    } else {
        SubcomposeAsyncImage(
            model = url, contentDescription = null, contentScale = ContentScale.Fit,
            modifier = modifier.size(size).clip(shape).background(Color.White).padding(size * 0.08f),
            loading = {
                Box(Modifier.fillMaxSize().clip(shape).background(c.avatar))
            },
            error = { SideEffect { index++ } },
            success = {
                // Tiny favicons (16–32 px) look broken when scaled up: skip to the next source.
                val drawable = it.result.drawable
                if (drawable.intrinsicWidth in 1 until 24 && index < candidates.lastIndex) SideEffect { index++ }
                SubcomposeAsyncImageContent()
            }
        )
    }
}

/** Cover of the song playing now (AMG stations) on a disc; the station logo while there is none or it fails. */
@Composable
fun NowPlayingArt(station: RadioStation?, cover: String?, size: Dp, modifier: Modifier = Modifier, shape: Shape = CircleShape) {
    if (cover == null) {
        StationArt(station, size, modifier, shape)
        return
    }
    SubcomposeAsyncImage(
        model = cover, contentDescription = null, contentScale = ContentScale.Crop,
        modifier = modifier.size(size).clip(shape),
        loading = { StationArt(station, size, shape = shape) },
        error = { StationArt(station, size, shape = shape) }
    )
}

/** One station in a list (design screen "Радиостанции"): square logo, name, "genre • country", heart. */
@Composable
fun StationRow(
    station: RadioStation,
    subtitle: String,
    isFavorite: Boolean,
    isCurrent: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier,
    leading: (@Composable () -> Unit)? = null
) {
    val c = WikarTheme.colors
    Surface(
        onClick = onClick, shape = WikarShapes.tile, color = c.card,
        border = BorderStroke(1.dp, if (isCurrent) c.amber else c.divider.copy(alpha = .72f)),
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp)
            .then(if (isCurrent) Modifier.shadow(10.dp, WikarShapes.tile, ambientColor = c.accent, spotColor = c.accent) else Modifier)
    ) {
        Row(Modifier.heightIn(min = 66.dp).padding(start = 8.dp, end = 2.dp, top = 5.dp, bottom = 5.dp), verticalAlignment = Alignment.CenterVertically) {
            leading?.invoke()
            Box(
                Modifier.size(56.dp).clip(ArtShape).background(Color(0xFF101216))
                    .border(1.dp, WikarTheme.colors.glowBrush, ArtShape),
                contentAlignment = Alignment.Center
            ) { StationArt(station, 50.dp, shape = ArtShape) }
            Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isCurrent) {
                        Icon(Icons.Rounded.GraphicEq, stringResource(R.string.cd_now_playing), tint = c.accent, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                    }
                    Text(
                        station.name, style = MaterialTheme.typography.titleMedium,
                        color = if (isCurrent) c.accent else c.text, maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                }
                val line = if (station.bitrate > 0) {
                    listOf(subtitle, stringResource(R.string.bitrate_kbps, station.bitrate)).filter { it.isNotBlank() }.joinToString(" • ")
                } else subtitle
                if (line.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(line, style = MaterialTheme.typography.bodyMedium, color = c.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            FavoriteButton(isFavorite, onToggleFavorite, size = 26.dp)
        }
    }
}

@Composable
fun FavoriteButton(isFavorite: Boolean, onToggle: () -> Unit, size: Dp = 24.dp) {
    val c = WikarTheme.colors
    IconButton(onClick = onToggle) {
        Icon(
            if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
            stringResource(if (isFavorite) R.string.action_remove_favorite else R.string.action_add_favorite),
            tint = if (isFavorite) c.favorite else c.textSecondary, modifier = Modifier.size(size)
        )
    }
}

/** Row with emoji/flag, title, subtitle and chevron (continents, countries). */
@Composable
fun NavigationRow(leading: String, title: String, subtitle: String?, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = WikarTheme.colors
    val shape = WikarShapes.tile
    Surface(
        onClick = onClick, shape = shape, color = c.card,
        border = BorderStroke(1.dp, c.divider.copy(alpha = .8f)),
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp)
            .shadow(5.dp, shape, ambientColor = c.accent.copy(alpha = .22f), spotColor = c.accent.copy(alpha = .12f))
    ) {
        Row(
            Modifier.heightIn(min = 68.dp).padding(horizontal = 16.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier.size(48.dp).clip(ArtShape)
                    .background(Brush.linearGradient(listOf(Color(0xFF20232A), Color(0xFF111318))))
                    .border(1.dp, c.glowBrush, ArtShape),
                contentAlignment = Alignment.Center
            ) { Text(leading, fontSize = 25.sp) }
            Spacer(Modifier.width(13.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = c.text,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (!subtitle.isNullOrBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = c.textSecondary,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = c.accent)
        }
    }
}

@Composable
fun WikarChip(text: String, selected: Boolean = false, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = WikarTheme.colors
    val shape = WikarShapes.pill
    Surface(
        onClick = onClick, shape = shape, color = Color.Transparent,
        modifier = modifier.heightIn(min = 38.dp)
            .then(if (selected) Modifier.shadow(9.dp, shape, ambientColor = c.accent, spotColor = c.accent) else Modifier)
    ) {
        Box(
            Modifier.background(
                if (selected) Brush.horizontalGradient(listOf(Color(0xFFFF9A16), Color(0xFFFF6500), Color(0xFFB94700)))
                else Brush.linearGradient(listOf(c.field, c.card)),
                shape
            ).border(1.dp, if (selected) Color(0xFFFFC46B) else c.divider, shape)
                .padding(horizontal = 16.dp, vertical = 9.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(text, style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                color = if (selected) Color.White else c.text, maxLines = 1)
        }
    }
}

@Composable
fun InfoCard(text: String, modifier: Modifier = Modifier, icon: ImageVector? = null) {
    val c = WikarTheme.colors
    Surface(shape = WikarShapes.tile, color = c.info, modifier = modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
        Row(Modifier.padding(horizontal = 20.dp, vertical = 18.dp), verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Icon(icon, null, tint = c.onInfo, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(12.dp))
            }
            Text(text, style = MaterialTheme.typography.bodySmall, color = c.onInfo)
        }
    }
}

@Composable
fun LoadingState(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = WikarTheme.colors.accent, strokeWidth = 3.dp)
    }
}

@Composable
fun MessageState(
    icon: ImageVector,
    title: String,
    text: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val c = WikarTheme.colors
    Column(
        modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(Modifier.size(64.dp).clip(CircleShape).background(c.field), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = c.accent, modifier = Modifier.size(30.dp))
        }
        Spacer(Modifier.height(14.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, color = c.text)
        if (!text.isNullOrBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(text, style = MaterialTheme.typography.bodyMedium, color = c.textSecondary, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        }
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(10.dp))
            TextButton(onClick = onAction) { Text(actionLabel, color = c.accent, style = MaterialTheme.typography.labelLarge) }
        }
    }
}

@Composable
fun ErrorState(onRetry: () -> Unit, modifier: Modifier = Modifier) = MessageState(
    icon = Icons.Rounded.Refresh,
    title = stringResource(R.string.error_network_title),
    text = stringResource(R.string.error_network_text),
    actionLabel = stringResource(R.string.action_retry),
    onAction = onRetry,
    modifier = modifier
)

/** Clickable row for settings lists. */
@Composable
fun SettingsRow(
    title: String,
    value: String? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null
) {
    val c = WikarTheme.colors
    WikarCard(onClick = onClick, modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 3.dp)) {
        Row(Modifier.heightIn(min = 56.dp).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(title, style = MaterialTheme.typography.labelLarge, color = c.text, modifier = Modifier.weight(1f).padding(vertical = 14.dp))
            if (trailing != null) trailing() else {
                if (value != null) Text(value, style = MaterialTheme.typography.bodySmall, color = c.textSecondary, maxLines = 1)
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = c.textSecondary, modifier = Modifier.padding(start = 4.dp))
            }
        }
    }
}

val ListContentPadding = PaddingValues(bottom = 24.dp)
val ItemSpacing = Arrangement.spacedBy(10.dp)

