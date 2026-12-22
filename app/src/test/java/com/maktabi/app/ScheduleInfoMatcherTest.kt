package com.maktabi.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ScheduleInfoMatcherTest {
    @Test
    fun recognizesTiaretInBilingualAndArabicWilayaValues() {
        assertTrue(ScheduleInfoMatcher.isTiaretWilaya("14 Tiaret    تيارت"))
        assertTrue(ScheduleInfoMatcher.isTiaretWilaya("تيارت"))
        assertFalse(ScheduleInfoMatcher.isTiaretWilaya("17 Djelfa    الجلفة"))
    }

    @Test
    fun usesLocalEmploymentScheduleForTiaretOrMissingWilayaOnly() {
        assertTrue(ScheduleInfoMatcher.usesLocalEmploymentSchedule("14 Tiaret    تيارت"))
        assertTrue(ScheduleInfoMatcher.usesLocalEmploymentSchedule(""))
        assertFalse(ScheduleInfoMatcher.usesLocalEmploymentSchedule("17 Djelfa    الجلفة"))
    }

    @Test
    fun latestCaseUpdateOverridesStaleHearingDate() {
        assertEquals(
            "20/12/2026",
            ScheduleInfoMatcher.currentHearingDate(
                "19/12/2026",
                listOf("18/11/2026", "25/11/2026", "02/12/2026", "20/12/2026")
            )
        )
        assertEquals(
            "19/12/2026",
            ScheduleInfoMatcher.currentHearingDate("19/12/2026", emptyList())
        )
        assertEquals(
            null,
            ScheduleInfoMatcher.currentHearingDate("", listOf("not a date"))
        )
    }

    @Test
    fun hearingScheduledForDeliberationRemainsTheCurrentHearing() {
        val updates = listOf(
            CaseUpdate("22/12/2026", "مؤجلة", "جوابنا"),
            CaseUpdate("05/01/2027", "مؤجلة", "للمداولة")
        )

        assertTrue(ScheduleInfoMatcher.isDeliberationStatus("Délibération · Présentiel"))
        assertTrue(ScheduleInfoMatcher.isDeliberationStatus("مداولة · حضوري"))
        assertFalse(ScheduleInfoMatcher.isDeliberationStatus("مؤجلة"))
        assertEquals(
            "05/01/2027",
            ScheduleInfoMatcher.currentHearingDate(
                "22/12/2026",
                updates.filterNot { ScheduleInfoMatcher.isDeliberationStatus(it.status) }.map { it.date }
            )
        )
    }

    @Test
    fun normalizesDayMonthAndIsoDatesForScheduleLookup() {
        assertEquals("22/12/2026", ScheduleInfoMatcher.normalizeDateForSchedule("22/12/2026"))
        assertEquals("22/12/2026", ScheduleInfoMatcher.normalizeDateForSchedule("2026-12-22"))
        assertEquals(null, ScheduleInfoMatcher.normalizeDateForSchedule("2026-02-31"))
    }

    @Test
    fun usesEmploymentJudgesOnlyForTiaretAndManualNamesElsewhere() {
        assertEquals(
            "Scheduled Judge",
            ScheduleInfoMatcher.judgeNamesForWilaya("Tiaret    تيارت", listOf("Scheduled Judge"), "Manual Judge")
        )
        assertEquals(
            "Manual Judge",
            ScheduleInfoMatcher.judgeNamesForWilaya("Djelfa    الجلفة", listOf("Scheduled Judge"), "Manual Judge")
        )
        assertEquals(
            "",
            ScheduleInfoMatcher.judgeNamesForWilaya("Djelfa    الجلفة", listOf("Scheduled Judge"), "")
        )
    }

    @Test
    fun matchesPcFrenchScheduleTypeToBilingualArabicCaseType() {
        val scheduleDay = ScheduleDay(
            substituteHead = "Judge A",
            entries = listOf(
                ScheduleEntry(section = "Statut personnel", time = "09:30", room = "Salle 2")
            )
        )

        val matchingIndices = ScheduleInfoMatcher.matchingEntryIndices(
            scheduleDay,
            "Statut personnel    أحوال شخصية"
        )

        assertEquals(listOf(0), matchingIndices)
        assertEquals("Judge A", scheduleDay.substituteHead)
        assertEquals("09:30", scheduleDay.entries[matchingIndices.single()].time)
        assertEquals("Salle 2", scheduleDay.entries[matchingIndices.single()].room)
    }

    @Test
    fun matchesBilingualFamilyCaseToLocalCourScheduleEntry() {
        val scheduleDay = ScheduleDay(
            panel = "Judge A",
            panel2 = "Judge B",
            entries = listOf(
                ScheduleEntry(section = "شؤون الأسرة", time = "09:00", room = "القاعة 01"),
                ScheduleEntry(section = "اجتماعي", time = "13:00", room = "القاعة 02")
            )
        )

        val matchingIndices = ScheduleInfoMatcher.matchingEntryIndices(
            scheduleDay,
            "Affaires familiales    شؤون الأسرة"
        )

        assertEquals(listOf(0), matchingIndices)
        assertEquals("09:00", scheduleDay.entries[matchingIndices.single()].time)
        assertEquals("القاعة 01", scheduleDay.entries[matchingIndices.single()].room)
        assertEquals(
            "Judge A, Judge B",
            ScheduleInfoMatcher.judgeNamesForWilaya("", listOf(scheduleDay.panel, scheduleDay.panel2), "")
        )
    }

    @Test
    fun usesSinglePopulatedEntryWhenTypeLabelDoesNotMatch() {
        val scheduleDay = ScheduleDay(
            substituteHead = "Judge B",
            entries = listOf(ScheduleEntry(section = "Civil", time = "10:00", room = "Room 1"))
        )

        assertEquals(listOf(0), ScheduleInfoMatcher.matchingEntryIndices(scheduleDay, "Autres"))
    }

    @Test
    fun doesNotGuessWhenUnmatchedScheduleHasMultiplePopulatedEntries() {
        val scheduleDay = ScheduleDay(
            entries = listOf(
                ScheduleEntry(section = "Civil", time = "09:00", room = "Room 1"),
                ScheduleEntry(section = "Commercial", time = "11:00", room = "Room 2")
            )
        )

        assertTrue(ScheduleInfoMatcher.matchingEntryIndices(scheduleDay, "Autres").isEmpty())
    }

    @Test
    fun matchesPcFamilyAndUrgentCaseTypes() {
        assertEquals(
            ScheduleInfoMatcher.typeKey("أحوال شخصية"),
            ScheduleInfoMatcher.typeKey("شؤون الأسرة")
        )
        assertEquals(
            ScheduleInfoMatcher.typeKey("استعجالي"),
            ScheduleInfoMatcher.typeKey("استعجالي عادي")
        )
        assertEquals(
            ScheduleInfoMatcher.typeKey("استعجالي شؤون الأسرة"),
            ScheduleInfoMatcher.typeKey("Référé familial")
        )
        assertEquals(
            ScheduleInfoMatcher.typeKey("استعجالي تجاري"),
            ScheduleInfoMatcher.typeKey("Référé commercial")
        )
        assertEquals(
            ScheduleInfoMatcher.typeKey("استعجالي اجتماعي"),
            ScheduleInfoMatcher.typeKey("Référé social")
        )
        assertTrue(
            ScheduleInfoMatcher.typeKey("استعجالي") !=
                ScheduleInfoMatcher.typeKey("استعجالي اجتماعي")
        )
    }

    @Test
    fun matchesEachPcUrgentScheduleEntryToItsOwnCaseType() {
        val scheduleDay = ScheduleDay(
            entries = listOf(
                ScheduleEntry(section = "استعجالي عادي", time = "09:00"),
                ScheduleEntry(section = "استعجالي شؤون الأسرة", time = "10:00"),
                ScheduleEntry(section = "استعجالي تجاري", time = "11:00"),
                ScheduleEntry(section = "استعجالي اجتماعي", time = "12:00")
            )
        )

        assertEquals(listOf(0), ScheduleInfoMatcher.matchingEntryIndices(scheduleDay, "استعجالي عادي"))
        assertEquals(listOf(1), ScheduleInfoMatcher.matchingEntryIndices(scheduleDay, "استعجالي شؤون الأسرة"))
        assertEquals(listOf(2), ScheduleInfoMatcher.matchingEntryIndices(scheduleDay, "استعجالي تجاري"))
        assertEquals(listOf(3), ScheduleInfoMatcher.matchingEntryIndices(scheduleDay, "استعجالي اجتماعي"))
    }

    @Test
    fun matchesPcScheduleBranchLabelsWithZeroPaddedNumbers() {
        val scheduleDay = ScheduleDay(
            entries = listOf(
                ScheduleEntry(section = "شؤون الأسرة فرع 03", time = "09:00", room = "القاعة 01"),
                ScheduleEntry(section = "جنح قرع 02", time = "09:00", room = "القاعة 02")
            )
        )

        assertEquals(listOf(0), ScheduleInfoMatcher.matchingEntryIndices(scheduleDay, "أحوال شخصية"))
        assertEquals(listOf(1), ScheduleInfoMatcher.matchingEntryIndices(scheduleDay, "جنح"))
    }

    @Test
    fun matchesFamilyPropertyAndMisdemeanorCasesAcrossBranches() {
        val scheduleDay = ScheduleDay(
            entries = listOf(
                ScheduleEntry(section = "شؤون الأسرة فرع 1"),
                ScheduleEntry(section = "أحوال شخصية2"),
                ScheduleEntry(section = "عقاري فرع 1"),
                ScheduleEntry(section = "عقاري فرع 2"),
                ScheduleEntry(section = "جنح فرع 1"),
                ScheduleEntry(section = "جنح فرع 3")
            )
        )

        assertEquals(listOf(0, 1), ScheduleInfoMatcher.matchingEntryIndices(scheduleDay, "أحوال شخصية"))
        assertEquals(listOf(2, 3), ScheduleInfoMatcher.matchingEntryIndices(scheduleDay, "عقاري"))
        assertEquals(listOf(4, 5), ScheduleInfoMatcher.matchingEntryIndices(scheduleDay, "جنح"))
    }

    @Test
    fun parsesAppealPartyRolesWithoutKeepingRoleInDisplayName() {
        assertEquals(
            listOf(
                AppealParty("Client Name", "appellant"),
                AppealParty("Other Party", "respondent")
            ),
            AppealPartyParser.parse("Client Name (Appelant) || Other Party (مستأنف ضده)", "appellant")
        )
        assertEquals(
            listOf(AppealParty("Plain Name", "respondent")),
            AppealPartyParser.parse("Plain Name", "respondent")
        )
    }

    @Test
    fun preservesMultiwordPartyNamesAndGroupsBySelectedRole() {
        val groups = AppealPartyParser.groupByRole(
            listOf(
                AppealParty("عبد الرحمن بن صالح", "respondent"),
                AppealParty("محمد أمين", "appellant")
            ),
            appellantLabel = "مستأنف",
            respondentLabel = "مستأنف ضده"
        )

        assertEquals(listOf("محمد أمين (مستأنف)"), groups.appellants)
        assertEquals(listOf("عبد الرحمن بن صالح (مستأنف ضده)"), groups.respondents)
        assertEquals(
            listOf(AppealParty("عبد الرحمن بن صالح", "respondent")),
            AppealPartyParser.parse(groups.respondents.single(), "appellant")
        )
    }

    @Test
    fun civilAppealDeadlineCoversRequestedCaseTypesAndWaitsForNotificationWhenAbsent() {
        val types = listOf("إداري", "عقاري", "مدني", "شؤون الأسرة", "تجاري", "اجتماعي")
        types.forEach { type ->
            assertTrue(AppealDeadlineRules.isCivilAppealCase(type, "Tribunal    محكمة"))
            assertTrue(AppealDeadlineRules.isCivilAppealCase(type, "Cour    مجلس"))
        }
        assertFalse(AppealDeadlineRules.isCivilAppealCase("جنح", "Tribunal    محكمة"))
        assertFalse(AppealDeadlineRules.isCivilAppealCase("مدني", "Cour suprême    المحكمة العليا"))

        assertNull(AppealDeadlineRules.countdownStartDate("10/01/2026", "", true))
        assertEquals(
            "15/01/2026",
            AppealDeadlineRules.countdownStartDate("10/01/2026", "15/01/2026", true)
        )
        assertEquals(
            "10/01/2026",
            AppealDeadlineRules.countdownStartDate("10/01/2026", "", false)
        )
        assertEquals(
            "09/02/2026",
            AppealDeadlineRules.formatDate(
                AppealDeadlineRules.deadline("10/01/2026", "", false, 30)!!
            )
        )
        assertNull(AppealDeadlineRules.deadline("10/01/2026", "", true, 30))
        assertEquals(
            "12/02/2026",
            AppealDeadlineRules.formatDate(
                AppealDeadlineRules.deadline("10/01/2026", "13/01/2026", true, 30)!!
            )
        )
    }
}
