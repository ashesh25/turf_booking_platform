package com.gameon.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import com.gameon.app.turf.BookingViewModel
import com.gameon.app.turf.slotEnd
import com.gameon.app.turf.slotPrice
import com.gameon.app.turf.slotStarts
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.TextStyle
import java.util.Locale
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.gameon.app.turf.Turf

val turfPlaceholderBrush = Brush.verticalGradient(listOf(Color(0xFFF4A261), Color(0xFF7FA37A), Color(0xFF2F6B45)))

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TurfDetailScreen(
    turf: Turf,
    distanceKm: Double?,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    bookingViewModel: BookingViewModel,
    onViewBookings: () -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)

    val today = remember { LocalDate.now() }
    var date by remember { mutableStateOf(today) }
    var selectedStart by remember { mutableStateOf<String?>(null) }
    var sport by remember(turf.id) { mutableStateOf(turf.sports.firstOrNull().orEmpty()) }
    var booking by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var confirmed by remember { mutableStateOf<String?>(null) }
    val booked by bookingViewModel.bookedStarts.collectAsState()
    val starts = remember(turf) { slotStarts(turf) }

    LaunchedEffect(turf.id, date) {
        selectedStart = null
        bookingViewModel.watchSlots(turf.id, date)
    }
    DisposableEffect(Unit) { onDispose { bookingViewModel.stopWatching() } }

    // A slot someone else grabs while it's selected must not stay selected.
    if (selectedStart != null && selectedStart in booked) selectedStart = null

    if (confirmed != null) {
        AlertDialog(
            onDismissRequest = { confirmed = null },
            title = { Text("Request sent") },
            text = { Text("${confirmed!!}\n\nThe owner will approve or decline it. You'll get a notification.") },
            confirmButton = { TextButton(onClick = { confirmed = null; onViewBookings() }) { Text("View bookings") } },
            dismissButton = { TextButton(onClick = { confirmed = null }) { Text("Done") } },
        )
    }
    Surface(modifier = Modifier.fillMaxSize(), color = GameOnColors.Background) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 170.dp),
            ) {
                if (turf.photos.isEmpty()) {
                    Box(modifier = Modifier.fillMaxWidth().height(240.dp).background(turfPlaceholderBrush))
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        items(turf.photos) { url ->
                            AsyncImage(
                                model = url,
                                contentDescription = turf.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.width(if (turf.photos.size == 1) 400.dp else 320.dp).height(240.dp),
                            )
                        }
                    }
                }

                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(turf.name, color = GameOnColors.Ink, fontWeight = FontWeight.ExtraBold, fontSize = 24.sp)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.LocationOn, null, tint = GameOnColors.Green, modifier = Modifier.size(16.dp))
                        Text(
                            listOf(turf.address, turf.city).filter { it.isNotBlank() }.joinToString(", ") +
                                (distanceKm?.let { " · %.1f km away".format(it) } ?: ""),
                            modifier = Modifier.padding(start = 4.dp),
                            color = GameOnColors.Muted,
                            fontSize = 13.sp,
                        )
                    }

                    InfoCard {
                        InfoRow("Price", "₹${turf.pricePerHour}/hr (weekdays)")
                        InfoRow("Weekends", "₹${turf.weekendPricePerHour}/hr")
                        turf.pricing.forEach { r ->
                            InfoRow(
                                listOf(r.sport.ifBlank { "All sports" }, if (r.day == "all") "" else r.day.replaceFirstChar { it.uppercase() }, "${r.from}–${r.to}")
                                    .filter { it.isNotEmpty() }.joinToString(" · "),
                                "₹${r.pricePerHour}/hr",
                            )
                        }
                        InfoRow("Open", "${turf.openTime} – ${turf.closeTime}")
                        InfoRow("Slot length", "${turf.slotMinutes} min")
                    }

                    Section("Book a slot") {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            if (turf.sports.isNotEmpty()) {
                                Text("Choose your game", color = GameOnColors.Muted, fontSize = 12.sp)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    turf.sports.forEach { s ->
                                        val sel = s == sport
                                        Text(
                                            s,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(50))
                                                .background(if (sel) GameOnColors.Forest else GameOnColors.Surface)
                                                .border(1.dp, if (sel) GameOnColors.Forest else GameOnColors.Border, RoundedCornerShape(50))
                                                .clickable { sport = s }
                                                .padding(horizontal = 16.dp, vertical = 8.dp),
                                            color = if (sel) Color.White else GameOnColors.Ink,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 13.sp,
                                        )
                                    }
                                }
                            }
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items((0 until 14).map { today.plusDays(it.toLong()) }) { d ->
                                    val sel = d == date
                                    Column(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(if (sel) GameOnColors.Forest else GameOnColors.Surface)
                                            .border(1.dp, if (sel) GameOnColors.Forest else GameOnColors.Border, RoundedCornerShape(14.dp))
                                            .clickable { date = d }
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        Text(
                                            d.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()),
                                            color = if (sel) Color.White else GameOnColors.Muted,
                                            fontSize = 12.sp,
                                        )
                                        Text(
                                            d.dayOfMonth.toString(),
                                            color = if (sel) Color.White else GameOnColors.Ink,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 18.sp,
                                        )
                                    }
                                }
                            }
                            if (starts.isEmpty()) {
                                Text("No slots available for this turf.", color = GameOnColors.Muted, fontSize = 13.sp)
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                val now = LocalTime.now()
                                starts.forEach { start ->
                                    val past = date == today && !LocalTime.parse(start).isAfter(now)
                                    val taken = start in booked
                                    val enabled = !past && !taken
                                    val sel = selectedStart == start
                                    Text(
                                        "$start\n₹${slotPrice(turf, date, sport, start)}",
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(
                                                when {
                                                    sel -> GameOnColors.Forest
                                                    enabled -> GameOnColors.Surface
                                                    else -> GameOnColors.Border.copy(alpha = 0.6f)
                                                },
                                            )
                                            .border(1.dp, if (sel) GameOnColors.Forest else GameOnColors.Border, RoundedCornerShape(12.dp))
                                            .clickable(enabled = enabled) { selectedStart = start; error = null }
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        color = when {
                                            sel -> Color.White
                                            enabled -> GameOnColors.Ink
                                            else -> GameOnColors.Muted
                                        },
                                        textDecoration = if (taken) TextDecoration.LineThrough else null,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp,
                                    )
                                }
                            }
                            Text("Struck-through slots are already booked.", color = GameOnColors.Muted, fontSize = 11.sp)
                        }
                    }

                    if (turf.description.isNotBlank()) {
                        Section("About") { Text(turf.description, color = GameOnColors.Ink, fontSize = 14.sp, lineHeight = 20.sp) }
                    }
                    if (turf.sports.isNotEmpty()) {
                        Section("Sports") { FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { turf.sports.forEach { Tag(it) } } }
                    }
                    if (turf.amenities.isNotEmpty()) {
                        Section("Amenities") { FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { turf.amenities.forEach { Tag(it) } } }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(12.dp)
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = GameOnColors.Ink)
            }

            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(12.dp)
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .clickable(onClick = onToggleFavorite),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = if (isFavorite) "Remove from saved" else "Save turf",
                    tint = if (isFavorite) GameOnColors.Accent else GameOnColors.Ink,
                )
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(GameOnColors.Surface)
                    .border(1.dp, GameOnColors.Border)
                    .navigationBarsPadding()
                    .padding(16.dp),
            ) {
                val start = selectedStart
                if (error != null) {
                    Text(error!!, color = GameOnColors.Accent, fontSize = 12.sp, modifier = Modifier.padding(bottom = 8.dp))
                }
                if (start != null) {
                    Text(
                        "${date.dayOfMonth} ${date.month.getDisplayName(TextStyle.SHORT, Locale.getDefault())} · $start – ${slotEnd(turf, start)} · $sport · ₹${slotPrice(turf, date, sport, start)} (pay at venue)",
                        color = GameOnColors.Ink,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (start != null && !booking) GameOnColors.Forest else GameOnColors.Border)
                        .clickable(enabled = start != null && !booking) {
                            booking = true
                            error = null
                            bookingViewModel.book(turf, date, start!!, sport) { err ->
                                booking = false
                                if (err == null) {
                                                                confirmed = "${turf.name} · $sport\n$date, $start – ${slotEnd(turf, start)}\nPay ₹${slotPrice(turf, date, sport, start)} at the venue."
                                    selectedStart = null
                                } else {
                                    error = err
                                }
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        when {
                            booking -> "Booking…"
                            start == null -> "Select a slot"
                            else -> "Confirm booking"
                        },
                        color = if (start != null && !booking) Color.White else GameOnColors.Muted,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
private fun InfoCard(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(GameOnColors.Surface)
            .border(1.dp, GameOnColors.Border, RoundedCornerShape(16.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) { content() }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = GameOnColors.Muted, fontSize = 13.sp)
        Text(value, color = GameOnColors.Ink, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, color = GameOnColors.Ink, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        content()
    }
}

@Composable
private fun Tag(text: String) {
    Text(
        text,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(GameOnColors.Lime)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        color = GameOnColors.Forest,
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
    )
}
