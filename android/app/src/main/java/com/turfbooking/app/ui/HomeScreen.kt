package com.turfbooking.app.ui

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import com.turfbooking.app.R
import com.turfbooking.app.location.fetchCurrentPlaceName
import com.turfbooking.app.location.hasLocationPermission
import kotlinx.coroutines.launch
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.outlined.ConfirmationNumber
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private data class DayOption(val label: String, val date: String)

private val days = listOf(
    DayOption("Today", "12"),
    DayOption("Tue", "13"),
    DayOption("Wed", "14"),
    DayOption("Thu", "15"),
    DayOption("Fri", "16"),
)

private val timeSlots = listOf("6:00 PM", "7:00 PM", "8:00 PM", "9:00 PM")

private data class NavItem(val label: String, val icon: ImageVector, val selectedIcon: ImageVector = icon)

private val navItems = listOf(
    NavItem("Home", Icons.Outlined.Home, Icons.Filled.Home),
    NavItem("Bookings", Icons.Outlined.ConfirmationNumber),
    NavItem("Saved", Icons.Outlined.FavoriteBorder),
    NavItem("Profile", Icons.Outlined.Person),
)

@Composable
fun HomeScreen() {
    var selectedNav by remember { mutableIntStateOf(0) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var placeName by remember { mutableStateOf<String?>(null) }
    var locationStatus by remember {
        mutableStateOf(if (hasLocationPermission(context)) "Detecting location…" else "Tap to enable location")
    }

    fun refreshLocation() {
        locationStatus = "Detecting location…"
        scope.launch {
            val name = fetchCurrentPlaceName(context)
            placeName = name
            if (name == null) locationStatus = "Location unavailable. Tap to retry"
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { grants ->
        if (grants.values.any { it }) refreshLocation() else locationStatus = "Location permission denied"
    }

    fun requestLocation() {
        if (hasLocationPermission(context)) {
            refreshLocation()
        } else {
            permissionLauncher.launch(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION),
            )
        }
    }

    LaunchedEffect(Unit) {
        if (hasLocationPermission(context)) refreshLocation()
    }

    Surface(modifier = Modifier.fillMaxSize(), color = GameOnColors.Background) {
        Box(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 120.dp),
            ) {
                item { TopBar() }
                item { LocationRow(placeName ?: locationStatus, onClick = ::requestLocation) }
                item { Headline() }
                item { SearchBar() }
                item { QuickBooking() }
                item { TopPicks() }
            }
            BottomNav(
                selected = selectedNav,
                onSelect = { selectedNav = it },
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }
}

@Composable
private fun TopBar() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(
                painter = painterResource(R.drawable.gameon_pin),
                contentDescription = "GameOn logo",
                modifier = Modifier.height(44.dp),
            )
            Column(modifier = Modifier.padding(start = 10.dp)) {
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = GameOnColors.Navy)) { append("Game") }
                        withStyle(SpanStyle(color = GameOnColors.LogoGreen)) { append("On") }
                    },
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 24.sp,
                    lineHeight = 26.sp,
                )
                Text(
                    "GROUND BOOKING & BEYOND",
                    color = GameOnColors.Ink,
                    fontSize = 7.sp,
                    letterSpacing = 1.sp,
                )
            }
        }
        Box {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(GameOnColors.Surface)
                    .border(1.dp, GameOnColors.Border, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Outlined.Person, contentDescription = "Account", tint = GameOnColors.Ink)
            }
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(GameOnColors.Accent),
            )
        }
    }
}

@Composable
private fun LocationRow(label: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(GameOnColors.Lime),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Outlined.LocationOn, contentDescription = null, tint = GameOnColors.Forest)
        }
        Column(modifier = Modifier.padding(start = 12.dp)) {
            Text("YOUR LOCATION", color = GameOnColors.Muted, fontSize = 10.sp, letterSpacing = 1.sp)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    label,
                    color = GameOnColors.Ink,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                )
                Icon(
                    Icons.Filled.ChevronRight,
                    contentDescription = "Change location",
                    modifier = Modifier.size(18.dp),
                    tint = GameOnColors.Ink,
                )
            }
        }
    }
}

@Composable
private fun Headline() {
    Text(
        text = buildAnnotatedString {
            withStyle(SpanStyle(color = GameOnColors.Forest)) { append("Find your field.\n") }
            withStyle(SpanStyle(color = GameOnColors.Green)) { append("Own the game.") }
        },
        modifier = Modifier.padding(top = 8.dp, bottom = 20.dp),
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Black,
        fontSize = 32.sp,
        lineHeight = 36.sp,
    )
}

@Composable
private fun SearchBar() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(GameOnColors.Surface)
            .border(1.dp, GameOnColors.Border, RoundedCornerShape(16.dp))
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Outlined.Search, contentDescription = null, tint = GameOnColors.Muted)
        Text(
            "Search turfs or areas",
            modifier = Modifier
                .weight(1f)
                .padding(start = 12.dp),
            color = GameOnColors.Muted,
            fontSize = 14.sp,
        )
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(GameOnColors.Forest)
                .clickable { }
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Sport", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Icon(
                Icons.Filled.KeyboardArrowDown,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = Color.White,
            )
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(text, color = GameOnColors.Muted, fontSize = 10.sp, letterSpacing = 1.sp, fontWeight = FontWeight.Medium)
}

@Composable
private fun QuickBooking() {
    var selectedDay by remember { mutableIntStateOf(0) }
    var selectedSlot by remember { mutableIntStateOf(1) }

    Column(modifier = Modifier.padding(top = 28.dp)) {
        SectionLabel("QUICK BOOKING")
        Text(
            "When do you want to play?",
            modifier = Modifier.padding(top = 6.dp, bottom = 12.dp),
            color = GameOnColors.Ink,
            fontWeight = FontWeight.SemiBold,
            fontSize = 18.sp,
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            days.forEachIndexed { index, day ->
                val selected = index == selectedDay
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .height(66.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (selected) GameOnColors.Forest else GameOnColors.Surface)
                        .border(
                            BorderStroke(1.dp, if (selected) GameOnColors.Forest else GameOnColors.Border),
                            RoundedCornerShape(16.dp),
                        )
                        .clickable { selectedDay = index },
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        day.label,
                        color = if (selected) Color.White else GameOnColors.Muted,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                    )
                    Text(
                        day.date,
                        color = if (selected) Color.White else GameOnColors.Muted,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
        LazyRow(modifier = Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(timeSlots.size) { index ->
                val selected = index == selectedSlot
                Text(
                    timeSlots[index],
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (selected) GameOnColors.Lime else GameOnColors.Surface)
                        .border(
                            1.dp,
                            if (selected) GameOnColors.Green else GameOnColors.Border,
                            RoundedCornerShape(50),
                        )
                        .clickable { selectedSlot = index }
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    color = if (selected) GameOnColors.Forest else GameOnColors.Muted,
                    fontSize = 12.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                )
            }
        }
    }
}

@Composable
private fun TopPicks() {
    Column(modifier = Modifier.padding(top = 28.dp)) {
        SectionLabel("TOP PICKS NEARBY")
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                "Ready for kickoff",
                color = GameOnColors.Ink,
                fontWeight = FontWeight.SemiBold,
                fontSize = 18.sp,
            )
            Text(
                "See all",
                modifier = Modifier.clickable { },
                color = GameOnColors.Green,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
            )
        }
        TurfCard()
    }
}

// Gradient stands in for the turf photo until real images are available.
@Composable
private fun TurfCard() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(180.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.verticalGradient(listOf(Color(0xFFF4A261), Color(0xFF7FA37A), Color(0xFF2F6B45))),
            ),
    ) {
        Text(
            "POPULAR",
            modifier = Modifier
                .padding(12.dp)
                .clip(RoundedCornerShape(50))
                .background(Color.White)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            color = GameOnColors.Ink,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp,
        )
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(12.dp)
                .size(36.dp)
                .clip(CircleShape)
                .background(Color.White),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Outlined.FavoriteBorder,
                contentDescription = "Save turf",
                modifier = Modifier.size(18.dp),
                tint = GameOnColors.Ink,
            )
        }
    }
}

@Composable
private fun BottomNav(selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(GameOnColors.Surface)
            .border(1.dp, GameOnColors.Border)
            .navigationBarsPadding()
            .padding(top = 10.dp, bottom = 14.dp),
        horizontalArrangement = Arrangement.SpaceAround,
    ) {
        navItems.forEachIndexed { index, item ->
            val isSelected = index == selected
            val tint = if (isSelected) GameOnColors.Green else GameOnColors.Muted
            Column(
                modifier = Modifier
                    .width(72.dp)
                    .clickable { onSelect(index) },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(if (isSelected) item.selectedIcon else item.icon, contentDescription = item.label, tint = tint)
                Text(
                    item.label,
                    color = tint,
                    fontSize = 10.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                )
            }
        }
    }
}
