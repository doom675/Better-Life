package com.example.ui.screens.life

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.local.entity.PrayerLogEntity
import com.example.data.local.entity.PrayerName
import com.example.data.prefs.UserPreferences
import com.example.service.StudyTimerService
import com.example.ui.components.BetterLifeCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.MonoTextStyle
import com.example.util.DateUtils
import com.example.util.PrayerTimeHelper
import kotlinx.coroutines.delay

@Composable
fun PrayersTab(
    preferences: UserPreferences,
    prayerLogs: List<PrayerLogEntity>,
    todayCompleted: Set<String>,
    onTogglePrayer: (PrayerName, Boolean) -> Unit,
    onSetMethod: (String) -> Unit,
    onSetMadhab: (String) -> Unit,
    onSetLocation: (Boolean, String, Double, Double) -> Unit,
    onSetNotifications: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var showCityDialog by remember { mutableStateOf(false) }
    var showMethodDialog by remember { mutableStateOf(false) }
    var historyMonthly by remember { mutableStateOf(false) }
    var locationMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(1000L)
            nowMillis = System.currentTimeMillis()
        }
    }

    val prayers = remember(preferences.prayerLatitude, preferences.prayerLongitude, preferences.prayerMethod, preferences.prayerMadhab, nowMillis / 60_000L) {
        PrayerTimeHelper.calculateForDate(preferences)
    }
    val nextPrayer = remember(preferences.prayerLatitude, preferences.prayerLongitude, preferences.prayerMethod, preferences.prayerMadhab, nowMillis / 1000L) {
        PrayerTimeHelper.findNextPrayer(preferences, nowMillis)
    }

    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        onSetNotifications(granted)
    }

    val locationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val loc = getLastKnownCoarseLocation(context)
            if (loc != null) {
                onSetLocation(true, "Device location", loc.first, loc.second)
                locationMessage = "Updated to device location"
            } else {
                locationMessage = "Location unavailable — choose a city manually"
            }
        } else {
            locationMessage = "Location permission denied — choose a city manually"
        }
    }

    val todayKey = remember { DateUtils.todayDateKey() }
    val historyDays = remember(historyMonthly, todayKey) {
        val count = if (historyMonthly) 30 else 7
        ((count - 1) downTo 0).map { DateUtils.addDaysToDateKey(todayKey, -it) }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Next prayer hero card
        item {
            BetterLifeCard(containerColor = MaterialTheme.colorScheme.primaryContainer) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (nextPrayer.isTomorrow) "NEXT PRAYER (TOMORROW)" else "NEXT PRAYER",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = "${nextPrayer.prayer.displayName} · ${nextPrayer.formattedTime}",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Text(
                            text = preferences.prayerCityName,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                        )
                    }
                    StatusPill(
                        text = PrayerTimeHelper.formatCountdown(nextPrayer.timeMillis, nowMillis),
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    )
                }
            }
        }

        // Daily prayers checklist
        item {
            SectionHeader(
                title = "Today's prayers",
                trailingText = "${todayCompleted.size}/5 done",
            )
        }
        items(prayers, key = { it.prayer.name }) { entry ->
            val isDone = entry.prayer.name in todayCompleted
            val isNext = entry.prayer == nextPrayer.prayer && !nextPrayer.isTomorrow
            BetterLifeCard(
                onClick = { onTogglePrayer(entry.prayer, isDone) },
                containerColor = if (isNext) {
                    MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                } else {
                    MaterialTheme.colorScheme.surface
                },
                modifier = Modifier.testTag("prayer_row_${entry.prayer.name.lowercase()}"),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = if (isDone) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = if (isDone) "Completed" else "Mark completed",
                        tint = if (isDone) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(26.dp),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = entry.prayer.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = entry.formattedTime,
                        style = MonoTextStyle.copy(
                            fontSize = MaterialTheme.typography.titleSmall.fontSize,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isNext) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        ),
                    )
                }
            }
        }

        // Controls card
        item {
            BetterLifeCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Prayer notifications", style = MaterialTheme.typography.titleSmall)
                    }
                    Switch(
                        checked = preferences.prayerNotificationsEnabled,
                        onCheckedChange = { checked ->
                            if (checked && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                !StudyTimerService.hasNotificationPermission(context)
                            ) {
                                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                onSetNotifications(checked)
                            }
                        },
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = { showCityDialog = true }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("City", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = {
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.ACCESS_COARSE_LOCATION,
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) {
                                val loc = getLastKnownCoarseLocation(context)
                                if (loc != null) {
                                    onSetLocation(true, "Device location", loc.first, loc.second)
                                    locationMessage = "Updated to device location"
                                } else {
                                    locationMessage = "No cached location — pick a city"
                                }
                            } else {
                                locationLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                            }
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("GPS", maxLines = 1)
                    }
                    IconButton(onClick = { showMethodDialog = true }) {
                        Icon(Icons.Rounded.Tune, contentDescription = "Calculation method & madhab")
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "${PrayerTimeHelper.methodLabel(preferences.prayerMethod)} · ${preferences.prayerMadhab.lowercase().replaceFirstChar { it.uppercase() }} Asr",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                locationMessage?.let { msg ->
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(msg, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }
            }
        }

        // Weekly / Monthly history
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Prayer history", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = !historyMonthly, onClick = { historyMonthly = false }, label = { Text("Week") })
                    FilterChip(selected = historyMonthly, onClick = { historyMonthly = true }, label = { Text("Month") })
                }
            }
        }
        item {
            BetterLifeCard {
                val grouped = remember(prayerLogs) { prayerLogs.groupBy { it.dateKey }.mapValues { it.value.size } }
                val totalLogged = historyDays.sumOf { grouped[it] ?: 0 }
                val maxPossible = historyDays.size * 5
                Text(
                    text = "$totalLogged / $maxPossible prayers completed",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(10.dp))
                if (!historyMonthly) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        historyDays.forEach { key ->
                            val count = grouped[key] ?: 0
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                count == 5 -> MaterialTheme.colorScheme.primary
                                                count > 0 -> MaterialTheme.colorScheme.primaryContainer
                                                else -> MaterialTheme.colorScheme.surfaceContainerHigh
                                            }
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = "$count",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (count == 5) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(key.takeLast(2), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                } else {
                    val rows = historyDays.chunked(7)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        rows.forEach { week ->
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                week.forEach { key ->
                                    val count = grouped[key] ?: 0
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(26.dp)
                                            .clip(CircleShape)
                                            .background(
                                                when {
                                                    count == 5 -> MaterialTheme.colorScheme.primary
                                                    count >= 3 -> MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                                                    count > 0 -> MaterialTheme.colorScheme.primaryContainer
                                                    else -> MaterialTheme.colorScheme.surfaceContainerHigh
                                                }
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = "$count",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (count >= 3) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                repeat(7 - week.size) { Spacer(modifier = Modifier.weight(1f)) }
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    if (showCityDialog) {
        AlertDialog(
            onDismissRequest = { showCityDialog = false },
            title = { Text("Select city") },
            text = {
                LazyColumn(modifier = Modifier.height(320.dp)) {
                    items(PrayerTimeHelper.CITY_PRESETS) { city ->
                        TextButton(
                            onClick = {
                                onSetLocation(false, city.name, city.latitude, city.longitude)
                                locationMessage = null
                                showCityDialog = false
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(city.name, modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCityDialog = false }) { Text("Close") }
            },
        )
    }

    if (showMethodDialog) {
        AlertDialog(
            onDismissRequest = { showMethodDialog = false },
            title = { Text("Prayer calculation") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Asr juristic method", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = preferences.prayerMadhab.equals("HANAFI", ignoreCase = true),
                            onClick = { onSetMadhab("HANAFI") },
                            label = { Text("Hanafi") },
                        )
                        FilterChip(
                            selected = preferences.prayerMadhab.equals("SHAFI", ignoreCase = true),
                            onClick = { onSetMadhab("SHAFI") },
                            label = { Text("Shafi") },
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Calculation method", style = MaterialTheme.typography.labelMedium)
                    LazyColumn(modifier = Modifier.height(220.dp)) {
                        items(PrayerTimeHelper.METHOD_OPTIONS) { (key, label) ->
                            FilterChip(
                                selected = preferences.prayerMethod == key,
                                onClick = { onSetMethod(key) },
                                label = { Text(label, maxLines = 1) },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showMethodDialog = false }) { Text("Done") }
            },
        )
    }
}

@SuppressLint("MissingPermission")
private fun getLastKnownCoarseLocation(context: Context): Pair<Double, Double>? {
    return runCatching {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val loc = lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
            ?: lm.getLastKnownLocation(LocationManager.PASSIVE_PROVIDER)
            ?: lm.getLastKnownLocation(LocationManager.GPS_PROVIDER)
        loc?.let { it.latitude to it.longitude }
    }.getOrNull()
}
