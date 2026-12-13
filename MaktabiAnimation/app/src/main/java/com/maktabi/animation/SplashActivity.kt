package com.maktabi.animation

import android.app.Activity
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import com.airbnb.lottie.LottieAnimationView

class SplashActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val lottieView = LottieAnimationView(this).apply {
            setAnimationFromUrl("https://assets-v2.lottiefiles.com/a/ee470732-af89-4a51-81a2-f8b46cb25619/H2xMJjyGwr.lottie")
            loop(false)
            playAnimation()
        }

        setContentView(lottieView)

        Handler(Looper.getMainLooper()).postDelayed({
            finish()
        }, 3500)
    }
}
