@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.droid.dolphy

import android.Manifest
import android.app.Application
import android.os.Handler
import android.os.Looper
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.le.*
import android.content.*
import android.content.pm.PackageManager
import android.net.Uri
import android.os.*
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.*
import androidx.core.app.ActivityCompat
import androidx.core.content.edit
import androidx.core.net.toUri
import kotlin.math.roundToInt
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.navigation.compose.*
import com.droid.dolphy.nfc.ui.*
import com.droid.dolphy.plugin.PluginBluetoothHooks
import com.droid.dolphy.qr.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

class SpamViewModelFactory(private val application: Application) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(SpamViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return SpamViewModel(application) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}

class SpamViewModel(private val application: Application) : AndroidViewModel(application) {

    private val prefs: SharedPreferences = application.getSharedPreferences("DolphyPrefs", Context.MODE_PRIVATE)

    private val _onboardingCompleted = MutableStateFlow(prefs.getBoolean("onboarding_completed", false))
    val onboardingCompleted = _onboardingCompleted.asStateFlow()

    private val _lastSeenVersion = MutableStateFlow(prefs.getString("last_seen_version", ""))
    val lastSeenVersion = _lastSeenVersion.asStateFlow()

    fun completeWelcomeDialog() {


        val version = runCatching {
            application.packageManager.getPackageInfo(application.packageName, 0).versionName
        }.getOrNull()?.takeIf { !it.isNullOrBlank() } ?: "2.3"
        _lastSeenVersion.value = version
        _onboardingCompleted.value = true
        prefs.edit()
            .putString("last_seen_version", version)
            .putBoolean("onboarding_completed", true)
            .apply()
    }


    private val _themeMode = MutableStateFlow(prefs.getInt("theme_mode", 0))
    val themeMode: StateFlow<Int> = _themeMode


    private val _isDarkThemeLegacy = MutableStateFlow(prefs.getBoolean("is_dark_theme", true))
    val isDarkThemeLegacy: StateFlow<Boolean> = _isDarkThemeLegacy


    private val _isDarkTheme = MutableStateFlow(
        when (prefs.getInt("theme_mode", 0)) {
            1 -> true
            2 -> false
            else -> (application.resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) == android.content.res.Configuration.UI_MODE_NIGHT_YES
        }
    )
    val isDarkTheme: StateFlow<Boolean> = _isDarkTheme

    private val _isCustomBackgroundEnabled = MutableStateFlow(prefs.getBoolean("custom_bg_enabled", false))
    val isCustomBackgroundEnabled: StateFlow<Boolean> = _isCustomBackgroundEnabled

    private val _customBackgroundUri = MutableStateFlow<Uri?>(prefs.getString("custom_bg_uri", null)?.toUri())
    val customBackgroundUri: StateFlow<Uri?> = _customBackgroundUri

    private val _accentColor = MutableStateFlow(Color(prefs.getInt("accent_color", ScAccent.toArgb())))
    val accentColor: StateFlow<Color> = _accentColor

    private val _isAdaptiveColor = MutableStateFlow(prefs.getBoolean("is_adaptive_color", false))
    val isAdaptiveColor: StateFlow<Boolean> = _isAdaptiveColor

    private val _flipperFontEnabled = MutableStateFlow(prefs.getBoolean("flipper_font_enabled", false))
    val flipperFontEnabled: StateFlow<Boolean> = _flipperFontEnabled
    private val _flipperFontScale = MutableStateFlow(prefs.getFloat("flipper_font_scale", 1.08f))
    val flipperFontScale: StateFlow<Float> = _flipperFontScale
    private val _uiScale = MutableStateFlow(prefs.getFloat("ui_scale", 0.9f).coerceIn(0.8f, 1.2f))
    val uiScale: StateFlow<Float> = _uiScale
    private val _liquidGlassEnabled = MutableStateFlow(false)
    val liquidGlassEnabled: StateFlow<Boolean> = _liquidGlassEnabled
    private val _liquidGlassButtons = MutableStateFlow(prefs.getBoolean("liquid_glass_buttons", true))
    val liquidGlassButtons: StateFlow<Boolean> = _liquidGlassButtons
    private val _liquidGlassTopBars = MutableStateFlow(prefs.getBoolean("liquid_glass_topbars", true))
    val liquidGlassTopBars: StateFlow<Boolean> = _liquidGlassTopBars
    private val _liquidGlassNav = MutableStateFlow(prefs.getBoolean("liquid_glass_nav", true))
    val liquidGlassNav: StateFlow<Boolean> = _liquidGlassNav

    val glassNavEnabled: StateFlow<Boolean> = _liquidGlassEnabled
    private val _animatedBackgroundEnabled = MutableStateFlow(prefs.getBoolean("animated_background_enabled", false))
    val animatedBackgroundEnabled: StateFlow<Boolean> = _animatedBackgroundEnabled
    private val _dynamicBackgroundEnabled = MutableStateFlow(prefs.getBoolean("dynamic_background_enabled", false))
    val dynamicBackgroundEnabled: StateFlow<Boolean> = _dynamicBackgroundEnabled
    private val _amoledBlack = MutableStateFlow(prefs.getBoolean("amoled_black", false))
    val amoledBlack: StateFlow<Boolean> = _amoledBlack

    fun setAmoledBlack(enabled: Boolean) {
        prefs.edit { putBoolean("amoled_black", enabled) }
        _amoledBlack.value = enabled
    }

    private val _snowEnabled = MutableStateFlow(prefs.getBoolean("snow_enabled", true))
    val snowEnabled: StateFlow<Boolean> = _snowEnabled
    private val _snowIntensity = MutableStateFlow(prefs.getFloat("snow_intensity", 0.55f).coerceIn(0f, 1f))
    val snowIntensity: StateFlow<Float> = _snowIntensity
    private val _autoRadioEnabled = MutableStateFlow(prefs.getBoolean("auto_radio_shizuku", false))
    val autoRadioEnabled: StateFlow<Boolean> = _autoRadioEnabled
    private val _expressiveEnabled = MutableStateFlow(prefs.getBoolean("md3_expressive", false))
    val expressiveEnabled: StateFlow<Boolean> = _expressiveEnabled
    private val _appLanguage = MutableStateFlow(prefs.getString("app_language", "system") ?: "system")
    val appLanguage: StateFlow<String> = _appLanguage
    private val _cyclicDolphinAnimationEnabled = MutableStateFlow(prefs.getBoolean("cyclic_dolphin_animation_enabled", false))
    val cyclicDolphinAnimationEnabled: StateFlow<Boolean> = _cyclicDolphinAnimationEnabled
    private val _quickStartupEnabled = MutableStateFlow(prefs.getBoolean("quick_startup_enabled", false))
    val quickStartupEnabled: StateFlow<Boolean> = _quickStartupEnabled
    private val _performanceModeEnabled = MutableStateFlow(prefs.getBoolean("performance_mode_enabled", false))
    val performanceModeEnabled: StateFlow<Boolean> = _performanceModeEnabled
    private val _fabDestinationRoute = MutableStateFlow(prefs.getString("fab_destination_route", "other") ?: "other")
    val fabDestinationRoute: StateFlow<String> = _fabDestinationRoute
    private val _fabEnabled = MutableStateFlow(prefs.getBoolean("fab_enabled", true))
    val fabEnabled: StateFlow<Boolean> = _fabEnabled

    private val _hidTouchpadSensitivityMove = MutableStateFlow(prefs.getFloat("hid_touchpad_sensitivity_move", 1.5f))
    val hidTouchpadSensitivityMove: StateFlow<Float> = _hidTouchpadSensitivityMove

    private val _hidTouchpadSensitivityScroll = MutableStateFlow(prefs.getFloat("hid_touchpad_sensitivity_scroll", 0.4f))
    val hidTouchpadSensitivityScroll: StateFlow<Float> = _hidTouchpadSensitivityScroll

    private val _isNameSpoofingEnabled = MutableStateFlow(prefs.getBoolean("is_name_spoofing_enabled", false))
    val isNameSpoofingEnabled: StateFlow<Boolean> = _isNameSpoofingEnabled

    private val _spoofedName = MutableStateFlow(prefs.getString("spoofed_name", Build.MODEL) ?: Build.MODEL)
    val spoofedName: StateFlow<String> = _spoofedName

    private val _functionsMenuViewType = MutableStateFlow(prefs.getInt("functions_menu_view_type", 0))
    val functionsMenuViewType: StateFlow<Int> = _functionsMenuViewType

    private val _functionsTileSize = MutableStateFlow(prefs.getFloat("functions_tile_size", 140f))
    val functionsTileSize: StateFlow<Float> = _functionsTileSize

    private val _appStyleMode = MutableStateFlow(prefs.getInt("app_style_mode", 0))
    val appStyleMode: StateFlow<Int> = _appStyleMode

    private val _designStyle = MutableStateFlow(prefs.getInt("design_style", 1).coerceIn(0, 1))
    val designStyle: StateFlow<Int> = _designStyle

    fun setAppStyleMode(mode: Int) {
        prefs.edit { putInt("app_style_mode", mode) }
        _appStyleMode.value = mode
    }

    fun setDesignStyle(style: Int) {
        val normalized = style.coerceIn(0, 1)
        prefs.edit { putInt("design_style", normalized) }
        _designStyle.value = normalized
    }

    private val _pinnedCardRoutes = MutableStateFlow(
        prefs.getString("pinned_card_routes_list", "")
            ?.split(",")
            ?.filter { it.isNotBlank() } ?: emptyList()
    )
    val pinnedCardRoutes: StateFlow<List<String>> = _pinnedCardRoutes

    fun togglePinCard(route: String) {
        val current = _pinnedCardRoutes.value.toMutableList()
        if (current.contains(route)) {
            current.remove(route)
        } else {
            if (current.size < 4) {
                current.add(route)
            } else {
                current.removeAt(current.size - 1)
                current.add(route)
            }
        }
        prefs.edit { putString("pinned_card_routes_list", current.joinToString(",")) }
        _pinnedCardRoutes.value = current
    }

    fun unpinCard(route: String) {
        val current = _pinnedCardRoutes.value.toMutableList()
        current.remove(route)
        prefs.edit { putString("pinned_card_routes_list", current.joinToString(",")) }
        _pinnedCardRoutes.value = current
    }

    fun pinCard(route: String) {
        val current = _pinnedCardRoutes.value.toMutableList()
        if (!current.contains(route)) {
            if (current.size >= 4) {
                current.removeAt(current.size - 1)
            }
            current.add(route)
            prefs.edit { putString("pinned_card_routes_list", current.joinToString(",")) }
            _pinnedCardRoutes.value = current
        }
    }

    fun recordCardUsage(route: String) {
        val count = prefs.getInt("card_usage_$route", 0)
        prefs.edit { putInt("card_usage_$route", count + 1) }
    }

    fun getCardUsage(route: String): Int {
        return prefs.getInt("card_usage_$route", 0)
    }

    fun completeOnboarding() {
        prefs.edit { putBoolean("onboarding_completed", true) }
        _onboardingCompleted.value = true
    }

    fun setDarkTheme(isDark: Boolean) {
        prefs.edit { putBoolean("is_dark_theme", isDark) }
        _isDarkThemeLegacy.value = isDark
        if (_themeMode.value == 0) {
            _isDarkTheme.value = isDark
        }
    }

    fun setThemeMode(mode: Int) {
        prefs.edit { putInt("theme_mode", mode) }
        _themeMode.value = mode
        _isDarkTheme.value = when (mode) {
            1 -> true
            2 -> false
            else -> (application.resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) == android.content.res.Configuration.UI_MODE_NIGHT_YES
        }
    }

    fun refreshSystemTheme() {
        if (_themeMode.value == 0) {
            _isDarkTheme.value = (application.resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) == android.content.res.Configuration.UI_MODE_NIGHT_YES
        }
    }

    fun setCustomBackgroundEnabled(enabled: Boolean) {
        prefs.edit { putBoolean("custom_bg_enabled", enabled) }
        _isCustomBackgroundEnabled.value = enabled
    }

    fun setCustomBackgroundUri(uri: Uri) {
        prefs.edit { putString("custom_bg_uri", uri.toString()) }
        _customBackgroundUri.value = uri
    }

    fun setAccentColor(color: Color) {
        prefs.edit {
            putInt("accent_color", color.toArgb())
            putBoolean("is_adaptive_color", false)
        }
        _accentColor.value = color
        _isAdaptiveColor.value = false
    }

    fun setAdaptiveColor(enabled: Boolean) {
        prefs.edit { putBoolean("is_adaptive_color", enabled) }
        _isAdaptiveColor.value = enabled
    }

    private fun getSystemAccentColor(): Color {
        return try {
            val baseColor = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {

                val context = getApplication<Application>().applicationContext
                val colorInt = context.resources.getColor(android.R.color.system_accent1_500, context.theme)
                Color(colorInt)
            } else {
                OrangeAccent
            }


            lerp(baseColor, OrangeAccent, 0.35f)
        } catch (e: Exception) {
            OrangeAccent
        }
    }

    fun setFlipperFontEnabled(enabled: Boolean) {
        prefs.edit { putBoolean("flipper_font_enabled", enabled) }
        _flipperFontEnabled.value = enabled
    }

    fun setFlipperFontScale(scale: Float) {
        val clamped = scale.coerceIn(0.9f, 1.4f)
        prefs.edit { putFloat("flipper_font_scale", clamped) }
        _flipperFontScale.value = clamped
    }

    fun setUiScale(scale: Float) {
        val stepped = ((scale.coerceIn(0.8f, 1.2f) * 20f).roundToInt() / 20f).coerceIn(0.8f, 1.2f)
        prefs.edit { putFloat("ui_scale", stepped) }
        _uiScale.value = stepped
    }

    fun setFunctionsMenuViewType(type: Int) {
        prefs.edit { putInt("functions_menu_view_type", type) }
        _functionsMenuViewType.value = type
    }

    fun setFunctionsTileSize(size: Float) {
        val clamped = size.coerceIn(100f, 200f)
        prefs.edit { putFloat("functions_tile_size", clamped) }
        _functionsTileSize.value = clamped
    }

    fun setLiquidGlassEnabled(enabled: Boolean) {
        prefs.edit { putBoolean("liquid_glass_enabled", false) }
        _liquidGlassEnabled.value = false
    }

    fun setLiquidGlassButtons(enabled: Boolean) {
        prefs.edit { putBoolean("liquid_glass_buttons", enabled) }
        _liquidGlassButtons.value = enabled
    }

    fun setLiquidGlassTopBars(enabled: Boolean) {
        prefs.edit { putBoolean("liquid_glass_topbars", enabled) }
        _liquidGlassTopBars.value = enabled
    }

    fun setLiquidGlassNav(enabled: Boolean) {
        prefs.edit { putBoolean("liquid_glass_nav", enabled) }
        _liquidGlassNav.value = enabled
    }

    fun setGlassNavEnabled(enabled: Boolean) = setLiquidGlassEnabled(enabled)

    fun setAnimatedBackgroundEnabled(enabled: Boolean) {
        prefs.edit { putBoolean("animated_background_enabled", enabled) }
        _animatedBackgroundEnabled.value = enabled
    }

    fun setDynamicBackgroundEnabled(enabled: Boolean) {
        prefs.edit { putBoolean("dynamic_background_enabled", enabled) }
        _dynamicBackgroundEnabled.value = enabled
    }

    fun setSnowEnabled(enabled: Boolean) {
        prefs.edit { putBoolean("snow_enabled", enabled) }
        _snowEnabled.value = enabled
    }

    fun setSnowIntensity(intensity: Float) {
        val normalized = intensity.coerceIn(0f, 1f)
        prefs.edit { putFloat("snow_intensity", normalized) }
        _snowIntensity.value = normalized
    }

    fun setAutoRadioEnabled(enabled: Boolean) {
        prefs.edit { putBoolean("auto_radio_shizuku", enabled) }
        _autoRadioEnabled.value = enabled
    }

    fun setExpressiveEnabled(enabled: Boolean) {
        prefs.edit { putBoolean("md3_expressive", enabled) }
        _expressiveEnabled.value = enabled
    }

    fun setAppLanguage(language: String) {
        val tag = language.trim().lowercase().substringBefore('-')
        val normalized = if (tag in setOf("ar", "fr", "en", "ru")) tag else "system"
        prefs.edit { putString("app_language", normalized) }
        _appLanguage.value = normalized
    }

    fun setCyclicDolphinAnimationEnabled(enabled: Boolean) {
        prefs.edit { putBoolean("cyclic_dolphin_animation_enabled", enabled) }
        _cyclicDolphinAnimationEnabled.value = enabled
    }

    fun setQuickStartupEnabled(enabled: Boolean) {
        prefs.edit { putBoolean("quick_startup_enabled", enabled) }
        _quickStartupEnabled.value = enabled
    }

    fun setPerformanceModeEnabled(enabled: Boolean) {
        prefs.edit { putBoolean("performance_mode_enabled", enabled) }
        _performanceModeEnabled.value = enabled
    }

    fun maybeAutoEnablePerformanceMode() {
        if (prefs.getBoolean("performance_mode_auto_applied", false)) return
        prefs.edit { putBoolean("performance_mode_auto_applied", true) }
        if (_performanceModeEnabled.value) return
        val weakDevice = try {
            val am = application.getSystemService(Context.ACTIVITY_SERVICE) as android.app.ActivityManager
            val memoryInfo = android.app.ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }
            am.isLowRamDevice || memoryInfo.totalMem < 4_500_000_000L
        } catch (e: Exception) {
            false
        }
        if (weakDevice) {
            setPerformanceModeEnabled(true)
            DolphyToast.show(application.getString(R.string.settings_performance_mode_auto_enabled))
        }
    }

    fun setFabDestinationRoute(route: String) {
        prefs.edit { putString("fab_destination_route", route) }
        _fabDestinationRoute.value = route
    }

    fun setFabEnabled(enabled: Boolean) {
        prefs.edit { putBoolean("fab_enabled", enabled) }
        _fabEnabled.value = enabled
    }

    fun setHidTouchpadSensitivityMove(value: Float) {
        prefs.edit { putFloat("hid_touchpad_sensitivity_move", value) }
        _hidTouchpadSensitivityMove.value = value
    }

    fun setHidTouchpadSensitivityScroll(value: Float) {
        prefs.edit { putFloat("hid_touchpad_sensitivity_scroll", value) }
        _hidTouchpadSensitivityScroll.value = value
    }

    fun setNameSpoofingEnabled(enabled: Boolean) {
        prefs.edit { putBoolean("is_name_spoofing_enabled", enabled) }
        _isNameSpoofingEnabled.value = enabled

        if (enabled) {
            applyNameSpoofing(_spoofedName.value)
        }
    }

    private fun applyNameSpoofing(name: String) {
        viewModelScope.launch(Dispatchers.Main) {
            try {
                bluetoothAdapter?.name = name
                Log.d("SpamViewModel", "Name updated to: $name")
            } catch (e: SecurityException) {
                Log.e("SpamViewModel", "No permission for name change", e)
            } catch (e: Exception) {
                Log.e("SpamViewModel", "Failed to apply spoofing", e)
            }
        }
    }

    fun setSpoofedName(name: String) {
        prefs.edit { putString("spoofed_name", name) }
        _spoofedName.value = name
    }

    private val bluetoothManager: BluetoothManager = application.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
    private val bluetoothAdapter: BluetoothAdapter? = bluetoothManager.adapter
    private val bleScanner: BluetoothLeScanner?
        get() = runCatching { bluetoothAdapter?.bluetoothLeScanner }.getOrNull()

    private val _discoveredDevices = MutableStateFlow<List<BluetoothDevice>>(emptyList())
    val discoveredDevices: StateFlow<List<BluetoothDevice>> = _discoveredDevices
    private val _isScanningDevices = MutableStateFlow(false)
    val isScanningDevices: StateFlow<Boolean> = _isScanningDevices

    private val _selectedDevice = MutableStateFlow<BluetoothDevice?>(null)
    val selectedDevice: StateFlow<BluetoothDevice?> = _selectedDevice

    private val _isSpamming = MutableStateFlow(false)
    val isSpamming: StateFlow<Boolean> = _isSpamming

    private val _deviceName = MutableStateFlow("")
    val deviceName: StateFlow<String> = _deviceName

    private val _sliderValue = MutableStateFlow(0f)
    val sliderValue: StateFlow<Float> = _sliderValue





    private val _bleTabIndex = MutableStateFlow(0)
    val bleTabIndex: StateFlow<Int> = _bleTabIndex




    private val _hasPermissions = MutableStateFlow(false)
    val hasPermissions: StateFlow<Boolean> = _hasPermissions

    private val _bluetoothEnabled = MutableStateFlow(false)
    val bluetoothEnabled: StateFlow<Boolean> = _bluetoothEnabled

    private val handler = Handler(Looper.getMainLooper())

    private val bluetoothStateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == BluetoothAdapter.ACTION_STATE_CHANGED) {
                val state = intent.getIntExtra(BluetoothAdapter.EXTRA_STATE, BluetoothAdapter.ERROR)
                _bluetoothEnabled.value = state == BluetoothAdapter.STATE_ON
            }
        }
    }

    private val discoveryReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                BluetoothDevice.ACTION_FOUND -> {
                    val device: BluetoothDevice? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                    }
                    device?.let { foundDevice ->
                        if (ActivityCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) return
                        if (!_discoveredDevices.value.any { it.address == foundDevice.address }) {
                            _discoveredDevices.value += foundDevice
                        }
                    }
                }
                BluetoothAdapter.ACTION_DISCOVERY_FINISHED -> {
                    _isScanningDevices.value = false
                }
            }
        }
    }

    private val bleScanCallback = object : ScanCallback() {
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            result.device?.let { scannedDevice ->
                if (ActivityCompat.checkSelfPermission(application, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) return
                if (!_discoveredDevices.value.any { it.address == scannedDevice.address }) {
                    _discoveredDevices.value += scannedDevice
                }
            }
        }

        override fun onBatchScanResults(results: List<ScanResult>) {
            results.forEach { result ->
                result.device?.let { scannedDevice ->
                    if (ActivityCompat.checkSelfPermission(application, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) return@forEach
                    if (!_discoveredDevices.value.any { it.address == scannedDevice.address }) {
                        _discoveredDevices.value += scannedDevice
                    }
                }
            }
        }

        override fun onScanFailed(errorCode: Int) {
            _isScanningDevices.value = false
        }
    }


    init {
        checkBluetoothState()
        application.registerReceiver(bluetoothStateReceiver, IntentFilter(BluetoothAdapter.ACTION_STATE_CHANGED))
        val discoveryFilter = IntentFilter().apply {
            addAction(BluetoothDevice.ACTION_FOUND)
            addAction(BluetoothAdapter.ACTION_DISCOVERY_FINISHED)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            application.registerReceiver(discoveryReceiver, discoveryFilter, Context.RECEIVER_EXPORTED)
        } else {
            application.registerReceiver(discoveryReceiver, discoveryFilter)
        }
    }

    private fun checkBluetoothState() {
        _bluetoothEnabled.value = runCatching { bluetoothAdapter?.isEnabled == true }.getOrDefault(false)
    }

    fun onPermissionsGranted() {
        val required = if (Build.VERSION.SDK_INT >= 31) arrayOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT) else arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
        _hasPermissions.value = required.all { ContextCompat.checkSelfPermission(application, it) == PackageManager.PERMISSION_GRANTED }
        checkBluetoothState()
    }
    fun onPermissionsDenied() { _hasPermissions.value = false }
    fun onDeviceNameChanged(newName: String) { _deviceName.value = newName }
    fun onSliderValueChanged(newValue: Float) {
        val decision = PluginBluetoothHooks.action("bluetooth.all.interval.change", JSONObject().put("intervalMs", newValue))
        if (decision.cancelled || decision.handled) return
        _sliderValue.value = runCatching { JSONObject(decision.payloadJson).optDouble("intervalMs", newValue.toDouble()).toFloat() }
            .getOrDefault(newValue).coerceIn(0f, 2000f)
    }
    fun selectDevice(device: BluetoothDevice) {
        val decision = PluginBluetoothHooks.action(
            "bluetooth.all.device.select",
            JSONObject().put("address", device.address).put("name", (try { device.name } catch (_: SecurityException) { null })),
        )
        if (!decision.cancelled && !decision.handled) _selectedDevice.value = device
    }

    fun startDeviceScan() {
        val pluginDecision = PluginBluetoothHooks.action("bluetooth.all.scan.start")
        if (pluginDecision.cancelled || pluginDecision.handled) return
        if (!_hasPermissions.value || !_bluetoothEnabled.value) return
        if (ActivityCompat.checkSelfPermission(application, Manifest.permission.BLUETOOTH_SCAN) != PackageManager.PERMISSION_GRANTED) return
        if (ActivityCompat.checkSelfPermission(application, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) return

        if (bluetoothAdapter?.isDiscovering == true) {
            runCatching { bluetoothAdapter?.cancelDiscovery() }
        }
        try { bleScanner?.stopScan(bleScanCallback) } catch (_: SecurityException) { }

        _discoveredDevices.value = emptyList()
        runCatching {
            bluetoothAdapter?.bondedDevices?.forEach { bonded ->
                if (!_discoveredDevices.value.any { it.address == bonded.address }) {
                    _discoveredDevices.value += bonded
                }
            }
        }


        val classicStarted = bluetoothAdapter?.startDiscovery() == true


        bleScanner?.startScan(bleScanCallback)

        _isScanningDevices.value = classicStarted
    }


    fun setBleTabIndex(index: Int) {
        _bleTabIndex.value = index
    }



    override fun onCleared() {
        super.onCleared()
        try {
            application.unregisterReceiver(discoveryReceiver)
            application.unregisterReceiver(bluetoothStateReceiver)
        } catch (e: Exception) {   }
        try { bleScanner?.stopScan(bleScanCallback) } catch (_: SecurityException) { }
    }
}
