package com.mainsim.info

import android.app.Dialog
import android.os.Bundle
import android.util.Log
import android.view.Window
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.gms.ads.AdView
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import org.json.JSONArray
import org.json.JSONObject
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class SimDetailsActivity : AppCompatActivity() {

    private lateinit var etMobileNumber: TextInputEditText
    private lateinit var btnSearchData: MaterialButton
    private lateinit var tvNoData: TextView
    private lateinit var adView: AdView
    private val TAG = "SimDetailsActivity"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_sim_details)

        // Initialize views
        etMobileNumber = findViewById(R.id.etMobileNumber)
        btnSearchData = findViewById(R.id.btnSearchData)
        tvNoData = findViewById(R.id.tvNoData)

        // Setup toolbar
        setSupportActionBar(findViewById(R.id.toolbar))
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        // Load banner ad
        loadBannerAd()

        // Load interstitial ad for next use
        AdManager.loadInterstitialAd(this)

        // Search button click listener with Interstitial Ad
        btnSearchData.setOnClickListener {
            val phoneNumber = etMobileNumber.text.toString().trim()

            if (phoneNumber.isEmpty()) {
                Toast.makeText(this, "Please enter a mobile number", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (phoneNumber.length < 10) {
                Toast.makeText(this, "Please enter a valid mobile number", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // Show interstitial ad before searching
            AdManager.showInterstitialAd(this) {
                // This code runs after ad is closed or if ad is not ready
                searchPhoneNumber(phoneNumber)
            }
        }
    }

    private fun loadBannerAd() {
        try {
            val adContainer = findViewById<LinearLayout>(R.id.adContainer)
            adView = AdManager.createBannerAd(this)
            adContainer.addView(adView)
            Log.d(TAG, "Banner ad loaded successfully")
        } catch (e: Exception) {
            Log.e(TAG, "Error loading banner ad: ${e.message}")
        }
    }

    private fun searchPhoneNumber(phoneNumber: String) {
        btnSearchData.isEnabled = false
        btnSearchData.text = "Searching..."
        tvNoData.text = "Searching data..."

        RetrofitClient.apiService.searchNumber(phoneNumber).enqueue(object : Callback<String> {
            override fun onResponse(call: Call<String>, response: Response<String>) {
                btnSearchData.isEnabled = true
                btnSearchData.text = "Search Data"

                if (response.isSuccessful) {
                    var responseString = response.body()
                    Log.d(TAG, "Original Server Response: $responseString")

                    if (responseString.isNullOrBlank()) {
                        handleNoData("Empty response from server")
                        return
                    }

                    // Clean up the response - remove "Mobile response:" prefix if present
                    if (responseString.contains("Mobile response:")) {
                        responseString = responseString.substringAfter("Mobile response:").trim()
                        Log.d(TAG, "Cleaned Response: $responseString")
                    }

                    try {
                        // Check if the response is a JSON array
                        if (responseString.startsWith("[")) {
                            Log.d(TAG, "Parsing as JSON Array")
                            parseAndShowJsonArray(phoneNumber, responseString)
                        } else if (responseString.startsWith("{")) {
                            Log.d(TAG, "Parsing as JSON Object")
                            parseAndShowJsonObject(phoneNumber, responseString)
                        } else {
                            Log.d(TAG, "Not valid JSON, showing raw response")
                            showRawResponse(phoneNumber, responseString)
                        }
                    } catch (e: Exception) {
                        Log.e(TAG, "JSON parsing error", e)
                        handleNoData("Invalid data format from server: ${e.message}")
                    }
                } else {
                    handleNoData("Error: ${response.code()}")
                }
            }

            override fun onFailure(call: Call<String>, t: Throwable) {
                btnSearchData.isEnabled = true
                btnSearchData.text = "Search Data"
                Log.e(TAG, "API Failure: ${t.message}", t)
                handleNoData("Network error: ${t.message}")
            }
        })
    }

    // Detect operator based on Pakistan mobile number prefixes
    private fun detectOperator(phoneNumber: String): String {
        // Remove any non-digit characters and country code if present
        val cleanNumber = phoneNumber.replace(Regex("[^0-9]"), "")
        val number = if (cleanNumber.startsWith("92")) {
            cleanNumber.substring(2)
        } else if (cleanNumber.startsWith("0")) {
            cleanNumber.substring(1)
        } else {
            cleanNumber
        }

        // Get first 3 digits for operator detection
        if (number.length < 3) return "Unknown"
        val prefix = number.substring(0, 3)

        return when (prefix) {
            // Jazz (Mobilink + Warid merged)
            "300", "301", "302", "303", "304", "305", "306", "307", "308", "309",
            "320", "321", "322", "323", "324" -> "Jazz"

            // Zong
            "311", "312", "313", "314", "315", "316", "317", "318" -> "Zong"

            // Telenor
            "340", "341", "342", "343", "344", "345", "346", "347" -> "Telenor"

            // Ufone
            "330", "331", "332", "333", "334", "335", "336", "337" -> "Ufone"

            // SCOM (AJK & Northern Areas)
            "355" -> "SCOM"

            // Check with 4 digits for more accuracy
            else -> {
                if (number.length >= 4) {
                    val prefix4 = number.substring(0, 4)
                    when (prefix4) {
                        "3700", "3701", "3702", "3703", "3704" -> "Zong"
                        else -> "Unknown"
                    }
                } else {
                    "Unknown"
                }
            }
        }
    }

    private fun parseAndShowJsonArray(phoneNumber: String, responseString: String) {
        try {
            val jsonArray = JSONArray(responseString)
            Log.d(TAG, "JSON Array length: ${jsonArray.length()}")

            if (jsonArray.length() > 0) {
                val jsonObject = jsonArray.getJSONObject(0)
                Log.d(TAG, "First JSON Object: $jsonObject")

                // Extract fields with different possible key names
                val name = jsonObject.optString("nam",
                    jsonObject.optString("name", "N/A"))
                val cnic = jsonObject.optString("cni",
                    jsonObject.optString("cnic", "N/A"))
                val address = jsonObject.optString("adr",
                    jsonObject.optString("address", "N/A"))
                val number = jsonObject.optString("nbr",
                    jsonObject.optString("number", phoneNumber))

                Log.d(TAG, "Parsed Data - Name: $name, CNIC: $cnic, Address: $address, Number: $number")

                // Detect operator from phone number
                val operator = detectOperator(number)
                Log.d(TAG, "Detected Operator: $operator")

                // Create SimDataResponse object with operator
                val simData = SimDataResponse(
                    phoneNumber = number,
                    name = name,
                    cnic = cnic,
                    address = address
                )

                showResultDialog(simData, operator)
                tvNoData.text = "Data found!"
            } else {
                handleNoData("No data found in response")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error parsing JSON array: ${e.message}", e)
            e.printStackTrace()
            handleNoData("Error parsing response: ${e.message}")
        }
    }

    private fun parseAndShowJsonObject(phoneNumber: String, responseString: String) {
        try {
            val jsonObject = JSONObject(responseString)
            Log.d(TAG, "JSON Object: $jsonObject")

            // Extract fields with different possible key names
            val name = jsonObject.optString("nam",
                jsonObject.optString("name", "N/A"))
            val cnic = jsonObject.optString("cni",
                jsonObject.optString("cnic", "N/A"))
            val address = jsonObject.optString("adr",
                jsonObject.optString("address", "N/A"))
            val number = jsonObject.optString("nbr",
                jsonObject.optString("number", phoneNumber))

            Log.d(TAG, "Parsed Data - Name: $name, CNIC: $cnic, Address: $address, Number: $number")

            // Detect operator from phone number
            val operator = detectOperator(number)
            Log.d(TAG, "Detected Operator: $operator")

            // Create SimDataResponse object
            val simData = SimDataResponse(
                phoneNumber = number,
                name = name,
                cnic = cnic,
                address = address
            )

            showResultDialog(simData, operator)
            tvNoData.text = "Data found!"
        } catch (e: Exception) {
            Log.e(TAG, "Error parsing JSON object: ${e.message}", e)
            e.printStackTrace()
            handleNoData("Error parsing response: ${e.message}")
        }
    }

    private fun showRawResponse(phoneNumber: String, responseString: String) {
        Log.d(TAG, "Showing raw response")
        val operator = detectOperator(phoneNumber)

        val dialog = Dialog(this)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.setContentView(R.layout.result)
        dialog.setCancelable(true)

        dialog.findViewById<TextView>(R.id.tvPhoneNumber).text = phoneNumber
        dialog.findViewById<TextView>(R.id.nmbrname).text = responseString
        dialog.findViewById<TextView>(R.id.tvLocation).text = "N/A"
        dialog.findViewById<TextView>(R.id.tvCnic).text = "N/A"
        dialog.findViewById<TextView>(R.id.tvOperator).text = operator

        dialog.findViewById<Button>(R.id.btnClose).setOnClickListener {
            AdManager.showInterstitialAd(this){
                dialog.dismiss()
            }

        }

        dialog.findViewById<Button>(R.id.btnFind).setOnClickListener {
            AdManager.showInterstitialAd(this){
                dialog.dismiss()
            }

        }


        dialog.show()
        dialog.window?.setLayout(
            (resources.displayMetrics.widthPixels * 0.9).toInt(),
            android.view.ViewGroup.LayoutParams.WRAP_CONTENT
        )

        tvNoData.text = "Raw response displayed"
    }

    private fun handleNoData(message: String) {
        tvNoData.text = message
        Toast.makeText(this@SimDetailsActivity, message, Toast.LENGTH_SHORT).show()
    }


    private fun showResultDialog(simData: SimDataResponse, operator: String = "Unknown") {

        Log.d(TAG, "Showing result dialog with data: $simData, Operator: $operator")
        val dialog = Dialog(this)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.setContentView(R.layout.result)
        dialog.setCancelable(true)

        // Set the data from SimDataResponse object
        val phoneNumber = simData.phoneNumber ?: "N/A"
        val name = simData.name ?: "N/A"
        val address = simData.address?.replace("\\r", "")?.replace("\\n", "\n")?.trim() ?: "N/A"
        val cnic = simData.cnic ?: "N/A"

        Log.d(TAG, "Setting TextView values - Phone: $phoneNumber, Name: $name, Address: $address, CNIC: $cnic, Operator: $operator")

        dialog.findViewById<TextView>(R.id.tvPhoneNumber).text = phoneNumber
        dialog.findViewById<TextView>(R.id.nmbrname).text = name
        dialog.findViewById<TextView>(R.id.tvLocation).text = address
        dialog.findViewById<TextView>(R.id.tvCnic).text = cnic
        dialog.findViewById<TextView>(R.id.tvOperator).text = operator

        // Get the search address TextView (initially hidden)
        val searchAddressTextView = dialog.findViewById<TextView>(R.id.searchaddress)
        val cta = dialog.findViewById<TextView>(R.id.cta)

        // Close button
        dialog.findViewById<Button>(R.id.btnClosed).setOnClickListener {
            AdManager.showInterstitialAd(this) {
                dialog.dismiss()
            }
        }

        // Find Location button - Show random Pakistan address
        dialog.findViewById<Button>(R.id.btnFind).setOnClickListener {
            AdManager.showInterstitialAd(this) {
                // Get random location
                val randomLocation = getRandomPakistanLocation()

                // Show in the TextView
                searchAddressTextView.text = randomLocation
                searchAddressTextView.visibility = android.view.View.VISIBLE

                cta.visibility = android.view.View.VISIBLE


                // Optional: Show toast
            }
        }

        dialog.show()
        dialog.window?.setLayout(
            (resources.displayMetrics.widthPixels * 0.9).toInt(),
            android.view.ViewGroup.LayoutParams.WRAP_CONTENT
        )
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



    private fun getRandomPakistanLocation(): String {
        val locations = listOf(
            // ========== PUNJAB ==========

            // Lahore Division
            "House No. 123, Street 5, DHA Phase 6, Lahore, Punjab, Pakistan",
            "Flat 45, Gulberg III, Main Boulevard, Lahore, Punjab, Pakistan",
            "Plot 78, Model Town Extension, Lahore, Punjab, Pakistan",
            "Apartment 12B, Bahria Town Phase 8, Lahore, Punjab, Pakistan",
            "House 456, Block G, Johar Town, Lahore, Punjab, Pakistan",
            "Shop 23, Liberty Market, Gulberg, Lahore, Punjab, Pakistan",
            "Residence 89, Garden Town, Lahore, Punjab, Pakistan",
            "Office 301, MM Alam Road, Gulberg, Lahore, Punjab, Pakistan",
            "House 234, Cavalry Ground, Lahore Cantt, Lahore, Punjab, Pakistan",
            "Villa 67, Lake City, Lahore, Punjab, Pakistan",
            "House 345, Wapda Town Phase 1, Lahore, Punjab, Pakistan",
            "Flat 123, Valencia Town, Lahore, Punjab, Pakistan",
            "Office 205, Faisal Town, Lahore, Punjab, Pakistan",
            "House 567, Township, Lahore, Punjab, Pakistan",
            "Shop 89, Anarkali Bazaar, Lahore, Punjab, Pakistan",

            "House 234, Mall Road, Kasur, Punjab, Pakistan",
            "Flat 56, Model Town, Kasur, Punjab, Pakistan",
            "Shop 78, Railway Road, Kasur, Punjab, Pakistan",

            "House 123, Sher Shah Road, Sheikhupura, Punjab, Pakistan",
            "Office 45, Cantt Area, Sheikhupura, Punjab, Pakistan",
            "Flat 67, Civil Lines, Sheikhupura, Punjab, Pakistan",

            "House 345, Main Bazaar, Nankana Sahib, Punjab, Pakistan",
            "Shop 89, Station Road, Nankana Sahib, Punjab, Pakistan",

            "House 456, City Area, Okara, Punjab, Pakistan",
            "Flat 234, Model Town, Okara, Punjab, Pakistan",
            "Office 78, Railway Road, Okara, Punjab, Pakistan",

            // Rawalpindi Division
            "House 234, Satellite Town, Rawalpindi, Punjab, Pakistan",
            "Flat 12, Askari 10, Rawalpindi, Punjab, Pakistan",
            "Shop 45, Saddar Bazaar, Rawalpindi, Punjab, Pakistan",
            "Office 201, Commercial Market, Rawalpindi, Punjab, Pakistan",
            "House 678, Bahria Town Phase 8, Rawalpindi, Punjab, Pakistan",
            "Apartment 5D, PWD Housing Scheme, Rawalpindi, Punjab, Pakistan",
            "Residence 123, Westridge, Rawalpindi, Punjab, Pakistan",
            "Villa 456, DHA Phase 2, Rawalpindi, Punjab, Pakistan",
            "House 345, Chaklala Scheme 3, Rawalpindi, Punjab, Pakistan",
            "Flat 89, New Lalazar, Rawalpindi, Punjab, Pakistan",

            "House 567, Main Road, Attock, Punjab, Pakistan",
            "Shop 123, Kamra Bazaar, Attock, Punjab, Pakistan",
            "Office 234, Civil Lines, Attock, Punjab, Pakistan",

            "House 456, Talagang Road, Chakwal, Punjab, Pakistan",
            "Flat 78, City Centre, Chakwal, Punjab, Pakistan",
            "Shop 90, Main Bazaar, Chakwal, Punjab, Pakistan",

            "House 234, GT Road, Jhelum, Punjab, Pakistan",
            "Villa 456, Cantt Area, Jhelum, Punjab, Pakistan",
            "Office 123, Civil Lines, Jhelum, Punjab, Pakistan",
            "Flat 567, Satellite Town, Jhelum, Punjab, Pakistan",

            // Faisalabad Division
            "House 345, Susan Road, Faisalabad, Punjab, Pakistan",
            "Shop 67, D Ground, Faisalabad, Punjab, Pakistan",
            "Flat 23, Madina Town, Faisalabad, Punjab, Pakistan",
            "Office 102, Peoples Colony, Faisalabad, Punjab, Pakistan",
            "House 789, Kohinoor City, Faisalabad, Punjab, Pakistan",
            "Villa 234, Eden Garden, Faisalabad, Punjab, Pakistan",
            "Apartment 456, Millat Town, Faisalabad, Punjab, Pakistan",
            "House 678, Gulberg Colony, Faisalabad, Punjab, Pakistan",
            "Shop 345, Ghanta Ghar Bazaar, Faisalabad, Punjab, Pakistan",

            "House 123, GT Road, Chiniot, Punjab, Pakistan",
            "Shop 45, Main Bazaar, Chiniot, Punjab, Pakistan",
            "Flat 67, Model Town, Chiniot, Punjab, Pakistan",

            "House 234, Jhang Road, Jhang, Punjab, Pakistan",
            "Office 56, Civil Lines, Jhang, Punjab, Pakistan",
            "Shop 78, Station Road, Jhang, Punjab, Pakistan",

            "House 345, Samundri Road, Toba Tek Singh, Punjab, Pakistan",
            "Flat 89, City Area, Toba Tek Singh, Punjab, Pakistan",

            // Gujranwala Division
            "House 123, Civil Lines, Gujranwala, Punjab, Pakistan",
            "Flat 456, Model Town, Gujranwala, Punjab, Pakistan",
            "Office 234, GT Road, Gujranwala, Punjab, Pakistan",
            "Shop 567, Satellite Town, Gujranwala, Punjab, Pakistan",
            "House 890, Peoples Colony, Gujranwala, Punjab, Pakistan",

            "House 234, Jinnah Road, Gujrat, Punjab, Pakistan",
            "Residence 89, Model Town, Gujrat, Punjab, Pakistan",
            "Shop 456, Main Bazaar, Gujrat, Punjab, Pakistan",
            "Office 123, Civil Lines, Gujrat, Punjab, Pakistan",

            "House 567, GT Road, Mandi Bahauddin, Punjab, Pakistan",
            "Flat 234, Satellite Town, Mandi Bahauddin, Punjab, Pakistan",
            "Shop 89, Main Bazaar, Mandi Bahauddin, Punjab, Pakistan",

            "House 345, Hafizabad Road, Hafizabad, Punjab, Pakistan",
            "Office 678, City Centre, Hafizabad, Punjab, Pakistan",

            "House 123, Daska Road, Narowal, Punjab, Pakistan",
            "Flat 456, Model Town, Narowal, Punjab, Pakistan",

            // Sialkot Division
            "Flat 45, Model Town, Sialkot, Punjab, Pakistan",
            "House 123, Cantt Road, Sialkot, Punjab, Pakistan",
            "Office 234, Paris Road, Sialkot, Punjab, Pakistan",
            "Shop 567, Kutchery Road, Sialkot, Punjab, Pakistan",
            "House 890, Satellite Town, Sialkot, Punjab, Pakistan",
            "Villa 345, Defence Road, Sialkot, Punjab, Pakistan",

            // Sargodha Division
            "House 567, Satellite Town, Sargodha, Punjab, Pakistan",
            "Flat 234, University Road, Sargodha, Punjab, Pakistan",
            "Office 456, Civil Lines, Sargodha, Punjab, Pakistan",
            "Shop 789, Jail Road, Sargodha, Punjab, Pakistan",
            "House 123, Cantt Area, Sargodha, Punjab, Pakistan",

            "House 345, Main Road, Khushab, Punjab, Pakistan",
            "Shop 567, City Centre, Khushab, Punjab, Pakistan",
            "Flat 789, Model Town, Khushab, Punjab, Pakistan",

            "House 234, Mianwali Road, Mianwali, Punjab, Pakistan",
            "Office 456, Cantt Area, Mianwali, Punjab, Pakistan",

            "House 567, Main Bazaar, Bhakkar, Punjab, Pakistan",
            "Shop 890, Station Road, Bhakkar, Punjab, Pakistan",

            // Multan Division
            "House 456, Cantt, Multan, Punjab, Pakistan",
            "Flat 34, Gulgasht Colony, Multan, Punjab, Pakistan",
            "Shop 12, Hussain Agahi Bazaar, Multan, Punjab, Pakistan",
            "Residence 234, Bosan Road, Multan, Punjab, Pakistan",
            "Villa 67, DHA Multan, Punjab, Pakistan",
            "Office 345, Abdali Road, Multan, Punjab, Pakistan",
            "House 678, Shah Rukn-e-Alam Colony, Multan, Punjab, Pakistan",
            "Apartment 890, New Multan, Multan, Punjab, Pakistan",

            "House 234, Vehari Road, Vehari, Punjab, Pakistan",
            "Shop 456, Main Bazaar, Vehari, Punjab, Pakistan",
            "Flat 678, Model Town, Vehari, Punjab, Pakistan",

            "House 345, Khanewal Road, Khanewal, Punjab, Pakistan",
            "Office 567, Railway Road, Khanewal, Punjab, Pakistan",

            "House 456, Main Road, Lodhran, Punjab, Pakistan",
            "Shop 789, City Centre, Lodhran, Punjab, Pakistan",

            // Bahawalpur Division
            "Office 201, Cantt Area, Bahawalpur, Punjab, Pakistan",
            "House 345, Model Town A, Bahawalpur, Punjab, Pakistan",
            "Flat 567, Satellite Town, Bahawalpur, Punjab, Pakistan",
            "Shop 789, Farid Gate, Bahawalpur, Punjab, Pakistan",
            "Villa 234, DHA Bahawalpur, Punjab, Pakistan",

            "House 456, Fort Abbas Road, Bahawalnagar, Punjab, Pakistan",
            "Shop 678, Main Bazaar, Bahawalnagar, Punjab, Pakistan",

            "House 234, Bahawalpur Road, Rahim Yar Khan, Punjab, Pakistan",
            "Flat 567, Model Town, Rahim Yar Khan, Punjab, Pakistan",
            "Office 890, Sadiq Abad Road, Rahim Yar Khan, Punjab, Pakistan",

            // Sahiwal Division
            "House 234, Farid Town, Sahiwal, Punjab, Pakistan",
            "Flat 456, High Street, Sahiwal, Punjab, Pakistan",
            "Office 678, Railway Road, Sahiwal, Punjab, Pakistan",

            "House 345, Main Road, Pakpattan, Punjab, Pakistan",
            "Shop 567, City Centre, Pakpattan, Punjab, Pakistan",

            "House 456, Okara Road, Okara, Punjab, Pakistan",
            "Flat 789, Satellite Town, Okara, Punjab, Pakistan",

            // Dera Ghazi Khan Division
            "House 234, Canal Road, Dera Ghazi Khan, Punjab, Pakistan",
            "Flat 456, Model Town, Dera Ghazi Khan, Punjab, Pakistan",
            "Office 678, Jampur Road, Dera Ghazi Khan, Punjab, Pakistan",

            "House 345, DG Khan Road, Rajanpur, Punjab, Pakistan",
            "Shop 567, Main Bazaar, Rajanpur, Punjab, Pakistan",

            "House 456, City Area, Layyah, Punjab, Pakistan",
            "Flat 678, Model Town, Layyah, Punjab, Pakistan",

            "House 234, Taunsa Road, Muzaffargarh, Punjab, Pakistan",
            "Office 456, Civil Lines, Muzaffargarh, Punjab, Pakistan",

            // ========== ISLAMABAD CAPITAL TERRITORY ==========
            "House 45, Street 12, F-7/3, Islamabad, Pakistan",
            "Apartment 8C, G-11 Markaz, Islamabad, Pakistan",
            "Plot 156, I-8/2, Islamabad, Pakistan",
            "Office 402, Blue Area, Islamabad, Pakistan",
            "House 78, Street 34, F-10/1, Islamabad, Pakistan",
            "Flat 23B, G-6/1-4, Islamabad, Pakistan",
            "Residence 345, E-11/2, Islamabad, Pakistan",
            "Villa 89, DHA Phase 2, Islamabad, Pakistan",
            "House 567, Bahria Town Phase 7, Islamabad, Pakistan",
            "Apartment 15A, I-10 Markaz, Islamabad, Pakistan",
            "House 234, F-8/2, Islamabad, Pakistan",
            "Flat 456, G-9/4, Islamabad, Pakistan",
            "Office 678, F-11 Markaz, Islamabad, Pakistan",
            "Villa 890, E-7, Islamabad, Pakistan",
            "House 123, H-13, Islamabad, Pakistan",
            "Apartment 345, I-14, Islamabad, Pakistan",
            "Flat 567, G-13, Islamabad, Pakistan",
            "House 789, B-17, Islamabad, Pakistan",

            // ========== SINDH ==========

            // Karachi Division
            "House 567, Block 4, Gulshan-e-Iqbal, Karachi, Sindh, Pakistan",
            "Apartment 15D, DHA Phase 5, Karachi, Sindh, Pakistan",
            "Flat 234, Clifton Block 2, Karachi, Sindh, Pakistan",
            "Office 501, PECHS Block 6, Karachi, Sindh, Pakistan",
            "House 890, North Nazimabad, Karachi, Sindh, Pakistan",
            "Villa 123, Bahria Town, Karachi, Sindh, Pakistan",
            "Shop 45, Saddar, Karachi, Sindh, Pakistan",
            "Residence 678, Gulistan-e-Johar, Karachi, Sindh, Pakistan",
            "Apartment 9B, Tariq Road, Karachi, Sindh, Pakistan",
            "House 345, FB Area, Karachi, Sindh, Pakistan",
            "Flat 78, Korangi, Karachi, Sindh, Pakistan",
            "Office 302, Shahrah-e-Faisal, Karachi, Sindh, Pakistan",
            "House 456, DHA Phase 8, Karachi, Sindh, Pakistan",
            "Villa 789, Defence Phase 6, Karachi, Sindh, Pakistan",
            "Apartment 234, Malir Cantt, Karachi, Sindh, Pakistan",
            "House 567, Nazimabad No. 2, Karachi, Sindh, Pakistan",
            "Flat 890, Liaquatabad, Karachi, Sindh, Pakistan",
            "Office 123, II Chundrigar Road, Karachi, Sindh, Pakistan",
            "House 345, Landhi, Karachi, Sindh, Pakistan",
            "Shop 678, Empress Market, Karachi, Sindh, Pakistan",
            "House 234, Orangi Town, Karachi, Sindh, Pakistan",
            "Flat 456, Lyari, Karachi, Sindh, Pakistan",
            "Villa 789, Scheme 33, Karachi, Sindh, Pakistan",
            "House 123, Baldia Town, Karachi, Sindh, Pakistan",
            "Apartment 345, Surjani Town, Karachi, Sindh, Pakistan",
            "House 567, New Karachi, Karachi, Sindh, Pakistan",
            "Flat 890, North Karachi, Karachi, Sindh, Pakistan",
            "Office 234, Karsaz, Karachi, Sindh, Pakistan",
            "House 456, Keamari, Karachi, Sindh, Pakistan",
            "Shop 678, Jodia Bazaar, Karachi, Sindh, Pakistan",

            // Hyderabad Division
            "House 234, Latifabad, Hyderabad, Sindh, Pakistan",
            "Flat 456, Qasimabad, Hyderabad, Sindh, Pakistan",
            "Office 678, Saddar, Hyderabad, Sindh, Pakistan",
            "House 890, Cantt Area, Hyderabad, Sindh, Pakistan",
            "Shop 123, Resham Gali, Hyderabad, Sindh, Pakistan",

            "House 345, Main Road, Badin, Sindh, Pakistan",
            "Flat 567, City Area, Badin, Sindh, Pakistan",
            "Shop 789, Talhar Road, Badin, Sindh, Pakistan",

            "House 456, Station Road, Tando Allahyar, Sindh, Pakistan",
            "Office 678, Main Bazaar, Tando Allahyar, Sindh, Pakistan",

            "House 234, Tando Jam Road, Tando Muhammad Khan, Sindh, Pakistan",
            "Shop 456, City Centre, Tando Muhammad Khan, Sindh, Pakistan",

            "House 567, Main Road, Matiari, Sindh, Pakistan",
            "Flat 789, City Area, Matiari, Sindh, Pakistan",

            "House 345, University Road, Jamshoro, Sindh, Pakistan",
            "Office 567, Main City, Jamshoro, Sindh, Pakistan",

            "House 234, Dadu Road, Thatta, Sindh, Pakistan",
            "Shop 456, Shah Jahan Mosque Area, Thatta, Sindh, Pakistan",

            // Sukkur Division
            "Flat 56, Model Colony, Sukkur, Sindh, Pakistan",
            "House 234, Barrage Road, Sukkur, Sindh, Pakistan",
            "Office 456, Station Road, Sukkur, Sindh, Pakistan",
            "Shop 678, Minara Road, Sukkur, Sindh, Pakistan",
            "House 890, New Civil Lines, Sukkur, Sindh, Pakistan",

            "House 345, Main Road, Khairpur, Sindh, Pakistan",
            "Flat 567, City Area, Khairpur, Sindh, Pakistan",
            "Office 789, Station Road, Khairpur, Sindh, Pakistan",

            "House 456, Sukkur Road, Ghotki, Sindh, Pakistan",
            "Shop 678, Main Bazaar, Ghotki, Sindh, Pakistan",

            // Shaheed Benazirabad Division
            "Residence 345, Civil Hospital Road, Nawabshah, Sindh, Pakistan",
            "House 567, Station Road, Nawabshah, Sindh, Pakistan",
            "Flat 789, Sakrand Road, Nawabshah, Sindh, Pakistan",

            "House 234, Nawabshah Road, Sanghar, Sindh, Pakistan",
            "Shop 456, Main Bazaar, Sanghar, Sindh, Pakistan",

            // Larkana Division
            "Shop 123, Station Road, Larkana, Sindh, Pakistan",
            "House 345, VIP Road, Larkana, Sindh, Pakistan",
            "Flat 567, Civil Lines, Larkana, Sindh, Pakistan",
            "Office 789, Jinnah Bagh, Larkana, Sindh, Pakistan",

            "House 456, Larkana Road, Shikarpur, Sindh, Pakistan",
            "Shop 678, Main Bazaar, Shikarpur, Sindh, Pakistan",

            "House 234, Railway Road, Jacobabad, Sindh, Pakistan",
            "Flat 456, City Area, Jacobabad, Sindh, Pakistan",

            "House 567, Shikarpur Road, Kashmore, Sindh, Pakistan",
            "Shop 789, Main Road, Kashmore, Sindh, Pakistan",

            // Mirpur Khas Division
            "House 678, Main Bazaar, Mirpur Khas, Sindh, Pakistan",
            "Flat 890, Satellite Town, Mirpur Khas, Sindh, Pakistan",
            "Office 234, Station Road, Mirpur Khas, Sindh, Pakistan",

            "House 345, Mirpur Khas Road, Umerkot, Sindh, Pakistan",
            "Shop 567, Main Bazaar, Umerkot, Sindh, Pakistan",

            "House 456, City Area, Tharparkar, Sindh, Pakistan",
            "Shop 678, Mithi Bazaar, Tharparkar, Sindh, Pakistan",

            // ========== KHYBER PAKHTUNKHWA ==========

            // Peshawar Division
            "House 345, University Town, Peshawar, KPK, Pakistan",
            "Flat 67, Hayatabad Phase 1, Peshawar, KPK, Pakistan",
            "Office 201, Saddar Road, Peshawar, KPK, Pakistan",
            "House 456, Cantt, Peshawar, KPK, Pakistan",
            "Shop 789, Qissa Khwani Bazaar, Peshawar, KPK, Pakistan",
            "Villa 234, Phase 5 Hayatabad, Peshawar, KPK, Pakistan",
            "House 567, Warsak Road, Peshawar, KPK, Pakistan",
            "Flat 890, Dalazak Road, Peshawar, KPK, Pakistan",
            "Office 123, GT Road, Peshawar, KPK, Pakistan",

            "House 234, GT Road, Charsadda, KPK, Pakistan",
            "Shop 456, Main Bazaar, Charsadda, KPK, Pakistan",
            "Flat 678, City Area, Charsadda, KPK, Pakistan",

            "House 345, Mardan Road, Nowshera, KPK, Pakistan",
            "Office 102, GT Road, Nowshera, KPK, Pakistan",
            "Shop 234, Akora Khattak, Nowshera, KPK, Pakistan",

            // Mardan Division
            "House 456, Cantt, Mardan, KPK, Pakistan",
            "Flat 678, Model Town, Mardan, KPK, Pakistan",
            "Office 890, Charsadda Road, Mardan, KPK, Pakistan",
            "Shop 234, Sheikh Maltoon Town, Mardan, KPK, Pakistan",

            "House 567, Mardan Road, Swabi, KPK, Pakistan",
            "Shop 789, Main Bazaar, Swabi, KPK, Pakistan",
            "Flat 234, City Centre, Swabi, KPK, Pakistan",

            // Abbottabad Division
            "Residence 234, Supply Bazaar, Abbottabad, KPK, Pakistan",
            "Villa 123, Jinnahabad, Abbottabad, KPK, Pakistan",
            "House 456, Cantt Road, Abbottabad, KPK, Pakistan",
            "Flat 678, Mandian, Abbottabad, KPK, Pakistan",
            "Office 890, Mansehra Road, Abbottabad, KPK, Pakistan",

            "House 234, KKH Road, Mansehra, KPK, Pakistan",
            "Shop 456, Main Bazaar, Mansehra, KPK, Pakistan",
            "Office 678, Abbottabad Road, Mansehra, KPK, Pakistan",

            "House 567, Abbottabad Road, Haripur, KPK, Pakistan",
            "Flat 789, Khalabat Township, Haripur, KPK, Pakistan",
            "Shop 234, Main City, Haripur, KPK, Pakistan",

            "House 345, Mansehra Road, Balakot, KPK, Pakistan",
            "Shop 567, Main Bazaar, Balakot, KPK, Pakistan",

            "House 456, Abbottabad Road, Battagram, KPK, Pakistan",
            "Shop 678, City Area, Battagram, KPK, Pakistan",

            "House 234, Mansehra Road, Torghar, KPK, Pakistan",
            "Shop 456, Main Area, Torghar, KPK, Pakistan",

            // Kohat Division
            "House 567, Model Town, Kohat, KPK, Pakistan",
            "Flat 789, Cantt Area, Kohat, KPK, Pakistan",
            "Office 234, Hangu Road, Kohat, KPK, Pakistan",
            "Shop 456, Main Bazaar, Kohat, KPK, Pakistan",

            "House 345, Kohat Road, Hangu, KPK, Pakistan",
            "Shop 567, City Centre, Hangu, KPK, Pakistan",

            "House 456, Bannu Road, Karak, KPK, Pakistan",
            "Flat 678, Main City, Karak, KPK, Pakistan",

            // Bannu Division
            "Flat 45, Officers Colony, Bannu, KPK, Pakistan",
            "House 234, Cantt Road, Bannu, KPK, Pakistan",
            "Office 456, DI Khan Road, Bannu, KPK, Pakistan",
            "Shop 678, Main Bazaar, Bannu, KPK, Pakistan",

            "House 567, Bannu Road, Lakki Marwat, KPK, Pakistan",
            "Shop 789, City Area, Lakki Marwat, KPK, Pakistan",

            // Dera Ismail Khan Division
            "House 234, Circular Road, D.I. Khan, KPK, Pakistan",
            "Flat 456, Model Town, D.I. Khan, KPK, Pakistan",
            "Office 678, Tank Road, D.I. Khan, KPK, Pakistan",
            "Shop 890, Topanwala Bazaar, D.I. Khan, KPK, Pakistan",

            "House 345, DI Khan Road, Tank, KPK, Pakistan",
            "Shop 567, Main Bazaar, Tank, KPK, Pakistan",

            // Malakand Division
            "Shop 89, Main Bazaar, Swat, Mingora, KPK, Pakistan",
            "House 234, Green Chowk, Mingora, Swat, KPK, Pakistan",
            "Flat 456, Saidu Sharif, Swat, KPK, Pakistan",
            "Villa 678, Fizagat, Mingora, Swat, KPK, Pakistan",
            "Office 890, Madyan Road, Swat, KPK, Pakistan",

            "House 345, Saidu Sharif Road, Buner, KPK, Pakistan",
            "Shop 567, Main Bazaar, Buner, KPK, Pakistan",

            "House 456, Timergara, Lower Dir, KPK, Pakistan",
            "Shop 678, Main City, Lower Dir, KPK, Pakistan",

            "House 234, Dir Road, Upper Dir, KPK, Pakistan",
            "Shop 456, Main Area, Upper Dir, KPK, Pakistan",

            "House 567, Malakand Road, Shangla, KPK, Pakistan",
            "Shop 789, Main Bazaar, Shangla, KPK, Pakistan",

            // Chitral Division
            "House 234, Main Road, Chitral, KPK, Pakistan",
            "Shop 456, Shahi Bazaar, Chitral, KPK, Pakistan",
            "Flat 678, Airport Road, Chitral, KPK, Pakistan",
            "Office 890, Bazar Road, Chitral, KPK, Pakistan",

            "House 345, Chitral Road, Upper Chitral, KPK, Pakistan",
            "Shop 567, Main Area, Upper Chitral, KPK, Pakistan",

            "House 456, Main City, Lower Chitral, KPK, Pakistan",
            "Shop 678, Bazaar Area, Lower Chitral, KPK, Pakistan",

            // ========== BALOCHISTAN ==========

            // Quetta Division
            "House 234, Satellite Town, Quetta, Balochistan, Pakistan",
            "Flat 56, Cantt Area, Quetta, Balochistan, Pakistan",
            "Office 301, Jinnah Road, Quetta, Balochistan, Pakistan",
            "Residence 123, Brewery Road, Quetta, Balochistan, Pakistan",
            "Villa 456, Samungli Road, Quetta, Balochistan, Pakistan",
            "House 678, Kharotabad, Quetta, Balochistan, Pakistan",
            "Shop 890, Liaquat Bazaar, Quetta, Balochistan, Pakistan",
            "Apartment 234, Jinnah Town, Quetta, Balochistan, Pakistan",

            "House 345, Quetta Road, Pishin, Balochistan, Pakistan",
            "Shop 567, Main Bazaar, Pishin, Balochistan, Pakistan",

            "House 456, City Area, Ziarat, Balochistan, Pakistan",
            "Shop 678, Main Road, Ziarat, Balochistan, Pakistan",

            "House 234, Quetta Road, Mastung, Balochistan, Pakistan",
            "Shop 456, Main City, Mastung, Balochistan, Pakistan",

            "House 567, Main Road, Nushki, Balochistan, Pakistan",
            "Shop 789, City Centre, Nushki, Balochistan, Pakistan",

            "House 345, Quetta Road, Chaman, Balochistan, Pakistan",
            "Shop 567, Border Area, Chaman, Balochistan, Pakistan",
            "Office 789, Custom House Road, Chaman, Balochistan, Pakistan",

            // Sibi Division
            "House 456, Railway Road, Sibi, Balochistan, Pakistan",
            "Shop 678, Main Bazaar, Sibi, Balochistan, Pakistan",
            "Office 890, Station Road, Sibi, Balochistan, Pakistan",

            "House 234, Sibi Road, Kohlu, Balochistan, Pakistan",
            "Shop 456, Main City, Kohlu, Balochistan, Pakistan",

            "House 567, Sui Road, Dera Bugti, Balochistan, Pakistan",
            "Shop 789, Main Area, Dera Bugti, Balochistan, Pakistan",

            "House 345, Main Road, Ziarat, Balochistan, Pakistan",
            "Shop 567, City Area, Ziarat, Balochistan, Pakistan",

            "House 456, Sibi Road, Harnai, Balochistan, Pakistan",
            "Shop 678, Main Bazaar, Harnai, Balochistan, Pakistan",

            // Kalat Division
            "House 567, Main Road, Kalat, Balochistan, Pakistan",
            "Shop 789, City Centre, Kalat, Balochistan, Pakistan",
            "Office 234, Quetta Road, Kalat, Balochistan, Pakistan",

            "Villa 234, Officer Colony, Khuzdar, Balochistan, Pakistan",
            "House 456, Main City, Khuzdar, Balochistan, Pakistan",
            "Shop 678, Station Road, Khuzdar, Balochistan, Pakistan",

            "House 345, Khuzdar Road, Awaran, Balochistan, Pakistan",
            "Shop 567, Main Area, Awaran, Balochistan, Pakistan",

            "House 456, Main Road, Lasbela, Balochistan, Pakistan",
            "Shop 678, City Area, Lasbela, Balochistan, Pakistan",

            // Makran Division
            "House 678, Marine Drive, Gwadar, Balochistan, Pakistan",
            "Flat 890, New Town, Gwadar, Balochistan, Pakistan",
            "Office 234, Port Area, Gwadar, Balochistan, Pakistan",
            "Villa 456, Sangar Housing Scheme, Gwadar, Balochistan, Pakistan",

            "Shop 45, Main Bazaar, Turbat, Balochistan, Pakistan",
            "House 234, Airport Road, Turbat, Balochistan, Pakistan",
            "Office 456, Hoshab Road, Turbat, Balochistan, Pakistan",
            "Flat 678, City Centre, Turbat, Balochistan, Pakistan",

            "House 567, Turbat Road, Panjgur, Balochistan, Pakistan",
            "Shop 789, Main Bazaar, Panjgur, Balochistan, Pakistan",

            "House 345, Main Road, Kech, Balochistan, Pakistan",
            "Shop 567, City Area, Kech, Balochistan, Pakistan",

            // Nasirabad Division
            "House 234, Main Road, Nasirabad, Balochistan, Pakistan",
            "Shop 456, City Area, Nasirabad, Balochistan, Pakistan",

            "House 567, Sibi Road, Jhal Magsi, Balochistan, Pakistan",
            "Shop 789, Main City, Jhal Magsi, Balochistan, Pakistan",

            "House 345, Main Road, Jaffarabad, Balochistan, Pakistan",
            "Shop 567, City Centre, Jaffarabad, Balochistan, Pakistan",

            "House 456, Nasirabad Road, Sohbatpur, Balochistan, Pakistan",
            "Shop 678, Main Area, Sohbatpur, Balochistan, Pakistan",

            // Zhob Division
            "House 234, Main Road, Zhob, Balochistan, Pakistan",
            "Shop 456, City Centre, Zhob, Balochistan, Pakistan",
            "Office 678, DI Khan Road, Zhob, Balochistan, Pakistan",

            "House 345, Zhob Road, Sherani, Balochistan, Pakistan",
            "Shop 567, Main City, Sherani, Balochistan, Pakistan",

            "House 456, Main Road, Killa Saifullah, Balochistan, Pakistan",
            "Shop 678, City Area, Killa Saifullah, Balochistan, Pakistan",

            // Loralai Division
            "House 345, Main Road, Loralai, Balochistan, Pakistan",
            "Shop 567, City Centre, Loralai, Balochistan, Pakistan",
            "Office 789, DG Khan Road, Loralai, Balochistan, Pakistan",

            "House 456, Loralai Road, Barkhan, Balochistan, Pakistan",
            "Shop 678, Main City, Barkhan, Balochistan, Pakistan",

            "House 234, Main Road, Duki, Balochistan, Pakistan",
            "Shop 456, City Area, Duki, Balochistan, Pakistan",

            "House 567, Main Road, Musakhel, Balochistan, Pakistan",
            "Shop 789, City Centre, Musakhel, Balochistan, Pakistan",

            // ========== GILGIT-BALTISTAN ==========

            // Gilgit Division
            "House 123, Jutial, Gilgit, Gilgit-Baltistan, Pakistan",
            "House 234, KIU Road, Gilgit, Gilgit-Baltistan, Pakistan",
            "Shop 456, City Centre, Gilgit, Gilgit-Baltistan, Pakistan",
            "Office 678, Airport Road, Gilgit, Gilgit-Baltistan, Pakistan",
            "Flat 890, Danyor, Gilgit, Gilgit-Baltistan, Pakistan",
            "House 345, Babar Road, Gilgit, Gilgit-Baltistan, Pakistan",

            "House 567, KKH Road, Chilas, Gilgit-Baltistan, Pakistan",
            "Shop 789, Main Bazaar, Chilas, Gilgit-Baltistan, Pakistan",

            "House 234, Main Road, Astore, Gilgit-Baltistan, Pakistan",
            "Shop 456, City Area, Astore, Gilgit-Baltistan, Pakistan",

            "House 345, Gilgit Road, Ghizer, Gilgit-Baltistan, Pakistan",
            "Shop 567, Main City, Ghizer, Gilgit-Baltistan, Pakistan",

            "House 456, Main Road, Gupis-Yasin, Gilgit-Baltistan, Pakistan",
            "Shop 678, City Centre, Gupis-Yasin, Gilgit-Baltistan, Pakistan",

            // Baltistan Division
            "Residence 456, Airport Road, Skardu, Gilgit-Baltistan, Pakistan",
            "Flat 89, Sadpara Lake Road, Skardu, Gilgit-Baltistan, Pakistan",
            "House 234, Old Town, Skardu, Gilgit-Baltistan, Pakistan",
            "Office 567, KKH Road, Skardu, Gilgit-Baltistan, Pakistan",
            "Shop 890, Main Bazaar, Skardu, Gilgit-Baltistan, Pakistan",

            "Villa 678, Officers Colony, Skardu, Gilgit-Baltistan, Pakistan",
            "House 345, Shigar Road, Skardu, Gilgit-Baltistan, Pakistan",

            "House 456, Skardu Road, Ghanche, Gilgit-Baltistan, Pakistan",
            "Shop 678, Main City, Ghanche, Gilgit-Baltistan, Pakistan",

            "House 234, Main Road, Kharmang, Gilgit-Baltistan, Pakistan",
            "Shop 456, City Area, Kharmang, Gilgit-Baltistan, Pakistan",

            "House 567, Skardu Road, Shigar, Gilgit-Baltistan, Pakistan",
            "Shop 789, Main Bazaar, Shigar, Gilgit-Baltistan, Pakistan",

            "House 345, Main Road, Roundu, Gilgit-Baltistan, Pakistan",
            "Shop 567, City Centre, Roundu, Gilgit-Baltistan, Pakistan",

            // Hunza-Nagar Division
            "Shop 78, Main Bazaar, Hunza, Gilgit-Baltistan, Pakistan",
            "Villa 567, Central Hunza, Karimabad, Gilgit-Baltistan, Pakistan",
            "House 234, Karimabad, Hunza, Gilgit-Baltistan, Pakistan",
            "Flat 456, Altit, Hunza, Gilgit-Baltistan, Pakistan",
            "House 678, Gulmit, Hunza, Gilgit-Baltistan, Pakistan",

            "House 345, Hunza Road, Nagar, Gilgit-Baltistan, Pakistan",
            "Shop 567, Main City, Nagar, Gilgit-Baltistan, Pakistan",

            // ========== AZAD JAMMU & KASHMIR ==========

            // Muzaffarabad Division
            "House 345, Lower Adda, Muzaffarabad, Azad Kashmir, Pakistan",
            "Flat 567, Upper Adda, Muzaffarabad, Azad Kashmir, Pakistan",
            "Office 789, Chatter, Muzaffarabad, Azad Kashmir, Pakistan",
            "Shop 234, City Centre, Muzaffarabad, Azad Kashmir, Pakistan",
            "House 456, Secretariat Road, Muzaffarabad, Azad Kashmir, Pakistan",

            "House 234, Muzaffarabad Road, Neelum, Azad Kashmir, Pakistan",
            "Shop 456, Athmuqam, Neelum, Azad Kashmir, Pakistan",
            "House 678, Kel Valley, Neelum, Azad Kashmir, Pakistan",

            "House 567, Muzaffarabad Road, Hattian, Azad Kashmir, Pakistan",
            "Shop 789, Main City, Hattian, Azad Kashmir, Pakistan",

            // Mirpur Division
            "Flat 123, City Centre, Mirpur, Azad Kashmir, Pakistan",
            "Villa 234, Model Town, Mirpur, Azad Kashmir, Pakistan",
            "House 890, New City, Mirpur, Azad Kashmir, Pakistan",
            "Office 456, Allama Iqbal Road, Mirpur, Azad Kashmir, Pakistan",
            "Shop 678, Main Bazaar, Mirpur, Azad Kashmir, Pakistan",
            "House 345, Sector E-1, Mirpur, Azad Kashmir, Pakistan",

            "Office 201, Mall Road, Kotli, Azad Kashmir, Pakistan",
            "House 456, City Area, Kotli, Azad Kashmir, Pakistan",
            "Shop 678, Main Bazaar, Kotli, Azad Kashmir, Pakistan",

            "House 678, Chowk Bazaar, Bhimber, Azad Kashmir, Pakistan",
            "Shop 890, Main Road, Bhimber, Azad Kashmir, Pakistan",
            "Office 234, GT Road, Bhimber, Azad Kashmir, Pakistan",

            // Poonch Division
            "Residence 456, Main Bazaar, Rawalakot, Azad Kashmir, Pakistan",
            "House 678, City Centre, Rawalakot, Azad Kashmir, Pakistan",
            "Shop 890, Banjosa Road, Rawalakot, Azad Kashmir, Pakistan",

            "House 234, Rawalakot Road, Bagh, Azad Kashmir, Pakistan",
            "Shop 456, Main City, Bagh, Azad Kashmir, Pakistan",
            "Office 678, DHQ Road, Bagh, Azad Kashmir, Pakistan",

            "House 567, Main Road, Sudhnoti, Azad Kashmir, Pakistan",
            "Shop 789, City Area, Sudhnoti, Azad Kashmir, Pakistan",

            "House 345, Rawalakot Road, Haveli, Azad Kashmir, Pakistan",
            "Shop 567, Main Bazaar, Haveli, Azad Kashmir, Pakistan",

            // More addresses with landmarks
            "House 45, near Packages Mall, Walton Road, Lahore, Punjab, Pakistan",
            "Apartment 12C, opposite Centaurus Mall, F-8, Islamabad, Pakistan",
            "Shop 23, near Fawara Chowk, Mall Road, Lahore, Punjab, Pakistan",
            "Office 405, near Mazar-e-Quaid, M.A. Jinnah Road, Karachi, Sindh, Pakistan",
            "House 234, near University of Peshawar, University Road, Peshawar, KPK, Pakistan",
            "Flat 67, near Faisal Mosque, Sector E-7, Islamabad, Pakistan",
            "Residence 456, near PAF Museum, Shahra-e-Faisal, Karachi, Sindh, Pakistan",
            "Villa 89, near Ayub Stadium, Sherpao Colony, Quetta, Balochistan, Pakistan",
            "House 123, near Lahore Fort, Fort Road, Lahore, Punjab, Pakistan",
            "Shop 45, near Baagh-e-Jinnah, Mall Road, Lahore, Punjab, Pakistan",
            "House 234, near Badshahi Mosque, Lahore, Punjab, Pakistan",
            "Flat 456, near Lok Virsa, Islamabad, Pakistan",
            "Office 678, near Mohatta Palace, Karachi, Sindh, Pakistan",
            "House 890, near Taxila Museum, Taxila, Punjab, Pakistan",
            "Shop 123, near Bala Hisar Fort, Peshawar, KPK, Pakistan"
        )

        return locations.random()
    }



}


