package com.mainsim.info

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.telephony.SubscriptionInfo
import android.telephony.SubscriptionManager
import android.telephony.TelephonyManager
import android.view.LayoutInflater
import android.widget.LinearLayout
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import com.google.android.gms.ads.AdView
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView

class SimInfoActivity : AppCompatActivity() {

    private lateinit var layoutSimCards: LinearLayout
    private lateinit var telephonyManager: TelephonyManager
    private lateinit var subscriptionManager: SubscriptionManager
    private lateinit var adView: AdView

    private val PERMISSION_REQUEST_CODE = 100

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_sim_info)

        setSupportActionBar(findViewById(R.id.toolbar))
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        // Load ads
        loadBannerAd()
        AdManager.loadInterstitialAd(this)

        layoutSimCards = findViewById(R.id.layoutSimCards)
        telephonyManager = getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager
        subscriptionManager = getSystemService(Context.TELEPHONY_SUBSCRIPTION_SERVICE) as SubscriptionManager

        // Quick Action Cards with Interstitial Ads
        findViewById<MaterialCardView>(R.id.cardNetworkSettings).setOnClickListener {
            AdManager.showInterstitialAd(this) {
                openNetworkSettings()
            }
        }

        findViewById<MaterialCardView>(R.id.cardDataSettings).setOnClickListener {
            AdManager.showInterstitialAd(this) {
                openDataSettings()
            }
        }

        findViewById<MaterialCardView>(R.id.cardSimManager).setOnClickListener {
            AdManager.showInterstitialAd(this) {
                openSimManager()
            }
        }

        // Check permissions and load SIM info
        if (checkPermissions()) {
            loadSimInfo()
        } else {
            requestPermissions()
        }
    }

    private fun loadBannerAd() {
        try {
            val adContainer = findViewById<LinearLayout>(R.id.adContainer)
            adView = AdManager.createBannerAd(this)
            adContainer.addView(adView)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun checkPermissions(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            ActivityCompat.checkSelfPermission(this, Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    private fun requestPermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(
                    Manifest.permission.READ_PHONE_STATE,
                    Manifest.permission.READ_SMS,
                    Manifest.permission.MODIFY_PHONE_STATE
                ),
                PERMISSION_REQUEST_CODE
            )
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == PERMISSION_REQUEST_CODE) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                loadSimInfo()
                Toast.makeText(this, "Permission granted", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "Permission required to view SIM information", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun loadSimInfo() {
        layoutSimCards.removeAllViews()

        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.READ_PHONE_STATE) != PackageManager.PERMISSION_GRANTED) {
            return
        }

        val subscriptionInfoList: List<SubscriptionInfo>? = subscriptionManager.activeSubscriptionInfoList

        if (subscriptionInfoList.isNullOrEmpty()) {
            showNoSimMessage()
            return
        }

        subscriptionInfoList.forEachIndexed { index, subscriptionInfo ->
            addSimCardView(subscriptionInfo, index)
        }
    }

    private fun addSimCardView(subscriptionInfo: SubscriptionInfo, index: Int) {
        val inflater = LayoutInflater.from(this)
        val simCardView = inflater.inflate(R.layout.sim_card_item, layoutSimCards, false)

        // Set SIM slot
        val tvSimSlot = simCardView.findViewById<TextView>(R.id.tvSimSlot)
        tvSimSlot.text = "SIM ${index + 1}"

        // Set SIM state
        val tvSimState = simCardView.findViewById<TextView>(R.id.tvSimState)
        val simState = getSimState(index)
        tvSimState.text = simState.first
        tvSimState.setTextColor(simState.second)

        // Set badge
        val tvSimBadge = simCardView.findViewById<TextView>(R.id.tvSimBadge)
        tvSimBadge.text = if (subscriptionInfo.subscriptionId == SubscriptionManager.getDefaultDataSubscriptionId()) "Active" else "Standby"

        // Set carrier name
        val tvCarrierName = simCardView.findViewById<TextView>(R.id.tvCarrierName)
        tvCarrierName.text = subscriptionInfo.carrierName?.toString() ?: "Unknown"

        // Set phone number
        val tvPhoneNumber = simCardView.findViewById<TextView>(R.id.tvPhoneNumber)
        val phoneNumber = subscriptionInfo.number
        tvPhoneNumber.text = if (phoneNumber.isNullOrEmpty()) "Not available" else phoneNumber

        // Set country
        val tvCountry = simCardView.findViewById<TextView>(R.id.tvCountry)
        tvCountry.text = "${subscriptionInfo.countryIso?.uppercase()} (${subscriptionInfo.mcc})"

        // Set serial number
        val tvSerial = simCardView.findViewById<TextView>(R.id.tvSerial)
        tvSerial.text = subscriptionInfo.iccId ?: "Unknown"

        // Network Type Radio Group
        val rgNetworkType = simCardView.findViewById<RadioGroup>(R.id.rgNetworkType)
        val btnApplyNetwork = simCardView.findViewById<MaterialButton>(R.id.btnApplyNetwork)

        // Set up Apply button with Interstitial Ad
        btnApplyNetwork.setOnClickListener {
            val selectedNetworkMode = when (rgNetworkType.checkedRadioButtonId) {
                R.id.rbLteOnly -> "LTE/4G Only"
                R.id.rb5gOnly -> "5G/NR Only"
                R.id.rbLte5g -> "LTE/5G"
                R.id.rb3gOnly -> "3G Only"
                R.id.rbAuto -> "Automatic"
                else -> "Automatic"
            }

            // Show interstitial ad before applying network settings
            AdManager.showInterstitialAd(this) {
                applyNetworkSettings(selectedNetworkMode, subscriptionInfo.subscriptionId)
            }
        }

        layoutSimCards.addView(simCardView)
    }

    private fun getSimState(slotIndex: Int): Pair<String, Int> {
        return try {
            val simState = telephonyManager.simState
            when (simState) {
                TelephonyManager.SIM_STATE_READY ->
                    Pair("Ready", getColor(android.R.color.holo_green_dark))
                TelephonyManager.SIM_STATE_ABSENT ->
                    Pair("No SIM", getColor(android.R.color.holo_red_dark))
                TelephonyManager.SIM_STATE_PIN_REQUIRED,
                TelephonyManager.SIM_STATE_PUK_REQUIRED ->
                    Pair("Locked", getColor(android.R.color.holo_orange_dark))
                TelephonyManager.SIM_STATE_NETWORK_LOCKED ->
                    Pair("Network Locked", getColor(android.R.color.holo_orange_dark))
                else ->
                    Pair("Unknown", getColor(android.R.color.darker_gray))
            }
        } catch (e: Exception) {
            Pair("Unknown", getColor(android.R.color.darker_gray))
        }
    }

    private fun applyNetworkSettings(networkMode: String, subscriptionId: Int) {
        var opened = false

        // Method 1: Try opening RadioInfo activity
        if (!opened) {
            try {
                val intent = Intent(Intent.ACTION_MAIN)
                intent.setClassName("com.android.phone", "com.android.phone.settings.RadioInfo")
                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
                startActivity(intent)
                opened = true
                Toast.makeText(
                    this,
                    "Opening network settings for $networkMode",
                    Toast.LENGTH_SHORT
                ).show()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        // Method 2: Try Testing Settings
        if (!opened) {
            try {
                val intent = Intent("android.intent.action.MAIN")
                intent.setClassName("com.android.settings", "com.android.settings.TestingSettings")
                startActivity(intent)
                opened = true
                Toast.makeText(
                    this,
                    "Opening testing menu for $networkMode",
                    Toast.LENGTH_SHORT
                ).show()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        // Method 3: Try dialer code
        if (!opened) {
            try {
                val intent = Intent(Intent.ACTION_DIAL)
                intent.data = Uri.parse("tel:*#*#4636#*#*")
                startActivity(intent)
                opened = true
                Toast.makeText(
                    this,
                    "Dial *#*#4636#*#* to access network settings\nThen select: $networkMode",
                    Toast.LENGTH_LONG
                ).show()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        // Method 4: Try Network Operator Settings
        if (!opened) {
            try {
                val intent = Intent(Settings.ACTION_NETWORK_OPERATOR_SETTINGS)
                startActivity(intent)
                opened = true
                Toast.makeText(
                    this,
                    "Opening network settings\nManually select: $networkMode",
                    Toast.LENGTH_LONG
                ).show()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        // Method 5: Last resort - open wireless settings
        if (!opened) {
            try {
                val intent = Intent(Settings.ACTION_WIRELESS_SETTINGS)
                startActivity(intent)
                Toast.makeText(
                    this,
                    "Please navigate to Mobile Networks and select: $networkMode",
                    Toast.LENGTH_LONG
                ).show()
            } catch (e: Exception) {
                Toast.makeText(
                    this,
                    "Unable to open network settings on this device.\n" +
                            "Network forcing may not be supported by your manufacturer.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun showNoSimMessage() {
        val textView = TextView(this)
        textView.text = "No SIM cards detected"
        textView.textSize = 16f
        textView.setTextColor(getColor(android.R.color.darker_gray))
        textView.setPadding(32, 32, 32, 32)
        layoutSimCards.addView(textView)
    }

    private fun openNetworkSettings() {
        try {
            val intent = Intent(Settings.ACTION_NETWORK_OPERATOR_SETTINGS)
            startActivity(intent)
        } catch (e: Exception) {
            try {
                val intent = Intent(Settings.ACTION_WIRELESS_SETTINGS)
                startActivity(intent)
            } catch (ex: Exception) {
                Toast.makeText(this, "Unable to open network settings", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun openDataSettings() {
        try {
            val intent = Intent(Settings.ACTION_DATA_ROAMING_SETTINGS)
            startActivity(intent)
        } catch (e: Exception) {
            try {
                val intent = Intent(Settings.ACTION_WIRELESS_SETTINGS)
                startActivity(intent)
            } catch (ex: Exception) {
                Toast.makeText(this, "Unable to open data settings", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun openSimManager() {
        try {
            val intent = Intent(Settings.ACTION_WIRELESS_SETTINGS)
            startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(this, "Unable to open SIM manager", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }

    // AdMob lifecycle methods
    override fun onPause() {
        adView.pause()
        super.onPause()
    }

    override fun onResume() {
        super.onResume()
        adView.resume()
        // Reload interstitial ad for next use
        AdManager.loadInterstitialAd(this)
    }

    override fun onDestroy() {
        adView.destroy()
        super.onDestroy()
    }
}
