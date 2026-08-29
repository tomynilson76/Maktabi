package com.maktabi.app

/**
 * UI helpers extracted from MainActivity (theme colors, widget builders, pure utilities).
 */

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

/** Theme colors (previously private fields of MainActivity). */
val ink = Color.rgb(23, 33, 43)
val muted = Color.rgb(102, 114, 125)
val paper = Color.rgb(174, 195, 176)
val gold = Color.rgb(197, 139, 42)
val green = Color.rgb(107, 143, 113)
val pageGreen = Color.rgb(107, 143, 113)
val popupGreen = Color.rgb(174, 195, 176)
val bottomGreen = Color.rgb(52, 86, 53)
val inputGreen = Color.rgb(227, 239, 211)

fun Context.toast(message: String) = android.widget.Toast.makeText(this, message, android.widget.Toast.LENGTH_SHORT).show()

fun Context.dp(value: Int) = (value * resources.displayMetrics.density).toInt()
fun Context.dp(value: Float) = (value * resources.displayMetrics.density).toInt()

fun Context.roundedSurface(color: Int): GradientDrawable = GradientDrawable().apply {
    setColor(color)
    cornerRadius = dp(12).toFloat()
}


fun Context.marginParams(left: Int, top: Int, right: Int, bottom: Int) =
    LinearLayout.LayoutParams(-1, -2).apply { setMargins(dp(left), dp(top), dp(right), dp(bottom)) }

fun Context.marginParams(left: Float, top: Float, right: Float, bottom: Float) =
    LinearLayout.LayoutParams(-1, -2).apply { setMargins(dp(left), dp(top), dp(right), dp(bottom)) }

fun Context.marginWeightParams(left: Int, weight: Float) =
    LinearLayout.LayoutParams(0, -1, weight).apply { setMargins(dp(left), 0, 0, 0) }

fun Context.label(text: String, size: Int, color: Int, bold: Boolean): TextView = TextView(this).apply {
    this.text = text
    textSize = size.toFloat()
    setTextColor(color)
    if (bold) typeface = Typeface.DEFAULT_BOLD
}

fun Context.bilingualLabel(french: String, arabic: String, size: Int, color: Int, bold: Boolean): View =
    LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        addView(label(french, size, color, bold), LinearLayout.LayoutParams(0, -2, 1f))
        addView(label(arabic, size, color, bold).apply { typeface = Typeface.create("GE Dinar One", if (bold) Typeface.BOLD else Typeface.NORMAL); textDirection = View.TEXT_DIRECTION_RTL; gravity = Gravity.RIGHT }, LinearLayout.LayoutParams(0, -2, 1f))
    }

fun Context.verticalBilingualLabel(french: String, arabic: String, size: Int, color: Int, bold: Boolean): View =
    LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        addView(label(french, size, color, bold).apply { gravity = Gravity.CENTER })
        addView(label(arabic, size, color, bold).apply { textDirection = View.TEXT_DIRECTION_RTL; gravity = Gravity.CENTER })
    }

fun Context.sectionTitle(french: String, arabic: String): View = bilingualLabel(french, arabic, 18, ink, true)

fun Context.actionButton(text: String, action: () -> Unit): Button = Button(this).apply {
    this.text = text
    textSize = 13f
    isAllCaps = false
    setTextColor(Color.WHITE)
    background = roundedSurface(bottomGreen)
    elevation = dp(2).toFloat()
    addTactilePressAnimation()
    setOnClickListener { action() }
}

fun View.addTactilePressAnimation() {
    setOnTouchListener { view, event ->
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> view.animate()
                .scaleX(0.97f)
                .scaleY(0.97f)
                .translationY(view.context.dp(2).toFloat())
                .setDuration(100)
                .start()
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> view.animate()
                .scaleX(1f)
                .scaleY(1f)
                .translationY(0f)
                .setDuration(180)
                .setInterpolator(android.view.animation.OvershootInterpolator(1.2f))
                .start()
        }
        false
    }
}

fun Context.statCard(value: String, french: String, arabic: String, accent: Int): View = LinearLayout(this).apply {
    orientation = LinearLayout.VERTICAL
    setPadding(dp(14), dp(12), dp(10), dp(8))
    background = roundedSurface(Color.WHITE)
    elevation = dp(2).toFloat()
    addView(label(value, 39, accent, true).apply { gravity = Gravity.CENTER }, LinearLayout.LayoutParams(-1, -2))
    addView(verticalBilingualLabel(french, arabic, 18, muted, false), LinearLayout.LayoutParams(-1, -2))
}

fun Context.centeredBilingualLabel(french: String, arabic: String, size: Int, color: Int, bold: Boolean): TextView =
    label("$french\n$arabic", size, color, bold).apply {
        gravity = Gravity.CENTER
        textDirection = View.TEXT_DIRECTION_LTR
        setTextIsSelectable(false)
    }

fun simpleTextWatcher(onChanged: () -> Unit): TextWatcher = object : TextWatcher {
    override fun beforeTextChanged(text: CharSequence?, start: Int, count: Int, after: Int) = Unit
    override fun onTextChanged(text: CharSequence?, start: Int, before: Int, count: Int) = onChanged()
    override fun afterTextChanged(editable: Editable?) = Unit
}

fun validEmail(email: String): Boolean =
    Regex("^[A-Za-z0-9._%+-]+@(gmail|hotmail|outlook)\\.(fr|com)$", RegexOption.IGNORE_CASE).matches(email)



fun todayKey(): String = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())

fun todayDisplay(): String = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.US).format(java.util.Date())
