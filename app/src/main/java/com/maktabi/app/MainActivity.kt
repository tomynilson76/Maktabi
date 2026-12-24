package com.maktabi.app

import android.animation.ValueAnimator
import android.animation.LayoutTransition
import android.app.Activity
import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.RippleDrawable
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.CheckBox
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.AdapterView
import android.widget.DatePicker
import android.widget.EditText
import android.widget.Spinner
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.ImageButton
import android.widget.RadioGroup
import android.view.ViewGroup
import android.view.ScaleGestureDetector
import android.widget.RadioButton
import android.widget.TimePicker
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.PorterDuffXfermode
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.graphics.RectF
import android.util.Base64
import android.view.animation.OvershootInterpolator
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.HorizontalScrollView
import android.widget.TextView
import android.text.InputType
import android.text.Editable
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.TextWatcher
import android.text.method.LinkMovementMethod
import android.text.style.ForegroundColorSpan
import android.text.style.URLSpan
import android.text.util.Linkify
import android.provider.OpenableColumns
import android.provider.Settings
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
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import java.io.File
import java.io.FileInputStream
import java.security.SecureRandom
import java.text.Normalizer
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.zip.ZipInputStream
import kotlin.math.roundToInt
import org.json.JSONArray
import org.json.JSONObject

class MainActivity : Activity() {
    private val firebaseAuth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }
    private val firestore: FirebaseFirestore by lazy { FirebaseFirestore.getInstance() }
    private val notificationAdminEmail = "tomynilso@gmail.com"
    private data class InAppNotification(
        val id: String,
        val title: String,
        val message: String,
        val senderEmail: String,
        val recipientEmail: String,
        val sentAt: java.util.Date?,
        val isRead: Boolean,
        val isSentCopy: Boolean = false
    )
    private data class CaseRecord(val number: String, val year: String, val title: String, val client: String, val phone: String, val adverse: String, val lawyer: String, val jurisdiction: String, val type: String, val disposed: Boolean = false, val hearingDate: String = "", val birthday: String = "", val father: String = "", val mother: String = "", val adverseFirst: String = "", val adverseLast: String = "", val adverseStatus: String = "", val indexNumber: String = "", val indexYear: String = "", val wilaya: String = "", val daira: String = "", val commune: String = "", val address: String = "", val articleText: String = "", val clientPosition: String = "", val adversePosition: String = "", val clientEmail: String = "", val manualJudgeNames: String = "", val closedScheduleDate: String = "", val closedJudgeNames: String = "", val closedScheduleTime: String = "", val closedScheduleRoom: String = "", val originalCaseNumber: String = "", val originalCaseYear: String = "", val originalDeliberationReason: String = "", val originalDeliberationDate: String = "", val notificationDate: String = "", val deadlineArchived: Boolean = false)
    private data class CaseUpdate(val date: String, val status: String, val reason: String)
        private data class Reminder(val enabled: Boolean, val leadTime: String)
    private data class ActivityReminder(
        val text: String,
        val dateTime: String,
        val enabled: Boolean = true,
        val id: String = java.util.UUID.randomUUID().toString()
    )
    private data class CriminalRowInputs(
        val entryId: String,
        val accused: MutableList<EditText>,
        val statuses: MutableList<TextView>,
        val charge: TextView
    )
    private data class DeferredCriminalCase(
        val accused: String = "",
        val status: String = "غ موقوف",
        val caseKey: String = "",
        val rowNumber: Int = 0,
        val postponementDate: String = "",
        val charge: String = "",
        val accusedStatuses: List<String> = emptyList()
    )
    private data class DeferredCriminalCaseChoice(
        val key: String,
        val rowNumber: Int,
        val accused: String,
        val status: String,
        val statuses: List<String>,
        val charge: String
    )
    private data class DeferredCriminalRowInputs(
        val caseSelector: Spinner,
        val postponementDate: TextView,
        val choices: List<DeferredCriminalCaseChoice>,
        val originalCase: DeferredCriminalCase? = null
    )
    private data class CriminalCycleArchive(
        val id: String,
        val title: String,
        val startDate: String,
        val endDate: String,
        val weeks: List<LinkedHashMap<String, List<CriminalEntry>>>,
        val deferredCharge: String,
        val deferredCases: List<DeferredCriminalCase>
    )
    private enum class ScheduleTransferKind(val fileName: String) {
        COURT("maktabi-emploi-cour.json"),
        TRIBUNAL("maktabi-emploi-tribunal.json"),
        CRIMINAL("maktabi-emploi-criminel.json")
    }
    private data class Demande(val text: String, val date: String = "", val reminderId: String = "")
    private data class LawDocument(val title: String, val uri: String)
    private data class CaseAttachment(val name: String, val uri: String, val type: String, val title: String = name)
        private data class SharedPost(val text: String, val uri: String, val type: String)
    private data class Payment(
        val client: String,
        val caseNumber: String,
        val caseYear: String,
        val indexNumber: String,
        val indexYear: String,
        val amount: Long,
        val paidAmounts: List<Long>,
        val date: String = "",
        val dateForAmount: Boolean = false,
        val dateForPaid: Boolean = false,
        val isComplaint: Boolean = false,
        val paidDates: List<String> = emptyList()
    )
    private data class PaymentTarget(
        val number: String,
        val year: String,
        val title: String,
        val isComplaint: Boolean,
        val indexNumber: String = "",
        val indexYear: String = ""
    )
    private data class RecoursAudience(
        val id: String,
        val caseNumber: String,
        val startDate: String,
        val hearingDate: String,
        val jurisdiction: String,
        val title: String,
        val client: String,
        val adverse: String,
        val adverseFirst: String,
        val adverseLast: String,
        val type: String,
        val sourceCaseKey: String = "",
        val archived: Boolean = false,
        val awaitingSchedule: Boolean = false,
        val isAppeal: Boolean = false,
        val wilaya: String = "",
        val prosecutionAppealDate: String = ""
    )
    private data class Expense(val purpose: String, val amount: Long)
    private data class ScheduleInfo(val date: String, val judges: List<String>, val time: String, val room: String)

    private fun usesTribunalSchedule(jurisdiction: String): Boolean {
        val parts = jurisdiction.trim().split(Regex("\\s{2,}"))
        val french = parts.firstOrNull().orEmpty().lowercase(Locale.ROOT)
        val arabic = Normalizer.normalize(parts.lastOrNull().orEmpty(), Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "")
        return french.startsWith("tribunal") ||
            (arabic.contains("محكمة") && !arabic.contains("عليا") && !arabic.contains("استئناف"))
    }

    private fun getScheduleInfo(record: CaseRecord, dateOverride: String? = null): ScheduleInfo? {
        if (!ScheduleInfoMatcher.usesLocalEmploymentSchedule(record.wilaya)) return null
        val format = java.text.SimpleDateFormat("dd/MM/yyyy", Locale.US)
        val dateValue = ScheduleInfoMatcher.normalizeDateForSchedule(dateOverride ?: upcomingDate(record)) ?: return null
        val date = parseDateSafely(dateValue, "dd/MM/yyyy") ?: return null
        val calendar = Calendar.getInstance().apply { time = date }
        val dayOfWeek = arrayOf("", "Dimanche", "Lundi", "Mardi", "Mercredi", "Jeudi", "Vendredi", "Samedi")[calendar.get(Calendar.DAY_OF_WEEK)]

        val isTribunal = usesTribunalSchedule(record.jurisdiction)
        val schedule = if (isTribunal) tribunalSchedule else workSchedule
        val dayData = schedule[dayOfWeek] ?: return null

        val matchingEntryIndices = ScheduleInfoMatcher.matchingEntryIndices(dayData, record.type)
        val judges = matchingEntryIndices.flatMap { index ->
            val entry = dayData.entries[index]
            if (index == 0) {
                if (isTribunal) listOf(dayData.substituteHead)
                else listOf(dayData.panel, dayData.panel2, dayData.panel3)
            } else {
                if (isTribunal) listOf(entry.substituteHead)
                else listOf(entry.panel, entry.panel2, entry.panel3)
            }
        }.map { it.trim() }.filter { it.isNotBlank() }.distinct()
        val entries = matchingEntryIndices.mapNotNull(dayData.entries::getOrNull)

        return ScheduleInfo(
            format.format(date),
            judges,
            entries.map(::scheduleAudienceTime).filter { it.isNotBlank() && it != "--:--" }.distinct().joinToString(", ").ifBlank { "N/A" },
            entries.map { displayScheduleRoom(it.room) }.filter { it.isNotBlank() }.distinct().joinToString(", ").ifBlank { "N/A" }
        )
    }

    private fun showScheduleInfoDialog(record: CaseRecord) {
        val info = if (record.disposed) null else getScheduleInfo(record)
        val date = if (record.disposed) {
            deliberationUpdate(record)?.date.orEmpty().ifBlank { record.closedScheduleDate }
        } else info?.date ?: upcomingDate(record)
        val judgeNames = if (record.disposed) {
            record.closedJudgeNames.ifBlank { record.manualJudgeNames }
        } else {
            ScheduleInfoMatcher.judgeNamesForWilaya(record.wilaya, info?.judges.orEmpty(), record.manualJudgeNames)
        }
        val judges = judgeNames.split(Regex("[,،;\\n]+")).map { it.trim() }.filter { it.isNotBlank() }
        val displayedJudgeNames = judges.takeIf { it.isNotEmpty() }?.joinToString(", ")
            ?: languageText("N/A", "غير متوفر")
        val judgeLabel = if (judges.size > 1) languageText("Juges", "القضاة")
            else languageText("Juge", "القاضي")
        val time = if (record.disposed) record.closedScheduleTime else info?.time.orEmpty()
        val room = if (record.disposed) record.closedScheduleRoom else info?.room.orEmpty()

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(16))
            if (record.disposed) {
                deliberationUpdate(record)?.let { deliberation ->
                    addView(label("${languageText("Délibération", "المداولة")}: ${deliberation.reason}", 16, ink, true))
                    addView(label(deliberation.date, 15, muted, false), marginParams(0, 4, 0, 0))
                }
                if (deliberationUpdate(record) == null && date.isNotBlank()) {
                    addView(label("${languageText("Date", "التاريخ")}: $date", 16, ink, true))
                }
            } else {
                addView(label(languageText("Date", "التاريخ") + ": ${date.ifBlank { languageText("N/A", "غير متوفر") }}", 16, ink, true))
                addView(label("$judgeLabel: $displayedJudgeNames", 16, ink, true))
                addView(label(languageText("Heure", "الوقت") + ": ${time.ifBlank { languageText("N/A", "غير متوفر") }}", 16, ink, true))
                addView(label(languageText("Lieu", "المكان") + ": ${room.ifBlank { languageText("N/A", "غير متوفر") }}", 16, ink, true))
            }
        }

        val okButton = wizardActionButton(languageText("OK", "موافق"))
        val actions = centeredDialogActionRow(listOf(okButton))
        val dialogContent = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(container, LinearLayout.LayoutParams(-1, -2))
            addView(actions, LinearLayout.LayoutParams(-1, dp(56)))
        }
        val dialog = PopupDialogBuilder(this)
            .setTitle(languageText("Informations de la case", "معلومات القضية"))
            .setView(dialogContent)
            .create()
        dialog.setOnShowListener {
            styleTheme2Dialog(dialog)
            dialog.window?.setBackgroundDrawable(themeAsset("popup_infos") ?: roundedPopupSurface(menuGreen))
            centerDialogTitle(dialog)
            okButton.background = exactThemeAsset("button_popup_info_ok")
                ?: actionButtonBackground(actionButtonRole(okButton.text.toString()), currentPage)
                ?: roundedSurface(if (maktabiDarkMode) darkModeButtonGreen else bottomGreen)
        }
        okButton.setOnClickListener { dialog.dismiss() }
        dialog.show()
    }
    private val muted: Int get() = if (maktabiDarkMode) com.maktabi.app.muted else Color.rgb(102, 114, 125)
    private val paper: Int get() = if (maktabiDarkMode) com.maktabi.app.paper else Color.rgb(174, 195, 176)
    private val gold: Int get() = if (maktabiDarkMode) com.maktabi.app.gold else Color.rgb(197, 139, 42)
    private val green: Int get() = if (maktabiDarkMode) com.maktabi.app.green else Color.rgb(107, 143, 113)
    private val pageGreen: Int get() = if (maktabiDarkMode) com.maktabi.app.pageGreen else Color.rgb(107, 143, 113)
    private val popupGreen: Int get() = if (maktabiDarkMode) com.maktabi.app.popupGreen else Color.rgb(174, 195, 176)
    private val bottomGreen: Int get() = if (maktabiDarkMode) com.maktabi.app.bottomGreen else Color.rgb(52, 86, 53)
    private val inputGreen: Int get() = if (maktabiDarkMode) com.maktabi.app.inputGreen else Color.rgb(227, 239, 211)
    private fun profileLogoResource(gender: String): Int {
        val isFemale = gender.lowercase() in listOf("femme", "female", "أنثى")
        return if (isFemale) R.drawable.darkfemalelogo else R.drawable.darkmanlogo
    }

    private val jurisdictionChoices = listOf(
        "Tribunal    محكمة",
        "Cour    مجلس",
        "Cour supreme    محكمة عليا",
        "Tribunal Administratif    محكمة إدارية",
        "Cour Administratif    محكمة الاستئناف إداري",
        "Conseil d'état    مجلس الدولة",
        "Tribunal criminel de première instance    محكمة الجنايات الابتدائية",
        "Tribunal criminel d'appel    محكمة الجنايات الاستئنافية",
        "Tribunal criminel d'appel supplémentaire    محكمة الجنايات الاستئنافية الإضافية"
    )
    private val caseTypeChoices = listOf(
        "Civil    مدني", "Foncière    عقاري", "Foncière 1    عقاري فرع 1", "Foncière 2    عقاري فرع 2",
        "Statut personnel    أحوال شخصية", "Statut personnel 1    أحوال شخصية1", "Statut personnel 2    أحوال شخصية2",
        "Affaires familiales    شؤون الأسرة",
        "Référé ordinaire    استعجالي عادي", "Référé familial    استعجالي شؤون الأسرة",
        "Référé commercial    استعجالي تجاري", "Référé social    استعجالي اجتماعي",
        "Sociale    اجتماعي", "Référés    استعجالي", "Contraventions    مخالفات", "Délits    جنح", "Délits 1    جنح1", "Délits 2    جنح2", "Délits 3    جنح3", "Délits 4    جنح4",
        "Criminel    جنايات", "Mineurs    أحداث", "Administratif    إداري", "Commercial    تجاري", "Difficultés d'exécution    اشكالات التنفيذ", "Ventes immobilières    بيوع عقارية", "Application des peines    تطبيق العقوبات", "Chambre d'accusation    غرفة الاتهام", "Maritime    بحري", "Convocation directe    استدعاء مباشر", "Comparution immédiate    مثول فوري", "Instruction    تحقيق", "Autres    غير ذلك"
    )
    private val caseUpdateReasonChoices = listOf(
        "لإعلان تأسيس", "جواب الخصم", "جوابنا", "لإرفاق التكليف بالحضور", "لإرفاق ملف الموضوع",
        "للمرافعة", "في التقرير", "للمداولة", "للمعارضة", "لسحب التأسيس", "لنفس الغرض", "لسبب آخر"
    )
    private fun profileAvatar(gender: String, size: Int): View = FrameLayout(this).apply {
        val logo = ImageView(this@MainActivity).apply { setImageResource(profileLogoResource(gender)); scaleType = ImageView.ScaleType.CENTER_INSIDE }
        addView(logo, FrameLayout.LayoutParams(dp(size), dp(size), Gravity.CENTER))
    }
    private var currentCases = 0
    private var archivedCases = 0
    private var hearingCount = 0
    private var clientCount = 0
    private var paymentCount = 0
    private val caseRecords = mutableListOf<CaseRecord>()
    private val recoursAudiences = mutableListOf<RecoursAudience>()
    private val caseUpdates = mutableMapOf<String, MutableList<CaseUpdate>>()
    private val caseAttachments = mutableMapOf<String, MutableList<CaseAttachment>>()
    private val caseNotes = mutableMapOf<String, String>()
    private val caseReminders = mutableMapOf<String, Reminder>()
    private val recoursAudienceUpdates = mutableMapOf<String, MutableList<CaseUpdate>>()
    private val recoursAudienceNotes = mutableMapOf<String, String>()
    private val recoursAudienceReminders = mutableMapOf<String, String>()
    private val lawDocuments = mutableListOf<LawDocument>()
    private val sharedPosts = mutableListOf<SharedPost>()
    private val payments = mutableListOf<Payment>()
    private val expenses = mutableListOf<Expense>()
    private val activityReminders = mutableListOf<ActivityReminder>()
    private val demandes = mutableListOf<Demande>()
    private var notificationPermissionRequestPending = false
    private var notificationPermissionDeniedThisSession = false
    private var exactAlarmSettingsPrompted = false
    private var exactAlarmWarningShown = false
    private var exactAlarmAccessMissing = false
    private var hasResumedOnce = false
    private val scheduledNotificationAlarmIds = mutableSetOf<String>()
    private val scheduledNotificationAlarmSpecs = linkedMapOf<String, JSONObject>()
    private val workSchedule = linkedMapOf<String, ScheduleDay>()
    private val tribunalSchedule = linkedMapOf<String, ScheduleDay>()
    private val criminalScheduleWeeks = mutableListOf<LinkedHashMap<String, MutableList<CriminalEntry>>>()
    private val criminalDraftWeeks = mutableListOf<LinkedHashMap<String, MutableList<CriminalEntry>>>()
    private val criminalCycleArchives = mutableListOf<CriminalCycleArchive>()
    private var criminalCycleStartDate = ""
    private var criminalCycleEndDate = ""
    private var criminalCycleTitle = ""
    private var criminalDraftCycleTitle = ""
    private var criminalCycleTitleInput: EditText? = null
    private val criminalDeferredCases = mutableListOf<DeferredCriminalCase>()
    private var criminalDraftDeferredCases = mutableListOf<DeferredCriminalCase>()
    private var criminalDeferredCharge = ""
    private var criminalDraftDeferredCharge = ""
    private var criminalDeferredChargeInput: EditText? = null
    private val criminalDeferredEditorInputs = mutableListOf<DeferredCriminalRowInputs>()
    private val scheduleDraft = linkedMapOf<String, ScheduleDay>()
    private val tribunalDraft = linkedMapOf<String, ScheduleDay>()
    private val criminalEditorInputs = linkedMapOf<Int, LinkedHashMap<String, MutableList<CriminalRowInputs>>>()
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
    private val activationCodeRandom = SecureRandom()
    private var hasFullAccess = false
    private var refreshingAccountAccess = false
    private val activationAllowedActions = java.util.WeakHashMap<View, Boolean>()
    private var dashboardScrollY = 0
    private var cachedTopBackgroundOverlay: Bitmap? = null
    private val topBackgroundPickRequestCode = 804
    private val pageHistory = mutableListOf<String>()
    private var pageTransitionDirection = 1
    private var selectedRecord: CaseRecord? = null
    private var selectedComplaint: ComplaintRecord? = null
    private var selectedCaseTab = 0
    private var selectedRecoursAudience: RecoursAudience? = null
    private var selectedRecoursTab = 0
    private var pendingAttachment: CaseAttachment? = null
    private var pendingCallNumber: String? = null
    private var lastBackPressAt = 0L
    private val authAccount: SharedPreferences by lazy { getSharedPreferences("maktabi_auth", MODE_PRIVATE) }
    private lateinit var account: SharedPreferences
    private val encryptedLocalCredentials by lazy { EncryptedLocalCredentialStore(applicationContext) }
    private var firestoreAccountSync: FirestoreAccountSync? = null
    private var pendingDeleteAfterBackup = false
    private val lawyerUpdatesUrl = "https://www.facebook.com/profile.php?id=100070129085635"
    private val algeriaWilayas = listOf(
        "01 Adrar    أدرار", "02 Chlef    الشلف", "03 Laghouat    الأغواط", "04 Oum El Bouaghi    أم البواقي", "05 Batna    باتنة", "06 Béjaïa    بجاية", "07 Biskra    بسكرة", "08 Béchar    بشار", "09 Blida    البليدة", "10 Bouira    البويرة", "11 Tamanrasset    تمنراست", "12 Tébessa    تبسة", "13 Tlemcen    تلمسان", "14 Tiaret    تيارت", "15 Tizi Ouzou    تيزي وزو",         "16 Alger    الجزائر العاصمة", "17 Djelfa    الجلفة", "18 Jijel    جيجل", "19 Sétif    سطيف", "20 Saïda    سعيدة", "21 Skikda    سكيكدة", "22 Sidi Bel Abbès    سيدي بلعباس", "23 Annaba    عنابة", "24 Guelma    قالمة", "25 Constantine    قسنطينة", "26 Médéa    المدية", "27 Mostaganem    مستغانم", "28 M'Sila    المسيلة", "29 Mascara    معسكر", "30 Ouargla    ورقلة", "31 Oran    وهران", "32 El Bayadh    البيض", "33 Illizi    إيليزي", "34 Bordj Bou Arréridj    برج بوعريريج", "35 Boumerdès    بومرداس", "36 El Tarf    الطارف", "37 Tindouf    تندوف", "38 Tissemsilt    تيسمسilt", "39 El Oued    الوادي", "40 Khenchela    خنشلة", "41 Souk Ahras    سوق أهراس", "42 Tipaza    تيبازة", "43 Mila    ميلة", "44 Aïn Defla    عين الدفلى", "45 Naâma    النعامة", "46 Aïn Témouchent    عين تموشنت", "47 Ghardaïa    غرداية", "48 Relizane    غليزان", "49 Timimoun    تيميمون", "50 Bordj Badji Mokhtar    برج باجي مختار", "51 Ouled Djellal    أولاد جلال", "52 Béni Abbès    بني عباس", "53 In Salah    عين صالح", "54 In Guezzam    عين قزام", "55 Touggourt    تقرت", "56 Djanet    جانت", "57 El Meghaier    المغير", "58 El Meniaa    المنيعة"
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

    private data class ComplaintRecord(val number: String, val year: String, val title: String, val client: String, val phone: String, val adverse: String, val status: String = "En cours", val date: String = "", val notes: String = "", val jurisdiction: String = "", val type: String = "", val clientBirthday: String = "", val clientFather: String = "", val clientMother: String = "", val adverseBirthday: String = "", val adverseFather: String = "", val adverseMother: String = "", val wilaya: String = "", val daira: String = "", val commune: String = "", val articleText: String = "", val clientPosition: String = "", val adversePosition: String = "", val referredCaseNumber: String = "", val referredCaseYear: String = "", val adversePhone: String = "", val clientEmail: String = "")
    private val complaintRecords = mutableListOf<ComplaintRecord>()
    private val complaintUpdates = mutableMapOf<String, MutableList<CaseUpdate>>()
    private var selectedComplaintTab = 0
    private var profileViewMode = true
    private var closeActiveDrawer: (() -> Unit)? = null
    private val notificationListeners = mutableListOf<ListenerRegistration>()
    private val inAppNotifications = mutableListOf<InAppNotification>()
    private val adminSentNotifications = mutableListOf<InAppNotification>()
    private val adminHiddenNotificationIds = mutableSetOf<String>()
    private var dashboardNotificationBell: java.lang.ref.WeakReference<FrameLayout>? = null
    private var activeNotificationSendDialog: AlertDialog? = null
    private var lastNotificationOptInSync: Pair<String, Boolean>? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setMaktabiDarkMode(
            getSharedPreferences("maktabi_prefs", MODE_PRIVATE).getBoolean("darkMode", false)
        )
        val firebaseUser = firebaseAuth.currentUser
        val firebaseEmail = firebaseUser?.email
        if (firebaseEmail != null) {
            authAccount.edit().putString("email", firebaseEmail).remove("password").apply()
            useUserAccount(firebaseEmail)
        } else {
            useAuthAccount()
        }
        authAccount.edit().remove("password").apply()
        getSharedPreferences("maktabi_account", MODE_PRIVATE).edit().remove("password").apply()
        getSharedPreferences("maktabi_credentials", MODE_PRIVATE).edit().remove("registry").apply()
        account.edit().remove("password").apply()
        applyThemeBars()
        applyTextScale()
        PDFBoxResourceLoader.init(applicationContext)
        loadLocalData()
        if (isUserLoggedIn()) {
            refreshAccountAccess {
                if (!handleSharedContent(intent)) showDashboard()
            }
        } else if (handleSharedContent(intent)) {
            showWelcome()
        } else {
            showWelcome()
        }
    }

    override fun onResume() {
        super.onResume()
        hasResumedOnce = true
        if (currentPage == "email_verification" && isUserLoggedIn() && !refreshingAccountAccess) {
            refreshAccountAccess { showDashboard() }
        }
        if (hasFullAccess && isUserLoggedIn() && scheduledNotificationAlarmIds.isNotEmpty()) {
            requestNotificationPermissionIfNeeded()
            if (!notificationPermissionRequestPending) {
                val exactAlarmsAllowed = android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.S ||
                    (getSystemService(ALARM_SERVICE) as AlarmManager).canScheduleExactAlarms()
                if (exactAlarmsAllowed && exactAlarmAccessMissing) {
                    exactAlarmAccessMissing = false
                    exactAlarmSettingsPrompted = false
                    rescheduleNotificationAlarms()
                } else if (!exactAlarmsAllowed) {
                    exactAlarmAccessMissing = true
                    ensureExactAlarmAccess()
                }
            }
            if (hasFullAccess && isUserLoggedIn()) syncNotificationOptInFromSystemPermission()
        }
        if (!isUserLoggedIn() && currentPage != "welcome" && currentPage != "register") {
            stopFirestoreAccountSync()
            showWelcome()
        } else if (isUserLoggedIn() && currentPage == "reminders") {
            showActivityRemindersPage(false)
        }
    }

    override fun onDestroy() {
        stopFirestoreAccountSync()
        super.onDestroy()
    }

    private fun assetCandidates(baseName: String, locationHint: String? = null): List<String> {
        val candidates = LinkedHashSet<String>()
        if (locationHint != null) {
            candidates += "${baseName}_${locationHint}"
            candidates += "${locationHint}_${baseName}"
        }
        if (currentPage.isNotBlank()) {
            candidates += "${baseName}_${currentPage}"
            candidates += "${currentPage}_${baseName}"
            if (locationHint != null) {
                candidates += "${baseName}_${locationHint}_${currentPage}"
                candidates += "${baseName}_${currentPage}_${locationHint}"
                candidates += "${locationHint}_${baseName}_${currentPage}"
            }
        }
        candidates += baseName
        return candidates.toList()
    }

    private fun themeAssetFolder(): String =
        if (maktabiDarkMode) "Dark Mode/theme3" else "theme3"

    private fun themeAsset(name: String, locationHint: String? = null): Drawable? {
        val folder = themeAssetFolder()
        val extension = if (name == "preview") "jpg" else "png"
        for (candidate in assetCandidates(name, locationHint)) {
            val assetPath = "$folder/$candidate.$extension"
            val drawable = runCatching { assets.open(assetPath).use { Drawable.createFromStream(it, assetPath) } }.getOrNull()
            if (drawable != null) return drawable
        }
        if (name == "preview") {
            val fallbackPath = "$folder/preview.png"
            val drawable = runCatching { assets.open(fallbackPath).use { Drawable.createFromStream(it, fallbackPath) } }.getOrNull()
            if (drawable != null) return drawable
        }
        return null
    }

    private fun exactThemeAsset(name: String): Drawable? {
        val folder = themeAssetFolder()
        val assetPath = "$folder/$name.png"
        val drawable = runCatching { assets.open(assetPath).use { Drawable.createFromStream(it, assetPath) } }.getOrNull()
        return drawable
    }

    private fun dashboardBaseAssetPath(): String =
        "${themeAssetFolder()}/background.png"

    private fun dashboardTopAssetPath(): String =
        "${themeAssetFolder()}/Under-Background.png"

    private fun loadDashboardBaseDrawable(): Drawable? {
        val assetPath = dashboardBaseAssetPath()
        return runCatching {
            assets.open(assetPath).use { Drawable.createFromStream(it, assetPath) }
        }.getOrNull()
    }

    private fun iconAsset(name: String, locationHint: String? = null): Drawable? =
        themeAsset("icon_$name", locationHint)

    private fun getBackgroundDrawableForCurrentTheme(): Drawable? {
        val pageBackgroundMap = mapOf(
            "about" to "about", "archive" to "archive", "calendar" to "calendar", "case" to "case_page",
            "clients" to "clients", "client_details" to "clients", "complaint" to "complaint_details", "dashboard" to "dashboard", "demandes" to "demandes", "dossiers" to "dossiers",
            "facebook" to "facebook", "home" to "home", "law" to "law", "laws" to "laws", "payments" to "payments",
            "notifications" to "notifications", "plaintes" to "plaintes", "profile" to "profile", "recours" to "case_page", "register" to "register", "reminders" to "reminders",
            "takdimati" to "takdimati", "updates" to "updates", "welcome" to "welcome"
        )
        if (maktabiDarkMode) {
            val backgroundName = if (currentPage in setOf("dashboard", "welcome", "about")) {
                "palace-background"
            } else {
                "normal-background"
            }
            return themeAsset(backgroundName)
        }
        val pageBackground = pageBackgroundMap[currentPage] ?: "welcome"
        if (currentPage in setOf("dashboard", "welcome", "about")) {
            val base = loadDashboardBaseDrawable()
            val overlay = loadTopBackgroundOverlay()
            if (base != null && overlay != null) return TopOverlayBackgroundDrawable(base, overlay)
        }
        return themeAsset(pageBackground)
    }

    private fun loadTopBackgroundOverlay(): Bitmap? {
        cachedTopBackgroundOverlay?.let { return it }
        val customReference = account.getString("customTopBackground", "").orEmpty()
        val customFileName = customReference
            .takeIf { it.startsWith("internal://") }
            ?.removePrefix("internal://")
        val customFile = customFileName?.let { File(filesDir, it) }
            ?: File(filesDir, BackgroundImageSpec.USER_OVERLAY_FILE)
        val isCustom = customFile.isFile
        val source = if (isCustom) {
            BitmapFactory.decodeFile(customFile.absolutePath)
                ?: throw java.io.IOException("Saved top background image could not be decoded")
        } else {
            assets.open(dashboardTopAssetPath()).use { BitmapFactory.decodeStream(it) }
                ?: return null
        }
        val overlay = normalizeTopBackgroundBitmap(source)
        if (overlay !== source) source.recycle()
        cachedTopBackgroundOverlay = overlay
        return overlay
    }

    private fun getCardBackgroundName(cardType: String): String = when (cardType) {
        "home_summary_1" -> "card_home_summary_1"
        "home_summary_2" -> "card_home_summary_2"
        "home_summary_3" -> "card_home_summary_3"
        "takdimati_case" -> "card_takdimati_case"
        "home_audience" -> "card_home_audience"
        "dossiers_case_en_cours" -> "card_dossiers_case_en_cours"
        "dossiers_case_closed" -> "card_dossiers_case_closed"
        "dossiers_complaint_en_cours" -> "card_dossiers_complaint_en_cours"
        "dossiers_complaint_closed" -> "card_dossiers_complaint_closed"
        "recours" -> "card_recours"
        "home_complaint" -> "card_home_complaint"
        "client" -> "card_client"
        "archive_case" -> "card_dossiers_case_closed"
        "current_case" -> "card_dossiers_case_en_cours"
        "archive_complaint" -> "card_dossiers_complaint_closed"
        "current_complaint" -> "card_dossiers_complaint_en_cours"
        "empty_audience" -> "card_empty_audience"
        "empty_recours" -> "card_empty_recours"
        "empty_complaint" -> "card_empty_complaint"
        "payments_client" -> "card_payments_client"
        "payments_payment" -> "card_payments_payment"
        "deliberation" -> "card_deliberation"
        "plaintes_current" -> "card_plaintes_current"
        "plaintes_archived" -> "card_plaintes_archived"
        "clients_case" -> "card_case_clients_page"
        "schedule_day" -> "card_schedule_day"
        "schedule_row" -> "card_schedule_row"
        "schedule_header" -> "card_schedule_header"
        else -> "card_home_summary_1"
    }

    private fun View.applyCardBackground(cardType: String, fallbackColor: Int = popupGreen) {
        val asset = themeAsset(getCardBackgroundName(cardType))
            ?: if (cardType == "schedule_day") themeAsset("card_days_emploi_de_temp_page") else null
        tag = "motion_card"
        background = asset ?: roundedSurface(fallbackColor)
        applyCardDepthEffect(this)
        post { elevation = 0f }
    }

    private fun countdownLayoutParams(topMargin: Int): LinearLayout.LayoutParams =
        LinearLayout.LayoutParams(-1, dp(64)).apply {
            setMargins(0, dp(topMargin), 0, 0)
        }

    private fun countdownBackground(assetName: String, fallbackColor: Int): Drawable =
        themeAsset(assetName) ?: roundedSurface(fallbackColor)

    private fun compactCountdown(view: TextView): TextView = view.apply {
        gravity = Gravity.CENTER
        textSize = 13f
        includeFontPadding = false
        maxLines = 3
        setLineSpacing(0f, 0.95f)
        setPadding(dp(6), dp(4), dp(6), dp(4))
    }

    private fun fixedCardLayout(width: Int, height: Int, bottomMargin: Int = 0): LinearLayout.LayoutParams =
        LinearLayout.LayoutParams(if (width == 0) -1 else dp(width), dp(height)).apply {
            if (bottomMargin > 0) setMargins(0, 0, 0, dp(bottomMargin))
        }

    private fun updateBackgroundForCurrentTheme() {
        runCatching {
            window?.decorView?.background = getBackgroundDrawableForCurrentTheme()
        }
    }

    override fun setContentView(view: View) {
        if (isUserLoggedIn() &&
            !hasFullAccess &&
            currentPage !in setOf("dashboard", "profile", "activation", "email_verification", "welcome", "register")
        ) {
            currentPage = "dashboard"
            pageHistory.clear()
            showDashboard()
            showActivationRequiredDialog()
            return
        }
        // Draw the theme wallpaper fixed behind everything (edge-to-edge, never scrolls)
        runCatching {
            val bg = getBackgroundDrawableForCurrentTheme()
            window?.decorView?.background = bg
            view.setBackgroundColor(Color.TRANSPARENT)
        }
        installAssetBackgrounds(view)
            applyThemeSurfaceColors(view)
        applyAssetFont(view)
        applyTheme3TextColors(view)
        installButtonAnimations(view)
        super.setContentView(view)
        view.alpha = 0f
        view.translationX = dp(22 * pageTransitionDirection).toFloat()
        view.animate()
            .alpha(1f)
            .translationX(0f)
            .setDuration(240)
            .setInterpolator(AccelerateDecelerateInterpolator())
            .start()
        pageTransitionDirection = 1
        view.post { installCardEntranceAnimations(view) }
    }

    private fun installButtonAnimations(view: View) {
        if (view is Button) {
            val background = view.background
            if (background !is RippleDrawable) {
                view.background = RippleDrawable(
                    ColorStateList.valueOf(Color.argb(48, 46, 160, 67)),
                    background,
                    null
                )
            }
            view.addTactilePressAnimation()
        }
        if (view is ViewGroup) {
            for (index in 0 until view.childCount) installButtonAnimations(view.getChildAt(index))
        }
    }

    private fun installCardEntranceAnimations(root: View) {
        if (currentPage !in setOf("dashboard", "dossiers", "archive", "plaintes", "takdimati", "payments", "clients")) return
        var index = 0
        fun animateCards(view: View) {
            if (view.tag == "motion_card") {
                val delay = (index * 38L).coerceAtMost(300L)
                index++
                view.alpha = 0f
                view.translationY = dp(12).toFloat()
                view.animate()
                    .alpha(1f)
                    .translationY(0f)
                    .setStartDelay(delay)
                    .setDuration(260L)
                    .setInterpolator(AccelerateDecelerateInterpolator())
                    .start()
            }

            if (view is ViewGroup) {
                for (childIndex in 0 until view.childCount) animateCards(view.getChildAt(childIndex))
            }
        }
        animateCards(root)
    }

    private fun installAssetBackgrounds(view: View) {
        val pageHint = currentPage.ifBlank { "default" }
        when (view) {
            is Button -> {
                if (view !is CheckBox && view !is RadioButton) {
                    if (view.tag == "theme_background:none") {
                        view.setBackgroundColor(Color.TRANSPARENT)
                    } else {
                        val customAsset = (view.tag as? String)
                            ?.takeIf { it.startsWith("theme_asset:") }
                            ?.removePrefix("theme_asset:")
                        val role = actionButtonRole(view.text?.toString().orEmpty())
                        view.background = customAsset?.let { themeAsset(it, pageHint) }
                            ?: actionButtonBackground(role, pageHint)
                            ?: themeAsset("button", pageHint)
                            ?: roundedSurface(if (maktabiDarkMode) darkModeButtonGreen else bottomGreen)
                    }
                }
            }
            is EditText -> {
                if (view.tag == "theme_background:none") view.setBackgroundColor(Color.TRANSPARENT)
                else {
                    val customAsset = (view.tag as? String)
                        ?.takeIf { it.startsWith("theme_asset:") }
                        ?.removePrefix("theme_asset:")
                    view.background = customAsset?.let { themeAsset(it, pageHint) }
                        ?: themeAsset("input", pageHint)
                        ?: roundedSurface(inputGreen)
                }
            }
            is ImageButton -> {
                if (view.tag == "theme_background:none") {
                    view.setBackgroundColor(Color.TRANSPARENT)
                } else {
                    val customAsset = (view.tag as? String)
                        ?.takeIf { it.startsWith("theme_asset:") }
                        ?.removePrefix("theme_asset:")
                    view.background = customAsset?.let { themeAsset(it, pageHint) }
                        ?: themeAsset("icon_button", pageHint)
                        ?: roundedSurface(bottomGreen)
                }
                view.imageTintList = null
            }
        }
        if (view is ViewGroup) {
            for (index in 0 until view.childCount) installAssetBackgrounds(view.getChildAt(index))
        }
    }

    private fun applyThemeSurfaceColors(view: View) {
        if (!maktabiDarkMode || view is DatePicker || view is TimePicker) return
        when (val background = view.background) {
            is android.graphics.drawable.ColorDrawable -> background.setColor(themedSurfaceColor(background.color))
            is android.graphics.drawable.GradientDrawable -> {
                background.color?.defaultColor?.let { background.setColor(themedSurfaceColor(it)) }
            }
        }
        if (view is ViewGroup) {
            for (index in 0 until view.childCount) applyThemeSurfaceColors(view.getChildAt(index))
        }
    }

    private fun applyTheme3TextColors(view: View) {
        if (view is DatePicker || view is TimePicker) return
        if (view is TextView) {
            val isGold = view.currentTextColor == gold
            val isWhiteException = view.tag == "theme3_text_white"
            val isRedAction = view is Button && actionButtonRole(view.text?.toString().orEmpty()) in setOf("cancel", "delete", "schedule_remove")
            view.setTextColor(when {
                isWhiteException -> Color.WHITE
                isRedAction -> ink
                isGold -> gold
                else -> ink
            })
            if (view is EditText) view.setHintTextColor(if (isWhiteException) Color.WHITE else muted)
        }
        if (view is ViewGroup) {
            for (index in 0 until view.childCount) applyTheme3TextColors(view.getChildAt(index))
        }
    }

    class CardStackLayout(context: android.content.Context, private val cardWidth: Int, private val cardHeight: Int) : FrameLayout(context) {
        private val cards = mutableListOf<View>()
        private var activeIndex = 0
        private var downX = 0f
        private var downY = 0f
        private var dragging = false
        private val horizontalPeek = context.dp(34)

        init {
            clipChildren = false
            clipToPadding = false
        }

        fun addCard(card: View) {
            cards.add(card)
            addView(card, LayoutParams(cardWidth, cardHeight))
            arrange(false)
        }

        override fun onInterceptTouchEvent(event: MotionEvent): Boolean {
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> { downX = event.x; downY = event.y; dragging = false }
                MotionEvent.ACTION_MOVE -> {
                    val horizontal = kotlin.math.abs(event.x - downX) > kotlin.math.abs(event.y - downY)
                    if (horizontal && kotlin.math.abs(event.x - downX) > context.dp(8)) { dragging = true; return true }
                }
            }
            return dragging
        }

        override fun onTouchEvent(event: MotionEvent): Boolean {
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> { downX = event.x; downY = event.y; return true }
                MotionEvent.ACTION_MOVE -> {
                    if (dragging) {
                        val delta = event.x - downX
                        arrangeWhileDragging(delta)
                    }
                    return true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    if (!dragging) return true
                    val delta = event.x - downX
                    if (kotlin.math.abs(delta) > context.dp(70) && cards.size > 1) {
                        if (delta < 0) activeIndex = (activeIndex + 1) % cards.size else activeIndex = (activeIndex - 1 + cards.size) % cards.size
                    }
                    arrange(true)
                    dragging = false
                    return true
                }
            }
            return true
        }

        override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
            setMeasuredDimension(MeasureSpec.getSize(widthMeasureSpec), cardHeight)
            cards.forEach { it.measure(MeasureSpec.makeMeasureSpec(cardWidth, MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(cardHeight, MeasureSpec.EXACTLY)) }
        }

        override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
            val centerLeft = ((right - left) - cardWidth) / 2
            val centerTop = ((bottom - top) - cardHeight) / 2
            cards.forEach { card -> card.layout(centerLeft, centerTop, centerLeft + cardWidth, centerTop + cardHeight) }
            arrange(false)
        }

        private fun arrange(animated: Boolean) {
            if (cards.isEmpty()) return
            cards.forEachIndexed { index, card ->
                var relative = index - activeIndex
                if (relative > cards.size / 2) relative -= cards.size
                if (relative < -cards.size / 2) relative += cards.size
                val visible = kotlin.math.abs(relative) <= 2
                val targetX = relative * horizontalPeek
                val targetScale = 1f
                card.visibility = if (visible) View.VISIBLE else View.INVISIBLE
                card.elevation = 0f
                card.translationX = targetX.toFloat()
                card.rotation = 0f
                card.rotationY = 0f
                card.translationY = 0f
                card.scaleX = targetScale
                card.scaleY = targetScale
                card.alpha = if (relative == 0) 1f else 0.82f
                card.cameraDistance = context.dp(900).toFloat()
                card.z = (cards.size - kotlin.math.abs(relative)).toFloat()
                applyCardBlur(card, if (relative == 0) 0f else 0.8f)
                if (animated) card.animate().translationX(targetX.toFloat()).translationY(0f).rotation(0f).rotationY(0f).scaleX(1f).scaleY(1f).alpha(if (relative == 0) 1f else 0.82f).setDuration(300L).start()
            }
        }

        private fun arrangeWhileDragging(delta: Float) {
            if (cards.size < 2) return
            val progress = (kotlin.math.abs(delta) / width.coerceAtLeast(1)).coerceIn(0f, 1f)
            val direction = if (delta < 0f) 1 else -1
            val incomingIndex = (activeIndex + direction + cards.size) % cards.size
            cards.forEachIndexed { index, card ->
                var relative = index - activeIndex
                if (relative > cards.size / 2) relative -= cards.size
                if (relative < -cards.size / 2) relative += cards.size
                val isActive = index == activeIndex
                val isIncoming = index == incomingIndex
                val scale = 1f
                val targetX = when {
                    isActive -> delta
                    isIncoming -> direction.toFloat() * horizontalPeek * (1f - progress)
                    else -> relative * horizontalPeek.toFloat()
                }
                card.visibility = if (kotlin.math.abs(relative) <= 2) View.VISIBLE else View.INVISIBLE
                card.translationX = targetX
                card.scaleX = scale
                card.scaleY = scale
                card.rotationY = 0f
                card.rotation = 0f
                card.translationY = 0f
                card.alpha = when {
                    isActive -> 1f
                    isIncoming -> 0.82f + (0.18f * progress)
                    else -> 0.82f
                }
                card.elevation = 0f
                card.cameraDistance = context.dp(900).toFloat()
                card.z = if (isActive) cards.size.toFloat() else (cards.size - kotlin.math.abs(relative)).toFloat()
                applyCardBlur(card, if (isActive) 0f else 0.8f * (1f - if (isIncoming) progress else 0f))
            }
        }

        private fun applyCardBlur(card: View, radius: Float) {
            if (android.os.Build.VERSION.SDK_INT >= 31) {
                card.setRenderEffect(if (radius == 0f) null else android.graphics.RenderEffect.createBlurEffect(radius, radius, android.graphics.Shader.TileMode.CLAMP))
            }
        }
    }

    private fun useAuthAccount() {
        account = authAccount
        migrateLegacyDigitalPlatformPassword()
    }

    private fun startFirestoreAccountSync() {
        val userId = firebaseAuth.currentUser?.uid ?: return
        if (!::account.isInitialized) return
        val existingCustomBackground = File(filesDir, BackgroundImageSpec.USER_OVERLAY_FILE)
        if (existingCustomBackground.isFile && !account.contains("customTopBackground")) {
            account.edit()
                .putString("customTopBackground", "internal://${BackgroundImageSpec.USER_OVERLAY_FILE}")
                .apply()
            cachedTopBackgroundOverlay = null
            updateBackgroundForCurrentTheme()
        }
        stopFirestoreAccountSync()
        startInAppNotificationListener()
        val devicePreferences = getSharedPreferences("maktabi_sync_device", MODE_PRIVATE)
        val deviceId = devicePreferences.getString("deviceId", null)
            ?: java.util.UUID.randomUUID().toString().also {
                devicePreferences.edit().putString("deviceId", it).apply()
            }
        firestoreAccountSync = FirestoreAccountSync(
                context = applicationContext,
            userId = userId,
            deviceId = deviceId,
            account = account,
            onRemoteDataApplied = {
                runOnUiThread {
                    if (isFinishing || isDestroyed || firebaseAuth.currentUser?.uid != userId) return@runOnUiThread
                    loadLocalData()
                    applyTextScale()
                    cachedTopBackgroundOverlay = null
                    updateBackgroundForCurrentTheme()
                    if (currentPage in setOf(
                            "dashboard", "dossiers", "archive", "updates", "calendar",
                            "clients", "payments", "reminders", "demandes", "takdimati",
                            "plaintes", "profile"
                        )
                    ) {
                        refreshCurrentPage()
                    }
                    showTransientMessage(
                        "Données mises à jour depuis un autre appareil.",
                        "تم تحديث البيانات من جهاز آخر.",
                        success = true
                    )
                }
            },
            onReady = {
                runOnUiThread {
                    if (!isFinishing && !isDestroyed && firebaseAuth.currentUser?.uid == userId) {
                        showTransientMessage(
                            "Synchronisation cloud activée.",
                            "تم تفعيل المزامنة السحابية.",
                            success = true
                        )
                    }
                }
            },
            onConflict = {
                runOnUiThread {
                    if (!isFinishing && !isDestroyed && firebaseAuth.currentUser?.uid == userId) {
                        showTransientMessage(
                            "Les données locales et cloud diffèrent. Aucune donnée n'a été remplacée; synchronisation en pause.",
                            "بيانات الجهاز والسحابة مختلفة. لم يتم استبدال أي بيانات؛ المزامنة متوقفة مؤقتاً.",
                            success = false
                        )
                    }
                }
            },
            onError = { error ->
                runOnUiThread {
                    if (!isFinishing && !isDestroyed && firebaseAuth.currentUser?.uid == userId) {
                        val detail = error.localizedMessage?.takeIf { it.isNotBlank() } ?: error.javaClass.simpleName
                        showTransientMessage(
                            "Échec de la synchronisation cloud: $detail",
                            "تعذرت المزامنة السحابية: $detail",
                            success = false
                        )
                    }
                }
            }
        ).also { it.start() }
    }

    private fun stopFirestoreAccountSync() {
        firestoreAccountSync?.close()
        firestoreAccountSync = null
        notificationListeners.forEach { it.remove() }
        notificationListeners.clear()
        inAppNotifications.clear()
        adminSentNotifications.clear()
        adminHiddenNotificationIds.clear()
    }

    private fun synchronizeAccountNow() {
        if (!hasFullAccess) {
            showActivationRequiredDialog()
            return
        }
        if (!isUserLoggedIn()) {
            showTransientMessage(
                "Connectez-vous pour synchroniser vos appareils.",
                "سجّل الدخول لمزامنة أجهزتك.",
                success = false
            )
            return
        }
        val sync = firestoreAccountSync
        if (sync == null) {
            showTransientMessage(
                "La synchronisation cloud n'est pas active.",
                "المزامنة السحابية غير مفعلة.",
                success = false
            )
            return
        }
        sync.synchronizeNow { error ->
            runOnUiThread {
                if (error == null) {
                    showTransientMessage(
                        "Synchronisation terminée sur tous vos appareils.",
                        "اكتملت المزامنة مع أجهزتك الأخرى.",
                        success = true
                    )
                } else if (error is IllegalStateException) {
                    showTransientMessage(
                        error.localizedMessage ?: "Une synchronisation est déjà en cours.",
                        error.localizedMessage ?: "المزامنة جارية بالفعل.",
                        success = false
                    )
                }
            }
        }
    }

    private fun startInAppNotificationListener() {
        val email = firebaseAuth.currentUser?.email?.trim()?.lowercase(Locale.ROOT) ?: return
        notificationListeners.forEach { it.remove() }
        notificationListeners.clear()
        inAppNotifications.clear()
        adminSentNotifications.clear()
        adminHiddenNotificationIds.clear()
        val isAdmin = email.equals(notificationAdminEmail, true)
        val inboxQuery: Query = firestore.collection("inAppNotifications").let { query ->
            if (isAdmin) query else query.whereEqualTo("recipientEmail", email)
        }
        notificationListeners += inboxQuery
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    android.util.Log.e("MaktabiNotifications", "Could not load inbox messages.", error)
                    if (currentPage == "notifications") {
                        showTransientMessage(
                            "Impossible de charger les notifications: ${error.localizedMessage ?: "erreur inconnue"}",
                            "تعذر تحميل الإشعارات: ${error.localizedMessage ?: "خطأ غير معروف"}",
                            success = false
                        )
                    }
                    return@addSnapshotListener
                }
                if (snapshot == null || firebaseAuth.currentUser?.email?.equals(email, true) != true) return@addSnapshotListener
                inAppNotifications.clear()
                inAppNotifications.addAll(snapshot.documents.map { notificationFromDocument(it) })
                refreshNotificationPageIfVisible()
            }
        if (isAdmin) {
            notificationListeners += firestore.collection("adminNotificationArchive")
                .whereEqualTo("senderEmail", email)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        android.util.Log.e("MaktabiNotifications", "Could not load sent notification copies.", error)
                        if (currentPage == "notifications") {
                            showTransientMessage(
                                "Impossible de charger les notifications envoyées: ${error.localizedMessage ?: "erreur inconnue"}",
                                "تعذر تحميل الإشعارات المرسلة: ${error.localizedMessage ?: "خطأ غير معروف"}",
                                success = false
                            )
                        }
                        return@addSnapshotListener
                    }
                    if (snapshot == null || firebaseAuth.currentUser?.email?.equals(email, true) != true) return@addSnapshotListener
                    adminSentNotifications.clear()
                    adminSentNotifications.addAll(snapshot.documents.map { notificationFromDocument(it, isSentCopy = true) })
                    refreshNotificationPageIfVisible()
                }
            notificationListeners += firestore.collection("adminNotificationHidden")
                .whereEqualTo("adminEmail", email)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        android.util.Log.e("MaktabiNotifications", "Could not load hidden notification records.", error)
                        if (currentPage == "notifications") {
                            showTransientMessage(
                                "Impossible de charger les notifications masquées: ${error.localizedMessage ?: "erreur inconnue"}",
                                "تعذر تحميل الإشعارات المخفية: ${error.localizedMessage ?: "خطأ غير معروف"}",
                                success = false
                            )
                        }
                        return@addSnapshotListener
                    }
                    if (snapshot == null || firebaseAuth.currentUser?.email?.equals(email, true) != true) return@addSnapshotListener
                    adminHiddenNotificationIds.clear()
                    adminHiddenNotificationIds.addAll(snapshot.documents.map { it.id })
                    refreshNotificationPageIfVisible()
                }
        }
    }

    private fun notificationFromDocument(
        document: com.google.firebase.firestore.DocumentSnapshot,
        isSentCopy: Boolean = false
    ) = InAppNotification(
        id = document.id,
        title = document.getString("title").orEmpty(),
        message = document.getString("message").orEmpty(),
        senderEmail = document.getString("senderEmail").orEmpty(),
        recipientEmail = document.getString("recipientEmail").orEmpty(),
        sentAt = document.getTimestamp("sentAt")?.toDate(),
        isRead = isSentCopy || document.getBoolean("read") == true,
        isSentCopy = isSentCopy
    )

    private fun refreshNotificationPageIfVisible() {
        when (currentPage) {
            "dashboard" -> dashboardNotificationBell?.get()?.let(::updateNotificationBellIndicator)
            "notifications" -> showNotificationsPage(addToHistory = false)
        }
    }

    private fun syncNotificationOptInFromSystemPermission() {
        val email = firebaseAuth.currentUser?.email?.trim()?.lowercase(Locale.ROOT) ?: return
        val enabled = android.os.Build.VERSION.SDK_INT < 33 ||
            checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED
        val state = email to enabled
        if (lastNotificationOptInSync == state) return
        lastNotificationOptInSync = state
        firestore.collection("notificationSubscriptions").document(email)
            .set(
                mapOf(
                    "email" to email,
                    "enabled" to enabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            .addOnFailureListener { error ->
                if (lastNotificationOptInSync == state) lastNotificationOptInSync = null
                android.util.Log.e("MaktabiNotifications", "Could not save notification preference.", error)
                showTransientMessage(
                    "Impossible d'enregistrer l'autorisation de notification: ${error.localizedMessage ?: "erreur inconnue"}",
                    "تعذر حفظ إذن الإشعارات: ${error.localizedMessage ?: "خطأ غير معروف"}",
                    success = false
                )
            }
    }

    private fun normalizeEmailKey(email: String): String = email.trim().lowercase(Locale.ROOT).replace(Regex("[^a-z0-9@._-]+"), "_")

    private fun isUserLoggedIn(): Boolean = firebaseAuth.currentUser != null

    private fun useUserAccount(email: String) {
        val key = normalizeEmailKey(email)
        val userAccount = getSharedPreferences("maktabi_user_$key", MODE_PRIVATE)
        val legacyAccount = getSharedPreferences("maktabi_account", MODE_PRIVATE)
        if (!userAccount.contains("cases") && legacyAccount.getString("email", "").equals(email.trim(), true)) {
            val editor = userAccount.edit()
            listOf("cases", "updates", "caseAttachments", "lawDocuments", "sharedPosts", "workSchedule", "tribunalSchedule", "criminalSchedule", "activityReminders", "first", "last", "email", "phone", "photo", "impots", "casnos", "subscriptions", "rent", "impotsStartDate", "casnosStartDate", "subscriptionsStartDate", "rentStartDate", "impotsPayments", "casnosPayments", "subscriptionsPayments", "rentPayments", "lawyerCategory", "professionalCardNumber", "digitalPlatformUsername", "oathDate", "textScale", "facebookConsent").forEach { name ->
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
        migrateLegacyDigitalPlatformPassword()
        if (legacyAccount.getString("email", "").equals(email.trim(), true)) {
            migrateLegacyDigitalPlatformPassword(legacyAccount)
        }
    }

    private fun digitalPlatformPasswordKey(): String =
        "digitalPlatformPassword:${normalizeEmailKey(account.getString("email", "").orEmpty())}"

    private fun migrateLegacyDigitalPlatformPassword(source: SharedPreferences = account) {
        val legacyPassword = source.getString("digitalPlatformPassword", null) ?: return
        try {
            if (encryptedLocalCredentials.get(digitalPlatformPasswordKey()) == null &&
                legacyPassword.isNotEmpty()
            ) {
                encryptedLocalCredentials.put(digitalPlatformPasswordKey(), legacyPassword)
            }
        } catch (error: java.security.GeneralSecurityException) {
            discardLegacyDigitalPlatformPassword(source, error)
            return
        } catch (error: java.io.IOException) {
            discardLegacyDigitalPlatformPassword(source, error)
            return
        } catch (error: IllegalArgumentException) {
            discardLegacyDigitalPlatformPassword(source, error)
            return
        } catch (error: IllegalStateException) {
            discardLegacyDigitalPlatformPassword(source, error)
            return
        }
        if (!source.edit().remove("digitalPlatformPassword").commit()) {
            showTransientMessage(
                "The saved platform password could not be removed from unencrypted storage.",
                "تعذر حذف كلمة مرور المنصة من التخزين غير المشفر.",
                success = false
            )
        }
    }

    private fun discardLegacyDigitalPlatformPassword(source: SharedPreferences, error: Exception) {
        val removed = source.edit().remove("digitalPlatformPassword").commit()
        val detail = error.localizedMessage?.let { " $it" }.orEmpty()
        val message = if (removed) {
            "The saved platform password could not be encrypted and was removed. Please enter it again.$detail"
        } else {
            "The saved platform password could not be encrypted or removed. Please remove it from the profile.$detail"
        }
        showTransientMessage(
            message,
            if (removed) "تعذر تشفير كلمة مرور المنصة، وتم حذفها. يرجى إدخالها مجددا.$detail"
            else "تعذر تشفير كلمة مرور المنصة أو حذفها. يرجى حذفها من الملف الشخصي.$detail",
            success = false
        )
    }

    private fun readDigitalPlatformPassword(): String = try {
        encryptedLocalCredentials.get(digitalPlatformPasswordKey()).orEmpty()
    } catch (error: java.security.GeneralSecurityException) {
        reportDigitalPlatformCredentialReadError(error)
        ""
    } catch (error: java.io.IOException) {
        reportDigitalPlatformCredentialReadError(error)
        ""
    } catch (error: IllegalArgumentException) {
        reportDigitalPlatformCredentialReadError(error)
        ""
    } catch (error: IllegalStateException) {
        reportDigitalPlatformCredentialReadError(error)
        ""
    }

    private fun reportDigitalPlatformCredentialReadError(error: Exception) {
        val detail = error.localizedMessage?.let { " $it" }.orEmpty()
        showTransientMessage(
            "Could not read the encrypted platform password. Enter it again.$detail",
            "تعذرت قراءة كلمة مرور المنصة المشفرة. يرجى إدخالها مجددا.$detail",
            success = false
        )
    }

    private fun saveDigitalPlatformPassword(value: String): Boolean {
        return try {
            encryptedLocalCredentials.put(digitalPlatformPasswordKey(), value)
            true
        } catch (error: java.security.GeneralSecurityException) {
            reportDigitalPlatformCredentialReadError(error)
            false
        } catch (error: java.io.IOException) {
            reportDigitalPlatformCredentialReadError(error)
            false
        } catch (error: IllegalArgumentException) {
            reportDigitalPlatformCredentialReadError(error)
            false
        } catch (error: IllegalStateException) {
            reportDigitalPlatformCredentialReadError(error)
            false
        }
    }

    private fun refreshCounts() {
        currentCases = caseRecords.count { !it.disposed }
        archivedCases = caseRecords.count { it.disposed }
        hearingCount = caseRecords.count { !it.disposed && (it.hearingDate.isNotBlank() || caseUpdates[caseKey(it)].orEmpty().isNotEmpty()) }
        clientCount = caseRecords.flatMap { caseClients(it) }.distinct().count()
        paymentCount = payments.size
    }

    private fun loadLocalData() {
        caseRecords.clear()
        caseUpdates.clear()
        caseReminders.clear()
        recoursAudiences.clear()
        recoursAudienceUpdates.clear()
        recoursAudienceNotes.clear()
        recoursAudienceReminders.clear()
        val cases = account.getString("cases", "")
            if (!cases.isNullOrBlank()) runCatching {
                val array = JSONArray(cases)
                for (index in 0 until array.length()) {
                val item = array.getJSONObject(index)
                caseRecords.add(CaseRecord(item.optString("number"), item.optString("year"), item.optString("title"), item.optString("client"), item.optString("phone"), item.optString("adverse"), item.optString("lawyer"), item.optString("jurisdiction"), item.optString("type"), item.optBoolean("disposed"), item.optString("hearingDate"), item.optString("birthday"), item.optString("father"), item.optString("mother"), item.optString("adverseFirst"), item.optString("adverseLast"), item.optString("adverseStatus"), item.optString("indexNumber"), item.optString("indexYear"), item.optString("wilaya"), item.optString("daira"), item.optString("commune"), item.optString("address"), item.optString("articleText"), item.optString("clientPosition"), item.optString("adversePosition"), item.optString("clientEmail"), item.optString("manualJudgeNames"), item.optString("closedScheduleDate"), item.optString("closedJudgeNames"), item.optString("closedScheduleTime"), item.optString("closedScheduleRoom"), item.optString("originalCaseNumber"), item.optString("originalCaseYear"), item.optString("originalDeliberationReason"), item.optString("originalDeliberationDate"), item.optString("notificationDate"), item.optBoolean("deadlineArchived")))
            }
        }
        val savedRecoursAudiences = account.getString("recoursAudiences", "")
        if (!savedRecoursAudiences.isNullOrBlank()) runCatching {
            val array = JSONArray(savedRecoursAudiences)
            for (index in 0 until array.length()) {
                val item = array.getJSONObject(index)
                recoursAudiences.add(
                    RecoursAudience(
                        item.optString("id"),
                        item.optString("caseNumber"),
                        item.optString("startDate"),
                        item.optString("hearingDate"),
                        item.optString("jurisdiction"),
                        item.optString("title"),
                        item.optString("client"),
                        item.optString("adverse"),
                        item.optString("adverseFirst"),
                        item.optString("adverseLast"),
                        item.optString("type"),
                        item.optString("sourceCaseKey"),
                        item.optBoolean("archived"),
                        item.optBoolean("awaitingSchedule"),
                        item.optBoolean("isAppeal", item.optBoolean("awaitingSchedule")),
                        item.optString("wilaya"),
                        item.optString("prosecutionAppealDate")
                    )
                )
            }
        }
        val savedRecoursUpdates = account.getString("recoursAudienceUpdates", "")
        if (!savedRecoursUpdates.isNullOrBlank()) runCatching {
            val objectData = JSONObject(savedRecoursUpdates)
            objectData.keys().forEach { id ->
                val array = objectData.getJSONArray(id)
                recoursAudienceUpdates[id] = MutableList(array.length()) { index ->
                    val item = array.getJSONObject(index)
                    CaseUpdate(item.optString("date"), item.optString("status"), item.optString("reason"))
                }
            }
        }
        val savedRecoursNotes = account.getString("recoursAudienceNotes", "")
        if (!savedRecoursNotes.isNullOrBlank()) runCatching {
            val objectData = JSONObject(savedRecoursNotes)
            objectData.keys().forEach { id -> recoursAudienceNotes[id] = objectData.optString(id) }
        }
        val savedRecoursReminders = account.getString("recoursAudienceReminders", "")
        if (!savedRecoursReminders.isNullOrBlank()) runCatching {
            val objectData = JSONObject(savedRecoursReminders)
            objectData.keys().forEach { id -> recoursAudienceReminders[id] = objectData.optString(id) }
        }
        val savedCaseReminders = account.getString("caseReminders", "")
        if (!savedCaseReminders.isNullOrBlank()) runCatching {
            val objectData = JSONObject(savedCaseReminders)
            objectData.keys().forEach { key ->
                val reminder = objectData.getJSONObject(key)
                caseReminders[key] = Reminder(reminder.optBoolean("enabled"), reminder.optString("leadTime"))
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
                    val name = item.optString("name")
                    CaseAttachment(name, item.optString("uri"), item.optString("type"), item.optString("title", name))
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
                val paidDates = if (item.has("paidDates")) {
                    val dates = item.getJSONArray("paidDates")
                    List(paidAmounts.size) { dates.optString(it) }
                } else {
                    List(paidAmounts.size) {
                        if (item.optBoolean("dateForPaid")) item.optString("date") else ""
                    }
                }
                payments.add(Payment(
                    item.optString("client"),
                    item.optString("caseNumber"),
                    item.optString("caseYear"),
                    item.optString("indexNumber"),
                    item.optString("indexYear"),
                    item.optLong("amount"),
                    paidAmounts,
                    item.optString("date"),
                    item.optBoolean("dateForAmount"),
                    item.optBoolean("dateForPaid"),
                    item.optBoolean("isComplaint"),
                    paidDates
                ))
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
                activityReminders.add(ActivityReminder(
                    item.optString("text"),
                    item.optString("dateTime"),
                    item.optBoolean("enabled", true),
                    item.optString("id").ifBlank { java.util.UUID.randomUUID().toString() }
                ))
            }
        }
        demandes.clear()
        val savedDemandes = account.getString("demandes", "")
        if (!savedDemandes.isNullOrBlank()) runCatching {
            val array = JSONArray(savedDemandes)
            for (index in 0 until array.length()) {
                val item = array.opt(index)
                if (item is JSONObject) demandes.add(
                    Demande(item.optString("text"), item.optString("date"), item.optString("reminderId"))
                )
                else demandes.add(Demande(item.toString()))
            }
        }
        caseNotes.clear()
        val savedCaseNotes = account.getString("caseNotes", "")
        if (!savedCaseNotes.isNullOrBlank()) runCatching {
            val objectData = JSONObject(savedCaseNotes)
            objectData.keys().forEach { key -> caseNotes[key] = objectData.optString(key) }
        }
        workSchedule.clear()
        tribunalSchedule.clear()
        criminalScheduleWeeks.clear()
        criminalDraftWeeks.clear()
        criminalCycleArchives.clear()
        criminalCycleStartDate = ""
        criminalCycleEndDate = ""
        criminalCycleTitle = ""
        criminalDraftCycleTitle = ""
        criminalDeferredCases.clear()
        criminalDraftDeferredCases.clear()
        criminalDeferredCharge = ""
        criminalDraftDeferredCharge = ""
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
        criminalCycleTitle = account.getString("criminalCycleTitle", "") ?: ""
        criminalDeferredCharge = account.getString("criminalDeferredCharge", "") ?: ""
        val savedDeferredCases = account.getString("criminalDeferredCases", "")
        if (!savedDeferredCases.isNullOrBlank()) runCatching {
            val cases = JSONArray(savedDeferredCases)
            for (index in 0 until cases.length()) {
                val item = cases.getJSONObject(index)
                criminalDeferredCases.add(
                    DeferredCriminalCase(
                        item.optString("accused"),
                        item.optString("status", "غ موقوف"),
                        item.optString("caseKey"),
                        item.optInt("rowNumber"),
                        item.optString("postponementDate"),
                        item.optString("charge"),
                        item.optJSONArray("accusedStatuses")?.let { statuses ->
                            List(statuses.length()) { statusIndex -> canonicalAccusedStatus(statuses.optString(statusIndex)) }
                        }.orEmpty()
                    )
                )
            }
        }
        val savedCriminalArchives = account.getString("criminalCycleArchives", "")
        if (!savedCriminalArchives.isNullOrBlank()) runCatching {
            val archives = JSONArray(savedCriminalArchives)
            for (index in 0 until archives.length()) {
                val item = archives.getJSONObject(index)
                val weeks = parseCriminalWeeks(item.optJSONArray("weeks") ?: JSONArray())
                val deferred = item.optJSONArray("deferredCases") ?: JSONArray()
                criminalCycleArchives.add(
                    CriminalCycleArchive(
                        item.optString("id").ifBlank { java.util.UUID.randomUUID().toString() },
                        item.optString("title"),
                        item.optString("startDate"),
                        item.optString("endDate"),
                        weeks,
                        item.optString("deferredCharge"),
                        List(deferred.length()) { deferred.getJSONObject(it).let { case ->
                            DeferredCriminalCase(
                                case.optString("accused"),
                                case.optString("status", "غ موقوف"),
                                case.optString("caseKey"),
                                case.optInt("rowNumber"),
                                case.optString("postponementDate"),
                                case.optString("charge"),
                                case.optJSONArray("accusedStatuses")?.let { statuses ->
                                    List(statuses.length()) { statusIndex -> canonicalAccusedStatus(statuses.optString(statusIndex)) }
                                }.orEmpty()
                            )
                        } }
                    )
                )
            }
        }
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
                        CriminalEntry(
                            entry.optString("accused"),
                            entry.optString("status"),
                            entry.optString("charge"),
                            parseCriminalAccusedStatuses(entry),
                            entry.optString("id").ifBlank { java.util.UUID.randomUUID().toString() }
                        )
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
                    CriminalEntry(
                        entry.optString("accused"),
                        entry.optString("status"),
                        entry.optString("charge"),
                        parseCriminalAccusedStatuses(entry),
                        entry.optString("id").ifBlank { java.util.UUID.randomUUID().toString() }
                    )
                }
            }
            criminalScheduleWeeks.add(week)
        }
        loadComplaints()
        val reconciledHearingDates = caseRecords.mapIndexedNotNull { index, record ->
            if (record.disposed) return@mapIndexedNotNull null
            val updateDates = caseUpdates[caseKey(record)].orEmpty()
                .filterNot(::isDeliberationUpdate)
                .map { it.date }
            val currentDate = ScheduleInfoMatcher.currentHearingDate(record.hearingDate, updateDates)
                ?: return@mapIndexedNotNull null
            if (currentDate == record.hearingDate) return@mapIndexedNotNull null
            caseRecords[index] = record.copy(hearingDate = currentDate)
            true
        }
        if (reconciledHearingDates.isNotEmpty()) saveLocalData()
        ensureClientNumbers()
        refreshCounts()
        rescheduleNotificationAlarms()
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
                put("number", record.number); put("year", record.year); put("title", record.title); put("client", record.client); put("phone", record.phone); put("adverse", record.adverse); put("lawyer", record.lawyer); put("jurisdiction", record.jurisdiction); put("type", record.type); put("disposed", record.disposed); put("hearingDate", record.hearingDate); put("birthday", record.birthday); put("father", record.father); put("mother", record.mother); put("adverseFirst", record.adverseFirst); put("adverseLast", record.adverseLast); put("adverseStatus", record.adverseStatus); put("indexNumber", record.indexNumber); put("indexYear", record.indexYear); put("wilaya", record.wilaya); put("daira", record.daira); put("commune", record.commune); put("address", record.address); put("articleText", record.articleText); put("clientPosition", record.clientPosition); put("adversePosition", record.adversePosition); put("clientEmail", record.clientEmail); put("manualJudgeNames", record.manualJudgeNames); put("closedScheduleDate", record.closedScheduleDate); put("closedJudgeNames", record.closedJudgeNames); put("closedScheduleTime", record.closedScheduleTime); put("closedScheduleRoom", record.closedScheduleRoom); put("originalCaseNumber", record.originalCaseNumber); put("originalCaseYear", record.originalCaseYear); put("originalDeliberationReason", record.originalDeliberationReason); put("originalDeliberationDate", record.originalDeliberationDate); put("notificationDate", record.notificationDate); put("deadlineArchived", record.deadlineArchived)
            })
        }
        val updates = JSONObject()
        caseUpdates.forEach { (key, values) ->
            val array = JSONArray()
            values.forEach { update -> array.put(JSONObject().apply { put("date", update.date); put("status", update.status); put("reason", update.reason) }) }
            updates.put(key, array)
        }
        val savedRecoursAudiences = JSONArray()
        recoursAudiences.forEach { audience ->
            savedRecoursAudiences.put(JSONObject().apply {
                put("id", audience.id)
                put("caseNumber", audience.caseNumber)
                put("startDate", audience.startDate)
                put("hearingDate", audience.hearingDate)
                put("jurisdiction", audience.jurisdiction)
                put("title", audience.title)
                put("client", audience.client)
                put("adverse", audience.adverse)
                put("adverseFirst", audience.adverseFirst)
                put("adverseLast", audience.adverseLast)
                put("type", audience.type)
                put("sourceCaseKey", audience.sourceCaseKey)
                put("archived", audience.archived)
                put("awaitingSchedule", audience.awaitingSchedule)
                put("isAppeal", audience.isAppeal)
                put("wilaya", audience.wilaya)
                put("prosecutionAppealDate", audience.prosecutionAppealDate)
            })
        }
        val savedRecoursUpdates = JSONObject()
        recoursAudienceUpdates.forEach { (id, values) ->
            savedRecoursUpdates.put(id, JSONArray().apply {
                values.forEach { update ->
                    put(JSONObject().apply { put("date", update.date); put("status", update.status); put("reason", update.reason) })
                }
            })
        }
        account.edit()
            .putString("cases", cases.toString())
            .putString("updates", updates.toString())
            .putString("clientNumbers", clientNumbersJson().toString())
            .putString("recoursAudiences", savedRecoursAudiences.toString())
            .putString("recoursAudienceUpdates", savedRecoursUpdates.toString())
            .putString("recoursAudienceNotes", JSONObject().apply { recoursAudienceNotes.forEach { (id, note) -> put(id, note) } }.toString())
            .putString("recoursAudienceReminders", JSONObject().apply { recoursAudienceReminders.forEach { (id, reminder) -> put(id, reminder) } }.toString())
            .putString("caseReminders", JSONObject().apply {
                caseReminders.forEach { (key, reminder) ->
                    put(key, JSONObject().apply { put("enabled", reminder.enabled); put("leadTime", reminder.leadTime) })
                }
            }.toString())
            .apply()
        val attachments = JSONObject()
        caseAttachments.forEach { (key, values) ->
            attachments.put(key, JSONArray().apply {
                values.forEach { attachment -> put(JSONObject().apply { put("name", attachment.name); put("uri", attachment.uri); put("type", attachment.type); put("title", attachment.title) }) }
            })
        }
        account.edit().putString("caseAttachments", attachments.toString()).apply()
        val laws = JSONArray()
        lawDocuments.filter { !it.uri.startsWith("asset://laws/") }.forEach { law -> laws.put(JSONObject().apply { put("title", law.title); put("uri", law.uri) }) }
        val posts = JSONArray()
        sharedPosts.takeLast(20).forEach { post -> posts.put(JSONObject().apply { put("text", post.text); put("uri", post.uri); put("type", post.type) }) }
        account.edit().putString("lawDocuments", laws.toString()).putString("sharedPosts", posts.toString()).apply()
        val savedPayments = JSONArray()
        payments.forEach { payment -> savedPayments.put(JSONObject().apply { put("client", payment.client); put("caseNumber", payment.caseNumber); put("caseYear", payment.caseYear); put("indexNumber", payment.indexNumber); put("indexYear", payment.indexYear); put("amount", payment.amount); put("paidAmounts", JSONArray(payment.paidAmounts)); put("paidDates", JSONArray(payment.paidDates)); put("date", payment.date); put("dateForAmount", payment.dateForAmount); put("dateForPaid", payment.dateForPaid); put("isComplaint", payment.isComplaint) }) }
        account.edit().putString("payments", savedPayments.toString()).apply()
        val savedExpenses = JSONArray()
        expenses.forEach { expense -> savedExpenses.put(JSONObject().apply { put("purpose", expense.purpose); put("amount", expense.amount) }) }
        account.edit().putString("expenses", savedExpenses.toString()).apply()
        val savedActivityReminders = JSONArray()
        activityReminders.forEach { reminder -> savedActivityReminders.put(JSONObject().apply { put("text", reminder.text); put("dateTime", reminder.dateTime); put("enabled", reminder.enabled); put("id", reminder.id) }) }
        val savedDemandes = JSONArray().apply {
            demandes.forEach { demande ->
                put(JSONObject().apply {
                    put("text", demande.text)
                    put("date", demande.date)
                    put("reminderId", demande.reminderId)
                })
            }
        }
        account.edit().putString("activityReminders", savedActivityReminders.toString()).putString("demandes", savedDemandes.toString()).remove("defaultReminderIntervalMillis").apply()
        account.edit().putString("caseNotes", JSONObject().apply { caseNotes.forEach { (key, note) -> put(key, note) } }.toString()).apply()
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
                                entries.forEach { entry ->
                                    put(JSONObject().apply {
                                        put("accused", entry.accused)
                                        put("status", entry.status)
                                        put("charge", entry.charge)
                                        put("accusedStatuses", JSONArray(entry.accusedStatuses))
                                        put("id", entry.id)
                                    })
                                }
                            }) }
                        })
                    })
                }
            })
        }
        val savedDeferredCases = JSONArray().apply {
            criminalDeferredCases.forEach { case ->
                put(JSONObject().apply {
                    put("accused", case.accused)
                    put("status", case.status)
                    put("caseKey", case.caseKey)
                    put("rowNumber", case.rowNumber)
                    put("postponementDate", case.postponementDate)
                    put("charge", case.charge)
                    put("accusedStatuses", JSONArray(case.accusedStatuses))
                })
            }
        }
        val savedCriminalArchives = JSONArray().apply {
            criminalCycleArchives.forEach { archive ->
                put(JSONObject().apply {
                    put("id", archive.id)
                    put("title", archive.title)
                    put("startDate", archive.startDate)
                    put("endDate", archive.endDate)
                    put("weeks", criminalWeeksToJson(archive.weeks))
                    put("deferredCharge", archive.deferredCharge)
                    put("deferredCases", JSONArray().apply {
                        archive.deferredCases.forEach { case ->
                            put(JSONObject().apply {
                                put("accused", case.accused)
                                put("status", case.status)
                                put("caseKey", case.caseKey)
                                put("rowNumber", case.rowNumber)
                                put("postponementDate", case.postponementDate)
                                put("charge", case.charge)
                                put("accusedStatuses", JSONArray(case.accusedStatuses))
                            })
                        }
                    })
                })
            }
        }
        account.edit()
            .putString("workSchedule", savedSchedule.toString())
            .putString("tribunalSchedule", savedTribunalSchedule.toString())
            .putString("criminalScheduleWeeks", savedCriminalSchedule.toString())
            .putString("criminalCycleStartDate", criminalCycleStartDate)
            .putString("criminalCycleEndDate", criminalCycleEndDate)
            .putString("criminalCycleTitle", criminalCycleTitle)
            .putString("criminalDeferredCharge", criminalDeferredCharge)
            .putString("criminalDeferredCases", savedDeferredCases.toString())
            .putString("criminalCycleArchives", savedCriminalArchives.toString())
            .apply()
        saveComplaints()
        refreshCounts()
    }

    private fun applyTextScale() {
        resources.configuration.fontScale = account.getFloat("textScale", 1f)
        resources.updateConfiguration(resources.configuration, resources.displayMetrics)
    }

    private fun showTextSizeSettings() {
        val choices = arrayOf(languageText("S - Petit", "صغير"), languageText("M - Moyen", "متوسط"), languageText("L - Grand", "كبير"))
        val currentScale = account.getFloat("textScale", 1f)
        val checked = when {
            currentScale < 0.95f -> 0
            currentScale > 1.05f -> 2
            else -> 1
        }
        val dialog = PopupDialogBuilder(this)
            .setTitle(languageText("Taille du texte", "حجم النص"))
            .setSingleChoiceItems(choices, checked) { choiceDialog, selected ->
                val scale = when (selected) { 0 -> 0.82f; 2 -> 1.25f; else -> 1f }
                account.edit().putFloat("textScale", scale).apply()
                applyTextScale()
                choiceDialog.dismiss()
                refreshCurrentPage()
            }
            .setNegativeButton(languageText("Annuler", "إلغاء"), null)
            .create()
        prepareDialogWindow(dialog, "settings")
        dialog.setOnShowListener {
            styleTheme2Dialog(dialog)
            prepareDialogWindow(dialog, "settings")
            centerDialogAction(dialog, AlertDialog.BUTTON_NEGATIVE)
        }
        dialog.show()
    }

    /** Paints status/navigation bars to match the current theme. */
    private fun applyThemeBars() {
        runCatching {
            window?.statusBarColor = Color.TRANSPARENT
            window?.navigationBarColor = Color.TRANSPARENT
            var flags = View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
            if (!maktabiDarkMode) {
                flags = flags or View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
            }
            window?.decorView?.systemUiVisibility = flags
        }
    }

    private fun showLanguageSettings() {
        val choices = arrayOf("Français", "العربية")
        val current = currentLanguage()
        val checked = if (current == LANG_AR) 1 else 0
        val dialog = PopupDialogBuilder(this)
            .setTitle(languageText("Langue", "اللغة"))
            .setSingleChoiceItems(choices, checked) { choiceDialog, selected ->
                val lang = if (selected == 0) LANG_FR else LANG_AR
                getSharedPreferences("maktabi_prefs", MODE_PRIVATE).edit().putString("language", lang).apply()
                choiceDialog.dismiss()
                refreshCurrentPage()
            }
            .setNegativeButton(languageText("Annuler", "إلغاء"), null)
            .create()
        prepareDialogWindow(dialog, "settings")
        dialog.setOnShowListener {
            styleTheme2Dialog(dialog)
            prepareDialogWindow(dialog, "settings")
            centerDialogAction(dialog, AlertDialog.BUTTON_NEGATIVE)
            fun center(view: View) {
                if (view is TextView) view.gravity = Gravity.CENTER
                if (view is ViewGroup) for (index in 0 until view.childCount) center(view.getChildAt(index))
            }
            dialog.window?.decorView?.let { center(it) }
        }
        dialog.show()
    }

    private fun refreshCurrentPage() {
        updateBackgroundForCurrentTheme()
        when (currentPage) {
            "dashboard" -> showDashboard()
            "notifications" -> showNotificationsPage(false)
            "activation_codes" -> showActivationCodesPage(false)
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
            "recours" -> selectedRecoursAudience?.let { showRecoursDetails(it) } ?: showDashboard()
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
        toast(languageText("Publication ajoutée à Maktabi", "تمت إضافة المنشور إلى مكتبي"))
        return true
    }



    private fun showWelcome() {
        currentPage = "welcome"
        pageHistory.clear()
        val root = FrameLayout(this)
        val screenHeightDp = resources.configuration.screenHeightDp
        val topInset = ((screenHeightDp - 600) / 2).coerceIn(16, 230)
        val spacingScale = ((screenHeightDp - 400) / 280f).coerceIn(0.3f, 1f)
        val welcomeGap: (Int) -> Int = { dp((it * spacingScale).toInt()) }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(28), dp(topInset), dp(28), welcomeGap(20))
            setBackgroundColor(Color.TRANSPARENT)
        }
        val logo = ImageView(this).apply {
            setImageResource(R.drawable.maktabi_logo)
            scaleType = ImageView.ScaleType.CENTER_INSIDE
        }
        content.addView(logo, LinearLayout.LayoutParams(dp(140), dp(80)))
        lateinit var welcomeForm: LinearLayout
        val form = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            addView(label("Maktabi", 40, Color.WHITE, true).apply {
                gravity = Gravity.CENTER
                tag = "theme3_text_white"
            })
            val email = EditText(this@MainActivity).apply {
                gravity = Gravity.CENTER
                hint = languageText("Email", "بريد إلكتروني")
                setSingleLine(true)
                setText(if (account.getBoolean("remember", false)) account.getString("email", "") else "") }
            val password = EditText(this@MainActivity).apply {
                gravity = Gravity.CENTER
                hint = languageText("Mot de passe", "كلمة المرور");
                inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
                setSingleLine(true)
            }
            val remember = CheckBox(this@MainActivity).apply {
                isChecked = account.getBoolean("remember", false)
                background = null
            }.applyLanguageDirection()
            addView(authInput(email), marginParams(0, welcomeGap(20), 0, 0))
            addView(credentialInputRow(authInput(password), isPassword = true), marginParams(0, 0, 0, 0))
            val rememberContainer = LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(-1, -2)
                gravity = if (currentLanguage() == LANG_AR) Gravity.RIGHT else Gravity.LEFT
                layoutDirection = if (currentLanguage() == LANG_AR) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
                if (currentLanguage() == LANG_AR) {
                    addView(remember, LinearLayout.LayoutParams(dp(40), -2))
                    addView(TextView(this@MainActivity).apply { text = "تذكرني"; textSize = 16f; setTextColor(ink); gravity = Gravity.CENTER_VERTICAL or Gravity.START }, LinearLayout.LayoutParams(-2, -2))
                } else {
                    remember.text = "Se souvenir de moi"
                    addView(remember)
                }
            }
            addView(rememberContainer, marginParams(0, welcomeGap(10), 0, 0))
            val forgot = TextView(this@MainActivity).apply { text = languageText("Mot de passe oublié ? Cliquez ici", "نسيت كلمة المرور؟ اضغط هنا"); textSize = 12f; setTextColor(Color.rgb(45, 104, 211)); visibility = View.GONE; gravity = Gravity.CENTER; setOnClickListener { showForgotPassword() } }
            addView(Button(this@MainActivity).apply {
                text = languageText("Se connecter", "دخول")
                setTextColor(ink)
                background = roundedSurface(accentColor())
                elevation = dp(2).toFloat()
                addTactilePressAnimation()
                setOnClickListener {
                    val emailText = email.text.toString().trim()
                    val passwordText = password.text.toString()
                    if (!validEmail(emailText) || passwordText.isEmpty()) {
                        showTransientMessage("Email ou mot de passe incorrect", "البريد الإلكتروني أو كلمة المرور غير صحيحة")
                    } else {
                        firebaseAuth.signInWithEmailAndPassword(emailText, passwordText)
                            .addOnSuccessListener {
                                authAccount.edit().putString("email", emailText).remove("password").putBoolean("remember", remember.isChecked).apply()
                                useUserAccount(emailText)
                                loadLocalData()
                                refreshAccountAccess {
                                    showTransientMessage("Connexion réussie", "تم تسجيل الدخول بنجاح")
                                    requestAppPermissions()
                                    animateWelcomeExit(root, logo, welcomeForm)
                                }
                            }
                            .addOnFailureListener { error ->
                                forgot.visibility = View.VISIBLE
                                showFirebaseAuthError(error)
                            }
                    }
                }
            }, LinearLayout.LayoutParams(-1, dp(56)).apply {
                topMargin = welcomeGap(16)
            })
            addView(forgot, marginParams(0, 6, 0, 0))
            addView(Button(this@MainActivity).apply {
                text = languageText("S'inscrire", "تسجيل")
                setTextColor(ink)
                background = roundedSurface(bottomGreen)
                elevation = dp(2).toFloat()
                addTactilePressAnimation()
                setOnClickListener { showRegistration() }
            }, LinearLayout.LayoutParams(-1, dp(56)).apply{
                topMargin = welcomeGap(10)
            })
        }
        welcomeForm = form
        content.addView(form, LinearLayout.LayoutParams(-1, -2).apply {
            gravity = Gravity.CENTER
            topMargin = welcomeGap(8)
        })
        val scrollView = ScrollView(this).apply {
            isFillViewport = true
            clipToPadding = false
            addView(content, FrameLayout.LayoutParams(-1, -2))
        }
        root.addView(scrollView, FrameLayout.LayoutParams(-1, -1))
        window.setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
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

    private fun showFirebaseAuthError(error: Exception) {
        val message = when (error) {
            is FirebaseAuthWeakPasswordException -> languageText(
                "Le mot de passe doit contenir au moins 8 caractères, une majuscule, une minuscule, un chiffre et un symbole.",
                "يجب أن تتكون كلمة المرور من 8 أحرف على الأقل، وتشمل حرفاً كبيراً وحرفاً صغيراً ورقماً ورمزاً."
            )
            is FirebaseAuthUserCollisionException -> languageText("Cette adresse email est déjà utilisée.", "هذا البريد الإلكتروني مستخدم بالفعل.")
            is FirebaseAuthInvalidCredentialsException -> languageText("Email ou mot de passe incorrect.", "البريد الإلكتروني أو كلمة المرور غير صحيحة.")
            else -> error.localizedMessage?.takeIf { it.isNotBlank() }
                ?: languageText("Échec de l'authentification.", "فشلت عملية المصادقة.")
        }
        showTransientMessage(message, message, success = false)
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
        val showFr = currentLanguage() != LANG_AR
        val showAr = currentLanguage() != LANG_FR
        if (showFr) addView(label(frenchLabel, 16, ink, false).apply { gravity = Gravity.LEFT }, LinearLayout.LayoutParams(0, -2, 1f))
        addView(label(value, 18, ink, true).apply {
            gravity = Gravity.CENTER
            onValueClick?.let { setOnClickListener { it() } }
        }, LinearLayout.LayoutParams(0, -2, if (showFr && showAr) 1.3f else 1.5f))
        if (showAr) addView(label(arabicLabel, 16, ink, false).apply { gravity = Gravity.RIGHT; textDirection = View.TEXT_DIRECTION_RTL }, LinearLayout.LayoutParams(0, -2, 1f))
    }

    private fun clientDetailsButton(client: String): View = Button(this).apply {
        text = displayClientName(client)
        textSize = 20f
        isAllCaps = false
        setTextColor(ink)
        background = roundedSurface(popupGreen)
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
            setPadding(dp(28), dp(20), dp(28), dp(24))
            setBackgroundColor(Color.TRANSPARENT)
            addView(ImageView(this@MainActivity).apply { setImageResource(R.drawable.maktabi_logo); scaleType = ImageView.ScaleType.CENTER_INSIDE }, LinearLayout.LayoutParams(dp(120), dp(72)))
            addView(label("Maktabi", 28, ink, true).apply { gravity = Gravity.CENTER }, marginParams(0, 6, 0, 2))
            addView(label(languageText("Inscription", "تسجيل"), 18, ink, true).apply { gravity = Gravity.CENTER })
            val first = EditText(this@MainActivity).apply { hint = languageText("Prénom", "الاسم") }
            val last = EditText(this@MainActivity).apply { hint = languageText("Nom", "اللقب") }
            val email = EditText(this@MainActivity).apply {
                hint = languageText("Email", "بريد إلكتروني")
                inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
            }
            val phone = EditText(this@MainActivity).apply { hint = languageText("Téléphone", "الهاتف"); inputType = InputType.TYPE_CLASS_PHONE }
            val password = EditText(this@MainActivity).apply { hint = languageText("Mot de passe", "كلمة المرور"); inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD }
            val confirm = EditText(this@MainActivity).apply { hint = languageText("Confirmer le mot de passe", "تأكيد كلمة المرور"); inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD }
            val genderGroup = RadioGroup(this@MainActivity).apply {
                orientation = RadioGroup.HORIZONTAL
                gravity = Gravity.CENTER
                layoutDirection = if (currentLanguage() == LANG_AR) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
                addView(RadioButton(this@MainActivity).apply {
                    id = View.generateViewId()
                    text = languageText("Homme", "رجل")
                    isChecked = true
                    gravity = Gravity.CENTER
                }.applyLanguageDirection(), LinearLayout.LayoutParams(0, -2, 1f))
                addView(RadioButton(this@MainActivity).apply {
                    id = View.generateViewId()
                    text = languageText("Femme", "امرأة")
                    gravity = Gravity.CENTER
                }.applyLanguageDirection(), LinearLayout.LayoutParams(0, -2, 1f))
            }
            listOf(first, last).forEach { addView(authInput(it), marginParams(0, 6, 0, 0)) }
            addView(genderGroup, marginParams(0, 4, 0, 0))
            addView(authInput(phone), marginParams(0, 4, 0, 0))
            addView(authInput(email), marginParams(0, 6, 0, 0))
            addView(credentialInputRow(authInput(password), isPassword = true), marginParams(0, 6, 0, 0))
            addView(bilingualLabel(
                "8 caractères minimum, avec une majuscule, une minuscule, un chiffre et un symbole.",
                "8 أحرف على الأقل، مع حرف كبير وحرف صغير ورقم ورمز.",
                12,
                muted,
                false
            ), marginParams(0, 4, 0, 0))
            addView(credentialInputRow(authInput(confirm), isPassword = true), marginParams(0, 6, 0, 0))
            addView(Button(this@MainActivity).apply {
                text = languageText("S'inscrire", "تسجيل")
                setTextColor(ink)
                background = roundedSurface(bottomGreen)
                elevation = dp(2).toFloat()
                isAllCaps = false
                maxLines = 2
                setPadding(dp(16), dp(10), dp(16), dp(10))
                setOnClickListener {
                    val registeredEmail = email.text.toString().trim()
                    when {
                        !validEmail(registeredEmail) -> showTransientMessage("Email incorrect", "البريد الإلكتروني خاطئ")
                        !RegistrationPasswordRules.isValid(password.text.toString()) -> showTransientMessage(
                            "Le mot de passe doit contenir au moins 8 caractères, une majuscule, une minuscule, un chiffre et un symbole.",
                            "يجب أن تتكون كلمة المرور من 8 أحرف على الأقل، وتشمل حرفاً كبيراً وحرفاً صغيراً ورقماً ورمزاً."
                        )
                        password.text.isBlank() || password.text.toString() != confirm.text.toString() -> showTransientMessage("Mots de passe incorrects", "كلمتا المرور غير متطابقتين")
                        else -> firebaseAuth.createUserWithEmailAndPassword(registeredEmail, password.text.toString())
                            .addOnSuccessListener {
                                authAccount.edit().putString("email", registeredEmail).remove("password").apply()
                                useUserAccount(registeredEmail)
                                val selectedGender = if ((genderGroup.getChildAt(1) as RadioButton).isChecked) "Femme" else "Homme"
                                account.edit().putString("first", first.text.toString()).putString("last", last.text.toString()).putString("phone", phone.text.toString()).putString("email", registeredEmail).putString("gender", selectedGender).apply()
                                loadLocalData()
                                firebaseAuth.currentUser?.sendEmailVerification()
                                    ?.addOnSuccessListener {
                                        showEmailVerificationPage()
                                    }
                                    ?.addOnFailureListener { error ->
                                        android.util.Log.e("MaktabiAuth", "Could not send verification email.", error)
                                        showEmailVerificationPage(error)
                                    }
                                    ?: run {
                                        showEmailVerificationPage(
                                            IllegalStateException("The newly registered account is unavailable.")
                                        )
                                    }
                            }
                            .addOnFailureListener { error -> showFirebaseAuthError(error) }
                    }
                }
            }, marginParams(0, 12, 0, 0))
        }
        val scrollView = ScrollView(this).apply {
            isFillViewport = true
            isSmoothScrollingEnabled = true
            clipToPadding = false
            addView(content, FrameLayout.LayoutParams(-1, -2))
        }
        root.addView(scrollView, FrameLayout.LayoutParams(-1, -1))
        window.setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        setContentView(root)
    }

    private fun showForgotPassword() {
        val email = styleInput(EditText(this).apply { hint = languageText("Email", "بريد إلكتروني") })
        val result = TextView(this).apply { textSize = 14f; gravity = Gravity.CENTER; setTextColor(green); visibility = View.GONE }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(12), dp(24), 0)
            addView(email)
            addView(result, marginParams(0, 14, 0, 0))
        }
        val dialog = PopupDialogBuilder(this).setTitle(languageText("Mot de passe oublié ?", "نسيت كلمة المرور؟")).setView(content).setPositiveButton(languageText("Envoyer", "إرسال"), null).setNegativeButton(languageText("Annuler", "إلغاء"), null).create()
        dialog.setOnShowListener {
            styleTheme2Dialog(dialog)
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val enteredEmail = email.text.toString().trim()
                if (!validEmail(enteredEmail)) {
                    showTransientMessage("Email incorrect", "البريد الإلكتروني خاطئ")
                    return@setOnClickListener
                }
                firebaseAuth.sendPasswordResetEmail(enteredEmail)
                    .addOnSuccessListener {
                        result.text = languageText("Un lien de réinitialisation a été envoyé.", "تم إرسال رابط إعادة تعيين كلمة المرور.")
                        result.visibility = View.VISIBLE
                    }
                    .addOnFailureListener { error -> showFirebaseAuthError(error) }
            }
        }
        dialog.show()
    }

    private fun profileTrendSection(): View {
        val selectedDate = Calendar.getInstance()
        var yearly = false
        var daily = false
        val entries = payments.flatMap { payment ->
            payment.paidAmounts.mapIndexed { index, amount ->
                ProfileTrendEntry(payment.paidDates.getOrNull(index).orEmpty(), listOf(amount))
            }
        }
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(12), dp(12), dp(12))
            background = roundedSurface(popupGreen)
        }
        container.addView(bilingualLabel("Graphique des honoraires", "المخطط البياني للأتعاب", 18, ink, true))
        val dayButton = actionButton(languageText("Daily", "يومي")) {}
        val monthButton = actionButton(languageText("Monthly", "شهري")) {}
        val yearButton = actionButton(languageText("Yearly", "سنوي")) {}
        val dateButton = actionButton("") {}
        val currentLabel = label("", 14, muted, false)
        val currentAmount = label("", 17, ink, true)
        val previousLabel = label("", 14, muted, false)
        val previousAmount = label("", 17, ink, true)
        val direction = label("", 26, muted, true).apply { gravity = Gravity.CENTER }
        val chart = ProfileTrendChartView(this, fontTypefaceForLanguage(false, currentLanguage())).apply {
            layoutParams = LinearLayout.LayoutParams(-1, dp(210))
            labelColor = muted
            lineColor = accentColor()
            gridColor = inputGreen
        }
        fun updateChart() {
            val comparison = ProfileFinance.comparison(entries, yearly, selectedDate.time, profileLocale(), daily)
            val numberFormat = NumberFormat.getNumberInstance(profileLocale())
            currentLabel.text = "${languageText("Selected period", "الفترة المحددة")} · ${comparison.currentLabel}"
            currentAmount.text = "${numberFormat.format(comparison.currentAmount)} ${languageText("DA", "دج")}"
            previousLabel.text = "${languageText("Previous period", "الفترة السابقة")} · ${comparison.previousLabel}"
            previousAmount.text = "${numberFormat.format(comparison.previousAmount)} ${languageText("DA", "دج")}"
            direction.text = when (comparison.direction) {
                1 -> "↑"
                -1 -> "↓"
                else -> "—"
            }
            direction.setTextColor(
                when (comparison.direction) {
                    1 -> Color.rgb(38, 150, 88)
                    -1 -> Color.rgb(195, 55, 55)
                    else -> muted
                }
            )
            dateButton.text = SimpleDateFormat(
                when {
                    daily -> "dd MMM yyyy"
                    yearly -> "yyyy"
                    else -> "MMMM yyyy"
                },
                profileLocale()
            ).format(selectedDate.time)
            chart.points = ProfileFinance.trendPoints(
                entries,
                yearly,
                selectedDate.time,
                profileLocale(),
                daily
            )
            dayButton.background = roundedSurface(if (daily) accentColor() else bottomGreen)
            monthButton.background = roundedSurface(if (!daily && !yearly) accentColor() else bottomGreen)
            yearButton.background = roundedSurface(if (yearly) accentColor() else bottomGreen)
        }
        dayButton.setOnClickListener {
            daily = true
            yearly = false
            updateChart()
        }
        monthButton.setOnClickListener {
            daily = false
            yearly = false
            updateChart()
        }
        yearButton.setOnClickListener {
            daily = false
            yearly = true
            updateChart()
        }
        dateButton.setOnClickListener {
            DatePickerDialog(
                this,
                { _, year, month, day ->
                    selectedDate.set(year, month, day)
                    updateChart()
                },
                selectedDate.get(Calendar.YEAR),
                selectedDate.get(Calendar.MONTH),
                selectedDate.get(Calendar.DAY_OF_MONTH)
            ).apply { setOnShowListener { styleTheme2Dialog(this) } }.show()
        }
        container.addView(LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(dayButton, LinearLayout.LayoutParams(0, dp(48), 1f))
            addView(monthButton, LinearLayout.LayoutParams(0, dp(48), 1f).apply {
                setMargins(dp(8), 0, 0, 0)
            })
            addView(yearButton, LinearLayout.LayoutParams(0, dp(48), 1f).apply {
                setMargins(dp(8), 0, 0, 0)
            })
        }, marginParams(0, 12, 0, 0))
        container.addView(dateButton, marginParams(0, 8, 0, 0))
        container.addView(chart, marginParams(0, 6, 0, 0))
        container.addView(LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            addView(LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.VERTICAL
                addView(currentLabel)
                addView(currentAmount, marginParams(0, 2, 0, 0))
            }, LinearLayout.LayoutParams(0, -2, 1f))
            addView(direction, LinearLayout.LayoutParams(dp(40), -2))
            addView(LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.RIGHT
                addView(previousLabel)
                addView(previousAmount, marginParams(0, 2, 0, 0))
            }, LinearLayout.LayoutParams(0, -2, 1f))
        }, marginParams(0, 12, 0, 0))
        updateChart()
        return container
    }

    private fun profileExpensesSection(): View {
        val container = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        container.addView(bilingualLabel("Professional expenses", "المصاريف المهنية", 18, ink, true))
        val definitions = listOf(
            Triple("casnos", "CASNOS", "كاسنوس"),
            Triple("impots", "Impôts", "الضرائب"),
            Triple("subscriptions", "Cotisation", "الاشتراكات"),
            Triple("rent", "Loyer", "الكراء")
        )
        definitions.chunked(2).forEach { rowDefinitions ->
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            rowDefinitions.forEachIndexed { index, (key, french, arabic) ->
                val amount = account.getString(key, "").orEmpty()
                val startDate = account.getString("${key}StartDate", "").orEmpty()
                val paymentState = loadProfileExpensePaymentState(key)
                val balance = paymentState?.let {
                    ProfileFinance.balance(key, amount, startDate, it)
                }
                val card = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER
                    setPadding(dp(10), dp(12), dp(10), dp(12))
                    background = roundedSurface(popupGreen)
                    isClickable = true
                    isFocusable = true
                    addView(bilingualLabel(french, arabic, 15, muted, false))
                    addView(
                        label(amount.takeIf { it.isNotBlank() }?.let(::formatProfileAmount) ?: "—", 17, ink, true),
                        marginParams(0, 4, 0, 0)
                    )
                    addView(
                        bilingualLabel(
                            if (ProfileFinance.isYearlyExpense(key)) "Yearly" else "Monthly",
                            if (ProfileFinance.isYearlyExpense(key)) "سنوي" else "شهري",
                            13,
                            muted,
                            false
                        ),
                        marginParams(0, 2, 0, 0)
                    )
                    addView(bilingualLabel("Remaining total", "المجموع المتبقي", 13, muted, false), marginParams(0, 6, 0, 0))
                    addView(
                        label(balance?.let(::formatProfileAmount) ?: "—", 17, ink, true),
                        marginParams(0, 2, 0, 0)
                    )
                    setOnClickListener { showProfileExpenseDialog(key) }
                }
                row.addView(card, LinearLayout.LayoutParams(0, -2, 1f).apply {
                    if (index > 0) setMargins(dp(8), 0, 0, 0)
                })
            }
            if (rowDefinitions.size == 1) row.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f))
            container.addView(row, marginParams(0, 10, 0, 0))
        }
        return container
    }

    private fun formatProfileAmount(value: String): String {
        val amount = value.trim().replace(",", "").toDoubleOrNull() ?: return value
        return "${NumberFormat.getNumberInstance(profileLocale()).format(amount)} ${languageText("DA", "دج")}"
    }

    private fun formatProfileAmount(value: Double): String = formatProfileAmount(value.toString())

    private fun profileLocale(): Locale =
        if (currentLanguage() == LANG_AR) Locale.forLanguageTag("ar-DZ") else Locale.FRANCE

    private fun loadProfileExpensePaymentState(key: String): ProfileExpensePaymentState? {
        val raw = account.getString("${key}Payments", "").orEmpty()
        if (raw.isBlank()) return ProfileExpensePaymentState()
        return try {
            val saved = JSONObject(raw)
            val periods = saved.optJSONArray("paidPeriods") ?: JSONArray()
            val otherPayments = saved.optJSONArray("otherPayments") ?: JSONArray()
            ProfileExpensePaymentState(
                paidPeriods = buildSet {
                    for (index in 0 until periods.length()) {
                        periods.optString(index).takeIf { it.isNotBlank() }?.let(::add)
                    }
                },
                otherPayments = buildList {
                    for (index in 0 until otherPayments.length()) {
                        val amount = otherPayments.optDouble(index, Double.NaN)
                        if (amount.isFinite() && amount > 0.0) add(amount)
                    }
                }
            )
        } catch (_: org.json.JSONException) {
            null
        }
    }

    private fun showProfileExpenseDialog(key: String) {
        val paymentState = loadProfileExpensePaymentState(key)
        if (paymentState == null) {
            showTransientMessage("Expense payment data could not be read", "تعذر قراءة بيانات دفع المصروف", success = false)
            return
        }
        val amountValue = account.getString(key, "").orEmpty()
        val startDate = account.getString("${key}StartDate", "").orEmpty()
        if (ProfileFinance.balance(key, amountValue, startDate, paymentState) == null) {
            showTransientMessage(
                "Set a valid amount and start date in profile edit first",
                "يرجى إدخال مبلغ صحيح وتاريخ البداية في تعديل الملف الشخصي",
                success = false
            )
            return
        }
        val yearly = ProfileFinance.isYearlyExpense(key)
        val labels = when (key) {
            "casnos" -> "CASNOS" to "كاسنوس"
            "impots" -> "Impôts" to "الضرائب"
            "subscriptions" -> "Cotisation" to "الاشتراكات"
            else -> "Loyer" to "الكراء"
        }
        val periods = ProfileFinance.periodKeys(key, startDate).asReversed()
        val paidPeriods = paymentState.paidPeriods.toMutableSet()
        val otherPayments = paymentState.otherPayments.toMutableList()
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(12), dp(18), dp(12))
        }
        val balanceLabel = label("", 17, ink, true).apply { gravity = Gravity.CENTER }
        var refreshBalance: () -> Unit = {}
        content.addView(
            label(
                "${formatProfileAmount(amountValue)} · ${languageText(if (yearly) "Yearly" else "Monthly", if (yearly) "سنوي" else "شهري")}",
                15,
                muted,
                false
            ).apply { gravity = Gravity.CENTER }
        )
        content.addView(balanceLabel, marginParams(0, 6, 0, 8))
        content.addView(
            bilingualLabel(
                "Check each paid period; use Autre for an additional deduction.",
                "حدد كل فترة تم دفعها؛ استخدم غير ذلك لإضافة مبلغ آخر.",
                14,
                muted,
                false
            ),
            marginParams(0, 0, 0, 8)
        )
        val periodList = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        if (periods.isEmpty()) {
            periodList.addView(bilingualLabel("No periods available", "لا توجد فترات", 14, muted, false))
        } else {
            periods.forEach { period ->
                periodList.addView(CheckBox(this).apply {
                    text = profileExpensePeriodLabel(period, yearly)
                    isChecked = period in paidPeriods
                    setTextColor(ink)
                    typeface = fontTypefaceForLanguage(false, currentLanguage())
                    textDirection = if (currentLanguage() == LANG_AR) View.TEXT_DIRECTION_RTL else View.TEXT_DIRECTION_LOCALE
                    setOnCheckedChangeListener { _, checked ->
                        if (checked) paidPeriods.add(period) else paidPeriods.remove(period)
                        refreshBalance()
                    }
                })
            }
        }
        content.addView(periodList)

        val otherList = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        fun renderOtherPayments() {
            otherList.removeAllViews()
            otherPayments.forEachIndexed { index, payment ->
                otherList.addView(LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    addView(label(formatProfileAmount(payment), 15, ink, false), LinearLayout.LayoutParams(0, -2, 1f))
                    addView(
                        actionButton(languageText("Delete", "حذف")) {
                            otherPayments.removeAt(index)
                            renderOtherPayments()
                            refreshBalance()
                        },
                        LinearLayout.LayoutParams(dp(110), dp(44))
                    )
                }, marginParams(0, 4, 0, 0))
            }
        }
        content.addView(bilingualLabel("Other amounts", "مبالغ أخرى", 15, ink, true), marginParams(0, 10, 0, 4))
        content.addView(otherList)
        val otherAmount = styleInput(EditText(this).apply {
            hint = languageText("Amount", "المبلغ")
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
            gravity = Gravity.CENTER
        })
        content.addView(LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(otherAmount, LinearLayout.LayoutParams(0, -2, 1f))
            addView(
                actionButton(languageText("Autre", "غير ذلك")) {
                    val value = otherAmount.text.toString().trim().replace(",", "").toDoubleOrNull()
                    if (value == null || !value.isFinite() || value <= 0.0) {
                        showTransientMessage("Enter a positive amount", "أدخل مبلغاً موجباً", success = false)
                    } else {
                        otherPayments.add(value)
                        otherAmount.setText("")
                        renderOtherPayments()
                        refreshBalance()
                    }
                },
                LinearLayout.LayoutParams(dp(100), dp(52)).apply { setMargins(dp(8), 0, 0, 0) }
            )
        }, marginParams(0, 6, 0, 0))
        renderOtherPayments()

        refreshBalance = {
            val balance = ProfileFinance.balance(
                key,
                amountValue,
                startDate,
                ProfileExpensePaymentState(paidPeriods, otherPayments)
            )
            balanceLabel.text = "${languageText("Remaining total", "المجموع المتبقي")}: ${balance?.let(::formatProfileAmount) ?: "—"}"
        }
        refreshBalance()
        val dialog = AlertDialog.Builder(this)
            .setTitle(languageText(labels.first, labels.second))
            .setView(ScrollView(this).apply { addView(content) })
            .setPositiveButton(languageText("Save", "حفظ"), null)
            .setNegativeButton(languageText("Cancel", "إلغاء"), null)
            .create()
        dialog.setOnShowListener {
            styleTheme2Dialog(dialog)
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val saved = JSONObject().apply {
                    put("paidPeriods", JSONArray(paidPeriods.toList()))
                    put("otherPayments", JSONArray(otherPayments))
                }
                account.edit().putString("${key}Payments", saved.toString()).apply()
                dialog.dismiss()
                showEditProfile()
            }
        }
        dialog.show()
    }

    private fun profileExpensePeriodLabel(period: String, yearly: Boolean): String {
        val date = if (yearly) {
            Calendar.getInstance().apply {
                clear()
                set(period.toIntOrNull() ?: return period, Calendar.JANUARY, 1)
            }.time
        } else {
            SimpleDateFormat("yyyy-MM", Locale.US).parse(period) ?: return period
        }
        return SimpleDateFormat(if (yearly) "yyyy" else "MMMM yyyy", profileLocale()).format(date)
    }

    private fun profileDateSelector(initialDate: String, emptyText: String): Pair<View, TextView> {
        val normalized = normalizeProfileDate(initialDate)
        val date = label(
            normalized.takeIf { it.isNotBlank() }?.let(::displayProfileDate) ?: emptyText,
            16,
            ink,
            false
        ).apply {
            gravity = Gravity.CENTER
            setPadding(dp(10), dp(10), dp(10), dp(10))
            background = roundedSurface(inputGreen)
            tag = normalized
            setOnClickListener {
                val calendar = Calendar.getInstance()
                (tag as? String)?.takeIf { it.isNotBlank() }?.let { saved ->
                    ProfileFinance.parseDate(saved)?.let { calendar.time = it }
                }
                DatePickerDialog(
                    this@MainActivity,
                    { _, year, month, day ->
                        val isoDate = "%04d-%02d-%02d".format(Locale.US, year, month + 1, day)
                        tag = isoDate
                        text = displayProfileDate(isoDate)
                    },
                    calendar.get(Calendar.YEAR),
                    calendar.get(Calendar.MONTH),
                    calendar.get(Calendar.DAY_OF_MONTH)
                ).apply { setOnShowListener { styleTheme2Dialog(this) } }.show()
            }
        }
        val clear = actionButton(languageText("Clear", "مسح")) {
            date.tag = ""
            date.text = emptyText
        }
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(date, LinearLayout.LayoutParams(0, -2, 1f))
            addView(clear, LinearLayout.LayoutParams(dp(92), dp(50)).apply { setMargins(dp(8), 0, 0, 0) })
        } to date
    }

    private fun normalizeProfileDate(value: String): String =
        ProfileFinance.parseDate(value)?.let { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(it) }.orEmpty()

    private fun displayProfileDate(isoDate: String): String =
        ProfileFinance.parseDate(isoDate)?.let { SimpleDateFormat("dd/MM/yyyy", Locale.US).format(it) }
            ?: languageText("Choose a date", "اختيار تاريخ")

    private fun bindExpenseStartDate(amount: EditText, startDate: TextView) {
        fun useTodayWhenMissing() {
            if (amount.text.toString().isNotBlank() && (startDate.tag as? String).isNullOrBlank()) {
                val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Calendar.getInstance().time)
                startDate.tag = today
                startDate.text = displayProfileDate(today)
            }
        }
        amount.addTextChangedListener(simpleTextWatcher(::useTodayWhenMissing))
        useTodayWhenMissing()
    }

    private fun lawyerCategoryLabel(category: String): String = when (category) {
        "council" -> languageText("Avocat agréé auprès du conseil", "محام معتمد لدى المجلس")
        "supreme" -> languageText(
            "Avocat agréé auprès du Conseil d'État et de la Cour suprême",
            "محام معتمد لدى مجلس الدولة و المحكمة العليا"
        )
        else -> "—"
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
        val lawyerCategory = account.getString("lawyerCategory", "").orEmpty()
        val professionalCardNumber = account.getString("professionalCardNumber", "").orEmpty()
        val digitalPlatformUsername = account.getString("digitalPlatformUsername", "").orEmpty()
        val digitalPlatformPassword = readDigitalPlatformPassword()
        val oathDate = account.getString("oathDate", "").orEmpty()
        val activeCases = caseRecords.count { !it.disposed }
        val activeComplaints = complaintRecords.count { it.status == "En cours" }
        val closedCases = caseRecords.count { it.disposed }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.TRANSPARENT)
        }
        fun profileRow(french: String, arabic: String, value: String): View = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            val showFr = currentLanguage() != LANG_AR
            val showAr = currentLanguage() != LANG_FR
            if (showFr) addView(label(french, 16, muted, false), LinearLayout.LayoutParams(0, -2, 1f))
            addView(label(value, 19, ink, true).apply { gravity = Gravity.CENTER }, LinearLayout.LayoutParams(0, -2, if (showFr && showAr) 1.2f else 1.5f))
            if (showAr) addView(label(arabic, 16, muted, false).apply { gravity = Gravity.RIGHT; textDirection = View.TEXT_DIRECTION_RTL }, LinearLayout.LayoutParams(0, -2, 1f))
        }
        if (profileViewMode) {
            val content = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
                setPadding(dp(24), dp(20), dp(24), dp(30))
                addView(profileAvatar(gender, 70), LinearLayout.LayoutParams(dp(70), dp(70)))
                addView(label("$first $last", 24, ink, true).apply { gravity = Gravity.CENTER }, marginParams(0, 0, 0, 8))
                addView(profileRow("Email", "البريد الإلكتروني", email), marginParams(0, 4, 0, 4))
                addView(profileRow("Téléphone", "الهاتف", phone), marginParams(0, 4, 0, 20))
                addView(bilingualLabel("Professional information", "المعلومات المهنية", 16, ink, true), marginParams(0, 0, 0, 6))
                addView(profileRow("Professional status", "الصفة المهنية", lawyerCategoryLabel(lawyerCategory)), marginParams(0, 4, 0, 4))
                addView(profileRow("Professional card number", "رقم البطاقة المهنية", professionalCardNumber.ifBlank { "—" }), marginParams(0, 4, 0, 4))
                addView(profileRow("Digital platform username", "اسم المستخدم للأرضية الرقمية", digitalPlatformUsername.ifBlank { "—" }), marginParams(0, 4, 0, 4))
                addView(profileRow(
                    "Digital platform password",
                    "كلمة المرور للأرضية الرقمية",
                    if (digitalPlatformPassword.isBlank()) "—" else "••••••••"
                ), marginParams(0, 4, 0, 4))
                addView(
                    profileRow(
                        "Date of oath",
                        "تاريخ أداء اليمين",
                        oathDate.takeIf { it.isNotBlank() }?.let(::displayProfileDate) ?: "—"
                    ),
                    marginParams(0, 4, 0, 20)
                )
                addView(profileTrendSection(), marginParams(0, 0, 0, 20))
                addView(profileExpensesSection(), marginParams(0, 0, 0, 20))
                addView(bilingualLabel("Cas gérés", "ملفات مدارة", 15, ink, true), marginParams(0, 0, 0, 4))
                addView(profileRow("Dossiers en cours", "ملفات جارية", activeCases.toString()), marginParams(0, 2, 0, 0))
                addView(profileRow("Plaintes en cours", "شكاوى جارية", activeComplaints.toString()), marginParams(0, 2, 0, 0))
                addView(profileRow("Archive", "أرشيف", closedCases.toString()), marginParams(0, 2, 0, 0))
                addView(Button(this@MainActivity).apply {
                    text = languageText("Modifier", "تعديل")
                    setTextColor(ink)
                    background = roundedSurface(accentColor())
                    elevation = dp(2).toFloat()
                    setOnClickListener {
                        profileViewMode = false
                        showEditProfile()
                    }
                }, marginParams(0, 24, 0, 0))
                addView(Button(this@MainActivity).apply {
                    text = languageText("Supprimer mon compte", "حذف حسابي")
                    setTextColor(Color.rgb(183, 55, 55))
                    background = roundedSurface(Color.rgb(255, 235, 235))
                    elevation = dp(2).toFloat()
                    setOnClickListener { showDeleteAccountConfirmation() }
                }, marginParams(0, 12, 0, 0))
            }
            root.addView(ScrollView(this).apply { addView(content) })
        } else {
            val firstInput = styleInput(EditText(this).apply { setText(first); hint = languageText("Prénom", "الاسم") })
            val lastInput = styleInput(EditText(this).apply { setText(last); hint = languageText("Nom", "اللقب") })
            val emailInput = styleInput(EditText(this).apply { setText(email); hint = languageText("Email", "بريد إلكتروني"); inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS; setSingleLine(true) })
            val phoneInput = styleInput(EditText(this).apply { setText(phone); hint = languageText("Téléphone", "الهاتف"); inputType = InputType.TYPE_CLASS_PHONE })
            val genderGroup = RadioGroup(this).apply {
                orientation = RadioGroup.HORIZONTAL
                gravity = Gravity.CENTER
                layoutDirection = if (currentLanguage() == LANG_AR) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
                val homme = RadioButton(this@MainActivity).apply { id = View.generateViewId(); text = languageText("Homme", "رجل"); isChecked = gender.let { it.isBlank() || it.lowercase() in listOf("homme", "male", "رجل") } }.applyLanguageDirection()
                val femme = RadioButton(this@MainActivity).apply { id = View.generateViewId(); text = languageText("Femme", "مرأة"); isChecked = gender.lowercase() in listOf("femme", "female", "مرأة") }.applyLanguageDirection()
                addView(homme, LinearLayout.LayoutParams(0, -2, 1f))
                addView(femme, LinearLayout.LayoutParams(0, -2, 1f))
            }
            val profileImage = ImageView(this).apply {
                setImageResource(profileLogoResource(gender))
                scaleType = ImageView.ScaleType.CENTER_INSIDE
            }
            genderGroup.setOnCheckedChangeListener { _, checkedId ->
                val isFemale = checkedId == genderGroup.getChildAt(1).id
                profileImage.setImageResource(if (isFemale) R.drawable.femalelogo else R.drawable.manlogo)
            }
            emailInput.isEnabled = false
            val impotsInput = EditText(this).apply {
                hint = languageText("Impôts", "الضرائب")
                setText(impots)
                inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
                gravity = Gravity.CENTER
            }
            val casnosInput = EditText(this).apply {
                hint = languageText("CASNOS", "كاسنوس")
                setText(casnos)
                inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
                gravity = Gravity.CENTER
            }
            val subscriptionsInput = EditText(this).apply {
                hint = languageText("Cotisation", "الاشتراكات")
                setText(subscriptions)
                inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
                gravity = Gravity.CENTER
            }
            val rentInput = EditText(this).apply {
                hint = languageText("Loyer", "الكراء")
                setText(rent)
                inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
                gravity = Gravity.CENTER
            }
            val professionalCardInput = styleInput(EditText(this).apply {
                hint = languageText("Professional card number", "رقم البطاقة المهنية")
                setText(professionalCardNumber)
                inputType = InputType.TYPE_CLASS_TEXT
                gravity = Gravity.CENTER
            })
            val digitalPlatformUsernameInput = styleInput(EditText(this).apply {
                hint = languageText("Digital platform username", "اسم المستخدم للأرضية الرقمية")
                setText(digitalPlatformUsername)
                inputType = InputType.TYPE_CLASS_TEXT
                gravity = Gravity.CENTER
            })
            val digitalPlatformPasswordInput = styleInput(EditText(this).apply {
                hint = languageText("Digital platform password", "كلمة المرور للأرضية الرقمية")
                setText(digitalPlatformPassword)
                inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
                gravity = Gravity.CENTER
            })
            val oathDateSelector = profileDateSelector(
                oathDate,
                languageText("Choose oath date", "اختيار تاريخ أداء اليمين")
            )
            val impotsStartDateSelector = profileDateSelector(
                account.getString("impotsStartDate", "").orEmpty(),
                languageText("Choose a start date", "اختيار تاريخ البداية")
            )
            val casnosStartDateSelector = profileDateSelector(
                account.getString("casnosStartDate", "").orEmpty(),
                languageText("Choose a start date", "اختيار تاريخ البداية")
            )
            val subscriptionsStartDateSelector = profileDateSelector(
                account.getString("subscriptionsStartDate", "").orEmpty(),
                languageText("Choose a start date", "اختيار تاريخ البداية")
            )
            val rentStartDateSelector = profileDateSelector(
                account.getString("rentStartDate", "").orEmpty(),
                languageText("Choose a start date", "اختيار تاريخ البداية")
            )
            bindExpenseStartDate(impotsInput, impotsStartDateSelector.second)
            bindExpenseStartDate(casnosInput, casnosStartDateSelector.second)
            bindExpenseStartDate(subscriptionsInput, subscriptionsStartDateSelector.second)
            bindExpenseStartDate(rentInput, rentStartDateSelector.second)

            val councilCategoryId = View.generateViewId()
            val supremeCategoryId = View.generateViewId()
            val lawyerCategoryGroup = RadioGroup(this).apply {
                orientation = RadioGroup.VERTICAL
                layoutDirection = if (currentLanguage() == LANG_AR) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
                addView(RadioButton(this@MainActivity).apply {
                    id = councilCategoryId
                    text = languageText("Avocat agréé auprès du conseil", "محام معتمد لدى المجلس")
                    typeface = fontTypefaceForLanguage(false, currentLanguage())
                    isChecked = lawyerCategory == "council"
                })
                addView(RadioButton(this@MainActivity).apply {
                    id = supremeCategoryId
                    text = languageText(
                        "Avocat agréé auprès du Conseil d'État et de la Cour suprême",
                        "محام معتمد لدى مجلس الدولة و المحكمة العليا"
                    )
                    typeface = fontTypefaceForLanguage(false, currentLanguage())
                    isChecked = lawyerCategory == "supreme"
                })
            }
            var subscriptionAmountCustomized = subscriptions.isNotBlank()
            var applyingSubscriptionDefault = false
            subscriptionsInput.addTextChangedListener(simpleTextWatcher {
                if (!applyingSubscriptionDefault) subscriptionAmountCustomized = true
            })
            fun applySubscriptionDefault(categoryId: Int) {
                if (subscriptionAmountCustomized) return
                val value = when (categoryId) {
                    councilCategoryId -> "12500"
                    supremeCategoryId -> "20000"
                    else -> return
                }
                applyingSubscriptionDefault = true
                subscriptionsInput.setText(value)
                applyingSubscriptionDefault = false
            }
            lawyerCategoryGroup.setOnCheckedChangeListener { _, checkedId ->
                applySubscriptionDefault(checkedId)
            }
            applySubscriptionDefault(
                when (lawyerCategory) {
                    "council" -> councilCategoryId
                    "supreme" -> supremeCategoryId
                    else -> View.NO_ID
                }
            )
            val content = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
                setPadding(dp(24), dp(20), dp(24), dp(30))
                addView(profileImage, LinearLayout.LayoutParams(dp(70), dp(70)).apply { setMargins(0, 0, 0, dp(12)) })
                addView(firstInput, marginParams(0, 0, 0, 6))
                addView(lastInput, marginParams(0, 0, 0, 6))
                addView(genderGroup, marginParams(0, 0, 0, 16))
                addView(emailInput, marginParams(0, 0, 0, 6))
                addView(phoneInput, marginParams(0, 0, 0, 6))
                addView(bilingualLabel("Lawyer category", "صفة المحامي", 15, ink, true), marginParams(0, 14, 0, 4))
                addView(lawyerCategoryGroup, marginParams(0, 4, 0, 0))
                addView(bilingualLabel("Professional card number", "رقم البطاقة المهنية", 15, ink, true), marginParams(0, 10, 0, 4))
                addView(professionalCardInput, marginParams(0, 4, 0, 0))
                addView(bilingualLabel("Digital platform username", "اسم المستخدم للأرضية الرقمية", 15, ink, true), marginParams(0, 10, 0, 4))
                addView(credentialInputRow(digitalPlatformUsernameInput, isPassword = false, includeCopyButton = true), marginParams(0, 4, 0, 0))
                addView(bilingualLabel("Digital platform password", "كلمة المرور للأرضية الرقمية", 15, ink, true), marginParams(0, 10, 0, 4))
                addView(credentialInputRow(digitalPlatformPasswordInput, isPassword = true, includeCopyButton = true), marginParams(0, 4, 0, 0))
                addView(bilingualLabel("Date of oath", "تاريخ أداء اليمين", 15, ink, true), marginParams(0, 10, 0, 4))
                addView(oathDateSelector.first, marginParams(0, 4, 0, 0))
                addView(Button(this@MainActivity).apply {
                    text = languageText("Modifier le mot de passe", "تغيير كلمة المرور")
                    setTextColor(ink)
                    background = roundedSurface(accentColor())
                    elevation = dp(2).toFloat()
                    setOnClickListener { showChangePasswordDialog() }
                }, marginParams(0, 12, 0, 0))
                addView(bilingualLabel("Professional expenses", "المصاريف المهنية", 17, ink, true), marginParams(0, 18, 0, 4))
                addView(bilingualLabel("Impôts", "الضرائب", 15, ink, true), marginParams(0, 10, 0, 4))
                addView(styleInput(impotsInput), marginParams(0, 4, 0, 0))
                addView(bilingualLabel("Start date", "تاريخ البداية", 13, muted, false), marginParams(0, 4, 0, 2))
                addView(impotsStartDateSelector.first)
                addView(bilingualLabel("CASNOS", "كاسنوس", 15, ink, true), marginParams(0, 12, 0, 4))
                addView(styleInput(casnosInput), marginParams(0, 4, 0, 0))
                addView(bilingualLabel("Start date", "تاريخ البداية", 13, muted, false), marginParams(0, 4, 0, 2))
                addView(casnosStartDateSelector.first)
                addView(bilingualLabel("Cotisation", "الاشتراكات", 15, ink, true), marginParams(0, 12, 0, 4))
                addView(styleInput(subscriptionsInput), marginParams(0, 4, 0, 0))
                addView(bilingualLabel("Start date", "تاريخ البداية", 13, muted, false), marginParams(0, 4, 0, 2))
                addView(subscriptionsStartDateSelector.first)
                addView(bilingualLabel("Loyer", "الكراء", 15, ink, true), marginParams(0, 12, 0, 4))
                addView(styleInput(rentInput), marginParams(0, 4, 0, 0))
                addView(bilingualLabel("Start date", "تاريخ البداية", 13, muted, false), marginParams(0, 4, 0, 2))
                addView(rentStartDateSelector.first)
                val buttonRow = LinearLayout(this@MainActivity).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER
                    addView(Button(this@MainActivity).apply {
                        text = languageText("Enregister", "حفظ")
                        setTextColor(ink)
                        background = roundedSurface(bottomGreen)
                        elevation = dp(2).toFloat()
                        setOnClickListener {
                            val selectedGender = if ((genderGroup.getChildAt(1) as RadioButton).isChecked) "Femme" else "Homme"
                            val selectedLawyerCategory = when (lawyerCategoryGroup.checkedRadioButtonId) {
                                councilCategoryId -> "council"
                                supremeCategoryId -> "supreme"
                                else -> ""
                            }
                            if (!validEmail(emailInput.text.toString().trim())) showTransientMessage("Email incorrect", "البريد الإلكتروني خاطئ")
                            else {
                                if (!saveDigitalPlatformPassword(digitalPlatformPasswordInput.text.toString())) {
                                    return@setOnClickListener
                                }
                                account.edit()
                                    .putString("first", firstInput.text.toString().trim())
                                    .putString("last", lastInput.text.toString().trim())
                                    .putString("email", emailInput.text.toString().trim())
                                    .putString("phone", phoneInput.text.toString())
                                    .putString("gender", selectedGender)
                                    .putString("lawyerCategory", selectedLawyerCategory)
                                    .putString("professionalCardNumber", professionalCardInput.text.toString().trim())
                                    .putString("digitalPlatformUsername", digitalPlatformUsernameInput.text.toString().trim())
                                    .remove("digitalPlatformPassword")
                                    .putString("oathDate", oathDateSelector.second.tag as? String ?: "")
                                    .putString("impots", impotsInput.text.toString())
                                    .putString("casnos", casnosInput.text.toString())
                                    .putString("subscriptions", subscriptionsInput.text.toString())
                                    .putString("rent", rentInput.text.toString())
                                    .putString("impotsStartDate", impotsStartDateSelector.second.tag as? String ?: "")
                                    .putString("casnosStartDate", casnosStartDateSelector.second.tag as? String ?: "")
                                    .putString("subscriptionsStartDate", subscriptionsStartDateSelector.second.tag as? String ?: "")
                                    .putString("rentStartDate", rentStartDateSelector.second.tag as? String ?: "")
                                    .apply()
                                profileViewMode = true
                                showEditProfile()
                            }
                        }
                    }, LinearLayout.LayoutParams(0, dp(56), 1f))
                    addView(Button(this@MainActivity).apply {
                        text = languageText("Annuler", "إلغاء")
                        setTextColor(ink)
                        background = exactThemeAsset("button_red_cancel") ?: roundedSurface(Color.rgb(183, 55, 55))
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

    private fun showChangePasswordDialog() {
        val user = firebaseAuth.currentUser
        val email = user?.email
        if (user == null || email.isNullOrBlank()) {
            showTransientMessage("Aucun compte connecté.", "لا يوجد حساب متصل.", success = false)
            return
        }

        val currentPasswordInput = styleInput(EditText(this).apply {
            hint = languageText("Mot de passe actuel", "كلمة المرور الحالية")
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            setSingleLine(true)
        })
        val newPasswordInput = styleInput(EditText(this).apply {
            hint = languageText("Nouveau mot de passe (6 caractères minimum)", "كلمة المرور الجديدة (6 أحرف على الأقل)")
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            setSingleLine(true)
        })
        val confirmPasswordInput = styleInput(EditText(this).apply {
            hint = languageText("Confirmer le nouveau mot de passe", "تأكيد كلمة المرور الجديدة")
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            setSingleLine(true)
        })
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(12), dp(24), 0)
            addView(currentPasswordInput, marginParams(0, 0, 0, 8))
            addView(newPasswordInput, marginParams(0, 0, 0, 8))
            addView(confirmPasswordInput)
        }
        val dialog = PopupDialogBuilder(this)
            .setTitle(languageText("Modifier le mot de passe", "تغيير كلمة المرور"))
            .setView(ScrollView(this).apply { addView(content) })
            .setNegativeButton(languageText("Annuler", "إلغاء"), null)
            .setPositiveButton(languageText("Enregistrer", "حفظ"), null)
            .create()
        dialog.setOnShowListener {
            styleTheme2Dialog(dialog)
            val changeButton = dialog.getButton(AlertDialog.BUTTON_POSITIVE)
            changeButton.setOnClickListener {
                val currentPassword = currentPasswordInput.text.toString()
                val newPassword = newPasswordInput.text.toString()
                if (currentPassword.isBlank()) {
                    showTransientMessage("Saisissez votre mot de passe actuel.", "أدخل كلمة المرور الحالية.", success = false)
                    return@setOnClickListener
                }
                if (newPassword.length < 6) {
                    showTransientMessage("Le nouveau mot de passe doit contenir au moins 6 caractères.", "يجب أن تتكون كلمة المرور الجديدة من 6 أحرف على الأقل.", success = false)
                    return@setOnClickListener
                }
                if (newPassword != confirmPasswordInput.text.toString()) {
                    showTransientMessage("Les mots de passe ne correspondent pas.", "كلمتا المرور غير متطابقتين.", success = false)
                    return@setOnClickListener
                }

                changeButton.isEnabled = false
                val credential = EmailAuthProvider.getCredential(email, currentPassword)
                user.reauthenticate(credential)
                    .addOnSuccessListener {
                        user.updatePassword(newPassword)
                            .addOnSuccessListener {
                                dialog.dismiss()
                                showTransientMessage("Mot de passe modifié.", "تم تغيير كلمة المرور.")
                            }
                            .addOnFailureListener { error ->
                                changeButton.isEnabled = true
                                showFirebaseAuthError(error)
                            }
                    }
                    .addOnFailureListener { error ->
                        changeButton.isEnabled = true
                        showFirebaseAuthError(error)
                    }
            }
        }
        dialog.show()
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
        if (currentPage == "email_verification") return
        if (currentPage == "activation") {
            showDashboard()
            return
        }
        if (currentPage == "dashboard") {
            val now = System.currentTimeMillis()
            if (now - lastBackPressAt < 2000) {
                finish()
            } else {
                lastBackPressAt = now
                toast(languageText("Appuyez encore une fois pour fermer", "اضغط مرة أخرى للخروج"))
            }
            return
        }
        if (currentPage == "register") {
            useAuthAccount()
            pageTransitionDirection = -1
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
            pageTransitionDirection = -1
            if (previousPage == "updates") showUpdatesPage(false) else showDashboard()
            return
        }
        if (currentPage == "law") {
            goBackToPreviousPage()
            return
        }
        goBackToPreviousPage()
    }

    private fun goBackToPreviousPage() {
        if (pageHistory.isEmpty()) {
            pageTransitionDirection = -1
            if (!isUserLoggedIn()) showWelcome() else showDashboard()
            return
        }
        pageTransitionDirection = -1
        currentPage = pageHistory.removeAt(pageHistory.lastIndex)
        when (currentPage) {
            "activation" -> showDashboard()
            "welcome" -> showWelcome()
            "register" -> showRegistration()
            "activation_codes" -> showActivationCodesPage(false)
            "dossiers" -> showDossiersPage(false)
            "archive" -> showDossiersPage(true)
            "updates" -> showUpdatesPage(false)
            "laws" -> showLawsPage(false)
            "calendar" -> showCalendarPage(false)
            "clients" -> showClientsPage(addToHistory = false)
            "client_details" -> selectedClient?.let { showClientDetails(it) } ?: showClientsPage(addToHistory = false)
            "reminders" -> showActivityRemindersPage(false)
            "demandes" -> showDemandesPage(false)
            "takdimati" -> showTakdimatiPage(false)
            "plaintes" -> showPlaintesPage()
            "profile" -> showEditProfile()
            "about" -> showAboutDialog(addToHistory = false)
            "payments" -> showPaymentsDialog(addToHistory = false)
            "law" -> showLawsPage(false)
            "case" -> selectedRecord?.let { showCaseDetails(it) } ?: showDashboard()
            "recours" -> selectedRecoursAudience?.let { showRecoursDetails(it) } ?: showDashboard()
            "complaint" -> selectedComplaint?.let { showComplaintDetails(it) } ?: showDashboard()
            "dashboard" -> showDashboard()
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

    private fun openRecoursDetails(audience: RecoursAudience) {
        pageHistory.add(currentPage)
        currentPage = "recours"
        selectedRecoursAudience = audience
        showRecoursDetails(audience)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: android.content.Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 950) {
            if (resultCode == RESULT_OK && data?.data != null) {
                try {
                    writeFullCsvBackup(data.data!!)
                    toast(languageText("Sauvegarde complète CSV créée", "تم إنشاء نسخة CSV كاملة"))
                    if (pendingDeleteAfterBackup) {
                        pendingDeleteAfterBackup = false
                        showFinalDeleteAccountDialog()
                    }
                } catch (error: Exception) {
                    pendingDeleteAfterBackup = false
                    toast(languageText("Échec de l'export CSV: ${error.message ?: "erreur inconnue"}", "فشل تصدير CSV: ${error.message ?: "خطأ غير معروف"}"))
                }
            } else if (pendingDeleteAfterBackup) {
                pendingDeleteAfterBackup = false
                toast(languageText("Suppression annulée car la sauvegarde n'a pas été créée.", "تم إلغاء الحذف لعدم إنشاء نسخة احتياطية."))
            }
            return
        }
        if (requestCode in 952..957) {
            if (resultCode == RESULT_OK && data?.data != null) {
                val kind = scheduleTransferKindForRequestCode(requestCode)
                if (kind == null) {
                    showTransientMessage("Unknown schedule transfer action", "عملية غير معروفة لنقل الجدول", success = false)
                    return
                }
                try {
                    if (requestCode <= 954) {
                        writeScheduleTransfer(data.data!!, kind)
                        showTransientMessage("Schedule exported", "تم تصدير استعمال الزمن")
                    } else {
                        readScheduleTransfer(data.data!!, kind)
                    }
                } catch (error: Exception) {
                    val message = error.message ?: "invalid file"
                    showTransientMessage(
                        "Schedule transfer failed: $message",
                        "فشل نقل استعمال الزمن: $message",
                        success = false
                    )
                }
            }
            return
        }
        if (requestCode == topBackgroundPickRequestCode) {
            if (resultCode == RESULT_OK && data?.data != null) {
                try {
                    showTopBackgroundCropDialog(
                        decodeImageForCrop(data.data!!),
                        loadBackgroundBasePreview()
                    )
                } catch (error: Exception) {
                    toast(languageText(
                        "Impossible de charger cette image: ${error.message ?: "fichier invalide"}",
                        "تعذر تحميل هذه الصورة: ${error.message ?: "ملف غير صالح"}"
                    ))
                }
            }
            return
        }
        if (resultCode == RESULT_OK && data?.data != null) {
            if (requestCode == 951) {
                    try {
                        val isFullBackup = readCsvBackup(data.data!!)
                        loadLocalData()
                        applyTextScale()
                        showDashboard()
                        toast(
                            if (isFullBackup) languageText("Sauvegarde complète restaurée", "تم استرجاع النسخة الكاملة")
                            else languageText("Dossiers CSV importés", "تم استيراد ملفات CSV")
                        )
                    } catch (error: Exception) {
                        toast(languageText("Échec de l'import CSV: ${error.message ?: "fichier invalide"}", "فشل استيراد CSV: ${error.message ?: "ملف غير صالح"}"))
                    }
                return
            }
            if (requestCode == 801) {
                val record = selectedRecord
                if (record == null) {
                    toast(languageText("Impossible d'associer ce fichier à un dossier", "تعذر ربط الملف بالملف"))
                    return
                }
                showAttachmentTitleDialog(data.data!!, record)
                return
            }
            if (requestCode == 802) {
                val record = selectedRecord
                val oldAttachment = pendingAttachment
                if (record == null || oldAttachment == null) return
                showAttachmentTitleDialog(data.data!!, record, oldAttachment)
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
                else -> languageText("Fichier ajouté", "تمت إضافة الملف")
            })
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 911) {
            notificationPermissionRequestPending = false
            notificationPermissionDeniedThisSession =
                grantResults.isEmpty() || grantResults[0] != android.content.pm.PackageManager.PERMISSION_GRANTED
            lastNotificationOptInSync = null
            syncNotificationOptInFromSystemPermission()
            if (notificationPermissionDeniedThisSession) {
                toast(languageText("Autorisez les notifications pour recevoir les rappels", "اسمح بالإشعارات لاستلام التذكيرات"))
            }
            if (scheduledNotificationAlarmIds.isNotEmpty()) ensureExactAlarmAccess()
        }
        if (requestCode == 910) {
            lastNotificationOptInSync = null
            syncNotificationOptInFromSystemPermission()
        }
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
            setBackgroundColor(Color.TRANSPARENT)
        }
        root.setOnDrawerSwipeListener { shouldOpen -> if (shouldOpen) showMenu(root) else closeActiveDrawer?.invoke() }
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.TRANSPARENT)
        }
        page.addView(header(root), LinearLayout.LayoutParams(-1, -2))

        val savedDashboardScrollY = dashboardScrollY
        val scroll = ScrollView(this)
        scroll.setOnScrollChangeListener { _, _, scrollY, _, _ -> dashboardScrollY = scrollY }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(20), dp(20), dp(96))
        }
        content.addView(bilingualLabel(homeFrenchDate(), homeArabicDate(), 18, ink, true))
        val searchResults = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        content.addView(searchBar(languageText("Rechercher un nom, numéro, téléphone ou date", "بحث"), languageText("Rechercher", "بحث")) { query ->
            renderSearchResults(searchResults, query)
        }, marginParams(0, 16, 0, 0))
        content.addView(searchResults, marginParams(0, 12, 0, 0))
        content.addView(sectionTitle("Accès rapide", "وصول سريع"), marginParams(0, 16, 0, 10))
        content.addView(quickAccessRow())
        content.addView(summaryRow(), marginParams(0, 16, 0, 0))
        content.addView(sectionTitle("Prochaines audiences", "الجلسات القادمة"), marginParams(0, 26, 0, 10))
        content.addView(hearingSquares())
        content.addView(sectionTitle("Audiences passées", "الجلسات السابقة"), marginParams(0, 26, 0, 10))
        content.addView(pastAudiencesSection())
        content.addView(sectionTitle("Appels", "الاستئنافات"), marginParams(0, 26, 0, 10))
        content.addView(appealSection())
        content.addView(sectionTitle("Recours", "الطعون"), marginParams(0, 26, 0, 10))
        content.addView(recoursSection())
        content.addView(sectionTitle("Renvoi des affaires", "رجوع الدعوى"), marginParams(0, 26, 0, 10))
        content.addView(returnCaseSection())
        content.addView(sectionTitle("Plaintes", "الشكاوى"), marginParams(0, 26, 0, 10))
        content.addView(homePlaintesSection())
        content.addView(sectionTitle("Activités", "عمليات"), marginParams(0, 26, 0, 10))
        content.addView(actionButton(languageText("Rappel", "تذكير")) { showActivityRemindersPage() }, marginParams(0, 0, 0, 10))
        content.addView(actionButton(languageText("Demandes", "طلبات")) { showDemandesPage() }, marginParams(0, 0, 0, 10))
        content.addView(actionButton(languageText("Takdimati", "تقديمات")) { showTakdimatiPage() }, marginParams(0, 0, 0, 10))
        content.addView(actionButton(languageText("Plateforme digitale", "الأرضية الرقمية")) { openDigitalPlatform() }, marginParams(0, 0, 0, 10))
        // Facebook card removed
        content.layoutTransition = LayoutTransition().apply {
            setDuration(360)
            enableTransitionType(LayoutTransition.CHANGING)
        }
        scroll.addView(content)
        page.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(page, FrameLayout.LayoutParams(-1, -1))
        setContentView(root)
        scroll.post { scroll.scrollTo(0, savedDashboardScrollY) }
    }

    private fun header(root: FrameLayout): View = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(20), dp(34), dp(20), dp(14))
        if (currentPage != "dashboard") {
            addView(ImageButton(this@MainActivity).apply {
                contentDescription = languageText("Retour", "رجوع")
                val icon = iconAsset("arrow_back", currentPage) ?: themeAsset("back_icon_case_page")
                if (icon != null) setImageDrawable(icon) else {
                    setImageResource(android.R.drawable.ic_media_previous)
                    setColorFilter(if (maktabiDarkMode) gold else bottomGreen)
                }
                tag = "theme_background:none"
                scaleType = ImageView.ScaleType.CENTER_INSIDE
                setPadding(0, 0, 0, 0)
                setBackgroundColor(Color.TRANSPARENT)
                setOnClickListener { onBackPressed() }
            }, LinearLayout.LayoutParams(dp(48), dp(48)))
        }
        if (currentPage == "dashboard") {
            addView(notificationBell(), LinearLayout.LayoutParams(dp(48), dp(48)))
            addView(ImageView(this@MainActivity).apply {
                setImageResource(R.drawable.maktabi_logo)
                scaleType = ImageView.ScaleType.CENTER_INSIDE
                startDashboardLogoAnimation(this)
            }, LinearLayout.LayoutParams(0, dp(54), 1f))
        } else if (currentPage == "about") {
            val brand = TextView(this@MainActivity).apply {
                text = "Maktabi"
                textSize = 15f
                setTextColor(ink)
                typeface = fontTypefaceForLanguage(true, currentLanguage())
            }
            addView(brand, LinearLayout.LayoutParams(0, -2, 1f))
        } else {
            addView(View(this@MainActivity), LinearLayout.LayoutParams(0, 1, 1f))
        }
        val menu = ImageButton(this@MainActivity).apply {
            contentDescription = languageText("Menu", "القائمة")
            val icon = iconAsset("menu", currentPage)
            if (icon != null) setImageDrawable(icon) else setImageResource(android.R.drawable.ic_menu_sort_by_size)
            gravity = Gravity.CENTER
            if (icon == null) setColorFilter(if (maktabiDarkMode) gold else bottomGreen)
            setBackgroundColor(Color.TRANSPARENT)
            setOnClickListener { showMenu(root) }
        }
        if (currentPage == "dashboard") {
            addView(ImageButton(this@MainActivity).apply {
                contentDescription = languageText("Synchroniser", "مزامنة")
                setImageResource(android.R.drawable.ic_popup_sync)
                setColorFilter(if (maktabiDarkMode) gold else bottomGreen)
                background = roundedSurface(Color.TRANSPARENT)
                setOnClickListener { synchronizeAccountNow() }
            }, LinearLayout.LayoutParams(dp(42), dp(48)).apply { setMargins(0, 0, dp(4), 0) })
        }
        addView(menu, LinearLayout.LayoutParams(dp(48), dp(48)))
    }

    private fun showNotificationsPage(addToHistory: Boolean = true) {
        if (addToHistory && currentPage != "notifications") pageHistory.add(currentPage)
        currentPage = "notifications"
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(18), dp(20), dp(24))
            addView(sectionTitle("Notifications", "الإشعارات"))
            if (firebaseAuth.currentUser?.email.equals(notificationAdminEmail, true)) {
                addView(actionButton(languageText("Envoyer une notification", "إرسال إشعار")) {
                    showSendInAppNotificationDialog()
                }, marginParams(0, 14, 0, 12))
            }
            val isAdmin = firebaseAuth.currentUser?.email.equals(notificationAdminEmail, true)
            val notificationsById = LinkedHashMap<String, InAppNotification>()
            inAppNotifications.forEach { notificationsById[it.id] = it }
            adminSentNotifications.forEach { notificationsById[it.id] = it }
            val notifications = notificationsById.values
                .filterNot { isAdmin && it.id in adminHiddenNotificationIds }
                .sortedByDescending { it.sentAt?.time ?: 0L }
            if (notifications.isEmpty()) {
                addView(bilingualLabel("Aucune notification", "لا توجد إشعارات", 16, muted, false), marginParams(0, 18, 0, 0))
            } else {
                notifications.forEach { notification ->
                    val card = LinearLayout(this@MainActivity).apply {
                        orientation = LinearLayout.VERTICAL
                        setPadding(dp(16), dp(14), dp(16), dp(14))
                        background = roundedSurface(if (notification.isRead) popupGreen else inputGreen)
                        val heading = LinearLayout(this@MainActivity).apply {
                            orientation = LinearLayout.HORIZONTAL
                            gravity = Gravity.CENTER_VERTICAL
                            addView(label(notification.title, 17, ink, true), LinearLayout.LayoutParams(0, -2, 1f))
                            if (!notification.isSentCopy &&
                                !notification.isRead &&
                                firebaseAuth.currentUser?.email.equals(notification.recipientEmail, true)
                            ) {
                                addView(View(this@MainActivity).apply {
                                    background = GradientDrawable().apply {
                                        shape = GradientDrawable.OVAL
                                        setColor(Color.rgb(38, 166, 91))
                                    }
                                    contentDescription = languageText("Non lue", "غير مقروءة")
                                }, LinearLayout.LayoutParams(dp(10), dp(10)))
                            }
                        }
                        addView(heading)
                        if (isAdmin) {
                            addView(
                                label(
                                    languageText(
                                        "De : ${notification.senderEmail}   À : ${notification.recipientEmail}",
                                        "من: ${notification.senderEmail}   إلى: ${notification.recipientEmail}"
                                    ),
                                    13,
                                    muted,
                                    false
                                ),
                                marginParams(0, 6, 0, 0)
                            )
                        } else if (notification.isSentCopy) {
                            addView(
                                label(
                                    languageText("Envoyée à : ${notification.recipientEmail}", "أُرسلت إلى: ${notification.recipientEmail}"),
                                    13,
                                    muted,
                                    false
                                ),
                                marginParams(0, 6, 0, 0)
                            )
                        }
                        val messageView = label(notification.message, 15, ink, false)
                        linkifyNotificationMessage(messageView, notification.message)
                        addView(messageView, marginParams(0, 8, 0, 0))
                        notification.sentAt?.let {
                            val formatted = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(it)
                            addView(label(formatted, 12, muted, false), marginParams(0, 8, 0, 0))
                        }
                        if (isAdmin) {
                            addView(
                                actionButton(languageText("Supprimer", "حذف")) {
                                    showAdminNotificationDeleteOptions(notification)
                                },
                                marginParams(0, 10, 0, 0)
                            )
                        } else if (!notification.isSentCopy) {
                            addView(
                                actionButton(languageText("Supprimer", "حذف")) {
                                    confirmDeleteInAppNotification(notification)
                                },
                                marginParams(0, 10, 0, 0)
                            )
                        }
                        isClickable = true
                        isFocusable = true
                        setOnClickListener { showNotificationDetails(notification) }
                    }
                    addView(card, marginParams(0, 10, 0, 0))
                }
            }
        }
        setContentView(pageWithHeader(ScrollView(this).apply { addView(content) }))
    }

    private fun isActivationAdmin(): Boolean =
        firebaseAuth.currentUser?.email.equals(notificationAdminEmail, ignoreCase = true)

    private fun refreshAccountAccess(onReady: () -> Unit) {
        val user = firebaseAuth.currentUser
        if (user == null || refreshingAccountAccess) return
        refreshingAccountAccess = true
        user.reload()
            .addOnSuccessListener {
                refreshingAccountAccess = false
                val currentUser = firebaseAuth.currentUser
                if (currentUser?.isEmailVerified != true) {
                    hasFullAccess = false
                    showEmailVerificationPage()
                    return@addOnSuccessListener
                }
                checkAccountActivation { activated, error ->
                    hasFullAccess = activated
                    if (activated) {
                        startFirestoreAccountSync()
                        syncNotificationOptInFromSystemPermission()
                    }
                    onReady()
                    if (error != null) {
                        showTransientMessage(
                            "Vérification de l'activation impossible: ${error.localizedMessage ?: "erreur réseau"}",
                            "تعذر التحقق من التفعيل: ${error.localizedMessage ?: "خطأ في الاتصال"}",
                            success = false
                        )
                    }
                }
            }
            .addOnFailureListener { error ->
                refreshingAccountAccess = false
                hasFullAccess = false
                android.util.Log.e("MaktabiAuth", "Could not refresh account email verification.", error)
                showEmailVerificationPage(error)
            }
    }

    private fun showEmailVerificationPage(error: Exception? = null) {
        currentPage = "email_verification"
        pageHistory.clear()
        val email = firebaseAuth.currentUser?.email.orEmpty()
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(24), dp(28), dp(24), dp(28))
            addView(ImageView(this@MainActivity).apply {
                setImageResource(R.drawable.maktabi_logo)
                scaleType = ImageView.ScaleType.CENTER_INSIDE
            }, LinearLayout.LayoutParams(dp(140), dp(90)))
            addView(sectionTitle("Vérifiez votre adresse email", "تحقق من بريدك الإلكتروني"), marginParams(0, 16, 0, 12))
            addView(bilingualLabel(
                if (error == null) {
                    "Un lien de confirmation a été envoyé à $email. Ouvrez-le pour confirmer que cette adresse vous appartient, puis revenez ici."
                } else {
                    "Impossible d'envoyer ou de vérifier le lien. Vérifiez votre connexion, puis réessayez."
                },
                if (error == null) {
                    "أرسلنا رابط تأكيد إلى $email. افتحه لتأكيد ملكية البريد، ثم عُد إلى هنا."
                } else {
                    "تعذر إرسال رابط التأكيد أو التحقق منه. تحقق من اتصال الإنترنت ثم أعد المحاولة."
                },
                15,
                if (error == null) muted else Color.rgb(183, 55, 55),
                false
            ), marginParams(0, 0, 0, 18))
            addView(actionButton(languageText("J'ai confirmé mon adresse", "لقد أكدت بريدي الإلكتروني")) {
                refreshAccountAccess { showDashboard() }
            }, marginParams(0, 0, 0, 10))
            lateinit var resendButton: Button
            resendButton = actionButton(languageText("Renvoyer le lien", "إعادة إرسال الرابط")) {
                val user = firebaseAuth.currentUser
                if (user == null) {
                    showWelcome()
                } else {
                    resendButton.isEnabled = false
                    user.sendEmailVerification()
                        .addOnSuccessListener {
                            resendButton.isEnabled = true
                            showTransientMessage(
                                "Lien de confirmation envoyé à ${user.email}.",
                                "تم إرسال رابط التأكيد إلى ${user.email}.",
                                success = true
                            )
                        }
                        .addOnFailureListener { sendError ->
                            resendButton.isEnabled = true
                            android.util.Log.e("MaktabiAuth", "Could not resend verification email.", sendError)
                            showTransientMessage(
                                "Impossible d'envoyer le lien: ${sendError.localizedMessage ?: "erreur inconnue"}",
                                "تعذر إرسال الرابط: ${sendError.localizedMessage ?: "خطأ غير معروف"}",
                                success = false
                            )
                        }
                }
            }
            addView(resendButton, marginParams(0, 0, 0, 10))
            addView(actionButton(languageText("Se déconnecter", "تسجيل الخروج")) {
                firebaseAuth.signOut()
                hasFullAccess = false
                useAuthAccount()
                showWelcome()
            })
        }
        setContentView(ScrollView(this).apply {
            isFillViewport = true
            addView(content)
        })
    }

    private fun showActivationRequiredDialog() {
        if (hasFullAccess || !isUserLoggedIn()) return
        PopupDialogBuilder(this)
            .setTitle(languageText("Activation requise", "التفعيل مطلوب"))
            .setMessage(languageText(
                "Vous devez activer votre compte pour accéder à toutes les fonctionnalités de l'application MAKTABI.",
                "يجب تفعيل حسابك للوصول إلى جميع ميزات تطبيق MAKTABI."
            ))
            .setNegativeButton(languageText("Plus tard", "لاحقاً"), null)
            .setPositiveButton(languageText("Saisir le code", "إدخال الرمز")) { _, _ ->
                showActivationPage()
            }
            .show()
    }

    private fun checkAccountActivation(onResult: (Boolean, Exception?) -> Unit) {
        val user = firebaseAuth.currentUser
        if (user == null) {
            hasFullAccess = false
            onResult(false, null)
            return
        }
        if (isActivationAdmin()) {
            hasFullAccess = true
            onResult(true, null)
            return
        }
        if (!user.isEmailVerified) {
            hasFullAccess = false
            onResult(false, null)
            return
        }
        firestore.collection("maktabiLicenses").document(user.uid).get()
            .addOnSuccessListener { license ->
                val activated = license.getString("uid") == user.uid &&
                    license.getString("email").equals(user.email, ignoreCase = true)
                hasFullAccess = activated
                onResult(activated, null)
            }
            .addOnFailureListener { error ->
                hasFullAccess = false
                android.util.Log.e("MaktabiActivation", "Could not verify account activation.", error)
                onResult(false, error)
            }
    }

    private fun showActivationPage(error: Exception? = null) {
        currentPage = "activation"
        pageHistory.clear()
        val codeInput = styleInput(EditText(this).apply {
            hint = languageText("Code d'activation", "رمز التفعيل")
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS
            setSingleLine(true)
        })
        val message = bilingualLabel(
            if (error == null) {
                "Saisissez le code à usage unique fourni par l'administrateur pour activer ce compte."
            } else {
                "Vérification impossible. Vérifiez votre connexion Internet puis réessayez."
            },
            if (error == null) {
                "أدخل رمز التفعيل لمرة واحدة الذي قدمه المسؤول لتفعيل هذا الحساب."
            } else {
                "تعذر التحقق. تحقق من اتصال الإنترنت ثم أعد المحاولة."
            },
            15,
            if (error == null) muted else Color.rgb(183, 55, 55),
            false
        )
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(24), dp(24), dp(24), dp(32))
            addView(ImageView(this@MainActivity).apply {
                setImageResource(R.drawable.maktabi_logo)
                scaleType = ImageView.ScaleType.CENTER_INSIDE
            }, LinearLayout.LayoutParams(dp(140), dp(90)))
            addView(sectionTitle("Activation du compte", "تفعيل الحساب"), marginParams(0, 16, 0, 10))
            addView(message, marginParams(0, 0, 0, 18))
            addView(codeInput, marginParams(0, 0, 0, 12))
            lateinit var activateButton: Button
            activateButton = actionButton(languageText("Activer", "تفعيل")) {
                val user = firebaseAuth.currentUser
                if (user == null) {
                    showWelcome()
                    return@actionButton
                }
                val code = codeInput.text.toString()
                    .uppercase(Locale.ROOT)
                    .filter { it.isLetterOrDigit() }
                if (!code.matches(Regex("[A-F0-9]{32}"))) {
                    showTransientMessage(
                        "Saisissez un code d'activation valide.",
                        "أدخل رمز تفعيل صالحاً.",
                        success = false
                    )
                    return@actionButton
                }
                activateButton.isEnabled = false
                val codeReference = firestore.collection("activationCodes").document(code)
                val licenseReference = firestore.collection("maktabiLicenses").document(user.uid)
                firestore.runTransaction { transaction ->
                    val codeDocument = transaction.get(codeReference)
                    val licenseDocument = transaction.get(licenseReference)
                    if (licenseDocument.exists()) {
                        throw IllegalStateException("This account is already activated.")
                    }
                    if (!codeDocument.exists() || codeDocument.getString("status") != "available") {
                        throw IllegalArgumentException("This code is invalid or has already been used.")
                    }
                    transaction.update(
                        codeReference,
                        mapOf(
                            "status" to "used",
                            "usedBy" to user.uid,
                            "usedByEmail" to user.email.orEmpty(),
                            "usedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    transaction.set(
                        licenseReference,
                        mapOf(
                            "uid" to user.uid,
                            "email" to user.email.orEmpty(),
                            "codeId" to code,
                            "activatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    null
                }.addOnSuccessListener {
                    hasFullAccess = true
                    startFirestoreAccountSync()
                    syncNotificationOptInFromSystemPermission()
                    showTransientMessage("Compte activé", "تم تفعيل الحساب", success = true)
                    showDashboard()
                }.addOnFailureListener { activationError ->
                    android.util.Log.w("MaktabiActivation", "Code activation failed.", activationError)
                    activateButton.isEnabled = true
                    showTransientMessage(
                        if (activationError is IllegalArgumentException) {
                            "Ce code est invalide ou a déjà été utilisé."
                        } else if (activationError is IllegalStateException) {
                            "Ce compte est déjà activé."
                        } else {
                            "Impossible d'activer le compte. Vérifiez votre connexion et réessayez."
                        },
                        if (activationError is IllegalArgumentException) {
                            "الرمز غير صالح أو سبق استخدامه."
                        } else if (activationError is IllegalStateException) {
                            "هذا الحساب مفعل بالفعل."
                        } else {
                            "تعذر تفعيل الحساب. تحقق من اتصال الإنترنت ثم أعد المحاولة."
                        },
                        success = false
                    )
                }
            }
            addView(activateButton, LinearLayout.LayoutParams(-1, dp(52)))
            addView(actionButton(languageText("Retour au tableau de bord", "العودة إلى الرئيسية")) {
                showDashboard()
            }, marginParams(0, 10, 0, 0))
            addView(actionButton(languageText("Vérifier mon activation", "التحقق من التفعيل")) {
                refreshAccountAccess { showDashboard() }
            }, marginParams(0, 10, 0, 0))
            if (isActivationAdmin()) {
                addView(actionButton(languageText("Gérer les codes", "إدارة الرموز")) {
                    showActivationCodesPage()
                }, marginParams(0, 10, 0, 0))
            }
            addView(actionButton(languageText("Se déconnecter", "تسجيل الخروج")) {
                firebaseAuth.signOut()
                hasFullAccess = false
                authAccount.edit().remove("password").apply()
                useAuthAccount()
                showWelcome()
            }, marginParams(0, 10, 0, 0))
        }
        setContentView(ScrollView(this).apply {
            isFillViewport = true
            addView(content)
        })
    }

    private fun showActivationCodesPage(addToHistory: Boolean = true) {
        if (!isActivationAdmin()) {
            showDashboard()
            return
        }
        if (addToHistory && currentPage != "activation_codes") pageHistory.add(currentPage)
        currentPage = "activation_codes"
        val content = pageContent("Codes d'activation", "رموز التفعيل")
        val codeList = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        content.addView(
            bilingualLabel(
                "Chaque code ne peut activer qu'un seul compte. Copiez-le et transmettez-le à son utilisateur.",
                "يمكن لكل رمز تفعيل حساب واحد فقط. انسخه وأرسله إلى المستخدم.",
                14,
                muted,
                false
            ),
            marginParams(0, 0, 0, 14)
        )
        content.addView(actionButton(languageText("Générer un code", "إنشاء رمز")) {
            val bytes = ByteArray(16).also(activationCodeRandom::nextBytes)
            val code = bytes.joinToString("") { "%02X".format(it.toInt() and 0xff) }
            val adminEmail = firebaseAuth.currentUser?.email.orEmpty()
            firestore.collection("activationCodes").document(code)
                .set(
                    mapOf(
                        "status" to "available",
                        "createdBy" to adminEmail,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                .addOnSuccessListener {
                    val codeView = TextView(this).apply {
                        text = code
                        textSize = 20f
                        gravity = Gravity.CENTER
                        setTextColor(ink)
                        setPadding(dp(12), dp(16), dp(12), dp(16))
                        setTextIsSelectable(true)
                    }
                    PopupDialogBuilder(this)
                        .setTitle(languageText("Nouveau code à usage unique", "رمز جديد لمرة واحدة"))
                        .setMessage(languageText(
                            "Transmettez ce code à une seule personne. Il ne pourra plus être utilisé après activation.",
                            "أرسل هذا الرمز لشخص واحد فقط. لن يمكن استخدامه مجدداً بعد التفعيل."
                        ))
                        .setView(codeView)
                        .setPositiveButton(languageText("Copier", "نسخ")) { _, _ ->
                            val clipboard = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText("Maktabi activation code", code))
                            showTransientMessage("Code copié", "تم نسخ الرمز", success = true)
                        }
                        .setNegativeButton(languageText("Fermer", "إغلاق"), null)
                        .show()
                    loadActivationCodes(codeList)
                }
                .addOnFailureListener { error ->
                    android.util.Log.e("MaktabiActivation", "Could not create activation code.", error)
                    showTransientMessage(
                        "Impossible de créer le code: ${error.localizedMessage ?: "erreur inconnue"}",
                        "تعذر إنشاء الرمز: ${error.localizedMessage ?: "خطأ غير معروف"}",
                        success = false
                    )
                }
        }, marginParams(0, 0, 0, 16))
        content.addView(codeList)
        loadActivationCodes(codeList)
        setContentView(pageWithHeader(ScrollView(this).apply { addView(content) }))
    }

    private fun loadActivationCodes(container: LinearLayout) {
        if (!isActivationAdmin()) return
        container.removeAllViews()
        firestore.collection("activationCodes")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(100)
            .get()
            .addOnSuccessListener { result ->
                if (result.isEmpty) {
                    container.addView(bilingualLabel("Aucun code créé", "لم يتم إنشاء أي رمز", 15, muted, false))
                } else {
                    result.documents.forEach { document ->
                        val status = document.getString("status").orEmpty()
                        val details = if (status == "used") {
                            "${document.getString("usedByEmail").orEmpty()} · ${document.id}"
                        } else {
                            document.id
                        }
                        container.addView(LinearLayout(this).apply {
                            orientation = LinearLayout.VERTICAL
                            setPadding(dp(14), dp(12), dp(14), dp(12))
                            background = roundedSurface(if (status == "used") popupGreen else inputGreen)
                            addView(label(
                                if (status == "used") languageText("Utilisé", "مستخدم") else languageText("Disponible", "متاح"),
                                14,
                                if (status == "used") muted else ink,
                                true
                            ))
                            addView(label(details, 13, ink, false), marginParams(0, 4, 0, 0))
                        }, marginParams(0, 0, 0, 8))
                    }
                }
            }
            .addOnFailureListener { error ->
                android.util.Log.e("MaktabiActivation", "Could not load activation codes.", error)
                showTransientMessage(
                    "Impossible de charger les codes: ${error.localizedMessage ?: "erreur inconnue"}",
                    "تعذر تحميل الرموز: ${error.localizedMessage ?: "خطأ غير معروف"}",
                    success = false
                )
            }
    }

    private fun showNotificationDetails(notification: InAppNotification) {
        val details = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(10), dp(20), dp(4))
            val messageView = label(notification.message, 16, ink, false)
            linkifyNotificationMessage(messageView, notification.message)
            addView(messageView)
        }
        val dialog = PopupDialogBuilder(this)
            .setTitle(notification.title)
            .setView(ScrollView(this).apply { addView(details) })
            .setPositiveButton(languageText("Fermer", "إغلاق"), null)
            .create()
        dialog.setOnShowListener {
            styleTheme2Dialog(dialog)
            centerDialogAction(dialog, AlertDialog.BUTTON_POSITIVE)
        }
        dialog.show()
        if (!notification.isSentCopy &&
            !notification.isRead &&
            firebaseAuth.currentUser?.email.equals(notification.recipientEmail, true)
        ) {
            firestore.collection("inAppNotifications").document(notification.id)
                .update("read", true, "readAt", FieldValue.serverTimestamp())
                .addOnFailureListener { error ->
                    android.util.Log.e("MaktabiNotifications", "Could not mark inbox message as read.", error)
                    showTransientMessage(
                        "Impossible de marquer la notification comme lue: ${error.localizedMessage ?: "erreur inconnue"}",
                        "تعذر وضع علامة مقروء على الإشعار: ${error.localizedMessage ?: "خطأ غير معروف"}",
                        success = false
                    )
                }
        }
    }

    private fun linkifyNotificationMessage(textView: TextView, message: String) {
        val linkedText = SpannableStringBuilder(message)
        Linkify.addLinks(linkedText, Linkify.WEB_URLS or Linkify.EMAIL_ADDRESSES)
        NotificationPhoneLinks.find(message).forEach { phoneLink ->
            linkedText.setSpan(
                URLSpan(phoneLink.dialUri),
                phoneLink.start,
                phoneLink.endExclusive,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
        }
        textView.text = linkedText
        textView.movementMethod = LinkMovementMethod.getInstance()
        textView.linksClickable = true
        textView.highlightColor = Color.TRANSPARENT
        textView.setOnLongClickListener {
            copyTextToClipboard(textView.text.toString())
            true
        }
    }

    private fun copyTextToClipboard(text: String) {
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("Maktabi", text))
        toast(languageText("Texte copié", "تم نسخ النص"))
    }

    private fun confirmDeleteInAppNotification(notification: InAppNotification) {
        if (firebaseAuth.currentUser?.email.equals(notificationAdminEmail, true)) {
            showAdminNotificationDeleteOptions(notification)
            return
        }
        if (notification.isSentCopy) return
        PopupDialogBuilder(this)
            .setTitle(languageText("Supprimer cette notification ?", "حذف هذا الإشعار؟"))
            .setMessage(languageText("Cela la supprimera uniquement de votre boîte de réception.", "سيؤدي هذا إلى حذفها من صندوق الوارد لديك فقط."))
            .setNegativeButton(languageText("Annuler", "إلغاء"), null)
            .setPositiveButton(languageText("Supprimer", "حذف")) { _, _ ->
                firestore.collection("inAppNotifications").document(notification.id)
                    .delete()
                    .addOnSuccessListener {
                        showTransientMessage("Notification supprimée", "تم حذف الإشعار", success = true)
                    }
                    .addOnFailureListener { error ->
                        android.util.Log.e("MaktabiNotifications", "Could not delete inbox message.", error)
                        showTransientMessage(
                            "Impossible de supprimer la notification: ${error.localizedMessage ?: "erreur inconnue"}",
                            "تعذر حذف الإشعار: ${error.localizedMessage ?: "خطأ غير معروف"}",
                            success = false
                        )
                    }
            }
            .show()
    }

    private fun showAdminNotificationDeleteOptions(notification: InAppNotification) {
        if (!firebaseAuth.currentUser?.email.equals(notificationAdminEmail, true)) return
        lateinit var dialog: AlertDialog
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(12))
            addView(
                bilingualLabel(
                    "Choisissez où supprimer ce message.",
                    "اختر مكان حذف هذه الرسالة.",
                    15,
                    ink,
                    false
                ),
                marginParams(0, 0, 0, 12)
            )
            addView(LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.HORIZONTAL
                addView(
                    actionButton(languageText("Pour vous uniquement", "لديك فقط")) {
                        dialog.dismiss()
                        hideAdminNotification(notification)
                    },
                    LinearLayout.LayoutParams(0, dp(54), 1f)
                )
                addView(
                    actionButton(languageText("Pour tout le monde", "للجميع")) {
                        dialog.dismiss()
                        deleteAdminNotificationForAll(notification)
                    },
                    marginWeightParams(8, 1f).apply { height = dp(54) }
                )
            })
            addView(
                actionButton(languageText("Annuler", "إلغاء")) { dialog.dismiss() },
                marginParams(0, 10, 0, 0)
            )
        }
        dialog = PopupDialogBuilder(this)
            .setTitle(languageText("Supprimer le message", "حذف الرسالة"))
            .setView(content)
            .create()
        dialog.setOnShowListener { styleTheme2Dialog(dialog) }
        dialog.show()
    }

    private fun hideAdminNotification(notification: InAppNotification) {
        val adminEmail = firebaseAuth.currentUser?.email?.trim()?.lowercase(Locale.ROOT)
        if (!adminEmail.equals(notificationAdminEmail, true)) return
        firestore.collection("adminNotificationHidden").document(notification.id)
            .set(
                mapOf(
                    "adminEmail" to adminEmail,
                    "notificationId" to notification.id,
                    "hiddenAt" to FieldValue.serverTimestamp()
                )
            )
            .addOnSuccessListener {
                adminHiddenNotificationIds.add(notification.id)
                showNotificationsPage(addToHistory = false)
                showTransientMessage("Message supprimé pour vous", "تم حذف الرسالة لديك فقط", success = true)
            }
            .addOnFailureListener { error ->
                android.util.Log.e("MaktabiNotifications", "Could not hide message from admin inbox.", error)
                showTransientMessage(
                    "Impossible de masquer le message: ${error.localizedMessage ?: "erreur inconnue"}",
                    "تعذر إخفاء الرسالة: ${error.localizedMessage ?: "خطأ غير معروف"}",
                    success = false
                )
            }
    }

    private fun deleteAdminNotificationForAll(notification: InAppNotification) {
        if (!firebaseAuth.currentUser?.email.equals(notificationAdminEmail, true)) return
        val batch = firestore.batch()
            .delete(firestore.collection("inAppNotifications").document(notification.id))
            .delete(firestore.collection("adminNotificationArchive").document(notification.id))
            .delete(firestore.collection("adminNotificationHidden").document(notification.id))
        batch.commit()
            .addOnSuccessListener {
                showTransientMessage("Message supprimé pour tout le monde", "تم حذف الرسالة للجميع", success = true)
            }
            .addOnFailureListener { error ->
                android.util.Log.e("MaktabiNotifications", "Could not delete message for everyone.", error)
                showTransientMessage(
                    "Impossible de supprimer le message: ${error.localizedMessage ?: "erreur inconnue"}",
                    "تعذر حذف الرسالة: ${error.localizedMessage ?: "خطأ غير معروف"}",
                    success = false
                )
            }
    }

    private fun showSendInAppNotificationDialog() {
        if (!firebaseAuth.currentUser?.email.equals(notificationAdminEmail, true)) {
            toast(languageText("Action réservée à l'administrateur", "هذا الإجراء مخصص للمسؤول"))
            return
        }
        val recipient = styleInput(EditText(this).apply {
            hint = languageText("Email du destinataire", "بريد المستلم")
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
            setSingleLine(true)
            setText("tomynilson3@gmail.com")
        })
        val title = styleInput(EditText(this).apply {
            hint = languageText("Titre", "العنوان")
            setSingleLine(true)
            setText(languageText("Test notification", "إشعار تجريبي"))
        })
        val message = styleInput(EditText(this).apply {
            hint = languageText("Message", "الرسالة")
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            gravity = Gravity.TOP or Gravity.START
            minLines = 3
            setText("hello, just an example and a test")
        })
        val form = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(4))
            addView(recipient)
            addView(title, marginParams(0, 10, 0, 0))
            addView(message, marginParams(0, 10, 0, 0))
        }
        val dialog = PopupDialogBuilder(this)
            .setTitle(languageText("Nouvelle notification", "إشعار جديد"))
            .setView(ScrollView(this).apply { addView(form) })
            .setNegativeButton(languageText("Annuler", "إلغاء"), null)
            .setPositiveButton(languageText("Envoyer", "إرسال"), null)
            .create()
        activeNotificationSendDialog = dialog
        dialog.setOnDismissListener {
            if (activeNotificationSendDialog === dialog) {
                activeNotificationSendDialog = null
            }
        }
        dialog.setOnShowListener {
            styleTheme2Dialog(dialog)
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val recipientEmail = recipient.text.toString().trim().lowercase(Locale.ROOT)
                val notificationTitle = title.text.toString().trim()
                val notificationMessage = message.text.toString().trim()
                when {
                    !android.util.Patterns.EMAIL_ADDRESS.matcher(recipientEmail).matches() ->
                        toast(languageText("Saisissez une adresse email valide", "أدخل بريدا إلكترونيا صالحا"))
                    notificationTitle.isBlank() || notificationMessage.isBlank() ->
                        toast(languageText("Le titre et le message sont obligatoires", "العنوان والرسالة مطلوبان"))
                    notificationTitle.length > 120 || notificationMessage.length > 4000 ->
                        toast(languageText("Le titre ou le message est trop long", "العنوان أو الرسالة طويل جدا"))
                    else -> {
                        val senderEmail = firebaseAuth.currentUser?.email?.trim()?.lowercase(Locale.ROOT)
                            ?: return@setOnClickListener
                        sendInAppNotification(
                            dialog,
                            recipientEmail,
                            notificationTitle,
                            notificationMessage,
                            senderEmail
                        )
                    }
                }
            }
            centerDialogActions(dialog, AlertDialog.BUTTON_NEGATIVE, AlertDialog.BUTTON_POSITIVE)
        }
        dialog.show()
    }

    private fun sendInAppNotification(
        dialog: AlertDialog,
        recipientEmail: String,
        notificationTitle: String,
        notificationMessage: String,
        senderEmail: String
    ) {
        val sendButton = dialog.getButton(AlertDialog.BUTTON_POSITIVE)
        sendButton.isEnabled = false
        val notificationReference = firestore.collection("inAppNotifications").document()
        val archiveReference = firestore.collection("adminNotificationArchive").document(notificationReference.id)
        val notificationData = mapOf(
            "recipientEmail" to recipientEmail,
            "title" to notificationTitle,
            "message" to notificationMessage,
            "senderEmail" to senderEmail,
            "sentAt" to FieldValue.serverTimestamp(),
            "read" to false,
            "readAt" to null
        )
        firestore.batch()
            .set(notificationReference, notificationData)
            .set(archiveReference, notificationData + ("read" to true))
            .commit()
            .addOnSuccessListener {
                dialog.dismiss()
                showTransientMessage("Notification envoyée", "تم إرسال الإشعار", success = true)
            }
            .addOnFailureListener { error ->
                android.util.Log.e("MaktabiNotifications", "Could not send notification.", error)
                sendButton.isEnabled = true
                showNotificationSendError(error)
            }
    }

    private fun showNotificationSendError(error: Exception) {
        val needsConsent = error is com.google.firebase.firestore.FirebaseFirestoreException &&
            error.code == com.google.firebase.firestore.FirebaseFirestoreException.Code.PERMISSION_DENIED
        showTransientMessage(
            if (needsConsent) "Le destinataire doit avoir activé les notifications dans l'application."
            else "Échec de l'envoi: ${error.localizedMessage ?: "erreur inconnue"}",
            if (needsConsent) "يجب على المستلم تفعيل الإشعارات في التطبيق."
            else "فشل الإرسال: ${error.localizedMessage ?: "خطأ غير معروف"}",
            success = false
        )
    }

    private fun startDashboardLogoAnimation(logo: ImageView) {
        var activeAnimation: android.animation.AnimatorSet? = null
        val pulse = object : Runnable {
            override fun run() {
                if (!logo.isAttachedToWindow || currentPage != "dashboard") return
                val shine = ValueAnimator.ofFloat(0f, 0.72f, 0f).apply {
                    duration = 1_000L
                    addUpdateListener { animator ->
                        val alpha = (animator.animatedValue as Float * 255).toInt().coerceIn(0, 255)
                        logo.colorFilter = if (alpha == 0) null else PorterDuffColorFilter(
                            Color.argb(alpha, 255, 205, 72),
                            PorterDuff.Mode.SRC_ATOP
                        )
                    }
                }
                activeAnimation = android.animation.AnimatorSet().apply {
                    playTogether(
                        android.animation.ObjectAnimator.ofFloat(logo, View.ROTATION_Y, 0f, 360f),
                        shine
                    )
                    duration = 1_000L
                    interpolator = AccelerateDecelerateInterpolator()
                    addListener(object : android.animation.AnimatorListenerAdapter() {
                        override fun onAnimationEnd(animation: android.animation.Animator) {
                            logo.rotationY = 0f
                            logo.colorFilter = null
                            activeAnimation = null
                        }

                        override fun onAnimationCancel(animation: android.animation.Animator) {
                            logo.rotationY = 0f
                            logo.colorFilter = null
                            activeAnimation = null
                        }
                    })
                    start()
                }
                logo.postDelayed(this, 5_000L)
            }
        }
        logo.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(view: View) {
                logo.cameraDistance = dp(1_000).toFloat()
                view.postDelayed(pulse, 5_000L)
            }

            override fun onViewDetachedFromWindow(view: View) {
                view.removeCallbacks(pulse)
                activeAnimation?.cancel()
                logo.rotationY = 0f
                logo.colorFilter = null
            }
        })
    }

    private fun summaryRow(): View = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        addView(statCard(caseRecords.count { !it.disposed }.toString(), "En cours", "جارية", ink).apply { setOnClickListener { openDossiersPage() } }, LinearLayout.LayoutParams(0, dp(118), 1f))
        addView(statCard(archivedCases.toString(), "Archive", "أرشيف", ink).apply { setOnClickListener { showDossiersPage(true) } }, marginWeightParams(10, 1f))
        addView(statCard(paymentCount.toString(), "Paiements", "الأتعاب", ink).apply { setOnClickListener { showPaymentsDialog() } }, marginWeightParams(10, 1f))
    }

    private fun statCard(value: String, french: String, arabic: String, accent: Int): View = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(7), dp(3), dp(5), dp(2))
        val cardType = when {
            french.contains("En cours", true) || arabic.contains("جارية", true) -> "home_summary_1"
            french.contains("Archive", true) || arabic.contains("أرشيف", true) -> "home_summary_2"
            french.contains("Paiements", true) || arabic.contains("الأتعاب", true) -> "home_summary_3"
            french.contains("Aucune audience", true) || arabic.contains("جلسات", true) -> "empty_audience"
            french.contains("Aucun recours", true) || arabic.contains("طعون", true) -> "empty_recours"
            french.contains("Aucune plainte", true) || arabic.contains("شكاوى", true) -> "empty_complaint"
            else -> "home_summary_1"
        }
        applyCardBackground(cardType, popupGreen)
        elevation = dp(2).toFloat()
        gravity = Gravity.CENTER
        addView(compactCardText(label(value, 39, accent, true).apply { gravity = Gravity.CENTER }), LinearLayout.LayoutParams(-1, -2))
        addView(compactCardText(verticalBilingualLabel(french, arabic, 18, muted, false)), LinearLayout.LayoutParams(-1, -2))
    }

    private fun compactCardText(view: View): View {
        if (view is TextView) view.includeFontPadding = false
        if (view is ViewGroup) {
            for (index in 0 until view.childCount) compactCardText(view.getChildAt(index))
        }
        return view
    }

    private fun verticalBilingualLabel(french: String, arabic: String, size: Int, color: Int, bold: Boolean): View = when (currentLanguage()) {
        LANG_FR -> label(french, size, color, bold).apply { gravity = Gravity.CENTER }
        LANG_AR -> label(arabic, size, color, bold).apply { textDirection = View.TEXT_DIRECTION_RTL; gravity = Gravity.CENTER }
        else -> label(french, size, color, bold).apply { gravity = Gravity.CENTER }
    }

    private fun scheduleInfoButton(record: CaseRecord): View = FrameLayout(this).apply {
        contentDescription = languageText("Show case information", "عرض معلومات الملف")
        isClickable = true
        isFocusable = true
        background = if (maktabiDarkMode) {
            GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(darkModeInfoCircleColor)
            }
        } else {
            getDrawable(R.drawable.calendar_selected_day)
        }
        addView(TextView(this@MainActivity).apply {
            text = "i"
            textSize = 14f
            setTypeface(null, Typeface.BOLD)
            setTextColor(if (maktabiDarkMode) paper else ink)
            gravity = Gravity.CENTER
            isClickable = false
            isFocusable = false
        }, FrameLayout.LayoutParams(-1, -1))
        setOnClickListener {
            val currentRecord = caseRecords.firstOrNull { caseKey(it) == caseKey(record) } ?: record
            showScheduleInfoDialog(currentRecord)
        }
    }

    private fun wrapCardWithInfoButton(cardContent: View, record: CaseRecord): View = FrameLayout(this).apply {
        addView(cardContent, FrameLayout.LayoutParams(-1, -1))
        val infoBtn = scheduleInfoButton(record)
        addView(infoBtn, FrameLayout.LayoutParams(dp(24), dp(24), Gravity.TOP or Gravity.END).apply { setMargins(0, dp(6), dp(6), 0) })
    }

    private fun oppositionBadge(record: CaseRecord): View? {
        if (!isOppositionProcedureCase(record)) return null
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.LEFT or Gravity.CENTER_VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_LTR
            addView(label(languageText("Opposition", "معارضة"), 16, Color.rgb(190, 52, 48), true))
        }
    }

    private fun hearingSquare(record: CaseRecord, title: String, arabicTitle: String, time: String, arabicTime: String, accent: Int): View {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(6), dp(6), dp(6), dp(6))
            applyCardBackground("home_audience", popupGreen)
            elevation = dp(2).toFloat()
            oppositionBadge(record)?.let { addView(it, LinearLayout.LayoutParams(-1, dp(24))) }
            addView(caseCardNumber(record, 24))
            addView(compactCardText(label(upcomingDate(record), 23, gold, true).apply { gravity = Gravity.CENTER }), marginParams(0, 0, 0, 0))
            addView(label(displayClientName(record.client), 19, ink, true).apply { gravity = Gravity.CENTER }, marginParams(0, 3, 0, 0))
            addView(label(displayAdverseName(record), 18, ink, false).apply { gravity = Gravity.CENTER }, marginParams(0, 1, 0, 0))
            addView(label(displayChoice(record.jurisdiction), 17, ink, false).apply { gravity = Gravity.CENTER }, marginParams(0, 1, 0, 0))
            addView(label(displayChoice(record.type), 17, ink, false).apply { gravity = Gravity.CENTER }, marginParams(0, 1, 0, 0))
            caseUpdates[caseKey(record)]?.lastOrNull()?.reason?.takeIf { it.isNotBlank() }?.let { reason ->
                addView(label(reason, 17, gold, true).apply { gravity = Gravity.CENTER }, marginParams(0, 1, 0, 0))
            }
            addView(compactCountdown(takdimatiCountdown(record).apply { setOnClickListener { showTakdimatiPage() } }), countdownLayoutParams(3))
            setOnClickListener { openCaseDetails(record) }
        }
        return wrapCardWithInfoButton(card, record)
    }

    private fun hearingSquares(): View = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        val records = caseRecords.filter { !it.disposed && nextDashboardUpcomingAudience(it) != null }
            .sortedBy { nextDashboardUpcomingAudience(it)?.first ?: "9999-99-99" }
            .distinctBy { caseKey(it) }
        val newAppealAudiences = recoursAudiences.filter {
            !it.archived &&
                it.isAppeal && !it.awaitingSchedule &&
                audienceDateKey(it.hearingDate)?.let { date -> date >= todayKey() } == true
        }
            .sortedBy { audienceDateKey(it.hearingDate) }
        if (records.isEmpty() && newAppealAudiences.isEmpty()) {
            addView(statCard("0", "Aucune audience", "لا توجد جلسات", muted), LinearLayout.LayoutParams(0, dp(170), 1f))
            return@apply
        }
        val audienceCards = records.mapNotNull { record ->
            nextDashboardUpcomingAudience(record)?.let { (dateKey, _) ->
                dateKey to hearingSquare(record, "Audience", "جلسة", upcomingDate(record), upcomingDate(record), gold)
            }
        } + newAppealAudiences.mapNotNull { audience ->
            audienceDateKey(audience.hearingDate)?.let { it to recoursAudienceCard(audience) }
        }
        val cards = LinearLayout(this@MainActivity).apply { orientation = LinearLayout.HORIZONTAL }
        audienceCards.sortedBy { it.first }.forEachIndexed { index, (_, card) ->
            cards.addView(card, LinearLayout.LayoutParams(dp(230), dp(330)).apply {
                setMargins(if (index == 0) 0 else dp(10), 0, 0, 0)
            })
        }
        addView(HorizontalScrollView(this@MainActivity).apply { isHorizontalScrollBarEnabled = false; addView(cards) }, LinearLayout.LayoutParams(-1, dp(330)))
    }

    private fun recoursSection(): View = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        val records = recoursRecords()
        val followUpAudiences = recoursAudiences.filter {
            !it.archived && !it.awaitingSchedule && !it.isAppeal
        }
        if (records.isEmpty() && followUpAudiences.isEmpty()) {
            addView(statCard("0", "Aucun recours actuellement", "لا يوجد طعون حاليا", muted), LinearLayout.LayoutParams(0, dp(170), 1f))
        } else {
            val cards = LinearLayout(this@MainActivity).apply { orientation = LinearLayout.HORIZONTAL }
            val recoursCards = (
                records.map { record ->
                    val remaining = recoursDeadline(record)?.minus(System.currentTimeMillis())
                    val absent = requiresOppositionBeforeAppeal(record)
                    Triple(
                        DeadlineDisplayRules.cardOrder(remaining, absent = absent),
                        recoursDeadline(record) ?: Long.MAX_VALUE,
                        recoursCaseCard(record)
                    )
                } + followUpAudiences.map { audience ->
                    val deadline = followUpRecoursDeadline(audience.startDate)
                    Triple(
                        DeadlineDisplayRules.cardOrder(deadline?.minus(System.currentTimeMillis())),
                        deadline ?: Long.MAX_VALUE,
                        followUpRecoursCard(audience)
                    )
                }
            ).sortedWith(compareBy<Triple<Int, Long, View>> { it.first }.thenBy { it.second })
            recoursCards.forEachIndexed { index, card ->
                cards.addView(card.third, LinearLayout.LayoutParams(dp(230), dp(330)).apply {
                    setMargins(if (index == 0) 0 else dp(10), 0, 0, 0)
                })
            }
            addView(HorizontalScrollView(this@MainActivity).apply { isHorizontalScrollBarEnabled = false; addView(cards) }, LinearLayout.LayoutParams(-1, dp(330)))
        }
    }

    private fun appealSection(): View = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        val pendingAppeals = recoursAudiences.filter { !it.archived && it.isAppeal && it.awaitingSchedule }
        val scheduledAppeals = recoursAudiences.filter {
            !it.archived && it.isAppeal && !it.awaitingSchedule &&
                audienceDateKey(it.hearingDate)?.let { date -> date >= todayKey() } == true
        }
        val activeRecords = (appealCountdownRecords() + linkedAppealCaseRecords())
            .distinctBy(::caseKey)
        if (pendingAppeals.isEmpty() && scheduledAppeals.isEmpty() && activeRecords.isEmpty()) {
            addView(statCard("0", "Aucun appel à traiter", "لا توجد استئنافات قيد المتابعة", muted), LinearLayout.LayoutParams(0, dp(170), 1f))
            return@apply
        }
        val cards = LinearLayout(this@MainActivity).apply { orientation = LinearLayout.HORIZONTAL }
        val appealCards = (
            pendingAppeals.map { audience ->
                Triple(
                    DeadlineDisplayRules.cardOrder(null, awaitingSchedule = true),
                    Long.MAX_VALUE,
                    pendingAppealCard(audience)
                )
            } + scheduledAppeals.map { audience ->
                val hearingDate = audienceDateKey(audience.hearingDate)
                    ?.let { parseDateSafely(it, "yyyy-MM-dd")?.time }
                Triple(
                    DeadlineDisplayRules.cardOrder(hearingDate?.minus(System.currentTimeMillis())),
                    hearingDate ?: Long.MAX_VALUE,
                    recoursAudienceCard(audience)
                )
            } + activeRecords.map { record ->
                val remaining = recoursDeadline(record)?.minus(System.currentTimeMillis())
                val absent = requiresOppositionBeforeAppeal(record)
                Triple(
                    DeadlineDisplayRules.cardOrder(remaining, absent = absent),
                    recoursDeadline(record) ?: Long.MAX_VALUE,
                    recoursCaseCard(record)
                )
            }
        ).sortedWith(compareBy<Triple<Int, Long, View>> { it.first }.thenBy { it.second })
        appealCards.forEachIndexed { index, card ->
            cards.addView(card.third, LinearLayout.LayoutParams(dp(230), dp(330)).apply {
                setMargins(if (index == 0) 0 else dp(10), 0, 0, 0)
            })
        }
        addView(HorizontalScrollView(this@MainActivity).apply {
            isHorizontalScrollBarEnabled = false
            addView(cards)
        }, LinearLayout.LayoutParams(-1, dp(330)))
    }

    private fun pendingAppealCard(audience: RecoursAudience): View = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER
        setPadding(dp(8), dp(8), dp(8), dp(8))
        applyCardBackground("recours", popupGreen)
        elevation = dp(2).toFloat()
        addView(label(audience.title, 19, ink, true).apply { gravity = Gravity.CENTER })
        addView(label(languageText("En attente de programmation", "في انتظار الجدولة"), 18, gold, true).apply {
            gravity = Gravity.CENTER
        }, marginParams(0, 10, 0, 0))
        val sourceCase = caseRecords.firstOrNull { caseKey(it) == audience.sourceCaseKey }
        val clientNames = AppealPartyParser.parse(audience.client, "appellant")
            .joinToString(" || ") { it.name }
        val adverseNamesWithoutRoles = AppealPartyParser.parse(audience.adverse, "respondent")
            .joinToString(" || ") { it.name }
        val adverseName = displayAdverseName(adverseNamesWithoutRoles, "", "")
            .ifBlank { sourceCase?.let(::displayAdverseName).orEmpty() }
        adverseName.takeIf { it.isNotBlank() }?.let {
            addView(label(it, 16, muted, false).apply {
                gravity = Gravity.CENTER
            }, marginParams(0, 8, 0, 0))
        }
        addView(label(
            displayClientName(clientNames.ifBlank { sourceCase?.client.orEmpty() }),
            17,
            ink,
            true
        ).apply { gravity = Gravity.CENTER }, marginParams(0, 4, 0, 0))
        addView(label(displayChoice(audience.jurisdiction), 15, muted, false).apply {
            gravity = Gravity.CENTER
        }, marginParams(0, 4, 0, 0))
        addView(label(displayChoice(audience.type), 15, muted, false).apply {
            gravity = Gravity.CENTER
        }, marginParams(0, 4, 0, 0))
        addView(greenUpdateButton {
            showPendingAppealUpdateDialog(audience)
        }, LinearLayout.LayoutParams(-1, dp(54)).apply { setMargins(dp(4), dp(12), dp(4), 0) })
        setOnClickListener { showRecoursAudienceDetailsDialog(audience) }
    }

    private fun showPendingAppealUpdateDialog(audience: RecoursAudience) {
        val caseNumberOptions = (caseRecords.map { displayCaseNumber(it) } +
            recoursAudiences.map { it.caseNumber }.filter { it.isNotBlank() }.distinct())
            .distinct()
        val caseNumber = styleInput(AutoCompleteTextView(this).apply {
            hint = languageText("Numéro du dossier en appel", "رقم ملف جهة الاستئناف")
            gravity = Gravity.CENTER
            setAdapter(ArrayAdapter(this@MainActivity, android.R.layout.simple_dropdown_item_1line, caseNumberOptions))
            threshold = 1
        })
        val hearingDate = label(
            languageText("Choisir la prochaine audience", "اختر تاريخ الجلسة القادمة"),
            16,
            ink,
            false
        ).apply {
            gravity = Gravity.CENTER
            setPadding(dp(10), dp(12), dp(10), dp(12))
            background = roundedSurface(inputGreen)
            tag = ""
            setOnClickListener { recoursAudienceDatePicker(this) }
        }
        val reason = styleInput(AutoCompleteTextView(this).apply {
            hint = languageText("Motif / raison", "السبب")
            gravity = Gravity.CENTER
            threshold = 0
            setOnClickListener { showDropDown() }
            setOnFocusChangeListener { _, hasFocus -> if (hasFocus) post { showDropDown() } }
            setAdapter(ArrayAdapter(
                this@MainActivity,
                android.R.layout.simple_dropdown_item_1line,
                caseUpdateReasonChoices.map(::displayChoice)
            ))
        })
        val form = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), 0)
            addView(caseNumber)
            addView(hearingDate, marginParams(0, 8, 0, 0))
            addView(reason, marginParams(0, 8, 0, 0))
        }
        val dialog = PopupDialogBuilder(this)
            .setTitle(languageText("Mettre à jour l'appel", "تحديث الاستئناف"))
            .setView(form)
            .setNegativeButton(languageText("Annuler", "إلغاء"), null)
            .setPositiveButton(languageText("Enregistrer", "حفظ"), null)
            .create()
        dialog.setOnShowListener {
            styleTheme2Dialog(dialog)
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val value = caseNumber.text.toString().trim()
                val hearingDateValue = (hearingDate.tag as? String).orEmpty()
                val reasonValue = reason.text.toString().trim()
                if (value.isBlank() || hearingDateValue.isBlank() || reasonValue.isBlank()) {
                    toast(languageText(
                        "Renseignez le numéro, la prochaine audience et son motif",
                        "أدخل رقم الملف وتاريخ الجلسة القادمة وسببها"
                    ))
                    return@setOnClickListener
                }
                val index = recoursAudiences.indexOfFirst { it.id == audience.id }
                if (index < 0) {
                    toast(languageText("Appel introuvable", "تعذر العثور على الاستئناف"))
                    return@setOnClickListener
                }
                val sourceCase = caseRecords.firstOrNull { caseKey(it) == audience.sourceCaseKey }
                if (audience.sourceCaseKey.isNotBlank() && sourceCase == null) {
                    toast(languageText("Dossier d'origine introuvable", "تعذر العثور على الملف الأصلي"))
                    return@setOnClickListener
                }
                val docketDate = parseDateSafely(audience.startDate, "dd/MM/yyyy")
                    ?: parseDateSafely(hearingDateValue, "dd/MM/yyyy")
                val newYear = docketDate?.let { SimpleDateFormat("yyyy", Locale.US).format(it) }
                if (newYear == null) {
                    toast(languageText("Sélectionnez une date valide", "اختر تاريخا صالحا"))
                    return@setOnClickListener
                }
                val duplicate = findCaseWithNumber(value, newYear)
                if (duplicate != null) {
                    showDuplicateCaseNumber(duplicate) { dialog.dismiss() }
                    return@setOnClickListener
                }
                val clientParties = AppealPartyParser.parse(audience.client, "appellant")
                val adverseParties = AppealPartyParser.parse(audience.adverse, "respondent")
                val sourceDeliberation = sourceCase?.let { original ->
                    caseUpdates[caseKey(original)].orEmpty().lastOrNull(::isDeliberationUpdate)
                }
                val baseCase = sourceCase ?: CaseRecord(
                    number = "",
                    year = newYear,
                    title = audience.title,
                    client = clientParties.joinToString(" || ") { it.name },
                    phone = "",
                    adverse = adverseParties.joinToString(" || ") { it.name },
                    lawyer = "",
                    jurisdiction = audience.jurisdiction,
                    type = audience.type,
                    disposed = true,
                    wilaya = audience.wilaya
                )
                val newCase = baseCase.copy(
                    number = value,
                    year = newYear,
                    title = audience.title.ifBlank { baseCase.title },
                    client = clientParties.joinToString(" || ") { it.name }.ifBlank { baseCase.client },
                    adverse = adverseParties.joinToString(" || ") { it.name }.ifBlank { baseCase.adverse },
                    jurisdiction = audience.jurisdiction.ifBlank { baseCase.jurisdiction },
                    type = audience.type.ifBlank { baseCase.type },
                    disposed = false,
                    hearingDate = hearingDateValue,
                    indexNumber = "",
                    indexYear = "",
                    clientPosition = clientParties.joinToString(" || ") { it.role },
                    adversePosition = adverseParties.joinToString(" || ") { it.role },
                    wilaya = audience.wilaya.ifBlank { baseCase.wilaya },
                    closedScheduleDate = "",
                    closedJudgeNames = "",
                    closedScheduleTime = "",
                    closedScheduleRoom = "",
                    originalCaseNumber = sourceCase?.number.orEmpty(),
                    originalCaseYear = sourceCase?.year.orEmpty(),
                    originalDeliberationReason = sourceDeliberation?.reason.orEmpty(),
                    originalDeliberationDate = sourceDeliberation?.date ?: audience.startDate,
                    notificationDate = ""
                )
                val newCaseKey = caseKey(newCase)
                caseRecords.add(newCase)
                caseUpdates[newCaseKey] = mutableListOf(
                    CaseUpdate(hearingDateValue, languageText("Audience", "جلسة"), reasonValue)
                )
                sourceCase?.let { original ->
                    caseAttachments[caseKey(original)]?.let { caseAttachments[newCaseKey] = it.toMutableList() }
                }
                recoursAudiences[index] = recoursAudiences[index].copy(
                    caseNumber = value,
                    hearingDate = hearingDateValue,
                    awaitingSchedule = false,
                    archived = true
                )
                saveLocalData()
                rescheduleNotificationAlarms()
                dialog.dismiss()
                showDashboard()
            }
        }
        dialog.show()
    }

    private fun recoursCaseCard(record: CaseRecord): View = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER
        setPadding(dp(6), dp(6), dp(6), dp(6))
        applyCardBackground("recours", popupGreen)
        elevation = dp(2).toFloat()
        addView(hearingSquareContent(record))
        addView(compactCountdown(recoursCountdown(record)), countdownLayoutParams(4))
        setOnClickListener { openCaseDetails(record) }
    }.let { card -> wrapCardWithInfoButton(card, record) }

    private fun followUpRecoursCard(audience: RecoursAudience): View = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER
        setPadding(dp(8), dp(8), dp(8), dp(8))
        applyCardBackground("recours", popupGreen)
        elevation = dp(2).toFloat()
        addView(label(
            audience.caseNumber.ifBlank { languageText("Numéro à définir", "رقم الطعن غير محدد") },
            20, ink, true
        ).apply { gravity = Gravity.CENTER })
        addView(label(audience.hearingDate, 23, gold, true).apply { gravity = Gravity.CENTER }, marginParams(0, 0, 0, 0))
        val clients = AppealPartyParser.parse(audience.client, "appellant").joinToString(" || ") { it.name }
        val adverse = AppealPartyParser.parse(audience.adverse, "respondent").joinToString(" || ") { it.name }
        addView(label(displayClientName(clients), 18, ink, true).apply { gravity = Gravity.CENTER }, marginParams(0, 1, 0, 0))
        addView(label(displayAdverseName(adverse, "", ""), 17, ink, false).apply { gravity = Gravity.CENTER }, marginParams(0, 2, 0, 0))
        addView(label(displayChoice(audience.jurisdiction), 16, ink, false).apply { gravity = Gravity.CENTER }, marginParams(0, 2, 0, 0))
        addView(label(displayChoice(audience.type), 16, ink, false).apply { gravity = Gravity.CENTER }, marginParams(0, 2, 0, 0))
        addView(compactCountdown(followUpRecoursCountdown(audience)), countdownLayoutParams(5))
        setOnClickListener { showRecoursAudienceDetailsDialog(audience) }
    }

    private fun isUpperRecoursJurisdiction(jurisdiction: String): Boolean {
        return RecoursJurisdictionRules.isUpperRecoursJurisdiction(jurisdiction)
    }

    private fun normalizeJurisdiction(jurisdiction: String): String = jurisdiction.lowercase(Locale.ROOT)
        .replace('é', 'e')
        .replace('è', 'e')
        .replace('ê', 'e')
        .replace('ç', 'c')
        .replace('î', 'i')
        .replace('ï', 'i')
        .replace('ô', 'o')
        .replace(Regex("[إأآ]"), "ا")
        .replace(Regex("[\\u064B-\\u065F\\u0670]"), "")
        .replace(Regex("\\s+"), " ")
        .trim()

    private fun followUpRecoursDeadline(startDate: String): Long? =
        AppealDeadlineRules.followUpDeadline(startDate)

    private fun followUpRecoursCountdown(audience: RecoursAudience): TextView = TextView(this).apply {
        gravity = Gravity.CENTER
        textSize = 15f
        setPadding(dp(6), dp(6), dp(6), dp(6))
        contentDescription = languageText(
            "60-day deadline to file the recours memorandum",
            "أجل 60 يوما لإيداع مذكرة الطعن"
        )
        val deadline = followUpRecoursDeadline(audience.startDate)
        if (deadline == null) {
            text = audience.startDate
            background = countdownBackground("countdown_button_reminder", green)
            return@apply
        }
        setOnClickListener {
            if (deadline <= System.currentTimeMillis()) showExpiredRecoursAudienceActions(audience)
            else showRecoursAudienceDetailsDialog(audience)
        }
        val update = object : Runnable {
            override fun run() {
                val remaining = deadline - System.currentTimeMillis()
                when (DeadlineDisplayRules.phase(remaining)) {
                    DeadlinePhase.EXPIRED -> {
                        text = languageText(
                            "Deadline expired: file the recours memorandum",
                            "انتهى أجل إيداع مذكرة الطعن"
                        )
                        background = countdownBackground("countdown_button_followup_expired", Color.rgb(190, 52, 48))
                        clearAnimation()
                    }
                    DeadlinePhase.VERY_SOON -> {
                        text = languageText(
                            "Very soon: file the recours memorandum\n${formatCountdown(remaining)}",
                            "قريبا جدا: إيداع مذكرة الطعن\n${formatCountdown(remaining)}"
                        )
                        background = countdownBackground("countdown_button_very_soon", Color.rgb(190, 52, 48))
                        startPulseAnimation(this@apply)
                        postDelayed(this, 1000L)
                    }
                    DeadlinePhase.SOON -> {
                        text = languageText(
                            "Soon: file the recours memorandum\n${formatCountdown(remaining)}",
                            "قريبا: إيداع مذكرة الطعن\n${formatCountdown(remaining)}"
                        )
                        background = countdownBackground("countdown_button_soon", Color.rgb(218, 139, 31))
                        startPulseAnimation(this@apply)
                        postDelayed(this, 1000L)
                    }
                    DeadlinePhase.ALERT -> {
                        text = languageText(
                            "Reminder: file the recours memorandum\n${formatCountdown(remaining)}",
                            "تنبيه لإيداع مذكرة الطعن\n${formatCountdown(remaining)}"
                        )
                        background = countdownBackground("countdown_button_reminder", green)
                        startPulseAnimation(this@apply)
                        postDelayed(this, 1000L)
                    }
                    DeadlinePhase.BEFORE_ALERT -> {
                        text = languageText(
                            "Délai de 60 jours\n${formatCountdown(remaining)}",
                            "أجل 60 يوما\n${formatCountdown(remaining)}"
                        )
                        background = countdownBackground("countdown_button_reminder", green)
                        postDelayed(this, 1000L)
                    }
                }
                setTextColor(Color.WHITE)
            }
        }
        post(update)
    }

    private fun pastAudiencesSection(): View = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        val records = caseRecords
            .filter {
                (!it.disposed || hasOppositionUpdate(it)) &&
                    dashboardAudienceCutoff(it)?.let { cutoff -> cutoff <= System.currentTimeMillis() } == true
            }
            .sortedBy { agendaDate(it) }
            .distinctBy { caseKey(it) }
        if (records.isEmpty()) {
            addView(statCard("0", "Aucune audience passée", "لا توجد جلسات سابقة", muted), LinearLayout.LayoutParams(0, dp(170), 1f))
        } else {
            val cards = LinearLayout(this@MainActivity).apply { orientation = LinearLayout.HORIZONTAL }
            records.forEachIndexed { index, record ->
                val card = LinearLayout(this@MainActivity).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER
                    setPadding(dp(6), dp(6), dp(6), dp(6))
                    applyCardBackground("home_audience", popupGreen)
                    elevation = dp(2).toFloat()
                    addView(hearingSquareContent(record))
                    addView(pastAudienceButton(record), LinearLayout.LayoutParams(-1, dp(54)).apply { setMargins(0, dp(10), 0, 0) })
                }
                cards.addView(wrapCardWithInfoButton(card, record), LinearLayout.LayoutParams(dp(230), dp(330)).apply { setMargins(if (index == 0) 0 else dp(10), 0, 0, 0) })
            }
            addView(HorizontalScrollView(this@MainActivity).apply { isHorizontalScrollBarEnabled = false; addView(cards) }, LinearLayout.LayoutParams(-1, dp(330)))
        }
    }

    private fun returnCaseSection(): View = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        val records = pendingCaseReturnRecords()
        if (records.isEmpty()) {
            addView(
                statCard("0", "Aucun renvoi en attente", "لا توجد دعاوى بانتظار الرجوع", muted),
                LinearLayout.LayoutParams(0, dp(170), 1f)
            )
        } else {
            val cards = LinearLayout(this@MainActivity).apply { orientation = LinearLayout.HORIZONTAL }
            records.forEachIndexed { index, record ->
                val card = LinearLayout(this@MainActivity).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER
                    setPadding(dp(8), dp(8), dp(8), dp(8))
                    applyCardBackground("recours", popupGreen)
                    elevation = dp(2).toFloat()
                    addView(caseCardNumber(record, 21))
                    addView(label(record.title, 17, ink, true).apply { gravity = Gravity.CENTER }, marginParams(0, 6, 0, 0))
                    addView(label(displayClientName(record.client), 16, ink, true).apply { gravity = Gravity.CENTER }, marginParams(0, 4, 0, 0))
                    addView(label(displayAdverseName(record), 15, muted, false).apply { gravity = Gravity.CENTER }, marginParams(0, 2, 0, 0))
                    addView(label(displayChoice(record.jurisdiction), 14, muted, false).apply { gravity = Gravity.CENTER }, marginParams(0, 3, 0, 0))
                    addView(label(displayChoice(record.type), 14, muted, false).apply { gravity = Gravity.CENTER }, marginParams(0, 2, 0, 0))
                    addView(
                        greenImageButton(languageText("Enregistrer le renvoi", "تسجيل رجوع")) {
                            showRegisterCaseReturnDialog(record)
                        },
                        LinearLayout.LayoutParams(-1, dp(52)).apply { setMargins(dp(4), dp(8), dp(4), 0) }
                    )
                    setOnClickListener { openCaseDetails(record) }
                }
                cards.addView(
                    wrapCardWithInfoButton(card, record),
                    LinearLayout.LayoutParams(dp(230), dp(330)).apply {
                        setMargins(if (index == 0) 0 else dp(10), 0, 0, 0)
                    }
                )
            }
            addView(
                HorizontalScrollView(this@MainActivity).apply {
                    isHorizontalScrollBarEnabled = false
                    addView(cards)
                },
                LinearLayout.LayoutParams(-1, dp(330))
            )
        }
    }

    private fun showRegisterCaseReturnDialog(record: CaseRecord) {
        val sourceCase = caseRecords.firstOrNull { caseKey(it) == caseKey(record) } ?: run {
            toast(languageText("Dossier d'origine introuvable", "تعذر العثور على الملف الأصلي"))
            return
        }
        val clientNames = caseClients(sourceCase)
        val adverseNames = sourceCase.adverse.split(" || ").map(String::trim).filter(String::isNotBlank)
            .ifEmpty {
                val firstNames = sourceCase.adverseFirst.split(" || ")
                val lastNames = sourceCase.adverseLast.split(" || ")
                (0 until maxOf(firstNames.size, lastNames.size))
                    .map { "${firstNames.getOrNull(it).orEmpty()} ${lastNames.getOrNull(it).orEmpty()}".trim() }
                    .filter(String::isNotBlank)
            }
        if (clientNames.isEmpty() && adverseNames.isEmpty()) {
            toast(languageText("Aucune partie n'est enregistrée pour ce dossier", "لا توجد أطراف مسجلة في هذا الملف"))
            return
        }

        data class ReturnRoleSelection(val previous: String, var role: String)

        val roleOptions = listOf(
            "Demandeur après renvoi    مرجع",
            "Défendeur après renvoi    مرجع ضده",
            "Requérant    ملتمس",
            "Défendeur à la requête    ملتمس ضده"
        )
        fun defaultRole(previous: String, isClient: Boolean): String {
            val priorReturnRole = previous.split(":", limit = 3)
                .takeIf { it.size == 3 && it[0] == "return" }
                ?.get(1)
            if (priorReturnRole == "referrer") return roleOptions[0]
            if (priorReturnRole == "referrer-respondent") return roleOptions[1]
            val normalized = normalizeJurisdiction(previous)
            if (normalized.contains("ملتمس ضده")) return roleOptions[3]
            if (normalized.contains("ملتمس")) return roleOptions[2]
            val isRespondent = listOf(
                "respondent", "repondant", "intime", "defendeur", "مستأنف ضده", "مطعون ضده",
                "مدعى عليه", "معارض ضده"
            ).any(normalized::contains)
            val isReferrer = listOf(
                "appellant", "appelant", "demandeur", "opposant", "مستأنف",
                "طاعن", "مدعي", "مرجع"
            ).any(normalized::contains)
            return when {
                isRespondent -> roleOptions[1]
                isReferrer -> roleOptions[0]
                isClient -> roleOptions[0]
                else -> roleOptions[1]
            }
        }

        val clientPreviousPositions = sourceCase.clientPosition.split(" || ")
        val adversePreviousPositions = sourceCase.adversePosition.split(" || ")
        val clientRoles = clientNames.mapIndexed { index, _ ->
            val previous = clientPreviousPositions.getOrNull(index).orEmpty().trim()
            ReturnRoleSelection(previous, defaultRole(previous, isClient = true))
        }
        val adverseRoles = adverseNames.mapIndexed { index, _ ->
            val previous = adversePreviousPositions.getOrNull(index).orEmpty().trim()
            ReturnRoleSelection(previous, defaultRole(previous, isClient = false))
        }

        val numberInput = styleInput(EditText(this).apply {
            hint = languageText("Numéro du nouveau dossier", "رقم الملف الجديد")
            inputType = InputType.TYPE_CLASS_NUMBER
            gravity = Gravity.CENTER
        })
        val hearingDate = label(
            languageText("Choisir la date de l'audience", "اختر تاريخ الجلسة"),
            16,
            ink,
            false
        ).apply {
            gravity = Gravity.CENTER
            setPadding(dp(10), dp(12), dp(10), dp(12))
            background = roundedSurface(inputGreen)
            tag = ""
            setOnClickListener { recoursAudienceDatePicker(this) }
        }
        val form = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(8))
            addView(numberInput)
            addView(hearingDate, marginParams(0, 8, 0, 10))

            fun addRoleSelection(name: String, selection: ReturnRoleSelection) {
                val previous = selection.previous.takeIf { it.isNotBlank() }
                    ?.let(::displayCasePosition)
                    ?: languageText("Not recorded", "غير مسجل")
                addView(label(name, 16, ink, true), marginParams(0, 10, 0, 2))
                addView(label(
                    languageText("Previous position: $previous", "المركز السابق: $previous"),
                    14,
                    muted,
                    false
                ), marginParams(0, 0, 0, 2))
                addView(dropdownField(
                    "New position",
                    "المركز الجديد",
                    roleOptions,
                    selection.role
                ) { selected -> selection.role = roleOptions[selected] })
            }

            if (clientNames.isNotEmpty()) {
                addView(bilingualLabel("Clients", "الأطراف", 16, green, true), marginParams(0, 10, 0, 4))
                clientNames.forEachIndexed { index, name ->
                    addRoleSelection(displayClientName(name), clientRoles[index])
                }
            }
            if (adverseNames.isNotEmpty()) {
                addView(bilingualLabel("Adverse parties", "الخصوم", 16, green, true), marginParams(0, 12, 0, 4))
                adverseNames.forEachIndexed { index, name ->
                    val first = sourceCase.adverseFirst.split(" || ").getOrNull(index).orEmpty()
                    val last = sourceCase.adverseLast.split(" || ").getOrNull(index).orEmpty()
                    val displayName = if (first.isNotBlank() || last.isNotBlank()) {
                        listOf(last, first).filter(String::isNotBlank).joinToString(" ")
                    } else {
                        displayClientName(name)
                    }
                    addRoleSelection(displayName, adverseRoles[index])
                }
            }
        }
        val dialog = PopupDialogBuilder(this)
            .setTitle(languageText("Enregistrer le renvoi", "تسجيل الرجوع"))
            .setView(ScrollView(this).apply { addView(form) })
            .setNegativeButton(languageText("Annuler", "إلغاء"), null)
            .setPositiveButton(languageText("Enregistrer", "حفظ"), null)
            .create()
        dialog.setOnShowListener {
            styleTheme2Dialog(dialog)
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val number = numberInput.text.toString().trim()
                val date = (hearingDate.tag as? String).orEmpty()
                val parsedDate = parseDateSafely(date, "dd/MM/yyyy")
                if (number.isBlank() || parsedDate == null) {
                    toast(languageText("Renseignez le numéro et la date de l'audience", "أدخل رقم الملف وتاريخ الجلسة"))
                    return@setOnClickListener
                }
                val selectedDateKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(parsedDate)
                if (selectedDateKey < todayKey()) {
                    toast(languageText("La date de l'audience doit être aujourd'hui ou ultérieure", "يجب أن يكون تاريخ الجلسة اليوم أو بعده"))
                    return@setOnClickListener
                }
                val newYear = SimpleDateFormat("yyyy", Locale.US).format(parsedDate)
                val duplicate = findCaseWithNumber(number, newYear)
                if (duplicate != null) {
                    showDuplicateCaseNumber(duplicate) { dialog.dismiss() }
                    return@setOnClickListener
                }
                val currentSource = caseRecords.firstOrNull { caseKey(it) == caseKey(sourceCase) }
                if (currentSource == null ||
                    pendingCaseReturnRecords().none { caseKey(it) == caseKey(currentSource) }
                ) {
                    toast(languageText("Ce renvoi n'est plus en attente", "لم يعد هذا الرجوع قيد الانتظار"))
                    dialog.dismiss()
                    showDashboard()
                    return@setOnClickListener
                }
                if ((audienceListingCutoff(date, currentSource) ?: 0L) <= System.currentTimeMillis()) {
                    toast(languageText("Choisissez une date d'audience à venir", "اختر تاريخ جلسة قادمة"))
                    return@setOnClickListener
                }
                fun storedReturnPosition(selection: ReturnRoleSelection): String {
                    val role = when (selection.role) {
                        roleOptions[0] -> "referrer"
                        roleOptions[1] -> "referrer-respondent"
                        else -> selection.role
                    }
                    return "return:$role:${selection.previous}"
                }

                val originalDeliberation = deliberationUpdate(currentSource)
                val returnedCase = currentSource.copy(
                    number = number,
                    year = newYear,
                    disposed = false,
                    hearingDate = date,
                    clientPosition = clientRoles.takeIf { it.isNotEmpty() }
                        ?.joinToString(" || ", transform = ::storedReturnPosition)
                        ?: currentSource.clientPosition,
                    adversePosition = adverseRoles.takeIf { it.isNotEmpty() }
                        ?.joinToString(" || ", transform = ::storedReturnPosition)
                        ?: currentSource.adversePosition,
                    indexNumber = "",
                    indexYear = "",
                    closedScheduleDate = "",
                    closedJudgeNames = "",
                    closedScheduleTime = "",
                    closedScheduleRoom = "",
                    originalCaseNumber = currentSource.number,
                    originalCaseYear = currentSource.year,
                    originalDeliberationReason = originalDeliberation?.reason
                        ?: currentSource.originalDeliberationReason,
                    originalDeliberationDate = originalDeliberation?.date
                        ?: deliberationDate(currentSource).orEmpty(),
                    notificationDate = "",
                    deadlineArchived = false
                )
                val newCaseKey = caseKey(returnedCase)
                caseRecords.add(returnedCase)
                caseUpdates[newCaseKey] = mutableListOf(
                    CaseUpdate(date, languageText("Audience", "جلسة"), "رجوع الدعوى")
                )
                caseAttachments[caseKey(currentSource)]?.let {
                    caseAttachments[newCaseKey] = it.toMutableList()
                }
                saveLocalData()
                rescheduleNotificationAlarms()
                dialog.dismiss()
                showDashboard()
            }
        }
        dialog.show()
    }

    private fun homePlaintesSection(): View = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        val records = complaintRecords.filter { it.status == "En cours" }
        if (records.isEmpty()) {
            addView(statCard("0", "Aucune plainte", "لا توجد شكاوى", muted), LinearLayout.LayoutParams(0, dp(170), 1f))
        } else {
            val cards = LinearLayout(this@MainActivity).apply { orientation = LinearLayout.HORIZONTAL }
            records.sortedBy { complaint ->
                DeadlineDisplayRules.cardOrder(
                    complaintDeadline(complaint)?.minus(System.currentTimeMillis())
                )
            }.forEachIndexed { index, complaint ->
                cards.addView(LinearLayout(this@MainActivity).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER
                    setPadding(dp(10), dp(8), dp(10), dp(8))
                    applyCardBackground("home_complaint", gold)
                    elevation = dp(2).toFloat()
                    addView(label("${complaint.number}/${complaint.year.trim().takeLast(2)}", 20, ink, true).apply { gravity = Gravity.CENTER })
                    addView(label(
                        complaintFilingDate(complaint)
                            ?: languageText("No filing date", "بدون تاريخ إيداع"),
                        23,
                        gold,
                        true
                    ).apply { gravity = Gravity.CENTER }, marginParams(0, 0, 0, 0))
                    addView(label(displayClientName(complaint.client), 18, ink, true).apply { gravity = Gravity.CENTER }, marginParams(0, 3, 0, 0))
                    addView(label(displayComplaintAdverse(complaint.adverse), 17, ink, true).apply { gravity = Gravity.CENTER }, marginParams(0, 2, 0, 0))
                    addView(label(displayChoice(complaint.jurisdiction), 16, ink, false).apply { gravity = Gravity.CENTER }, marginParams(0, 2, 0, 0))
                    addView(label(displayChoice(complaint.type), 16, ink, false).apply { gravity = Gravity.CENTER }, marginParams(0, 2, 0, 0))
                    complaintUpdates[complaintKey(complaint)].orEmpty().lastOrNull()?.reason
                        ?.takeIf { it.isNotBlank() }
                        ?.let { reason ->
                            addView(label(displayUpdateReason(reason), 15, gold, true).apply { gravity = Gravity.CENTER }, marginParams(0, 2, 0, 0))
                        }
                    addView(compactCountdown(complaintCountdown(complaint)), countdownLayoutParams(4))
                    setOnClickListener { openComplaintDetails(complaint) }
                }, LinearLayout.LayoutParams(dp(230), dp(330)).apply { setMargins(if (index == 0) 0 else dp(10), 0, 0, 0) })
            }
            addView(HorizontalScrollView(this@MainActivity).apply { isHorizontalScrollBarEnabled = false; addView(cards) }, LinearLayout.LayoutParams(-1, dp(330)))
        }
    }

    private fun eligibleQuickRecoursRecord(): CaseRecord? = caseRecords
        .filter(::isEligibleSourceRecoursCase)
        .filterNot { record -> recoursAudiences.any { it.sourceCaseKey == caseKey(record) } }
        .sortedByDescending { deliberationDate(it).orEmpty() }
        .firstOrNull()

    private fun isReturnRequiredCase(record: CaseRecord): Boolean =
        record.disposed &&
            DeliberationReturnRules.requiresReturn(deliberationUpdate(record)?.reason.orEmpty())

    private fun pendingCaseReturnRecords(): List<CaseRecord> =
        caseRecords.filter { record ->
            isReturnRequiredCase(record) && caseRecords.none { child ->
                caseKey(child) != caseKey(record) &&
                    child.originalCaseNumber == record.number &&
                    child.originalCaseYear.trim().takeLast(2) == record.year.trim().takeLast(2)
            }
        }.sortedByDescending { deliberationDate(it).orEmpty() }

    private fun closedCaseDeadlineRecords(procedure: ClosedCaseDeadlineProcedure): List<CaseRecord> =
        caseRecords
            .filter {
                it.disposed && !it.deadlineArchived &&
                    closedCaseDeadlineProcedure(it) == procedure
            }
            .filterNot { record -> recoursAudiences.any { it.sourceCaseKey == caseKey(record) } }
            .sortedWith(compareBy<CaseRecord> { recoursDeadline(it) ?: Long.MAX_VALUE }.thenBy { caseKey(it) })

    private fun recoursRecords(): List<CaseRecord> =
        closedCaseDeadlineRecords(ClosedCaseDeadlineProcedure.RECOURS)
            .filterNot(::isLinkedAppealCase)

    private fun appealCountdownRecords(): List<CaseRecord> =
        closedCaseDeadlineRecords(ClosedCaseDeadlineProcedure.APPEAL)

    private fun linkedAppealCaseRecords(): List<CaseRecord> =
        caseRecords.filter { !it.deadlineArchived && isLinkedAppealCase(it) }

    private fun isLinkedAppealCase(record: CaseRecord): Boolean {
        val sourceKey = if (record.originalCaseNumber.isNotBlank() && record.originalCaseYear.isNotBlank()) {
            "${record.originalCaseNumber}-${record.originalCaseYear}"
        } else {
            ""
        }
        return recoursAudiences.any { audience ->
            audience.archived && audience.isAppeal &&
                audience.caseNumber == record.number && audience.title == record.title &&
                (audience.sourceCaseKey == sourceKey || audience.sourceCaseKey.isBlank() && sourceKey.isBlank())
        }
    }

    private fun closedCaseDeadlineProcedure(record: CaseRecord): ClosedCaseDeadlineProcedure? {
        if (!record.disposed || isReturnRequiredCase(record)) return null
        return RecoursJurisdictionRules.closedCaseDeadlineProcedure(record.jurisdiction)
    }

    private fun canAddAppealFromCase(record: CaseRecord): Boolean =
        record.disposed && !isReturnRequiredCase(record) &&
            !record.deadlineArchived && isAppealSourceCase(record) &&
            !requiresOppositionBeforeAppeal(record) &&
            deliberationDate(record) != null &&
            (!isCivilAppealDeadlineCase(record) ||
                !closedCaseIsAbsentJudgment(record) ||
                record.notificationDate.isNotBlank())

    private fun canAddRecoursFromCase(record: CaseRecord): Boolean =
        record.disposed && !isReturnRequiredCase(record) &&
            !record.deadlineArchived && isRecoursCase(record) &&
            !requiresOppositionBeforeAppeal(record) &&
            deliberationDate(record) != null &&
            (!isCivilAppealDeadlineCase(record) ||
                !closedCaseIsAbsentJudgment(record) ||
                record.notificationDate.isNotBlank())

    private fun quickProcedureCaseRecords(): List<CaseRecord> =
        caseRecords
            .filter { canAddAppealFromCase(it) || canAddRecoursFromCase(it) }
            .filterNot { record -> recoursAudiences.any { it.sourceCaseKey == caseKey(record) } }
            .sortedByDescending { deliberationDate(it).orEmpty() }

    private fun casesMatchingProcedureNumber(value: String): List<CaseRecord> {
        return caseRecords.filter { record ->
            val caseYear = record.year.trim().takeLast(2)
            val indexYear = record.indexYear.ifBlank { record.year }.trim().takeLast(2)
            ProcedureCaseNumberMatcher.matches(
                value,
                listOf(
                    displayCaseNumber(record),
                    record.number,
                    "${record.number}/$caseYear",
                    record.indexNumber,
                    "${record.indexNumber}/$indexYear"
                )
            )
        }.distinctBy(::caseKey)
    }

    private fun linkableSourceCases(audience: RecoursAudience): List<CaseRecord> {
        if (audience.sourceCaseKey.isNotBlank()) return emptyList()
        return casesMatchingProcedureNumber(audience.caseNumber).filter { record ->
            (canAddAppealFromCase(record) || canAddRecoursFromCase(record)) &&
                recoursAudiences.none {
                    it.id != audience.id && it.sourceCaseKey == caseKey(record)
                }
        }
    }

    private fun isAppealSourceCase(record: CaseRecord): Boolean {
        if (record.disposed) {
            return !isReturnRequiredCase(record) &&
                closedCaseDeadlineProcedure(record) == ClosedCaseDeadlineProcedure.APPEAL
        }
        val jurisdiction = normalizeJurisdiction(record.jurisdiction)
        if (isCivilAppealDeadlineCase(record) || isCourtEightDayAppealCase(record)) return true
        val isAdministrative = jurisdiction.contains("administratif") || jurisdiction.contains("اداري")
        val isAppealCourt = jurisdiction.contains("استئناف") ||
            jurisdiction.contains("استئنافي") ||
            jurisdiction.contains("d'appel") ||
            jurisdiction.contains("d appel") ||
            jurisdiction.contains("appeal")
        if (isAppealCourt || isUpperRecoursJurisdiction(record.jurisdiction)) return false
        if (isAdministrative) return true
        return jurisdiction.contains("tribunal") || jurisdiction.contains("محكمة")
    }

    private fun hasRecoursProcedureBeenRecorded(record: CaseRecord): Boolean {
        val key = caseKey(record)
        if (recoursAudiences.any { it.sourceCaseKey == key }) return true
        val closureDate = deliberationDate(record)
            ?.let { parseDateSafely(it, "dd/MM/yyyy") }
            ?: return false
        val procedureTerms = listOf(
            "استئناف", "طعن", "معارضة", "تقديم",
            "appel", "recours", "pourvoi", "opposition", "depot", "dépôt"
        )
        return caseUpdates[key].orEmpty().any { update ->
            if (isDeliberationUpdate(update)) return@any false
            val text = normalizeJurisdiction("${update.status} ${update.reason}")
            val namedProcedure = procedureTerms.any { term ->
                normalizeJurisdiction(term).let(text::contains)
            }
            val laterProcedureDate = parseDateSafely(update.date, "dd/MM/yyyy")
                ?.after(closureDate) == true
            namedProcedure || laterProcedureDate
        }
    }

    private fun newestRecoursRecord(): CaseRecord? = recoursRecords().firstOrNull()

    private fun isRecoursCase(record: CaseRecord): Boolean {
        if (record.disposed) {
            return !isReturnRequiredCase(record) &&
                closedCaseDeadlineProcedure(record) == ClosedCaseDeadlineProcedure.RECOURS
        }
        val jurisdiction = normalizeJurisdiction(record.jurisdiction)
        val council = jurisdiction.contains("مجلس") ||
            jurisdiction.contains("conseil d'etat") ||
            jurisdiction.contains("conseil d’etat")
        val administrativeAppeal = jurisdiction.contains("المحكمة الادارية الاستئنافية") ||
            jurisdiction.contains("محكمة ادارية استئنافية") ||
            jurisdiction.contains("cour administrative d'appel") ||
            jurisdiction.contains("cour administrative d appel") ||
            jurisdiction.contains("cour administrative appeal")
        val criminalAppeal = jurisdiction.contains("محكمة الجنايات الاستئنافية") ||
            jurisdiction.contains("tribunal criminel d'appel") ||
            jurisdiction.contains("tribunal criminel d appel") ||
            jurisdiction.contains("criminal court of appeal")
        return council || administrativeAppeal || criminalAppeal ||
            isCriminalAppealCase(record) || isCivilAppealDeadlineCase(record)
    }

    private fun isCivilAppealDeadlineCase(record: CaseRecord): Boolean =
        AppealDeadlineRules.isCivilAppealCase(record.type, record.jurisdiction)

    private fun requiresJudgmentMode(record: CaseRecord): Boolean =
        if (AppealDeadlineRules.isCriminalProcedureType(record.type)) {
            isCriminalAppealCase(record)
        } else {
            RecoursJurisdictionRules.closedCaseDeadlineProcedure(record.jurisdiction) != null
        }

    private fun isCriminalAppealDeadlineCase(record: CaseRecord): Boolean {
        val jurisdiction = normalizeJurisdiction(record.jurisdiction)
        val type = normalizeJurisdiction(record.type)
        val isExcludedCourt = jurisdiction.contains("administratif") ||
            jurisdiction.contains("اداري") ||
            jurisdiction.contains("cour supreme") ||
            jurisdiction.contains("cour suprême") ||
            jurisdiction.contains("محكمة عليا") ||
            jurisdiction.contains("مجلس الدولة")
        val isTribunal = (jurisdiction.contains("tribunal") || jurisdiction.contains("محكمة")) &&
            !jurisdiction.contains("cour") &&
            !jurisdiction.contains("مجلس")
        val isCriminalType = AppealDeadlineRules.isCriminalProcedureType(type)
        val isCriminalAppealCourt = jurisdiction.contains("استئنافية") ||
            jurisdiction.contains("استئناف") ||
            jurisdiction.contains("d'appel") ||
            jurisdiction.contains("d appel") ||
            jurisdiction.contains("appeal")
        return isTribunal && !isExcludedCourt && !isCriminalAppealCourt &&
            isCriminalType
    }

    private fun isCourtEightDayAppealCase(record: CaseRecord): Boolean {
        return RecoursJurisdictionRules.isCourtCriminalAppealCase(record.jurisdiction, record.type)
    }

    private fun isCriminalAppealCase(record: CaseRecord): Boolean =
        isCriminalAppealDeadlineCase(record) || isCourtEightDayAppealCase(record)

    private fun isDeliberationUpdate(update: CaseUpdate): Boolean =
        ScheduleInfoMatcher.isDeliberationStatus(update.status)

    private fun isOppositionUpdate(update: CaseUpdate): Boolean =
        update.status.contains("opposition", ignoreCase = true) ||
            update.reason.contains("opposition", ignoreCase = true) ||
            update.status.contains("معارضة") ||
            update.reason.contains("معارضة")

    private fun hasOppositionUpdate(record: CaseRecord): Boolean =
        caseUpdates[caseKey(record)].orEmpty().any(::isOppositionUpdate)

    private fun isOppositionProcedureCase(record: CaseRecord): Boolean =
        hasOppositionUpdate(record) ||
            requiresJudgmentMode(record) && closedCaseIsAbsentJudgment(record)

    private fun deliberationStatusForJudgment(isAbsent: Boolean): String =
        if (isAbsent) languageText("Délibération · Par défaut", "مداولة · غيابي")
        else if (currentLanguage() == LANG_AR) "مداولة · حضوري" else "Délibération · Présentiel"

    private fun closedCaseIsAbsentJudgment(record: CaseRecord): Boolean =
        deliberationUpdate(record)?.let { update ->
            update.status.contains("غيابي") ||
                update.status.contains("absent", ignoreCase = true) ||
                update.status.contains("par défaut", ignoreCase = true)
        } == true

    private fun requiresOppositionBeforeAppeal(record: CaseRecord): Boolean {
        if (!requiresJudgmentMode(record) || !closedCaseIsAbsentJudgment(record)) return false
        val updates = caseUpdates[caseKey(record)].orEmpty()
        val latestJudgmentIndex = updates.indexOfLast(::isDeliberationUpdate)
        val latestOppositionIndex = updates.indexOfLast(::isOppositionUpdate)
        return latestOppositionIndex <= latestJudgmentIndex
    }

    private fun linkedOppositionCase(record: CaseRecord): CaseRecord? =
        caseRecords.firstOrNull { child ->
            child.originalCaseNumber == record.number &&
                child.originalCaseYear.trim().takeLast(2) == record.year.trim().takeLast(2) &&
                hasOppositionUpdate(child)
        }

    private fun linkedCaseFamily(record: CaseRecord): List<CaseRecord> {
        val family = linkedMapOf(caseKey(record) to record)
        val pending = mutableListOf(record)
        while (pending.isNotEmpty()) {
            val current = pending.removeAt(0)
            val parent = caseRecords.firstOrNull {
                it.number == current.originalCaseNumber &&
                    it.year.trim().takeLast(2) == current.originalCaseYear.trim().takeLast(2)
            }
            val children = caseRecords.filter {
                it.originalCaseNumber == current.number &&
                    it.originalCaseYear.trim().takeLast(2) == current.year.trim().takeLast(2)
            }
            (listOfNotNull(parent) + children).forEach { linked ->
                if (family.putIfAbsent(caseKey(linked), linked) == null) pending.add(linked)
            }
        }
        return caseRecords.filter { caseKey(it) in family }
    }

    private fun linkedProcedureFolderView(record: CaseRecord): View? {
        val family = linkedCaseFamily(record)
        val familyKeys = family.mapTo(mutableSetOf(), ::caseKey)
        val linkedAudiences = recoursAudiences.filter { it.sourceCaseKey in familyKeys }
        if (family.size < 2 && linkedAudiences.isEmpty()) return null
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(bilingualLabel(
                "Linked procedure folder",
                "ملف الإجراءات المرتبطة",
                17,
                green,
                true
            ), marginParams(0, 0, 0, 8))
            family.filter { caseKey(it) != caseKey(record) }.forEach { related ->
                addView(actionButton(
                    "${displayCaseNumber(related)} · ${displayChoice(related.jurisdiction)}"
                ) {
                    openCaseDetails(related)
                }, marginParams(0, 0, 0, 6))
            }
            linkedAudiences.forEach { audience ->
                val procedureName = if (audience.isAppeal) {
                    languageText("Appeal", "استئناف")
                } else {
                    languageText("Recours", "طعن")
                }
                addView(actionButton(
                    "$procedureName · ${audience.caseNumber.ifBlank { languageText("Pending schedule", "في انتظار الجدولة") }}"
                ) {
                    openRecoursDetails(audience)
                }, marginParams(0, 0, 0, 6))
            }
        }
    }

    private fun closedCaseJudgmentModeLabel(record: CaseRecord): String? =
        deliberationUpdate(record)?.let { update ->
            when {
                update.status.contains("غيابي") ||
                    update.status.contains("absent", ignoreCase = true) ||
                    update.status.contains("par défaut", ignoreCase = true) ->
                    languageText("Jugement par défaut", "حكم غيابي")
                update.status.contains("حضوري") ||
                    update.status.contains("présentiel", ignoreCase = true) ->
                    languageText("Jugement contradictoire", "حكم حضوري")
                else -> null
            }
        }

    private fun deliberationUpdate(record: CaseRecord): CaseUpdate? =
        caseUpdates[caseKey(record)].orEmpty().lastOrNull(::isDeliberationUpdate)

    private fun deliberationDate(record: CaseRecord): String? = caseUpdates[caseKey(record)].orEmpty()
        .filter(::isDeliberationUpdate)
        .mapNotNull { update ->
            Regex("(\\d{2})/(\\d{2})/(\\d{4})").find(update.date)?.let { match -> "${match.groupValues[3]}-${match.groupValues[2]}-${match.groupValues[1]}" to update.date }
        }
        .maxByOrNull { it.first }?.second
        ?: record.closedScheduleDate.takeIf { parseDateSafely(it, "dd/MM/yyyy") != null }

    private fun recoursDeadline(record: CaseRecord): Long? {
        if (isReturnRequiredCase(record)) return null
        closedCaseDeadlineProcedure(record)?.let { procedure ->
            val jurisdictionDays = when (procedure) {
                ClosedCaseDeadlineProcedure.APPEAL -> 10
                ClosedCaseDeadlineProcedure.RECOURS -> 8
            }
            val days = AppealDeadlineRules.deadlineDays(
                record.type,
                record.jurisdiction,
                jurisdictionDays
            )
            return AppealDeadlineRules.deadline(
                deliberationDate(record),
                record.notificationDate,
                requiresJudgmentMode(record) && closedCaseIsAbsentJudgment(record),
                days
            )
        }
        if (isCriminalAppealCase(record) && closedCaseIsAbsentJudgment(record)) return null
        if (isCivilAppealDeadlineCase(record)) {
            return AppealDeadlineRules.deadline(
                deliberationDate(record),
                record.notificationDate,
                closedCaseIsAbsentJudgment(record),
                30
            )
        }
        if (isCriminalAppealDeadlineCase(record)) {
            return deadlineFromNextDay(deliberationDate(record), 10)
        }
        if (isUpperRecoursJurisdiction(record.jurisdiction)) {
            return deliberationDate(record)?.let(::followUpRecoursDeadline)
        }
        val text = (record.jurisdiction + " " + record.type).lowercase()
        if (text.contains("معارضة")) return null
        val days = when {
            text.contains("cour") && !text.contains("cour supreme") &&
                AppealDeadlineRules.isCriminalProcedureType(record.type) -> 8
            text.contains("مجلس") && !text.contains("مجلس الدولة") &&
                AppealDeadlineRules.isCriminalProcedureType(record.type) -> 8
            text.contains("tribunal") && AppealDeadlineRules.isCriminalProcedureType(record.type) -> 10
            else -> return null
        }
        return deadlineFromNextDay(deliberationDate(record), days)
    }

    private fun deadlineFromNextDay(date: String?, days: Int): Long? {
        if (date.isNullOrBlank()) return null
        return runCatching {
            val closureDate = SimpleDateFormat("dd/MM/yyyy", Locale.US).apply { isLenient = false }
                .parse(date) ?: return@runCatching null
            Calendar.getInstance().apply {
                time = closureDate
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                add(Calendar.DAY_OF_MONTH, days)
                when (get(Calendar.DAY_OF_WEEK)) {
                    Calendar.FRIDAY, Calendar.SATURDAY -> add(Calendar.DAY_OF_MONTH, 2)
                }
                set(Calendar.HOUR_OF_DAY, 23)
                set(Calendar.MINUTE, 59)
                set(Calendar.SECOND, 59)
                set(Calendar.MILLISECOND, 999)
            }.timeInMillis
        }.getOrNull()
    }

    private fun recoursTitle(record: CaseRecord): String {
        val text = (record.jurisdiction + " " + record.type).lowercase()
        val administrativeAppeal = text.contains("administratif") || text.contains("اداري") || text.contains("إداري")
        val criminalProcedure = when {
            closedCaseDeadlineProcedure(record) == ClosedCaseDeadlineProcedure.APPEAL -> "appeal"
            closedCaseDeadlineProcedure(record) == ClosedCaseDeadlineProcedure.RECOURS -> "recours"
            isCivilAppealDeadlineCase(record) -> "appeal"
            isCriminalAppealCase(record) && closedCaseIsAbsentJudgment(record) -> "opposition"
            isCriminalAppealDeadlineCase(record) || isCourtEightDayAppealCase(record) -> "appeal"
            else -> null
        }
        return if (currentLanguage() == LANG_AR) {
            when {
                requiresOppositionBeforeAppeal(record) -> "معارضة"
                criminalProcedure == "opposition" -> "معارضة"
                criminalProcedure == "appeal" -> "استئناف"
                criminalProcedure == "recours" -> "طعن"
                text.contains("معارضة") -> "معارضة"
                administrativeAppeal -> "استئناف · محكمة إدارية"
                text.contains("tribunal") || text.contains("محكمة") -> "استئناف · محكمة"
                else -> "طعن بالنقض · محكمة عليا"
            }
        } else {
            when {
                requiresOppositionBeforeAppeal(record) -> "Opposition"
                criminalProcedure == "opposition" -> "Opposition"
                criminalProcedure == "appeal" -> "Appel"
                criminalProcedure == "recours" -> "Recours"
                text.contains("معارضة") -> "Opposition"
                administrativeAppeal -> "Appel · Tribunal administratif"
                text.contains("tribunal") || text.contains("محكمة") -> "Appel · Tribunal"
                else -> "Pourvoi · Cour suprême"
            }
        }
    }

    private fun recoursCountdown(record: CaseRecord): TextView = TextView(this).apply {
        tag = "theme3_text_white"
        gravity = Gravity.CENTER
        textSize = 16f
        setPadding(dp(6), dp(6), dp(6), dp(6))
        val isAppeal = isAppealSourceCase(record)
        val awaitingNotification = requiresJudgmentMode(record) &&
            closedCaseIsAbsentJudgment(record) && record.notificationDate.isBlank()
        val missingDeliberationDate = record.disposed &&
            closedCaseDeadlineProcedure(record) != null &&
            deliberationDate(record) == null && !awaitingNotification
        val oppositionRequired = requiresOppositionBeforeAppeal(record)
        val deadline = recoursDeadline(record)
        contentDescription = when {
            missingDeliberationDate ->
                languageText("Record deliberation date", "تسجيل تاريخ المداولة")
            awaitingNotification ->
                languageText("Enregistrer la notification", "تسجيل التبليغ")
            oppositionRequired ->
                languageText("Register an opposition hearing", "تسجيل جلسة معارضة")
            deadline?.let { it <= System.currentTimeMillis() } == true ->
                languageText("Choose appeal or recours", "اختر استئنافا أو طعنا")
            isAppeal ->
                languageText("Créer un appel", "إنشاء استئناف")
            else ->
                languageText("Créer une audience de recours", "إنشاء جلسة للطعن")
        }
        setOnClickListener {
            if (missingDeliberationDate) {
                showEditDeliberationDialog(record, deliberationUpdate(record))
            } else if (awaitingNotification) {
                showCaseNotificationDatePicker(record)
            } else if (oppositionRequired) {
                showOppositionDatePicker(record)
            } else if (deadline?.let { it <= System.currentTimeMillis() } == true) {
                showExpiredDeadlineActions(record)
            } else {
                showRecoursAudienceDialog(record, isAppeal = isAppeal)
            }
        }
        if (awaitingNotification) {
            text = languageText(
                "Default judgment: register notification",
                "حكم غيابي: سجل التبليغ"
            )
            setTextColor(Color.WHITE)
            background = countdownBackground("countdown_button_reminder", green)
            return@apply
        }
        if (oppositionRequired) {
            text = languageText(
                "Opposition required before appeal",
                "استئناف غير ممكن قبل المعارضة"
            )
            setTextColor(Color.WHITE)
            background = countdownBackground("countdown_button_reminder", green)
            return@apply
        }
        if (deadline == null) {
            text = if (missingDeliberationDate) {
                languageText(
                    "Deliberation date not recorded\n${recoursTitle(record)}",
                    "تاريخ المداولة غير مسجل\n${recoursTitle(record)}"
                )
            } else if (awaitingNotification) {
                languageText(
                    "Jugement par défaut : notification puis opposition",
                    "غيابي للتبليغ ثم المعارضة"
                )
            } else {
                languageText(
                    "Deadline start date not recorded\n${recoursTitle(record)}",
                    "تاريخ بداية الأجل غير مسجل\n${recoursTitle(record)}"
                )
            }
            setTextColor(Color.WHITE)
            background = countdownBackground("countdown_button_reminder", green)
            return@apply
        }
        val update = object : Runnable {
            override fun run() {
                val remaining = deadline - System.currentTimeMillis()
                val threeDays = 3L * 24 * 60 * 60 * 1000
                val twentyFourHours = 24L * 60 * 60 * 1000
                when {
                    remaining <= 0L -> {
                        text = "${languageText("Délai expiré", "انتهى الأجل")}\n${recoursTitle(record)}"
                        setTextColor(Color.WHITE)
                        background = countdownBackground("countdown_button_recours_expired", popupGreen)
                        clearAnimation()
                    }
                    remaining <= twentyFourHours -> { text = languageText("Très bientôt\n${formatCountdown(remaining)}\n${recoursTitle(record)}", "قريبا جدا\n${formatCountdown(remaining)}\n${recoursTitle(record)}"); setTextColor(Color.WHITE); background = countdownBackground("countdown_button_very_soon", Color.rgb(190, 52, 48)); startPulseAnimation(this@apply); postDelayed(this, 1000L) }
                    remaining <= threeDays -> { text = languageText("Bientôt\n${formatCountdown(remaining)}\n${recoursTitle(record)}", "قريبا\n${formatCountdown(remaining)}\n${recoursTitle(record)}"); setTextColor(Color.WHITE); background = countdownBackground("countdown_button_soon", Color.rgb(218, 139, 31)); startPulseAnimation(this@apply); postDelayed(this, 1000L) }
                    else -> { text = languageText("Rappel\n${formatCountdown(remaining)}\n${recoursTitle(record)}", "تنبيه\n${formatCountdown(remaining)}\n${recoursTitle(record)}"); setTextColor(Color.WHITE); background = countdownBackground("countdown_button_reminder", green); startPulseAnimation(this@apply); postDelayed(this, 1000L) }
                }
            }
        }
        post(update)
    }

    private fun showOppositionDatePicker(record: CaseRecord) {
        val recordIndex = caseRecords.indexOfFirst { caseKey(it) == caseKey(record) }
        if (recordIndex < 0) {
            showTransientMessage("Dossier introuvable.", "تعذر العثور على الملف.", success = false)
            return
        }
        val currentRecord = caseRecords[recordIndex]
        linkedOppositionCase(currentRecord)?.let {
            showCaseDetails(it)
            return
        }
        val number = styleInput(EditText(this).apply {
            hint = languageText("Numéro du dossier de المعارضة", "رقم ملف المعارضة")
            inputType = InputType.TYPE_CLASS_NUMBER
            gravity = Gravity.CENTER
        })
        val year = styleInput(EditText(this).apply {
            hint = languageText("Année", "السنة")
            inputType = InputType.TYPE_CLASS_NUMBER
            setText(SimpleDateFormat("yyyy", Locale.US).format(Calendar.getInstance().time))
            gravity = Gravity.CENTER
        })
        val hearingDate = label(
            languageText("Choisir la date de la première audience", "اختر تاريخ أول جلسة"),
            16,
            ink,
            false
        ).apply {
            gravity = Gravity.CENTER
            setPadding(dp(10), dp(12), dp(10), dp(12))
            background = roundedSurface(inputGreen)
            tag = ""
            setOnClickListener {
                showCourtDatePicker(Calendar.getInstance()) { selectedYear, month, day ->
                    val date = "%02d/%02d/%04d".format(Locale.US, day, month + 1, selectedYear)
                    tag = date
                    text = date
                }
            }
        }
        val form = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(4))
            addView(number)
            addView(year, marginParams(0, 8, 0, 0))
            addView(hearingDate, marginParams(0, 8, 0, 0))
        }
        val dialog = PopupDialogBuilder(this)
            .setTitle(languageText("Nouvelle opposition", "تسجيل معارضة"))
            .setView(form)
            .setNegativeButton(languageText("Annuler", "إلغاء"), null)
            .setPositiveButton(languageText("Enregistrer", "حفظ"), null)
            .create()
        dialog.setOnShowListener {
            styleTheme2Dialog(dialog)
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val caseNumber = number.text.toString().trim()
                val caseYear = year.text.toString().trim()
                val date = hearingDate.tag as? String ?: ""
                if (caseNumber.isBlank() || caseYear.isBlank() ||
                    parseDateSafely(date, "dd/MM/yyyy") == null
                ) {
                    toast(languageText(
                        "Renseignez le numéro, l'année et la date de la première audience",
                        "أدخل رقم الملف وسنته وتاريخ أول جلسة"
                    ))
                    return@setOnClickListener
                }
                if (findCaseWithNumber(caseNumber, caseYear) != null) {
                    toast(languageText("Ce numéro de dossier existe déjà", "رقم الملف موجود مسبقا"))
                    return@setOnClickListener
                }
                val oppositionCase = currentRecord.copy(
                    number = caseNumber,
                    year = caseYear,
                    disposed = false,
                    hearingDate = date,
                    indexNumber = "",
                    indexYear = "",
                    closedScheduleDate = "",
                    closedJudgeNames = "",
                    closedScheduleTime = "",
                    closedScheduleRoom = "",
                    originalCaseNumber = currentRecord.number,
                    originalCaseYear = currentRecord.year,
                    originalDeliberationReason = deliberationUpdate(currentRecord)?.reason.orEmpty(),
                    originalDeliberationDate = deliberationDate(currentRecord).orEmpty(),
                    notificationDate = "",
                    deadlineArchived = false
                )
                caseRecords[recordIndex] = currentRecord.copy(disposed = true, deadlineArchived = true)
                caseRecords.add(oppositionCase)
                caseUpdates[caseKey(oppositionCase)] = mutableListOf(
                    CaseUpdate(
                        date,
                        languageText("Maintenue", "مقررة"),
                        languageText(
                            "Opposition to the original default judgment",
                            "معارضة على الحكم الغيابي الأصلي"
                        )
                    )
                )
                caseAttachments[caseKey(currentRecord)]?.let {
                    caseAttachments[caseKey(oppositionCase)] = it.toMutableList()
                }
                saveLocalData()
                refreshCounts()
                rescheduleNotificationAlarms()
                dialog.dismiss()
                showCaseDetails(oppositionCase)
                showTransientMessage(
                    "Audience d'opposition enregistrée.",
                    "تم تسجيل جلسة المعارضة.",
                    success = true
                )
            }
        }
        dialog.show()
    }

    private fun showExpiredDeadlineActions(record: CaseRecord) {
        val actions = mutableListOf<Pair<String, () -> Unit>>()
        if (isAppealSourceCase(record)) {
            actions += languageText("Add an appeal", "إضافة استئناف") to {
                showRecoursAudienceDialog(record, isAppeal = true)
            }
        }
        if (isRecoursCase(record)) {
            actions += languageText("Add a recours", "إضافة طعن") to {
                showRecoursAudienceDialog(record, isAppeal = false)
            }
        }
        actions += languageText("Close deadline and keep in archive", "إغلاق الأجل والإبقاء في الأرشيف") to {
            val index = caseRecords.indexOfFirst { caseKey(it) == caseKey(record) }
            if (index < 0) {
                toast(languageText("Case not found", "تعذر العثور على الملف"))
            } else {
                caseRecords[index] = caseRecords[index].copy(disposed = true, deadlineArchived = true)
                saveLocalData()
                showDashboard()
            }
        }
        val dialog = PopupDialogBuilder(this)
            .setTitle(languageText("Deadline expired", "انتهى الأجل"))
            .setItems(actions.map { it.first }.toTypedArray()) { _, selected ->
                actions.getOrNull(selected)?.second?.invoke()
            }
            .setNegativeButton(languageText("Cancel", "إلغاء"), null)
            .create()
        dialog.setOnShowListener { styleTheme2Dialog(dialog) }
        dialog.show()
    }

    private fun showExpiredRecoursAudienceActions(audience: RecoursAudience) {
        val sourceCase = caseRecords.firstOrNull { caseKey(it) == audience.sourceCaseKey }
        val actions = mutableListOf<Pair<String, () -> Unit>>()
        if (sourceCase != null && isAppealSourceCase(sourceCase)) {
            actions += languageText("Add an appeal", "إضافة استئناف") to {
                showRecoursAudienceDialog(sourceCase, isAppeal = true)
            }
        }
        if (sourceCase != null && isRecoursCase(sourceCase)) {
            actions += languageText("Add a recours", "إضافة طعن") to {
                showRecoursAudienceDialog(sourceCase, isAppeal = false)
            }
        }
        actions += languageText("Close deadline and archive", "إغلاق الأجل ونقل إلى الأرشيف") to {
            setRecoursAudienceArchived(audience, true)
        }
        val dialog = PopupDialogBuilder(this)
            .setTitle(languageText("Deadline expired", "انتهى الأجل"))
            .setItems(actions.map { it.first }.toTypedArray()) { _, selected ->
                actions.getOrNull(selected)?.second?.invoke()
            }
            .setNegativeButton(languageText("Cancel", "إلغاء"), null)
            .create()
        dialog.setOnShowListener { styleTheme2Dialog(dialog) }
        dialog.show()
    }

    private fun nextRecoursJurisdiction(record: CaseRecord): String {
        if (isCriminalAppealCase(record)) {
            if (closedCaseIsAbsentJudgment(record)) return record.jurisdiction
            if (isCourtEightDayAppealCase(record)) return "المحكمة العليا"
            val type = normalizeJurisdiction(record.type)
            return if (type.contains("جنايات") || type.contains("criminel")) {
                "Tribunal criminel d'appel    محكمة الجنايات الاستئنافية"
            } else {
                "Cour    مجلس"
            }
        }
        return nextRecoursJurisdiction(record.jurisdiction)
    }

    private fun nextAppealJurisdiction(record: CaseRecord): String {
        if (closedCaseIsAbsentJudgment(record)) return record.jurisdiction
        if (isCourtEightDayAppealCase(record)) return "Cour suprême    المحكمة العليا"
        val jurisdiction = normalizeJurisdiction(record.jurisdiction)
        if (jurisdiction.contains("administratif") || jurisdiction.contains("اداري")) {
            if (jurisdiction.contains("استئناف") ||
                jurisdiction.contains("استئنافي") ||
                jurisdiction.contains("d'appel") ||
                jurisdiction.contains("d appel") ||
                jurisdiction.contains("appeal")
            ) {
                return "Conseil d'État    مجلس الدولة"
            }
            return "Cour administrative d'appel    محكمة إدارية للاستئناف"
        }
        if (isCivilAppealDeadlineCase(record) &&
            (jurisdiction.contains("cour") || jurisdiction.contains("مجلس"))
        ) {
            return "Cour suprême    المحكمة العليا"
        }
        val type = normalizeJurisdiction(record.type)
        return if (type.contains("جنايات") || type.contains("criminel")) {
            "Tribunal criminel d'appel    محكمة الجنايات الاستئنافية"
        } else {
            "Cour    مجلس"
        }
    }

    private fun nextRecoursJurisdiction(jurisdiction: String): String {
        val normalized = normalizeJurisdiction(jurisdiction)
        val containsCourt = normalized.contains("cour") || normalized.contains("مجلس") || normalized.contains("محكمة")
        val administrative = normalized.contains("administratif") ||
            normalized.contains("اداري") ||
            normalized.contains("مجلس الدولة") ||
            normalized.contains("administrative")
        val alreadyAdministrativeAppeal = normalized.contains("cour administrative") ||
            normalized.contains("cour administr") ||
            normalized.contains("cour d'appel") ||
            normalized.contains("محكمة ادارية استئنافية") ||
            normalized.contains("محكمة إدارية استئنافية") ||
            normalized.contains("المحكمة الإدارية الإستئنافية") ||
            normalized.contains("محكمة الاستئناف") ||
            normalized.contains("مجلس الدولة")
        val alreadyHighestCourt = normalized.contains("cour supreme") ||
            normalized.contains("محكمة عليا") ||
            normalized.contains("conseil d") ||
            normalized.contains("محكمة الجنايات الاستئنافية")

        return when {
            alreadyHighestCourt -> "Cour suprême    محكمة عليا"
            administrative && alreadyAdministrativeAppeal -> "Conseil d'État    مجلس الدولة"
            administrative -> "Cour administrative d'appel    محكمة إدارية إستئنافية"
            containsCourt -> "Cour    مجلس"
            else -> jurisdiction
        }
    }

    private fun audienceDateKey(date: String): String? {
        val parsed = runCatching {
            SimpleDateFormat("dd/MM/yyyy", Locale.US).apply { isLenient = false }.parse(date)
        }.getOrNull() ?: return null
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(parsed)
    }

    private fun recoursAudienceDate(startDate: String): String? {
        val parsed = runCatching {
            SimpleDateFormat("dd/MM/yyyy", Locale.US).apply { isLenient = false }.parse(startDate)
        }.getOrNull() ?: return null
        return Calendar.getInstance().apply {
            time = parsed
            add(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, 2)
        }.let { SimpleDateFormat("dd/MM/yyyy", Locale.US).format(it.time) }
    }

    private fun recoursAudienceDatePicker(date: TextView) {
        val calendar = Calendar.getInstance()
        (date.tag as? String)?.takeIf { it.isNotBlank() }?.let { current ->
            runCatching { SimpleDateFormat("dd/MM/yyyy", Locale.US).parse(current) }
                .getOrNull()
                ?.let { calendar.time = it }
        }
        showCourtDatePicker(calendar) { year, month, day ->
            val selectedDate = "%02d/%02d/%04d".format(Locale.US, day, month + 1, year)
            date.tag = selectedDate
            date.text = selectedDate
        }
    }

    private fun showCustomNewRecoursDialog() {
        val caseNumber = EditText(this).apply {
            hint = languageText("Numéro du dossier externe", "رقم الملف الخارجي")
            gravity = Gravity.CENTER
        }
        val clientNames = allClientNames().distinct()
        val client = AutoCompleteTextView(this).apply {
            hint = languageText("Client", "الزبون")
            gravity = Gravity.CENTER
            setAdapter(ArrayAdapter(this@MainActivity, android.R.layout.simple_dropdown_item_1line, clientNames))
            threshold = 1
        }
        val adverse = EditText(this).apply { hint = languageText("Partie adverse", "الخصم"); gravity = Gravity.CENTER }
        val typeOptions = caseTypeChoices
        val jurisdictionOptions = listOf(
            "Cour    مجلس",
            "Tribunal criminel d'appel    محكمة الجنايات الاستئنافية",
            "Cour administrative d'appel    المحكمة الإدارية الاستئنافية"
        )
        var selectedType = typeOptions.firstOrNull() ?: ""
        var selectedJurisdiction = jurisdictionOptions.firstOrNull() ?: ""
        val form = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(4))
            addView(styleInput(caseNumber), marginParams(0, 0, 0, 8))
            addView(label(
                languageText(
                    "Entrée indépendante, non liée à un dossier enregistré. Pour un dossier existant, ajoutez l'appel ou le recours depuis ses détails.",
                    "هذا السجل مستقل وغير مرتبط بملف محفوظ. للملف الموجود، أضف الاستئناف أو الطعن من تفاصيله."
                ),
                13,
                muted,
                false
            ), marginParams(0, 0, 0, 8))
            addView(styleInput(client), marginParams(0, 0, 0, 8))
            addView(styleInput(adverse), marginParams(0, 0, 0, 8))
            addView(dropdownField("Juridiction", "الجهة", jurisdictionOptions) { selectedJurisdiction = jurisdictionOptions[it] }, marginParams(0, 0, 0, 8))
            addView(dropdownField("Type", "النوع", typeOptions) { selectedType = typeOptions[it] }, marginParams(0, 0, 0, 8))
        }
        val cancelButton = wizardActionButton(languageText("Annuler", "إلغاء"))
        val saveButton = wizardActionButton(languageText("Enregistrer", "حفظ"))
        val content = wizardDialogContent(form, centeredDialogActionRow(listOf(cancelButton, saveButton), 148))
        val dialog = PopupDialogBuilder(this)
            .setTitle(languageText("Recours externe indépendant", "طعن خارجي مستقل"))
            .setView(content)
            .create()
        dialog.setOnShowListener { styleTheme2Dialog(dialog) }
        cancelButton.setOnClickListener { dialog.dismiss() }
        saveButton.setOnClickListener {
            val matchingCases = casesMatchingProcedureNumber(caseNumber.text.toString())
            if (matchingCases.isNotEmpty()) {
                dialog.dismiss()
                showCaseSelectionForProcedureDialog(matchingCases)
                return@setOnClickListener
            }
            if (client.text.isBlank() || adverse.text.isBlank()) {
                toast(languageText("Renseignez les parties", "أدخل الأطراف"))
                return@setOnClickListener
            }
            val startDate = SimpleDateFormat("dd/MM/yyyy", Locale.US).format(Calendar.getInstance().time)
            val hearingDate = recoursAudienceDate(startDate) ?: startDate
            recoursAudiences.add(
                RecoursAudience(
                    java.util.UUID.randomUUID().toString(),
                    caseNumber.text.toString().trim(),
                    startDate,
                    hearingDate,
                    selectedJurisdiction,
                    languageText("Recours", "طعن"),
                    client.text.toString().trim(),
                    adverse.text.toString().trim(),
                    "",
                    "",
                    selectedType,
                    ""
                )
            )
            saveLocalData()
            rescheduleNotificationAlarms()
            dialog.dismiss()
            showDashboard()
        }
        dialog.show()
    }

    private fun showCaseSelectionForProcedureDialog(
        eligible: List<CaseRecord>,
        allowStandalone: Boolean = false
    ) {
        val caseOptions = eligible.map {
            "${displayCaseNumber(it)} · ${displayChoice(it.jurisdiction)} · ${displayClientName(it.client)}"
        }
        var selectedCase: CaseRecord? = null
        val form = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(4))
            addView(dropdownField("Dossier", "ملف", caseOptions) { index -> selectedCase = eligible.getOrNull(index) }, marginParams(0, 0, 0, 8))
        }
        val builder = PopupDialogBuilder(this)
            .setTitle(languageText("Choisir le dossier", "اختر الملف"))
            .setView(form)
            .setNegativeButton(
                if (allowStandalone) languageText("Dossier externe", "ملف خارجي")
                else languageText("Annuler", "إلغاء"),
                null
            )
            .setPositiveButton(languageText("Suivant", "التالي"), null)
        val dialog = builder.create()
        dialog.setOnShowListener {
            styleTheme2Dialog(dialog)
            if (allowStandalone) {
                dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setOnClickListener {
                    dialog.dismiss()
                    showCustomNewRecoursDialog()
                }
            }
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val target = selectedCase ?: run {
                    toast(languageText("Aucun dossier sélectionné", "لم يتم اختيار ملف"))
                    return@setOnClickListener
                }
                dialog.dismiss()
                val linkedAudience = recoursAudiences.firstOrNull {
                    it.sourceCaseKey == caseKey(target)
                }
                if (linkedAudience != null) {
                    toast(languageText("Une procédure est déjà liée à ce dossier", "يوجد طعن مرتبط بهذا الملف"))
                    showRecoursAudienceDetailsDialog(linkedAudience)
                    return@setOnClickListener
                }
                val isAppeal = canAddAppealFromCase(target)
                val canAddProcedure = isAppeal || canAddRecoursFromCase(target)
                if (!canAddProcedure) {
                    toast(languageText("Ajoutez la procédure depuis les détails du dossier", "أضف الإجراء من تفاصيل الملف"))
                    openCaseDetails(target)
                    return@setOnClickListener
                }
                if (recoursDeadline(target)?.let { it <= System.currentTimeMillis() } == true) {
                    showExpiredDeadlineActions(target)
                } else {
                    showRecoursAudienceDialog(target, isAppeal = isAppeal)
                }
            }
        }
        dialog.show()
    }

    private fun isEligibleSourceRecoursCase(case: CaseRecord): Boolean {
        if (!case.disposed || isReturnRequiredCase(case) || case.deadlineArchived ||
            requiresOppositionBeforeAppeal(case) ||
            deliberationDate(case) == null || !isRecoursCase(case)
        ) return false
        val jurisdiction = normalizeJurisdiction(case.jurisdiction)
        val isCouncil = jurisdiction.contains("مجلس") && !jurisdiction.contains("مجلس الدولة")
        val isCriminalAppeal = jurisdiction.contains("محكمة الجنايات الاستئنافية") ||
            jurisdiction.contains("tribunal criminel d'appel") ||
            jurisdiction.contains("criminal court of appeal")
        val isAdministrativeAppeal = jurisdiction.contains("محكمة إدارية استئنافية") ||
            jurisdiction.contains("محكمة اداریة استئنافية") ||
            jurisdiction.contains("cour administrative d'appel") ||
            jurisdiction.contains("cour administrative d appel") ||
            jurisdiction.contains("cour administrative appeal")
        if (!isCouncil && !isCriminalAppeal && !isAdministrativeAppeal) return false
        if (isCivilAppealDeadlineCase(case)) {
            return (!closedCaseIsAbsentJudgment(case) || case.notificationDate.isNotBlank()) &&
                (recoursDeadline(case) ?: 0L) > System.currentTimeMillis()
        }
        if (isCriminalAppealDeadlineCase(case) && !closedCaseIsAbsentJudgment(case)) return false
        if (!isCriminalAppealCase(case) || closedCaseIsAbsentJudgment(case)) return true
        return (recoursDeadline(case) ?: 0L) > System.currentTimeMillis()
    }

    private fun showRecoursAudienceDialog(
        record: CaseRecord,
        allowCustomParties: Boolean = false,
        isAppeal: Boolean = false,
        initialSourceCase: CaseRecord? = null,
        standaloneProcedure: Boolean = false,
        allowStandaloneOptions: Boolean = standaloneProcedure,
        procedureTitle: String? = null,
        wizardBack: (() -> Unit)? = null
    ) {
        val startingDate = deliberationDate(record).orEmpty()
        if (startingDate.isBlank()) {
            toast(languageText("Aucune date de délibération disponible pour ce dossier", "لا توجد تاريخ مداولة متاح لهذا الملف"))
            return
        }
        val appealSource = initialSourceCase ?: record
        if (isAppeal && requiresJudgmentMode(appealSource) && closedCaseIsAbsentJudgment(appealSource)) {
            PopupDialogBuilder(this)
                .setTitle(languageText("Appeal not possible yet", "استئناف غير ممكن قبل المعارضة"))
                .setMessage(languageText(
                    "Register the opposition and record the resulting present judgment before creating an appeal.",
                    "سجّل المعارضة ثم أضف الحكم الحضوري الناتج عنها قبل إنشاء الاستئناف."
                ))
                .setPositiveButton(languageText("OK", "موافق"), null)
                .show()
            return
        }

        val isAppealWaitingForSchedule = isAppeal
        val jurisdictionOptions = if (allowStandaloneOptions && isAppeal) {
            listOf(
                "Cour    مجلس",
                "Cour administrative d'appel    محكمة إدارية استئنافية",
                "Tribunal criminel d'appel    محكمة الجنايات الاستئنافية"
            )
        } else if (isAppeal) {
            listOf(nextAppealJurisdiction(record))
        } else if (isCriminalAppealCase(record)) {
            listOf(nextRecoursJurisdiction(record))
        } else {
            listOf("المحكمة العليا", "مجلس الدولة")
        }
        val allTypeOptions = caseTypeChoices
        val selectedTypeOption = allTypeOptions.firstOrNull {
            normalizeJurisdiction(displayChoice(it)) == normalizeJurisdiction(displayChoice(record.type)) ||
                normalizeJurisdiction(it) == normalizeJurisdiction(record.type)
        } ?: record.type.takeIf { it.isNotBlank() } ?: allTypeOptions.first()
        val typeOptions = if (allowStandaloneOptions) {
            allTypeOptions
        } else {
            listOf(record.type.ifBlank { selectedTypeOption })
        }
        val algerCapital = algeriaWilayas.first { it.startsWith("16 ") }
        val wilayaOptions = when {
            !allowStandaloneOptions -> listOf(record.wilaya.ifBlank { algerCapital })
            !isAppeal -> listOf(algerCapital)
            else -> algeriaWilayas
        }
        var selectedJurisdiction = jurisdictionOptions.firstOrNull() ?: ""
        var selectedType = selectedTypeOption
        var selectedWilaya = when {
            !allowStandaloneOptions -> record.wilaya.ifBlank { algerCapital }
            isAppeal -> record.wilaya.ifBlank { wilayaOptions.firstOrNull().orEmpty() }
            else -> wilayaOptions.firstOrNull().orEmpty()
        }
        var selectedSourceCase: CaseRecord? = initialSourceCase
        var includeProsecution = false

        val eligibleSourceCases = caseRecords.filter(::isEligibleSourceRecoursCase)
        val sourceCaseOptions = eligibleSourceCases.map { "${displayCaseNumber(it)} · ${displayChoice(it.jurisdiction)}" }

        val recourseNumberOptions = (caseRecords.map { displayCaseNumber(it) } +
            recoursAudiences.map { it.caseNumber }.filter { it.isNotBlank() }.distinct()).distinct()
        val recourseNumberInput = AutoCompleteTextView(this).apply {
            hint = if (isAppealWaitingForSchedule) {
                languageText("Numéro attribué après programmation", "رقم القضية بعد الجدولة")
            } else {
                languageText("Numéro du recours", "رقم الطعن")
            }
            gravity = Gravity.CENTER
            setAdapter(ArrayAdapter(this@MainActivity, android.R.layout.simple_dropdown_item_1line, recourseNumberOptions))
            threshold = 1
            if (isAppealWaitingForSchedule && !allowStandaloneOptions) visibility = View.GONE
            if (standaloneProcedure) setText(record.number)
        }
        data class PartyControls(
            val name: AutoCompleteTextView,
            val appellant: CheckBox,
            val respondent: CheckBox,
            val isClient: Boolean?
        )
        val partyControls = mutableListOf<PartyControls>()
        val partyFieldsContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val availablePartyNames = (record.client.split(" || ") + record.adverse.split(" || "))
            .map(String::trim)
            .filter(String::isNotBlank)
            .distinct()
        fun addPartyField(name: String, isAppellant: Boolean, isClient: Boolean? = null) {
            val partyName = AutoCompleteTextView(this).apply {
                hint = languageText("Nom de la partie", "اسم الطرف")
                setAdapter(ArrayAdapter(this@MainActivity, android.R.layout.simple_dropdown_item_1line, availablePartyNames))
                threshold = 0
                gravity = Gravity.CENTER
                setText(name)
            }
            val appellantCheck = CheckBox(this).apply {
                text = if (isAppeal) languageText("Appelant", "مستأنف") else languageText("Demandeur", "طاعن")
                isChecked = isAppellant
            }
            val respondentCheck = CheckBox(this).apply {
                text = if (isAppeal) languageText("Intimé", "مستأنف ضده") else languageText("Défendeur", "مطعون ضده")
                isChecked = !isAppellant
            }
            appellantCheck.setOnCheckedChangeListener { _, checked ->
                if (checked) respondentCheck.isChecked = false
            }
            respondentCheck.setOnCheckedChangeListener { _, checked ->
                if (checked) appellantCheck.isChecked = false
            }
            partyControls.add(PartyControls(partyName, appellantCheck, respondentCheck, isClient))
            partyFieldsContainer.addView(styleInput(partyName), marginParams(0, 0, 0, 4))
            partyFieldsContainer.addView(LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                addView(appellantCheck, LinearLayout.LayoutParams(0, -2, 1f))
                addView(respondentCheck, LinearLayout.LayoutParams(0, -2, 1f))
            }, marginParams(0, 0, 0, 8))
        }
        fun populatePartyFields(sourceCase: CaseRecord) {
            partyControls.clear()
            partyFieldsContainer.removeAllViews()
            sourceCase.client.split(" || ").map(String::trim).filter(String::isNotBlank)
                .forEach { addPartyField(it, isAppellant = true, isClient = true) }
            sourceCase.adverse.split(" || ").map(String::trim).filter(String::isNotBlank)
                .forEach { addPartyField(it, isAppellant = false, isClient = false) }
            if (partyControls.isEmpty()) addPartyField("", isAppellant = true, isClient = true)
            val clientParties = partyControls.filter { it.isClient == true }
            val opponentParties = partyControls.filter { it.isClient == false }
            if (clientParties.isNotEmpty() && opponentParties.isNotEmpty()) {
                fun mirrorOpponentRole(clientIsAppellant: Boolean) {
                    opponentParties.forEach { opponent ->
                        opponent.appellant.isChecked = !clientIsAppellant
                        opponent.respondent.isChecked = clientIsAppellant
                    }
                }
                clientParties.forEach { clientParty ->
                    clientParty.appellant.setOnCheckedChangeListener { _, checked ->
                        if (checked) {
                            clientParty.respondent.isChecked = false
                            mirrorOpponentRole(clientIsAppellant = true)
                        }
                    }
                    clientParty.respondent.setOnCheckedChangeListener { _, checked ->
                        if (checked) {
                            clientParty.appellant.isChecked = false
                            mirrorOpponentRole(clientIsAppellant = false)
                        }
                    }
                }
            }
        }
        populatePartyFields(selectedSourceCase ?: record)
        val addPartyButton = Button(this).apply {
            text = languageText("+ Ajouter une partie", "+ إضافة طرف")
            isAllCaps = false
            setTextColor(green)
            setBackgroundColor(Color.TRANSPARENT)
            visibility = if (allowCustomParties) View.VISIBLE else View.GONE
            setOnClickListener { addPartyField("", isAppellant = true) }
        }
        val prosecutionDate = label(startingDate, 16, ink, false).apply {
            gravity = Gravity.CENTER
            setPadding(dp(10), dp(12), dp(10), dp(12))
            background = roundedSurface(inputGreen)
            tag = startingDate
            setOnClickListener { recoursAudienceDatePicker(this) }
        }
        val prosecutionDateGroup = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
            addView(label(
                if (isAppeal) {
                    languageText("Date d'appel du ministère public", "تاريخ استئناف النيابة")
                } else {
                    languageText("Date de recours du ministère public", "تاريخ طعن النيابة")
                },
                14,
                ink,
                true
            ))
            addView(prosecutionDate, marginParams(0, 4, 0, 0))
        }
        val prosecutionCheck = CheckBox(this).apply {
            isChecked = false
            visibility = View.VISIBLE
            text = if (isAppeal) languageText("Appelante", "مستأنفة") else languageText("Demandeur", "طاعن")
        }
        val prosecutionRespondentCheck = CheckBox(this).apply {
            text = if (isAppeal) languageText("Intimée", "مستأنف ضدها") else languageText("Défendeur", "مطعون ضده")
            setOnCheckedChangeListener { _, checked ->
                if (checked) prosecutionCheck.isChecked = false
                includeProsecution = checked
                prosecutionDateGroup.visibility = if (prosecutionCheck.isChecked) View.VISIBLE else View.GONE
            }
        }
        prosecutionCheck.setOnCheckedChangeListener { _, checked ->
            if (checked) prosecutionRespondentCheck.isChecked = false
            includeProsecution = checked
            prosecutionDateGroup.visibility = if (checked) View.VISIBLE else View.GONE
        }
        val prosecutionRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            visibility = View.VISIBLE
            addView(label(languageText("Ministère public", "النيابة"), 15, ink, false), LinearLayout.LayoutParams(0, -2, 1f))
            addView(prosecutionCheck, LinearLayout.LayoutParams(0, -2, 1f))
            addView(prosecutionRespondentCheck, LinearLayout.LayoutParams(0, -2, 1f))
        }
        prosecutionCheck.visibility = View.VISIBLE

        val registrationDate = if (isAppeal) startingDate else {
            SimpleDateFormat("dd/MM/yyyy", Locale.US).format(Calendar.getInstance().time)
        }
        val date = label(
            registrationDate.ifBlank {
                if (isAppeal) languageText("Choisir la date d'appel", "اختيار تاريخ الاستئناف")
                else languageText("Choisir la date de recours", "اختيار تاريخ الطعن")
            },
            16,
            ink,
            false
        ).apply {
            gravity = Gravity.CENTER
            setPadding(dp(10), dp(12), dp(10), dp(12))
            background = roundedSurface(inputGreen)
            tag = registrationDate
            setOnClickListener { recoursAudienceDatePicker(this) }
        }
        val form = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(4))

            if (!allowCustomParties) {
                val fileLabel = if (isAppeal) {
                    languageText("Court file", "رقم ملف المحكمة")
                } else {
                    languageText("Numéro du dossier", "رقم الملف")
                }
                addView(label("$fileLabel: ${displayCaseNumber(record)}", 16, ink, true), marginParams(0, 0, 0, 8))
            }

            addView(styleInput(recourseNumberInput), marginParams(0, 0, 0, 8))
            if (allowCustomParties && initialSourceCase == null && sourceCaseOptions.isNotEmpty()) {
                if (!standaloneProcedure) {
                    val sourceCaseDropdownOptions = listOf(languageText("لا يوجد ملف", "لا يوجد ملف")) + sourceCaseOptions
                    addView(dropdownField(
                        languageText("Numéro du dossier", "رقم الملف"),
                        languageText("Numéro du dossier", "رقم الملف"),
                        sourceCaseDropdownOptions
                    ) { index ->
                        selectedSourceCase = if (index == 0) null else eligibleSourceCases.getOrNull(index - 1)
                        val sourceCase = selectedSourceCase ?: record
                        populatePartyFields(if (selectedSourceCase == null) record.copy(client = "", adverse = "") else sourceCase)
                        prosecutionCheck.isChecked = false
                        prosecutionRespondentCheck.isChecked = false
                    }, marginParams(0, 0, 0, 8))
                }
            }

            if (allowCustomParties && selectedSourceCase == null) {
                addView(label(languageText("الأطراف", "الأطراف"), 14, ink, true), marginParams(0, 8, 0, 0))
            }
            addView(partyFieldsContainer, marginParams(0, 0, 0, 4))
            addView(addPartyButton, marginParams(0, 0, 0, 8))
            addView(prosecutionRow, marginParams(0, 0, 0, 8))
            addView(prosecutionDateGroup, marginParams(0, 0, 0, 8))

            addView(dropdownField(
                languageText("Juridiction", "الجهة"),
                languageText("Juridiction", "الجهة"),
                jurisdictionOptions,
                selectedJurisdiction,
                useDialogSelection = true
            ) { selectedJurisdiction = jurisdictionOptions[it] }, marginParams(0, 0, 0, 8))
            addView(dropdownField(
                languageText("Type", "النوع"),
                languageText("Type", "النوع"),
                typeOptions,
                selectedType,
                useDialogSelection = true
            ) { selectedType = typeOptions[it] }, marginParams(0, 0, 0, 8))
            addView(dropdownField(
                languageText("Wilaya", "ولاية"),
                languageText("Wilaya", "ولاية"),
                wilayaOptions,
                selectedWilaya,
                useDialogSelection = true
            ) { selectedWilaya = wilayaOptions[it] }, marginParams(0, 0, 0, 8))
            addView(label(
                if (isAppeal) languageText("Date d'appel", "تاريخ الاستئناف")
                else languageText("Date de recours", "تاريخ الطعن"),
                16, ink, true
            ), marginParams(0, 12, 0, 0))
            addView(date, marginParams(0, 6, 0, 0))
        }

        val dialog = PopupDialogBuilder(this)
            .setTitle(
                if (isAppealWaitingForSchedule) languageText("4/4 · Détails de l'appel", "4/4 · تفاصيل الاستئناف")
                else languageText("4/4 · Détails du recours", "4/4 · تفاصيل الطعن")
            )
            .setView(ScrollView(this).apply { addView(form) })
            .setNegativeButton(
                if (wizardBack != null) languageText("Retour", "رجوع") else languageText("Annuler", "إلغاء"),
                null
            )
            .setPositiveButton(languageText("Enregistrer", "حفظ"), null)
            .create()
        dialog.setOnShowListener {
            styleTheme2Dialog(dialog)
            dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setOnClickListener {
                dialog.dismiss()
                wizardBack?.invoke()
            }
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val startDate = (date.tag as? String).orEmpty().ifBlank { startingDate }
                val hearingDate = recoursAudienceDate(startDate)
                if (hearingDate == null) {
                    toast(languageText("Sélectionnez une date valide", "اختر تاريخا صالحا"))
                    return@setOnClickListener
                }
                if (isAppeal && selectedWilaya.isBlank()) {
                    toast(languageText("Sélectionnez la wilaya", "اختر الولاية"))
                    return@setOnClickListener
                }
                val prosecutionDateValue = (prosecutionDate.tag as? String).orEmpty()
                if (includeProsecution && prosecutionCheck.isChecked && prosecutionDateValue.isBlank()) {
                    toast(
                        if (isAppeal) {
                            languageText("Sélectionnez la date d'appel du ministère public", "اختر تاريخ استئناف النيابة")
                        } else {
                            languageText("Sélectionnez la date de recours du ministère public", "اختر تاريخ طعن النيابة")
                        }
                    )
                    return@setOnClickListener
                }

                val selectedClientValues = mutableListOf<String>()
                val selectedAdverseValues = mutableListOf<String>()
                val selectedParties = mutableListOf<AppealParty>()
                val appellantRole = if (isAppeal) languageText("Appelant", "مستأنف") else languageText("طاعن", "طاعن")
                val respondentRole = if (isAppeal) languageText("Intimé", "مستأنف ضده") else languageText("مطعون ضده", "مطعون ضده")
                fun addSelectedParty(name: String, isAppellant: Boolean) {
                    if (name.isNotBlank()) {
                        selectedParties.add(AppealParty(name, if (isAppellant) "appellant" else "respondent"))
                    }
                }
                partyControls.forEach { party ->
                    val name = party.name.text?.toString()?.trim().orEmpty()
                    if (party.appellant.isChecked) addSelectedParty(name, true)
                    if (party.respondent.isChecked) addSelectedParty(name, false)
                }
                val groupedParties = AppealPartyParser.groupByRole(
                    selectedParties,
                    appellantRole,
                    respondentRole
                )
                selectedClientValues.addAll(groupedParties.appellants)
                selectedAdverseValues.addAll(groupedParties.respondents)
                if (includeProsecution) {
                    val isProsecutionAppellant = prosecutionCheck.isChecked
                    val role = if (isAppeal && isProsecutionAppellant) {
                        languageText("Appelante", "مستأنفة")
                    } else if (isAppeal) {
                        languageText("Intimée", "مستأنف ضدها")
                    } else if (isProsecutionAppellant) {
                        languageText("Demandeur", "طاعن")
                    } else {
                        languageText("Défendeur", "مطعون ضده")
                    }
                    val prosecutionParty = "${languageText("Le ministère public", "النيابة")} ($role)"
                    if (isProsecutionAppellant) selectedClientValues.add(prosecutionParty)
                    else selectedAdverseValues.add(prosecutionParty)
                }
                val clientValue = selectedClientValues.joinToString(" || ")
                val adverseValue = selectedAdverseValues.joinToString(" || ")
                if (clientValue.isBlank() && adverseValue.isBlank()) {
                    toast(languageText("Choisissez au moins une partie", "اختر طرفا واحدا على الأقل"))
                    return@setOnClickListener
                }
                val sourceCase = selectedSourceCase ?: record
                if (!standaloneProcedure) {
                    val canCreateProcedure = if (isAppeal) canAddAppealFromCase(sourceCase) else canAddRecoursFromCase(sourceCase)
                    if (!canCreateProcedure || recoursAudiences.any { it.sourceCaseKey == caseKey(sourceCase) }) {
                        toast(languageText("Ce dossier ne peut pas être lié à une nouvelle procédure", "لا يمكن ربط هذا الملف بإجراء جديد"))
                        return@setOnClickListener
                    }
                }
                val isAppealAwaitingSchedule = isAppeal
                val nextCaseType = selectedType.ifBlank { sourceCase.type }
                recoursAudiences.add(
                    RecoursAudience(
                        java.util.UUID.randomUUID().toString(),
                        if (isAppealAwaitingSchedule) "" else if (standaloneProcedure) {
                            recourseNumberInput.text?.toString()?.trim().orEmpty()
                        } else {
                            recourseNumberInput.text?.toString()?.trim().orEmpty().ifBlank { sourceCase.number }
                        },
                        startDate,
                        hearingDate,
                        selectedJurisdiction.ifBlank {
                            if (isAppeal) nextAppealJurisdiction(sourceCase) else nextRecoursJurisdiction(sourceCase)
                        },
                        procedureTitle?.trim()?.takeIf(String::isNotBlank) ?: sourceCase.title,
                        clientValue,
                        adverseValue,
                        "",
                        "",
                        nextCaseType,
                        if (standaloneProcedure) "" else caseKey(sourceCase),
                        awaitingSchedule = isAppealAwaitingSchedule,
                        isAppeal = isAppeal,
                        wilaya = selectedWilaya,
                        prosecutionAppealDate = if (includeProsecution && prosecutionCheck.isChecked) prosecutionDateValue else ""
                    )
                )
                val sourceIndex = if (standaloneProcedure) -1 else caseRecords.indexOfFirst { caseKey(it) == caseKey(sourceCase) }
                if (sourceIndex >= 0) {
                    caseRecords[sourceIndex] = caseRecords[sourceIndex].copy(
                        disposed = true,
                        deadlineArchived = true
                    )
                }
                saveLocalData()
                rescheduleNotificationAlarms()
                dialog.dismiss()
                showDashboard()
            }
        }
        dialog.show()
    }
    private fun partyOptionsForCase(record: CaseRecord): List<String> {
        val normalizedType = normalizeJurisdiction(record.type)
        val criminalTerms = listOf("مخالفات", "جنح", "جنايات", "crime", "criminel", "delit", "contravention", "penal")
        val specialCase = criminalTerms.any { normalizedType.contains(it) }
        return if (specialCase) listOf("النيابة", "المتهم", "الضحية") else listOf("المستأنف", "المستأنف عليه")
    }

    private fun recoursAudienceCard(audience: RecoursAudience): View = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER
        setPadding(dp(8), dp(8), dp(8), dp(8))
        applyCardBackground("home_audience", popupGreen)
        elevation = dp(2).toFloat()
        val clients = AppealPartyParser.parse(audience.client, "appellant").joinToString(" || ") { it.name }
        val adverse = AppealPartyParser.parse(audience.adverse, "respondent").joinToString(" || ") { it.name }
        addView(label(
            audience.caseNumber.ifBlank { languageText("Numéro à définir", "رقم القضية غير محدد") },
            21,
            ink,
            true
        ).apply { gravity = Gravity.CENTER })
        addView(label(audience.hearingDate, 23, gold, true).apply { gravity = Gravity.CENTER }, marginParams(0, 2, 0, 0))
        addView(label(audience.title, 16, ink, true).apply { gravity = Gravity.CENTER }, marginParams(0, 2, 0, 0))
        addView(label(displayClientName(clients), 18, ink, true).apply { gravity = Gravity.CENTER }, marginParams(0, 4, 0, 0))
        addView(label(displayAdverseName(adverse, "", ""), 17, ink, false).apply { gravity = Gravity.CENTER }, marginParams(0, 2, 0, 0))
        addView(label(displayChoice(audience.jurisdiction), 16, ink, false).apply { gravity = Gravity.CENTER }, marginParams(0, 4, 0, 0))
        addView(label(displayChoice(audience.type), 16, ink, false).apply { gravity = Gravity.CENTER }, marginParams(0, 2, 0, 0))
        audience.wilaya.takeIf { it.isNotBlank() }?.let {
            addView(label(displayChoice(it), 15, muted, false).apply { gravity = Gravity.CENTER }, marginParams(0, 2, 0, 0))
        }
        addView(compactCountdown(recoursAudienceCountdown(audience)), countdownLayoutParams(5))
        setOnClickListener { showRecoursAudienceDetailsDialog(audience) }
    }

    private fun recoursAudienceCountdown(audience: RecoursAudience): TextView = TextView(this).apply {
        gravity = Gravity.CENTER
        textSize = 14f
        setPadding(dp(6), dp(6), dp(6), dp(6))
        val deadline = runCatching {
            SimpleDateFormat("dd/MM/yyyy", Locale.US).apply { isLenient = false }.parse(audience.hearingDate)?.time
        }.getOrNull()
        if (deadline == null) {
            text = audience.hearingDate
            return@apply
        }
        val update = object : Runnable {
            override fun run() {
                val remaining = deadline - System.currentTimeMillis()
                text = if (remaining <= 0L) {
                    languageText("Date prévue", "موعد الجلسة")
                } else {
                    "${languageText("Audience dans", "الجلسة بعد")} ${formatCountdown(remaining)}"
                }
                if (remaining > 0L) postDelayed(this, 60_000L)
            }
        }
        post(update)
    }

    private fun showRecoursAudienceDetailsDialog(audience: RecoursAudience) {
        val sourceCase = caseRecords.firstOrNull { caseKey(it) == audience.sourceCaseKey }
        val linkableCases = linkableSourceCases(audience)
        val isAppeal = audience.isAppeal
        val clientParties = AppealPartyParser.parse(audience.client, "appellant")
        val adverseParties = AppealPartyParser.parse(audience.adverse, "respondent")
        val clientNames = clientParties.joinToString(" || ") { it.name }
        val adverseNames = adverseParties.joinToString(" || ") { it.name }
        val details = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(4))
            val caseNumberLabel = if (isAppeal) {
                languageText("Appeal file number", "رقم ملف الاستئناف")
            } else {
                languageText("Numéro du recours", "رقم الطعن")
            }
            val startDateLabel = if (isAppeal) {
                languageText("Date d'appel", "تاريخ الاستئناف")
            } else {
                languageText("Date de départ", "تاريخ الانطلاق")
            }
            addView(label("$caseNumberLabel: ${audience.caseNumber.ifBlank { "—" }}", 17, ink, true))
            addView(label("$startDateLabel: ${audience.startDate}", 16, muted, false), marginParams(0, 7, 0, 0))
            if (isAppeal && audience.awaitingSchedule) {
                addView(label(languageText("En attente de programmation", "في انتظار الجدولة"), 16, gold, true), marginParams(0, 7, 0, 0))
            } else {
                addView(label("${languageText("Prochaine audience", "الجلسة القادمة")}: ${audience.hearingDate}", 16, gold, true), marginParams(0, 7, 0, 0))
            }
            addView(label("${languageText("Titre", "العنوان")}: ${audience.title}", 16, ink, true), marginParams(0, 7, 0, 0))
            addView(label("${languageText("Client", "الزبون")}: ${displayClientName(clientNames)}", 16, ink, false), marginParams(0, 7, 0, 0))
            addView(label("${languageText("Partie adverse", "الخصم")}: ${displayAdverseName(adverseNames, "", "")}", 16, ink, false), marginParams(0, 7, 0, 0))
            (clientParties + adverseParties).forEach { party ->
                addView(label(
                    "${party.name}: ${displayProcedurePartyRole(party.role, isAppeal)}",
                    15,
                    muted,
                    false
                ), marginParams(0, 4, 0, 0))
            }
            addView(label("${languageText("Juridiction", "الجهة")}: ${displayChoice(audience.jurisdiction)}", 16, ink, false), marginParams(0, 7, 0, 0))
            addView(label("${languageText("Type", "النوع")}: ${displayChoice(audience.type)}", 16, ink, false), marginParams(0, 7, 0, 0))
            audience.wilaya.takeIf { isAppeal && it.isNotBlank() }?.let {
                addView(label("${languageText("Wilaya", "الولاية")}: ${displayChoice(it)}", 16, ink, false), marginParams(0, 7, 0, 0))
            }
            audience.prosecutionAppealDate.takeIf { it.isNotBlank() }?.let {
                val prosecutionDateLabel = if (isAppeal) {
                    languageText("Date d'appel du ministère public", "تاريخ استئناف النيابة")
                } else {
                    languageText("Date de recours du ministère public", "تاريخ طعن النيابة")
                }
                addView(label("$prosecutionDateLabel: $it", 16, ink, false), marginParams(0, 7, 0, 0))
            }
            recoursAudienceUpdates[audience.id].orEmpty().lastOrNull()?.reason
                ?.takeIf { isAppeal && it.isNotBlank() }
                ?.let { reason ->
                    addView(label("${languageText("Motif", "السبب")}: $reason", 16, muted, false), marginParams(0, 7, 0, 0))
                }
            sourceCase?.let { record ->
                val sourceLabel = if (isAppeal) {
                    languageText("Original court case", "الملف الأصلي")
                } else {
                    languageText("Dossier d'origine", "الملف الأصلي")
                }
                addView(label("$sourceLabel: ${displayCaseNumber(record)} · ${displayChoice(record.jurisdiction)}", 15, muted, false), marginParams(0, 12, 0, 0))
                addView(label("${languageText("Titre du dossier", "عنوان الملف")}: ${record.title}", 15, muted, false), marginParams(0, 5, 0, 0))
                addView(label("${languageText("Parties", "الأطراف")}: ${displayClientName(record.client)} · ${displayAdverseName(record)}", 15, muted, false), marginParams(0, 5, 0, 0))
                addView(label("${languageText("Type", "النوع")}: ${displayChoice(record.type)}", 15, muted, false), marginParams(0, 5, 0, 0))
                deliberationUpdate(record)?.let { update ->
                    addView(label(
                        "${languageText("Délibération d'origine", "مداولة الملف الأصلي")}: ${update.date} · ${update.reason}",
                        15,
                        muted,
                        false
                    ), marginParams(0, 5, 0, 0))
                }
                if (record.articleText.isNotBlank()) {
                    addView(label("${languageText("Article", "المادة")}: ${record.articleText}", 15, muted, false), marginParams(0, 5, 0, 0))
                }
                if (record.phone.isNotBlank()) addView(label("${languageText("Téléphone", "الهاتف")}: ${record.phone}", 15, muted, false), marginParams(0, 5, 0, 0))
                if (record.adverseStatus.isNotBlank()) addView(label("${languageText("Statut", "الحالة")}: ${displayAccusedStatus(record.adverseStatus)}", 15, muted, false), marginParams(0, 5, 0, 0))
                if (record.clientPosition.isNotBlank()) addView(label("${languageText("Qualité du client", "صفة الزبون")}: ${displayCasePositions(record.clientPosition)}", 15, muted, false), marginParams(0, 5, 0, 0))
                if (record.adversePosition.isNotBlank()) addView(label("${languageText("Qualité de la partie adverse", "صفة الخصم")}: ${displayCasePositions(record.adversePosition)}", 15, muted, false), marginParams(0, 5, 0, 0))
                val location = listOf(record.wilaya, record.daira, record.commune).filter { it.isNotBlank() }.joinToString(" · ") { displayChoice(it) }
                if (location.isNotBlank()) addView(label(location, 15, muted, false), marginParams(0, 5, 0, 0))
            }
        }
        val builder = PopupDialogBuilder(this)
            .setTitle(
                if (isAppeal) languageText("Informations de l'appel", "معلومات الاستئناف")
                else languageText("Informations du recours", "معلومات الطعن")
            )
            .setView(ScrollView(this).apply { addView(details) })
            .setNegativeButton(languageText("Supprimer", "حذف"), null)
            .setPositiveButton(languageText("Modifier", "تعديل")) { _, _ -> openRecoursDetails(audience) }
        if (linkableCases.isNotEmpty()) {
            builder.setNeutralButton(languageText("Link to case", "ربط بملف"), null)
        }
        val dialog = builder.create()
        dialog.setOnShowListener {
            styleTheme2Dialog(dialog)
            dialog.getButton(AlertDialog.BUTTON_NEUTRAL)?.setOnClickListener {
                dialog.dismiss()
                showLinkAudienceToCaseSelection(audience, linkableCases)
            }
            dialog.getButton(AlertDialog.BUTTON_NEGATIVE)?.apply {
                setTextColor(Color.rgb(180, 46, 46))
                setOnClickListener {
                    recoursAudiences.removeAll { it.id == audience.id }
                    recoursAudienceUpdates.remove(audience.id)
                    recoursAudienceNotes.remove(audience.id)
                    recoursAudienceReminders.remove(audience.id)
                    cancelRecoursAudienceReminder(audience)
                    saveLocalData()
                    rescheduleNotificationAlarms()
                    dialog.dismiss()
                    showDashboard()
                }
            }
            centerDialogActions(dialog, AlertDialog.BUTTON_NEGATIVE, AlertDialog.BUTTON_POSITIVE)
        }
        dialog.show()
    }

    private fun showLinkAudienceToCaseSelection(
        audience: RecoursAudience,
        candidates: List<CaseRecord>
    ) {
        when (candidates.size) {
            0 -> toast(languageText("Aucun dossier correspondant", "لا يوجد ملف مطابق"))
            1 -> confirmStandaloneAudienceLink(audience, candidates.single())
            else -> {
                val options = candidates.map {
                    "${displayCaseNumber(it)} · ${displayChoice(it.jurisdiction)} · ${displayClientName(it.client)}"
                }
                val dialog = PopupDialogBuilder(this)
                    .setTitle(languageText("Choisir le dossier source", "اختر الملف الأصلي"))
                    .setItems(options.toTypedArray()) { _, index ->
                        candidates.getOrNull(index)?.let { confirmStandaloneAudienceLink(audience, it) }
                    }
                    .setNegativeButton(languageText("Annuler", "إلغاء"), null)
                    .create()
                dialog.setOnShowListener { styleTheme2Dialog(dialog) }
                dialog.show()
            }
        }
    }

    private fun confirmStandaloneAudienceLink(audience: RecoursAudience, sourceCase: CaseRecord) {
        val startDate = deliberationDate(sourceCase)
        val procedure = closedCaseDeadlineProcedure(sourceCase)
        val canRegister = canAddAppealFromCase(sourceCase) || canAddRecoursFromCase(sourceCase)
        if (startDate.isNullOrBlank() || procedure == null || !canRegister ||
            recoursAudiences.any {
                it.id != audience.id && it.sourceCaseKey == caseKey(sourceCase)
            }
        ) {
            toast(languageText("Ce dossier ne peut pas être lié maintenant", "لا يمكن ربط هذا الملف حاليا"))
            return
        }
        val hearingDate = recoursAudienceDate(startDate)
        if (hearingDate == null) {
            toast(languageText("Date de délibération invalide", "تاريخ المداولة غير صالح"))
            return
        }
        val isAppeal = procedure == ClosedCaseDeadlineProcedure.APPEAL
        val message = languageText(
            "The standalone entry will be kept in the archive. A new linked ${if (isAppeal) "appeal" else "recours"} will use this case's deliberation date ($startDate).",
            "سيُحفظ السجل المستقل في الأرشيف، ويُنشأ ${if (isAppeal) "استئناف" else "طعن"} مرتبط بهذا الملف بتاريخ المداولة ($startDate)."
        )
        val dialog = PopupDialogBuilder(this)
            .setTitle("${displayCaseNumber(sourceCase)} · ${displayChoice(sourceCase.jurisdiction)}")
            .setMessage(message)
            .setNegativeButton(languageText("Annuler", "إلغاء"), null)
            .setPositiveButton(languageText("Link and create", "ربط وإنشاء"), null)
            .create()
        dialog.setOnShowListener {
            styleTheme2Dialog(dialog)
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val audienceIndex = recoursAudiences.indexOfFirst { it.id == audience.id }
                if (audienceIndex < 0 ||
                    recoursAudiences.any {
                        it.id != audience.id && it.sourceCaseKey == caseKey(sourceCase)
                    }
                ) {
                    toast(languageText("Le dossier a changé; réessayez", "تغيرت بيانات الملف؛ أعد المحاولة"))
                    dialog.dismiss()
                    return@setOnClickListener
                }
                recoursAudiences[audienceIndex] = recoursAudiences[audienceIndex].copy(archived = true)
                recoursAudiences.add(
                    RecoursAudience(
                        id = java.util.UUID.randomUUID().toString(),
                        caseNumber = if (isAppeal) "" else sourceCase.number,
                        startDate = startDate,
                        hearingDate = hearingDate,
                        jurisdiction = if (isAppeal) nextAppealJurisdiction(sourceCase) else nextRecoursJurisdiction(sourceCase),
                        title = sourceCase.title,
                        client = sourceCase.client,
                        adverse = sourceCase.adverse,
                        adverseFirst = "",
                        adverseLast = "",
                        type = sourceCase.type,
                        sourceCaseKey = caseKey(sourceCase),
                        awaitingSchedule = isAppeal,
                        isAppeal = isAppeal,
                        wilaya = sourceCase.wilaya
                    )
                )
                saveLocalData()
                rescheduleNotificationAlarms()
                dialog.dismiss()
                showDashboard()
            }
        }
        dialog.show()
    }

    private fun showRecoursAudienceEditDialog(audience: RecoursAudience) {
        val caseNumber = EditText(this).apply {
            hint = languageText("Numéro d'affaire (facultatif)", "رقم القضية (اختياري)")
            setText(audience.caseNumber)
            gravity = Gravity.CENTER
        }
        val title = styleInput(EditText(this).apply { hint = languageText("Titre", "عنوان القضية"); setText(audience.title) })
        val client = styleInput(EditText(this).apply { hint = languageText("Client", "الزبون"); setText(audience.client) })
        val adverse = styleInput(EditText(this).apply { hint = languageText("Partie adverse", "الخصم"); setText(audience.adverse) })
        val jurisdiction = styleInput(EditText(this).apply { hint = languageText("Juridiction", "الجهة"); setText(audience.jurisdiction) })
        val type = styleInput(EditText(this).apply { hint = languageText("Type", "النوع"); setText(audience.type) })
        val date = label(audience.startDate, 16, ink, false).apply {
            gravity = Gravity.CENTER
            setPadding(dp(10), dp(12), dp(10), dp(12))
            background = roundedSurface(inputGreen)
            tag = audience.startDate
            setOnClickListener { recoursAudienceDatePicker(this) }
        }
        val form = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), 0)
            addView(styleInput(caseNumber))
            addView(title, marginParams(0, 8, 0, 0))
            addView(client, marginParams(0, 8, 0, 0))
            addView(adverse, marginParams(0, 8, 0, 0))
            addView(jurisdiction, marginParams(0, 8, 0, 0))
            addView(type, marginParams(0, 8, 0, 0))
            addView(date, marginParams(0, 10, 0, 0))
        }
        val dialog = PopupDialogBuilder(this)
            .setTitle(languageText("Modifier l'audience", "تعديل الجلسة"))
            .setView(form)
            .setNegativeButton(languageText("Annuler", "إلغاء"), null)
            .setPositiveButton(languageText("Enregistrer", "حفظ"), null)
            .create()
        dialog.setOnShowListener {
            styleTheme2Dialog(dialog)
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val updatedStartDate = date.tag as? String ?: ""
                val updatedHearingDate = recoursAudienceDate(updatedStartDate)
                if (updatedHearingDate == null) {
                    toast(languageText("Sélectionnez une date valide", "يرجى اختيار تاريخ صحيح"))
                    return@setOnClickListener
                }
                val index = recoursAudiences.indexOfFirst { it.id == audience.id }
                if (index >= 0) {
                    recoursAudiences[index] = audience.copy(
                        caseNumber = caseNumber.text.toString().trim(),
                        title = title.text.toString().trim(),
                        client = client.text.toString().trim(),
                        adverse = adverse.text.toString().trim(),
                        jurisdiction = jurisdiction.text.toString().trim(),
                        type = type.text.toString().trim(),
                        adverseFirst = "",
                        adverseLast = "",
                        startDate = updatedStartDate,
                        hearingDate = updatedHearingDate
                    )
                    saveLocalData()
                    rescheduleNotificationAlarms()
                    dialog.dismiss()
                    selectedRecoursAudience = recoursAudiences[index]
                    currentPage = "recours"
                    showRecoursDetails(recoursAudiences[index])
                }
            }
        }
        dialog.show()
    }

    private fun audienceDateEntries(record: CaseRecord): List<Pair<String, String>> =
        listOfNotNull(
            ScheduleInfoMatcher.currentHearingDate(
                record.hearingDate,
                caseUpdates[caseKey(record)].orEmpty()
                    .filterNot(::isDeliberationUpdate)
                    .map { it.date }
            )
        ).mapNotNull { date ->
            val parsed = parseDateSafely(date, "dd/MM/yyyy") ?: return@mapNotNull null
            SimpleDateFormat("yyyy-MM-dd", Locale.US).format(parsed) to date
        }

    private fun audienceCutoff(date: String, record: CaseRecord): Long? {
        val audience = parseDateSafely(date, "dd/MM/yyyy") ?: return null
        return Calendar.getInstance().apply {
            time = audience
            set(Calendar.HOUR_OF_DAY, if (isDetainedStatus(record.adverseStatus)) 10 else 9)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    private fun audienceListingCutoff(date: String, record: CaseRecord): Long? {
        if (!isCriminalAudienceType(record.type)) return audienceCutoff(date, record)
        val audience = parseDateSafely(date, "dd/MM/yyyy") ?: return null
        return Calendar.getInstance().apply {
            time = audience
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }.timeInMillis
    }

    private fun nextUpcomingAudience(record: CaseRecord): Pair<String, String>? {
        val now = System.currentTimeMillis()
        return audienceDateEntries(record)
            .filter { (dateKey, date) ->
                dateKey >= todayKey() && (audienceListingCutoff(date, record) ?: 0L) > now
            }
            .minByOrNull { it.first }
    }

    private fun nextDashboardUpcomingAudience(record: CaseRecord): Pair<String, String>? {
        val now = System.currentTimeMillis()
        return audienceDateEntries(record)
            .filter { (dateKey, date) ->
                dateKey >= todayKey() && (audienceCutoff(date, record) ?: 0L) > now
            }
            .minByOrNull { it.first }
    }

    private fun dashboardAudienceCutoff(record: CaseRecord): Long? =
        audienceDateEntries(record).firstOrNull()?.second?.let { audienceCutoff(it, record) }

    private fun upcomingDate(record: CaseRecord): String =
        nextUpcomingAudience(record)?.second
            ?: ScheduleInfoMatcher.currentHearingDate(
                record.hearingDate,
                caseUpdates[caseKey(record)].orEmpty()
                    .filterNot(::isDeliberationUpdate)
                    .map { it.date }
            )
            ?: languageText("Sans Date", "بدون تاريخ")

    private fun showAudiencePreview(record: CaseRecord, title: String, arabicTitle: String, time: String, arabicTime: String) {
        val details = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(20), dp(8), dp(20), 0)
            addView(label(record.title, 21, ink, true).apply { gravity = Gravity.CENTER })
            addView(caseCardNumber(record, 21), marginParams(0, 8, 0, 0))
            addView(label(displayClientName(record.client), 27, muted, true).apply { gravity = Gravity.CENTER }, marginParams(0, 18, 0, 0))
                addView(label(displayAdverseName(record), 18, ink, true).apply { gravity = Gravity.CENTER }, marginParams(0, 8, 0, 0))
            addView(label(time, 20, gold, true).apply { gravity = Gravity.CENTER }, marginParams(0, 14, 0, 0))
            caseUpdates[caseKey(record)]?.lastOrNull()?.let { update ->
                val reasonRow = LinearLayout(this@MainActivity).apply {
                    gravity = Gravity.CENTER_VERTICAL
                    addView(label("Raison", 16, muted, false), LinearLayout.LayoutParams(0, -2, 1f))
                    addView(label(displayUpdateReason(update.reason), 18, ink, true).apply { gravity = Gravity.CENTER }, LinearLayout.LayoutParams(0, -2, 2f))
                    addView(label(languageText("Raison", "السبب"), 16, muted, false).apply { textDirection = View.TEXT_DIRECTION_RTL; gravity = Gravity.CENTER }, LinearLayout.LayoutParams(0, -2, 1f))
                }
                addView(reasonRow, marginParams(0, 10, 0, 0))
            }
        }
        PopupDialogBuilder(this).setTitle(languageText("Audience", "جلسة")).setView(details).setPositiveButton(languageText("Plus de détails", "مزيد من المعلومات")) { _, _ -> openCaseDetails(record) }.setNegativeButton(languageText("Annuler", "إلغاء"), null).show()
    }

    private fun hearingCard(title: String, arabicTitle: String, time: String, arabicTime: String, location: String, arabicLocation: String, accent: Int): View = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(16), dp(15), dp(12), dp(15))
        applyCardBackground("clients_case", popupGreen)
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
        background = roundedSurface(popupGreen)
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
        fun halfAccessButton(text: String, action: () -> Unit): Button =
            actionButton(text, action).apply {
                tag = "theme_asset:button_half_access_rapide"
                minHeight = dp(52)
                maxLines = 2
                setPadding(dp(6), dp(4), dp(6), dp(4))
            }

        val quickRecoursButton = actionButton(languageText("+ Appel ou recours", "+ استئناف أو طعن")) {
            showRecoursProcedureTypeDialog()
        }.apply {
            tag = "theme_asset:button_dashboard"
            minHeight = dp(56)
        }
        addView(LinearLayout(this@MainActivity).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(halfAccessButton(languageText("+ Nouveau dossier", "+ ملف جديد")) { showNewCaseDialog() }, LinearLayout.LayoutParams(0, dp(52), 1f))
            addView(halfAccessButton(languageText("+ Nouvelle plainte", "+ شكوى جديدة")) { showAddComplaintDialog() }, marginWeightParams(10, 1f))
        }, marginParams(0, 0, 0, 8))
        addView(quickRecoursButton, LinearLayout.LayoutParams(-1, dp(56)).apply { setMargins(0, 0, 0, dp(8)) })
        val expandButtons = LinearLayout(this@MainActivity).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(halfAccessButton(languageText("Calendrier", "الجدول")) { showCalendarPage() }, LinearLayout.LayoutParams(0, dp(52), 1f))
            addView(halfAccessButton(languageText("Clients", "زبائن")) { showClientsPage() }, marginWeightParams(10, 1f))
        }
        val lowerButtons = LinearLayout(this@MainActivity).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(halfAccessButton(languageText("Lois", "قوانين")) { showLawsPage() }, LinearLayout.LayoutParams(0, dp(52), 1f))
            addView(halfAccessButton(languageText("Emploi De Temp", "استعمال الزمن")) { showUpdatesPage() }, marginWeightParams(10, 1f))
        }
        val extraButtons = LinearLayout(this@MainActivity).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
            addView(expandButtons, marginParams(0, 0, 0, 10))
            addView(lowerButtons, marginParams(0, 10, 0, 0))
        }
        addView(extraButtons, marginParams(0, 0, 0, 10))
        val arrow = ImageButton(this@MainActivity).apply {
            contentDescription = languageText("Afficher plus de raccourcis", "إظهار المزيد")
            val icon = iconAsset("arrow_down", currentPage)
            if (icon != null) setImageDrawable(icon) else {
                setImageResource(android.R.drawable.arrow_down_float)
                setColorFilter(if (maktabiDarkMode) gold else bottomGreen)
            }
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

    private fun showRecoursProcedureTypeDialog() {
        val options = arrayOf(
            languageText("Appel", "استئناف"),
            languageText("Recours", "طعن")
        )
        val dialog = PopupDialogBuilder(this)
            .setTitle(languageText("1/4 · Choisir la procédure", "1/4 · اختر نوع الإجراء"))
            .setItems(options) { _, index ->
                showRecoursProcedureModeDialog(isAppeal = index == 0)
            }
            .setNegativeButton(languageText("Annuler", "إلغاء"), null)
            .create()
        dialog.setOnShowListener { styleTheme2Dialog(dialog) }
        dialog.show()
    }

    private fun showRecoursProcedureModeDialog(isAppeal: Boolean) {
        val options = if (isAppeal) {
            arrayOf(
                languageText("Créer un nouvel appel", "إضافة استئناف جديد"),
                languageText("Appel dans un dossier existant", "إضافة استئناف في قضية")
            )
        } else {
            arrayOf(
                languageText("Créer un nouveau recours", "إضافة طعن جديد"),
                languageText("Recours dans un dossier existant", "إضافة طعن في قضية")
            )
        }
        val dialog = PopupDialogBuilder(this)
            .setTitle(languageText("2/4 · Choisir le mode", "2/4 · اختر طريقة الإضافة"))
            .setItems(options) { _, index ->
                if (index == 0) showNewRecoursBasicsDialog(isAppeal)
                else showRecoursSourceCaseDialog(isAppeal)
            }
            .setNegativeButton(languageText("Retour", "رجوع"), null)
            .create()
        dialog.setOnShowListener {
            styleTheme2Dialog(dialog)
            dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setOnClickListener {
                dialog.dismiss()
                showRecoursProcedureTypeDialog()
            }
        }
        dialog.show()
    }

    private fun showNewRecoursBasicsDialog(
        isAppeal: Boolean,
        caseNumberValue: String = "",
        clientValue: String = "",
        adverseValue: String = "",
        typeValue: String = "مدني",
        sourceCaseKeyValue: String = ""
    ) {
        val caseNumber = styleInput(EditText(this).apply {
            hint = languageText("Numéro du dossier (facultatif)", "رقم الملف (اختياري)")
            setText(caseNumberValue)
            gravity = Gravity.CENTER
        })
        val client = styleInput(AutoCompleteTextView(this).apply {
            hint = languageText("Client", "الموكل")
            setAdapter(ArrayAdapter(this@MainActivity, android.R.layout.simple_dropdown_item_1line, allClientNames().distinct()))
            threshold = 1
            setText(clientValue)
            gravity = Gravity.CENTER
        })
        val adverse = styleInput(EditText(this).apply {
            hint = languageText("Partie adverse", "الخصم")
            setText(adverseValue)
            gravity = Gravity.CENTER
        })
        val attachedSource = caseRecords.firstOrNull { caseKey(it) == sourceCaseKeyValue }
        val typeOptions = caseTypeChoices
        var selectedType = typeOptions.firstOrNull {
            normalizeJurisdiction(displayChoice(it)) ==
                normalizeJurisdiction(displayChoice(attachedSource?.type ?: typeValue))
        } ?: typeOptions.first()
        val sourceSummary = label(
            attachedSource?.let {
                "الملف الأصلي: ${displayCaseNumber(it)} · ${displayChoice(it.jurisdiction)}"
            }.orEmpty(),
            14,
            muted,
            false
        )
        var basicsDialog: AlertDialog? = null
        val originalCaseButton = Button(this).apply {
            text = languageText("Ajouter le dossier de première instance", "أضف ملف المحكمة الأصلي")
            isAllCaps = false
            setOnClickListener {
                basicsDialog?.dismiss()
                showAddOriginalCourtCaseDialog(
                    clientValue = client.text.toString().trim(),
                    adverseValue = adverse.text.toString().trim(),
                    typeValue = selectedType
                ) { added ->
                    showNewRecoursBasicsDialog(
                        isAppeal,
                        caseNumber.text.toString(),
                        client.text.toString().trim().ifBlank { added.client },
                        adverse.text.toString().trim().ifBlank { added.adverse },
                        selectedType,
                        caseKey(added)
                    )
                }
            }
        }
        val form = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(4))
            addView(caseNumber, marginParams(0, 0, 0, 8))
            addView(client, marginParams(0, 0, 0, 8))
            addView(adverse, marginParams(0, 0, 0, 8))
            if (isAppeal) {
                if (attachedSource != null) {
                    addView(sourceSummary, marginParams(0, 0, 0, 6))
                    addView(Button(this@MainActivity).apply {
                        text = languageText("Retirer le dossier original", "إزالة الملف الأصلي")
                        isAllCaps = false
                        setOnClickListener {
                            basicsDialog?.dismiss()
                            showNewRecoursBasicsDialog(
                                isAppeal,
                                caseNumber.text.toString(),
                                client.text.toString(),
                                adverse.text.toString(),
                                selectedType
                            )
                        }
                    }, marginParams(0, 0, 0, 8))
                } else {
                    addView(originalCaseButton, marginParams(0, 0, 0, 8))
                }
            }
        }
        val dialog = PopupDialogBuilder(this)
            .setTitle(
                if (isAppeal) languageText("3/4 · Nouvel appel", "3/4 · استئناف جديد")
                else languageText("3/4 · Nouveau recours", "3/4 · طعن جديد")
            )
            .setView(form)
            .setNegativeButton(languageText("Retour", "رجوع"), null)
            .setPositiveButton(languageText("Suivant", "التالي"), null)
            .create()
        basicsDialog = dialog
        dialog.setOnShowListener {
            styleTheme2Dialog(dialog)
            dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setOnClickListener {
                dialog.dismiss()
                showRecoursProcedureModeDialog(isAppeal)
            }
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val clientName = client.text.toString().trim()
                val adverseName = adverse.text.toString().trim()
                if (clientName.isBlank() || adverseName.isBlank()) {
                    toast(languageText("Renseignez les parties", "أدخل الأطراف"))
                    return@setOnClickListener
                }
                val startDate = SimpleDateFormat("dd/MM/yyyy", Locale.US)
                    .format(Calendar.getInstance().time)
                val source = attachedSource
                val procedureTitle = source?.title?.takeIf(String::isNotBlank) ?: if (isAppeal) {
                    languageText("Appeal", "استئناف")
                } else {
                    languageText("Recours", "طعن")
                }
                val procedureRecord = source?.copy(type = selectedType) ?: CaseRecord(
                    number = caseNumber.text.toString().trim(),
                    year = SimpleDateFormat("yyyy", Locale.US).format(Calendar.getInstance().time),
                    title = procedureTitle,
                    client = clientName,
                    phone = "",
                    adverse = adverseName,
                    lawyer = "",
                    jurisdiction = if (isAppeal) "Tribunal    محكمة" else "Cour    مجلس",
                    type = selectedType,
                    disposed = true,
                    closedScheduleDate = startDate
                )
                dialog.dismiss()
                showRecoursAudienceDialog(
                    record = procedureRecord,
                    allowCustomParties = true,
                    isAppeal = isAppeal,
                    initialSourceCase = source,
                    standaloneProcedure = source == null,
                    allowStandaloneOptions = true,
                    procedureTitle = procedureTitle,
                    wizardBack = {
                        showNewRecoursBasicsDialog(
                            isAppeal,
                            caseNumber.text.toString(),
                            clientName,
                            adverseName,
                            selectedType,
                            sourceCaseKeyValue
                        )
                    }
                )
            }
        }
        dialog.show()
    }

    private fun showAddOriginalCourtCaseDialog(
        clientValue: String,
        adverseValue: String,
        typeValue: String,
        onSaved: (CaseRecord) -> Unit
    ) {
        val number = styleInput(EditText(this).apply {
            hint = languageText("Numéro du dossier original", "رقم الملف الأصلي")
            inputType = InputType.TYPE_CLASS_NUMBER
            gravity = Gravity.CENTER
        })
        val year = styleInput(EditText(this).apply {
            hint = languageText("Année du dossier", "سنة الملف")
            inputType = InputType.TYPE_CLASS_NUMBER
            setText(SimpleDateFormat("yyyy", Locale.US).format(Calendar.getInstance().time))
            gravity = Gravity.CENTER
        })
        val title = styleInput(EditText(this).apply {
            hint = languageText("Titre du dossier", "عنوان الملف الأصلي")
            gravity = Gravity.CENTER
        })
        val client = styleInput(AutoCompleteTextView(this).apply {
            hint = languageText("Client", "الموكل")
            setText(clientValue)
            gravity = Gravity.CENTER
        })
        val adverse = styleInput(EditText(this).apply {
            hint = languageText("Partie adverse", "الخصم")
            setText(adverseValue)
            gravity = Gravity.CENTER
        })
        val phone = styleInput(EditText(this).apply {
            hint = languageText("Téléphone", "الهاتف")
            inputType = InputType.TYPE_CLASS_PHONE
        })
        val lawyer = styleInput(EditText(this).apply { hint = languageText("Avocat", "المحامي") })
        val email = styleInput(EditText(this).apply {
            hint = languageText("E-mail", "البريد الإلكتروني")
            inputType = InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
        })
        val address = styleInput(EditText(this).apply { hint = languageText("Adresse", "العنوان") })
        val daira = styleInput(EditText(this).apply { hint = languageText("Daïra", "الدائرة") })
        val commune = styleInput(EditText(this).apply { hint = languageText("Commune", "البلدية") })
        val article = styleInput(EditText(this).apply { hint = languageText("Article / objet", "المادة / الموضوع") })
        val (clientPositionField, clientPosition) = positionField(false)
        val (adversePositionField, adversePosition) = positionField(false)
        val jurisdictions = listOf(
            "Tribunal    محكمة",
            "Tribunal Administratif    محكمة إدارية",
            "Tribunal criminel de première instance    محكمة الجنايات الابتدائية"
        )
        val selectedType = typeOptionsMatch(typeValue)
        var chosenType = selectedType
        var chosenJurisdiction = jurisdictions.first()
        var chosenWilaya = algeriaWilayas.first()
        val deliberationDate = label(todayDisplay(), 16, ink, false).apply {
            gravity = Gravity.CENTER
            setPadding(dp(10), dp(12), dp(10), dp(12))
            background = roundedSurface(inputGreen)
            setOnClickListener {
                val calendar = Calendar.getInstance().apply {
                    parseDateSafely(text.toString(), "dd/MM/yyyy")?.let { time = it }
                }
                showCourtDatePicker(calendar) { y, m, d ->
                    text = "%02d/%02d/%04d".format(Locale.US, d, m + 1, y)
                }
            }
        }
        val deliberationReason = styleInput(AutoCompleteTextView(this).apply {
            hint = languageText("Motif de la délibération", "سبب المداولة")
            setText("للمداولة")
            threshold = 0
            setAdapter(ArrayAdapter(
                this@MainActivity,
                android.R.layout.simple_dropdown_item_1line,
                caseUpdateReasonChoices.map(::displayChoice)
            ))
        })
        val presentModeId = View.generateViewId()
        val absentModeId = View.generateViewId()
        val judgmentMode = RadioGroup(this).apply {
            orientation = RadioGroup.HORIZONTAL
            gravity = Gravity.CENTER
            addView(RadioButton(this@MainActivity).apply {
                id = presentModeId
                text = languageText("Présentiel", "حضوري")
            }, LinearLayout.LayoutParams(0, -2, 1f))
            addView(RadioButton(this@MainActivity).apply {
                id = absentModeId
                text = languageText("Par défaut", "غيابي")
            }, LinearLayout.LayoutParams(0, -2, 1f))
        }
        val judgmentModeSection = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(label(languageText("Nature du jugement", "طبيعة الحكم"), 15, ink, true))
            addView(judgmentMode)
        }
        fun refreshJudgmentModeVisibility() {
            val testRecord = CaseRecord(
                number = "",
                year = "",
                title = "",
                client = "",
                phone = "",
                adverse = "",
                lawyer = "",
                jurisdiction = chosenJurisdiction,
                type = chosenType
            )
            judgmentModeSection.visibility =
                if (requiresJudgmentMode(testRecord)) View.VISIBLE else View.GONE
        }
        refreshJudgmentModeVisibility()
        val updateDate = styleInput(EditText(this).apply {
            hint = languageText("Date d'une audience antérieure (facultatif)", "تاريخ تحديث سابق (اختياري)")
            isFocusable = false
            setOnClickListener {
                val calendar = Calendar.getInstance()
                showCourtDatePicker(calendar) { y, m, d ->
                    setText("%02d/%02d/%04d".format(Locale.US, d, m + 1, y))
                }
            }
        })
        val updateReason = styleInput(AutoCompleteTextView(this).apply {
            hint = languageText("Motif de l'audience", "سبب الجلسة")
            threshold = 0
            setAdapter(ArrayAdapter(
                this@MainActivity,
                android.R.layout.simple_dropdown_item_1line,
                caseUpdateReasonChoices.map(::displayChoice)
            ))
        })
        val form = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(4))
            addView(number, marginParams(0, 0, 0, 6))
            addView(year, marginParams(0, 0, 0, 6))
            addView(title, marginParams(0, 0, 0, 6))
            addView(client, marginParams(0, 0, 0, 6))
            addView(clientPositionField, marginParams(0, 0, 0, 6))
            addView(adverse, marginParams(0, 0, 0, 6))
            addView(adversePositionField, marginParams(0, 0, 0, 6))
            addView(phone, marginParams(0, 0, 0, 6))
            addView(lawyer, marginParams(0, 0, 0, 6))
            addView(email, marginParams(0, 0, 0, 6))
            addView(address, marginParams(0, 0, 0, 6))
            addView(daira, marginParams(0, 0, 0, 6))
            addView(commune, marginParams(0, 0, 0, 6))
            addView(article, marginParams(0, 0, 0, 6))
            addView(dropdownField("Juridiction", "الجهة", jurisdictions) {
                chosenJurisdiction = jurisdictions[it]
            }, marginParams(0, 0, 0, 6))
            addView(dropdownField("Type", "النوع", caseTypeChoices, chosenType) {
                chosenType = caseTypeChoices[it]
                refreshJudgmentModeVisibility()
            }, marginParams(0, 0, 0, 6))
            addView(dropdownField("Wilaya", "الولاية", algeriaWilayas, chosenWilaya) {
                chosenWilaya = algeriaWilayas[it]
            }, marginParams(0, 0, 0, 6))
            addView(label(languageText("Date de délibération", "تاريخ المداولة"), 15, ink, true), marginParams(0, 4, 0, 0))
            addView(deliberationDate, marginParams(0, 0, 0, 4))
            addView(deliberationReason, marginParams(0, 0, 0, 6))
            addView(judgmentModeSection, marginParams(0, 0, 0, 6))
            addView(label(languageText("Mise à jour antérieure (facultatif)", "تحديث سابق (اختياري)"), 15, ink, true), marginParams(0, 8, 0, 0))
            addView(updateDate, marginParams(0, 0, 0, 6))
            addView(updateReason, marginParams(0, 0, 0, 6))
        }
        val dialog = PopupDialogBuilder(this)
            .setTitle(languageText("Ajouter le dossier de première instance", "أضف ملف المحكمة الأصلي"))
            .setView(ScrollView(this).apply { addView(form) })
            .setNegativeButton(languageText("Annuler", "إلغاء"), null)
            .setPositiveButton(languageText("Enregistrer", "حفظ"), null)
            .create()
        dialog.setOnShowListener {
            styleTheme2Dialog(dialog)
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val caseNo = number.text.toString().trim()
                val caseYear = year.text.toString().trim()
                val caseTitle = title.text.toString().trim()
                val clientName = client.text.toString().trim()
                val adverseName = adverse.text.toString().trim()
                val delibDate = deliberationDate.text.toString().trim()
                if (caseNo.isBlank() || caseYear.isBlank() || caseTitle.isBlank() ||
                    clientName.isBlank() || adverseName.isBlank() ||
                    parseDateSafely(delibDate, "dd/MM/yyyy") == null
                ) {
                    toast(languageText(
                        "Renseignez le numéro, l'année, le titre, les parties et la date de délibération",
                        "أدخل رقم الملف وسنته وعنوانه والأطراف وتاريخ المداولة"
                    ))
                    return@setOnClickListener
                }
                if (judgmentModeSection.visibility == View.VISIBLE &&
                    judgmentMode.checkedRadioButtonId != presentModeId &&
                    judgmentMode.checkedRadioButtonId != absentModeId
                ) {
                    toast(languageText("Choisissez la nature du jugement", "اختر طبيعة الحكم"))
                    return@setOnClickListener
                }
                if (findCaseWithNumber(caseNo, caseYear) != null) {
                    toast(languageText("Ce numéro de dossier existe déjà", "رقم الملف موجود مسبقا"))
                    return@setOnClickListener
                }
                val hearingDate = updateDate.text.toString().trim()
                val hearingReason = updateReason.text.toString().trim()
                if ((hearingDate.isNotBlank() || hearingReason.isNotBlank()) &&
                    (parseDateSafely(hearingDate, "dd/MM/yyyy") == null || hearingReason.isBlank())
                ) {
                    toast(languageText("Complétez la date et le motif de la mise à jour", "أكمل تاريخ وسبب التحديث"))
                    return@setOnClickListener
                }
                val record = CaseRecord(
                    number = caseNo,
                    year = caseYear,
                    title = caseTitle,
                    client = clientName,
                    phone = phone.text.toString().trim(),
                    adverse = adverseName,
                    lawyer = lawyer.text.toString().trim(),
                    jurisdiction = chosenJurisdiction,
                    type = chosenType,
                    disposed = true,
                    clientEmail = email.text.toString().trim(),
                    wilaya = chosenWilaya,
                    daira = daira.text.toString().trim(),
                    commune = commune.text.toString().trim(),
                    address = address.text.toString().trim(),
                    articleText = article.text.toString().trim(),
                    clientPosition = clientPosition.text.toString().trim(),
                    adversePosition = adversePosition.text.toString().trim(),
                    closedScheduleDate = delibDate
                )
                val deliberationStatus = if (judgmentModeSection.visibility == View.VISIBLE) {
                    deliberationStatusForJudgment(judgmentMode.checkedRadioButtonId == absentModeId)
                } else {
                    languageText("Délibération", "مداولة")
                }
                val updates = mutableListOf(
                    CaseUpdate(delibDate, deliberationStatus, deliberationReason.text.toString().trim())
                )
                if (hearingDate.isNotBlank()) {
                    updates.add(CaseUpdate(hearingDate, languageText("Audience", "جلسة"), hearingReason))
                }
                val key = caseKey(record)
                caseRecords.add(record)
                caseUpdates[key] = updates
                saveLocalData()
                refreshCounts()
                dialog.dismiss()
                onSaved(record)
            }
        }
        dialog.show()
    }

    private fun typeOptionsMatch(value: String): String =
        caseTypeChoices.firstOrNull {
            normalizeJurisdiction(displayChoice(it)) == normalizeJurisdiction(displayChoice(value)) ||
                normalizeJurisdiction(it) == normalizeJurisdiction(value)
        } ?: caseTypeChoices.first()

    private fun showRecoursSourceCaseDialog(
        isAppeal: Boolean,
        initialSelection: CaseRecord? = null
    ) {
        val eligibleCases = quickProcedureCaseRecords().filter { record ->
            if (isAppeal) {
                RecoursJurisdictionRules.isAppealSourceJurisdiction(record.jurisdiction)
            } else {
                RecoursJurisdictionRules.isRecoursSourceJurisdiction(record.jurisdiction)
            }
        }
        var selectedCase: CaseRecord? = initialSelection?.takeIf { initial ->
            eligibleCases.any { caseKey(it) == caseKey(initial) }
        }
        fun sourceCaseOption(record: CaseRecord): String {
            val warning = if (isAppeal && requiresJudgmentMode(record) && closedCaseIsAbsentJudgment(record)) {
                " · ${languageText("Opposition required", "استئناف غير ممكن قبل المعارضة")}"
            } else {
                ""
            }
            return "${displayCaseNumber(record)} · ${displayChoice(record.jurisdiction)} · ${displayClientName(record.client)}$warning"
        }
        val options = eligibleCases.map(::sourceCaseOption)
        val form = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(4))
            if (eligibleCases.isEmpty()) {
                addView(bilingualLabel(
                    if (isAppeal) "Aucun dossier admissible à l'appel" else "Aucun dossier admissible au recours",
                    if (isAppeal) "لا توجد ملفات مؤهلة للاستئناف" else "لا توجد ملفات مؤهلة للطعن",
                    15,
                    muted,
                    false
                ))
            } else {
                addView(dropdownField(
                    languageText("Dossier", "الملف"),
                    languageText("Choisir un dossier", "اختر ملفا"),
                    options,
                    selectedCase?.let(::sourceCaseOption)
                ) { selectedCase = eligibleCases.getOrNull(it) })
            }
        }
        val dialog = PopupDialogBuilder(this)
            .setTitle(languageText("3/4 · Choisir le dossier", "3/4 · اختر الملف"))
            .setView(form)
            .setNegativeButton(languageText("Retour", "رجوع"), null)
            .setPositiveButton(languageText("Suivant", "التالي"), null)
            .create()
        dialog.setOnShowListener {
            styleTheme2Dialog(dialog)
            dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setOnClickListener {
                dialog.dismiss()
                showRecoursProcedureModeDialog(isAppeal)
            }
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val target = selectedCase
                if (target == null) {
                    toast(languageText("Aucun dossier sélectionné", "لم يتم اختيار ملف"))
                    return@setOnClickListener
                }
                dialog.dismiss()
                val createProcedure = {
                    showRecoursAudienceDialog(
                        record = target,
                        allowCustomParties = true,
                        isAppeal = isAppeal,
                        initialSourceCase = target,
                        wizardBack = { showRecoursSourceCaseDialog(isAppeal, target) }
                    )
                }
                if (recoursDeadline(target)?.let { it <= System.currentTimeMillis() } == true) {
                    val expiredDialog = PopupDialogBuilder(this@MainActivity)
                        .setTitle(languageText("Deadline expired", "انتهى الأجل"))
                        .setMessage(languageText(
                            "The deadline has expired. Do you still want to record this ${if (isAppeal) "appeal" else "recours"}?",
                            "انتهى الأجل. هل تريد تسجيل ${if (isAppeal) "هذا الاستئناف" else "هذا الطعن"} رغم ذلك؟"
                        ))
                        .setNegativeButton(languageText("Annuler", "إلغاء"), null)
                        .setPositiveButton(languageText("Continuer", "متابعة")) { _, _ -> createProcedure() }
                        .create()
                    expiredDialog.setOnShowListener { styleTheme2Dialog(expiredDialog) }
                    expiredDialog.show()
                } else {
                    createProcedure()
                }
            }
        }
        dialog.show()
    }

    private fun openDigitalPlatform() {
        val intent = Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://tadjrib.mjustice.dz/login.php"))
        runCatching { startActivity(Intent.createChooser(intent, languageText("Choisir un navigateur", "اختر المتصفح"))) }
            .onFailure { toast(languageText("Aucun navigateur disponible", "لا يوجد متصفح متاح")) }
    }

    private fun homeFrenchDate(): String =
        SimpleDateFormat("EEEE, dd MMMM yyyy", Locale.FRENCH)
            .format(Calendar.getInstance().time)
            .uppercase(Locale.FRENCH)

    private fun homeArabicDate(): String {
        val calendar = Calendar.getInstance()
        val arabicDays = arrayOf("", "الأحد", "الاثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت")
        val arabicMonths = arrayOf(
            "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
            "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
        )
        val day = calendar.get(Calendar.DAY_OF_MONTH)
        val month = arabicMonths[calendar.get(Calendar.MONTH)]
        val year = calendar.get(Calendar.YEAR)
        return "${arabicDays[calendar.get(Calendar.DAY_OF_WEEK)]}، $day $month $year"
    }

    private fun showCalendarPage(addToHistory: Boolean = true) {
        if (addToHistory && currentPage != "calendar") pageHistory.add(currentPage)
        currentPage = "calendar"
        val content = pageContent("Calendrier", "التقويم")
        val dayCases = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val selectedDate = Calendar.getInstance()
        val shownMonth = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val monthTitle = TextView(this).apply {
            gravity = Gravity.CENTER
            textSize = 18f
            setTextColor(ink)
        }
        val dateGrid = GridLayout(this).apply {
            columnCount = 7
            rowCount = 7
            useDefaultMargins = false
        }
        var drawCalendarMonth: () -> Unit = {}
        val calendarHeader = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = if (maktabiDarkMode) {
                roundedSurface(darkModeCalendarHeaderColor)
            } else {
                getDrawable(R.drawable.calendar_header_background)
            }
            val previous = TextView(this@MainActivity).apply {
                text = "‹"
                gravity = Gravity.CENTER
                textSize = 32f
                setTextColor(ink)
                contentDescription = languageText("Mois précédent", "الشهر السابق")
                setOnClickListener { shownMonth.add(Calendar.MONTH, -1); drawCalendarMonth() }
            }
            val next = TextView(this@MainActivity).apply {
                text = "›"
                gravity = Gravity.CENTER
                textSize = 32f
                setTextColor(ink)
                contentDescription = languageText("Mois suivant", "الشهر التالي")
                setOnClickListener { shownMonth.add(Calendar.MONTH, 1); drawCalendarMonth() }
            }
            addView(previous, LinearLayout.LayoutParams(dp(44), dp(48)))
            addView(monthTitle, LinearLayout.LayoutParams(0, -1, 1f))
            addView(next, LinearLayout.LayoutParams(dp(44), dp(48)))
        }
        val calendarPanelContent = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, 0, 0, dp(12))
            addView(calendarHeader, LinearLayout.LayoutParams(-1, dp(88)))
            addView(dateGrid, LinearLayout.LayoutParams(-1, dp(36)).apply {
                setMargins(dp(14), dp(12), dp(14), 0)
            })
        }
        val calendarPanel = FrameLayout(this).apply {
            addView(calendarPanelContent, FrameLayout.LayoutParams(-1, -2))
            background = roundedSurface(Color.WHITE)
            clipToOutline = true
            outlineProvider = object : android.view.ViewOutlineProvider() {
                override fun getOutline(view: View, outline: android.graphics.Outline) {
                    outline.setRoundRect(0, 0, view.width, view.height, dp(14).toFloat())
                }
            }
        }
        drawCalendarMonth = {
            monthTitle.text = languageText(
                SimpleDateFormat("MMMM yyyy", Locale.FRENCH).format(shownMonth.time).replaceFirstChar { it.titlecase(Locale.FRENCH) },
                "${arrayOf("يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو", "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر")[shownMonth.get(Calendar.MONTH)]} ${shownMonth.get(Calendar.YEAR)}"
            )
            dateGrid.removeAllViews()
            val weekDays = arrayOf(
                languageText("Lun", "اثن"), languageText("Mar", "ثلا"), languageText("Mer", "أرب"),
                languageText("Jeu", "خمي"), languageText("Ven", "جمع"), languageText("Sam", "سبت"),
                languageText("Dim", "أحد")
            )
            weekDays.forEachIndexed { column, dayName ->
                dateGrid.addView(TextView(this).apply {
                    text = dayName
                    gravity = Gravity.CENTER
                    textSize = 12f
                    setTextColor(muted)
                    maxLines = 1
                }, GridLayout.LayoutParams(GridLayout.spec(0), GridLayout.spec(column, 1f)).apply {
                    width = 0
                    height = dp(36)
                })
            }
            val firstDay = shownMonth.clone() as Calendar
            val leadingDays = (firstDay.get(Calendar.DAY_OF_WEEK) + 5) % 7
            firstDay.add(Calendar.DAY_OF_MONTH, -leadingDays)
            val daysInMonth = shownMonth.getActualMaximum(Calendar.DAY_OF_MONTH)
            val visibleWeeks = ((leadingDays + daysInMonth + 6) / 7).coerceIn(4, 6)
            dateGrid.rowCount = visibleWeeks + 1
            dateGrid.layoutParams = (dateGrid.layoutParams as? LinearLayout.LayoutParams)?.apply {
                height = dp(36 + visibleWeeks * 43)
            } ?: LinearLayout.LayoutParams(-1, dp(36 + visibleWeeks * 43)).apply {
                setMargins(dp(14), dp(12), dp(14), 0)
            }
            repeat(visibleWeeks * 7) { index ->
                val date = firstDay.clone() as Calendar
                date.add(Calendar.DAY_OF_MONTH, index)
                val sameMonth = date.get(Calendar.MONTH) == shownMonth.get(Calendar.MONTH)
                val selected = date.get(Calendar.YEAR) == selectedDate.get(Calendar.YEAR) &&
                    date.get(Calendar.DAY_OF_YEAR) == selectedDate.get(Calendar.DAY_OF_YEAR)
                val dayView = TextView(this).apply {
                    text = date.get(Calendar.DAY_OF_MONTH).toString()
                    gravity = Gravity.CENTER
                    textSize = 15f
                    setTextColor(
                        when {
                            selected -> if (maktabiDarkMode) paper else Color.WHITE
                            sameMonth -> ink
                            else -> muted
                        }
                    )
                    background = if (!selected) {
                        null
                    } else if (maktabiDarkMode) {
                        android.graphics.drawable.GradientDrawable().apply {
                            shape = android.graphics.drawable.GradientDrawable.OVAL
                            setColor(darkModeCalendarSelectedDayColor)
                        }
                    } else {
                        getDrawable(R.drawable.calendar_selected_day)?.mutate()
                    }
                    contentDescription = SimpleDateFormat("dd/MM/yyyy", Locale.US).format(date.time)
                    setOnClickListener {
                        selectedDate.timeInMillis = date.timeInMillis
                        shownMonth.set(Calendar.YEAR, date.get(Calendar.YEAR))
                        shownMonth.set(Calendar.MONTH, date.get(Calendar.MONTH))
                        renderCalendarCases(dayCases, SimpleDateFormat("yyyy-MM-dd", Locale.US).format(date.time))
                        drawCalendarMonth()
                    }
                }
                dateGrid.addView(dayView, GridLayout.LayoutParams(
                    GridLayout.spec(index / 7 + 1),
                    GridLayout.spec(index % 7, 1f)
                ).apply {
                    width = 0
                    height = dp(43)
                })
            }
        }
        drawCalendarMonth()
        content.addView(calendarPanel, LinearLayout.LayoutParams(-1, -2))
        content.addView(bilingualLabel("Dossiers de la date sélectionnée", "ملفات التاريخ المحدد", 18, ink, true), marginParams(0, 12, 0, 8))
        content.addView(dayCases)
        renderCalendarCases(dayCases, todayKey())
        setContentView(pageWithHeader(ScrollView(this).apply { addView(content) }))
    }

    private fun renderCalendarCases(container: LinearLayout, dateKey: String) {
        container.removeAllViews()
        val records = caseRecords.filter { agendaDate(it) == dateKey }
        val appealAudiences = recoursAudiences.filter {
            !it.archived && !it.awaitingSchedule && audienceDateKey(it.hearingDate) == dateKey
        }
        if (records.isEmpty() && appealAudiences.isEmpty()) {
            container.addView(bilingualLabel("Aucune audience ce jour", "لا توجد جلسة في هذا اليوم", 15, muted, false))
        } else {
            records.forEach { record -> container.addView(calendarCaseRow(record), marginParams(0, 0, 0, 8)) }
            appealAudiences.forEach { audience ->
                container.addView(recoursAudienceCalendarRow(audience), marginParams(0, 0, 0, 8))
            }
        }
    }

    private fun recoursAudienceCalendarRow(audience: RecoursAudience): View = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(14), dp(10), dp(14), dp(10))
        applyCardBackground("current_case", Color.WHITE)
        addView(label(
            "${audience.hearingDate} · ${audience.caseNumber.ifBlank { languageText("Numéro à définir", "رقم القضية غير محدد") }}",
            16,
            gold,
            true
        ).apply { gravity = Gravity.CENTER })
        addView(label(displayChoice(audience.jurisdiction), 16, ink, true).apply { gravity = Gravity.CENTER }, marginParams(0, 4, 0, 0))
        addView(label(displayClientName(audience.client), 16, ink, true).apply { gravity = Gravity.CENTER }, marginParams(0, 4, 0, 0))
        addView(label(audience.title, 15, ink, false).apply { gravity = Gravity.CENTER }, marginParams(0, 4, 0, 0))
        setOnClickListener { showRecoursAudienceDetailsDialog(audience) }
    }

    private fun calendarCaseRow(record: CaseRecord): View = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(14), dp(10), dp(14), dp(10))
        applyCardBackground("current_case", Color.WHITE)
        val updates = caseUpdates[caseKey(record)].orEmpty()
        val hearingDate = audienceDateEntries(record).firstOrNull()?.second ?: "Date"
        addView(label("$hearingDate · ${record.number}/${record.year.trim().takeLast(2)}", 16, gold, true).apply { gravity = Gravity.CENTER })
        if (record.indexNumber.isNotBlank()) {
            addView(label(indexCardNumber(record.indexNumber, record.indexYear, record.year), 13, muted, false).apply { gravity = Gravity.CENTER }, marginParams(0, 3, 0, 0))
        }
        addView(label(displayClientName(record.client), 16, ink, true).apply { gravity = Gravity.CENTER }, marginParams(0, 4, 0, 0))
        addView(label(record.title, 15, ink, false).apply { gravity = Gravity.CENTER }, marginParams(0, 4, 0, 0))
        if (record.disposed) updates.lastOrNull(::isDeliberationUpdate)?.let { deliberation ->
            addView(label(languageText("Délibération: ${deliberation.reason}", "مداولة: ${deliberation.reason}"), 15, ink, true).apply { gravity = Gravity.CENTER }, marginParams(0, 4, 0, 0))
            addView(label(deliberation.date, 14, muted, false).apply { gravity = Gravity.CENTER }, marginParams(0, 2, 0, 0))
        }
        setOnClickListener { openCaseDetails(record) }
    }

    private fun bottomNavigation(): View = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER
        setPadding(dp(8), dp(8), dp(8), dp(10))
        background = roundedSurface(bottomGreen)
        addView(navButton(languageText("Accueil", "الرئيسية"), true), LinearLayout.LayoutParams(0, dp(58), 1f))
        addView(navButton(languageText("Dossiers", "الملفات"), false).apply { setOnClickListener { openDossiersPage() } }, LinearLayout.LayoutParams(0, dp(58), 1f))
        addView(navButton(languageText("Calendrier", "الجدول"), false).apply { setOnClickListener { showCalendarPage() } }, LinearLayout.LayoutParams(0, dp(58), 1f))
        addView(navButton(languageText("Plus", "المزيد"), false), LinearLayout.LayoutParams(0, dp(58), 1f))
    }

    private fun navButton(text: String, selected: Boolean): Button = Button(this).apply {
        this.text = text
        textSize = 11f
        setTextColor(ink)
        isAllCaps = false
        setBackgroundColor(Color.TRANSPARENT)
        setOnClickListener { if (!selected) toast("$text page is next") }
    }

    private fun actionButton(text: String, action: () -> Unit): Button = Button(this).apply {
        this.text = text
        textSize = 13f
        isAllCaps = false
        setTextColor(ink)
        val assetName = when {
            text.contains("Annuler", true) || text.contains("إلغاء") -> "button_red_cancel"
            text.contains("Supprimer", true) || text.contains("حذف") -> "button_red_delete"
            text == "+" -> "+_button_modifier_emploi_de_temp_page"
            text == "-" -> "-_button_modifier_emploi_de_temp_page"
            else -> null
        }
        backgroundTintList = null
        val role = actionButtonRole(text)
        background = actionButtonBackground(role, currentPage)
            ?: assetName?.let { exactThemeAsset(it) }
            ?: roundedSurface(if (maktabiDarkMode) darkModeButtonGreen else bottomGreen)
        elevation = dp(2).toFloat()
        setOnClickListener {
            if (isUserLoggedIn() &&
                !hasFullAccess &&
                currentPage == "dashboard" &&
                activationAllowedActions[this] != true
            ) {
                showActivationRequiredDialog()
            } else {
                action()
            }
        }
    }

    private fun greenImageButton(text: String, action: () -> Unit): View = FrameLayout(this).apply {
        addView(ImageView(this@MainActivity).apply {
            setImageDrawable(exactThemeAsset("button_mise_a_jour"))
            scaleType = ImageView.ScaleType.FIT_XY
        }, FrameLayout.LayoutParams(-1, -1))
        addView(TextView(this@MainActivity).apply {
            this.text = text
            textSize = 13f
            gravity = Gravity.CENTER
            setTextColor(ink)
        }, FrameLayout.LayoutParams(-1, -1))
        elevation = dp(2).toFloat()
        setOnClickListener { action() }
    }

    private fun greenUpdateButton(action: () -> Unit): View =
        greenImageButton(languageText("Mise à jour", "تحديث"), action)

    private fun pastAudienceButton(record: CaseRecord): View =
        greenUpdateButton { openCaseDetails(record) }

    private fun styleTheme2Dialog(dialog: AlertDialog) {
        if (dialog is DatePickerDialog || dialog is TimePickerDialog) {
            styleDateTimePickerDialog(dialog)
            return
        }
        val pageHint = currentPage.ifBlank { "default" }
        prepareDialogWindow(dialog, pageHint)
        centerDialogTitle(dialog)
        dialog.window?.decorView?.layoutDirection = if (currentLanguage() == LANG_AR) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
        listOf(AlertDialog.BUTTON_POSITIVE, AlertDialog.BUTTON_NEGATIVE, AlertDialog.BUTTON_NEUTRAL).forEach { buttonType ->
            dialog.getButton(buttonType)?.apply {
                gravity = Gravity.CENTER
                textAlignment = View.TEXT_ALIGNMENT_CENTER
                setPadding(dp(12), dp(8), dp(12), dp(8))
                setTextColor(ink)
            }
        }
        fun style(view: View) {
            if (view is DatePicker || view is TimePicker) return
            when (view) {
                is EditText -> {
                    view.setTextColor(ink)
                    view.setHintTextColor(ink)
                    view.gravity = Gravity.CENTER
                    view.background = themeAsset("input", pageHint) ?: roundedSurface(inputGreen)
                }
                is Button -> {
                    val buttonText = view.text?.toString().orEmpty()
                    val role = actionButtonRole(buttonText)
                    val legacyAsset = when (role) {
                        "cancel" -> "button_red_cancel"
                        "delete" -> "button_red_delete"
                        "schedule_add" -> "+_button_modifier_emploi_de_temp_page"
                        "schedule_remove" -> "-_button_modifier_emploi_de_temp_page"
                        else -> null
                    }
                    view.backgroundTintList = null
                    view.background = actionButtonBackground(role, pageHint)
                        ?: themeAsset("button", pageHint)
                        ?: roundedSurface(if (maktabiDarkMode) darkModeButtonGreen else bottomGreen)
                    view.setTextColor(ink)
                    view.gravity = Gravity.CENTER
                    view.textAlignment = View.TEXT_ALIGNMENT_CENTER
                }
                is ImageButton -> view.background = themeAsset("icon_button", pageHint) ?: roundedSurface(bottomGreen)
                is TextView -> {
                    val isGold = view.currentTextColor == gold
                    view.setTextColor(if (isGold) gold else Color.BLACK)
                    view.gravity = Gravity.CENTER
                }
            }
            if (view is android.view.ViewGroup) {
                if (view is LinearLayout) {
                    view.gravity = (view.gravity and Gravity.VERTICAL_GRAVITY_MASK) or Gravity.CENTER_HORIZONTAL
                }
                for (index in 0 until view.childCount) style(view.getChildAt(index))
            }
        }
        dialog.window?.decorView?.let {
            style(it)
            applyAssetFont(it)
            applyTheme3TextColors(it)
        }
    }

    private fun styleDateTimePickerDialog(dialog: AlertDialog) {
        val displayMetrics = resources.displayMetrics
        val popupWidth = minOf(dp(360), displayMetrics.widthPixels - dp(32))
        val popupHeight = minOf(dp(560), displayMetrics.heightPixels - dp(64))
        dialog.window?.apply {
            setBackgroundDrawable(roundedPopupSurface(popupGreen))
            setGravity(Gravity.CENTER)
            setLayout(popupWidth, popupHeight)
            decorView.layoutDirection = if (currentLanguage() == LANG_AR) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
        }
        if (dialog is DatePickerDialog) {
            val datePicker = dialog.datePicker
            datePicker.setBackgroundResource(R.drawable.calendar_background)
            datePicker.getChildAt(0)?.setBackgroundColor(Color.TRANSPARENT)
            val headerId = resources.getIdentifier("date_picker_header", "id", "android")
            val header = datePicker.findViewById<View>(headerId)
            val headerHeight = dp(96)
            header?.apply {
                setBackgroundResource(R.drawable.calendar_header_background)
                layoutParams = layoutParams.apply { height = headerHeight }
            }
            datePicker.post {
                header?.let {
                    val headerBackground = View(this@MainActivity).apply {
                        setBackgroundResource(R.drawable.calendar_header_background)
                        isClickable = false
                        isFocusable = false
                    }
                    datePicker.addView(
                        headerBackground,
                        0,
                        FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            headerHeight,
                            Gravity.TOP
                        )
                    )
                }
                val year = datePicker.year
                val month = datePicker.month
                val day = datePicker.dayOfMonth
                val otherMonth = Calendar.getInstance().apply {
                    clear()
                    set(year, month, 1)
                    add(Calendar.MONTH, 1)
                    set(Calendar.DAY_OF_MONTH, minOf(day, getActualMaximum(Calendar.DAY_OF_MONTH)))
                }
                datePicker.updateDate(
                    otherMonth.get(Calendar.YEAR),
                    otherMonth.get(Calendar.MONTH),
                    otherMonth.get(Calendar.DAY_OF_MONTH)
                )
                datePicker.updateDate(year, month, day)
            }
            styleCalendarPickerActions(dialog)
        } else if (dialog is TimePickerDialog) {
            styleClockPicker(dialog)
        }
        centerDialogTitle(dialog)
    }

    private fun styleClockPicker(dialog: TimePickerDialog) {
        val pickerId = resources.getIdentifier("timePicker", "id", "android")
        val picker = dialog.findViewById<TimePicker>(pickerId) ?: return
        picker.setBackgroundResource(R.drawable.clock_background)
        val headerId = resources.getIdentifier("time_header", "id", "android")
        picker.findViewById<View>(headerId)?.apply {
            setBackgroundResource(R.drawable.clock_header_background)
            layoutParams = layoutParams.apply { height = dp(96) }
        }
        listOf("hours", "minutes").forEach { name ->
            val id = resources.getIdentifier(name, "id", "android")
            picker.findViewById<TextView>(id)?.apply {
                background = clockSelectedTimeBackground()
                setTextColor(ink)
                gravity = Gravity.CENTER
                minWidth = dp(52)
                minHeight = dp(52)
                setPadding(dp(3), dp(2), dp(3), dp(2))
            }
        }
        dialog.getButton(AlertDialog.BUTTON_POSITIVE)?.text = languageText("OK", "موافق")
        dialog.getButton(AlertDialog.BUTTON_NEGATIVE)?.text = languageText("Annuler", "إلغاء")
        styleDateTimePickerActions(
            dialog,
            R.drawable.clock_confirm_button_background,
            R.drawable.clock_cancel_button_background,
            R.drawable.clock_background
        )
    }

    private fun clockSelectedTimeBackground(): android.graphics.drawable.StateListDrawable =
        android.graphics.drawable.StateListDrawable().apply {
            val selectedStates = listOf(
                intArrayOf(android.R.attr.state_selected),
                intArrayOf(android.R.attr.state_activated),
                intArrayOf(android.R.attr.state_focused),
                intArrayOf(android.R.attr.state_pressed)
            )
            selectedStates.forEach { state ->
                addState(
                    state,
                    resources.getDrawable(R.drawable.clock_selected_time, theme).mutate()
                )
            }
            addState(intArrayOf(), android.graphics.drawable.ColorDrawable(Color.TRANSPARENT))
        }

    private fun styleCalendarPickerActions(dialog: AlertDialog) {
        styleDateTimePickerActions(
            dialog,
            R.drawable.calendar_confirm_button_background,
            R.drawable.calendar_cancel_button_background,
            R.drawable.calendar_background
        )
    }

    private fun styleDateTimePickerActions(
        dialog: AlertDialog,
        confirmBackground: Int,
        cancelBackground: Int,
        panelBackground: Int
    ) {
        val panelId = resources.getIdentifier("buttonPanel", "id", "android")
        val panel = dialog.findViewById<ViewGroup>(panelId) ?: return
        panel.setBackgroundResource(panelBackground)
        val row = (0 until panel.childCount)
            .mapNotNull { panel.getChildAt(it) as? LinearLayout }
            .firstOrNull() ?: return
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER
        row.setBackgroundColor(Color.TRANSPARENT)
        for (index in 0 until row.childCount) {
            val child = row.getChildAt(index)
            if (child !is Button) child.visibility = View.GONE
        }
        listOf(AlertDialog.BUTTON_NEGATIVE, AlertDialog.BUTTON_POSITIVE).forEach { buttonType ->
            dialog.getButton(buttonType)?.apply {
                backgroundTintList = null
                setBackgroundResource(
                    if (buttonType == AlertDialog.BUTTON_NEGATIVE) {
                        cancelBackground
                    } else {
                        confirmBackground
                    }
                )
                setTextColor(Color.WHITE)
                gravity = Gravity.CENTER
                textAlignment = View.TEXT_ALIGNMENT_CENTER
                minWidth = 0
                setPadding(dp(8), dp(6), dp(8), dp(6))
                (layoutParams as? LinearLayout.LayoutParams)?.let { params ->
                    params.width = dp(104)
                    params.height = dp(48)
                    params.weight = 0f
                    params.gravity = Gravity.CENTER_VERTICAL
                    params.setMargins(dp(6), dp(6), dp(6), dp(6))
                    layoutParams = params
                }
            }
        }
    }

    private fun centerDialogTitle(dialog: AlertDialog) {
        dialog.findViewById<TextView>(resources.getIdentifier("alertTitle", "id", "android"))?.apply {
            gravity = Gravity.CENTER
            textAlignment = View.TEXT_ALIGNMENT_CENTER
            setTextColor(ink)
        }
    }

    private inner class PopupDialogBuilder(context: Context) : AlertDialog.Builder(context) {
        override fun create(): AlertDialog = super.create().also { prepareDialogWindow(it) }

        override fun show(): AlertDialog = super.show().also {
            prepareDialogWindow(it)
            centerDialogTitle(it)
        }
    }

    private fun roundedPopupSurface(color: Int): Drawable = android.graphics.drawable.GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(14).toFloat()
    }

    private fun prepareDialogWindow(dialog: AlertDialog, pageHint: String = currentPage.ifBlank { "default" }) {
        dialog.window?.apply {
            setWindowAnimations(R.style.MaktabiDialogWindowAnimation)
            setBackgroundDrawable(themeAsset("popup", pageHint) ?: roundedPopupSurface(menuGreen))
            decorView.apply {
                outlineProvider = object : android.view.ViewOutlineProvider() {
                    override fun getOutline(view: View, outline: android.graphics.Outline) {
                        outline.setRoundRect(0, 0, view.width, view.height, dp(14).toFloat())
                    }
                }
                clipToOutline = true
                addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> centerDialogTitle(dialog) }
            }
        }
    }

    private fun centerDialogAction(dialog: AlertDialog, buttonType: Int, red: Boolean = false) {
        val button = dialog.getButton(buttonType) ?: return
        val panel = button.parent as? ViewGroup ?: return
        if (panel is LinearLayout) panel.gravity = Gravity.CENTER
        for (index in 0 until panel.childCount) {
            val sibling = panel.getChildAt(index)
            if (sibling !== button) sibling.visibility = View.GONE
        }
        button.layoutParams = (button.layoutParams as? LinearLayout.LayoutParams
            ?: LinearLayout.LayoutParams(-2, -2)).apply {
            width = dp(176)
            height = dp(48)
            gravity = Gravity.CENTER
        }
        button.gravity = Gravity.CENTER
        button.textAlignment = View.TEXT_ALIGNMENT_CENTER
        button.setPadding(dp(12), dp(8), dp(12), dp(8))
        button.setTextColor(ink)
        button.background = if (red) {
            themeAsset("button_red_cancel", "settings") ?: roundedSurface(Color.rgb(183, 55, 55))
        }
        else themeAsset("button", "settings") ?: roundedSurface(bottomGreen)
    }

    private fun centerDialogActions(dialog: AlertDialog, firstButtonType: Int, secondButtonType: Int) {
        val first = dialog.getButton(firstButtonType) ?: return
        val second = dialog.getButton(secondButtonType) ?: return
        val panel = first.parent as? ViewGroup ?: return
        if (panel is LinearLayout) {
            panel.orientation = LinearLayout.HORIZONTAL
            panel.gravity = Gravity.CENTER
        }
        listOf(first, second).forEach { button ->
            button.visibility = View.VISIBLE
            button.layoutParams = (button.layoutParams as? LinearLayout.LayoutParams
                ?: LinearLayout.LayoutParams(0, -2)).apply {
                width = dp(148)
                height = dp(48)
                weight = 0f
                gravity = Gravity.CENTER
                setMargins(dp(4), 0, dp(4), 0)
            }
            button.gravity = Gravity.CENTER
            button.textAlignment = View.TEXT_ALIGNMENT_CENTER
            button.isAllCaps = false
            button.setPadding(dp(8), dp(8), dp(8), dp(8))
            button.setTextColor(ink)
        }
        first.background = exactThemeAsset("button_red_cancel")
            ?: themeAsset("button_red_cancel", "settings")
            ?: roundedSurface(Color.rgb(183, 55, 55))
        second.background = themeAsset("button", "settings") ?: roundedSurface(bottomGreen)
        panel.requestLayout()
    }

    private fun styleScheduleDatePicker(dialog: DatePickerDialog) {
        dialog.setOnShowListener {
            styleDateTimePickerDialog(dialog)
            dialog.getButton(AlertDialog.BUTTON_POSITIVE)?.text = languageText("OK", "موافق")
            dialog.getButton(AlertDialog.BUTTON_NEGATIVE)?.text = languageText("Annuler", "إلغاء")
        }
    }

    private fun wizardActionButton(text: String): Button = Button(this).apply {
        this.text = text
        isAllCaps = false
        minWidth = 0
        maxLines = 1
        textSize = 12f
        gravity = Gravity.CENTER
        textAlignment = View.TEXT_ALIGNMENT_CENTER
        setPadding(dp(2), dp(6), dp(2), dp(6))
        addTactilePressAnimation()
    }

    private fun wizardActionRow(buttons: List<Button>): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        layoutDirection = View.LAYOUT_DIRECTION_LTR
        gravity = Gravity.CENTER
        setPadding(dp(8), dp(4), dp(8), dp(4))
        buttons.forEach { button ->
            addView(button, LinearLayout.LayoutParams(0, dp(48), 1f).apply {
                setMargins(dp(2), 0, dp(2), 0)
            })
        }
    }

    private fun centeredDialogActionRow(buttons: List<Button>, buttonWidth: Int = 176): LinearLayout =
        LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutDirection = View.LAYOUT_DIRECTION_LTR
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(4), dp(8), dp(4))
            buttons.forEach { button ->
                addView(button, LinearLayout.LayoutParams(dp(buttonWidth), dp(48)).apply {
                    setMargins(dp(4), 0, dp(4), 0)
                })
            }
        }

    private fun wizardDialogContent(view: View, actionRow: View): LinearLayout {
        (view.parent as? ViewGroup)?.removeView(view)
        val heightDp = (resources.displayMetrics.heightPixels / resources.displayMetrics.density).toInt()
        val scrollHeight = (heightDp * 0.52f).toInt().coerceIn(240, 420)
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(ScrollView(this@MainActivity).apply { addView(view) }, LinearLayout.LayoutParams(-1, dp(scrollHeight)))
            addView(actionRow, LinearLayout.LayoutParams(-1, dp(56)))
        }
    }

    private fun showTheme2Dialog(dialog: AlertDialog): AlertDialog {
        prepareDialogWindow(dialog)
        dialog.setOnShowListener { styleTheme2Dialog(dialog) }
        dialog.show()
        return dialog
    }

    private fun showDarkMenuDialog(dialog: AlertDialog): AlertDialog {
        prepareDialogWindow(dialog)
        dialog.setOnShowListener {
            styleTheme2Dialog(dialog)
            dialog.window?.setBackgroundDrawable(themeAsset("popup", currentPage) ?: roundedPopupSurface(menuGreen))
        }
        dialog.show()
        return dialog
    }

    private fun actionButtonRole(text: String): String? {
        val normalized = text.trim().lowercase(Locale.ROOT)
        return when {
            normalized == "+" || normalized.startsWith("+ ") -> "schedule_add"
            normalized == "-" || normalized.startsWith("- ") -> "schedule_remove"
            normalized.startsWith("next") || normalized.contains("suivant") ||
                normalized.contains("continuer") || normalized.contains("التالي") || normalized.contains("متابعة") -> "next"
            normalized.contains("previous") || normalized.contains("précédent") || normalized.contains("precedent") ||
                normalized.contains("retour") || normalized.contains("back") || normalized.contains("السابق") || normalized.contains("رجوع") -> "previous"
            (normalized.contains("ajouter") || normalized.contains("إضافة")) && (normalized.contains("fichier") || normalized.contains("ملف")) -> "add_file"
            normalized.contains("supprimer") || normalized.contains("حذف") -> "delete"
            normalized.contains("annuler") || normalized.contains("إلغاء") -> "cancel"
            normalized.contains("modifier") || normalized.contains("edit") || normalized.contains("تعديل") -> "edit"
            normalized.contains("enregistrer") || normalized.contains("حفظ") || normalized.contains("créer") || normalized.contains("إنشاء") -> "save"
            normalized.contains("ajouter") || normalized.contains("إضافة") -> "add"
            else -> null
        }
    }

    private fun actionButtonBackground(role: String?, pageHint: String): Drawable? {
        if (role == null) return null
        val assetName = when {
            role == "delete" && pageHint == "case" -> "button_delete_case_page"
            role == "delete" && pageHint in setOf("complaint", "plaintes") -> "button_delete_plainte_page"
            role == "add_file" && pageHint == "case" -> "button_add_file_case_page"
            role == "next" -> "button_next"
            role == "previous" -> "button_previous"
            role == "schedule_add" -> "button_schedule_add"
            role == "schedule_remove" -> "button_schedule_remove"
            pageHint == "updates" && role in setOf("save", "cancel") -> "button_schedule_$role"
            else -> "button_$role"
        }
        return themeAsset(assetName, pageHint) ?: when (role) {
            "cancel" -> exactThemeAsset("button_red_cancel")
            "delete" -> exactThemeAsset("button_red_delete")
            "schedule_add" -> exactThemeAsset("+_button_modifier_emploi_de_temp_page")
            "schedule_remove" -> exactThemeAsset("-_button_modifier_emploi_de_temp_page")
            else -> null
        }
    }

    private fun Button.tabButtonStyle(selected: Boolean) {
        background = if (selected) {
            themeAsset("button_selected", currentPage)
                ?: roundedSurface(if (maktabiDarkMode) darkModeButtonOrange else inputGreen)
        } else {
            themeAsset("button", currentPage)
                ?: roundedSurface(if (maktabiDarkMode) darkModeButtonGreen else bottomGreen)
        }
        setTextColor(if (maktabiDarkMode) ink else Color.BLACK)
    }

    private fun Button.redButtonStyle() {
        background = exactThemeAsset("button_red_delete")
            ?: roundedSurface(if (maktabiDarkMode) darkModeButtonRed else Color.rgb(183, 55, 55))
        setTextColor(ink)
    }

    private fun Button.tabActionStyle() {
        background = themeAsset("button_selected", currentPage)
            ?: roundedSurface(if (maktabiDarkMode) darkModeButtonOrange else inputGreen)
        setTextColor(ink)
    }

    private fun sectionTitle(french: String, arabic: String): View =
        bilingualLabel(french, arabic, 18, if (maktabiDarkMode) gold else ink, true)

    private fun languageText(french: String, arabic: String): String = when (currentLanguage()) {
        LANG_FR -> french
        LANG_AR -> arabic
        else -> french
    }

    private fun bilingualLabel(french: String, arabic: String, size: Int, color: Int, bold: Boolean): View = when (currentLanguage()) {
        LANG_FR -> label(french, size, color, bold).apply { gravity = Gravity.CENTER }
        LANG_AR -> label(arabic, size, color, bold).apply { typeface = fontTypefaceForLanguage(bold, LANG_AR); textDirection = View.TEXT_DIRECTION_RTL; gravity = Gravity.CENTER }
        else -> label(french, size, color, bold).apply { gravity = Gravity.CENTER }
    }

    private fun label(text: String, size: Int, color: Int, bold: Boolean): TextView = TextView(this).apply {
        this.text = text
        textSize = size.toFloat()
        setTextColor(if (maktabiDarkMode) color else if (color != gold) Color.BLACK else color)
        typeface = fontTypefaceForLanguage(bold, currentLanguage())
    }

    private fun validEmail(email: String): Boolean = android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()

    private fun showTransientMessage(french: String, arabic: String, success: Boolean = french.contains("réussie", ignoreCase = true)) {
        val message = TextView(this).apply {
            text = languageText(if (success) "✓  $french" else french, if (success) "✓  $arabic" else arabic)
            textSize = 14f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setPadding(dp(22), dp(12), dp(22), dp(12))
            background = GradientDrawable().apply {
                setColor(if (success) green else Color.rgb(183, 55, 55))
                cornerRadius = dp(12).toFloat()
            }
            alpha = 0f
            translationY = -dp(10).toFloat()
            elevation = dp(8).toFloat()
        }
        val root = findViewById<FrameLayout>(android.R.id.content)
        root.addView(message, FrameLayout.LayoutParams(-1, -2, Gravity.TOP).apply { setMargins(dp(28), dp(48), dp(28), 0) })
        message.animate().alpha(1f).translationY(0f).setDuration(200).setInterpolator(AccelerateDecelerateInterpolator()).withEndAction {
            message.postDelayed({
                message.animate().alpha(0f).translationY(-dp(8).toFloat()).setDuration(220)
                    .withEndAction { root.removeView(message) }.start()
            }, 850)
        }.start()
    }

    private fun requestAppPermissions() {
        val permissions = mutableListOf(android.Manifest.permission.CAMERA, android.Manifest.permission.CALL_PHONE)
        if (android.os.Build.VERSION.SDK_INT >= 33) permissions.add(android.Manifest.permission.POST_NOTIFICATIONS)
        requestPermissions(permissions.toTypedArray(), 910)
    }

    private fun showNewCaseDialog() {
        val numberInput = EditText(this).apply { hint = "..."; inputType = InputType.TYPE_CLASS_NUMBER }
        val yearInput = EditText(this).apply { hint = "..."; inputType = InputType.TYPE_CLASS_NUMBER }
        data class ClientForm(val first: AutoCompleteTextView, val last: AutoCompleteTextView, val position: AutoCompleteTextView, val details: List<EditText>, val phones: MutableList<EditText>, val email: EditText)
        val clientForms = mutableListOf<ClientForm>()
        val clientsContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val clientSuggestions = allClientNames()
        fun addClientForm() {
            val first = suggestedInput("Prénom", "الاسم")
            val last = suggestedInput("Nom", "اللقب")
            bindClientNameInputs(first.second, last.second, clientSuggestions)
            val row = nameFieldsRow(first.first, last.first)
            val position = positionField(false)
            val details = additionalClientDetailsSection()
            val phone = labeledInput("Tel", "هاتف")
            val email = labeledInput("Email", "بريد إلكتروني")
            email.second.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
            val phones = mutableListOf(phone.second)
            val phoneSection = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                addView(phone.first)
                addView(Button(this@MainActivity).apply { text = languageText("+ Ajouter un numéro", "إضافة رقم"); isAllCaps = false; setTextColor(green); setBackgroundColor(Color.TRANSPARENT); setOnClickListener { val next = labeledInput("Tel ${phones.size + 1}", "هاتف ${phones.size + 1}"); phones.add(next.second); addView(next.first, childCount - 1) } }, LinearLayout.LayoutParams(-1, dp(48)))
            }
            clientsContainer.addView(row, marginParams(0, 10, 0, 0)); clientsContainer.addView(position.first, marginParams(0, 6, 0, 0)); clientsContainer.addView(details.first, marginParams(0, 6, 0, 0)); clientsContainer.addView(phoneSection, marginParams(0, 6, 0, 0)); clientsContainer.addView(email.first, marginParams(0, 6, 0, 0))
            clientForms.add(ClientForm(first.second, last.second, position.second, details.second, phones, email.second))
        }
        addClientForm()
        val addClient = Button(this).apply { text = languageText("Ajouter client", "إضافة زبون"); isAllCaps = false; setTextColor(green); setBackgroundColor(Color.TRANSPARENT); setOnClickListener { addClientForm() } }
        val numberYearForm = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(8), dp(20), 0); addView(caseTitleRow(numberInput, yearInput)); addView(clientsContainer); addView(addClient, LinearLayout.LayoutParams(-1, dp(48))) }

        val adverseFirst = suggestedInput("Prénom adverse", "اسم الخصم")
        val adverseLast = suggestedInput("Nom adverse", "لقب الخصم")
        bindClientNameInputs(adverseFirst.second, adverseLast.second, clientSuggestions)
        val adversePosition = positionField(false)
        val adverseNames = mutableListOf(adverseFirst.second to adverseLast.second)
        val adverseDetails = additionalClientDetailsSection()
        val adversePhone = labeledInput("Tel", "هاتف")
        var selectedAdverseStatus = "غ موقوف"
        var adverseStatusEdited = false
        val adverseNamesContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; addView(nameFieldsRow(adverseFirst.first, adverseLast.first)) }
        val opponentForm = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), 0)
            addView(adverseNamesContainer)
            addView(adversePosition.first, marginParams(0, 8, 0, 0)); addView(adverseDetails.first, marginParams(0, 8, 0, 0)); addView(adversePhone.first, marginParams(0, 8, 0, 0)); addView(Button(this@MainActivity).apply {
                text = languageText("+ Ajouter un adversaire", "+ إضافة خصم")
                isAllCaps = false
                setTextColor(green)
                setBackgroundColor(Color.TRANSPARENT)
                setOnClickListener {
                    val first = suggestedInput("Prénom adverse", "اسم الخصم")
                    val last = suggestedInput("Nom adverse", "لقب الخصم")
                    bindClientNameInputs(first.second, last.second, clientSuggestions)
                    adverseNames.add(first.second to last.second)
                    adverseNamesContainer.addView(nameFieldsRow(first.first, last.first), marginParams(0, 8, 0, 0))
                }
            }, LinearLayout.LayoutParams(-1, dp(48)))
        }

        var selectedJurisdiction = ""
        var selectedWilaya = ""
        var selectedType = ""
        val manualJudgeNames = EditText(this).apply {
            hint = languageText("Judge names", "أسماء القضاة")
        }
        val manualJudgeNamesField = labeledInput("Judge names", "أسماء القضاة", manualJudgeNames)
        val updateManualJudgeVisibility = {
            manualJudgeNamesField.visibility = if (
                selectedWilaya.isNotBlank() && !ScheduleInfoMatcher.isTiaretWilaya(selectedWilaya)
            ) View.VISIBLE else View.GONE
        }
        updateManualJudgeVisibility()
        val daira = bilingualField("Daira", "دائرة", false)
        val commune = bilingualField("Commune", "بلدية", false)
        val other = bilingualField("Autres", "غير ذلك", false).also { it.first.visibility = View.GONE }
        val typeOptions = caseTypeChoices
        val detailsForm = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), 0)
            addView(dropdownField("Juridiction", "الجهة", jurisdictionChoices) { selectedJurisdiction = jurisdictionChoices[it] }, marginParams(0, 8, 0, 0))
            addView(dropdownField("Type", "النوع", typeOptions) { selectedType = typeOptions[it]; other.first.visibility = if (it == typeOptions.lastIndex) View.VISIBLE else View.GONE }, marginParams(0, 8, 0, 0))
            addView(other.first, marginParams(0, 6, 0, 0))
            addView(dropdownField("Wilaya", "ولاية", algeriaWilayas) {
                selectedWilaya = algeriaWilayas[it]
                updateManualJudgeVisibility()
            }, marginParams(0, 8, 0, 0))
            addView(manualJudgeNamesField, marginParams(0, 8, 0, 0))
            addView(daira.first, marginParams(0, 8, 0, 0))
            addView(commune.first, marginParams(0, 8, 0, 0))
        }

        val title = labeledInput("Titre", "عنوان القضية")
        val oppositionProcedure = CheckBox(this).apply {
            text = languageText("Dossier d'opposition", "معارضة")
            setTextColor(ink)
            typeface = fontTypefaceForLanguage(false, currentLanguage())
        }
        val articleInput = AutoCompleteTextView(this).apply { hint = languageText("N° ou texte de l'article", "رقم أو نص المادة"); textSize = 15f; setSingleLine(false); background = roundedSurface(inputGreen); setPadding(dp(12), dp(4), dp(12), dp(4)); addTextChangedListener(simpleTextWatcher { val suggestions = previousArticleSuggestions(text.toString()); setAdapter(ArrayAdapter(this@MainActivity, android.R.layout.simple_dropdown_item_1line, suggestions)); if (suggestions.isNotEmpty()) showDropDown() }) }
        val finalForm = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(8), dp(20), 0); addView(oppositionProcedure, marginParams(0, 0, 0, 8)); addView(title.first); addView(labeledInput("Article de loi", "نص المادة", articleInput), marginParams(0, 8, 0, 0)); addView(statusInput(languageText("Statut de l'accusé", "حالة المتهم"), selectedAdverseStatus) { selectedAdverseStatus = it; adverseStatusEdited = true }, marginParams(0, 8, 0, 0)) }
        fun createStep(titleText: String, view: View, back: (() -> Unit)?, next: String, action: () -> Unit, cancel: Boolean = true) {
            val cancelButton = if (cancel) wizardActionButton(languageText("Annuler", "إلغاء")) else null
            val previousButton = if (back != null) wizardActionButton(languageText("Retour", "رجوع")) else null
            val nextButton = wizardActionButton(next)
            val content = wizardDialogContent(
                view,
                wizardActionRow(listOfNotNull(cancelButton, previousButton, nextButton))
            )
            val dialog = PopupDialogBuilder(this).setTitle(titleText).setView(content).create()
            var advancing = false
            dialog.setOnShowListener { styleTheme2Dialog(dialog) }
            cancelButton?.setOnClickListener { dialog.dismiss() }
            previousButton?.setOnClickListener {
                dialog.dismiss()
                back?.let { previousStep ->
                    android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({ previousStep() }, 120L)
                }
            }
            nextButton.setOnClickListener {
                advancing = true
                dialog.dismiss()
            }
            dialog.setOnDismissListener {
                if (advancing) android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({ action() }, 120L)
            }
            dialog.show()
        }
        lateinit var openStep1: () -> Unit
        lateinit var openStep2: () -> Unit
        lateinit var openStep3: () -> Unit
        lateinit var openStep4: () -> Unit
        openStep4 = {
            createStep(languageText("Nouveau dossier - 4/4", "إضافة ملف - 4/4"), finalForm, openStep3, languageText("Créer", "إنشاء"), {
                if (title.second.text.isBlank()) {
                    showTransientMessage("Titre obligatoire", "العنوان إجباري")
                } else {
                    val enteredNumber = numberInput.text.toString().trim()
                    val enteredYear = yearInput.text.toString().trim()
                    val duplicate = findCaseWithNumber(enteredNumber, enteredYear)
                    if (duplicate != null) {
                        showDuplicateCaseNumber(duplicate)
                        return@createStep
                    }
                    val activeClientIndexes = clientForms.indices.filter { index -> "${clientForms[index].first.text} ${clientForms[index].last.text}".trim().isNotBlank() }
                    val clients = activeClientIndexes.map { index -> "${clientForms[index].first.text} ${clientForms[index].last.text}".trim() }
                    val existingProfiles = clients.map { clientProfileRecord(it) }
                    val clientPhones = activeClientIndexes.mapIndexed { clientIndex, index ->
                        val entered = clientForms[index].phones.map { it.text.toString().trim() }.filter { it.isNotBlank() }.joinToString(" / ")
                        entered.ifBlank { existingProfiles[clientIndex]?.let { caseClientPhones(it.first, it.second) }.orEmpty() }
                    }
                    val phones = clientPhones.joinToString(" || ")
                    val clientPositions = activeClientIndexes.map { clientForms[it].position.text.toString().trim() }.joinToString(" || ")
                    val clientDetails = (0 until 3).map { detailIndex ->
                        activeClientIndexes.mapIndexed { clientIndex, formIndex ->
                            val entered = clientForms[formIndex].details.getOrNull(detailIndex)?.text?.toString()?.trim().orEmpty()
                            val existing = existingProfiles[clientIndex]?.let { caseClientDetails(it.first, it.second).toList().getOrNull(detailIndex).orEmpty() }.orEmpty()
                            entered.ifBlank { existing }
                        }.joinToString(" || ")
                    }
                    val clientEmailsByIndex = activeClientIndexes.mapIndexed { clientIndex, formIndex ->
                        clientForms[formIndex].email.text.toString().trim().ifBlank {
                            existingProfiles[clientIndex]?.let { caseClientEmail(it.first, it.second) }.orEmpty()
                        }
                    }
                    val clientEmails = clientEmailsByIndex.joinToString(" || ")
                    val clientStatus = if (clients.size == 1 && !adverseStatusEdited) {
                        existingProfiles.firstOrNull()?.first?.adverseStatus?.ifBlank { selectedAdverseStatus } ?: selectedAdverseStatus
                    } else selectedAdverseStatus
                    val adverseName = adverseNames.map { "${it.first.text} ${it.second.text}".trim() }.filter { it.isNotBlank() }.joinToString(" || ")
                    val finalType = if (selectedType.startsWith("Autres")) other.second.text.toString().trim() else selectedType
                    val createdCase = CaseRecord(enteredNumber, enteredYear, title.second.text.toString().trim(), clients.joinToString(" || "), phones, adverseName, "", selectedJurisdiction, finalType, birthday = clientDetails[0], father = clientDetails[1], mother = clientDetails[2], adverseFirst = adverseFirst.second.text.toString().trim(), adverseLast = adverseLast.second.text.toString().trim(), adverseStatus = clientStatus, wilaya = selectedWilaya, daira = daira.second.text.toString().trim(), commune = commune.second.text.toString().trim(), articleText = articleInput.text.toString().trim(), clientPosition = clientPositions, adversePosition = adversePosition.second.text.toString().trim(), clientEmail = clientEmails, manualJudgeNames = manualJudgeNames.text.toString().trim())
                    caseRecords.add(createdCase)
                    if (oppositionProcedure.isChecked) {
                        caseUpdates.getOrPut(caseKey(createdCase)) { mutableListOf() }.add(
                            CaseUpdate(
                                SimpleDateFormat("dd/MM/yyyy", Locale.US).format(Calendar.getInstance().time),
                                languageText("Opposition enregistrée", "تم تسجيل معارضة"),
                                languageText("Nouveau dossier d'opposition", "ملف معارضة جديد")
                            )
                        )
                    }
                    val createdCaseIndex = caseRecords.lastIndex
                    activeClientIndexes.forEachIndexed { clientIndex, formIndex ->
                        val form = clientForms[formIndex]
                        syncClientProfile(
                            clients[clientIndex],
                            clients[clientIndex],
                            clientPhones[clientIndex],
                            clientEmailsByIndex[clientIndex],
                            Triple(
                                form.details.getOrNull(0)?.text?.toString()?.trim().orEmpty(),
                                form.details.getOrNull(1)?.text?.toString()?.trim().orEmpty(),
                                form.details.getOrNull(2)?.text?.toString()?.trim().orEmpty()
                            ),
                            status = clientStatus.takeIf { clients.size == 1 },
                            excludedCaseIndex = createdCaseIndex,
                            preserveExistingOnBlank = true
                        )
                    }
                    saveLocalData()
                    saveComplaints()
                    openDossiersPage()
                    showTransientMessage("Dossier créé", "تم إنشاء الملف", success = true)
                }
            })
        }
        openStep3 = {
            createStep(languageText("Nouveau dossier - 3/4", "إضافة ملف - 3/4"), detailsForm, openStep2, languageText("Suivant", "التالي"), openStep4)
        }
        openStep2 = {
            createStep(languageText("Nouveau dossier - 2/4", "إضافة ملف - 2/4"), opponentForm, openStep1, languageText("Suivant", "التالي"), openStep3)
        }
        openStep1 = {
            createStep(languageText("Nouveau dossier - 1/4", "إضافة ملف - 1/4"), numberYearForm, null, languageText("Suivant", "التالي"), {
                if (clientForms.none { it.first.text.isNotBlank() || it.last.text.isNotBlank() }) {
                    showTransientMessage("Client obligatoire", "الزبون إجباري")
                } else {
                    openStep2()
                }
            })
        }
        openStep1()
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

    private fun authInput(input: EditText): EditText = styleInput(input).apply {
        textSize = 15f
        minHeight = dp(44)
    }

    private fun credentialInputRow(
        input: EditText,
        isPassword: Boolean,
        includeCopyButton: Boolean = false
    ): View {
        var passwordVisible = false
        if (isPassword) {
            input.setSingleLine(true)
            input.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            input.transformationMethod = android.text.method.PasswordTransformationMethod.getInstance()
        }
        val eyeButton = ImageButton(this).apply {
            setImageDrawable(passwordVisibilityIcon(visible = false))
            background = roundedSurface(Color.TRANSPARENT)
            contentDescription = languageText("Afficher le mot de passe", "إظهار كلمة المرور")
            visibility = if (isPassword) View.VISIBLE else View.GONE
        }
        val copyButton = ImageButton(this).apply {
            setImageDrawable(copyGlyphIcon())
            background = roundedSurface(Color.TRANSPARENT)
            contentDescription = languageText("Copier", "نسخ")
            isEnabled = !isPassword
            alpha = if (isPassword) 0.4f else 1f
        }
        eyeButton.setOnClickListener {
            passwordVisible = !passwordVisible
            val selection = input.selectionStart.coerceAtLeast(0).coerceAtMost(input.length())
            val passwordVariation = if (passwordVisible) {
                InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
            } else {
                InputType.TYPE_TEXT_VARIATION_PASSWORD
            }
            input.inputType = InputType.TYPE_CLASS_TEXT or passwordVariation
            input.transformationMethod = if (passwordVisible) {
                null
            } else {
                android.text.method.PasswordTransformationMethod.getInstance()
            }
            input.setSelection(selection)
            eyeButton.setImageDrawable(passwordVisibilityIcon(passwordVisible))
            eyeButton.contentDescription = if (passwordVisible) {
                languageText("Masquer le mot de passe", "إخفاء كلمة المرور")
            } else {
                languageText("Afficher le mot de passe", "إظهار كلمة المرور")
            }
            copyButton.isEnabled = !isPassword || passwordVisible
            copyButton.alpha = if (!isPassword || passwordVisible) 1f else 0.4f
        }
        copyButton.setOnClickListener {
            if (isPassword && !passwordVisible) {
                showTransientMessage(
                    "Affichez le mot de passe avant de le copier.",
                    "أظهر كلمة المرور قبل نسخها.",
                    success = false
                )
            } else {
                copyTextToClipboard(input.text.toString())
            }
        }
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutDirection = if (currentLanguage() == LANG_AR) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
            addView(input, LinearLayout.LayoutParams(0, dp(54), 1f))
            if (isPassword) addView(eyeButton, LinearLayout.LayoutParams(dp(42), dp(48)))
            if (includeCopyButton) addView(copyButton, LinearLayout.LayoutParams(dp(42), dp(48)))
        }
    }

    private fun passwordVisibilityIcon(visible: Boolean): Drawable =
        object : Drawable() {
            private val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                color = ink
                strokeWidth = 1.8f
                strokeCap = android.graphics.Paint.Cap.ROUND
            }

            override fun draw(canvas: android.graphics.Canvas) {
                val bounds = bounds
                if (bounds.isEmpty) return
                val save = canvas.save()
                canvas.translate(bounds.left.toFloat(), bounds.top.toFloat())
                canvas.scale(bounds.width() / 24f, bounds.height() / 24f)
                val eye = android.graphics.Path().apply {
                    moveTo(2f, 12f)
                    quadTo(12f, 2.5f, 22f, 12f)
                    quadTo(12f, 21.5f, 2f, 12f)
                }
                paint.style = android.graphics.Paint.Style.STROKE
                canvas.drawPath(eye, paint)
                paint.style = android.graphics.Paint.Style.FILL
                canvas.drawCircle(12f, 12f, 3f, paint)
                if (!visible) {
                    paint.style = android.graphics.Paint.Style.STROKE
                    paint.strokeWidth = 2.2f
                    canvas.drawLine(4f, 4f, 20f, 20f, paint)
                }
                canvas.restoreToCount(save)
            }

            override fun setAlpha(alpha: Int) {
                paint.alpha = alpha
            }

            override fun setColorFilter(colorFilter: android.graphics.ColorFilter?) {
                paint.colorFilter = colorFilter
            }

            override fun getOpacity(): Int = android.graphics.PixelFormat.TRANSLUCENT
            override fun getIntrinsicWidth(): Int = dp(24)
            override fun getIntrinsicHeight(): Int = dp(24)
        }

    private fun copyGlyphIcon(): Drawable =
        object : Drawable() {
            private val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                color = ink
                style = android.graphics.Paint.Style.STROKE
                strokeWidth = 1.8f
            }

            override fun draw(canvas: android.graphics.Canvas) {
                val bounds = bounds
                if (bounds.isEmpty) return
                val save = canvas.save()
                canvas.translate(bounds.left.toFloat(), bounds.top.toFloat())
                canvas.scale(bounds.width() / 24f, bounds.height() / 24f)
                canvas.drawRoundRect(7f, 3f, 20f, 17f, 1.5f, 1.5f, paint)
                canvas.drawRoundRect(4f, 7f, 17f, 21f, 1.5f, 1.5f, paint)
                canvas.restoreToCount(save)
            }

            override fun setAlpha(alpha: Int) {
                paint.alpha = alpha
            }

            override fun setColorFilter(colorFilter: android.graphics.ColorFilter?) {
                paint.colorFilter = colorFilter
            }

            override fun getOpacity(): Int = android.graphics.PixelFormat.TRANSLUCENT
            override fun getIntrinsicWidth(): Int = dp(24)
            override fun getIntrinsicHeight(): Int = dp(24)
        }

    private fun styleInput(input: EditText): EditText = input.apply {
        typeface = fontTypefaceForLanguage(typeface?.isBold == true, currentLanguage())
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
            hint = languageText(french, arabic)
            textSize = 15f
            background = roundedSurface(inputGreen)
            setPadding(dp(12), dp(4), dp(12), dp(4))
        }
        return Pair(input, input)
    }

    private fun bindClientNameInputs(
        firstNameInput: AutoCompleteTextView,
        lastNameInput: AutoCompleteTextView,
        clientNames: List<String> = allClientNames()
    ) {
        val suggestions = clientNames.map(String::trim).filter(String::isNotBlank).distinct()
        listOf(firstNameInput, lastNameInput).forEach { input ->
            input.setAdapter(ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, suggestions))
            input.threshold = 0
        }

        fun selectClient(parent: android.widget.AdapterView<*>?, position: Int) {
            val selectedName = parent?.getItemAtPosition(position)?.toString()?.trim().orEmpty()
            if (selectedName.isBlank()) return
            val (firstName, lastName) = splitClientName(selectedName)
            firstNameInput.setText(firstName, false)
            lastNameInput.setText(lastName, false)
            firstNameInput.dismissDropDown()
            lastNameInput.dismissDropDown()
        }

        firstNameInput.setOnItemClickListener { parent, _, position, _ -> selectClient(parent, position) }
        lastNameInput.setOnItemClickListener { parent, _, position, _ -> selectClient(parent, position) }
    }

    private fun splitClientName(fullName: String): Pair<String, String> {
        val parts = fullName.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        if (parts.size < 2) return fullName.trim() to ""
        return parts.dropLast(1).joinToString(" ") to parts.last()
    }

    private fun nameFieldsRow(firstName: View, lastName: View): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        val isArabic = currentLanguage() == LANG_AR
        layoutDirection = if (isArabic) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
        val orderedFields = if (isArabic) listOf(lastName, firstName) else listOf(firstName, lastName)
        orderedFields.forEachIndexed { index, field ->
            addView(field, LinearLayout.LayoutParams(0, -2, 1f).apply {
                if (index > 0) marginStart = dp(8)
            })
        }
    }

    private fun displayClientName(fullName: String): String {
        return fullName.split(" || ").joinToString(" / ") { name ->
            val parts = splitClientName(name)
            listOf(parts.second, parts.first).filter { it.isNotBlank() }.joinToString(" ")
        }
    }

    private fun displayProcedurePartyRole(role: String, isAppeal: Boolean): String =
        if (isAppeal) {
            displayCasePosition(role)
        } else if (role == "appellant") {
            languageText("Demandeur au recours", "طاعن")
        } else {
            languageText("Défendeur au recours", "مطعون ضده")
        }

    private fun displayCasePosition(value: String): String {
        val returnPosition = value.split(":", limit = 3)
        if (returnPosition.size == 3 && returnPosition[0] == "return") {
            val role = when (returnPosition[1]) {
                "referrer" -> languageText("Demandeur après renvoi", "مرجع")
                "referrer-respondent" -> languageText("Défendeur après renvoi", "مرجع ضده")
                else -> displayChoice(returnPosition[1])
            }
            val previousPosition = returnPosition[2].takeIf { it.isNotBlank() }
                ?.let(::displayCasePosition)
                ?: languageText("Not recorded", "غير مسجل")
            return languageText(
                "$role (previous position: $previousPosition)",
                "$role (المركز السابق: $previousPosition)"
            )
        }
        return when (value.trim()) {
            "appellant" -> languageText("Appelant", "مستأنف")
            "respondent" -> languageText("Intimé", "مستأنف ضده")
            else -> displayChoice(value)
        }
    }

    private fun displayCasePositions(value: String): String =
        value.split(" || ").filter { it.isNotBlank() }.joinToString(" / ") { displayCasePosition(it) }

    private fun caseClients(record: CaseRecord): List<String> = record.client.split(" || ").map { it.trim() }.filter { it.isNotBlank() }

    private fun complaintClients(record: ComplaintRecord): List<String> = record.client.split(" || ").map { it.trim() }.filter { it.isNotBlank() }

    private fun allClientNames(): List<String> =
        (caseRecords.flatMap { caseClients(it) } + complaintRecords.flatMap { complaintClients(it) }).distinct()

    private fun normalizedClientNumber(value: String): String? {
        val digits = value.trim()
        if (!digits.matches(Regex("\\d{3,5}"))) return null
        return digits
    }

    private fun clientNumbersMap(): JSONObject = try {
        JSONObject(account.getString("clientNumbers", "{}").orEmpty())
    } catch (_: org.json.JSONException) {
        JSONObject()
    }

    private fun clientNumbersJson(): JSONObject {
        ensureClientNumbers()
        return clientNumbersMap()
    }

    private fun ensureClientNumbers() {
        val map = clientNumbersMap()
        val used = mutableSetOf<String>()
        allClientNames().forEach { client ->
            val existing = normalizedClientNumber(map.optString(client, ""))
            if (existing != null && existing !in used) {
                used += existing
            } else if (existing != null) {
                map.remove(client)
            }
        }
        allClientNames().forEach { client ->
            if (normalizedClientNumber(map.optString(client, "")) != null) return@forEach
            var number = used.size + 1
            var candidate = "%03d".format(number)
            while (candidate in used) {
                number++
                candidate = "%03d".format(number)
            }
            map.put(client, candidate)
            used += candidate
        }
        account.edit().putString("clientNumbers", map.toString()).apply()
    }

    private fun setClientNumber(oldClient: String, newClient: String, number: String) {
        val map = clientNumbersMap()
        map.remove(oldClient)
        map.put(newClient, number)
        account.edit().putString("clientNumbers", map.toString()).apply()
    }

    private fun clientNumberIsAvailable(number: String, excludingClient: String): Boolean =
        clientNumbersMap().keys().asSequence().none { name ->
            name != excludingClient && normalizedClientNumber(clientNumbersMap().optString(name, "")) == number
        }

    private fun caseClientDetails(record: CaseRecord, index: Int): Triple<String, String, String> {
        fun value(source: String): String = source.split(" || ").getOrNull(index)?.trim().orEmpty()
        return Triple(value(record.birthday), value(record.father), value(record.mother))
    }

    private fun caseClientPhones(record: CaseRecord, index: Int): String = record.phone.split(" || ").getOrNull(index)?.trim().orEmpty()

    private fun complaintClientDetails(record: ComplaintRecord, index: Int): Triple<String, String, String> {
        fun value(source: String): String = source.split(" || ").getOrNull(index)?.trim().orEmpty()
        return Triple(value(record.clientBirthday), value(record.clientFather), value(record.clientMother))
    }

    private fun complaintClientPhone(record: ComplaintRecord, index: Int): String = record.phone.split(" || ").getOrNull(index)?.trim().orEmpty()

    private fun complaintClientEmail(record: ComplaintRecord, index: Int): String = record.clientEmail.split(" || ").getOrNull(index)?.trim().orEmpty()

    private fun caseClientEmail(record: CaseRecord, index: Int): String = record.clientEmail.split(" || ").getOrNull(index)?.trim().orEmpty()

    private fun replaceClientPart(value: String, index: Int, replacement: String): String {
        val parts = value.split(" || ").toMutableList()
        while (parts.size <= index) parts.add("")
        parts[index] = replacement
        return parts.joinToString(" || ").trimEnd('|', ' ')
    }

    private fun clientProfileRecord(client: String): Pair<CaseRecord, Int>? =
        caseRecords.mapNotNull { record ->
            val index = caseClients(record).indexOf(client)
            if (index < 0) null else record to index
        }.maxByOrNull { (record, index) ->
            listOf(
                caseClientPhones(record, index),
                caseClientEmail(record, index),
                caseClientDetails(record, index).first,
                caseClientDetails(record, index).second,
                caseClientDetails(record, index).third,
                record.address,
                record.adverseStatus
            ).count { it.isNotBlank() }
        }

    private fun complaintClientProfileRecord(client: String): Pair<ComplaintRecord, Int>? =
        complaintRecords.mapNotNull { record ->
            val index = complaintClients(record).indexOf(client)
            if (index < 0) null else record to index
        }.maxByOrNull { (record, index) ->
            listOf(
                complaintClientPhone(record, index),
                complaintClientEmail(record, index),
                complaintClientDetails(record, index).first,
                complaintClientDetails(record, index).second,
                complaintClientDetails(record, index).third
            ).count { it.isNotBlank() }
        }

    private fun paymentTargets(client: String): List<PaymentTarget> =
        caseRecords.flatMap { record ->
            caseClients(record).filter { it == client }.map { name ->
                PaymentTarget(record.number, record.year, record.title, false,
                    if (record.disposed) record.indexNumber else "",
                    if (record.disposed) record.indexYear.ifBlank { record.year } else "")
            }
        } + complaintRecords.flatMap { record ->
            complaintClients(record).filter { it == client }.map { name ->
                PaymentTarget(record.number, record.year, record.title, true)
            }
        }

    private fun syncClientProfile(
        client: String,
        newName: String,
        phone: String,
        email: String,
        details: Triple<String, String, String>,
        address: String? = null,
        status: String? = null,
        excludedCaseIndex: Int? = null,
        preserveExistingOnBlank: Boolean = false
    ) {
        if (client.isBlank() || newName.isBlank()) return
        caseRecords.indices.filter { it != excludedCaseIndex }.forEach { index ->
            val current = caseRecords[index]
            val names = caseClients(current)
            val clientIndex = names.indexOf(client).takeIf { it >= 0 }
                ?: names.indexOf(newName).takeIf { it >= 0 }
                ?: return@forEach
            fun updatedValue(value: String, currentValue: String): String =
                if (preserveExistingOnBlank && value.isBlank()) currentValue else value
            val currentDetails = caseClientDetails(current, clientIndex)
            caseRecords[index] = current.copy(
                client = replaceClientPart(current.client, clientIndex, newName),
                phone = replaceClientPart(current.phone, clientIndex, updatedValue(phone, caseClientPhones(current, clientIndex))),
                clientEmail = replaceClientPart(current.clientEmail, clientIndex, updatedValue(email, caseClientEmail(current, clientIndex))),
                birthday = replaceClientPart(current.birthday, clientIndex, updatedValue(details.first, currentDetails.first)),
                father = replaceClientPart(current.father, clientIndex, updatedValue(details.second, currentDetails.second)),
                mother = replaceClientPart(current.mother, clientIndex, updatedValue(details.third, currentDetails.third)),
                address = address ?: current.address,
                adverseStatus = status ?: current.adverseStatus
            )
        }
        complaintRecords.indices.forEach { index ->
            val current = complaintRecords[index]
            val clientIndex = complaintClients(current).indexOf(client).takeIf { it >= 0 }
                ?: complaintClients(current).indexOf(newName).takeIf { it >= 0 }
                ?: return@forEach
            fun updatedValue(value: String, currentValue: String): String =
                if (preserveExistingOnBlank && value.isBlank()) currentValue else value
            val currentDetails = complaintClientDetails(current, clientIndex)
            complaintRecords[index] = current.copy(
                client = replaceClientPart(current.client, clientIndex, newName),
                phone = replaceClientPart(current.phone, clientIndex, updatedValue(phone, complaintClientPhone(current, clientIndex))),
                clientEmail = replaceClientPart(current.clientEmail, clientIndex, updatedValue(email, complaintClientEmail(current, clientIndex))),
                clientBirthday = replaceClientPart(current.clientBirthday, clientIndex, updatedValue(details.first, currentDetails.first)),
                clientFather = replaceClientPart(current.clientFather, clientIndex, updatedValue(details.second, currentDetails.second)),
                clientMother = replaceClientPart(current.clientMother, clientIndex, updatedValue(details.third, currentDetails.third))
            )
        }
        if (client != newName) {
            payments.indices.filter { payments[it].client == client }.forEach { index ->
                payments[index] = payments[index].copy(client = newName)
            }
            val preferences = account
            val oldNoteKey = "clientNote:$client"
            val newNoteKey = "clientNote:$newName"
            if (preferences.contains(oldNoteKey)) {
                val editor = preferences.edit()
                if (!preferences.contains(newNoteKey)) editor.putString(newNoteKey, preferences.getString(oldNoteKey, "").orEmpty())
                editor.remove(oldNoteKey).apply()
            }
            if (selectedClient == client) selectedClient = newName
        }
    }

    private fun updateClientStatus(client: String, status: String) {
        var changed = false
        caseRecords.indices.forEach { index ->
            val record = caseRecords[index]
            if (client in caseClients(record) && record.adverseStatus != status) {
                caseRecords[index] = record.copy(adverseStatus = status)
                changed = true
            }
        }
        if (changed) {
            saveLocalData()
            if (currentPage == "client_details") showClientDetails(client)
        }
    }

    private fun displayAdverseName(record: CaseRecord): String =
        displayAdverseName(record.adverse, record.adverseFirst, record.adverseLast)

    private fun displayAdverseName(adverse: String, adverseFirst: String, adverseLast: String): String {
        val names = if (adverse.contains(" || ")) adverse.split(" || ") else listOf(adverse)
        val firstNames = adverseFirst.split(" || ")
        val lastNames = adverseLast.split(" || ")
        return names.mapIndexed { index, name ->
            val first = firstNames.getOrNull(index).orEmpty()
            val last = lastNames.getOrNull(index).orEmpty()
            if (first.isNotBlank() || last.isNotBlank()) listOf(last, first).filter { it.isNotBlank() }.joinToString(" ") else displayClientName(name)
        }.filter { it.isNotBlank() }.joinToString(" / ")
    }

    private fun caseCardNumber(record: CaseRecord, numberSize: Int): View = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER
        addView(compactCardText(label(
            "${record.number}/${record.year.trim().takeLast(2)}",
            numberSize,
            ink,
            true
        ).apply { gravity = Gravity.CENTER }))
        if (record.indexNumber.isNotBlank()) {
            addView(compactCardText(label(
                indexCardNumber(record.indexNumber, record.indexYear, record.year),
                (numberSize - 9).coerceAtLeast(12),
                muted,
                false
            ).apply { gravity = Gravity.CENTER }), marginParams(0, 2, 0, 0))
        }
    }

    private fun indexCardNumber(indexNumber: String, indexYear: String, caseYear: String): String {
        val prefix = if (currentLanguage() == LANG_FR) "R" else "ف"
        val year = indexYear.ifBlank { caseYear }.trim().takeLast(2)
        return "$prefix $indexNumber/$year"
    }

    private fun displayCaseNumber(record: CaseRecord): String {
        if (record.disposed && record.indexNumber.isNotBlank()) return "${record.indexNumber}/${record.indexYear.ifBlank { record.year }.trim().takeLast(2)}"
        return "${record.number}/${record.year.trim().takeLast(2)}"
    }

    private fun dropdownField(
        french: String,
        arabic: String,
        options: List<String>,
        selectedOption: String? = null,
        useDialogSelection: Boolean = false,
        onSelected: (Int) -> Unit
    ): View {
        val field = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        field.addView(bilingualLabel(french, arabic, 14, ink, true))
        val displayOptions = options.map { displayChoice(it) }
        var committedIndex = options.indexOf(selectedOption)
        val dropdown = AutoCompleteTextView(this).apply {
            hint = languageText("Choisir", "اختر")
            textSize = 15f
            gravity = Gravity.CENTER
            textAlignment = View.TEXT_ALIGNMENT_CENTER
            setTextColor(ink)
            setHintTextColor(muted)
            background = roundedSurface(inputGreen)
            setDropDownBackgroundDrawable(roundedSurface(Color.WHITE))
            if (!useDialogSelection) {
                setAdapter(object : ArrayAdapter<String>(this@MainActivity, android.R.layout.simple_dropdown_item_1line, displayOptions) {
                    override fun getView(position: Int, convertView: View?, parent: android.view.ViewGroup): View = TextView(this@MainActivity).apply {
                        text = getItem(position)
                        gravity = Gravity.CENTER
                        setPadding(dp(12), dp(12), dp(12), dp(12))
                        setTextColor(ink)
                        setBackgroundColor(Color.WHITE)
                    }
                })
            }
            selectedOption?.let { option ->
                val selectedIndex = options.indexOf(option)
                if (selectedIndex >= 0) setText(displayOptions[selectedIndex], false)
            }
            inputType = InputType.TYPE_NULL
            if (useDialogSelection) {
                isFocusable = false
                isFocusableInTouchMode = false
                setOnClickListener {
                    val choicesDialog = PopupDialogBuilder(this@MainActivity)
                        .setTitle(languageText(french, arabic))
                        .setItems(displayOptions.toTypedArray()) { _, position ->
                            committedIndex = position
                            setText(displayOptions[position], false)
                            onSelected(position)
                        }
                        .create()
                    choicesDialog.setOnShowListener { styleTheme2Dialog(choicesDialog) }
                    choicesDialog.show()
                }
            } else {
                threshold = 0
                isFocusable = true
                isFocusableInTouchMode = true
                setOnDismissListener {
                    if (text.isNullOrBlank() && committedIndex in displayOptions.indices) {
                        setText(displayOptions[committedIndex], false)
                    }
                }
                setOnClickListener {
                    setText("", false)
                    requestFocus()
                    post { showDropDown() }
                }
                setOnItemClickListener { _, _, position, _ ->
                    val selected = options[position]
                    committedIndex = position
                    setText(displayOptions[position], false)
                    if (selected.contains("Autre", true) || selected.contains("غير ذلك")) {
                        val custom = EditText(this@MainActivity).apply { hint = languageText("Valeur personnalisée", "قيمة مخصصة") }
                        showTheme2Dialog(PopupDialogBuilder(this@MainActivity)
                            .setTitle(languageText("Autre", "غير ذلك"))
                            .setView(custom)
                            .setNegativeButton(languageText("Annuler", "إلغاء"), null)
                            .setPositiveButton(languageText("Valider", "تأكيد")) { _, _ ->
                                if (custom.text.isNotBlank()) {
                                    setText(custom.text.toString().trim(), false)
                                    onSelected(position)
                                }
                            }.create())
                    } else {
                        onSelected(position)
                    }
                }
            }
            iconAsset("arrow_down", currentPage)?.let { setCompoundDrawablesWithIntrinsicBounds(null, null, it, null) }
                ?: setCompoundDrawablesWithIntrinsicBounds(0, 0, android.R.drawable.arrow_down_float, 0)
        }
        field.addView(dropdown, marginParams(0, 5, 0, 0))
        return field
    }

    private fun positionField(complaint: Boolean): Pair<View, AutoCompleteTextView> {
        val options = if (complaint) {
            listOf(
                "Plaignant    شاكي",
                "Mis en cause    مشتكى منه",
                "Requérant    ملتمس",
                "Défendeur à la requête    ملتمس ضده"
            )
        } else {
            listOf(
                "Accusé    متهم", "Partie civile    ضحية", "Demandeur    مدعي", "Défendeur    مدعى عليه",
                "Appelant    مستأنف", "Intimé    مستأنف عليه", "Opposant    معارض", "Défendeur à l'opposition    معارض ضده",
                "Demandeur après renvoi    مرجع", "Défendeur après renvoi    مرجع ضده", "Demandeur au pourvoi    طاعن", "Défendeur au pourvoi    مطعون ضده",
                "Requérant    ملتمس", "Défendeur à la requête    ملتمس ضده"
            )
        }
        val field = dropdownField("Position", "المركز", options) { }
        return field to ((field as LinearLayout).getChildAt(1) as AutoCompleteTextView)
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
                background = themeAsset("card_client_dossier") ?: roundedSurface(popupGreen)
                elevation = dp(2).toFloat()
                addView(numberRow(record.number, record.year))
                if (record.indexNumber.isNotBlank()) addView(numberRow(record.indexNumber, record.indexYear.ifBlank { record.year }, isIndex = true))
                addView(label(displayClientName(record.client), 19, ink, true).apply { gravity = Gravity.CENTER }, marginParams(0, 8, 0, 0))
                addView(label(displayAdverseName(record), 18, ink, true).apply { gravity = Gravity.CENTER }, marginParams(0, 8, 0, 0))
                addView(label(record.title, 19, ink, true).apply { gravity = Gravity.CENTER }, marginParams(0, 8, 0, 0))
                if (archived) {
                    val deliberation = deliberationUpdate(record)
                    addView(label(
                        deliberation?.date ?: record.closedScheduleDate.ifBlank {
                            languageText("Date not recorded", "التاريخ غير مسجل")
                        },
                        17, muted, false
                    ).apply { gravity = Gravity.CENTER }, marginParams(0, 8, 0, 0))
                    addView(label(
                        deliberation?.reason?.takeIf { it.isNotBlank() }
                            ?: record.originalDeliberationReason.takeIf { it.isNotBlank() }
                            ?: languageText("Deliberation not recorded", "المداولة غير مسجلة"),
                        17, muted, false
                    ).apply { gravity = Gravity.CENTER }, marginParams(0, 8, 0, 0))
                } else {
                    val lastUpdate = caseUpdates[caseKey(record)].orEmpty().lastOrNull()
                    addView(label(lastUpdate?.date ?: record.hearingDate, 17, muted, false).apply { gravity = Gravity.CENTER }, marginParams(0, 8, 0, 0))
                    addView(label(lastUpdate?.reason ?: "", 17, muted, false).apply { gravity = Gravity.CENTER }, marginParams(0, 8, 0, 0))
                }
                setOnClickListener {
                    caseDialog?.dismiss()
                    openCaseDetails(record)
                }
            }
            content.addView(card, marginParams(0, 0, 0, 10))
        }
        caseDialog = PopupDialogBuilder(this)
            .setTitle(if (archived) languageText("Dossiers Archivés", "ملفات مغلقة") else languageText("Dossiers en cours", "الملفات الجارية"))
            .setView(ScrollView(this).apply { addView(content) })
            .setPositiveButton(languageText("Fermer", "إغلاق"), null)
            .create()
        caseDialog?.setOnShowListener { caseDialog?.window?.setBackgroundDrawable(roundedPopupSurface(popupGreen)) }
        caseDialog?.show()
    }

    private fun showPaymentsDialog(addToHistory: Boolean = true) {
        if (addToHistory && currentPage != "payments") pageHistory.add(currentPage)
        currentPage = "payments"
        val content = pageContent("Paiements", "الدفعات")
        val paymentList = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        if (payments.isEmpty()) paymentList.addView(bilingualLabel("Aucun paiement enregistré", "لا توجد دفعات مسجلة", 21, muted, false))
        val amountLabel = languageText("Montant", "المبلغ")
        val paidLabel = languageText("Payé", "مدفوع")
        val restLabel = languageText("Reste", "الباقي")
        val currencyLabel = languageText("DA", "دج")
        payments.withIndex().groupBy { it.value.client }.forEach { (client, clientPayments) ->
            paymentList.addView(LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(16), dp(14), dp(16), dp(14))
                applyCardBackground("payments_client", popupGreen)
                addView(label(client, 20, ink, true).apply { gravity = Gravity.CENTER })
                clientPayments.forEachIndexed { clientIndex, indexedPayment ->
                    val paymentIndex = indexedPayment.index
                    val payment = indexedPayment.value
                    val paidTotal = payment.paidAmounts.sum()
                    val remaining = (payment.amount - paidTotal).coerceAtLeast(0)
                    val case = if (payment.isComplaint) null else caseRecords.firstOrNull { it.number == payment.caseNumber && it.year == payment.caseYear && caseClients(it).contains(client) }
                    val complaint = if (payment.isComplaint) complaintRecords.firstOrNull { it.number == payment.caseNumber && it.year == payment.caseYear && complaintClients(it).contains(client) } else null
                    addView(LinearLayout(this@MainActivity).apply {
                        orientation = LinearLayout.VERTICAL
                        setPadding(dp(8), dp(10), dp(8), dp(10))
                        applyCardBackground("payments_payment", if (clientIndex > 0) inputGreen else popupGreen)
                        val targetKind = if (payment.isComplaint) languageText("Plainte", "شكوى") else languageText("Dossier", "ملف")
                        addView(label(complaint?.title ?: case?.title ?: targetKind, 18, ink, true).apply { gravity = Gravity.CENTER })
                        addView(label(targetKind, 14, muted, false).apply { gravity = Gravity.CENTER }, marginParams(0, 3, 0, 0))
                        addView(label("${payment.caseNumber}/${payment.caseYear.takeLast(2)}", 17, ink, true).apply { gravity = Gravity.CENTER }, marginParams(0, 4, 0, 0))
                        if (payment.indexNumber.isNotBlank()) addView(label("${payment.indexNumber}/${payment.indexYear.takeLast(2)}", 17, muted, true).apply { gravity = Gravity.CENTER }, marginParams(0, 3, 0, 0))
                        addView(label("$amountLabel: ${payment.amount} $currencyLabel${paymentDateSuffix(payment)}", 17, ink, false).apply { gravity = Gravity.CENTER }, marginParams(0, 6, 0, 0))
                        addView(label("$paidLabel: $paidTotal $currencyLabel    $restLabel: $remaining $currencyLabel", 17, muted, false).apply { gravity = Gravity.CENTER })
                        if (payment.dateForPaid && payment.paidAmounts.isNotEmpty()) {
                            addView(label(paidInstallmentLines(payment), 14, muted, false).apply { gravity = Gravity.CENTER }, marginParams(0, 4, 0, 0))
                        }
                        addView(LinearLayout(this@MainActivity).apply {
                            orientation = LinearLayout.HORIZONTAL
                            addView(actionButton(languageText("Modifier", "تعديل")) { showEditPaymentDialog(paymentIndex) }, LinearLayout.LayoutParams(0, dp(50), 1f))
                            addView(actionButton(languageText("Supprimer", "حذف")) { confirmDeletePayment(paymentIndex) }, marginWeightParams(8, 1f))
                        }, marginParams(0, 8, 0, 0))
                    }, marginParams(0, if (clientIndex == 0) 8 else 12, 0, 0))
                }
            }, marginParams(0, 0, 0, 10))
        }
        content.addView(actionButton(languageText("+ Ajouter un paiement", "إضافة دفعة")) { showAddPaymentDialog() }, marginParams(0, 0, 0, 14))
        content.addView(paymentList)
        setContentView(pageWithHeader(ScrollView(this).apply { addView(content) }))
    }

    private fun paymentDateSelector(initialDate: String): Pair<View, TextView> {
        val date = label(
            initialDate.ifBlank { languageText("Choisir une date", "اختيار تاريخ") },
            16,
            ink,
            false
        ).apply {
            gravity = Gravity.CENTER
            setPadding(dp(10), dp(10), dp(10), dp(10))
            background = roundedSurface(inputGreen)
            tag = initialDate
            setOnClickListener { showPaymentDatePicker(this) }
        }
        val clear = actionButton(languageText("Effacer", "مسح")) {
            date.tag = ""
            date.text = languageText("Choisir une date", "اختيار تاريخ")
        }
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(date, LinearLayout.LayoutParams(0, -2, 1f))
            addView(clear, LinearLayout.LayoutParams(dp(92), dp(50)).apply { setMargins(dp(8), 0, 0, 0) })
        }
        return row to date
    }

    private fun showPaymentDatePicker(date: TextView) {
        val calendar = Calendar.getInstance()
        val currentDate = date.tag as? String ?: ""
        if (currentDate.isNotBlank()) {
            runCatching { SimpleDateFormat("dd/MM/yyyy", Locale.US).parse(currentDate) }
                .getOrNull()
                ?.let { calendar.time = it }
        }
        DatePickerDialog(
            this,
            { _, year, month, day ->
                val selectedDate = "%02d/%02d/%04d".format(Locale.US, day, month + 1, year)
                date.tag = selectedDate
                date.text = selectedDate
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        ).apply { setOnShowListener { styleTheme2Dialog(this) } }.show()
    }

    private fun paymentDateSuffix(payment: Payment): String =
        if (payment.date.isNotBlank() && payment.dateForAmount) {
            " (${payment.date})"
        } else {
            ""
        }

    private fun paidInstallmentLines(payment: Payment): String =
        if (!payment.dateForPaid) {
            ""
        } else {
            payment.paidAmounts.mapIndexed { index, amount ->
                val date = payment.paidDates.getOrNull(index).orEmpty().ifBlank {
                    languageText("Date missing", "بدون تاريخ")
                }
                "$amount ${languageText("DA", "دج")} · $date"
            }.joinToString("\n")
        }

    private fun paidInstallmentDateField(initialDate: String, editable: Boolean): TextView =
        label(
            initialDate.ifBlank { languageText("Choisir une date", "اختيار تاريخ") },
            14,
            ink,
            false
        ).apply {
            gravity = Gravity.CENTER
            setPadding(dp(6), dp(10), dp(6), dp(10))
            background = roundedSurface(inputGreen)
            tag = initialDate
            if (editable) setOnClickListener { showPaymentDatePicker(this) }
        }

    private fun todayPaymentDate(): String =
        SimpleDateFormat("dd/MM/yyyy", Locale.US).format(Date())

    private fun paidInstallmentRow(input: EditText, date: TextView): LinearLayout =
        LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            addView(styleInput(input), LinearLayout.LayoutParams(0, -2, 1f))
            addView(date, LinearLayout.LayoutParams(dp(112), -2).apply {
                marginStart = dp(8)
            })
        }

    private fun showAddPaymentDialog(
        initialClient: String? = null,
        initialCase: CaseRecord? = null,
        initialComplaint: ComplaintRecord? = null,
        onSaved: (() -> Unit)? = null
    ) {
        val fixedClients = initialCase?.let { caseClients(it) } ?: initialComplaint?.let { complaintClients(it) }
        val clients = fixedClients ?: allClientNames()
        if (clients.isEmpty()) {
            toast(languageText("Créez d'abord un client", "أنشئ زبونا أولا"))
            return
        }
        var selectedClient = initialClient?.takeIf { it in clients }
            ?: if (initialCase != null || initialComplaint != null) clients.first() else ""
        var selectedTarget: PaymentTarget? = null
        lateinit var rebuildTargets: () -> Unit
        val clientField = if ((initialCase != null || initialComplaint != null) && clients.size == 1) {
            readOnlyClientField(displayClientName(selectedClient), languageText("Client", "الزبون"))
        } else {
            dropdownField("Client", "الزبون", clients) { selectedClient = clients[it]; rebuildTargets() }
        }
        val caseFieldHolder = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val amount = EditText(this).apply { hint = languageText("Montant", "المبلغ (DA)"); inputType = InputType.TYPE_CLASS_NUMBER; gravity = Gravity.CENTER }
        lateinit var refreshRemaining: () -> Unit
        val paidInputs = mutableListOf(EditText(this).apply { hint = languageText("Montant ajouté", "المبلغ المدفوع (DA)"); inputType = InputType.TYPE_CLASS_NUMBER; gravity = Gravity.CENTER })
        val paidDateViews = mutableListOf<TextView>()
        val paidSection = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val firstPaidDate = paidInstallmentDateField(todayPaymentDate(), editable = false)
        paidDateViews.add(firstPaidDate)
        paidSection.addView(paidInstallmentRow(paidInputs.first(), firstPaidDate))
        paidSection.addView(actionButton(languageText("+ Ajouter un montant", "إضافة مبلغ")) {
            val nextPaid = EditText(this@MainActivity).apply { hint = languageText("Montant ajouté", "المبلغ المدفوع (DA)"); inputType = InputType.TYPE_CLASS_NUMBER; gravity = Gravity.CENTER }
            val nextDate = paidInstallmentDateField(todayPaymentDate(), editable = false)
            paidInputs.add(nextPaid)
            paidDateViews.add(nextDate)
            paidSection.addView(paidInstallmentRow(nextPaid, nextDate), paidSection.childCount - 1)
            nextPaid.addTextChangedListener(simpleTextWatcher { refreshRemaining() })
        }, marginParams(0, 6, 0, 0))
        val remaining = TextView(this).apply { textSize = 18f; gravity = Gravity.CENTER; setTextColor(gold) }
        val remainingLabel = languageText("Reste", "الباقي")
        val currencyLabel = languageText("DA", "دج")
        refreshRemaining = { remaining.text = "$remainingLabel: ${((amount.text.toString().toLongOrNull() ?: 0L) - paidInputs.sumOf { it.text.toString().toLongOrNull() ?: 0L }).coerceAtLeast(0L)} $currencyLabel" }
        amount.addTextChangedListener(simpleTextWatcher { refreshRemaining() })
        paidInputs.first().addTextChangedListener(simpleTextWatcher { refreshRemaining() })
        val (paymentDateView, paymentDate) = paymentDateSelector("")
        val dateForAmount = CheckBox(this).apply {
            text = languageText("Afficher avec le montant", "إظهار التاريخ بجانب المبلغ")
            setTextColor(ink)
            applyLanguageDirection()
        }
        val dateForPaid = CheckBox(this).apply {
            text = languageText("Afficher avec le montant payé", "إظهار التاريخ بجانب المدفوع")
            setTextColor(ink)
            applyLanguageDirection()
        }
        val form = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), 0)
            addView(clientField)
            addView(caseFieldHolder, marginParams(0, 10, 0, 0))
            addView(styleInput(amount), marginParams(0, 10, 0, 0))
            addView(paidSection, marginParams(0, 10, 0, 0))
            addView(remaining, marginParams(0, 12, 0, 0))
            addView(paymentDateView, marginParams(0, 12, 0, 0))
            addView(dateForAmount, marginParams(0, 4, 0, 0))
            addView(dateForPaid)
        }
        rebuildTargets = {
            caseFieldHolder.removeAllViews()
            selectedTarget = when {
                initialCase != null && selectedClient in caseClients(initialCase) ->
                    PaymentTarget(initialCase.number, initialCase.year, initialCase.title, false,
                        if (initialCase.disposed) initialCase.indexNumber else "",
                        if (initialCase.disposed) initialCase.indexYear.ifBlank { initialCase.year } else "")
                initialComplaint != null && selectedClient in complaintClients(initialComplaint) ->
                    PaymentTarget(initialComplaint.number, initialComplaint.year, initialComplaint.title, true)
                else -> null
            }
            if (initialCase != null || initialComplaint != null) {
                selectedTarget?.let { target ->
                    val kind = if (target.isComplaint) languageText("Plainte", "شكوى") else languageText("Dossier", "ملف")
                    caseFieldHolder.addView(readOnlyClientField(
                        "$kind: ${target.title.ifBlank { "$kind ${target.number}/${target.year.takeLast(2)}" }} · ${target.number}/${target.year.takeLast(2)}",
                        languageText("Paiement pour", "الدفع لـ")
                    ))
                }
            } else {
                val targets = paymentTargets(selectedClient)
                if (targets.isNotEmpty()) {
                    val choices = targets.map { target ->
                        val kind = if (target.isComplaint) languageText("Plainte", "شكوى") else languageText("Dossier", "ملف")
                        "$kind: ${target.title.ifBlank { "$kind ${target.number}/${target.year.takeLast(2)}" }} · ${target.number}/${target.year.takeLast(2)}"
                    }
                    caseFieldHolder.addView(dropdownField("Dossier ou plainte", "الملف أو الشكوى", choices) { selectedTarget = targets.getOrNull(it) })
                }
            }
        }
        if (clientField is LinearLayout && selectedClient.isNotBlank()) {
            ((clientField.getChildAt(1) as AutoCompleteTextView)).setText(displayChoice(selectedClient), false)
        }
        rebuildTargets()
        showDarkMenuDialog(PopupDialogBuilder(this).setTitle(languageText("Ajouter un paiement", "إضافة دفعة")).setView(form)
            .setNegativeButton(languageText("Annuler", "إلغاء"), null)
            .setPositiveButton(languageText("Enregistrer", "حفظ")) { _, _ ->
                if (selectedClient.isBlank()) {
                    toast(languageText("Sélectionnez un client", "اختر زبونا"))
                    return@setPositiveButton
                }
                val target = selectedTarget
                if (target == null) {
                    toast(languageText("Sélectionnez un dossier ou une plainte", "اختر ملفا أو شكوى"))
                    return@setPositiveButton
                }
                val paidEntries = paidInputs.mapIndexedNotNull { index, input ->
                    val paidAmount = input.text.toString().toLongOrNull() ?: 0L
                    if (paidAmount > 0L) paidAmount to (paidDateViews.getOrNull(index)?.tag as? String).orEmpty()
                    else null
                }
                if (paidEntries.any { it.second.isBlank() }) {
                    toast(languageText("Choisissez une date pour chaque montant payé", "اختر تاريخا لكل دفعة"))
                    return@setPositiveButton
                }
                payments.add(Payment(
                    selectedClient,
                    target.number,
                    target.year,
                    target.indexNumber,
                    target.indexYear,
                    amount.text.toString().toLongOrNull() ?: 0L,
                    paidEntries.map { it.first },
                    paymentDate.tag as? String ?: "",
                    dateForAmount.isChecked,
                    dateForPaid.isChecked,
                    target.isComplaint,
                    paidEntries.map { it.second }
                ))
                saveLocalData()
                onSaved?.invoke() ?: showPaymentsDialog()
            }.create())
    }

    private fun showEditPaymentDialog(paymentIndex: Int, onSaved: (() -> Unit)? = null) {
        val payment = payments.getOrNull(paymentIndex) ?: return
        val amountHint = languageText("Montant", "المبلغ") + " (${languageText("DA", "دج")})"
        val paidHint = languageText("Montant ajouté", "المبلغ المدفوع") + " (${languageText("DA", "دج")})"
        val amount = EditText(this).apply { hint = amountHint; inputType = InputType.TYPE_CLASS_NUMBER; gravity = Gravity.CENTER; setText(payment.amount.toString()) }
        val paidInputs = payment.paidAmounts.map { value -> EditText(this).apply { hint = paidHint; inputType = InputType.TYPE_CLASS_NUMBER; setText(value.toString()) } }.toMutableList()
        val paidDateViews = mutableListOf<TextView>()
        if (paidInputs.isEmpty()) paidInputs.add(EditText(this).apply { hint = paidHint; inputType = InputType.TYPE_CLASS_NUMBER })
        val paidSection = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        paidInputs.forEachIndexed { index, input ->
            val date = paidInstallmentDateField(payment.paidDates.getOrNull(index).orEmpty(), editable = true)
            paidDateViews.add(date)
            paidSection.addView(paidInstallmentRow(input, date), marginParams(0, 6, 0, 0))
        }
        paidSection.addView(actionButton(languageText("+ Ajouter un montant", "إضافة مبلغ")) {
            val nextPaid = EditText(this@MainActivity).apply { hint = paidHint; inputType = InputType.TYPE_CLASS_NUMBER }
            val nextDate = paidInstallmentDateField(todayPaymentDate(), editable = true)
            paidInputs.add(nextPaid)
            paidDateViews.add(nextDate)
            paidSection.addView(paidInstallmentRow(nextPaid, nextDate), paidSection.childCount - 1, marginParams(0, 6, 0, 0))
        }, marginParams(0, 6, 0, 0))
        val (paymentDateView, paymentDate) = paymentDateSelector(payment.date)
        val dateForAmount = CheckBox(this).apply {
            text = languageText("Afficher avec le montant", "إظهار التاريخ بجانب المبلغ")
            isChecked = payment.dateForAmount
            setTextColor(ink)
            applyLanguageDirection()
        }
        val dateForPaid = CheckBox(this).apply {
            text = languageText("Afficher avec le montant payé", "إظهار التاريخ بجانب المدفوع")
            isChecked = payment.dateForPaid
            setTextColor(ink)
            applyLanguageDirection()
        }
        val form = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), 0)
            addView(styleInput(amount))
            addView(paidSection, marginParams(0, 10, 0, 0))
            addView(paymentDateView, marginParams(0, 12, 0, 0))
            addView(dateForAmount, marginParams(0, 4, 0, 0))
            addView(dateForPaid)
        }
        showDarkMenuDialog(PopupDialogBuilder(this).setTitle(languageText("Modifier le paiement", "تعديل الدفعة")).setView(form)
            .setNegativeButton(languageText("Annuler", "إلغاء"), null)
            .setPositiveButton(languageText("Enregistrer", "حفظ")) { _, _ ->
                val paidEntries = paidInputs.mapIndexedNotNull { index, input ->
                    val paidAmount = input.text.toString().toLongOrNull() ?: 0L
                    if (paidAmount > 0L) paidAmount to (paidDateViews.getOrNull(index)?.tag as? String).orEmpty()
                    else null
                }
                if (paidEntries.any { it.second.isBlank() }) {
                    toast(languageText("Choisissez une date pour chaque montant payé", "اختر تاريخا لكل دفعة"))
                    return@setPositiveButton
                }
                payments[paymentIndex] = payment.copy(
                    amount = amount.text.toString().toLongOrNull() ?: 0L,
                    paidAmounts = paidEntries.map { it.first },
                    paidDates = paidEntries.map { it.second },
                    date = paymentDate.tag as? String ?: "",
                    dateForAmount = dateForAmount.isChecked,
                    dateForPaid = dateForPaid.isChecked
                )
                saveLocalData()
                onSaved?.invoke() ?: showPaymentsDialog()
            }.create())
    }

    private fun confirmDeletePayment(paymentIndex: Int) {
        PopupDialogBuilder(this)
            .setTitle(languageText("Supprimer ce paiement ?", "حذف هذه الدفعة؟"))
            .setNegativeButton(languageText("Non", "لا"), null)
            .setPositiveButton(languageText("Oui", "نعم")) { _, _ ->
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
            setBackgroundColor(Color.TRANSPARENT)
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
        val archivedRecoursColumn = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val archivedCasesColumn = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val archivedComplaintsColumn = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        content.addView(searchBar(languageText("Rechercher par numéro, nom ou titre", "بحث"), languageText("Rechercher", "بحث")) { query ->
            renderCaseColumn(currentCasesColumn, false, query)
            renderComplaintColumn(currentComplaintsColumn, false, query)
            renderRecoursAudienceColumn(archivedRecoursColumn, true, query)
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
            content.addView(bilingualLabel("Recours archivés", "الطعون المؤرشفة", 19, muted, true), marginParams(0, 26, 0, 10))
            content.addView(archivedRecoursColumn)
            renderRecoursAudienceColumn(archivedRecoursColumn, true, "")
        } else {
            content.addView(bilingualLabel("Dossiers Archivés", "ملفات مغلقة", 19, muted, true), marginParams(0, 26, 0, 10))
            content.addView(archivedCasesColumn)
            renderCaseColumn(archivedCasesColumn, true, "")
            content.addView(bilingualLabel("Plaintes Archivées", "أرشيف الشكاوى", 19, muted, true), marginParams(0, 26, 0, 10))
            content.addView(archivedComplaintsColumn)
            renderComplaintColumn(archivedComplaintsColumn, true, "")
            content.addView(bilingualLabel("Recours archivés", "الطعون المؤرشفة", 19, muted, true), marginParams(0, 26, 0, 10))
            content.addView(archivedRecoursColumn)
            renderRecoursAudienceColumn(archivedRecoursColumn, true, "")
        }
        scroll.addView(content)
        page.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(page, FrameLayout.LayoutParams(-1, -1))
        setContentView(root)
    }

    private fun notificationBell(): View = FrameLayout(this).apply {
        dashboardNotificationBell = java.lang.ref.WeakReference(this)
        contentDescription = languageText("Notifications", "الإشعارات")
        isClickable = true
        isFocusable = true
        val bellIcon = iconAsset("notification_bell", currentPage)
        if (bellIcon != null) {
            addView(ImageView(this@MainActivity).apply {
                setImageDrawable(bellIcon)
                scaleType = ImageView.ScaleType.FIT_CENTER
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            }, FrameLayout.LayoutParams(-1, -1))
        } else {
            addView(TextView(this@MainActivity).apply {
                text = "🔔"
                textSize = 23f
                gravity = Gravity.CENTER
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            }, FrameLayout.LayoutParams(-1, -1))
        }
        updateNotificationBellIndicator(this)
        setOnClickListener { showNotificationsPage() }
    }

    private fun updateNotificationBellIndicator(bell: FrameLayout) {
        val currentEmail = firebaseAuth.currentUser?.email
        val hasUnread = inAppNotifications.any {
            !it.isRead && it.recipientEmail.equals(currentEmail, true)
        }
        val hasBadge = bell.childCount > 1
        if (hasUnread && !hasBadge) {
            bell.addView(View(this).apply {
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(Color.rgb(38, 166, 91))
                    setStroke(dp(1), Color.WHITE)
                }
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            }, FrameLayout.LayoutParams(dp(11), dp(11), Gravity.TOP or Gravity.LEFT).apply {
                leftMargin = dp(8)
                topMargin = dp(8)
            })
        } else if (!hasUnread && hasBadge) {
            bell.removeViewAt(1)
        }
    }

    private fun renderComplaintColumn(container: LinearLayout, archived: Boolean, query: String) {
        container.removeAllViews()
        val records = complaintRecords.filter { (it.status == "Archivé") == archived && matchesComplaintSearch(it, query) }
        if (records.isEmpty()) container.addView(bilingualLabel(if (archived) "Aucune plainte archivée" else "Aucune plainte en cours", if (archived) "لا توجد شكاوى مغلقة" else "لا توجد شكاوى جارية", 15, muted, false))
        records.forEach { complaint ->
            container.addView(LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(16), dp(14), dp(16), dp(14))
                applyCardBackground(if (archived) "archive_complaint" else "current_complaint", popupGreen)
                elevation = dp(2).toFloat()
                addView(complaintNumberRow(complaint))
                addView(label(displayClientName(complaint.client), 19, ink, true).apply { gravity = Gravity.CENTER }, marginParams(0, 8, 0, 0))
                addView(label(displayComplaintAdverse(complaint.adverse), 18, ink, true).apply { gravity = Gravity.CENTER }, marginParams(0, 8, 0, 0))
                addView(label(complaintLatestProcedureDate(complaint), 17, muted, false).apply { gravity = Gravity.CENTER }, marginParams(0, 8, 0, 0))
                setOnClickListener { openComplaintDetails(complaint) }
            }, fixedCardLayout(0, 170, 10))
        }
    }

    private fun renderRecoursAudienceColumn(container: LinearLayout, archived: Boolean, query: String) {
        container.removeAllViews()
        val normalized = query.trim().lowercase()
        val audiences = recoursAudiences.filter { audience ->
            audience.archived == archived &&
                (normalized.isBlank() || listOf(audience.caseNumber, audience.title, audience.client, audience.adverse)
                    .any { it.lowercase().contains(normalized) })
        }
        if (audiences.isEmpty()) {
            container.addView(bilingualLabel("Aucun recours archivé", "لا توجد طعون مؤرشفة", 15, muted, false))
        }
        audiences.forEach { audience ->
            container.addView(LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
                setPadding(dp(16), dp(14), dp(16), dp(14))
                applyCardBackground("recours", popupGreen)
                elevation = dp(2).toFloat()
                addView(label(audience.caseNumber.ifBlank { languageText("Numéro à définir", "رقم القضية غير محدد") }, 19, ink, true).apply { gravity = Gravity.CENTER })
                addView(label(audience.title, 18, ink, true).apply { gravity = Gravity.CENTER }, marginParams(0, 8, 0, 0))
                addView(label(displayClientName(audience.client), 16, muted, false).apply { gravity = Gravity.CENTER }, marginParams(0, 6, 0, 0))
                addView(label(audience.hearingDate, 15, gold, true).apply { gravity = Gravity.CENTER }, marginParams(0, 6, 0, 0))
                setOnClickListener { openRecoursDetails(audience) }
            }, fixedCardLayout(0, 160, 10))
        }
    }

    private fun matchesComplaintSearch(complaint: ComplaintRecord, query: String): Boolean {
        val normalized = query.trim().lowercase()
        if (normalized.isBlank()) return true
        return listOf(complaint.title, complaint.client, complaint.number, complaint.status).any { it.lowercase().contains(normalized) }
    }

    private fun showUpdatesPage(addToHistory: Boolean = true) {
        if (addToHistory && currentPage != "updates") pageHistory.add(currentPage)
        currentPage = "updates"
        val content = pageContent("Emploi De Temp", "استعمال الزمن")
        content.addView(LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(actionButton(languageText("Cour", "مجلس")) { tribunalSelected = false; criminalSelected = false; showUpdatesPage(false) }.apply { tabButtonStyle(!tribunalSelected && !criminalSelected) }, LinearLayout.LayoutParams(0, dp(54), 1f))
            addView(actionButton(languageText("Tribunal", "محكمة")) { tribunalSelected = true; criminalSelected = false; showUpdatesPage(false) }.apply { tabButtonStyle(tribunalSelected) }, marginWeightParams(8, 1f))
            addView(actionButton(languageText("Criminel", "جنايات")) { tribunalSelected = false; criminalSelected = true; showUpdatesPage(false) }.apply { tabButtonStyle(criminalSelected) }, marginWeightParams(8, 1f))
        }, marginParams(0, 0, 0, 10))
        content.addView(if (criminalSelected) criminalScheduleGrid() else workScheduleGrid(tribunalSelected), marginParams(0, 0, 0, 10))
        setContentView(pageWithHeader(ScrollView(this).apply { addView(content) }))
    }

    private fun scheduleEditActionButton(text: String, action: () -> Unit): Button =
        actionButton(text, action).apply {
            tag = "theme_asset:button_save"
            background = exactThemeAsset("button_save") ?: background
        }

    private fun scheduleTransferActions(kind: ScheduleTransferKind): View =
        LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(actionButton(languageText("Exporter", "تصدير")) { exportSchedule(kind) }, LinearLayout.LayoutParams(0, dp(50), 1f))
            addView(actionButton(languageText("Importer", "استيراد")) { importSchedule(kind) }, marginWeightParams(8, 1f))
        }

    private fun scheduleTransferRequestCode(kind: ScheduleTransferKind, importing: Boolean): Int =
        when (kind) {
            ScheduleTransferKind.COURT -> if (importing) 955 else 952
            ScheduleTransferKind.TRIBUNAL -> if (importing) 956 else 953
            ScheduleTransferKind.CRIMINAL -> if (importing) 957 else 954
        }

    private fun scheduleTransferKindForRequestCode(requestCode: Int): ScheduleTransferKind? =
        when (requestCode) {
            952, 955 -> ScheduleTransferKind.COURT
            953, 956 -> ScheduleTransferKind.TRIBUNAL
            954, 957 -> ScheduleTransferKind.CRIMINAL
            else -> null
        }

    private fun exportSchedule(kind: ScheduleTransferKind) {
        val requestCode = scheduleTransferRequestCode(kind, importing = false)
        try {
            startActivityForResult(Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                type = "application/json"
                putExtra(Intent.EXTRA_TITLE, kind.fileName)
                addCategory(Intent.CATEGORY_OPENABLE)
            }, requestCode)
        } catch (error: Exception) {
            showTransientMessage(
                "Unable to export schedule: ${error.message ?: "unknown error"}",
                "تعذر تصدير استعمال الزمن: ${error.message ?: "خطأ غير معروف"}",
                success = false
            )
        }
    }

    private fun importSchedule(kind: ScheduleTransferKind) {
        val requestCode = scheduleTransferRequestCode(kind, importing = true)
        try {
            startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                type = "application/json"
                addCategory(Intent.CATEGORY_OPENABLE)
            }, requestCode)
        } catch (error: Exception) {
            showTransientMessage(
                "Unable to open schedule file: ${error.message ?: "unknown error"}",
                "تعذر فتح ملف استعمال الزمن: ${error.message ?: "خطأ غير معروف"}",
                success = false
            )
        }
    }

    private fun scheduleTransferPayload(kind: ScheduleTransferKind): JSONObject {
        val data = when (kind) {
            ScheduleTransferKind.COURT ->
                JSONObject().put("schedule", JSONObject(account.getString("workSchedule", "{}") ?: "{}"))
            ScheduleTransferKind.TRIBUNAL ->
                JSONObject().put("schedule", JSONObject(account.getString("tribunalSchedule", "{}") ?: "{}"))
            ScheduleTransferKind.CRIMINAL -> {
                val schedule = account.getString("criminalScheduleWeeks", "")
                    ?.takeIf { it.isNotBlank() }
                    ?: account.getString("criminalSchedule", "{}")
                JSONObject()
                    .put("schedule", JSONObject(schedule ?: "{}"))
                    .put("startDate", account.getString("criminalCycleStartDate", "").orEmpty())
                    .put("endDate", account.getString("criminalCycleEndDate", "").orEmpty())
                    .put("title", account.getString("criminalCycleTitle", "").orEmpty())
                    .put("deferredCharge", account.getString("criminalDeferredCharge", "").orEmpty())
            }
        }
        val kindLabel = when (kind) {
            ScheduleTransferKind.COURT -> "court"
            ScheduleTransferKind.TRIBUNAL -> "tribunal"
            ScheduleTransferKind.CRIMINAL -> "criminal"
        }
        return JSONObject()
            .put("format", "maktabi-emploi-schedule")
            .put("version", 1)
            .put("kind", kindLabel)
            .put("data", data)
    }

    private fun writeScheduleTransfer(uri: Uri, kind: ScheduleTransferKind) {
        val output = contentResolver.openOutputStream(uri)
            ?: throw IllegalStateException("Could not open the selected file for writing")
        output.bufferedWriter(Charsets.UTF_8).use { it.write(scheduleTransferPayload(kind).toString(2)) }
    }

    private fun readScheduleTransfer(uri: Uri, expectedKind: ScheduleTransferKind) {
        val input = contentResolver.openInputStream(uri)
            ?: throw IllegalStateException("Could not open the selected file for reading")
        val payload = input.bufferedReader(Charsets.UTF_8).use { JSONObject(it.readText()) }
        require(payload.optString("format") == "maktabi-emploi-schedule") {
            "This is not a Maktabi schedule file"
        }
        require(payload.optInt("version", -1) == 1) { "Unsupported schedule file version" }
        val expectedLabel = when (expectedKind) {
            ScheduleTransferKind.COURT -> "court"
            ScheduleTransferKind.TRIBUNAL -> "tribunal"
            ScheduleTransferKind.CRIMINAL -> "criminal"
        }
        require(payload.optString("kind") == expectedLabel) {
            "Choose a ${expectedLabel} schedule file for this tab"
        }
        val data = payload.getJSONObject("data")
        val editor = account.edit()
        when (expectedKind) {
            ScheduleTransferKind.COURT -> {
                val schedule = data.getJSONObject("schedule")
                validateWorkScheduleTransfer(schedule)
                editor.putString("workSchedule", schedule.toString())
            }
            ScheduleTransferKind.TRIBUNAL -> {
                val schedule = data.getJSONObject("schedule")
                validateWorkScheduleTransfer(schedule)
                editor.putString("tribunalSchedule", schedule.toString())
            }
            ScheduleTransferKind.CRIMINAL -> {
                val schedule = data.getJSONObject("schedule")
                val weeks = schedule.getJSONArray("weeks")
                parseCriminalWeeks(weeks)
                editor.putString("criminalScheduleWeeks", schedule.toString())
                    .putString("criminalCycleStartDate", data.optString("startDate"))
                    .putString("criminalCycleEndDate", data.optString("endDate"))
                    .putString("criminalCycleTitle", data.optString("title"))
                    .putString("criminalDeferredCharge", data.optString("deferredCharge"))
            }
        }
        editor.apply()
        scheduleEditing = false
        scheduleDraft.clear()
        tribunalDraft.clear()
        loadLocalData()
        saveLocalData()
        tribunalSelected = expectedKind == ScheduleTransferKind.TRIBUNAL
        criminalSelected = expectedKind == ScheduleTransferKind.CRIMINAL
        showUpdatesPage(false)
        showTransientMessage(
            "Schedule imported",
            "تم استيراد استعمال الزمن"
        )
    }

    private fun validateWorkScheduleTransfer(schedule: JSONObject) {
        val validDays = setOf("Dimanche", "Lundi", "Mardi", "Mercredi", "Jeudi")
        val days = schedule.keys()
        while (days.hasNext()) {
            val day = days.next()
            require(day in validDays) { "Invalid schedule day: $day" }
            val dayData = schedule.getJSONObject(day)
            val entries = dayData.getJSONArray("entries")
            for (index in 0 until entries.length()) entries.getJSONObject(index)
        }
    }

    private fun workScheduleGrid(isTribunal: Boolean): View = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(8), dp(8), dp(8), dp(8))
        background = null
        val days = listOf("Dimanche" to "الأحد", "Lundi" to "الإثنين", "Mardi" to "الثلاثاء", "Mercredi" to "الأربعاء", "Jeudi" to "الخميس")
        val dayLabels = listOf(languageText("Dimanche", "الأحد"), languageText("Lundi", "الإثنين"), languageText("Mardi", "الثلاثاء"), languageText("Mercredi", "الأربعاء"), languageText("Jeudi", "الخميس"))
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
                addView(scheduleEditActionButton(languageText("Enregistrer", "حفظ")) {
                    if (captureWorkSchedule(table, days, isTribunal, draft)) {
                        schedule.clear()
                        schedule.putAll(draft)
                        saveLocalData()
                        scheduleEditing = false
                        showUpdatesPage(false)
                    } else {
                        showTransientMessage("Impossible d'enregistrer le tableau", "تعذر حفظ الجدول، أعد المحاولة")
                    }
                }, LinearLayout.LayoutParams(0, dp(54), 1f))
                addView(actionButton(languageText("Annuler", "إلغاء")) { draft.clear(); scheduleEditing = false; showUpdatesPage(false) }.apply { background = exactThemeAsset("button_red_cancel") ?: roundedSurface(Color.rgb(183, 55, 55)) }, marginWeightParams(8, 1f))
            }, marginParams(0, 0, 0, 10))
        } else {
            addView(actionButton(languageText("Modifier", "تعديل")) { draft.clear(); schedule.forEach { (day, data) -> draft[day] = data }; scheduleEditing = true; showUpdatesPage(false) }.apply { tabActionStyle() }, marginParams(0, 0, 0, 10))
            addView(scheduleTransferActions(if (isTribunal) ScheduleTransferKind.TRIBUNAL else ScheduleTransferKind.COURT), marginParams(0, 0, 0, 10))
        }
        table.addView(HorizontalScrollView(this@MainActivity).apply {
            isHorizontalScrollBarEnabled = false
            setPadding(dp(8), dp(8), dp(8), dp(8))
            setBackgroundColor(Color.TRANSPARENT)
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
            if (index < days.lastIndex) {
                table.addView(View(this@MainActivity).apply {
                    setBackgroundColor(Color.argb(70, 119, 136, 105))
                }, LinearLayout.LayoutParams(-1, dp(1)).apply { setMargins(0, dp(4), 0, dp(4)) })
            }
        }
        addView(table, LinearLayout.LayoutParams(-1, -2))
    }

    private fun criminalScheduleGrid(): View = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        val days = listOf("Dimanche" to "الأحد", "Lundi" to "الإثنين", "Mardi" to "الثلاثاء", "Mercredi" to "الأربعاء", "Jeudi" to "الخميس")
        if (criminalCycleStartDate.isBlank() && criminalScheduleWeeks.isNotEmpty()) {
            criminalCycleStartDate = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Calendar.getInstance().time)
        }
        if (criminalCycleEndDate.isBlank() && criminalCycleStartDate.isNotBlank()) {
            criminalCycleEndDate = criminalCycleDate(criminalCycleStartDate, 0, 4)
        }
        if (criminalDraftWeeks.isEmpty() && criminalScheduleWeeks.isNotEmpty()) {
            criminalScheduleWeeks.forEach { week -> criminalDraftWeeks.add(LinkedHashMap(week.mapValues { it.value.toMutableList() })) }
        }
        while (criminalDraftWeeks.size < criminalScheduleWeeks.size) criminalDraftWeeks.add(linkedMapOf())
        criminalCycleTitleInput = null
        criminalDeferredChargeInput = null
        criminalDeferredEditorInputs.clear()

        addView(actionButton(languageText("Archive des cycles", "أرشيف الجنايات")) {
            if (scheduleEditing) {
                captureCriminalCycleTitle()
                captureCriminalEditorInputs()
                captureCriminalDeferredInputs()
            }
            showCriminalArchivePage()
        }.apply { tabActionStyle() }, marginParams(0, 0, 0, 10))

        if (criminalCycleStartDate.isBlank() || criminalCycleEndDate.isBlank()) {
            addView(actionButton(languageText("＋ Ajouter un cycle", "إضافة دورة جديدة")) {
                startNewCriminalCycle(days)
            }.apply { tabActionStyle() }, marginParams(0, 0, 0, 10))
            if (!scheduleEditing) {
                addView(scheduleTransferActions(ScheduleTransferKind.CRIMINAL), marginParams(0, 0, 0, 10))
            }
            return@apply
        }

        if (scheduleEditing) {
            val titleInput = styleInput(EditText(this@MainActivity).apply {
                hint = languageText("Titre du cycle", "عنوان الدورة")
                setText(criminalDraftCycleTitle)
                gravity = Gravity.CENTER
            })
            criminalCycleTitleInput = titleInput
            addView(titleInput, marginParams(0, 0, 0, 8))
            addView(actionButton(languageText("Dates de début et de fin du cycle", "تاريخ بداية و نهاية الدورة")) {
                showCriminalCycleDateRangeDialog(days)
            }.apply { tabActionStyle() }, marginParams(0, 0, 0, 6))
        } else if (criminalCycleTitle.isNotBlank()) {
            addView(label(criminalCycleTitle, 20, ink, true).apply { gravity = Gravity.CENTER }, marginParams(0, 0, 0, 8))
        }

        val displayedStartDate = displayCriminalCycleDate(criminalCycleStartDate)
        val displayedEndDate = displayCriminalCycleDate(criminalCycleEndDate)
        addView(LinearLayout(this@MainActivity).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(label(languageText("Début : $displayedStartDate", "البداية: $displayedStartDate"), 16, muted, true).apply {
                gravity = Gravity.CENTER
            }, LinearLayout.LayoutParams(0, -2, 1f))
            addView(label(languageText("Fin : $displayedEndDate", "النهاية: $displayedEndDate"), 16, muted, true).apply {
                gravity = Gravity.CENTER
            }, LinearLayout.LayoutParams(0, -2, 1f))
        }, marginParams(0, 0, 0, 10))

        if (!scheduleEditing) {
            addView(LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.HORIZONTAL
                addView(actionButton(languageText("Modifier", "تعديل")) {
                    criminalDraftWeeks.clear()
                    criminalScheduleWeeks.forEach { week -> criminalDraftWeeks.add(LinkedHashMap(week.mapValues { it.value.toMutableList() })) }
                    criminalDraftCycleTitle = criminalCycleTitle
                    criminalDraftDeferredCases = criminalDeferredCases.toMutableList()
                    criminalDraftDeferredCharge = criminalDeferredCharge
                    while (criminalDraftWeeks.size < criminalScheduleWeeks.size) criminalDraftWeeks.add(linkedMapOf())
                    criminalEditorInputs.clear()
                    scheduleEditing = true
                    showUpdatesPage(false)
                }.apply { tabActionStyle() }, LinearLayout.LayoutParams(0, dp(50), 1f))
                addView(actionButton(languageText("Archiver", "أرشفة الدورة")) {
                    archiveCurrentCriminalCycle()
                }.apply {
                    setTextColor(ink)
                    background = roundedSurface(bottomGreen)
                }, marginWeightParams(8, 1f))
            }, marginParams(0, 0, 0, 10))
            addView(scheduleTransferActions(ScheduleTransferKind.CRIMINAL), marginParams(0, 0, 0, 10))
        } else {
            addView(criminalScheduleEditorActions(), marginParams(0, 0, 0, 10))
        }

        if (scheduleEditing) addView(scheduleEditActionButton(languageText("+ Ajouter une semaine", "إضافة أسبوع")) {
            captureCriminalCycleTitle()
            captureCriminalEditorInputs()
            captureCriminalDeferredInputs()
            criminalDraftWeeks.add(linkedMapOf())
            showUpdatesPage(false)
        }, marginParams(0, 0, 0, 10))

        criminalDraftWeeks.indices.forEach { weekIndex ->
            addView(criminalWeekGrid(weekIndex, days), marginParams(0, 0, 0, 14))
        }
        addView(criminalDeferredSection(), marginParams(0, 0, 0, 14))
        if (scheduleEditing) addView(criminalScheduleEditorActions(), marginParams(0, 0, 0, 10))
    }

    private fun criminalScheduleEditorActions(): View = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        addView(scheduleEditActionButton(languageText("Enregistrer", "حفظ")) {
            captureCriminalCycleTitle()
            captureCriminalEditorInputs()
            captureCriminalDeferredInputs()
            criminalCycleTitle = criminalDraftCycleTitle
            criminalDeferredCharge = criminalDraftDeferredCharge
            criminalDeferredCases.clear()
            criminalDeferredCases.addAll(criminalDraftDeferredCases)
            while (criminalScheduleWeeks.size < criminalDraftWeeks.size) criminalScheduleWeeks.add(linkedMapOf())
            criminalScheduleWeeks.clear()
            criminalDraftWeeks.forEach { week ->
                criminalScheduleWeeks.add(LinkedHashMap(week.mapValues { (_, entries) -> entries.toMutableList() }))
            }
            saveLocalData()
            criminalEditorInputs.clear()
            criminalDeferredEditorInputs.clear()
            scheduleEditing = false
            showUpdatesPage(false)
        }, LinearLayout.LayoutParams(0, dp(54), 1f))
        addView(actionButton(languageText("Annuler", "إلغاء")) {
            criminalDraftWeeks.clear()
            criminalScheduleWeeks.forEach { week ->
                criminalDraftWeeks.add(LinkedHashMap(week.mapValues { it.value.toMutableList() }))
            }
            criminalDraftCycleTitle = criminalCycleTitle
            criminalDraftDeferredCases = criminalDeferredCases.toMutableList()
            criminalDraftDeferredCharge = criminalDeferredCharge
            criminalEditorInputs.clear()
            criminalDeferredEditorInputs.clear()
            scheduleEditing = false
            showUpdatesPage(false)
        }.apply {
            background = exactThemeAsset("button_red_cancel") ?: roundedSurface(Color.rgb(183, 55, 55))
        }, marginWeightParams(8, 1f))
    }

    private fun captureCriminalCycleTitle() {
        criminalCycleTitleInput?.let { criminalDraftCycleTitle = it.text.toString().trim() }
    }

    private fun captureCriminalDeferredInputs() {
        if (!scheduleEditing) return
        val currentChoices = criminalDeferredCaseChoices().associateBy { it.key }
        criminalDraftDeferredCases = criminalDeferredEditorInputs.mapNotNull { row ->
            val selectedChoice = row.choices.getOrNull(row.caseSelector.selectedItemPosition - 1)
            val choice = selectedChoice?.let { currentChoices[it.key] }
            if (choice == null) {
                return@mapNotNull row.originalCase?.takeIf { it.caseKey.isBlank() }
            }
            val postponementDate = row.postponementDate.tag?.toString().orEmpty()
            if (postponementDate.isBlank()) return@mapNotNull null
            DeferredCriminalCase(
                choice.accused,
                canonicalAccusedStatus(choice.status),
                choice.key,
                choice.rowNumber,
                postponementDate,
                choice.charge,
                choice.statuses
            )
        }.toMutableList()
    }

    private fun commitCriminalDraftForRangeChange() {
        captureCriminalCycleTitle()
        captureCriminalEditorInputs()
        captureCriminalDeferredInputs()
        criminalCycleTitle = criminalDraftCycleTitle
        criminalScheduleWeeks.clear()
        criminalDraftWeeks.forEach { week ->
            criminalScheduleWeeks.add(LinkedHashMap(week.mapValues { (_, entries) -> entries.toMutableList() }))
        }
        criminalDeferredCharge = ""
        criminalDeferredCases.clear()
        criminalDeferredCases.addAll(criminalDraftDeferredCases)
    }

    private fun startNewCriminalCycle(days: List<Pair<String, String>>) {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Calendar.getInstance().time)
        criminalCycleStartDate = today
        criminalCycleEndDate = criminalCycleDate(today, 0, 4)
        criminalCycleTitle = ""
        criminalDraftCycleTitle = ""
        criminalScheduleWeeks.clear()
        criminalDraftWeeks.clear()
        criminalDeferredCases.clear()
        criminalDraftDeferredCases.clear()
        criminalDeferredCharge = ""
        criminalDraftDeferredCharge = ""
        criminalEditorInputs.clear()
        criminalDeferredEditorInputs.clear()
        scheduleEditing = true
        resizeCriminalWeeks(days)
        showUpdatesPage(false)
    }

    private fun showCriminalCycleDateRangeDialog(days: List<Pair<String, String>>) {
        val selected = Calendar.getInstance()
        runCatching {
            selected.time = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(criminalCycleStartDate)!!
        }
        showCourtDatePicker(selected) { year, month, day ->
            val newStart = Calendar.getInstance().apply {
                set(year, month, day, 0, 0, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val startText = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(newStart.time)
            val ending = Calendar.getInstance().apply {
                time = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(criminalCycleDate(startText, 0, 4))!!
            }
            showCourtDatePicker(ending, minimumDate = newStart.timeInMillis) { endYear, endMonth, endDay ->
                val newEnd = Calendar.getInstance().apply {
                    set(endYear, endMonth, endDay, 0, 0, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                commitCriminalDraftForRangeChange()
                criminalCycleStartDate = startText
                criminalCycleEndDate = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(newEnd.time)
                resizeCriminalWeeks(days)
                saveLocalData()
                showUpdatesPage(false)
            }
        }
    }

    private fun displayCriminalCycleDate(date: String): String =
        runCatching {
            SimpleDateFormat("dd/MM/yyyy", Locale.US).format(
                SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(date)!!
            )
        }.getOrDefault(date)

    private fun criminalDeferredSection(): View = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        addView(criminalDeferredHeader())

        if (scheduleEditing) {
            criminalDeferredChargeInput = null
            criminalDraftDeferredCharge = ""
            val choices = criminalDeferredCaseChoices()
            addView(label(
                languageText("Sélectionnez l'affaire différée", "إختر القضية المؤجلة"),
                16,
                ink,
                true
            ).apply { gravity = Gravity.CENTER }, marginParams(0, 8, 0, 4))
            if (choices.isEmpty()) {
                addView(label(
                    languageText("Aucune affaire dans ce cycle", "لا توجد قضايا في هذه الدورة"),
                    14,
                    muted,
                    false
                ).apply { gravity = Gravity.CENTER }, marginParams(0, 0, 0, 6))
            }
            criminalDeferredEditorInputs.clear()
            criminalDraftDeferredCases.forEach { deferredCase ->
                val labels = mutableListOf(
                    languageText("Choisir une affaire", "إختر القضية المؤجلة")
                )
                labels.addAll(choices.map(::deferredCaseChoiceLabel))
                val selector = Spinner(this@MainActivity, Spinner.MODE_DROPDOWN).apply {
                    adapter = ArrayAdapter(
                        this@MainActivity,
                        android.R.layout.simple_spinner_item,
                        labels
                    ).also { it.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item) }
                    setPadding(dp(8), dp(4), dp(8), dp(4))
                    backgroundTintList = ColorStateList.valueOf(ink)
                    val matchingChoice = choices.indexOfFirst { choice ->
                        if (deferredCase.caseKey.isNotBlank()) {
                            choice.key == deferredCase.caseKey
                        } else {
                            criminalAccusedNames(choice.accused) == criminalAccusedNames(deferredCase.accused)
                        }
                    }
                    setSelection(matchingChoice + 1, false)
                }
                val dateButton = TextView(this@MainActivity).apply {
                    val storedDate = deferredCase.postponementDate
                    text = storedDate.takeIf { it.isNotBlank() }?.let(::displayCriminalCycleDate)
                        ?: languageText("Date du report", "تاريخ التأجيل")
                    tag = storedDate
                    gravity = Gravity.CENTER
                    textSize = 15f
                    setTextColor(ink)
                    minHeight = dp(48)
                    setPadding(dp(12), dp(6), dp(12), dp(6))
                    background = roundedSurface(inputGreen)
                    setOnClickListener {
                        showCriminalPostponementDatePicker(this, tag?.toString().orEmpty())
                    }
                }
                var previousSelection = selector.selectedItemPosition
                selector.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                    override fun onNothingSelected(parent: AdapterView<*>?) = Unit

                    override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                        val selectionChanged = position != previousSelection
                        previousSelection = position
                        if (selectionChanged && position > 0) {
                            showCriminalPostponementDatePicker(dateButton, dateButton.tag?.toString().orEmpty())
                        }
                    }
                }
                criminalDeferredEditorInputs.add(
                    DeferredCriminalRowInputs(selector, dateButton, choices, deferredCase)
                )
                addView(selector, marginParams(0, 0, 0, 4))
                addView(dateButton, marginParams(0, 0, 0, 8))
            }
            addView(actionButton(languageText("+ Ajouter une affaire différée", "+ إضافة قضية مؤجلة")) {
                captureCriminalCycleTitle()
                captureCriminalEditorInputs()
                captureCriminalDeferredInputs()
                criminalDraftDeferredCases.add(DeferredCriminalCase())
                showUpdatesPage(false)
            }.apply { background = roundedSurface(bottomGreen) }, marginParams(0, 6, 0, 0))
        } else {
            criminalDeferredChargeInput = null
            if (criminalDeferredCases.isEmpty()) {
                addView(label(languageText("Aucune affaire différée", "لا توجد قضايا مؤجلة"), 15, muted, false).apply {
                    gravity = Gravity.CENTER
                }, marginParams(0, 8, 0, 0))
            } else {
                addView(criminalDeferredScheduleTable(
                    criminalDeferredCases,
                    snapshotCriminalWeeks(criminalScheduleWeeks),
                    criminalCycleStartDate,
                    criminalCycleEndDate
                ), marginParams(0, 6, 0, 0))
            }
        }
    }

    private fun criminalStatusDisplay(status: String): String = displayAccusedStatus(status)

    private fun criminalStatusColor(status: String): Int = when (canonicalAccusedStatus(status)) {
        "موقوف" -> Color.rgb(220, 62, 62)
        "موقوف لسبب آخر" -> Color.rgb(218, 139, 31)
        else -> Color.rgb(76, 175, 80)
    }

    private fun criminalStatusesSummary(statuses: List<String>): SpannableStringBuilder =
        SpannableStringBuilder().apply {
            statuses.forEachIndexed { index, status ->
                if (index > 0) append("\n")
                val start = length
                append(criminalStatusDisplay(status))
                setSpan(
                    ForegroundColorSpan(criminalStatusColor(status)),
                    start,
                    length,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                )
            }
        }

    private fun criminalEntryStatusSummary(entry: CriminalEntry): SpannableStringBuilder =
        criminalStatusesSummary(criminalEntryStatuses(entry))

    private fun criminalDeferredHeader(): View = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER
        minimumHeight = dp(56)
        setPadding(dp(8), dp(6), dp(8), dp(6))
        applyCardBackground("schedule_header", Color.TRANSPARENT)
        addView(label(languageText("Affaires différées", "القضايا المؤجلة"), 20, ink, true).apply {
            gravity = Gravity.CENTER
        })
    }

    private fun criminalDeferredScheduleTable(
        deferredCases: List<DeferredCriminalCase>,
        weeks: List<LinkedHashMap<String, List<CriminalEntry>>>,
        startDate: String,
        endDate: String
    ): View = HorizontalScrollView(this).apply {
        isHorizontalScrollBarEnabled = false
        layoutDirection = View.LAYOUT_DIRECTION_RTL
        addView(LinearLayout(this@MainActivity).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            addView(scheduleRow().apply {
                layoutDirection = View.LAYOUT_DIRECTION_RTL
                addView(scheduleHeaderLabel("اليوم", "Jour"), scheduleCellParams(130))
                addView(scheduleHeaderLabel("الرقم", "N°"), scheduleCellParams(70))
                addView(scheduleHeaderLabel("المتهم", "Accusé"), scheduleCellParams(190))
                addView(scheduleHeaderLabel("الحالة", "Statut"), scheduleCellParams(150))
                addView(scheduleHeaderLabel("التهمة", "Accusation"), scheduleCellParams(270))
                applyCardBackground("schedule_header", Color.TRANSPARENT)
            })
            val nextNumber = (criminalCaseChoices(weeks, startDate, endDate).maxOfOrNull { it.rowNumber } ?: 0) + 1
            deferredCases.forEachIndexed { index, deferredCase ->
                val dateCell = if (deferredCase.postponementDate.isBlank()) {
                    languageText("Date inconnue", "تاريخ غير محدد")
                } else {
                    displayCriminalCycleDate(deferredCase.postponementDate)
                }
                val statuses = deferredCase.accusedStatuses.ifEmpty { listOf(deferredCase.status) }
                addView(scheduleRow().apply {
                    layoutDirection = View.LAYOUT_DIRECTION_RTL
                    val dayDateCard = LinearLayout(this@MainActivity).apply {
                        orientation = LinearLayout.VERTICAL
                        gravity = Gravity.CENTER
                        setPadding(dp(8), dp(8), dp(8), dp(8))
                        applyCardBackground("schedule_day", bottomGreen)
                        addView(label(
                            if (deferredCase.postponementDate.isBlank()) "" else criminalWeekdayLabel(deferredCase.postponementDate),
                            17,
                            ink,
                            true
                        ).apply { gravity = Gravity.CENTER })
                        addView(label(dateCell, 15, gold, true).apply { gravity = Gravity.CENTER }, marginParams(0, 4, 0, 0))
                    }
                    addView(dayDateCard, LinearLayout.LayoutParams(dp(130), -1).apply {
                        setMargins(dp(12), dp(2), 0, dp(2))
                    })
                    addView(LinearLayout(this@MainActivity).apply {
                        orientation = LinearLayout.HORIZONTAL
                        layoutDirection = View.LAYOUT_DIRECTION_RTL
                        gravity = Gravity.CENTER_VERTICAL
                        setPadding(dp(6), dp(4), dp(6), dp(4))
                        applyCardBackground("schedule_row", Color.WHITE)
                        addView(label("%02d".format(nextNumber + index), 16, ink, true).apply { gravity = Gravity.CENTER }, scheduleCellParams(70))
                        addView(label(criminalAccusedDisplay(deferredCase.accused), 17, ink, false).apply { gravity = Gravity.CENTER }, scheduleCellParams(190))
                        addView(label("", 15, ink, false).apply {
                            text = criminalStatusesSummary(statuses)
                            gravity = Gravity.CENTER
                        }, scheduleCellParams(150))
                        addView(label(deferredCase.charge.ifBlank { languageText("Charge", "التهمة") }, 16, ink, false).apply {
                            gravity = Gravity.CENTER
                        }, scheduleCellParams(270))
                    }, LinearLayout.LayoutParams(-2, -2).apply {
                        setMargins(0, dp(2), dp(2), dp(2))
                    })
                }, marginParams(0, 0, 0, 6))
            }
        })
    }

    private fun archiveCurrentCriminalCycle() {
        if (criminalCycleStartDate.isBlank() || criminalCycleEndDate.isBlank()) return
        criminalCycleArchives.add(
            0,
            CriminalCycleArchive(
                java.util.UUID.randomUUID().toString(),
                criminalCycleTitle.trim(),
                criminalCycleStartDate,
                criminalCycleEndDate,
                snapshotCriminalWeeks(criminalScheduleWeeks),
                criminalDeferredCharge,
                criminalDeferredCases.toList()
            )
        )
        criminalScheduleWeeks.clear()
        criminalDraftWeeks.clear()
        criminalCycleStartDate = ""
        criminalCycleEndDate = ""
        criminalCycleTitle = ""
        criminalDraftCycleTitle = ""
        criminalDeferredCases.clear()
        criminalDraftDeferredCases.clear()
        criminalDeferredCharge = ""
        criminalDraftDeferredCharge = ""
        criminalEditorInputs.clear()
        criminalDeferredEditorInputs.clear()
        scheduleEditing = false
        saveLocalData()
        showUpdatesPage(false)
        showTransientMessage("Cycle archivé", "تمت أرشفة الدورة", success = true)
    }

    private fun showCriminalArchivePage(addToHistory: Boolean = true) {
        if (addToHistory && currentPage != "criminal_archive") pageHistory.add(currentPage)
        currentPage = "criminal_archive"
        val content = pageContent("Archive des cycles criminels", "أرشيف الجنايات")
        content.addView(actionButton(languageText("Retour", "رجوع")) {
            showUpdatesPage(false)
        }, marginParams(0, 0, 0, 10))
        if (criminalCycleArchives.isEmpty()) {
            content.addView(label(languageText("Aucun cycle archivé", "لا توجد دورات مؤرشفة"), 16, muted, false).apply {
                gravity = Gravity.CENTER
            })
        } else {
            criminalCycleArchives.forEach { archive ->
                val title = archive.title.ifBlank { languageText("Cycle sans titre", "دورة بدون عنوان") }
                content.addView(actionButton(
                    "$title\n${displayCriminalCycleDate(archive.startDate)}  -  ${displayCriminalCycleDate(archive.endDate)}"
                ) {
                    showArchivedCriminalCycle(archive)
                }.apply {
                    minHeight = dp(72)
                    maxLines = 3
                }, marginParams(0, 0, 0, 8))
            }
        }
        setContentView(pageWithHeader(ScrollView(this).apply { addView(content) }))
    }

    private fun showArchivedCriminalCycle(archive: CriminalCycleArchive) {
        pageHistory.add("criminal_archive")
        currentPage = "criminal_archive_detail"
        val content = pageContent("Détails du cycle", "تفاصيل الدورة")
        content.addView(actionButton(languageText("Retour", "رجوع")) {
            showCriminalArchivePage(false)
        }, marginParams(0, 0, 0, 10))
        if (archive.title.isNotBlank()) {
            content.addView(label(archive.title, 20, ink, true).apply { gravity = Gravity.CENTER }, marginParams(0, 0, 0, 8))
        }
        content.addView(label(
            languageText(
                "Début : ${displayCriminalCycleDate(archive.startDate)}     Fin : ${displayCriminalCycleDate(archive.endDate)}",
                "البداية: ${displayCriminalCycleDate(archive.startDate)}     النهاية: ${displayCriminalCycleDate(archive.endDate)}"
            ),
            16,
            muted,
            true
        ).apply { gravity = Gravity.CENTER }, marginParams(0, 0, 0, 12))

        val days = listOf("Dimanche" to "الأحد", "Lundi" to "الإثنين", "Mardi" to "الثلاثاء", "Mercredi" to "الأربعاء", "Jeudi" to "الخميس")
        var renderedRows = 0
        archive.weeks.forEachIndexed { weekIndex, week ->
            days.forEachIndexed dayLoop@{ dayIndex, day ->
                val date = criminalCycleDate(archive.startDate, weekIndex, dayIndex)
                if (date > archive.endDate) return@dayLoop
                val entries = week[day.first].orEmpty().filter {
                    it.accused.isNotBlank() || it.charge.isNotBlank() || it.status != "غ موقوف"
                }
                if (entries.isEmpty()) return@dayLoop
                renderedRows += entries.size
                content.addView(label(
                    "${criminalWeekdayLabel(date)} · ${displayCriminalCycleDate(date)}",
                    18,
                    ink,
                    true
                ).apply { gravity = Gravity.CENTER }, marginParams(0, 10, 0, 6))
                content.addView(HorizontalScrollView(this).apply {
                    isHorizontalScrollBarEnabled = false
                    addView(LinearLayout(this@MainActivity).apply {
                        orientation = LinearLayout.VERTICAL
                        addView(scheduleRow().apply {
                            addView(scheduleHeaderLabel("الرقم", "N°"), scheduleCellParams(70))
                            addView(scheduleHeaderLabel("المتهم", "Accusé"), scheduleCellParams(190))
                            addView(scheduleHeaderLabel("الحالة", "Statut"), scheduleCellParams(150))
                            addView(scheduleHeaderLabel("التهمة", "Accusation"), scheduleCellParams(270))
                        })
                        entries.forEachIndexed { entryIndex, entry ->
                            addView(scheduleRow().apply {
                                addView(label("%02d".format(entryIndex + 1), 16, ink, true).apply { gravity = Gravity.CENTER }, scheduleCellParams(70))
                                addView(label(criminalAccusedDisplay(entry.accused), 17, ink, false).apply { gravity = Gravity.CENTER }, scheduleCellParams(190))
                                addView(label("", 15, ink, false).apply {
                                    text = criminalEntryStatusSummary(entry)
                                    gravity = Gravity.CENTER
                                }, scheduleCellParams(150))
                                addView(label(entry.charge.ifBlank { languageText("Charge", "التهمة") }, 16, ink, false).apply { gravity = Gravity.CENTER }, scheduleCellParams(270))
                            })
                        }
                    })
                }, marginParams(0, 0, 0, 8))
            }
        }
        if (renderedRows == 0) {
            content.addView(label(languageText("Aucune donnée enregistrée pour ce cycle", "لا توجد بيانات مسجلة في هذه الدورة"), 15, muted, false).apply {
                gravity = Gravity.CENTER
            }, marginParams(0, 8, 0, 0))
        }
        content.addView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(criminalDeferredHeader())
            if (archive.deferredCases.isEmpty()) {
                addView(label(languageText("Aucune affaire différée", "لا توجد قضايا مؤجلة"), 15, muted, false).apply { gravity = Gravity.CENTER }, marginParams(0, 6, 0, 0))
            } else {
                addView(criminalDeferredScheduleTable(
                    archive.deferredCases,
                    archive.weeks,
                    archive.startDate,
                    archive.endDate
                ), marginParams(0, 6, 0, 0))
            }
        }, marginParams(0, 12, 0, 10))
        setContentView(pageWithHeader(ScrollView(this).apply { addView(content) }))
    }

    private fun criminalCycleDate(startDate: String, weekIndex: Int, dayIndex: Int): String =
        runCatching {
            val calendar = Calendar.getInstance().apply {
                time = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(startDate)!!
            }
            while (!isCriminalWorkingDay(calendar)) calendar.add(Calendar.DAY_OF_YEAR, 1)
            var remainingDays = weekIndex * 5 + dayIndex
            while (remainingDays > 0) {
                calendar.add(Calendar.DAY_OF_YEAR, 1)
                if (isCriminalWorkingDay(calendar)) remainingDays--
            }
            SimpleDateFormat("yyyy-MM-dd", Locale.US).format(calendar.time)
        }.getOrDefault(startDate)

    private fun isCriminalWorkingDay(calendar: Calendar): Boolean =
        calendar.get(Calendar.DAY_OF_WEEK) != Calendar.FRIDAY &&
            calendar.get(Calendar.DAY_OF_WEEK) != Calendar.SATURDAY

    private fun criminalAccusedNames(value: String): List<String> =
        value.split(Regex("\\s*\\|\\|\\s*|\\r?\\n")).map { it.trim() }.filter { it.isNotBlank() }

    private fun criminalAccusedDisplay(value: String): String =
        criminalAccusedNames(value).joinToString("\n").ifBlank { languageText("Accusé", "المتهم") }

    private fun criminalDeferredCaseChoices(): List<DeferredCriminalCaseChoice> =
        criminalCaseChoices(
            criminalDraftWeeks.map { week -> week.mapValues { (_, entries) -> entries.toList() } },
            criminalCycleStartDate,
            criminalCycleEndDate
        )

    private fun criminalCaseChoices(
        weeks: List<Map<String, List<CriminalEntry>>>,
        startDate: String,
        endDate: String
    ): List<DeferredCriminalCaseChoice> {
        val days = listOf("Dimanche", "Lundi", "Mardi", "Mercredi", "Jeudi")
        val choices = mutableListOf<DeferredCriminalCaseChoice>()
        weeks.forEachIndexed { weekIndex, week ->
            val previousWeeksCount = weeks.take(weekIndex).sumOf { previousWeek ->
                previousWeek.values.sumOf { it.size }
            }
            days.forEachIndexed { dayIndex, day ->
                val date = criminalCycleDate(startDate, weekIndex, dayIndex)
                if (date < startDate || date > endDate) return@forEachIndexed
                val previousDaysCount = days.take(dayIndex).sumOf { previousDay ->
                    week[previousDay].orEmpty().size
                }
                week[day].orEmpty().forEachIndexed { entryIndex, entry ->
                    val rowNumber = previousWeeksCount + previousDaysCount + entryIndex + 1
                    if (entry.accused.isNotBlank()) {
                        choices.add(
                            DeferredCriminalCaseChoice(
                                key = entry.id,
                                rowNumber = rowNumber,
                                accused = entry.accused,
                                status = criminalEntryStatuses(entry).firstOrNull() ?: entry.status,
                                statuses = criminalEntryStatuses(entry),
                                charge = entry.charge
                            )
                        )
                    }
                }
            }
        }
        return choices
    }

    private fun deferredCaseChoiceLabel(choice: DeferredCriminalCaseChoice): String {
        val details = listOf(criminalAccusedDisplay(choice.accused), choice.charge.trim())
            .filter { it.isNotBlank() }
            .joinToString(" · ")
        return languageText(
            "N°%02d · %s".format(choice.rowNumber, details),
            "رقم %02d · %s".format(choice.rowNumber, details)
        )
    }

    private fun showCriminalPostponementDatePicker(dateView: TextView, currentDate: String) {
        val selected = Calendar.getInstance()
        runCatching {
            selected.time = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(currentDate)!!
        }
        showCourtDatePicker(selected) { year, month, day ->
            val date = Calendar.getInstance().apply {
                set(year, month, day, 0, 0, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val storedDate = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(date.time)
            dateView.tag = storedDate
            dateView.text = displayCriminalCycleDate(storedDate)
        }
    }

    private fun snapshotCriminalWeeks(
        weeks: List<LinkedHashMap<String, MutableList<CriminalEntry>>>
    ): List<LinkedHashMap<String, List<CriminalEntry>>> = weeks.map { week ->
        LinkedHashMap<String, List<CriminalEntry>>().apply {
            week.forEach { (day, entries) -> put(day, entries.toList()) }
        }
    }

    private fun criminalWeeksToJson(weeks: List<Map<String, List<CriminalEntry>>>): JSONArray =
        JSONArray().apply {
            weeks.forEach { week ->
                put(JSONObject().apply {
                    put("days", JSONObject().apply {
                        week.forEach { (day, entries) ->
                            put(day, JSONArray().apply {
                                entries.forEach { entry ->
                                    put(JSONObject().apply {
                                        put("accused", entry.accused)
                                        put("status", entry.status)
                                        put("charge", entry.charge)
                                        put("accusedStatuses", JSONArray(entry.accusedStatuses))
                                        put("id", entry.id)
                                    })
                                }
                            })
                        }
                    })
                })
            }
        }

    private fun parseCriminalWeeks(weeks: JSONArray): List<LinkedHashMap<String, List<CriminalEntry>>> =
        List(weeks.length()) { weekIndex ->
            val weekObject = weeks.getJSONObject(weekIndex)
            val days = weekObject.optJSONObject("days") ?: JSONObject()
            LinkedHashMap<String, List<CriminalEntry>>().apply {
                days.keys().forEach { day ->
                    val entries = days.getJSONArray(day)
                    put(day, List(entries.length()) { entryIndex ->
                        val entry = entries.getJSONObject(entryIndex)
                        CriminalEntry(
                            entry.optString("accused"),
                            entry.optString("status"),
                            entry.optString("charge"),
                            parseCriminalAccusedStatuses(entry),
                            entry.optString("id").ifBlank { java.util.UUID.randomUUID().toString() }
                        )
                    })
                }
            }
        }

    private fun parseCriminalAccusedStatuses(entry: JSONObject): List<String> {
        val statuses = entry.optJSONArray("accusedStatuses") ?: return emptyList()
        return List(statuses.length()) { index -> canonicalAccusedStatus(statuses.optString(index)) }
    }

    private fun criminalEntryStatuses(entry: CriminalEntry): List<String> {
        val accusedCount = criminalAccusedNames(entry.accused).size
        val count = accusedCount.coerceAtLeast(1)
        return List(count) { index ->
            canonicalAccusedStatus(entry.accusedStatuses.getOrNull(index) ?: entry.status)
        }
    }

    private fun captureCriminalEditorInputs() {
        criminalEditorInputs.forEach { (weekIndex, dayInputs) ->
            if (weekIndex !in criminalDraftWeeks.indices) return@forEach
            val week = linkedMapOf<String, MutableList<CriminalEntry>>()
            dayInputs.forEach { (day, inputs) ->
                week[day] = inputs.map { row ->
                    val accusedWithIndexes = row.accused.mapIndexedNotNull { index, input ->
                        input.text.toString().trim().takeIf { it.isNotBlank() }?.let { it to index }
                    }
                    val accused = accusedWithIndexes.joinToString(" || ") { it.first }
                    val storedStatuses = accusedWithIndexes.map { (_, index) ->
                        row.statuses.getOrNull(index)?.let { statusView ->
                            canonicalAccusedStatus(statusView.tag?.toString() ?: statusView.text.toString())
                        } ?: "غ موقوف"
                    }
                    val storedStatus = storedStatuses.firstOrNull() ?: "غ موقوف"
                    CriminalEntry(accused, storedStatus, row.charge.text.toString(), storedStatuses, row.entryId)
                }.filter { it.accused.isNotBlank() }.toMutableList()
            }
            criminalDraftWeeks[weekIndex] = week
        }
    }

    private fun resizeCriminalWeeks(days: List<Pair<String, String>>) {
        val format = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val start = runCatching { format.parse(criminalCycleStartDate)!! }.getOrNull() ?: return
        val end = runCatching { format.parse(criminalCycleEndDate)!! }.getOrNull() ?: start
        val cursor = Calendar.getInstance().apply { time = start }
        val endCalendar = Calendar.getInstance().apply { time = end }
        var workingDays = 0
        while (!cursor.after(endCalendar)) {
            if (isCriminalWorkingDay(cursor)) workingDays++
            cursor.add(Calendar.DAY_OF_YEAR, 1)
        }
        val weekCount = ((workingDays + 4) / 5).coerceAtLeast(1)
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
        val dayInputs = linkedMapOf<String, MutableList<CriminalRowInputs>>()
        criminalEditorInputs[weekIndex] = dayInputs
        val table = LinearLayout(this@MainActivity).apply { orientation = LinearLayout.VERTICAL; layoutDirection = View.LAYOUT_DIRECTION_RTL }
        fun addEntry(day: Pair<String, String>, entry: CriminalEntry, cards: LinearLayout) {
            val row = scheduleRow().apply {
                val previousWeeks = criminalDraftWeeks.take(weekIndex).sumOf { week -> week.values.sumOf { it.size } }
                val previousDays = days.take(days.indexOf(day)).sumOf { previousDay -> draft[previousDay.first].orEmpty().size }
                val number = label("%02d".format(previousWeeks + previousDays + (dayInputs[day.first]?.size ?: 0) + 1), 18, green, true).apply { gravity = Gravity.CENTER }
                val accusedInputs = mutableListOf<EditText>()
                val statusInputs = mutableListOf<TextView>()
                val statusColumn = LinearLayout(this@MainActivity).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER
                }
                val accusedNames = criminalAccusedNames(entry.accused)
                val savedStatuses = criminalEntryStatuses(entry)
                fun addAccusedInput(value: String, statusValue: String = "غ موقوف"): EditText {
                    val input = scheduleInput(languageText("Accusé", "المتهم"), value)
                    accusedInputs.add(input)
                    val statusView = statusInput(languageText("Statut", "الحالة"), statusValue, scheduleEditing) { }
                    statusInputs.add(statusView)
                    statusColumn.addView(statusView, LinearLayout.LayoutParams(-1, dp(44)).apply {
                        setMargins(0, 0, 0, dp(4))
                    })
                    return input
                }
                val accused = if (scheduleEditing) LinearLayout(this@MainActivity).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER_HORIZONTAL
                    fun addAccusedField(value: String, statusValue: String) {
                        val input = addAccusedInput(value, statusValue)
                        addView(input, LinearLayout.LayoutParams(-1, dp(44)).apply {
                            setMargins(0, 0, 0, dp(4))
                        })
                    }
                    accusedNames.ifEmpty { listOf("") }.forEachIndexed { index, name ->
                        addAccusedField(name, savedStatuses.getOrElse(index) { "غ موقوف" })
                    }
                    addView(actionButton(languageText("+ Accusé", "+ متهم")) {
                        addAccusedField("", "غ موقوف")
                        accusedInputs.last().requestFocus()
                    }.apply {
                        textSize = 12f
                        setTextColor(ink)
                        background = roundedSurface(bottomGreen)
                    }, LinearLayout.LayoutParams(-1, dp(38)))
                } else {
                    val names = accusedNames.ifEmpty { listOf(languageText("Accusé", "المتهم")) }
                    val readOnlyAccused = LinearLayout(this@MainActivity).apply {
                        orientation = LinearLayout.VERTICAL
                        gravity = Gravity.CENTER_HORIZONTAL
                        names.forEach { name ->
                            addView(label(name, 20, ink, false).apply {
                                gravity = Gravity.CENTER
                                setSingleLine(true)
                            }, LinearLayout.LayoutParams(-1, dp(44)).apply {
                                setMargins(0, 0, 0, dp(4))
                            })
                        }
                    }
                    savedStatuses.forEachIndexed { index, statusValue ->
                        val statusLabel = label("", 15, ink, false).apply {
                            text = criminalStatusesSummary(listOf(statusValue))
                            gravity = Gravity.CENTER
                            setSingleLine(true)
                        }
                        statusInputs.add(statusLabel)
                        statusColumn.addView(statusLabel, LinearLayout.LayoutParams(-1, dp(44)).apply {
                            setMargins(0, 0, 0, dp(4))
                        })
                    }
                    readOnlyAccused
                }
                val charge = if (scheduleEditing) EditText(this@MainActivity).apply { hint = languageText("Charge", "التهمة"); setText(entry.charge); minLines = 3; gravity = Gravity.TOP; textSize = 18f; background = roundedSurface(inputGreen); setTextColor(ink); setHintTextColor(ink); setPadding(dp(8), dp(6), dp(8), dp(6)) } else label(entry.charge.ifBlank { languageText("Charge", "التهمة") }, 18, ink, false).apply { gravity = Gravity.CENTER }
                if (scheduleEditing) accusedInputs.forEach { input ->
                    input.imeOptions = EditorInfo.IME_ACTION_DONE
                    input.setOnEditorActionListener { _, actionId, event ->
                        val enterPressed = actionId == EditorInfo.IME_ACTION_DONE ||
                            actionId == EditorInfo.IME_ACTION_GO ||
                            actionId == EditorInfo.IME_ACTION_NEXT ||
                            (event?.keyCode == KeyEvent.KEYCODE_ENTER && event.action == KeyEvent.ACTION_UP)
                        if (!enterPressed) {
                            false
                        } else {
                            val nextEntry = CriminalEntry(status = "غ موقوف", charge = (charge as EditText).text.toString())
                            draft.getOrPut(day.first) { mutableListOf() }.add(nextEntry)
                            addEntry(day, nextEntry, cards)
                            dayInputs[day.first]?.lastOrNull()?.accused?.firstOrNull()?.requestFocus()
                            true
                        }
                    }
                }
                addView(number, scheduleCellParams(70)); addView(accused, scheduleCellParams(190)); addView(statusColumn, scheduleCellParams(150)); addView(charge, scheduleCellParams(270))
                dayInputs.getOrPut(day.first) { mutableListOf() }.add(CriminalRowInputs(entry.id, accusedInputs, statusInputs, charge))
            }
            cards.addView(LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(8), dp(8), dp(8), dp(8))
                if (cards.childCount == 0) minimumHeight = dp(96)
                applyCardBackground("schedule_row", Color.WHITE)
                elevation = 0f
                addView(row)
            }, LinearLayout.LayoutParams(-1, -2).apply { setMargins(0, 0, 0, dp(8)) })
        }
        table.addView(HorizontalScrollView(this@MainActivity).apply {
            isHorizontalScrollBarEnabled = false
            setPadding(dp(8), dp(8), dp(8), dp(8))
            setBackgroundColor(Color.TRANSPARENT)
            addView(scheduleRow().apply {
                addView(scheduleHeaderLabel("اليوم", "Jour"), scheduleCellParams(130))
                addView(scheduleHeaderLabel("الرقم", "N°"), scheduleCellParams(70))
                addView(scheduleHeaderLabel("المتهم", "Accusé"), scheduleCellParams(190))
                addView(scheduleHeaderLabel("الحالة", "Statut"), scheduleCellParams(150))
                addView(scheduleHeaderLabel("التهمة", "Accusation"), scheduleCellParams(270))
                applyCardBackground("schedule_header", Color.TRANSPARENT)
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
                    applyCardBackground("schedule_day", bottomGreen)
                    elevation = 0f
                    addView(criminalDayLabel(criminalDate(weekIndex, dayIndex)))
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
                addView(scheduleEditActionButton(languageText("+ Ajouter", "إضافة")) {
                    val newEntry = CriminalEntry()
                    draft.getOrPut(day.first) { mutableListOf() }.add(newEntry)
                    addEntry(day, newEntry, cards)
                }, LinearLayout.LayoutParams(0, dp(48), 1f))
                addView(actionButton(languageText("- Annuler", "إلغاء")) {
                    if (cards.childCount > 0) { cards.removeViewAt(cards.childCount - 1); dayInputs[day.first]?.removeLastOrNull(); draft[day.first]?.removeLastOrNull() }
                }.apply { background = exactThemeAsset("button_red_cancel") ?: roundedSurface(Color.rgb(183, 55, 55)) }, marginWeightParams(8, 1f))
            }, marginParams(0, 4, 0, 0))
            val hasNextDayInWeek = (dayIndex + 1 until days.size).any { nextDayIndex ->
                criminalDayIsWithinEnd(weekIndex, nextDayIndex)
            }
            val hasNextDayInCycle = ((weekIndex + 1) until criminalDraftWeeks.size).any { nextWeekIndex ->
                days.indices.any { nextDayIndex -> criminalDayIsWithinEnd(nextWeekIndex, nextDayIndex) }
            }
            if (hasNextDayInWeek || hasNextDayInCycle) {
                table.addView(View(this@MainActivity).apply {
                    setBackgroundColor(Color.argb(70, 119, 136, 105))
                }, LinearLayout.LayoutParams(-1, dp(1)).apply {
                    setMargins(0, dp(4), 0, dp(4))
                })
            }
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
        applyCardBackground("schedule_header", Color.TRANSPARENT)
    }

    private fun scheduleHeaderLabel(arabic: String, french: String): View = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER
        addView(label(languageText(french, arabic), 20, ink, true).apply { gravity = Gravity.CENTER })
    }

    private fun scheduleDay(day: Pair<String, String>, data: ScheduleDay, count: Int, isTribunal: Boolean, draft: LinkedHashMap<String, ScheduleDay>): View = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        tag = "schedule_day:${day.first}"
        val dayContainer = this
        val entries = data.entries
        val cards = LinearLayout(this@MainActivity).apply { orientation = LinearLayout.VERTICAL; tag = "schedule_cards" }
        val dayLabelCard = LinearLayout(this@MainActivity).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(8), dp(8), dp(8))
            applyCardBackground("schedule_day", Color.WHITE)
            elevation = dp(2).toFloat()
            addView(label(languageText(day.first, day.second), 20, ink, true).apply { gravity = Gravity.CENTER })
        }
        addView(HorizontalScrollView(this@MainActivity).apply {
            isHorizontalScrollBarEnabled = false
            addView(LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.HORIZONTAL
                addView(dayLabelCard, LinearLayout.LayoutParams(dp(130), -1).apply { setMargins(dp(12), 0, 0, 0) })
                addView(cards)
            }.apply { tag = "schedule_day_content" })
            tag = "schedule_day_scroll"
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
                applyCardBackground("schedule_row", Color.WHITE)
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
            addView(scheduleEditActionButton("+") {
                captureScheduleDay(dayContainer, day.first, isTribunal, draft)?.let { draft[day.first] = it }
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
                background = exactThemeAsset("+_button_modifier_emploi_de_temp_page") ?: roundedSurface(Color.rgb(183, 55, 55))
                setTextColor(if (maktabiDarkMode) ink else Color.BLACK)
            }, LinearLayout.LayoutParams(dp(100), dp(48)))
            addView(actionButton("-") {
                captureScheduleDay(dayContainer, day.first, isTribunal, draft)?.let { draft[day.first] = it }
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
                background = exactThemeAsset("-_button_modifier_emploi_de_temp_page") ?: roundedSurface(Color.rgb(183, 55, 55))
                setTextColor(if (maktabiDarkMode) ink else Color.BLACK)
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
        if (!isTribunal) addView(scheduleCompositionInputs(data.panel, data.panel2, data.panel3).apply { tag = "schedule_composition" }, scheduleCellParams())
        addView(scheduleNameField(if (isTribunal) languageText("Président de section", "رئيس القسم") else languageText("Président de chambre suppléant", "رئيس الغرفة المستخلف"), data.substituteHead).apply { tag = "schedule_substitute_head" }, scheduleCellParams())
        addView(scheduleNameField(languageText("Suppléant", "المستخلف"), data.substitute).apply { tag = "schedule_substitute" }, scheduleCellParams())
    }

    private fun scheduleEntryRow(entry: ScheduleEntry, includeDay: Boolean = true, isTribunal: Boolean = false): View = scheduleRow().apply {
        if (includeDay) addView(View(this@MainActivity), scheduleCellParams(90))
        addView(scheduleRoomInputs(entry), scheduleCellParams())
        if (!isTribunal) addView(scheduleCompositionInputs(entry.panel, entry.panel2, entry.panel3).apply { tag = "schedule_composition" }, scheduleCellParams())
        addView(scheduleNameField(if (isTribunal) languageText("Président de section", "رئيس القسم") else languageText("Président de chambre suppléant", "رئيس الغرفة المستخلف"), entry.substituteHead).apply { tag = "schedule_substitute_head" }, scheduleCellParams())
        addView(scheduleNameField(languageText("Suppléant", "المستخلف"), entry.substitute).apply { tag = "schedule_substitute" }, scheduleCellParams())
    }

    private fun dayLabel(day: Pair<String, String>): View = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER
        val dayColor = ink
        addView(label(languageText(day.first, day.second), 22, dayColor, true).apply { gravity = Gravity.CENTER })
    }

    private fun criminalDayLabel(date: String): View = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER
        val dayColor = ink
        addView(label(criminalWeekdayLabel(date), 20, dayColor, true).apply { gravity = Gravity.CENTER })
        addView(label(date, 16, gold, true).apply { gravity = Gravity.CENTER }, marginParams(0, 6, 0, 0))
    }

    private fun criminalWeekdayLabel(date: String): String {
        val dateFormat = if (date.contains('/')) "dd/MM/yyyy" else "yyyy-MM-dd"
        val weekday = runCatching {
            Calendar.getInstance().apply {
                time = SimpleDateFormat(dateFormat, Locale.US).parse(date)!!
            }.get(Calendar.DAY_OF_WEEK)
        }.getOrDefault(Calendar.SUNDAY)
        val days = listOf(
            "Dimanche" to "الأحد",
            "Lundi" to "الإثنين",
            "Mardi" to "الثلاثاء",
            "Mercredi" to "الأربعاء",
            "Jeudi" to "الخميس",
            "Vendredi" to "الجمعة",
            "Samedi" to "السبت"
        )
        val (french, arabic) = days[(weekday - Calendar.SUNDAY).coerceIn(0, days.lastIndex)]
        return languageText(french, arabic)
    }

    private fun criminalDate(weekIndex: Int, dayIndex: Int): String {
        return displayCriminalCycleDate(criminalCycleDate(criminalCycleStartDate, weekIndex, dayIndex))
    }

    private fun criminalDisplayEndDate(): String {
        return runCatching {
            SimpleDateFormat("dd/MM/yyyy", Locale.US).format(SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(criminalCycleEndDate)!!)
        }.getOrDefault("31/12/9999")
    }

    private fun criminalDayIsWithinEnd(weekIndex: Int, dayIndex: Int): Boolean {
        val format = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val start = runCatching { format.parse(criminalCycleStartDate)!!.time }.getOrNull() ?: return false
        val end = runCatching { format.parse(criminalCycleEndDate)!!.time }.getOrNull() ?: return false
        val current = runCatching {
            format.parse(criminalCycleDate(criminalCycleStartDate, weekIndex, dayIndex))!!.time
        }.getOrNull() ?: return false
        return current in start..end
    }

    private fun scheduleRow(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        minimumHeight = dp(64)
    }

    private fun scheduleCellParams(width: Int = 150): LinearLayout.LayoutParams = LinearLayout.LayoutParams(dp(width), -2).apply {
        setMargins(dp(2), dp(2), dp(2), dp(2))
        gravity = Gravity.CENTER_VERTICAL
    }

    private fun scheduleInput(hint: String, value: String, type: Int = InputType.TYPE_CLASS_TEXT): EditText = EditText(this).apply {
        this.hint = hint
        setText(value)
        inputType = type
        textSize = 20f
        setSingleLine(true)
        isEnabled = scheduleEditing
        setPadding(dp(8), 0, dp(8), 0)
        gravity = Gravity.CENTER
        background = roundedSurface(accentColor())
    }

    private fun choiceAdapter(values: List<String>): ArrayAdapter<String> = object : ArrayAdapter<String>(this, android.R.layout.simple_dropdown_item_1line, values) {
        override fun getView(position: Int, convertView: View?, parent: android.view.ViewGroup): View {
            val item = super.getView(position, convertView, parent) as TextView
            item.gravity = Gravity.CENTER
            item.setTextColor(ink)
            return item
        }
    }

    private fun canonicalAccusedStatus(value: String): String = when (value.trim().lowercase(Locale.ROOT)) {
        "موقوف", "m", "détenu", "detenu" -> "موقوف"
        "موقوف لسبب آخر", "détenu pour autre motif", "detenu pour autre motif" -> "موقوف لسبب آخر"
        else -> "غ موقوف"
    }

    private fun displayAccusedStatus(value: String): String = when (canonicalAccusedStatus(value)) {
        "موقوف" -> languageText("Détenu", "موقوف")
        "موقوف لسبب آخر" -> languageText("Détenu pour autre motif", "موقوف لسبب آخر")
        else -> languageText("Non détenu", "غير موقوف")
    }

    private fun statusInput(hint: String, value: String, allowToggle: Boolean = true, onChanged: (String) -> Unit): TextView = TextView(this).apply {
        this.hint = hint
        var arabicStatus = canonicalAccusedStatus(value)
        fun visibleStatus(status: String): String = displayAccusedStatus(status)
        text = visibleStatus(arabicStatus)
        tag = arabicStatus
        textSize = 16f
        gravity = Gravity.CENTER_VERTICAL or Gravity.CENTER_HORIZONTAL
        minHeight = dp(48)
        setTextColor(ink)
        fun applyStatusBackground() {
            val asset = when (arabicStatus) {
                "موقوف" -> themeAsset("button_status_detained_case_page")
                "غ موقوف" -> themeAsset("button_status_not_detained_case_page")
                else -> null
            }
            val fallbackColor = when (arabicStatus) {
                "موقوف" -> Color.rgb(220, 62, 62)
                "موقوف لسبب آخر" -> Color.rgb(218, 139, 31)
                else -> Color.rgb(76, 175, 80)
            }
            background = asset ?: roundedSurface(fallbackColor)
        }
        applyStatusBackground()
        setOnClickListener {
            if (!allowToggle) return@setOnClickListener
            val statuses = listOf("غ موقوف", "موقوف", "موقوف لسبب آخر")
            val nextStatus = statuses[(statuses.indexOf(arabicStatus) + 1) % statuses.size]
            arabicStatus = nextStatus
            text = visibleStatus(nextStatus)
            tag = nextStatus
            setTextColor(ink)
            applyStatusBackground()
            onChanged(nextStatus)
        }
        isClickable = allowToggle
        isFocusable = allowToggle
        setPadding(dp(12), dp(4), dp(12), dp(4))
    }

    private fun scheduleField(hint: String, value: String): View = if (scheduleEditing) scheduleInput(hint, value) else label(value.ifBlank { hint }, 20, ink, false).apply { gravity = Gravity.CENTER }

    private fun scheduleCompositionInputs(first: String, second: String, third: String): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        addView(scheduleNameField(languageText("Composition 1", "التشكيلة 1"), first, true))
        addView(scheduleNameField(languageText("Composition 2", "التشكيلة 2"), second), marginParams(0, 4, 0, 0))
        addView(scheduleNameField(languageText("Composition 3", "التشكيلة 3"), third), marginParams(0, 4, 0, 0))
    }

    private fun scheduleNameField(hint: String, value: String, bold: Boolean = false): View = if (scheduleEditing) {
        scheduleNameInput(hint, value, bold)
    } else {
        label(value.ifBlank { hint }, 20, ink, bold).apply { gravity = Gravity.CENTER }
    }

    private fun scheduleNameInput(hint: String, value: String, bold: Boolean): AutoCompleteTextView = AutoCompleteTextView(this).apply {
        this.hint = hint
        setText(value, false)
        val judgeAdapter = choiceAdapter(scheduleJudgeNames())
        setAdapter(judgeAdapter)
        threshold = 1
        inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_WORDS
        isEnabled = true
        textSize = 20f
        typeface = fontTypefaceForLanguage(bold, currentLanguage())
        setSingleLine(true)
        setPadding(dp(8), 0, dp(8), 0)
        gravity = Gravity.CENTER
        setTextColor(ink)
        setHintTextColor(muted)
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
        tag = "schedule_room_inputs"
        visibility = View.VISIBLE
        if (scheduleEditing) {
            addView(scheduleTypeInput(entry.section, languageText("Type 1", "النوع 1")).apply { tag = "schedule_section_1" })
            addView(scheduleTypeInput(entry.section2, languageText("Type 2 (optionnel)", "النوع 2 (اختياري)")).apply { tag = "schedule_section_2" }, marginParams(0, 4, 0, 0))
            addView(scheduleTypeInput(entry.section3, languageText("Type 3 (optionnel)", "النوع 3 (اختياري)")).apply { tag = "schedule_section_3" }, marginParams(0, 4, 0, 0))
            addView(scheduleTypeInput(entry.section4, languageText("Type 4 (optionnel)", "النوع 4 (اختياري)")).apply { tag = "schedule_section_4" }, marginParams(0, 4, 0, 0))
            addView(scheduleTimeInput(entry.time, entry.timeMode, entry.clockTime).apply { tag = "schedule_time" }, marginParams(0, 4, 0, 0))
            addView(LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                addView(label(languageText("Salle :", "القاعة :"), 20, ink, true), LinearLayout.LayoutParams(dp(58), -2))
                addView(roomChoiceInput(entry.room).apply { tag = "schedule_room" }, LinearLayout.LayoutParams(0, -2, 1f))
            }, marginParams(0, 4, 0, 0))
        } else {
            addView(scheduleText(displayScheduleType(entry.section).ifBlank { languageText("Type", "النوع") }))
            if (entry.section2.isNotBlank()) addView(scheduleText(displayScheduleType(entry.section2)), marginParams(0, 4, 0, 0))
            if (entry.section3.isNotBlank()) addView(scheduleText(displayScheduleType(entry.section3)), marginParams(0, 4, 0, 0))
            if (entry.section4.isNotBlank()) addView(scheduleText(displayScheduleType(entry.section4)), marginParams(0, 4, 0, 0))
            addView(scheduleText("${languageText("Heure", "الوقت")} : ${scheduleAudienceTime(entry)}"), marginParams(0, 4, 0, 0))
            val roomValue = displayScheduleRoom(entry.room).ifBlank { languageText("Lieu", "المكان") }
            addView(scheduleText("${languageText("Lieu", "المكان")} : ${roomValue}"), marginParams(0, 4, 0, 0))
        }
    }

    private fun scheduleAudienceTime(entry: ScheduleEntry): String {
        val parts = entry.time.split(" / ", limit = 2)
        val mode = entry.timeMode.takeIf(::isScheduleMode).orEmpty()
            .ifBlank { parts.firstOrNull()?.takeIf(::isScheduleMode).orEmpty() }
        val clock = entry.clockTime.ifBlank {
            if (parts.size > 1 && isScheduleMode(parts[0])) {
                parts[1]
            } else {
                entry.time.takeUnless(::isScheduleMode).orEmpty()
            }
        }
        val values = listOf(
            displayScheduleTime(clock).ifBlank { "--:--" },
            displayScheduleTime(mode).takeIf { mode.isNotBlank() }
        )
        return values.filterNotNull().joinToString(" ")
    }

    private fun isScheduleMode(value: String): Boolean =
        value in setOf("كل 15 يوم", "طيلة اليوم", "Tous les 15 jours", "Toute la journée")

    private fun scheduleText(value: String): TextView = label(value, 20, ink, false).apply { gravity = Gravity.CENTER; setPadding(dp(4), dp(6), dp(4), dp(6)) }

    private fun displayScheduleType(value: String): String {
        val legacyParts = value.trim().split(Regex("\\s{2,}"))
        val displayValue = when {
            legacyParts.size > 1 -> legacyParts.last().trim()
            value.trim() == "غير ذلك autre" -> "غير ذلك"
            else -> value.trim()
        }
        if (displayValue == "شؤون الأسرة" || displayValue == "Affaires familiales") {
            return languageText("Affaires familiales", "شؤون الأسرة")
        }
        val branchLabels = mapOf(
            "personalstatus" to ("État civil" to "أحوال شخصية"),
            "personalstatus1" to ("État civil 1" to "أحوال شخصية1"),
            "personalstatus2" to ("État civil 2" to "أحوال شخصية2"),
            "جنح" to ("Délits" to "جنح"),
            "جنح1" to ("Délits 1" to "جنح1"),
            "جنح2" to ("Délits 2" to "جنح2"),
            "جنح3" to ("Délits 3" to "جنح3"),
            "جنح4" to ("Délits 4" to "جنح4"),
            "احوالالشخصية" to ("État civil" to "أحوال شخصية"),
            "احوالالشخصية1" to ("État civil 1" to "أحوال شخصية1"),
            "احوالالشخصية2" to ("État civil 2" to "أحوال شخصية2")
        )
        branchLabels[ScheduleInfoMatcher.typeKey(displayValue)]?.let { labels ->
            return if (currentLanguage() == LANG_FR) labels.first else labels.second
        }
        if (currentLanguage() != LANG_FR) return displayValue
        return mapOf(
            "شؤون الأسرة" to "Affaires familiales",
            "استعجالي عادي" to "Référé ordinaire",
            "استعجالي شؤون الأسرة" to "Référé familial",
            "استعجالي تجاري" to "Référé commercial",
            "استعجالي اجتماعي" to "Référé social",
            "مدني" to "Civil", "عقاري" to "Immobilier", "أحوال شخصية" to "État civil",
            "اجتماعي" to "Social", "استعجالي" to "Référé", "مخالفات" to "Contraventions",
            "جنح" to "Délits", "تجاري" to "Commercial", "بيوع عقارية" to "Ventes immobilières",
            "اشكالات التنفيذ" to "Difficultés d'exécution", "غرفة الاتهام" to "Chambre d'accusation",
            "غرفة تطبيق العقوبات" to "Application des peines", "جنايات" to "Criminel",
            "أحداث" to "Mineurs", "إداري" to "Administratif", "استدعاء مباشر" to "Citation directe",
            "مثول فوري" to "Comparution immédiate", "تحقيق" to "Instruction", "غير ذلك" to "Autre"
        )[displayValue] ?: displayValue
    }

    private fun displayScheduleTime(value: String): String {
        if (currentLanguage() != LANG_FR) return value
        return value.replace("كل 15 يوم", "Tous les 15 jours").replace("طيلة اليوم", "Toute la journée")
    }

    private fun displayScheduleRoom(value: String): String {
        if (currentLanguage() != LANG_FR) return value
        return mapOf(
            "القاعة 1" to "Salle 1", "القاعة 2" to "Salle 2", "القاعة 3" to "Salle 3", "القاعة 4" to "Salle 4",
            "مكتب رئيس المحكمة" to "Bureau du président du tribunal", "مكتب رئيس المجلس" to "Bureau du président du cour"
        )[value] ?: value
    }

    private fun scheduleTimeInput(value: String, savedMode: String = "", savedClockTime: String = ""): View = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        val parts = value.split(" / ", limit = 2)
        val legacyMode = parts.firstOrNull()?.takeIf(::isScheduleMode).orEmpty()
        val modeValue = savedMode.takeIf(::isScheduleMode).orEmpty().ifBlank { legacyMode }
        val clockValue = savedClockTime.ifBlank {
            if (parts.size > 1 && legacyMode.isNotBlank()) parts[1]
            else value.takeUnless(::isScheduleMode).orEmpty()
        }
        val mode = AutoCompleteTextView(this@MainActivity).apply {
            hint = languageText("Type de temps", "نوع التوقيت")
            val localizedMode = if (currentLanguage() == LANG_FR) when (modeValue) {
                "كل 15 يوم" -> "Tous les 15 jours"
                "طيلة اليوم" -> "Toute la journée"
                else -> modeValue
            } else modeValue
            setText(localizedMode, false)
            textSize = 18f
            typeface = fontTypefaceForLanguage(true, currentLanguage())
            setSingleLine(true)
            inputType = InputType.TYPE_NULL
            isFocusable = false
            isEnabled = scheduleEditing
            setTextColor(ink)
            gravity = Gravity.CENTER
            val modes = if (currentLanguage() == LANG_FR) listOf("Tous les 15 jours", "Toute la journée") else listOf("كل 15 يوم", "طيلة اليوم")
            setAdapter(choiceAdapter(modes))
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
                TimePickerDialog(
                    this@MainActivity,
                    { _, hour, minute ->
                        text = "%02d:%02d".format(hour, minute)
                        setTextColor(ink)
                    },
                    now.get(Calendar.HOUR_OF_DAY),
                    now.get(Calendar.MINUTE),
                    true
                ).apply {
                    setOnShowListener { styleTheme2Dialog(this) }
                }.show()
            }
        }
        mode.setOnItemClickListener { _, _, _, _ -> mode.clearFocus() }
        addView(mode, LinearLayout.LayoutParams(-1, -2))
        addView(time, marginParams(0, 4, 0, 0))
        background = roundedSurface(accentColor())
        tag = arrayOf(mode, time)
    }

    private fun scheduleTypeInput(value: String, fieldHint: String = "النوع"): AutoCompleteTextView = AutoCompleteTextView(this).apply {
        val options = if (currentLanguage() == LANG_FR) listOf(
            "Affaires familiales", "Référé ordinaire", "Référé familial", "Référé commercial", "Référé social",
            "Civil", "Immobilier", "État civil", "État civil 1", "État civil 2", "Social", "Référé",
            "Contraventions", "Délits", "Délits 1", "Délits 2", "Délits 3", "Délits 4", "Immobilier 1",
            "Immobilier 2", "Commercial", "Ventes immobilières", "Difficultés d'exécution", "Chambre d'accusation",
            "Application des peines", "Criminel", "Mineurs", "Administratif", "Citation directe", "Comparution immédiate", "Instruction", "Autre"
        ) else listOf(
            "شؤون الأسرة", "استعجالي عادي", "استعجالي شؤون الأسرة", "استعجالي تجاري", "استعجالي اجتماعي",
            "مدني", "عقاري", "أحوال شخصية", "أحوال شخصية1", "أحوال شخصية2", "اجتماعي", "استعجالي",
            "مخالفات", "جنح", "جنح1", "جنح2", "جنح3", "جنح4", "عقاري فرع 1", "عقاري فرع 2",
            "تجاري", "بيوع عقارية", "اشكالات التنفيذ", "غرفة الاتهام", "غرفة تطبيق العقوبات", "جنايات", "أحداث", "إداري",
            "استدعاء مباشر", "مثول فوري", "تحقيق", "غير ذلك autre"
        )
        hint = fieldHint
        setText(displayScheduleType(value), false)
        val typeAdapter = choiceAdapter(options)
        setAdapter(typeAdapter)
        threshold = 0
        inputType = InputType.TYPE_NULL
        isFocusable = false
        isEnabled = scheduleEditing
        visibility = View.VISIBLE
        setTextColor(ink)
        setHintTextColor(muted)
        gravity = Gravity.CENTER
        typeface = fontTypefaceForLanguage(true, currentLanguage())
        textSize = 20f
        setSingleLine(true)
        iconAsset("arrow_down", currentPage)?.let { setCompoundDrawablesWithIntrinsicBounds(null, null, it, null) }
            ?: setCompoundDrawablesWithIntrinsicBounds(0, 0, android.R.drawable.arrow_down_float, 0)
        setOnClickListener {
            if (!scheduleEditing) return@setOnClickListener
            val selected = options.indexOf(text.toString()).takeIf { it >= 0 } ?: -1
            showTheme2Dialog(PopupDialogBuilder(this@MainActivity)
                .setTitle(languageText("Choisir le type", "اختر النوع"))
                .setSingleChoiceItems(options.toTypedArray(), selected) { dialog, position ->
                    if (position == options.lastIndex) {
                        dialog.dismiss()
                        val custom = EditText(this@MainActivity).apply { hint = languageText("Autre", "غير ذلك"); setText(if (text.toString() == options.last()) "" else text.toString()) }
                        showTheme2Dialog(PopupDialogBuilder(this@MainActivity).setTitle(languageText("Autre", "غير ذلك")).setView(custom)
                            .setNegativeButton(languageText("Annuler", "إلغاء"), null)
                            .setPositiveButton(languageText("Enregistrer", "حفظ")) { _, _ -> custom.text.toString().trim().takeIf { it.isNotBlank() }?.let { setText(it, false) } }
                            .create())
                    } else {
                        setText(options[position], false)
                        dialog.dismiss()
                    }
                }
                .setNegativeButton(languageText("Annuler", "إلغاء"), null)
                .create())
        }
        setOnItemClickListener { _, _, position, _ -> setText(options[position], false) }
        background = roundedSurface(accentColor())
    }

    private fun roomChoiceInput(value: String): AutoCompleteTextView = AutoCompleteTextView(this).apply {
        hint = languageText("Bureau", "القاعة")
        val visibleRoom = if (currentLanguage() == LANG_FR) mapOf(
            "القاعة 1" to "Salle 1", "القاعة 2" to "Salle 2", "القاعة 3" to "Salle 3", "القاعة 4" to "Salle 4",
            "مكتب رئيس المحكمة" to "Bureau du président du tribunal", "مكتب رئيس المجلس" to "Bureau du président du cour"
        )[value] ?: value else value
        setText(visibleRoom, false)
        val rooms = if (currentLanguage() == LANG_FR) listOf("Salle 1", "Salle 2", "Salle 3", "Salle 4", "Bureau du président du tribunal", "Bureau du président du conseil") else listOf("القاعة 1", "القاعة 2", "القاعة 3", "القاعة 4", "مكتب رئيس المحكمة", "مكتب رئيس المجلس")
        setAdapter(choiceAdapter(rooms))
        threshold = 0
        inputType = InputType.TYPE_NULL
        isFocusable = false
        isEnabled = scheduleEditing
        setTextColor(ink)
        setHintTextColor(muted)
        gravity = Gravity.CENTER
        setOnClickListener { if (scheduleEditing) showDropDown() }
        background = roundedSurface(inputGreen)
    }

    private fun captureScheduleDay(dayLayout: LinearLayout, dayName: String, isTribunal: Boolean, draft: LinkedHashMap<String, ScheduleDay>): ScheduleDay? {
        val cards = dayLayout.findViewWithTag<LinearLayout>("schedule_cards") ?: return null
        if (cards.childCount == 0) {
            return (draft[dayName] ?: ScheduleDay()).copy(entries = emptyList())
        }

        fun captureRow(row: LinearLayout): ScheduleEntry? {
            val room = row.findViewWithTag<LinearLayout>("schedule_room_inputs") ?: return null
            val section1 = room.findViewWithTag<AutoCompleteTextView>("schedule_section_1") ?: return null
            val section2 = room.findViewWithTag<AutoCompleteTextView>("schedule_section_2") ?: return null
            val section3 = room.findViewWithTag<AutoCompleteTextView>("schedule_section_3") ?: return null
            val section4 = room.findViewWithTag<AutoCompleteTextView>("schedule_section_4") ?: return null
            val timeInput = room.findViewWithTag<LinearLayout>("schedule_time") ?: return null
            val roomInput = room.findViewWithTag<AutoCompleteTextView>("schedule_room") ?: return null
            val head = row.findViewWithTag<TextView>("schedule_substitute_head") ?: return null
            val substitute = row.findViewWithTag<TextView>("schedule_substitute") ?: return null
            val composition = if (isTribunal) null else row.findViewWithTag<LinearLayout>("schedule_composition") ?: return null
            val modeInput = timeInput.getChildAt(0) as? AutoCompleteTextView ?: return null
            val clockInput = timeInput.getChildAt(1) as? TextView ?: return null
            val mode = modeInput.text?.toString().orEmpty()
            val time = clockInput.text?.toString().orEmpty().takeUnless { it == "--:--" }.orEmpty()
            val selectedTime = listOf(mode, time).filter { it.isNotBlank() }.joinToString(" / ")
            return ScheduleEntry(
                section1.text.toString(),
                section2.text.toString(),
                selectedTime,
                roomInput.text.toString(),
                composition?.let { (it.getChildAt(0) as EditText).text.toString() }.orEmpty(),
                composition?.let { (it.getChildAt(1) as EditText).text.toString() }.orEmpty(),
                composition?.let { (it.getChildAt(2) as EditText).text.toString() }.orEmpty(),
                head.text.toString(),
                substitute.text.toString(),
                section3.text.toString(),
                section4.text.toString(),
                mode,
                time
            )
        }
        val entries = mutableListOf<ScheduleEntry>()
        for (index in 0 until cards.childCount) {
            val card = cards.getChildAt(index) as? LinearLayout ?: return null
            val row = card.getChildAt(0) as? LinearLayout ?: return null
            val entry = captureRow(row) ?: return null
            if (entry.section.isNotBlank() || entry.section2.isNotBlank() || entry.section3.isNotBlank() ||
                entry.section4.isNotBlank() || entry.time.isNotBlank() || entry.room.isNotBlank() ||
                entry.substituteHead.isNotBlank() || entry.substitute.isNotBlank() || entry.panel.isNotBlank()
            ) entries.add(entry)
        }
        val firstCard = cards.getChildAt(0) as? LinearLayout ?: return null
        val firstRow = firstCard.getChildAt(0) as? LinearLayout ?: return null
        val composition = if (isTribunal) null else firstRow.findViewWithTag<LinearLayout>("schedule_composition") ?: return null
        val head = firstRow.findViewWithTag<TextView>("schedule_substitute_head") ?: return null
        val substitute = firstRow.findViewWithTag<TextView>("schedule_substitute") ?: return null
        return ScheduleDay(
            composition?.let { (it.getChildAt(0) as? EditText)?.text?.toString() }.orEmpty(),
            composition?.let { (it.getChildAt(1) as? EditText)?.text?.toString() }.orEmpty(),
            composition?.let { (it.getChildAt(2) as? EditText)?.text?.toString() }.orEmpty(),
            head.text.toString(),
            substitute.text.toString(),
            entries
        )
    }

    private fun captureWorkSchedule(table: LinearLayout, days: List<Pair<String, String>>, isTribunal: Boolean, draft: LinkedHashMap<String, ScheduleDay>): Boolean {
        val capturedDays = linkedMapOf<String, ScheduleDay>()
        days.forEach { day ->
            val dayLayout = table.findViewWithTag<LinearLayout>("schedule_day:${day.first}") ?: return false
            val captured = captureScheduleDay(dayLayout, day.first, isTribunal, draft) ?: return false
            capturedDays[day.first] = captured
        }
        draft.putAll(capturedDays)
        return true
    }

    private fun showLawsPage(addToHistory: Boolean = true) {
        if (addToHistory && currentPage != "laws") pageHistory.add(currentPage)
        currentPage = "laws"
        val content = pageContent("Lois", "قوانين")
        val lawResults = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        activeLawResults = lawResults
        content.addView(searchBar(languageText("Rechercher une loi", "البحث عن قانون"), languageText("Rechercher", "بحث")) { query -> renderLawGrid(lawResults, query) })
        content.addView(lawResults, marginParams(0, 10, 0, 0))
        renderLawGrid(lawResults, "")
        setContentView(pageWithHeader(ScrollView(this).apply { addView(content) }))
    }

    private fun lawManagementBar(lawResults: LinearLayout): View = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        addView(actionButton(languageText("+ Ajouter", "إضافة")) { showLawTitleDialog() }, LinearLayout.LayoutParams(0, dp(56), 1f))
        addView(actionButton(languageText("Modifier", "تعديل")) {
            if (selectedLawTitle == null) {
                lawManagementMode = true
                renderLawGrid(lawResults, "")
                toast(languageText("Sélectionnez une loi", "اختر قانونا"))
            } else uploadLawDocument(selectedLawTitle!!)
        }, marginWeightParams(8, 1f))
        addView(actionButton(languageText("Supprimer", "حذف")) {
            val title = selectedLawTitle
            if (title == null) {
                lawManagementMode = true
                renderLawGrid(lawResults, "")
                toast(languageText("Sélectionnez une loi", "اختر قانونا"))
            } else {
                val law = lawDocuments.firstOrNull { it.title.normalizedLawTitle() == title.normalizedLawTitle() }
                PopupDialogBuilder(this@MainActivity)
                    .setTitle(languageText("Supprimer cette loi ?", "حذف هذا القانون؟"))
                    .setMessage(title)
                    .setNegativeButton(languageText("Annuler", "إلغاء"), null)
                    .setPositiveButton(languageText("Supprimer", "حذف")) { _, _ ->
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
        background = roundedSurface(popupGreen)
        addView(bilingualLabel("Autre juridiction", "جهة قضائية أخرى", 16, ink, true))
        addView(Button(this@MainActivity).apply {
            text = languageText("Ajouter un document", "إضافة وثيقة")
            isAllCaps = false
            setTextColor(ink)
            background = roundedSurface(bottomGreen)
            elevation = dp(2).toFloat()
            setOnClickListener { showLawTitleDialog() }
        }, marginParams(0, 8, 0, 0))
    }

    private fun showLawTitleDialog() {
        val titleInput = styleInput(EditText(this).apply { hint = languageText("Titre", "العنوان") })
        PopupDialogBuilder(this).setTitle(languageText("Nouvelle juridiction", "جهة جديدة")).setView(titleInput)
            .setNegativeButton(languageText("Annuler", "إلغاء"), null)
            .setPositiveButton(languageText("Choisir un fichier", "اختيار ملف")) { _, _ ->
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
                iconAsset("check", currentPage)?.let { buttonDrawable = it }
                buttonTintList = android.content.res.ColorStateList.valueOf(bottomGreen)
                setOnClickListener {
                    selectedLawTitle = if (isChecked) law.title else null
                    activeLawResults?.let { renderLawGrid(it, "") }
                }
            }.applyLanguageDirection(), LinearLayout.LayoutParams(-1, dp(30)))
        }
        addView(ImageView(this@MainActivity).apply {
            val icon = iconAsset("document", currentPage)
            if (icon != null) setImageDrawable(icon) else {
                setImageResource(android.R.drawable.ic_menu_agenda)
                setColorFilter(if (law.uri.isBlank()) ink else Color.WHITE)
            }
            contentDescription = "قانون"
        }, LinearLayout.LayoutParams(dp(30), dp(30)).apply { gravity = Gravity.CENTER })
        addView(label(law.title, 12, if (law.uri.isBlank()) ink else Color.WHITE, true).apply { gravity = Gravity.CENTER })
        if (law.uri.isBlank()) {
            addView(label(languageText("Ce document n'est pas disponible", "هذا القانون غير متوفر"), 12, ink, false).apply { gravity = Gravity.CENTER }, marginParams(0, 5, 0, 4))
            addView(Button(this@MainActivity).apply {
                text = languageText("رفع ملف", "تحميل")
                textSize = 11f
                isAllCaps = false
                setTextColor(ink)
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
                    toast(languageText("Aucune application ne peut ouvrir ce document", "لا يوجد تطبيق لفتح الوثيقة"))
                } else {
                    startActivity(intent)
                }
            }
        }.onFailure {
            toast(languageText("Impossible d'ouvrir cette loi", "تعذر فتح القانون"))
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
        if (currentPage != "law") pageHistory.add(currentPage)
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
            if (law.title.isNotBlank()) {
                addView(label(law.title, 17, ink, true).apply {
                    gravity = Gravity.CENTER
                    maxLines = 2
                    ellipsize = android.text.TextUtils.TruncateAt.END
                }, marginParams(0, 0, 0, 8))
            }
            val searchInput = EditText(this@MainActivity).apply {
                hint = languageText("Rechercher un article, numéro ou mot", "بحث")
                setSingleLine(true)
                inputType = InputType.TYPE_CLASS_TEXT
                background = roundedSurface(inputGreen)
                setTextColor(ink)
                setHintTextColor(muted)
                gravity = Gravity.CENTER
                setPadding(dp(12), 0, dp(12), 0)
            }
            val searchButton = Button(this@MainActivity).apply {
                text = languageText("Rechercher", "بحث")
                isAllCaps = false
                setTextColor(ink)
                background = roundedSurface(bottomGreen)
            }
            searchActions = LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.HORIZONTAL
                visibility = View.GONE
                addView(Button(this@MainActivity).apply {
                    text = languageText("Précédent", "السابق")
                    isAllCaps = false
                    setTextColor(ink)
                    background = roundedSurface(bottomGreen)
                    setOnClickListener { viewer?.findNext(false) }
                }, LinearLayout.LayoutParams(0, dp(48), 1f))
                addView(Button(this@MainActivity).apply {
                    text = languageText("Suivant", "التالي")
                    isAllCaps = false
                    setTextColor(ink)
                    background = roundedSurface(bottomGreen)
                    setOnClickListener { viewer?.findNext(true) }
                }, LinearLayout.LayoutParams(0, dp(48), 1f))
            }
            iconAsset("search", currentPage)?.let { searchInput.setCompoundDrawablesWithIntrinsicBounds(it, null, null, null) }
                ?: searchInput.setCompoundDrawablesWithIntrinsicBounds(android.R.drawable.ic_menu_search, 0, 0, 0)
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
            toast(languageText("Lien non pris en charge", "الرابط غير مدعوم"))
            return true
        }
    }

    private fun facebookPostCard(post: SharedPost? = sharedPosts.lastOrNull()): View = LinearLayout(this).apply {
        addView(label(languageText("Publications du barreau", "منشورات منظمة المحامين"), 17, ink, true), marginParams(0, 8, 0, 0))
        if (post != null) {
            if (post.type.startsWith("image/") && post.uri.isNotBlank()) {
                addView(ImageView(this@MainActivity).apply {
                    val imageUri = if (post.uri.startsWith("internal://")) {
                        android.net.Uri.fromFile(File(filesDir, post.uri.removePrefix("internal://")))
                    } else {
                        android.net.Uri.parse(post.uri)
                    }
                    setImageURI(imageUri)
                    scaleType = ImageView.ScaleType.CENTER_CROP
                }, LinearLayout.LayoutParams(-1, dp(150)).apply { setMargins(0, dp(10), 0, 0) })
            } else if (post.type.startsWith("video/")) {
                addView(label(languageText("Vidéo importée", "فيديو مستورد"), 16, bottomGreen, true), marginParams(0, 14, 0, 0))
            }
            if (post.text.isNotBlank()) addView(label(post.text, 15, ink, false), marginParams(0, 12, 0, 0))
            addView(label(languageText("Publication native", "منشور أصلي"), 12, muted, false), marginParams(0, 12, 0, 0))
        } else {
            addView(label(languageText("Les annonces, photos et vidéos de l'administrateur apparaîtront ici.", "ستظهر إعلانات وصور وفيديوهات المسؤول هنا."), 15, ink, false), marginParams(0, 12, 0, 0))
            addView(label(languageText("Flux natif prêt", "موجز أصلي جاهز"), 12, muted, false), marginParams(0, 12, 0, 0))
        }
    }

    private fun openFacebookPage() {
        val facebookIntent = Intent(Intent.ACTION_VIEW, android.net.Uri.parse("fb://profile/100070129085635"))
        runCatching { startActivity(facebookIntent) }.getOrElse {
            startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(lawyerUpdatesUrl)))
        }
    }

    private fun requestFacebookAccess() {
        PopupDialogBuilder(this)
            .setTitle(languageText("Autoriser Facebook", "السماح لفيسبوك"))
            .setMessage(languageText("Maktabi peut ouvrir Facebook et recevoir les publications, photos et vidéos que vous partagez vers l'application. Facebook garde votre connexion et vos identifiants.", "يمكن لمكتبي فتح فيسبوك واستقبال المنشورات والصور والفيديوهات التي تشاركها إلى التطبيق. يحتفظ فيسبوك بتسجيل الدخول وكلمات المرور الخاصة بك."))
            .setNegativeButton(languageText("Annuler", "إلغاء"), null)
            .setPositiveButton(languageText("Autoriser", "سماح")) { _, _ ->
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

    private fun agendaDate(record: CaseRecord): String? =
        audienceDateEntries(record).firstOrNull()?.first

    private fun roundedSurface(color: Int): GradientDrawable = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(12).toFloat()
    }

    private val fullBackupCsvHeader = listOf("kind", "key", "value_type", "value")
    private val fullBackupFormat = "maktabi_full_backup"
    private val fullBackupVersion = "1"
    private val excludedBackupAccountKeys = setOf("email", "password", "remember", "syncFileMap")
    private val internalFileReference = Regex("""internal://([A-Za-z0-9._-]+)""")

    private fun encodeBackupValue(value: Any): Pair<String, String> {
        val (type, rawValue) = when (value) {
            is String -> "string" to value
            is Boolean -> "boolean" to value.toString()
            is Int -> "int" to value.toString()
            is Long -> "long" to value.toString()
            is Float -> "float" to value.toString()
            is Set<*> -> {
                val strings = value.map {
                    it as? String ?: throw IllegalArgumentException("Unsupported preference set value")
                }.sorted()
                "string_set" to JSONArray(strings).toString()
            }
            else -> throw IllegalArgumentException("Unsupported saved-data type: ${value::class.java.simpleName}")
        }
        return type to Base64.encodeToString(rawValue.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
    }

    private fun decodeBackupValue(type: String, encodedValue: String): Any {
        val rawValue = String(Base64.decode(encodedValue, Base64.NO_WRAP), Charsets.UTF_8)
        return when (type) {
            "string" -> rawValue
            "boolean" -> rawValue.toBooleanStrict()
            "int" -> rawValue.toInt()
            "long" -> rawValue.toLong()
            "float" -> rawValue.toFloat()
            "string_set" -> {
                val values = JSONArray(rawValue)
                buildSet {
                    for (index in 0 until values.length()) add(values.getString(index))
                }
            }
            else -> throw IllegalArgumentException("Unsupported CSV value type: $type")
        }
    }

    private fun csvBackupRow(fields: List<String>): String =
        fields.joinToString(",") { CsvUtil.escape(it) }

    private fun writeFullCsvBackup(uri: android.net.Uri) {
        saveLocalData()
        val appPreferences = getSharedPreferences("maktabi_prefs", MODE_PRIVATE)
        val accountValues = account.all.filterKeys { it !in excludedBackupAccountKeys }
        val preferenceValues = appPreferences.all
        val referencedFileNames = (accountValues.values + preferenceValues.values)
            .filterIsInstance<String>()
            .flatMap { value -> internalFileReference.findAll(value).map { it.groupValues[1] }.toList() }
            .toSortedSet()
        val sharedPostMedia = linkedMapOf<String, Pair<String, ByteArray>>()
        val savedPosts = accountValues["sharedPosts"] as? String
        if (!savedPosts.isNullOrBlank()) {
            val posts = JSONArray(savedPosts)
            for (index in 0 until posts.length()) {
                val post = posts.getJSONObject(index)
                val uri = post.optString("uri")
                if (android.net.Uri.parse(uri).scheme == "content" && uri !in sharedPostMedia) {
                    val media = contentResolver.openInputStream(android.net.Uri.parse(uri))
                        ?: throw java.io.IOException("A shared photo or video could not be opened")
                    val bytes = media.use { it.readBytes() }
                    sharedPostMedia[uri] = post.optString("type") to bytes
                }
            }
        }
        val output = contentResolver.openOutputStream(uri)
            ?: throw java.io.IOException("Could not open the selected CSV for writing")

        output.bufferedWriter(Charsets.UTF_8).use { writer ->
            writer.appendLine(csvBackupRow(fullBackupCsvHeader))
            writer.appendLine(csvBackupRow(listOf("metadata", "format", "string", encodeBackupValue(fullBackupFormat).second)))
            writer.appendLine(csvBackupRow(listOf("metadata", "version", "string", encodeBackupValue(fullBackupVersion).second)))

            accountValues.toSortedMap().forEach { (key, value) ->
                val (type, encodedValue) = encodeBackupValue(value ?: throw IllegalStateException("Saved preference '$key' has no value"))
                writer.appendLine(csvBackupRow(listOf("account", key, type, encodedValue)))
            }
            preferenceValues.toSortedMap().forEach { (key, value) ->
                val (type, encodedValue) = encodeBackupValue(value ?: throw IllegalStateException("Saved preference '$key' has no value"))
                writer.appendLine(csvBackupRow(listOf("preference", key, type, encodedValue)))
            }
            referencedFileNames.forEach { name ->
                val file = File(filesDir, name)
                if (!file.isFile) throw java.io.IOException("A saved attachment is missing: $name")
                val encodedBytes = Base64.encodeToString(file.readBytes(), Base64.NO_WRAP)
                writer.appendLine(csvBackupRow(listOf("file", name, "base64", encodedBytes)))
            }
            sharedPostMedia.forEach { (contentUri, media) ->
                val encodedBytes = Base64.encodeToString(media.second, Base64.NO_WRAP)
                writer.appendLine(csvBackupRow(listOf("shared_uri", contentUri, media.first, encodedBytes)))
            }
        }
    }

    private fun readCsvBackup(uri: android.net.Uri): Boolean {
        val input = contentResolver.openInputStream(uri)
            ?: throw java.io.IOException("Could not open the selected CSV for reading")
        val lines = input.bufferedReader(Charsets.UTF_8).use { it.readLines() }
            .filter { it.isNotBlank() }
        if (lines.isEmpty()) throw IllegalArgumentException("The selected CSV is empty")
        val header = CsvUtil.parseRow(lines.first().removePrefix("\uFEFF"))
        if (header == fullBackupCsvHeader) {
            restoreFullCsvBackup(lines.drop(1))
            return true
        }
        importLegacyCaseCsv(header, lines.drop(1))
        return false
    }

    private fun restoreFullCsvBackup(lines: List<String>) {
        val importedAccount = linkedMapOf<String, Any>()
        val importedPreferences = linkedMapOf<String, Any>()
        val importedFiles = linkedMapOf<String, ByteArray>()
        val importedSharedMedia = linkedMapOf<String, Pair<String, ByteArray>>()
        var format: String? = null
        var version: String? = null

        lines.forEachIndexed { index, line ->
            val row = CsvUtil.parseRow(line)
            if (row.size != fullBackupCsvHeader.size) {
                throw IllegalArgumentException("Invalid backup row ${index + 2}")
            }
            val (kind, key, type, encodedValue) = row
            when (kind) {
                "metadata" -> when (key) {
                    "format" -> format = decodeBackupValue(type, encodedValue) as? String
                    "version" -> version = decodeBackupValue(type, encodedValue) as? String
                    else -> throw IllegalArgumentException("Unknown backup metadata: $key")
                }
                "account" -> {
                    if (key in excludedBackupAccountKeys) {
                        throw IllegalArgumentException("The backup contains a protected account credential")
                    }
                    if (importedAccount.put(key, decodeBackupValue(type, encodedValue)) != null) {
                        throw IllegalArgumentException("Duplicate saved-data key: $key")
                    }
                }
                "preference" -> {
                    if (importedPreferences.put(key, decodeBackupValue(type, encodedValue)) != null) {
                        throw IllegalArgumentException("Duplicate preference key: $key")
                    }
                }
                "file" -> {
                    if (type != "base64" ||
                        !key.matches(Regex("[A-Za-z0-9._-]+")) ||
                        key == "." || key == ".."
                    ) {
                        throw IllegalArgumentException("Invalid saved-file entry")
                    }
                    val target = File(filesDir, key).canonicalFile
                    if (target.parentFile != filesDir.canonicalFile) {
                        throw IllegalArgumentException("Invalid saved-file path")
                    }
                    if (importedFiles.put(key, Base64.decode(encodedValue, Base64.NO_WRAP)) != null) {
                        throw IllegalArgumentException("Duplicate saved file: $key")
                    }
                }
                "shared_uri" -> {
                    if (android.net.Uri.parse(key).scheme != "content" || type.isBlank()) {
                        throw IllegalArgumentException("Invalid shared-media entry")
                    }
                    if (importedSharedMedia.put(
                            key,
                            type to Base64.decode(encodedValue, Base64.NO_WRAP)
                        ) != null
                    ) {
                        throw IllegalArgumentException("Duplicate shared-media URI")
                    }
                }
                else -> throw IllegalArgumentException("Unknown backup row type: $kind")
            }
        }

        if (format != fullBackupFormat || version != fullBackupVersion) {
            throw IllegalArgumentException("Unsupported or incomplete Maktabi backup")
        }

        importedFiles.forEach { (name, bytes) -> File(filesDir, name).writeBytes(bytes) }
        if (importedSharedMedia.isNotEmpty()) {
            val savedPosts = importedAccount["sharedPosts"] as? String
                ?: throw IllegalArgumentException("Shared-media entries have no matching saved posts")
            val posts = JSONArray(savedPosts)
            val mediaNames = importedSharedMedia.keys.mapIndexed { index, contentUri ->
                contentUri to "shared_post_${System.currentTimeMillis()}_$index.bin"
            }.toMap()
            importedSharedMedia.forEach { (contentUri, media) ->
                File(filesDir, mediaNames.getValue(contentUri)).writeBytes(media.second)
            }
            for (index in 0 until posts.length()) {
                val post = posts.getJSONObject(index)
                mediaNames[post.optString("uri")]?.let { name -> post.put("uri", "internal://$name") }
            }
            importedAccount["sharedPosts"] = posts.toString()
        }

        val existingCredentials = account.all.filterKeys {
            it in excludedBackupAccountKeys && it != "syncFileMap"
        }
        val accountEditor = account.edit().clear()
        importedAccount.forEach { (key, value) -> putBackupPreference(accountEditor, key, value) }
        existingCredentials.forEach { (key, value) ->
            if (value != null) putBackupPreference(accountEditor, key, value)
        }
        accountEditor.apply()

        val preferences = getSharedPreferences("maktabi_prefs", MODE_PRIVATE)
        val preferenceEditor = preferences.edit().clear()
        importedPreferences.forEach { (key, value) -> putBackupPreference(preferenceEditor, key, value) }
        preferenceEditor.apply()
    }

    private fun putBackupPreference(
        editor: SharedPreferences.Editor,
        key: String,
        value: Any
    ) {
        when (value) {
            is String -> editor.putString(key, value)
            is Boolean -> editor.putBoolean(key, value)
            is Int -> editor.putInt(key, value)
            is Long -> editor.putLong(key, value)
            is Float -> editor.putFloat(key, value)
            is Set<*> -> editor.putStringSet(
                key,
                value.map { it as? String ?: throw IllegalArgumentException("Invalid saved preference set") }.toMutableSet()
            )
            else -> throw IllegalArgumentException("Unsupported saved-data type: ${value::class.java.simpleName}")
        }
    }

    private fun importLegacyCaseCsv(header: List<String>, rows: List<String>) {
        val expectedHeader = listOf(
            "number", "year", "title", "client", "phone", "adverse",
            "lawyer", "jurisdiction", "type", "disposed", "hearingDate"
        )
        if (header != expectedHeader) {
            throw IllegalArgumentException("This CSV is not a supported Maktabi backup")
        }
        val importedCases = rows.mapNotNull { line ->
            val row = CsvUtil.parseRow(line)
            if (row.size != expectedHeader.size) throw IllegalArgumentException("Invalid case row in CSV")
            CaseRecord(
                row[0], row[1], row[2], row[3], row[4], row[5], row[6],
                row[7], row[8], row[9].equals("true", true), hearingDate = row[10]
            )
        }
        caseRecords.clear()
        caseRecords.addAll(importedCases)
        saveLocalData()
    }

    private fun exportBackup() {
        startActivityForResult(Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_TITLE, "maktabi-full-backup.csv")
            addCategory(Intent.CATEGORY_OPENABLE)
        }, 950)
    }

    private fun importBackup() {
        startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            type = "text/*"
            addCategory(Intent.CATEGORY_OPENABLE)
        }, 951)
    }

    private fun showDeleteAccountConfirmation() {
        val dialog = PopupDialogBuilder(this)
            .setTitle(languageText("Supprimer le compte ?", "حذف الحساب؟"))
            .setMessage(languageText(
                "La suppression est définitive et effacera aussi les données Maktabi de ce compte sur cet appareil. Vous pouvez d'abord télécharger une sauvegarde complète.",
                "حذف الحساب نهائي وسيؤدي إلى حذف بيانات مكتبي الخاصة بهذا الحساب من الجهاز. يمكنك تنزيل نسخة احتياطية كاملة أولاً."
            ))
            .setNegativeButton(languageText("Annuler", "إلغاء"), null)
            .setNeutralButton(languageText("Télécharger les données", "تنزيل البيانات"), null)
            .setPositiveButton(languageText("Continuer sans sauvegarde", "المتابعة دون نسخة احتياطية"), null)
            .create()
        dialog.setOnShowListener {
            styleTheme2Dialog(dialog)
            dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener {
                dialog.dismiss()
                pendingDeleteAfterBackup = true
                try {
                    exportBackup()
                } catch (error: Exception) {
                    pendingDeleteAfterBackup = false
                    showTransientMessage(
                        "Impossible de démarrer l'export: ${error.localizedMessage ?: "erreur inconnue"}",
                        "تعذر بدء التصدير: ${error.localizedMessage ?: "خطأ غير معروف"}",
                        success = false
                    )
                }
            }
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                dialog.dismiss()
                showFinalDeleteAccountDialog()
            }
        }
        dialog.show()
    }

    private fun showFinalDeleteAccountDialog() {
        val user = firebaseAuth.currentUser
        val email = user?.email
        if (user == null || email.isNullOrBlank()) {
            showTransientMessage("Aucun compte connecté.", "لا يوجد حساب متصل.", success = false)
            showWelcome()
            return
        }

        val password = styleInput(EditText(this).apply {
            hint = languageText("Mot de passe actuel", "كلمة المرور الحالية")
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        })
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(12), dp(24), 0)
            addView(label(languageText(
                "Confirmez votre mot de passe pour supprimer définitivement le compte $email.",
                "أدخل كلمة المرور لتأكيد حذف الحساب نهائياً: $email"
            ), 15, ink, false), marginParams(0, 0, 0, 12))
            addView(password)
        }
        val dialog = PopupDialogBuilder(this)
            .setTitle(languageText("Confirmation finale", "التأكيد النهائي"))
            .setView(content)
            .setNegativeButton(languageText("Annuler", "إلغاء"), null)
            .setPositiveButton(languageText("Supprimer définitivement", "حذف نهائي"), null)
            .create()
        dialog.setOnShowListener {
            styleTheme2Dialog(dialog)
            val deleteButton = dialog.getButton(AlertDialog.BUTTON_POSITIVE)
            deleteButton.setOnClickListener {
                val enteredPassword = password.text.toString()
                if (enteredPassword.isBlank()) {
                    showTransientMessage("Saisissez votre mot de passe.", "أدخل كلمة المرور.", success = false)
                    return@setOnClickListener
                }
                deleteButton.isEnabled = false
                val credential = EmailAuthProvider.getCredential(email, enteredPassword)
                user.reauthenticate(credential)
                    .addOnSuccessListener {
                        val sync = firestoreAccountSync
                        if (sync == null) {
                            deleteAuthenticatedAccount(user, email, deleteButton, dialog)
                        } else {
                            sync.deleteRemoteData { error ->
                                runOnUiThread {
                                    firestoreAccountSync = null
                                    if (error != null) {
                                        startFirestoreAccountSync()
                                        deleteButton.isEnabled = true
                                        val detail = error.localizedMessage ?: error.javaClass.simpleName
                                        showTransientMessage(
                                            "Les données cloud n'ont pas pu être supprimées: $detail",
                                            "تعذر حذف البيانات السحابية: $detail",
                                            success = false
                                        )
                                    } else {
                                        deleteAuthenticatedAccount(user, email, deleteButton, dialog)
                                    }
                                }
                            }
                        }
                    }
                    .addOnFailureListener { error ->
                        deleteButton.isEnabled = true
                        showFirebaseAuthError(error)
                    }
            }
        }
        dialog.show()
    }

    private fun deleteAuthenticatedAccount(
        user: com.google.firebase.auth.FirebaseUser,
        email: String,
        deleteButton: Button,
        dialog: AlertDialog
    ) {
        user.delete()
            .addOnSuccessListener {
                stopFirestoreAccountSync()
                val cleanupFailures = deleteLocalAccountData(email)
                firebaseAuth.signOut()
                authAccount.edit().clear().apply()
                useAuthAccount()
                dialog.dismiss()
                showWelcome()
                if (cleanupFailures.isEmpty()) {
                    toast(languageText("Compte supprimé.", "تم حذف الحساب."))
                } else {
                    toast(languageText(
                        "Compte supprimé, mais certaines données locales n'ont pas pu être effacées.",
                        "تم حذف الحساب، لكن تعذر مسح بعض البيانات المحلية."
                    ))
                }
            }
            .addOnFailureListener { error ->
                deleteButton.isEnabled = true
                startFirestoreAccountSync()
                showFirebaseAuthError(error)
            }
    }

    private fun deleteLocalAccountData(email: String): List<String> {
        saveLocalData()
        val referencedFiles = account.all.values
            .filterIsInstance<String>()
            .flatMap { value -> internalFileReference.findAll(value).map { it.groupValues[1] }.toList() }
            .toSet()
        val failures = mutableListOf<String>()
        val accountName = "maktabi_user_${normalizeEmailKey(email)}"
        val userPreferences = getSharedPreferences(accountName, MODE_PRIVATE)
        if (userPreferences.all.isNotEmpty() && !deleteSharedPreferences(accountName)) {
            failures += "account preferences"
        }
        val legacyAccount = getSharedPreferences("maktabi_account", MODE_PRIVATE)
        if (legacyAccount.getString("email", "").equals(email, ignoreCase = true) &&
            legacyAccount.all.isNotEmpty() && !deleteSharedPreferences("maktabi_account")
        ) {
            failures += "legacy account preferences"
        }
        authAccount.edit().clear().apply()
        referencedFiles.forEach { name ->
            if (name.matches(Regex("[A-Za-z0-9._-]+")) && name != "." && name != "..") {
                val file = File(filesDir, name)
                if (file.exists() && !file.delete()) failures += "saved file $name"
            }
        }
        return failures
    }

    private fun showSettingsDialog() {
        var settingsDialog: AlertDialog? = null
        fun settingsButton(assetName: String, text: String, action: () -> Unit): Button = actionButton(text, action).apply {
            tag = "theme_asset:$assetName"
            background = themeAsset(assetName, "settings") ?: background
            activationAllowedActions[this] = true
        }
        val actions = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), 0)
            if (hasFullAccess) {
                addView(settingsButton("button_settings_export", languageText("Exporter les données", "تصدير البيانات")) { exportBackup() }, marginParams(0, 0, 0, 8))
                addView(settingsButton("button_settings_import", languageText("Importer les données", "استيراد البيانات")) { importBackup() }, marginParams(0, 0, 0, 8))
            }
            addView(settingsButton("button_settings_text_size", languageText("Taille du texte", "حجم النص")) { showTextSizeSettings() }, marginParams(0, 0, 0, 8))
            addView(settingsButton("button_settings_language", languageText("Langue", "اللغة")) { showLanguageSettings() }, marginParams(0, 0, 0, 8))
            addView(settingsButton("button_settings_language", languageText("Apparence", "المظهر")) {
                showThemeSettings { settingsDialog?.dismiss() }
            }, marginParams(0, 0, 0, 8))
            addView(settingsButton("button_settings_background", languageText("Modifier le haut du fond", "تغيير الجزء العلوي من الخلفية")) { openTopBackgroundPicker() }, marginParams(0, 0, 0, 8))
            addView(settingsButton("button_settings_background_reset", languageText("Restaurer le fond original", "استعادة الخلفية الأصلية")) { resetTopBackgroundOverlay() })
        }
        val dialog = PopupDialogBuilder(this).setTitle(languageText("Paramètres", "إعدادات")).setView(actions).setPositiveButton(languageText("Fermer", "إغلاق"), null).create()
        settingsDialog = dialog
        prepareDialogWindow(dialog, "settings")
        dialog.setOnShowListener {
            styleTheme2Dialog(dialog)
            prepareDialogWindow(dialog, "settings")
            centerDialogAction(dialog, AlertDialog.BUTTON_POSITIVE, red = true)
        }
        dialog.show()
    }

    private fun showThemeSettings(onThemeChanged: () -> Unit) {
        val darkLabel = languageText("Mode sombre", "الوضع الداكن")
        val lightLabel = languageText("Mode clair", "الوضع الفاتح")
        val choices = arrayOf(lightLabel, darkLabel)
        val dialog = PopupDialogBuilder(this)
            .setTitle(languageText("Apparence", "المظهر"))
            .setSingleChoiceItems(choices, if (maktabiDarkMode) 1 else 0) { choiceDialog, selected ->
                val enabled = selected == 1
                getSharedPreferences("maktabi_prefs", MODE_PRIVATE).edit()
                    .putBoolean("darkMode", enabled)
                    .apply()
                cachedTopBackgroundOverlay = null
                setMaktabiDarkMode(enabled)
                applyThemeBars()
                choiceDialog.dismiss()
                onThemeChanged()
                refreshCurrentPage()
            }
            .setNegativeButton(languageText("Annuler", "إلغاء"), null)
            .create()
        prepareDialogWindow(dialog, "settings")
        dialog.setOnShowListener {
            styleTheme2Dialog(dialog)
            prepareDialogWindow(dialog, "settings")
            centerDialogAction(dialog, AlertDialog.BUTTON_NEGATIVE)
        }
        dialog.show()
    }

    private fun openTopBackgroundPicker() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            type = "image/*"
            addCategory(Intent.CATEGORY_OPENABLE)
        }
        try {
            startActivityForResult(intent, topBackgroundPickRequestCode)
        } catch (error: android.content.ActivityNotFoundException) {
            toast(languageText("Aucune application ne peut ouvrir les images", "لا يوجد تطبيق لفتح الصور"))
        }
    }

    private fun decodeImageForCrop(uri: Uri): Bitmap {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
            val source = android.graphics.ImageDecoder.createSource(contentResolver, uri)
            return android.graphics.ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                if (info.size.width <= 0 || info.size.height <= 0) {
                    throw java.io.IOException("Selected file is not an image")
                }
                decoder.allocator = android.graphics.ImageDecoder.ALLOCATOR_SOFTWARE
                val maxDimension = maxOf(info.size.width, info.size.height)
                val scale = minOf(1f, 2048f / maxDimension.toFloat())
                decoder.setTargetSize(
                    (info.size.width * scale).toInt().coerceAtLeast(1),
                    (info.size.height * scale).toInt().coerceAtLeast(1)
                )
            }
        }

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        val boundsStream = contentResolver.openInputStream(uri)
            ?: throw java.io.IOException("Could not read the selected image")
        boundsStream.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) throw java.io.IOException("Selected file is not an image")
        var sampleSize = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / sampleSize > 2048) sampleSize *= 2
        val options = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
            ?: throw java.io.IOException("Could not decode the selected image")
    }

    private fun normalizeTopBackgroundBitmap(source: Bitmap): Bitmap {
        val scale = maxOf(
            BackgroundImageSpec.TOP_SECTION_WIDTH.toFloat() / source.width,
            BackgroundImageSpec.TOP_SECTION_HEIGHT.toFloat() / source.height
        )
        val scaledWidth = maxOf(
            BackgroundImageSpec.TOP_SECTION_WIDTH,
            (source.width * scale).roundToInt()
        )
        val scaledHeight = maxOf(
            BackgroundImageSpec.TOP_SECTION_HEIGHT,
            (source.height * scale).roundToInt()
        )
        val scaled = Bitmap.createScaledBitmap(source, scaledWidth, scaledHeight, true)
        val result = if (
            scaled.width == BackgroundImageSpec.TOP_SECTION_WIDTH &&
            scaled.height == BackgroundImageSpec.TOP_SECTION_HEIGHT
        ) scaled else Bitmap.createBitmap(
            scaled,
            (scaled.width - BackgroundImageSpec.TOP_SECTION_WIDTH) / 2,
            0,
            BackgroundImageSpec.TOP_SECTION_WIDTH,
            BackgroundImageSpec.TOP_SECTION_HEIGHT
        )
        if (scaled !== source && result !== scaled) scaled.recycle()
        return result
    }

    private fun loadBackgroundBasePreview(): Bitmap? {
        val assetPath = dashboardBaseAssetPath()
        val source = assets.open(assetPath).use { BitmapFactory.decodeStream(it) } ?: return null
        val preview = normalizeTopBackgroundBitmap(source)
        if (preview !== source) source.recycle()
        return preview
    }

    private fun showTopBackgroundCropDialog(source: Bitmap, basePreview: Bitmap?) {
        val cropView = BackgroundImageCropView(this, source, basePreview).apply {
            contentDescription = languageText("Image à recadrer", "الصورة المراد قصها")
        }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(10), dp(18), dp(10))
            addView(label(
                languageText(
                    "Déplacez ou zoomez l'image dans le cadre de 30 cm sur 24 cm.",
                    "حرّك الصورة أو كبّرها داخل إطار بعرض 30 سم وارتفاع 24 سم."
                ),
                14,
                ink,
                false
            ), marginParams(0, 0, 0, 10))
            addView(cropView, LinearLayout.LayoutParams(-1, -2))
        }
        val dialog = AlertDialog.Builder(this)
            .setTitle(languageText("Positionner l'image du haut", "ضبط موضع الصورة العلوية"))
            .setView(content)
            .setNegativeButton(languageText("Annuler", "إلغاء"), null)
            .setPositiveButton(languageText("Enregistrer", "حفظ"), null)
            .create()
        prepareDialogWindow(dialog, "settings")
        dialog.setOnShowListener {
            styleTheme2Dialog(dialog)
            prepareDialogWindow(dialog, "settings")
            dialog.window?.setLayout(resources.displayMetrics.widthPixels - dp(24), -2)
            val saveButton = dialog.getButton(AlertDialog.BUTTON_POSITIVE)
            saveButton.isEnabled = cropView.hasAdjustedPosition
            cropView.onPositionAdjusted = { saveButton.isEnabled = true }
            saveButton.setOnClickListener {
                try {
                    val cropped = cropView.createCroppedBitmap()
                    try {
                        saveTopBackgroundOverlay(cropped)
                        cachedTopBackgroundOverlay = cropped
                    } finally {
                        if (cachedTopBackgroundOverlay !== cropped) cropped.recycle()
                    }
                    updateBackgroundForCurrentTheme()
                    dialog.dismiss()
                    toast(languageText("Image du haut mise à jour", "تم تحديث الصورة العلوية"))
                } catch (error: Exception) {
                    toast(languageText(
                        "Impossible d'enregistrer l'image: ${error.message ?: "erreur inconnue"}",
                        "تعذر حفظ الصورة: ${error.message ?: "خطأ غير معروف"}"
                    ))
                }
            }
        }
        dialog.setOnDismissListener {
            if (!source.isRecycled) source.recycle()
            if (basePreview != null && !basePreview.isRecycled) basePreview.recycle()
        }
        dialog.show()
    }

    private fun saveTopBackgroundOverlay(bitmap: Bitmap) {
        check(
            bitmap.width == BackgroundImageSpec.TOP_SECTION_WIDTH &&
                bitmap.height == BackgroundImageSpec.TOP_SECTION_HEIGHT
        ) { "Cropped image does not match the top background frame" }
        val previousFileName = account.getString("customTopBackground", "")
            .orEmpty()
            .removePrefix("internal://")
        val fileName = "top_background_overlay_${java.util.UUID.randomUUID()}.png"
        val target = File(filesDir, fileName)
        val temporary = File(filesDir, "$fileName.tmp")
        try {
            java.io.FileOutputStream(temporary).use { output ->
                if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)) {
                    throw java.io.IOException("Could not encode the cropped image")
                }
                output.fd.sync()
            }
            try {
                java.nio.file.Files.move(
                    temporary.toPath(),
                    target.toPath(),
                    java.nio.file.StandardCopyOption.ATOMIC_MOVE,
                    java.nio.file.StandardCopyOption.REPLACE_EXISTING
                )
            } catch (_: java.nio.file.AtomicMoveNotSupportedException) {
                java.nio.file.Files.move(
                    temporary.toPath(),
                    target.toPath(),
                    java.nio.file.StandardCopyOption.REPLACE_EXISTING
                )
            }
            val fileMap = JSONObject(account.getString("syncFileMap", "{}").orEmpty())
                .apply { remove("internal://$previousFileName") }
            account.edit()
                .putString("customTopBackground", "internal://$fileName")
                .putString("syncFileMap", fileMap.toString())
                .apply()
            if (previousFileName.isNotBlank() && previousFileName != fileName) {
                File(filesDir, previousFileName).delete()
            }
        } finally {
            if (temporary.exists()) temporary.delete()
        }
    }

    private fun resetTopBackgroundOverlay() {
        val customFile = account.getString("customTopBackground", "")
            .orEmpty()
            .removePrefix("internal://")
            .takeIf { it.isNotBlank() }
            ?.let { File(filesDir, it) }
            ?: File(filesDir, BackgroundImageSpec.USER_OVERLAY_FILE)
        if (customFile.exists() && !customFile.delete()) {
            toast(languageText("Impossible de restaurer le fond original", "تعذرت استعادة الخلفية الأصلية"))
            return
        }
        val fileMap = try {
            JSONObject(account.getString("syncFileMap", "{}").orEmpty())
        } catch (error: org.json.JSONException) {
            toast(languageText("Impossible de mettre à jour les fichiers synchronisés", "تعذر تحديث الملفات المتزامنة"))
            return
        }
        fileMap.remove("internal://${customFile.name}")
        account.edit()
            .remove("customTopBackground")
            .putString("syncFileMap", fileMap.toString())
            .apply()
        cachedTopBackgroundOverlay = null
        updateBackgroundForCurrentTheme()
        toast(languageText("Fond original restauré", "تمت استعادة الخلفية الأصلية"))
    }

    private var selectedClient: String? = null

    private fun showClientsPage(addToHistory: Boolean = true) {
        if (addToHistory && currentPage != "clients") pageHistory.add(currentPage)
        currentPage = "clients"
        val content = pageContent("Clients", "زبائن")
        val clientList = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        content.addView(searchBar(languageText("Rechercher par nom ou téléphone", "بحث"), languageText("Rechercher", "بحث")) { query ->
            renderClientList(clientList, query)
        }, marginParams(0, 0, 0, 16))
        content.addView(clientList)
        renderClientList(clientList, "")
        setContentView(pageWithHeader(ScrollView(this).apply { addView(content) }))
    }

    private fun renderClientList(container: LinearLayout, query: String) {
        container.removeAllViews()
        val normalized = query.trim().lowercase()
        allClientNames().filter { client ->
            normalized.isBlank() ||
                client.contains(normalized, ignoreCase = true) ||
                caseRecords.filter { caseClients(it).contains(client) }.any { record ->
                    caseClientPhones(record, caseClients(record).indexOf(client)).contains(normalized, ignoreCase = true)
                } ||
                complaintRecords.filter { complaintClients(it).contains(client) }.any { complaint ->
                    complaintClientPhone(complaint, complaintClients(complaint).indexOf(client)).contains(normalized, ignoreCase = true)
                }
        }.forEach { client ->
            container.addView(Button(this).apply {
                text = "${clientNumber(client)} · ${displayClientName(client)}"
                textSize = 25f
                isAllCaps = false
                gravity = Gravity.CENTER
                setTextColor(ink)
                applyCardBackground("client", popupGreen)
                tag = "theme_asset:card_client_clients_page"
                elevation = dp(2).toFloat()
                setOnClickListener { showClientDetails(client) }
            }, fixedCardLayout(0, 64, 12))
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
            iconAsset("search", currentPage)?.let { setCompoundDrawablesWithIntrinsicBounds(it, null, null, null) }
                ?: setCompoundDrawablesWithIntrinsicBounds(android.R.drawable.ic_menu_search, 0, 0, 0)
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
                background = roundedSurface(popupGreen)
                elevation = dp(2).toFloat()
                addView(label(record.title.ifBlank { "Dossier" }, 20, ink, true).apply { gravity = Gravity.CENTER })
                addView(caseCardNumber(record, 20), marginParams(0, 4, 0, 0))
                addView(label(displayClientName(record.client), 18, muted, true).apply { gravity = Gravity.CENTER }, marginParams(0, 8, 0, 0))
                addView(label(displayAdverseName(record), 18, ink, true).apply { gravity = Gravity.CENTER }, marginParams(0, 8, 0, 0))
                addView(label(upcomingDate(record), 17, gold, true).apply { gravity = Gravity.CENTER }, marginParams(0, 8, 0, 0))
                setOnClickListener { openCaseDetails(record) }
            }, marginParams(0, 0, 0, 8))
        }
    }

    private fun showClientDetails(client: String) {
        if (currentPage != "client_details") pageHistory.add(currentPage)
        currentPage = "client_details"
        selectedClient = client
        val records = caseRecords.filter { caseClients(it).contains(client) }
        val complaints = complaintRecords.filter { complaintClients(it).contains(client) }
        val profile = clientProfileRecord(client)
        val clientRecord = profile?.first
        val clientIndex = profile?.second ?: -1
        val complaintProfile = complaintClientProfileRecord(client)
        val complaintRecord = complaintProfile?.first
        val complaintClientIndex = complaintProfile?.second ?: -1
        val clientPhone = clientRecord?.let { caseClientPhones(it, clientIndex) }.orEmpty()
            .ifBlank { complaintRecord?.let { complaintClientPhone(it, complaintClientIndex) }.orEmpty() }
        val clientEmail = clientRecord?.let { caseClientEmail(it, clientIndex) }.orEmpty()
            .ifBlank { complaintRecord?.let { complaintClientEmail(it, complaintClientIndex) }.orEmpty() }
        val clientDetails = clientRecord?.let { caseClientDetails(it, clientIndex) }
            ?: complaintRecord?.let { complaintClientDetails(it, complaintClientIndex) }
        val content = pageContent("N. Client   ${clientNumber(client)}", "رقم الزبون")
        content.addView(Button(this).apply {
            text = languageText("Modifier", "تعديل")
            textSize = 20f
            isAllCaps = false
            setTextColor(ink)
            background = roundedSurface(bottomGreen)
            elevation = dp(2).toFloat()
            setOnClickListener { showEditClientDialog(client) }
        }, marginParams(0, 8, 0, 0))
        content.addView(readOnlyClientField(displayClientName(client), languageText("Nom", "الاسم")), marginParams(0, 10, 0, 0))
        content.addView(readOnlyClientField(clientEmail, languageText("Email", "بريد إلكتروني")), marginParams(0, 10, 0, 0))
        content.addView(Button(this).apply {
            text = languageText("Envoyer un email", "إرسال بريد إلكتروني")
            textSize = 16f
            isAllCaps = false
            setTextColor(ink)
            background = roundedSurface(bottomGreen)
            elevation = dp(2).toFloat()
            setOnClickListener {
                val intent = Intent(Intent.ACTION_SENDTO, android.net.Uri.parse("mailto:$clientEmail"))
                if (intent.resolveActivity(packageManager) != null) startActivity(intent)
                else toast(languageText("Aucune application email disponible", "لا يوجد تطبيق بريد إلكتروني"))
            }
        }, marginParams(0, 8, 0, 0))
        content.addView(readOnlyClientField(clientPhone, languageText("Tel", "هاتف")), marginParams(0, 10, 0, 0))
        content.addView(statusInput(languageText("Statut de l'accusé", "حالة المتهم"), clientRecord?.adverseStatus?.ifBlank { "غ موقوف" } ?: "غ موقوف") { selected ->
            updateClientStatus(client, selected)
        }, marginParams(0, 8, 0, 0))
        content.addView(LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(Button(this@MainActivity).apply {
                text = languageText("Appeler", "اتصال")
                isAllCaps = false
                setTextColor(ink)
                background = roundedSurface(bottomGreen)
                elevation = dp(2).toFloat()
                setOnClickListener {
                    pendingCallNumber = clientPhone
                    requestPermissions(arrayOf(android.Manifest.permission.CALL_PHONE), 910)
                }
            }, LinearLayout.LayoutParams(0, dp(54), 1f))
            addView(Button(this@MainActivity).apply {
                text = languageText("Message", "رسالة")
                isAllCaps = false
                setTextColor(ink)
                background = roundedSurface(bottomGreen)
                elevation = dp(2).toFloat()
                setOnClickListener { startActivity(Intent(Intent.ACTION_SENDTO, android.net.Uri.parse("smsto:$clientPhone"))) }
            }, marginWeightParams(8, 1f))
        }, marginParams(0, 10, 0, 0))
        content.addView(readOnlyClientField(clientDetails?.let { listOf(it.first, it.second, it.third).filter { value -> value.isNotBlank() }.joinToString(" / ") }.orEmpty(), languageText("Détails", "المعلومات")), marginParams(0, 8, 0, 0))
        content.addView(readOnlyClientField(clientRecord?.address.orEmpty(), languageText("Adresse", "العنوان")), marginParams(0, 8, 0, 0))
        content.addView(bilingualLabel("Ses dossiers", "ملفاته", 17, green, true), marginParams(0, 22, 0, 8))
        records.forEach { record ->
            content.addView(LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(dp(16), dp(14), dp(16), dp(14))
                background = exactThemeAsset("card_case_clients_page") ?: roundedSurface(popupGreen)
                elevation = dp(2).toFloat()
                addView(numberRow(record.number, record.year))
                if (record.indexNumber.isNotBlank()) addView(numberRow(record.indexNumber, record.indexYear.ifBlank { record.year }, isIndex = true), marginParams(0, 6, 0, 0))
                addView(label(record.title, 21, ink, true).apply { gravity = Gravity.CENTER }, marginParams(0, 8, 0, 0))
                setOnClickListener { openCaseDetails(record) }
            }, marginParams(0, 0, 0, 8))
        }
        if (complaints.isNotEmpty()) {
            content.addView(bilingualLabel("Ses plaintes", "شكاواه", 17, green, true), marginParams(0, 18, 0, 8))
            complaints.forEach { complaint ->
                content.addView(LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER
                    setPadding(dp(16), dp(14), dp(16), dp(14))
                    applyCardBackground("plaintes_current", popupGreen)
                    elevation = dp(2).toFloat()
                    addView(numberRow(complaint.number, complaint.year))
                    addView(label(complaint.title.ifBlank { languageText("Plainte", "شكوى") }, 19, ink, true).apply { gravity = Gravity.CENTER }, marginParams(0, 8, 0, 0))
                    setOnClickListener { openComplaintDetails(complaint) }
                }, marginParams(0, 0, 0, 8))
            }
        }
        val clientPayments = payments.mapIndexedNotNull { index, payment -> if (payment.client == client) index to payment else null }
        content.addView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(14), dp(14), dp(14))
            background = exactThemeAsset("card_payments_client") ?: roundedSurface(popupGreen)
            addView(bilingualLabel("Paiements du client", "دفعات الزبون", 19, green, true), marginParams(0, 0, 0, 8))
            addView(actionButton(languageText("Ajoute un payment", "إضافة دفعة")) { showAddPaymentDialog(client) { showClientDetails(client) } }, marginParams(0, 0, 0, 8))
            if (clientPayments.isEmpty()) {
                addView(bilingualLabel("Aucun paiement enregistré", "لا توجد دفعات مسجلة", 16, muted, false))
            } else clientPayments.forEach { (paymentIndex, payment) ->
                val paidTotal = payment.paidAmounts.sum()
                val remaining = (payment.amount - paidTotal).coerceAtLeast(0)
                addView(LinearLayout(this@MainActivity).apply {
                    orientation = LinearLayout.VERTICAL
                    setPadding(dp(12), dp(10), dp(12), dp(10))
                    background = exactThemeAsset("card_payments_payment") ?: roundedSurface(inputGreen)
                    val targetKind = if (payment.isComplaint) languageText("Plainte", "شكوى") else languageText("Dossier", "ملف")
                    val targetTitle = if (payment.isComplaint) {
                        complaintRecords.firstOrNull { it.number == payment.caseNumber && it.year == payment.caseYear && payment.client in complaintClients(it) }?.title
                    } else {
                        records.firstOrNull { it.number == payment.caseNumber && it.year == payment.caseYear }?.title
                    }
                    addView(label(targetTitle?.ifBlank { targetKind } ?: targetKind, 18, ink, true).apply { gravity = Gravity.CENTER })
                    addView(label(targetKind, 14, muted, false).apply { gravity = Gravity.CENTER }, marginParams(0, 3, 0, 0))
                    addView(label("${payment.caseNumber}/${payment.caseYear.takeLast(2)}", 17, ink, true).apply { gravity = Gravity.CENTER }, marginParams(0, 4, 0, 0))
                    addView(label("${payment.amount} DA${paymentDateSuffix(payment)}", 20, ink, true).apply { gravity = Gravity.CENTER })
                    addView(label("Payé: $paidTotal DA    Reste: $remaining DA", 17, muted, false).apply { gravity = Gravity.CENTER }, marginParams(0, 5, 0, 0))
                    if (payment.dateForPaid && payment.paidAmounts.isNotEmpty()) {
                        addView(label(paidInstallmentLines(payment), 14, muted, false).apply { gravity = Gravity.CENTER }, marginParams(0, 4, 0, 0))
                    }
                    addView(LinearLayout(this@MainActivity).apply {
                        orientation = LinearLayout.HORIZONTAL
                        addView(actionButton(languageText("Modifier", "تعديل")) { showEditPaymentDialog(paymentIndex) { showClientDetails(client) } }, LinearLayout.LayoutParams(0, dp(50), 1f))
                        addView(actionButton(languageText("Supprimer", "حذف")) { confirmDeletePaymentFromClient(paymentIndex, client) }, marginWeightParams(8, 1f))
                    }, marginParams(0, 8, 0, 0))
                }, marginParams(0, 0, 0, 8))
            }
        }, marginParams(0, 22, 0, 0))
        content.addView(bilingualLabel("Note", "ملاحظة", 17, ink, true), marginParams(0, 18, 0, 6))
        val clientNote = EditText(this).apply {
            hint = languageText("Ajouter une note", "إضافة ملاحظة")
            minLines = 4
            gravity = Gravity.TOP
            tag = "theme_asset:input_note_clients_page"
            setText(account.getString("clientNote:$client", "").orEmpty())
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                    account.edit().putString("clientNote:$client", s?.toString().orEmpty()).apply()
                }
                override fun afterTextChanged(s: Editable?) = Unit
            })
        }
        content.addView(styleInput(clientNote), LinearLayout.LayoutParams(-1, dp(130)))
        setContentView(pageWithHeader(ScrollView(this).apply { addView(content) }))
    }

    private fun confirmDeletePaymentFromClient(paymentIndex: Int, client: String) {
        PopupDialogBuilder(this)
            .setTitle(languageText("Supprimer ce paiement ?", "حذف هذا الدفع؟"))
            .setNegativeButton(languageText("Non", "لا"), null)
            .setPositiveButton(languageText("Oui", "نعم")) { _, _ ->
                if (paymentIndex in payments.indices) payments.removeAt(paymentIndex)
                saveLocalData()
                showClientDetails(client)
            }
            .show()
    }

    private fun updateAdverseStatus(record: CaseRecord, status: String) {
        val clients = caseClients(record)
        if (clients.size == 1) {
            updateClientStatus(clients.single(), status)
            if (currentPage != "client_details") {
                caseRecords.firstOrNull { caseKey(it) == caseKey(record) }?.let { showCaseDetails(it) }
            }
            return
        }
        val index = caseRecords.indexOfFirst { caseKey(it) == caseKey(record) }
        if (index >= 0) {
            caseRecords[index] = caseRecords[index].copy(adverseStatus = status)
            saveLocalData()
            if (currentPage == "client_details") {
                selectedClient?.let { showClientDetails(it) } ?: showCaseDetails(caseRecords[index])
            } else {
                showCaseDetails(caseRecords[index])
            }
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
        setOnLongClickListener {
            if (text.isNullOrBlank()) {
                false
            } else {
                copyTextToClipboard(text.toString())
                true
            }
        }
        setTextColor(ink)
    })

    private fun showEditClientDialog(client: String) {
        val sourceProfile = clientProfileRecord(client)
        val sourceRecord = sourceProfile?.first
        val clientIndex = sourceProfile?.second ?: 0
        val sourceComplaintProfile = complaintClientProfileRecord(client)
        val sourceComplaint = sourceComplaintProfile?.first
        val complaintIndex = sourceComplaintProfile?.second ?: 0
        val sourceDetails = sourceRecord?.let { caseClientDetails(it, clientIndex) }
            ?: sourceComplaint?.let { complaintClientDetails(it, complaintIndex) }
        val nameParts = splitClientName(client)
        val numberInput = styleInput(EditText(this).apply {
            setText(clientNumber(client))
            textSize = 22f
            hint = languageText("Numéro du client", "رقم الزبون")
            inputType = InputType.TYPE_CLASS_NUMBER
            gravity = Gravity.CENTER
        })
        val firstNameInput = styleInput(EditText(this).apply {
            setText(nameParts.first)
            textSize = 22f
            hint = languageText("Prénom", "الاسم")
            gravity = Gravity.CENTER
        })
        val lastNameInput = styleInput(EditText(this).apply {
            setText(nameParts.second)
            textSize = 22f
            hint = languageText("Nom", "اللقب")
            gravity = Gravity.CENTER
        })
        val addressInput = styleInput(EditText(this).apply { setText(sourceRecord?.address.orEmpty()); textSize = 18f; hint = languageText("Adresse", "العنوان"); gravity = Gravity.CENTER })
        val phoneValues = sourceRecord?.let { caseClientPhones(it, clientIndex) }
            .orEmpty()
            .ifBlank { sourceComplaint?.let { complaintClientPhone(it, complaintIndex) }.orEmpty() }
            .split(" / ").map { it.trim() }.filter { it.isNotBlank() }
        val phoneInput = EditText(this).apply { setText(phoneValues.firstOrNull().orEmpty()); textSize = 22f; hint = languageText("Tel", "هاتف"); gravity = Gravity.CENTER }
        val emailInput = styleInput(EditText(this).apply { setText(sourceRecord?.let { caseClientEmail(it, clientIndex) }.orEmpty()); textSize = 18f; hint = languageText("Email", "بريد إلكتروني"); inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS; gravity = Gravity.CENTER })
        val phoneInputs = mutableListOf(phoneInput)
        val phoneSection = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(styleInput(phoneInput))
            phoneValues.drop(1).forEachIndexed { index, value ->
                val extraPhone = EditText(this@MainActivity).apply { setText(value); textSize = 22f; hint = languageText("Tel ${index + 2}", "هاتف ${index + 2}"); gravity = Gravity.CENTER }
                phoneInputs.add(extraPhone)
                addView(styleInput(extraPhone), marginParams(0, 6, 0, 0))
            }
            addView(Button(this@MainActivity).apply {
                text = languageText("+ Ajouter un numéro", "إضافة رقم")
                textSize = 14f
                isAllCaps = false
                setTextColor(green)
                setBackgroundColor(Color.TRANSPARENT)
                setOnClickListener {
                    val extraPhone = EditText(this@MainActivity).apply { textSize = 22f; hint = languageText("Tel ${phoneInputs.size + 1}", "هاتف ${phoneInputs.size + 1}"); gravity = Gravity.CENTER }
                    phoneInputs.add(extraPhone)
                    addView(styleInput(extraPhone), indexOfChild(this), marginParams(0, 6, 0, 0))
                }
            }, marginParams(0, 6, 0, 0))
        }
        val clientDetails = additionalClientDetailsSection(listOf(sourceDetails?.first.orEmpty(), sourceDetails?.second.orEmpty(), sourceDetails?.third.orEmpty()))
        val form = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), 0)
            addView(numberInput, marginParams(0, 0, 0, 8))
            addView(bilingualLabel("Nom et prénom", "الاسم واللقب", 20, ink, true))
            addView(nameFieldsRow(firstNameInput, lastNameInput), marginParams(0, 8, 0, 0))
            addView(addressInput, marginParams(0, 8, 0, 0))
            addView(emailInput, marginParams(0, 8, 0, 0))
            addView(clientDetails.first, marginParams(0, 8, 0, 0))
            addView(bilingualLabel("Téléphone", "الهاتف", 20, ink, true), marginParams(0, 12, 0, 0))
            addView(phoneSection, marginParams(0, 8, 0, 0))
        }
        val cancelButton = wizardActionButton(languageText("Annuler", "إلغاء"))
        val saveButton = wizardActionButton(languageText("Enregistrer", "حفظ"))
        val dialog = PopupDialogBuilder(this)
            .setTitle(languageText("Modifier le client", "تعديل الزبون"))
            .setView(wizardDialogContent(form, wizardActionRow(listOf(cancelButton, saveButton))))
            .create()
        dialog.setOnShowListener { styleTheme2Dialog(dialog) }
        cancelButton.setOnClickListener { dialog.dismiss() }
        saveButton.setOnClickListener {
            val newName = "${firstNameInput.text} ${lastNameInput.text}".trim()
            if (newName.isBlank()) {
                toast(languageText("Le nom du client est obligatoire", "اسم الزبون إجباري"))
                return@setOnClickListener
            }
            val enteredNumber = normalizedClientNumber(numberInput.text.toString())
            if (enteredNumber == null) {
                toast(languageText("Le numéro doit contenir entre 3 et 5 chiffres", "رقم الزبون يجب أن يحتوي من 3 إلى 5 أرقام"))
                return@setOnClickListener
            }
            if (!clientNumberIsAvailable(enteredNumber, client)) {
                toast(languageText("Ce numéro de client est déjà utilisé", "رقم الزبون مستخدم مسبقا"))
                return@setOnClickListener
            }
            val newPhone = phoneInputs.map { it.text.toString().trim() }.filter { it.isNotBlank() }.joinToString(" / ")
            val updatedDetails = Triple(
                clientDetails.second[0].text.toString().trim(),
                clientDetails.second[1].text.toString().trim(),
                clientDetails.second[2].text.toString().trim()
            )
            syncClientProfile(
                client,
                newName,
                newPhone,
                emailInput.text.toString().trim(),
                updatedDetails,
                addressInput.text.toString().trim(),
                sourceRecord?.adverseStatus
            )
            setClientNumber(client, newName, enteredNumber)
            saveLocalData()
            saveComplaints()
            dialog.dismiss()
            showClientDetails(newName)
        }
        dialog.show()
    }

    private fun additionalClientDetailsSection(values: List<String> = emptyList()): Pair<View, List<EditText>> {
        val fields = listOf(
            EditText(this).apply { hint = languageText("Date de naissance", "تاريخ الميلاد") },
            EditText(this).apply { hint = languageText("Père", "الأب") },
            EditText(this).apply { hint = languageText("Mère", "الأم") }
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
                text = languageText("+ Ajouter des détails", "إضافة معلومات")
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
        ensureClientNumbers()
        val map = clientNumbersMap()
        val stored = map.optString(client, "")
        if (normalizedClientNumber(stored) != null) return normalizedClientNumber(stored)!!
        return "%03d".format((allClientNames().indexOf(client) + 1).coerceAtLeast(1))
    }

    private fun pageContent(french: String, arabic: String): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(20), dp(24), dp(20), dp(24))
        setBackgroundColor(Color.TRANSPARENT)
        addView(bilingualLabel(french, arabic, 26, ink, true), marginParams(0, 0, 0, 24))
    }

    private fun centeredBilingualLabel(french: String, arabic: String, size: Int, color: Int, bold: Boolean): TextView = label(languageText(french, arabic), size, color, bold).apply {
        gravity = Gravity.CENTER
        textDirection = View.TEXT_DIRECTION_LTR
        setTextIsSelectable(false)
    }

    private fun renderCaseColumn(container: LinearLayout, archived: Boolean, query: String) {
        container.removeAllViews()
        val records = caseRecords.filter { it.disposed == archived && matchesSearch(it, query) }
        if (records.isEmpty()) container.addView(bilingualLabel("Aucun dossier", "لا توجد ملفات", 15, muted, false))
        records.forEach { record ->
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(16), dp(14), dp(16), dp(14))
                applyCardBackground(if (archived) "archive_case" else "current_case", popupGreen)
                elevation = dp(2).toFloat()
                addView(numberRow(record.number, record.year))
                if (record.indexNumber.isNotBlank()) addView(numberRow(record.indexNumber, record.indexYear.ifBlank { record.year }, isIndex = true))
                listOf(displayClientName(record.client), displayAdverseName(record), record.title)
                    .filter { it.isNotBlank() }
                    .forEach { value -> addView(label(value, 19, ink, true).apply { gravity = Gravity.CENTER }, marginParams(0, 8, 0, 0)) }
                if (archived) {
                    val deliberation = deliberationUpdate(record)
                    val deliberationDate = deliberation?.date?.takeIf { it.isNotBlank() }
                        ?: record.closedScheduleDate.takeIf { it.isNotBlank() }
                        ?: languageText("Date not recorded", "التاريخ غير مسجل")
                    val deliberationReason = deliberation?.reason?.takeIf { it.isNotBlank() }
                        ?: record.originalDeliberationReason.takeIf { it.isNotBlank() }
                        ?: languageText("Deliberation not recorded", "المداولة غير مسجلة")
                    addView(label(deliberationDate, 15, muted, false).apply {
                        gravity = Gravity.CENTER
                        maxLines = 1
                    }, marginParams(0, 6, 0, 0))
                    addView(label(deliberationReason, 14, muted, false).apply {
                        gravity = Gravity.CENTER
                        maxLines = 2
                    }, marginParams(0, 4, 0, 0))
                    recoursAudiences.firstOrNull { it.sourceCaseKey == caseKey(record) }?.let { procedure ->
                        val relation = if (procedure.isAppeal) {
                            languageText("Appel formé sur ce dossier", "مستأنف فيها")
                        } else {
                            languageText("Recours formé sur ce dossier", "مطعون فيها")
                        }
                        addView(label(relation, 15, gold, true).apply {
                            gravity = Gravity.CENTER
                        }, marginParams(0, 5, 0, 0))
                    }
                    linkedOppositionCase(record)?.let {
                        addView(label(
                            languageText("Opposition registered on this case", "سُجلت معارضة في هذا الملف"),
                            15,
                            gold,
                            true
                        ).apply { gravity = Gravity.CENTER }, marginParams(0, 5, 0, 0))
                    }
                }
                setOnClickListener { openCaseDetails(record) }
            }
            val displayedCard = if (archived) wrapCardWithInfoButton(card, record) else card
            container.addView(displayedCard, fixedCardLayout(0, if (archived) 250 else 170, 10))
        }
    }

    private fun caseColumn(archived: Boolean): View = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        renderCaseColumn(this, archived, "")
    }

    private fun numberRow(number: String, year: String, indexNumber: String = "", indexYear: String = "", isIndex: Boolean = false): View = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER
        layoutDirection = if (currentLanguage() == LANG_AR) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
        if (isIndex) {
            addView(label(indexCardNumber(number, year, ""), 13, muted, false).apply {
                gravity = Gravity.CENTER
            }, LinearLayout.LayoutParams(-1, -2))
        } else {
            addView(label(languageText("Affaire N.", "قضية رقم"), 16, green, true).apply { gravity = Gravity.CENTER }, LinearLayout.LayoutParams(0, -2, 1f))
            addView(label("${number}/${year.trim().takeLast(2)}", 22, green, true).apply { gravity = Gravity.CENTER }, LinearLayout.LayoutParams(0, -2, 1f))
        }
    }

    private fun complaintNumberRow(complaint: ComplaintRecord): View = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER
        layoutDirection = if (currentLanguage() == LANG_AR) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
        addView(compactCardText(label("${complaint.number}/${complaint.year.trim().takeLast(2)}", 22, green, true).apply { gravity = Gravity.CENTER }), LinearLayout.LayoutParams(0, -2, 1f))
    }

    private fun displayComplaintAdverse(value: String): String =
        value.split(" || ").map { it.trim() }.filter { it.isNotBlank() }.joinToString("\n")

    private fun complaintLatestProcedureDate(complaint: ComplaintRecord): String =
        complaintUpdates[complaintKey(complaint)].orEmpty().lastOrNull()?.date
            ?.takeIf { it.isNotBlank() }
            ?: complaint.date.ifBlank { languageText("Sans Date", "بدون تاريخ") }

    private fun complaintFilingDate(complaint: ComplaintRecord): String? =
        ComplaintDeadlineRules.filingDate(
            complaint.date,
            complaintUpdates[complaintKey(complaint)].orEmpty().map {
                ComplaintDeadlineRules.Procedure(it.status, it.date)
            }
        )

    private fun complaintDeadline(complaint: ComplaintRecord): Long? =
        complaintFilingDate(complaint)?.let(ComplaintDeadlineRules::deadline)

    private fun complaintCountdown(complaint: ComplaintRecord): TextView = TextView(this).apply {
        tag = "theme3_text_white"
        gravity = Gravity.CENTER
        textSize = 16f
        setPadding(dp(6), dp(8), dp(6), dp(8))
        contentDescription = languageText("Délai de la plainte", "أجل الشكوى")
        setOnClickListener { openComplaintDetails(complaint) }
        val deadline = complaintDeadline(complaint)
        if (deadline == null) {
            text = languageText("Date de dépôt manquante", "بدون تاريخ إيداع")
            setTextColor(Color.WHITE)
            background = countdownBackground("countdown_button_reminder", green)
            return@apply
        }
        val update = object : Runnable {
            override fun run() {
                val remaining = deadline - System.currentTimeMillis()
                when (DeadlineDisplayRules.phase(remaining)) {
                    DeadlinePhase.EXPIRED -> {
                        text = languageText("Délai expiré", "انتهى الأجل")
                        setTextColor(Color.WHITE)
                        background = countdownBackground("countdown_button_deadline_expired", Color.rgb(150, 44, 40))
                        clearAnimation()
                    }
                    DeadlinePhase.VERY_SOON -> {
                        text = languageText(
                            "Très bientôt\n${formatComplaintCountdown(remaining)}",
                            "قريبا جدا\n${formatComplaintCountdown(remaining)}"
                        )
                        setTextColor(Color.WHITE)
                        background = countdownBackground("countdown_button_very_soon", Color.rgb(190, 52, 48))
                        startPulseAnimation(this@apply)
                        postDelayed(this, 1000L)
                    }
                    DeadlinePhase.SOON -> {
                        text = languageText(
                            "Bientôt\n${formatComplaintCountdown(remaining)}",
                            "قريبا\n${formatComplaintCountdown(remaining)}"
                        )
                        setTextColor(Color.WHITE)
                        background = countdownBackground("countdown_button_soon", Color.rgb(218, 139, 31))
                        startPulseAnimation(this@apply)
                        postDelayed(this, 1000L)
                    }
                    DeadlinePhase.ALERT -> {
                        text = languageText(
                            "Rappel\n${formatComplaintCountdown(remaining)}",
                            "تنبيه\n${formatComplaintCountdown(remaining)}"
                        )
                        setTextColor(Color.WHITE)
                        background = countdownBackground("countdown_button_reminder", green)
                        startPulseAnimation(this@apply)
                        postDelayed(this, 1000L)
                    }
                    DeadlinePhase.BEFORE_ALERT -> {
                        text = formatComplaintCountdown(remaining)
                        setTextColor(Color.WHITE)
                        background = countdownBackground("countdown_button_reminder", green)
                        postDelayed(this, 1000L)
                    }
                }
            }
        }
        post(update)
    }

    private fun formatComplaintCountdown(milliseconds: Long): String {
        val totalSeconds = (milliseconds / 1000L).coerceAtLeast(0L)
        val days = totalSeconds / 86_400L
        val hours = (totalSeconds % 86_400L) / 3_600L
        val minutes = (totalSeconds % 3_600L) / 60L
        val seconds = totalSeconds % 60L
        val dayLabel = languageText("j", "ي")
        return "%d %s %02d:%02d:%02d".format(Locale.US, days, dayLabel, hours, minutes, seconds)
    }

    private fun uploadRow(french: String, arabic: String, actionFrench: String, actionArabic: String, requestCode: Int): View = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(14), dp(12), dp(8), dp(12))
        setBackgroundColor(popupGreen)
        addView(bilingualLabel(french, arabic, 16, ink, true))
        addView(Button(this@MainActivity).apply {
            text = languageText(actionFrench, actionArabic)
            textSize = 13f
            isAllCaps = false
            setTextColor(green)
            setBackgroundColor(Color.TRANSPARENT)
            iconAsset("gallery", currentPage)?.let { setCompoundDrawablesWithIntrinsicBounds(null, null, it, null) }
                ?: setCompoundDrawablesWithIntrinsicBounds(0, 0, android.R.drawable.ic_menu_gallery, 0)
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
            setBackgroundColor(Color.TRANSPARENT)
        }
        if (record.disposed) {
            root.addView(closedCaseContent(record), LinearLayout.LayoutParams(-1, 0, 1f))
            root.addView(actionButton(languageText("Ajouter un paiement", "إضافة دفعة")) {
                showAddPaymentDialog(initialClient = caseClients(record).firstOrNull(), initialCase = record) { showCaseDetails(record) }
            }, LinearLayout.LayoutParams(-1, dp(58)).apply { setMargins(dp(20), dp(8), dp(20), dp(8)) })
            val canAddAppeal = canAddAppealFromCase(record)
            val canAddRecours = canAddRecoursFromCase(record)
            if (requiresOppositionBeforeAppeal(record) && linkedOppositionCase(record) == null) {
                root.addView(Button(this).apply {
                    text = if (record.notificationDate.isBlank()) {
                        languageText("Enregistrer la notification", "تسجيل التبليغ")
                    } else {
                        languageText("+ Ajouter une opposition", "+ إضافة معارضة")
                    }
                    textSize = 16f
                    isAllCaps = false
                    setTextColor(ink)
                    background = roundedSurface(bottomGreen)
                    elevation = dp(2).toFloat()
                    setOnClickListener {
                        if (record.notificationDate.isBlank()) showCaseNotificationDatePicker(record)
                        else showOppositionDatePicker(record)
                    }
                }, LinearLayout.LayoutParams(-1, dp(58)).apply { setMargins(dp(20), dp(12), dp(20), dp(8)) })
            }
            if ((canAddAppeal || canAddRecours) && deliberationDate(record) != null) {
                root.addView(Button(this).apply {
                    text = if (canAddAppeal) {
                        languageText("+ Ajouter un appel", "+ إضافة استئناف")
                    } else {
                        languageText("+ Ajouter un recours", "+ إضافة طعن")
                    }
                    textSize = 16f
                    isAllCaps = false
                    setTextColor(ink)
                    background = roundedSurface(bottomGreen)
                    elevation = dp(2).toFloat()
                    setOnClickListener {
                        showRecoursAudienceDialog(record, isAppeal = canAddAppeal)
                    }
                }, LinearLayout.LayoutParams(-1, dp(58)).apply { setMargins(dp(20), dp(12), dp(20), dp(8)) })
            }
            root.addView(Button(this).apply {
                text = languageText("Restaurer", "استرجاع الملف")
                textSize = 16f
                isAllCaps = false
                setTextColor(ink)
                background = roundedSurface(bottomGreen)
                elevation = dp(2).toFloat()
                setOnClickListener {
                    val index = caseRecords.indexOfFirst { it.number == record.number && it.year == record.year }
                    caseUpdates[caseKey(record)]?.removeAll(::isDeliberationUpdate)
                    if (index >= 0) caseRecords[index] = record.copy(disposed = false, deadlineArchived = false)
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
            text = languageText("Modifier", "تعديل")
            textSize = 16f
            isAllCaps = false
            setTextColor(ink)
            background = roundedSurface(bottomGreen)
            elevation = dp(2).toFloat()
            setOnClickListener { showEditCase(record) }
        }.apply { tabActionStyle() }, LinearLayout.LayoutParams(-1, dp(66)).apply { setMargins(dp(20), dp(30), dp(20), dp(8)) })
        root.addView(actionButton(languageText("Ajouter un paiement", "إضافة دفعة")) {
            showAddPaymentDialog(initialClient = caseClients(record).firstOrNull(), initialCase = record) { showCaseDetails(record) }
        }, LinearLayout.LayoutParams(-1, dp(58)).apply { setMargins(dp(20), 0, dp(20), dp(8)) })
        val tabContainer = TabSwipeLayout(this)
        val names = listOf(languageText("Infos", "معلومات") to "", languageText("Mise A Jour", "التحديثات") to "", languageText("Notes", "ملاحظات") to "")
        var selectedTab = selectedCaseTab
        val updateButton = actionButton(languageText("Mettre à jour", "تحديث")) { showUpdateDialog(record) }.apply { tabActionStyle() }
        val reminderStatus = bilingualLabel("Rappel: ${caseReminders[caseKey(record)]?.let { if (it.enabled) "Activé · ${it.leadTime}" else "Désactivé" } ?: "Désactivé"}", "التذكير: ${caseReminders[caseKey(record)]?.let { if (it.enabled) "مفعل · ${it.leadTime}" else "غير مفعل" } ?: "غير مفعل"}", 15, ink, false)
        fun refreshFixedActions() {
            updateButton.visibility = if (selectedTab == 1) View.VISIBLE else View.GONE
            reminderStatus.visibility = if (selectedTab == 0) View.VISIBLE else View.GONE
        }
        lateinit var tabButtons: List<Button>
        val panel = FrameLayout(this)
        tabButtons = names.mapIndexed { index, name ->
            Button(this).apply {
                text = name.first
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
                text = languageText("Archiver", "غلق الملف")
                textSize = 15f
                isAllCaps = false
                setTextColor(ink)
                background = roundedSurface(bottomGreen)
                elevation = dp(2).toFloat()
                setOnClickListener { confirmArchiveCase(record) }
            }, LinearLayout.LayoutParams(-1, dp(58)).apply { setMargins(dp(20), dp(12), dp(20), dp(8)) })
            root.addView(deleteCaseButton(record), LinearLayout.LayoutParams(-1, dp(58)).apply { setMargins(dp(20), dp(0), dp(20), dp(24)) })
        }
        setContentView(root)
    }

    private fun deleteCaseButton(record: CaseRecord): View = Button(this).apply {
        text = languageText("Supprimer", "حذف")
        textSize = 15f
        isAllCaps = false
        setTextColor(ink)
        background = exactThemeAsset("button_delete_case_page") ?: roundedSurface(Color.rgb(183, 55, 55))
        elevation = dp(2).toFloat()
        setOnClickListener { confirmDeleteCase(record) }
    }

    private fun showRecoursDetails(audience: RecoursAudience) {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.TRANSPARENT)
        }
        root.addView(label(
            if (audience.isAppeal) languageText("Appel", "الاستئناف")
            else languageText("Recours", "الطعون"),
            20, ink, true
        ).apply {
            gravity = Gravity.CENTER
            setPadding(0, dp(10), 0, dp(2))
        }, LinearLayout.LayoutParams(-1, -2))
        root.addView(Button(this).apply {
            text = languageText("Modifier", "تعديل")
            textSize = 16f
            isAllCaps = false
            setTextColor(ink)
            background = roundedSurface(bottomGreen)
            elevation = dp(2).toFloat()
            setOnClickListener { showRecoursAudienceEditDialog(audience) }
        }.apply { tabActionStyle() }, LinearLayout.LayoutParams(-1, dp(66)).apply {
            setMargins(dp(20), dp(12), dp(20), dp(8))
        })
        val tabContainer = TabSwipeLayout(this)
        val names = listOf(
            languageText("Infos", "معلومات"),
            languageText("Mise A Jour", "التحديثات"),
            languageText("Notes", "ملاحظات")
        )
        var selectedTab = selectedRecoursTab.coerceIn(0, names.lastIndex)
        val updateButton = actionButton(languageText("Mettre à jour", "تحديث")) {
            showRecoursAudienceUpdateDialog(audience)
        }.apply { tabActionStyle() }
        val reminderText = recoursAudienceReminders[audience.id]
        val reminderStatus = bilingualLabel(
            "Rappel: ${reminderText ?: "Désactivé"}",
            "التذكير: ${reminderText ?: "غير مفعل"}",
            15,
            ink,
            false
        ).apply { setOnClickListener { showRecoursAudienceReminderDialog(audience) } }
        fun refreshFixedActions() {
            updateButton.visibility = if (selectedTab == 1) View.VISIBLE else View.GONE
            reminderStatus.visibility = if (selectedTab == 0) View.VISIBLE else View.GONE
        }
        lateinit var tabButtons: List<Button>
        val panel = FrameLayout(this)
        tabButtons = names.mapIndexed { index, tabName ->
            Button(this).apply {
                text = tabName
                textSize = 12f
                isAllCaps = false
                tabButtonStyle(index == selectedTab)
                elevation = dp(2).toFloat()
                setOnClickListener {
                    selectedTab = index
                    selectedRecoursTab = index
                    refreshFixedActions()
                    refreshRecoursAudienceTab(panel, audience, selectedTab, tabButtons)
                }
            }
        }
        tabButtons.forEachIndexed { index, button ->
            tabContainer.addView(button, if (index == 0) {
                LinearLayout.LayoutParams(0, dp(54), 1f)
            } else marginWeightParams(8, 1f).apply { height = dp(54) })
        }
        tabContainer.selectedIndex = selectedTab
        tabContainer.setOnSwipeListener { target ->
            selectedTab = target
            selectedRecoursTab = target
            refreshFixedActions()
            refreshRecoursAudienceTab(panel, audience, target, tabButtons)
        }
        root.addView(tabContainer)
        refreshRecoursAudienceTab(panel, audience, selectedTab, tabButtons)
        refreshFixedActions()
        root.addView(panel, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(reminderStatus, LinearLayout.LayoutParams(-1, dp(42)).apply {
            setMargins(dp(20), 0, dp(20), dp(4))
        })
        root.addView(updateButton, LinearLayout.LayoutParams(-1, dp(60)).apply {
            setMargins(dp(20), 0, dp(20), dp(8))
        })
        root.addView(Button(this).apply {
            text = if (audience.archived) languageText("Restaurer", "استرجاع") else languageText("Archiver", "أرشفة")
            textSize = 15f
            isAllCaps = false
            setTextColor(ink)
            background = roundedSurface(bottomGreen)
            elevation = dp(2).toFloat()
            setOnClickListener { setRecoursAudienceArchived(audience, !audience.archived) }
        }, LinearLayout.LayoutParams(-1, dp(58)).apply {
            setMargins(dp(20), dp(8), dp(20), dp(8))
        })
        root.addView(Button(this).apply {
            text = languageText("Supprimer", "حذف")
            textSize = 15f
            isAllCaps = false
            setTextColor(ink)
            background = exactThemeAsset("button_delete_case_page") ?: roundedSurface(Color.rgb(183, 55, 55))
            elevation = dp(2).toFloat()
            setOnClickListener { confirmDeleteRecoursAudience(audience) }
        }, LinearLayout.LayoutParams(-1, dp(58)).apply {
            setMargins(dp(20), dp(0), dp(20), dp(24))
        })
        setContentView(root)
    }

    private fun setRecoursAudienceArchived(audience: RecoursAudience, archived: Boolean) {
        val index = recoursAudiences.indexOfFirst { it.id == audience.id }
        if (index < 0) return
        recoursAudiences[index] = audience.copy(archived = archived)
        saveLocalData()
        selectedRecoursAudience = recoursAudiences[index]
        if (archived) {
            showDossiersPage(true)
        } else {
            currentPage = "dashboard"
            pageHistory.clear()
            showDashboard()
        }
    }

    private fun refreshRecoursAudienceTab(panel: FrameLayout, audience: RecoursAudience, selected: Int, buttons: List<Button>) {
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
                val clientParties = AppealPartyParser.parse(audience.client, "appellant")
                val adverseParties = AppealPartyParser.parse(audience.adverse, "respondent")
                val infoLines = mutableListOf(
                    Triple(
                        if (audience.isAppeal) "Numéro du dossier en appel" else "Numéro du recours",
                        if (audience.isAppeal) "رقم ملف الاستئناف" else "رقم الطعن",
                        audience.caseNumber
                    ),
                    Triple("Date de départ", "تاريخ الانطلاق", audience.startDate),
                    Triple("Prochaine audience", "الجلسة القادمة", audience.hearingDate),
                    Triple("Titre", "العنوان", audience.title),
                    Triple("Client", "الزبون", displayClientName(clientParties.joinToString(" || ") { it.name })),
                    Triple("Partie adverse", "الخصم", displayAdverseName(adverseParties.joinToString(" || ") { it.name }, "", "")),
                    Triple("Juridiction", "الجهة", displayChoice(audience.jurisdiction)),
                    Triple("Type", "النوع", displayChoice(audience.type)),
                    Triple("Wilaya", "الولاية", displayChoice(audience.wilaya)),
                    Triple("Date d'appel du ministère public", "تاريخ استئناف النيابة", audience.prosecutionAppealDate)
                )
                if (audience.isAppeal && clientParties.isNotEmpty()) {
                    infoLines.add(Triple(
                        "Qualité du client",
                        "صفة الزبون",
                        clientParties.joinToString(" / ") { displayCasePosition(it.role) }
                    ))
                }
                if (audience.isAppeal && adverseParties.isNotEmpty()) {
                    infoLines.add(Triple(
                        "Qualité de la partie adverse",
                        "صفة الخصم",
                        adverseParties.joinToString(" / ") { displayCasePosition(it.role) }
                    ))
                }
                infoLines.filter { it.third.isNotBlank() }.forEach { line ->
                    content.addView(centeredInfo(line.first, line.second, line.third), marginParams(0, 0, 0, 18))
                }
                caseRecords.firstOrNull { caseKey(it) == audience.sourceCaseKey }?.let { sourceCase ->
                    content.addView(centeredInfo("Dossier d'origine", "الملف الأصلي", displayCaseNumber(sourceCase)), marginParams(0, 0, 0, 18))
                    if (sourceCase.articleText.isNotBlank()) {
                        content.addView(centeredInfo("Article de loi", "نص المادة", sourceCase.articleText), marginParams(0, 0, 0, 18))
                    }
                    if (sourceCase.phone.isNotBlank()) {
                        content.addView(centeredInfo("Téléphone", "الهاتف", sourceCase.phone), marginParams(0, 0, 0, 18))
                    }
                    if (sourceCase.adverseStatus.isNotBlank()) {
                        content.addView(centeredInfo("Statut", "الحالة", displayAccusedStatus(sourceCase.adverseStatus)), marginParams(0, 0, 0, 18))
                    }
                    if (sourceCase.clientPosition.isNotBlank()) {
                        content.addView(centeredInfo("Qualité du client", "صفة الزبون", displayCasePositions(sourceCase.clientPosition)), marginParams(0, 0, 0, 18))
                    }
                    if (sourceCase.adversePosition.isNotBlank()) {
                        content.addView(centeredInfo("Qualité de la partie adverse", "صفة الخصم", displayCasePositions(sourceCase.adversePosition)), marginParams(0, 0, 0, 18))
                    }
                    val location = listOf(sourceCase.wilaya, sourceCase.daira, sourceCase.commune).filter { it.isNotBlank() }.joinToString(" · ") { displayChoice(it) }
                    if (location.isNotBlank()) {
                        content.addView(centeredInfo("Lieu", "المكان", location), marginParams(0, 0, 0, 18))
                    }
                }
            }
            1 -> {
                content.addView(bilingualLabel("Audiences et ajournements", "الجلسات والتأجيلات", 16, ink, true))
                content.addView(bilingualLabel(audience.hearingDate, audience.hearingDate, 15, muted, false), marginParams(0, 12, 0, 0))
                recoursAudienceUpdates[audience.id].orEmpty().forEachIndexed { index, update ->
                    val updateBlock = LinearLayout(this).apply {
                        orientation = LinearLayout.VERTICAL
                        gravity = Gravity.CENTER_HORIZONTAL
                        setPadding(dp(12), dp(12), dp(12), dp(12))
                        background = exactThemeAsset("card_mise_a_jour") ?: roundedSurface(popupGreen)
                        addView(label(update.status, 22, ink, true).apply { gravity = Gravity.CENTER })
                        addView(label(update.date, 20, muted, true).apply { gravity = Gravity.CENTER }, marginParams(0, 5, 0, 0))
                        addView(LinearLayout(this@MainActivity).apply {
                            addView(label(languageText("Raison", "السبب"), 16, muted, false).apply { gravity = Gravity.CENTER }, LinearLayout.LayoutParams(0, -2, 1f))
                            addView(label(displayUpdateReason(update.reason), 18, ink, true).apply { gravity = Gravity.CENTER }, LinearLayout.LayoutParams(0, -2, 2f))
                        }, LinearLayout.LayoutParams(-1, -2))
                    }
                    updateBlock.setOnClickListener { showRecoursAudienceUpdateActions(audience, index) }
                    content.addView(updateBlock, marginParams(0, 12, 0, 4))
                }
            }
            else -> {
                val noteField = EditText(this).apply {
                    hint = languageText("Écrire une note", "اكتب ملاحظة")
                    gravity = Gravity.TOP
                    minLines = 7
                    setText(recoursAudienceNotes[audience.id].orEmpty())
                    tag = "theme_asset:card_note"
                    setTextColor(ink)
                    addTextChangedListener(object : TextWatcher {
                        override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
                        override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                            recoursAudienceNotes[audience.id] = s?.toString().orEmpty()
                            saveLocalData()
                        }
                        override fun afterTextChanged(s: Editable?) = Unit
                    })
                }
                content.addView(noteField, LinearLayout.LayoutParams(-1, dp(180)))
            }
        }
        panel.addView(ScrollView(this).apply { addView(content) }, FrameLayout.LayoutParams(-1, -1))
    }

    private fun showRecoursAudienceUpdateActions(audience: RecoursAudience, index: Int) {
        val actions = arrayOf(languageText("Modifier", "تعديل"), languageText("Supprimer", "حذف"))
        val dialog = PopupDialogBuilder(this)
            .setTitle(languageText("Mise à jour", "التحديث"))
            .setItems(actions) { _, choice ->
                if (choice == 0) showRecoursAudienceUpdateDialog(audience, index)
                else {
                    recoursAudienceUpdates[audience.id]?.removeAt(index)
                    saveLocalData()
                    showRecoursDetails(audience)
                }
            }
            .setNegativeButton(languageText("Annuler", "إلغاء"), null)
            .create()
        dialog.setOnShowListener { styleTheme2Dialog(dialog) }
        dialog.show()
    }

    private fun showRecoursAudienceUpdateDialog(audience: RecoursAudience, editIndex: Int? = null) {
        val existing = editIndex?.let { recoursAudienceUpdates[audience.id]?.getOrNull(it) }
        val calendar = Calendar.getInstance()
        val existingDate = existing?.date?.let { value ->
            runCatching { SimpleDateFormat("dd/MM/yyyy", Locale.US).apply { isLenient = false }.parse(value) }.getOrNull()
        }
        existingDate?.let { calendar.time = it }
        showCourtDatePicker(calendar) { year, month, day ->
            val date = "%02d/%02d/%04d".format(day, month + 1, year)
            val reason = styleInput(EditText(this).apply {
                hint = languageText("Raison", "السبب")
                setText(existing?.reason.orEmpty())
            })
            val dialog = PopupDialogBuilder(this)
                .setTitle(languageText("Mise à jour", "التحديث"))
                .setView(reason)
                .setNegativeButton(languageText("Annuler", "إلغاء"), null)
                .setPositiveButton(languageText("Enregistrer", "حفظ"), null)
                .create()
            dialog.setOnShowListener {
                styleTheme2Dialog(dialog)
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                    val updates = recoursAudienceUpdates.getOrPut(audience.id) { mutableListOf() }
                    val update = CaseUpdate(date, languageText("Audience", "جلسة"), reason.text.toString().trim())
                    if (editIndex != null && editIndex in updates.indices) updates[editIndex] = update else updates.add(update)
                    saveLocalData()
                    dialog.dismiss()
                    showRecoursDetails(audience)
                }
            }
            dialog.show()
        }
    }

    private fun showRecoursAudienceReminderDialog(audience: RecoursAudience) {
        val choices = arrayOf(languageText("On", "مفعل"), languageText("Off", "غير مفعل"))
        val dialog = PopupDialogBuilder(this)
            .setTitle(languageText("Rappel d'audience", "تذكير الجلسة"))
            .setSingleChoiceItems(choices, if (recoursAudienceReminders.containsKey(audience.id)) 0 else 1) { choiceDialog, selected ->
                if (selected == 1) {
                    recoursAudienceReminders.remove(audience.id)
                    cancelRecoursAudienceReminder(audience)
                    saveLocalData()
                    choiceDialog.dismiss()
                    showRecoursDetails(audience)
                    return@setSingleChoiceItems
                }
                val now = Calendar.getInstance()
                DatePickerDialog(this, { _, year, month, day ->
                    TimePickerDialog(this, { _, hour, minute ->
                        val formatted = "%02d/%02d/%04d · %02d:%02d".format(day, month + 1, year, hour, minute)
                        recoursAudienceReminders[audience.id] = formatted
                        saveLocalData()
                        choiceDialog.dismiss()
                        showRecoursDetails(audience)
                    }, now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE), true).apply {
                        setOnShowListener { styleTheme2Dialog(this) }
                    }.show()
                }, now.get(Calendar.YEAR), now.get(Calendar.MONTH), now.get(Calendar.DAY_OF_MONTH)).apply {
                    setOnShowListener { styleTheme2Dialog(this) }
                }.show()
            }
            .setNegativeButton(languageText("Annuler", "إلغاء"), null)
            .create()
        dialog.setOnShowListener { styleTheme2Dialog(dialog) }
        dialog.show()
    }

    private fun cancelRecoursAudienceReminder(audience: RecoursAudience) {
        cancelNotificationAlarm("recours-audience-reminder:${audience.id}")
        cancelLegacyNotificationAlarm(audience.id.hashCode())
    }

    private fun confirmDeleteRecoursAudience(audience: RecoursAudience) {
        val dialog = PopupDialogBuilder(this)
            .setTitle(languageText("Supprimer ce recours ?", "حذف هذا الطعن؟"))
            .setMessage(audience.title)
            .setNegativeButton(languageText("Non", "لا"), null)
            .setPositiveButton(languageText("Oui", "نعم")) { _, _ ->
                recoursAudiences.removeAll { it.id == audience.id }
                recoursAudienceUpdates.remove(audience.id)
                recoursAudienceNotes.remove(audience.id)
                recoursAudienceReminders.remove(audience.id)
                cancelRecoursAudienceReminder(audience)
                saveLocalData()
                rescheduleNotificationAlarms()
                selectedRecoursAudience = null
                currentPage = "dashboard"
                pageHistory.clear()
                refreshCounts()
                showDashboard()
            }
            .create()
        dialog.setOnShowListener { styleTheme2Dialog(dialog) }
        dialog.show()
    }

    private fun confirmArchiveCase(record: CaseRecord) {
        val dialog = PopupDialogBuilder(this)
            .setTitle(languageText("Archiver ce dossier ?", "هل تريد غلق هذا الملف؟"))
            .setMessage(record.title.ifBlank { "Dossier ${record.number}" })
            .setNegativeButton(languageText("Non", "لا"), null)
            .setNeutralButton(languageText("Fin de représentation", "إنهاء التمثيل وأرشفة الملف")) { _, _ ->
                showEndRepresentationDialog(record)
            }
            .setPositiveButton(languageText("Oui", "نعم")) { _, _ -> showCloseCaseDialog(record) }
            .create()
        dialog.setOnShowListener { dialog.window?.setBackgroundDrawable(roundedPopupSurface(popupGreen)) }
        dialog.show()
    }

    private fun showEndRepresentationDialog(record: CaseRecord) {
        val reason = styleInput(EditText(this).apply {
            hint = languageText("Raison de la fin de représentation", "سبب إنهاء التمثيل")
            setText(languageText("Fin de représentation à la demande du client", "انتهاء التمثيل بطلب من الموكل"))
            minLines = 2
        })
        val dialog = PopupDialogBuilder(this)
            .setTitle(languageText("Archiver sans délibération", "أرشفة الملف دون مداولة"))
            .setMessage(languageText(
                "The case will be archived as a closed representation, without adding a judgment or changing its judgment status.",
                "سيتم أرشفة الملف باعتباره تمثيلا منتهيا، دون إضافة مداولة أو تغيير طبيعة الحكم."
            ))
            .setView(reason)
            .setNegativeButton(languageText("Annuler", "إلغاء"), null)
            .setPositiveButton(languageText("Archiver", "أرشفة"), null)
            .create()
        dialog.setOnShowListener {
            styleTheme2Dialog(dialog)
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val index = caseRecords.indexOfFirst { caseKey(it) == caseKey(record) }
                if (index < 0) {
                    toast(languageText("Dossier introuvable", "تعذر العثور على الملف"))
                    dialog.dismiss()
                    return@setOnClickListener
                }
                caseUpdates.getOrPut(caseKey(record)) { mutableListOf() }.add(
                    CaseUpdate(todayDisplay(), languageText("Fin de représentation", "إنهاء التمثيل"), reason.text.toString().trim())
                )
                caseRecords[index] = caseRecords[index].copy(disposed = true, deadlineArchived = true)
                saveLocalData()
                rescheduleNotificationAlarms()
                dialog.dismiss()
                showDashboard()
                showTransientMessage("Dossier archivé", "تمت أرشفة الملف", success = true)
            }
        }
        dialog.show()
    }

    private fun confirmDeleteCase(record: CaseRecord) {
        val dialog = PopupDialogBuilder(this)
            .setTitle(languageText("Supprimer ce dossier ?", "هل تريد حذف هذا الملف؟"))
            .setMessage(record.title.ifBlank { "Dossier ${record.number}" })
            .setNegativeButton(languageText("Non", "لا"), null)
            .setPositiveButton(languageText("Oui", "نعم")) { _, _ ->
                cancelReminder(record)
                caseRecords.removeAll { it.number == record.number && it.year == record.year }
                caseUpdates.remove(caseKey(record))
                caseReminders.remove(caseKey(record))
                saveLocalData()
                rescheduleNotificationAlarms()
                refreshCounts()
                showDashboard()
            }
            .create()
        dialog.setOnShowListener { dialog.window?.setBackgroundDrawable(roundedPopupSurface(popupGreen)) }
        dialog.show()
    }

    private fun closedCaseContent(record: CaseRecord): View = ScrollView(this).apply {
        val content = LinearLayout(this@MainActivity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(10), dp(20), dp(20))
            if (record.title.isNotBlank()) {
                addView(centeredInfo("Case title", "عنوان القضية", record.title), marginParams(0, 0, 0, 12))
            }
            if (record.client.isNotBlank()) {
                addView(centeredInfo("Client", "الموكل", displayClientName(record.client)), marginParams(0, 0, 0, 12))
            }
            if (displayAdverseName(record).isNotBlank()) {
                addView(centeredInfo("Adverse party", "الخصم", displayAdverseName(record)), marginParams(0, 0, 0, 12))
            }
            if (record.jurisdiction.isNotBlank()) {
                addView(centeredInfo("Jurisdiction", "الجهة", displayChoice(record.jurisdiction)), marginParams(0, 0, 0, 12))
            }
            if (record.type.isNotBlank()) {
                addView(centeredInfo("Type", "النوع", displayChoice(record.type)), marginParams(0, 0, 0, 12))
            }
            if (record.wilaya.isNotBlank()) {
                addView(centeredInfo("Wilaya", "الولاية", displayChoice(record.wilaya)), marginParams(0, 0, 0, 12))
            }
            if (record.originalCaseNumber.isNotBlank()) {
                addView(centeredInfo(
                    "Dossier d'origine",
                    "الملف الأصلي",
                    "${record.originalCaseNumber}/${record.originalCaseYear.trim().takeLast(2)}"
                ), marginParams(0, 0, 0, 12))
            }
            if (isOppositionProcedureCase(record)) {
                addView(centeredInfo(
                    "Procedure",
                    "الإجراء",
                    languageText(
                        "Opposition on original case ${displayCaseNumber(record)}",
                        "معارضة على الملف الأصلي ${displayCaseNumber(record)}"
                    )
                ), marginParams(0, 0, 0, 12))
            }
            if (record.originalDeliberationReason.isNotBlank()) {
                addView(centeredInfo(
                    "Délibération d'origine",
                    "مداولة الملف الأصلي",
                    record.originalDeliberationReason
                ), marginParams(0, 0, 0, 12))
            }
            if (record.originalDeliberationDate.isNotBlank()) {
                addView(centeredInfo(
                    "Date de délibération d'origine",
                    "تاريخ مداولة الملف الأصلي",
                    record.originalDeliberationDate
                ), marginParams(0, 0, 0, 12))
            }
            if (record.originalCaseNumber.isNotBlank()) {
                caseRecords.firstOrNull {
                    caseKey(it) == "${record.originalCaseNumber}-${record.originalCaseYear}"
                }?.let { original ->
                    addView(centeredInfo(
                        "Original case details",
                        "تفاصيل الملف الأصلي",
                        listOf(
                            displayCaseNumber(original),
                            original.title,
                            displayClientName(original.client),
                            displayAdverseName(original),
                            displayChoice(original.jurisdiction),
                            displayChoice(original.type)
                        ).filter(String::isNotBlank).joinToString("\n")
                    ), marginParams(0, 0, 0, 12))
                }
            }
            linkedProcedureFolderView(record)?.let {
                addView(it, marginParams(0, 8, 0, 16))
            }
            if (record.clientPosition.isNotBlank()) {
                addView(centeredInfo(
                    "Qualité du client",
                    "صفة الزبون",
                    displayCasePositions(record.clientPosition)
                ), marginParams(0, 0, 0, 12))
            }
            if (record.adversePosition.isNotBlank()) {
                addView(centeredInfo(
                    "Qualité de la partie adverse",
                    "صفة الخصم",
                    displayCasePositions(record.adversePosition)
                ), marginParams(0, 0, 0, 12))
            }
            addView(bilingualLabel("Mise A Jour", "التحديثات", 18, ink, true))
            val updates = caseUpdates[caseKey(record)].orEmpty()
            updates.filterNot(::isDeliberationUpdate).forEach { update ->
                addView(LinearLayout(this@MainActivity).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER_HORIZONTAL
                    setPadding(dp(12), dp(12), dp(12), dp(12))
                    background = exactThemeAsset("card_mise_a_jour") ?: roundedSurface(popupGreen)
                    addView(label(displayUpdateStatus(update.status), 20, ink, true).apply { gravity = Gravity.CENTER })
                    addView(label(update.date, 18, muted, true).apply { gravity = Gravity.CENTER }, marginParams(0, 4, 0, 0))
                    addView(label(displayUpdateReason(update.reason), 16, muted, false).apply { gravity = Gravity.CENTER }, marginParams(0, 4, 0, 0))
                }, marginParams(0, 14, 0, 0))
            }
            addView(bilingualLabel("Délibération", "مداولة", 18, green, true), marginParams(0, 22, 0, 0))
            val deliberation = deliberationUpdate(record)
            deliberation?.let { deliberationRecord ->
                addView(LinearLayout(this@MainActivity).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER_HORIZONTAL
                    setPadding(dp(14), dp(12), dp(14), dp(12))
                    applyCardBackground("deliberation", popupGreen)
                    addView(label(deliberationRecord.reason, 18, ink, true).apply { gravity = Gravity.CENTER })
                    addView(label(deliberationRecord.date, 16, muted, true).apply { gravity = Gravity.CENTER }, marginParams(0, 4, 0, 0))
                    closedCaseJudgmentModeLabel(record)?.let { mode ->
                        addView(label(mode, 16, gold, true).apply { gravity = Gravity.CENTER }, marginParams(0, 6, 0, 0))
                    }
                    addView(Button(this@MainActivity).apply {
                        text = languageText("Edit deliberation", "تعديل المداولة")
                        textSize = 14f
                        isAllCaps = false
                        setTextColor(ink)
                        background = roundedSurface(bottomGreen)
                        setOnClickListener { showEditDeliberationDialog(record, deliberationRecord) }
                    }, marginParams(0, 12, 0, 0))
                }, marginParams(0, 10, 0, 0))
            }
            if (deliberation == null) {
                if (record.closedScheduleDate.isNotBlank()) {
                    addView(centeredInfo(
                        "Closure date",
                        "تاريخ الغلق",
                        record.closedScheduleDate
                    ), marginParams(0, 8, 0, 0))
                }
                addView(actionButton(
                    languageText("Record deliberation", "تسجيل المداولة")
                ) {
                    showEditDeliberationDialog(record, null)
                }, marginParams(0, 10, 0, 0))
            }
            if (requiresJudgmentMode(record) && closedCaseIsAbsentJudgment(record)) {
                val notificationLabel = record.notificationDate.takeIf { it.isNotBlank() }
                    ?.let { "${languageText("Notification date", "تاريخ التبليغ")}: $it" }
                    ?: languageText("Enregistrer la date de notification", "تسجيل تاريخ التبليغ")
                addView(actionButton(notificationLabel) {
                    showCaseNotificationDatePicker(record)
                }, marginParams(0, 14, 0, 0))
            }
            val casePayments = payments.mapIndexedNotNull { index, payment ->
                if (!payment.isComplaint && caseClients(record).contains(payment.client) && payment.caseNumber == record.number && payment.caseYear == record.year) index to payment else null
            }
            addView(bilingualLabel("Paiement du dossier", "دفعة الملف", 18, green, true), marginParams(0, 22, 0, 0))
            if (casePayments.isEmpty()) {
                addView(bilingualLabel("Aucun paiement enregistré", "لا توجد دفعات مسجلة", 16, muted, false), marginParams(0, 8, 0, 0))
            } else casePayments.forEach { (paymentIndex, payment) ->
                val paidTotal = payment.paidAmounts.sum()
                val remaining = (payment.amount - paidTotal).coerceAtLeast(0)
                addView(LinearLayout(this@MainActivity).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER_HORIZONTAL
                    setPadding(dp(14), dp(12), dp(14), dp(12))
                    applyCardBackground("payments_payment", popupGreen)
                    addView(label("${languageText("Montant", "المبلغ")}: ${payment.amount} ${languageText("DA", "دج")}${paymentDateSuffix(payment)}", 18, ink, true).apply { gravity = Gravity.CENTER })
                    addView(label("${languageText("Payé", "مدفوع")}: $paidTotal ${languageText("DA", "دج")}    ${languageText("Reste", "الباقي")}: $remaining ${languageText("DA", "دج")}", 17, muted, false).apply { gravity = Gravity.CENTER }, marginParams(0, 5, 0, 0))
                    if (payment.dateForPaid && payment.paidAmounts.isNotEmpty()) {
                        addView(label(paidInstallmentLines(payment), 14, muted, false).apply { gravity = Gravity.CENTER }, marginParams(0, 4, 0, 0))
                    }
                    isClickable = true
                    isFocusable = true
                    setOnClickListener { showClosedCasePaymentActions(paymentIndex, record, payment, paidTotal, remaining) }
                }, marginParams(0, 8, 0, 0))
            }
            caseAttachments[caseKey(record)].orEmpty().forEach { attachment ->
                addView(caseAttachmentView(attachment), marginParams(0, 10, 0, 0))
            }
        }
        addView(content)
    }

    private fun showCaseNotificationDatePicker(record: CaseRecord) {
        val calendar = Calendar.getInstance().apply {
            parseDateSafely(record.notificationDate, "dd/MM/yyyy")?.let { time = it }
        }
        DatePickerDialog(
            this,
            { _, year, month, day ->
                val index = caseRecords.indexOfFirst { caseKey(it) == caseKey(record) }
                if (index < 0) {
                    toast(languageText("Dossier introuvable", "تعذر العثور على الملف"))
                    return@DatePickerDialog
                }
                caseRecords[index] = caseRecords[index].copy(
                    notificationDate = "%02d/%02d/%04d".format(Locale.US, day, month + 1, year)
                )
                saveLocalData()
                rescheduleNotificationAlarms()
                showCaseDetails(caseRecords[index])
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        ).apply {
            setOnShowListener { styleTheme2Dialog(this) }
        }.show()
    }

    private fun showClosedCasePaymentActions(paymentIndex: Int, record: CaseRecord, payment: Payment, paidTotal: Long, remaining: Long) {
        val message = buildString {
            append("${languageText("Montant", "المبلغ")}: ${payment.amount} ${languageText("DA", "دج")}${paymentDateSuffix(payment)}")
            append("\n${languageText("Payé", "مدفوع")}: $paidTotal ${languageText("DA", "دج")}")
            if (payment.dateForPaid && payment.paidAmounts.isNotEmpty()) append("\n${paidInstallmentLines(payment)}")
            append("\n${languageText("Reste", "الباقي")}: $remaining ${languageText("DA", "دج")}")
        }
        val dialog = PopupDialogBuilder(this)
            .setTitle(languageText("Paiement du dossier", "دفعة الملف"))
            .setMessage(message)
            .setNegativeButton(languageText("Fermer", "إغلاق"), null)
            .setNeutralButton(languageText("Modifier", "تعديل"), null)
            .setPositiveButton(languageText("Supprimer", "حذف"), null)
            .create()
        dialog.setOnShowListener {
            styleTheme2Dialog(dialog)
            dialog.window?.setBackgroundDrawable(themeAsset("popup", "case") ?: roundedPopupSurface(popupGreen))
            dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener {
                dialog.dismiss()
                showEditPaymentDialog(paymentIndex) { showCaseDetails(record) }
            }
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                dialog.dismiss()
                confirmDeletePaymentFromCase(paymentIndex, record)
            }
        }
        dialog.show()
    }

    private fun confirmDeletePaymentFromCase(paymentIndex: Int, record: CaseRecord) {
        PopupDialogBuilder(this)
            .setTitle(languageText("Supprimer ce paiement ?", "حذف هذا الدفع؟"))
            .setNegativeButton(languageText("Non", "لا"), null)
            .setPositiveButton(languageText("Oui", "نعم")) { _, _ ->
                if (paymentIndex in payments.indices) payments.removeAt(paymentIndex)
                saveLocalData()
                showCaseDetails(record)
            }
            .show()
    }

    private fun showEditDeliberationDialog(record: CaseRecord, deliberation: CaseUpdate?) {
        val caseNumber = styleInput(EditText(this).apply { setText(record.number); hint = languageText("N. dossier", "رقم الملف"); inputType = InputType.TYPE_CLASS_NUMBER })
        val caseYear = styleInput(EditText(this).apply { setText(record.year); hint = languageText("Année", "السنة"); inputType = InputType.TYPE_CLASS_NUMBER })
        val repertoireNumber = styleInput(EditText(this).apply { setText(record.indexNumber); hint = languageText("Répertoire N.", "رقم الفهرس"); inputType = InputType.TYPE_CLASS_NUMBER })
        val repertoireYear = styleInput(EditText(this).apply { setText(record.indexYear.ifBlank { record.year }); hint = languageText("Année répertoire", "سنة الفهرس"); inputType = InputType.TYPE_CLASS_NUMBER })
        val date = styleInput(EditText(this).apply {
            setText(deliberation?.date ?: record.closedScheduleDate)
            hint = languageText("Date", "التاريخ")
            isFocusable = false
            setOnClickListener {
                val calendar = Calendar.getInstance().apply {
                    parseDateSafely(text.toString(), "dd/MM/yyyy")?.let { time = it }
                }
                showCourtDatePicker(calendar) { year, month, day ->
                    setText("%02d/%02d/%04d".format(Locale.US, day, month + 1, year))
                }
            }
        })
        val reason = styleInput(EditText(this).apply {
            setText(deliberation?.reason.orEmpty())
            hint = languageText("Texte de délibération", "نص المداولة")
            minLines = 3
            gravity = Gravity.TOP
        })
        val presentModeId = View.generateViewId()
        val absentModeId = View.generateViewId()
        val judgmentMode = RadioGroup(this).apply {
            orientation = RadioGroup.HORIZONTAL
            gravity = Gravity.CENTER
            layoutDirection = if (currentLanguage() == LANG_AR) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
            addView(RadioButton(this@MainActivity).apply {
                id = presentModeId
                text = languageText("Présentiel", "حضوري")
                isChecked = deliberation != null && !closedCaseIsAbsentJudgment(record)
                gravity = Gravity.CENTER
            }.applyLanguageDirection(), LinearLayout.LayoutParams(0, -2, 1f))
            addView(RadioButton(this@MainActivity).apply {
                id = absentModeId
                text = languageText("Par défaut", "غيابي")
                isChecked = deliberation != null && closedCaseIsAbsentJudgment(record)
                gravity = Gravity.CENTER
            }.applyLanguageDirection(), LinearLayout.LayoutParams(0, -2, 1f))
        }
        val form = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), 0)
            listOf(caseNumber, caseYear, repertoireNumber, repertoireYear, date, reason).forEach { addView(it, marginParams(0, 7, 0, 0)) }
            if (requiresJudgmentMode(record)) {
                addView(bilingualLabel("Nature du jugement", "طبيعة الحكم", 16, ink, true), marginParams(0, 8, 0, 0))
                addView(judgmentMode, marginParams(0, 4, 0, 0))
            }
        }
        val dialog = PopupDialogBuilder(this)
            .setTitle(languageText("Modifier", "تعديل"))
            .setView(ScrollView(this).apply { addView(form) })
            .setNegativeButton(languageText("Annuler", "إلغاء"), null)
            .setPositiveButton(languageText("Enregistrer", "حفظ"), null)
            .create()
        dialog.setOnShowListener {
            styleTheme2Dialog(dialog)
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val selectedDate = date.text.toString().trim()
                if (parseDateSafely(selectedDate, "dd/MM/yyyy") == null) {
                    toast(languageText("Sélectionnez une date valide", "اختر تاريخا صالحا"))
                    return@setOnClickListener
                }
                if (!isCourtDateAllowed(selectedDate)) return@setOnClickListener
                if (reason.text.toString().isBlank()) {
                    toast(languageText("Renseignez le texte de délibération", "أدخل نص المداولة"))
                    return@setOnClickListener
                }
                if (caseNumber.text.isBlank() || caseYear.text.isBlank()) {
                    toast(languageText("Le numéro et l'année du dossier sont obligatoires", "رقم القضية وسنتها إجباريان"))
                    return@setOnClickListener
                }
                if (requiresJudgmentMode(record) && judgmentMode.checkedRadioButtonId == -1) {
                    toast(languageText("Choisissez la nature du jugement", "اختر طبيعة الحكم"))
                    return@setOnClickListener
                }
                val recordIndex = caseRecords.indexOfFirst { it.number == record.number && it.year == record.year }
                if (recordIndex < 0) {
                    toast(languageText("Dossier introuvable", "تعذر العثور على الملف"))
                    return@setOnClickListener
                }
                val updatedNumber = caseNumber.text.toString().trim()
                val updatedYear = caseYear.text.toString().trim()
                val duplicateNumber = findCaseWithNumber(updatedNumber, updatedYear, record)
                if (duplicateNumber != null) {
                    showDuplicateCaseNumber(duplicateNumber) { dialog.dismiss() }
                    return@setOnClickListener
                }
                val updatedIndexNumber = repertoireNumber.text.toString().trim()
                val updatedIndexYear = repertoireYear.text.toString().trim().ifBlank { updatedYear }
                val duplicateIndex = updatedIndexNumber.takeIf(String::isNotBlank)?.let {
                    findCaseWithIndex(it, updatedIndexYear, record)
                }
                if (duplicateIndex != null) {
                    showDuplicateCaseIndex(duplicateIndex) { dialog.dismiss() }
                    return@setOnClickListener
                }
                val updatedRecord = record.copy(
                    number = updatedNumber,
                    year = updatedYear,
                    indexNumber = updatedIndexNumber,
                    indexYear = updatedIndexYear,
                    closedScheduleDate = selectedDate
                )
                val updates = caseUpdates.remove(caseKey(record)).orEmpty().toMutableList()
                val updateIndex = updates.indexOfLast(::isDeliberationUpdate)
                val status = if (requiresJudgmentMode(record)) {
                    deliberationStatusForJudgment(judgmentMode.checkedRadioButtonId == absentModeId)
                } else {
                    updates.getOrNull(updateIndex)?.status
                        ?: languageText("Délibération", "مداولة")
                }
                val updatedDeliberation = CaseUpdate(selectedDate, status, reason.text.toString().trim())
                if (updateIndex >= 0) updates[updateIndex] = updatedDeliberation
                else updates.add(updatedDeliberation)
                caseRecords[recordIndex] = updatedRecord
                caseUpdates[caseKey(updatedRecord)] = updates
                saveLocalData()
                rescheduleNotificationAlarms()
                dialog.dismiss()
                showCaseDetails(updatedRecord)
            }
        }
        dialog.show()
    }

    private fun showCloseCaseDialog(record: CaseRecord) {
        val note = styleInput(EditText(this).apply { hint = languageText("Raison", "السبب"); minLines = 4; gravity = Gravity.TOP })
        val indexNumber = EditText(this).apply { hint = languageText("Index", "الفهرس"); inputType = InputType.TYPE_CLASS_NUMBER; setText(record.indexNumber) }
        val indexYear = EditText(this).apply { hint = languageText("Année", "السنة"); inputType = InputType.TYPE_CLASS_NUMBER; setText(record.indexYear.ifBlank { record.year }) }
        val date = TextView(this).apply { text = todayDisplay(); textSize = 16f; setTextColor(ink); gravity = Gravity.CENTER; setPadding(0, dp(12), 0, dp(12)) }
        val initialSchedule = getScheduleInfo(record, date.text.toString())
        val judgeNames = EditText(this).apply {
            hint = languageText("Judge names", "أسماء القضاة الحاضرين")
            setText(ScheduleInfoMatcher.judgeNamesForWilaya(record.wilaya, initialSchedule?.judges.orEmpty(), record.manualJudgeNames))
        }
        var updatingJudgeNames = false
        var judgeNamesEdited = false
        judgeNames.addTextChangedListener(simpleTextWatcher {
            if (!updatingJudgeNames) judgeNamesEdited = true
        })
        val presentModeId = View.generateViewId()
        val absentModeId = View.generateViewId()
        val judgmentMode = RadioGroup(this).apply {
            orientation = RadioGroup.HORIZONTAL
            gravity = Gravity.CENTER
            layoutDirection = if (currentLanguage() == LANG_AR) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
            addView(RadioButton(this@MainActivity).apply {
                id = presentModeId
                text = languageText("Présentiel", "حضوري")
                isChecked = true
                gravity = Gravity.CENTER
            }.applyLanguageDirection(), LinearLayout.LayoutParams(0, -2, 1f))
            addView(RadioButton(this@MainActivity).apply {
                id = absentModeId
                text = languageText("Par défaut", "غيابي")
                gravity = Gravity.CENTER
            }.applyLanguageDirection(), LinearLayout.LayoutParams(0, -2, 1f))
        }
        val form = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), 0)
            addView(caseTitleRow(indexNumber, indexYear))
            if (requiresJudgmentMode(record)) {
                addView(bilingualLabel("Nature du jugement", "طبيعة الحكم", 16, ink, true), marginParams(0, 8, 0, 0))
                addView(judgmentMode, marginParams(0, 4, 0, 0))
            }
            addView(note)
            addView(Button(this@MainActivity).apply {
                text = languageText("Date", "التاريخ")
                setTextColor(ink)
                setBackgroundColor(bottomGreen)
                setOnClickListener {
                    val now = java.util.Calendar.getInstance()
                    showCourtDatePicker(now) { year, month, day ->
                        val selectedDate = "%02d/%02d/%04d".format(day, month + 1, year)
                        date.text = selectedDate
                        if (!judgeNamesEdited) {
                            val schedule = getScheduleInfo(record, selectedDate)
                            updatingJudgeNames = true
                            judgeNames.setText(
                                ScheduleInfoMatcher.judgeNamesForWilaya(
                                    record.wilaya,
                                    schedule?.judges.orEmpty(),
                                    record.manualJudgeNames
                                )
                            )
                            updatingJudgeNames = false
                        }
                    }
                }
            })
            addView(date)
            addView(labeledInput("Judge names", "أسماء القضاة الحاضرين", judgeNames), marginParams(0, 6, 0, 0))
        }
        val closeDialog = PopupDialogBuilder(this).setTitle(languageText("Clôturer le dossier", "غلق الملف")).setView(form)
            .setNegativeButton(languageText("Annuler", "إلغاء"), null)
            .setPositiveButton(languageText("Enregistrer", "حفظ"), null)
            .create()
        closeDialog.setOnShowListener {
            styleTheme2Dialog(closeDialog)
            closeDialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val deliberationDate = date.text.toString().trim()
                if (parseDateSafely(deliberationDate, "dd/MM/yyyy") == null) {
                    toast(languageText("Sélectionnez une date valide", "اختر تاريخا صالحا"))
                    return@setOnClickListener
                }
                if (!isCourtDateAllowed(deliberationDate)) return@setOnClickListener
                val enteredIndex = indexNumber.text.toString().trim()
                val enteredIndexYear = indexYear.text.toString().trim().ifBlank { record.year }
                val duplicateIndex = enteredIndex.takeIf(String::isNotBlank)?.let {
                    findCaseWithIndex(it, enteredIndexYear, record)
                }
                if (duplicateIndex != null) {
                    showDuplicateCaseIndex(duplicateIndex) { closeDialog.dismiss() }
                    return@setOnClickListener
                }
                val index = caseRecords.indexOfFirst { caseKey(it) == caseKey(record) }
                if (index < 0) {
                    toast(languageText("Dossier introuvable", "تعذر العثور على الملف"))
                    closeDialog.dismiss()
                    return@setOnClickListener
                }
                val updates = caseUpdates.getOrPut(caseKey(record)) { mutableListOf() }
                updates.removeAll(::isDeliberationUpdate)
                val deliberationStatus = if (requiresJudgmentMode(record)) {
                    deliberationStatusForJudgment(judgmentMode.checkedRadioButtonId == absentModeId)
                } else languageText("Délibération", "مداولة")
                updates.add(CaseUpdate(deliberationDate, deliberationStatus, note.text.toString()))
                val closingSchedule = getScheduleInfo(record, deliberationDate)
                caseRecords[index] = record.copy(
                    disposed = true,
                    indexNumber = enteredIndex,
                    indexYear = enteredIndexYear,
                    closedScheduleDate = deliberationDate,
                    closedJudgeNames = judgeNames.text.toString().trim().ifBlank {
                        ScheduleInfoMatcher.judgeNamesForWilaya(record.wilaya, closingSchedule?.judges.orEmpty(), record.manualJudgeNames)
                    },
                    closedScheduleTime = closingSchedule?.time.orEmpty(),
                    closedScheduleRoom = closingSchedule?.room.orEmpty()
                )
                saveLocalData()
                rescheduleNotificationAlarms()
                closeDialog.dismiss()
                showCaseDetails(caseRecords[index])
                showTransientMessage("Dossier clôturé", "تم غلق الملف", success = true)
            }
        }
        closeDialog.show()
    }

    private fun pageWithHeader(content: View): FrameLayout {
        val root = SwipeFrameLayout(this)
        root.setOnDrawerSwipeListener { shouldOpen -> if (shouldOpen) showMenu(root) else closeActiveDrawer?.invoke() }
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.TRANSPARENT)
            addView(header(root), LinearLayout.LayoutParams(-1, -2))
            addView(content, LinearLayout.LayoutParams(-1, 0, 1f))
        }
        root.addView(page, FrameLayout.LayoutParams(-1, -1))
        return root
    }

    private fun todayDisplay(): String = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.US).format(java.util.Date())

    private fun parseDateSafely(value: String, pattern: String): java.util.Date? = runCatching {
        SimpleDateFormat(pattern, Locale.US).apply { isLenient = false }.parse(value)
    }.getOrNull()

    private fun isCourtDateAllowed(value: String): Boolean {
        val parsed = parseDateSafely(value, "dd/MM/yyyy") ?: return false
        val calendar = Calendar.getInstance().apply { time = parsed }
        if (AlgerianCourtDatePolicy.isWeekend(
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
            )
        ) {
            toast(languageText("Pas d'audience ce jour-là", "لا يوجد جلسات في هذا اليوم"))
            return false
        }
        return true
    }

    private fun showCourtDatePicker(
        initialDate: Calendar,
        minimumDate: Long? = null,
        onSelected: (year: Int, month: Int, day: Int) -> Unit
    ) {
        val initial = (initialDate.clone() as Calendar)
        val picker = DatePickerDialog(
            this,
            { _, year, month, day ->
                if (AlgerianCourtDatePolicy.isWeekend(year, month, day)) {
                    toast(languageText("Pas d'audience ce jour-là", "لا يوجد جلسات في هذا اليوم"))
                    val rejectedDate = Calendar.getInstance().apply {
                        clear()
                        set(year, month, day)
                    }
                    android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                        if (!isFinishing && !isDestroyed) {
                            showCourtDatePicker(rejectedDate, minimumDate, onSelected)
                        }
                    }, 180L)
                } else {
                    onSelected(year, month, day)
                }
            },
            initial.get(Calendar.YEAR),
            initial.get(Calendar.MONTH),
            initial.get(Calendar.DAY_OF_MONTH)
        )
        minimumDate?.let { picker.datePicker.minDate = it }
        picker.setOnShowListener {
            styleDateTimePickerDialog(picker)
            picker.getButton(AlertDialog.BUTTON_POSITIVE)?.text = languageText("OK", "موافق")
            picker.getButton(AlertDialog.BUTTON_NEGATIVE)?.text = languageText("Annuler", "إلغاء")
        }
        picker.show()
    }

    private fun findCaseWithNumber(number: String, year: String, excluding: CaseRecord? = null): CaseRecord? =
        caseRecords.firstOrNull {
            it !== excluding &&
                it.number.trim().equals(number.trim(), ignoreCase = true) &&
                sameDocketYear(it.year, year)
        }

    private fun findCaseWithIndex(number: String, year: String, excluding: CaseRecord? = null): CaseRecord? =
        caseRecords.firstOrNull {
            val existingYear = it.indexYear.ifBlank { it.year }
            it !== excluding &&
                it.indexNumber.isNotBlank() &&
                it.indexNumber.trim().equals(number.trim(), ignoreCase = true) &&
                sameDocketYear(existingYear, year)
        }

    private fun findComplaintWithNumber(number: String, year: String, excluding: ComplaintRecord? = null): ComplaintRecord? =
        complaintRecords.firstOrNull {
            it !== excluding &&
                it.number.trim().equals(number.trim(), ignoreCase = true) &&
                sameDocketYear(it.year, year)
        }

    private fun sameDocketYear(first: String, second: String): Boolean {
        val firstYear = first.trim()
        val secondYear = second.trim()
        return firstYear.isNotBlank() && secondYear.isNotBlank() &&
            (firstYear.equals(secondYear, ignoreCase = true) ||
                firstYear.takeLast(2).equals(secondYear.takeLast(2), ignoreCase = true))
    }

    private fun showDuplicateRecordDialog(
        frenchMessage: String,
        arabicMessage: String,
        showRecord: () -> Unit
    ) {
        val dialog = PopupDialogBuilder(this)
            .setTitle(languageText("Déjà enregistré", "موجود مسبقا"))
            .setMessage(languageText(frenchMessage, arabicMessage))
            .setNegativeButton(languageText("Fermer", "إغلاق"), null)
            .setPositiveButton(languageText("Afficher le dossier", "إظهار القضية"), null)
            .create()
        dialog.setOnShowListener {
            styleTheme2Dialog(dialog)
            centerDialogActions(dialog, AlertDialog.BUTTON_NEGATIVE, AlertDialog.BUTTON_POSITIVE)
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                dialog.dismiss()
                showRecord()
            }
        }
        dialog.show()
    }

    private fun showDuplicateCaseNumber(record: CaseRecord, closeOwner: () -> Unit = {}) {
        showDuplicateRecordDialog(
            "Un dossier existe déjà avec ce numéro.",
            "هناك قضية بنفس الرقم"
        ) {
            closeOwner()
            showCaseDetails(record)
        }
    }

    private fun showDuplicateCaseIndex(record: CaseRecord, closeOwner: () -> Unit = {}) {
        showDuplicateRecordDialog(
            "Un dossier existe déjà avec ce répertoire.",
            "هناك قضية بنفس الفهرس"
        ) {
            closeOwner()
            showCaseDetails(record)
        }
    }

    private fun showDuplicateComplaintNumber(record: ComplaintRecord, closeOwner: () -> Unit = {}) {
        showDuplicateRecordDialog(
            "Une plainte existe déjà avec ce numéro.",
            "هناك شكوى بنفس الرقم"
        ) {
            closeOwner()
            showComplaintDetails(record)
        }
    }

    private fun showEditCase(record: CaseRecord) {
        val clientFirstInputs = mutableListOf<EditText>()
        val clientLastInputs = mutableListOf<EditText>()
        val clientPhoneInputs = mutableListOf<MutableList<EditText>>()
        val clientEmailInputs = mutableListOf<EditText>()
        val clientBirthdayInputs = mutableListOf<EditText>()
        val clientFatherInputs = mutableListOf<EditText>()
        val clientMotherInputs = mutableListOf<EditText>()
        val clientsContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        fun addClientInput(
            initialName: String = "",
            initialPhones: List<String> = emptyList(),
            initialDetails: Triple<String, String, String> = Triple("", "", ""),
            initialEmail: String = ""
        ) {
            val initialNameParts = splitClientName(initialName)
            val firstName = EditText(this).apply {
                hint = languageText("Prénom", "الاسم")
                setText(initialNameParts.first)
            }
            val lastName = EditText(this).apply {
                hint = languageText("Nom", "اللقب")
                setText(initialNameParts.second)
            }
            val phone = EditText(this).apply { hint = languageText("Tel", "هاتف"); setText(initialPhones.firstOrNull().orEmpty()) }
            val email = EditText(this).apply {
                hint = languageText("Email", "بريد إلكتروني")
                inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
                setText(initialEmail)
            }
            val phoneInputs = mutableListOf(phone)
            val details = additionalClientDetailsSection(listOf(initialDetails.first, initialDetails.second, initialDetails.third))
            clientFirstInputs.add(firstName)
            clientLastInputs.add(lastName)
            clientPhoneInputs.add(phoneInputs)
            clientEmailInputs.add(email)
            clientBirthdayInputs.add(details.second[0])
            clientFatherInputs.add(details.second[1])
            clientMotherInputs.add(details.second[2])
            clientsContainer.addView(nameFieldsRow(styleInput(firstName), styleInput(lastName)), marginParams(0, 7, 0, 0))
            clientsContainer.addView(styleInput(phone), marginParams(0, 7, 0, 0))
            initialPhones.drop(1).forEach { value ->
                val extraPhone = EditText(this@MainActivity).apply { hint = languageText("Tel ${phoneInputs.size + 1}", "هاتف ${phoneInputs.size + 1}"); setText(value) }
                phoneInputs.add(extraPhone)
                clientsContainer.addView(styleInput(extraPhone), marginParams(0, 7, 0, 0))
            }
            clientsContainer.addView(styleInput(email), marginParams(0, 7, 0, 0))
            clientsContainer.addView(details.first, marginParams(0, 4, 0, 0))
            clientsContainer.addView(Button(this@MainActivity).apply {
                text = languageText("+ Ajouter un numéro", "إضافة رقم")
                isAllCaps = false
                setTextColor(green)
                setBackgroundColor(Color.TRANSPARENT)
                setOnClickListener {
                    val extraPhone = EditText(this@MainActivity).apply { hint = languageText("Tel ${phoneInputs.size + 1}", "هاتف ${phoneInputs.size + 1}") }
                    phoneInputs.add(extraPhone)
                    clientsContainer.addView(styleInput(extraPhone), clientsContainer.indexOfChild(this), marginParams(0, 7, 0, 0))
                }
            }, marginParams(0, 4, 0, 0))
        }
        val storedClients = caseClients(record).ifEmpty { listOf("") }
        storedClients.forEachIndexed { index, name ->
            val profile = clientProfileRecord(name)?.let { it.first to it.second }
            val profileRecord = profile?.first
            val profileIndex = profile?.second ?: -1
            val currentDetails = caseClientDetails(record, index)
            val profileDetails = profileRecord?.let { caseClientDetails(it, profileIndex) } ?: Triple("", "", "")
            val phone = caseClientPhones(record, index).ifBlank { profileRecord?.let { caseClientPhones(it, profileIndex) }.orEmpty() }
            val email = caseClientEmail(record, index).ifBlank { profileRecord?.let { caseClientEmail(it, profileIndex) }.orEmpty() }
            addClientInput(
                name,
                phone.split(" / ").filter { it.isNotBlank() },
                Triple(
                    currentDetails.first.ifBlank { profileDetails.first },
                    currentDetails.second.ifBlank { profileDetails.second },
                    currentDetails.third.ifBlank { profileDetails.third }
                ),
                email
            )
        }
        val addClientButton = Button(this).apply {
            text = languageText("+ Ajouter un client", "إضافة زبون")
            isAllCaps = false
            setTextColor(green)
            setBackgroundColor(Color.TRANSPARENT)
            setOnClickListener { addClientInput() }
        }
        val caseNumber = EditText(this).apply {
            hint = languageText("N. Dossier", "رقم الملف")
            inputType = InputType.TYPE_CLASS_NUMBER
            setText(record.number)
        }
        val caseYear = EditText(this).apply {
            hint = languageText("Année", "السنة")
            inputType = InputType.TYPE_CLASS_NUMBER
            setText(record.year)
        }
        val title = EditText(this).apply { hint = languageText("Titre", "عنوان القضية"); setText(record.title) }
        val article = AutoCompleteTextView(this).apply {
            hint = languageText("N° ou texte de l'article", "رقم أو نص المادة")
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
            val adverseFirst = EditText(this).apply { hint = languageText("Prénom", "الاسم"); setText(initialFirst) }
            val adverseLast = EditText(this).apply { hint = languageText("Nom", "اللقب"); setText(initialLast) }
            adverseFirstInputs.add(adverseFirst)
            adverseLastInputs.add(adverseLast)
            adverseContainer.addView(LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                addView(styleInput(adverseFirst), LinearLayout.LayoutParams(0, -2, 1f))
                addView(styleInput(adverseLast), marginWeightParams(8, 1f))
            }, marginParams(0, 7, 0, 0))
        }
        val adverseNames = record.adverse.split(" || ").map { it.trim() }.filter { it.isNotBlank() }
        val adverseFirstNames = record.adverseFirst.split(" || ")
        val adverseLastNames = record.adverseLast.split(" || ")
        val adversePartyCount = maxOf(1, adverseNames.size, adverseFirstNames.size, adverseLastNames.size)
        repeat(adversePartyCount) { index ->
            val fallback = splitClientName(adverseNames.getOrNull(index).orEmpty())
            val first = adverseFirstNames.getOrNull(index).orEmpty().ifBlank { fallback.first }
            val last = adverseLastNames.getOrNull(index).orEmpty().ifBlank { fallback.second }
            addAdverseInput(first, last)
        }
        val addAdverseButton = Button(this).apply {
            text = languageText("+ Ajouter Adverse", "إضافة خصم")
            isAllCaps = false
            setTextColor(green)
            setBackgroundColor(Color.TRANSPARENT)
            setOnClickListener { addAdverseInput() }
        }
        var selectedAdverseStatus = record.adverseStatus.ifBlank { "غ موقوف" }
        val adverseStatus = statusInput(languageText("Statut de l'accusé", "حالة المتهم"), selectedAdverseStatus) { selectedAdverseStatus = it }
        val jurisdictionOptions = jurisdictionChoices
        val jurisdiction = dropdownField("Juridiction", "الجهة", jurisdictionOptions) { }
        (jurisdiction as LinearLayout).getChildAt(1).let { it as AutoCompleteTextView }.setText(displayChoice(record.jurisdiction), false)
        var selectedWilaya = record.wilaya
        val manualJudgeNames = EditText(this).apply {
            hint = languageText("Judge names", "أسماء القضاة")
            setText(record.manualJudgeNames)
        }
        val manualJudgeNamesField = labeledInput("Judge names", "أسماء القضاة", manualJudgeNames)
        val updateManualJudgeVisibility = {
            manualJudgeNamesField.visibility = if (ScheduleInfoMatcher.isTiaretWilaya(selectedWilaya)) View.GONE else View.VISIBLE
        }
        val wilayaField = dropdownField("Wilaya", "ولاية", algeriaWilayas) { position ->
            selectedWilaya = algeriaWilayas[position]
            updateManualJudgeVisibility()
        }
        (wilayaField as LinearLayout).getChildAt(1).let { it as AutoCompleteTextView }.setText(displayChoice(selectedWilaya), false)
        updateManualJudgeVisibility()
        val daira = EditText(this).apply { hint = languageText("Daira", "دائرة"); setText(record.daira) }
        val commune = EditText(this).apply { hint = languageText("Commune", "بلدية"); setText(record.commune) }
        val typeOptions = caseTypeChoices
        val type = dropdownField("Type", "النوع", typeOptions) { }
        (type as LinearLayout).getChildAt(1).let { it as AutoCompleteTextView }.setText(displayChoice(record.type), false)
        val form = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), 0)
            addView(caseTitleRow(caseNumber, caseYear), marginParams(0, 7, 0, 0))
            addView(clientsContainer)
            addView(addClientButton, marginParams(0, 4, 0, 0))
            addView(styleInput(title), marginParams(0, 7, 0, 0))
            addView(labeledInput("Article de loi", "نص المادة", article), marginParams(0, 7, 0, 0))
            addView(bilingualLabel("Partie adverse", "الخصم", 14, ink, true), marginParams(0, 7, 0, 0))
            addView(adverseContainer, marginParams(0, 7, 0, 0))
            addView(addAdverseButton, marginParams(0, 4, 0, 0))
            addView(adverseStatus, marginParams(0, 4, 0, 0))
            addView(jurisdiction, marginParams(0, 7, 0, 0))
            addView(type, marginParams(0, 7, 0, 0))
            addView(wilayaField, marginParams(0, 7, 0, 0))
            addView(manualJudgeNamesField, marginParams(0, 7, 0, 0))
            listOf(daira, commune).forEach { addView(styleInput(it), marginParams(0, 7, 0, 0)) }
        }
        val cancelButton = wizardActionButton(languageText("Annuler", "إلغاء"))
        val saveButton = wizardActionButton(languageText("Enregistrer", "حفظ"))
        val dialog = PopupDialogBuilder(this)
            .setTitle(languageText("Modifier", "تعديل"))
            .setView(wizardDialogContent(form, wizardActionRow(listOf(cancelButton, saveButton))))
            .create()
        dialog.setOnShowListener { styleTheme2Dialog(dialog) }
        cancelButton.setOnClickListener { dialog.dismiss() }
        saveButton.setOnClickListener {
            val index = caseRecords.indexOfFirst { it.number == record.number && it.year == record.year }
            if (index >= 0) {
                val updatedNumber = caseNumber.text.toString().trim()
                val updatedYear = caseYear.text.toString().trim()
                if (updatedNumber.isBlank()) {
                    toast(languageText("Le numéro du dossier est obligatoire", "رقم الملف إجباري"))
                    return@setOnClickListener
                }
                if (updatedYear.isBlank()) {
                    toast(languageText("L'année du dossier est obligatoire", "سنة الملف إجبارية"))
                    return@setOnClickListener
                }
                val duplicate = findCaseWithNumber(updatedNumber, updatedYear, record)
                if (duplicate != null) {
                    showDuplicateCaseNumber(duplicate) { dialog.dismiss() }
                    return@setOnClickListener
                }
                val activeClientIndexes = clientFirstInputs.indices.filter { clientIndex ->
                    "${clientFirstInputs[clientIndex].text} ${clientLastInputs[clientIndex].text}".trim()
                        .isNotBlank()
                }
                val clients = activeClientIndexes.map { clientIndex ->
                    "${clientFirstInputs[clientIndex].text} ${clientLastInputs[clientIndex].text}".trim()
                }
                val phones = activeClientIndexes.map { clientIndex ->
                    clientPhoneInputs[clientIndex].map { it.text.toString().trim() }.filter { it.isNotBlank() }.joinToString(" / ")
                }
                val emails = activeClientIndexes.map { clientEmailInputs[it].text.toString().trim() }
                val birthdays = activeClientIndexes.map { clientBirthdayInputs[it].text.toString().trim() }
                val fathers = activeClientIndexes.map { clientFatherInputs[it].text.toString().trim() }
                val mothers = activeClientIndexes.map { clientMotherInputs[it].text.toString().trim() }
                val adverseFirstNames = adverseFirstInputs.map { it.text.toString().trim() }
                val adverseLastNames = adverseLastInputs.map { it.text.toString().trim() }
                val adverseNames = adverseFirstNames.indices.map { partyIndex -> "${adverseFirstNames[partyIndex]} ${adverseLastNames[partyIndex]}".trim() }.filter { it.isNotBlank() }
                val selectedJurisdiction = (jurisdiction as LinearLayout).getChildAt(1) as AutoCompleteTextView
                val selectedType = (type as LinearLayout).getChildAt(1) as AutoCompleteTextView
                val updatedRecord = record.copy(
                    number = updatedNumber,
                    year = updatedYear,
                    title = title.text.toString(),
                    articleText = article.text.toString().trim(),
                    client = clients.joinToString(" || "),
                    phone = phones.joinToString(" || "),
                    clientEmail = emails.joinToString(" || "),
                    birthday = birthdays.joinToString(" || "),
                    father = fathers.joinToString(" || "),
                    mother = mothers.joinToString(" || "),
                    adverse = adverseNames.joinToString(" || "),
                    adverseFirst = adverseFirstNames.filter { it.isNotBlank() }.joinToString(" || "),
                    adverseLast = adverseLastNames.filter { it.isNotBlank() }.joinToString(" || "),
                    adverseStatus = selectedAdverseStatus,
                    jurisdiction = selectedJurisdiction.text.toString(),
                    type = selectedType.text.toString(),
                    wilaya = selectedWilaya,
                    manualJudgeNames = manualJudgeNames.text.toString().trim(),
                    daira = daira.text.toString().trim(),
                    commune = commune.text.toString().trim()
                )
                if (!migrateCaseIdentityReferences(record, updatedRecord)) return@setOnClickListener
                caseRecords[index] = updatedRecord
                activeClientIndexes.forEachIndexed { clientIndex, inputIndex ->
                    val newName = clients[clientIndex]
                    val oldName = storedClients.getOrNull(inputIndex).orEmpty().ifBlank { newName }
                    syncClientProfile(
                        oldName,
                        newName,
                        phones[clientIndex],
                        emails[clientIndex],
                        Triple(birthdays[clientIndex], fathers[clientIndex], mothers[clientIndex]),
                        status = selectedAdverseStatus.takeIf { clients.size == 1 },
                        excludedCaseIndex = index
                    )
                }
                saveLocalData()
                saveComplaints()
                dialog.dismiss()
                showCaseDetails(caseRecords[index])
            }
        }
        dialog.show()
    }

    private fun migrateCaseIdentityReferences(previousRecord: CaseRecord, updatedRecord: CaseRecord): Boolean {
        val previousKey = caseKey(previousRecord)
        val updatedKey = caseKey(updatedRecord)
        if (previousKey == updatedKey) return true

        val reminder = caseReminders[previousKey]
        val reminderDate = if (reminder?.enabled == true) {
            parseDateSafely(reminder.leadTime, "dd/MM/yyyy · HH:mm")
                ?: run {
                    toast(languageText("Le rappel du dossier est invalide", "تذكير الملف غير صالح"))
                    return false
                }
        } else null

        cancelReminder(previousRecord)
        caseUpdates.remove(previousKey)?.let { caseUpdates[updatedKey] = it }
        caseNotes.remove(previousKey)?.let { caseNotes[updatedKey] = it }
        caseAttachments.remove(previousKey)?.let { caseAttachments[updatedKey] = it }
        reminder?.let {
            caseReminders.remove(previousKey)
            caseReminders[updatedKey] = it
            if (reminderDate != null) {
                val calendar = Calendar.getInstance().apply { time = reminderDate }
                scheduleReminder(
                    updatedRecord,
                    calendar.get(Calendar.YEAR),
                    calendar.get(Calendar.MONTH),
                    calendar.get(Calendar.DAY_OF_MONTH),
                    calendar.get(Calendar.HOUR_OF_DAY),
                    calendar.get(Calendar.MINUTE)
                )
            }
        }
        recoursAudiences.indices.forEach { index ->
            val audience = recoursAudiences[index]
            if (audience.sourceCaseKey == previousKey) {
                recoursAudiences[index] = audience.copy(sourceCaseKey = updatedKey)
            }
        }
        payments.indices.forEach { index ->
            val payment = payments[index]
            if (!payment.isComplaint && payment.caseNumber == previousRecord.number && payment.caseYear == previousRecord.year) {
                payments[index] = payment.copy(
                    caseNumber = updatedRecord.number,
                    caseYear = updatedRecord.year
                )
            }
        }
        rescheduleNotificationAlarms()
        return true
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
                    Triple("Email", "بريد إلكتروني", record.clientEmail.split(" || ").filter { it.isNotBlank() }.joinToString(" / ")),
                    Triple("Partie adverse", "الخصم", displayAdverseName(record)),
                    Triple("Juridiction", "الجهة", displayChoice(record.jurisdiction)),
                    Triple("Type", "النوع", displayChoice(record.type)),
                    Triple("Wilaya", "ولاية", displayChoice(record.wilaya)),
                    Triple("Daira", "دائرة", record.daira),
                    Triple("Commune", "بلدية", record.commune)
                )
                if (record.clientPosition.isNotBlank()) {
                    infoLines.add(Triple(
                        "Qualité du client",
                        "صفة الزبون",
                        displayCasePositions(record.clientPosition)
                    ))
                }
                if (record.adversePosition.isNotBlank()) {
                    infoLines.add(Triple(
                        "Qualité de la partie adverse",
                        "صفة الخصم",
                        displayCasePositions(record.adversePosition)
                    ))
                }
                if (record.originalCaseNumber.isNotBlank()) {
                    infoLines.add(Triple(
                        "Dossier d'origine",
                        "الملف الأصلي",
                        "${record.originalCaseNumber}/${record.originalCaseYear.trim().takeLast(2)}"
                    ))
                }
                if (isOppositionProcedureCase(record)) {
                    infoLines.add(Triple(
                        "Procedure",
                        "الإجراء",
                        languageText(
                            "Opposition on original case ${displayCaseNumber(record)}",
                            "معارضة على الملف الأصلي ${displayCaseNumber(record)}"
                        )
                    ))
                }
                if (record.originalDeliberationReason.isNotBlank()) {
                    infoLines.add(Triple(
                        "Délibération d'origine",
                        "مداولة الملف الأصلي",
                        record.originalDeliberationReason
                    ))
                }
                if (record.originalDeliberationDate.isNotBlank()) {
                    infoLines.add(Triple(
                        "Date de délibération d'origine",
                        "تاريخ مداولة الملف الأصلي",
                        record.originalDeliberationDate
                    ))
                }
                if (record.disposed && record.indexNumber.isNotBlank()) infoLines.add(1, Triple("Répertoire N.", "فهرس رقم", "${record.indexNumber}/${record.indexYear.ifBlank { record.year }.trim().takeLast(2)}"))
                infoLines.filter { it.third.isNotBlank() || it.first == "Article de loi" }.forEachIndexed { index, line ->
                    val valueView = if (line.first == "Client") LinearLayout(this@MainActivity).apply {
                        orientation = LinearLayout.VERTICAL
                        caseClients(record).forEachIndexed { clientIndex, client ->
                            addView(clientDetailsButton(client), marginParams(0, if (clientIndex == 0) 0 else 6, 0, 0))
                        }
                        if (caseClients(record).size > 1) addView(actionButton(languageText("Supprimer le 2e client", "حذف الزبون الثاني")) { confirmDeleteSecondClient(record) }, marginParams(0, 8, 0, 0))
                    } else if (line.first == "Statut") statusInput(line.second, line.third) { selected -> updateAdverseStatus(record, selected) }
                    else centeredInfo(line.first, line.second, line.third)
                    content.addView(valueView, marginParams(0, 0, 0, 18))
                }
                linkedProcedureFolderView(record)?.let {
                    content.addView(it, marginParams(0, 0, 0, 18))
                }
                caseClients(record).forEach { client ->
                    content.addView(bilingualLabel("Note de ${displayClientName(client)}", "ملاحظة ${displayClientName(client)}", 15, ink, true), marginParams(0, 0, 0, 6))
                    val noteInput = EditText(this).apply {
                        hint = languageText("Ajouter une note pour ce client", "إضافة ملاحظة لهذا الزبون")
                        minLines = 2
                        gravity = Gravity.TOP
                        setText(account.getString("clientNote:$client", "").orEmpty())
                        addTextChangedListener(object : TextWatcher {
                            override fun beforeTextChanged(text: CharSequence?, start: Int, count: Int, after: Int) = Unit
                            override fun onTextChanged(text: CharSequence?, start: Int, before: Int, count: Int) {
                                account.edit().putString("clientNote:$client", text?.toString().orEmpty()).apply()
                            }
                            override fun afterTextChanged(editable: Editable?) = Unit
                        })
                    }
                    content.addView(styleInput(noteInput), marginParams(0, 0, 0, 18))
                }
            }
            1 -> {
                content.addView(bilingualLabel("Audiences et ajournements", "الجلسات والتأجيلات", 16, ink, true))
                content.addView(bilingualLabel("${record.hearingDate.ifBlank { "Aucune date" }}", "${record.hearingDate.ifBlank { "لا يوجد تاريخ" }}", 15, muted, false), marginParams(0, 12, 0, 0))
                val visibleUpdates = caseUpdates[caseKey(record)].orEmpty().mapIndexedNotNull { index, update ->
                    if (!record.disposed && (update.status.startsWith("Délibération") || update.status.startsWith("مداولة"))) null else index to update
                }
                visibleUpdates.forEach { (index, update) ->
                    val updateBlock = LinearLayout(this).apply {
                        orientation = LinearLayout.VERTICAL
                        gravity = Gravity.CENTER_HORIZONTAL
                        setPadding(dp(12), dp(12), dp(12), dp(12))
                        background = exactThemeAsset("card_mise_a_jour") ?: roundedSurface(popupGreen)
                        addView(label(displayUpdateStatus(update.status), 22, ink, true).apply { gravity = Gravity.CENTER })
                        addView(label(update.date, 20, muted, true).apply { gravity = Gravity.CENTER }, marginParams(0, 5, 0, 0))
                        addView(LinearLayout(this@MainActivity).apply {
                            addView(label(languageText("Raison", "السبب"), 16, muted, false).apply { gravity = Gravity.CENTER }, LinearLayout.LayoutParams(0, -2, 1f))
                            addView(label(displayUpdateReason(update.reason), 18, ink, true).apply { gravity = Gravity.CENTER }, LinearLayout.LayoutParams(0, -2, 2f))
                        }, LinearLayout.LayoutParams(-1, -2))
                    }
                    updateBlock.setOnClickListener { showUpdateActions(record, index) }
                    content.addView(updateBlock, marginParams(0, 12, 0, 4))
                    content.addView(bilingualLabel("Client: ${displayClientName(record.client)} · Juridiction: ${displayChoice(record.jurisdiction)}", "الزبون: ${displayClientName(record.client)} · الجهة: ${displayChoice(record.jurisdiction)}", 14, muted, false), marginParams(0, 0, 0, 2))
                }
            }
            2 -> {
                val noteField = EditText(this).apply {
                    hint = languageText("Écrire une note", "اكتب ملاحظة")
                    gravity = Gravity.TOP
                    minLines = 7
                    setText(caseNotes[caseKey(record)].orEmpty())
                    tag = "theme_asset:card_note"
                    setTextColor(ink)
                    addTextChangedListener(object : TextWatcher {
                        override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
                        override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                            caseNotes[caseKey(record)] = s?.toString().orEmpty()
                            saveLocalData()
                        }
                        override fun afterTextChanged(s: Editable?) = Unit
                    })
                }
                content.addView(noteField, LinearLayout.LayoutParams(-1, dp(180)))
                caseAttachments[caseKey(record)].orEmpty().forEach { attachment ->
                    content.addView(caseAttachmentView(attachment), marginParams(0, 10, 0, 0))
                }
                if (!record.disposed) content.addView(Button(this).apply {
                    text = languageText("Ajouter un fichier", "إضافة ملف")
                    textSize = 14f
                    isAllCaps = false
                    setTextColor(ink)
                    typeface = fontTypefaceForLanguage(true, currentLanguage())
                    gravity = Gravity.CENTER
                    setPadding(dp(12), 0, dp(8), 0)
                    background = themeAsset("button_menu_selected") ?: roundedSurface(inputGreen)
                    elevation = dp(2).toFloat()
                    setOnClickListener { startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).apply { type = "*/*"; putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("application/pdf", "application/msword", "application/vnd.openxmlformats-officedocument.wordprocessingml.document", "text/plain", "image/*", "video/*")); addCategory(Intent.CATEGORY_OPENABLE) }, 801) }
                }, LinearLayout.LayoutParams(-1, dp(52)).apply { setMargins(0, dp(14), 0, 0) })
            }
        }
        panel.addView(ScrollView(this).apply { addView(content) }, FrameLayout.LayoutParams(-1, -1))
    }

    private fun showAttachmentTitleDialog(
        sourceUri: Uri,
        record: CaseRecord,
        existing: CaseAttachment? = null
    ) {
        Thread {
            val metadata = runCatching {
                val name = contentResolver.query(sourceUri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else existing?.name ?: "Fichier"
                } ?: existing?.name ?: "Fichier"
                name to contentResolver.getType(sourceUri).orEmpty()
            }
            runOnUiThread {
                metadata.onSuccess { (displayName, type) ->
                    val titleInput = styleInput(EditText(this).apply {
                        hint = languageText("Titre du fichier", "عنوان الملف")
                        setSingleLine(true)
                        setText(existing?.title ?: displayName)
                        setSelection(text.length)
                    })
                    val dialog = PopupDialogBuilder(this)
                        .setTitle(languageText("Titre de la pièce jointe", "عنوان المرفق"))
                        .setView(titleInput)
                        .setNegativeButton(languageText("Annuler", "إلغاء"), null)
                        .setPositiveButton(languageText("Enregistrer", "حفظ"), null)
                        .create()
                    dialog.setOnShowListener {
                        styleTheme2Dialog(dialog)
                        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                            val title = titleInput.text.toString().trim().ifBlank { displayName }
                            dialog.dismiss()
                            saveCaseAttachment(sourceUri, record, displayName, type, title, existing)
                        }
                    }
                    dialog.show()
                }.onFailure { error ->
                    toast(languageText(
                        "Impossible de lire le fichier: ${error.message ?: "erreur inconnue"}",
                        "تعذرت قراءة الملف: ${error.message ?: "خطأ غير معروف"}"
                    ))
                }
            }
        }.start()
    }

    private fun saveCaseAttachment(
        sourceUri: Uri,
        record: CaseRecord,
        displayName: String,
        type: String,
        title: String,
        existing: CaseAttachment?
    ) {
        Thread {
            val result = runCatching {
                val extension = displayName.substringAfterLast('.', "bin").lowercase().replace(Regex("[^a-z0-9]"), "")
                val safeName = "attachment_${System.currentTimeMillis()}.$extension"
                val storedFile = File(filesDir, safeName)
                val input = contentResolver.openInputStream(sourceUri)
                    ?: throw java.io.IOException("Selected file could not be opened")
                input.use { stream -> storedFile.outputStream().use { output -> stream.copyTo(output) } }
                CaseAttachment(displayName, "internal://$safeName", type, title)
            }
            runOnUiThread {
                result.onSuccess { attachment ->
                    val attachments = caseAttachments.getOrPut(caseKey(record)) { mutableListOf() }
                    if (existing == null) {
                        attachments.add(attachment)
                    } else {
                        val index = attachments.indexOf(existing)
                        if (index < 0) {
                            File(filesDir, attachment.uri.removePrefix("internal://")).delete()
                            toast(languageText("Ce fichier n'est plus disponible dans le dossier", "لم يعد هذا الملف موجودا في الملف"))
                            return@onSuccess
                        }
                        File(filesDir, existing.uri.removePrefix("internal://")).delete()
                        attachments[index] = attachment
                    }
                    pendingAttachment = null
                    saveLocalData()
                    showTransientMessage(
                        if (existing == null) "Fichier ajouté" else "Fichier modifié",
                        if (existing == null) "تمت إضافة الملف" else "تم تعديل الملف"
                    )
                    showCaseDetails(record)
                }.onFailure { error ->
                    toast(languageText(
                        "Impossible d'enregistrer ce fichier: ${error.message ?: "erreur inconnue"}",
                        "تعذر حفظ هذا الملف: ${error.message ?: "خطأ غير معروف"}"
                    ))
                }
            }
        }.start()
    }

    private fun caseAttachmentView(attachment: CaseAttachment): View = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        setPadding(dp(8), dp(6), dp(8), dp(6))
        background = roundedSurface(popupGreen)
        val file = File(filesDir, attachment.uri.removePrefix("internal://"))
        val isImage = attachment.type.startsWith("image/")
        addView(FrameLayout(this@MainActivity).apply {
            addView(ImageView(this@MainActivity).apply {
                scaleType = if (isImage) ImageView.ScaleType.CENTER_CROP else ImageView.ScaleType.CENTER_INSIDE
                if (isImage && file.isFile) {
                    runCatching { setImageBitmap(decodeCaseAttachmentImage(file, dp(144), dp(112))) }
                        .onFailure { toast(languageText("Impossible d'afficher cette image", "تعذر عرض هذه الصورة")) }
                } else {
                val icon = iconAsset("save", currentPage)
                if (icon != null) setImageDrawable(icon) else {
                    setImageResource(android.R.drawable.ic_menu_save)
                    setColorFilter(if (maktabiDarkMode) gold else bottomGreen)
                }
                }
            }, FrameLayout.LayoutParams(-1, -1))
        }, LinearLayout.LayoutParams(dp(72), dp(56)))
        val fileInfo = LinearLayout(this@MainActivity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            addView(label(attachment.title, 12, ink, true).apply {
                maxLines = 2
                ellipsize = android.text.TextUtils.TruncateAt.END
                contentDescription = attachment.title
            }, LinearLayout.LayoutParams(0, dp(30), 1f))
            val fileKind = attachment.name.substringAfterLast('.', "")
                .takeIf { it.isNotBlank() }
                ?.uppercase(Locale.ROOT)
                ?.take(6)
                ?: languageText("Fichier", "ملف")
            addView(label(fileKind, 10, muted, false).apply {
                maxLines = 1
                ellipsize = android.text.TextUtils.TruncateAt.END
                gravity = Gravity.CENTER
            }, LinearLayout.LayoutParams(dp(48), dp(30)))
        }
        addView(fileInfo, LinearLayout.LayoutParams(-1, dp(30)).apply { setMargins(dp(4), dp(4), dp(4), 0) })
        val actions = LinearLayout(this@MainActivity).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(actionButton(languageText("Modifier", "تعديل")) {
                pendingAttachment = attachment
                startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                    type = "*/*"
                    putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("application/pdf", "application/msword", "application/vnd.openxmlformats-officedocument.wordprocessingml.document", "text/plain", "image/*", "video/*"))
                    addCategory(Intent.CATEGORY_OPENABLE)
                }, 802)
            }, LinearLayout.LayoutParams(0, dp(36), 1f))
            addView(actionButton(languageText("Supprimer", "حذف")) { confirmDeleteAttachment(attachment) }, marginWeightParams(6, 1f).apply { height = dp(36) })
        }
        addView(actions, LinearLayout.LayoutParams(-1, dp(36)).apply { setMargins(dp(4), dp(4), dp(4), 0) })
        setOnClickListener {
            if (isImage) {
                if (file.isFile) showCaseAttachmentImage(attachment, file)
                else toast(languageText("Fichier introuvable", "الملف غير موجود"))
            } else {
                openLawDocument(LawDocument(attachment.title, attachment.uri))
            }
        }
    }

    private fun decodeCaseAttachmentImage(file: File, maxWidth: Int, maxHeight: Int): Bitmap {
        if (!file.isFile) throw java.io.IOException("Attachment image is missing")
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            throw java.io.IOException("Attachment is not a readable image")
        }
        var sampleSize = 1
        while (bounds.outWidth / sampleSize > maxWidth || bounds.outHeight / sampleSize > maxHeight) {
            sampleSize *= 2
        }
        val options = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        val decoded = BitmapFactory.decodeFile(file.absolutePath, options)
            ?: throw java.io.IOException("Attachment image could not be decoded")
        val orientation = FileInputStream(file).use { stream ->
            android.media.ExifInterface(stream).getAttributeInt(
                android.media.ExifInterface.TAG_ORIENTATION,
                android.media.ExifInterface.ORIENTATION_NORMAL
            )
        }
        val transform = Matrix()
        when (orientation) {
            android.media.ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> transform.setScale(-1f, 1f)
            android.media.ExifInterface.ORIENTATION_ROTATE_180 -> transform.setRotate(180f)
            android.media.ExifInterface.ORIENTATION_FLIP_VERTICAL -> transform.setScale(1f, -1f)
            android.media.ExifInterface.ORIENTATION_TRANSPOSE -> {
                transform.setRotate(90f)
                transform.postScale(-1f, 1f)
            }
            android.media.ExifInterface.ORIENTATION_ROTATE_90 -> transform.setRotate(90f)
            android.media.ExifInterface.ORIENTATION_TRANSVERSE -> {
                transform.setRotate(270f)
                transform.postScale(-1f, 1f)
            }
            android.media.ExifInterface.ORIENTATION_ROTATE_270 -> transform.setRotate(270f)
            else -> return decoded
        }
        val oriented = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, transform, true)
        if (oriented !== decoded) decoded.recycle()
        return oriented
    }

    private fun showCaseAttachmentImage(attachment: CaseAttachment, file: File) {
        val maxWidth = (resources.displayMetrics.widthPixels * 0.88f).toInt()
        val maxHeight = dp((resources.configuration.screenHeightDp * 0.62f).toInt().coerceAtLeast(220))
        val bitmap = runCatching { decodeCaseAttachmentImage(file, maxWidth, maxHeight) }
            .getOrElse {
                toast(languageText("Impossible d'afficher cette image", "تعذر عرض هذه الصورة"))
                return
            }
        val imageHeight = (maxHeight - dp(104)).coerceAtLeast(dp(120))
        val image = ZoomableAttachmentImageView(this).apply {
            setImageBitmap(bitmap)
        }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(image, LinearLayout.LayoutParams(-1, imageHeight))
            addView(label(
                languageText("Pincez pour zoomer", "استخدم إصبعين للتكبير أو التصغير"),
                12,
                muted,
                false
            ).apply { gravity = Gravity.CENTER }, LinearLayout.LayoutParams(-1, dp(24)))
        }
        val dialog = PopupDialogBuilder(this)
            .setTitle(attachment.title)
            .setView(content)
            .setPositiveButton(languageText("Fermer", "إغلاق"), null)
            .create()
        dialog.setOnShowListener {
            styleTheme2Dialog(dialog)
            dialog.window?.setLayout(maxWidth, maxHeight)
        }
        dialog.show()
    }

    private inner class ZoomableAttachmentImageView(context: Context) : ImageView(context) {
        private val transform = Matrix()
        private var zoom = 1f
        private var lastX = 0f
        private var lastY = 0f
        private val scaleDetector = ScaleGestureDetector(context, object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
            override fun onScale(detector: ScaleGestureDetector): Boolean {
                val nextZoom = (zoom * detector.scaleFactor).coerceIn(1f, 5f)
                val appliedScale = nextZoom / zoom
                zoom = nextZoom
                transform.postScale(appliedScale, appliedScale, detector.focusX, detector.focusY)
                constrainTransform()
                imageMatrix = transform
                return true
            }
        })

        init {
            scaleType = ScaleType.MATRIX
        }

        override fun onSizeChanged(width: Int, height: Int, oldWidth: Int, oldHeight: Int) {
            super.onSizeChanged(width, height, oldWidth, oldHeight)
            fitImage()
        }

        override fun onTouchEvent(event: android.view.MotionEvent): Boolean {
            scaleDetector.onTouchEvent(event)
            when (event.actionMasked) {
                android.view.MotionEvent.ACTION_DOWN -> {
                    lastX = event.x
                    lastY = event.y
                }
                android.view.MotionEvent.ACTION_MOVE -> if (!scaleDetector.isInProgress && event.pointerCount == 1) {
                    transform.postTranslate(event.x - lastX, event.y - lastY)
                    lastX = event.x
                    lastY = event.y
                    constrainTransform()
                    imageMatrix = transform
                }
                android.view.MotionEvent.ACTION_POINTER_UP -> {
                    val remaining = if (event.actionIndex == 0) 1 else 0
                    lastX = event.getX(remaining)
                    lastY = event.getY(remaining)
                }
                android.view.MotionEvent.ACTION_UP,
                android.view.MotionEvent.ACTION_CANCEL -> performClick()
            }
            return true
        }

        override fun performClick(): Boolean {
            super.performClick()
            return true
        }

        private fun fitImage() {
            val drawable = drawable ?: return
            if (width <= 0 || height <= 0 || drawable.intrinsicWidth <= 0 || drawable.intrinsicHeight <= 0) return
            val source = RectF(0f, 0f, drawable.intrinsicWidth.toFloat(), drawable.intrinsicHeight.toFloat())
            val destination = RectF(0f, 0f, width.toFloat(), height.toFloat())
            transform.setRectToRect(source, destination, Matrix.ScaleToFit.CENTER)
            zoom = 1f
            imageMatrix = transform
        }

        private fun constrainTransform() {
            val drawable = drawable ?: return
            val bounds = RectF(0f, 0f, drawable.intrinsicWidth.toFloat(), drawable.intrinsicHeight.toFloat())
            transform.mapRect(bounds)
            val dx = when {
                bounds.width() <= width -> (width - bounds.width()) / 2f - bounds.left
                bounds.left > 0f -> -bounds.left
                bounds.right < width -> width - bounds.right
                else -> 0f
            }
            val dy = when {
                bounds.height() <= height -> (height - bounds.height()) / 2f - bounds.top
                bounds.top > 0f -> -bounds.top
                bounds.bottom < height -> height - bounds.bottom
                else -> 0f
            }
            transform.postTranslate(dx, dy)
        }
    }

    private fun confirmDeleteAttachment(attachment: CaseAttachment) {
        val record = selectedRecord ?: return
        PopupDialogBuilder(this)
            .setTitle(languageText("Supprimer ce fichier ?", "حذف هذا الملف؟"))
            .setMessage(attachment.title)
            .setNegativeButton(languageText("Annuler", "إلغاء"), null)
            .setPositiveButton(languageText("Supprimer", "حذف")) { _, _ ->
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
        PopupDialogBuilder(this)
            .setTitle(languageText("Supprimer le 2e client ?", "حذف الزبون الثاني؟"))
            .setMessage(removedClient)
            .setNegativeButton(languageText("Annuler", "إلغاء"), null)
            .setPositiveButton(languageText("Supprimer", "حذف")) { _, _ ->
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
                    payments.removeAll { payment -> !payment.isComplaint && payment.client == removedClient && payment.caseNumber == current.number && payment.caseYear == current.year }
                    saveLocalData()
                    showCaseDetails(caseRecords[index])
                }
            }.show()
    }

    private fun showUpdateActions(record: CaseRecord, index: Int) {
        val options = arrayOf(languageText("Modifier", "تعديل"), languageText("Supprimer", "حذف"))
        showTheme2Dialog(PopupDialogBuilder(this).setTitle(languageText("Mise à jour", "التحديث")).setItems(options) { _, selected ->
            if (selected == 0) showUpdateDialog(record, index) else {
                PopupDialogBuilder(this)
                    .setTitle(languageText("Supprimer cette mise à jour ?", "حذف هذا التحديث؟"))
                    .setNegativeButton(languageText("Annuler", "إلغاء"), null)
                    .setPositiveButton(languageText("Supprimer", "حذف")) { _, _ ->
                        caseUpdates[caseKey(record)]?.removeAt(index)
                        saveLocalData()
                        rescheduleNotificationAlarms()
                        showCaseDetails(record)
                    }
                    .show()
            }
        }.setNegativeButton(languageText("Annuler", "إلغاء"), null).create())
    }

    private fun showReminderDialog(record: CaseRecord) {
        val choices = arrayOf(languageText("On", "مفعل"), languageText("Off", "غير مفعل"))
        val dialog = PopupDialogBuilder(this).setTitle(languageText("Rappel d'audience", "تذكير الجلسة")).setSingleChoiceItems(choices, if (caseReminders[caseKey(record)]?.enabled == true) 0 else 1) { dialog, selected ->
            if (selected == 1) {
                caseReminders[caseKey(record)] = Reminder(false, "")
                cancelReminder(record)
                saveLocalData()
                dialog.dismiss()
                showCaseDetails(record)
            } else {
                val now = java.util.Calendar.getInstance()
                DatePickerDialog(this, { _, year, month, day ->
                    TimePickerDialog(this, { _, hour, minute ->
                        val reminderTime = "%02d/%02d/%04d · %02d:%02d".format(day, month + 1, year, hour, minute)
                        caseReminders[caseKey(record)] = Reminder(true, reminderTime)
                        scheduleReminder(record, year, month, day, hour, minute)
                        saveLocalData()
                        showCaseDetails(record)
                        showTransientMessage("Rappel enregistré", "تم حفظ التذكير", success = true)
                    }, now.get(java.util.Calendar.HOUR_OF_DAY), now.get(java.util.Calendar.MINUTE), true).apply {
                        setOnShowListener { styleTheme2Dialog(this) }
                    }.show()
                }, now.get(java.util.Calendar.YEAR), now.get(java.util.Calendar.MONTH), now.get(java.util.Calendar.DAY_OF_MONTH)).apply {
                    setOnShowListener { styleTheme2Dialog(this) }
                }.show()
            }
        }.setNegativeButton(languageText("Annuler", "إلغاء"), null).create()
        dialog.setOnShowListener {
            styleTheme2Dialog(dialog)
            dialog.window?.setBackgroundDrawable(themeAsset("popup", currentPage) ?: roundedPopupSurface(popupGreen))
        }
        dialog.show()
    }

    private fun scheduleReminder(record: CaseRecord, year: Int, month: Int, day: Int, hour: Int, minute: Int) {
        val alarmTime = java.util.Calendar.getInstance().apply {
            set(year, month, day, hour, minute, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }.timeInMillis
        scheduleNotificationAlarm(
            "case-reminder:${caseKey(record)}",
            alarmTime,
            languageText("Rappel d'audience", "تذكير الجلسة"),
            "${displayCaseNumber(record)} · ${displayClientName(record.client)}"
        )
    }

    private fun cancelReminder(record: CaseRecord) {
        cancelNotificationAlarm("case-reminder:${caseKey(record)}")
        cancelLegacyNotificationAlarm(caseKey(record).hashCode())
    }

    private fun notificationPendingIntent(identity: String, title: String, text: String, repeatMillis: Long): PendingIntent {
        val requestCode = identity.hashCode()
        val intent = Intent(this, ReminderReceiver::class.java).apply {
            action = "com.maktabi.app.NOTIFICATION"
            data = Uri.parse("maktabi://notification/${Uri.encode(identity)}")
            putExtra("notificationIdentity", identity)
            putExtra("notificationTitle", title)
            putExtra("notificationText", text)
            putExtra("notificationId", identity.hashCode() and 0x7fffffff)
            putExtra("repeatMillis", repeatMillis)
            putExtra("repeatRequestCode", requestCode)
        }
        return PendingIntent.getBroadcast(this, requestCode, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    private fun scheduleNotificationAlarm(
        identity: String,
        requestedTime: Long,
        title: String,
        text: String,
        repeatMillis: Long = 0L
    ) {
        val now = System.currentTimeMillis()
        var triggerTime = requestedTime
        if (repeatMillis > 0L && triggerTime <= now) {
            val missedIntervals = (now - triggerTime) / repeatMillis + 1L
            if (missedIntervals > (Long.MAX_VALUE - triggerTime) / repeatMillis) return
            triggerTime += missedIntervals * repeatMillis
        }
        if (triggerTime <= now) return

        if (hasResumedOnce) {
            requestNotificationPermissionIfNeeded()
            ensureExactAlarmAccess()
        }
        val pendingIntent = notificationPendingIntent(identity, title, text, repeatMillis)
        val alarmManager = getSystemService(ALARM_SERVICE) as AlarmManager
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerTime, pendingIntent)
            if (!exactAlarmWarningShown) {
                exactAlarmWarningShown = true
                toast(languageText("Activez les alarmes exactes pour des rappels ponctuels", "فعّل المنبهات الدقيقة لضمان وصول التذكيرات في وقتها"))
            }
        } else {
            try {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerTime, pendingIntent)
            } catch (_: SecurityException) {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerTime, pendingIntent)
                if (!exactAlarmWarningShown) {
                    exactAlarmWarningShown = true
                    toast(languageText("Activez les alarmes exactes pour des rappels ponctuels", "فعّل المنبهات الدقيقة لضمان وصول التذكيرات في وقتها"))
                }
            }
        }
        scheduledNotificationAlarmIds.add(identity)
        scheduledNotificationAlarmSpecs[identity] = JSONObject().apply {
            put("identity", identity)
            put("triggerTime", triggerTime)
            put("title", title)
            put("text", text)
            put("repeatMillis", repeatMillis)
        }
    }

    private fun cancelNotificationAlarm(identity: String) {
        val requestCode = identity.hashCode()
        val intent = Intent(this, ReminderReceiver::class.java).apply {
            action = "com.maktabi.app.NOTIFICATION"
            data = Uri.parse("maktabi://notification/${Uri.encode(identity)}")
        }
        val pendingIntent = PendingIntent.getBroadcast(
            this,
            requestCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        ) ?: return
        (getSystemService(ALARM_SERVICE) as AlarmManager).cancel(pendingIntent)
        pendingIntent.cancel()
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (android.os.Build.VERSION.SDK_INT < 33 ||
            checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) == android.content.pm.PackageManager.PERMISSION_GRANTED ||
            notificationPermissionDeniedThisSession ||
            notificationPermissionRequestPending
        ) return
        notificationPermissionRequestPending = true
        requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 911)
    }

    private fun ensureExactAlarmAccess() {
        if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.S) return
        val alarmManager = getSystemService(ALARM_SERVICE) as AlarmManager
        if (alarmManager.canScheduleExactAlarms()) {
            exactAlarmSettingsPrompted = false
            exactAlarmAccessMissing = false
            return
        }
        exactAlarmAccessMissing = true
        if (exactAlarmSettingsPrompted || isFinishing) return
        exactAlarmSettingsPrompted = true
        startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:$packageName")))
    }

    private fun scheduleAudienceNotifications(identity: String, deadline: Long, details: String) {
        for (hoursBefore in 4 downTo 0) {
            val triggerTime = deadline - hoursBefore * 60L * 60L * 1000L
            val message = if (hoursBefore == 0) {
                languageText("L'audience commence maintenant · $details", "حان موعد الجلسة · $details")
            } else {
                languageText("Audience dans $hoursBefore h · $details", "الجلسة بعد $hoursBefore ساعات · $details")
            }
            scheduleNotificationAlarm(
                "$identity:$hoursBefore",
                triggerTime,
                languageText("Rappel d'audience", "تذكير الجلسة"),
                message
            )
        }
    }

    private fun scheduleRecoursDeadlineNotifications(record: CaseRecord, deadline: Long) {
        val details = "${displayCaseNumber(record)} · ${displayClientName(record.client)}"
        val title = languageText("Rappel de l'échéance", "تذكير بأجل الإجراء")
        AppealDeadlineNotificationTimes.forDeadline(deadline).forEach { (phase, triggerTime) ->
            val message = when (phase) {
                "two-days" -> languageText(
                    "Échéance ${recoursTitle(record)} dans deux jours · $details",
                    "بقي يومان على أجل ${recoursTitle(record)} · $details"
                )
                "one-day" -> languageText(
                    "Échéance ${recoursTitle(record)} demain · $details",
                    "بقي يوم واحد على أجل ${recoursTitle(record)} · $details"
                )
                else -> {
                    val hour = phase.removePrefix("last-day-")
                    languageText(
                        "Dernier jour pour ${recoursTitle(record)} · $hour:00 · $details",
                        "اليوم آخر أجل لـ${recoursTitle(record)} · الساعة $hour:00 · $details"
                    )
                }
            }
            scheduleNotificationAlarm(
                "recours-deadline:${caseKey(record)}:$phase",
                triggerTime,
                title,
                message
            )
        }
    }

    private fun rescheduleNotificationAlarms() {
        scheduledNotificationAlarmIds.toList().forEach(::cancelNotificationAlarm)
        val previousIds = account.getString("scheduledNotificationAlarmIds", "").orEmpty()
        if (previousIds.isNotBlank()) {
            runCatching {
                val savedIds = JSONArray(previousIds)
                for (index in 0 until savedIds.length()) cancelNotificationAlarm(savedIds.getString(index))
            }.onFailure {
                toast(languageText("Impossible de lire les anciens rappels enregistrés", "تعذر قراءة التذكيرات السابقة"))
            }
        }
        caseRecords.forEach { record ->
            cancelLegacyNotificationAlarm(caseKey(record).hashCode())
        }
        recoursAudiences.forEach { audience ->
            cancelLegacyNotificationAlarm(audience.id.hashCode())
        }
        activityReminders.forEach { reminder ->
            cancelLegacyNotificationAlarm(reminder.text.hashCode())
        }
        val legacyRecours = Intent(this, ReminderReceiver::class.java).setAction("maktabi.recours")
        PendingIntent.getBroadcast(this, 991, legacyRecours, PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE)?.let {
            (getSystemService(ALARM_SERVICE) as AlarmManager).cancel(it)
            it.cancel()
        }

        scheduledNotificationAlarmIds.clear()
        scheduledNotificationAlarmSpecs.clear()
        val now = System.currentTimeMillis()
        caseRecords.filterNot { it.disposed }.forEach { record ->
            val manualReminder = caseReminders[caseKey(record)]?.takeIf { it.enabled }
            val manualTime = manualReminder?.leadTime?.let { parseDateSafely(it, "dd/MM/yyyy · HH:mm")?.time }
            val manualDateKey = manualTime?.let {
                SimpleDateFormat("yyyy-MM-dd", Locale.US).format(java.util.Date(it))
            }
            var manualReminderIsAudience = false
            audienceDateEntries(record).forEach audienceLoop@{ (dateKey, date) ->
                val eventDeadline = audienceCutoff(date, record) ?: return@audienceLoop
                val matchesManualDate = manualDateKey == dateKey
                val audienceDeadline = manualTime?.takeIf { matchesManualDate } ?: eventDeadline
                if (audienceDeadline <= now) return@audienceLoop
                scheduleAudienceNotifications(
                    "audience-case:${caseKey(record)}:$dateKey",
                    audienceDeadline,
                    "${displayCaseNumber(record)} · ${displayClientName(record.client)}"
                )
                if (matchesManualDate) manualReminderIsAudience = true
            }
            if (manualTime != null && manualTime > now && !manualReminderIsAudience) {
                scheduleNotificationAlarm(
                    "case-reminder:${caseKey(record)}",
                    manualTime,
                    languageText("Rappel d'audience", "تذكير الجلسة"),
                    "${displayCaseNumber(record)} · ${displayClientName(record.client)}"
                )
            }
        }
        recoursAudiences.filterNot { it.archived || it.awaitingSchedule }.forEach { audience ->
            val parsedDate = parseDateSafely(audience.hearingDate, "dd/MM/yyyy") ?: return@forEach
            val dateKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(parsedDate)
            val deadline = Calendar.getInstance().apply {
                time = parsedDate
                set(Calendar.HOUR_OF_DAY, 9)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            val customTime = recoursAudienceReminders[audience.id]
                ?.let { parseDateSafely(it, "dd/MM/yyyy · HH:mm")?.time }
            val audienceDeadline = if (customTime != null &&
                SimpleDateFormat("yyyy-MM-dd", Locale.US).format(java.util.Date(customTime)) == dateKey
            ) customTime else deadline
            val details = "Recours · ${audience.caseNumber} · ${audience.title}"
            scheduleAudienceNotifications("audience-recours:${audience.id}", audienceDeadline, details)
            if (customTime != null && customTime > now && customTime != audienceDeadline) {
                scheduleNotificationAlarm(
                    "recours-audience-reminder:${audience.id}",
                    customTime,
                    languageText("Rappel d'audience", "تذكير الجلسة"),
                    details
                )
            }
        }
        caseRecords.filter { it.disposed && !hasRecoursProcedureBeenRecorded(it) }.forEach { record ->
            val deadline = recoursDeadline(record) ?: return@forEach
            if (deadline > now) {
                scheduleRecoursDeadlineNotifications(record, deadline)
            }
        }
        complaintRecords.filterNot { isComplaintClosed(it) }.forEach { complaint ->
            val deadline = complaintDeadline(complaint) ?: return@forEach
            if (deadline > now) {
                scheduleNotificationAlarm(
                    "complaint-deadline:${complaint.number}-${complaint.year}",
                    deadline,
                    languageText("Échéance de plainte", "انتهاء أجل الشكوى"),
                    "${complaint.number}/${complaint.year} · ${complaint.title}"
                )
            }
        }
        activityReminders.filter { it.enabled }.forEach { reminder ->
            val alarmTime = parseActivityReminderTime(reminder.dateTime) ?: return@forEach
            if (alarmTime <= now) return@forEach
            scheduleNotificationAlarm(
                "activity-reminder:${reminder.id}",
                alarmTime,
                languageText("Rappel", "تذكير"),
                reminder.text
            )
        }
        account.edit().putString("scheduledNotificationAlarmIds", JSONArray().apply {
            scheduledNotificationAlarmIds.forEach(::put)
        }.toString()).apply()
        getSharedPreferences("maktabi_notification_schedule", MODE_PRIVATE).edit()
            .putString("alarms", JSONArray().apply {
                scheduledNotificationAlarmSpecs.values.forEach(::put)
            }.toString())
            .apply()
    }

    private fun clearNotificationSchedules() {
        scheduledNotificationAlarmIds.toList().forEach(::cancelNotificationAlarm)
        scheduledNotificationAlarmIds.clear()
        scheduledNotificationAlarmSpecs.clear()
        account.edit().remove("scheduledNotificationAlarmIds").apply()
        getSharedPreferences("maktabi_notification_schedule", MODE_PRIVATE).edit().remove("alarms").apply()
    }

    private fun cancelLegacyNotificationAlarm(requestCode: Int) {
        val pendingIntent = PendingIntent.getBroadcast(
            this,
            requestCode,
            Intent(this, ReminderReceiver::class.java),
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        ) ?: return
        (getSystemService(ALARM_SERVICE) as AlarmManager).cancel(pendingIntent)
        pendingIntent.cancel()
    }

    private fun showActivityRemindersPage(addToHistory: Boolean = true) {
        if (addToHistory && currentPage != "reminders") pageHistory.add(currentPage)
        currentPage = "reminders"
        val content = pageContent("Rappels", "التذكيرات")
        content.addView(actionButton(languageText("+ Ajouter un rappel", "إضافة تذكير")) { showAddActivityReminderDialog() }, marginParams(0, 0, 0, 10))
        val now = System.currentTimeMillis()
        val upcoming = activityReminders.mapIndexedNotNull { index, reminder ->
            val alarmTime = parseActivityReminderTime(reminder.dateTime)
            if (reminder.enabled && alarmTime != null && alarmTime > now) index to reminder else null
        }
        val previous = activityReminders.mapIndexedNotNull { index, reminder ->
            val alarmTime = parseActivityReminderTime(reminder.dateTime)
            if (!reminder.enabled || alarmTime == null || alarmTime <= now) index to reminder else null
        }
        if (upcoming.isEmpty() && previous.isEmpty()) {
            content.addView(bilingualLabel("Aucun rappel", "لا يوجد تذكير", 16, muted, false))
        }
        if (upcoming.isNotEmpty()) {
            content.addView(bilingualLabel("Rappels à venir", "التذكيرات القادمة", 18, green, true), marginParams(0, 8, 0, 8))
            upcoming.forEach { (index, reminder) ->
                content.addView(activityReminderCard(index, reminder, previous = false), marginParams(0, 0, 0, 8))
            }
        }
        if (previous.isNotEmpty()) {
            content.addView(bilingualLabel("Rappels précédents", "تذكيرات سابقة", 18, green, true), marginParams(0, 18, 0, 8))
            previous.forEach { (index, reminder) ->
                content.addView(activityReminderCard(index, reminder, previous = true), marginParams(0, 0, 0, 8))
            }
        }
        setContentView(pageWithHeader(ScrollView(this).apply { addView(content) }))
    }

    private fun activityReminderCard(index: Int, reminder: ActivityReminder, previous: Boolean): View =
        LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(12), dp(14), dp(12))
            applyCardBackground("current_case", Color.WHITE)
            addView(label(reminder.text, 18, ink, true).apply { gravity = Gravity.CENTER })
            val dateTimeText = parseActivityReminderTime(reminder.dateTime)?.let {
                SimpleDateFormat("dd/MM/yyyy · HH:mm", Locale.US).format(java.util.Date(it))
            } ?: reminder.dateTime
            addView(label(dateTimeText, 15, muted, false).apply { gravity = Gravity.CENTER }, marginParams(0, 5, 0, 0))
            addView(LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.HORIZONTAL
                if (previous) {
                    addView(actionButton(languageText("Réactiver", "إعادة تفعيل")) {
                        reactivateActivityReminder(index)
                    }, LinearLayout.LayoutParams(0, dp(50), 1f))
                } else {
                    addView(actionButton(languageText("Modifier", "تعديل")) {
                        showActivityReminderDialog(index)
                    }, LinearLayout.LayoutParams(0, dp(50), 1f))
                }
                addView(actionButton(languageText("Supprimer", "حذف")) {
                    confirmDeleteActivityReminder(index)
                }, marginWeightParams(8, 1f))
            }, marginParams(0, 8, 0, 0))
        }

    private fun showDemandesPage(addToHistory: Boolean = true) {
        if (addToHistory && currentPage != "demandes") pageHistory.add(currentPage)
        currentPage = "demandes"
        val content = pageContent("Demandes", "طلبات")
        content.addView(actionButton(languageText("+ Ajouter", "إضافة")) { showAddDemandeDialog() }, marginParams(0, 0, 0, 12))
        if (demandes.isEmpty()) content.addView(bilingualLabel("Aucune demande enregistrée", "لا توجد طلبات مسجلة", 16, muted, false))
        demandes.forEachIndexed { index, demande ->
            val reminderIndex = if (demande.reminderId.isBlank()) -1 else
                activityReminders.indexOfFirst { it.id == demande.reminderId }
            val linkedReminder = activityReminders.getOrNull(reminderIndex)
            val reminderTime = linkedReminder?.let { parseActivityReminderTime(it.dateTime) }
            val reminderIsPrevious = linkedReminder != null &&
                (!linkedReminder.enabled || reminderTime == null || reminderTime <= System.currentTimeMillis())
            content.addView(LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(12), dp(12), dp(12), dp(12))
                applyCardBackground("current_case", Color.WHITE)
                addView(label(demande.text, 18, ink, false))
                if (demande.date.isNotBlank()) addView(label(demande.date, 15, gold, true), marginParams(0, 6, 0, 0))
                if (linkedReminder != null) {
                    val displayedReminderTime = reminderTime?.let {
                        SimpleDateFormat("dd/MM/yyyy · HH:mm", Locale.US).format(java.util.Date(it))
                    } ?: linkedReminder.dateTime
                    addView(
                        label(
                            languageText(
                                "Request reminder: $displayedReminderTime",
                                "تذكير الطلب: $displayedReminderTime"
                            ),
                            14,
                            if (reminderIsPrevious) muted else green,
                            true
                        ),
                        marginParams(0, 8, 0, 0)
                    )
                }
                addView(
                    actionButton(
                        languageText(
                            when {
                                linkedReminder == null -> "Add a reminder"
                                reminderIsPrevious -> "Reactivate reminder"
                                else -> "Edit reminder"
                            },
                            when {
                                linkedReminder == null -> "إضافة تذكير"
                                reminderIsPrevious -> "إعادة تفعيل التذكير"
                                else -> "تعديل التذكير"
                            }
                        )
                    ) {
                        if (linkedReminder != null && reminderIsPrevious) {
                            reactivateActivityReminder(reminderIndex, returnToDemandes = true)
                        } else {
                            showDemandeReminderDialog(index)
                        }
                    },
                    marginParams(0, 8, 0, 0)
                )
                addView(LinearLayout(this@MainActivity).apply {
                    orientation = LinearLayout.HORIZONTAL
                    addView(actionButton(languageText("Modifier", "تعديل")) { showDemandeDialog(index) }, LinearLayout.LayoutParams(0, dp(50), 1f))
                    addView(actionButton(languageText("Supprimer", "حذف")) { confirmDeleteDemande(index) }, marginWeightParams(8, 1f))
                }, marginParams(0, 8, 0, 0))
            }, marginParams(0, 0, 0, 8))
        }
        setContentView(pageWithHeader(ScrollView(this).apply { addView(content) }))
    }

    private fun showAddDemandeDialog() = showDemandeDialog()

    private fun showDemandeDialog(editIndex: Int? = null) {
        val existing = editIndex?.let { demandes.getOrNull(it) }
        if (editIndex != null && existing == null) return
        val input = styleInput(EditText(this).apply {
            hint = languageText("Demande", "الطلب")
            setText(existing?.text.orEmpty())
            minLines = 3
            gravity = Gravity.CENTER
        })
        var selectedDate = existing?.date?.takeIf { parseDateSafely(it, "dd/MM/yyyy") != null }
        val date = TextView(this).apply {
            text = selectedDate ?: languageText("Aucune date", "لا يوجد تاريخ")
            textSize = 16f
            gravity = Gravity.CENTER
            setTextColor(if (selectedDate == null) muted else gold)
            setPadding(0, dp(14), 0, dp(14))
        }
        date.setOnClickListener {
            val initialDate = selectedDate?.let { parseDateSafely(it, "dd/MM/yyyy") }
            val initialCalendar = Calendar.getInstance().apply { if (initialDate != null) time = initialDate }
            DatePickerDialog(this, { _, year, month, day ->
                selectedDate = "%02d/%02d/%04d".format(day, month + 1, year)
                date.text = selectedDate
                date.setTextColor(gold)
            }, initialCalendar.get(Calendar.YEAR), initialCalendar.get(Calendar.MONTH), initialCalendar.get(Calendar.DAY_OF_MONTH)).apply { setOnShowListener { styleTheme2Dialog(this) } }.show()
        }
        val form = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), 0)
            addView(input)
            addView(actionButton(languageText("Date (optionnelle)", "التاريخ (اختياري)")) { date.performClick() }, marginParams(0, 10, 0, 0))
            addView(date)
        }
        showTheme2Dialog(PopupDialogBuilder(this).setTitle(languageText(if (existing == null) "Ajouter une demande" else "Modifier la demande", if (existing == null) "إضافة طلب" else "تعديل الطلب")).setView(form)
            .setNegativeButton(languageText("Annuler", "إلغاء"), null)
            .setPositiveButton(languageText(if (existing == null) "Enregistrer" else "Modifier", if (existing == null) "حفظ" else "تعديل")) { _, _ ->
                val text = input.text.toString().trim()
                if (text.isNotBlank()) {
                    val demande = Demande(text, selectedDate.orEmpty(), existing?.reminderId.orEmpty())
                    if (editIndex == null) demandes.add(demande) else if (editIndex in demandes.indices) demandes[editIndex] = demande
                    val linkedReminderIndex = existing?.reminderId?.takeIf { it.isNotBlank() }
                        ?.let { id -> activityReminders.indexOfFirst { it.id == id } }
                        ?: -1
                    if (linkedReminderIndex >= 0) {
                        val linkedReminder = activityReminders[linkedReminderIndex]
                        cancelActivityReminderAlarm(linkedReminder)
                        activityReminders[linkedReminderIndex] = linkedReminder.copy(text = text)
                    }
                    saveLocalData()
                    if (linkedReminderIndex >= 0) rescheduleNotificationAlarms()
                    showDemandesPage(false)
                }
            }.create())
    }

    private fun showDemandeReminderDialog(index: Int) {
        val demande = demandes.getOrNull(index) ?: return
        val existingReminderIndex = if (demande.reminderId.isBlank()) -1 else
            activityReminders.indexOfFirst { it.id == demande.reminderId }
        val existingReminder = activityReminders.getOrNull(existingReminderIndex)
        val defaultReminderTime = Calendar.getInstance().apply { add(Calendar.MINUTE, 1) }.time
        val selectedTime = Calendar.getInstance().apply {
            time = defaultReminderTime
            existingReminder?.dateTime?.let(::parseActivityReminderTime)?.let { timeInMillis = it }
        }
        val dateTime = TextView(this).apply {
            text = existingReminder?.dateTime?.let(::parseActivityReminderTime)
                ?.let { SimpleDateFormat("dd/MM/yyyy · HH:mm", Locale.US).format(java.util.Date(it)) }
                ?: formatReminderDateTime(selectedTime)
            textSize = 16f
            gravity = Gravity.CENTER
            setTextColor(ink)
            setPadding(0, dp(12), 0, dp(12))
        }
        dateTime.setOnClickListener {
            showReminderDateTimePicker(dateTime.text.toString()) { selected ->
                selectedTime.time = selected.time
                dateTime.text = formatReminderDateTime(selected)
            }
        }
        val form = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), 0)
            addView(label(demande.text, 17, ink, true))
            addView(
                actionButton(languageText("Date et heure", "التاريخ والوقت")) { dateTime.performClick() },
                marginParams(0, 10, 0, 0)
            )
            addView(dateTime)
        }
        val dialog = PopupDialogBuilder(this)
            .setTitle(languageText("Rappel de la demande", "تذكير الطلب"))
            .setView(form)
            .setNegativeButton(languageText("Annuler", "إلغاء"), null)
            .setPositiveButton(languageText("Enregistrer", "حفظ"), null)
            .create()
        dialog.setOnShowListener {
            styleTheme2Dialog(dialog)
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val reminderTime = parseActivityReminderTime(dateTime.text.toString())
                if (reminderTime == null || reminderTime <= System.currentTimeMillis()) {
                    toast(languageText("Choisissez une date et une heure futures", "اختر تاريخا ووقتا في المستقبل"))
                    return@setOnClickListener
                }
                val currentDemande = demandes.getOrNull(index) ?: return@setOnClickListener
                val linkedIndex = if (currentDemande.reminderId.isBlank()) -1 else
                    activityReminders.indexOfFirst { it.id == currentDemande.reminderId }
                val linkedReminder = activityReminders.getOrNull(linkedIndex)
                val updatedReminder = ActivityReminder(
                    text = linkedReminder?.text?.ifBlank { currentDemande.text } ?: currentDemande.text,
                    dateTime = dateTime.text.toString(),
                    enabled = true,
                    id = linkedReminder?.id ?: java.util.UUID.randomUUID().toString()
                )
                if (linkedIndex >= 0) {
                    cancelActivityReminderAlarm(linkedReminder!!)
                    activityReminders[linkedIndex] = updatedReminder
                } else {
                    activityReminders.add(updatedReminder)
                }
                demandes[index] = currentDemande.copy(reminderId = updatedReminder.id)
                saveLocalData()
                rescheduleNotificationAlarms()
                dialog.dismiss()
                showDemandesPage(false)
                showTransientMessage("Rappel enregistré", "تم حفظ التذكير", success = true)
            }
        }
        dialog.show()
    }

    private fun confirmDeleteActivityReminder(index: Int) {
        val reminder = activityReminders.getOrNull(index) ?: return
        PopupDialogBuilder(this)
            .setTitle(languageText("Supprimer ce rappel ?", "حذف هذا التذكير؟"))
            .setNegativeButton(languageText("Annuler", "إلغاء"), null)
            .setPositiveButton(languageText("Supprimer", "حذف")) { _, _ ->
                if (index in activityReminders.indices) {
                    cancelActivityReminderAlarm(reminder)
                    activityReminders.removeAt(index)
                    demandes.indices.forEach { demandeIndex ->
                        if (demandes[demandeIndex].reminderId == reminder.id) {
                            demandes[demandeIndex] = demandes[demandeIndex].copy(reminderId = "")
                        }
                    }
                    saveLocalData()
                    showActivityRemindersPage(false)
                }
            }
            .show()
    }

    private fun confirmDeleteDemande(index: Int) {
        PopupDialogBuilder(this)
            .setTitle(languageText("Supprimer cette demande ?", "حذف هذا الطلب؟"))
            .setNegativeButton(languageText("Annuler", "إلغاء"), null)
            .setPositiveButton(languageText("Supprimer", "حذف")) { _, _ ->
                if (index in demandes.indices) {
                    val demande = demandes.removeAt(index)
                    val reminderIndex = if (demande.reminderId.isBlank()) -1 else
                        activityReminders.indexOfFirst { it.id == demande.reminderId }
                    if (reminderIndex >= 0) {
                        val reminder = activityReminders.removeAt(reminderIndex)
                        cancelActivityReminderAlarm(reminder)
                        rescheduleNotificationAlarms()
                    }
                    saveLocalData()
                    showDemandesPage(false)
                }
            }
            .show()
    }

    private fun showTakdimatiPage(addToHistory: Boolean = true) {
        if (addToHistory && currentPage != "takdimati") pageHistory.add(currentPage)
        currentPage = "takdimati"
        val content = pageContent("Takdimati", "تقديمات")
        val records = caseRecords.filter { record ->
            !record.disposed && isCriminalAudienceType(record.type) && nextUpcomingAudience(record) != null
        }.sortedBy { nextUpcomingAudience(it)?.first ?: "9999-99-99" }
        if (records.isEmpty()) content.addView(bilingualLabel("Aucune audience concernée", "لا توجد جلسات معنية", 16, muted, false))
        records.forEach { record ->
            content.addView(LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(10), dp(10), dp(10), dp(10))
                applyCardBackground("takdimati_case", popupGreen)
                addView(hearingSquareContent(record), marginParams(0, 3, 0, 0))
                addView(compactCountdown(takdimatiCountdown(record)), countdownLayoutParams(4))
                setOnClickListener { openCaseDetails(record) }
            }, marginParams(0, 0, 0, 10))
        }
        setContentView(pageWithHeader(ScrollView(this).apply { addView(content) }))
    }

    private fun hearingSquareContent(record: CaseRecord): View = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER
                oppositionBadge(record)?.let { addView(it, LinearLayout.LayoutParams(-1, dp(24))) }
                addView(caseCardNumber(record, 24))
                addView(compactCardText(label(upcomingDate(record), 23, gold, true).apply { gravity = Gravity.CENTER }), marginParams(0, 0, 0, 0))
                addView(label(displayClientName(record.client), 19, ink, true).apply { gravity = Gravity.CENTER }, marginParams(0, 3, 0, 0))
                addView(label(displayAdverseName(record), 18, ink, false).apply { gravity = Gravity.CENTER }, marginParams(0, 1, 0, 0))
                addView(label(displayChoice(record.jurisdiction), 17, ink, false).apply { gravity = Gravity.CENTER }, marginParams(0, 1, 0, 0))
                addView(label(displayChoice(record.type), 17, ink, false).apply { gravity = Gravity.CENTER }, marginParams(0, 1, 0, 0))
    }

    private fun takdimatiCountdown(record: CaseRecord): TextView = TextView(this).apply {
        tag = "theme3_text_white"
        gravity = Gravity.CENTER
        textSize = 14.5f
        setPadding(dp(7), dp(7), dp(7), dp(7))
        val deadline = takdimatiDeadline(record)
        val update = object : Runnable {
            override fun run() {
                val remaining = deadline - System.currentTimeMillis()
                val fortyEightHours = 48L * 60 * 60 * 1000
                val twentyFourHours = 24L * 60 * 60 * 1000
                when {
                    remaining <= 0L -> {
                        text = languageText("Délai expiré", "انتهى الأجل")
                        setTextColor(Color.WHITE)
                        background = countdownBackground("countdown_button_expired", bottomGreen)
                        clearAnimation()
                    }
                    remaining <= twentyFourHours -> {
                        text = languageText("Très bientôt\n${formatCountdown(remaining)}", "قريبا جدا\n${formatCountdown(remaining)}")
                        setTextColor(Color.WHITE)
                        background = countdownBackground("countdown_button_very_soon", Color.rgb(190, 52, 48))
                        startPulseAnimation(this@apply)
                        postDelayed(this, 1000L)
                    }
                    remaining <= fortyEightHours -> {
                        text = languageText("Bientôt\n${formatCountdown(remaining)}", "قريبا\n${formatCountdown(remaining)}")
                        setTextColor(Color.WHITE)
                        background = countdownBackground("countdown_button_soon", Color.rgb(218, 139, 31))
                        startPulseAnimation(this@apply)
                        postDelayed(this, 1000L)
                    }
                    else -> {
                        text = languageText("Rappel\n${formatCountdown(remaining)}", "تنبيه\n${formatCountdown(remaining)}")
                        setTextColor(Color.WHITE)
                        background = countdownBackground("countdown_button_reminder", green)
                        startPulseAnimation(this@apply)
                        postDelayed(this, 1000L)
                    }
                }
            }
        }
        post(update)
    }

    private fun upcomingAudienceCutoff(record: CaseRecord): Long =
        nextUpcomingAudience(record)?.second?.let { audienceListingCutoff(it, record) } ?: 0L

    private fun isDetainedStatus(status: String): Boolean =
        status.trim().lowercase(Locale.ROOT) in setOf(
            "موقوف",
            "موقوف لسبب آخر",
            "m",
            "détenu",
            "detenu",
            "détenu pour autre motif",
            "detenu pour autre motif"
        )

    private fun isCriminalAudienceType(type: String): Boolean {
        val normalized = type.lowercase(Locale.ROOT)
        return normalized.contains("جنح") || normalized.contains("مخالفات") || normalized.contains("جنايات") ||
            normalized.contains("délit") || normalized.contains("contravention") || normalized.contains("criminel")
    }

    private fun takdimatiDeadline(record: CaseRecord): Long = runCatching {
        val format = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.US)
        val audience = format.parse(upcomingDate(record)) ?: return@runCatching 0L
        val updates = caseUpdates[caseKey(record)].orEmpty()
        val latestUpdate = updates.lastOrNull()
        val isDeliberation = latestUpdate?.let { isDeliberationUpdate(it) } == true
        val normalizedType = record.type.lowercase(Locale.ROOT)
        val isMisdemeanorOrContravention = normalizedType.contains("جنح") || normalizedType.contains("مخالفات") ||
            normalizedType.contains("délit") || normalizedType.contains("contravention")
        java.util.Calendar.getInstance().apply {
            time = audience
            if (isDeliberation && !isDetainedStatus(record.adverseStatus)) {
                // Same day till 9 am for deliberation cases
                set(java.util.Calendar.HOUR_OF_DAY, 9)
            } else if (isCriminalAudienceType(record.type) && !isDetainedStatus(record.adverseStatus)) {
                val daysBeforeAudience = if (get(java.util.Calendar.DAY_OF_WEEK) == java.util.Calendar.SUNDAY && isMisdemeanorOrContravention) 3 else 1
                add(java.util.Calendar.DAY_OF_MONTH, -daysBeforeAudience)
                set(java.util.Calendar.HOUR_OF_DAY, 11)
            } else {
                set(java.util.Calendar.HOUR_OF_DAY, 10)
            }
            set(java.util.Calendar.MINUTE, 0)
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

    private fun displayUpdateStatus(value: String): String = when {
        currentLanguage() == LANG_AR && value == "Maintenue" -> "مؤجلة"
        currentLanguage() == LANG_FR && (value == "مؤجلة" || value == "مقررة") -> "Maintenue"
        else -> value
    }

    private fun displayComplaintStatus(value: String): String =
        if (currentLanguage() == LANG_AR) {
            if (value == "En cours" || value == "جارية") "جارية" else "مؤرشفة"
        } else {
            if (value == "En cours" || value == "جارية") "En cours" else "Archivée"
        }

    private fun displayUpdateReason(value: String): String {
        if (currentLanguage() == LANG_FR) {
            return mapOf(
                "لإعلان تأسيس" to "Constitution", "جواب الخصم" to "Réponse de la partie adverse", "جوابنا" to "Notre réponse",
                "لإرفاق التكليف بالحضور" to "Joindre la citation", "للتكليف بالحضور" to "Joindre la citation", "لإرفاق ملف الموضوع" to "Joindre le dossier", "للمرافعة" to "Plaidoirie",
                "في التقرير" to "Rapport", "للمداولة" to "Délibération", "للمعارضة" to "Opposition", "لسحب التأسيس" to "Retrait de constitution", "لنفس الغرض" to "Même motif", "لسبب آخر" to "Autre raison"
            )[value] ?: value
        }
        return mapOf(
            "Constitution" to "لإعلان تأسيس", "Réponse de la partie adverse" to "جواب الخصم", "Notre réponse" to "جوابنا",
            "Joindre la citation" to "لإرفاق التكليف بالحضور", "Joindre le dossier" to "لإرفاق ملف الموضوع", "Plaidoirie" to "للمرافعة",
            "Rapport" to "في التقرير", "Délibération" to "للمداولة", "Retrait de constitution" to "لسحب التأسيس", "Même motif" to "لنفس الغرض", "Autre raison" to "لسبب آخر"
        )[value] ?: value
    }

    private fun showAddActivityReminderDialog() = showActivityReminderDialog()

    private fun showActivityReminderDialog(editIndex: Int? = null) {
        val existing = editIndex?.let { activityReminders.getOrNull(it) }
        if (editIndex != null && existing == null) return
        val textInput = styleInput(EditText(this).apply {
            hint = languageText("Rappel", "التذكير")
            setText(existing?.text.orEmpty())
            minLines = 3
            gravity = Gravity.CENTER
        })
        val defaultReminderTime = java.util.Calendar.getInstance().apply {
            add(java.util.Calendar.MINUTE, 1)
        }.time
        val date = java.util.Calendar.getInstance().apply {
            time = defaultReminderTime
            existing?.dateTime?.let(::parseActivityReminderTime)?.let { timeInMillis = it }
        }
        val dateTime = TextView(this).apply {
            text = existing?.dateTime?.let(::parseActivityReminderTime)
                ?.let { SimpleDateFormat("dd/MM/yyyy · HH:mm", Locale.US).format(java.util.Date(it)) }
                ?: formatReminderDateTime(date)
            textSize = 16f
            gravity = Gravity.CENTER
            setTextColor(ink)
            setPadding(0, dp(12), 0, dp(12))
        }
        dateTime.setOnClickListener {
            showReminderDateTimePicker(dateTime.text.toString()) { selected ->
                date.time = selected.time
                dateTime.text = formatReminderDateTime(selected)
            }
        }
        val form = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), 0)
            addView(textInput)
            addView(actionButton(languageText("Date et heure", "التاريخ والوقت")) { dateTime.performClick() }, marginParams(0, 10, 0, 0))
            addView(dateTime)
        }
        val dialog = PopupDialogBuilder(this)
            .setTitle(languageText(if (existing == null) "Ajouter un rappel" else "Modifier le rappel", if (existing == null) "إضافة تذكير" else "تعديل التذكير"))
            .setView(form)
            .setNegativeButton(languageText("Annuler", "إلغاء"), null)
            .setPositiveButton(languageText(if (existing == null) "Enregistrer" else "Modifier", if (existing == null) "حفظ" else "تعديل"), null)
            .create()
        dialog.setOnShowListener {
            styleTheme2Dialog(dialog)
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val reminderText = textInput.text.toString().trim()
                val reminderTime = parseDateSafely(dateTime.text.toString(), "dd/MM/yyyy · HH:mm")?.time
                if (reminderText.isBlank()) {
                    toast(languageText("Saisissez un rappel", "أدخل نص التذكير"))
                    return@setOnClickListener
                }
                if (reminderTime == null || reminderTime <= System.currentTimeMillis()) {
                    toast(languageText("Choisissez une date et une heure futures", "اختر تاريخا ووقتا في المستقبل"))
                    return@setOnClickListener
                }
                val reminder = ActivityReminder(
                    reminderText,
                    dateTime.text.toString(),
                    enabled = true,
                    id = existing?.id ?: java.util.UUID.randomUUID().toString()
                )
                if (editIndex == null) {
                    activityReminders.add(reminder)
                } else if (editIndex in activityReminders.indices) {
                    cancelActivityReminderAlarm(existing!!)
                    activityReminders[editIndex] = reminder
                }
                saveLocalData()
                rescheduleNotificationAlarms()
                dialog.dismiss()
                showActivityRemindersPage(false)
                showTransientMessage(
                    if (existing == null) "Rappel enregistré" else "Rappel modifié",
                    if (existing == null) "تم حفظ التذكير" else "تم تعديل التذكير",
                    success = true
                )
            }
        }
        dialog.show()
    }

    private fun showReminderDateTimePicker(initialValue: String, onSelected: (Calendar) -> Unit) {
        val initial = Calendar.getInstance().apply {
            parseActivityReminderTime(initialValue)?.let { timeInMillis = it }
        }
        DatePickerDialog(
            this,
            { _, year, month, day ->
                TimePickerDialog(
                    this,
                    { _, hour, minute ->
                        val selected = Calendar.getInstance().apply {
                            set(year, month, day, hour, minute, 0)
                            set(Calendar.MILLISECOND, 0)
                        }
                        onSelected(selected)
                    },
                    initial.get(Calendar.HOUR_OF_DAY),
                    initial.get(Calendar.MINUTE),
                    true
                ).apply { setOnShowListener { styleTheme2Dialog(this) } }.show()
            },
            initial.get(Calendar.YEAR),
            initial.get(Calendar.MONTH),
            initial.get(Calendar.DAY_OF_MONTH)
        ).apply { setOnShowListener { styleTheme2Dialog(this) } }.show()
    }

    private fun formatReminderDateTime(calendar: Calendar): String =
        SimpleDateFormat("dd/MM/yyyy · HH:mm", Locale.US).format(calendar.time)

    private fun parseActivityReminderTime(value: String): Long? {
        parseDateSafely(value, "dd/MM/yyyy · HH:mm")?.let { return it.time }
        val dateOnly = parseDateSafely(value, "dd/MM/yyyy") ?: return null
        return Calendar.getInstance().apply {
            time = dateOnly
            set(Calendar.HOUR_OF_DAY, 9)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    private fun reactivateActivityReminder(index: Int, returnToDemandes: Boolean = false) {
        val reminder = activityReminders.getOrNull(index) ?: return
        showReminderDateTimePicker(reminder.dateTime) { selected ->
            if (selected.timeInMillis <= System.currentTimeMillis()) {
                toast(languageText("Choisissez une date et une heure futures", "اختر تاريخا ووقتا في المستقبل"))
            } else {
                cancelActivityReminderAlarm(reminder)
                activityReminders[index] = reminder.copy(
                    dateTime = formatReminderDateTime(selected),
                    enabled = true
                )
                saveLocalData()
                rescheduleNotificationAlarms()
                if (returnToDemandes) showDemandesPage(false) else showActivityRemindersPage(false)
                showTransientMessage("Rappel réactivé", "تمت إعادة تفعيل التذكير", success = true)
            }
        }
    }

    private fun cancelActivityReminderAlarm(reminder: ActivityReminder) {
        cancelNotificationAlarm("activity-reminder:${reminder.id}")
        cancelLegacyNotificationAlarm(reminder.text.hashCode())
    }

    private fun showUpdateDialog(record: CaseRecord, editIndex: Int? = null) {
        val date = java.util.Calendar.getInstance()
        showCourtDatePicker(date) { year, month, day ->
            val dateText = "%02d/%02d/%04d".format(day, month + 1, year)
            val status = editIndex?.let { caseUpdates[caseKey(record)].orEmpty().getOrNull(it)?.status } ?: languageText("Maintenue", "مؤجلة")
            val reasons = caseUpdateReasonChoices.toTypedArray()
            val localizedReasons = if (currentLanguage() == LANG_FR) arrayOf("Constitution", "Réponse de la partie adverse", "Notre réponse", "Joindre la citation", "Joindre le dossier", "Plaidoirie", "Rapport", "Délibération", "Opposition", "Retrait de constitution", "Même motif", "Autre raison") else reasons
            showTheme2Dialog(PopupDialogBuilder(this).setTitle(languageText("Pourquoi ?", "لماذا ؟")).setItems(localizedReasons) { _, reasonIndex ->
                fun saveReason(reason: String) {
                    val list = caseUpdates.getOrPut(caseKey(record)) { mutableListOf() }
                    val update = CaseUpdate(dateText, status, reason)
                    if (editIndex == null) list.add(update) else list[editIndex] = update
                    val recordIndex = caseRecords.indexOfFirst { caseKey(it) == caseKey(record) }
                    if (recordIndex >= 0 && !caseRecords[recordIndex].disposed) {
                        val currentDate = ScheduleInfoMatcher.currentHearingDate(
                            caseRecords[recordIndex].hearingDate,
                            list.filterNot(::isDeliberationUpdate).map { it.date }
                        )
                        if (currentDate != null) {
                            caseRecords[recordIndex] = caseRecords[recordIndex].copy(hearingDate = currentDate)
                        }
                    }
                    saveLocalData()
                    rescheduleNotificationAlarms()
                    showCaseDetails(caseRecords.getOrElse(recordIndex) { record })
                    showTransientMessage("Procédure enregistrée", "تم حفظ الإجراء", success = true)
                }
                if (reasonIndex == reasons.lastIndex) {
                    val customReason = styleInput(EditText(this).apply { hint = languageText("Raison", "السبب"); minLines = 2; gravity = Gravity.TOP })
                    val customDialog = PopupDialogBuilder(this).setTitle(languageText("Autre raison", "لسبب آخر"))
                        .setView(customReason)
                        .setNegativeButton(languageText("Annuler", "إلغاء"), null)
                        .setPositiveButton(languageText("Enregistrer", "حفظ"), null)
                        .create()
                    customDialog.setOnShowListener {
                        styleTheme2Dialog(customDialog)
                        customDialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                            val reason = customReason.text.toString().trim()
                            if (reason.isBlank()) {
                                showTransientMessage("Veuillez saisir une raison.", "يرجى إدخال سبب التأجيل.", success = false)
                            } else {
                                saveReason(reason)
                                customDialog.dismiss()
                            }
                        }
                    }
                    customDialog.show()
                } else saveReason(localizedReasons[reasonIndex])
            }.setNegativeButton(languageText("Annuler", "إلغاء"), null).create())
        }
    }

    private fun showMenu(root: FrameLayout) {
        closeActiveDrawer?.invoke()
        val scrim = View(this).apply {
            setBackgroundColor(Color.argb(100, 0, 0, 0))
        }
        val drawer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(28), dp(18), dp(12))
            background = themeAsset("side_menu") ?: roundedSurface(menuGreen)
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
            addView(profileAvatar(gender, 70), LinearLayout.LayoutParams(dp(70), dp(70)))
            addView(label("$firstName $lastName".trim().ifBlank { "Maktabi" }, 17, ink, true).apply { gravity = Gravity.CENTER }, marginParams(0, 6, 0, 0))
            addView(label(email, 13, muted, false).apply { gravity = Gravity.CENTER }, marginParams(0, 3, 0, 10))
        }, LinearLayout.LayoutParams(-1, -2))
        drawer.addView(menuDivider())
        val menuItemsContent = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        val menuScroll = ScrollView(this).apply {
            isFillViewport = false
            clipToPadding = false
            addView(menuItemsContent)
        }
        drawer.addView(menuScroll, LinearLayout.LayoutParams(-1, 0, 1f))
        if (!hasFullAccess) {
            menuItemsContent.addView(drawerItem(
                languageText("Code d'activation", "رموز التفعيل"),
                currentPage == "activation"
            ) {
                closeDrawer()
                root.postDelayed({ showActivationPage() }, 220)
            })
        }
        val menuItems = listOf(
            languageText("Home", "الرئيسية"),
            languageText("Dossiers", "ملفات"),
            languageText("Clients", "زبائن"),
            languageText("Archives", "أرشيف"),
            languageText("Plaintes", "شكاوى"),
            languageText("Emploi De Temp", "استعمال الزمن"),
            languageText("Lois", "قوانين"),
            languageText("Paramètres", "إعدادات"),
            languageText("A propos", "حول التطبيق")
        )
        if (isActivationAdmin()) {
            menuItemsContent.addView(drawerItem(
                languageText("Codes d'activation", "رموز التفعيل"),
                currentPage == "activation_codes"
            ) {
                closeDrawer()
                root.postDelayed({ showActivationCodesPage() }, 220)
            })
        }
        menuItems.forEachIndexed { index, item ->
            val selectedPage = when (index) {
                0 -> "dashboard"
                1 -> "dossiers"
                2 -> "clients"
                3 -> "archive"
                4 -> "plaintes"
                5 -> "updates"
                6 -> "laws"
                else -> ""
            }
            menuItemsContent.addView(drawerItem(menuItems[index], currentPage == selectedPage) {
                closeDrawer()
                if (!hasFullAccess && index !in setOf(0, 7)) {
                    root.postDelayed({ showActivationRequiredDialog() }, 220)
                    return@drawerItem
                }
                root.postDelayed({
                    when (index) {
                        0 -> showDashboard()
                        1 -> openDossiersPage()
                        2 -> showClientsPage()
                        3 -> showDossiersPage(true)
                        4 -> showPlaintesPage()
                        5 -> showUpdatesPage()
                        6 -> showLawsPage()
                        7 -> showSettingsDialog()
                        8 -> showAboutDialog()
                    }
                }, 220)
            })
        }
        menuItemsContent.addView(drawerItem(languageText("Fermer Session", "خروج"), false) {
            closeDrawer()
            root.postDelayed({
                stopFirestoreAccountSync()
                firebaseAuth.signOut()
                hasFullAccess = false
                authAccount.edit().remove("password").apply()
                clearNotificationSchedules()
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

    private fun showAboutDialog(addToHistory: Boolean = true) {
        if (addToHistory && currentPage != "about") pageHistory.add(currentPage)
        currentPage = "about"
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(28), dp(28), dp(28), dp(28))
            setBackgroundColor(Color.TRANSPARENT)
            addView(ImageView(this@MainActivity).apply { setImageResource(R.drawable.maktabi_logo); scaleType = ImageView.ScaleType.CENTER_INSIDE; translationY = dp(-25).toFloat()  }, LinearLayout.LayoutParams(dp(130), dp(84)))
            addView(label("Maktabi", 30, Color.WHITE, true).apply { gravity = Gravity.CENTER; translationY = dp(-10).toFloat()  }, marginParams(0, 0, 0, 16))
            addView(label(languageText("Une application professionnelle et élégante, pensée pour garder votre cabinet dans votre poche, où que vous soyez. Gérez vos clients, dossiers, audiences, tâches et échéances depuis une seule plateforme, simplement et efficacement. Gagnez du temps, restez organisé et ne manquez plus aucune échéance importante.", "تطبيق احترافي وأنيق يضع مكتبك في جيبك، لتبقى على اطلاع دائم بملفاتك أينما كنت. تطبيق لإدارة القضايا، الدعاوى، الجلسات، المهام والمواعيد القانونية من منصة واحدة بكل سهولة وفعالية. وفّر وقتك، نظّم ملفاتك، ولا تفوّت أي أجل قانوني مهم."), 22, Color.WHITE, false).apply { gravity = Gravity.CENTER }, marginParams(0, 0, 0, 20))
            addView(View(this@MainActivity).apply { layoutParams = LinearLayout.LayoutParams(-1, dp(1)).apply { setMargins(0, 0, 0, dp(16)) }; setBackgroundColor(muted) })
            val ownerNotice = languageText("© Mekki Mohamed — Tous droits réservés", "© Mekki Mohamed — جميع الحقوق محفوظة")
            val ownerNameStart = ownerNotice.indexOf("Mekki Mohamed")
            val ownerNoticeText = SpannableStringBuilder(ownerNotice).apply {
                setSpan(
                    URLSpan("https://www.facebook.com/salkom.finelli"),
                    ownerNameStart,
                    ownerNameStart + "Mekki Mohamed".length,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                )
            }
            addView(label(ownerNotice, 16, Color.WHITE, true).apply {
                text = ownerNoticeText
                movementMethod = LinkMovementMethod.getInstance()
                linksClickable = true
                highlightColor = Color.TRANSPARENT
                setLinkTextColor(gold)
                gravity = Gravity.CENTER
            }, marginParams(0, 0, 0, 6))
            addView(label(languageText("Avocat agréé par le barreau de Tiaret", "محام معتمد لدى منظمة المحامين ناحية تيارت"), 14, Color.WHITE, false).apply { gravity = Gravity.CENTER }, marginParams(0, 0, 0, 20))
            addView(LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
                addView(
                    label(languageText("Version : ${AppInfo.versionName}", "النسخة : ${AppInfo.versionName}"), 14, Color.WHITE, false)
                        .apply { gravity = Gravity.CENTER },
                    LinearLayout.LayoutParams(-2, -1)
                )
            }, LinearLayout.LayoutParams(-1, dp(46)))
        }
        setContentView(pageWithHeader(ScrollView(this).apply { isFillViewport = true; addView(content, FrameLayout.LayoutParams(-1, -1)) }))
    }

    private fun showPlaintesPage() {
        if (currentPage != "plaintes") pageHistory.add(currentPage)
        currentPage = "plaintes"
        val content = pageContent("Plaintes", "شكاوى")
        content.addView(
            actionButton(languageText("+ Nouvelle plainte", "+ شكوى جديدة")) {
                showAddComplaintDialog()
            },
            marginParams(0, 0, 0, 10)
        )
        val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        if (complaintRecords.isEmpty()) list.addView(bilingualLabel("Aucune plainte", "لا توجد شكاوى", 18, muted, false))
        complaintRecords.forEach { complaint ->
            list.addView(LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(16), dp(14), dp(16), dp(14))
                applyCardBackground(
                    if (complaint.status == "En cours") "current_complaint" else "archive_complaint",
                    Color.WHITE
                )
                elevation = dp(2).toFloat()
                addView(label("${complaint.number}/${complaint.year.trim().takeLast(2)}", 19, ink, true).apply { gravity = Gravity.CENTER })
                addView(label(
                    complaintFilingDate(complaint)
                        ?: languageText("No filing date", "بدون تاريخ إيداع"),
                    15,
                    gold,
                    true
                ).apply { gravity = Gravity.CENTER }, marginParams(0, 6, 0, 4))
                addView(label(complaint.title.ifBlank { "Plainte ${complaint.number}/${complaint.year.takeLast(2)}" }, 20, ink, true).apply { gravity = Gravity.CENTER })
                addView(label(complaint.client, 16, muted, false).apply { gravity = Gravity.CENTER }, marginParams(0, 4, 0, 0))
                addView(label(displayComplaintStatus(complaint.status), 14, if (complaint.status == "En cours") green else muted, true).apply { gravity = Gravity.CENTER }, marginParams(0, 4, 0, 0))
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
            setBackgroundColor(Color.TRANSPARENT)
        }
        val isClosed = isComplaintClosed(complaint)
        if (isClosed) {
            root.addView(Button(this).apply {
                text = languageText("Restaurer", "استرجاع الشكوى")
                textSize = 16f
                isAllCaps = false
                setTextColor(ink)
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
                text = languageText("Supprimer", "حذف")
                textSize = 16f
                isAllCaps = false
                setTextColor(ink)
                background = exactThemeAsset("button_delete_plainte_page") ?: roundedSurface(Color.rgb(183, 55, 55))
                elevation = dp(2).toFloat()
                setOnClickListener {
                    complaintRecords.removeAll { it.number == complaint.number && it.year == complaint.year }
                    payments.removeAll { it.isComplaint && it.caseNumber == complaint.number && it.caseYear == complaint.year }
                    complaintUpdates.remove(complaintKey(complaint))
                    saveLocalData()
                    saveComplaints()
                    showPlaintesPage()
                }
            }, LinearLayout.LayoutParams(-1, dp(58)).apply { setMargins(dp(20), dp(0), dp(20), dp(12)) })
        }
        if (!isClosed) {
            root.addView(Button(this).apply {
                text = languageText("Modifier", "تعديل")
                textSize = 16f
                isAllCaps = false
                setTextColor(ink)
                background = roundedSurface(bottomGreen)
                elevation = dp(2).toFloat()
                setOnClickListener { showEditComplaintDialog(complaint) }
            }.apply { tabActionStyle() }, LinearLayout.LayoutParams(-1, dp(66)).apply { setMargins(dp(20), dp(12), dp(20), dp(8)) })
        }
        val tabContainer = TabSwipeLayout(this)
        val panel = FrameLayout(this)
        val tabNames = listOf(languageText("Infos", "معلومات") to "", languageText("Mise A Jour", "التحديثات") to "", languageText("Notes", "ملاحظات") to "")
        var selectedTab = selectedComplaintTab
        lateinit var tabButtons: List<Button>
        val tabActions = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val updateButton = actionButton(languageText("Mettre à jour", "تحديث")) { showComplaintUpdateDialog(complaint) }.apply { tabActionStyle() }
        fun refreshComplaintActions() {
            tabActions.removeAllViews()
            if (selectedTab == 1 && !isClosed) {
                tabActions.addView(updateButton, LinearLayout.LayoutParams(-1, dp(58)))
            }
        }
        tabButtons = tabNames.mapIndexed { index, name ->
            val btn = Button(this).apply {
                text = name.first
                textSize = 12f
                isAllCaps = false
                tabButtonStyle(index == selectedTab)
                elevation = dp(2).toFloat()
                setOnClickListener {
                    selectedTab = index
                    selectedComplaintTab = index
                    tabButtons.forEachIndexed { buttonIndex, tabButton -> tabButton.tabButtonStyle(buttonIndex == selectedTab) }
                    refreshComplaintActions()
                    refreshComplaintTabs(panel, complaint, selectedTab)
                }
            }
            btn
        }
        tabButtons.forEachIndexed { index, btn -> tabContainer.addView(btn, if (index == 0) LinearLayout.LayoutParams(0, dp(54), 1f) else marginWeightParams(8, 1f).apply { height = dp(54) }) }
        tabContainer.selectedIndex = selectedTab
        tabContainer.setOnSwipeListener { target ->
            selectedTab = target
            selectedComplaintTab = target
            tabButtons.forEachIndexed { index, button -> button.tabButtonStyle(index == selectedTab) }
            refreshComplaintActions()
            refreshComplaintTabs(panel, complaint, target)
        }
        root.addView(tabContainer, LinearLayout.LayoutParams(-1, dp(54)).apply { setMargins(dp(20), 0, dp(20), dp(8)) })
        root.addView(panel, LinearLayout.LayoutParams(-1, 0, 1f))
        refreshComplaintTabs(panel, complaint, selectedTab)
        root.addView(tabActions, LinearLayout.LayoutParams(-1, -2).apply { setMargins(dp(20), dp(12), dp(20), dp(8)) })
        refreshComplaintActions()
        if (!isClosed) {
            root.addView(actionButton(languageText("Clôturer la plainte", "غلق الشكوى")) { confirmArchiveComplaint(complaint) }, LinearLayout.LayoutParams(-1, dp(58)).apply { setMargins(dp(20), dp(8), dp(20), dp(8)) })
        }
        root.addView(deleteComplaintButton(complaint), LinearLayout.LayoutParams(-1, dp(58)).apply { setMargins(dp(20), if (isClosed) dp(8) else 0, dp(20), dp(24)) })
        setContentView(root)
    }

    private fun deleteComplaintButton(complaint: ComplaintRecord): View = Button(this).apply {
        text = languageText("Supprimer", "حذف")
        textSize = 15f
        isAllCaps = false
        setTextColor(ink)
        background = exactThemeAsset("button_delete_plainte_page") ?: roundedSurface(Color.rgb(183, 55, 55))
        elevation = dp(2).toFloat()
        setOnClickListener { confirmDeleteComplaint(complaint) }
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
                complaintClients(complaint).forEach { client ->
                    content.addView(clientDetailsButton(client), marginParams(0, 4, 0, 4))
                }
                content.addView(bilingualLabel("Partie(s) adverse(s)", "الأطراف الخصمة", 16, ink, true))
                content.addView(label(displayComplaintAdverse(complaint.adverse), 17, ink, false).apply { gravity = Gravity.CENTER }, marginParams(0, 4, 0, 12))
                content.addView(bilingualLabel("Titre", "العنوان", 16, ink, true))
                content.addView(label(complaint.title, 18, ink, false).apply { gravity = Gravity.CENTER }, marginParams(0, 4, 0, 12))
                content.addView(bilingualLabel("Date de dépôt", "تاريخ الإيداع", 16, ink, true))
                content.addView(label(
                    complaintFilingDate(complaint)
                        ?: languageText("No filing date", "بدون تاريخ إيداع"),
                    16,
                    muted,
                    false
                ).apply { gravity = Gravity.CENTER }, marginParams(0, 4, 0, 12))
                content.addView(bilingualLabel("Statut", "الحالة", 16, ink, true))
                val latestUpdate = complaintUpdates[complaintKey(complaint)].orEmpty().lastOrNull()
                content.addView(label(displayComplaintProcedureStatus(latestUpdate?.status ?: complaint.status), 18, if (!isComplaintClosed(complaint)) green else muted, true).apply { gravity = Gravity.CENTER }, marginParams(0, 4, 0, 4))
                latestUpdate?.let { update ->
                    content.addView(label(update.date, 14, muted, false).apply { gravity = Gravity.CENTER }, marginParams(0, 0, 0, 2))
                    if (update.reason.isNotBlank()) {
                        content.addView(label(update.reason, 15, ink, false).apply { gravity = Gravity.CENTER }, marginParams(0, 0, 0, 12))
                    }
                }
                content.addView(bilingualLabel("Paiements de la plainte", "دفعات الشكوى", 17, green, true), marginParams(0, 12, 0, 6))
                content.addView(actionButton(languageText("Ajouter un paiement", "إضافة دفعة")) {
                    showAddPaymentDialog(initialClient = complaintClients(complaint).firstOrNull(), initialComplaint = complaint) { showComplaintDetails(complaint) }
                }, marginParams(0, 0, 0, 8))
                val complaintPayments = payments.mapIndexedNotNull { paymentIndex, payment ->
                    if (payment.isComplaint && payment.caseNumber == complaint.number && payment.caseYear == complaint.year && payment.client in complaintClients(complaint)) paymentIndex to payment else null
                }
                if (complaintPayments.isEmpty()) {
                    content.addView(bilingualLabel("Aucun paiement enregistré", "لا توجد دفعات مسجلة", 15, muted, false))
                } else complaintPayments.forEach { (paymentIndex, payment) ->
                    val paidTotal = payment.paidAmounts.sum()
                    val remaining = (payment.amount - paidTotal).coerceAtLeast(0)
                    content.addView(LinearLayout(this).apply {
                        orientation = LinearLayout.VERTICAL
                        setPadding(dp(12), dp(10), dp(12), dp(10))
                        background = exactThemeAsset("card_payments_payment") ?: roundedSurface(inputGreen)
                        addView(label(displayClientName(payment.client), 16, ink, true).apply { gravity = Gravity.CENTER })
                        addView(label("${languageText("Montant", "المبلغ")}: ${payment.amount} ${languageText("DA", "دج")}${paymentDateSuffix(payment)}", 16, ink, false).apply { gravity = Gravity.CENTER }, marginParams(0, 4, 0, 0))
                        addView(label("${languageText("Payé", "مدفوع")}: $paidTotal ${languageText("DA", "دج")}    ${languageText("Reste", "الباقي")}: $remaining ${languageText("DA", "دج")}", 15, muted, false).apply { gravity = Gravity.CENTER }, marginParams(0, 4, 0, 0))
                        if (payment.dateForPaid && payment.paidAmounts.isNotEmpty()) {
                            addView(label(paidInstallmentLines(payment), 13, muted, false).apply { gravity = Gravity.CENTER }, marginParams(0, 4, 0, 0))
                        }
                        addView(actionButton(languageText("Modifier", "تعديل")) { showEditPaymentDialog(paymentIndex) { showComplaintDetails(complaint) } }, marginParams(0, 6, 0, 0))
                    }, marginParams(0, 0, 0, 8))
                }
            }
            1 -> {
                val updates = complaintUpdates[complaintKey(complaint)].orEmpty()
                if (updates.isEmpty()) content.addView(bilingualLabel("Aucune mise a jour", "لا توجد تحديثات", 16, muted, false))
                updates.forEachIndexed { updateIndex, update ->
                    content.addView(LinearLayout(this).apply {
                        orientation = LinearLayout.VERTICAL
                        setPadding(dp(12), dp(10), dp(12), dp(10))
                        background = roundedSurface(popupGreen)
                        addView(label(displayComplaintProcedureStatus(update.status), 17, ink, true).apply { gravity = Gravity.CENTER })
                        addView(label(update.date, 14, muted, false).apply { gravity = Gravity.CENTER }, marginParams(0, 4, 0, 0))
                        addView(label(update.reason, 14, muted, false).apply { gravity = Gravity.CENTER }, marginParams(0, 2, 0, 0))
                        setOnClickListener { showComplaintUpdateActions(complaint, updateIndex) }
                    }, marginParams(0, 0, 0, 8))
                }
            }
            2 -> {
                content.addView(bilingualLabel("Notes", "ملاحظات", 16, ink, true))
                val notes = EditText(this).apply {
                    setText(complaint.notes)
                    hint = languageText("Ajouter une note", "إضافة ملاحظة")
                    minLines = 4
                    gravity = Gravity.TOP
                    tag = "theme_asset:card_note"
                    addTextChangedListener(object : TextWatcher {
                        override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
                        override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                            val index = complaintRecords.indexOfFirst { complaintKey(it) == complaintKey(complaint) }
                            if (index >= 0) {
                                complaintRecords[index] = complaintRecords[index].copy(notes = s?.toString().orEmpty())
                                saveComplaints()
                            }
                        }
                        override fun afterTextChanged(s: Editable?) = Unit
                    })
                }
                content.addView(styleInput(notes), LinearLayout.LayoutParams(-1, dp(160)))
                content.addView(actionButton(languageText("Ajouter un fichier", "إضافة ملف")) {
                    startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).apply { type = "*/*"; addCategory(Intent.CATEGORY_OPENABLE) }, 803)
                }.apply { tabActionStyle() }, marginParams(0, 12, 0, 0))
            }
        }
        container.addView(ScrollView(this).apply { addView(content) })
    }

    private fun confirmDeleteComplaint(complaint: ComplaintRecord) {
        PopupDialogBuilder(this)
            .setTitle(languageText("Supprimer cette plainte ?", "حذف هذه الشكوى؟"))
            .setNegativeButton(languageText("Annuler", "إلغاء"), null)
            .setPositiveButton(languageText("Supprimer", "حذف")) { _, _ ->
                complaintRecords.removeAll { it.number == complaint.number && it.year == complaint.year }
                payments.removeAll { it.isComplaint && it.caseNumber == complaint.number && it.caseYear == complaint.year }
                complaintUpdates.remove(complaintKey(complaint))
                saveLocalData()
                saveComplaints()
                showPlaintesPage()
            }.show()
    }

    private fun showComplaintReminder(complaint: ComplaintRecord) {
        val selectedTime = Calendar.getInstance().apply { add(Calendar.MINUTE, 1) }
        val dateTime = TextView(this).apply {
            text = formatReminderDateTime(selectedTime)
            gravity = Gravity.CENTER
            textSize = 17f
            setTextColor(ink)
            setPadding(0, dp(12), 0, dp(12))
        }
        dateTime.setOnClickListener {
            showReminderDateTimePicker(dateTime.text.toString()) { selected ->
                selectedTime.time = selected.time
                dateTime.text = formatReminderDateTime(selected)
            }
        }
        val form = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), 0)
            addView(actionButton(languageText("Date et heure", "التاريخ والوقت")) {
                dateTime.performClick()
            })
            addView(dateTime, marginParams(0, 4, 0, 0))
        }
        val dialog = PopupDialogBuilder(this).setTitle(languageText("Rappel de plainte", "تذكير الشكوى")).setView(form)
            .setNegativeButton(languageText("Annuler", "إلغاء"), null)
            .setPositiveButton(languageText("Enregistrer", "حفظ"), null)
            .create()
        dialog.setOnShowListener {
            styleTheme2Dialog(dialog)
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val reminderTime = parseDateSafely(dateTime.text.toString(), "dd/MM/yyyy · HH:mm")?.time
                if (reminderTime == null || reminderTime <= System.currentTimeMillis()) {
                    toast(languageText("Choisissez une date et une heure futures", "اختر تاريخا ووقتا في المستقبل"))
                    return@setOnClickListener
                }
                activityReminders.add(ActivityReminder(
                    languageText("Plainte: ${complaint.title}", "شكوى: ${complaint.title}"),
                    dateTime.text.toString()
                ))
                saveLocalData()
                rescheduleNotificationAlarms()
                dialog.dismiss()
                showTransientMessage("Rappel enregistré", "تم حفظ التذكير", success = true)
            }
        }
        dialog.show()
    }

    private fun showComplaintUpdateActions(complaint: ComplaintRecord, index: Int) {
        val options = arrayOf(languageText("Modifier", "تعديل"), languageText("Supprimer", "حذف"))
        showTheme2Dialog(PopupDialogBuilder(this).setTitle(languageText("Mise à jour", "التحديث")).setItems(options) { _, selected ->
            if (selected == 0) showComplaintUpdateDialog(complaint, index) else {
                PopupDialogBuilder(this)
                    .setTitle(languageText("Supprimer cette mise à jour ?", "حذف هذا التحديث؟"))
                    .setNegativeButton(languageText("Annuler", "إلغاء"), null)
                    .setPositiveButton(languageText("Supprimer", "حذف")) { _, _ ->
                        complaintUpdates[complaintKey(complaint)]?.removeAt(index)
                        saveComplaints()
                        showComplaintDetails(complaint)
                    }
                    .show()
            }
        }.setNegativeButton(languageText("Annuler", "إلغاء"), null).create())
    }

    private fun showComplaintUpdateDialog(complaint: ComplaintRecord, editIndex: Int? = null) {
        val calendar = Calendar.getInstance()
        val existing = editIndex?.let { complaintUpdates[complaintKey(complaint)].orEmpty().getOrNull(it) }
        existing?.date?.let { savedDate ->
            runCatching { calendar.time = SimpleDateFormat("dd/MM/yyyy", Locale.US).parse(savedDate) ?: calendar.time }
        }
        val statuses = listOf(
            "إيداع" to "Dépôt",
            "في الدراسة" to "À l'étude",
            "أرسلت للشرطة" to "Transmise à la police",
            "أرسلت للدرك" to "Transmise à la gendarmerie",
            "أحيلت للتحقيق" to "Transmise pour enquête",
            "أحيلت إلى قاضي التحقيق" to "Transmise au juge d'instruction",
            "للوساطة" to "Médiation",
            "حفظ" to "Classée",
            "إحالة إلى محكمة الجنح" to "Renvoi au tribunal correctionnel",
            "لسبب آخر" to "Autre motif"
        )
        val selectedStatusLabels = statuses.map { (arabic, french) ->
            if (currentLanguage() == LANG_FR) french else arabic
        }.toTypedArray()

        fun saveUpdate(status: String, date: String, reason: String, referredNumber: String = "", referredYear: String = "") {
            val list = complaintUpdates.getOrPut(complaintKey(complaint)) { mutableListOf() }
            val update = CaseUpdate(date, status, reason)
            if (editIndex == null) list.add(update) else list[editIndex] = update

            var updatedComplaint = complaint.copy(
                status = if (status == "حفظ") "Archivé" else "En cours",
                date = date.takeIf(ComplaintDeadlineRules::isFilingStatus) ?: complaint.date
            )
            if (status == "إحالة إلى محكمة الجنح") {
                updatedComplaint = updatedComplaint.copy(
                    referredCaseNumber = referredNumber,
                    referredCaseYear = referredYear
                )
                addComplaintReferralToAudiences(updatedComplaint, referredNumber, referredYear, date)
            }
            val complaintIndex = complaintRecords.indexOfFirst { complaintKey(it) == complaintKey(complaint) }
            if (complaintIndex >= 0) complaintRecords[complaintIndex] = updatedComplaint

            selectedComplaintTab = 1
            saveLocalData()
            showComplaintDetails(updatedComplaint)
            showTransientMessage("Procédure enregistrée", "تم حفظ الإجراء", success = true)
        }

        fun showDatePicker(initialDate: String, onSelected: (String) -> Unit) {
            val selectedCalendar = Calendar.getInstance()
            runCatching {
                selectedCalendar.time = SimpleDateFormat("dd/MM/yyyy", Locale.US)
                    .apply { isLenient = false }.parse(initialDate) ?: selectedCalendar.time
            }
            showCourtDatePicker(selectedCalendar) { year, month, day ->
                onSelected("%02d/%02d/%04d".format(Locale.US, day, month + 1, year))
            }
        }

        fun dateField(initialDate: String): TextView = label(
            initialDate.ifBlank { languageText("Choisir la date", "اختر التاريخ") },
            16, ink, false
        ).apply {
            gravity = Gravity.CENTER
            setPadding(dp(12), dp(12), dp(12), dp(12))
            background = roundedSurface(inputGreen)
            tag = initialDate
            setOnClickListener {
                showDatePicker(tag as? String ?: "") { selectedDate ->
                    tag = selectedDate
                    text = selectedDate
                }
            }
        }

        fun handleStatusSelection(status: String) {
            when (status) {
                        "لسبب آخر" -> {
                            val detailInput = styleInput(EditText(this).apply {
                                hint = languageText("Autre statut ou détail", "أدخل الإجراء الآخر")
                                minLines = 2
                                gravity = Gravity.TOP
                                setText(if (existing != null && existing.status !in statuses.map { it.first }) existing.status else "")
                            })
                            val dateInput = dateField(existing?.takeIf { it.status !in statuses.map { option -> option.first } }?.date.orEmpty())
                            val form = LinearLayout(this).apply {
                                orientation = LinearLayout.VERTICAL
                                setPadding(dp(20), dp(8), dp(20), 0)
                                addView(detailInput, marginParams(0, 0, 0, 8))
                                addView(dateInput)
                            }
                            val dialog = PopupDialogBuilder(this)
                                .setTitle(languageText("Autre procédure", "لسبب آخر"))
                                .setView(form)
                                .setNegativeButton(languageText("Annuler", "إلغاء"), null)
                                .setPositiveButton(languageText("Enregistrer", "حفظ"), null)
                                .create()
                            dialog.setOnShowListener {
                                styleTheme2Dialog(dialog)
                                dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                                    val customStatus = detailInput.text.toString().trim()
                                    val date = (dateInput.tag as? String).orEmpty()
                                    if (customStatus.isBlank() || date.isBlank()) {
                                        toast(languageText("Saisissez le statut et choisissez une date", "أدخل الإجراء واختر التاريخ"))
                                        return@setOnClickListener
                                    }
                                    dialog.dismiss()
                                    saveUpdate(customStatus, date, "")
                                }
                            }
                            dialog.show()
                        }
                        "حفظ" -> {
                            val detailInput = styleInput(EditText(this).apply {
                                hint = languageText("Détails du classement", "تفاصيل الحفظ")
                                minLines = 2
                                gravity = Gravity.TOP
                                setText(if (existing?.status == status) existing.reason else "")
                            })
                            val dateInput = dateField(existing?.takeIf { it.status == status }?.date.orEmpty())
                            val form = LinearLayout(this).apply {
                                orientation = LinearLayout.VERTICAL
                                setPadding(dp(20), dp(8), dp(20), 0)
                                addView(detailInput, marginParams(0, 0, 0, 8))
                                addView(dateInput)
                            }
                            val dialog = PopupDialogBuilder(this)
                                .setTitle(languageText("Classer la plainte", "حفظ الشكوى"))
                                .setView(form)
                                .setNegativeButton(languageText("Annuler", "إلغاء"), null)
                                .setPositiveButton(languageText("Enregistrer", "حفظ"), null)
                                .create()
                            dialog.setOnShowListener {
                                styleTheme2Dialog(dialog)
                                dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                                    val detail = detailInput.text.toString().trim()
                                    val date = (dateInput.tag as? String).orEmpty()
                                    if (detail.isBlank() || date.isBlank()) {
                                        toast(languageText("Saisissez les détails et choisissez une date", "أدخل التفاصيل واختر التاريخ"))
                                        return@setOnClickListener
                                    }
                                    dialog.dismiss()
                                    saveUpdate(status, date, detail)
                                }
                            }
                            dialog.show()
                        }
                        "إحالة إلى محكمة الجنح" -> {
                            val caseNumber = styleInput(EditText(this).apply {
                                hint = languageText("Numéro de l'affaire", "رقم القضية")
                                inputType = InputType.TYPE_CLASS_TEXT
                                setText(if (existing?.status == status) complaint.referredCaseNumber else "")
                                gravity = Gravity.CENTER
                            })
                            val caseYear = styleInput(EditText(this).apply {
                                hint = languageText("Année de l'affaire", "سنة القضية")
                                inputType = InputType.TYPE_CLASS_NUMBER
                                setText(if (existing?.status == status) complaint.referredCaseYear else complaint.year)
                                gravity = Gravity.CENTER
                            })
                            val dateInput = dateField(existing?.takeIf { it.status == status }?.date.orEmpty())
                            val form = LinearLayout(this).apply {
                                orientation = LinearLayout.VERTICAL
                                setPadding(dp(20), dp(8), dp(20), 0)
                                addView(caseNumber, marginParams(0, 0, 0, 8))
                                addView(caseYear, marginParams(0, 0, 0, 8))
                                addView(dateInput)
                            }
                            val dialog = PopupDialogBuilder(this)
                                .setTitle(languageText("Renvoi au tribunal correctionnel", "إحالة إلى محكمة الجنح"))
                                .setView(form)
                                .setNegativeButton(languageText("Annuler", "إلغاء"), null)
                                .setPositiveButton(languageText("Enregistrer", "حفظ"), null)
                                .create()
                            dialog.setOnShowListener {
                                styleTheme2Dialog(dialog)
                                dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                                    val number = caseNumber.text.toString().trim()
                                    val year = caseYear.text.toString().trim()
                                    val date = (dateInput.tag as? String).orEmpty()
                                    if (number.isBlank() || year.isBlank() || date.isBlank()) {
                                        toast(languageText("Saisissez le numéro, l'année et la date", "أدخل رقم القضية وسنتها وتاريخ الجلسة"))
                                        return@setOnClickListener
                                    }
                                    dialog.dismiss()
                                    saveUpdate(status, date, "", number, year)
                                }
                            }
                            dialog.show()
                        }
                        else -> showDatePicker(existing?.takeIf { it.status == status }?.date.orEmpty()) { date ->
                            saveUpdate(status, date, "")
                        }
            }
        }

        lateinit var statusDialog: AlertDialog
        val options = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(4), dp(16), dp(4))
            statuses.forEachIndexed { index, (status, _) ->
                addView(label(selectedStatusLabels[index], 16, ink, false).apply {
                    gravity = Gravity.CENTER
                    minHeight = dp(48)
                    setPadding(dp(10), dp(8), dp(10), dp(8))
                    setBackgroundColor(Color.TRANSPARENT)
                    isClickable = true
                    setOnClickListener {
                        statusDialog.dismiss()
                        handleStatusSelection(status)
                    }
                }, LinearLayout.LayoutParams(-1, -2))
            }
        }
        statusDialog = PopupDialogBuilder(this)
            .setTitle(languageText("Mise à jour de la plainte", "تحديث الشكوى"))
            .setView(ScrollView(this).apply {
                isFillViewport = true
                addView(options)
            })
            .setNegativeButton(languageText("Annuler", "إلغاء"), null)
            .create()
        showTheme2Dialog(statusDialog)
    }

    private fun addComplaintReferralToAudiences(
        complaint: ComplaintRecord,
        caseNumber: String,
        caseYear: String,
        hearingDate: String
    ) {
        val existingIndex = caseRecords.indexOfFirst { it.number == caseNumber && it.year == caseYear }
        val referredCase = if (existingIndex >= 0) {
            caseRecords[existingIndex].copy(
                title = complaint.title,
                client = complaint.client,
                phone = complaint.phone,
                adverse = complaint.adverse,
                jurisdiction = "Tribunal    محكمة",
                type = "Délits    جنح",
                disposed = false,
                hearingDate = hearingDate,
                birthday = complaint.clientBirthday,
                father = complaint.clientFather,
                mother = complaint.clientMother,
                wilaya = complaint.wilaya,
                daira = complaint.daira,
                commune = complaint.commune,
                articleText = complaint.articleText,
                clientPosition = complaint.clientPosition,
                adversePosition = complaint.adversePosition
            )
        } else {
            CaseRecord(
                number = caseNumber,
                year = caseYear,
                title = complaint.title,
                client = complaint.client,
                phone = complaint.phone,
                adverse = complaint.adverse,
                lawyer = account.getString("first", "").orEmpty(),
                jurisdiction = "Tribunal    محكمة",
                type = "Délits    جنح",
                hearingDate = hearingDate,
                birthday = complaint.clientBirthday,
                father = complaint.clientFather,
                mother = complaint.clientMother,
                wilaya = complaint.wilaya,
                daira = complaint.daira,
                commune = complaint.commune,
                articleText = complaint.articleText,
                clientPosition = complaint.clientPosition,
                adversePosition = complaint.adversePosition
            )
        }
        if (existingIndex >= 0) caseRecords[existingIndex] = referredCase else caseRecords.add(referredCase)
        val hearingUpdates = caseUpdates.getOrPut(caseKey(referredCase)) { mutableListOf() }
        val referralUpdate = CaseUpdate(hearingDate, "إحالة إلى محكمة الجنح", complaint.title)
        if (hearingUpdates.lastOrNull()?.status == referralUpdate.status &&
            hearingUpdates.lastOrNull()?.reason == referralUpdate.reason
        ) {
            hearingUpdates[hearingUpdates.lastIndex] = referralUpdate
        } else {
            hearingUpdates.add(referralUpdate)
        }
    }

    private fun confirmArchiveComplaint(complaint: ComplaintRecord) {
        val dialog = PopupDialogBuilder(this)
            .setTitle(languageText("Archiver cette plainte ?", "هل تريد غلق هذه الشكوى؟"))
            .setMessage(complaint.title.ifBlank { "Plainte ${complaint.number}" })
            .setNegativeButton(languageText("Non", "لا"), null)
            .setPositiveButton(languageText("Oui", "نعم")) { _, _ ->
                val index = complaintRecords.indexOfFirst { it.number == complaint.number && it.year == complaint.year }
                if (index >= 0) complaintRecords[index] = complaint.copy(status = "Archivé")
                saveComplaints()
                showPlaintesPage()
            }
            .create()
        dialog.setOnShowListener { dialog.window?.setBackgroundDrawable(roundedPopupSurface(popupGreen)) }
        dialog.show()
    }

    private fun showEditComplaintDialog(complaint: ComplaintRecord) {
        val numberInput = EditText(this).apply {
            setText(complaint.number)
            hint = languageText("N. Plainte", "رقم الشكوى")
            inputType = InputType.TYPE_CLASS_NUMBER
        }
        val yearInput = EditText(this).apply {
            setText(complaint.year)
            hint = languageText("Année", "السنة")
            inputType = InputType.TYPE_CLASS_NUMBER
        }
        val titleInput = styleInput(EditText(this).apply { setText(complaint.title); hint = languageText("Titre de la plainte", "عنوان الشكوى") })
        val dateInput = styleInput(EditText(this).apply {
            setText(complaintFilingDate(complaint).orEmpty())
            hint = languageText("Date de dépôt", "تاريخ الإيداع")
            isFocusable = false
            isClickable = true
            setOnClickListener {
                val calendar = Calendar.getInstance()
                runCatching { calendar.time = SimpleDateFormat("dd/MM/yyyy", Locale.US).parse(text.toString()) ?: return@runCatching }
                DatePickerDialog(this@MainActivity, { _, year, month, day ->
                    setText("%02d/%02d/%04d".format(day, month + 1, year))
                }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH)).apply {
                    setOnShowListener { styleTheme2Dialog(this) }
                }.show()
            }
        })
        val clientFirstInputs = mutableListOf<EditText>()
        val clientLastInputs = mutableListOf<EditText>()
        val clientPositions = mutableListOf<AutoCompleteTextView>()
        val clientPhones = mutableListOf<MutableList<EditText>>()
        val clientEmails = mutableListOf<EditText>()
        val clientDetails = mutableListOf<List<EditText>>()
        val clientsContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        fun addClientInput(
            initialName: String = "",
            initialPosition: String = "",
            initialPhones: List<String> = emptyList(),
            initialDetails: Triple<String, String, String> = Triple("", "", ""),
            initialEmail: String = ""
        ) {
            val nameParts = splitClientName(initialName)
            val first = styleInput(EditText(this).apply { setText(nameParts.first); hint = languageText("Prénom", "الاسم") })
            val last = styleInput(EditText(this).apply { setText(nameParts.second); hint = languageText("Nom", "اللقب") })
            val position = positionField(true)
            position.second.setText(displayChoice(initialPosition), false)
            val details = additionalClientDetailsSection(listOf(initialDetails.first, initialDetails.second, initialDetails.third))
            val email = styleInput(EditText(this).apply {
                setText(initialEmail)
                hint = languageText("Email", "بريد إلكتروني")
                inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
            })
            val phones = initialPhones.mapIndexed { index, value ->
                EditText(this).apply { setText(value); hint = languageText("Tel ${index + 1}", "هاتف ${index + 1}") }
            }.toMutableList()
            if (phones.isEmpty()) phones.add(EditText(this).apply { hint = languageText("Tel", "هاتف") })
            clientFirstInputs.add(first)
            clientLastInputs.add(last)
            clientPositions.add(position.second)
            clientPhones.add(phones)
            clientEmails.add(email)
            clientDetails.add(details.second)
            clientsContainer.addView(nameFieldsRow(first, last), marginParams(0, 7, 0, 0))
            clientsContainer.addView(position.first, marginParams(0, 7, 0, 0))
            clientsContainer.addView(details.first, marginParams(0, 4, 0, 0))
            phones.forEach { clientsContainer.addView(styleInput(it), marginParams(0, 7, 0, 0)) }
            clientsContainer.addView(email, marginParams(0, 7, 0, 0))
            clientsContainer.addView(Button(this@MainActivity).apply {
                text = languageText("+ Ajouter un numéro", "إضافة رقم")
                isAllCaps = false
                setTextColor(green)
                setBackgroundColor(Color.TRANSPARENT)
                setOnClickListener {
                    val extraPhone = EditText(this@MainActivity).apply {
                        hint = languageText("Tel ${phones.size + 1}", "هاتف ${phones.size + 1}")
                    }
                    phones.add(extraPhone)
                    clientsContainer.addView(styleInput(extraPhone), clientsContainer.indexOfChild(this), marginParams(0, 7, 0, 0))
                }
            }, marginParams(0, 4, 0, 0))
        }
        complaintClients(complaint).ifEmpty { listOf("") }.forEachIndexed { index, client ->
            val profile = clientProfileRecord(client)
            val profileRecord = profile?.first
            val profileIndex = profile?.second ?: -1
            val savedDetails = complaintClientDetails(complaint, index)
            val profileDetails = profileRecord?.let { caseClientDetails(it, profileIndex) } ?: Triple("", "", "")
            val details = Triple(
                savedDetails.first.ifBlank { profileDetails.first },
                savedDetails.second.ifBlank { profileDetails.second },
                savedDetails.third.ifBlank { profileDetails.third }
            )
            val phones = complaintClientPhone(complaint, index)
                .ifBlank { profileRecord?.let { caseClientPhones(it, profileIndex) }.orEmpty() }
                .split(" / ").filter { it.isNotBlank() }
            val email = complaintClientEmail(complaint, index)
                .ifBlank { profileRecord?.let { caseClientEmail(it, profileIndex) }.orEmpty() }
            addClientInput(
                client,
                complaint.clientPosition.split(" || ").getOrNull(index).orEmpty(),
                phones,
                details,
                email
            )
        }
        val addClientButton = Button(this).apply {
            text = languageText("+ Ajouter un client", "إضافة زبون")
            isAllCaps = false
            setTextColor(green)
            setBackgroundColor(Color.TRANSPARENT)
            setOnClickListener { addClientInput() }
        }

        val adverseFirstInputs = mutableListOf<EditText>()
        val adverseLastInputs = mutableListOf<EditText>()
        val adversePositions = mutableListOf<AutoCompleteTextView>()
        val adversePhones = mutableListOf<MutableList<EditText>>()
        val adverseDetails = mutableListOf<List<EditText>>()
        val adverseContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        fun addAdverseInput(
            initialName: String = "",
            initialPosition: String = "",
            initialPhones: List<String> = emptyList(),
            initialDetails: Triple<String, String, String> = Triple("", "", "")
        ) {
            val nameParts = splitClientName(initialName)
            val first = styleInput(EditText(this).apply { setText(nameParts.first); hint = languageText("Prénom adverse", "اسم الخصم") })
            val last = styleInput(EditText(this).apply { setText(nameParts.second); hint = languageText("Nom adverse", "لقب الخصم") })
            val position = positionField(true)
            position.second.setText(displayChoice(initialPosition), false)
            val details = additionalClientDetailsSection(listOf(initialDetails.first, initialDetails.second, initialDetails.third))
            val phones = initialPhones.mapIndexed { index, value ->
                EditText(this).apply { setText(value); hint = languageText("Tel adverse ${index + 1}", "هاتف الخصم ${index + 1}") }
            }.toMutableList()
            if (phones.isEmpty()) phones.add(EditText(this).apply { hint = languageText("Tel adverse", "هاتف الخصم") })
            adverseFirstInputs.add(first)
            adverseLastInputs.add(last)
            adversePositions.add(position.second)
            adversePhones.add(phones)
            adverseDetails.add(details.second)
            adverseContainer.addView(nameFieldsRow(first, last), marginParams(0, 7, 0, 0))
            adverseContainer.addView(position.first, marginParams(0, 7, 0, 0))
            adverseContainer.addView(details.first, marginParams(0, 4, 0, 0))
            phones.forEach { adverseContainer.addView(styleInput(it), marginParams(0, 7, 0, 0)) }
            adverseContainer.addView(Button(this@MainActivity).apply {
                text = languageText("+ Ajouter un numéro", "إضافة رقم")
                isAllCaps = false
                setTextColor(green)
                setBackgroundColor(Color.TRANSPARENT)
                setOnClickListener {
                    val extraPhone = EditText(this@MainActivity).apply {
                        hint = languageText("Tel adverse ${phones.size + 1}", "هاتف الخصم ${phones.size + 1}")
                    }
                    phones.add(extraPhone)
                    adverseContainer.addView(styleInput(extraPhone), adverseContainer.indexOfChild(this), marginParams(0, 7, 0, 0))
                }
            }, marginParams(0, 4, 0, 0))
        }
        fun storedPart(value: String, index: Int): String = value.split(" || ").getOrNull(index)?.trim().orEmpty()
        val savedAdverse = complaint.adverse.split(" || ").map { it.trim() }.filter { it.isNotBlank() }
        val adverseCount = maxOf(
            1,
            savedAdverse.size,
            complaint.adversePosition.split(" || ").size,
            complaint.adversePhone.split(" || ").size,
            complaint.adverseBirthday.split(" || ").size,
            complaint.adverseFather.split(" || ").size,
            complaint.adverseMother.split(" || ").size
        )
        repeat(adverseCount) { index ->
            val phoneValues = storedPart(complaint.adversePhone, index).split(" / ").filter { it.isNotBlank() }
            addAdverseInput(
                savedAdverse.getOrNull(index).orEmpty(),
                storedPart(complaint.adversePosition, index),
                phoneValues,
                Triple(
                    storedPart(complaint.adverseBirthday, index),
                    storedPart(complaint.adverseFather, index),
                    storedPart(complaint.adverseMother, index)
                )
            )
        }
        val addAdverseButton = Button(this).apply {
            text = languageText("+ Ajouter une partie", "إضافة طرف")
            isAllCaps = false
            setTextColor(green)
            setBackgroundColor(Color.TRANSPARENT)
            setOnClickListener { addAdverseInput() }
        }
        val articleInput = styleInput(EditText(this).apply {
            setText(complaint.articleText)
            hint = languageText("Article de loi", "نص المادة")
            minLines = 2
            gravity = Gravity.TOP
        })
        val jurisdictionOptions = listOf("Cour    مجلس", "Tribunal    محكمة")
        val jurisdictionField = dropdownField("Juridiction", "الجهة", jurisdictionOptions) { }
        (jurisdictionField as LinearLayout).getChildAt(1).let { it as AutoCompleteTextView }
            .setText(displayChoice(complaint.jurisdiction), false)
        val typeOptions = listOf(
            "Procureur de la République    وكيل الجمهورية",
            "Juge d'instruction    قاضي التحقيق",
            "Procureur général    النائب العام"
        )
        val typeField = dropdownField("Type", "النوع", typeOptions) { }
        (typeField as LinearLayout).getChildAt(1).let { it as AutoCompleteTextView }
            .setText(displayChoice(complaint.type), false)
        val wilayaField = dropdownField("Wilaya", "ولاية", algeriaWilayas) { }
        (wilayaField as LinearLayout).getChildAt(1).let { it as AutoCompleteTextView }
            .setText(displayChoice(complaint.wilaya), false)
        val dairaInput = styleInput(EditText(this).apply { setText(complaint.daira); hint = languageText("Daira", "دائرة") })
        val communeInput = styleInput(EditText(this).apply { setText(complaint.commune); hint = languageText("Commune", "بلدية") })
        val notesInput = styleInput(EditText(this).apply {
            setText(complaint.notes)
            hint = languageText("Notes", "ملاحظات")
            minLines = 3
            gravity = Gravity.TOP
        })
        val addUpdateButton = actionButton(languageText("Ajouter une mise à jour", "إضافة تحديث")) {}
        val form = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), 0)
            addView(LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.HORIZONTAL
                addView(labeledInput("N. Plainte", "رقم الشكوى", numberInput), LinearLayout.LayoutParams(0, -2, 1.35f))
                addView(labeledInput("Année", "السنة", yearInput), marginWeightParams(10, 0.8f))
            }, marginParams(0, 7, 0, 0))
            addView(bilingualLabel("Clients", "الزبائن", 14, ink, true), marginParams(0, 10, 0, 4))
            addView(clientsContainer)
            addView(addClientButton, marginParams(0, 4, 0, 0))
            addView(titleInput, marginParams(0, 7, 0, 0))
            addView(articleInput, marginParams(0, 7, 0, 0))
            addView(bilingualLabel("Partie adverse", "الخصم", 14, ink, true), marginParams(0, 10, 0, 4))
            addView(adverseContainer)
            addView(addAdverseButton, marginParams(0, 4, 0, 0))
            addView(jurisdictionField, marginParams(0, 7, 0, 0))
            addView(typeField, marginParams(0, 7, 0, 0))
            addView(wilayaField, marginParams(0, 7, 0, 0))
            addView(dairaInput, marginParams(0, 7, 0, 0))
            addView(communeInput, marginParams(0, 7, 0, 0))
            addView(dateInput, marginParams(0, 7, 0, 0))
            addView(notesInput, marginParams(0, 7, 0, 0))
            addView(addUpdateButton, marginParams(0, 12, 0, 0))
        }
        val cancelButton = wizardActionButton(languageText("Annuler", "إلغاء"))
        val saveButton = wizardActionButton(languageText("Enregistrer", "حفظ"))
        val dialog = PopupDialogBuilder(this)
            .setTitle(languageText("Modifier la plainte", "تعديل الشكوى"))
            .setView(wizardDialogContent(form, wizardActionRow(listOf(cancelButton, saveButton))))
            .create()

        fun saveEdits(): ComplaintRecord? {
            val index = complaintRecords.indexOfFirst { it.number == complaint.number && it.year == complaint.year }
            if (index < 0) return null
            val updatedNumber = numberInput.text.toString().trim()
            val updatedYear = yearInput.text.toString().trim()
            val activeClientIndexes = clientFirstInputs.indices.filter {
                "${clientFirstInputs[it].text} ${clientLastInputs[it].text}".trim().isNotBlank()
            }
            val adverseIndexes = adverseFirstInputs.indices.filter {
                "${adverseFirstInputs[it].text} ${adverseLastInputs[it].text}".trim().isNotBlank()
            }
            if (updatedNumber.isBlank() || updatedYear.isBlank() || titleInput.text.isBlank() || activeClientIndexes.isEmpty()) {
                toast(languageText("Numéro, année, titre et client obligatoires", "رقم الشكوى والسنة والعنوان والزبون إجبارية"))
                return null
            }
            val duplicate = findComplaintWithNumber(updatedNumber, updatedYear, complaint)
            if (duplicate != null) {
                showDuplicateComplaintNumber(duplicate) { dialog.dismiss() }
                return null
            }
            val jurisdiction = (jurisdictionField as LinearLayout).getChildAt(1) as AutoCompleteTextView
            val type = (typeField as LinearLayout).getChildAt(1) as AutoCompleteTextView
            val wilaya = (wilayaField as LinearLayout).getChildAt(1) as AutoCompleteTextView
            val updated = complaint.copy(
                number = updatedNumber,
                year = updatedYear,
                title = titleInput.text.toString(),
                client = activeClientIndexes.map { "${clientFirstInputs[it].text} ${clientLastInputs[it].text}".trim() }.joinToString(" || "),
                phone = activeClientIndexes.map { clientPhones[it].map { phone -> phone.text.toString().trim() }.filter { it.isNotBlank() }.joinToString(" / ") }.joinToString(" || "),
                clientEmail = activeClientIndexes.map { clientEmails[it].text.toString().trim() }.joinToString(" || "),
                clientBirthday = activeClientIndexes.map { clientDetails[it][0].text.toString().trim() }.joinToString(" || "),
                clientFather = activeClientIndexes.map { clientDetails[it][1].text.toString().trim() }.joinToString(" || "),
                clientMother = activeClientIndexes.map { clientDetails[it][2].text.toString().trim() }.joinToString(" || "),
                clientPosition = activeClientIndexes.map { clientPositions[it].text.toString().trim() }.joinToString(" || "),
                adverse = adverseIndexes.map { "${adverseFirstInputs[it].text} ${adverseLastInputs[it].text}".trim() }.joinToString(" || "),
                adversePhone = adverseIndexes.map { adversePhones[it].map { phone -> phone.text.toString().trim() }.filter { it.isNotBlank() }.joinToString(" / ") }.joinToString(" || "),
                adverseBirthday = adverseIndexes.map { adverseDetails[it][0].text.toString().trim() }.joinToString(" || "),
                adverseFather = adverseIndexes.map { adverseDetails[it][1].text.toString().trim() }.joinToString(" || "),
                adverseMother = adverseIndexes.map { adverseDetails[it][2].text.toString().trim() }.joinToString(" || "),
                adversePosition = adverseIndexes.map { adversePositions[it].text.toString().trim() }.joinToString(" || "),
                date = dateInput.text.toString(),
                notes = notesInput.text.toString(),
                jurisdiction = jurisdiction.text.toString(),
                type = type.text.toString(),
                wilaya = wilaya.text.toString(),
                daira = dairaInput.text.toString().trim(),
                commune = communeInput.text.toString().trim(),
                articleText = articleInput.text.toString().trim()
            )
            val oldKey = complaintKey(complaint)
            val newKey = complaintKey(updated)
            if (oldKey != newKey) {
                complaintUpdates.remove(oldKey)?.let { complaintUpdates[newKey] = it }
            }
            complaintUpdates[newKey]?.let { updates ->
                val filingUpdateIndex = updates.indexOfLast {
                    ComplaintDeadlineRules.isFilingStatus(it.status)
                }
                if (filingUpdateIndex >= 0 &&
                    updated.date != complaint.date &&
                    updated.date.isNotBlank()
                ) {
                    updates[filingUpdateIndex] = updates[filingUpdateIndex].copy(date = updated.date)
                }
            }
            val oldClients = complaintClients(complaint)
            val updatedClients = complaintClients(updated)
            payments.indices.forEach { paymentIndex ->
                val payment = payments[paymentIndex]
                if (payment.isComplaint && payment.caseNumber == complaint.number && payment.caseYear == complaint.year) {
                    val oldClientIndex = oldClients.indexOf(payment.client)
                    payments[paymentIndex] = payment.copy(
                        client = updatedClients.getOrNull(oldClientIndex) ?: payment.client,
                        caseNumber = updated.number,
                        caseYear = updated.year
                    )
                }
            }
            complaintRecords[index] = updated
            activeClientIndexes.forEachIndexed { clientIndex, inputIndex ->
                val newName = updatedClients.getOrNull(clientIndex) ?: return@forEachIndexed
                val oldName = oldClients.getOrNull(inputIndex).orEmpty().ifBlank { newName }
                val phone = clientPhones[inputIndex].map { it.text.toString().trim() }.filter { it.isNotBlank() }.joinToString(" / ")
                val details = Triple(
                    clientDetails[inputIndex][0].text.toString().trim(),
                    clientDetails[inputIndex][1].text.toString().trim(),
                    clientDetails[inputIndex][2].text.toString().trim()
                )
                syncClientProfile(
                    oldName,
                    newName,
                    phone,
                    clientEmails[inputIndex].text.toString().trim(),
                    details,
                    preserveExistingOnBlank = true
                )
            }
            selectedComplaint = complaintRecords[index]
            saveLocalData()
            saveComplaints()
            return updated
        }

        dialog.setOnShowListener {
            styleTheme2Dialog(dialog)
        }
        cancelButton.setOnClickListener { dialog.dismiss() }
        saveButton.setOnClickListener {
            val updated = saveEdits() ?: return@setOnClickListener
            dialog.dismiss()
            showComplaintDetails(updated)
        }
        addUpdateButton.setOnClickListener {
            val updated = saveEdits() ?: return@setOnClickListener
            selectedComplaintTab = 1
            dialog.dismiss()
            android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                showComplaintUpdateDialog(updated)
            }, 120L)
        }
        dialog.show()
    }

    private fun complaintKey(complaint: ComplaintRecord): String = "${complaint.number}_${complaint.year}"

    private fun isComplaintClosed(complaint: ComplaintRecord): Boolean =
        complaint.status == "Archivé" || complaint.status == "محفوظ" || complaint.status == "حفظ"

    private fun displayComplaintProcedureStatus(value: String): String {
        val french = mapOf(
            "إيداع" to "Dépôt",
            "في الدراسة" to "À l'étude",
            "أرسلت للشرطة" to "Transmise à la police",
            "أرسلت للدرك" to "Transmise à la gendarmerie",
            "أحيلت للتحقيق" to "Transmise pour enquête",
            "أحيلت إلى قاضي التحقيق" to "Transmise au juge d'instruction",
            "للوساطة" to "Médiation",
            "حفظ" to "Classée",
            "إحالة إلى محكمة الجنح" to "Renvoi au tribunal correctionnel",
            "Archivé" to "Archivée",
            "En cours" to "En cours"
        )
        val arabic = mapOf(
            "Archivé" to "محفوظ",
            "En cours" to "جارية"
        )
        return when (currentLanguage()) {
            LANG_FR -> french[value] ?: value
            LANG_AR -> arabic[value] ?: value
            else -> value
        }
    }

    private fun saveComplaints() {
        val array = JSONArray()
        complaintRecords.forEach { c ->
            array.put(JSONObject().apply {
                put("number", c.number); put("year", c.year); put("title", c.title); put("client", c.client); put("phone", c.phone); put("adverse", c.adverse); put("status", c.status); put("date", c.date); put("notes", c.notes)
                put("jurisdiction", c.jurisdiction); put("type", c.type); put("clientBirthday", c.clientBirthday); put("clientFather", c.clientFather); put("clientMother", c.clientMother); put("adverseBirthday", c.adverseBirthday); put("adverseFather", c.adverseFather); put("adverseMother", c.adverseMother); put("wilaya", c.wilaya); put("daira", c.daira); put("commune", c.commune); put("articleText", c.articleText); put("clientPosition", c.clientPosition); put("adversePosition", c.adversePosition)
                put("referredCaseNumber", c.referredCaseNumber); put("referredCaseYear", c.referredCaseYear); put("adversePhone", c.adversePhone); put("clientEmail", c.clientEmail)
            })
        }
        val updates = JSONObject()
        complaintUpdates.forEach { (key, values) ->
            val arr = JSONArray()
            values.forEach { u -> arr.put(JSONObject().apply { put("date", u.date); put("status", u.status); put("reason", u.reason) }) }
            updates.put(key, arr)
        }
        account.edit().putString("complaints", array.toString()).putString("complaintUpdates", updates.toString()).apply()
        rescheduleNotificationAlarms()
    }

    private fun loadComplaints() {
        complaintRecords.clear()
        complaintUpdates.clear()
        val saved = account.getString("complaints", "")
        if (!saved.isNullOrBlank()) runCatching {
            val array = JSONArray(saved)
            for (index in 0 until array.length()) {
                val item = array.getJSONObject(index)
                complaintRecords.add(ComplaintRecord(item.optString("number"), item.optString("year"), item.optString("title"), item.optString("client"), item.optString("phone"), item.optString("adverse"), item.optString("status", "En cours"), item.optString("date"), item.optString("notes"), item.optString("jurisdiction"), item.optString("type"), item.optString("clientBirthday"), item.optString("clientFather"), item.optString("clientMother"), item.optString("adverseBirthday"), item.optString("adverseFather"), item.optString("adverseMother"), item.optString("wilaya"), item.optString("daira"), item.optString("commune"), item.optString("articleText"), item.optString("clientPosition"), item.optString("adversePosition"), item.optString("referredCaseNumber"), item.optString("referredCaseYear"), item.optString("adversePhone"), item.optString("clientEmail")))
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
        val numberInput = EditText(this).apply { hint = languageText("N. Plainte", "رقم الشكوى"); inputType = InputType.TYPE_CLASS_NUMBER }
        val yearInput = EditText(this).apply { hint = languageText("Année", "السنة"); inputType = InputType.TYPE_CLASS_NUMBER }
        data class ClientForm(val first: AutoCompleteTextView, val last: AutoCompleteTextView, val position: AutoCompleteTextView, val details: List<EditText>, val phone: EditText)
        val clientForms = mutableListOf<ClientForm>()
        val clientsContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val suggestions = allClientNames()
        fun addClientForm() {
            val first = suggestedInput("Prénom", "الاسم")
            val last = suggestedInput("Nom", "اللقب")
            bindClientNameInputs(first.second, last.second, suggestions)
            val position = positionField(true)
            clientsContainer.addView(nameFieldsRow(first.first, last.first), marginParams(0, 12, 0, 0))
            val details = additionalClientDetailsSection()
            val phone = labeledInput("Tel", "هاتف")
            clientsContainer.addView(position.first, marginParams(0, 8, 0, 0))
            clientsContainer.addView(details.first, marginParams(0, 8, 0, 0))
            clientsContainer.addView(phone.first, marginParams(0, 8, 0, 0))
            clientForms.add(ClientForm(first.second, last.second, position.second, details.second, phone.second))
        }
        addClientForm()
        val step1 = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), 0)
            addView(LinearLayout(this@MainActivity).apply { orientation = LinearLayout.HORIZONTAL; addView(styleInput(numberInput), LinearLayout.LayoutParams(0, -2, 1.35f)); addView(styleInput(yearInput), marginWeightParams(10, 0.8f)) })
            addView(bilingualLabel("Clients", "الزبائن", 15, ink, true), marginParams(0, 12, 0, 4))
            addView(clientsContainer)
            addView(Button(this@MainActivity).apply { text = languageText("Ajouter client", "إضافة زبون"); isAllCaps = false; setTextColor(green); setBackgroundColor(Color.TRANSPARENT); setOnClickListener { addClientForm() } }, LinearLayout.LayoutParams(-1, dp(52)))
        }
        data class AdverseForm(val first: AutoCompleteTextView, val last: AutoCompleteTextView, val position: AutoCompleteTextView, val details: List<EditText>, val phone: EditText)
        val adverseForms = mutableListOf<AdverseForm>()
        val adverseContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        fun addAdverseForm() {
            val first = suggestedInput("Prénom adverse", "اسم الخصم")
            val last = suggestedInput("Nom adverse", "لقب الخصم")
            val position = positionField(true)
            val details = additionalClientDetailsSection()
            val phone = labeledInput("Tel adverse", "هاتف الخصم")
            bindClientNameInputs(first.second, last.second, suggestions)
            adverseContainer.addView(nameFieldsRow(first.first, last.first), marginParams(0, 12, 0, 0))
            adverseContainer.addView(position.first, marginParams(0, 8, 0, 0))
            adverseContainer.addView(details.first, marginParams(0, 8, 0, 0))
            adverseContainer.addView(phone.first, marginParams(0, 8, 0, 0))
            adverseForms.add(AdverseForm(first.second, last.second, position.second, details.second, phone.second))
        }
        addAdverseForm()
        val step2 = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), 0)
            addView(adverseContainer)
            addView(Button(this@MainActivity).apply {
                text = languageText("Ajouter une partie", "إضافة طرف")
                isAllCaps = false
                setTextColor(green)
                setBackgroundColor(Color.TRANSPARENT)
                setOnClickListener { addAdverseForm() }
            }, LinearLayout.LayoutParams(-1, dp(52)))
        }
        val titleInput = styleInput(EditText(this).apply { hint = languageText("Titre de la plainte", "عنوان الشكوى") })
        val articleInput = styleInput(EditText(this).apply { hint = languageText("Article de loi", "نص المادة"); minLines = 2; gravity = Gravity.TOP })
        lateinit var jurisdictionField: View
        var selectedJurisdiction = ""
        val complaintJurisdictions = listOf("Cour    مجلس", "Tribunal    محكمة")
        jurisdictionField = dropdownField("Juridiction", "الجهة", complaintJurisdictions) { position -> selectedJurisdiction = complaintJurisdictions[position] }
        val authorityChoices = listOf("Procureur de la République    وكيل الجمهورية", "Juge d'instruction    قاضي التحقيق", "Procureur général    النائب العام")
        lateinit var typeField: View
        var selectedType = ""
        typeField = dropdownField("Type", "النوع", authorityChoices) { position -> selectedType = authorityChoices[position] }
        var selectedWilaya = ""
        val daira = bilingualField("Daira", "دائرة", false)
        val commune = bilingualField("Commune", "بلدية", false)
        val step3 = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), 0)
            addView(jurisdictionField, marginParams(0, 8, 0, 0)); addView(typeField, marginParams(0, 8, 0, 0)); addView(dropdownField("Wilaya", "ولاية", algeriaWilayas) { selectedWilaya = algeriaWilayas[it] }, marginParams(0, 8, 0, 0)); addView(daira.first, marginParams(0, 8, 0, 0)); addView(commune.first, marginParams(0, 8, 0, 0))
        }
        val step4 = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), 0)
            addView(titleInput, marginParams(0, 12, 0, 0)); addView(articleInput, marginParams(0, 8, 0, 0))
        }
        fun createComplaintStep(title: String, view: View, back: (() -> Unit)?, next: String, action: () -> Unit) {
            val cancelButton = wizardActionButton(languageText("Annuler", "إلغاء"))
            val previousButton = if (back != null) wizardActionButton(languageText("Retour", "رجوع")) else null
            val nextButton = wizardActionButton(next)
            val content = wizardDialogContent(
                view,
                wizardActionRow(listOfNotNull(cancelButton, previousButton, nextButton))
            )
            val dialog = PopupDialogBuilder(this).setTitle(title).setView(content).create()
            var advancing = false
            dialog.setOnShowListener { styleTheme2Dialog(dialog) }
            cancelButton.setOnClickListener { dialog.dismiss() }
            previousButton?.setOnClickListener {
                dialog.dismiss()
                back?.let { previousStep ->
                    android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({ previousStep() }, 120L)
                }
            }
            nextButton.setOnClickListener {
                advancing = true
                dialog.dismiss()
            }
            dialog.setOnDismissListener { if (advancing) android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({ action() }, 120L) }
            dialog.show()
        }
        lateinit var open1: () -> Unit
        lateinit var open2: () -> Unit
        lateinit var open3: () -> Unit
        lateinit var open4: () -> Unit
        open4 = {
            createComplaintStep(languageText("Nouvelle plainte - 4/4", "شكوى جديدة - 4/4"), step4, open3, languageText("Créer", "إنشاء")) {
                val clients = clientForms.map { "${it.first.text} ${it.last.text}".trim() }.filter { it.isNotBlank() }
                if (numberInput.text.isBlank() || yearInput.text.isBlank() || titleInput.text.isBlank() || clients.isEmpty()) {
                    showTransientMessage("Numéro, année, titre et client obligatoires", "رقم الشكوى والسنة والعنوان والزبون إجبارية")
                } else {
                    val enteredNumber = numberInput.text.toString().trim()
                    val enteredYear = yearInput.text.toString().trim()
                    val duplicate = findComplaintWithNumber(enteredNumber, enteredYear)
                    if (duplicate != null) {
                        showDuplicateComplaintNumber(duplicate)
                        return@createComplaintStep
                    }
                    val clientDetails = (0 until 3).map { index -> clientForms.map { it.details.getOrNull(index)?.text?.toString()?.trim().orEmpty() }.joinToString(" || ") }
                    val enteredAdverseForms = adverseForms.filter { "${it.first.text} ${it.last.text}".trim().isNotBlank() }
                    val adverseNames = enteredAdverseForms.map { "${it.first.text} ${it.last.text}".trim() }
                    val adverseDetails = (0 until 3).map { index -> enteredAdverseForms.map { it.details.getOrNull(index)?.text?.toString()?.trim().orEmpty() }.joinToString(" || ") }
                    complaintRecords.add(ComplaintRecord(enteredNumber, enteredYear, titleInput.text.toString().trim(), clients.joinToString(" || "), clientForms.map { it.phone.text.toString().trim() }.joinToString(" || "), adverseNames.joinToString(" || "), "En cours", "", "", selectedJurisdiction, selectedType, clientDetails[0], clientDetails[1], clientDetails[2], adverseDetails[0], adverseDetails[1], adverseDetails[2], selectedWilaya, daira.second.text.toString().trim(), commune.second.text.toString().trim(), articleInput.text.toString().trim(), clientPosition = clientForms.map { it.position.text.toString().trim() }.joinToString(" || "), adversePosition = enteredAdverseForms.map { it.position.text.toString().trim() }.joinToString(" || "), adversePhone = enteredAdverseForms.map { it.phone.text.toString().trim() }.joinToString(" || ")))
                    saveComplaints()
                    showPlaintesPage()
                    showTransientMessage("Plainte créée", "تم إنشاء الشكوى", success = true)
                }
            }
        }
        open3 = { createComplaintStep(languageText("Nouvelle plainte - 3/4", "شكوى جديدة - 3/4"), step3, open2, languageText("Suivant", "التالي"), open4) }
        open2 = { createComplaintStep(languageText("Nouvelle plainte - 2/4", "شكوى جديدة - 2/4"), step2, open1, languageText("Suivant", "التالي"), open3) }
        open1 = { createComplaintStep(languageText("Nouvelle plainte - 1/4", "شكوى جديدة - 1/4"), step1, null, languageText("Suivant", "التالي"), open2) }
        open1()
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

    private fun drawerItem(text: String, selected: Boolean, action: () -> Unit): View = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(12), 0, dp(8), 0)
        background = if (selected) {
            themeAsset("button_menu_selected") ?: roundedSurface(inputGreen)
        } else {
            themeAsset("button_menu") ?: roundedSurface(green)
        }
        addView(label(text, 14, if (selected && !maktabiDarkMode) ink else Color.WHITE, selected).apply {
            gravity = Gravity.CENTER
            if (maktabiDarkMode) tag = "theme3_text_white"
        }, LinearLayout.LayoutParams(-1, -2))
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
