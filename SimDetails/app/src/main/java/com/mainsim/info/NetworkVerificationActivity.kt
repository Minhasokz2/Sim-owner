package com.mainsim.info

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.google.android.gms.ads.AdView
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView

class NetworkVerificationActivity : AppCompatActivity() {

    private lateinit var spinnerCountryCode: Spinner
    private lateinit var etPhoneNumber: EditText
    private lateinit var btnDetectNetwork: MaterialButton
    private lateinit var cardSuccess: MaterialCardView
    private lateinit var cardNetworkResult: MaterialCardView
    private lateinit var tvNetworkName: TextView
    private lateinit var tvCountry: TextView
    private lateinit var tvBalanceCode: TextView
    private lateinit var tvCustomerCare: TextView
    private lateinit var btnOpenApp: MaterialButton
    private lateinit var layoutBalanceCheck: LinearLayout
    private lateinit var layoutCustomerCare: LinearLayout

    private var currentNetwork: NetworkOperator? = null
    private lateinit var adView: AdView


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_network_verification)

        // Initialize views
        spinnerCountryCode = findViewById(R.id.spinnerCountryCode)
        etPhoneNumber = findViewById(R.id.etPhoneNumber)
        btnDetectNetwork = findViewById(R.id.btnDetectNetwork)
        cardSuccess = findViewById(R.id.cardSuccess)
        cardNetworkResult = findViewById(R.id.cardNetworkResult)
        tvNetworkName = findViewById(R.id.tvNetworkName)
        tvCountry = findViewById(R.id.tvCountry)
        tvBalanceCode = findViewById(R.id.tvBalanceCode)
        tvCustomerCare = findViewById(R.id.tvCustomerCare)
        btnOpenApp = findViewById(R.id.btnOpenApp)
        layoutBalanceCheck = findViewById(R.id.layoutBalanceCheck)
        layoutCustomerCare = findViewById(R.id.layoutCustomerCare)

        loadBannerAd()

        // Setup toolbar
        setSupportActionBar(findViewById(R.id.toolbar))
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        // Setup country code spinner
        setupCountryCodeSpinner()

        // Detect Network button click
        btnDetectNetwork.setOnClickListener {
            val phoneNumber = etPhoneNumber.text.toString().trim()

            if (phoneNumber.isEmpty()) {
                Toast.makeText(this, "Please enter a phone number", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (phoneNumber.length < 10) {
                Toast.makeText(this, "Please enter a valid phone number", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            detectNetwork(phoneNumber)
        }

        // Balance check click
        layoutBalanceCheck.setOnClickListener {
            currentNetwork?.let { network ->
                dialUSSDCode(network.balanceCheckCode)
            }
        }

        // Customer care click
        layoutCustomerCare.setOnClickListener {
            currentNetwork?.let { network ->
                callCustomerCare(network.customerCare)
            }
        }

        // Official app button click
        btnOpenApp.setOnClickListener {
            currentNetwork?.let { network ->
                openOfficialApp(network.appPackage)
            }
        }
    }

    private fun setupCountryCodeSpinner() {
        val countryCodes = arrayOf("+92")
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, countryCodes)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerCountryCode.adapter = adapter
    }
    private fun loadBannerAd() {
        val adContainer = findViewById<LinearLayout>(R.id.adContainer)
        adView = AdManager.createBannerAd(this)
        adContainer.addView(adView)
    }
    private fun detectNetwork(phoneNumber: String) {
        // Get first 4 digits for network detection
        val prefix = if (phoneNumber.length >= 4) phoneNumber.substring(0, 4) else phoneNumber

        currentNetwork = when {
            prefix.startsWith("03") -> {
                when (prefix.substring(0, 4)) {
                    "0300", "0301", "0302", "0303", "0304", "0305", "0306", "0307", "0308", "0309" ->
                        NetworkOperator.JAZZ
                    "0310", "0311", "0312", "0313", "0314", "0315", "0316", "0317", "0318" ->
                        NetworkOperator.ZONG
                    "0320", "0321", "0322", "0323", "0324", "0325" ->
                        NetworkOperator.TELENOR
                    "0330", "0331", "0332", "0333", "0334", "0335", "0336", "0337" ->
                        NetworkOperator.UFONE
                    "0340", "0341", "0342", "0343", "0344", "0345", "0346", "0347" ->
                        NetworkOperator.JAZZ // Warid merged with Jazz
                    else -> null
                }
            }
            else -> null
        }

        if (currentNetwork != null) {
            showNetworkResult(currentNetwork!!)
        } else {
            Toast.makeText(this, "Unable to detect network. Please check the number.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun showNetworkResult(network: NetworkOperator) {
        // Show success message
        cardSuccess.visibility = View.VISIBLE

        // Show result card
        cardNetworkResult.visibility = View.VISIBLE

        // Set network details
        tvNetworkName.text = network.networkName
        tvCountry.text = "Pakistan (+92)"
        tvBalanceCode.text = network.balanceCheckCode
        tvCustomerCare.text = network.customerCare
        btnOpenApp.text = "Open ${network.networkName} App"

        // Scroll to result
        findViewById<androidx.core.widget.NestedScrollView>(R.id.nestedScrollView)?.post {
            findViewById<androidx.core.widget.NestedScrollView>(R.id.nestedScrollView)?.smoothScrollTo(0, cardSuccess.top)
        }
    }

    private fun dialUSSDCode(code: String) {
        try {
            val intent = Intent(Intent.ACTION_DIAL)
            intent.data = Uri.parse("tel:${Uri.encode(code)}")
            startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(this, "Unable to dial USSD code", Toast.LENGTH_SHORT).show()
        }
    }

    private fun callCustomerCare(number: String) {
        try {
            val intent = Intent(Intent.ACTION_DIAL)
            intent.data = Uri.parse("tel:$number")
            startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(this, "Unable to make call", Toast.LENGTH_SHORT).show()
        }
    }

    private fun openOfficialApp(packageName: String) {
        try {
            val intent = packageManager.getLaunchIntentForPackage(packageName)
            if (intent != null) {
                startActivity(intent)
            } else {
                // Open Play Store if app not installed
                val playStoreIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$packageName"))
                startActivity(playStoreIntent)
            }
        } catch (e: Exception) {
            Toast.makeText(this, "Unable to open app", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}

// Network Operator Data Class - FIXED
enum class NetworkOperator(
    val networkName: String,
    val balanceCheckCode: String,
    val customerCare: String,
    val appPackage: String
) {
    JAZZ("Jazz", "*111#", "111", "com.jazz.jazzworld"),
    ZONG("Zong", "*222#", "310", "com.zong.myapp"),
    TELENOR("Telenor", "*444#", "345", "com.telenor.pakistan"),
    UFONE("Ufone", "*124#", "333", "com.ufone.selfcare")
}
