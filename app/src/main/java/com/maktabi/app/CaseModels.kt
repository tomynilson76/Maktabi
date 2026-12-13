package com.maktabi.app

import java.util.Locale

/**
 * Pure data models extracted from MainActivity (fields and defaults unchanged).
 */

data class CaseRecord(val number: String, val year: String, val title: String, val client: String, val phone: String, val adverse: String, val lawyer: String, val jurisdiction: String, val type: String, val disposed: Boolean = false, val hearingDate: String = "", val birthday: String = "", val father: String = "", val mother: String = "", val adverseFirst: String = "", val adverseLast: String = "", val adverseStatus: String = "", val indexNumber: String = "", val indexYear: String = "", val wilaya: String = "", val daira: String = "", val commune: String = "", val address: String = "", val articleText: String = "")

data class CaseUpdate(val date: String, val status: String, val reason: String)
data class Reminder(val enabled: Boolean, val leadTime: String)
data class ActivityReminder(val text: String, val dateTime: String, val enabled: Boolean = true)
data class LawDocument(val title: String, val uri: String)
data class CaseAttachment(val name: String, val uri: String, val type: String)
data class SharedPost(val text: String, val uri: String, val type: String)
data class Payment(val client: String, val caseNumber: String, val caseYear: String, val indexNumber: String, val indexYear: String, val amount: Long, val paidAmounts: List<Long>)
data class Expense(val purpose: String, val amount: Long)
data class ScheduleEntry(val section: String = "", val section2: String = "", val time: String = "", val room: String = "", val panel: String = "", val panel2: String = "", val panel3: String = "", val substituteHead: String = "", val substitute: String = "", val section3: String = "", val section4: String = "", val timeMode: String = "", val clockTime: String = "")
data class ScheduleDay(val panel: String = "", val panel2: String = "", val panel3: String = "", val substituteHead: String = "", val substitute: String = "", val entries: List<ScheduleEntry> = emptyList())
data class CriminalEntry(
    val accused: String = "",
    val status: String = "",
    val charge: String = "",
    val accusedStatuses: List<String> = emptyList(),
    val id: String = java.util.UUID.randomUUID().toString()
)

val algeriaWilayas = listOf(
    "01 Adrar    أدرار", "02 Chlef    الشلف", "03 Laghouat    الأغواط", "04 Oum El Bouaghi    أم البواغي", "05 Batna    باتنة", "06 Béjaïa    بجاية", "07 Biskra    بسكرة", "08 Béchar    بشار", "09 Blida    البليدة", "10 Bouira    البويرة", "11 Tamanrasset    تمنراست", "12 Tébessa    تبسة", "13 Tlemcen    تلمسان", "14 Tiaret    تيارت", "15 Tizi Ouzou    تيزي وزو", "16 Alger    الجزائر", "17 Djelfa    الجلفة", "18 Jijel    جيجل", "19 Sétif    سطيف", "20 Saïda    سعيدة", "21 Skikda    سكيكدة", "22 Sidi Bel Abbès    سيدي بلعباس", "23 Annaba    عنابة", "24 Guelma    قالمة", "25 Constantine    قسنطينة", "26 Médéa    المدية", "27 Mostaganem    مستغانم", "28 M'Sila    المسيلة", "29 Mascara    معسكر", "30 Ouargla    ورقلة", "31 Oran    وهران", "32 El Bayadh    البيض", "33 Illizi    إيليزي", "34 Bordj Bou Arréridj    برج بوعريريج", "35 Boumerdès    بومرداس", "36 El Tarf    الطارف", "37 Tindouf    تندوف", "38 Tissemsilt    تيسمسilt", "39 El Oued    الوادي", "40 Khenchela    خنشلة", "41 Souk Ahras    سوق أهراس", "42 Tipaza    تيبازة", "43 Mila    ميلة", "44 Aïn Defla    عين الدفلى", "45 Naâma    النعامة", "46 Aïn Témouchent    عين تموشنت", "47 Ghardaïa    غرداية", "48 Relizane    غليزان", "49 Timimoun    تيميمون", "50 Bordj Badji Mokhtar    برج باجي مختار", "51 Ouled Djellal    أولاد جلال", "52 Béni Abbès    بني عباس", "53 In Salah    عين صالح", "54 In Guezzam    عين قزام", "55 Touggourt    تقرت", "56 Djanet    جانت", "57 El Meghaier    المغير", "58 El Meniaa    المنيعة"
)

fun String.normalizedLawTitle(): String = trim()
    .lowercase(Locale.ROOT)
    .replace("أ", "ا")
    .replace("إ", "ا")
    .replace("آ", "ا")
    .replace("ؤ", "و")
    .replace("ئ", "ي")
    .replace("ى", "ي")
    .replace(Regex("[ـًٌٍَُِّْٱٲٳ]"), "")
    .replace(Regex("[\\p{M}\\u064B-\\u065F\\u0670]"), "")
    .replace(Regex("\\s+"), " ")
