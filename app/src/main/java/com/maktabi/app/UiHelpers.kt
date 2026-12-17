package com.maktabi.app

/**
 * UI helpers extracted from MainActivity (theme colors, widget builders, pure utilities).
 */

import android.content.Context
import android.content.Context.MODE_PRIVATE
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.Drawable
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.CompoundButton

/** App language preference: "fr" (French only) or "ar" (Arabic only). */
const val LANG_FR = "fr"
const val LANG_AR = "ar"

/** Returns the saved single-language preference; legacy and unknown values default to Arabic. */
fun Context.currentLanguage(): String =
    if (getSharedPreferences("maktabi_prefs", MODE_PRIVATE).getString("language", LANG_AR) == LANG_FR) LANG_FR else LANG_AR

var maktabiDarkMode = false
    private set

var ink = Color.rgb(23, 33, 43)
    private set
var muted = Color.rgb(102, 114, 125)
    private set
var paper = Color.rgb(247, 248, 246)
    private set
var gold = Color.rgb(197, 139, 42)
    private set
var green = Color.rgb(36, 115, 93)
    private set
var pageGreen = Color.rgb(247, 248, 246)
    private set
var popupGreen = Color.WHITE
    private set
var menuGreen = Color.rgb(240, 242, 239)
    private set
var bottomGreen = Color.rgb(36, 115, 93)
    private set
var inputGreen = Color.rgb(239, 244, 240)
    private set

fun setMaktabiDarkMode(enabled: Boolean) {
    maktabiDarkMode = enabled
    if (enabled) {
        ink = Color.rgb(230, 237, 243)
        muted = Color.rgb(157, 167, 177)
        paper = Color.rgb(13, 17, 23)
        gold = Color.rgb(227, 179, 65)
        green = Color.rgb(88, 166, 255)
        pageGreen = Color.rgb(13, 17, 23)
        popupGreen = Color.rgb(22, 27, 34)
        menuGreen = Color.rgb(33, 38, 45)
        bottomGreen = Color.rgb(48, 54, 61)
        inputGreen = Color.rgb(13, 17, 23)
    } else {
        ink = Color.rgb(23, 33, 43)
        muted = Color.rgb(102, 114, 125)
        paper = Color.rgb(247, 248, 246)
        gold = Color.rgb(197, 139, 42)
        green = Color.rgb(36, 115, 93)
        pageGreen = Color.rgb(247, 248, 246)
        popupGreen = Color.WHITE
        menuGreen = Color.rgb(240, 242, 239)
        bottomGreen = Color.rgb(36, 115, 93)
        inputGreen = Color.rgb(239, 244, 240)
    }
}

fun themedSurfaceColor(color: Int): Int {
    if (!maktabiDarkMode) return color
    val hsv = FloatArray(3)
    Color.colorToHSV(color, hsv)
    if (hsv[1] < 0.25f) {
        if (hsv[2] > 0.9f) return popupGreen
        if (hsv[2] > 0.72f) return inputGreen
    }
    return color
}

fun Context.accentColor(): Int = gold

/** Applies the theme3 page background. */
fun View.applyPageBackground() {
    val folder = "theme3"
    background = runCatching {
        context.assets.open("$folder/welcome.png").use { Drawable.createFromStream(it, "$folder/welcome.png") }
    }.getOrNull()
}

fun Context.toast(message: String) = android.widget.Toast.makeText(this, message, android.widget.Toast.LENGTH_SHORT).show()

fun Context.dp(value: Int) = (value * resources.displayMetrics.density).toInt()
fun Context.dp(value: Float) = (value * resources.displayMetrics.density).toInt()

fun Context.roundedSurface(color: Int): GradientDrawable = GradientDrawable().apply {
    setColor(themedSurfaceColor(color))
    cornerRadius = dp(12).toFloat()
}

fun Context.applyCardDepthEffect(card: View) {
    val radius = dp(14).toFloat()
    card.outlineProvider = object : ViewOutlineProvider() {
        override fun getOutline(view: View, outline: android.graphics.Outline) {
            outline.setRoundRect(0, 0, view.width, view.height, radius)
        }
    }
    card.clipToOutline = true
    card.elevation = 0f
}


fun Context.marginParams(left: Int, top: Int, right: Int, bottom: Int) =
    LinearLayout.LayoutParams(-1, -2).apply { setMargins(dp(left), dp(top), dp(right), dp(bottom)) }

fun Context.marginParams(left: Float, top: Float, right: Float, bottom: Float) =
    LinearLayout.LayoutParams(-1, -2).apply { setMargins(dp(left), dp(top), dp(right), dp(bottom)) }

fun Context.marginWeightParams(left: Int, weight: Float) =
    LinearLayout.LayoutParams(0, -1, weight).apply { setMargins(dp(left), 0, 0, 0) }

fun Context.selectedFontAsset(language: String = currentLanguage()): String =
    if (language == LANG_AR) "arabic_1.ttf" else "french_1.ttf"

fun Context.frenchTypeface(): Typeface = runCatching {
    Typeface.createFromAsset(assets, "fonts/${selectedFontAsset(LANG_FR)}")
}.getOrElse { Typeface.DEFAULT }

fun Context.arabicTypeface(): Typeface = runCatching {
    Typeface.createFromAsset(assets, "fonts/${selectedFontAsset(LANG_AR)}")
}.getOrElse { Typeface.DEFAULT }

fun Context.fontTypefaceForLanguage(bold: Boolean = false, language: String = currentLanguage()): Typeface {
    val baseTypeface = if (language == LANG_AR) arabicTypeface() else frenchTypeface()
    return Typeface.create(baseTypeface, if (bold) Typeface.BOLD else Typeface.NORMAL)
}

fun Context.fontTypefaceForText(text: CharSequence?, bold: Boolean = false): Typeface {
    val language = if (text?.any { it in '\u0600'..'\u06FF' } == true) LANG_AR else currentLanguage()
    return fontTypefaceForLanguage(bold, language)
}

fun Context.applyAssetFont(view: View) {
    if (view is android.widget.DatePicker || view is android.widget.TimePicker) return
    if (view is TextView) {
        view.typeface = if (view is android.widget.EditText) {
            fontTypefaceForLanguage(view.typeface?.isBold == true, currentLanguage())
        } else {
            fontTypefaceForText(view.text, view.typeface?.isBold == true)
        }
    }
    if (view is android.view.ViewGroup) {
        for (index in 0 until view.childCount) applyAssetFont(view.getChildAt(index))
    }
}

fun Context.label(text: String, size: Int, color: Int, bold: Boolean): TextView = TextView(this).apply {
    this.text = text
    textSize = size.toFloat()
    setTextColor(color)
    typeface = fontTypefaceForText(text, bold)
}

fun CompoundButton.applyLanguageDirection(): CompoundButton = apply {
    val isArabic = context.currentLanguage() == LANG_AR
    layoutDirection = if (isArabic) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
    textDirection = if (isArabic) View.TEXT_DIRECTION_RTL else View.TEXT_DIRECTION_LTR
    gravity = if (isArabic) Gravity.END or Gravity.CENTER_VERTICAL else Gravity.START or Gravity.CENTER_VERTICAL
    textAlignment = View.TEXT_ALIGNMENT_VIEW_START
}

/** Picks the visible text based on the saved language preference. */
fun Context.languageText(french: String, arabic: String): String = when (currentLanguage()) {
    LANG_FR -> french
    LANG_AR -> arabic
    else -> french
}

/** Extracts only the French or Arabic portion from a bilingual string like "Tribunal    محكمة". */
fun Context.displayChoice(bilingual: String): String {
    val lang = currentLanguage()
    val parts = bilingual.split("\\s{3,}".toRegex())
    return when {
        lang == LANG_FR && parts.size >= 2 -> parts[0].trim()
        lang == LANG_AR && parts.size >= 2 -> parts[1].trim()
        lang == LANG_AR && parts.size == 1 -> {
            val first = parts[0].trim()
            if (first.any { it in '\u0600'..'\u06FF' }) first else first
        }
        else -> bilingual
    }
}

val ViewGroup.children: Sequence<View>
    get() = sequence {
        for (index in 0 until childCount) {
            yield(getChildAt(index))
        }
    }

fun Context.bilingualLabel(french: String, arabic: String, size: Int, color: Int, bold: Boolean): View = when (currentLanguage()) {
    LANG_FR -> label(french, size, color, bold).apply { gravity = Gravity.CENTER }
    LANG_AR -> label(arabic, size, color, bold).apply { textDirection = View.TEXT_DIRECTION_RTL; gravity = Gravity.CENTER }
    else -> label(french, size, color, bold).apply { gravity = Gravity.CENTER }
}

fun Context.verticalBilingualLabel(french: String, arabic: String, size: Int, color: Int, bold: Boolean): View = when (currentLanguage()) {
    LANG_FR -> label(french, size, color, bold).apply { gravity = Gravity.CENTER }
    LANG_AR -> label(arabic, size, color, bold).apply { textDirection = View.TEXT_DIRECTION_RTL; gravity = Gravity.CENTER }
    else -> label(french, size, color, bold).apply { gravity = Gravity.CENTER }
}

fun Context.sectionTitle(french: String, arabic: String): View = bilingualLabel(french, arabic, 18, ink, true)

fun Context.actionButton(text: String, action: () -> Unit): Button = Button(this).apply {
    this.text = text
    textSize = 13f
    isAllCaps = false
    setTextColor(Color.WHITE)
    background = roundedSurface(bottomGreen)
    elevation = 0f
    addTactilePressAnimation()
    setOnClickListener { action() }
}

fun View.addTactilePressAnimation() {
    setOnTouchListener { view, event ->
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                view.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY)
                view.animate()
                    .scaleX(0.97f)
                    .scaleY(0.97f)
                    .translationY(view.context.dp(2).toFloat())
                    .setDuration(100)
                    .start()
            }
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
    elevation = 0f
    addView(label(value, 39, accent, true).apply { gravity = Gravity.CENTER }, LinearLayout.LayoutParams(-1, -2))
    addView(verticalBilingualLabel(french, arabic, 18, muted, false), LinearLayout.LayoutParams(-1, -2))
}

fun Context.centeredBilingualLabel(french: String, arabic: String, size: Int, color: Int, bold: Boolean): TextView =
    label(languageText(french, arabic), size, color, bold).apply {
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
