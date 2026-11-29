package com.gameon.app.ui

import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.gameon.app.R
import com.gameon.app.turf.Booking
import com.gameon.app.turf.BookingViewModel
import com.gameon.app.turf.Turf
import java.time.LocalDateTime
import com.gameon.app.turf.UserUiState

@Composable
private fun ScreenHeader(kicker: String, title: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = 20.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column {
            Text(kicker, color = GameOnColors.Muted, fontSize = 10.sp, letterSpacing = 1.sp, fontWeight = FontWeight.Medium)
            Text(
                title,
                modifier = Modifier.padding(top = 6.dp),
                color = GameOnColors.Forest,
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Black,
                fontSize = 32.sp,
            )
        }
        Image(painterResource(R.drawable.gameon_pin), contentDescription = null, modifier = Modifier.height(44.dp))
    }
}

@Composable
private fun EmptyCard(title: String, body: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(GameOnColors.Lime.copy(alpha = 0.45f))
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(title, color = GameOnColors.Forest, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        Text(body, color = GameOnColors.Muted, fontSize = 13.sp, lineHeight = 18.sp)
    }
}

@Composable
fun BookingsScreen(bookings: List<Booking>, viewModel: BookingViewModel) {
    var tab by remember { mutableIntStateOf(0) }
    val context = LocalContext.current
    var toCancel by remember { mutableStateOf<Booking?>(null) }
    val now = remember(bookings) { LocalDateTime.now() }
    val active = { b: Booking -> (b.status == "confirmed" || b.status == "pending") && b.endsAt.isAfter(now) }
    val upcoming = bookings.filter(active).sortedBy { it.startsAt }
    val past = bookings.filterNot(active).sortedByDescending { it.startsAt }
    val shown = if (tab == 0) upcoming else past

    toCancel?.let { b ->
        AlertDialog(
            onDismissRequest = { toCancel = null },
            title = { Text("Cancel booking?") },
            text = { Text("${b.turfName}, ${b.date} at ${b.startTime}. The slot will be released.") },
            confirmButton = {
                TextButton(onClick = {
                    toCancel = null
                    viewModel.cancel(b) { err -> if (err != null) Toast.makeText(context, err, Toast.LENGTH_LONG).show() }
                }) { Text("Cancel booking") }
            },
            dismissButton = { TextButton(onClick = { toCancel = null }) { Text("Keep it") } },
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { ScreenHeader("GAME SCHEDULE", "Your bookings") }
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(GameOnColors.Border.copy(alpha = 0.7f))
                    .padding(4.dp),
            ) {
                listOf("Upcoming", "Past").forEachIndexed { index, label ->
                    val selected = tab == index
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) Color.White else Color.Transparent)
                            .clickable { tab = index },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            label,
                            color = if (selected) GameOnColors.Ink else GameOnColors.Muted,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 14.sp,
                        )
                    }
                }
            }
        }
        if (shown.isEmpty()) {
            item {
                if (tab == 0) {
                    EmptyCard("No upcoming bookings", "Once you book a turf, your confirmed games will appear here.")
                } else {
                    EmptyCard("No past bookings", "Games you’ve played will show up here.")
                }
            }
        }
        items(shown, key = { it.id }) { b ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(GameOnColors.Surface)
                    .border(1.dp, GameOnColors.Border, RoundedCornerShape(20.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(b.turfName, modifier = Modifier.weight(1f), color = GameOnColors.Ink, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    val (label, tone) = when (b.status) {
                        "pending" -> "Awaiting approval" to GameOnColors.Muted
                        "confirmed" -> (if (tab == 0) "Confirmed" else "Completed") to GameOnColors.Green
                        "declined" -> "Declined" to GameOnColors.Accent
                        else -> "Cancelled" to GameOnColors.Accent
                    }
                    Text(label, color = tone, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                }
                Text("${b.date} · ${b.startTime} – ${b.endTime}", color = GameOnColors.Ink, fontSize = 14.sp)
                Text("₹${b.price} · ${listOf(b.sport, "pay at venue").filter { it.isNotBlank() }.joinToString(" · ")} · ID ${b.id.takeLast(8)}", color = GameOnColors.Muted, fontSize = 12.sp)
                if (tab == 0) {
                    Text(
                        "Cancel booking",
                        modifier = Modifier.padding(top = 4.dp).clickable { toCancel = b },
                        color = GameOnColors.Accent,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                    )
                }
            }
        }
    }
}

@Composable
fun SavedScreen(
    turfs: List<Turf>,
    distanceOf: (Turf) -> Double?,
    onOpen: (Turf) -> Unit,
    onToggleFavorite: (Turf) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            ScreenHeader(
                if (turfs.size == 1) "1 FAVORITE PLACE" else "${turfs.size} FAVORITE PLACES",
                "Saved turfs",
            )
        }
        if (turfs.isEmpty()) {
            item { EmptyCard("Nothing saved yet", "Tap the heart on a turf to keep it here for quick access.") }
        }
        items(turfs, key = { it.id }) { turf ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(GameOnColors.Surface)
                    .border(1.dp, GameOnColors.Border, RoundedCornerShape(20.dp))
                    .clickable { onOpen(turf) }
                    .padding(10.dp),
            ) {
                Box(modifier = Modifier.size(106.dp).clip(RoundedCornerShape(16.dp))) {
                    if (turf.photos.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize().background(turfPlaceholderBrush))
                    } else {
                        AsyncImage(turf.photos.first(), turf.name, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    }
                }
                Column(modifier = Modifier.weight(1f).padding(start = 14.dp).height(106.dp), verticalArrangement = Arrangement.SpaceBetween) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(turf.name, modifier = Modifier.weight(1f), color = GameOnColors.Ink, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Icon(
                            Icons.Filled.Favorite,
                            contentDescription = "Remove from saved",
                            tint = GameOnColors.Accent,
                            modifier = Modifier.size(22.dp).clickable { onToggleFavorite(turf) },
                        )
                    }
                    Text(
                        listOfNotNull(turf.city.ifBlank { null }, distanceOf(turf)?.let { "%.1f km".format(it) }).joinToString(" · "),
                        color = GameOnColors.Muted,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(bottom = 18.dp),
                    )
                    Text("₹${turf.pricePerHour} / hr", color = GameOnColors.Ink, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
            }
        }
    }
}

private data class MenuItem(val icon: ImageVector, val title: String, val subtitle: String)

private val menuItems = listOf(
    MenuItem(Icons.Outlined.Person, "Personal information", "Name, phone and email"),
    MenuItem(Icons.Outlined.CreditCard, "Payments", "Cards and UPI accounts"),
    MenuItem(Icons.Outlined.VerifiedUser, "Privacy & security", "Password and permissions"),
    MenuItem(Icons.Outlined.Settings, "App settings", "Notifications and language"),
)

@Composable
fun ProfileScreen(
    user: UserUiState,
    bookingsCount: Int,
    onUpdateName: (String) -> Unit,
    onSignOut: () -> Unit,
) {
    val context = LocalContext.current
    var editingName by remember { mutableStateOf(false) }
    val displayName = user.name.ifBlank { "Player" }

    LazyColumn(
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 120.dp),
    ) {
        item { ScreenHeader("PLAYER ACCOUNT", "Your profile") }
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(GameOnColors.Forest)
                    .padding(24.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier.size(72.dp).clip(CircleShape).background(GameOnColors.Lime),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            displayName.split(" ").filter { it.isNotBlank() }.take(2).joinToString("") { it.first().uppercase() },
                            color = GameOnColors.Forest,
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold,
                            fontSize = 26.sp,
                        )
                    }
                    Column(modifier = Modifier.padding(start = 16.dp)) {
                        Text(displayName, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 22.sp)
                        if (user.phone.isNotBlank()) Text(user.phone, color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp)
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 22.dp),
                    horizontalArrangement = Arrangement.SpaceAround,
                ) {
                    Stat(bookingsCount.toString(), "Bookings")
                    Stat(user.favorites.size.toString(), "Saved")
                    Stat("0h", "Played")
                }
            }
        }
        item {
            Column(
                modifier = Modifier
                    .padding(top = 20.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(GameOnColors.Surface)
                    .border(1.dp, GameOnColors.Border, RoundedCornerShape(24.dp)),
            ) {
                menuItems.forEachIndexed { index, item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (index == 0) editingName = true
                                else Toast.makeText(context, "${item.title} is coming soon", Toast.LENGTH_SHORT).show()
                            }
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(GameOnColors.Lime.copy(alpha = 0.6f)),
                            contentAlignment = Alignment.Center,
                        ) { Icon(item.icon, null, tint = GameOnColors.Forest) }
                        Column(modifier = Modifier.weight(1f).padding(start = 14.dp)) {
                            Text(item.title, color = GameOnColors.Ink, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Text(item.subtitle, color = GameOnColors.Muted, fontSize = 12.sp)
                        }
                        Icon(Icons.Filled.ChevronRight, null, tint = GameOnColors.Muted)
                    }
                    if (index < menuItems.lastIndex) {
                        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(GameOnColors.Border))
                    }
                }
            }
        }
        item {
            Row(
                modifier = Modifier
                    .padding(top = 28.dp)
                    .fillMaxWidth()
                    .clickable(onClick = onSignOut)
                    .padding(12.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.AutoMirrored.Outlined.Logout, null, tint = GameOnColors.Accent)
                Text("Sign out", modifier = Modifier.padding(start = 8.dp), color = GameOnColors.Accent, fontWeight = FontWeight.Bold)
            }
        }
    }

    if (editingName) {
        var draft by remember { mutableStateOf(user.name) }
        AlertDialog(
            onDismissRequest = { editingName = false },
            title = { Text("Personal information") },
            text = {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it.take(60) },
                    label = { Text("Full name") },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(
                    enabled = draft.isNotBlank(),
                    onClick = { onUpdateName(draft); editingName = false },
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editingName = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun Stat(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(90.dp)) {
        Text(value, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 20.sp)
        Text(label, color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
    }
}
