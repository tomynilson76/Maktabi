package com.maktabi.app

import android.animation.ValueAnimator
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
import android.widget.CheckBox
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.HorizontalScrollView
import android.widget.TextView
import android.text.InputType
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.view.animation.AccelerateDecelerateInterpolator
import org.json.JSONArray
import org.json.JSONObject

class MainActivity : Activity() {
    private data class CaseRecord(val number: String, val year: String, val title: String, val client: String, val phone: String, val adverse: String, val lawyer: String, val jurisdiction: String, val type: String, val disposed: Boolean = false, val hearingDate: String = "")
    private data class CaseUpdate(val date: String, val status: String, val reason: String)
    private data class Reminder(val enabled: Boolean, val leadTime: String)
    private val ink = Color.rgb(23, 33, 43)
    private val muted = Color.rgb(102, 114, 125)
    private val paper = Color.rgb(247, 248, 246)
    private val gold = Color.rgb(197, 139, 42)
    private val green = Color.rgb(36, 115, 93)
    private var currentCases = 0
    private var archivedCases = 0
    private var hearingCount = 0
    private var clientCount = 0
    private var pendingPayments = 0
    private val caseRecords = mutableListOf<CaseRecord>()
    private val caseUpdates = mutableMapOf<String, MutableList<CaseUpdate>>()
    private val caseReminders = mutableMapOf<String, Reminder>()
    private var currentPage = "dashboard"
    private val pageHistory = mutableListOf<String>()
    private var selectedRecord: CaseRecord? = null
    private var pendingCallNumber: String? = null
    private val account: SharedPreferences by lazy { getSharedPreferences("maktabi_account", MODE_PRIVATE) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        loadLocalData()
        showWelcome()
    }

    private fun refreshCounts() {
        currentCases = caseRecords.count { !it.disposed }
        archivedCases = caseRecords.count { it.disposed }
        hearingCount = caseRecords.count { !it.disposed && (it.hearingDate.isNotBlank() || caseUpdates[caseKey(it)].orEmpty().isNotEmpty()) }
        clientCount = caseRecords.map { it.client }.filter { it.isNotBlank() }.distinct().count()
    }

    private fun loadLocalData() {
        caseRecords.clear()
        val cases = account.getString("cases", "")
        if (!cases.isNullOrBlank()) runCatching {
            val array = JSONArray(cases)
            for (index in 0 until array.length()) {
                val item = array.getJSONObject(index)
                caseRecords.add(CaseRecord(item.optString("number"), item.optString("year"), item.optString("title"), item.optString("client"), item.optString("phone"), item.optString("adverse"), item.optString("lawyer"), item.optString("jurisdiction"), item.optString("type"), item.optBoolean("disposed"), item.optString("hearingDate")))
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
        refreshCounts()
    }

    private fun saveLocalData() {
        val cases = JSONArray()
        caseRecords.forEach { record ->
            cases.put(JSONObject().apply {
                put("number", record.number); put("year", record.year); put("title", record.title); put("client", record.client); put("phone", record.phone); put("adverse", record.adverse); put("lawyer", record.lawyer); put("jurisdiction", record.jurisdiction); put("type", record.type); put("disposed", record.disposed); put("hearingDate", record.hearingDate)
            })
        }
        val updates = JSONObject()
        caseUpdates.forEach { (key, values) ->
            val array = JSONArray()
            values.forEach { update -> array.put(JSONObject().apply { put("date", update.date); put("status", update.status); put("reason", update.reason) }) }
            updates.put(key, array)
        }
        account.edit().putString("cases", cases.toString()).putString("updates", updates.toString()).apply()
        refreshCounts()
    }

    private fun csvEscape(value: String): String = "\"${value.replace("\"", "\"\"")}\""

    private fun parseCsvRow(line: String): List<String> {
        val values = mutableListOf<String>()
        val value = StringBuilder()
        var quoted = false
        var index = 0
        while (index < line.length) {
            val character = line[index]
            if (character == '"') {
                if (quoted && index + 1 < line.length && line[index + 1] == '"') { value.append('"'); index++ } else quoted = !quoted
            } else if (character == ',' && !quoted) { values.add(value.toString()); value.clear() } else value.append(character)
            index++
        }
        values.add(value.toString())
        return values
    }

    private fun showWelcome() {
        currentPage = "welcome"
        pageHistory.clear()
        val root = FrameLayout(this)
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(28), dp(20), dp(28), dp(90))
            setBackgroundColor(paper)
            addView(ImageView(this@MainActivity).apply { setImageResource(R.drawable.maktabi_logo); scaleType = ImageView.ScaleType.CENTER_INSIDE }, LinearLayout.LayoutParams(dp(150), dp(100)))
        }
        val form = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            addView(label("Maktabi", 30, ink, true).apply { gravity = Gravity.CENTER })
            addView(label("Connexion / تسجيل", 18, ink, true).apply { gravity = Gravity.CENTER }, marginParams(0, 6, 0, 0))
            val email = EditText(this@MainActivity).apply { hint = "Email / بريد إلكتروني"; setText(if (account.getBoolean("remember", false)) account.getString("email", "") else "") }
            val password = EditText(this@MainActivity).apply { hint = "Mot de passe / كلمة المرور"; inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD; setText(if (account.getBoolean("remember", false)) account.getString("password", "") else "") }
            val remember = CheckBox(this@MainActivity).apply { text = "Se souvenir de moi / تذكرني"; isChecked = account.getBoolean("remember", false) }
            addView(email, marginParams(0, 24, 0, 0))
            addView(password, marginParams(0, 10, 0, 0))
            addView(remember, marginParams(0, 4, 0, 0))
            val forgot = TextView(this@MainActivity).apply { text = "Mot de passe oublié ? Cliquez ici / نسيت كلمة المرور؟ اضغط هنا"; textSize = 12f; setTextColor(Color.rgb(45, 104, 211)); visibility = View.GONE; gravity = Gravity.CENTER; setOnClickListener { showForgotPassword() } }
            addView(Button(this@MainActivity).apply {
                text = "Se connecter / دخول"
                setTextColor(Color.WHITE)
                setBackgroundColor(green)
                setOnClickListener {
                    val savedEmail = account.getString("email", "")
                    val savedPassword = account.getString("password", "")
                    val emailText = email.text.toString().trim()
                    when {
                        !validEmail(emailText) -> showTransientMessage("Email incorrect", "البريد الإلكتروني خاطئ")
                        password.text.toString().isEmpty() || emailText != savedEmail || password.text.toString() != savedPassword -> {
                            forgot.visibility = View.VISIBLE
                            showTransientMessage("Mot de passe incorrect", "كلمة المرور خاطئة")
                        }
                        else -> {
                            account.edit().putBoolean("remember", remember.isChecked).apply()
                            showTransientMessage("Connexion réussie", "تم تسجيل الدخول بنجاح")
                            requestAppPermissions()
                            email.postDelayed({ showDashboard() }, 900)
                        }
                    }
                }
            }, marginParams(0, 20, 0, 0))
            addView(forgot, marginParams(0, 6, 0, 0))
            addView(Button(this@MainActivity).apply {
                text = "S'inscrire / تسجيل"
                setTextColor(Color.WHITE)
                setBackgroundColor(green)
                setOnClickListener { showRegistration() }
            }, marginParams(0, 10, 0, 0))
        }
        content.addView(form, LinearLayout.LayoutParams(-1, 0, 1f).apply { gravity = Gravity.CENTER })
        root.addView(content, FrameLayout.LayoutParams(-1, -1))
        root.addView(label("Mekki Mohamed  ·  Version 1.0", 13, muted, true).apply { gravity = Gravity.CENTER }, FrameLayout.LayoutParams(-1, dp(50), Gravity.BOTTOM))
        setContentView(root)
    }

    private fun showRegistration() {
        currentPage = "register"
        pageHistory.clear()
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
            val password = EditText(this@MainActivity).apply { hint = "Mot de passe / كلمة المرور"; inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD }
            val confirm = EditText(this@MainActivity).apply { hint = "Confirmer le mot de passe / تأكيد كلمة المرور"; inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD }
            listOf(first, last, email, password, confirm).forEach { addView(it, marginParams(0, 10, 0, 0)) }
            addView(Button(this@MainActivity).apply {
                text = "S'inscrire / تسجيل"
                setTextColor(Color.WHITE)
                setBackgroundColor(green)
                setOnClickListener {
                    when {
                        !validEmail(email.text.toString().trim()) -> showTransientMessage("Email incorrect", "البريد الإلكتروني خاطئ")
                        password.text.isBlank() || password.text.toString() != confirm.text.toString() -> showTransientMessage("Mots de passe incorrects", "كلمتا المرور غير متطابقتين")
                        else -> {
                            account.edit().putString("first", first.text.toString()).putString("last", last.text.toString()).putString("email", email.text.toString().trim()).putString("password", password.text.toString()).apply()
                            showTransientMessage("Inscription réussie", "تم التسجيل بنجاح")
                            first.postDelayed({ showWelcome() }, 900)
                        }
                    }
                }
            }, marginParams(0, 18, 0, 0))
        }
        root.addView(content, FrameLayout.LayoutParams(-1, -1))
        root.addView(label("Mekki Mohamed  ·  Version 1.0", 13, muted, true).apply { gravity = Gravity.CENTER }, FrameLayout.LayoutParams(-1, dp(50), Gravity.BOTTOM))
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
        currentPage = "profile"
        pageHistory.clear()
        pageHistory.add("dashboard")
        val first = EditText(this).apply { hint = "Prénom / الاسم"; setText(account.getString("first", "")) }
        val last = EditText(this).apply { hint = "Nom / اللقب"; setText(account.getString("last", "")) }
        val email = EditText(this).apply { hint = "Email / بريد إلكتروني"; setText(account.getString("email", "")) }
        val phone = EditText(this).apply { hint = "Tel / هاتف"; setText(account.getString("phone", "")); inputType = InputType.TYPE_CLASS_PHONE }
        val password = EditText(this).apply { hint = "Mot de passe / كلمة المرور"; setText(account.getString("password", "")); inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD }
        val confirm = EditText(this).apply { hint = "Confirmer le mot de passe / تأكيد كلمة المرور"; setText(account.getString("password", "")); inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD }
        val photo = ImageView(this).apply {
            val savedPhoto = account.getString("photo", "")
            if (savedPhoto.isNullOrBlank()) setImageResource(R.drawable.profil_icon) else setImageURI(android.net.Uri.parse(savedPhoto))
            scaleType = ImageView.ScaleType.CENTER_INSIDE
            setOnClickListener { startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).apply { type = "image/*"; addCategory(Intent.CATEGORY_OPENABLE) }, 901) }
        }
        val impotsInput = EditText(this).apply { hint = "Montant / المبلغ"; setText(account.getString("impots", "")) }
        val casnosInput = EditText(this).apply { hint = "Montant / المبلغ"; setText(account.getString("casnos", "")) }
        val subscriptionsInput = EditText(this).apply { hint = "Montant / المبلغ"; setText(account.getString("subscriptions", "")) }
        val rentInput = EditText(this).apply { hint = "Montant / المبلغ"; setText(account.getString("rent", "")) }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(24), dp(20), dp(24), dp(30))
            addView(photo, LinearLayout.LayoutParams(dp(110), dp(110)))
            addView(label("Modifier le profil / تعديل الملف الشخصي", 21, ink, true), marginParams(0, 10, 0, 8))
            listOf(first, last, email, phone, password, confirm).forEach { addView(it, marginParams(0, 8, 0, 0)) }
            addView(bilingualLabel("Cas gérés", "الملفات المدارة", 15, ink, true), marginParams(0, 22, 0, 4))
            addView(bilingualLabel(caseRecords.size.toString(), "${caseRecords.size}", 25, green, true))
            addView(bilingualLabel("En cours: ${caseRecords.count { !it.disposed }}", "جارية: ${caseRecords.count { !it.disposed }}", 14, muted, false), marginParams(0, 4, 0, 0))
            addView(bilingualLabel("Fermés: ${caseRecords.count { it.disposed }}", "مغلقة: ${caseRecords.count { it.disposed }}", 14, muted, false), marginParams(0, 3, 0, 0))
            addView(bilingualLabel("Impôts", "الضرائب", 15, ink, true), marginParams(0, 22, 0, 4))
            addView(impotsInput, marginParams(0, 4, 0, 0))
            addView(bilingualLabel("CASNOS", "كاسنوس", 15, ink, true), marginParams(0, 12, 0, 4))
            addView(casnosInput, marginParams(0, 4, 0, 0))
            addView(bilingualLabel("Abonnements", "الاشتراكات", 15, ink, true), marginParams(0, 12, 0, 4))
            addView(subscriptionsInput, marginParams(0, 4, 0, 0))
            addView(bilingualLabel("Loyer", "الكراء", 15, ink, true), marginParams(0, 12, 0, 4))
            addView(rentInput, marginParams(0, 4, 0, 0))
            addView(Button(this@MainActivity).apply { text = "Enregistrer / حفظ"; setTextColor(Color.WHITE); setBackgroundColor(green); setOnClickListener {
                if (!validEmail(email.text.toString().trim())) showTransientMessage("Email incorrect", "البريد الإلكتروني خاطئ")
                else if (password.text.toString() != confirm.text.toString()) showTransientMessage("Mots de passe incorrects", "كلمتا المرور غير متطابقتين")
                else {
                    account.edit().putString("first", first.text.toString()).putString("last", last.text.toString()).putString("email", email.text.toString().trim()).putString("phone", phone.text.toString()).putString("password", password.text.toString()).putString("impots", impotsInput.text.toString()).putString("casnos", casnosInput.text.toString()).putString("subscriptions", subscriptionsInput.text.toString()).putString("rent", rentInput.text.toString()).apply()
                    showDashboard()
                }
            } }, marginParams(0, 24, 0, 0))
        }
        setContentView(ScrollView(this).apply { addView(content) })
    }

    override fun onBackPressed() {
        if (currentPage == "register") {
            showWelcome()
            return
        }
        if (currentPage == "profile") {
            showDashboard()
            return
        }
        if (currentPage == "dossiers") {
            currentPage = "dashboard"
            pageHistory.clear()
            showDashboard()
            return
        }
        if (pageHistory.isEmpty()) return
        currentPage = pageHistory.removeAt(pageHistory.lastIndex)
        when (currentPage) {
            "dossiers" -> showDossiersPage(false)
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
                    caseRecords.forEach { record -> writer.appendLine(listOf(record.number, record.year, record.title, record.client, record.phone, record.adverse, record.lawyer, record.jurisdiction, record.type, record.disposed.toString(), record.hearingDate).joinToString(",") { csvEscape(it) }) }
                }
                toast("Sauvegarde CSV créée / تم إنشاء نسخة CSV")
                return
            }
            if (requestCode == 951) {
                contentResolver.openInputStream(data.data!!)?.bufferedReader()?.useLines { lines ->
                    caseRecords.clear()
                    lines.drop(1).forEach { line ->
                        val row = parseCsvRow(line)
                        if (row.size >= 11) caseRecords.add(CaseRecord(row[0], row[1], row[2], row[3], row[4], row[5], row[6], row[7], row[8], row[9].equals("true", true), row[10]))
                    }
                }
                saveLocalData()
                loadLocalData()
                showDashboard()
                return
            }
            if (requestCode == 901) {
                account.edit().putString("photo", data.data.toString()).apply()
                showTransientMessage("Photo mise à jour", "تم تحديث الصورة")
                if (currentPage == "profile") showEditProfile()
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
        currentPage = "dashboard"
        pageHistory.clear()
        val root = FrameLayout(this).apply {
            setBackgroundColor(paper)
        }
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
        content.addView(bilingualLabel("LUNDI, 24 AOÛT 2026", "١١ ربيع الأول ١٤٤٨", 18, gold, true))
        content.addView(summaryRow())
        content.addView(sectionTitle("Prochaines audiences", "الجلسات القادمة"), marginParams(0, 26, 0, 10))
        content.addView(hearingSquares())
        content.addView(sectionTitle("Activité des dossiers", "نشاط الملفات"), marginParams(0, 26, 0, 10))
        content.addView(activityCard(currentCases.toString(), "Dossiers en cours", "الملفات الجارية", "Ouvrir les dossiers", "فتح الملفات", green).apply { setOnClickListener { openDossiersPage() } })
        content.addView(activityCard(archivedCases.toString(), "Dossiers Archivés", "ملفات مغلقة", "Voir les dossiers fermés", "عرض الملفات المغلقة", muted).apply { setOnClickListener { openDossiersPage() } }, marginParams(0, 10, 0, 0))
        content.addView(activityCard(pendingPayments.toString(), "Paiements en attente", "الدفعات المعلقة", "Aucun paiement enregistré", "لا توجد دفعات مسجلة", gold), marginParams(0, 10, 0, 0))
        content.addView(sectionTitle("Accès rapide", "وصول سريع"), marginParams(0, 26, 0, 10))
        content.addView(quickAccessRow())
        scroll.addView(content)
        page.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(page, FrameLayout.LayoutParams(-1, -1))
        setContentView(root)
    }

    private fun header(root: FrameLayout): View = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(20), dp(18), dp(20), dp(14))
        val brand = TextView(this@MainActivity).apply {
            text = "Maktabi V 1.0"
            textSize = 15f
            setTextColor(ink)
            typeface = Typeface.DEFAULT_BOLD
        }
        addView(brand, LinearLayout.LayoutParams(0, -2, 1f))
        val logo = ImageView(this@MainActivity).apply {
            setImageResource(com.maktabi.app.R.drawable.maktabi_logo)
            scaleType = ImageView.ScaleType.CENTER_INSIDE
            contentDescription = "Maktabi logo"
        }
        addView(logo, LinearLayout.LayoutParams(dp(74), dp(46)))
        val menu = ImageButton(this@MainActivity).apply {
            contentDescription = "Menu / القائمة"
            setImageResource(android.R.drawable.ic_menu_sort_by_size)
            gravity = Gravity.CENTER
            setColorFilter(green)
            setBackgroundColor(Color.TRANSPARENT)
            setOnClickListener { showMenu(root) }
        }
        addView(menu, LinearLayout.LayoutParams(dp(48), dp(48)))
    }

    private fun summaryRow(): View = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        addView(statCard(currentCases.toString(), "En cours", "جارية", green).apply { setOnClickListener { openDossiersPage() } }, LinearLayout.LayoutParams(0, dp(118), 1f))
        addView(statCard(hearingCount.toString(), "Audiences", "جلسات", gold).apply { setOnClickListener { showAgendaPage() } }, marginWeightParams(10, 1f))
        addView(statCard(clientCount.toString(), "Clients", "زبائن", ink).apply { setOnClickListener { showClientsPage() } }, marginWeightParams(10, 1f))
    }

    private fun statCard(value: String, french: String, arabic: String, accent: Int): View = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(14), dp(12), dp(10), dp(8))
        setBackgroundColor(Color.WHITE)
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
        setBackgroundColor(Color.WHITE)
        addView(label(time, 15, accent, true).apply { gravity = Gravity.CENTER })
        addView(label(arabicTime, 14, accent, true).apply { gravity = Gravity.CENTER; textDirection = View.TEXT_DIRECTION_RTL }, marginParams(0, 4, 0, 0))
        addView(label(title, 13, ink, true).apply { gravity = Gravity.CENTER }, marginParams(0, 10, 0, 0))
        addView(label(arabicTitle, 13, ink, true).apply { gravity = Gravity.CENTER; textDirection = View.TEXT_DIRECTION_RTL }, marginParams(0, 3, 0, 0))
        caseUpdates[caseKey(record)]?.lastOrNull()?.let { update ->
            addView(label("${update.date} · ${update.status}", 11, muted, true).apply { gravity = Gravity.CENTER }, marginParams(0, 7, 0, 0))
            addView(label("${record.client} · ${record.jurisdiction}", 11, muted, false).apply { gravity = Gravity.CENTER }, marginParams(0, 2, 0, 0))
            addView(label(update.reason, 11, muted, false).apply { gravity = Gravity.CENTER }, marginParams(0, 2, 0, 0))
        }
        setOnClickListener { showAudiencePreview(record, title, arabicTitle, time, arabicTime) }
    }

    private fun hearingSquares(): View = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        val records = caseRecords.filter { !it.disposed && (it.hearingDate.isNotBlank() || caseUpdates[caseKey(it)].orEmpty().isNotEmpty()) }
        if (records.isEmpty()) {
            addView(statCard("0", "Aucune audience", "لا توجد جلسات", muted), LinearLayout.LayoutParams(0, dp(150), 1f))
            return@apply
        }
        val cards = LinearLayout(this@MainActivity).apply { orientation = LinearLayout.HORIZONTAL }
        records.sortedBy { upcomingDate(it) }.distinctBy { caseKey(it) }.forEachIndexed { index, record ->
            cards.addView(hearingSquare(record, "Audience", "جلسة", upcomingDate(record), upcomingDate(record), if (index % 2 == 0) gold else green), LinearLayout.LayoutParams(dp(190), dp(190)).apply { setMargins(if (index == 0) 0 else dp(10), 0, 0, 0) })
        }
        addView(HorizontalScrollView(this@MainActivity).apply { isHorizontalScrollBarEnabled = false; addView(cards) }, LinearLayout.LayoutParams(-1, dp(190)))
    }

    private fun upcomingDate(record: CaseRecord): String = caseUpdates[caseKey(record)].orEmpty().lastOrNull()?.date ?: record.hearingDate.ifBlank { "Date à définir" }

    private fun showAudiencePreview(record: CaseRecord, title: String, arabicTitle: String, time: String, arabicTime: String) {
        val details = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(20), dp(8), dp(20), 0)
            addView(label(record.title, 21, ink, true).apply { gravity = Gravity.CENTER })
            addView(label("${record.client} · ${record.adverse}", 18, muted, false).apply { gravity = Gravity.CENTER }, marginParams(0, 18, 0, 0))
            addView(label("الزبون: ${record.client} · الخصم: ${record.adverse}", 18, muted, false).apply { gravity = Gravity.CENTER; textDirection = View.TEXT_DIRECTION_RTL }, marginParams(0, 4, 0, 0))
            addView(label("${time} / ${arabicTime}", 20, gold, true).apply { gravity = Gravity.CENTER }, marginParams(0, 14, 0, 0))
            caseUpdates[caseKey(record)]?.lastOrNull()?.let { update ->
                addView(label("Raison: ${update.reason}", 18, ink, true).apply { gravity = Gravity.CENTER }, marginParams(0, 10, 0, 0))
            }
        }
        AlertDialog.Builder(this).setTitle("Audience / جلسة").setView(details).setPositiveButton("Plus de détails    مزيد من المعلومات") { _, _ -> openCaseDetails(record) }.setNegativeButton("إلغاء", null).show()
    }

    private fun hearingCard(title: String, arabicTitle: String, time: String, arabicTime: String, location: String, arabicLocation: String, accent: Int): View = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(16), dp(15), dp(12), dp(15))
        setBackgroundColor(Color.WHITE)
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
        setBackgroundColor(Color.WHITE)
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
        orientation = LinearLayout.HORIZONTAL
        addView(actionButton("+  Nouveau dossier\n   ملف جديد") { showNewCaseDialog() }, LinearLayout.LayoutParams(0, dp(56), 1f))
        addView(actionButton("Clients\nزبائن") { showClientsPage() }, marginWeightParams(10, 1f))
    }

    private fun bottomNavigation(): View = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER
        setPadding(dp(8), dp(8), dp(8), dp(10))
        setBackgroundColor(Color.WHITE)
        addView(navButton("Accueil\nالرئيسية", true), LinearLayout.LayoutParams(0, dp(58), 1f))
        addView(navButton("Dossiers\nالملفات", false), LinearLayout.LayoutParams(0, dp(58), 1f))
        addView(navButton("Calendrier\nالجدول", false), LinearLayout.LayoutParams(0, dp(58), 1f))
        addView(navButton("Plus\nالمزيد", false), LinearLayout.LayoutParams(0, dp(58), 1f))
    }

    private fun navButton(text: String, selected: Boolean): Button = Button(this).apply {
        this.text = text
        textSize = 11f
        setTextColor(if (selected) green else muted)
        isAllCaps = false
        setBackgroundColor(Color.TRANSPARENT)
        setOnClickListener { if (!selected) toast("$text page is next") }
    }

    private fun actionButton(text: String, action: () -> Unit): Button = Button(this).apply {
        this.text = text
        textSize = 13f
        isAllCaps = false
        setTextColor(if (text.startsWith("+")) Color.WHITE else green)
        setBackgroundColor(if (text.startsWith("+")) green else Color.WHITE)
        setOnClickListener { action() }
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
        val numberInput = EditText(this).apply { hint = "..." }
        val yearInput = EditText(this).apply { hint = "..."; inputType = InputType.TYPE_CLASS_NUMBER }
        form.addView(caseTitleRow(numberInput, yearInput))
        val clientFirst = suggestedInput("Prénom", "الاسم")
        val clientLast = suggestedInput("Nom", "اللقب")
        val clientRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(clientFirst.first, LinearLayout.LayoutParams(0, -2, 1f))
            addView(clientLast.first, marginWeightParams(8, 1f))
        }
        form.addView(clientRow, marginParams(0, 14, 0, 0))
        val phone = labeledInput("Tel", "هاتف")
        form.addView(phone.first, marginParams(0, 8, 0, 0))
        val adverse = bilingualField("Adverse", "الخصم", false)
        form.addView(adverse.first, marginParams(0, 14, 0, 0))
        val lawyer = labeledInput("Avocat", "المحامي")
        form.addView(lawyer.first, marginParams(0, 8, 0, 0))
        form.addView(dropdownField("Juridiction", "الجهة", listOf("Tribunal    محكمة", "Cour    مجلس", "Cour supreme    محكمة عليا", "Tribunal Administratif    محكمة إدارية", "Cour Administratif    محكمة الاستئناف إداري", "Conseil d’État    مجلس الدولة")) { }, marginParams(0, 14, 0, 0))
        val other = bilingualField("Autres", "غير ذلك", false)
        other.first.visibility = View.GONE
        val typeField = dropdownField("Type", "النوع", listOf("Civil    مدني", "Foncière    عقاري", "Statut personnel    أحوال شخصية", "Sociale    إجتماعي", "Référés    إستعجالي", "Contraventions    مخالفات", "Délits    جنح", "Criminel    جنايات", "Mineurs    أحداث", "Administratif    إداري", "Autres    غير ذلك")) { position ->
            other.first.visibility = if (position == 10) View.VISIBLE else View.GONE
        }
        form.addView(typeField, marginParams(0, 14, 0, 0))
        form.addView(other.first, marginParams(0, 10, 0, 0))
        val title = labeledInput("Titre", "عنوان القضية")
        form.addView(title.first, marginParams(0, 14, 0, 0))
        val dialog = AlertDialog.Builder(this)
            .setTitle("Nouveau Dossier                 إضافة ملف")
            .setView(scroll)
            .setNegativeButton("إلغاء", null)
            .setPositiveButton("إنشاء", null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(Color.RED)
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(green)
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                caseRecords.add(CaseRecord(numberInput.text.toString(), yearInput.text.toString(), title.second.text.toString(), "${clientFirst.second.text} ${clientLast.second.text}".trim(), phone.second.text.toString(), adverse.second.text.toString(), lawyer.second.text.toString(), "", ""))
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
        addView(input, marginParams(0, 5, 0, 0))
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
            setAdapter(ArrayAdapter(this@MainActivity, android.R.layout.simple_dropdown_item_1line, caseRecords.map { it.client }.filter { it.isNotBlank() }.distinct()))
            threshold = 0
        }
        return Pair(input, input)
    }

    private fun dropdownField(french: String, arabic: String, options: List<String>, onSelected: (Int) -> Unit): View {
        val field = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        field.addView(bilingualLabel(french, arabic, 14, ink, true))
        val dropdown = AutoCompleteTextView(this).apply {
            hint = "Choisir / اختر"
            textSize = 15f
            setAdapter(ArrayAdapter(this@MainActivity, android.R.layout.simple_dropdown_item_1line, options))
            threshold = 0
            inputType = InputType.TYPE_NULL
            isFocusable = false
            setCompoundDrawablesWithIntrinsicBounds(0, 0, android.R.drawable.arrow_down_float, 0)
            setOnClickListener { showDropDown() }
            setOnItemClickListener { _, _, position, _ -> onSelected(position) }
        }
        field.addView(dropdown, marginParams(0, 5, 0, 0))
        return field
    }

    private fun showCurrentCases(archived: Boolean = false) {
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
                setBackgroundColor(Color.WHITE)
                addView(bilingualLabel(record.title.ifBlank { "Dossier ${record.number}" }, "ملف ${record.number}", 17, ink, true))
                addView(bilingualLabel("${record.client}  ·  ${record.year}", "${record.client}  ·  ${record.year}", 14, muted, false), marginParams(0, 5, 0, 0))
                setOnClickListener { openCaseDetails(record) }
            }
            content.addView(card, marginParams(0, 0, 0, 10))
        }
        AlertDialog.Builder(this).setTitle(if (archived) "Dossiers Archivés    ملفات مغلقة" else "Dossiers en cours    الملفات الجارية").setView(ScrollView(this).apply { addView(content) }).setPositiveButton("Fermer / إغلاق", null).show()
    }

    private fun showDossiersPage(showArchivedOnly: Boolean = false) {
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
        content.addView(bilingualLabel("Dossiers", "الملفات", 26, ink, true))
        content.addView(bilingualLabel("Mises à jour du travail", "تحديثات عمل المحامي", 19, ink, true), marginParams(0, 22, 0, 10))
        content.addView(bilingualLabel("Agenda du tribunal", "أجندة المحكمة", 14, muted, false))
        content.addView(uploadRow("Cour", "مجلس", "Ajouter une photo de la Cour", "إضافة صورة المجلس", 701), marginParams(0, 12, 0, 0))
        content.addView(uploadRow("Tribunal", "محكمة", "Ajouter une photo du Tribunal", "إضافة صورة المحكمة", 702), marginParams(0, 10, 0, 0))
        if (!showArchivedOnly) {
            content.addView(bilingualLabel("Dossiers en cours", "الملفات الجارية", 19, green, true), marginParams(0, 26, 0, 10))
            content.addView(caseColumn(false))
        }
        content.addView(bilingualLabel("Dossiers Archivés", "ملفات مغلقة", 19, muted, true), marginParams(0, 26, 0, 10))
        content.addView(caseColumn(true))
        scroll.addView(content)
        page.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(page, FrameLayout.LayoutParams(-1, -1))
        setContentView(root)
    }

    private fun showAgendaPage() {
        pageHistory.add(currentPage)
        currentPage = "agenda"
        val content = pageContent("Agenda", "أجندة")
        caseRecords.filter { !it.disposed && (it.hearingDate.isNotBlank() || caseUpdates[caseKey(it)].orEmpty().isNotEmpty()) }.forEach { record ->
            content.addView(bilingualLabel(record.hearingDate.ifBlank { "Mise à jour" }, "${record.client} · ${record.jurisdiction}", 16, ink, false), marginParams(0, 0, 0, 4))
            caseUpdates[caseKey(record)].orEmpty().forEach { update ->
                content.addView(bilingualLabel("${update.date} · ${update.status}", "${update.date} · ${update.status}", 14, muted, false), marginParams(0, 0, 0, 12))
            }
        }
        setContentView(content)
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

    private fun showClientsPage() {
        pageHistory.add(currentPage)
        currentPage = "clients"
        val content = pageContent("Clients", "زبائن")
        caseRecords.map { it.client }.filter { it.isNotBlank() }.distinct().forEach { client ->
            content.addView(Button(this).apply {
                text = "$client\n$client"
                textSize = 17f
                isAllCaps = false
                gravity = Gravity.CENTER
                setTextColor(ink)
                setBackgroundColor(Color.WHITE)
                setOnClickListener { showClientDetails(client) }
            }, marginParams(0, 0, 0, 12))
        }
        setContentView(content)
    }

    private fun showClientDetails(client: String) {
        val records = caseRecords.filter { it.client == client }
        val content = pageContent(client, client)
        content.addView(bilingualLabel("Nom et prénom", "الاسم واللقب", 16, ink, true))
        content.addView(EditText(this).apply { setText(client); hint = "Nom / الاسم" }, marginParams(0, 6, 0, 0))
        content.addView(EditText(this).apply { hint = "Email / بريد إلكتروني" }, marginParams(0, 8, 0, 0))
        content.addView(EditText(this).apply { hint = "Tel / هاتف"; setText(records.firstOrNull()?.phone ?: "") }, marginParams(0, 8, 0, 0))
        val clientPhone = records.firstOrNull()?.phone.orEmpty()
        content.addView(LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(Button(this@MainActivity).apply {
                text = "Appeler / اتصال"
                isAllCaps = false
                setTextColor(Color.WHITE)
                setBackgroundColor(green)
                setOnClickListener {
                    pendingCallNumber = clientPhone
                    requestPermissions(arrayOf(android.Manifest.permission.CALL_PHONE), 910)
                }
            }, LinearLayout.LayoutParams(0, dp(54), 1f))
            addView(Button(this@MainActivity).apply {
                text = "Message / رسالة"
                isAllCaps = false
                setTextColor(Color.WHITE)
                setBackgroundColor(green)
                setOnClickListener { startActivity(Intent(Intent.ACTION_SENDTO, android.net.Uri.parse("smsto:$clientPhone"))) }
            }, marginWeightParams(8, 1f))
        }, marginParams(0, 10, 0, 0))
        content.addView(EditText(this).apply { hint = "Adresse / العنوان" }, marginParams(0, 8, 0, 0))
        content.addView(bilingualLabel("Ses dossiers", "ملفاته", 17, green, true), marginParams(0, 22, 0, 8))
        records.forEach { record ->
            content.addView(Button(this).apply {
                text = "${record.title}\nN° ${record.number}"
                textSize = 14f
                isAllCaps = false
                setTextColor(ink)
                setBackgroundColor(Color.WHITE)
                setOnClickListener { openCaseDetails(record) }
            }, marginParams(0, 0, 0, 8))
        }
        content.addView(bilingualLabel("Note", "ملاحظة", 17, ink, true), marginParams(0, 18, 0, 6))
        content.addView(EditText(this).apply { hint = "Ajouter une note / إضافة ملاحظة"; minLines = 4; gravity = Gravity.TOP }, LinearLayout.LayoutParams(-1, dp(130)))
        setContentView(ScrollView(this).apply { addView(content) })
    }

    private fun pageContent(french: String, arabic: String): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(20), dp(24), dp(20), dp(24))
        setBackgroundColor(paper)
        addView(bilingualLabel(french, arabic, 26, ink, true), marginParams(0, 0, 0, 24))
    }

    private fun caseColumn(archived: Boolean): View = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        val records = caseRecords.filter { it.disposed == archived }
        if (records.isEmpty()) addView(bilingualLabel("Aucun dossier", "لا توجد ملفات", 15, muted, false))
        records.forEach { record ->
            addView(LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(16), dp(14), dp(16), dp(14))
                setBackgroundColor(Color.WHITE)
                addView(numberRow(record.number))
                val parties = LinearLayout(this@MainActivity).apply {
                    orientation = LinearLayout.HORIZONTAL
                    addView(LinearLayout(this@MainActivity).apply {
                        orientation = LinearLayout.VERTICAL
                        gravity = Gravity.LEFT
                        addView(label(record.client, 20, ink, true))
                        addView(label(record.title, 13, muted, false), marginParams(0, 4, 0, 0))
                    }, LinearLayout.LayoutParams(0, -2, 1f))
                    addView(LinearLayout(this@MainActivity).apply {
                        orientation = LinearLayout.VERTICAL
                        gravity = Gravity.RIGHT
                        addView(label(record.adverse, 18, ink, true).apply { gravity = Gravity.RIGHT })
                        addView(label(record.lawyer, 13, muted, false).apply { gravity = Gravity.RIGHT }, marginParams(0, 4, 0, 0))
                    }, LinearLayout.LayoutParams(0, -2, 1f))
                }
                addView(parties, marginParams(0, 6, 0, 0))
                setOnClickListener { openCaseDetails(record) }
            }, marginParams(0, 0, 0, 10))
        }
    }

    private fun numberRow(number: String): View = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER
        addView(label("N", 18, green, true), LinearLayout.LayoutParams(0, -2, 1f))
        addView(label(number, 22, green, true).apply { gravity = Gravity.CENTER }, LinearLayout.LayoutParams(0, -2, 1f))
        addView(label("رقم", 18, green, true).apply { textDirection = View.TEXT_DIRECTION_RTL; gravity = Gravity.RIGHT }, LinearLayout.LayoutParams(0, -2, 1f))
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
        root.addView(bilingualLabel(record.title.ifBlank { "Dossier" }, "ملف ${record.number}", 23, ink, true), marginParams(20, 24, 20, 18))
        if (record.disposed) {
            root.addView(closedCaseContent(record), LinearLayout.LayoutParams(-1, 0, 1f))
            root.addView(Button(this).apply {
                text = "Restaurer    استرجاع الملف"
                textSize = 16f
                isAllCaps = false
                setTextColor(Color.WHITE)
                setBackgroundColor(green)
                setOnClickListener {
                    val index = caseRecords.indexOfFirst { it.number == record.number && it.year == record.year }
                    if (index >= 0) caseRecords[index] = record.copy(disposed = false)
                    saveLocalData()
                    currentCases = caseRecords.count { !it.disposed }
                    archivedCases = caseRecords.count { it.disposed }
                    showDashboard()
                }
            }, LinearLayout.LayoutParams(-1, dp(66)).apply { setMargins(dp(20), dp(12), dp(20), dp(24)) })
            setContentView(root)
            return
        }
        root.addView(Button(this).apply {
            text = "Modifier    تعديل"
            textSize = 16f
            isAllCaps = false
            setTextColor(Color.WHITE)
            setBackgroundColor(green)
            setOnClickListener { showEditCase(record) }
        }, LinearLayout.LayoutParams(-1, dp(66)).apply { setMargins(dp(20), 0, dp(20), dp(8)) })
        val tabs = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(dp(8), 0, dp(8), 0)
        }
        val panel = FrameLayout(this)
        val names = listOf("Infos" to "معلومات", "Mise A Jour" to "التحديثات", "Notes" to "ملاحظات")
        var selectedTab = 0
        lateinit var tabButtons: List<Button>
        tabButtons = names.mapIndexed { index, name ->
            Button(this).apply {
                text = "${name.first}\n${name.second}"
                textSize = 12f
                isAllCaps = false
                setOnClickListener { selectedTab = index; refreshCaseTab(panel, record, selectedTab, tabButtons) }
            }
        }
        tabButtons.forEach { tabs.addView(it, LinearLayout.LayoutParams(0, dp(58), 1f)) }
        root.addView(tabs)
        refreshCaseTab(panel, record, selectedTab, tabButtons)
        var downX = 0f
        panel.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> { downX = event.x; true }
                MotionEvent.ACTION_UP -> {
                    val delta = event.x - downX
                    if (kotlin.math.abs(delta) > dp(50)) {
                        selectedTab = (selectedTab + if (delta < 0) 1 else names.size - 1) % names.size
                        refreshCaseTab(panel, record, selectedTab, tabButtons)
                    }
                    true
                }
                else -> true
            }
        }
        root.addView(panel, LinearLayout.LayoutParams(-1, 0, 1f))
        if (!record.disposed) {
            root.addView(Button(this).apply {
                text = "Archiver    غلق الملف"
                textSize = 15f
                isAllCaps = false
                setTextColor(Color.WHITE)
                setBackgroundColor(green)
                setOnClickListener {
                    val index = caseRecords.indexOfFirst { it.number == record.number && it.year == record.year }
                    if (index >= 0) caseRecords[index] = record.copy(disposed = true)
                    saveLocalData()
                    currentCases = caseRecords.count { !it.disposed }
                    archivedCases = caseRecords.count { it.disposed }
                    showDashboard()
                }
            }, LinearLayout.LayoutParams(-1, dp(58)).apply { setMargins(dp(20), dp(12), dp(20), dp(24)) })
        }
        setContentView(root)
    }

    private fun closedCaseContent(record: CaseRecord): View = ScrollView(this).apply {
        val content = LinearLayout(this@MainActivity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(10), dp(20), dp(20))
            addView(bilingualLabel("Mise A Jour", "التحديثات", 18, ink, true))
            caseUpdates[caseKey(record)].orEmpty().forEach { update ->
                addView(label(update.status, 20, ink, true).apply { gravity = Gravity.CENTER }, marginParams(0, 14, 0, 0))
                addView(label(update.date, 18, muted, true).apply { gravity = Gravity.CENTER }, marginParams(0, 4, 0, 0))
                addView(label("${update.reason}    السبب", 16, muted, false).apply { gravity = Gravity.CENTER }, marginParams(0, 4, 0, 0))
            }
            addView(bilingualLabel("Délibération", "مداولة", 18, green, true), marginParams(0, 22, 0, 0))
        }
        addView(content)
    }

    private fun showEditCase(record: CaseRecord) {
        val title = EditText(this).apply { hint = "Titre / عنوان القضية"; setText(record.title) }
        val client = EditText(this).apply { hint = "Client / الزبون"; setText(record.client) }
        val phone = EditText(this).apply { hint = "Tel / هاتف"; setText(record.phone) }
        val adverse = EditText(this).apply { hint = "Adverse / الخصم"; setText(record.adverse) }
        val lawyer = EditText(this).apply { hint = "Avocat / المحامي"; setText(record.lawyer) }
        val jurisdiction = EditText(this).apply { hint = "Juridiction / الجهة"; setText(record.jurisdiction) }
        val type = EditText(this).apply { hint = "Type / النوع"; setText(record.type) }
        val form = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), 0)
            listOf(title, client, phone, adverse, lawyer, jurisdiction, type).forEach { addView(it, marginParams(0, 7, 0, 0)) }
        }
        AlertDialog.Builder(this)
            .setTitle("Modifier    تعديل")
            .setView(ScrollView(this).apply { addView(form) })
            .setNegativeButton("إلغاء", null)
            .setPositiveButton("Enregistrer / حفظ") { _, _ ->
                val index = caseRecords.indexOfFirst { it.number == record.number && it.year == record.year }
                if (index >= 0) {
                    caseRecords[index] = record.copy(title = title.text.toString(), client = client.text.toString(), phone = phone.text.toString(), adverse = adverse.text.toString(), lawyer = lawyer.text.toString(), jurisdiction = jurisdiction.text.toString(), type = type.text.toString())
                    saveLocalData()
                    showCaseDetails(caseRecords[index])
                }
            }
            .show()
    }

    private fun refreshCaseTab(panel: FrameLayout, record: CaseRecord, selected: Int, buttons: List<Button>) {
        panel.removeAllViews()
        buttons.forEachIndexed { index, button ->
            button.setTextColor(if (index == selected) Color.rgb(45, 104, 211) else muted)
            button.setBackgroundColor(if (index == selected) Color.rgb(237, 243, 255) else Color.TRANSPARENT)
        }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(20), dp(20), dp(20))
        }
        when (selected) {
            0 -> {
                listOf(
                    "N. Dossier: ${record.number}" to "رقم الملف: ${record.number}",
                    "Année: ${record.year}" to "السنة: ${record.year}",
                    "Client: ${record.client}" to "الزبون: ${record.client}",
                    "Tel: ${record.phone}" to "هاتف: ${record.phone}",
                    "Adverse: ${record.adverse}" to "الخصم: ${record.adverse}",
                    "Avocat: ${record.lawyer}" to "المحامي: ${record.lawyer}",
                    "Juridiction: ${record.jurisdiction}" to "الجهة: ${record.jurisdiction}",
                    "Type: ${record.type}" to "النوع: ${record.type}"
                ).forEach { line -> content.addView(bilingualLabel(line.first, line.second, 16, ink, false), marginParams(0, 0, 0, 14)) }
            }
            1 -> {
                content.addView(bilingualLabel("Audiences et ajournements", "الجلسات والتأجيلات", 16, ink, true))
                content.addView(bilingualLabel("${record.hearingDate.ifBlank { "Aucune date" }}", "${record.hearingDate.ifBlank { "لا يوجد تاريخ" }}", 15, muted, false), marginParams(0, 12, 0, 0))
                caseUpdates[caseKey(record)].orEmpty().forEachIndexed { index, update ->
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
                    content.addView(bilingualLabel("Client: ${record.client} · Juridiction: ${record.jurisdiction}", "الزبون: ${record.client} · الجهة: ${record.jurisdiction}", 14, muted, false), marginParams(0, 0, 0, 2))
                }
                if (!record.disposed) content.addView(Button(this).apply {
                    text = "Mettre à jour    تحديث"
                    textSize = 16f
                    isAllCaps = false
                    setTextColor(Color.WHITE)
                    setBackgroundColor(green)
                    setCompoundDrawablesWithIntrinsicBounds(android.R.drawable.ic_menu_my_calendar, 0, 0, 0)
                    setOnClickListener { showUpdateDialog(record) }
                }, LinearLayout.LayoutParams(-1, dp(66)).apply { setMargins(0, dp(18), 0, 0) })
                val reminder = caseReminders[caseKey(record)]
                content.addView(bilingualLabel("Rappel: ${reminder?.let { if (it.enabled) "Activé · ${it.leadTime}" else "Désactivé" } ?: "Désactivé"}", "التذكير: ${reminder?.let { if (it.enabled) "مفعل · ${it.leadTime}" else "غير مفعل" } ?: "غير مفعل"}", 15, ink, false), marginParams(0, 18, 0, 0))
                if (!record.disposed) content.addView(Button(this).apply {
                    text = "Rappel / تذكير"
                    textSize = 15f
                    isAllCaps = false
                    setTextColor(Color.WHITE)
                    setBackgroundColor(green)
                    setOnClickListener { showReminderDialog(record) }
                }, LinearLayout.LayoutParams(-1, dp(60)).apply { setMargins(0, dp(10), 0, 0) })
            }
            2 -> {
                content.addView(EditText(this).apply { hint = "Écrire une note / اكتب ملاحظة"; gravity = Gravity.TOP; minLines = 7 }, LinearLayout.LayoutParams(-1, dp(180)))
                if (!record.disposed) content.addView(Button(this).apply {
                    text = "Ajouter un fichier    إضافة ملف"
                    textSize = 16f
                    isAllCaps = false
                    setTextColor(Color.WHITE)
                    setBackgroundColor(green)
                    setCompoundDrawablesWithIntrinsicBounds(android.R.drawable.ic_menu_upload, 0, 0, 0)
                    setOnClickListener { startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).apply { type = "*/*"; putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("application/pdf", "application/msword", "application/vnd.openxmlformats-officedocument.wordprocessingml.document", "image/*", "video/*")); addCategory(Intent.CATEGORY_OPENABLE) }, 801) }
                }, LinearLayout.LayoutParams(-1, dp(66)).apply { setMargins(0, dp(14), 0, 0) })
            }
        }
        panel.addView(ScrollView(this).apply { addView(content) }, FrameLayout.LayoutParams(-1, -1))
    }

    private fun caseKey(record: CaseRecord) = "${record.number}-${record.year}"

    private fun showUpdateActions(record: CaseRecord, index: Int) {
        val options = arrayOf("Modifier / تعديل", "Supprimer / حذف")
        AlertDialog.Builder(this).setTitle("Mise à jour / التحديث").setItems(options) { _, selected ->
            if (selected == 0) showUpdateDialog(record, index) else {
                caseUpdates[caseKey(record)]?.removeAt(index)
                saveLocalData()
                showCaseDetails(record)
            }
        }.setNegativeButton("إلغاء", null).show()
    }

    private fun showReminderDialog(record: CaseRecord) {
        val choices = arrayOf("On / مفعل", "Off / غير مفعل")
        AlertDialog.Builder(this).setTitle("Rappel d'audience / تذكير الجلسة").setSingleChoiceItems(choices, if (caseReminders[caseKey(record)]?.enabled == true) 0 else 1) { dialog, selected ->
            if (selected == 1) {
                caseReminders[caseKey(record)] = Reminder(false, "")
                dialog.dismiss()
                showCaseDetails(record)
            } else {
                val now = java.util.Calendar.getInstance()
                DatePickerDialog(this, { _, year, month, day ->
                    TimePickerDialog(this, { _, hour, minute ->
                        val reminderTime = "%02d/%02d/%04d · %02d:%02d".format(day, month + 1, year, hour, minute)
                        caseReminders[caseKey(record)] = Reminder(true, reminderTime)
                        showCaseDetails(record)
                    }, now.get(java.util.Calendar.HOUR_OF_DAY), now.get(java.util.Calendar.MINUTE), true).show()
                }, now.get(java.util.Calendar.YEAR), now.get(java.util.Calendar.MONTH), now.get(java.util.Calendar.DAY_OF_MONTH)).show()
            }
        }.setNegativeButton("إلغاء", null).show()
    }

    private fun showUpdateDialog(record: CaseRecord, editIndex: Int? = null) {
        val date = java.util.Calendar.getInstance()
        DatePickerDialog(this, { _, year, month, day ->
            val dateText = "%02d/%02d/%04d".format(day, month + 1, year)
            AlertDialog.Builder(this).setTitle("Statut de l'audience    حالة الجلسة")
                .setItems(arrayOf("Reportée    أجلت", "Maintenue    مقررة", "Délibération    مداولة")) { _, which ->
                    val status = arrayOf("Reportée / أجلت", "Maintenue / مقررة", "Délibération / مداولة")[which]
                    val reasons = arrayOf("جواب الخصم", "جوابنا", "لإرفاق ملف الموضوع", "لإرفاق التكليف بالحضور", "للمرافعة", "لإعلان تأسيس", "لسحب التأسيس", "لسبب آخر")
                    AlertDialog.Builder(this).setTitle("Pour quoi ?    السبب؟").setItems(reasons) { _, reasonIndex ->
                        val list = caseUpdates.getOrPut(caseKey(record)) { mutableListOf() }
                        val update = CaseUpdate(dateText, status, reasons[reasonIndex])
                        if (editIndex == null) list.add(update) else list[editIndex] = update
                        saveLocalData()
                        showCaseDetails(record)
                    }.setNegativeButton("إلغاء", null).show()
                }.setNegativeButton("إلغاء", null).show()
        }, date.get(java.util.Calendar.YEAR), date.get(java.util.Calendar.MONTH), date.get(java.util.Calendar.DAY_OF_MONTH)).show()
    }

    private fun showMenu(root: FrameLayout) {
        val scrim = View(this).apply {
            setBackgroundColor(Color.argb(100, 0, 0, 0))
        }
        val drawer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(28), dp(18), dp(18))
            background = GradientDrawable().apply { setColor(Color.WHITE) }
        }
        drawer.addView(profileHeader())
        drawer.addView(menuDivider())
        val menuItems = listOf(
            "Home" to "الرئيسية",
            "Dossiers" to "ملفات",
            "Dossiers Classés" to "ملفات الأرشيف",
            "Ajouter un dossier" to "إضافة ملف",
            "Agenda" to "أجندة",
            "Sauvegarder" to "نسخ احتياطي",
            "Importer" to "استيراد",
            "Fermer Session" to "خروج"
        )
        menuItems.forEachIndexed { index, item ->
            drawer.addView(drawerItem(item.first, item.second, index == 0) {
                root.removeView(scrim)
                root.removeView(drawer)
                if (index == 0) showDashboard()
                if (index == 1) openDossiersPage()
                if (index == 2) { openDossiersPage(); showDossiersPage(true) }
                if (index == 3) showNewCaseDialog()
                if (index == 4) showAgendaPage()
                if (index == 5) exportBackup()
                if (index == 6) importBackup()
                if (index == 7) showWelcome()
            })
        }
        val footer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(0, 0, 0, dp(8))
            addView(ImageView(this@MainActivity).apply {
                setImageResource(R.drawable.maktabi_logo)
                scaleType = ImageView.ScaleType.CENTER_INSIDE
            }, LinearLayout.LayoutParams(dp(90), dp(52)))
            addView(label("Mekki Mohamed", 13, muted, true))
            addView(label("Version 1.0", 12, muted, false), marginParams(0, 4, 0, 0))
        }
        drawer.addView(View(this).apply { layoutParams = LinearLayout.LayoutParams(-1, 0, 1f) })
        drawer.addView(footer, LinearLayout.LayoutParams(-1, -2))
        root.addView(scrim, FrameLayout.LayoutParams(-1, -1))
        val drawerParams = FrameLayout.LayoutParams(dp(330), -1, Gravity.RIGHT)
        root.addView(drawer, drawerParams)
        scrim.setOnClickListener {
            root.removeView(scrim)
            root.removeView(drawer)
        }
        drawer.translationX = dp(330).toFloat()
        drawer.animate().translationX(0f).setDuration(220).start()
    }

    private fun profileHeader(): View = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        setOnClickListener { showEditProfile() }
        val avatar = FrameLayout(this@MainActivity).apply {
            layoutParams = LinearLayout.LayoutParams(dp(100), dp(96))
        }
        val profile = ImageView(this@MainActivity).apply {
            val savedPhoto = account.getString("photo", "")
            if (savedPhoto.isNullOrBlank()) setImageResource(R.drawable.profil_icon) else setImageURI(android.net.Uri.parse(savedPhoto))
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
        setBackgroundColor(if (selected) Color.rgb(237, 243, 255) else Color.TRANSPARENT)
        addView(label(french, 14, if (selected) Color.rgb(45, 104, 211) else ink, selected), LinearLayout.LayoutParams(0, -2, 1f))
        addView(label(arabic, 14, if (selected) Color.rgb(45, 104, 211) else ink, selected).apply {
            textDirection = View.TEXT_DIRECTION_RTL
            gravity = Gravity.RIGHT
        }, LinearLayout.LayoutParams(0, -2, 1f))
        setOnClickListener { action() }
        layoutParams = LinearLayout.LayoutParams(-1, dp(52)).apply { setMargins(0, dp(2), 0, dp(2)) }
    }

    private fun toast(message: String) = android.widget.Toast.makeText(this, message, android.widget.Toast.LENGTH_SHORT).show()
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
    private fun marginParams(left: Int, top: Int, right: Int, bottom: Int) = LinearLayout.LayoutParams(-1, -2).apply { setMargins(dp(left), dp(top), dp(right), dp(bottom)) }
    private fun marginWeightParams(left: Int, weight: Float) = LinearLayout.LayoutParams(0, -1, weight).apply { setMargins(dp(left), 0, 0, 0) }
}
