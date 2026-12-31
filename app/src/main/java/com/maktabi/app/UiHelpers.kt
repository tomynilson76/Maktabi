package com.maktabi.app

/**
 * UI helpers extracted from MainActivity (theme colors, widget builders, pure utilities).
 */

import android.content.Context
import android.content.Context.MODE_PRIVATE
import android.graphics.Color
import android.graphics.Typeface
import android.util.Log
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
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException

/** App language preference: "fr" (French only) or "ar" (Arabic only). */
const val LANG_FR = "fr"
const val LANG_AR = "ar"

/** Returns the saved single-language preference; legacy and unknown values default to Arabic. */
fun Context.currentLanguage(): String =
    if (getSharedPreferences("maktabi_prefs", MODE_PRIVATE).getString("language", LANG_AR) == LANG_FR) LANG_FR else LANG_AR

var maktabiDarkMode = false
    private set
var maktabiDarkAssetOverlayAlpha = 155
    private set
var maktabiDarkAssetOverlayColor = Color.rgb(6, 16, 30)
    private set

private data class DarkModePalette(
    val ink: Int,
    val muted: Int,
    val paper: Int,
    val gold: Int,
    val green: Int,
    val popup: Int,
    val menu: Int,
    val bottom: Int,
    val input: Int,
    val infoCircle: Int,
    val buttonGreen: Int,
    val buttonOrange: Int,
    val buttonRed: Int,
    val calendarHeader: Int,
    val calendarSelectedDay: Int,
    val assetOverlayAlpha: Int
) {
    companion object {
        val DEFAULT = DarkModePalette(
            Color.rgb(231, 235, 244),
            Color.rgb(157, 169, 186),
            Color.rgb(6, 16, 30),
            Color.rgb(215, 164, 58),
            Color.rgb(73, 161, 96),
            Color.rgb(13, 25, 42),
            Color.rgb(10, 22, 39),
            Color.rgb(4, 10, 19),
            Color.rgb(11, 23, 39),
            Color.rgb(55, 162, 94),
            Color.rgb(46, 122, 77),
            Color.rgb(214, 155, 47),
            Color.rgb(183, 64, 56),
            Color.rgb(10, 22, 39),
            Color.rgb(214, 155, 47),
            155
        )
    }
}

var darkModeInfoCircleColor = Color.rgb(55, 162, 94)
    private set
var darkModeButtonGreen = Color.rgb(46, 122, 77)
    private set
var darkModeButtonOrange = Color.rgb(214, 155, 47)
    private set
var darkModeButtonRed = Color.rgb(183, 64, 56)
    private set
var darkModeCalendarHeaderColor = Color.rgb(10, 22, 39)
    private set
var darkModeCalendarSelectedDayColor = Color.rgb(214, 155, 47)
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

fun Context.setMaktabiDarkMode(enabled: Boolean) {
    maktabiDarkMode = enabled
    if (enabled) {
        val palette = loadDarkModePalette()
        ink = palette.ink
        muted = palette.muted
        paper = palette.paper
        gold = palette.gold
        green = palette.green
        pageGreen = palette.paper
        popupGreen = palette.popup
        menuGreen = palette.menu
        bottomGreen = palette.bottom
        inputGreen = palette.input
        darkModeInfoCircleColor = palette.infoCircle
        darkModeButtonGreen = palette.buttonGreen
        darkModeButtonOrange = palette.buttonOrange
        darkModeButtonRed = palette.buttonRed
        darkModeCalendarHeaderColor = palette.calendarHeader
        darkModeCalendarSelectedDayColor = palette.calendarSelectedDay
        maktabiDarkAssetOverlayColor = palette.paper
        maktabiDarkAssetOverlayAlpha = palette.assetOverlayAlpha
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
        darkModeInfoCircleColor = Color.rgb(55, 162, 94)
        darkModeButtonGreen = Color.rgb(46, 122, 77)
        darkModeButtonOrange = Color.rgb(214, 155, 47)
        darkModeButtonRed = Color.rgb(183, 64, 56)
        darkModeCalendarHeaderColor = Color.rgb(10, 22, 39)
        darkModeCalendarSelectedDayColor = Color.rgb(214, 155, 47)
        maktabiDarkAssetOverlayColor = Color.BLACK
    }
}

private fun Context.loadDarkModePalette(): DarkModePalette {
    return try {
        val json = assets.open("Dark Mode/theme.json").bufferedReader().use { it.readText() }
        val config = JSONObject(json)
        val colors = config.getJSONObject("colors")
        val overlayAlpha = config.getInt("assetOverlayAlpha")
        require(overlayAlpha in 0..255) { "assetOverlayAlpha must be between 0 and 255" }
        DarkModePalette(
            Color.parseColor(colors.getString("ink")),
            Color.parseColor(colors.getString("muted")),
            Color.parseColor(colors.getString("paper")),
            Color.parseColor(colors.getString("gold")),
            Color.parseColor(colors.getString("green")),
            Color.parseColor(colors.getString("popup")),
            Color.parseColor(colors.getString("menu")),
            Color.parseColor(colors.getString("bottom")),
            Color.parseColor(colors.getString("input")),
            Color.parseColor(colors.getString("infoCircle")),
            Color.parseColor(colors.getString("buttonGreen")),
            Color.parseColor(colors.getString("buttonOrange")),
            Color.parseColor(colors.getString("buttonRed")),
            Color.parseColor(colors.getString("calendarHeader")),
            Color.parseColor(colors.getString("calendarSelectedDay")),
            overlayAlpha
        )
    } catch (error: IOException) {
        Log.e("MaktabiTheme", "Unable to read Dark Mode/theme.json; using built-in defaults", error)
        DarkModePalette.DEFAULT
    } catch (error: JSONException) {
        Log.e("MaktabiTheme", "Invalid Dark Mode/theme.json; using built-in defaults", error)
        DarkModePalette.DEFAULT
    } catch (error: IllegalArgumentException) {
        Log.e("MaktabiTheme", "Invalid value in Dark Mode/theme.json; using built-in defaults", error)
        DarkModePalette.DEFAULT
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
    val folder = if (maktabiDarkMode) "Dark Mode/theme3" else "theme3"
    background = runCatching {
        ThemeAssetStore.open(context, "$folder/welcome.png").use {
            Drawable.createFromStream(it, "$folder/welcome.png")
        }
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
        lang == LANG_FR && parts.size == 1 -> frenchLegacyChoice(parts[0].trim())
        else -> bilingual
    }
}

private val frenchLegacyChoices = mapOf(
    "مجلس" to "Cour",
    "محكمة" to "Tribunal",
    "محكمة عليا" to "Cour suprême",
    "محكمة إدارية" to "Tribunal Administratif",
    "محكمة الاستئناف إداري" to "Cour Administrative d'appel",
    "محكمة الجنايات الابتدائية" to "Tribunal criminel de première instance",
    "محكمة الجنايات الاستئنافية" to "Tribunal criminel d'appel",
    "محكمة الجنايات الاستئنافية الإضافية" to "Tribunal criminel d'appel supplémentaire",
    "مجلس الدولة" to "Conseil d'état",
    "شؤون الأسرة" to "Affaires familiales",
    "استعجالي عادي" to "Référé ordinaire",
    "استعجالي شؤون الأسرة" to "Référé familial",
    "استعجالي تجاري" to "Référé commercial",
    "استعجالي اجتماعي" to "Référé social",
    "مدني" to "Civil",
    "عقاري" to "Immobilier",
    "أحوال شخصية" to "État civil",
    "أحوال شخصية1" to "État civil 1",
    "أحوال شخصية2" to "État civil 2",
    "اجتماعي" to "Social",
    "استعجالي" to "Référé",
    "مخالفات" to "Contraventions",
    "جنح" to "Délits",
    "جنح1" to "Délits 1",
    "جنح2" to "Délits 2",
    "جنح3" to "Délits 3",
    "جنح4" to "Délits 4",
    "تجاري" to "Commercial",
    "جنايات" to "Criminel",
    "أحداث" to "Mineurs",
    "إداري" to "Administratif",
    "بيوع عقارية" to "Ventes immobilières",
    "اشكالات التنفيذ" to "Difficultés d'exécution",
    "غرفة الاتهام" to "Chambre d'accusation",
    "تطبيق العقوبات" to "Application des peines",
    "بحري" to "Maritime",
    "استدعاء مباشر" to "Convocation directe",
    "مثول فوري" to "Comparution immédiate",
    "تحقيق" to "Instruction",
    "غير ذلك" to "Autres",
    "شاكي" to "Plaignant",
    "مشتكى منه" to "Mis en cause",
    "متهم" to "Accusé",
    "ضحية" to "Victime",
    "مسؤول مدني" to "Responsable civil",
    "طرف مدني" to "Partie civile",
    "لإعلان تأسيس" to "Constitution",
    "جواب الخصم" to "Réponse de la partie adverse",
    "جوابنا" to "Notre réponse",
    "لإرفاق التكليف بالحضور" to "Joindre la citation",
    "للتكليف بالحضور" to "Joindre la citation",
    "لإرفاق ملف الموضوع" to "Joindre le dossier",
    "للمرافعة" to "Plaidoirie",
    "في التقرير" to "Rapport",
    "للمداولة" to "Délibération",
    "للمعارضة" to "Opposition",
    "لسحب التأسيس" to "Retrait de constitution",
    "لنفس الغرض" to "Même motif",
    "لسبب آخر" to "Autre raison"
)

private fun frenchLegacyChoice(value: String): String = frenchLegacyChoices[value] ?: value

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
