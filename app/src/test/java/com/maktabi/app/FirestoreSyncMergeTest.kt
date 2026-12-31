package com.maktabi.app

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FirestoreSyncMergeTest {
    @Test
    fun mergesDistinctRecordsAndArchivesConflictingEditsWithoutLosingEitherVersion() {
        val local = mapOf(
            "cases" to """[
                {"number":"10","year":"26","title":"Local edit"},
                {"number":"11","year":"26","title":"Local only"}
            ]""",
            "activityReminders" to """[{"id":"reminder-local","text":"Local reminder"}]"""
        )
        val cloud = mapOf(
            "cases" to """[
                {"number":"10","year":"26","title":"Cloud edit"},
                {"number":"12","year":"26","title":"Cloud only"}
            ]""",
            "activityReminders" to """[{"id":"reminder-cloud","text":"Cloud reminder"}]"""
        )

        val merged = FirestoreSyncMerge.merge(local, cloud, "device-local")
        val cases = JSONArray(merged.getValue("cases") as String)

        assertEquals(3, cases.length())
        assertEquals("Cloud edit", cases.getJSONObject(0).getString("title"))
        assertEquals("Cloud only", cases.getJSONObject(1).getString("title"))
        assertEquals("Local only", cases.getJSONObject(2).getString("title"))
        assertEquals(
            2,
            JSONArray(merged.getValue("activityReminders") as String).length()
        )

        val archive = JSONArray(merged.getValue("syncConflictArchive") as String)
        assertEquals(1, archive.length())
        val conflict = archive.getJSONObject(0)
        assertEquals("cases", conflict.getString("preference"))
        assertTrue(conflict.getString("local").contains("Local edit"))
        assertTrue(conflict.getString("cloud").contains("Cloud edit"))
    }

    @Test
    fun mergesObjectFieldsAndKeepsExistingConflictArchive() {
        val previous = JSONArray().put(
            JSONObject()
                .put("preference", "old")
                .put("path", "old.field")
                .put("deviceId", "old-device")
                .put("local", "old local")
                .put("cloud", "old cloud")
        ).toString()
        val local = mapOf(
            "caseNotes" to """{"10-26":"Local note","11-26":"Other note"}""",
            "syncConflictArchive" to previous
        )
        val cloud = mapOf(
            "caseNotes" to """{"10-26":"Cloud note","12-26":"Remote note"}""",
            "syncConflictArchive" to previous
        )

        val merged = FirestoreSyncMerge.merge(local, cloud, "device")
        val notes = JSONObject(merged.getValue("caseNotes") as String)
        val archive = JSONArray(merged.getValue("syncConflictArchive") as String)

        assertEquals("Cloud note", notes.getString("10-26"))
        assertEquals("Other note", notes.getString("11-26"))
        assertEquals("Remote note", notes.getString("12-26"))
        assertEquals(2, archive.length())
    }

    @Test
    fun localChangesWinAgainstTheirBaseWhileRemoteChangesAndDeletesMerge() {
        val base = mapOf(
            "cases" to """[
                {"number":"10","year":"26","title":"Original"},
                {"number":"20","year":"26","title":"Delete locally"}
            ]""",
            "updates" to """{"10-26":[{"date":"01/01/2026","status":"Hearing","reason":"Old"}]}"""
        )
        val local = mapOf(
            "cases" to """[
                {"number":"10","year":"26","title":"Local edit"},
                {"number":"30","year":"26","title":"Local addition"}
            ]""",
            "updates" to """{}"""
        )
        val cloud = mapOf(
            "cases" to """[
                {"number":"10","year":"26","title":"Cloud edit"},
                {"number":"20","year":"26","title":"Delete locally"},
                {"number":"12","year":"26","title":"Remote addition"}
            ]""",
            "updates" to """{"10-26":[{"date":"02/01/2026","status":"Hearing","reason":"Remote update"}]}"""
        )

        val merged = FirestoreSyncMerge.mergeLocalChanges(base, local, cloud, "device-local")
        val cases = JSONArray(merged.getValue("cases") as String)
        val casesByNumber = (0 until cases.length())
            .map(cases::getJSONObject)
            .associateBy { it.getString("number") }
        val updates = JSONObject(merged.getValue("updates") as String)
        val archive = JSONArray(merged.getValue("syncConflictArchive") as String)

        assertEquals(setOf("10", "12", "30"), casesByNumber.keys)
        assertEquals("Local edit", casesByNumber.getValue("10").getString("title"))
        assertEquals("Remote addition", casesByNumber.getValue("12").getString("title"))
        assertTrue(!updates.has("10-26"))
        assertTrue(archive.length() > 0)
    }
}
