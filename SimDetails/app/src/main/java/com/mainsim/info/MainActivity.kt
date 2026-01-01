package com.mainsim.info

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import com.google.android.material.snackbar.Snackbar
import androidx.appcompat.app.AppCompatActivity
import android.widget.Toast
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.floatingactionbutton.FloatingActionButton

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        setSupportActionBar(findViewById(R.id.toolbar))

        // Initialize AdMob
        AdManager.initialize(this)
        // Load first interstitial ad
        AdManager.loadInterstitialAd(this)

        // FAB click
        val fab: FloatingActionButton = findViewById(R.id.fab)
        fab.setOnClickListener { view ->
            Snackbar.make(view, "Opening website...", Snackbar.LENGTH_LONG)
                .setAction("Action", null)
                .setAnchorView(R.id.fab).show()

            // Open website in browser
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://rashidminhas.com.pk"))
            startActivity(intent)
        }

        // Top card buttons - Check Number Details
        findViewById<MaterialButton>(R.id.btnCheckNumber).setOnClickListener {
            AdManager.showInterstitialAd(this) {
                val intent = Intent(this, SimDetailsActivity::class.java)
                startActivity(intent)
            }
        }

        // Top card buttons - Check Network
        findViewById<MaterialButton>(R.id.btnCheckNetwork).setOnClickListener {
            AdManager.showInterstitialAd(this) {
                val intent = Intent(this, NetworkVerificationActivity::class.java)
                startActivity(intent)
            }
        }

        // Feature cards
        findViewById<MaterialCardView>(R.id.cardSimInfo).setOnClickListener {
            AdManager.showInterstitialAd(this) {
                val intent = Intent(this, SimInfoActivity::class.java)
                startActivity(intent)
            }
        }

        findViewById<MaterialCardView>(R.id.cardDeviceInfo).setOnClickListener {
            AdManager.showInterstitialAd(this) {
                val intent = Intent(this, DeviceInfoActivity::class.java)
                startActivity(intent)
            }
        }


    }

    override fun onResume() {
        super.onResume()
        // Reload ad for next use
        AdManager.loadInterstitialAd(this)
    }
}
