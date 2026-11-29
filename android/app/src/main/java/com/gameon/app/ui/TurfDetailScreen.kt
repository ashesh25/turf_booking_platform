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
import androidx.compose.material3.Icon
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
fun TurfDetailScreen(turf: Turf, distanceKm: Double?, onBack: () -> Unit) {
    BackHandler(onBack = onBack)

    Surface(modifier = Modifier.fillMaxSize(), color = GameOnColors.Background) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 110.dp),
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
                        InfoRow("Open", "${turf.openTime} – ${turf.closeTime}")
                        InfoRow("Slot length", "${turf.slotMinutes} min")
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

            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(GameOnColors.Surface)
                    .border(1.dp, GameOnColors.Border)
                    .navigationBarsPadding()
                    .padding(16.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(GameOnColors.Border),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("Booking opens soon", color = GameOnColors.Muted, fontWeight = FontWeight.Bold)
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
