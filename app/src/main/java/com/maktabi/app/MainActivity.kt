package com.maktabi.app

import android.animation.ValueAnimator
import android.animation.LayoutTransition
import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.Button
import android.widget.CalendarView
import android.widget.CheckBox
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.RadioGroup
import android.view.ViewGroup
import android.widget.RadioButton
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.view.animation.OvershootInterpolator
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.HorizontalScrollView
import android.widget.TextView
import android.text.InputType
import android.text.Editable
import android.text.TextWatcher
import android.provider.OpenableColumns
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.app.AlarmManager
import android.app.PendingIntent
import android.app.NotificationChannel
import android.app.NotificationManager
import android.view.animation.AccelerateDecelerateInterpolator
import android.webkit.WebView
import android.webkit.WebResourceRequest
import android.webkit.WebViewClient
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.zip.ZipInputStream
import org.json.JSONArray
import org.json.JSONObject

class MainActivity : Activity() {
    private data class CaseRecord(val number: String, val year: String, val title: String, val client: String, val phone: String, val adverse: String, val lawyer: String, val jurisdiction: String, val type: String, val disposed: Boolean = false, val hearingDate: String = "", val birthday: String = "", val father: String = "", val mother: String = "", val adverseFirst: String = "", val adverseLast: String = "", val adverseStatus: String = "", val indexNumber: String = "", val indexYear: String = "", val wilaya: String = "", val daira: String = "", val commune: String = "", val address: String = "", val articleText: String = "")
    private data class CaseUpdate(val date: String, val status: String, val reason: String)
    private data class Reminder(val enabled: Boolean, val leadTime: String)
    private data class ActivityReminder(val text: String, val dateTime: String, val enabled: Boolean = true)
    private data class Demande(val text: String, val date: String = "")
    private data class PinnedArticle(val text: String, val source: String)
    private data class LawDocument(val title: String, val uri: String)
    private data class CaseAttachment(val name: String, val uri: String, val type: String)
    private data class SharedPost(val text: String, val uri: String, val type: String)
    private data class Payment(val client: String, val caseNumber: String, val caseYear: String, val indexNumber: String, val indexYear: String, val amount: Long, val paidAmounts: List<Long>)
    private data class Expense(val purpose: String, val amount: Long)
    private data class ScheduleEntry(val section: String = "", val section2: String = "", val time: String = "", val room: String = "", val panel: String = "", val panel2: String = "", val panel3: String = "", val substituteHead: String = "", val substitute: String = "", val section3: String = "", val section4: String = "", val timeMode: String = "", val clockTime: String = "")
    private data class ScheduleDay(val panel: String = "", val panel2: String = "", val panel3: String = "", val substituteHead: String = "", val substitute: String = "", val entries: List<ScheduleEntry> = emptyList())
    private data class CriminalEntry(val accused: String = "", val status: String = "", val charge: String = "")
    private val ink = Color.rgb(23, 33, 43)
    private val muted = Color.rgb(102, 114, 125)
    private val paper = Color.rgb(174, 195, 176)
    private val gold = Color.rgb(197, 139, 42)
    private val green = Color.rgb(107, 143, 113)
    private val pageGreen = Color.rgb(107, 143, 113)
    private val popupGreen = Color.rgb(174, 195, 176)
    private val bottomGreen = Color.rgb(52, 86, 53)
    private val inputGreen = Color.rgb(227, 239, 211)

    private fun profileLogoResource(gender: String): Int =
        if (gender.lowercase() in listOf("femme", "female", "مرأة")) R.drawable.femalelogo else R.drawable.manlogo

    private val jurisdictionChoices = listOf(
        "Tribunal    محكمة",
        "Cour    مجلس",
        "Cour supreme    محكمة عليا",
        "Tribunal Administratif    محكمة إدارية",
        "Cour Administratif    محكمة الاستئناف إداري",
        "Conseil d'État    مجلس الدولة",
        "محكمة الجنايات الابتدائية",
        "محكمة الجنايات الاستئنافية",
        "محكمة الجنايات الابتدائية الإضافية",
        "محكمة الجنايات الاستئنافية الإضافية"
    )

    private val caseTypeChoices = listOf(
        "Civil    مدني",
        "Foncière    عقاري",
        "Statut personnel    أحوال شخصية",
        "Statut personnel branche 1    أحوال شخصية فرع 1",
        "Statut personnel branche 2    أحوال شخصية فرع 2",
        "Sociale    اجتماعي",
        "Référés    استعجالي",
        "Contraventions    مخالفات",
        "Délits    جنح",
        "Délits branche 1    جنح فرع 1",
        "Délits branche 2    جنح فرع 2",
        "Délits branche 3    جنح فرع 3",
        "Délits branche 4    جنح فرع 4",
        "Criminel    جنايات",
        "Mineurs    أحداث",
        "Administratif    إداري",
        "Commercial    تجاري",
        "Difficultés d'exécution    اشكالات التنفيذ",
        "Ventes immobilières    بيوع عقارية",
        "Application des peines    تطبيق العقوبات",
        "Chambre d'accusation    غرفة الاتهام",
        "Maritime    بحري",
        "Convocation directe    استدعاء مباشر",
        "Comparution immédiate    مثول فوري",
        "Instruction    تحقيق",
        "Reconnaissance préalable de culpabilité    اعتراف مسبق بالذنب",
        "Autres    غير ذلك"
    )

    private fun profileAvatar(gender: String, size: Int): View = FrameLayout(this).apply {
        val logo = ImageView(this@MainActivity).apply {
            setImageResource(profileLogoResource(gender))
            scaleType = ImageView.ScaleType.CENTER_INSIDE
        }
        addView(logo, FrameLayout.LayoutParams(dp(size), dp(size), Gravity.CENTER))
        val onlineDot = View(this@MainActivity).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.rgb(50, 190, 111))
                setStroke(dp(2), Color.WHITE)
            }
        }
        addView(onlineDot, FrameLayout.LayoutParams(dp(16), dp(16), Gravity.BOTTOM or Gravity.LEFT).apply {
            leftMargin = dp(6)
            bottomMargin = dp(4)
        })
        ValueAnimator.ofFloat(1f, 1.18f).apply {
            duration = 850
            repeatMode = ValueAnimator.REVERSE
            repeatCount = ValueAnimator.INFINITE
            addUpdateListener { animation ->
                val scale = animation.animatedValue as Float
                onlineDot.scaleX = scale
                onlineDot.scaleY = scale
                onlineDot.alpha = 1.25f - (scale / 4f)
            }
            start()
        }
    }
    private var currentCases = 0
    private var archivedCases = 0
    private var hearingCount = 0
    private var clientCount = 0
    private var pendingPayments = 0
    private val caseRecords = mutableListOf<CaseRecord>()
    private val caseUpdates = mutableMapOf<String, MutableList<CaseUpdate>>()
    private val caseAttachments = mutableMapOf<String, MutableList<CaseAttachment>>()
    private val caseReminders = mutableMapOf<String, Reminder>()
    private val lawDocuments = mutableListOf<LawDocument>()
    private val sharedPosts = mutableListOf<SharedPost>()
    private val payments = mutableListOf<Payment>()
    private val expenses = mutableListOf<Expense>()
    private val activityReminders = mutableListOf<ActivityReminder>()
    private val demandes = mutableListOf<Demande>()
    private val pinnedArticles = mutableMapOf<String, MutableList<PinnedArticle>>()
    private val pendingPinnedArticles = mutableListOf<PinnedArticle>()
    private val localLawBot by lazy { LocalLawBot(this) }
    private var recoursReminderInterval = 24L * 60 * 60 * 1000
    private val workSchedule = linkedMapOf<String, ScheduleDay>()
    private val tribunalSchedule = linkedMapOf<String, ScheduleDay>()
    private val criminalScheduleWeeks = mutableListOf<LinkedHashMap<String, MutableList<CriminalEntry>>>()
    private val criminalDraftWeeks = mutableListOf<LinkedHashMap<String, MutableList<CriminalEntry>>>()
    private var criminalCycleStartDate = ""
    private var criminalCycleEndDate = ""
    private val scheduleDraft = linkedMapOf<String, ScheduleDay>()
    private val tribunalDraft = linkedMapOf<String, ScheduleDay>()
    private val scheduleHorizontalScrolls = mutableListOf<HorizontalScrollView>()
    private var scheduleHeaderScroll: HorizontalScrollView? = null
    private var syncingScheduleScroll = false
    private var scheduleEditing = false
    private var tribunalSelected = false
    private var criminalSelected = false
    private var pendingLawTitle = ""
    private var selectedLawTitle: String? = null
    private var lawManagementMode = false
    private var activeLawResults: LinearLayout? = null
    private var currentPage = "dashboard"
    private val pageHistory = mutableListOf<String>()
    private var selectedRecord: CaseRecord? = null
    private var selectedComplaint: ComplaintRecord? = null
    private var selectedCaseTab = 0
    private var pendingAttachment: CaseAttachment? = null
    private var pendingCallNumber: String? = null
    private var lastBackPressAt = 0L
    private val authAccount: SharedPreferences by lazy { getSharedPreferences("maktabi_auth", MODE_PRIVATE) }
    private lateinit var account: SharedPreferences
    private val lawyerUpdatesUrl = "https://www.facebook.com/profile.php?id=100070129085635"
    private val algeriaWilayas = listOf(
        "01 Adrar    أدرار", "02 Chlef    الشلف", "03 Laghouat    الأغواط", "04 Oum El Bouaghi    أم البواقي", "05 Batna    باتنة", "06 Béjaïa    بجاية", "07 Biskra    بسكرة", "08 Béchar    بشار", "09 Blida    البليدة", "10 Bouira    البويرة", "11 Tamanrasset    تمنراست", "12 Tébessa    تبسة", "13 Tlemcen    تلمسان", "14 Tiaret    تيارت", "15 Tizi Ouzou    تيزي وزو", "16 Alger    الجزائر", "17 Djelfa    الجلفة", "18 Jijel    جيجل", "19 Sétif    سطيف", "20 Saïda    سعيدة", "21 Skikda    سكيكدة", "22 Sidi Bel Abbès    سيدي بلعباس", "23 Annaba    عنابة", "24 Guelma    قالمة", "25 Constantine    قسنطينة", "26 Médéa    المدية", "27 Mostaganem    مستغانم", "28 M'Sila    المسيلة", "29 Mascara    معسكر", "30 Ouargla    ورقلة", "31 Oran    وهران", "32 El Bayadh    البيض", "33 Illizi    إيليزي", "34 Bordj Bou Arréridj    برج بوعريريج", "35 Boumerdès    بومرداس", "36 El Tarf    الطارف", "37 Tindouf    تندوف", "38 Tissemsilt    تيسمسilt", "39 El Oued    الوادي", "40 Khenchela    خنشلة", "41 Souk Ahras    سوق أهراس", "42 Tipaza    تيبازة", "43 Mila    ميلة", "44 Aïn Defla    عين الدفلى", "45 Naâma    النعامة", "46 Aïn Témouchent    عين تموشنت", "47 Ghardaïa    غرداية", "48 Relizane    غليزان", "49 Timimoun    تيميمون", "50 Bordj Badji Mokhtar    برج باجي مختار", "51 Ouled Djellal    أولاد جلال", "52 Béni Abbès    بني عباس", "53 In Salah    عين صالح", "54 In Guezzam    عين قزام", "55 Touggourt    تقرت", "56 Djanet    جانت", "57 El Meghaier    المغير", "58 El Meniaa    المنيعة"
    )

    class TabSwipeLayout(context: android.content.Context, attrs: android.util.AttributeSet? = null) : LinearLayout(context, attrs) {
        private var downX = 0f
        private var swipeListener: ((Int) -> Unit)? = null
        var selectedIndex = 0
        private val tabCount get() = childCount
        fun setOnSwipeListener(listener: (Int) -> Unit) { swipeListener = listener }
        override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
            when (ev.action) {
                MotionEvent.ACTION_DOWN -> downX = ev.x
                MotionEvent.ACTION_MOVE -> if (kotlin.math.abs(ev.x - downX) > dp(8)) return true
            }
            return false
        }
        override fun onTouchEvent(event: MotionEvent): Boolean {
            when (event.action) {
                MotionEvent.ACTION_UP -> {
                    val delta = event.x - downX
                    if (kotlin.math.abs(delta) > dp(50)) {
                        val next = if (delta < 0) 1 else -1
                        val target = (selectedIndex + next + tabCount) % tabCount
                        selectedIndex = target
                        swipeListener?.invoke(target)
                        return true
                    }
                }
            }
            return super.onTouchEvent(event)
        }
        private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
    }

    class SwipeFrameLayout(context: android.content.Context, attrs: android.util.AttributeSet? = null) : FrameLayout(context, attrs) {
        private var downX = 0f
        private var downY = 0f
        private var trackingEdgeSwipe = false
        private var drawerSwipeListener: ((Boolean) -> Unit)? = null
        private val edgeWidth = dp(30)
        var drawerOpen = false
        fun setOnDrawerSwipeListener(listener: (Boolean) -> Unit) { drawerSwipeListener = listener }
        override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
            when (ev.action) {
                MotionEvent.ACTION_DOWN -> {
                    downX = ev.x
                    downY = ev.y
                    trackingEdgeSwipe = if (drawerOpen) downX > width - edgeWidth else downX < edgeWidth
                }
                MotionEvent.ACTION_MOVE -> if (trackingEdgeSwipe && kotlin.math.abs(ev.x - downX) > dp(8) && kotlin.math.abs(ev.x - downX) > kotlin.math.abs(ev.y - downY)) return true
            }
            return false
        }
        override fun onTouchEvent(event: MotionEvent): Boolean {
            when (event.action) {
                MotionEvent.ACTION_UP -> {
                    val deltaX = event.x - downX
                    if (trackingEdgeSwipe && kotlin.math.abs(deltaX) > dp(80)) {
                        if (!drawerOpen && deltaX > 0) drawerSwipeListener?.invoke(true)
                        if (drawerOpen && deltaX < 0) drawerSwipeListener?.invoke(false)
                        return true
                    }
                }
            }
            return super.onTouchEvent(event)
        }
        private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
    }

    private data class ComplaintRecord(val number: String, val year: String, val title: String, val client: String, val phone: String, val adverse: String, val status: String = "En cours", val date: String = "", val notes: String = "", val jurisdiction: String = "", val type: String = "", val clientBirthday: String = "", val clientFather: String = "", val clientMother: String = "", val adverseBirthday: String = "", val adverseFather: String = "", val adverseMother: String = "", val wilaya: String = "", val daira: String = "", val commune: String = "", val articleText: String = "")
    private val complaintRecords = mutableListOf<ComplaintRecord>()
    private val complaintUpdates = mutableMapOf<String, MutableList<CaseUpdate>>()
    private var selectedComplaintTab = 0
    private var profileViewMode = true
    private var closeActiveDrawer: (() -> Unit)? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        useAuthAccount()
        migrateLegacyAuthentication()
        applyTextScale()
        PDFBoxResourceLoader.init(applicationContext)
        loadLocalData()
        localLawBot.indexAsync()
        if (handleSharedContent(intent)) showDashboard() else showWelcome()
    }

    override fun setContentView(view: View) {
        super.setContentView(view)
        view.alpha = 0f
        view.translationX = dp(18).toFloat()
        view.animate()
            .alpha(1f)
            .translationX(0f)
            .setDuration(280)
            .setInterpolator(AccelerateDecelerateInterpolator())
            .start()
        view.post { installButtonAnimations(view) }
    }

    private fun installButtonAnimations(view: View) {
        if (view is Button) view.addTactilePressAnimation()
        if (view is ViewGroup) {
            for (index in 0 until view.childCount) installButtonAnimations(view.getChildAt(index))
        }
    }

    private fun useAuthAccount() {
        account = authAccount
    }

    private fun useUserAccount(email: String) {
        val key = email.trim().lowercase().replace(Regex("[^a-z0-9]+"), "_")
        val userAccount = getSharedPreferences("maktabi_user_$key", MODE_PRIVATE)
        val legacyAccount = getSharedPreferences("maktabi_account", MODE_PRIVATE)
        if (!userAccount.contains("cases") && legacyAccount.getString("email", "").equals(email.trim(), true)) {
            val editor = userAccount.edit()
            listOf("cases", "updates", "caseAttachments", "lawDocuments", "sharedPosts", "workSchedule", "tribunalSchedule", "criminalSchedule", "activityReminders", "first", "last", "email", "phone", "password", "photo", "impots", "casnos", "subscriptions", "rent", "textScale", "facebookConsent").forEach { name ->
                if (legacyAccount.contains(name)) {
                    when (legacyAccount.all[name]) {
                        is String -> editor.putString(name, legacyAccount.getString(name, ""))
                        is Boolean -> editor.putBoolean(name, legacyAccount.getBoolean(name, false))
                        is Float -> editor.putFloat(name, legacyAccount.getFloat(name, 1f))
                    }
                }
            }
            editor.apply()
        }
        account = userAccount
    }

    private fun migrateLegacyAuthentication() {
        if (authAccount.getString("email", "").isNullOrBlank()) {
            val legacyAccount = getSharedPreferences("maktabi_account", MODE_PRIVATE)
            val email = legacyAccount.getString("email", "").orEmpty()
            val password = legacyAccount.getString("password", "").orEmpty()
            if (email.isNotBlank()) authAccount.edit().putString("email", email).putString("password", password).putBoolean("remember", legacyAccount.getBoolean("remember", false)).apply()
        }
    }

    private fun refreshCounts() {
        currentCases = caseRecords.count { !it.disposed }
        archivedCases = caseRecords.count { it.disposed }
        hearingCount = caseRecords.count { !it.disposed && (it.hearingDate.isNotBlank() || caseUpdates[caseKey(it)].orEmpty().isNotEmpty()) }
        clientCount = caseRecords.flatMap { caseClients(it) }.distinct().count()
        pendingPayments = payments.count { it.amount > it.paidAmounts.sum() }
    }

    private fun loadLocalData() {
        caseRecords.clear()
        val cases = account.getString("cases", "")
            if (!cases.isNullOrBlank()) runCatching {
                val array = JSONArray(cases)
                for (index in 0 until array.length()) {
                val item = array.getJSONObject(index)
                caseRecords.add(CaseRecord(item.optString("number"), item.optString("year"), item.optString("title"), item.optString("client"), item.optString("phone"), item.optString("adverse"), item.optString("lawyer"), item.optString("jurisdiction"), item.optString("type"), item.optBoolean("disposed"), item.optString("hearingDate"), item.optString("birthday"), item.optString("father"), item.optString("mother"), item.optString("adverseFirst"), item.optString("adverseLast"), item.optString("adverseStatus"), item.optString("indexNumber"), item.optString("indexYear"), item.optString("wilaya"), item.optString("daira"), item.optString("commune"), item.optString("address"), item.optString("articleText")))
            }
        }
        val updates = account.getString("updates", "")
        if (!updates.isNullOrBlank()) runCatching {
            val objectData = JSONObject(updates)
            objectData.keys().forEach { key ->
                val array = objectData.getJSONArray(key)
                caseUpdates[key] = MutableList(array.length()) { index ->
                    val item = array.getJSONObject(index)
                    CaseUpdate(item.optString("date"), item.optString("status"), item.optString("reason"))
                }
            }
        }
        caseAttachments.clear()
        val attachments = account.getString("caseAttachments", "")
        if (!attachments.isNullOrBlank()) runCatching {
            val objectData = JSONObject(attachments)
            objectData.keys().forEach { key ->
                val array = objectData.getJSONArray(key)
                caseAttachments[key] = MutableList(array.length()) { index ->
                    val item = array.getJSONObject(index)
                    CaseAttachment(item.optString("name"), item.optString("uri"), item.optString("type"))
                }
            }
        }
        lawDocuments.clear()
        val laws = account.getString("lawDocuments", "")
        if (!laws.isNullOrBlank()) runCatching {
            val array = JSONArray(laws)
            for (index in 0 until array.length()) {
                val item = array.getJSONObject(index)
                lawDocuments.add(LawDocument(item.optString("title"), item.optString("uri")))
            }
        }
        loadBundledLaws()
        sharedPosts.clear()
        val posts = account.getString("sharedPosts", "")
        if (!posts.isNullOrBlank()) runCatching {
            val array = JSONArray(posts)
            for (index in 0 until array.length()) {
                val item = array.getJSONObject(index)
                sharedPosts.add(SharedPost(item.optString("text"), item.optString("uri"), item.optString("type")))
            }
        }
        payments.clear()
        val savedPayments = account.getString("payments", "")
        if (!savedPayments.isNullOrBlank()) runCatching {
            val array = JSONArray(savedPayments)
            for (index in 0 until array.length()) {
                val item = array.getJSONObject(index)
                val paidAmounts = if (item.has("paidAmounts")) {
                    val amounts = item.getJSONArray("paidAmounts")
                    List(amounts.length()) { amounts.optLong(it) }
                } else listOf(item.optLong("paid"))
                payments.add(Payment(item.optString("client"), item.optString("caseNumber"), item.optString("caseYear"), item.optString("indexNumber"), item.optString("indexYear"), item.optLong("amount"), paidAmounts))
            }
        }
        expenses.clear()
        val savedExpenses = account.getString("expenses", "")
        if (!savedExpenses.isNullOrBlank()) runCatching {
            val array = JSONArray(savedExpenses)
            for (index in 0 until array.length()) {
                val item = array.getJSONObject(index)
                expenses.add(Expense(item.optString("purpose"), item.optLong("amount")))
            }
        }
        activityReminders.clear()
        val savedActivityReminders = account.getString("activityReminders", "")
        if (!savedActivityReminders.isNullOrBlank()) runCatching {
            val array = JSONArray(savedActivityReminders)
            for (index in 0 until array.length()) {
                val item = array.getJSONObject(index)
                activityReminders.add(ActivityReminder(item.optString("text"), item.optString("dateTime"), item.optBoolean("enabled", true)))
            }
        }
        demandes.clear()
        val savedDemandes = account.getString("demandes", "")
        if (!savedDemandes.isNullOrBlank()) runCatching {
            val array = JSONArray(savedDemandes)
            for (index in 0 until array.length()) {
                val item = array.opt(index)
                if (item is JSONObject) demandes.add(Demande(item.optString("text"), item.optString("date")))
                else demandes.add(Demande(item.toString()))
            }
        }
        recoursReminderInterval = account.getLong("recoursReminderInterval", 24L * 60 * 60 * 1000)
        pinnedArticles.clear()
        val savedPinnedArticles = account.getString("pinnedArticles", "")
        if (!savedPinnedArticles.isNullOrBlank()) runCatching {
            val objectData = JSONObject(savedPinnedArticles)
            objectData.keys().forEach { key ->
                val array = objectData.getJSONArray(key)
                pinnedArticles[key] = MutableList(array.length()) { index ->
                    val item = array.getJSONObject(index)
                    PinnedArticle(item.optString("text"), item.optString("source"))
                }
            }
        }
        workSchedule.clear()
        tribunalSchedule.clear()
        criminalScheduleWeeks.clear()
        criminalDraftWeeks.clear()
        criminalCycleStartDate = ""
        criminalCycleEndDate = ""
        val savedSchedule = account.getString("workSchedule", "")
        if (!savedSchedule.isNullOrBlank()) runCatching {
            val schedule = JSONObject(savedSchedule)
            schedule.keys().forEach { day ->
                val dayData = schedule.getJSONObject(day)
                val entries = dayData.optJSONArray("entries")
                workSchedule[day] = ScheduleDay(
                    dayData.optString("panel"), dayData.optString("panel2"), dayData.optString("panel3"),
                    dayData.optString("substituteHead"), dayData.optString("substitute"),
                    if (entries == null) emptyList() else List(entries.length()) { index ->
                        val entry = entries.getJSONObject(index)
                        val timeParts = entry.optString("time").split(" / ", limit = 2)
                        ScheduleEntry(entry.optString("section"), entry.optString("section2"), entry.optString("time"), entry.optString("room"), entry.optString("panel"), entry.optString("panel2"), entry.optString("panel3"), entry.optString("substituteHead"), entry.optString("substitute"), entry.optString("section3"), entry.optString("section4"), entry.optString("timeMode", timeParts.firstOrNull().orEmpty()), entry.optString("clockTime", timeParts.getOrNull(1).orEmpty()))
                    }
                )
            }
        }
        val savedTribunalSchedule = account.getString("tribunalSchedule", "")
        if (!savedTribunalSchedule.isNullOrBlank()) runCatching {
            val schedule = JSONObject(savedTribunalSchedule)
            schedule.keys().forEach { day ->
                val dayData = schedule.getJSONObject(day)
                val entries = dayData.optJSONArray("entries")
                tribunalSchedule[day] = ScheduleDay(
                    dayData.optString("panel"), dayData.optString("panel2"), dayData.optString("panel3"),
                    dayData.optString("substituteHead"), dayData.optString("substitute"),
                    if (entries == null) emptyList() else List(entries.length()) { index ->
                        val entry = entries.getJSONObject(index)
                        val timeParts = entry.optString("time").split(" / ", limit = 2)
                        ScheduleEntry(entry.optString("section"), entry.optString("section2"), entry.optString("time"), entry.optString("room"), entry.optString("panel"), entry.optString("panel2"), entry.optString("panel3"), entry.optString("substituteHead"), entry.optString("substitute"), entry.optString("section3"), entry.optString("section4"), entry.optString("timeMode", timeParts.firstOrNull().orEmpty()), entry.optString("clockTime", timeParts.getOrNull(1).orEmpty()))
                    }
                )
            }
        }
        criminalCycleStartDate = account.getString("criminalCycleStartDate", "") ?: ""
        criminalCycleEndDate = account.getString("criminalCycleEndDate", "") ?: ""
        val savedCriminalSchedule = (account.getString("criminalScheduleWeeks", "") ?: "").ifBlank { account.getString("criminalSchedule", "") ?: "" }
        if (!savedCriminalSchedule.isNullOrBlank()) runCatching {
            val schedule = JSONObject(savedCriminalSchedule)
            val weeks = schedule.optJSONArray("weeks")
            if (weeks != null) for (weekIndex in 0 until weeks.length()) {
                val weekObject = weeks.getJSONObject(weekIndex)
                val week = linkedMapOf<String, MutableList<CriminalEntry>>()
                val days = weekObject.optJSONObject("days") ?: JSONObject()
                days.keys().forEach { day ->
                    val entries = days.getJSONArray(day)
                    week[day] = MutableList(entries.length()) { index ->
                        val entry = entries.getJSONObject(index)
                        CriminalEntry(entry.optString("accused"), entry.optString("status"), entry.optString("charge"))
                    }
                }
                criminalScheduleWeeks.add(week)
            }
        }
        if (criminalScheduleWeeks.isEmpty() && !savedCriminalSchedule.isNullOrBlank()) runCatching {
            val schedule = JSONObject(savedCriminalSchedule)
            val week = linkedMapOf<String, MutableList<CriminalEntry>>()
            schedule.keys().forEach { day ->
                val entries = schedule.getJSONArray(day)
                week[day] = MutableList(entries.length()) { index ->
                    val entry = entries.getJSONObject(index)
                    CriminalEntry(entry.optString("accused"), entry.optString("status"), entry.optString("charge"))
                }
            }
            criminalScheduleWeeks.add(week)
        }
        loadComplaints()
        refreshCounts()
        scheduleRecoursNotification()
    }

    private fun loadBundledLaws() {
        val savedLaws = lawDocuments.filter { it.uri.isNotBlank() && !it.uri.startsWith("asset://laws/") }
        val bundledLaws = mutableListOf<LawDocument>()
        assets.list("laws").orEmpty().filter { it.endsWith(".html", ignoreCase = true) }.forEach { fileName ->
            val uri = "asset://laws/$fileName"
            val document = runCatching {
                assets.open("laws/$fileName").bufferedReader(Charsets.UTF_8).use { reader ->
                    val html = reader.readText()
                    val fileTitle = fileName.removeSuffix(".html").trim()
                    fileTitle to html.isNotBlank()
                }
            }.getOrNull()
            val title = document?.first.orEmpty()
            if (title.isNotBlank()) {
                if (document?.second == true) bundledLaws.add(LawDocument(title, uri))
            }
        }
        val uniqueBundledLaws = bundledLaws.distinctBy { it.title.normalizedLawTitle() }
        val priorityAliases = listOf(
            listOf("قانون الاجراءات المدنية والادارية"),
            listOf("قانون الاجراءات الجزائرية", "قانون الاجراءات الجزائية"),
            listOf("قانون العقوبات"),
            listOf("قانون الاسرة"),
            listOf("القانون المدني"),
            listOf("القانون العقاري", "التوجيه العقاري", "الملكية العقارية"),
            listOf("قانون الاجتماعي", "الضمان الاجتماعي", "التأمينات الاجتماعية"),
            listOf("قانون مكافحة الفساد"),
            listOf("قانون مكافحة المخدرات"),
            listOf("قوائم المخدرات"),
            listOf("مرسوم 24-112"),
            listOf("قانون المساعدة القضائية"),
            listOf("القانون التجاري"),
            listOf("القواعد الخاصة للوقاية من الجرائم المتصلة بتكنولوجيات")
        ).map { aliases ->
            uniqueBundledLaws.firstOrNull { law ->
                aliases.any { alias ->
                    val normalizedTitle = law.title.normalizedLawTitle()
                    val normalizedAlias = alias.normalizedLawTitle()
                    normalizedTitle == normalizedAlias || normalizedTitle.contains(normalizedAlias)
                }
            }
        }.filterNotNull().distinctBy { it.title.normalizedLawTitle() }
        val priorityKeys = priorityAliases.map { it.title.normalizedLawTitle() }.toSet()
        val uniqueLaws = priorityAliases + uniqueBundledLaws.filter { it.title.normalizedLawTitle() !in priorityKeys } + savedLaws
        lawDocuments.clear()
        lawDocuments.addAll(uniqueLaws.filter { it.uri.isNotBlank() })
    }

    private fun saveLocalData() {
        val cases = JSONArray()
        caseRecords.forEach { record ->
            cases.put(JSONObject().apply {
                put("number", record.number); put("year", record.year); put("title", record.title); put("client", record.client); put("phone", record.phone); put("adverse", record.adverse); put("lawyer", record.lawyer); put("jurisdiction", record.jurisdiction); put("type", record.type); put("disposed", record.disposed); put("hearingDate", record.hearingDate); put("birthday", record.birthday); put("father", record.father); put("mother", record.mother); put("adverseFirst", record.adverseFirst); put("adverseLast", record.adverseLast); put("adverseStatus", record.adverseStatus); put("indexNumber", record.indexNumber); put("indexYear", record.indexYear); put("wilaya", record.wilaya); put("daira", record.daira); put("commune", record.commune); put("address", record.address); put("articleText", record.articleText)
            })
        }
        val updates = JSONObject()
        caseUpdates.forEach { (key, values) ->
            val array = JSONArray()
            values.forEach { update -> array.put(JSONObject().apply { put("date", update.date); put("status", update.status); put("reason", update.reason) }) }
            updates.put(key, array)
        }
        account.edit().putString("cases", cases.toString()).putString("updates", updates.toString()).apply()
        val attachments = JSONObject()
        caseAttachments.forEach { (key, values) ->
            attachments.put(key, JSONArray().apply {
                values.forEach { attachment -> put(JSONObject().apply { put("name", attachment.name); put("uri", attachment.uri); put("type", attachment.type) }) }
            })
        }
        account.edit().putString("caseAttachments", attachments.toString()).apply()
        val laws = JSONArray()
        lawDocuments.filter { !it.uri.startsWith("asset://laws/") }.forEach { law -> laws.put(JSONObject().apply { put("title", law.title); put("uri", law.uri) }) }
        val posts = JSONArray()
        sharedPosts.takeLast(20).forEach { post -> posts.put(JSONObject().apply { put("text", post.text); put("uri", post.uri); put("type", post.type) }) }
        account.edit().putString("lawDocuments", laws.toString()).putString("sharedPosts", posts.toString()).apply()
        val savedPayments = JSONArray()
        payments.forEach { payment -> savedPayments.put(JSONObject().apply { put("client", payment.client); put("caseNumber", payment.caseNumber); put("caseYear", payment.caseYear); put("indexNumber", payment.indexNumber); put("indexYear", payment.indexYear); put("amount", payment.amount); put("paidAmounts", JSONArray(payment.paidAmounts)) }) }
        account.edit().putString("payments", savedPayments.toString()).apply()
        val savedExpenses = JSONArray()
        expenses.forEach { expense -> savedExpenses.put(JSONObject().apply { put("purpose", expense.purpose); put("amount", expense.amount) }) }
        account.edit().putString("expenses", savedExpenses.toString()).apply()
        val savedActivityReminders = JSONArray()
        activityReminders.forEach { reminder -> savedActivityReminders.put(JSONObject().apply { put("text", reminder.text); put("dateTime", reminder.dateTime); put("enabled", reminder.enabled) }) }
        val savedDemandes = JSONArray().apply { demandes.forEach { demande -> put(JSONObject().apply { put("text", demande.text); put("date", demande.date) }) } }
        val savedPinned = JSONObject().apply { pinnedArticles.forEach { (key, articles) -> put(key, JSONArray().apply { articles.forEach { article -> put(JSONObject().apply { put("text", article.text); put("source", article.source) }) } }) } }
        account.edit().putString("activityReminders", savedActivityReminders.toString()).putString("demandes", savedDemandes.toString()).putString("pinnedArticles", savedPinned.toString()).putLong("recoursReminderInterval", recoursReminderInterval).apply()
        val savedSchedule = JSONObject()
        workSchedule.forEach { (day, data) ->
            savedSchedule.put(day, JSONObject().apply {
                put("panel", data.panel)
                put("panel2", data.panel2)
                put("panel3", data.panel3)
                put("substituteHead", data.substituteHead)
                put("substitute", data.substitute)
                put("entries", JSONArray().apply { data.entries.forEach { entry -> put(JSONObject().apply { put("section", entry.section); put("section2", entry.section2); put("section3", entry.section3); put("section4", entry.section4); put("time", entry.time); put("timeMode", entry.timeMode); put("clockTime", entry.clockTime); put("room", entry.room); put("panel", entry.panel); put("panel2", entry.panel2); put("panel3", entry.panel3); put("substituteHead", entry.substituteHead); put("substitute", entry.substitute) }) } })
            })
        }
        val savedTribunalSchedule = JSONObject()
        tribunalSchedule.forEach { (day, data) ->
            savedTribunalSchedule.put(day, JSONObject().apply {
                put("panel", data.panel); put("panel2", data.panel2); put("panel3", data.panel3); put("substituteHead", data.substituteHead); put("substitute", data.substitute)
                put("entries", JSONArray().apply { data.entries.forEach { entry -> put(JSONObject().apply { put("section", entry.section); put("section2", entry.section2); put("section3", entry.section3); put("section4", entry.section4); put("time", entry.time); put("timeMode", entry.timeMode); put("clockTime", entry.clockTime); put("room", entry.room); put("panel", entry.panel); put("panel2", entry.panel2); put("panel3", entry.panel3); put("substituteHead", entry.substituteHead); put("substitute", entry.substitute) }) } })
            })
        }
        val savedCriminalSchedule = JSONObject().apply {
            put("weeks", JSONArray().apply {
                criminalScheduleWeeks.forEach { week ->
                    put(JSONObject().apply {
                        put("days", JSONObject().apply {
                            week.forEach { (day, entries) -> put(day, JSONArray().apply {
                                entries.forEach { entry -> put(JSONObject().apply { put("accused", entry.accused); put("status", entry.status); put("charge", entry.charge) }) }
                            }) }
                        })
                    })
                }
            })
        }
        account.edit().putString("workSchedule", savedSchedule.toString()).putString("tribunalSchedule", savedTribunalSchedule.toString()).putString("criminalScheduleWeeks", savedCriminalSchedule.toString()).putString("criminalCycleStartDate", criminalCycleStartDate).putString("criminalCycleEndDate", criminalCycleEndDate).apply()
        saveComplaints()
        refreshCounts()
    }

    private fun applyTextScale() {
        resources.configuration.fontScale = account.getFloat("textScale", 1f)
        resources.updateConfiguration(resources.configuration, resources.displayMetrics)
    }

    private fun showTextSizeSettings() {
        val choices = arrayOf("S - Petit / صغير", "M - Moyen / متوسط", "L - Grand / كبير")
        val currentScale = account.getFloat("textScale", 1f)
        val checked = when {
            currentScale < 0.95f -> 0
            currentScale > 1.05f -> 2
            else -> 1
        }
        val dialog = AlertDialog.Builder(this)
            .setTitle("Paramètres / إعدادات")
            .setSingleChoiceItems(choices, checked) { choiceDialog, selected ->
                val scale = when (selected) { 0 -> 0.82f; 2 -> 1.25f; else -> 1f }
                account.edit().putFloat("textScale", scale).apply()
                applyTextScale()
                choiceDialog.dismiss()
                refreshCurrentPage()
            }
            .setNegativeButton("Annuler / إلغاء", null)
            .create()
        dialog.setOnShowListener { dialog.window?.setBackgroundDrawable(roundedSurface(popupGreen)) }
        dialog.show()
    }

    private fun refreshCurrentPage() {
        when (currentPage) {
            "dashboard" -> showDashboard()
            "dossiers" -> showDossiersPage(false)
            "archive" -> showDossiersPage(true)
            "updates" -> showUpdatesPage()
            "calendar" -> showCalendarPage(false)
            "clients" -> showClientsPage()
            "payments" -> showPaymentsDialog()
            "reminders" -> showActivityRemindersPage(false)
            "demandes" -> showDemandesPage(false)
            "takdimati" -> showTakdimatiPage(false)
            "case" -> selectedRecord?.let { showCaseDetails(it) } ?: showDashboard()
            "complaint" -> selectedComplaint?.let { showComplaintDetails(it) } ?: showDashboard()
            "plaintes" -> showPlaintesPage()
            "profile" -> showEditProfile()
            "about" -> showAboutDialog()
            else -> showDashboard()
        }
    }

    private fun handleSharedContent(sharedIntent: Intent?): Boolean {
        if (sharedIntent?.action != Intent.ACTION_SEND) return false
        val text = sharedIntent.getStringExtra(Intent.EXTRA_TEXT).orEmpty().trim()
        val sharedUri = if (sharedIntent.hasExtra(Intent.EXTRA_STREAM)) {
            sharedIntent.getParcelableExtra<android.net.Uri>(Intent.EXTRA_STREAM)
        } else null
        if (text.isBlank() && sharedUri == null) return false
        sharedUri?.let { uri ->
            runCatching { contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
        }
        val type = sharedIntent.type.orEmpty()
        sharedPosts.add(SharedPost(text, sharedUri?.toString().orEmpty(), type))
        saveLocalData()
        toast("Publication ajoutée à Maktabi / تمت إضافة المنشور إلى مكتبي")
        return true
    }



    private fun showWelcome() {
        currentPage = "welcome"
        pageHistory.clear()
        val root = FrameLayout(this)
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(28), dp(20), dp(28), dp(20))
            setBackgroundColor(paper)
        }
        val logo = ImageView(this).apply {
            setImageResource(R.drawable.maktabi_logo)
            scaleType = ImageView.ScaleType.CENTER_INSIDE
        }
        content.addView(logo, LinearLayout.LayoutParams(dp(150), dp(100)))
        lateinit var welcomeForm: LinearLayout
        val form = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            addView(label("Maktabi", 30, ink, true).apply { gravity = Gravity.CENTER })
            addView(label("Connexion / تسجيل", 18, ink, true).apply { gravity = Gravity.CENTER }, marginParams(0, 6, 0, 0))
            val email = EditText(this@MainActivity).apply { hint = "Email / بريد إلكتروني"; setText(if (account.getBoolean("remember", false)) account.getString("email", "") else "") }
            val password = EditText(this@MainActivity).apply { hint = "Mot de passe / كلمة المرور"; inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD; setText(if (account.getBoolean("remember", false)) account.getString("password", "") else "") }
            val remember = CheckBox(this@MainActivity).apply { text = "Se souvenir de moi / تذكرني"; isChecked = account.getBoolean("remember", false) }
            addView(styleInput(email), marginParams(0, 24, 0, 0))
            addView(styleInput(password), marginParams(0, 10, 0, 0))
            addView(remember, marginParams(0, 4, 0, 0))
            val forgot = TextView(this@MainActivity).apply { text = "Mot de passe oublié ? Cliquez ici / نسيت كلمة المرور؟ اضغط هنا"; textSize = 12f; setTextColor(Color.rgb(45, 104, 211)); visibility = View.GONE; gravity = Gravity.CENTER; setOnClickListener { showForgotPassword() } }
            addView(Button(this@MainActivity).apply {
                text = "Se connecter / دخول"
                setTextColor(Color.WHITE)
                background = roundedSurface(bottomGreen)
                elevation = dp(2).toFloat()
                addTactilePressAnimation()
                setOnClickListener {
                    val savedEmail = authAccount.getString("email", "")
                    val savedPassword = authAccount.getString("password", "")
                    val emailText = email.text.toString().trim()
                    when {
                        !validEmail(emailText) -> showTransientMessage("Email incorrect", "البريد الإلكتروني خاطئ")
                        password.text.toString().isEmpty() || emailText != savedEmail || password.text.toString() != savedPassword -> {
                            forgot.visibility = View.VISIBLE
                            showTransientMessage("Mot de passe incorrect", "كلمة المرور خاطئة")
                        }
                        else -> {
                            authAccount.edit().putBoolean("remember", remember.isChecked).apply()
                            useUserAccount(emailText)
                            loadLocalData()
                            showTransientMessage("Connexion réussie", "تم تسجيل الدخول بنجاح")
                            requestAppPermissions()
                            animateWelcomeExit(root, logo, welcomeForm)
                        }
                    }
                }
            }, marginParams(0, 20, 0, 0))
            addView(forgot, marginParams(0, 6, 0, 0))
            addView(Button(this@MainActivity).apply {
                text = "S'inscrire / تسجيل"
                setTextColor(Color.WHITE)
                background = roundedSurface(bottomGreen)
                elevation = dp(2).toFloat()
                addTactilePressAnimation()
                setOnClickListener { showRegistration() }
            }, marginParams(0, 10, 0, 0))
        }
        welcomeForm = form
        content.addView(form, LinearLayout.LayoutParams(-1, -2).apply {
            gravity = Gravity.CENTER
            topMargin = dp(8)
        })
        root.addView(content, FrameLayout.LayoutParams(-1, -1))
        setContentView(root)
        animateWelcomeEntry(logo, form)
    }

    private fun animateWelcomeExit(root: FrameLayout, logo: View, form: LinearLayout) {
        val logoTravel = (form.height / 2f + dp(20)).coerceAtLeast(dp(80).toFloat())
        form.animate()
            .alpha(0f)
            .translationY(dp(18).toFloat())
            .setDuration(260)
            .setInterpolator(AccelerateDecelerateInterpolator())
            .start()
        logo.animate()
            .scaleX(1.35f)
            .scaleY(1.35f)
            .translationY(logoTravel)
            .setStartDelay(120)
            .setDuration(560)
            .setInterpolator(OvershootInterpolator(1.05f))
            .withEndAction {
                root.animate()
                    .alpha(0f)
                    .setDuration(180)
                    .withEndAction { showDashboard() }
                    .start()
            }
            .start()
    }

    private fun animateWelcomeEntry(logo: View, form: LinearLayout) {
        logo.alpha = 0f
        logo.scaleX = 0.92f
        logo.scaleY = 0.92f
        logo.translationY = dp(18).toFloat()
        logo.animate()
            .alpha(1f)
            .scaleX(1f)
            .scaleY(1f)
            .translationY(0f)
            .setStartDelay(80)
            .setDuration(520)
            .setInterpolator(OvershootInterpolator(1.1f))
            .start()

        for (index in 0 until form.childCount) {
            val child = form.getChildAt(index)
            child.alpha = 0f
            child.translationY = dp(14).toFloat()
            child.animate()
                .alpha(1f)
                .translationY(0f)
                .setStartDelay(180L + index * 55L)
                .setDuration(420)
                .setInterpolator(AccelerateDecelerateInterpolator())
                .start()
        }
    }

    private fun centeredInfo(frenchLabel: String, arabicLabel: String, value: String, onValueClick: (() -> Unit)? = null): View = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        addView(label(frenchLabel, 16, ink, false).apply { gravity = Gravity.LEFT }, LinearLayout.LayoutParams(0, -2, 1f))
        addView(label(value, 18, ink, true).apply {
            gravity = Gravity.CENTER
            onValueClick?.let { setOnClickListener { it() } }
        }, LinearLayout.LayoutParams(0, -2, 1.3f))
        addView(label(arabicLabel, 16, ink, false).apply { gravity = Gravity.RIGHT; textDirection = View.TEXT_DIRECTION_RTL }, LinearLayout.LayoutParams(0, -2, 1f))
    }

    private fun clientDetailsButton(client: String): View = Button(this).apply {
        text = displayClientName(client)
        textSize = 20f
        isAllCaps = false
        setTextColor(ink)
        background = roundedSurface(Color.WHITE)
        elevation = dp(2).toFloat()
        setOnClickListener { showClientDetails(client) }
    }
    private fun showRegistration() {
        if (currentPage != "register") pageHistory.add(currentPage)
        currentPage = "register"
        val root = FrameLayout(this)
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(28), dp(20), dp(28), dp(90))
            setBackgroundColor(paper)
            addView(ImageView(this@MainActivity).apply { setImageResource(R.drawable.maktabi_logo); scaleType = ImageView.ScaleType.CENTER_INSIDE }, LinearLayout.LayoutParams(dp(150), dp(100)))
            addView(label("Maktabi", 30, ink, true).apply { gravity = Gravity.CENTER }, marginParams(0, 10, 0, 4))
            addView(label("Inscription / تسجيل", 18, ink, true).apply { gravity = Gravity.CENTER })
            val first = EditText(this@MainActivity).apply { hint = "Prénom / الاسم" }
            val last = EditText(this@MainActivity).apply { hint = "Nom / اللقب" }
            val email = EditText(this@MainActivity).apply { hint = "Email / بريد إلكتروني" }
            val phone = EditText(this@MainActivity).apply { hint = "Téléphone / الهاتف"; inputType = InputType.TYPE_CLASS_PHONE }
            val password = EditText(this@MainActivity).apply { hint = "Mot de passe / كلمة المرور"; inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD }
            val confirm = EditText(this@MainActivity).apply { hint = "Confirmer le mot de passe / تأكيد كلمة المرور"; inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD }
            val genderGroup = RadioGroup(this@MainActivity).apply {
                orientation = RadioGroup.HORIZONTAL
                gravity = Gravity.CENTER
                addView(RadioButton(this@MainActivity).apply { id = View.generateViewId(); text = "Homme / رجل"; isChecked = true })
                addView(RadioButton(this@MainActivity).apply { id = View.generateViewId(); text = "Femme / امرأة" })
            }
            listOf(first, last).forEach { addView(styleInput(it), marginParams(0, 10, 0, 0)) }
            addView(genderGroup, marginParams(0, 8, 0, 0))
            addView(styleInput(phone), marginParams(0, 8, 0, 0))
            listOf(email, password, confirm).forEach { addView(styleInput(it), marginParams(0, 10, 0, 0)) }
            addView(Button(this@MainActivity).apply {
                text = "S'inscrire / تسجيل"
                setTextColor(Color.WHITE)
                background = roundedSurface(bottomGreen)
                elevation = dp(2).toFloat()
                setOnClickListener {
                    when {
                        !validEmail(email.text.toString().trim()) -> showTransientMessage("Email incorrect", "البريد الإلكتروني خاطئ")
                        password.text.isBlank() || password.text.toString() != confirm.text.toString() -> showTransientMessage("Mots de passe incorrects", "كلمتا المرور غير متطابقتين")
                        else -> {
                            val registeredEmail = email.text.toString().trim()
                            authAccount.edit().putString("email", registeredEmail).putString("password", password.text.toString()).apply()
                            useUserAccount(registeredEmail)
                            val selectedGender = if ((genderGroup.getChildAt(1) as RadioButton).isChecked) "Femme" else "Homme"
                            account.edit().putString("first", first.text.toString()).putString("last", last.text.toString()).putString("phone", phone.text.toString()).putString("email", registeredEmail).putString("password", password.text.toString()).putString("gender", selectedGender).apply()
                            showTransientMessage("Inscription réussie", "تم التسجيل بنجاح")
                            first.postDelayed({ useAuthAccount(); showWelcome() }, 900)
                        }
                    }
                }
            }, marginParams(0, 18, 0, 0))
        }
        root.addView(content, FrameLayout.LayoutParams(-1, -1))
        setContentView(root)
    }

    private fun showForgotPassword() {
        val email = EditText(this).apply { hint = "Email / بريد إلكتروني" }
        val result = TextView(this).apply { textSize = 14f; gravity = Gravity.CENTER; setTextColor(green); visibility = View.GONE }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(12), dp(24), 0)
            addView(email)
            addView(result, marginParams(0, 14, 0, 0))
        }
        val dialog = AlertDialog.Builder(this).setTitle("Mot de passe oublié ? / نسيت كلمة المرور؟").setView(content).setPositiveButton("Envoyer / إرسال", null).setNegativeButton("إلغاء", null).create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                if (email.text.toString().trim() == account.getString("email", "")) {
                    result.text = "Votre mot de passe: ${account.getString("password", "")}\nكلمة المرور: ${account.getString("password", "")}"
                    result.visibility = View.VISIBLE
                } else showTransientMessage("Email non trouvé", "البريد الإلكتروني غير موجود")
            }
        }
        dialog.show()
    }

    private fun showEditProfile() {
        if (profileViewMode && currentPage != "profile") pageHistory.add(currentPage)
        currentPage = "profile"
        val first = account.getString("first", "") ?: ""
        val last = account.getString("last", "") ?: ""
        val email = account.getString("email", "") ?: ""
        val phone = account.getString("phone", "") ?: ""
        val gender = account.getString("gender", "") ?: ""
        val impots = account.getString("impots", "") ?: ""
        val casnos = account.getString("casnos", "") ?: ""
        val subscriptions = account.getString("subscriptions", "") ?: ""
        val rent = account.getString("rent", "") ?: ""
        val activeCases = caseRecords.count { !it.disposed }
        val activeComplaints = complaintRecords.count { it.status == "En cours" }
        val closedCases = caseRecords.count { it.disposed }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(paper)
        }
        fun profileRow(french: String, arabic: String, value: String): View = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            addView(label(french, 16, muted, false), LinearLayout.LayoutParams(0, -2, 1f))
            addView(label(value, 19, ink, true).apply { gravity = Gravity.CENTER }, LinearLayout.LayoutParams(0, -2, 1.2f))
            addView(label(arabic, 16, muted, false).apply { gravity = Gravity.RIGHT; textDirection = View.TEXT_DIRECTION_RTL }, LinearLayout.LayoutParams(0, -2, 1f))
        }
        if (profileViewMode) {
            val content = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
                setPadding(dp(24), dp(20), dp(24), dp(30))
                addView(profileAvatar(gender, 90), LinearLayout.LayoutParams(dp(90), dp(90)))
                addView(label("$first $last", 24, ink, true).apply { gravity = Gravity.CENTER }, marginParams(0, 0, 0, 8))
                addView(profileRow("Email", "البريد الإلكتروني", email), marginParams(0, 4, 0, 4))
                addView(profileRow("Téléphone", "الهاتف", phone), marginParams(0, 4, 0, 20))
                addView(bilingualLabel("Cas gérés", "ملفات مدارة", 15, ink, true), marginParams(0, 0, 0, 4))
                addView(profileRow("Dossiers en cours", "ملفات جارية", activeCases.toString()), marginParams(0, 2, 0, 0))
                addView(profileRow("Plaintes en cours", "شكاوى جارية", activeComplaints.toString()), marginParams(0, 2, 0, 0))
                addView(profileRow("Archive", "أرشيف", closedCases.toString()), marginParams(0, 2, 0, 0))
                addView(profileRow("Impôts", "ضرائب", impots.ifBlank { "0" }), marginParams(0, 18, 0, 0))
                addView(profileRow("CASNOS", "كاسنوس", casnos.ifBlank { "0" }), marginParams(0, 12, 0, 0))
                addView(profileRow("Cotisation", "إشتراكات", subscriptions.ifBlank { "0" }), marginParams(0, 12, 0, 0))
                addView(profileRow("Loyer", "كراء", rent.ifBlank { "0" }), marginParams(0, 12, 0, 0))
                addView(Button(this@MainActivity).apply {
                    text = "Modifier / تعديل"
                    setTextColor(Color.WHITE)
                    background = roundedSurface(bottomGreen)
                    elevation = dp(2).toFloat()
                    setOnClickListener {
                        profileViewMode = false
                        showEditProfile()
                    }
                }, marginParams(0, 24, 0, 0))
            }
            root.addView(ScrollView(this).apply { addView(content) })
        } else {
            val firstInput = styleInput(EditText(this).apply { setText(first); hint = "Prénom / الاسم" })
            val lastInput = styleInput(EditText(this).apply { setText(last); hint = "Nom / اللقب" })
            val emailInput = styleInput(EditText(this).apply { setText(email); hint = "Email / بريد إلكتروني"; inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS; setSingleLine(true) })
            val phoneInput = styleInput(EditText(this).apply { setText(phone); hint = "Téléphone / الهاتف"; inputType = InputType.TYPE_CLASS_PHONE })
            val genderGroup = RadioGroup(this).apply {
                orientation = RadioGroup.HORIZONTAL
                gravity = Gravity.CENTER
                val homme = RadioButton(this@MainActivity).apply { id = View.generateViewId(); text = "Homme / رجل"; isChecked = gender.let { it.isBlank() || it.lowercase() in listOf("homme", "male", "رجل") } }
                val femme = RadioButton(this@MainActivity).apply { id = View.generateViewId(); text = "Femme / مرأة"; isChecked = gender.lowercase() in listOf("femme", "female", "مرأة") }
                addView(homme, LinearLayout.LayoutParams(0, -2, 1f))
                addView(femme, LinearLayout.LayoutParams(0, -2, 1f))
            }
            val profileImage = ImageView(this).apply {
                layoutParams = LinearLayout.LayoutParams(dp(90), dp(90))
                setImageResource(profileLogoResource(gender))
                scaleType = ImageView.ScaleType.CENTER_INSIDE
            }
            genderGroup.setOnCheckedChangeListener { _, checkedId ->
                profileImage.setImageResource(if (checkedId == genderGroup.getChildAt(1).id) R.drawable.femalelogo else R.drawable.manlogo)
            }
            val passwordInput = EditText(this).apply { hint = "Mot de passe / كلمة المرور"; inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD }
            val confirmInput = EditText(this).apply { hint = "Confirmer / تأكيد"; inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD }
            val impotsInput = EditText(this).apply { hint = "Impôts / الضرائب"; setText(impots); gravity = Gravity.CENTER }
            val casnosInput = EditText(this).apply { hint = "CASNOS / كاسنوس"; setText(casnos); gravity = Gravity.CENTER }
            val subscriptionsInput = EditText(this).apply { hint = "Cotisation / الاشتراكات"; setText(subscriptions); gravity = Gravity.CENTER }
            val rentInput = EditText(this).apply { hint = "Loyer / الكراء"; setText(rent); gravity = Gravity.CENTER }
            val content = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
                setPadding(dp(24), dp(20), dp(24), dp(30))
                addView(profileImage, marginParams(0, 0, 0, 12))
                addView(firstInput, marginParams(0, 0, 0, 6))
                addView(lastInput, marginParams(0, 0, 0, 6))
                addView(genderGroup, marginParams(0, 0, 0, 16))
                addView(emailInput, marginParams(0, 0, 0, 6))
                addView(phoneInput, marginParams(0, 0, 0, 6))
                addView(styleInput(passwordInput), marginParams(0, 6, 0, 0))
                addView(styleInput(confirmInput), marginParams(0, 6, 0, 0))
                addView(bilingualLabel("Impôts", "الضرائب", 15, ink, true), marginParams(0, 18, 0, 4))
                addView(styleInput(impotsInput), marginParams(0, 4, 0, 0))
                addView(bilingualLabel("CASNOS", "كاسنوس", 15, ink, true), marginParams(0, 12, 0, 4))
                addView(styleInput(casnosInput), marginParams(0, 4, 0, 0))
                addView(bilingualLabel("Cotisation", "الاشتراكات", 15, ink, true), marginParams(0, 12, 0, 4))
                addView(styleInput(subscriptionsInput), marginParams(0, 4, 0, 0))
                addView(bilingualLabel("Loyer", "الكراء", 15, ink, true), marginParams(0, 12, 0, 4))
                addView(styleInput(rentInput), marginParams(0, 4, 0, 0))
                val buttonRow = LinearLayout(this@MainActivity).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER
                    addView(Button(this@MainActivity).apply {
                        text = "Enregister / حفظ"
                        setTextColor(Color.WHITE)
                        background = roundedSurface(bottomGreen)
                        elevation = dp(2).toFloat()
                        setOnClickListener {
                            val selectedGender = if ((genderGroup.getChildAt(1) as RadioButton).isChecked) "Femme" else "Homme"
                            if (!validEmail(emailInput.text.toString().trim())) showTransientMessage("Email incorrect", "البريد الإلكتروني خاطئ")
                            else if (passwordInput.text.toString() != confirmInput.text.toString()) showTransientMessage("Mots de passe incorrects", "كلمتا المرور غير متطابقتين")
                            else {
                                account.edit().putString("first", firstInput.text.toString().trim()).putString("last", lastInput.text.toString().trim()).putString("email", emailInput.text.toString().trim()).putString("phone", phoneInput.text.toString().trim()).putString("gender", selectedGender).putString("password", passwordInput.text.toString()).putString("impots", impotsInput.text.toString()).putString("casnos", casnosInput.text.toString()).putString("subscriptions", subscriptionsInput.text.toString()).putString("rent", rentInput.text.toString()).apply()
                                profileViewMode = true
                                showEditProfile()
                            }
                        }
                    }, LinearLayout.LayoutParams(0, dp(56), 1f))
                    addView(Button(this@MainActivity).apply {
                        text = "Annuler / إلغاء"
                        setTextColor(Color.WHITE)
                        background = roundedSurface(Color.rgb(183, 55, 55))
                        elevation = dp(2).toFloat()
                        setOnClickListener {
                            profileViewMode = true
                            showEditProfile()
                        }
                    }, LinearLayout.LayoutParams(0, dp(56), 1f).apply { setMargins(dp(8), 0, 0, 0) })
                }
                addView(buttonRow, marginParams(0, 24, 0, 0))
            }
            root.addView(ScrollView(this).apply { addView(content) })
        }
        setContentView(pageWithHeader(root))
    }

    private fun createCircularBitmap(source: Bitmap, matrix: Matrix, viewWidth: Int, viewHeight: Int, cropSize: Int): Bitmap {
        val output = Bitmap.createBitmap(cropSize, cropSize, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val paint = Paint().apply { isAntiAlias = true }
        canvas.drawARGB(0, 0, 0, 0)
        paint.color = Color.WHITE
        canvas.drawCircle(cropSize / 2f, cropSize / 2f, cropSize / 2f, paint)
        paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        val cropCenterX = viewWidth / 2f
        val cropCenterY = viewHeight / 2f
        val cropRadius = cropSize / 2f
        val inverse = Matrix()
        matrix.invert(inverse)
        val srcPoints = floatArrayOf(
            cropCenterX - cropRadius, cropCenterY - cropRadius,
            cropCenterX + cropRadius, cropCenterY + cropRadius
        )
        inverse.mapPoints(srcPoints)
        val srcLeft = srcPoints[0].coerceAtLeast(0f)
        val srcTop = srcPoints[1].coerceAtLeast(0f)
        val srcRight = srcPoints[2].coerceAtMost(source.width.toFloat())
        val srcBottom = srcPoints[3].coerceAtMost(source.height.toFloat())
        val srcRect = android.graphics.Rect(
            srcLeft.toInt().coerceAtLeast(0),
            srcTop.toInt().coerceAtLeast(0),
            srcRight.toInt().coerceAtMost(source.width),
            srcBottom.toInt().coerceAtMost(source.height)
        )
        val dstRect = android.graphics.Rect(0, 0, cropSize, cropSize)
        if (srcRect.width() > 0 && srcRect.height() > 0) {
            canvas.drawBitmap(source, srcRect, dstRect, paint)
        }
        return output
    }

    override fun onBackPressed() {
        if (currentPage == "dashboard") {
            val now = System.currentTimeMillis()
            if (now - lastBackPressAt < 2000) {
                finish()
            } else {
                lastBackPressAt = now
                toast("Appuyez encore une fois pour fermer / اضغط مرة أخرى للخروج")
            }
            return
        }
        if (currentPage == "register") {
            useAuthAccount()
            showWelcome()
            return
        }
        if (currentPage == "profile") {
            if (!profileViewMode) {
                profileViewMode = true
                showEditProfile()
                return
            }
            goBackToPreviousPage()
            return
        }
        if (currentPage == "dossiers" || currentPage == "archive") {
            goBackToPreviousPage()
            return
        }
        if (currentPage == "updates") {
            if (lawManagementMode) {
                lawManagementMode = false
                selectedLawTitle = null
                activeLawResults?.let { renderLawGrid(it, "") }
                return
            }
            if (scheduleEditing) {
                scheduleDraft.clear()
                tribunalDraft.clear()
                criminalDraftWeeks.clear()
                scheduleEditing = false
                showUpdatesPage(false)
                return
            }
            goBackToPreviousPage()
            return
        }
        if (currentPage == "reminders") {
            goBackToPreviousPage()
            return
        }
        if (currentPage == "demandes" || currentPage == "takdimati") {
            goBackToPreviousPage()
            return
        }
        if (currentPage == "laws") {
            goBackToPreviousPage()
            return
        }
        if (currentPage == "facebook") {
            val previousPage = if (pageHistory.isNotEmpty()) pageHistory.removeAt(pageHistory.lastIndex) else "dashboard"
            if (previousPage == "updates") showUpdatesPage() else showDashboard()
            return
        }
        if (currentPage == "law") {
            showLawsPage(false)
            return
        }
        goBackToPreviousPage()
    }

    private fun goBackToPreviousPage() {
        if (pageHistory.isEmpty()) {
            if (authAccount.getString("email", "").isNullOrBlank()) showWelcome() else showDashboard()
            return
        }
        currentPage = pageHistory.removeAt(pageHistory.lastIndex)
        when (currentPage) {
            "welcome" -> showWelcome()
            "register" -> showRegistration()
            "dossiers" -> showDossiersPage(false)
            "archive" -> showDossiersPage(true)
            "updates" -> showUpdatesPage()
            "laws" -> showLawsPage()
            "calendar" -> showCalendarPage()
            "clients" -> showClientsPage()
            "reminders" -> showActivityRemindersPage(false)
            "demandes" -> showDemandesPage(false)
            "takdimati" -> showTakdimatiPage(false)
            "plaintes" -> showPlaintesPage()
            "profile" -> showEditProfile()
            "about" -> showAboutDialog()
            "payments" -> showPaymentsDialog()
            "law" -> showLawsPage(false)
            "facebook" -> showFacebookPostsPage()
            else -> showDashboard()
        }
    }

    private fun openDossiersPage() {
        if (currentPage != "dashboard") pageHistory.add(currentPage)
        currentPage = "dossiers"
        showDossiersPage(false)
    }

    private fun openCaseDetails(record: CaseRecord) {
        pageHistory.add(currentPage)
        currentPage = "case"
        selectedRecord = record
        showCaseDetails(record)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: android.content.Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode == RESULT_OK && data?.data != null) {
            if (requestCode == 950) {
                contentResolver.openOutputStream(data.data!!)?.bufferedWriter()?.use { writer ->
                    writer.appendLine("number,year,title,client,phone,adverse,lawyer,jurisdiction,type,disposed,hearingDate")
                    caseRecords.forEach { record -> writer.appendLine(listOf(record.number, record.year, record.title, record.client, record.phone, record.adverse, record.lawyer, record.jurisdiction, record.type, record.disposed.toString(), record.hearingDate).joinToString(",") { CsvUtil.escape(it) }) }
                }
                toast("Sauvegarde CSV créée / تم إنشاء نسخة CSV")
                return
            }
            if (requestCode == 951) {
                contentResolver.openInputStream(data.data!!)?.bufferedReader()?.useLines { lines ->
                    caseRecords.clear()
                    lines.drop(1).forEach { line ->
                        val row = CsvUtil.parseRow(line)
                        if (row.size >= 11) caseRecords.add(CaseRecord(row[0], row[1], row[2], row[3], row[4], row[5], row[6], row[7], row[8], row[9].equals("true", true), hearingDate = row[10]))
                    }
                }
                saveLocalData()
                loadLocalData()
                showDashboard()
                return
            }
            if (requestCode == 801) {
                val record = selectedRecord
                if (record == null) {
                    toast("Impossible d'associer ce fichier à un dossier / تعذر ربط الملف بالملف")
                    return
                }
                val sourceUri = data.data!!
                Thread {
                    val result = runCatching {
                        val displayName = contentResolver.query(sourceUri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                            if (cursor.moveToFirst()) cursor.getString(0) else "Fichier"
                        } ?: "Fichier"
                        val type = contentResolver.getType(sourceUri).orEmpty()
                        val extension = displayName.substringAfterLast('.', "bin").lowercase().replace(Regex("[^a-z0-9]"), "")
                        val safeName = "attachment_${System.currentTimeMillis()}.$extension"
                        val storedFile = File(filesDir, safeName)
                        contentResolver.openInputStream(sourceUri)?.use { input -> storedFile.outputStream().use { output -> input.copyTo(output) } }
                        CaseAttachment(displayName, "internal://$safeName", type)
                    }
                    runOnUiThread {
                        result.onSuccess { attachment ->
                            caseAttachments.getOrPut(caseKey(record)) { mutableListOf() }.add(attachment)
                            saveLocalData()
                            showTransientMessage("Fichier ajouté", "تمت إضافة الملف")
                            showCaseDetails(record)
                        }.onFailure { toast("Impossible d'ajouter ce fichier / تعذر إضافة الملف") }
                    }
                }.start()
                return
            }
            if (requestCode == 802) {
                val record = selectedRecord
                val oldAttachment = pendingAttachment
                if (record == null || oldAttachment == null) return
                val sourceUri = data.data!!
                Thread {
                    val result = runCatching {
                        val displayName = contentResolver.query(sourceUri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                            if (cursor.moveToFirst()) cursor.getString(0) else oldAttachment.name
                        } ?: oldAttachment.name
                        val type = contentResolver.getType(sourceUri).orEmpty()
                        val extension = displayName.substringAfterLast('.', "bin").lowercase().replace(Regex("[^a-z0-9]"), "")
                        val safeName = "attachment_${System.currentTimeMillis()}.$extension"
                        val storedFile = File(filesDir, safeName)
                        contentResolver.openInputStream(sourceUri)?.use { input -> storedFile.outputStream().use { output -> input.copyTo(output) } }
                        CaseAttachment(displayName, "internal://$safeName", type)
                    }
                    runOnUiThread {
                        result.onSuccess { replacement ->
                            File(filesDir, oldAttachment.uri.removePrefix("internal://")).delete()
                            caseAttachments[caseKey(record)]?.let { attachments ->
                                val index = attachments.indexOf(oldAttachment)
                                if (index >= 0) attachments[index] = replacement
                            }
                            pendingAttachment = null
                            saveLocalData()
                            showTransientMessage("Fichier modifié", "تم تعديل الملف")
                            showCaseDetails(record)
                        }.onFailure { toast("Impossible de modifier ce fichier / تعذر تعديل الملف") }
                    }
                }.start()
                return
            }
            if (requestCode == 703) {
                val title = pendingLawTitle.ifBlank {
                    contentResolver.query(data.data!!, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                        if (cursor.moveToFirst()) cursor.getString(0) else "Document juridique"
                    } ?: "Document juridique"
                }
                val sourceUri = data.data!!
                val displayName = contentResolver.query(sourceUri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else "law.bin"
                } ?: "law.bin"
                val extension = displayName.substringAfterLast('.', "bin").lowercase().replace(Regex("[^a-z0-9]"), "")
                val safeName = "law_${System.currentTimeMillis()}.$extension"
                val storedFile = File(filesDir, safeName)
                contentResolver.openInputStream(sourceUri)?.use { input -> storedFile.outputStream().use { output -> input.copyTo(output) } }
                lawDocuments.removeAll { it.title.normalizedLawTitle() == title.normalizedLawTitle() }
                lawDocuments.add(LawDocument(title, "internal://$safeName"))
                saveLocalData()
                showTransientMessage("Document ajouté", "تمت إضافة الوثيقة")
                if (currentPage == "updates") showUpdatesPage()
                pendingLawTitle = ""
                return
            }
            toast(when (requestCode) {
                701 -> "Photo de la Cour ajoutée"
                702 -> "Photo du Tribunal ajoutée"
                else -> "Fichier ajouté / تمت إضافة الملف"
            })
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 910 && grantResults.firstOrNull() == android.content.pm.PackageManager.PERMISSION_GRANTED) {
            pendingCallNumber?.let { startActivity(Intent(Intent.ACTION_CALL, android.net.Uri.parse("tel:$it"))) }
            pendingCallNumber = null
        }
    }

    private fun showDashboard() {
        refreshCounts()
        currentPage = "dashboard"
        pageHistory.clear()
        val root = SwipeFrameLayout(this).apply {
            setBackgroundColor(Color.WHITE)
        }
        root.setOnDrawerSwipeListener { shouldOpen -> if (shouldOpen) showMenu(root) else closeActiveDrawer?.invoke() }
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(paper)
        }
        page.addView(header(root), LinearLayout.LayoutParams(-1, -2))

        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(20), dp(20), dp(96))
        }
        content.addView(bilingualLabel(homeFrenchDate(), homeArabicDate(), 18, Color.BLACK, true))
        val searchResults = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        content.addView(searchBar("Rechercher un nom, numéro, téléphone ou date / بحث", "Rechercher / بحث") { query ->
            renderSearchResults(searchResults, query)
        }, marginParams(0, 16, 0, 0))
        content.addView(searchResults, marginParams(0, 12, 0, 0))
        content.addView(sectionTitle("Accès rapide", "وصول سريع"), marginParams(0, 16, 0, 10))
        content.addView(quickAccessRow())
        content.addView(summaryRow(), marginParams(0, 16, 0, 0))
        content.addView(sectionTitle("Prochaines audiences", "الجلسات القادمة"), marginParams(0, 26, 0, 10))
        content.addView(hearingSquares())
        content.addView(sectionTitle("Recours", "الطعون"), marginParams(0, 26, 0, 10))
        content.addView(recoursSection())
        content.addView(sectionTitle("Plaintes", "الشكاوى"), marginParams(0, 26, 0, 10))
        content.addView(homePlaintesSection())
        content.addView(sectionTitle("Activités", "عمليات"), marginParams(0, 26, 0, 10))
        content.addView(actionButton("Rappel / تذكير") { showActivityRemindersPage() }, marginParams(0, 0, 0, 10))
        content.addView(actionButton("Demandes / طلبات") { showDemandesPage() }, marginParams(0, 0, 0, 10))
        content.addView(actionButton("Takdimati / تقديمات") { showTakdimatiPage() }, marginParams(0, 0, 0, 10))
        content.addView(actionButton("Plateforme digitale\nالأرضية الرقمية") { openDigitalPlatform() }, marginParams(0, 0, 0, 10))
        content.addView(facebookUpdatesCard(), marginParams(0, 20, 0, 0))
        content.layoutTransition = LayoutTransition().apply {
            setDuration(360)
            enableTransitionType(LayoutTransition.CHANGING)
        }
        scroll.addView(content)
        page.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(page, FrameLayout.LayoutParams(-1, -1))
        setContentView(root)
    }

    private fun header(root: FrameLayout): View = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(20), dp(18), dp(20), dp(14))
        if (currentPage != "dashboard") {
            addView(ImageButton(this@MainActivity).apply {
                contentDescription = "Retour / رجوع"
                setImageResource(android.R.drawable.ic_media_previous)
                setColorFilter(bottomGreen)
                setBackgroundColor(Color.TRANSPARENT)
                setOnClickListener { onBackPressed() }
            }, LinearLayout.LayoutParams(dp(48), dp(48)))
        }
        if (currentPage == "dashboard") {
            addView(View(this@MainActivity), LinearLayout.LayoutParams(dp(48), dp(1)))
            addView(ImageView(this@MainActivity).apply {
                setImageResource(R.drawable.maktabi_logo)
                scaleType = ImageView.ScaleType.CENTER_INSIDE
            }, LinearLayout.LayoutParams(0, dp(54), 1f))
        } else if (currentPage == "about") {
            val brand = TextView(this@MainActivity).apply {
                text = "Maktabi V 1.0"
                textSize = 15f
                setTextColor(ink)
                typeface = Typeface.DEFAULT_BOLD
            }
            addView(brand, LinearLayout.LayoutParams(0, -2, 1f))
        } else {
            addView(View(this@MainActivity), LinearLayout.LayoutParams(0, 1, 1f))
        }
        val menu = ImageButton(this@MainActivity).apply {
            contentDescription = "Menu / القائمة"
            setImageResource(android.R.drawable.ic_menu_sort_by_size)
            gravity = Gravity.CENTER
            setColorFilter(bottomGreen)
            setBackgroundColor(Color.TRANSPARENT)
            setOnClickListener { showMenu(root) }
        }
        addView(menu, LinearLayout.LayoutParams(dp(48), dp(48)))
    }

    private fun summaryRow(): View = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        addView(statCard(caseRecords.count { !it.disposed }.toString(), "En cours", "جارية", green).apply { setOnClickListener { openDossiersPage() } }, LinearLayout.LayoutParams(0, dp(118), 1f))
        addView(statCard(archivedCases.toString(), "Archive", "أرشيف", gold).apply { setOnClickListener { showDossiersPage(true) } }, marginWeightParams(10, 1f))
        addView(statCard(pendingPayments.toString(), "Paiements", "الأتعاب", gold).apply { setOnClickListener { showPaymentsDialog() } }, marginWeightParams(10, 1f))
    }

    private fun statCard(value: String, french: String, arabic: String, accent: Int): View = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(14), dp(12), dp(10), dp(8))
        background = roundedSurface(Color.WHITE)
        elevation = dp(2).toFloat()
        addView(label(value, 39, accent, true).apply { gravity = Gravity.CENTER }, LinearLayout.LayoutParams(-1, -2))
        addView(verticalBilingualLabel(french, arabic, 18, muted, false), LinearLayout.LayoutParams(-1, -2))
    }

    private fun verticalBilingualLabel(french: String, arabic: String, size: Int, color: Int, bold: Boolean): View = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        addView(label(french, size, color, bold).apply { gravity = Gravity.CENTER })
        addView(label(arabic, size, color, bold).apply { textDirection = View.TEXT_DIRECTION_RTL; gravity = Gravity.CENTER })
    }

    private fun hearingSquare(record: CaseRecord, title: String, arabicTitle: String, time: String, arabicTime: String, accent: Int): View = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER
        setPadding(dp(10), dp(10), dp(10), dp(10))
        background = roundedSurface(Color.WHITE)
        elevation = dp(2).toFloat()
        addView(label(displayCaseNumber(record), 24, ink, true).apply { gravity = Gravity.CENTER })
        addView(label(upcomingDate(record), 23, gold, true).apply { gravity = Gravity.CENTER }, marginParams(0, 4, 0, 0))
        addView(label(displayClientName(record.client), 19, Color.BLACK, true).apply { gravity = Gravity.CENTER }, marginParams(0, 10, 0, 0))
        addView(label(displayAdverseName(record), 18, ink, false).apply { gravity = Gravity.CENTER }, marginParams(0, 5, 0, 0))
        addView(label(record.jurisdiction, 17, ink, false).apply { gravity = Gravity.CENTER }, marginParams(0, 5, 0, 0))
        addView(label(record.type, 17, ink, false).apply { gravity = Gravity.CENTER }, marginParams(0, 4, 0, 0))
        caseUpdates[caseKey(record)]?.lastOrNull()?.reason?.takeIf { it.isNotBlank() }?.let { reason ->
            addView(label(reason, 17, gold, true).apply { gravity = Gravity.CENTER }, marginParams(0, 4, 0, 0))
        }
        addView(actionButton("Rappel / تذكير") { showReminderDialog(record) }, LinearLayout.LayoutParams(-1, dp(48)).apply { setMargins(dp(8), dp(10), dp(8), 0) })
        setOnClickListener { openCaseDetails(record) }
    }

    private fun hearingSquares(): View = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        val records = caseRecords.filter { !it.disposed && (it.hearingDate.isNotBlank() || caseUpdates[caseKey(it)].orEmpty().isNotEmpty()) }
            .filter { agendaDate(it)?.let { date -> date >= todayKey() } == true }
            .sortedBy { agendaDate(it) ?: "9999-99-99" }
            .distinctBy { caseKey(it) }
        if (records.isEmpty()) {
            addView(statCard("0", "Aucune audience", "لا توجد جلسات", muted), LinearLayout.LayoutParams(0, dp(150), 1f))
            return@apply
        }
        val cards = LinearLayout(this@MainActivity).apply { orientation = LinearLayout.HORIZONTAL }
        records.forEachIndexed { index, record ->
            cards.addView(hearingSquare(record, "Audience", "جلسة", upcomingDate(record), upcomingDate(record), gold), LinearLayout.LayoutParams(dp(230), dp(360)).apply { setMargins(if (index == 0) 0 else dp(10), 0, 0, 0) })
        }
        addView(HorizontalScrollView(this@MainActivity).apply { isHorizontalScrollBarEnabled = false; addView(cards) }, LinearLayout.LayoutParams(-1, dp(360)))
    }

    private fun recoursSection(): View = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        val records = recoursRecords()
        if (records.isEmpty()) {
            addView(statCard("0", "Aucun recours actuellement", "لا يوجد طعون حاليا", muted), LinearLayout.LayoutParams(0, dp(150), 1f))
        } else {
            val cards = LinearLayout(this@MainActivity).apply { orientation = LinearLayout.HORIZONTAL }
            records.forEachIndexed { index, record ->
                cards.addView(LinearLayout(this@MainActivity).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER
                    setPadding(dp(10), dp(10), dp(10), dp(10))
                    background = roundedSurface(Color.WHITE)
                    elevation = dp(2).toFloat()
                    addView(hearingSquareContent(record))
                    addView(recoursCountdown(record), marginParams(0, 10, 0, 0))
                    setOnClickListener { openCaseDetails(record) }
                }, LinearLayout.LayoutParams(dp(230), dp(360)).apply { setMargins(if (index == 0) 0 else dp(10), 0, 0, 0) })
            }
            addView(HorizontalScrollView(this@MainActivity).apply { isHorizontalScrollBarEnabled = false; addView(cards) }, LinearLayout.LayoutParams(-1, dp(360)))
        }
    }

    private fun homePlaintesSection(): View = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        val records = complaintRecords.filter { it.status == "En cours" }
        if (records.isEmpty()) {
            addView(statCard("0", "Aucune plainte", "لا توجد شكاوى", muted), LinearLayout.LayoutParams(0, dp(150), 1f))
        } else {
            val cards = LinearLayout(this@MainActivity).apply { orientation = LinearLayout.HORIZONTAL }
            records.forEachIndexed { index, complaint ->
                cards.addView(LinearLayout(this@MainActivity).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER
                    setPadding(dp(14), dp(18), dp(14), dp(18))
                    background = roundedSurface(Color.WHITE)
                    elevation = dp(2).toFloat()
                    addView(label(complaint.title.ifBlank { "Plainte ${complaint.number}" }, 19, ink, true).apply { gravity = Gravity.CENTER })
                    addView(label(complaint.client, 17, muted, false).apply { gravity = Gravity.CENTER }, marginParams(0, 12, 0, 0))
                    addView(label(complaint.status, 16, green, true).apply { gravity = Gravity.CENTER }, marginParams(0, 8, 0, 0))
                    setOnClickListener { openComplaintDetails(complaint) }
                }, LinearLayout.LayoutParams(dp(230), dp(150)).apply { setMargins(if (index == 0) 0 else dp(10), 0, 0, 0) })
            }
            addView(HorizontalScrollView(this@MainActivity).apply { isHorizontalScrollBarEnabled = false; addView(cards) }, LinearLayout.LayoutParams(-1, dp(150)))
        }
    }

    private fun recoursRecords(): List<CaseRecord> = caseRecords
        .filter { it.disposed && deliberationDate(it) != null && isRecoursCase(it) }
        .filter { record -> recoursDeadline(record)?.let { System.currentTimeMillis() <= it + 24L * 60 * 60 * 1000 } ?: true }
        .sortedWith(compareBy({ recoursDeadline(it) ?: Long.MAX_VALUE }, { deliberationDate(it).orEmpty() }))

    private fun newestRecoursRecord(): CaseRecord? = recoursRecords().firstOrNull()

    private fun isRecoursCase(record: CaseRecord): Boolean {
        val text = (record.jurisdiction + " " + record.type).lowercase()
        return text.contains("معارضة") || (!text.contains("cour supreme") && (text.contains("tribunal") || text.contains("cour")) && text.contains("جنح"))
    }

    private fun deliberationDate(record: CaseRecord): String? = caseUpdates[caseKey(record)].orEmpty()
        .filter { it.status.contains("Délibération", true) || it.status.contains("مداولة") || it.reason.contains("مداولة") }
        .mapNotNull { update ->
            Regex("(\\d{2})/(\\d{2})/(\\d{4})").find(update.date)?.let { match -> "${match.groupValues[3]}-${match.groupValues[2]}-${match.groupValues[1]}" to update.date }
        }
        .maxByOrNull { it.first }?.second

    private fun recoursDeadline(record: CaseRecord): Long? {
        val text = (record.jurisdiction + " " + record.type).lowercase()
        if (text.contains("معارضة")) return null
        val days = when {
            text.contains("tribunal") && text.contains("جنح") -> 10
            text.contains("cour") && !text.contains("cour supreme") && text.contains("جنح") -> 8
            else -> return null
        }
        return runCatching {
            val date = SimpleDateFormat("dd/MM/yyyy", Locale.US).parse(deliberationDate(record) ?: return@runCatching 0L) ?: return@runCatching 0L
            Calendar.getInstance().apply { time = date; add(Calendar.DAY_OF_MONTH, days); set(Calendar.HOUR_OF_DAY, 23); set(Calendar.MINUTE, 59); set(Calendar.SECOND, 59); set(Calendar.MILLISECOND, 999) }.timeInMillis
        }.getOrNull()
    }

    private fun recoursTitle(record: CaseRecord): String {
        val text = (record.jurisdiction + " " + record.type).lowercase()
        return when {
            text.contains("معارضة") -> "معارضة"
            text.contains("tribunal") -> "استئناف · Cour"
            else -> "طعن بالنقض · Cour supreme"
        }
    }

    private fun recoursCountdown(record: CaseRecord): TextView = TextView(this).apply {
        gravity = Gravity.CENTER
        textSize = 16f
        setPadding(dp(8), dp(8), dp(8), dp(8))
        val deadline = recoursDeadline(record)
        if (deadline == null) {
            text = "معارضة\nأجل مفتوح"
            setTextColor(Color.WHITE)
            background = roundedSurface(green)
            return@apply
        }
        val update = object : Runnable {
            override fun run() {
                val remaining = deadline - System.currentTimeMillis()
                val twentyFourHours = 24L * 60 * 60 * 1000
                when {
                    remaining <= 0L -> { text = "منتهية\n${recoursTitle(record)}"; setTextColor(ink); background = roundedSurface(Color.WHITE); clearAnimation() }
                    remaining <= twentyFourHours -> { text = "قريبا جدا\n${formatCountdown(remaining)}\n${recoursTitle(record)}"; setTextColor(Color.WHITE); background = roundedSurface(Color.rgb(190, 52, 48)); startPulseAnimation(this@apply); postDelayed(this, 1000L) }
                    remaining <= 48L * 60 * 60 * 1000 -> { text = "قريبا\n${formatCountdown(remaining)}\n${recoursTitle(record)}"; setTextColor(Color.WHITE); background = roundedSurface(Color.rgb(218, 139, 31)); startPulseAnimation(this@apply); postDelayed(this, 1000L) }
                    else -> { text = "تنبيه\n${formatCountdown(remaining)}\n${recoursTitle(record)}"; setTextColor(Color.WHITE); background = roundedSurface(green); startPulseAnimation(this@apply); postDelayed(this, 1000L) }
                }
            }
        }
        post(update)
    }

    private fun upcomingDate(record: CaseRecord): String = caseUpdates[caseKey(record)].orEmpty().lastOrNull()?.date ?: record.hearingDate.ifBlank { "Date à définir" }

    private fun showAudiencePreview(record: CaseRecord, title: String, arabicTitle: String, time: String, arabicTime: String) {
        val details = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(20), dp(8), dp(20), 0)
            addView(label(record.title, 21, ink, true).apply { gravity = Gravity.CENTER })
            addView(label(displayCaseNumber(record), 21, ink, true).apply { gravity = Gravity.CENTER }, marginParams(0, 8, 0, 0))
            addView(label(displayClientName(record.client), 27, muted, true).apply { gravity = Gravity.CENTER }, marginParams(0, 18, 0, 0))
                addView(label(displayAdverseName(record), 18, ink, true).apply { gravity = Gravity.CENTER }, marginParams(0, 8, 0, 0))
            addView(label(time, 20, gold, true).apply { gravity = Gravity.CENTER }, marginParams(0, 14, 0, 0))
            caseUpdates[caseKey(record)]?.lastOrNull()?.let { update ->
                val reasonRow = LinearLayout(this@MainActivity).apply {
                    gravity = Gravity.CENTER_VERTICAL
                    addView(label("Raison", 16, muted, false), LinearLayout.LayoutParams(0, -2, 1f))
                    addView(label(update.reason, 18, ink, true).apply { gravity = Gravity.CENTER }, LinearLayout.LayoutParams(0, -2, 2f))
                    addView(label("السبب", 16, muted, false).apply { textDirection = View.TEXT_DIRECTION_RTL; gravity = Gravity.RIGHT }, LinearLayout.LayoutParams(0, -2, 1f))
                }
                addView(reasonRow, marginParams(0, 10, 0, 0))
            }
        }
        AlertDialog.Builder(this).setTitle("Audience / جلسة").setView(details).setPositiveButton("Plus de détails    مزيد من المعلومات") { _, _ -> openCaseDetails(record) }.setNegativeButton("Annuler / إلغاء", null).show()
    }

    private fun hearingCard(title: String, arabicTitle: String, time: String, arabicTime: String, location: String, arabicLocation: String, accent: Int): View = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(16), dp(15), dp(12), dp(15))
        background = roundedSurface(Color.WHITE)
        elevation = dp(2).toFloat()
        val stripe = View(this@MainActivity).apply { setBackgroundColor(accent) }
        addView(stripe, LinearLayout.LayoutParams(dp(4), -1))
        val details = LinearLayout(this@MainActivity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), 0, dp(8), 0)
            addView(bilingualLabel(title, arabicTitle, 15, ink, true))
            addView(bilingualLabel(time, arabicTime, 13, accent, true), marginParams(0, 5, 0, 0))
            addView(bilingualLabel(location, arabicLocation, 12, muted, false), marginParams(0, 3, 0, 0))
        }
        addView(details, LinearLayout.LayoutParams(0, -2, 1f))
        addView(label("›", 28, muted, false))
    }

    private fun activityCard(value: String, title: String, arabicTitle: String, subtitle: String, arabicSubtitle: String, accent: Int): View = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(16), dp(14), dp(16), dp(14))
        background = roundedSurface(Color.WHITE)
        elevation = dp(2).toFloat()
        addView(label(value, 26, accent, true), LinearLayout.LayoutParams(dp(58), -2))
        val text = LinearLayout(this@MainActivity).apply {
            orientation = LinearLayout.VERTICAL
            addView(bilingualLabel(title, arabicTitle, 15, ink, true))
            addView(bilingualLabel(subtitle, arabicSubtitle, 12, muted, false), marginParams(0, 4, 0, 0))
        }
        addView(text, LinearLayout.LayoutParams(0, -2, 1f))
        addView(label("›", 28, muted, false))
    }

    private fun quickAccessRow(): View = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        layoutTransition = LayoutTransition().apply {
            setDuration(360)
            enableTransitionType(LayoutTransition.CHANGING)
        }
        addView(LinearLayout(this@MainActivity).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(actionButton("+  Nouveau dossier\n   ملف جديد") { showNewCaseDialog() }, LinearLayout.LayoutParams(0, dp(56), 1f))
            addView(actionButton("Clients\nزبائن") { showClientsPage() }, marginWeightParams(10, 1f))
        }, marginParams(0, 0, 0, 10))
        val expandButtons = LinearLayout(this@MainActivity).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(actionButton("Calendrier\nالجدول") { showCalendarPage() }, LinearLayout.LayoutParams(0, dp(56), 1f))
            addView(actionButton("Ajouter une plainte\nشكوى جديدة") { showAddComplaintDialog() }, marginWeightParams(10, 1f))
        }
        val lowerButtons = LinearLayout(this@MainActivity).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(actionButton("Lois\nقوانين") { showLawsPage() }, LinearLayout.LayoutParams(0, dp(56), 1f))
            addView(actionButton("Emploi De Temp\nاستعمال الزمن") { showUpdatesPage() }, marginWeightParams(10, 1f))
        }
        val extraButtons = LinearLayout(this@MainActivity).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
            addView(expandButtons, marginParams(0, 0, 0, 10))
            addView(lowerButtons, marginParams(0, 10, 0, 0))
        }
        addView(extraButtons, marginParams(0, 0, 0, 10))
        val arrow = ImageButton(this@MainActivity).apply {
            contentDescription = "Afficher plus de raccourcis / إظهار المزيد"
            setImageResource(android.R.drawable.arrow_down_float)
            setColorFilter(bottomGreen)
            setBackgroundColor(Color.TRANSPARENT)
            addTactilePressAnimation()
        }
        var expanded = false
        arrow.setOnClickListener {
            expanded = !expanded
            val arrowTargetRotation = if (expanded) 180f else 0f
            val arrowTargetY = if (expanded) dp(4).toFloat() else 0f
            arrow.animate().cancel()
            arrow.animate()
                .rotation(arrowTargetRotation)
                .translationY(arrowTargetY)
                .setDuration(360)
                .setInterpolator(AccelerateDecelerateInterpolator())
                .start()
            if (expanded) {
                extraButtons.visibility = View.VISIBLE
                listOf(expandButtons, lowerButtons).forEachIndexed { index, row ->
                    row.alpha = 0f
                    row.translationY = -dp(18).toFloat()
                    row.animate()
                        .alpha(1f)
                        .translationY(0f)
                        .setStartDelay(index * 70L)
                        .setDuration(360)
                        .setInterpolator(AccelerateDecelerateInterpolator())
                        .start()
                }
            } else {
                listOf(lowerButtons, expandButtons).forEachIndexed { index, row ->
                    row.animate()
                        .alpha(0f)
                        .translationY(-dp(18).toFloat())
                        .setStartDelay(index * 70L)
                        .setDuration(360)
                        .setInterpolator(AccelerateDecelerateInterpolator())
                        .start()
                }
                extraButtons.postDelayed({
                    if (!expanded) {
                        extraButtons.visibility = View.GONE
                        expandButtons.translationY = 0f
                        lowerButtons.translationY = 0f
                    }
                }, 430)
            }
        }
        addView(arrow, LinearLayout.LayoutParams(-1, dp(42)))
    }

    private fun openDigitalPlatform() {
        val intent = Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://tadjrib.mjustice.dz/login.php"))
        runCatching { startActivity(Intent.createChooser(intent, "Choisir un navigateur / اختر المتصفح")) }
            .onFailure { toast("Aucun navigateur disponible / لا يوجد متصفح متاح") }
    }

    private fun homeFrenchDate(): String =
        SimpleDateFormat("EEEE, dd MMMM yyyy", Locale.FRENCH)
            .format(Calendar.getInstance().time)
            .uppercase(Locale.FRENCH)

    private fun homeArabicDate(): String {
        val calendar = Calendar.getInstance()
        val arabicDays = arrayOf("", "الأحد", "الاثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت")
        val arabicMonths = arrayOf(
            "محرم", "صفر", "ربيع الأول", "ربيع الثاني", "جمادى الأولى", "جمادى الثانية",
            "رجب", "شعبان", "رمضان", "شوال", "ذو القعدة", "ذو الحجة"
        )
        val hijri = android.icu.util.IslamicCalendar().apply { timeInMillis = calendar.timeInMillis }
        val day = String.format(Locale.US, "%02d", hijri.get(android.icu.util.IslamicCalendar.DAY_OF_MONTH))
        val year = hijri.get(android.icu.util.IslamicCalendar.YEAR).toString()
        return "${arabicDays[calendar.get(Calendar.DAY_OF_WEEK)]}، $day ${arabicMonths[hijri.get(android.icu.util.IslamicCalendar.MONTH)]} $year"
    }

    private fun showCalendarPage(addToHistory: Boolean = true) {
        if (addToHistory) pageHistory.add(currentPage)
        currentPage = "calendar"
        val content = pageContent("Calendrier", "التقويم")
        val dayCases = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val calendar = CalendarView(this).apply {
            date = System.currentTimeMillis()
            setOnDateChangeListener { _, year, month, dayOfMonth ->
                renderCalendarCases(dayCases, "%04d-%02d-%02d".format(year, month + 1, dayOfMonth))
            }
        }
        content.addView(calendar, LinearLayout.LayoutParams(-1, dp(340)))
        content.addView(bilingualLabel("Dossiers de la date sélectionnée", "ملفات التاريخ المحدد", 18, ink, true), marginParams(0, 12, 0, 8))
        content.addView(dayCases)
        renderCalendarCases(dayCases, todayKey())
        setContentView(pageWithHeader(ScrollView(this).apply { addView(content) }))
    }

    private fun renderCalendarCases(container: LinearLayout, dateKey: String) {
        container.removeAllViews()
        val records = caseRecords.filter { agendaDate(it) == dateKey }
        if (records.isEmpty()) {
            container.addView(bilingualLabel("Aucune audience ce jour", "لا توجد جلسة في هذا اليوم", 15, muted, false))
        } else records.forEach { record -> container.addView(calendarCaseRow(record), marginParams(0, 0, 0, 8)) }
    }

    private fun calendarCaseRow(record: CaseRecord): View = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(14), dp(10), dp(14), dp(10))
        background = roundedSurface(Color.WHITE)
        val updates = caseUpdates[caseKey(record)].orEmpty()
        addView(label("${agendaDate(record)?.let { updates.lastOrNull()?.date ?: record.hearingDate } ?: "Date"} · ${displayCaseNumber(record)}", 16, gold, true).apply { gravity = Gravity.CENTER })
        if (record.disposed && record.indexNumber.isNotBlank()) {
            addView(label("Affaire N. ${record.number}/${record.year.takeLast(2)}", 15, muted, true).apply { gravity = Gravity.CENTER }, marginParams(0, 3, 0, 0))
            addView(label("Répertoire N. ${record.indexNumber}/${record.indexYear.ifBlank { record.year }.takeLast(2)}", 15, green, true).apply { gravity = Gravity.CENTER }, marginParams(0, 3, 0, 0))
        }
        addView(label(displayClientName(record.client), 16, Color.BLACK, true).apply { gravity = Gravity.CENTER }, marginParams(0, 4, 0, 0))
        addView(label(record.title, 15, ink, false).apply { gravity = Gravity.CENTER }, marginParams(0, 4, 0, 0))
        if (record.disposed) updates.lastOrNull { it.status.startsWith("Délibération") }?.let { deliberation ->
            addView(label("Délibération: ${deliberation.reason}", 15, ink, true).apply { gravity = Gravity.CENTER }, marginParams(0, 4, 0, 0))
            addView(label(deliberation.date, 14, muted, false).apply { gravity = Gravity.CENTER }, marginParams(0, 2, 0, 0))
        }
        setOnClickListener { openCaseDetails(record) }
    }

    private fun bottomNavigation(): View = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER
        setPadding(dp(8), dp(8), dp(8), dp(10))
        background = roundedSurface(bottomGreen)
        addView(navButton("Accueil\nالرئيسية", true), LinearLayout.LayoutParams(0, dp(58), 1f))
        addView(navButton("Dossiers\nالملفات", false).apply { setOnClickListener { openDossiersPage() } }, LinearLayout.LayoutParams(0, dp(58), 1f))
        addView(navButton("Calendrier\nالجدول", false).apply { setOnClickListener { showCalendarPage() } }, LinearLayout.LayoutParams(0, dp(58), 1f))
        addView(navButton("Plus\nالمزيد", false), LinearLayout.LayoutParams(0, dp(58), 1f))
    }

    private fun navButton(text: String, selected: Boolean): Button = Button(this).apply {
        this.text = text
        textSize = 11f
        setTextColor(Color.WHITE)
        isAllCaps = false
        setBackgroundColor(Color.TRANSPARENT)
        setOnClickListener { if (!selected) toast("$text page is next") }
    }

    private fun actionButton(text: String, action: () -> Unit): Button = Button(this).apply {
        this.text = text
        textSize = 13f
        isAllCaps = false
        setTextColor(Color.WHITE)
        background = roundedSurface(bottomGreen)
        elevation = dp(2).toFloat()
        setOnClickListener { action() }
    }

    private fun Button.tabButtonStyle(selected: Boolean) {
        background = roundedSurface(if (selected) inputGreen else bottomGreen)
        setTextColor(if (selected) ink else Color.WHITE)
    }

    private fun sectionTitle(french: String, arabic: String): View = bilingualLabel(french, arabic, 18, ink, true)

    private fun bilingualLabel(french: String, arabic: String, size: Int, color: Int, bold: Boolean): View = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        addView(label(french, size, color, bold), LinearLayout.LayoutParams(0, -2, 1f))
        addView(label(arabic, size, color, bold).apply { typeface = Typeface.create("GE Dinar One", if (bold) Typeface.BOLD else Typeface.NORMAL); textDirection = View.TEXT_DIRECTION_RTL; gravity = Gravity.RIGHT }, LinearLayout.LayoutParams(0, -2, 1f))
    }

    private fun label(text: String, size: Int, color: Int, bold: Boolean): TextView = TextView(this).apply {
        this.text = text
        textSize = size.toFloat()
        setTextColor(color)
        if (bold) typeface = Typeface.DEFAULT_BOLD
    }

    private fun validEmail(email: String): Boolean = Regex("^[A-Za-z0-9._%+-]+@(gmail|hotmail|outlook)\\.(fr|com)$", RegexOption.IGNORE_CASE).matches(email)

    private fun showTransientMessage(french: String, arabic: String) {
        val message = TextView(this).apply {
            text = "$french\n$arabic"
            textSize = 14f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setPadding(dp(22), dp(12), dp(22), dp(12))
            background = GradientDrawable().apply { setColor(if (french.contains("réussie")) green else Color.rgb(183, 55, 55)); cornerRadius = dp(8).toFloat() }
            alpha = 0f
        }
        val root = findViewById<FrameLayout>(android.R.id.content)
        root.addView(message, FrameLayout.LayoutParams(-1, -2, Gravity.TOP).apply { setMargins(dp(28), dp(48), dp(28), 0) })
        message.animate().alpha(1f).setDuration(180).setInterpolator(AccelerateDecelerateInterpolator()).withEndAction {
            message.postDelayed({ message.animate().alpha(0f).setDuration(240).withEndAction { root.removeView(message) }.start() }, 650)
        }.start()
    }

    private fun requestAppPermissions() {
        val permissions = mutableListOf(android.Manifest.permission.CAMERA, android.Manifest.permission.CALL_PHONE)
        if (android.os.Build.VERSION.SDK_INT >= 33) permissions.add(android.Manifest.permission.POST_NOTIFICATIONS)
        requestPermissions(permissions.toTypedArray(), 910)
    }

    private fun showNewCaseDialog() {
        val form = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), 0)
        }
        val scroll = ScrollView(this).apply { addView(form) }
        val numberInput = EditText(this).apply { hint = "..."; inputType = InputType.TYPE_CLASS_NUMBER }
        val yearInput = EditText(this).apply { hint = "..."; inputType = InputType.TYPE_CLASS_NUMBER }
        form.addView(caseTitleRow(numberInput, yearInput))
        val clientSuggestions = caseRecords.filter { it.client.isNotBlank() }.distinctBy { it.client }.map { it.client }.toTypedArray()
        data class ClientForm(val first: AutoCompleteTextView, val last: AutoCompleteTextView, val details: List<EditText>, val phones: MutableList<EditText>)
        val clientForms = mutableListOf<ClientForm>()
        val clientsContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        fun addClientForm() {
            val clientFirst = suggestedInput("Prénom", "الاسم")
            val clientLast = suggestedInput("Nom", "اللقب")
            val clientRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                addView(clientFirst.first, LinearLayout.LayoutParams(0, -2, 1f))
                addView(clientLast.first, marginWeightParams(8, 1f))
            }
            val clientDetails = additionalClientDetailsSection()
            val phone = labeledInput("Tel", "هاتف")
            val phoneInputs = mutableListOf(phone.second)
            val phoneSection = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                addView(phone.first)
                addView(Button(this@MainActivity).apply {
                    text = "+ Ajouter un numéro / إضافة رقم"
                    textSize = 14f
                    isAllCaps = false
                    setTextColor(green)
                    setBackgroundColor(Color.TRANSPARENT)
                    setOnClickListener {
                        val nextPhone = labeledInput("Tel ${phoneInputs.size + 1}", "هاتف ${phoneInputs.size + 1}")
                        phoneInputs.add(nextPhone.second)
                        addView(nextPhone.first, childCount - 1)
                    }
                }, LinearLayout.LayoutParams(-1, dp(48)))
            }
            clientsContainer.addView(clientRow, marginParams(0, 14, 0, 0))
            clientsContainer.addView(clientDetails.first, marginParams(0, 8, 0, 0))
            clientsContainer.addView(phoneSection, marginParams(0, 8, 0, 0))
            clientForms.add(ClientForm(clientFirst.second, clientLast.second, clientDetails.second, phoneInputs))
            listOf(clientFirst.second, clientLast.second).forEach { input ->
                input.setAdapter(ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, clientSuggestions.toList()))
                input.threshold = 0
            }
        }
        addClientForm()
        form.addView(clientsContainer)
        form.addView(Button(this).apply {
            text = "Ajouter client\nإضافة زبون"
            textSize = 14f
            isAllCaps = false
            setTextColor(green)
            setBackgroundColor(Color.TRANSPARENT)
            setOnClickListener { addClientForm() }
        }, LinearLayout.LayoutParams(-1, dp(52)))
        val title = labeledInput("Titre", "عنوان القضية")
        form.addView(title.first, marginParams(0, 14, 0, 0))
        val articleInput = AutoCompleteTextView(this).apply {
            hint = "N° ou texte de l'article / رقم أو نص المادة"
            textSize = 15f
            threshold = 2
            setSingleLine(false)
            background = roundedSurface(inputGreen)
            setPadding(dp(12), dp(4), dp(12), dp(4))
            addTextChangedListener(simpleTextWatcher {
                val suggestions = previousArticleSuggestions(text.toString())
                setAdapter(ArrayAdapter(this@MainActivity, android.R.layout.simple_dropdown_item_1line, suggestions))
                if (suggestions.isNotEmpty()) showDropDown()
            })
        }
        form.addView(labeledInput("Article de loi", "نص المادة", articleInput), marginParams(0, 8, 0, 0))
        val adverseFirst = suggestedInput("Prénom adverse", "اسم الخصم")
        val adverseLast = suggestedInput("Nom adverse", "لقب الخصم")
        val adverseRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(adverseFirst.first, LinearLayout.LayoutParams(0, -2, 1f))
            addView(adverseLast.first, marginWeightParams(8, 1f))
        }
        form.addView(adverseRow, marginParams(0, 14, 0, 0))
        var selectedAdverseStatus = "غ موقوف"
        form.addView(statusInput("حالة المتهم", selectedAdverseStatus) { selectedAdverseStatus = it }, marginParams(0, 8, 0, 0))
        val jurisdictionOptions = jurisdictionChoices
        var selectedJurisdiction = ""
        form.addView(dropdownField("Juridiction", "الجهة", jurisdictionOptions) { position ->
            selectedJurisdiction = jurisdictionOptions[position]
        }, marginParams(0, 14, 0, 0))
        var selectedWilaya = ""
        val wilayaField = dropdownField("Wilaya", "ولاية", algeriaWilayas) { position -> selectedWilaya = algeriaWilayas[position] }
        val daira = bilingualField("Daira", "دائرة", false)
        val commune = bilingualField("Commune", "بلدية", false)
        val other = bilingualField("Autres", "غير ذلك", false)
        other.first.visibility = View.GONE
        val typeOptions = caseTypeChoices
        var selectedType = ""
        lateinit var typeField: View
        typeField = dropdownField("Type", "النوع", typeOptions) { position ->
            val selectedValue = (typeField as LinearLayout).getChildAt(1) as AutoCompleteTextView
            selectedType = selectedValue.text.toString()
            other.first.visibility = if (position == typeOptions.lastIndex) View.VISIBLE else View.GONE
        }
        form.addView(typeField, marginParams(0, 14, 0, 0))
        form.addView(other.first, marginParams(0, 10, 0, 0))
        form.addView(wilayaField, marginParams(0, 14, 0, 0))
        form.addView(daira.first, marginParams(0, 10, 0, 0))
        form.addView(commune.first, marginParams(0, 10, 0, 0))
        val dialog = AlertDialog.Builder(this)
            .setTitle("Nouveau Dossier                 إضافة ملف")
            .setView(scroll)
            .setNegativeButton("إلغاء", null)
            .setPositiveButton("إنشاء", null)
            .create()
        dialog.setOnShowListener {
            dialog.window?.setBackgroundDrawable(roundedSurface(popupGreen))
            dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(Color.RED)
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(green)
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val number = numberInput.text.toString().trim()
                val year = yearInput.text.toString().trim()
                val clients = clientForms.map { "${it.first.text} ${it.last.text}".trim() }.filter { it.isNotBlank() }
                val client = clients.joinToString(" || ")
                val caseTitle = title.second.text.toString().trim()
                if (number.isBlank() || year.isBlank() || client.isBlank() || caseTitle.isBlank()) {
                    showTransientMessage("Numéro, année, client et titre obligatoires", "رقم الملف والسنة والزبون والعنوان إجبارية")
                    return@setOnClickListener
                }
                val phones = clientForms.map { form -> form.phones.map { it.text.toString().trim() }.filter { it.isNotBlank() }.joinToString(" / ") }.joinToString(" || ")
                val clientDetailsValues = (0 until 3).map { detailIndex -> clientForms.map { it.details.getOrNull(detailIndex)?.text?.toString()?.trim().orEmpty() }.joinToString(" || ") }
                val finalType = if (selectedType.startsWith("Autres")) other.second.text.toString().trim() else selectedType
                val adverseFirstName = adverseFirst.second.text.toString().trim()
                val adverseLastName = adverseLast.second.text.toString().trim()
                val adverseName = "$adverseFirstName $adverseLastName".trim()
                caseRecords.add(CaseRecord(number, year, caseTitle, client, phones, adverseName, "", selectedJurisdiction, finalType, birthday = clientDetailsValues[0], father = clientDetailsValues[1], mother = clientDetailsValues[2], adverseFirst = adverseFirstName, adverseLast = adverseLastName, adverseStatus = selectedAdverseStatus, wilaya = selectedWilaya, daira = daira.second.text.toString().trim(), commune = commune.second.text.toString().trim(), articleText = articleInput.text.toString().trim()))
                val createdRecord = caseRecords.last()
                refreshCounts()
                saveLocalData()
                dialog.dismiss()
                showDashboard()
            }
        }
        dialog.show()
    }

    private fun caseTitleRow(numberInput: EditText, yearInput: EditText): View = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        addView(labeledInput("N. Dossier", "رقم الملف", numberInput), LinearLayout.LayoutParams(0, -2, 1.35f))
        addView(labeledInput("Année", "السنة", yearInput), marginWeightParams(10, 0.8f))
    }

    private fun labeledInput(french: String, arabic: String): Pair<View, EditText> {
        val input = EditText(this).apply { hint = "..."; textSize = 15f }
        return Pair(labeledInput(french, arabic, input), input)
    }

    private fun labeledInput(french: String, arabic: String, input: EditText): View = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        addView(bilingualLabel(french, arabic, 13, ink, true))
        addView(styleInput(input), marginParams(0, 5, 0, 0))
    }

    private fun styleInput(input: EditText): EditText = input.apply {
        background = roundedSurface(inputGreen)
        setPadding(dp(12), dp(4), dp(12), dp(4))
    }

    private fun bilingualField(french: String, arabic: String, clientSuggestions: Boolean): Pair<View, EditText> {
        val field = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        field.addView(bilingualLabel(french, arabic, 14, ink, true))
        val input = AutoCompleteTextView(this).apply {
            hint = "..."
            textSize = 15f
            if (clientSuggestions) {
                setAdapter(ArrayAdapter(this@MainActivity, android.R.layout.simple_dropdown_item_1line, caseRecords.map { it.client }.filter { it.isNotBlank() }.distinct()))
                threshold = 0
            }
        }
        field.addView(input, marginParams(0, 5, 0, 0))
        return Pair(field, input)
    }

    private fun suggestedInput(french: String, arabic: String): Pair<View, AutoCompleteTextView> {
        val input = AutoCompleteTextView(this).apply {
            hint = "$french / $arabic"
            textSize = 15f
            background = roundedSurface(inputGreen)
            setPadding(dp(12), dp(4), dp(12), dp(4))
            setAdapter(ArrayAdapter(this@MainActivity, android.R.layout.simple_dropdown_item_1line, caseRecords.map { it.client }.filter { it.isNotBlank() }.distinct()))
            threshold = 0
        }
        return Pair(input, input)
    }

    private fun splitClientName(fullName: String): Pair<String, String> {
        val parts = fullName.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        if (parts.size < 2) return fullName.trim() to ""
        return parts.dropLast(1).joinToString(" ") to parts.last()
    }

    private fun displayClientName(fullName: String): String {
        return fullName.split(" || ").joinToString(" / ") { name ->
            val parts = splitClientName(name)
            listOf(parts.second, parts.first).filter { it.isNotBlank() }.joinToString(" ")
        }
    }

    private fun caseClients(record: CaseRecord): List<String> = record.client.split(" || ").map { it.trim() }.filter { it.isNotBlank() }

    private fun caseClientDetails(record: CaseRecord, index: Int): Triple<String, String, String> {
        fun value(source: String): String = source.split(" || ").getOrNull(index)?.trim().orEmpty()
        return Triple(value(record.birthday), value(record.father), value(record.mother))
    }

    private fun caseClientPhones(record: CaseRecord, index: Int): String = record.phone.split(" || ").getOrNull(index)?.trim().orEmpty()

    private fun replaceClientPart(value: String, index: Int, replacement: String): String {
        val parts = value.split(" || ").toMutableList()
        while (parts.size <= index) parts.add("")
        parts[index] = replacement
        return parts.joinToString(" || ").trimEnd('|', ' ')
    }

    private fun displayAdverseName(record: CaseRecord): String {
        val names = if (record.adverse.contains(" || ")) record.adverse.split(" || ") else listOf(record.adverse)
        val firstNames = record.adverseFirst.split(" || ")
        val lastNames = record.adverseLast.split(" || ")
        return names.mapIndexed { index, name ->
            val first = firstNames.getOrNull(index).orEmpty()
            val last = lastNames.getOrNull(index).orEmpty()
            if (first.isNotBlank() || last.isNotBlank()) listOf(last, first).filter { it.isNotBlank() }.joinToString(" ") else displayClientName(name)
        }.filter { it.isNotBlank() }.joinToString(" / ")
    }

    private fun displayCaseNumber(record: CaseRecord): String {
        if (record.disposed && record.indexNumber.isNotBlank()) return "${record.indexNumber}/${record.indexYear.ifBlank { record.year }.trim().takeLast(2)}"
        return "${record.number}/${record.year.trim().takeLast(2)}"
    }

    private fun dropdownField(french: String, arabic: String, options: List<String>, onSelected: (Int) -> Unit): View {
        val field = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        field.addView(bilingualLabel(french, arabic, 14, ink, true))
        val dropdown = AutoCompleteTextView(this).apply {
            hint = "Choisir / اختر"
            textSize = 15f
            gravity = Gravity.CENTER
            textAlignment = View.TEXT_ALIGNMENT_CENTER
            setAdapter(ArrayAdapter(this@MainActivity, android.R.layout.simple_dropdown_item_1line, options))
            threshold = 0
            inputType = InputType.TYPE_NULL
            isFocusable = false
            setCompoundDrawablesWithIntrinsicBounds(0, 0, android.R.drawable.arrow_down_float, 0)
            setOnClickListener { showDropDown() }
            setOnItemClickListener { _, _, position, _ ->
                val selected = options[position]
                if (selected.contains("Autre", true) || selected.contains("غير ذلك")) {
                    val custom = EditText(this@MainActivity).apply { hint = "Valeur personnalisée / قيمة مخصصة" }
                    AlertDialog.Builder(this@MainActivity)
                        .setTitle("Autre / غير ذلك")
                        .setView(custom)
                        .setNegativeButton("Annuler / إلغاء", null)
                        .setPositiveButton("Valider / تأكيد") { _, _ ->
                            if (custom.text.isNotBlank()) {
                                setText(custom.text.toString().trim(), false)
                                onSelected(position)
                            }
                        }.show()
                } else {
                    setText(selected, false)
                    onSelected(position)
                }
            }
        }
        field.addView(dropdown, marginParams(0, 5, 0, 0))
        return field
    }

    private fun showCurrentCases(archived: Boolean = false) {
        var caseDialog: AlertDialog? = null
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(20), dp(20), dp(20))
        }
        val records = caseRecords.filter { it.disposed == archived }
        if (records.isEmpty()) content.addView(bilingualLabel(if (archived) "Aucun dossier archivé" else "Aucun dossier en cours", if (archived) "لا توجد ملفات مغلقة" else "لا توجد ملفات جارية", 18, muted, false))
        records.take(100).forEach { record ->
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(16), dp(14), dp(16), dp(14))
                background = roundedSurface(Color.WHITE)
                elevation = dp(2).toFloat()
                addView(numberRow(record.number, record.year))
                if (record.disposed && record.indexNumber.isNotBlank()) addView(numberRow(record.indexNumber, record.indexYear.ifBlank { record.year }, isIndex = true))
                addView(label(displayClientName(record.client), 19, ink, true).apply { gravity = Gravity.CENTER }, marginParams(0, 8, 0, 0))
                addView(label(displayAdverseName(record), 18, ink, true).apply { gravity = Gravity.CENTER }, marginParams(0, 8, 0, 0))
                addView(label(record.title, 19, ink, true).apply { gravity = Gravity.CENTER }, marginParams(0, 8, 0, 0))
                val lastUpdate = caseUpdates[caseKey(record)].orEmpty().lastOrNull()
                addView(label(lastUpdate?.date ?: record.hearingDate, 17, muted, false).apply { gravity = Gravity.CENTER }, marginParams(0, 8, 0, 0))
                addView(label(lastUpdate?.reason ?: "", 17, muted, false).apply { gravity = Gravity.CENTER }, marginParams(0, 8, 0, 0))
                setOnClickListener {
                    caseDialog?.dismiss()
                    openCaseDetails(record)
                }
            }
            content.addView(card, marginParams(0, 0, 0, 10))
        }
        caseDialog = AlertDialog.Builder(this)
            .setTitle(if (archived) "Dossiers Archivés    ملفات مغلقة" else "Dossiers en cours    الملفات الجارية")
            .setView(ScrollView(this).apply { addView(content) })
            .setPositiveButton("Fermer / إغلاق", null)
            .create()
        caseDialog?.setOnShowListener { caseDialog?.window?.setBackgroundDrawable(roundedSurface(popupGreen)) }
        caseDialog?.show()
    }

    private fun showPaymentsDialog() {
        pageHistory.add(currentPage)
        currentPage = "payments"
        val content = pageContent("Paiements", "الدفعات")
        val paymentList = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        if (payments.isEmpty()) paymentList.addView(bilingualLabel("Aucun paiement enregistré", "لا توجد دفعات مسجلة", 21, muted, false))
        payments.withIndex().groupBy { it.value.client }.forEach { (client, clientPayments) ->
            paymentList.addView(LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(16), dp(14), dp(16), dp(14))
                background = roundedSurface(Color.WHITE)
                addView(label(client, 20, ink, true).apply { gravity = Gravity.CENTER })
                clientPayments.forEachIndexed { clientIndex, indexedPayment ->
                    val paymentIndex = indexedPayment.index
                    val payment = indexedPayment.value
                    val paidTotal = payment.paidAmounts.sum()
                    val remaining = (payment.amount - paidTotal).coerceAtLeast(0)
                    val case = caseRecords.firstOrNull { it.number == payment.caseNumber && it.year == payment.caseYear && caseClients(it).contains(client) }
                    addView(LinearLayout(this@MainActivity).apply {
                        orientation = LinearLayout.VERTICAL
                        setPadding(dp(8), dp(10), dp(8), dp(10))
                        if (clientIndex > 0) setBackgroundColor(inputGreen)
                        addView(label(case?.title ?: "Dossier", 18, ink, true).apply { gravity = Gravity.CENTER })
                        addView(label("${payment.caseNumber}/${payment.caseYear.takeLast(2)}", 17, ink, true).apply { gravity = Gravity.CENTER }, marginParams(0, 4, 0, 0))
                        if (payment.indexNumber.isNotBlank()) addView(label("${payment.indexNumber}/${payment.indexYear.takeLast(2)}", 17, muted, true).apply { gravity = Gravity.CENTER }, marginParams(0, 3, 0, 0))
                        addView(label("Montant: ${payment.amount} DA", 17, ink, false).apply { gravity = Gravity.CENTER }, marginParams(0, 6, 0, 0))
                        addView(label("Payé: $paidTotal DA    Reste: $remaining DA", 17, muted, false).apply { gravity = Gravity.CENTER })
                        addView(LinearLayout(this@MainActivity).apply {
                            orientation = LinearLayout.HORIZONTAL
                            addView(actionButton("Modifier / تعديل") { showEditPaymentDialog(paymentIndex) }, LinearLayout.LayoutParams(0, dp(50), 1f))
                            addView(actionButton("Supprimer / حذف") { confirmDeletePayment(paymentIndex) }, marginWeightParams(8, 1f))
                        }, marginParams(0, 8, 0, 0))
                    }, marginParams(0, if (clientIndex == 0) 8 else 12, 0, 0))
                }
            }, marginParams(0, 0, 0, 10))
        }
        content.addView(actionButton("+ Ajouter un paiement\nإضافة دفعة") { showAddPaymentDialog() }, marginParams(0, 0, 0, 14))
        content.addView(paymentList)
        setContentView(pageWithHeader(ScrollView(this).apply { addView(content) }))
    }

    private fun showAddPaymentDialog() {
        val clients = caseRecords.flatMap { caseClients(it) }.distinct()
        if (clients.isEmpty()) {
            toast("Créez d'abord un client / أنشئ زبونا أولا")
            return
        }
        var selectedClient = ""
        var selectedCase: CaseRecord? = null
        lateinit var rebuildCases: () -> Unit
        val clientField = dropdownField("Client", "الزبون", clients) { selectedClient = clients[it]; rebuildCases() }
        val caseFieldHolder = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val amount = EditText(this).apply { hint = "Montant / المبلغ (DA)"; inputType = InputType.TYPE_CLASS_NUMBER }
        lateinit var refreshRemaining: () -> Unit
        val paidInputs = mutableListOf(EditText(this).apply { hint = "Montant ajouté / المبلغ المدفوع (DA)"; inputType = InputType.TYPE_CLASS_NUMBER })
        val paidSection = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        paidSection.addView(styleInput(paidInputs.first()))
        paidSection.addView(actionButton("+ Ajouter un montant\nإضافة مبلغ") {
            val nextPaid = EditText(this@MainActivity).apply { hint = "Montant ajouté / المبلغ المدفوع (DA)"; inputType = InputType.TYPE_CLASS_NUMBER }
            paidInputs.add(nextPaid)
            paidSection.addView(styleInput(nextPaid), paidSection.childCount - 1)
            nextPaid.addTextChangedListener(simpleTextWatcher { refreshRemaining() })
        }, marginParams(0, 6, 0, 0))
        val remaining = TextView(this).apply { textSize = 18f; gravity = Gravity.CENTER; setTextColor(gold) }
        refreshRemaining = { remaining.text = "Reste / الباقي: ${((amount.text.toString().toLongOrNull() ?: 0L) - paidInputs.sumOf { it.text.toString().toLongOrNull() ?: 0L }).coerceAtLeast(0L)} DA" }
        amount.addTextChangedListener(simpleTextWatcher { refreshRemaining() })
        paidInputs.first().addTextChangedListener(simpleTextWatcher { refreshRemaining() })
        val form = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), 0)
            addView(clientField)
            addView(caseFieldHolder, marginParams(0, 10, 0, 0))
            addView(styleInput(amount), marginParams(0, 10, 0, 0))
            addView(paidSection, marginParams(0, 10, 0, 0))
            addView(remaining, marginParams(0, 12, 0, 0))
        }
        rebuildCases = {
            caseFieldHolder.removeAllViews()
            val matchingCases = caseRecords.filter { caseClients(it).contains(selectedClient) }
            val choices = matchingCases.map { "${it.title} - ${displayCaseNumber(it)}" }
            if (choices.isNotEmpty()) caseFieldHolder.addView(dropdownField("Dossier", "الملف", choices) { selectedCase = matchingCases[it] })
        }
        AlertDialog.Builder(this).setTitle("Ajouter un paiement / إضافة دفعة").setView(form)
            .setNegativeButton("Annuler / إلغاء", null)
            .setPositiveButton("Enregistrer / حفظ") { _, _ ->
                selectedCase?.let { record ->
                    payments.add(Payment(selectedClient, record.number, record.year, if (record.disposed) record.indexNumber else "", if (record.disposed) record.indexYear.ifBlank { record.year } else "", amount.text.toString().toLongOrNull() ?: 0L, paidInputs.map { it.text.toString().toLongOrNull() ?: 0L }.filter { it > 0L }))
                    saveLocalData()
                    showPaymentsDialog()
                }
            }.show()
    }

    private fun showEditPaymentDialog(paymentIndex: Int, onSaved: (() -> Unit)? = null) {
        val payment = payments.getOrNull(paymentIndex) ?: return
        val amount = EditText(this).apply { hint = "Montant / المبلغ (DA)"; inputType = InputType.TYPE_CLASS_NUMBER; setText(payment.amount.toString()) }
        val paidInputs = payment.paidAmounts.map { value -> EditText(this).apply { hint = "Montant ajouté / المبلغ المدفوع (DA)"; inputType = InputType.TYPE_CLASS_NUMBER; setText(value.toString()) } }.toMutableList()
        if (paidInputs.isEmpty()) paidInputs.add(EditText(this).apply { hint = "Montant ajouté / المبلغ المدفوع (DA)"; inputType = InputType.TYPE_CLASS_NUMBER })
        val paidSection = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        paidInputs.forEach { paidSection.addView(styleInput(it), marginParams(0, 6, 0, 0)) }
        paidSection.addView(actionButton("+ Ajouter un montant\nإضافة مبلغ") {
            val nextPaid = EditText(this@MainActivity).apply { hint = "Montant ajouté / المبلغ المدفوع (DA)"; inputType = InputType.TYPE_CLASS_NUMBER }
            paidInputs.add(nextPaid)
            paidSection.addView(styleInput(nextPaid), paidSection.childCount - 1)
        }, marginParams(0, 6, 0, 0))
        val form = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), 0)
            addView(styleInput(amount))
            addView(paidSection, marginParams(0, 10, 0, 0))
        }
        AlertDialog.Builder(this).setTitle("Modifier le paiement / تعديل الدفعة").setView(form)
            .setNegativeButton("Annuler / إلغاء", null)
            .setPositiveButton("Enregistrer / حفظ") { _, _ ->
                payments[paymentIndex] = payment.copy(amount = amount.text.toString().toLongOrNull() ?: 0L, paidAmounts = paidInputs.map { it.text.toString().toLongOrNull() ?: 0L }.filter { it > 0L })
                saveLocalData()
                onSaved?.invoke() ?: showPaymentsDialog()
            }.show()
    }

    private fun confirmDeletePayment(paymentIndex: Int) {
        AlertDialog.Builder(this)
            .setTitle("Supprimer ce paiement ? / حذف هذه الدفعة؟")
            .setNegativeButton("Non / لا", null)
            .setPositiveButton("Oui / نعم") { _, _ ->
                if (paymentIndex in payments.indices) payments.removeAt(paymentIndex)
                saveLocalData()
                showPaymentsDialog()
            }
            .show()
    }

    private fun showDossiersPage(showArchivedOnly: Boolean = false) {
        if (showArchivedOnly) {
            if (currentPage != "archive") pageHistory.add(currentPage)
            currentPage = "archive"
        }
        val root = FrameLayout(this)
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(paper)
        }
        page.addView(header(root), LinearLayout.LayoutParams(-1, -2))
        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(20), dp(20), dp(32))
        }
        val pageTitle = if (showArchivedOnly) "Archive" else "Dossiers"
        content.addView(bilingualLabel(pageTitle, if (showArchivedOnly) "أرشيف" else "الملفات", 26, ink, true))
        val currentCasesColumn = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val currentComplaintsColumn = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val archivedCasesColumn = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val archivedComplaintsColumn = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        content.addView(searchBar("Rechercher par numéro, nom ou titre / بحث", "Rechercher / بحث") { query ->
            renderCaseColumn(currentCasesColumn, false, query)
            renderComplaintColumn(currentComplaintsColumn, false, query)
            renderCaseColumn(archivedCasesColumn, true, query)
            renderComplaintColumn(archivedComplaintsColumn, true, query)
        }, marginParams(0, 16, 0, 0))
        if (!showArchivedOnly) {
            content.addView(bilingualLabel("Dossiers en cours", "الملفات الجارية", 19, green, true), marginParams(0, 26, 0, 10))
            content.addView(currentCasesColumn)
            renderCaseColumn(currentCasesColumn, false, "")
            content.addView(bilingualLabel("Plaintes en cours", "شكاوى جارية", 19, green, true), marginParams(0, 26, 0, 10))
            content.addView(currentComplaintsColumn)
            renderComplaintColumn(currentComplaintsColumn, false, "")
            content.addView(bilingualLabel("Dossiers Archivés", "أرشيف الملفات", 19, muted, true), marginParams(0, 26, 0, 10))
            content.addView(archivedCasesColumn)
            renderCaseColumn(archivedCasesColumn, true, "")
            content.addView(bilingualLabel("Plaintes Archivées", "أرشيف الشكاوى", 19, muted, true), marginParams(0, 26, 0, 10))
            content.addView(archivedComplaintsColumn)
            renderComplaintColumn(archivedComplaintsColumn, true, "")
        } else {
            content.addView(bilingualLabel("Dossiers Archivés", "ملفات مغلقة", 19, muted, true), marginParams(0, 26, 0, 10))
            content.addView(archivedCasesColumn)
            renderCaseColumn(archivedCasesColumn, true, "")
            content.addView(bilingualLabel("Plaintes Archivées", "أرشيف الشكاوى", 19, muted, true), marginParams(0, 26, 0, 10))
            content.addView(archivedComplaintsColumn)
            renderComplaintColumn(archivedComplaintsColumn, true, "")
        }
        scroll.addView(content)
        page.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(page, FrameLayout.LayoutParams(-1, -1))
        setContentView(root)
    }

    private fun renderComplaintColumn(container: LinearLayout, archived: Boolean, query: String) {
        container.removeAllViews()
        val records = complaintRecords.filter { (it.status == "Archivé") == archived && matchesComplaintSearch(it, query) }
        if (records.isEmpty()) container.addView(bilingualLabel(if (archived) "Aucune plainte archivée" else "Aucune plainte en cours", if (archived) "لا توجد شكاوى مغلقة" else "لا توجد شكاوى جارية", 15, muted, false))
        records.forEach { complaint ->
            container.addView(LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(16), dp(14), dp(16), dp(14))
                background = roundedSurface(Color.WHITE)
                elevation = dp(2).toFloat()
                addView(label(complaint.title.ifBlank { "Plainte ${complaint.number}/${complaint.year.takeLast(2)}" }, 19, ink, true).apply { gravity = Gravity.CENTER })
                addView(label("${complaint.client} · ${complaint.date}", 17, muted, false).apply { gravity = Gravity.CENTER }, marginParams(0, 8, 0, 0))
                setOnClickListener { openComplaintDetails(complaint) }
            }, marginParams(0, 0, 0, 10))
        }
    }

    private fun matchesComplaintSearch(complaint: ComplaintRecord, query: String): Boolean {
        val normalized = query.trim().lowercase()
        if (normalized.isBlank()) return true
        return listOf(complaint.title, complaint.client, complaint.number, complaint.status).any { it.lowercase().contains(normalized) }
    }

    private fun showUpdatesPage(addToHistory: Boolean = true) {
        if (addToHistory) pageHistory.add(currentPage)
        currentPage = "updates"
        val content = pageContent("Emploi De Temp", "استعمال الزمن")
        content.addView(LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(actionButton("Cour\nمجلس") { tribunalSelected = false; criminalSelected = false; showUpdatesPage(false) }.apply { tabButtonStyle(!tribunalSelected && !criminalSelected) }, LinearLayout.LayoutParams(0, dp(54), 1f))
            addView(actionButton("Tribunal\nمحكمة") { tribunalSelected = true; criminalSelected = false; showUpdatesPage(false) }.apply { tabButtonStyle(tribunalSelected) }, marginWeightParams(8, 1f))
            addView(actionButton("جنايات\nCriminel") { tribunalSelected = false; criminalSelected = true; showUpdatesPage(false) }.apply { tabButtonStyle(criminalSelected) }, marginWeightParams(8, 1f))
        }, marginParams(0, 0, 0, 10))
        content.addView(if (criminalSelected) criminalScheduleGrid() else workScheduleGrid(tribunalSelected), marginParams(0, 0, 0, 10))
        setContentView(pageWithHeader(ScrollView(this).apply { addView(content) }))
    }

    private fun workScheduleGrid(isTribunal: Boolean): View = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(8), dp(8), dp(8), dp(8))
        background = null
        val days = listOf("Dimanche" to "الأحد", "Lundi" to "الإثنين", "Mardi" to "الثلاثاء", "Mercredi" to "الأربعاء", "Jeudi" to "الخميس")
        val counts = listOf(4, 1, 5, 2, 2)
        val schedule = if (isTribunal) tribunalSchedule else workSchedule
        val draft = if (isTribunal) tribunalDraft else scheduleDraft
        scheduleHorizontalScrolls.clear()
        scheduleHeaderScroll = null
        if (draft.isEmpty()) {
            schedule.forEach { (day, data) -> draft[day] = data }
        }
        val table = LinearLayout(this@MainActivity).apply { orientation = LinearLayout.VERTICAL; layoutDirection = View.LAYOUT_DIRECTION_RTL }
        if (scheduleEditing) {
            addView(LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.HORIZONTAL
                addView(actionButton("Enregistrer / حفظ") { captureWorkSchedule(table, days, counts, isTribunal, draft); schedule.clear(); schedule.putAll(draft); saveLocalData(); scheduleEditing = false; showUpdatesPage(false) }, LinearLayout.LayoutParams(0, dp(54), 1f))
                addView(actionButton("Annuler / إلغاء") { draft.clear(); scheduleEditing = false; showUpdatesPage(false) }.apply { background = roundedSurface(Color.rgb(183, 55, 55)) }, marginWeightParams(8, 1f))
            }, marginParams(0, 0, 0, 10))
        } else {
            addView(actionButton("Modifier / تعديل") { draft.clear(); schedule.forEach { (day, data) -> draft[day] = data }; scheduleEditing = true; showUpdatesPage(false) }, marginParams(0, 0, 0, 10))
        }
        table.addView(HorizontalScrollView(this@MainActivity).apply {
            isHorizontalScrollBarEnabled = false
            setPadding(dp(8), dp(8), dp(8), dp(8))
            background = roundedSurface(bottomGreen)
            addView(scheduleHeader(isTribunal))
            scheduleHeaderScroll = this
            setOnScrollChangeListener { _, scrollX, _, _, _ ->
                if (!syncingScheduleScroll) {
                    syncingScheduleScroll = true
                    scheduleHorizontalScrolls.forEach { it.scrollTo(scrollX, 0) }
                    syncingScheduleScroll = false
                }
            }
        }, marginParams(0, 10, 0, 10))
        days.forEachIndexed { index, day ->
            val saved = draft[day.first]
            val data = saved ?: ScheduleDay()
            val dayLayout = scheduleDay(day, data, counts[index], isTribunal, draft)
            table.addView(dayLayout, marginParams(0f, 0f, 0f, 0.6f))
        }
        addView(table, LinearLayout.LayoutParams(-1, -2))
    }

    private fun criminalScheduleGrid(): View = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        val days = listOf("Dimanche" to "الأحد", "Lundi" to "الإثنين", "Mardi" to "الثلاثاء", "Mercredi" to "الأربعاء", "Jeudi" to "الخميس")
        if (criminalScheduleWeeks.isEmpty()) criminalScheduleWeeks.add(linkedMapOf())
        if (criminalCycleStartDate.isBlank()) criminalCycleStartDate = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Calendar.getInstance().time)
        if (criminalCycleEndDate.isBlank()) criminalCycleEndDate = shiftCriminalDate(criminalCycleStartDate, 4)
        if (criminalDraftWeeks.isEmpty()) criminalScheduleWeeks.forEach { week -> criminalDraftWeeks.add(LinkedHashMap(week.mapValues { it.value.toMutableList() })) }
        while (criminalDraftWeeks.size < criminalScheduleWeeks.size) criminalDraftWeeks.add(linkedMapOf())
        if (!scheduleEditing) addView(actionButton("Modifier / تعديل") {
            criminalDraftWeeks.clear()
            criminalScheduleWeeks.forEach { week -> criminalDraftWeeks.add(LinkedHashMap(week.mapValues { it.value.toMutableList() })) }
            while (criminalDraftWeeks.size < criminalScheduleWeeks.size) criminalDraftWeeks.add(linkedMapOf())
            scheduleEditing = true
            showUpdatesPage(false)
        }, marginParams(0, 0, 0, 10))
        addView(actionButton("Date de début / تاريخ بداية الدورة\n$criminalCycleStartDate") {
            val selected = Calendar.getInstance()
            runCatching { selected.time = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(criminalCycleStartDate)!! }
            DatePickerDialog(this@MainActivity, { _, year, month, day ->
                criminalCycleStartDate = "%04d-%02d-%02d".format(year, month + 1, day)
                val ending = Calendar.getInstance()
                runCatching { ending.time = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(criminalCycleStartDate)!! }
                ending.add(Calendar.DAY_OF_YEAR, 4)
                DatePickerDialog(this@MainActivity, { _, endYear, endMonth, endDay ->
                    criminalCycleEndDate = "%04d-%02d-%02d".format(endYear, endMonth + 1, endDay)
                    resizeCriminalWeeks(days)
                    saveLocalData()
                    showUpdatesPage(false)
                }, ending.get(Calendar.YEAR), ending.get(Calendar.MONTH), ending.get(Calendar.DAY_OF_MONTH)).show()
            }, selected.get(Calendar.YEAR), selected.get(Calendar.MONTH), selected.get(Calendar.DAY_OF_MONTH)).show()
        }, marginParams(0, 0, 0, 10))
        addView(label("Date définie / تاريخ نهاية الدورة: $criminalCycleEndDate", 16, muted, true).apply { gravity = Gravity.CENTER }, marginParams(0, 0, 0, 10))
        if (scheduleEditing) addView(actionButton("+ Ajouter une semaine / إضافة أسبوع") {
            criminalDraftWeeks.add(linkedMapOf())
            showUpdatesPage(false)
        }, marginParams(0, 0, 0, 10))
        criminalDraftWeeks.indices.forEach { weekIndex -> addView(criminalWeekGrid(weekIndex, days), marginParams(0, 0, 0, 14)) }
    }

    private fun shiftCriminalDate(date: String, days: Int): String {
        val calendar = Calendar.getInstance()
        runCatching { calendar.time = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(date)!! }
        calendar.add(Calendar.DAY_OF_YEAR, days)
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(calendar.time)
    }

    private fun resizeCriminalWeeks(days: List<Pair<String, String>>) {
        val format = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val start = runCatching { format.parse(criminalCycleStartDate)!! }.getOrNull() ?: return
        val end = runCatching { format.parse(criminalCycleEndDate)!! }.getOrNull() ?: start
        val weekCount = (((end.time - start.time) / 86400000L).toInt().coerceAtLeast(0) / 7) + 1
        while (criminalScheduleWeeks.size < weekCount) criminalScheduleWeeks.add(linkedMapOf())
        while (criminalScheduleWeeks.size > weekCount) criminalScheduleWeeks.removeLast()
        criminalDraftWeeks.clear()
        criminalScheduleWeeks.forEach { week -> criminalDraftWeeks.add(LinkedHashMap(week.mapValues { it.value.toMutableList() })) }
    }

    private fun criminalWeekGrid(weekIndex: Int, days: List<Pair<String, String>>): View = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        layoutDirection = View.LAYOUT_DIRECTION_RTL
        setPadding(dp(8), dp(8), dp(8), dp(8))
        val draft = criminalDraftWeeks[weekIndex]
        val weekScrolls = mutableListOf<HorizontalScrollView>()
        var weekHeaderScroll: HorizontalScrollView? = null
        if (draft.isEmpty() && criminalScheduleWeeks.getOrNull(weekIndex).orEmpty().isNotEmpty()) {
            criminalScheduleWeeks[weekIndex].forEach { (day, entries) -> draft[day] = entries.toMutableList() }
        }
        val dayInputs = linkedMapOf<String, MutableList<Triple<TextView, TextView, TextView>>>()
        val table = LinearLayout(this@MainActivity).apply { orientation = LinearLayout.VERTICAL; layoutDirection = View.LAYOUT_DIRECTION_RTL }
        fun addEntry(day: Pair<String, String>, entry: CriminalEntry, cards: LinearLayout) {
            val row = scheduleRow().apply {
                val previousWeeks = criminalDraftWeeks.take(weekIndex).sumOf { week -> week.values.sumOf { it.size } }
                val previousDays = days.take(days.indexOf(day)).sumOf { previousDay -> draft[previousDay.first].orEmpty().size }
                val number = label("%02d".format(previousWeeks + previousDays + (dayInputs[day.first]?.size ?: 0) + 1), 18, green, true).apply { gravity = Gravity.CENTER }
                val accused = if (scheduleEditing) scheduleInput("المتهم", entry.accused) else label(entry.accused.ifBlank { "المتهم" }, 20, ink, false).apply { gravity = Gravity.CENTER }
                val status = statusInput("الحالة", entry.status.ifBlank { "غ موقوف" }, scheduleEditing) { }
                val charge = if (scheduleEditing) EditText(this@MainActivity).apply { hint = "التهمة"; setText(entry.charge); minLines = 3; gravity = Gravity.TOP; textSize = 18f; background = roundedSurface(inputGreen); setPadding(dp(8), dp(6), dp(8), dp(6)) } else label(entry.charge.ifBlank { "التهمة" }, 18, ink, false).apply { gravity = Gravity.CENTER }
                addView(number, scheduleCellParams(70)); addView(accused, scheduleCellParams(190)); addView(status, scheduleCellParams(150)); addView(charge, scheduleCellParams(270))
                dayInputs.getOrPut(day.first) { mutableListOf() }.add(Triple(accused, status, charge))
            }
            cards.addView(LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(8), dp(8), dp(8), dp(8))
                if (cards.childCount == 0) minimumHeight = dp(96)
                background = roundedSurface(Color.WHITE)
                elevation = dp(2).toFloat()
                addView(row)
            }, LinearLayout.LayoutParams(-1, -2).apply { setMargins(0, 0, 0, dp(8)) })
        }
        if (scheduleEditing) addView(LinearLayout(this@MainActivity).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(actionButton("Enregistrer / حفظ") {
                if (scheduleEditing) { val savedWeek = linkedMapOf<String, MutableList<CriminalEntry>>(); dayInputs.forEach { (day, inputs) -> savedWeek[day] = inputs.map { CriminalEntry(it.first.text.toString(), it.second.text.toString(), it.third.text.toString()) }.filter { it.accused.isNotBlank() || it.charge.isNotBlank() || it.status != "غ موقوف" }.toMutableList() }; criminalScheduleWeeks[weekIndex] = savedWeek; criminalDraftWeeks[weekIndex] = LinkedHashMap(savedWeek.mapValues { it.value.toMutableList() }); saveLocalData(); scheduleEditing = false }
                showUpdatesPage(false)
            }, LinearLayout.LayoutParams(0, dp(54), 1f))
            if (scheduleEditing) addView(actionButton("إلغاء / Annuler") {
                criminalDraftWeeks.clear()
                scheduleEditing = false
                showUpdatesPage(false)
            }.apply { background = roundedSurface(Color.rgb(183, 55, 55)) }, marginWeightParams(8, 1f))
        }, marginParams(0, 0, 0, 10))
        table.addView(HorizontalScrollView(this@MainActivity).apply {
            isHorizontalScrollBarEnabled = false
            setPadding(dp(8), dp(8), dp(8), dp(8))
            background = roundedSurface(bottomGreen)
            addView(scheduleRow().apply {
                addView(scheduleHeaderLabel("اليوم", "Jour"), scheduleCellParams(130))
                addView(scheduleHeaderLabel("الرقم", "N°"), scheduleCellParams(70))
                addView(scheduleHeaderLabel("المتهم", "Accusé"), scheduleCellParams(190))
                addView(scheduleHeaderLabel("الحالة", "Statut"), scheduleCellParams(150))
                addView(scheduleHeaderLabel("التهمة", "Accusation"), scheduleCellParams(270))
                setBackgroundColor(bottomGreen)
            })
            weekHeaderScroll = this
            setOnScrollChangeListener { _, scrollX, _, _, _ ->
                if (!syncingScheduleScroll) {
                    syncingScheduleScroll = true
                    weekScrolls.forEach { it.scrollTo(scrollX, 0) }
                    syncingScheduleScroll = false
                }
            }
        }, marginParams(0, 0, 0, 8))
        days.forEachIndexed { dayIndex, day ->
            if (!criminalDayIsWithinEnd(weekIndex, dayIndex)) return@forEachIndexed
            val cards = LinearLayout(this@MainActivity).apply { orientation = LinearLayout.VERTICAL }
            val entries = draft[day.first].orEmpty()
            entries.forEach { entry -> addEntry(day, entry, cards) }
            if (entries.isEmpty()) addEntry(day, CriminalEntry(), cards)
            val dayLayout = LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.VERTICAL
                val dayLabelCard = LinearLayout(this@MainActivity).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER
                    setPadding(dp(8), dp(8), dp(8), dp(8))
                    background = roundedSurface(Color.WHITE)
                    elevation = dp(2).toFloat()
                    addView(criminalDayLabel(day, criminalDate(weekIndex, dayIndex)))
                }
                addView(HorizontalScrollView(this@MainActivity).apply {
                    isHorizontalScrollBarEnabled = false
                    addView(LinearLayout(this@MainActivity).apply { orientation = LinearLayout.HORIZONTAL; addView(dayLabelCard, LinearLayout.LayoutParams(dp(130), -1).apply { setMargins(dp(12), 0, 0, 0) }); addView(cards) })
                    setOnScrollChangeListener { _, scrollX, _, _, _ ->
                        if (!syncingScheduleScroll) {
                            syncingScheduleScroll = true
                            weekHeaderScroll?.scrollTo(scrollX, 0)
                            weekScrolls.filter { it !== this }.forEach { it.scrollTo(scrollX, 0) }
                            syncingScheduleScroll = false
                        }
                    }
                    weekScrolls.add(this)
                })
                dayLabelCard.post {
                    val trailingMargin = (cards.getChildAt(cards.childCount - 1)?.layoutParams as? LinearLayout.LayoutParams)?.bottomMargin ?: 0
                    dayLabelCard.layoutParams = dayLabelCard.layoutParams.apply { height = (cards.height - trailingMargin).coerceAtLeast(dp(96)) }
                }
            }
            table.addView(dayLayout, marginParams(0, 0, 0, dp(4)))
            if (scheduleEditing) dayLayout.addView(LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.HORIZONTAL
                addView(actionButton("+ Ajouter / إضافة") { draft.getOrPut(day.first) { mutableListOf() }.add(CriminalEntry()); addEntry(day, CriminalEntry(), cards) }, LinearLayout.LayoutParams(0, dp(48), 1f))
                addView(actionButton("- Annuler / إلغاء") {
                    if (cards.childCount > 0) { cards.removeViewAt(cards.childCount - 1); dayInputs[day.first]?.removeLastOrNull(); draft[day.first]?.removeLastOrNull() }
                }.apply { background = roundedSurface(Color.rgb(183, 55, 55)) }, marginWeightParams(8, 1f))
            }, marginParams(0, 4, 0, 0))
        }
        addView(table, LinearLayout.LayoutParams(-1, -2))
    }

    private fun scheduleHeader(isTribunal: Boolean): View = scheduleRow().apply {
        val headers = if (isTribunal) listOf(
            "اليوم" to "Jour",
            "القسم" to "Section",
            "رئيس القسم" to "Président de section",
            "المستخلف" to "Magistrat suppléant"
        ) else listOf(
            "اليوم" to "Jour",
            "الغرفة" to "Chambre",
            "التشكيلة" to "Composition",
            "رئيس الغرفة المستخلف" to "Président de chambre suppléant",
            "المستخلف" to "Magistrat suppléant"
        )
        headers.forEachIndexed { index, header -> addView(scheduleHeaderLabel(header.first, header.second), scheduleCellParams(if (index == 0) 130 else 150)) }
        setBackgroundColor(bottomGreen)
    }

    private fun scheduleHeaderLabel(arabic: String, french: String): View = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER
        addView(label(arabic, 20, Color.WHITE, true).apply { gravity = Gravity.CENTER })
        addView(label(french, 14, Color.WHITE, false).apply { gravity = Gravity.CENTER }, marginParams(0, 2, 0, 0))
    }

    private fun scheduleDay(day: Pair<String, String>, data: ScheduleDay, count: Int, isTribunal: Boolean, draft: LinkedHashMap<String, ScheduleDay>): View = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        val entries = data.entries
        val cards = LinearLayout(this@MainActivity).apply { orientation = LinearLayout.VERTICAL }
        val dayLabelCard = LinearLayout(this@MainActivity).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(8), dp(8), dp(8))
            background = roundedSurface(Color.WHITE)
            elevation = dp(2).toFloat()
            addView(label(day.first, 20, ink, true).apply { gravity = Gravity.CENTER })
            addView(label(day.second, 20, ink, true).apply { gravity = Gravity.CENTER }, marginParams(0, 2, 0, 0))
        }
        addView(HorizontalScrollView(this@MainActivity).apply {
            isHorizontalScrollBarEnabled = false
            addView(LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.HORIZONTAL
                addView(dayLabelCard, LinearLayout.LayoutParams(dp(130), -1).apply { setMargins(dp(12), 0, 0, 0) })
                addView(cards)
            })
            setOnScrollChangeListener { _, scrollX, _, _, _ ->
                if (!syncingScheduleScroll) {
                    syncingScheduleScroll = true
                    scheduleHeaderScroll?.scrollTo(scrollX, 0)
                    scheduleHorizontalScrolls.filter { it !== this }.forEach { it.scrollTo(scrollX, 0) }
                    syncingScheduleScroll = false
                }
            }
            scheduleHorizontalScrolls.add(this)
        }, LinearLayout.LayoutParams(-1, -2))
        fun syncDayLabelCard() {
            dayLabelCard.post {
                dayLabelCard.layoutParams = dayLabelCard.layoutParams.apply { height = cards.height.coerceAtLeast(0) }
            }
        }
        fun syncLastCardSpacing() {
            if (cards.childCount == 0) return
            (0 until cards.childCount).forEach { index ->
                val card = cards.getChildAt(index)
                (card.layoutParams as LinearLayout.LayoutParams).setMargins(0, 0, 0, if (index == cards.childCount - 1) 0 else dp(8))
            }
            cards.requestLayout()
        }
        fun addScheduleCard(row: View, index: Int = cards.childCount) {
            cards.addView(LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(8), dp(8), dp(8), dp(8))
                background = roundedSurface(Color.WHITE)
                elevation = dp(2).toFloat()
                addView(row)
            }, index, LinearLayout.LayoutParams(-1, -2).apply { setMargins(0, 0, 0, dp(8)) })
            syncLastCardSpacing()
            syncDayLabelCard()
        }
        if (entries.isEmpty()) {
            addScheduleCard(scheduleEmptyRow(day, false, isTribunal))
        } else {
            addScheduleCard(schedulePrimaryRow(day, data, entries.first(), false, isTribunal))
            entries.drop(1).forEach { entry -> addScheduleCard(scheduleEntryRow(entry, false, isTribunal)) }
        }
        lateinit var controls: LinearLayout
        controls = LinearLayout(this@MainActivity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_HORIZONTAL
            layoutDirection = View.LAYOUT_DIRECTION_LTR
            addView(actionButton("+") {
                val current = draft[day.first] ?: data
                if (current.entries.isEmpty()) {
                    draft[day.first] = current.copy(entries = listOf(ScheduleEntry()))
                    cards.removeViewAt(0)
                    addScheduleCard(schedulePrimaryRow(day, current, ScheduleEntry(), false, isTribunal), 0)
                } else {
                    draft[day.first] = current.copy(entries = current.entries + ScheduleEntry())
                    addScheduleCard(scheduleEntryRow(ScheduleEntry(), false, isTribunal), cards.childCount)
                }
                syncDayLabelCard()
                syncLastCardSpacing()
                controls.post { controls.requestRectangleOnScreen(android.graphics.Rect(0, 0, controls.width, controls.height), true) }
            }.apply {
                isEnabled = scheduleEditing
                visibility = if (scheduleEditing) View.VISIBLE else View.GONE
            }, LinearLayout.LayoutParams(dp(100), dp(48)))
            addView(actionButton("-") {
                val current = draft[day.first] ?: data
                if (current.entries.isNotEmpty() && cards.childCount > 0) {
                    cards.removeViewAt(cards.childCount - 1)
                    draft[day.first] = current.copy(entries = current.entries.dropLast(1))
                }
                if (current.entries.size == 1) {
                    draft[day.first] = current.copy(entries = emptyList())
                    if (cards.childCount == 0) addScheduleCard(scheduleEmptyRow(day, false, isTribunal), 0)
                }
                syncDayLabelCard()
                syncLastCardSpacing()
                controls.post { controls.requestRectangleOnScreen(android.graphics.Rect(0, 0, controls.width, controls.height), true) }
            }.apply {
                isEnabled = scheduleEditing
                visibility = if (scheduleEditing) View.VISIBLE else View.GONE
                background = roundedSurface(Color.rgb(183, 55, 55))
            }, LinearLayout.LayoutParams(dp(100), dp(48)).apply { setMargins(dp(4), 0, 0, 0) })
        }
        addView(controls, LinearLayout.LayoutParams(dp(360), dp(66)).apply { setMargins(0, dp(6), 0, 0) })
    }

    private fun scheduleEmptyRow(day: Pair<String, String>, includeDay: Boolean = true, isTribunal: Boolean = false): View {
        if (scheduleEditing) return schedulePrimaryRow(day, ScheduleDay(), ScheduleEntry(), includeDay, isTribunal)
        return scheduleRow().apply {
        if (includeDay) addView(dayLabel(day), scheduleCellParams(90))
        repeat(if (isTribunal) 3 else 4) { addView(View(this@MainActivity), scheduleCellParams()) }
        }
    }

    private fun schedulePrimaryRow(day: Pair<String, String>, data: ScheduleDay, entry: ScheduleEntry, includeDay: Boolean = true, isTribunal: Boolean = false): View = scheduleRow().apply {
        if (includeDay) addView(dayLabel(day), scheduleCellParams(90))
        addView(scheduleRoomInputs(entry), scheduleCellParams())
        if (!isTribunal) addView(scheduleCompositionInputs(data.panel, data.panel2, data.panel3), scheduleCellParams())
        addView(scheduleNameField(if (isTribunal) "رئيس القسم" else "رئيس الغرفة المستخلف", data.substituteHead), scheduleCellParams())
        addView(scheduleNameField("المستخلف", data.substitute), scheduleCellParams())
    }

    private fun scheduleEntryRow(entry: ScheduleEntry, includeDay: Boolean = true, isTribunal: Boolean = false): View = scheduleRow().apply {
        if (includeDay) addView(View(this@MainActivity), scheduleCellParams(90))
        addView(scheduleRoomInputs(entry), scheduleCellParams())
        if (!isTribunal) addView(scheduleCompositionInputs(entry.panel, entry.panel2, entry.panel3), scheduleCellParams())
        addView(scheduleNameField(if (isTribunal) "رئيس القسم" else "رئيس الغرفة المستخلف", entry.substituteHead), scheduleCellParams())
        addView(scheduleNameField("المستخلف", entry.substitute), scheduleCellParams())
    }

    private fun dayLabel(day: Pair<String, String>): View = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER
        addView(label(day.first, 22, ink, true).apply { gravity = Gravity.CENTER })
        addView(label(day.second, 22, ink, true).apply { gravity = Gravity.CENTER }, marginParams(0, 2, 0, 0))
    }

    private fun criminalDayLabel(day: Pair<String, String>, date: String): View = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER
        addView(label(day.first, 20, ink, true).apply { gravity = Gravity.CENTER })
        addView(label(day.second, 20, ink, true).apply { gravity = Gravity.CENTER }, marginParams(0, 2, 0, 0))
        addView(label(date, 16, gold, true).apply { gravity = Gravity.CENTER }, marginParams(0, 6, 0, 0))
    }

    private fun criminalDate(weekIndex: Int, dayIndex: Int): String {
        val calendar = Calendar.getInstance()
        runCatching { calendar.time = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(criminalCycleStartDate)!! }
        calendar.add(Calendar.DAY_OF_YEAR, weekIndex * 7 + dayIndex)
        return SimpleDateFormat("dd/MM/yyyy", Locale.US).format(calendar.time)
    }

    private fun criminalDisplayEndDate(): String {
        return runCatching {
            SimpleDateFormat("dd/MM/yyyy", Locale.US).format(SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(criminalCycleEndDate)!!)
        }.getOrDefault("31/12/9999")
    }

    private fun criminalDayIsWithinEnd(weekIndex: Int, dayIndex: Int): Boolean {
        val format = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val end = runCatching { format.parse(criminalCycleEndDate)!!.time }.getOrNull() ?: Long.MAX_VALUE
        val current = runCatching { format.parse(criminalCycleStartDate)!!.time }.getOrNull() ?: return false
        return current + ((weekIndex * 7L + dayIndex) * 86400000L) <= end
    }

    private fun scheduleRow(): LinearLayout = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; minimumHeight = dp(64) }

    private fun scheduleCellParams(width: Int = 150): LinearLayout.LayoutParams = LinearLayout.LayoutParams(dp(width), -2).apply { setMargins(dp(2), dp(2), dp(2), dp(2)) }

    private fun scheduleInput(hint: String, value: String, type: Int = InputType.TYPE_CLASS_TEXT): EditText = EditText(this).apply {
        this.hint = hint
        setText(value)
        inputType = type
        textSize = 20f
        setSingleLine(true)
        isEnabled = scheduleEditing
        setPadding(dp(8), 0, dp(8), 0)
        background = roundedSurface(inputGreen)
    }

    private fun statusInput(hint: String, value: String, allowToggle: Boolean = true, onChanged: (String) -> Unit): TextView = TextView(this).apply {
        this.hint = hint
        text = value.ifBlank { "غ موقوف" }
        textSize = 18f
        gravity = Gravity.CENTER
        setTextColor(if (text.toString() == "موقوف") Color.RED else green)
        setOnClickListener {
            if (!allowToggle) return@setOnClickListener
            val nextStatus = if (text.toString() == "موقوف") "غ موقوف" else "موقوف"
            text = nextStatus
            setTextColor(if (nextStatus == "موقوف") Color.RED else green)
            onChanged(nextStatus)
        }
        isClickable = allowToggle
        isFocusable = allowToggle
        background = roundedSurface(inputGreen)
        setPadding(dp(12), dp(4), dp(12), dp(4))
    }

    private fun scheduleField(hint: String, value: String): View = if (scheduleEditing) scheduleInput(hint, value) else label(value.ifBlank { hint }, 20, ink, false).apply { gravity = Gravity.CENTER }

    private fun scheduleCompositionInputs(first: String, second: String, third: String): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        addView(scheduleNameField("التشكيلة 1", first, true))
        addView(scheduleNameField("التشكيلة 2", second), marginParams(0, 4, 0, 0))
        addView(scheduleNameField("التشكيلة 3", third), marginParams(0, 4, 0, 0))
    }

    private fun scheduleNameField(hint: String, value: String, bold: Boolean = false): View = if (scheduleEditing) {
        scheduleNameInput(hint, value, bold)
    } else {
        label(value.ifBlank { hint }, 20, ink, bold).apply { gravity = Gravity.CENTER }
    }

    private fun scheduleNameInput(hint: String, value: String, bold: Boolean): AutoCompleteTextView = AutoCompleteTextView(this).apply {
        this.hint = hint
        setText(value, false)
        val judgeAdapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_dropdown_item_1line, scheduleJudgeNames())
        setAdapter(judgeAdapter)
        threshold = 1
        inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_WORDS
        isEnabled = true
        textSize = 20f
        typeface = Typeface.create(Typeface.DEFAULT, if (bold) Typeface.BOLD else Typeface.NORMAL)
        setSingleLine(true)
        setPadding(dp(8), 0, dp(8), 0)
        addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(text: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(text: CharSequence?, start: Int, before: Int, count: Int) {
                judgeAdapter.clear()
                judgeAdapter.addAll(scheduleJudgeNames().filter { it.contains(text?.toString().orEmpty(), true) })
                judgeAdapter.notifyDataSetChanged()
            }
            override fun afterTextChanged(editable: Editable?) = Unit
        })
        setOnClickListener { if (judgeAdapter.count > 0) showDropDown() }
        background = roundedSurface(inputGreen)
    }

    private fun scheduleJudgeNames(): List<String> = (workSchedule.values + tribunalSchedule.values + scheduleDraft.values + tribunalDraft.values)
        .flatMap { day -> listOf(day.panel, day.panel2, day.panel3, day.substituteHead, day.substitute) + day.entries.flatMap { entry -> listOf(entry.panel, entry.panel2, entry.panel3, entry.substituteHead, entry.substitute) } }
        .map { it.trim() }
        .filter { it.isNotBlank() }
        .distinct()

    private fun scheduleRoomInputs(entry: ScheduleEntry): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        visibility = View.VISIBLE
        if (scheduleEditing) {
            addView(scheduleTypeInput(entry.section, "النوع 1"))
            addView(scheduleTypeInput(entry.section2, "النوع 2 (اختياري)"), marginParams(0, 4, 0, 0))
            addView(scheduleTypeInput(entry.section3, "النوع 3 (اختياري)"), marginParams(0, 4, 0, 0))
            addView(scheduleTypeInput(entry.section4, "النوع 4 (اختياري)"), marginParams(0, 4, 0, 0))
            addView(scheduleTimeInput(entry.time, entry.timeMode, entry.clockTime), marginParams(0, 4, 0, 0))
            addView(LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                addView(label("القاعة :", 20, ink, true), LinearLayout.LayoutParams(dp(58), -2))
                addView(roomChoiceInput(entry.room), LinearLayout.LayoutParams(0, -2, 1f))
            }, marginParams(0, 4, 0, 0))
        } else {
            addView(scheduleText(displayScheduleType(entry.section).ifBlank { "النوع" }))
            if (entry.section2.isNotBlank()) addView(scheduleText(displayScheduleType(entry.section2)), marginParams(0, 4, 0, 0))
            if (entry.section3.isNotBlank()) addView(scheduleText(displayScheduleType(entry.section3)), marginParams(0, 4, 0, 0))
            if (entry.section4.isNotBlank()) addView(scheduleText(displayScheduleType(entry.section4)), marginParams(0, 4, 0, 0))
            addView(scheduleText(entry.time.ifBlank { "الوقت / Heure" }), marginParams(0, 4, 0, 0))
            addView(scheduleText("القاعة : ${entry.room}"), marginParams(0, 4, 0, 0))
        }
    }

    private fun scheduleText(value: String): TextView = label(value, 20, ink, false).apply { gravity = Gravity.CENTER; setPadding(dp(4), dp(6), dp(4), dp(6)) }

    private fun displayScheduleType(value: String): String {
        val legacyParts = value.trim().split(Regex("\\s{2,}"))
        return when {
            legacyParts.size > 1 -> legacyParts.last().trim()
            value.trim() == "غير ذلك autre" -> "غير ذلك"
            else -> value.trim()
        }
    }

    private fun scheduleTimeInput(value: String, savedMode: String = "", savedClockTime: String = ""): View = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        val parts = value.split(" / ", limit = 2)
        val modeValue = savedMode.ifBlank { parts.firstOrNull().orEmpty() }
        val clockValue = savedClockTime.ifBlank { parts.getOrNull(1).orEmpty() }
        val mode = AutoCompleteTextView(this@MainActivity).apply {
            hint = "نوع الوقت / نوع التوقيت"
            setText(modeValue.takeIf { it == "كل 15 يوم" || it == "طيلة اليوم" }.orEmpty(), false)
            textSize = 18f
            typeface = Typeface.DEFAULT_BOLD
            setSingleLine(true)
            inputType = InputType.TYPE_NULL
            isFocusable = false
            isEnabled = scheduleEditing
            setAdapter(ArrayAdapter(this@MainActivity, android.R.layout.simple_dropdown_item_1line, listOf("كل 15 يوم", "طيلة اليوم")))
            threshold = 0
            setOnClickListener { if (scheduleEditing) showDropDown() }
        }
        val time = TextView(this@MainActivity).apply {
            text = clockValue.ifBlank { "--:--" }
            textSize = 18f
            gravity = Gravity.CENTER
            setTextColor(if (text.toString() == "--:--") muted else ink)
            isClickable = scheduleEditing
            setPadding(dp(8), dp(10), dp(8), dp(10))
            setOnClickListener {
                if (!scheduleEditing) return@setOnClickListener
                val now = Calendar.getInstance()
                TimePickerDialog(this@MainActivity, { _, hour, minute -> text = "%02d:%02d".format(hour, minute); setTextColor(ink) }, now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE), true).show()
            }
        }
        mode.setOnItemClickListener { _, _, _, _ -> mode.clearFocus() }
        addView(mode, LinearLayout.LayoutParams(-1, -2))
        addView(time, marginParams(0, 4, 0, 0))
        background = roundedSurface(inputGreen)
        tag = arrayOf(mode, time)
    }

    private fun scheduleTypeInput(value: String, fieldHint: String = "النوع"): AutoCompleteTextView = AutoCompleteTextView(this).apply {
        val options = listOf(
            "مدني", "عقاري", "أحوال شخصية", "أحوال شخصية فرع 1", "أحوال شخصية فرع 2",
            "اجتماعي", "استعجالي", "مخالفات", "جنح", "جنح فرع 1", "جنح فرع 2", "جنح فرع 3", "جنح فرع 4",
            "عقاري فرع 1", "عقاري فرع 2", "تجاري", "بيوع عقارية", "اشكالات التنفيذ", "غرفة الاتهام",
            "غرفة تطبيق العقوبات", "جنايات", "أحداث", "إداري", "استدعاء مباشر", "مثول فوري", "تحقيق", "غير ذلك autre"
        )
        hint = fieldHint
        setText(value, false)
        val typeAdapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_dropdown_item_1line, options)
        setAdapter(typeAdapter)
        threshold = 0
        inputType = InputType.TYPE_NULL
        isFocusable = false
        isEnabled = scheduleEditing
        visibility = View.VISIBLE
        setTextColor(ink)
        setHintTextColor(muted)
        typeface = Typeface.DEFAULT_BOLD
        textSize = 20f
        setSingleLine(true)
        setCompoundDrawablesWithIntrinsicBounds(0, 0, android.R.drawable.arrow_down_float, 0)
        setOnClickListener {
            if (!scheduleEditing) return@setOnClickListener
            val selected = options.indexOf(text.toString()).takeIf { it >= 0 } ?: -1
            AlertDialog.Builder(this@MainActivity)
                .setTitle("Choisir le type / اختر النوع")
                .setSingleChoiceItems(options.toTypedArray(), selected) { dialog, position ->
                    if (position == options.lastIndex) {
                        dialog.dismiss()
                        val custom = EditText(this@MainActivity).apply { hint = "غير ذلك / autre"; setText(if (text.toString() == options.last()) "" else text.toString()) }
                        AlertDialog.Builder(this@MainActivity).setTitle("غير ذلك / autre").setView(custom)
                            .setNegativeButton("إلغاء", null)
                            .setPositiveButton("حفظ") { _, _ -> custom.text.toString().trim().takeIf { it.isNotBlank() }?.let { setText(it, false) } }
                            .show()
                    } else {
                        setText(options[position], false)
                        dialog.dismiss()
                    }
                }
                .setNegativeButton("Annuler / إلغاء", null)
                .show()
        }
        setOnItemClickListener { _, _, position, _ -> setText(options[position], false) }
        background = roundedSurface(inputGreen)
    }

    private fun roomChoiceInput(value: String): AutoCompleteTextView = AutoCompleteTextView(this).apply {
        hint = "القاعة / Bureau"
        setText(value)
        setAdapter(ArrayAdapter(this@MainActivity, android.R.layout.simple_dropdown_item_1line, listOf("القاعة 1", "القاعة 2", "القاعة 3", "القاعة 4", "مكتب رئيس المحكمة", "مكتب رئيس المجلس")))
        threshold = 0
        inputType = InputType.TYPE_NULL
        isFocusable = false
        isEnabled = scheduleEditing
        setOnClickListener { if (scheduleEditing) showDropDown() }
        background = roundedSurface(inputGreen)
    }

    private fun captureScheduleDay(dayLayout: LinearLayout, dayName: String, isTribunal: Boolean, draft: LinkedHashMap<String, ScheduleDay>) {
        val dayContent = (dayLayout.getChildAt(0) as HorizontalScrollView).getChildAt(0) as LinearLayout
        val cards = dayContent.getChildAt(1) as LinearLayout
        if (cards.childCount == 0) {
            draft[dayName] = (draft[dayName] ?: ScheduleDay()).copy(entries = emptyList())
            return
        }
        val firstCard = cards.getChildAt(0) as LinearLayout
        val firstRow = firstCard.getChildAt(0) as LinearLayout
        if (firstRow.childCount < 3 || firstRow.getChildAt(0) !is LinearLayout || firstRow.getChildAt(1) !is LinearLayout && !isTribunal) {
            val current = draft[dayName] ?: ScheduleDay()
            draft[dayName] = current.copy(entries = emptyList())
            return
        }
        fun captureRow(row: LinearLayout): ScheduleEntry {
            val room = row.getChildAt(0) as LinearLayout
            val composition = if (isTribunal) null else row.getChildAt(1) as LinearLayout
            val headIndex = if (isTribunal) 1 else 2
            val substituteIndex = if (isTribunal) 2 else 3
            val timeParts = (room.getChildAt(4).tag as? Array<*>)
            val mode = (timeParts?.getOrNull(0) as? AutoCompleteTextView)?.text?.toString().orEmpty()
            val time = (timeParts?.getOrNull(1) as? TextView)?.text?.toString().orEmpty().takeUnless { it == "--:--" }.orEmpty()
            val selectedTime = listOf(mode, time).filter { it.isNotBlank() }.joinToString(" / ")
            return ScheduleEntry(
                (room.getChildAt(0) as AutoCompleteTextView).text.toString(),
                (room.getChildAt(1) as AutoCompleteTextView).text.toString(),
                selectedTime,
                ((room.getChildAt(5) as LinearLayout).getChildAt(1) as AutoCompleteTextView).text.toString(),
                composition?.let { (it.getChildAt(0) as EditText).text.toString() }.orEmpty(),
                composition?.let { (it.getChildAt(1) as EditText).text.toString() }.orEmpty(),
                composition?.let { (it.getChildAt(2) as EditText).text.toString() }.orEmpty(),
                (row.getChildAt(headIndex) as EditText).text.toString(),
                (row.getChildAt(substituteIndex) as EditText).text.toString(),
                (room.getChildAt(2) as AutoCompleteTextView).text.toString(),
                (room.getChildAt(3) as AutoCompleteTextView).text.toString(),
                mode,
                time
            )
        }
        val entries = (0 until cards.childCount).map { index ->
            val row = (cards.getChildAt(index) as LinearLayout).getChildAt(0) as LinearLayout
            captureRow(row)
        }.filter { it.section.isNotBlank() || it.section2.isNotBlank() || it.section3.isNotBlank() || it.section4.isNotBlank() || it.time.isNotBlank() || it.room.isNotBlank() || it.substituteHead.isNotBlank() || it.substitute.isNotBlank() || it.panel.isNotBlank() }
        val firstComposition = if (isTribunal) null else firstRow.getChildAt(1) as LinearLayout
        val firstStaffingIndex = if (isTribunal) 1 else 2
        val firstSubstituteIndex = if (isTribunal) 2 else 3
        draft[dayName] = ScheduleDay(
            firstComposition?.let { (it.getChildAt(0) as EditText).text.toString() }.orEmpty(),
            firstComposition?.let { (it.getChildAt(1) as EditText).text.toString() }.orEmpty(),
            firstComposition?.let { (it.getChildAt(2) as EditText).text.toString() }.orEmpty(),
            (firstRow.getChildAt(firstStaffingIndex) as EditText).text.toString(),
            (firstRow.getChildAt(firstSubstituteIndex) as EditText).text.toString(),
            entries
        )
    }

    private fun captureWorkSchedule(table: LinearLayout, days: List<Pair<String, String>>, counts: List<Int>, isTribunal: Boolean, draft: LinkedHashMap<String, ScheduleDay>) {
        days.forEachIndexed { index, day ->
            val dayLayout = table.getChildAt(index + 1) as LinearLayout
            captureScheduleDay(dayLayout, day.first, isTribunal, draft)
        }
    }

    private fun showLawsPage(addToHistory: Boolean = true) {
        if (addToHistory) pageHistory.add(currentPage)
        currentPage = "laws"
        val content = pageContent("Lois", "قوانين")
        val lawResults = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        activeLawResults = lawResults
        content.addView(searchBar("Rechercher une loi / البحث عن قانون", "Rechercher / بحث") { query -> renderLawGrid(lawResults, query) })
        content.addView(lawResults, marginParams(0, 10, 0, 0))
        renderLawGrid(lawResults, "")
        setContentView(pageWithHeader(ScrollView(this).apply { addView(content) }))
    }

    private fun lawManagementBar(lawResults: LinearLayout): View = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        addView(actionButton("+ Ajouter\nإضافة") { showLawTitleDialog() }, LinearLayout.LayoutParams(0, dp(56), 1f))
        addView(actionButton("Modifier\nتعديل") {
            if (selectedLawTitle == null) {
                lawManagementMode = true
                renderLawGrid(lawResults, "")
                toast("Sélectionnez une loi / اختر قانونا")
            } else uploadLawDocument(selectedLawTitle!!)
        }, marginWeightParams(8, 1f))
        addView(actionButton("Supprimer\nحذف") {
            val title = selectedLawTitle
            if (title == null) {
                lawManagementMode = true
                renderLawGrid(lawResults, "")
                toast("Sélectionnez une loi / اختر قانونا")
            } else {
                val law = lawDocuments.firstOrNull { it.title.normalizedLawTitle() == title.normalizedLawTitle() }
                AlertDialog.Builder(this@MainActivity)
                    .setTitle("Supprimer cette loi ? / حذف هذا القانون؟")
                    .setMessage(title)
                    .setNegativeButton("Annuler / إلغاء", null)
                    .setPositiveButton("Supprimer / حذف") { _, _ ->
                        if (law?.uri?.startsWith("internal://") == true) File(filesDir, law.uri.removePrefix("internal://")).delete()
                        lawDocuments.removeAll { it.title.normalizedLawTitle() == title.normalizedLawTitle() }
                        selectedLawTitle = null
                        lawManagementMode = false
                        saveLocalData()
                        renderLawGrid(lawResults, "")
                    }
                    .show()
            }
        }, marginWeightParams(8, 1f))
    }

    private fun customJurisdictionRow(): View = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(14), dp(12), dp(8), dp(12))
        background = roundedSurface(Color.WHITE)
        addView(bilingualLabel("Autre juridiction", "جهة قضائية أخرى", 16, ink, true))
        addView(Button(this@MainActivity).apply {
            text = "Ajouter un document / إضافة وثيقة"
            isAllCaps = false
            setTextColor(Color.WHITE)
            background = roundedSurface(bottomGreen)
            elevation = dp(2).toFloat()
            setOnClickListener { showLawTitleDialog() }
        }, marginParams(0, 8, 0, 0))
    }

    private fun showLawTitleDialog() {
        val titleInput = styleInput(EditText(this).apply { hint = "Titre / العنوان" })
        AlertDialog.Builder(this).setTitle("Nouvelle juridiction / جهة جديدة").setView(titleInput)
            .setNegativeButton("Annuler / إلغاء", null)
            .setPositiveButton("Choisir un fichier / اختيار ملف") { _, _ ->
                pendingLawTitle = titleInput.text.toString().trim()
                openLawFilePicker()
            }.show()
    }

    private fun renderLawGrid(container: LinearLayout, query: String) {
        container.removeAllViews()
        val normalized = query.normalizedLawTitle()
        val documents = lawDocuments.filter { normalized.isBlank() || it.title.normalizedLawTitle().contains(normalized) }
        if (documents.isEmpty()) {
            container.addView(bilingualLabel("Aucun résultat", "لا توجد نتائج", 15, muted, false))
            return
        }
        documents.chunked(3).forEach { rowDocuments ->
            val row = LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.HORIZONTAL
                weightSum = 3f
            }
            rowDocuments.forEach { law ->
                row.addView(lawCell(law), LinearLayout.LayoutParams(0, dp(136), 1f).apply { setMargins(0, 0, dp(6), dp(8)) })
            }
            repeat(3 - rowDocuments.size) { row.addView(View(this@MainActivity), LinearLayout.LayoutParams(0, dp(136), 1f).apply { setMargins(0, 0, dp(6), dp(8)) }) }
            container.addView(row)
        }
    }

    private fun lawCell(law: LawDocument): View = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER
        setPadding(dp(6), dp(6), dp(6), dp(6))
        background = roundedSurface(if (law.uri.isBlank()) popupGreen else bottomGreen)
        elevation = dp(2).toFloat()
        if (lawManagementMode) {
            addView(CheckBox(this@MainActivity).apply {
                isChecked = selectedLawTitle?.normalizedLawTitle() == law.title.normalizedLawTitle()
                buttonTintList = android.content.res.ColorStateList.valueOf(bottomGreen)
                setOnClickListener {
                    selectedLawTitle = if (isChecked) law.title else null
                    activeLawResults?.let { renderLawGrid(it, "") }
                }
            }, LinearLayout.LayoutParams(-1, dp(30)))
        }
        addView(ImageView(this@MainActivity).apply {
            setImageResource(android.R.drawable.ic_menu_agenda)
            setColorFilter(if (law.uri.isBlank()) ink else Color.WHITE)
            contentDescription = "قانون"
        }, LinearLayout.LayoutParams(dp(30), dp(30)).apply { gravity = Gravity.CENTER })
        addView(label(law.title, 12, if (law.uri.isBlank()) ink else Color.WHITE, true).apply { gravity = Gravity.CENTER })
        if (law.uri.isBlank()) {
            addView(label("هذا القانون غير متوفر", 12, ink, false).apply { gravity = Gravity.CENTER }, marginParams(0, 5, 0, 4))
            addView(Button(this@MainActivity).apply {
                text = "رفع ملف / تحميل"
                textSize = 11f
                isAllCaps = false
                setTextColor(Color.WHITE)
                background = roundedSurface(bottomGreen)
                setOnClickListener { uploadLawDocument(law.title) }
            }, LinearLayout.LayoutParams(-1, dp(40)))
        } else {
            setOnClickListener {
                if (lawManagementMode) {
                    selectedLawTitle = law.title
                    activeLawResults?.let { renderLawGrid(it, "") }
                } else openLawDocument(law)
            }
        }
    }

    private fun openLawDocument(law: LawDocument) {
        runCatching {
            if (law.uri.startsWith("asset://") || law.uri.startsWith("internal://")) {
                showLawDocument(law)
            } else {
                val uri = android.net.Uri.parse(law.uri)
                val intent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(uri, contentResolver.getType(uri) ?: "*/*")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                if (intent.resolveActivity(packageManager) == null) {
                    toast("Aucune application ne peut ouvrir ce document / لا يوجد تطبيق لفتح الوثيقة")
                } else {
                    startActivity(intent)
                }
            }
        }.onFailure {
            toast("Impossible d'ouvrir cette loi / تعذر فتح القانون")
        }
    }

    private fun uploadLawDocument(title: String) {
        pendingLawTitle = title
        openLawFilePicker()
    }

    private fun openLawFilePicker() {
        startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            type = "*/*"
            putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("application/pdf", "application/msword", "application/vnd.openxmlformats-officedocument.wordprocessingml.document", "image/*"))
            addCategory(Intent.CATEGORY_OPENABLE)
        }, 703)
    }

    private fun showLawDocument(law: LawDocument) {
        currentPage = "law"
        var viewer: WebView? = null
        var searchActions: LinearLayout? = null
        val bundledHtml = if (law.uri.startsWith("asset://")) {
            runCatching {
                assets.open(law.uri.removePrefix("asset://")).bufferedReader(Charsets.UTF_8).use { it.readText() }
            }.getOrNull()
        } else null
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val searchInput = EditText(this@MainActivity).apply {
                hint = "Rechercher un article, numéro ou mot / بحث"
                setSingleLine(true)
                inputType = InputType.TYPE_CLASS_TEXT
                background = roundedSurface(inputGreen)
                setPadding(dp(12), 0, dp(12), 0)
            }
            val searchButton = Button(this@MainActivity).apply {
                text = "بحث"
                isAllCaps = false
                setTextColor(Color.WHITE)
                background = roundedSurface(bottomGreen)
            }
            searchActions = LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.HORIZONTAL
                visibility = View.GONE
                addView(Button(this@MainActivity).apply {
                    text = "السابق"
                    isAllCaps = false
                    setTextColor(Color.WHITE)
                    background = roundedSurface(bottomGreen)
                    setOnClickListener { viewer?.findNext(false) }
                }, LinearLayout.LayoutParams(0, dp(48), 1f))
                addView(Button(this@MainActivity).apply {
                    text = "التالي"
                    isAllCaps = false
                    setTextColor(Color.WHITE)
                    background = roundedSurface(bottomGreen)
                    setOnClickListener { viewer?.findNext(true) }
                }, LinearLayout.LayoutParams(0, dp(48), 1f))
            }
            searchInput.setCompoundDrawablesWithIntrinsicBounds(android.R.drawable.ic_menu_search, 0, 0, 0)
            searchButton.setOnClickListener { viewer?.findAllAsync(searchInput.text.toString().trim()) }
            val searchRow = LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                addView(searchInput, LinearLayout.LayoutParams(0, dp(56), 1f))
                addView(searchButton, LinearLayout.LayoutParams(dp(92), dp(56)).apply { setMargins(dp(8), 0, 0, 0) })
            }
            addView(searchRow, marginParams(0, 0, 0, 8))
            addView(searchActions, marginParams(0, 0, 0, 4))
        }
        val webView = runCatching {
            WebView(this).apply {
                settings.javaScriptEnabled = false
                settings.allowFileAccess = true
                webViewClient = safeWebViewClient()
                if (!law.uri.startsWith("internal://")) {
                    bundledHtml?.let { html -> loadDataWithBaseURL("file:///android_asset/laws/", html, "text/html", "UTF-8", null) }
                        ?: throw IllegalStateException("Law asset could not be read")
                }
            }
        }.getOrElse {
            content.addView(bilingualLabel("Impossible d'ouvrir ce document", "تعذر فتح هذه الوثيقة", 16, muted, false))
            null
        }
        viewer = webView
        webView?.let { viewer ->
            viewer.setFindListener { _, matchCount, _ ->
                searchActions?.visibility = if (matchCount > 1) View.VISIBLE else View.GONE
            }
            content.addView(viewer, LinearLayout.LayoutParams(-1, 0, 1f))
            if (law.uri.startsWith("internal://")) {
                viewer.loadDataWithBaseURL(null, "<html><body dir='rtl' style='font-size:18px;padding:16px;'>جاري فتح الوثيقة...<br>يتم تجهيز النص داخل مكتبي</body></html>", "text/html", "UTF-8", null)
                Thread {
                    val html = runCatching { storedLawHtml(law.uri.removePrefix("internal://")) }
                        .getOrElse { "<html><body dir='rtl' style='font-size:18px;padding:16px;'>تعذر قراءة هذه الوثيقة داخل التطبيق</body></html>" }
                    runOnUiThread { if (!isFinishing) viewer.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null) }
                }.start()
            }
        }
        setContentView(pageWithHeader(content))
    }

    private fun storedLawHtml(fileName: String): String {
        val file = File(filesDir, fileName)
        val text = runCatching {
            when (file.extension.lowercase()) {
                "pdf" -> PDDocument.load(file).use { PDFTextStripper().getText(it) }
                "docx" -> ZipInputStream(file.inputStream()).use { zip ->
                    generateSequence { zip.nextEntry }.filter { it.name == "word/document.xml" }.joinToString("") { zip.readBytes().toString(Charsets.UTF_8) }
                        .replace(Regex("<[^>]+>"), " ").replace(Regex("\\s+"), " ").trim()
                }
                "html", "htm", "txt" -> file.readText(Charsets.UTF_8)
                else -> "هذا الملف لا يحتوي على نص قابل للعرض داخل التطبيق"
            }
        }.getOrElse { "تعذر قراءة هذا الملف داخل التطبيق" }
        val escaped = android.text.TextUtils.htmlEncode(text).replace("\n", "<br>")
        return "<html><body dir='rtl' style='font-size:18px;line-height:1.8;padding:16px;'>$escaped</body></html>"
    }

    private fun safeWebViewClient(): WebViewClient = object : WebViewClient() {
        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
            val scheme = request.url.scheme.orEmpty().lowercase()
            if (scheme == "http" || scheme == "https" || scheme == "file") return false
            toast("Lien non pris en charge / الرابط غير مدعوم")
            return true
        }
    }

    private fun facebookUpdatesCard(): View = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(14), dp(14), dp(14), dp(14))
        background = roundedSurface(Color.WHITE)
        elevation = dp(2).toFloat()
        addView(bilingualLabel("Actualités des avocats", "آخر إعلانات المحامين", 18, ink, true))
        addView(facebookPostCard(), marginParams(0, 8, 0, 0))
        addView(actionButton("Plus de publications\nالمزيد من المنشورات") { showFacebookPostsPage() }, marginParams(0, 10, 0, 0))
        addView(actionButton("Facebook\nفيسبوك") { openFacebookPage() }, marginParams(0, 10, 0, 0))
    }

    private fun showFacebookPostsPage() {
        pageHistory.add(currentPage)
        currentPage = "facebook"
        val content = pageContent("Publications des avocats", "منشورات المحامين")
        val postList = if (sharedPosts.isEmpty()) listOf<SharedPost?>(null) else sharedPosts.reversed().map { it }
        val posts = HorizontalScrollView(this).apply {
            isFillViewport = true
            addView(LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.HORIZONTAL
                postList.forEachIndexed { index, post ->
                    addView(facebookPostCard(post), LinearLayout.LayoutParams(dp(300), -1).apply {
                        if (index < postList.lastIndex) setMargins(0, 0, dp(12), 0)
                    })
                }
            })
        }
        content.addView(posts, LinearLayout.LayoutParams(-1, 0, 1f))
        if (postList.size > 1) {
            val postControls = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                addView(actionButton("<  السابق") { posts.fullScroll(View.FOCUS_LEFT) }, LinearLayout.LayoutParams(0, dp(56), 1f))
                addView(actionButton("التالي  >") { posts.fullScroll(View.FOCUS_RIGHT) }, marginWeightParams(10, 1f))
            }
            content.addView(postControls, marginParams(0, 10, 0, 0))
        }
        setContentView(pageWithHeader(content))
    }

    private fun facebookPostCard(post: SharedPost? = sharedPosts.lastOrNull()): View = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(16), dp(16), dp(16), dp(16))
        background = roundedSurface(inputGreen)
        addView(label(if (post != null) "Publication enregistrée" else "Aucune publication", 13, muted, true))
        addView(label("منشورات منظمة المحامين", 17, ink, true), marginParams(0, 8, 0, 0))
        if (post != null) {
            if (post.type.startsWith("image/") && post.uri.isNotBlank()) {
                addView(ImageView(this@MainActivity).apply {
                    setImageURI(android.net.Uri.parse(post.uri))
                    scaleType = ImageView.ScaleType.CENTER_CROP
                }, LinearLayout.LayoutParams(-1, dp(150)).apply { setMargins(0, dp(10), 0, 0) })
            } else if (post.type.startsWith("video/")) {
                addView(label("Vidéo importée / فيديو مستورد", 16, bottomGreen, true), marginParams(0, 14, 0, 0))
            }
            if (post.text.isNotBlank()) addView(label(post.text, 15, ink, false), marginParams(0, 12, 0, 0))
            addView(label("Publication native · منشور أصلي", 12, muted, false), marginParams(0, 12, 0, 0))
        } else {
            addView(label("Les annonces, photos et vidéos de l'administrateur apparaîtront ici.\n\nستظهر إعلانات وصور وفيديوهات المسؤول هنا.", 15, ink, false), marginParams(0, 12, 0, 0))
            addView(label("Flux natif prêt · موجز أصلي جاهز", 12, muted, false), marginParams(0, 12, 0, 0))
        }
    }

    private fun openFacebookPage() {
        val facebookIntent = Intent(Intent.ACTION_VIEW, android.net.Uri.parse("fb://profile/100070129085635"))
        runCatching { startActivity(facebookIntent) }.getOrElse {
            startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(lawyerUpdatesUrl)))
        }
    }

    private fun requestFacebookAccess() {
        AlertDialog.Builder(this)
            .setTitle("Autoriser Facebook / السماح لفيسبوك")
            .setMessage("Maktabi peut ouvrir Facebook et recevoir les publications, photos et vidéos que vous partagez vers l'application. Facebook garde votre connexion et vos identifiants.\n\nيمكن لمكتبي فتح فيسبوك واستقبال المنشورات والصور والفيديوهات التي تشاركها إلى التطبيق. يحتفظ فيسبوك بتسجيل الدخول وكلمات المرور الخاصة بك.")
            .setNegativeButton("Annuler / إلغاء", null)
            .setPositiveButton("Autoriser / سماح") { _, _ ->
                account.edit().putBoolean("facebookConsent", true).apply()
                openFacebookPage()
                showUpdatesPage()
            }
            .show()
    }

    private fun String.normalizedLawTitle(): String = trim().lowercase()
        .replace(Regex("[إأآ]"), "ا")
        .replace("ى", "ي")
        .replace(Regex("[ـًٌٍَُِّْ]"), "")
        .replace(Regex("\\s+"), " ")

    private fun previousArticleSuggestions(query: String): List<String> {
        val normalizedQuery = query.trim().normalizedLawTitle()
        if (normalizedQuery.length < 2) return emptyList()
        val queryWords = normalizedQuery.split(Regex("\\s+")).filter { it.length >= 2 }
        return caseRecords.map { it.articleText.trim() }
            .filter { article ->
                val normalizedArticle = article.normalizedLawTitle()
                normalizedArticle.contains(normalizedQuery) || queryWords.any { word ->
                    normalizedArticle.split(Regex("\\s+|[^\\p{L}\\p{N}]+"))
                        .any { articleWord -> articleWord.startsWith(word) || articleWord.contains(word) }
                }
            }
            .distinct()
            .take(20)
    }

    private fun todayKey(): String = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())

    private fun agendaDate(record: CaseRecord): String? {
        val raw = caseUpdates[caseKey(record)].orEmpty().lastOrNull()?.date ?: record.hearingDate
        val match = Regex("(\\d{2})/(\\d{2})/(\\d{4})").find(raw) ?: return null
        return "${match.groupValues[3]}-${match.groupValues[2]}-${match.groupValues[1]}"
    }

    private fun roundedSurface(color: Int): GradientDrawable = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(12).toFloat()
    }

    private fun exportBackup() {
        startActivityForResult(Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_TITLE, "maktabi-cases-backup.csv")
            addCategory(Intent.CATEGORY_OPENABLE)
        }, 950)
    }

    private fun importBackup() {
        startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            type = "text/*"
            addCategory(Intent.CATEGORY_OPENABLE)
        }, 951)
    }

    private fun showSettingsDialog() {
        val actions = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), 0)
            addView(actionButton("Exporter les données / تصدير البيانات") { exportBackup() }, marginParams(0, 0, 0, 8))
            addView(actionButton("Importer les données / استيراد البيانات") { importBackup() }, marginParams(0, 0, 0, 8))
            addView(actionButton("Rappel / تذكير") { showRecoursReminderSettings() }, marginParams(0, 0, 0, 8))
            addView(actionButton("Taille du texte / حجم النص") { showTextSizeSettings() })
        }
        val dialog = AlertDialog.Builder(this).setTitle("Paramètres / إعدادات").setView(actions).setPositiveButton("Fermer / إغلاق", null).create()
        dialog.setOnShowListener {
            dialog.window?.setBackgroundDrawable(roundedSurface(popupGreen))
            val titleId = resources.getIdentifier("alertTitle", "id", "android")
            dialog.findViewById<TextView>(titleId)?.apply {
                gravity = Gravity.CENTER
                textAlignment = View.TEXT_ALIGNMENT_CENTER
            }
        }
        dialog.show()
    }

    private fun showRecoursReminderSettings() {
        val choices = arrayOf("Chaque heure", "Toutes les 2 heures", "Toutes les 6 heures", "Chaque jour")
        val intervals = longArrayOf(1L, 2L, 6L, 24L).map { it * 60 * 60 * 1000 }.toLongArray()
        val checked = intervals.indexOf(recoursReminderInterval).coerceAtLeast(0)
        AlertDialog.Builder(this).setTitle("Rappel / تذكير")
            .setSingleChoiceItems(choices, checked) { dialog, which ->
                recoursReminderInterval = intervals[which]
                account.edit().putLong("recoursReminderInterval", recoursReminderInterval).apply()
                scheduleRecoursNotification()
                dialog.dismiss()
            }.setNegativeButton("Annuler / إلغاء", null).show()
    }

    private fun showClientsPage() {
        pageHistory.add(currentPage)
        currentPage = "clients"
        val content = pageContent("Clients", "زبائن")
        val clientList = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        content.addView(searchBar("Rechercher par nom ou téléphone / بحث", "Rechercher / بحث") { query ->
            renderClientList(clientList, query)
        }, marginParams(0, 0, 0, 16))
        content.addView(clientList)
        renderClientList(clientList, "")
        setContentView(pageWithHeader(ScrollView(this).apply { addView(content) }))
    }

    private fun renderClientList(container: LinearLayout, query: String) {
        container.removeAllViews()
        val normalized = query.trim().lowercase()
        caseRecords.flatMap { caseClients(it) }.distinct().filter { client ->
            normalized.isBlank() || client.lowercase().contains(normalized) || caseRecords.filter { caseClients(it).contains(client) }.any { record -> caseClientPhones(record, caseClients(record).indexOf(client)).contains(normalized, ignoreCase = true) }
        }.forEach { client ->
            container.addView(Button(this).apply {
                text = displayClientName(client)
                textSize = 25f
                isAllCaps = false
                gravity = Gravity.CENTER
                setTextColor(ink)
                background = roundedSurface(Color.WHITE)
                elevation = dp(2).toFloat()
                setOnClickListener { showClientDetails(client) }
            }, marginParams(0, 0, 0, 12))
        }
    }

    private fun searchBar(hint: String, buttonText: String, onQueryChanged: (String) -> Unit): View = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        val input = EditText(this@MainActivity).apply {
            this.hint = hint
            textSize = 15f
            setSingleLine(true)
            inputType = InputType.TYPE_CLASS_TEXT
            background = roundedSurface(inputGreen)
            setPadding(dp(12), dp(4), dp(12), dp(4))
            setCompoundDrawablesWithIntrinsicBounds(android.R.drawable.ic_menu_search, 0, 0, 0)
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(text: CharSequence?, start: Int, count: Int, after: Int) = Unit
                override fun onTextChanged(text: CharSequence?, start: Int, before: Int, count: Int) { onQueryChanged(text?.toString().orEmpty()) }
                override fun afterTextChanged(editable: Editable?) = Unit
            })
        }
        addView(input, LinearLayout.LayoutParams(0, dp(56), 1f))
    }

    private fun simpleTextWatcher(onChanged: () -> Unit): TextWatcher = object : TextWatcher {
        override fun beforeTextChanged(text: CharSequence?, start: Int, count: Int, after: Int) = Unit
        override fun onTextChanged(text: CharSequence?, start: Int, before: Int, count: Int) = onChanged()
        override fun afterTextChanged(editable: Editable?) = Unit
    }

    private fun matchesSearch(record: CaseRecord, query: String): Boolean {
        val normalized = query.trim().lowercase()
        if (normalized.isBlank()) return true
        val searchableFields = listOf(record.client, record.title, record.number, record.indexNumber, displayCaseNumber(record), record.adverse)
        return searchableFields.any { field ->
            val normalizedField = field.lowercase()
            normalizedField.contains(normalized) || normalizedField.split(Regex("\\s+|[/.-]")).any { it.startsWith(normalized) }
        }
    }

    private fun renderSearchResults(container: LinearLayout, query: String) {
        container.removeAllViews()
        if (query.trim().isBlank()) return
        val records = caseRecords.filter { matchesSearch(it, query) }
        if (records.isEmpty()) {
            container.addView(bilingualLabel("Aucun résultat", "لا توجد نتائج", 15, muted, false))
            return
        }
        container.addView(bilingualLabel("Résultats de recherche", "نتائج البحث", 17, green, true), marginParams(0, 0, 0, 8))
        records.forEach { record ->
            container.addView(LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(dp(18), dp(16), dp(18), dp(16))
                background = roundedSurface(Color.WHITE)
                elevation = dp(2).toFloat()
                addView(label("${record.title.ifBlank { "Dossier" }} · ${displayCaseNumber(record)}", 20, ink, true).apply { gravity = Gravity.CENTER })
                addView(label(displayClientName(record.client), 18, muted, true).apply { gravity = Gravity.CENTER }, marginParams(0, 8, 0, 0))
                addView(label(displayAdverseName(record), 18, ink, true).apply { gravity = Gravity.CENTER }, marginParams(0, 8, 0, 0))
                addView(label(upcomingDate(record), 17, gold, true).apply { gravity = Gravity.CENTER }, marginParams(0, 8, 0, 0))
                setOnClickListener { openCaseDetails(record) }
            }, marginParams(0, 0, 0, 8))
        }
    }

    private fun showClientDetails(client: String) {
        val records = caseRecords.filter { caseClients(it).contains(client) }
        val content = pageContent("N. Client   ${clientNumber(client)}", "رقم الزبون")
        content.addView(Button(this).apply {
            text = "Modifier / تعديل"
            textSize = 20f
            isAllCaps = false
            setTextColor(Color.WHITE)
            background = roundedSurface(bottomGreen)
            elevation = dp(2).toFloat()
            setOnClickListener { showEditClientDialog(client) }
        }, marginParams(0, 8, 0, 0))
        content.addView(readOnlyClientField(displayClientName(client), "Nom / الاسم"), marginParams(0, 10, 0, 0))
        content.addView(readOnlyClientField("", "Email / بريد إلكتروني"), marginParams(0, 10, 0, 0))
        content.addView(Button(this).apply {
            text = "Envoyer un email / إرسال بريد إلكتروني"
            textSize = 16f
            isAllCaps = false
            setTextColor(Color.WHITE)
            background = roundedSurface(bottomGreen)
            elevation = dp(2).toFloat()
            setOnClickListener {
                val intent = Intent(Intent.ACTION_SENDTO, android.net.Uri.parse("mailto:"))
                if (intent.resolveActivity(packageManager) != null) startActivity(intent)
                else toast("Aucune application email disponible / لا يوجد تطبيق بريد إلكتروني")
            }
        }, marginParams(0, 8, 0, 0))
        val clientRecord = records.firstOrNull()
        val clientIndex = clientRecord?.let { caseClients(it).indexOf(client) } ?: -1
        val clientPhone = clientRecord?.let { caseClientPhones(it, clientIndex) }.orEmpty()
        val clientDetails = clientRecord?.let { caseClientDetails(it, clientIndex) }
        content.addView(readOnlyClientField(clientPhone, "Tel / هاتف"), marginParams(0, 10, 0, 0))
        content.addView(statusInput("حالة المتهم", records.firstOrNull()?.adverseStatus?.ifBlank { "غ موقوف" } ?: "غ موقوف") { selected ->
            records.firstOrNull()?.let { updateAdverseStatus(it, selected) }
        }, marginParams(0, 8, 0, 0))
        content.addView(LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(Button(this@MainActivity).apply {
                text = "Appeler / اتصال"
                isAllCaps = false
                setTextColor(Color.WHITE)
                background = roundedSurface(bottomGreen)
                elevation = dp(2).toFloat()
                setOnClickListener {
                    pendingCallNumber = clientPhone
                    requestPermissions(arrayOf(android.Manifest.permission.CALL_PHONE), 910)
                }
            }, LinearLayout.LayoutParams(0, dp(54), 1f))
            addView(Button(this@MainActivity).apply {
                text = "Message / رسالة"
                isAllCaps = false
                setTextColor(Color.WHITE)
                background = roundedSurface(bottomGreen)
                elevation = dp(2).toFloat()
                setOnClickListener { startActivity(Intent(Intent.ACTION_SENDTO, android.net.Uri.parse("smsto:$clientPhone"))) }
            }, marginWeightParams(8, 1f))
        }, marginParams(0, 10, 0, 0))
        content.addView(readOnlyClientField(clientDetails?.let { listOf(it.first, it.second, it.third).filter { value -> value.isNotBlank() }.joinToString(" / ") }.orEmpty(), "Détails / المعلومات"), marginParams(0, 8, 0, 0))
        content.addView(readOnlyClientField(records.firstOrNull()?.address.orEmpty(), "Adresse / العنوان"), marginParams(0, 8, 0, 0))
        content.addView(bilingualLabel("Ses dossiers", "ملفاته", 17, green, true), marginParams(0, 22, 0, 8))
        records.forEach { record ->
            content.addView(LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(dp(16), dp(14), dp(16), dp(14))
                background = roundedSurface(Color.WHITE)
                elevation = dp(2).toFloat()
                addView(numberRow(record.number, record.year))
                if (record.disposed && record.indexNumber.isNotBlank()) addView(numberRow(record.indexNumber, record.indexYear.ifBlank { record.year }, isIndex = true), marginParams(0, 6, 0, 0))
                addView(label(record.title, 21, ink, true).apply { gravity = Gravity.CENTER }, marginParams(0, 8, 0, 0))
                setOnClickListener { openCaseDetails(record) }
            }, marginParams(0, 0, 0, 8))
        }
        val clientPayments = payments.mapIndexedNotNull { index, payment -> if (payment.client == client) index to payment else null }
        content.addView(bilingualLabel("Paiements du client", "دفعات الزبون", 19, green, true), marginParams(0, 22, 0, 8))
        if (clientPayments.isEmpty()) {
            content.addView(bilingualLabel("Aucun paiement enregistré", "لا توجد دفعات مسجلة", 16, muted, false))
        } else clientPayments.forEach { (paymentIndex, payment) ->
            val paidTotal = payment.paidAmounts.sum()
            val remaining = (payment.amount - paidTotal).coerceAtLeast(0)
            content.addView(LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(14), dp(12), dp(14), dp(12))
                background = roundedSurface(Color.WHITE)
                val paymentCase = records.firstOrNull { it.number == payment.caseNumber && it.year == payment.caseYear }
                addView(label(paymentCase?.title ?: "Dossier", 18, ink, true).apply { gravity = Gravity.CENTER })
                addView(label("${payment.caseNumber}/${payment.caseYear.takeLast(2)}", 17, ink, true).apply { gravity = Gravity.CENTER }, marginParams(0, 4, 0, 0))
                addView(label("${payment.amount} DA", 20, ink, true).apply { gravity = Gravity.CENTER })
                addView(label("Payé: $paidTotal DA    Reste: $remaining DA", 17, muted, false).apply { gravity = Gravity.CENTER }, marginParams(0, 5, 0, 0))
                addView(LinearLayout(this@MainActivity).apply {
                    orientation = LinearLayout.HORIZONTAL
                    addView(actionButton("Modifier / تعديل") { showEditPaymentDialog(paymentIndex) { showClientDetails(client) } }, LinearLayout.LayoutParams(0, dp(50), 1f))
                    addView(actionButton("Supprimer / حذف") { confirmDeletePaymentFromClient(paymentIndex, client) }, marginWeightParams(8, 1f))
                }, marginParams(0, 8, 0, 0))
            }, marginParams(0, 0, 0, 8))
        }
        content.addView(bilingualLabel("Note", "ملاحظة", 17, ink, true), marginParams(0, 18, 0, 6))
        content.addView(styleInput(EditText(this).apply { hint = "Ajouter une note / إضافة ملاحظة"; minLines = 4; gravity = Gravity.TOP }), LinearLayout.LayoutParams(-1, dp(130)))
        setContentView(pageWithHeader(ScrollView(this).apply { addView(content) }))
    }

    private fun confirmDeletePaymentFromClient(paymentIndex: Int, client: String) {
        AlertDialog.Builder(this)
            .setTitle("Supprimer ce paiement ? / حذف هذا الدفع؟")
            .setNegativeButton("Non / لا", null)
            .setPositiveButton("Oui / نعم") { _, _ ->
                if (paymentIndex in payments.indices) payments.removeAt(paymentIndex)
                saveLocalData()
                showClientDetails(client)
            }
            .show()
    }

    private fun updateAdverseStatus(record: CaseRecord, status: String) {
        val index = caseRecords.indexOfFirst { caseKey(it) == caseKey(record) }
        if (index >= 0) {
            caseRecords[index] = caseRecords[index].copy(adverseStatus = status)
            saveLocalData()
            showCaseDetails(caseRecords[index])
        }
    }

    private fun readOnlyClientField(value: String, hintText: String): EditText = styleInput(EditText(this).apply {
        setText(value)
        hint = hintText
        textSize = 22f
        gravity = Gravity.CENTER
        isFocusable = false
        isClickable = false
        isCursorVisible = false
        isLongClickable = false
        setTextColor(ink)
    })

    private fun showEditClientDialog(client: String) {
        val sourceRecord = caseRecords.firstOrNull { caseClients(it).contains(client) }
        val clientIndex = sourceRecord?.let { caseClients(it).indexOf(client) } ?: 0
        val sourceDetails = sourceRecord?.let { caseClientDetails(it, clientIndex) }
        val nameInput = styleInput(EditText(this).apply { setText(client); textSize = 22f; hint = "Nom / الاسم" })
        val addressInput = styleInput(EditText(this).apply { setText(sourceRecord?.address.orEmpty()); textSize = 18f; hint = "Adresse / العنوان"; gravity = Gravity.CENTER })
        val phoneValues = sourceRecord?.let { caseClientPhones(it, clientIndex) }.orEmpty().split(" / ").map { it.trim() }.filter { it.isNotBlank() }
        val phoneInput = EditText(this).apply { setText(phoneValues.firstOrNull().orEmpty()); textSize = 22f; hint = "Tel / هاتف"; gravity = Gravity.CENTER }
        val phoneInputs = mutableListOf(phoneInput)
        val phoneSection = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(styleInput(phoneInput))
            phoneValues.drop(1).forEachIndexed { index, value ->
                val extraPhone = EditText(this@MainActivity).apply { setText(value); textSize = 22f; hint = "Tel ${index + 2} / هاتف ${index + 2}"; gravity = Gravity.CENTER }
                phoneInputs.add(extraPhone)
                addView(styleInput(extraPhone), marginParams(0, 6, 0, 0))
            }
            addView(Button(this@MainActivity).apply {
                text = "+ Ajouter un numéro / إضافة رقم"
                textSize = 14f
                isAllCaps = false
                setTextColor(green)
                setBackgroundColor(Color.TRANSPARENT)
                setOnClickListener {
                    val extraPhone = EditText(this@MainActivity).apply { textSize = 22f; hint = "Tel ${phoneInputs.size + 1} / هاتف ${phoneInputs.size + 1}"; gravity = Gravity.CENTER }
                    phoneInputs.add(extraPhone)
                    addView(styleInput(extraPhone), indexOfChild(this), marginParams(0, 6, 0, 0))
                }
            }, marginParams(0, 6, 0, 0))
        }
        val clientDetails = additionalClientDetailsSection(listOf(sourceDetails?.first.orEmpty(), sourceDetails?.second.orEmpty(), sourceDetails?.third.orEmpty()))
        val form = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), 0)
            addView(bilingualLabel("Nom et prénom", "الاسم واللقب", 20, ink, true))
            addView(nameInput, marginParams(0, 8, 0, 0))
            addView(addressInput, marginParams(0, 8, 0, 0))
            addView(clientDetails.first, marginParams(0, 8, 0, 0))
            addView(bilingualLabel("Téléphone", "الهاتف", 20, ink, true), marginParams(0, 12, 0, 0))
            addView(phoneSection, marginParams(0, 8, 0, 0))
        }
        AlertDialog.Builder(this)
            .setTitle("Modifier le client / تعديل الزبون")
            .setView(form)
            .setNegativeButton("Annuler / إلغاء", null)
            .setPositiveButton("Enregistrer / حفظ") { _, _ ->
                val newName = nameInput.text.toString().trim()
                val newPhone = phoneInputs.map { it.text.toString().trim() }.filter { it.isNotBlank() }.joinToString(" / ")
                caseRecords.indices.filter { caseClients(caseRecords[it]).contains(client) }.forEach { index ->
                    val current = caseRecords[index]
                    caseRecords[index] = current.copy(
                        client = replaceClientPart(current.client, caseClients(current).indexOf(client), newName),
                        phone = replaceClientPart(current.phone, caseClients(current).indexOf(client), newPhone),
                        address = addressInput.text.toString().trim(),
                        birthday = replaceClientPart(current.birthday, caseClients(current).indexOf(client), clientDetails.second[0].text.toString().trim()),
                        father = replaceClientPart(current.father, caseClients(current).indexOf(client), clientDetails.second[1].text.toString().trim()),
                        mother = replaceClientPart(current.mother, caseClients(current).indexOf(client), clientDetails.second[2].text.toString().trim())
                    )
                }
                payments.indices.filter { payments[it].client == client }.forEach { index -> payments[index] = payments[index].copy(client = newName) }
                saveLocalData()
                showClientDetails(newName)
            }
            .show()
    }

    private fun additionalClientDetailsSection(values: List<String> = emptyList()): Pair<View, List<EditText>> {
        val fields = listOf(
            EditText(this).apply { hint = "Date de naissance / تاريخ الميلاد" },
            EditText(this).apply { hint = "Père / الأب" },
            EditText(this).apply { hint = "Mère / الأم" }
        )
        fields.forEachIndexed { index, field ->
            field.textSize = 18f
            field.gravity = Gravity.CENTER
            field.setText(values.getOrNull(index).orEmpty())
        }
        val details = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = if (values.any { it.isNotBlank() }) View.VISIBLE else View.GONE
            fields.forEach { addView(styleInput(it), marginParams(0, 6, 0, 0)) }
        }
        val section = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(Button(this@MainActivity).apply {
                text = "+ Ajouter des détails / إضافة معلومات"
                textSize = 14f
                isAllCaps = false
                setTextColor(green)
                setBackgroundColor(Color.TRANSPARENT)
                setOnClickListener { details.visibility = if (details.visibility == View.VISIBLE) View.GONE else View.VISIBLE }
            }, LinearLayout.LayoutParams(-1, dp(48)))
            addView(details)
        }
        return section to fields
    }

    private fun clientNumber(client: String): String {
        val clients = caseRecords.flatMap { caseClients(it) }.distinct()
        return "%03d".format((clients.indexOf(client) + 1).coerceAtLeast(1))
    }

    private fun pageContent(french: String, arabic: String): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(20), dp(24), dp(20), dp(24))
        setBackgroundColor(paper)
        addView(bilingualLabel(french, arabic, 26, ink, true), marginParams(0, 0, 0, 24))
    }

    private fun centeredBilingualLabel(french: String, arabic: String, size: Int, color: Int, bold: Boolean): TextView = label("$french\n$arabic", size, color, bold).apply {
        gravity = Gravity.CENTER
        textDirection = View.TEXT_DIRECTION_LTR
        setTextIsSelectable(false)
    }

    private fun renderCaseColumn(container: LinearLayout, archived: Boolean, query: String) {
        container.removeAllViews()
        val records = caseRecords.filter { it.disposed == archived && matchesSearch(it, query) }
        if (records.isEmpty()) container.addView(bilingualLabel("Aucun dossier", "لا توجد ملفات", 15, muted, false))
        records.forEach { record ->
            container.addView(LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(16), dp(14), dp(16), dp(14))
                background = roundedSurface(Color.WHITE)
                elevation = dp(2).toFloat()
                addView(numberRow(record.number, record.year))
                if (record.disposed && record.indexNumber.isNotBlank()) addView(numberRow(record.indexNumber, record.indexYear.ifBlank { record.year }, isIndex = true))
                listOf(displayClientName(record.client), displayAdverseName(record), record.title)
                    .filter { it.isNotBlank() }
                    .forEach { value -> addView(label(value, 19, ink, true).apply { gravity = Gravity.CENTER }, marginParams(0, 8, 0, 0)) }
                setOnClickListener { openCaseDetails(record) }
            }, marginParams(0, 0, 0, 10))
        }
    }

    private fun caseColumn(archived: Boolean): View = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        renderCaseColumn(this, archived, "")
    }

    private fun numberRow(number: String, year: String, indexNumber: String = "", indexYear: String = "", isIndex: Boolean = false): View = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER
        addView(label(if (isIndex) "Répertoire N." else "Affaire N.", 16, green, true), LinearLayout.LayoutParams(0, -2, 1f))
        val shownYear = indexYear.ifBlank { year }
        addView(label("${indexNumber.ifBlank { number }}/${shownYear.trim().takeLast(2)}", 22, green, true).apply { gravity = Gravity.CENTER }, LinearLayout.LayoutParams(0, -2, 1f))
        addView(label(if (isIndex) "فهرس رقم" else "قضية رقم", 16, green, true).apply { textDirection = View.TEXT_DIRECTION_RTL; gravity = Gravity.RIGHT }, LinearLayout.LayoutParams(0, -2, 1f))
    }

    private fun uploadRow(french: String, arabic: String, actionFrench: String, actionArabic: String, requestCode: Int): View = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(14), dp(12), dp(8), dp(12))
        setBackgroundColor(Color.WHITE)
        addView(bilingualLabel(french, arabic, 16, ink, true))
        addView(Button(this@MainActivity).apply {
            text = "$actionFrench\n$actionArabic"
            textSize = 13f
            isAllCaps = false
            setTextColor(green)
            setBackgroundColor(Color.TRANSPARENT)
            setCompoundDrawablesWithIntrinsicBounds(0, 0, android.R.drawable.ic_menu_gallery, 0)
            setOnClickListener {
                startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                    type = "image/*"
                    addCategory(Intent.CATEGORY_OPENABLE)
                }, requestCode)
            }
        }, LinearLayout.LayoutParams(-1, dp(54)))
    }

    private fun showCaseDetails(record: CaseRecord) {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(paper)
        }
        if (record.disposed) {
            root.addView(closedCaseContent(record), LinearLayout.LayoutParams(-1, 0, 1f))
            root.addView(Button(this).apply {
                text = "Restaurer    استرجاع الملف"
                textSize = 16f
                isAllCaps = false
                setTextColor(Color.WHITE)
                background = roundedSurface(bottomGreen)
                elevation = dp(2).toFloat()
                setOnClickListener {
                    val index = caseRecords.indexOfFirst { it.number == record.number && it.year == record.year }
                    caseUpdates[caseKey(record)]?.removeAll { it.status.startsWith("Délibération") }
                    if (index >= 0) caseRecords[index] = record.copy(disposed = false)
                    saveLocalData()
                    currentCases = caseRecords.count { !it.disposed }
                    archivedCases = caseRecords.count { it.disposed }
                    showDashboard()
                }
            }, LinearLayout.LayoutParams(-1, dp(66)).apply { setMargins(dp(20), dp(12), dp(20), dp(8)) })
            root.addView(deleteCaseButton(record), LinearLayout.LayoutParams(-1, dp(58)).apply { setMargins(dp(20), dp(0), dp(20), dp(24)) })
            setContentView(root)
            return
        }
        root.addView(Button(this).apply {
            text = "Modifier    تعديل"
            textSize = 16f
            isAllCaps = false
            setTextColor(Color.WHITE)
            background = roundedSurface(bottomGreen)
            elevation = dp(2).toFloat()
            setOnClickListener { showEditCase(record) }
        }, LinearLayout.LayoutParams(-1, dp(66)).apply { setMargins(dp(20), dp(18), dp(20), dp(8)) })
        val tabContainer = TabSwipeLayout(this)
        val names = listOf("Infos" to "معلومات", "Mise A Jour" to "التحديثات", "Notes" to "ملاحظات")
        var selectedTab = selectedCaseTab
        val updateButton = actionButton("Mettre à jour    تحديث") { showUpdateDialog(record) }
        val reminderStatus = bilingualLabel("Rappel: ${caseReminders[caseKey(record)]?.let { if (it.enabled) "Activé · ${it.leadTime}" else "Désactivé" } ?: "Désactivé"}", "التذكير: ${caseReminders[caseKey(record)]?.let { if (it.enabled) "مفعل · ${it.leadTime}" else "غير مفعل" } ?: "غير مفعل"}", 15, ink, false)
        fun refreshFixedActions() {
            updateButton.visibility = if (selectedTab == 1) View.VISIBLE else View.GONE
            reminderStatus.visibility = if (selectedTab == 0) View.VISIBLE else View.GONE
        }
        lateinit var tabButtons: List<Button>
        val panel = FrameLayout(this)
        tabButtons = names.mapIndexed { index, name ->
            Button(this).apply {
                text = "${name.first}\n${name.second}"
                textSize = 12f
                isAllCaps = false
                tabButtonStyle(index == selectedTab)
                elevation = dp(2).toFloat()
                setOnClickListener { selectedTab = index; selectedCaseTab = index; refreshFixedActions(); refreshCaseTab(panel, record, selectedTab, tabButtons) }
            }
        }
        tabButtons.forEachIndexed { index, button ->
            tabContainer.addView(button, if (index == 0) LinearLayout.LayoutParams(0, dp(54), 1f) else marginWeightParams(8, 1f).apply { height = dp(54) })
        }
        tabContainer.selectedIndex = selectedTab
        tabContainer.setOnSwipeListener { target ->
            selectedTab = target
            selectedCaseTab = target
            refreshFixedActions()
            refreshCaseTab(panel, record, target, tabButtons)
        }
        root.addView(tabContainer)
        refreshCaseTab(panel, record, selectedTab, tabButtons)
        refreshFixedActions()
        root.addView(panel, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(reminderStatus, LinearLayout.LayoutParams(-1, dp(42)).apply { setMargins(dp(20), 0, dp(20), dp(4)) })
        root.addView(updateButton, LinearLayout.LayoutParams(-1, dp(60)).apply { setMargins(dp(20), 0, dp(20), dp(8)) })
        if (!record.disposed) {
            root.addView(Button(this).apply {
                text = "Archiver    غلق الملف"
                textSize = 15f
                isAllCaps = false
                setTextColor(Color.WHITE)
                background = roundedSurface(bottomGreen)
                elevation = dp(2).toFloat()
                setOnClickListener { confirmArchiveCase(record) }
            }, LinearLayout.LayoutParams(-1, dp(58)).apply { setMargins(dp(20), dp(12), dp(20), dp(8)) })
            root.addView(deleteCaseButton(record), LinearLayout.LayoutParams(-1, dp(58)).apply { setMargins(dp(20), dp(0), dp(20), dp(24)) })
        }
        setContentView(root)
    }

    private fun deleteCaseButton(record: CaseRecord): View = Button(this).apply {
        text = "Supprimer / حذف"
        textSize = 15f
        isAllCaps = false
        setTextColor(Color.WHITE)
        background = roundedSurface(Color.rgb(183, 55, 55))
        elevation = dp(2).toFloat()
        setOnClickListener { confirmDeleteCase(record) }
    }

    private fun showBotArticleSearch(record: CaseRecord) {
        localLawBot.indexAsync {
            runOnUiThread {
                val query = EditText(this).apply { hint = "المادة 300 أو كلمات البحث"; setText(record.articleText.ifBlank { record.title }); minLines = 1 }
                AlertDialog.Builder(this).setTitle("بحث في القانون / البحث في القانون").setView(query)
                    .setPositiveButton("بحث / بحث") { _, _ ->
                        val searchText = query.text.toString()
                        Thread {
                            val exact = localLawBot.suggestArticleNumber(record.type, searchText)
                            val results = if (exact.isNotEmpty()) exact else localLawBot.suggest(record.type, searchText)
                            runOnUiThread { showArticleChoices(record, results) }
                        }.start()
                    }.setNegativeButton("إلغاء", null).show()
            }
        }
    }

    private fun showArticleChoices(record: CaseRecord, results: List<LocalLawBot.Article>) {
        val choices = results.map { it.text.lineSequence().firstOrNull().orEmpty().take(140) }.toTypedArray()
        AlertDialog.Builder(this).setTitle("Choisir une matière / اختر مادة")
            .setMultiChoiceItems(choices, null) { _, which, checked ->
                if (checked) pinnedArticles.getOrPut(caseKey(record)) { mutableListOf() }.add(0, PinnedArticle(results[which].text, results[which].source))
                else pinnedArticles[caseKey(record)]?.removeAll { it.text == results[which].text }
            }
            .setPositiveButton("Enregistrer / حفظ") { _, _ -> saveLocalData(); showCaseDetails(record) }
            .setNegativeButton("Annuler / إلغاء", null).show()
    }

    private fun pinnedArticleCards(record: CaseRecord, compact: Boolean = false): View = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        pinnedArticles[caseKey(record)].orEmpty().forEach { article ->
            val firstLine = article.text.lineSequence().firstOrNull().orEmpty().take(120)
            addView(actionButton(if (compact) firstLine else "المادة\n$firstLine") {
                showArticlePreview(article.text, article.source)
            }, marginParams(0, 0, 0, 6))
        }
    }

    private fun showArticlePreview(text: String, source: String) {
        val viewer = WebView(this).apply {
            settings.javaScriptEnabled = false
            loadDataWithBaseURL(null, "<html><body dir='rtl'><h3>${android.text.TextUtils.htmlEncode(source)}</h3><p>${android.text.TextUtils.htmlEncode(text).replace("\\n", "<br>")}</p></body></html>", "text/html", "UTF-8", null)
        }
        AlertDialog.Builder(this).setTitle("المادة / Article").setView(viewer)
            .setPositiveButton("المصدر / Source") { _, _ -> openLawDocument(LawDocument(source.substringAfterLast('/'), "asset://$source")) }
            .setNegativeButton("إغلاق", null).show()
    }

    private fun confirmArchiveCase(record: CaseRecord) {
        val dialog = AlertDialog.Builder(this)
            .setTitle("Archiver ce dossier ? / هل تريد غلق هذا الملف؟")
            .setMessage(record.title.ifBlank { "Dossier ${record.number}" })
            .setNegativeButton("Non / لا", null)
            .setPositiveButton("Oui / نعم") { _, _ -> showCloseCaseDialog(record) }
            .create()
        dialog.setOnShowListener { dialog.window?.setBackgroundDrawable(roundedSurface(popupGreen)) }
        dialog.show()
    }

    private fun confirmDeleteCase(record: CaseRecord) {
        val dialog = AlertDialog.Builder(this)
            .setTitle("Supprimer ce dossier ? / هل تريد حذف هذا الملف؟")
            .setMessage(record.title.ifBlank { "Dossier ${record.number}" })
            .setNegativeButton("Non / لا", null)
            .setPositiveButton("Oui / نعم") { _, _ ->
                caseRecords.removeAll { it.number == record.number && it.year == record.year }
                caseUpdates.remove(caseKey(record))
                caseReminders.remove(caseKey(record))
                saveLocalData()
                refreshCounts()
                showDashboard()
            }
            .create()
        dialog.setOnShowListener { dialog.window?.setBackgroundDrawable(roundedSurface(popupGreen)) }
        dialog.show()
    }

    private fun closedCaseContent(record: CaseRecord): View = ScrollView(this).apply {
        val content = LinearLayout(this@MainActivity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(10), dp(20), dp(20))
            addView(bilingualLabel("Mise A Jour", "التحديثات", 18, ink, true))
            val updates = caseUpdates[caseKey(record)].orEmpty()
            updates.filterNot { it.status.startsWith("Délibération") }.forEach { update ->
                addView(label(update.status, 20, ink, true).apply { gravity = Gravity.CENTER }, marginParams(0, 14, 0, 0))
                addView(label(update.date, 18, muted, true).apply { gravity = Gravity.CENTER }, marginParams(0, 4, 0, 0))
                addView(label("${update.reason}    السبب", 16, muted, false).apply { gravity = Gravity.CENTER }, marginParams(0, 4, 0, 0))
            }
            addView(bilingualLabel("Délibération", "مداولة", 18, green, true), marginParams(0, 22, 0, 0))
            updates.lastOrNull { it.status.startsWith("Délibération") }?.let { deliberation ->
                addView(label(deliberation.reason, 18, ink, true).apply { gravity = Gravity.CENTER }, marginParams(0, 10, 0, 0))
                addView(label(deliberation.date, 16, muted, true).apply { gravity = Gravity.CENTER }, marginParams(0, 4, 0, 0))
                addView(Button(this@MainActivity).apply {
                    text = "Modifier / تعديل"
                    textSize = 14f
                    isAllCaps = false
                    setTextColor(Color.WHITE)
                    background = roundedSurface(bottomGreen)
                    setOnClickListener { showEditDeliberationDialog(record, deliberation) }
                }, marginParams(0, 12, 0, 0))
            }
                val casePayments = payments.mapIndexedNotNull { index, payment ->
                if (caseClients(record).contains(payment.client) && payment.caseNumber == record.number && payment.caseYear == record.year) index to payment else null
            }
            addView(bilingualLabel("Paiement du dossier", "دفعة الملف", 18, green, true), marginParams(0, 22, 0, 0))
            if (casePayments.isEmpty()) {
                addView(bilingualLabel("Aucun paiement enregistré", "لا توجد دفعات مسجلة", 16, muted, false), marginParams(0, 8, 0, 0))
            } else casePayments.forEach { (paymentIndex, payment) ->
                val paidTotal = payment.paidAmounts.sum()
                val remaining = (payment.amount - paidTotal).coerceAtLeast(0)
                addView(LinearLayout(this@MainActivity).apply {
                    orientation = LinearLayout.VERTICAL
                    setPadding(dp(14), dp(12), dp(14), dp(12))
                    background = roundedSurface(Color.WHITE)
                    addView(label("Montant: ${payment.amount} DA", 18, ink, true).apply { gravity = Gravity.CENTER })
                    addView(label("Payé: $paidTotal DA    Reste: $remaining DA", 17, muted, false).apply { gravity = Gravity.CENTER }, marginParams(0, 5, 0, 0))
                    addView(LinearLayout(this@MainActivity).apply {
                        orientation = LinearLayout.HORIZONTAL
                        addView(actionButton("Modifier / تعديل") { showEditPaymentDialog(paymentIndex) { showCaseDetails(record) } }, LinearLayout.LayoutParams(0, dp(50), 1f))
                        addView(actionButton("Supprimer / حذف") { confirmDeletePaymentFromCase(paymentIndex, record) }, marginWeightParams(8, 1f))
                    }, marginParams(0, 8, 0, 0))
                }, marginParams(0, 8, 0, 0))
            }
            caseAttachments[caseKey(record)].orEmpty().forEach { attachment ->
                addView(caseAttachmentView(attachment), marginParams(0, 10, 0, 0))
            }
        }
        addView(content)
    }

    private fun confirmDeletePaymentFromCase(paymentIndex: Int, record: CaseRecord) {
        AlertDialog.Builder(this)
            .setTitle("Supprimer ce paiement ? / حذف هذا الدفع؟")
            .setNegativeButton("Non / لا", null)
            .setPositiveButton("Oui / نعم") { _, _ ->
                if (paymentIndex in payments.indices) payments.removeAt(paymentIndex)
                saveLocalData()
                showCaseDetails(record)
            }
            .show()
    }

    private fun showEditDeliberationDialog(record: CaseRecord, deliberation: CaseUpdate) {
        val caseNumber = styleInput(EditText(this).apply { setText(record.number); hint = "N. dossier / رقم الملف"; inputType = InputType.TYPE_CLASS_NUMBER })
        val caseYear = styleInput(EditText(this).apply { setText(record.year); hint = "Année / السنة"; inputType = InputType.TYPE_CLASS_NUMBER })
        val repertoireNumber = styleInput(EditText(this).apply { setText(record.indexNumber); hint = "Répertoire N. / رقم الفهرس"; inputType = InputType.TYPE_CLASS_NUMBER })
        val repertoireYear = styleInput(EditText(this).apply { setText(record.indexYear.ifBlank { record.year }); hint = "Année répertoire / سنة الفهرس"; inputType = InputType.TYPE_CLASS_NUMBER })
        val date = styleInput(EditText(this).apply { setText(deliberation.date); hint = "Date / التاريخ"; isFocusable = false; setOnClickListener {
            val now = java.util.Calendar.getInstance()
            DatePickerDialog(this@MainActivity, { _, year, month, day -> setText("%02d/%02d/%04d".format(day, month + 1, year)) }, now.get(java.util.Calendar.YEAR), now.get(java.util.Calendar.MONTH), now.get(java.util.Calendar.DAY_OF_MONTH)).show()
        } })
        val reason = styleInput(EditText(this).apply { setText(deliberation.reason); hint = "Texte de délibération / نص المداولة"; minLines = 3; gravity = Gravity.TOP })
        val form = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), 0)
            listOf(caseNumber, caseYear, repertoireNumber, repertoireYear, date, reason).forEach { addView(it, marginParams(0, 7, 0, 0)) }
        }
        AlertDialog.Builder(this)
            .setTitle("Modifier / تعديل")
            .setView(ScrollView(this).apply { addView(form) })
            .setNegativeButton("Annuler / إلغاء", null)
            .setPositiveButton("Enregistrer / حفظ") { _, _ ->
                val recordIndex = caseRecords.indexOfFirst { it.number == record.number && it.year == record.year }
                val updatedRecord = record.copy(number = caseNumber.text.toString().trim(), year = caseYear.text.toString().trim(), indexNumber = repertoireNumber.text.toString().trim(), indexYear = repertoireYear.text.toString().trim())
                if (recordIndex >= 0) caseRecords[recordIndex] = updatedRecord
                val updates = caseUpdates.remove(caseKey(record)).orEmpty().toMutableList()
                val updateIndex = updates.indexOfLast { it.status.startsWith("Délibération") }
                if (updateIndex >= 0) updates[updateIndex] = updates[updateIndex].copy(date = date.text.toString(), reason = reason.text.toString())
                caseUpdates[caseKey(updatedRecord)] = updates
                saveLocalData()
                showCaseDetails(caseRecords.getOrElse(recordIndex) { record })
            }
            .show()
    }

    private fun showCloseCaseDialog(record: CaseRecord) {
        val note = styleInput(EditText(this).apply { hint = "Raison / السبب"; minLines = 4; gravity = Gravity.TOP })
        val indexNumber = EditText(this).apply { hint = "الفهرس / Index"; inputType = InputType.TYPE_CLASS_NUMBER; setText(record.indexNumber) }
        val indexYear = EditText(this).apply { hint = "Année / السنة"; inputType = InputType.TYPE_CLASS_NUMBER; setText(record.indexYear.ifBlank { record.year }) }
        val date = TextView(this).apply { text = todayDisplay(); textSize = 16f; setTextColor(Color.BLACK); gravity = Gravity.CENTER; setPadding(0, dp(12), 0, dp(12)) }
        val form = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), 0)
            addView(caseTitleRow(indexNumber, indexYear))
            addView(note)
            addView(Button(this@MainActivity).apply {
                text = "Date / التاريخ"
                setTextColor(Color.WHITE)
                setBackgroundColor(bottomGreen)
                setOnClickListener {
                    val now = java.util.Calendar.getInstance()
                    DatePickerDialog(this@MainActivity, { _, year, month, day -> date.text = "%02d/%02d/%04d".format(day, month + 1, year) }, now.get(java.util.Calendar.YEAR), now.get(java.util.Calendar.MONTH), now.get(java.util.Calendar.DAY_OF_MONTH)).show()
                }
            })
            addView(date)
        }
        AlertDialog.Builder(this).setTitle("Clôturer le dossier / غلق الملف").setView(form)
            .setNegativeButton("Annuler / إلغاء", null)
            .setPositiveButton("Enregistrer / حفظ") { _, _ ->
                val updates = caseUpdates.getOrPut(caseKey(record)) { mutableListOf() }
                updates.removeAll { it.status.startsWith("Délibération") }
                updates.add(CaseUpdate(date.text.toString(), "Délibération / مداولة", note.text.toString()))
                val index = caseRecords.indexOfFirst { it.number == record.number && it.year == record.year }
                if (index >= 0) caseRecords[index] = record.copy(disposed = true, indexNumber = indexNumber.text.toString().trim(), indexYear = indexYear.text.toString().trim())
                saveLocalData()
                showCaseDetails(caseRecords[index])
            }.show()
    }

    private fun pageWithHeader(content: View): FrameLayout {
        val root = SwipeFrameLayout(this)
        root.setOnDrawerSwipeListener { shouldOpen -> if (shouldOpen) showMenu(root) else closeActiveDrawer?.invoke() }
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(paper)
            addView(header(root), LinearLayout.LayoutParams(-1, -2))
            addView(content, LinearLayout.LayoutParams(-1, 0, 1f))
        }
        root.addView(page, FrameLayout.LayoutParams(-1, -1))
        return root
    }

    private fun todayDisplay(): String = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.US).format(java.util.Date())

    private fun showEditCase(record: CaseRecord) {
        val clientInputs = mutableListOf<EditText>()
        val clientPhoneInputs = mutableListOf<MutableList<EditText>>()
        val clientsContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        fun addClientInput(initialName: String = "", initialPhones: List<String> = emptyList()) {
            val client = EditText(this).apply { hint = "Client / الزبون"; setText(initialName) }
            val phone = EditText(this).apply { hint = "Tel / هاتف"; setText(initialPhones.firstOrNull().orEmpty()) }
            val phoneInputs = mutableListOf(phone)
            clientInputs.add(client)
            clientPhoneInputs.add(phoneInputs)
            clientsContainer.addView(styleInput(client), marginParams(0, 7, 0, 0))
            clientsContainer.addView(styleInput(phone), marginParams(0, 7, 0, 0))
            initialPhones.drop(1).forEach { value ->
                val extraPhone = EditText(this@MainActivity).apply { hint = "Tel ${phoneInputs.size + 1} / هاتف ${phoneInputs.size + 1}"; setText(value) }
                phoneInputs.add(extraPhone)
                clientsContainer.addView(styleInput(extraPhone), marginParams(0, 7, 0, 0))
            }
            clientsContainer.addView(Button(this@MainActivity).apply {
                text = "+ Ajouter un numéro / إضافة رقم"
                isAllCaps = false
                setTextColor(green)
                setBackgroundColor(Color.TRANSPARENT)
                setOnClickListener {
                    val extraPhone = EditText(this@MainActivity).apply { hint = "Tel ${phoneInputs.size + 1} / هاتف ${phoneInputs.size + 1}" }
                    phoneInputs.add(extraPhone)
                    clientsContainer.addView(styleInput(extraPhone), clientsContainer.indexOfChild(this), marginParams(0, 7, 0, 0))
                }
            }, marginParams(0, 4, 0, 0))
        }
        val storedClients = caseClients(record).ifEmpty { listOf("") }
        storedClients.forEachIndexed { index, name -> addClientInput(name, caseClientPhones(record, index).split(" / ").filter { it.isNotBlank() }) }
        val addClientButton = Button(this).apply {
            text = "+ Ajouter un client / إضافة زبون"
            isAllCaps = false
            setTextColor(green)
            setBackgroundColor(Color.TRANSPARENT)
            setOnClickListener { addClientInput() }
        }
        val title = EditText(this).apply { hint = "Titre / عنوان القضية"; setText(record.title) }
        val article = AutoCompleteTextView(this).apply {
            hint = "N° ou texte de l'article / رقم أو نص المادة"
            setText(record.articleText)
            textSize = 15f
            threshold = 2
            setSingleLine(false)
            background = roundedSurface(inputGreen)
            setPadding(dp(12), dp(4), dp(12), dp(4))
            addTextChangedListener(simpleTextWatcher {
                val suggestions = previousArticleSuggestions(text.toString())
                setAdapter(ArrayAdapter(this@MainActivity, android.R.layout.simple_dropdown_item_1line, suggestions))
                if (suggestions.isNotEmpty()) showDropDown()
            })
        }
        val adverseFirstInputs = mutableListOf<EditText>()
        val adverseLastInputs = mutableListOf<EditText>()
        val adverseContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        fun addAdverseInput(initialFirst: String = "", initialLast: String = "") {
            val adverseFirst = EditText(this).apply { hint = "Prénom adverse / اسم الخصم"; setText(initialFirst) }
            val adverseLast = EditText(this).apply { hint = "Nom adverse / لقب الخصم"; setText(initialLast) }
            adverseFirstInputs.add(adverseFirst)
            adverseLastInputs.add(adverseLast)
            adverseContainer.addView(styleInput(adverseFirst), marginParams(0, 7, 0, 0))
            adverseContainer.addView(styleInput(adverseLast), marginParams(0, 7, 0, 0))
        }
        val adverseNames = record.adverse.split(" || ").filter { it.isNotBlank() }.ifEmpty { listOf("") }
        adverseNames.forEachIndexed { index, name ->
            val fallback = splitClientName(name)
            addAdverseInput(record.adverseFirst.split(" || ").getOrNull(index) ?: fallback.first, record.adverseLast.split(" || ").getOrNull(index) ?: fallback.second)
        }
        val addAdverseButton = Button(this).apply {
            text = "+ Ajouter Adverse / إضافة خصم"
            isAllCaps = false
            setTextColor(green)
            setBackgroundColor(Color.TRANSPARENT)
            setOnClickListener { addAdverseInput() }
        }
        var selectedAdverseStatus = record.adverseStatus.ifBlank { "غ موقوف" }
        val adverseStatus = statusInput("حالة المتهم", selectedAdverseStatus) { selectedAdverseStatus = it }
        val jurisdictionOptions = jurisdictionChoices
        val jurisdiction = dropdownField("Juridiction", "الجهة", jurisdictionOptions) { }
        (jurisdiction as LinearLayout).getChildAt(1).let { it as AutoCompleteTextView }.setText(record.jurisdiction, false)
        var selectedWilaya = record.wilaya
        val wilayaField = dropdownField("Wilaya", "ولاية", algeriaWilayas) { position -> selectedWilaya = algeriaWilayas[position] }
        val daira = EditText(this).apply { hint = "Daira / دائرة"; setText(record.daira) }
        val commune = EditText(this).apply { hint = "Commune / بلدية"; setText(record.commune) }
        val typeOptions = caseTypeChoices
        val type = dropdownField("Type", "النوع", typeOptions) { }
        (type as LinearLayout).getChildAt(1).let { it as AutoCompleteTextView }.setText(record.type, false)
        val form = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), 0)
            addView(clientsContainer)
            addView(addClientButton, marginParams(0, 4, 0, 0))
            addView(styleInput(title), marginParams(0, 7, 0, 0))
            addView(labeledInput("Article de loi", "نص المادة", article), marginParams(0, 7, 0, 0))
            addView(adverseContainer, marginParams(0, 7, 0, 0))
            addView(addAdverseButton, marginParams(0, 4, 0, 0))
            addView(adverseStatus, marginParams(0, 4, 0, 0))
            addView(jurisdiction, marginParams(0, 7, 0, 0))
            addView(type, marginParams(0, 7, 0, 0))
            addView(wilayaField, marginParams(0, 7, 0, 0))
            listOf(daira, commune).forEach { addView(styleInput(it), marginParams(0, 7, 0, 0)) }
        }
        AlertDialog.Builder(this)
            .setTitle("Modifier    تعديل")
            .setView(ScrollView(this).apply { addView(form) })
            .setNegativeButton("إلغاء", null)
            .setPositiveButton("Enregistrer / حفظ") { _, _ ->
                val index = caseRecords.indexOfFirst { it.number == record.number && it.year == record.year }
                if (index >= 0) {
                    val clients = clientInputs.map { it.text.toString().trim() }.filter { it.isNotBlank() }
                    val phones = clientPhoneInputs.map { inputs -> inputs.map { it.text.toString().trim() }.filter { it.isNotBlank() }.joinToString(" / ") }.joinToString(" || ")
                    val adverseFirstNames = adverseFirstInputs.map { it.text.toString().trim() }
                    val adverseLastNames = adverseLastInputs.map { it.text.toString().trim() }
                    val adverseNames = adverseFirstNames.indices.map { partyIndex -> "${adverseFirstNames[partyIndex]} ${adverseLastNames[partyIndex]}".trim() }.filter { it.isNotBlank() }
                    val selectedJurisdiction = (jurisdiction as LinearLayout).getChildAt(1) as AutoCompleteTextView
                    val selectedType = (type as LinearLayout).getChildAt(1) as AutoCompleteTextView
                    caseRecords[index] = record.copy(title = title.text.toString(), articleText = article.text.toString().trim(), client = clients.joinToString(" || "), phone = phones, adverse = adverseNames.joinToString(" || "), adverseFirst = adverseFirstNames.filter { it.isNotBlank() }.joinToString(" || "), adverseLast = adverseLastNames.filter { it.isNotBlank() }.joinToString(" || "), adverseStatus = selectedAdverseStatus, jurisdiction = selectedJurisdiction.text.toString(), type = selectedType.text.toString(), wilaya = selectedWilaya, daira = daira.text.toString().trim(), commune = commune.text.toString().trim())
                    saveLocalData()
                    showCaseDetails(caseRecords[index])
                }
            }
            .show()
    }

    private fun refreshCaseTab(panel: FrameLayout, record: CaseRecord, selected: Int, buttons: List<Button>) {
        panel.removeAllViews()
        buttons.forEachIndexed { index, button ->
            button.tabButtonStyle(index == selected)
            button.alpha = 1f
        }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(20), dp(20), dp(20))
        }
        when (selected) {
            0 -> {
                val infoLines = mutableListOf(
                    Triple("Affaire N.", "قضية رقم", "${record.number}/${record.year.trim().takeLast(2)}"),
                    Triple("Titre", "العنوان", record.title),
                    Triple("Article de loi", "نص المادة", record.articleText),
                    Triple("Client", "الزبون", displayClientName(record.client)),
                    Triple("Statut", "حالة المتهم", record.adverseStatus.ifBlank { "غ موقوف" }),
                    Triple("Tel", "هاتف", record.phone),
                    Triple("Partie adverse", "الخصم", displayAdverseName(record)),
                    Triple("Juridiction", "الجهة", record.jurisdiction),
                    Triple("Type", "النوع", record.type),
                    Triple("Wilaya", "ولاية", record.wilaya),
                    Triple("Daira", "دائرة", record.daira),
                    Triple("Commune", "بلدية", record.commune)
                )
                if (record.disposed && record.indexNumber.isNotBlank()) infoLines.add(1, Triple("Répertoire N.", "فهرس رقم", "${record.indexNumber}/${record.indexYear.ifBlank { record.year }.trim().takeLast(2)}"))
                infoLines.filter { it.third.isNotBlank() || it.first == "Article de loi" }.forEachIndexed { index, line ->
                    val valueView = if (line.first == "Article de loi") actionButton("بحث في القانون / Rechercher dans les lois") {
                        showTransientMessage("Cette fonction sera bientôt disponible", "هذه الوظيفة ستكون متاحة قريبا")
                    } else if (line.first == "Client") LinearLayout(this@MainActivity).apply {
                        orientation = LinearLayout.VERTICAL
                        caseClients(record).forEachIndexed { clientIndex, client ->
                            addView(clientDetailsButton(client), marginParams(0, if (clientIndex == 0) 0 else 6, 0, 0))
                        }
                        if (caseClients(record).size > 1) addView(actionButton("Supprimer le 2e client / حذف الزبون الثاني") { confirmDeleteSecondClient(record) }, marginParams(0, 8, 0, 0))
                    } else if (line.first == "Statut") statusInput(line.second, line.third) { selected -> updateAdverseStatus(record, selected) }
                    else centeredInfo(line.first, line.second, line.third)
                    content.addView(valueView, marginParams(0, 0, 0, 18))
                }
                if (pinnedArticles[caseKey(record)].orEmpty().isNotEmpty()) {
                    content.addView(bilingualLabel("Articles épinglés", "المواد المثبتة", 17, green, true), marginParams(0, 0, 0, 8))
                    content.addView(pinnedArticleCards(record, true), marginParams(0, 0, 0, 12))
                }
            }
            1 -> {
                content.addView(bilingualLabel("Audiences et ajournements", "الجلسات والتأجيلات", 16, ink, true))
                content.addView(bilingualLabel("${record.hearingDate.ifBlank { "Aucune date" }}", "${record.hearingDate.ifBlank { "لا يوجد تاريخ" }}", 15, muted, false), marginParams(0, 12, 0, 0))
                val visibleUpdates = caseUpdates[caseKey(record)].orEmpty().mapIndexedNotNull { index, update ->
                    if (!record.disposed && update.status.startsWith("Délibération")) null else index to update
                }
                visibleUpdates.forEach { (index, update) ->
                    val updateBlock = LinearLayout(this).apply {
                        orientation = LinearLayout.VERTICAL
                        gravity = Gravity.CENTER_HORIZONTAL
                        setPadding(dp(12), dp(12), dp(12), dp(12))
                        addView(label(update.status, 22, ink, true).apply { gravity = Gravity.CENTER })
                        addView(label(update.date, 20, muted, true).apply { gravity = Gravity.CENTER }, marginParams(0, 5, 0, 0))
                        addView(LinearLayout(this@MainActivity).apply {
                            addView(label("Raison", 16, muted, false), LinearLayout.LayoutParams(0, -2, 1f))
                            addView(label(update.reason, 18, ink, true).apply { gravity = Gravity.CENTER }, LinearLayout.LayoutParams(0, -2, 2f))
                            addView(label("السبب", 16, muted, false).apply { textDirection = View.TEXT_DIRECTION_RTL; gravity = Gravity.RIGHT }, LinearLayout.LayoutParams(0, -2, 1f))
                        }, LinearLayout.LayoutParams(-1, -2))
                    }
                    updateBlock.setOnClickListener { showUpdateActions(record, index) }
                    content.addView(updateBlock, marginParams(0, 12, 0, 4))
                    content.addView(bilingualLabel("Client: ${displayClientName(record.client)} · Juridiction: ${record.jurisdiction}", "الزبون: ${displayClientName(record.client)} · الجهة: ${record.jurisdiction}", 14, muted, false), marginParams(0, 0, 0, 2))
                }
            }
            2 -> {
                if (pinnedArticles[caseKey(record)].orEmpty().isNotEmpty()) {
                    content.addView(bilingualLabel("Articles épinglés", "المواد المثبتة", 17, green, true), marginParams(0, 0, 0, 8))
                    content.addView(pinnedArticleCards(record), marginParams(0, 0, 0, 12))
                }
                content.addView(EditText(this).apply {
                    hint = "Écrire une note / اكتب ملاحظة"
                    gravity = Gravity.TOP
                    minLines = 7
                    isFocusable = false
                    isClickable = false
                    isCursorVisible = false
                    isLongClickable = false
                    setTextColor(ink)
                    background = roundedSurface(inputGreen)
                    setPadding(dp(12), dp(10), dp(12), dp(10))
                }, LinearLayout.LayoutParams(-1, dp(180)))
                caseAttachments[caseKey(record)].orEmpty().forEach { attachment ->
                    content.addView(caseAttachmentView(attachment), marginParams(0, 10, 0, 0))
                }
                if (!record.disposed) content.addView(Button(this).apply {
                    text = "Ajouter un fichier    إضافة ملف"
                    textSize = 16f
                    isAllCaps = false
                    setTextColor(Color.WHITE)
                    background = roundedSurface(bottomGreen)
                    elevation = dp(2).toFloat()
                    setCompoundDrawablesWithIntrinsicBounds(android.R.drawable.ic_menu_upload, 0, 0, 0)
                    setOnClickListener { startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).apply { type = "*/*"; putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("application/pdf", "application/msword", "application/vnd.openxmlformats-officedocument.wordprocessingml.document", "image/*", "video/*")); addCategory(Intent.CATEGORY_OPENABLE) }, 801) }
                }, LinearLayout.LayoutParams(-1, dp(66)).apply { setMargins(0, dp(14), 0, 0) })
            }
        }
        panel.addView(ScrollView(this).apply { addView(content) }, FrameLayout.LayoutParams(-1, -1))
    }

    private fun caseAttachmentView(attachment: CaseAttachment): View = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        setPadding(dp(10), dp(8), dp(10), dp(8))
        background = roundedSurface(Color.WHITE)
        val file = File(filesDir, attachment.uri.removePrefix("internal://"))
        if (attachment.type.startsWith("image/") && file.exists()) {
            addView(ImageView(this@MainActivity).apply {
                setImageURI(android.net.Uri.fromFile(file))
                scaleType = ImageView.ScaleType.CENTER_CROP
            }, LinearLayout.LayoutParams(dp(72), dp(56)))
        } else {
            addView(ImageView(this@MainActivity).apply {
                setImageResource(android.R.drawable.ic_menu_save)
                setColorFilter(bottomGreen)
            }, LinearLayout.LayoutParams(dp(48), dp(48)))
        }
        val fileInfo = LinearLayout(this@MainActivity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            addView(label(attachment.name, 14, ink, true), LinearLayout.LayoutParams(0, -2, 1f))
            addView(label(attachment.type.substringAfter('/', "fichier"), 12, muted, false))
        }
        addView(fileInfo, LinearLayout.LayoutParams(-1, -2).apply { setMargins(dp(10), dp(8), dp(10), 0) })
        val actions = LinearLayout(this@MainActivity).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(actionButton("Modifier / تعديل") {
                pendingAttachment = attachment
                startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                    type = "*/*"
                    putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("application/pdf", "application/msword", "application/vnd.openxmlformats-officedocument.wordprocessingml.document", "image/*", "video/*"))
                    addCategory(Intent.CATEGORY_OPENABLE)
                }, 802)
            }, LinearLayout.LayoutParams(0, dp(48), 1f))
            addView(actionButton("Supprimer / حذف") { confirmDeleteAttachment(attachment) }, marginWeightParams(6, 1f))
        }
        addView(actions, LinearLayout.LayoutParams(-1, dp(48)).apply { setMargins(dp(10), dp(8), 0, 0) })
        setOnClickListener { openLawDocument(LawDocument(attachment.name, attachment.uri)) }
    }

    private fun confirmDeleteAttachment(attachment: CaseAttachment) {
        val record = selectedRecord ?: return
        AlertDialog.Builder(this)
            .setTitle("Supprimer ce fichier ? / حذف هذا الملف؟")
            .setMessage(attachment.name)
            .setNegativeButton("Annuler / إلغاء", null)
            .setPositiveButton("Supprimer / حذف") { _, _ ->
                caseAttachments[caseKey(record)]?.remove(attachment)
                File(filesDir, attachment.uri.removePrefix("internal://")).delete()
                saveLocalData()
                showCaseDetails(record)
            }
            .show()
    }

    private fun caseKey(record: CaseRecord) = "${record.number}-${record.year}"

    private fun confirmDeleteSecondClient(record: CaseRecord) {
        val clients = caseClients(record)
        if (clients.size < 2) return
        val removedClient = clients[1]
        AlertDialog.Builder(this)
            .setTitle("Supprimer le 2e client ? / حذف الزبون الثاني؟")
            .setMessage(removedClient)
            .setNegativeButton("Annuler / إلغاء", null)
            .setPositiveButton("Supprimer / حذف") { _, _ ->
                val index = caseRecords.indexOfFirst { caseKey(it) == caseKey(record) }
                if (index >= 0) {
                    val current = caseRecords[index]
                    val remainingClients = caseClients(current).filterIndexed { clientIndex, _ -> clientIndex != 1 }
                    val remainingPhones = current.phone.split(" || ").filterIndexed { clientIndex, _ -> clientIndex != 1 }
                    val remainingBirthdays = current.birthday.split(" || ").filterIndexed { clientIndex, _ -> clientIndex != 1 }
                    val remainingFathers = current.father.split(" || ").filterIndexed { clientIndex, _ -> clientIndex != 1 }
                    val remainingMothers = current.mother.split(" || ").filterIndexed { clientIndex, _ -> clientIndex != 1 }
                    caseRecords[index] = current.copy(
                        client = remainingClients.joinToString(" || "),
                        phone = remainingPhones.joinToString(" || "),
                        birthday = remainingBirthdays.joinToString(" || "),
                        father = remainingFathers.joinToString(" || "),
                        mother = remainingMothers.joinToString(" || ")
                    )
                    payments.removeAll { payment -> payment.client == removedClient && payment.caseNumber == current.number && payment.caseYear == current.year }
                    saveLocalData()
                    showCaseDetails(caseRecords[index])
                }
            }.show()
    }

    private fun showUpdateActions(record: CaseRecord, index: Int) {
        val options = arrayOf("Modifier / تعديل", "Supprimer / حذف")
        AlertDialog.Builder(this).setTitle("Mise à jour / التحديث").setItems(options) { _, selected ->
            if (selected == 0) showUpdateDialog(record, index) else {
                AlertDialog.Builder(this)
                    .setTitle("Supprimer cette mise à jour ? / حذف هذا التحديث؟")
                    .setNegativeButton("Annuler / إلغاء", null)
                    .setPositiveButton("Supprimer / حذف") { _, _ ->
                        caseUpdates[caseKey(record)]?.removeAt(index)
                        saveLocalData()
                        showCaseDetails(record)
                    }
                    .show()
            }
        }.setNegativeButton("إلغاء", null).show()
    }

    private fun showReminderDialog(record: CaseRecord) {
        val choices = arrayOf("On / مفعل", "Off / غير مفعل")
        AlertDialog.Builder(this).setTitle("Rappel d'audience / تذكير الجلسة").setSingleChoiceItems(choices, if (caseReminders[caseKey(record)]?.enabled == true) 0 else 1) { dialog, selected ->
            if (selected == 1) {
                caseReminders[caseKey(record)] = Reminder(false, "")
                cancelReminder(record)
                dialog.dismiss()
                showCaseDetails(record)
            } else {
                val now = java.util.Calendar.getInstance()
                DatePickerDialog(this, { _, year, month, day ->
                    TimePickerDialog(this, { _, hour, minute ->
                        val reminderTime = "%02d/%02d/%04d · %02d:%02d".format(day, month + 1, year, hour, minute)
                        caseReminders[caseKey(record)] = Reminder(true, reminderTime)
                        scheduleReminder(record, year, month, day, hour, minute)
                        showCaseDetails(record)
                    }, now.get(java.util.Calendar.HOUR_OF_DAY), now.get(java.util.Calendar.MINUTE), true).show()
                }, now.get(java.util.Calendar.YEAR), now.get(java.util.Calendar.MONTH), now.get(java.util.Calendar.DAY_OF_MONTH)).show()
            }
        }.setNegativeButton("إلغاء", null).show()
    }

    private fun scheduleReminder(record: CaseRecord, year: Int, month: Int, day: Int, hour: Int, minute: Int) {
        if (android.os.Build.VERSION.SDK_INT >= 33 && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 911)
        }
        val alarmTime = java.util.Calendar.getInstance().apply {
            set(year, month, day, hour, minute, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }.timeInMillis
        val intent = Intent(this, ReminderReceiver::class.java).apply {
            putExtra("caseNumber", displayCaseNumber(record))
            putExtra("client", displayClientName(record.client))
        }
        val pending = PendingIntent.getBroadcast(this, caseKey(record).hashCode(), intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        (getSystemService(ALARM_SERVICE) as AlarmManager).setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, alarmTime, pending)
    }

    private fun cancelReminder(record: CaseRecord) {
        val intent = Intent(this, ReminderReceiver::class.java)
        val pending = PendingIntent.getBroadcast(this, caseKey(record).hashCode(), intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        (getSystemService(ALARM_SERVICE) as AlarmManager).cancel(pending)
    }

    private fun scheduleRecoursNotification() {
        val alarmManager = getSystemService(ALARM_SERVICE) as AlarmManager
        val cancelIntent = Intent(this, ReminderReceiver::class.java).setAction("maktabi.recours")
        val cancelPending = PendingIntent.getBroadcast(this, 991, cancelIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        alarmManager.cancel(cancelPending)
        val record = newestRecoursRecord() ?: return
        val deadline = recoursDeadline(record) ?: return
        val now = System.currentTimeMillis()
        val trigger = maxOf(now + 1000L, deadline - 24L * 60 * 60 * 1000)
        if (deadline <= now) return
        if (android.os.Build.VERSION.SDK_INT >= 33 && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 911)
        }
        val intent = Intent(this, ReminderReceiver::class.java).apply {
            action = "maktabi.recours"
            putExtra("recoursDeadline", deadline)
            putExtra("reminderText", "Recours / الطعون · ${displayCaseNumber(record)} · ${recoursTitle(record)}")
            putExtra("reminderId", 991)
        }
        val pending = PendingIntent.getBroadcast(this, 991, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        alarmManager.setInexactRepeating(AlarmManager.RTC_WAKEUP, trigger, recoursReminderInterval, pending)
    }

    private fun showActivityRemindersPage(addToHistory: Boolean = true) {
        if (addToHistory) pageHistory.add(currentPage)
        currentPage = "reminders"
        val content = pageContent("Rappels", "التذكيرات")
        content.addView(actionButton("+ Ajouter un rappel\nإضافة تذكير") { showAddActivityReminderDialog() }, marginParams(0, 0, 0, 10))
        if (activityReminders.isEmpty()) content.addView(bilingualLabel("Aucun rappel", "لا يوجد تذكير", 16, muted, false))
        activityReminders.forEachIndexed { index, reminder ->
            content.addView(LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(14), dp(12), dp(14), dp(12))
                background = roundedSurface(Color.WHITE)
                addView(label(reminder.text, 18, ink, true).apply { gravity = Gravity.CENTER })
                addView(label(reminder.dateTime, 15, muted, false).apply { gravity = Gravity.CENTER }, marginParams(0, 5, 0, 0))
                addView(actionButton("Supprimer / حذف") {
                    activityReminders.removeAt(index)
                    saveLocalData()
                    showActivityRemindersPage(false)
                }, marginParams(0, 8, 0, 0))
            }, marginParams(0, 0, 0, 8))
        }
        setContentView(pageWithHeader(ScrollView(this).apply { addView(content) }))
    }

    private fun showDemandesPage(addToHistory: Boolean = true) {
        if (addToHistory) pageHistory.add(currentPage)
        currentPage = "demandes"
        val content = pageContent("Demandes", "طلبات")
        content.addView(actionButton("+ Ajouter / إضافة") { showAddDemandeDialog() }, marginParams(0, 0, 0, 12))
        if (demandes.isEmpty()) content.addView(bilingualLabel("Aucune demande enregistrée", "لا توجد طلبات مسجلة", 16, muted, false))
        demandes.forEach { demande ->
            content.addView(LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(12), dp(12), dp(12), dp(12))
                background = roundedSurface(Color.WHITE)
                addView(label(demande.text, 18, ink, false))
                if (demande.date.isNotBlank()) addView(label(demande.date, 15, gold, true), marginParams(0, 6, 0, 0))
            }, marginParams(0, 0, 0, 8))
        }
        setContentView(pageWithHeader(ScrollView(this).apply { addView(content) }))
    }

    private fun showAddDemandeDialog() {
        val input = EditText(this).apply { hint = "Demande / الطلب"; minLines = 3; gravity = Gravity.TOP }
        val date = TextView(this).apply { text = "Aucune date / لا يوجد تاريخ"; textSize = 16f; gravity = Gravity.CENTER; setTextColor(muted); setPadding(0, dp(14), 0, dp(14)) }
        date.setOnClickListener {
            val now = Calendar.getInstance()
            DatePickerDialog(this, { _, year, month, day -> date.text = "%02d/%02d/%04d".format(day, month + 1, year); date.setTextColor(gold) }, now.get(Calendar.YEAR), now.get(Calendar.MONTH), now.get(Calendar.DAY_OF_MONTH)).show()
        }
        val form = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), 0)
            addView(input)
            addView(actionButton("Date (optionnelle) / التاريخ (اختياري)") { date.performClick() }, marginParams(0, 10, 0, 0))
            addView(date)
        }
        AlertDialog.Builder(this).setTitle("Ajouter une demande / إضافة طلب").setView(form)
            .setNegativeButton("Annuler / إلغاء", null)
            .setPositiveButton("Enregistrer / حفظ") { _, _ ->
                input.text.toString().trim().takeIf { it.isNotBlank() }?.let {
                    val selectedDate = date.text.toString().takeUnless { value -> value.startsWith("Aucune") }.orEmpty()
                    demandes.add(Demande(it, selectedDate)); saveLocalData(); showDemandesPage(false)
                }
            }.show()
    }

    private fun showTakdimatiPage(addToHistory: Boolean = true) {
        if (addToHistory) pageHistory.add(currentPage)
        currentPage = "takdimati"
        val content = pageContent("Takdimati", "تقديمات")
        val records = caseRecords.filter { record ->
            !record.disposed && (record.type.contains("جنح") || record.type.contains("مخالفات")) && agendaDate(record) != null
        }.sortedBy { agendaDate(it) }
        if (records.isEmpty()) content.addView(bilingualLabel("Aucune audience concernée", "لا توجد جلسات معنية", 16, muted, false))
        records.forEach { record ->
            content.addView(LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(10), dp(10), dp(10), dp(10))
                background = roundedSurface(Color.WHITE)
                elevation = dp(2).toFloat()
                addView(hearingSquareContent(record), marginParams(0, 6, 0, 0))
                addView(takdimatiCountdown(record), marginParams(0, 10, 0, 0))
                setOnClickListener { openCaseDetails(record) }
            }, marginParams(0, 0, 0, 10))
        }
        setContentView(pageWithHeader(ScrollView(this).apply { addView(content) }))
    }

    private fun hearingSquareContent(record: CaseRecord): View = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER
        addView(label(displayCaseNumber(record), 24, ink, true).apply { gravity = Gravity.CENTER })
        addView(label(upcomingDate(record), 23, gold, true).apply { gravity = Gravity.CENTER }, marginParams(0, 4, 0, 0))
        addView(label(displayClientName(record.client), 19, Color.BLACK, true).apply { gravity = Gravity.CENTER }, marginParams(0, 10, 0, 0))
        addView(label(displayAdverseName(record), 18, ink, false).apply { gravity = Gravity.CENTER }, marginParams(0, 5, 0, 0))
        addView(label(record.jurisdiction, 17, ink, false).apply { gravity = Gravity.CENTER }, marginParams(0, 5, 0, 0))
        addView(label(record.type, 17, ink, false).apply { gravity = Gravity.CENTER }, marginParams(0, 4, 0, 0))
    }

    private fun takdimatiCountdown(record: CaseRecord): TextView = TextView(this).apply {
        gravity = Gravity.CENTER
        textSize = 16f
        setPadding(dp(8), dp(8), dp(8), dp(8))
        val deadline = takdimatiDeadline(record)
        val update = object : Runnable {
            override fun run() {
                val remaining = deadline - System.currentTimeMillis()
                val fortyEightHours = 48L * 60 * 60 * 1000
                val twentyFourHours = 24L * 60 * 60 * 1000
                when {
                    remaining <= 0L -> {
                        text = "منتهية"
                        setTextColor(ink)
                        background = roundedSurface(Color.WHITE)
                        clearAnimation()
                    }
                    remaining <= twentyFourHours -> {
                        text = "قريبا جدا\n${formatCountdown(remaining)}"
                        setTextColor(Color.WHITE)
                        background = roundedSurface(Color.rgb(190, 52, 48))
                        startPulseAnimation(this@apply)
                        postDelayed(this, 1000L)
                    }
                    remaining <= fortyEightHours -> {
                        text = "قريبا\n${formatCountdown(remaining)}"
                        setTextColor(Color.WHITE)
                        background = roundedSurface(Color.rgb(218, 139, 31))
                        startPulseAnimation(this@apply)
                        postDelayed(this, 1000L)
                    }
                    else -> {
                        text = "تنبيه\n${formatCountdown(remaining)}"
                        setTextColor(Color.WHITE)
                        background = roundedSurface(green)
                        startPulseAnimation(this@apply)
                        postDelayed(this, 1000L)
                    }
                }
            }
        }
        post(update)
    }

    private fun takdimatiDeadline(record: CaseRecord): Long = runCatching {
        val format = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.US)
        val audience = format.parse(upcomingDate(record)) ?: return@runCatching 0L
        java.util.Calendar.getInstance().apply {
            time = audience
            add(java.util.Calendar.DAY_OF_MONTH, -1)
            set(java.util.Calendar.HOUR_OF_DAY, 11)
            set(java.util.Calendar.MINUTE, 30)
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }.timeInMillis
    }.getOrDefault(0L)

    private fun formatCountdown(milliseconds: Long): String {
        val totalSeconds = (milliseconds / 1000L).coerceAtLeast(0L)
        val days = totalSeconds / 86400
        val hours = (totalSeconds % 86400) / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60
        return "%02d j %02d:%02d:%02d".format(days, hours, minutes, seconds)
    }

    private fun startPulseAnimation(view: View) {
        val current = view.animation
        if (current != null && current.hasStarted() && !current.hasEnded()) return
        view.clearAnimation()
        val pulse = android.view.animation.AlphaAnimation(1f, 0.55f).apply {
            duration = 650L
            repeatMode = android.view.animation.Animation.REVERSE
            repeatCount = android.view.animation.Animation.INFINITE
        }
        view.startAnimation(pulse)
    }

    private fun oneDayBefore(dateText: String): String = runCatching {
        val format = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.US)
        val date = format.parse(dateText) ?: return@runCatching dateText
        format.format(java.util.Date(date.time - 24 * 60 * 60 * 1000L))
    }.getOrDefault(dateText)

    private fun showAddActivityReminderDialog() {
        val textInput = styleInput(EditText(this).apply { hint = "Rappel / التذكير"; minLines = 3; gravity = Gravity.TOP })
        val date = java.util.Calendar.getInstance()
        val dateTime = TextView(this).apply { text = todayDisplay() + " · 09:00"; textSize = 16f; gravity = Gravity.CENTER; setTextColor(ink); setPadding(0, dp(12), 0, dp(12)) }
        dateTime.setOnClickListener {
            DatePickerDialog(this, { _, year, month, day ->
                TimePickerDialog(this, { _, hour, minute -> dateTime.text = "%02d/%02d/%04d · %02d:%02d".format(day, month + 1, year, hour, minute) }, date.get(java.util.Calendar.HOUR_OF_DAY), date.get(java.util.Calendar.MINUTE), true).show()
            }, date.get(java.util.Calendar.YEAR), date.get(java.util.Calendar.MONTH), date.get(java.util.Calendar.DAY_OF_MONTH)).show()
        }
        val form = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), 0)
            addView(textInput)
            addView(actionButton("Date et heure / التاريخ والوقت") { dateTime.performClick() }, marginParams(0, 10, 0, 0))
            addView(dateTime)
        }
        AlertDialog.Builder(this).setTitle("Ajouter un rappel / إضافة تذكير").setView(form)
            .setNegativeButton("Annuler / إلغاء", null)
            .setPositiveButton("Enregistrer / حفظ") { _, _ ->
                val reminderText = textInput.text.toString().trim()
                if (reminderText.isNotBlank()) {
                    val reminderDateTime = dateTime.text.toString()
                    activityReminders.add(ActivityReminder(reminderText, reminderDateTime))
                    runCatching {
                        val alarmTime = java.text.SimpleDateFormat("dd/MM/yyyy · HH:mm", java.util.Locale.US).parse(reminderDateTime)?.time ?: 0L
                        val intent = Intent(this, ReminderReceiver::class.java).apply { putExtra("reminderText", reminderText); putExtra("reminderId", reminderText.hashCode()) }
                        val pending = PendingIntent.getBroadcast(this, reminderText.hashCode(), intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                        (getSystemService(ALARM_SERVICE) as AlarmManager).setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, alarmTime, pending)
                    }
                    saveLocalData()
                    showActivityRemindersPage(false)
                }
            }.show()
    }

    private fun showUpdateDialog(record: CaseRecord, editIndex: Int? = null) {
        val date = java.util.Calendar.getInstance()
        DatePickerDialog(this, { _, year, month, day ->
            val dateText = "%02d/%02d/%04d".format(day, month + 1, year)
            val status = editIndex?.let { caseUpdates[caseKey(record)].orEmpty().getOrNull(it)?.status } ?: "Maintenue / مقررة"
            val reasons = arrayOf("لإعلان تأسيس", "جواب الخصم", "جوابنا", "لإرفاق التكليف بالحضور", "لإرفاق ملف الموضوع", "للمرافعة", "في التقرير", "للمداولة", "لسحب التأسيس", "لسحب التأسيس", "لسبب آخر")
            AlertDialog.Builder(this).setTitle("Pour quoi ?    السبب؟").setItems(reasons) { _, reasonIndex ->
                fun saveReason(reason: String) {
                    val list = caseUpdates.getOrPut(caseKey(record)) { mutableListOf() }
                    val update = CaseUpdate(dateText, status, reason)
                    if (editIndex == null) list.add(update) else list[editIndex] = update
                    saveLocalData()
                    showCaseDetails(record)
                }
                if (reasonIndex == reasons.lastIndex) {
                    val customReason = styleInput(EditText(this).apply { hint = "Raison / السبب"; minLines = 2; gravity = Gravity.TOP })
                    AlertDialog.Builder(this).setTitle("لسبب آخر")
                        .setView(customReason)
                        .setNegativeButton("إلغاء", null)
                        .setPositiveButton("حفظ", null)
                        .create().apply {
                            setOnShowListener { getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener { saveReason(customReason.text.toString().trim()); dismiss() } }
                        }.show()
                } else saveReason(reasons[reasonIndex])
            }.setNegativeButton("إلغاء", null).show()
        }, date.get(java.util.Calendar.YEAR), date.get(java.util.Calendar.MONTH), date.get(java.util.Calendar.DAY_OF_MONTH)).show()
    }

    private fun showMenu(root: FrameLayout) {
        closeActiveDrawer?.invoke()
        val scrim = View(this).apply {
            setBackgroundColor(Color.argb(100, 0, 0, 0))
        }
        val drawer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(28), dp(18), dp(18))
            background = roundedSurface(popupGreen)
        }
        lateinit var closeDrawer: () -> Unit
        val gender = account.getString("gender", "") ?: ""
        val genderRes = profileLogoResource(gender)
        val firstName = account.getString("first", "").orEmpty().trim()
        val lastName = account.getString("last", "").orEmpty().trim()
        val email = account.getString("email", "").orEmpty().trim()
        drawer.addView(LinearLayout(this@MainActivity).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            isClickable = true
            setOnClickListener {
                profileViewMode = true
                closeDrawer()
                root.postDelayed({ showEditProfile() }, 220)
            }
            addView(profileAvatar(gender, 90), LinearLayout.LayoutParams(dp(90), dp(90)))
            addView(label("$firstName $lastName".trim().ifBlank { "Maktabi" }, 17, ink, true).apply { gravity = Gravity.CENTER }, marginParams(0, 6, 0, 0))
            addView(label(email, 13, muted, false).apply { gravity = Gravity.CENTER }, marginParams(0, 3, 0, 10))
        }, LinearLayout.LayoutParams(-1, -2))
        drawer.addView(menuDivider())
        val menuItems = listOf(
            "Home" to "الرئيسية",
            "Dossiers" to "ملفات",
            "Archives" to "أرشيف",
            "Plaintes" to "شكاوى",
            "Emploi De Temp" to "استعمال الزمن",
            "Lois" to "قوانين",
            "Paramètres" to "إعدادات",
            "A propos" to "حول التطبيق"
        )
        menuItems.forEachIndexed { index, item ->
            val selectedPage = when (index) {
                0 -> "dashboard"
                1 -> "dossiers"
                2 -> "archive"
                3 -> "plaintes"
                4 -> "updates"
                5 -> "laws"
                else -> ""
            }
            drawer.addView(drawerItem(item.first, item.second, currentPage == selectedPage) {
                closeDrawer()
                root.postDelayed({
                    when (index) {
                        0 -> showDashboard()
                        1 -> openDossiersPage()
                        2 -> showDossiersPage(true)
                        3 -> showPlaintesPage()
                        4 -> showUpdatesPage()
                        5 -> showLawsPage()
                        6 -> showSettingsDialog()
                        7 -> showAboutDialog()
                    }
                }, 220)
            })
        }
        drawer.addView(drawerItem("Fermer Session", "خروج", false) {
            closeDrawer()
            root.postDelayed({
                useAuthAccount()
                caseRecords.clear()
                caseUpdates.clear()
                caseReminders.clear()
                complaintRecords.clear()
                complaintUpdates.clear()
                refreshCounts()
                showWelcome()
            }, 220)
        })
        val footer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(0, 0, 0, dp(8))
            addView(ImageView(this@MainActivity).apply {
                setImageResource(R.drawable.maktabi_logo)
                scaleType = ImageView.ScaleType.CENTER_INSIDE
            }, LinearLayout.LayoutParams(dp(90), dp(52)))
        }
        drawer.addView(View(this).apply { layoutParams = LinearLayout.LayoutParams(-1, 0, 1f) })
        drawer.addView(footer, LinearLayout.LayoutParams(-1, -2))
        root.addView(scrim, FrameLayout.LayoutParams(-1, -1))
        val drawerParams = FrameLayout.LayoutParams(dp(330), -1, Gravity.RIGHT)
        root.addView(drawer, drawerParams)
        closeDrawer = {
            drawer.animate().translationX(dp(330).toFloat()).setDuration(220).start()
            scrim.animate().alpha(0f).setDuration(180).withEndAction {
                root.removeView(scrim)
                root.removeView(drawer)
                if (closeActiveDrawer === closeDrawer) closeActiveDrawer = null
                (root as? SwipeFrameLayout)?.drawerOpen = false
            }.start()
        }
        closeActiveDrawer = closeDrawer
        (root as? SwipeFrameLayout)?.drawerOpen = true
        scrim.setOnClickListener { closeDrawer() }
        drawer.translationX = dp(330).toFloat()
        drawer.animate().translationX(0f).setDuration(220).start()
    }

    private fun showAboutDialog() {
        currentPage = "about"
        pageHistory.add(currentPage)
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(28), dp(28), dp(28), dp(28))
            setBackgroundColor(paper)
            addView(ImageView(this@MainActivity).apply { setImageResource(R.drawable.maktabi_logo); scaleType = ImageView.ScaleType.CENTER_INSIDE }, LinearLayout.LayoutParams(dp(130), dp(84)))
            addView(label("Maktabi V 1.0", 22, ink, true).apply { gravity = Gravity.CENTER }, marginParams(0, 0, 0, 16))
            addView(label("Une application professionnelle et élégante, pensée pour garder votre cabinet dans votre poche, où que vous soyez. Gérez vos clients, dossiers, audiences, tâches et échéances depuis une seule plateforme, simplement et efficacement. Gagnez du temps, restez organisé et ne manquez plus aucune échéance importante.", 15, ink, false).apply { gravity = Gravity.CENTER }, marginParams(0, 0, 0, 8))
            addView(label("تطبيق احترافي وأنيق يضع مكتبك في جيبك، لتبقى على اطلاع دائم بملفاتك أينما كنت. تطبيق لإدارة القضايا، الدعاوى، الجلسات، المهام والمواعيد القانونية من منصة واحدة بكل سهولة وفعالية. وفّر وقتك، نظّم ملفاتك، ولا تفوّت أي أجل قانوني مهم.", 15, ink, false).apply { gravity = Gravity.CENTER; textDirection = View.TEXT_DIRECTION_RTL }, marginParams(0, 0, 0, 20))
            addView(View(this@MainActivity).apply { layoutParams = LinearLayout.LayoutParams(-1, dp(1)).apply { setMargins(0, 0, 0, dp(16)) }; setBackgroundColor(muted) })
            addView(label("Développeur : Mekki Mohamed", 16, ink, true).apply { gravity = Gravity.CENTER }, marginParams(0, 0, 0, 6))
            addView(label("Avocat agréé par le barreau de Tiaret", 14, muted, false).apply { gravity = Gravity.CENTER }, marginParams(0, 0, 0, 4))
            addView(label("محام معتمد لدى منظمة المحامين ناحية تيارت", 14, muted, false).apply { gravity = Gravity.CENTER; textDirection = View.TEXT_DIRECTION_RTL }, marginParams(0, 0, 0, 20))
            addView(label("Version 1.0", 14, muted, false).apply { gravity = Gravity.CENTER })
        }
        setContentView(pageWithHeader(ScrollView(this).apply { isFillViewport = true; addView(content, FrameLayout.LayoutParams(-1, -1)) }))
    }

    private fun showPlaintesPage() {
        if (currentPage != "plaintes") pageHistory.add(currentPage)
        currentPage = "plaintes"
        val content = pageContent("Plaintes", "شكاوى")
        val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        if (complaintRecords.isEmpty()) list.addView(bilingualLabel("Aucune plainte", "لا توجد شكاوى", 18, muted, false))
        complaintRecords.forEach { complaint ->
            list.addView(LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(16), dp(14), dp(16), dp(14))
                background = roundedSurface(Color.WHITE)
                elevation = dp(2).toFloat()
                addView(label(complaint.title.ifBlank { "Plainte ${complaint.number}/${complaint.year.takeLast(2)}" }, 20, ink, true).apply { gravity = Gravity.CENTER })
                addView(label("${complaint.client} · ${complaint.date}", 16, muted, false).apply { gravity = Gravity.CENTER }, marginParams(0, 4, 0, 0))
                addView(label(complaint.status, 14, if (complaint.status == "En cours") green else muted, true).apply { gravity = Gravity.CENTER }, marginParams(0, 4, 0, 0))
                setOnClickListener { openComplaintDetails(complaint) }
            }, marginParams(0, 0, 0, 10))
        }
        content.addView(list)
        setContentView(pageWithHeader(ScrollView(this).apply { addView(content) }))
    }

    private fun openComplaintDetails(complaint: ComplaintRecord) {
        pageHistory.add(currentPage)
        currentPage = "complaint"
        selectedComplaint = complaint
        showComplaintDetails(complaint)
    }

    private fun showComplaintDetails(complaint: ComplaintRecord) {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(paper)
        }
        val isClosed = complaint.status != "En cours"
        if (isClosed) {
            root.addView(Button(this).apply {
                text = "Restaurer / استرجاع الشكوى"
                textSize = 16f
                isAllCaps = false
                setTextColor(Color.WHITE)
                background = roundedSurface(bottomGreen)
                elevation = dp(2).toFloat()
                setOnClickListener {
                    val index = complaintRecords.indexOfFirst { it.number == complaint.number && it.year == complaint.year }
                    if (index >= 0) complaintRecords[index] = complaint.copy(status = "En cours")
                    saveComplaints()
                    showPlaintesPage()
                }
            }, LinearLayout.LayoutParams(-1, dp(66)).apply { setMargins(dp(20), dp(12), dp(20), dp(8)) })
            root.addView(Button(this).apply {
                text = "Supprimer / حذف"
                textSize = 16f
                isAllCaps = false
                setTextColor(Color.WHITE)
                background = roundedSurface(Color.rgb(183, 55, 55))
                elevation = dp(2).toFloat()
                setOnClickListener {
                    complaintRecords.removeAll { it.number == complaint.number && it.year == complaint.year }
                    complaintUpdates.remove(complaintKey(complaint))
                    saveComplaints()
                    showPlaintesPage()
                }
            }, LinearLayout.LayoutParams(-1, dp(58)).apply { setMargins(dp(20), dp(0), dp(20), dp(24)) })
            setContentView(root)
            return
        }
        root.addView(Button(this).apply {
            text = "Modifier / تعديل"
            textSize = 16f
            isAllCaps = false
            setTextColor(Color.WHITE)
            background = roundedSurface(bottomGreen)
            elevation = dp(2).toFloat()
            setOnClickListener { showEditComplaintDialog(complaint) }
        }, LinearLayout.LayoutParams(-1, dp(66)).apply { setMargins(dp(20), dp(18), dp(20), dp(8)) })
        root.addView(LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(actionButton("Supprimer / حذف") { confirmDeleteComplaint(complaint) }, LinearLayout.LayoutParams(0, dp(54), 1f))
            addView(actionButton("Rappel / تذكير") { showComplaintReminder(complaint) }, LinearLayout.LayoutParams(0, dp(54), 1f).apply { setMargins(dp(8), 0, 0, 0) })
        }, LinearLayout.LayoutParams(-1, dp(54)).apply { setMargins(dp(20), 0, dp(20), dp(8)) })
        val tabContainer = TabSwipeLayout(this)
        val panel = FrameLayout(this)
        val tabNames = listOf("Infos" to "معلومات", "Mise A Jour" to "التحديثات", "Notes" to "ملاحظات")
        var selectedTab = selectedComplaintTab
        tabNames.forEachIndexed { index, name ->
            val btn = Button(this).apply {
                text = "${name.first}\n${name.second}"
                textSize = 12f
                isAllCaps = false
                tabButtonStyle(index == selectedTab)
                elevation = dp(2).toFloat()
                setOnClickListener { selectedTab = index; selectedComplaintTab = index; refreshComplaintTabs(panel, complaint, selectedTab) }
            }
            tabContainer.addView(btn, if (index == 0) LinearLayout.LayoutParams(0, dp(54), 1f) else marginWeightParams(8, 1f).apply { height = dp(54) })
        }
        tabContainer.selectedIndex = selectedTab
        tabContainer.setOnSwipeListener { target ->
            selectedTab = target
            selectedComplaintTab = target
            refreshComplaintTabs(panel, complaint, target)
        }
        root.addView(tabContainer, LinearLayout.LayoutParams(-1, dp(54)).apply { setMargins(dp(20), 0, dp(20), dp(8)) })
        root.addView(panel, LinearLayout.LayoutParams(-1, 0, 1f))
        refreshComplaintTabs(panel, complaint, selectedTab)
        root.addView(LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(actionButton("Mettre à jour / تحديث") { showComplaintUpdateDialog(complaint) }, LinearLayout.LayoutParams(0, dp(58), 1f))
            addView(actionButton("Archiver / غلق الشكوى") { confirmArchiveComplaint(complaint) }, LinearLayout.LayoutParams(0, dp(58), 1f).apply { setMargins(dp(8), 0, 0, 0) })
        }, LinearLayout.LayoutParams(-1, dp(58)).apply { setMargins(dp(20), dp(12), dp(20), dp(8)) })
        root.addView(LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(actionButton("Recherche loi / بحث القانون") { showComplaintLawSearch(complaint) }, LinearLayout.LayoutParams(0, dp(54), 1f))
            addView(actionButton("Upload / رفع ملف") {
                startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                    type = "*/*"
                    addCategory(Intent.CATEGORY_OPENABLE)
                }, 803)
            }, LinearLayout.LayoutParams(0, dp(54), 1f).apply { setMargins(dp(8), 0, 0, 0) })
        }, LinearLayout.LayoutParams(-1, dp(54)).apply { setMargins(dp(20), 0, dp(20), dp(20)) })
        setContentView(root)
    }

    private fun refreshComplaintTabs(container: ViewGroup, complaint: ComplaintRecord, tab: Int) {
        container.removeAllViews()
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(16), dp(20), dp(16))
        }
        when (tab) {
            0 -> {
                content.addView(bilingualLabel("N. Plainte", "رقم الشكوى", 16, ink, true))
                content.addView(label("${complaint.number}/${complaint.year.takeLast(2)}", 20, green, true).apply { gravity = Gravity.CENTER }, marginParams(0, 4, 0, 12))
                content.addView(bilingualLabel("Client", "الزبون", 16, ink, true))
                content.addView(clientDetailsButton(complaint.client), marginParams(0, 4, 0, 12))
                content.addView(bilingualLabel("Titre", "العنوان", 16, ink, true))
                content.addView(label(complaint.title, 18, ink, false).apply { gravity = Gravity.CENTER }, marginParams(0, 4, 0, 12))
                content.addView(bilingualLabel("Statut", "الحالة", 16, ink, true))
                content.addView(label(complaint.status, 18, if (complaint.status == "En cours") green else muted, true).apply { gravity = Gravity.CENTER }, marginParams(0, 4, 0, 12))
            }
            1 -> {
                val updates = complaintUpdates[complaintKey(complaint)].orEmpty()
                if (updates.isEmpty()) content.addView(bilingualLabel("Aucune mise a jour", "لا توجد تحديثات", 16, muted, false))
                updates.forEach { update ->
                    content.addView(LinearLayout(this).apply {
                        orientation = LinearLayout.VERTICAL
                        setPadding(dp(12), dp(10), dp(12), dp(10))
                        background = roundedSurface(Color.WHITE)
                        addView(label(update.status, 17, ink, true).apply { gravity = Gravity.CENTER })
                        addView(label(update.date, 14, muted, false).apply { gravity = Gravity.CENTER }, marginParams(0, 4, 0, 0))
                        addView(label(update.reason, 14, muted, false).apply { gravity = Gravity.CENTER }, marginParams(0, 2, 0, 0))
                    }, marginParams(0, 0, 0, 8))
                }
            }
            2 -> {
                content.addView(bilingualLabel("Notes", "ملاحظات", 16, ink, true))
                content.addView(styleInput(EditText(this).apply { setText(complaint.notes); hint = "Ajouter une note / إضافة ملاحظة"; minLines = 4; gravity = Gravity.TOP }), LinearLayout.LayoutParams(-1, dp(160)))
            }
        }
        container.addView(ScrollView(this).apply { addView(content) })
    }

    private fun confirmDeleteComplaint(complaint: ComplaintRecord) {
        AlertDialog.Builder(this)
            .setTitle("Supprimer cette plainte ? / حذف هذه الشكوى؟")
            .setNegativeButton("Annuler / إلغاء", null)
            .setPositiveButton("Supprimer / حذف") { _, _ ->
                complaintRecords.removeAll { it.number == complaint.number && it.year == complaint.year }
                complaintUpdates.remove(complaintKey(complaint))
                saveComplaints()
                showPlaintesPage()
            }.show()
    }

    private fun showComplaintReminder(complaint: ComplaintRecord) {
        val date = TextView(this).apply { text = todayDisplay(); gravity = Gravity.CENTER; textSize = 17f; setTextColor(ink); setPadding(0, dp(12), 0, dp(12)) }
        date.setOnClickListener {
            val now = Calendar.getInstance()
            DatePickerDialog(this, { _, year, month, day -> date.text = "%02d/%02d/%04d".format(day, month + 1, year) }, now.get(Calendar.YEAR), now.get(Calendar.MONTH), now.get(Calendar.DAY_OF_MONTH)).show()
        }
        AlertDialog.Builder(this).setTitle("Rappel de plainte / تذكير الشكوى").setView(date)
            .setNegativeButton("Annuler / إلغاء", null)
            .setPositiveButton("Enregistrer / حفظ") { _, _ ->
                activityReminders.add(ActivityReminder("Plainte: ${complaint.title}", date.text.toString()))
                saveLocalData()
                toast("Rappel enregistré / تم حفظ التذكير")
            }.show()
    }

    private fun showComplaintUpdateDialog(complaint: ComplaintRecord) {
        val reason = styleInput(EditText(this).apply { hint = "Mise à jour / التحديث"; minLines = 3; gravity = Gravity.TOP })
        AlertDialog.Builder(this).setTitle("Mettre à jour / تحديث الشكوى").setView(reason)
            .setNegativeButton("Annuler / إلغاء", null)
            .setPositiveButton("Enregistrer / حفظ") { _, _ ->
                complaintUpdates.getOrPut(complaintKey(complaint)) { mutableListOf() }.add(CaseUpdate(todayDisplay(), "Mise à jour", reason.text.toString().trim()))
                saveComplaints()
                showComplaintDetails(complaint)
            }.show()
    }

    private fun showComplaintLawSearch(complaint: ComplaintRecord) {
        localLawBot.indexAsync {
            runOnUiThread {
                val query = styleInput(EditText(this).apply { hint = "Article ou mots-clés / المادة أو كلمات البحث"; setText(complaint.title) })
                AlertDialog.Builder(this).setTitle("Recherche loi / البحث في القانون").setView(query)
                    .setNegativeButton("Annuler / إلغاء", null)
                    .setPositiveButton("Rechercher / بحث") { _, _ ->
                        val results = localLawBot.suggest("", query.text.toString()).take(8)
                        val text = results.joinToString("\n\n") { it.text.lineSequence().firstOrNull().orEmpty() }
                        AlertDialog.Builder(this).setTitle("Résultats / النتائج").setMessage(text.ifBlank { "Aucun résultat / لا توجد نتائج" }).setPositiveButton("Fermer / إغلاق", null).show()
                    }.show()
            }
        }
    }

    private fun confirmArchiveComplaint(complaint: ComplaintRecord) {
        val dialog = AlertDialog.Builder(this)
            .setTitle("Archiver cette plainte ? / هل تريد غلق هذه الشكوى؟")
            .setMessage(complaint.title.ifBlank { "Plainte ${complaint.number}" })
            .setNegativeButton("Non / لا", null)
            .setPositiveButton("Oui / نعم") { _, _ ->
                val index = complaintRecords.indexOfFirst { it.number == complaint.number && it.year == complaint.year }
                if (index >= 0) complaintRecords[index] = complaint.copy(status = "Archivé")
                saveComplaints()
                showPlaintesPage()
            }
            .create()
        dialog.setOnShowListener { dialog.window?.setBackgroundDrawable(roundedSurface(popupGreen)) }
        dialog.show()
    }

    private fun showEditComplaintDialog(complaint: ComplaintRecord) {
        val titleInput = styleInput(EditText(this).apply { setText(complaint.title); hint = "Titre / العنوان" })
        val clientInput = styleInput(EditText(this).apply { setText(complaint.client); hint = "Client / الزبون" })
        val form = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), 0)
            addView(titleInput, marginParams(0, 8, 0, 0))
            addView(clientInput, marginParams(0, 8, 0, 0))
        }
        AlertDialog.Builder(this).setTitle("Modifier la plainte / تعديل الشكوى").setView(form)
            .setNegativeButton("Annuler / إلغاء", null)
            .setPositiveButton("Enregistrer / حفظ") { _, _ ->
                val index = complaintRecords.indexOfFirst { it.number == complaint.number && it.year == complaint.year }
                if (index >= 0) {
                    complaintRecords[index] = complaint.copy(title = titleInput.text.toString(), client = clientInput.text.toString())
                    saveComplaints()
                    showComplaintDetails(complaintRecords[index])
                }
            }.show()
    }

    private fun complaintKey(complaint: ComplaintRecord): String = "${complaint.number}_${complaint.year}"

    private fun saveComplaints() {
        val array = JSONArray()
        complaintRecords.forEach { c ->
            array.put(JSONObject().apply {
                put("number", c.number); put("year", c.year); put("title", c.title); put("client", c.client); put("phone", c.phone); put("adverse", c.adverse); put("status", c.status); put("date", c.date); put("notes", c.notes)
                put("jurisdiction", c.jurisdiction); put("type", c.type); put("clientBirthday", c.clientBirthday); put("clientFather", c.clientFather); put("clientMother", c.clientMother); put("adverseBirthday", c.adverseBirthday); put("adverseFather", c.adverseFather); put("adverseMother", c.adverseMother); put("wilaya", c.wilaya); put("daira", c.daira); put("commune", c.commune); put("articleText", c.articleText)
            })
        }
        val updates = JSONObject()
        complaintUpdates.forEach { (key, values) ->
            val arr = JSONArray()
            values.forEach { u -> arr.put(JSONObject().apply { put("date", u.date); put("status", u.status); put("reason", u.reason) }) }
            updates.put(key, arr)
        }
        account.edit().putString("complaints", array.toString()).putString("complaintUpdates", updates.toString()).apply()
    }

    private fun loadComplaints() {
        complaintRecords.clear()
        complaintUpdates.clear()
        val saved = account.getString("complaints", "")
        if (!saved.isNullOrBlank()) runCatching {
            val array = JSONArray(saved)
            for (index in 0 until array.length()) {
                val item = array.getJSONObject(index)
                complaintRecords.add(ComplaintRecord(item.optString("number"), item.optString("year"), item.optString("title"), item.optString("client"), item.optString("phone"), item.optString("adverse"), item.optString("status", "En cours"), item.optString("date"), item.optString("notes"), item.optString("jurisdiction"), item.optString("type"), item.optString("clientBirthday"), item.optString("clientFather"), item.optString("clientMother"), item.optString("adverseBirthday"), item.optString("adverseFather"), item.optString("adverseMother"), item.optString("wilaya"), item.optString("daira"), item.optString("commune"), item.optString("articleText")))
            }
        }
        val updates = account.getString("complaintUpdates", "")
        if (!updates.isNullOrBlank()) runCatching {
            val objectData = JSONObject(updates)
            objectData.keys().forEach { key ->
                val array = objectData.getJSONArray(key)
                complaintUpdates[key] = MutableList(array.length()) { i ->
                    val item = array.getJSONObject(i)
                    CaseUpdate(item.optString("date"), item.optString("status"), item.optString("reason"))
                }
            }
        }
    }

    private fun showAddComplaintDialog() {
        val form = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(8), dp(20), 0) }
        val scroll = ScrollView(this).apply { addView(form) }
        val numberInput = EditText(this).apply { hint = "N. Plainte / رقم الشكوى"; inputType = InputType.TYPE_CLASS_NUMBER }
        val yearInput = EditText(this).apply { hint = "Année / السنة"; inputType = InputType.TYPE_CLASS_NUMBER }
        form.addView(LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; addView(styleInput(numberInput), LinearLayout.LayoutParams(0, -2, 1.35f)); addView(styleInput(yearInput), marginWeightParams(10, 0.8f)) })
        data class ClientForm(val first: AutoCompleteTextView, val last: AutoCompleteTextView, val details: List<EditText>, val phone: EditText)
        val clientForms = mutableListOf<ClientForm>()
        val clientsContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val suggestions = caseRecords.flatMap { caseClients(it) }.distinct()
        fun addClientForm() {
            val first = suggestedInput("Prénom", "الاسم")
            val last = suggestedInput("Nom", "اللقب")
            clientsContainer.addView(LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; addView(first.first, LinearLayout.LayoutParams(0, -2, 1f)); addView(last.first, marginWeightParams(8, 1f)) }, marginParams(0, 12, 0, 0))
            val details = additionalClientDetailsSection()
            val phone = labeledInput("Tel", "هاتف")
            clientsContainer.addView(details.first, marginParams(0, 8, 0, 0))
            clientsContainer.addView(phone.first, marginParams(0, 8, 0, 0))
            clientForms.add(ClientForm(first.second, last.second, details.second, phone.second))
            listOf(first.second, last.second).forEach { it.setAdapter(ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, suggestions)); it.threshold = 0 }
        }
        form.addView(bilingualLabel("Clients", "الزبائن", 15, ink, true), marginParams(0, 12, 0, 4))
        addClientForm()
        form.addView(clientsContainer)
        form.addView(Button(this).apply { text = "Ajouter client\nإضافة زبون"; isAllCaps = false; setTextColor(green); setBackgroundColor(Color.TRANSPARENT); setOnClickListener { addClientForm() } }, LinearLayout.LayoutParams(-1, dp(52)))
        val adverseFirst = suggestedInput("Prénom adverse", "اسم الخصم")
        val adverseLast = suggestedInput("Nom adverse", "لقب الخصم")
        val adverseDetails = additionalClientDetailsSection()
        val adversePhone = labeledInput("Tel adverse", "هاتف الخصم")
        form.addView(LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; addView(adverseFirst.first, LinearLayout.LayoutParams(0, -2, 1f)); addView(adverseLast.first, marginWeightParams(8, 1f)) }, marginParams(0, 12, 0, 0))
        form.addView(adverseDetails.first, marginParams(0, 8, 0, 0))
        form.addView(adversePhone.first, marginParams(0, 8, 0, 0))
        val titleInput = styleInput(EditText(this).apply { hint = "Titre de la plainte / عنوان الشكوى" })
        val articleInput = styleInput(EditText(this).apply { hint = "Article de loi / نص المادة"; minLines = 2; gravity = Gravity.TOP })
        form.addView(titleInput, marginParams(0, 12, 0, 0))
        form.addView(articleInput, marginParams(0, 8, 0, 0))
        lateinit var jurisdictionField: View
        var selectedJurisdiction = ""
        jurisdictionField = dropdownField("Juridiction", "الجهة", jurisdictionChoices) { _ -> selectedJurisdiction = ((jurisdictionField as LinearLayout).getChildAt(1) as AutoCompleteTextView).text.toString() }
        form.addView(jurisdictionField, marginParams(0, 8, 0, 0))
        val authorityChoices = listOf("Procureur de la République    وكيل الجمهورية", "Juge d'instruction    قاضي التحقيق", "Procureur général    النائب العام")
        lateinit var typeField: View
        var selectedType = ""
        typeField = dropdownField("Type", "النوع", authorityChoices) { _ -> selectedType = ((typeField as LinearLayout).getChildAt(1) as AutoCompleteTextView).text.toString() }
        form.addView(typeField, marginParams(0, 8, 0, 0))
        var selectedWilaya = ""
        form.addView(dropdownField("Wilaya", "ولاية", algeriaWilayas) { position -> selectedWilaya = algeriaWilayas[position] }, marginParams(0, 8, 0, 0))
        val daira = bilingualField("Daira", "دائرة", false)
        val commune = bilingualField("Commune", "بلدية", false)
        form.addView(daira.first, marginParams(0, 8, 0, 0))
        form.addView(commune.first, marginParams(0, 8, 0, 0))
        AlertDialog.Builder(this).setTitle("Nouvelle plainte / شكوى جديدة").setView(scroll)
            .setNegativeButton("Annuler / إلغاء", null)
            .setPositiveButton("Créer / إنشاء") { _, _ ->
                val clients = clientForms.map { "${it.first.text} ${it.last.text}".trim() }.filter { it.isNotBlank() }
                if (numberInput.text.isBlank() || yearInput.text.isBlank() || titleInput.text.isBlank() || clients.isEmpty()) { showTransientMessage("Numéro, année, titre et client obligatoires", "رقم الشكوى والسنة والعنوان والزبون إجبارية"); return@setPositiveButton }
                val details = (0 until 3).map { index -> clientForms.map { it.details.getOrNull(index)?.text?.toString()?.trim().orEmpty() }.joinToString(" || ") }
                val today = todayDisplay()
                complaintRecords.add(ComplaintRecord(numberInput.text.toString().trim(), yearInput.text.toString().trim(), titleInput.text.toString().trim(), clients.joinToString(" || "), clientForms.map { it.phone.text.toString().trim() }.joinToString(" || "), "${adverseFirst.second.text} ${adverseLast.second.text}".trim(), "En cours", today, "", selectedJurisdiction, selectedType, details[0], details[1], details[2], adverseDetails.second[0].text.toString(), adverseDetails.second[1].text.toString(), adverseDetails.second[2].text.toString(), selectedWilaya, daira.second.text.toString().trim(), commune.second.text.toString().trim(), articleInput.text.toString().trim()))
                saveComplaints()
                showPlaintesPage()
            }.show()
    }

    private fun profileHeader(): View = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        setOnClickListener { profileViewMode = true; showEditProfile() }
        val avatar = FrameLayout(this@MainActivity).apply {
            layoutParams = LinearLayout.LayoutParams(dp(100), dp(96))
        }
        val profile = ImageView(this@MainActivity).apply {
            setImageResource(profileLogoResource(account.getString("gender", "").orEmpty()))
            scaleType = ImageView.ScaleType.CENTER_INSIDE
            contentDescription = "Profile person"
        }
        avatar.addView(profile, FrameLayout.LayoutParams(dp(76), dp(76), Gravity.CENTER))
        val onlineDot = View(this@MainActivity).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.rgb(50, 190, 111))
                setStroke(dp(2), Color.WHITE)
            }
        }
        avatar.addView(onlineDot, FrameLayout.LayoutParams(dp(18), dp(18), Gravity.BOTTOM or Gravity.RIGHT).apply {
            rightMargin = dp(7)
            bottomMargin = dp(5)
        })
        ValueAnimator.ofFloat(1f, 1.18f).apply {
            duration = 850
            repeatMode = ValueAnimator.REVERSE
            repeatCount = ValueAnimator.INFINITE
            addUpdateListener { animation ->
                val scale = animation.animatedValue as Float
                onlineDot.scaleX = scale
                onlineDot.scaleY = scale
                onlineDot.alpha = 1.25f - (scale / 4f)
            }
            start()
        }
        addView(avatar)
        val first = account.getString("first", "") ?: ""
        val last = account.getString("last", "") ?: ""
        val savedEmail = account.getString("email", "") ?: ""
        addView(label("$first $last", 18, ink, true).apply { gravity = Gravity.CENTER }, marginParams(0, 8, 0, 0))
        addView(label(savedEmail, 12, muted, false).apply { gravity = Gravity.CENTER }, marginParams(0, 4, 0, 0))
    }

    private fun menuDivider(): View = View(this).apply {
        setBackgroundColor(Color.rgb(231, 234, 232))
        layoutParams = LinearLayout.LayoutParams(-1, dp(1)).apply { setMargins(0, dp(22), 0, dp(12)) }
    }

    private fun drawerItem(french: String, arabic: String, selected: Boolean, action: () -> Unit): View = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(12), 0, dp(8), 0)
        background = roundedSurface(if (selected) bottomGreen else green)
        addView(label(french, 14, if (selected) Color.WHITE else Color.BLACK, selected), LinearLayout.LayoutParams(0, -2, 1f))
        addView(label(arabic, 14, if (selected) Color.WHITE else Color.BLACK, selected).apply {
            textDirection = View.TEXT_DIRECTION_RTL
            gravity = Gravity.RIGHT
        }, LinearLayout.LayoutParams(0, -2, 1f))
        setOnClickListener { action() }
        layoutParams = LinearLayout.LayoutParams(-1, dp(52)).apply { setMargins(0, dp(2), 0, dp(2)) }
    }

    private fun toast(message: String) = android.widget.Toast.makeText(this, message, android.widget.Toast.LENGTH_SHORT).show()
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
    private fun dp(value: Float) = (value * resources.displayMetrics.density).toInt()
    private fun marginParams(left: Int, top: Int, right: Int, bottom: Int) = LinearLayout.LayoutParams(-1, -2).apply { setMargins(dp(left), dp(top), dp(right), dp(bottom)) }
    private fun marginParams(left: Float, top: Float, right: Float, bottom: Float) = LinearLayout.LayoutParams(-1, -2).apply { setMargins(dp(left), dp(top), dp(right), dp(bottom)) }
    private fun marginWeightParams(left: Int, weight: Float) = LinearLayout.LayoutParams(0, -1, weight).apply { setMargins(dp(left), 0, 0, 0) }
}
