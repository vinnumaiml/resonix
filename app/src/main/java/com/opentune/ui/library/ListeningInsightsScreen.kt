package com.opentune.ui.library

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.opentune.data.history.History
import com.opentune.data.history.Streaks
import com.opentune.data.history.Wrapped
import com.opentune.ui.browse.SongActions
import com.opentune.ui.components.Artwork
import com.opentune.ui.components.PageHeader
import com.opentune.ui.components.SongListItem
import java.util.concurrent.TimeUnit

enum class InsightsTimeframe(val label: String, val days: Int) {
    WEEK("7 Days", 7),
    MONTH("30 Days", 30),
    YEAR("1 Year", 365),
    ALL("All Time", 3650),
}

/**
 * Resonix Live Listening Insights & Analytics Dashboard.
 * 100% computed on-device with zero tracking.
 */
@Composable
fun ListeningInsightsScreen(
    contentPadding: PaddingValues,
    actions: SongActions,
    onBack: () -> Unit,
    onOpenWrapped: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val records by History.records.collectAsState()
    var timeframe by rememberSaveable { mutableStateOf(InsightsTimeframe.MONTH) }
    val now = remember { System.currentTimeMillis() }
    val sinceMs = remember(timeframe, now) {
        if (timeframe == InsightsTimeframe.ALL) 0L else now - (timeframe.days.toLong() * 24 * 60 * 60 * 1000L)
    }

    val summary = remember(records, sinceMs, now) {
        Wrapped.summarize(records, sinceMs, now)
    }
    val replaySummary = remember(records, sinceMs) {
        History.replay(records, sinceMs)
    }
    val streakDays = remember(records, now) {
        Streaks.dayStreak(records, now)
    }

    val colors = MaterialTheme.colorScheme

    LazyColumn(
        contentPadding = contentPadding,
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        item {
            PageHeader(title = "Resonix Insights", onBack = onBack)
        }

        // Timeframe selector
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .clip(CircleShape)
                    .background(colors.surfaceContainerHigh)
                    .padding(4.dp),
            ) {
                InsightsTimeframe.entries.forEach { tf ->
                    val selected = tf == timeframe
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(36.dp)
                            .clip(CircleShape)
                            .background(if (selected) colors.primary else Color.Transparent)
                            .clickable { timeframe = tf },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = tf.label,
                            fontSize = 13.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                            color = if (selected) colors.onPrimary else colors.onSurface,
                        )
                    }
                }
            }
        }

        // Streak & Listening Persona Badges
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Streak Card
                Card(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = colors.surfaceContainer),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFFF6D00).copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalFireDepartment,
                                contentDescription = null,
                                tint = Color(0xFFFF6D00),
                                modifier = Modifier.size(24.dp),
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("$streakDays Days", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Text("Active streak", fontSize = 12.sp, color = colors.onSurfaceVariant)
                        }
                    }
                }

                // Clock Persona Card
                Card(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = colors.surfaceContainer),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(colors.primary.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = colors.primary,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(summary.clock.title, fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("Peak listening", fontSize = 12.sp, color = colors.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        // Key stats grid: Hours listened, Total plays, Artists
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                val hours = summary.minutes / 60
                val remainMins = summary.minutes % 60
                val timeDisplay = if (hours > 0) "${hours}h ${remainMins}m" else "${remainMins}m"

                StatMetricBox("LISTENING TIME", timeDisplay, Modifier.weight(1f))
                StatMetricBox("TRACKS PLAYED", "${summary.plays}", Modifier.weight(1f))
                StatMetricBox("ARTISTS", "${summary.artists}", Modifier.weight(1f))
            }
        }

        // 24-Hour Listening Clock Histogram
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = colors.surfaceContainer),
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Listening by Hour (24h)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("Peak: ${summary.peakHour}:00", fontSize = 12.sp, color = colors.primary, fontWeight = FontWeight.SemiBold)
                    }
                    Text("When your music plays throughout the day", fontSize = 12.sp, color = colors.onSurfaceVariant)

                    Spacer(Modifier.height(16.dp))

                    val maxHourMinutes = (summary.hours.maxOrNull() ?: 1L).coerceAtLeast(1L).toFloat()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(80.dp),
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        summary.hours.forEachIndexed { hour, mins ->
                            val heightFraction = (mins.toFloat() / maxHourMinutes).coerceIn(0.06f, 1f)
                            val isPeak = hour == summary.peakHour && mins > 0
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height((heightFraction * 80).dp)
                                    .clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp))
                                    .background(
                                        if (isPeak) colors.primary
                                        else colors.primary.copy(alpha = 0.35f + heightFraction * 0.45f),
                                    ),
                            )
                        }
                    }

                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("12 AM", fontSize = 10.sp, color = colors.onSurfaceVariant)
                        Text("6 AM", fontSize = 10.sp, color = colors.onSurfaceVariant)
                        Text("12 PM", fontSize = 10.sp, color = colors.onSurfaceVariant)
                        Text("6 PM", fontSize = 10.sp, color = colors.onSurfaceVariant)
                        Text("11 PM", fontSize = 10.sp, color = colors.onSurfaceVariant)
                    }
                }
            }
        }

        // Animated Story Banner
        item {
            Card(
                onClick = onOpenWrapped,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(
                    containerColor = colors.primaryContainer,
                ),
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(colors.primary),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, null, tint = colors.onPrimary, modifier = Modifier.size(24.dp))
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Watch Resonix Wrapped Story", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = colors.onPrimaryContainer)
                        Text("Experience your top music as a visual animated recap", fontSize = 12.sp, color = colors.onPrimaryContainer.copy(alpha = 0.8f))
                    }
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = colors.onPrimaryContainer)
                }
            }
        }

        // Top Songs Section
        if (summary.topSongs.isNotEmpty()) {
            item {
                Text(
                    text = "Top Songs",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = 20.dp, top = 16.dp, bottom = 8.dp),
                )
            }
            itemsIndexed(summary.topSongs.take(5)) { index, entry ->
                val song = entry.song
                if (song != null) {
                    SongListItem(
                        song = song.copy(durationText = "${entry.plays} plays"),
                        onClick = { actions.playAll(listOf(song), 0, false, "Top songs") },
                        isCurrent = song.videoId == actions.currentVideoId,
                        isPlaying = actions.isPlaying,
                        leading = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "${index + 1}",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = if (index == 0) colors.primary else colors.onSurfaceVariant,
                                    modifier = Modifier.width(26.dp),
                                    textAlign = TextAlign.Center,
                                )
                                Artwork(song.thumbnailUrl, Modifier.size(48.dp))
                            }
                        },
                        trailing = {
                            Text("${entry.minutes} min", fontSize = 12.sp, color = colors.onSurfaceVariant)
                        },
                    )
                }
            }
        }

        // Top Artists Section
        if (summary.topArtists.isNotEmpty()) {
            item {
                Text(
                    text = "Top Artists",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = 20.dp, top = 16.dp, bottom = 8.dp),
                )
            }
            itemsIndexed(summary.topArtists.take(5)) { index, entry ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${index + 1}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = if (index == 0) colors.primary else colors.onSurfaceVariant,
                        modifier = Modifier.width(26.dp),
                        textAlign = TextAlign.Center,
                    )
                    Artwork(entry.thumbnailUrl, Modifier.size(48.dp).clip(CircleShape))
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(entry.title, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${entry.plays} plays · ${entry.minutes} min", fontSize = 12.sp, color = colors.onSurfaceVariant)
                    }
                }
            }
        }

        // Privacy badge at bottom
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.CheckCircle, null, Modifier.size(16.dp), tint = Color(0xFF22C55E))
                Spacer(Modifier.width(6.dp))
                Text(
                    "100% on-device local calculation · Zero tracking",
                    fontSize = 11.sp,
                    color = colors.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
private fun StatMetricBox(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.Center,
        ) {
            Text(label, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant, letterSpacing = 0.8.sp)
            Spacer(Modifier.height(4.dp))
            Text(value, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}
