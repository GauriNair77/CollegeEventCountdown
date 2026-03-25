package com.example.cef

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

// Neomorphic Color Palette
object NeomorphicColors {
    val LightBg = Color(0xFFF5F7FA)
    val LightSurface = Color(0xFFFFFFFF)
    val LightShadowDark = Color(0xFFCED4DC)
    val LightShadowLight = Color(0xFFFFFFFF)
    val LightText = Color(0xFF2C3E50)
    val LightTextSecondary = Color(0xFF7F8C8D)
    val LightAccent = Color(0xFF6C5CE7)

    val DarkBg = Color(0xFF1A1F2E)
    val DarkSurface = Color(0xFF252D3D)
    val DarkShadowDark = Color(0xFF0F1419)
    val DarkShadowLight = Color(0xFF3A4556)
    val DarkText = Color(0xFFE8EEF5)
    val DarkTextSecondary = Color(0xFFA8B3C1)
    val DarkAccent = Color(0xFF8B7FFF)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CountdownApp(viewModel: CountdownViewModel = viewModel()) {
    val uiState = viewModel.uiState
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var showDialog by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<String?>(null) }
    val systemDarkMode = isSystemInDarkTheme()
    var isDarkMode by remember { mutableStateOf(systemDarkMode) }

    val requestPermission = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) {
            scope.launch {
                snackbarHostState.showSnackbar("Notifications are off. Countdown service may be hidden.")
            }
        }
    }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                requestPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    val bgColor = if (isDarkMode) NeomorphicColors.DarkBg else NeomorphicColors.LightBg
    val textColor = if (isDarkMode) NeomorphicColors.DarkText else NeomorphicColors.LightText

    val nextEvent = uiState.events.firstOrNull { it.startAtMillis > uiState.nowMillis }
    val filteredEvents = uiState.events.filter { event ->
        val matchesSearch = event.title.contains(searchQuery, ignoreCase = true) ||
                event.location.contains(searchQuery, ignoreCase = true)
        val matchesCategory = selectedCategory == null || event.category == selectedCategory
        matchesSearch && matchesCategory && event.startAtMillis > uiState.nowMillis
    }.sortedBy { it.startAtMillis }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = bgColor
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("📅 College Events", fontWeight = FontWeight.Bold, color = textColor) },
                    actions = {
                        IconButton(onClick = { isDarkMode = !isDarkMode }) {
                            Icon(
                                if (isDarkMode) Icons.Default.LightMode else Icons.Default.DarkMode,
                                contentDescription = "Toggle theme",
                                tint = textColor,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = if (isDarkMode) NeomorphicColors.DarkSurface else NeomorphicColors.LightSurface
                    )
                )
            },
            floatingActionButton = {
                NeomorphicFAB(
                    onClick = { showDialog = true },
                    isDarkMode = isDarkMode
                )
            },
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            containerColor = bgColor
        ) { innerPadding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                        NeomorphicSearchBar(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            isDarkMode = isDarkMode
                        )
                        
                        Spacer(modifier = Modifier.height(12.dp))
                        
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            NeomorphicFilterChip(
                                label = "All",
                                selected = selectedCategory == null,
                                onClick = { selectedCategory = null },
                                isDarkMode = isDarkMode
                            )
                            listOf("Exam", "Fest", "Seminar", "Meeting", "Other").forEach { category ->
                                NeomorphicFilterChip(
                                    label = category,
                                    selected = selectedCategory == category,
                                    onClick = { selectedCategory = if (selectedCategory == category) null else category },
                                    isDarkMode = isDarkMode
                                )
                            }
                        }
                    }
                }

                item {
                    NextEventCard(nextEvent = nextEvent, nowMillis = uiState.nowMillis, isDarkMode = isDarkMode)
                }

                if (filteredEvents.isNotEmpty()) {
                    item {
                        Text(
                            text = "Upcoming Events (${filteredEvents.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = textColor,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                        )
                    }
                    items(filteredEvents, key = { it.id }) { event ->
                        EventRow(
                            event = event,
                            nowMillis = uiState.nowMillis,
                            onDelete = { viewModel.removeEvent(event.id) },
                            isDarkMode = isDarkMode,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                } else {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("🎉 No events found", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = textColor)
                                Text("Add your first event!", style = MaterialTheme.typography.bodyMedium, color = textColor.copy(0.6f))
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(100.dp)) }
            }

            if (showDialog) {
                AddEventDialog(
                    onDismiss = { showDialog = false },
                    onAdd = { title, location, millis, category ->
                        viewModel.addEvent(title, location, millis, category)
                        showDialog = false
                    },
                    isDarkMode = isDarkMode
                )
            }
        }
    }
}

@Composable
private fun NeomorphicFAB(
    onClick: () -> Unit,
    isDarkMode: Boolean
) {
    val bgColor = if (isDarkMode) NeomorphicColors.DarkSurface else NeomorphicColors.LightSurface
    
    Box(
        modifier = Modifier
            .size(56.dp)
            .shadow(elevation = 12.dp, shape = CircleShape)
            .clip(CircleShape)
            .background(bgColor)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(Icons.Default.Add, contentDescription = "Add event", modifier = Modifier.size(28.dp), tint = NeomorphicColors.LightAccent)
    }
}

@Composable
private fun NeomorphicSearchBar(
    value: String,
    onValueChange: (String) -> Unit,
    isDarkMode: Boolean
) {
    val bgColor = if (isDarkMode) NeomorphicColors.DarkSurface else NeomorphicColors.LightSurface
    val textColor = if (isDarkMode) NeomorphicColors.DarkText else NeomorphicColors.LightText

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier
            .fillMaxWidth()
            .shadow(elevation = 4.dp, shape = RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp)),
        label = { Text("Search events...", color = textColor.copy(0.6f)) },
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = textColor.copy(0.6f)) },
        trailingIcon = if (value.isNotEmpty()) {
            { IconButton(onClick = { onValueChange("") }) { Icon(Icons.Default.Close, contentDescription = null, tint = textColor.copy(0.6f)) } }
        } else null,
        singleLine = true,
        shape = RoundedCornerShape(16.dp)
    )
}

@Composable
private fun NeomorphicFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    isDarkMode: Boolean
) {
    val bgColor = if (isDarkMode) NeomorphicColors.DarkSurface else NeomorphicColors.LightSurface
    val textColor = if (isDarkMode) NeomorphicColors.DarkText else NeomorphicColors.LightText
    val accentColor = if (isDarkMode) NeomorphicColors.DarkAccent else NeomorphicColors.LightAccent

    Box(
        modifier = Modifier
            .shadow(
                elevation = if (selected) 6.dp else 4.dp,
                shape = RoundedCornerShape(20.dp)
            )
            .clip(RoundedCornerShape(20.dp))
            .background(
                if (selected) accentColor.copy(0.2f) else bgColor
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            color = if (selected) accentColor else textColor,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            fontSize = 13.sp
        )
    }
}

@Composable
private fun NextEventCard(nextEvent: CollegeEvent?, nowMillis: Long, isDarkMode: Boolean) {
    val pulse = rememberPulseScale()
    val shimmer = rememberShimmerEffect()
    val bgColor = if (isDarkMode) NeomorphicColors.DarkSurface else NeomorphicColors.LightSurface
    val textColor = if (isDarkMode) NeomorphicColors.DarkText else NeomorphicColors.LightText
    val accentColor = if (isDarkMode) NeomorphicColors.DarkAccent else NeomorphicColors.LightAccent

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .scale(pulse)
            .shadow(elevation = 8.dp, shape = RoundedCornerShape(24.dp)),
        colors = CardDefaults.cardColors(
            containerColor = bgColor
        ),
        shape = RoundedCornerShape(24.dp)
    ) {
        if (nextEvent == null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                accentColor.copy(0.3f),
                                accentColor.copy(0.1f)
                            )
                        )
                    )
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("🎯 No Upcoming Events", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = textColor)
                    Text("Tap + to add your next event", color = textColor.copy(0.7f))
                }
            }
            return@Card
        }

        val remaining = (nextEvent.startAtMillis - nowMillis).coerceAtLeast(0)
        val totalWindow = TimeUnit.DAYS.toMillis(3)
        val progress = 1f - (remaining / totalWindow.toFloat()).coerceIn(0f, 1f)

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            accentColor.copy(0.15f + shimmer * 0.05f),
                            accentColor.copy(0.05f + shimmer * 0.05f)
                        )
                    )
                )
        ) {
            Column(modifier = Modifier.padding(24.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Next Event 📌", style = MaterialTheme.typography.labelLarge, color = textColor.copy(0.7f))
                        Text(
                            nextEvent.title,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = textColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    CategoryBadge(nextEvent.category)
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text("📍 ${nextEvent.location}", color = textColor.copy(0.8f), style = MaterialTheme.typography.bodySmall)

                Spacer(modifier = Modifier.height(16.dp))

                CountdownTickerEnhanced(remainingMillis = remaining, isDarkMode = isDarkMode)

                Spacer(modifier = Modifier.height(16.dp))

                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Time Progress", color = textColor.copy(0.7f), style = MaterialTheme.typography.labelSmall)
                        Text("${(progress * 100).toInt()}%", color = accentColor, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(12.dp)
                            .background(textColor.copy(alpha = 0.1f), RoundedCornerShape(8.dp))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progress)
                                .height(12.dp)
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(accentColor, accentColor.copy(0.7f))
                                    ),
                                    RoundedCornerShape(8.dp)
                                )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryBadge(category: String) {
    val (bgColor, textColor) = when (category) {
        "Exam" -> Pair(Color(0xFFFF6B6B), Color.White)
        "Fest" -> Pair(Color(0xFF51CF66), Color.White)
        "Seminar" -> Pair(Color(0xFF4ECDC4), Color.White)
        "Meeting" -> Pair(Color(0xFFFFD93D), Color.Black)
        else -> Pair(Color(0xFF95E1D3), Color.Black)
    }

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(bgColor)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(category, color = textColor, fontWeight = FontWeight.Bold, fontSize = 11.sp)
    }
}

@Composable
private fun CountdownTickerEnhanced(remainingMillis: Long, isDarkMode: Boolean) {
    val days = TimeUnit.MILLISECONDS.toDays(remainingMillis)
    val hours = TimeUnit.MILLISECONDS.toHours(remainingMillis) % 24
    val minutes = TimeUnit.MILLISECONDS.toMinutes(remainingMillis) % 60
    val seconds = TimeUnit.MILLISECONDS.toSeconds(remainingMillis) % 60

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        EnhancedTimeChip(label = "Days", value = days, icon = "📅", modifier = Modifier.weight(1f), isDarkMode = isDarkMode)
        EnhancedTimeChip(label = "Hours", value = hours, icon = "⏰", modifier = Modifier.weight(1f), isDarkMode = isDarkMode)
        EnhancedTimeChip(label = "Mins", value = minutes, icon = "⏱", modifier = Modifier.weight(1f), isDarkMode = isDarkMode)
        EnhancedTimeChip(label = "Secs", value = seconds, icon = "⚡", modifier = Modifier.weight(1f), isDarkMode = isDarkMode)
    }
}

@Composable
private fun EnhancedTimeChip(
    label: String,
    value: Long,
    icon: String,
    modifier: Modifier = Modifier,
    isDarkMode: Boolean = false
) {
    val bgColor = if (isDarkMode) NeomorphicColors.DarkSurface else NeomorphicColors.LightSurface
    val accentColor = if (isDarkMode) NeomorphicColors.DarkAccent else NeomorphicColors.LightAccent

    Card(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .shadow(elevation = 4.dp, shape = RoundedCornerShape(12.dp)),
        colors = CardDefaults.cardColors(
            containerColor = accentColor.copy(alpha = 0.15f)
        )
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(icon, fontSize = 20.sp)
            AnimatedContent(
                targetState = value,
                transitionSpec = { (scaleIn() + fadeIn()) togetherWith (scaleOut() + fadeOut()) },
                label = "count-$label"
            ) { current ->
                Text(
                    current.toString().padStart(2, '0'),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = accentColor
                )
            }
            Text(label, style = MaterialTheme.typography.labelSmall, color = accentColor.copy(0.7f))
        }
    }
}

@Composable
private fun EventRow(
    event: CollegeEvent,
    nowMillis: Long,
    onDelete: () -> Unit,
    isDarkMode: Boolean = false,
    modifier: Modifier = Modifier
) {
    val timeText = if (event.startAtMillis > nowMillis) {
        val remaining = event.startAtMillis - nowMillis
        val hours = TimeUnit.MILLISECONDS.toHours(remaining)
        val minutes = TimeUnit.MILLISECONDS.toMinutes(remaining) % 60
        "$hours h $minutes m left"
    } else {
        "Started"
    }

    val urgency = when {
        event.startAtMillis - nowMillis < TimeUnit.HOURS.toMillis(1) -> 0.95f
        event.startAtMillis - nowMillis < TimeUnit.HOURS.toMillis(6) -> 0.7f
        else -> 0.5f
    }

    val bgColor = if (isDarkMode) NeomorphicColors.DarkSurface else NeomorphicColors.LightSurface
    val textColor = if (isDarkMode) NeomorphicColors.DarkText else NeomorphicColors.LightText

    Card(
        modifier = modifier
            .fillMaxWidth()
            .shadow(elevation = 4.dp, shape = RoundedCornerShape(16.dp)),
        colors = CardDefaults.cardColors(
            containerColor = bgColor
        ),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        getUrgencyColor(urgency).copy(alpha = 0.08f)
                    )
                )
            )
            .padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            event.title,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 16.sp,
                            color = textColor,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        CategoryBadge(event.category)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("📍 ${event.location}", style = MaterialTheme.typography.bodySmall, color = textColor.copy(0.6f))
                    Text(formatDate(event.startAtMillis), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium, color = textColor.copy(0.7f))
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        timeText,
                        style = MaterialTheme.typography.labelMedium,
                        color = getUrgencyColor(urgency),
                        fontWeight = FontWeight.Bold
                    )
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete event", tint = Color.Red.copy(alpha = 0.7f))
                }
            }
        }
    }
}

private fun getUrgencyColor(urgency: Float): Color {
    return when {
        urgency > 0.9f -> Color(0xFFFF6B6B)
        urgency > 0.6f -> Color(0xFFFFD93D)
        else -> Color(0xFF51CF66)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddEventDialog(
    onDismiss: () -> Unit,
    onAdd: (String, String, Long, String) -> Unit,
    isDarkMode: Boolean = false
) {
    var title by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("Other") }
    var error by remember { mutableStateOf<String?>(null) }
    
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var selectedDate by remember { mutableStateOf<Long?>(null) }
    var selectedHour by remember { mutableStateOf(12) }
    var selectedMinute by remember { mutableStateOf(0) }

    val datePickerState = rememberDatePickerState(initialSelectedDateMillis = System.currentTimeMillis())
    val timePickerState = rememberTimePickerState(initialHour = 12, initialMinute = 0)

    val bgColor = if (isDarkMode) NeomorphicColors.DarkSurface else NeomorphicColors.LightSurface
    val textColor = if (isDarkMode) NeomorphicColors.DarkText else NeomorphicColors.LightText

    if (showDatePicker) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showDatePicker = false },
            title = { Text("Select Date", color = textColor) },
            text = {
                DatePicker(state = datePickerState)
            },
            confirmButton = {
                Button(onClick = {
                    selectedDate = datePickerState.selectedDateMillis
                    showDatePicker = false
                    showTimePicker = true
                }) {
                    Text("Next")
                }
            },
            dismissButton = {
                Button(onClick = { showDatePicker = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showTimePicker) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("Select Time", color = textColor) },
            text = {
                TimePicker(state = timePickerState)
            },
            confirmButton = {
                Button(onClick = {
                    selectedHour = timePickerState.hour
                    selectedMinute = timePickerState.minute
                    showTimePicker = false
                }) {
                    Text("Confirm")
                }
            },
            dismissButton = {
                Button(onClick = { showTimePicker = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add New Event 🎯", fontWeight = FontWeight.Bold, color = textColor) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Event Title") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = location,
                    onValueChange = { location = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Location") },
                    singleLine = true
                )

                Column {
                    Text("Date & Time:", fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = textColor)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NeomorphicDateTimeButton(
                            text = if (selectedDate != null) formatDateShort(selectedDate!!) else "Select Date",
                            onClick = { showDatePicker = true },
                            isDarkMode = isDarkMode,
                            modifier = Modifier.weight(1f)
                        )
                        NeomorphicDateTimeButton(
                            text = if (selectedDate != null) String.format("%02d:%02d", selectedHour, selectedMinute) else "Select Time",
                            onClick = { if (selectedDate != null) showTimePicker = true },
                            isDarkMode = isDarkMode,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Text("Category:", fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = textColor)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("Exam", "Fest", "Seminar", "Meeting", "Other").forEach { category ->
                        NeomorphicFilterChip(
                            label = category,
                            selected = selectedCategory == category,
                            onClick = { selectedCategory = category },
                            isDarkMode = isDarkMode
                        )
                    }
                }
                error?.let { Text(it, color = Color.Red, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (title.isBlank()) {
                    error = "Please enter event title"
                    return@Button
                }
                if (selectedDate == null) {
                    error = "Please select date"
                    return@Button
                }
                val calendar = Calendar.getInstance()
                calendar.timeInMillis = selectedDate!!
                calendar.set(Calendar.HOUR_OF_DAY, selectedHour)
                calendar.set(Calendar.MINUTE, selectedMinute)
                onAdd(title, location, calendar.timeInMillis, selectedCategory)
            }) {
                Text("Add Event")
            }
        },
        dismissButton = {
            Button(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun NeomorphicDateTimeButton(
    text: String,
    onClick: () -> Unit,
    isDarkMode: Boolean,
    modifier: Modifier = Modifier
) {
    val bgColor = if (isDarkMode) NeomorphicColors.DarkSurface else NeomorphicColors.LightSurface
    val textColor = if (isDarkMode) NeomorphicColors.DarkText else NeomorphicColors.LightText
    val accentColor = if (isDarkMode) NeomorphicColors.DarkAccent else NeomorphicColors.LightAccent

    Box(
        modifier = modifier
            .shadow(elevation = 4.dp, shape = RoundedCornerShape(12.dp))
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .clickable(onClick = onClick)
            .padding(12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text,
            color = accentColor,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun rememberPulseScale(): Float {
    val transition = rememberInfiniteTransition(label = "pulse")
    return transition.animateFloat(
        initialValue = 1f,
        targetValue = 1.02f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseValue"
    ).value
}

@Composable
private fun rememberShimmerEffect(): Float {
    val transition = rememberInfiniteTransition(label = "shimmer")
    return transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2000),
            repeatMode = RepeatMode.Reverse
        ),
        label = "shimmerValue"
    ).value
}

private fun formatDate(millis: Long): String {
    val formatter = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
    return formatter.format(Date(millis))
}

private fun formatDateShort(millis: Long): String {
    val formatter = SimpleDateFormat("dd MMM", Locale.getDefault())
    return formatter.format(Date(millis))
}


