package de.asdfghasdfgh.sokuseki

import android.Manifest
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mudita.mmd.ThemeMMD
import com.mudita.mmd.components.buttons.ButtonMMD
import com.mudita.mmd.components.buttons.OutlinedButtonMMD
import com.mudita.mmd.components.lazy.LazyColumnMMD
import com.mudita.mmd.components.switcher.SwitchMMD
import com.mudita.mmd.components.text.TextMMD
import com.mudita.mmd.components.text_field.TextFieldMMD
import java.text.DateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        StatusStore.init(this)
        setContent {
            ThemeMMD {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    SokusekiRoot()
                }
            }
        }
    }
}

private enum class Route { Home, Menu, Settings, Permissions, Log, Details, About }

@Composable
private fun SokusekiRoot() {
    var route by rememberSaveable { mutableStateOf(Route.Home) }

    BackHandler(enabled = route != Route.Home) { route = Route.Home }

    when (route) {
        Route.Home -> HomeScreen(
            onMenu = { route = Route.Menu },
            onSettings = { route = Route.Settings },
            onPermissions = { route = Route.Permissions },
        )
        Route.Menu -> MenuScreen(
            onBack = { route = Route.Home },
            onSettings = { route = Route.Settings },
            onPermissions = { route = Route.Permissions },
            onLog = { route = Route.Log },
            onDetails = { route = Route.Details },
            onAbout = { route = Route.About },
        )
        Route.Settings -> SettingsScreen(
            onBack = { route = Route.Home },
            onPermissions = { route = Route.Permissions },
        )
        Route.Permissions -> PermissionsScreen(onBack = { route = Route.Home })
        Route.Log -> LogScreen(onBack = { route = Route.Home })
        Route.Details -> DetailsScreen(onBack = { route = Route.Home })
        Route.About -> AboutScreen(onBack = { route = Route.Home })
    }
}

@Composable
private fun HomeScreen(
    onMenu: () -> Unit,
    onSettings: () -> Unit,
    onPermissions: () -> Unit,
) {
    val context = LocalContext.current.applicationContext
    val status by StatusStore.state.collectAsStateWithLifecycle()
    val permissions = rememberPermissions(context)

    fun sendNow() {
        if (ConfigStore(context).load().validationError() != null) {
            onSettings()
        } else {
            TrackingService.sendNow(context)
        }
    }

    Screen(
        title = stringResource(R.string.screen_title),
        actions = {
            BarIcon(BarIcons.More, onMenu)
            if (status.running) BarIcon(BarIcons.Plus) { sendNow() }
            BarIcon(BarIcons.Settings, onSettings)
        },
    ) {
        LazyColumnMMD(
            modifier = Modifier.fillMaxSize().navigationBarsPadding(),
            contentPadding = PaddingValues(bottom = 12.dp),
            isScrollbarVisible = true,
        ) {
            item {
                MiniMap(
                    lat = status.lastFixLat,
                    lon = status.lastFixLon,
                    modifier = Modifier.fillMaxWidth().height(140.dp),
                )
            }
            item {
                ListRow(
                    stringResource(R.string.status_service),
                    stringResource(
                        if (status.running) R.string.service_running else R.string.service_stopped
                    ),
                )
            }
            item {
                ListRow(
                    stringResource(R.string.status_last_fix),
                    formatFixDetail(status.lastFixAt, status.lastFixAcc),
                )
            }
            item {
                ListRow(
                    stringResource(R.string.status_queue),
                    stringResource(R.string.status_queue_value, status.pending),
                )
            }
            item {
                ListRow(
                    title = stringResource(R.string.section_permissions),
                    detail = stringResource(
                        R.string.permissions_summary,
                        permissions.grantedCount,
                        permissions.total,
                    ),
                    onClick = onPermissions,
                )
            }
        }
    }
}

@Composable
private fun MenuScreen(
    onBack: () -> Unit,
    onSettings: () -> Unit,
    onPermissions: () -> Unit,
    onLog: () -> Unit,
    onDetails: () -> Unit,
    onAbout: () -> Unit,
) {
    val context = LocalContext.current.applicationContext
    val status by StatusStore.state.collectAsStateWithLifecycle()

    Screen(stringResource(R.string.menu_title), onBack) {
        LazyColumnMMD(
            modifier = Modifier.fillMaxSize().navigationBarsPadding(),
            contentPadding = PaddingValues(bottom = 12.dp),
            isScrollbarVisible = true,
        ) {
            item { ListRow(stringResource(R.string.settings_title), onClick = onSettings) }
            item { ListRow(stringResource(R.string.section_permissions), onClick = onPermissions) }
            item { ListRow(stringResource(R.string.menu_status_details), onClick = onDetails) }
            item { ListRow(stringResource(R.string.logs_title), onClick = onLog) }
            if (status.running) {
                item {
                    ListRow(
                        stringResource(R.string.menu_stop_service),
                        onClick = { stopTracking(context) },
                    )
                }
            }
            item { ListRow(stringResource(R.string.menu_about), onClick = onAbout) }
        }
    }
}

@Composable
private fun AboutScreen(onBack: () -> Unit) {
    Screen(stringResource(R.string.menu_about), onBack) {
        LazyColumnMMD(
            modifier = Modifier.fillMaxSize().navigationBarsPadding(),
            contentPadding = PaddingValues(bottom = 12.dp),
            isScrollbarVisible = true,
        ) {
            item { SectionTitle(stringResource(R.string.about_libraries)) }
            items(ABOUT_LIBRARIES) { (name, licence) ->
                ListRow(name, licence)
            }
            item { SectionTitle(stringResource(R.string.about_licence)) }
            item { ListRow("Sokuseki", "MIT License") }
            item {
                TextMMD(
                    text = stringResource(R.string.about_copyright),
                    fontSize = 10.sp,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
            item { SectionTitle(stringResource(R.string.about_privacy)) }
            item {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TextMMD(stringResource(R.string.about_privacy_server), fontSize = 13.sp, lineHeight = 18.sp)
                    TextMMD(stringResource(R.string.about_privacy_queue), fontSize = 13.sp, lineHeight = 18.sp)
                    TextMMD(stringResource(R.string.about_privacy_local), fontSize = 13.sp, lineHeight = 18.sp)
                    TextMMD(stringResource(R.string.about_privacy_map), fontSize = 13.sp, lineHeight = 18.sp)
                    TextMMD(stringResource(R.string.about_privacy_tracking), fontSize = 13.sp, lineHeight = 18.sp)
                    TextMMD(stringResource(R.string.about_privacy_delete), fontSize = 13.sp, lineHeight = 18.sp)
                }
            }
        }
    }
}

private val ABOUT_LIBRARIES = listOf(
    "Jetpack Compose" to "Apache License 2.0",
    "AndroidX Core, Activity, Lifecycle" to "Apache License 2.0",
    "Material 3" to "Apache License 2.0",
    "Kotlin standard library" to "Apache License 2.0",
    "kotlinx.coroutines" to "Apache License 2.0",
    "kotlinx.serialization" to "Apache License 2.0",
    "Mudita MMD" to "Apache License 2.0",
    "MapLibre Native, GeoJSON, Turf" to "BSD 2-Clause",
    "OpenStreetMap data" to "ODbL 1.0",
    "OkHttp" to "Apache License 2.0",
    "Okio" to "Apache License 2.0",
    "Gson" to "Apache License 2.0",
    "Timber" to "Apache License 2.0",
    "ListenableFuture" to "Apache License 2.0",
    "JSpecify" to "Apache License 2.0",
)

@Composable
private fun DetailsScreen(onBack: () -> Unit) {
    val status by StatusStore.state.collectAsStateWithLifecycle()
    Screen(stringResource(R.string.menu_status_details), onBack) {
        LazyColumnMMD(
            modifier = Modifier.fillMaxSize().navigationBarsPadding(),
            contentPadding = PaddingValues(bottom = 12.dp),
            isScrollbarVisible = true,
        ) {
            item {
                ListRow(
                    stringResource(R.string.status_last_sent),
                    formatTimestamp(status.lastSentAt),
                )
            }
            item {
                ListRow(
                    stringResource(R.string.status_last_http),
                    if (status.lastCode == 0) "–" else status.lastCode.toString(),
                )
            }
            if (status.lastError.isNotBlank()) {
                item {
                    ListRow(stringResource(R.string.status_error), status.lastError)
                }
            }
        }
    }
}

@Composable
private fun LogScreen(onBack: () -> Unit) {
    val status by StatusStore.state.collectAsStateWithLifecycle()
    Screen(stringResource(R.string.logs_title), onBack) {
        LazyColumnMMD(
            modifier = Modifier.fillMaxSize().navigationBarsPadding(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            isScrollbarVisible = true,
        ) {
            if (status.logs.isEmpty()) {
                item {
                    TextMMD(stringResource(R.string.log_empty), fontSize = 13.sp)
                }
            } else {
                items(status.logs) { line ->
                    TextMMD(
                        text = line,
                        fontSize = 10.sp,
                        lineHeight = 13.sp,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsScreen(onBack: () -> Unit, onPermissions: () -> Unit) {
    val context = LocalContext.current.applicationContext
    val store = remember { ConfigStore(context) }
    val initial = remember { store.load() }
    val permissions = rememberPermissions(context)
    val status by StatusStore.state.collectAsStateWithLifecycle()

    var url by remember { mutableStateOf(initial.url) }
    var user by remember { mutableStateOf(initial.user) }
    var device by remember { mutableStateOf(initial.device) }
    var tid by remember { mutableStateOf(initial.tid) }
    var password by remember { mutableStateOf(initial.password) }
    var interval by remember { mutableStateOf(initial.intervalMinutes.toString()) }
    var trustAll by remember { mutableStateOf(initial.trustAllCerts) }
    var message by remember { mutableStateOf("") }

    fun startTrackingNow() {
        startTracking(context, permissions.batteryExempt) { message = it }
    }

    val backgroundLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { startTrackingNow() }

    val switchPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val fine = result[Manifest.permission.ACCESS_FINE_LOCATION] == true || permissions.fine
        when {
            !fine -> onPermissions()
            !permissions.background ->
                backgroundLauncher.launch(arrayOf(Manifest.permission.ACCESS_BACKGROUND_LOCATION))
            else -> startTrackingNow()
        }
    }

    fun setTracking(on: Boolean) {
        if (!on) {
            stopTracking(context)
            return
        }
        val error = ConfigStore(context).load().validationError()
        if (error != null) {
            message = configErrorText(context, error)
            return
        }
        val missing = buildList {
            if (!permissions.fine) {
                add(Manifest.permission.ACCESS_FINE_LOCATION)
                add(Manifest.permission.ACCESS_COARSE_LOCATION)
            }
            if (Build.VERSION.SDK_INT >= 33 && !permissions.notifications) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        when {
            missing.isNotEmpty() -> switchPermissionLauncher.launch(missing.toTypedArray())
            !permissions.background ->
                backgroundLauncher.launch(arrayOf(Manifest.permission.ACCESS_BACKGROUND_LOCATION))
            else -> startTrackingNow()
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val fine = result[Manifest.permission.ACCESS_FINE_LOCATION] == true || permissions.fine
        if (!fine) {
            message = context.getString(R.string.message_need_location)
        } else if (!permissions.background) {
            backgroundLauncher.launch(arrayOf(Manifest.permission.ACCESS_BACKGROUND_LOCATION))
        } else {
            startTrackingNow()
        }
    }

    fun requestStart() {
        val candidate = initial.copy(
            url = url,
            user = user,
            device = device,
            tid = tid,
            password = password,
            intervalMinutes = interval.toIntOrNull() ?: TrackConfig.DEFAULT_INTERVAL_MINUTES,
            trustAllCerts = trustAll,
        )
        val error = candidate.validationError()
        if (error != null) {
            message = configErrorText(context, error)
            return
        }
        store.save(candidate)
        message = context.getString(R.string.message_saved)
        val missing = buildList {
            if (!permissions.fine) {
                add(Manifest.permission.ACCESS_FINE_LOCATION)
                add(Manifest.permission.ACCESS_COARSE_LOCATION)
            }
            if (Build.VERSION.SDK_INT >= 33 && !permissions.notifications) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        if (missing.isNotEmpty()) {
            permissionLauncher.launch(missing.toTypedArray())
        } else if (!permissions.background) {
            backgroundLauncher.launch(arrayOf(Manifest.permission.ACCESS_BACKGROUND_LOCATION))
        } else {
            startTrackingNow()
        }
    }

    Screen(stringResource(R.string.settings_title), onBack) {
        LazyColumnMMD(
            modifier = Modifier.fillMaxSize().navigationBarsPadding(),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            isScrollbarVisible = true,
        ) {
            item {
                ListRow(
                    title = stringResource(R.string.status_service),
                    detail = stringResource(
                        if (status.running) R.string.service_running else R.string.service_stopped
                    ),
                    onClick = { setTracking(!status.running) },
                ) {
                    SwitchMMD(
                        checked = status.running,
                        onCheckedChange = { setTracking(it) },
                    )
                }
            }
            item { SectionTitle(stringResource(R.string.section_connection)) }
            item {
                TextFieldMMD(
                    value = url,
                    onValueChange = { url = it },
                    label = { TextMMD(stringResource(R.string.field_webhook_url)) },
                    placeholder = { TextMMD(stringResource(R.string.hint_webhook_url)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            item {
                TextFieldMMD(
                    value = user,
                    onValueChange = { user = it },
                    label = { TextMMD(stringResource(R.string.field_user)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            item {
                TextFieldMMD(
                    value = device,
                    onValueChange = { device = it },
                    label = { TextMMD(stringResource(R.string.field_device)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            item {
                TextFieldMMD(
                    value = tid,
                    onValueChange = { tid = it },
                    label = { TextMMD(stringResource(R.string.field_tid)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            item {
                TextFieldMMD(
                    value = password,
                    onValueChange = { password = it },
                    label = { TextMMD(stringResource(R.string.field_password)) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            item { HorizontalDivider() }
            item { SectionTitle(stringResource(R.string.section_sending)) }
            item {
                TextFieldMMD(
                    value = interval,
                    onValueChange = { interval = it.filter(Char::isDigit).take(3) },
                    label = { TextMMD(stringResource(R.string.field_interval)) },
                    supportingText = { TextMMD(stringResource(R.string.hint_interval)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        TextMMD(stringResource(R.string.switch_trust_all), fontSize = 15.sp)
                        TextMMD(
                            stringResource(R.string.hint_trust_all),
                            fontSize = 11.sp,
                        )
                    }
                    SwitchMMD(
                        checked = trustAll,
                        onCheckedChange = { trustAll = it },
                    )
                }
            }

            item {
                ButtonMMD(
                    onClick = { requestStart() },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    TextMMD(stringResource(R.string.button_save_start))
                }
            }

            if (message.isNotBlank()) {
                item {
                    TextMMD(
                        text = message,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
private fun PermissionsScreen(onBack: () -> Unit) {
    val context = LocalContext.current.applicationContext
    val permissions = rememberPermissions(context)
    var message by remember { mutableStateOf("") }

    val backgroundLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        startTracking(context, permissions.batteryExempt) { message = it }
    }

    Screen(stringResource(R.string.section_permissions), onBack) {
        LazyColumnMMD(
            modifier = Modifier.fillMaxSize().navigationBarsPadding(),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            isScrollbarVisible = true,
        ) {
            item {
                PermissionLine(stringResource(R.string.permission_location), permissions.fine)
            }
            item {
                PermissionLine(
                    stringResource(R.string.permission_background_location),
                    permissions.background,
                )
            }
            item {
                PermissionLine(
                    stringResource(R.string.permission_notifications),
                    permissions.notifications,
                )
            }
            item {
                PermissionLine(stringResource(R.string.permission_battery), permissions.batteryExempt)
            }
            item {
                PermissionLine(
                    stringResource(R.string.permission_exact_alarms),
                    permissions.exactAlarms,
                )
            }

            if (!permissions.background) {
                item {
                    OutlinedButtonMMD(
                        onClick = {
                            backgroundLauncher.launch(arrayOf(Manifest.permission.ACCESS_BACKGROUND_LOCATION))
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        TextMMD(stringResource(R.string.button_allow_background))
                    }
                }
            }
            if (!permissions.batteryExempt) {
                item {
                    OutlinedButtonMMD(
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(
                                        Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                                        Uri.parse("package:${context.packageName}"),
                                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        TextMMD(stringResource(R.string.button_allow_battery))
                    }
                }
            }
            if (!permissions.exactAlarms) {
                item {
                    OutlinedButtonMMD(
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(
                                        Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                                        Uri.parse("package:${context.packageName}"),
                                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        TextMMD(stringResource(R.string.button_allow_exact_alarms))
                    }
                }
            }
            item {
                OutlinedButtonMMD(
                    onClick = {
                        runCatching {
                            context.startActivity(
                                Intent(
                                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                    Uri.parse("package:${context.packageName}"),
                                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    TextMMD(stringResource(R.string.button_app_settings))
                }
            }

            if (message.isNotBlank()) {
                item {
                    TextMMD(
                        text = message,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    TextMMD(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 4.dp),
    )
}

@Composable
private fun PermissionLine(label: String, granted: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        TextMMD(label, fontSize = 13.sp)
        TextMMD(
            stringResource(
                if (granted) R.string.permission_granted else R.string.permission_missing
            ),
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

private data class Permissions(
    val fine: Boolean,
    val background: Boolean,
    val notifications: Boolean,
    val batteryExempt: Boolean,
    val exactAlarms: Boolean,
) {
    val grantedCount: Int
        get() = listOf(fine, background, notifications, batteryExempt, exactAlarms).count { it }

    val total: Int
        get() = 5
}

@Composable
private fun rememberPermissions(context: Context): Permissions {
    var resumeTick by remember { mutableIntStateOf(0) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) resumeTick++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    return remember(resumeTick) {
        Permissions(
            fine = hasPermission(context, Manifest.permission.ACCESS_FINE_LOCATION),
            background = hasPermission(context, Manifest.permission.ACCESS_BACKGROUND_LOCATION),
            notifications = Build.VERSION.SDK_INT < 33 ||
                hasPermission(context, Manifest.permission.POST_NOTIFICATIONS),
            batteryExempt = (context.getSystemService(PowerManager::class.java))
                .isIgnoringBatteryOptimizations(context.packageName),
            exactAlarms = Build.VERSION.SDK_INT < 31 ||
                context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms(),
        )
    }
}

private fun startTracking(context: Context, batteryExempt: Boolean, onMessage: (String) -> Unit) {
    TrackingService.start(context)
    StatusStore.log(context.getString(R.string.log_started))
    onMessage(context.getString(R.string.message_started))
    if (!batteryExempt) {
        runCatching {
            context.startActivity(
                Intent(
                    Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                    Uri.parse("package:${context.packageName}"),
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }
}

private fun stopTracking(context: Context) {
    ConfigStore(context).enabled = false
    if (TrackingService.isRunning) TrackingService.stop(context)
    StatusStore.setRunning(false)
    StatusStore.log(context.getString(R.string.log_stopped))
}

private fun hasPermission(context: Context, permission: String): Boolean =
    ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

private fun configErrorText(context: Context, error: ConfigError): String = when (error) {
    ConfigError.URL -> context.getString(R.string.error_url)
    ConfigError.USER -> context.getString(R.string.error_user)
    ConfigError.DEVICE -> context.getString(R.string.error_device)
    ConfigError.INTERVAL -> context.getString(
        R.string.error_interval,
        TrackConfig.MIN_INTERVAL_MINUTES,
        TrackConfig.MAX_INTERVAL_MINUTES,
    )
}

private fun formatFixDetail(millis: Long, accuracy: Float?): String {
    if (millis <= 0) return "–"
    val time = DateFormat.getDateTimeInstance(
        DateFormat.SHORT,
        DateFormat.MEDIUM,
        Locale.getDefault(),
    ).format(Date(millis))
    val accuracyText = accuracy?.let { " · ±${it.roundToInt()} m" }.orEmpty()
    return "$time$accuracyText"
}

private fun formatTimestamp(
    millis: Long,
    lat: Double? = null,
    lon: Double? = null,
    accuracy: Float? = null,
): String {
    if (millis <= 0) return "–"
    val time = DateFormat.getDateTimeInstance(
        DateFormat.SHORT,
        DateFormat.MEDIUM,
        Locale.getDefault(),
    ).format(Date(millis))
    return if (lat != null && lon != null) {
        val accuracyText = accuracy?.let { " ±${it.roundToInt()} m" }.orEmpty()
        "%.5f, %.5f%s · %s".format(Locale.US, lat, lon, accuracyText, time)
    } else {
        time
    }
}
