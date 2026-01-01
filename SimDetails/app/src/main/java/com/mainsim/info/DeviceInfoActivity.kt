package com.mainsim.info

import android.annotation.SuppressLint
import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.camera2.CameraManager
import android.net.wifi.WifiManager
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.StatFs
import android.provider.Settings
import android.telephony.TelephonyManager
import android.text.format.Formatter
import android.view.LayoutInflater
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.android.material.card.MaterialCardView
import com.google.android.material.tabs.TabLayout
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

class DeviceInfoActivity : AppCompatActivity() {

    private lateinit var tabLayout: TabLayout
    private lateinit var contentLayout: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_device_info)

        setSupportActionBar(findViewById(R.id.toolbar))
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = "Device Information"

        tabLayout = findViewById(R.id.tabLayout)
        contentLayout = findViewById(R.id.contentLayout)

        setupTabs()
        showDeviceInfo()
    }

    private fun setupTabs() {
        tabLayout.addTab(tabLayout.newTab().setText("Device"))
        tabLayout.addTab(tabLayout.newTab().setText("System"))
        tabLayout.addTab(tabLayout.newTab().setText("Hardware"))
        tabLayout.addTab(tabLayout.newTab().setText("Network"))
        tabLayout.addTab(tabLayout.newTab().setText("Battery"))
        tabLayout.addTab(tabLayout.newTab().setText("Storage"))

        tabLayout.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab?) {
                when (tab?.position) {
                    0 -> showDeviceInfo()
                    1 -> showSystemInfo()
                    2 -> showHardwareInfo()
                    3 -> showNetworkInfo()
                    4 -> showBatteryInfo()
                    5 -> showStorageInfo()
                }
            }

            override fun onTabUnselected(tab: TabLayout.Tab?) {}
            override fun onTabReselected(tab: TabLayout.Tab?) {}
        })
    }

    @SuppressLint("HardwareIds")
    private fun showDeviceInfo() {
        contentLayout.removeAllViews()

        val deviceData = linkedMapOf(
            "Device Name" to getDeviceName(),
            "Brand" to Build.BRAND.capitalize(Locale.ROOT),
            "Manufacturer" to Build.MANUFACTURER.capitalize(Locale.ROOT),
            "Model" to Build.MODEL,
            "Product" to Build.PRODUCT,
            "Device" to Build.DEVICE,
            "Board" to Build.BOARD,
            "Hardware" to Build.HARDWARE,
            "Serial Number" to Build.SERIAL,
            "Android ID" to Settings.Secure.getString(contentResolver, Settings.Secure.ANDROID_ID),
            "Fingerprint" to Build.FINGERPRINT,
            "Build ID" to Build.ID,
            "Display" to Build.DISPLAY,
            "Tags" to Build.TAGS,
            "Type" to Build.TYPE,
            "User" to Build.USER,
            "Host" to Build.HOST,
            "Time" to getFormattedDate(Build.TIME)
        )

        addSectionCard("Device Information", deviceData, R.drawable.ic_phone)
    }

    private fun showSystemInfo() {
        contentLayout.removeAllViews()

        val securityPatch = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Build.VERSION.SECURITY_PATCH
        } else {
            "Not Available"
        }

        val systemData = linkedMapOf(
            "Android Version" to Build.VERSION.RELEASE,
            "SDK Version" to Build.VERSION.SDK_INT.toString(),
            "Codename" to Build.VERSION.CODENAME,
            "Security Patch" to securityPatch,
            "Bootloader" to Build.BOOTLOADER,
            "Kernel Version" to (System.getProperty("os.version") ?: "Unknown"),
            "Java VM" to (System.getProperty("java.vm.version") ?: "Unknown"),
            "Root Access" to if (isDeviceRooted()) "Yes" else "No",
            "Screen Resolution" to getScreenResolution(),
            "Screen Density" to "${resources.displayMetrics.densityDpi} DPI",
            "Screen Size" to getScreenSize(),
            "Refresh Rate" to "${getRefreshRate()} Hz",
            "Default Language" to Locale.getDefault().displayLanguage,
            "Timezone" to TimeZone.getDefault().id,
            "Uptime" to getSystemUptime()
        )

        addSectionCard("System Information", systemData, R.drawable.ic_settings)
    }


    @SuppressLint("MissingPermission")
    private fun showHardwareInfo() {
        contentLayout.removeAllViews()

        val cpuInfo = getCPUInfo()
        val ramInfo = getRAMInfo()

        val hardwareData = linkedMapOf(
            "Processor" to cpuInfo.first,
            "CPU Cores" to cpuInfo.second,
            "CPU Architecture" to Build.SUPPORTED_ABIS[0],
            "RAM Total" to ramInfo.first,
            "RAM Available" to ramInfo.second,
            "GPU Renderer" to getGPUInfo(),
            "Camera Count" to getCameraCount(),
            "Main Camera" to getMainCameraResolution(),
            "Front Camera" to getFrontCameraResolution(),
            "Has NFC" to if (hasNFC()) "Yes" else "No",
            "Has Bluetooth" to if (hasBluetooth()) "Yes" else "No",
            "Has GPS" to if (hasGPS()) "Yes" else "No",
            "Has Fingerprint" to if (hasFingerprint()) "Yes" else "No",
            "Supported ABIs" to Build.SUPPORTED_ABIS.joinToString(", ")
        )

        addSectionCard("Hardware Specifications", hardwareData, R.drawable.ic_data)
    }

    @SuppressLint("MissingPermission", "HardwareIds")
    private fun showNetworkInfo() {
        contentLayout.removeAllViews()

        val telephonyManager = getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager
        val wifiManager = applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager

        val networkData = linkedMapOf(
            "Network Operator" to (telephonyManager.networkOperatorName ?: "Unknown"),
            "SIM Operator" to (telephonyManager.simOperatorName ?: "Unknown"),
            "Network Type" to getNetworkType(telephonyManager),
            "Phone Type" to getPhoneType(telephonyManager),
            "SIM State" to getSimState(telephonyManager),
            "SIM Country" to (telephonyManager.simCountryIso?.uppercase() ?: "Unknown"),
            "Network Country" to (telephonyManager.networkCountryIso?.uppercase() ?: "Unknown"),
            "Data Roaming" to if (telephonyManager.isNetworkRoaming) "Yes" else "No",
            "WiFi MAC Address" to getWifiMacAddress(),
            "WiFi State" to if (wifiManager.isWifiEnabled) "Enabled" else "Disabled",
            "IP Address" to getIPAddress(wifiManager)
        )

        addSectionCard("Network Information", networkData, R.drawable.ic_operator)
    }

    private fun showBatteryInfo() {
        contentLayout.removeAllViews()

        val batteryStatus = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val batteryManager = getSystemService(Context.BATTERY_SERVICE) as BatteryManager

        val level = batteryStatus?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryStatus?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        val batteryPct = level * 100 / scale.toFloat()

        val status = batteryStatus?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL

        val chargePlug = batteryStatus?.getIntExtra(BatteryManager.EXTRA_PLUGGED, -1) ?: -1
        val usbCharge = chargePlug == BatteryManager.BATTERY_PLUGGED_USB
        val acCharge = chargePlug == BatteryManager.BATTERY_PLUGGED_AC
        val wirelessCharge = chargePlug == BatteryManager.BATTERY_PLUGGED_WIRELESS

        val batteryData = linkedMapOf(
            "Battery Level" to "${"%.1f".format(batteryPct)}%",
            "Battery Status" to getBatteryStatus(status),
            "Charging" to if (isCharging) "Yes" else "No",
            "Charge Type" to when {
                wirelessCharge -> "Wireless"
                acCharge -> "AC Adapter"
                usbCharge -> "USB"
                else -> "Not Charging"
            },
            "Health" to getBatteryHealth(batteryStatus?.getIntExtra(BatteryManager.EXTRA_HEALTH, -1) ?: -1),
            "Technology" to (batteryStatus?.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY) ?: "Unknown"),
            "Temperature" to "${batteryStatus?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1)?.div(10.0) ?: 0}°C",
            "Voltage" to "${batteryStatus?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, -1) ?: 0} mV",
            "Capacity" to "${getBatteryCapacity(batteryManager)} mAh",
            "Charge Counter" to "${batteryManager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER) / 1000} mAh"
        )

        addSectionCard("Battery Information", batteryData, R.drawable.ic_data)
    }

    private fun showStorageInfo() {
        contentLayout.removeAllViews()

        val internalStats = getStorageStats(Environment.getDataDirectory())
        val externalStats = getExternalStorageStats()

        val storageData = linkedMapOf(
            "Internal Total" to internalStats.first,
            "Internal Used" to internalStats.second,
            "Internal Free" to internalStats.third,
            "External Total" to externalStats.first,
            "External Used" to externalStats.second,
            "External Free" to externalStats.third,
            "SD Card Present" to if (isExternalStorageAvailable()) "Yes" else "No",
            "External Writable" to if (isExternalStorageWritable()) "Yes" else "No"
        )

        addSectionCard("Storage Information", storageData, R.drawable.ic_data)
    }

    private fun addSectionCard(title: String, data: LinkedHashMap<String, String>, iconRes: Int) {
        val cardView = LayoutInflater.from(this)
            .inflate(R.layout.device_info_card, contentLayout, false) as MaterialCardView

        val titleView = cardView.findViewById<TextView>(R.id.tvSectionTitle)
        val iconView = cardView.findViewById<androidx.appcompat.widget.AppCompatImageView>(R.id.ivSectionIcon)
        val dataContainer = cardView.findViewById<LinearLayout>(R.id.dataContainer)

        titleView.text = title
        iconView.setImageResource(iconRes)

        data.forEach { (key, value) ->
            val itemView = LayoutInflater.from(this)
                .inflate(R.layout.device_info_item, dataContainer, false)

            itemView.findViewById<TextView>(R.id.tvLabel).text = key
            itemView.findViewById<TextView>(R.id.tvValue).text = value

            dataContainer.addView(itemView)
        }

        contentLayout.addView(cardView)
    }

    // Helper Functions
    private fun getDeviceName(): String {
        val manufacturer = Build.MANUFACTURER
        val model = Build.MODEL
        return if (model.startsWith(manufacturer)) {
            model.capitalize(Locale.ROOT)
        } else {
            "${manufacturer.capitalize(Locale.ROOT)} $model"
        }
    }

    private fun getFormattedDate(timestamp: Long): String {
        val sdf = SimpleDateFormat("MMM dd, yyyy HH:mm:ss", Locale.getDefault())
        return sdf.format(Date(timestamp))
    }

    private fun isDeviceRooted(): Boolean {
        val paths = arrayOf(
            "/system/app/Superuser.apk",
            "/sbin/su",
            "/system/bin/su",
            "/system/xbin/su",
            "/data/local/xbin/su",
            "/data/local/bin/su",
            "/system/sd/xbin/su",
            "/system/bin/failsafe/su",
            "/data/local/su",
            "/su/bin/su"
        )
        return paths.any { File(it).exists() }
    }

    private fun getScreenResolution(): String {
        val metrics = resources.displayMetrics
        return "${metrics.widthPixels} x ${metrics.heightPixels}"
    }

    private fun getScreenSize(): String {
        val metrics = resources.displayMetrics
        val widthInches = metrics.widthPixels / metrics.xdpi
        val heightInches = metrics.heightPixels / metrics.ydpi
        val diagonalInches = kotlin.math.sqrt(
            (widthInches * widthInches + heightInches * heightInches).toDouble()
        )
        return "${"%.2f".format(diagonalInches)} inches"
    }

    private fun getRefreshRate(): String {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                val display = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    display
                } else {
                    @Suppress("DEPRECATION")
                    windowManager.defaultDisplay
                }
                display?.refreshRate?.toInt()?.toString() ?: "60"
            } else {
                @Suppress("DEPRECATION")
                windowManager.defaultDisplay.refreshRate.toInt().toString()
            }
        } catch (e: Exception) {
            "60"
        }
    }


    private fun getSystemUptime(): String {
        val uptime = android.os.SystemClock.elapsedRealtime()
        val hours = (uptime / (1000 * 60 * 60)) % 24
        val minutes = (uptime / (1000 * 60)) % 60
        return "${hours}h ${minutes}m"
    }

    private fun getCPUInfo(): Pair<String, String> {
        return try {
            val cpuInfo = File("/proc/cpuinfo").readText()
            val hardware = cpuInfo.lines()
                .find { it.startsWith("Hardware") }
                ?.split(":")?.get(1)?.trim() ?: "Unknown"
            val cores = Runtime.getRuntime().availableProcessors().toString()
            Pair(hardware, cores)
        } catch (e: Exception) {
            Pair("Unknown", Runtime.getRuntime().availableProcessors().toString())
        }
    }

    private fun getRAMInfo(): Pair<String, String> {
        val activityManager = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memoryInfo = ActivityManager.MemoryInfo()
        activityManager.getMemoryInfo(memoryInfo)

        val totalRAM = Formatter.formatFileSize(this, memoryInfo.totalMem)
        val availableRAM = Formatter.formatFileSize(this, memoryInfo.availMem)

        return Pair(totalRAM, availableRAM)
    }

    private fun getGPUInfo(): String {
        return try {
            val glView = android.opengl.GLSurfaceView(this)
            "Standard GPU"
        } catch (e: Exception) {
            "Unknown"
        }
    }

    private fun getCameraCount(): String {
        return try {
            val cameraManager = getSystemService(Context.CAMERA_SERVICE) as CameraManager
            cameraManager.cameraIdList.size.toString()
        } catch (e: Exception) {
            "Unknown"
        }
    }

    private fun getMainCameraResolution(): String {
        return try {
            val cameraManager = getSystemService(Context.CAMERA_SERVICE) as CameraManager
            val cameraId = cameraManager.cameraIdList[0]
            "Available"
        } catch (e: Exception) {
            "Unknown"
        }
    }

    private fun getFrontCameraResolution(): String {
        return try {
            val cameraManager = getSystemService(Context.CAMERA_SERVICE) as CameraManager
            if (cameraManager.cameraIdList.size > 1) "Available" else "Not Available"
        } catch (e: Exception) {
            "Unknown"
        }
    }

    private fun hasNFC(): Boolean {
        return packageManager.hasSystemFeature(android.content.pm.PackageManager.FEATURE_NFC)
    }

    private fun hasBluetooth(): Boolean {
        return packageManager.hasSystemFeature(android.content.pm.PackageManager.FEATURE_BLUETOOTH)
    }

    private fun hasGPS(): Boolean {
        return packageManager.hasSystemFeature(android.content.pm.PackageManager.FEATURE_LOCATION_GPS)
    }

    private fun hasFingerprint(): Boolean {
        return packageManager.hasSystemFeature(android.content.pm.PackageManager.FEATURE_FINGERPRINT)
    }

    @SuppressLint("MissingPermission")
    private fun getNetworkType(telephonyManager: TelephonyManager): String {
        return try {
            when (telephonyManager.networkType) {
                TelephonyManager.NETWORK_TYPE_LTE -> "LTE/4G"
                TelephonyManager.NETWORK_TYPE_NR -> "5G"
                TelephonyManager.NETWORK_TYPE_HSDPA, TelephonyManager.NETWORK_TYPE_HSUPA,
                TelephonyManager.NETWORK_TYPE_HSPA, TelephonyManager.NETWORK_TYPE_HSPAP -> "3G"
                TelephonyManager.NETWORK_TYPE_EDGE, TelephonyManager.NETWORK_TYPE_GPRS -> "2G"
                else -> "Unknown"
            }
        } catch (e: Exception) {
            "Unknown"
        }
    }

    private fun getPhoneType(telephonyManager: TelephonyManager): String {
        return when (telephonyManager.phoneType) {
            TelephonyManager.PHONE_TYPE_GSM -> "GSM"
            TelephonyManager.PHONE_TYPE_CDMA -> "CDMA"
            TelephonyManager.PHONE_TYPE_SIP -> "SIP"
            else -> "None"
        }
    }

    private fun getSimState(telephonyManager: TelephonyManager): String {
        return when (telephonyManager.simState) {
            TelephonyManager.SIM_STATE_READY -> "Ready"
            TelephonyManager.SIM_STATE_ABSENT -> "No SIM"
            TelephonyManager.SIM_STATE_PIN_REQUIRED -> "PIN Required"
            TelephonyManager.SIM_STATE_PUK_REQUIRED -> "PUK Required"
            TelephonyManager.SIM_STATE_NETWORK_LOCKED -> "Network Locked"
            else -> "Unknown"
        }
    }

    @SuppressLint("HardwareIds")
    private fun getWifiMacAddress(): String {
        return try {
            "02:00:00:00:00:00" // Privacy protection in Android 6+
        } catch (e: Exception) {
            "Not Available"
        }
    }

    private fun getIPAddress(wifiManager: WifiManager): String {
        return try {
            val ipInt = wifiManager.connectionInfo.ipAddress
            String.format(
                Locale.getDefault(),
                "%d.%d.%d.%d",
                ipInt and 0xff,
                ipInt shr 8 and 0xff,
                ipInt shr 16 and 0xff,
                ipInt shr 24 and 0xff
            )
        } catch (e: Exception) {
            "Not Available"
        }
    }

    private fun getBatteryStatus(status: Int): String {
        return when (status) {
            BatteryManager.BATTERY_STATUS_CHARGING -> "Charging"
            BatteryManager.BATTERY_STATUS_DISCHARGING -> "Discharging"
            BatteryManager.BATTERY_STATUS_FULL -> "Full"
            BatteryManager.BATTERY_STATUS_NOT_CHARGING -> "Not Charging"
            else -> "Unknown"
        }
    }

    private fun getBatteryHealth(health: Int): String {
        return when (health) {
            BatteryManager.BATTERY_HEALTH_GOOD -> "Good"
            BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Overheat"
            BatteryManager.BATTERY_HEALTH_DEAD -> "Dead"
            BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "Over Voltage"
            BatteryManager.BATTERY_HEALTH_COLD -> "Cold"
            else -> "Unknown"
        }
    }

    private fun getBatteryCapacity(batteryManager: BatteryManager): Long {
        return try {
            val chargeCounter = batteryManager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER)
            val capacity = batteryManager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
            if (capacity > 0) {
                (chargeCounter * 100 / capacity).toLong()
            } else {
                0L
            }
        } catch (e: Exception) {
            0L
        }
    }

    private fun getStorageStats(path: File): Triple<String, String, String> {
        val stat = StatFs(path.path)
        val blockSize = stat.blockSizeLong
        val totalBlocks = stat.blockCountLong
        val availableBlocks = stat.availableBlocksLong

        val total = Formatter.formatFileSize(this, totalBlocks * blockSize)
        val available = Formatter.formatFileSize(this, availableBlocks * blockSize)
        val used = Formatter.formatFileSize(this, (totalBlocks - availableBlocks) * blockSize)

        return Triple(total, used, available)
    }

    private fun getExternalStorageStats(): Triple<String, String, String> {
        return if (isExternalStorageAvailable()) {
            getStorageStats(Environment.getExternalStorageDirectory())
        } else {
            Triple("Not Available", "N/A", "N/A")
        }
    }

    private fun isExternalStorageAvailable(): Boolean {
        return Environment.getExternalStorageState() == Environment.MEDIA_MOUNTED
    }

    private fun isExternalStorageWritable(): Boolean {
        return Environment.getExternalStorageState() == Environment.MEDIA_MOUNTED
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}
