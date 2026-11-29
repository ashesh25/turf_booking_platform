package com.gameon.app.ui

import android.Manifest
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import com.gameon.app.R
import com.gameon.app.location.fetchCurrentPlace
import com.gameon.app.location.hasLocationPermission
import com.gameon.app.turf.BookingNotifier
import com.gameon.app.turf.BookingViewModel
import com.gameon.app.turf.Turf
import com.gameon.app.turf.TurfViewModel
import com.gameon.app.turf.UserViewModel
import com.google.firebase.auth.FirebaseAuth
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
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
import androidx.compose.foundation.lazy.items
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
fun HomeScreen(onSignOut: () -> Unit, turfViewModel: TurfViewModel = viewModel()) {
    val userViewModel: UserViewModel = viewModel(key = FirebaseAuth.getInstance().currentUser?.uid)
    val userState by userViewModel.state.collectAsState()
    val bookingViewModel: BookingViewModel = viewModel(key = "bookings_" + FirebaseAuth.getInstance().currentUser?.uid)
    val myBookings by bookingViewModel.bookings.collectAsState()
    var selectedNav by remember { mutableIntStateOf(0) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var placeName by remember { mutableStateOf<String?>(null) }
    var userCoords by remember { mutableStateOf<Pair<Double, Double>?>(null) }
    var locationStatus by remember {
        mutableStateOf(if (hasLocationPermission(context)) "Detecting location…" else "Tap to enable location")
    }
    val turfState by turfViewModel.state.collectAsState()
    var searchText by rememberSaveable { mutableStateOf("") }
    var sportFilter by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedTurfId by rememberSaveable { mutableStateOf<String?>(null) }

    fun refreshLocation() {
        locationStatus = "Detecting location…"
        scope.launch {
            val place = fetchCurrentPlace(context)
            placeName = place?.name
            userCoords = place?.let { it.latitude to it.longitude }
            if (place?.name == null) locationStatus = "Location unavailable. Tap to retry"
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

    val notificationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }

    LaunchedEffect(Unit) {
        if (android.os.Build.VERSION.SDK_INT >= 33) notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        bookingViewModel.events.collect { message ->
            BookingNotifier.show(context, message)
            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
        }
    }

    LaunchedEffect(Unit) {
        if (hasLocationPermission(context)) refreshLocation()
    }

    fun distanceOf(turf: Turf): Double? = userCoords?.let { turf.distanceKmFrom(it.first, it.second) }

    val visibleTurfs = remember(turfState.turfs, searchText, sportFilter, userCoords) {
        turfState.turfs
            .filter { turf ->
                val q = searchText.trim()
                (q.isEmpty() || turf.name.contains(q, true) || turf.city.contains(q, true) || turf.address.contains(q, true)) &&
                    (sportFilter == null || turf.sports.contains(sportFilter))
            }
            .sortedBy { distanceOf(it) ?: Double.MAX_VALUE }
    }

    val selectedTurf = turfState.turfs.firstOrNull { it.id == selectedTurfId }
    if (selectedTurf != null) {
        TurfDetailScreen(
            selectedTurf,
            distanceOf(selectedTurf),
            isFavorite = selectedTurf.id in userState.favorites,
            onToggleFavorite = { userViewModel.toggleFavorite(selectedTurf.id) },
            bookingViewModel = bookingViewModel,
            onViewBookings = { selectedTurfId = null; selectedNav = 1 },
            onBack = { selectedTurfId = null },
        )
        return
    }

    val sportOptions = remember(turfState.turfs) { turfState.turfs.flatMap { it.sports }.distinct().sorted() }

    Surface(modifier = Modifier.fillMaxSize(), color = GameOnColors.Background) {
        Box(modifier = Modifier.fillMaxSize()) {
            when (selectedNav) {
                1 -> BookingsScreen(myBookings, bookingViewModel)
                2 -> SavedScreen(
                    turfs = turfState.turfs.filter { it.id in userState.favorites },
                    distanceOf = ::distanceOf,
                    onOpen = { selectedTurfId = it.id },
                    onToggleFavorite = { userViewModel.toggleFavorite(it.id) },
                )
                3 -> ProfileScreen(
                    user = userState,
                    bookingsCount = myBookings.count { it.status == "confirmed" },
                    onUpdateName = userViewModel::updateName,
                    onSignOut = onSignOut,
                )
                else -> LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 120.dp),
            ) {
                item { TopBar(onProfile = { selectedNav = 3 }) }
                item { LocationRow(placeName ?: locationStatus, onClick = ::requestLocation) }
                item { Headline() }
                item {
                    SearchBar(
                        text = searchText,
                        onTextChange = { searchText = it },
                        sport = sportFilter,
                        sportOptions = sportOptions,
                        onSportChange = { sportFilter = it },
                    )
                }
                item { QuickBooking() }
                item { TopPicksHeader() }
                when {
                    turfState.loading -> item { StatusText("Loading turfs…") }
                    turfState.error != null -> item { StatusText(turfState.error!!) }
                    visibleTurfs.isEmpty() -> item {
                        StatusText(
                            if (turfState.turfs.isEmpty()) "No turfs listed yet. Check back soon!"
                            else "No turfs match your search.",
                        )
                    }
                    else -> items(visibleTurfs, key = { it.id }) { turf ->
                        TurfCard(
                            turf,
                            distanceOf(turf),
                            isFavorite = turf.id in userState.favorites,
                            onToggleFavorite = { userViewModel.toggleFavorite(turf.id) },
                        ) { selectedTurfId = turf.id }
                    }
                }
            }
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
private fun TopBar(onProfile: () -> Unit) {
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
                    .border(1.dp, GameOnColors.Border, CircleShape)
                    .clickable(onClick = onProfile),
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
private fun SearchBar(
    text: String,
    onTextChange: (String) -> Unit,
    sport: String?,
    sportOptions: List<String>,
    onSportChange: (String?) -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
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
        Box(
            modifier = Modifier
                .weight(1f)
                .padding(start = 12.dp),
        ) {
            if (text.isEmpty()) {
                Text("Search turfs or areas", color = GameOnColors.Muted, fontSize = 14.sp)
            }
            BasicTextField(
                value = text,
                onValueChange = onTextChange,
                singleLine = true,
                textStyle = TextStyle(color = GameOnColors.Ink, fontSize = 14.sp),
                cursorBrush = SolidColor(GameOnColors.Green),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Box {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(GameOnColors.Forest)
                    .clickable { menuOpen = true }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(sport ?: "Sport", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Icon(
                    Icons.Filled.KeyboardArrowDown,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = Color.White,
                )
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                DropdownMenuItem(text = { Text("All sports") }, onClick = { onSportChange(null); menuOpen = false })
                sportOptions.forEach { option ->
                    DropdownMenuItem(text = { Text(option) }, onClick = { onSportChange(option); menuOpen = false })
                }
            }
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
private fun TopPicksHeader() {
    Column(modifier = Modifier.padding(top = 28.dp)) {
        SectionLabel("TOP PICKS NEARBY")
        Text(
            "Ready for kickoff",
            modifier = Modifier.padding(top = 6.dp, bottom = 12.dp),
            color = GameOnColors.Ink,
            fontWeight = FontWeight.SemiBold,
            fontSize = 18.sp,
        )
    }
}

@Composable
private fun StatusText(text: String) {
    Text(text, modifier = Modifier.padding(vertical = 24.dp), color = GameOnColors.Muted, fontSize = 14.sp)
}

@Composable
private fun TurfCard(
    turf: Turf,
    distanceKm: Double?,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .padding(bottom = 16.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(GameOnColors.Surface)
            .border(1.dp, GameOnColors.Border, RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
    ) {
        Box(modifier = Modifier.fillMaxWidth().height(180.dp)) {
            if (turf.photos.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize().background(turfPlaceholderBrush))
            } else {
                AsyncImage(
                    model = turf.photos.first(),
                    contentDescription = turf.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            if (distanceKm != null) {
                Text(
                    "%.1f KM".format(distanceKm),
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
            }
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp)
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .clickable(onClick = onToggleFavorite),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = if (isFavorite) "Remove from saved" else "Save turf",
                    modifier = Modifier.size(18.dp),
                    tint = if (isFavorite) GameOnColors.Accent else GameOnColors.Ink,
                )
            }
        }
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    turf.name,
                    modifier = Modifier.weight(1f),
                    color = GameOnColors.Ink,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                )
                Text("₹${turf.pricePerHour}/hr", color = GameOnColors.Green, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
            Text(
                listOf(turf.address, turf.city).filter { it.isNotBlank() }.joinToString(", "),
                color = GameOnColors.Muted,
                fontSize = 12.sp,
            )
            if (turf.sports.isNotEmpty()) {
                Text(turf.sports.joinToString(" · "), color = GameOnColors.Forest, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            }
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
