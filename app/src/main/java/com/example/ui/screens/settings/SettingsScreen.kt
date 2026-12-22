package com.example.ui.screens.settings

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.prefs.ThemeMode
import com.example.data.prefs.UserPreferences
import com.example.service.StudyTimerService
import com.example.ui.components.BetterLifeCard
import com.example.ui.components.IconBadge
import com.example.ui.components.SectionHeader
import com.example.ui.theme.LocalBetterLifeColors
import com.example.util.PrayerTimeHelper

@Composable
fun SettingsScreen(
    preferences: UserPreferences,
    statusMessage: String?,
    onClearStatusMessage: () -> Unit,
    onSetUserName: (String) -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetWaterTarget: (Int) -> Unit,
    onSetNotificationsEnabled: (Boolean) -> Unit,
    onSetPrayerNotifications: (Boolean) -> Unit,
    onSetPrayerMethod: (String) -> Unit,
    onSetPrayerMadhab: (String) -> Unit,
    onSetPrayerLocation: (Boolean, String, Double, Double) -> Unit,
    onExportBackup: (Uri) -> Unit,
    onImportBackup: (Uri) -> Unit,
    onResetAllData: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val extraColors = LocalBetterLifeColors.current

    var nameInput by remember(preferences.userName) { mutableStateOf(preferences.userName) }
    var waterInput by remember(preferences.waterTargetMl) { mutableStateOf(preferences.waterTargetMl.toString()) }
    var savedFeedback by remember { mutableStateOf(false) }
    var showCityDialog by remember { mutableStateOf(false) }
    var showMethodDialog by remember { mutableStateOf(false) }
    var showResetDialog by remember { mutableStateOf(false) }
    var localNote by remember { mutableStateOf<String?>(null) }

    val isDark = preferences.themeMode == ThemeMode.DARK

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> if (uri != null) onExportBackup(uri) }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) onImportBackup(uri) }

    val prayerNotifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> onSetPrayerNotifications(granted) }

    val generalNotifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> onSetNotificationsEnabled(granted) }

    val locationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val loc = readLastKnownLocation(context)
            if (loc != null) {
                onSetPrayerLocation(true, "Device location", loc.first, loc.second)
                localNote = "Prayer location updated to device GPS"
            } else {
                localNote = "Location unavailable — choose a city manually"
            }
        } else {
            localNote = "Location permission denied — choose a city manually"
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.settings_title),
                        style = MaterialTheme.typography.headlineLarge,
                    )
                }
            }

            (statusMessage ?: localNote)?.let { msg ->
                item {
                    BetterLifeCard(containerColor = MaterialTheme.colorScheme.primaryContainer) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(onClick = {
                                onClearStatusMessage()
                                localNote = null
                            }) { Text("OK") }
                        }
                    }
                }
            }

            // Profile
            item { SectionHeader("Profile") }
            item {
                BetterLifeCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(
                            icon = Icons.Outlined.Person,
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            iconTint = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("Your name", style = MaterialTheme.typography.titleSmall)
                            Text("Shown in your Home greeting", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = nameInput,
                            onValueChange = { nameInput = it; savedFeedback = false },
                            label = { Text("Display name") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("settings_name_input"),
                        )
                        Button(
                            onClick = {
                                onSetUserName(nameInput)
                                savedFeedback = true
                            },
                            modifier = Modifier.testTag("settings_save_name_button"),
                        ) {
                            Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Save")
                        }
                    }
                    if (savedFeedback) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Saved locally", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }

            // Appearance
            item { SectionHeader("Appearance") }
            item {
                BetterLifeCard {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(
                            icon = if (isDark) Icons.Outlined.DarkMode else Icons.Outlined.LightMode,
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            iconTint = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Dark mode", style = MaterialTheme.typography.titleSmall)
                            Text(if (isDark) "Deep forest theme" else "Fresh green light theme", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = isDark,
                            onCheckedChange = { onSetThemeMode(if (it) ThemeMode.DARK else ThemeMode.LIGHT) },
                            modifier = Modifier.testTag("settings_dark_mode_switch"),
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FilterChip(selected = !isDark, onClick = { onSetThemeMode(ThemeMode.LIGHT) }, label = { Text("Light") })
                        FilterChip(selected = isDark, onClick = { onSetThemeMode(ThemeMode.DARK) }, label = { Text("Dark") })
                    }
                }
            }

            // Notifications
            item { SectionHeader("Notifications") }
            item {
                BetterLifeCard {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(
                            icon = Icons.Rounded.NotificationsActive,
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Reminders & alerts", style = MaterialTheme.typography.titleSmall)
                            Text("Study & Planner notifications", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = preferences.notificationsEnabled,
                            onCheckedChange = { checked ->
                                if (checked && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    !StudyTimerService.hasNotificationPermission(context)
                                ) {
                                    generalNotifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    onSetNotificationsEnabled(checked)
                                }
                            },
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("Prayer notifications", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        Switch(
                            checked = preferences.prayerNotificationsEnabled,
                            onCheckedChange = { checked ->
                                if (checked && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    !StudyTimerService.hasNotificationPermission(context)
                                ) {
                                    prayerNotifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    onSetPrayerNotifications(checked)
                                }
                            },
                        )
                    }
                }
            }

            // Water target
            item { SectionHeader("Hydration") }
            item {
                BetterLifeCard {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.WaterDrop, contentDescription = null, tint = extraColors.waterAccent)
                        OutlinedTextField(
                            value = waterInput,
                            onValueChange = { waterInput = it.filter(Char::isDigit) },
                            label = { Text("Daily water target (ml)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        Button(onClick = {
                            waterInput.toIntOrNull()?.let {
                                onSetWaterTarget(it.coerceIn(500, 10000))
                                localNote = "Water target updated"
                            }
                        }) { Text("Save") }
                    }
                }
            }

            // Prayer settings
            item { SectionHeader("Prayer times") }
            item {
                BetterLifeCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(
                            icon = Icons.Rounded.Mosque,
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            iconTint = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(preferences.prayerCityName, style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "${PrayerTimeHelper.methodLabel(preferences.prayerMethod)} · ${preferences.prayerMadhab.lowercase().replaceFirstChar { it.uppercase() }} Asr",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = { showCityDialog = true }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("City")
                        }
                        OutlinedButton(
                            onClick = {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.ACCESS_COARSE_LOCATION,
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) {
                                    val loc = readLastKnownLocation(context)
                                    if (loc != null) {
                                        onSetPrayerLocation(true, "Device location", loc.first, loc.second)
                                        localNote = "Prayer location updated to device GPS"
                                    } else {
                                        localNote = "Location unavailable — choose a city"
                                    }
                                } else {
                                    locationLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                                }
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("GPS")
                        }
                        OutlinedButton(onClick = { showMethodDialog = true }, modifier = Modifier.weight(1f)) {
                            Text("Method")
                        }
                    }
                }
            }

            // Backup & Restore
            item { SectionHeader("Backup & Restore") }
            item {
                BetterLifeCard {
                    Text(
                        text = "Export all local data to a JSON file or restore from a previous backup. No cloud account needed.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { exportLauncher.launch("better_life_backup.json") },
                            modifier = Modifier.weight(1f).testTag("settings_export_backup"),
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Backup")
                        }
                        OutlinedButton(
                            onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                            modifier = Modifier.weight(1f).testTag("settings_import_backup"),
                        ) {
                            Icon(Icons.Rounded.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Restore")
                        }
                    }
                }
            }

            // Danger Zone: Reset
            item { SectionHeader("Reset data") }
            item {
                BetterLifeCard {
                    Text(
                        text = "Permanently deletes all subjects, workouts, tasks, reminders, logs, and settings from this device.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = { showResetDialog = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError,
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("settings_reset_button"),
                    ) {
                        Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Reset all data")
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(20.dp)) }
        }
    }

    if (showCityDialog) {
        AlertDialog(
            onDismissRequest = { showCityDialog = false },
            title = { Text("Select city") },
            text = {
                LazyColumn(modifier = Modifier.height(300.dp)) {
                    items(PrayerTimeHelper.CITY_PRESETS) { city ->
                        TextButton(
                            onClick = {
                                onSetPrayerLocation(false, city.name, city.latitude, city.longitude)
                                showCityDialog = false
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text(city.name, modifier = Modifier.fillMaxWidth()) }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showCityDialog = false }) { Text("Close") } },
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
                            onClick = { onSetPrayerMadhab("HANAFI") },
                            label = { Text("Hanafi") },
                        )
                        FilterChip(
                            selected = preferences.prayerMadhab.equals("SHAFI", ignoreCase = true),
                            onClick = { onSetPrayerMadhab("SHAFI") },
                            label = { Text("Shafi") },
                        )
                    }
                    Text("Method", style = MaterialTheme.typography.labelMedium)
                    LazyColumn(modifier = Modifier.height(220.dp)) {
                        items(PrayerTimeHelper.METHOD_OPTIONS) { (key, label) ->
                            FilterChip(
                                selected = preferences.prayerMethod == key,
                                onClick = { onSetPrayerMethod(key) },
                                label = { Text(label, maxLines = 1) },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showMethodDialog = false }) { Text("Done") } },
        )
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("Reset all data?") },
            text = { Text("This cannot be undone. Consider exporting a backup file first.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onResetAllData()
                        showResetDialog = false
                    },
                    modifier = Modifier.testTag("confirm_reset_all_data"),
                ) { Text("Reset", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { showResetDialog = false }) { Text("Cancel") } },
        )
    }
}

@SuppressLint("MissingPermission")
private fun readLastKnownLocation(context: Context): Pair<Double, Double>? {
    return runCatching {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val loc = lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
            ?: lm.getLastKnownLocation(LocationManager.PASSIVE_PROVIDER)
            ?: lm.getLastKnownLocation(LocationManager.GPS_PROVIDER)
        loc?.let { it.latitude to it.longitude }
    }.getOrNull()
}
