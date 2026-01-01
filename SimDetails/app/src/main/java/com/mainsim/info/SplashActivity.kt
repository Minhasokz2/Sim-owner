package com.mainsim.info

import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.app.Dialog
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.Window
import android.view.animation.AccelerateDecelerateInterpolator
import android.view.animation.DecelerateInterpolator
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import com.google.android.material.button.MaterialButton

class SplashActivity : AppCompatActivity() {

    private lateinit var sharedPreferences: SharedPreferences
    private val PREFS_NAME = "SimInfoPrefs"
    private val KEY_TERMS_ACCEPTED = "terms_accepted"
    private val SPLASH_DELAY = 3000L // 3 seconds

    private lateinit var logoCard: CardView
    private lateinit var tvAppName: TextView
    private lateinit var tvTagline: View
    private lateinit var loadingContainer: View
    private lateinit var tvLoadingText: TextView
    private lateinit var circle1: View
    private lateinit var circle2: View

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)

        // Initialize views
        logoCard = findViewById(R.id.logoCard)
        tvAppName = findViewById(R.id.tvAppName)
        tvTagline = findViewById(R.id.tvTagline)
        loadingContainer = findViewById(R.id.loadingContainer)
        tvLoadingText = findViewById(R.id.tvLoadingText)
        circle1 = findViewById(R.id.circle1)
        circle2 = findViewById(R.id.circle2)

        sharedPreferences = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        // Start animations
        startAnimations()

        // Animate loading text
        animateLoadingText()

        // Start splash timer
        Handler(Looper.getMainLooper()).postDelayed({
            checkTermsAcceptance()
        }, SPLASH_DELAY)
    }

    private fun startAnimations() {
        // Set initial states
        logoCard.alpha = 0f
        logoCard.scaleX = 0.3f
        logoCard.scaleY = 0.3f
        tvAppName.alpha = 0f
        tvAppName.translationY = 50f
        tvTagline.alpha = 0f
        tvTagline.translationY = 50f
        loadingContainer.alpha = 0f

        // Logo animation - Scale and fade in
        val logoFadeIn = ObjectAnimator.ofFloat(logoCard, "alpha", 0f, 1f)
        val logoScaleX = ObjectAnimator.ofFloat(logoCard, "scaleX", 0.3f, 1f)
        val logoScaleY = ObjectAnimator.ofFloat(logoCard, "scaleY", 0.3f, 1f)

        val logoAnimSet = AnimatorSet()
        logoAnimSet.playTogether(logoFadeIn, logoScaleX, logoScaleY)
        logoAnimSet.duration = 800
        logoAnimSet.interpolator = DecelerateInterpolator()
        logoAnimSet.start()

        // App name animation - Fade in and slide up
        Handler(Looper.getMainLooper()).postDelayed({
            val nameFadeIn = ObjectAnimator.ofFloat(tvAppName, "alpha", 0f, 1f)
            val nameSlideUp = ObjectAnimator.ofFloat(tvAppName, "translationY", 50f, 0f)

            val nameAnimSet = AnimatorSet()
            nameAnimSet.playTogether(nameFadeIn, nameSlideUp)
            nameAnimSet.duration = 600
            nameAnimSet.interpolator = DecelerateInterpolator()
            nameAnimSet.start()
        }, 400)

        // Tagline animation
        Handler(Looper.getMainLooper()).postDelayed({
            val taglineFadeIn = ObjectAnimator.ofFloat(tvTagline, "alpha", 0f, 1f)
            val taglineSlideUp = ObjectAnimator.ofFloat(tvTagline, "translationY", 50f, 0f)

            val taglineAnimSet = AnimatorSet()
            taglineAnimSet.playTogether(taglineFadeIn, taglineSlideUp)
            taglineAnimSet.duration = 600
            taglineAnimSet.interpolator = DecelerateInterpolator()
            taglineAnimSet.start()
        }, 700)

        // Loading container animation
        Handler(Looper.getMainLooper()).postDelayed({
            val loadingFadeIn = ObjectAnimator.ofFloat(loadingContainer, "alpha", 0f, 1f)
            loadingFadeIn.duration = 600
            loadingFadeIn.interpolator = DecelerateInterpolator()
            loadingFadeIn.start()
        }, 1000)

        // Rotate circles continuously
        animateCircles()
    }

    private fun animateCircles() {
        // Circle 1 rotation
        val circle1Rotation = ObjectAnimator.ofFloat(circle1, "rotation", 0f, 360f)
        circle1Rotation.duration = 20000
        circle1Rotation.repeatCount = ObjectAnimator.INFINITE
        circle1Rotation.interpolator = AccelerateDecelerateInterpolator()
        circle1Rotation.start()

        // Circle 2 rotation (opposite direction)
        val circle2Rotation = ObjectAnimator.ofFloat(circle2, "rotation", 360f, 0f)
        circle2Rotation.duration = 15000
        circle2Rotation.repeatCount = ObjectAnimator.INFINITE
        circle2Rotation.interpolator = AccelerateDecelerateInterpolator()
        circle2Rotation.start()
    }

    private fun animateLoadingText() {
        val loadingTexts = arrayOf(
            "Initializing...",
            "Loading resources...",
            "Preparing app...",
            "Almost ready..."
        )
        var currentIndex = 0

        val handler = Handler(Looper.getMainLooper())
        val runnable = object : Runnable {
            override fun run() {
                if (currentIndex < loadingTexts.size) {
                    tvLoadingText.text = loadingTexts[currentIndex]
                    currentIndex++
                    handler.postDelayed(this, 700)
                }
            }
        }
        handler.postDelayed(runnable, 1000)
    }

    private fun checkTermsAcceptance() {
        val termsAccepted = sharedPreferences.getBoolean(KEY_TERMS_ACCEPTED, false)

        if (termsAccepted) {
            goToMainActivity()
        } else {
            showTermsDialog()
        }
    }

    private fun showTermsDialog() {
        val dialog = Dialog(this)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.setContentView(R.layout.dialog_terms_disclaimer)
        dialog.setCancelable(false)
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)

        val btnAgree = dialog.findViewById<Button>(R.id.btnAgree)  // Changed from MaterialButton
        val btnDisagree = dialog.findViewById<Button>(R.id.btnDisagree)  // Changed from MaterialButton

        btnAgree.setOnClickListener {
            sharedPreferences.edit().putBoolean(KEY_TERMS_ACCEPTED, true).apply()
            dialog.dismiss()
            goToMainActivity()
        }

        btnDisagree.setOnClickListener {
            dialog.dismiss()
            finishAffinity()
        }

        dialog.show()
    }


    private fun goToMainActivity() {
        val intent = Intent(this, MainActivity::class.java)
        startActivity(intent)
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        finish()
    }
}
