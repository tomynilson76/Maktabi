package com.maktabi.app

import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

internal object FirestoreSyncMerge {
    private const val CONFLICT_ARCHIVE_KEY = "syncConflictArchive"
    private object Missing

    fun merge(
        local: Map<String, Any>,
        cloud: Map<String, Any>,
        deviceId: String
    ): Map<String, Any> {
        val conflicts = linkedMapOf<String, JSONObject>()
        val merged = linkedMapOf<String, Any>()
        val keys = (cloud.keys + local.keys).toSortedSet()

        keys.filter { it != CONFLICT_ARCHIVE_KEY }.forEach { key ->
            val localValue = local[key]
            val cloudValue = cloud[key]
            merged[key] = when {
                localValue == null -> cloudValue!!
                cloudValue == null -> localValue
                equivalent(localValue, cloudValue) -> cloudValue
                else -> mergeValue(key, key, localValue, cloudValue, deviceId, conflicts)
            }
        }

        val existingConflicts = JSONArray()
        listOf(local[CONFLICT_ARCHIVE_KEY], cloud[CONFLICT_ARCHIVE_KEY]).forEach { value ->
            if (value is String) {
                parseArray(value)?.let { array ->
                    for (index in 0 until array.length()) addUnique(existingConflicts, array.get(index))
                }
            }
        }
        conflicts.values.forEach { addUnique(existingConflicts, it) }
        if (existingConflicts.length() > 0) {
            merged[CONFLICT_ARCHIVE_KEY] = existingConflicts.toString()
        }
        return merged
    }

    fun mergeLocalChanges(
        base: Map<String, Any>,
        local: Map<String, Any>,
        cloud: Map<String, Any>,
        deviceId: String
    ): Map<String, Any> {
        val conflicts = linkedMapOf<String, JSONObject>()
        val merged = linkedMapOf<String, Any>()
        val keys = (base.keys + local.keys + cloud.keys).toSortedSet()

        keys.filter { it != CONFLICT_ARCHIVE_KEY }.forEach { key ->
            val value = mergeLocalValue(
                key,
                key,
                base[key] ?: Missing,
                local[key] ?: Missing,
                cloud[key] ?: Missing,
                deviceId,
                conflicts
            )
            if (value !== Missing) merged[key] = value
        }

        val existingConflicts = JSONArray()
        listOf(local[CONFLICT_ARCHIVE_KEY], cloud[CONFLICT_ARCHIVE_KEY]).forEach { value ->
            if (value is String) {
                parseArray(value)?.let { array ->
                    for (index in 0 until array.length()) addUnique(existingConflicts, array.get(index))
                }
            }
        }
        conflicts.values.forEach { addUnique(existingConflicts, it) }
        if (existingConflicts.length() > 0) {
            merged[CONFLICT_ARCHIVE_KEY] = existingConflicts.toString()
        }
        return merged
    }

    private fun mergeLocalValue(
        preference: String,
        path: String,
        base: Any,
        local: Any,
        cloud: Any,
        deviceId: String,
        conflicts: MutableMap<String, JSONObject>
    ): Any {
        if (equivalentState(local, base)) return cloud
        if (equivalentState(cloud, base)) return local
        if (equivalentState(local, cloud)) return local

        val localJson = (local as? String)?.let(::parseJson)
        val cloudJson = (cloud as? String)?.let(::parseJson)
        val baseJson = (base as? String)?.let(::parseJson)
        if (localJson != null &&
            cloudJson != null &&
            localJson::class == cloudJson::class &&
            (base === Missing || baseJson?.let { it::class == localJson::class } == true)
        ) {
            val jsonBase = if (base === Missing) Missing else requireNotNull(baseJson)
            return mergeLocalJson(
                preference,
                path,
                jsonBase,
                localJson,
                cloudJson,
                deviceId,
                conflicts
            ).toString()
        }

        recordLocalConflict(preference, path, local, cloud, deviceId, conflicts)
        return local
    }

    private fun mergeLocalJson(
        preference: String,
        path: String,
        base: Any,
        local: Any,
        cloud: Any,
        deviceId: String,
        conflicts: MutableMap<String, JSONObject>
    ): Any = when {
        local is JSONObject && cloud is JSONObject -> {
            val baseObject = base as? JSONObject
            val keys = (baseObject?.keys()?.asSequence()?.toList().orEmpty() +
                local.keys().asSequence().toList() +
                cloud.keys().asSequence().toList()).toSortedSet()
            JSONObject().apply {
                keys.forEach { key ->
                    val value = mergeLocalValue(
                        preference,
                        "$path.$key",
                        baseObject?.takeIf { it.has(key) }?.get(key) ?: Missing,
                        local.takeIf { it.has(key) }?.get(key) ?: Missing,
                        cloud.takeIf { it.has(key) }?.get(key) ?: Missing,
                        deviceId,
                        conflicts
                    )
                    if (value !== Missing) put(key, value)
                }
            }
        }
        local is JSONArray && cloud is JSONArray -> {
            val baseItems = (base as? JSONArray)?.let { arrayItems(preference, it) }.orEmpty()
            val localItems = arrayItems(preference, local)
            val cloudItems = arrayItems(preference, cloud)
            val ids = (baseItems.keys + localItems.keys + cloudItems.keys).distinct()
            JSONArray().apply {
                ids.forEach { id ->
                    val value = mergeLocalValue(
                        preference,
                        "$path[$id]",
                        baseItems[id] ?: Missing,
                        localItems[id] ?: Missing,
                        cloudItems[id] ?: Missing,
                        deviceId,
                        conflicts
                    )
                    if (value !== Missing) put(value)
                }
            }
        }
        else -> local
    }

    private fun arrayItems(preference: String, array: JSONArray): LinkedHashMap<String, Any> {
        val occurrences = mutableMapOf<String, Int>()
        return linkedMapOf<String, Any>().apply {
            for (index in 0 until array.length()) {
                val value = array.get(index)
                val identity = itemIdentity(preference, value)
                val occurrence = occurrences.getOrDefault(identity, 0)
                occurrences[identity] = occurrence + 1
                put("$identity#$occurrence", value)
            }
        }
    }

    private fun equivalentState(first: Any, second: Any): Boolean =
        if (first === Missing || second === Missing) first === second else equivalent(first, second)

    private fun recordLocalConflict(
        preference: String,
        path: String,
        local: Any,
        cloud: Any,
        deviceId: String,
        conflicts: MutableMap<String, JSONObject>
    ) {
        fun valueForArchive(value: Any): Any =
            if (value === Missing) JSONObject.NULL else canonical(value)

        val entry = JSONObject()
            .put("preference", preference)
            .put("path", path)
            .put("deviceId", deviceId)
            .put("local", valueForArchive(local))
            .put("cloud", valueForArchive(cloud))
        conflicts[canonical(entry)] = entry
    }

    private fun mergeValue(
        preference: String,
        path: String,
        local: Any,
        cloud: Any,
        deviceId: String,
        conflicts: MutableMap<String, JSONObject>
    ): Any {
        if (local is String && cloud is String) {
            val localJson = parseJson(local)
            val cloudJson = parseJson(cloud)
            if (localJson != null && cloudJson != null && localJson::class == cloudJson::class) {
                return mergeJson(preference, path, localJson, cloudJson, deviceId, conflicts).toString()
            }
        }
        recordConflict(preference, path, local, cloud, deviceId, conflicts)
        return cloud
    }

    private fun mergeJson(
        preference: String,
        path: String,
        local: Any,
        cloud: Any,
        deviceId: String,
        conflicts: MutableMap<String, JSONObject>
    ): Any = when {
        local is JSONObject && cloud is JSONObject -> {
            val result = JSONObject()
            val keys = (cloud.keys().asSequence().toList() + local.keys().asSequence().toList()).toSortedSet()
            keys.forEach { key ->
                val localHasKey = local.has(key)
                val cloudHasKey = cloud.has(key)
                when {
                    !localHasKey -> result.put(key, cloud.get(key))
                    !cloudHasKey -> result.put(key, local.get(key))
                    equivalent(local.get(key), cloud.get(key)) -> result.put(key, cloud.get(key))
                    else -> result.put(
                        key,
                        mergeJson(
                            preference,
                            "$path.$key",
                            local.get(key),
                            cloud.get(key),
                            deviceId,
                            conflicts
                        )
                    )
                }
            }
            result
        }
        local is JSONArray && cloud is JSONArray ->
            mergeArrays(preference, path, local, cloud, deviceId, conflicts)
        else -> {
            recordConflict(preference, path, local, cloud, deviceId, conflicts)
            cloud
        }
    }

    private fun mergeArrays(
        preference: String,
        path: String,
        local: JSONArray,
        cloud: JSONArray,
        deviceId: String,
        conflicts: MutableMap<String, JSONObject>
    ): JSONArray {
        val result = JSONArray()
        val cloudById = linkedMapOf<String, Any>()
        for (index in 0 until cloud.length()) {
            val value = cloud.get(index)
            val id = itemIdentity(preference, value)
            cloudById[id] = value
            result.put(value)
        }
        val resultIds = cloudById.keys.toMutableSet()
        for (index in 0 until local.length()) {
            val value = local.get(index)
            val id = itemIdentity(preference, value)
            val cloudValue = cloudById[id]
            if (cloudValue == null) {
                if (resultIds.add(id)) result.put(value)
            } else if (!equivalent(value, cloudValue)) {
                recordConflict(preference, "$path[$id]", value, cloudValue, deviceId, conflicts)
            }
        }
        return result
    }

    private fun itemIdentity(preference: String, value: Any): String {
        val item = value as? JSONObject ?: return canonical(value)
        val fields = when (preference) {
            "cases", "complaints" -> listOf("number", "year")
            "recoursAudiences" -> listOf("id")
            "activityReminders" -> listOf("id")
            "criminalCycleArchives" -> listOf("id")
            "caseAttachments" -> listOf("name", "type")
            "lawDocuments" -> listOf("title")
            else -> if (item.has("id")) listOf("id") else emptyList()
        }
        if (fields.isEmpty() || fields.any { !item.has(it) }) return canonical(item)
        return fields.joinToString("|") { item.optString(it) }
    }

    private fun recordConflict(
        preference: String,
        path: String,
        local: Any,
        cloud: Any,
        deviceId: String,
        conflicts: MutableMap<String, JSONObject>
    ) {
        val entry = JSONObject()
            .put("preference", preference)
            .put("path", path)
            .put("deviceId", deviceId)
            .put("local", canonical(local))
            .put("cloud", canonical(cloud))
        conflicts[canonical(entry)] = entry
    }

    private fun addUnique(target: JSONArray, value: Any) {
        val signature = canonical(value)
        for (index in 0 until target.length()) {
            if (canonical(target.get(index)) == signature) return
        }
        target.put(value)
    }

    private fun equivalent(first: Any, second: Any): Boolean = canonical(first) == canonical(second)

    private fun canonical(value: Any): String = when (value) {
        is JSONObject -> {
            val sorted = JSONObject()
            value.keys().asSequence().toList().sorted().forEach { key -> sorted.put(key, value.get(key)) }
            sorted.toString()
        }
        is JSONArray -> {
            val values = (0 until value.length()).map { canonical(value.get(it)) }
            JSONArray(values).toString()
        }
        else -> value.toString()
    }

    private fun parseJson(value: String): Any? = try {
        when (value.trim().firstOrNull()) {
            '{' -> JSONObject(value)
            '[' -> JSONArray(value)
            else -> null
        }
    } catch (_: JSONException) {
        null
    }

    private fun parseArray(value: String): JSONArray? = try {
        JSONArray(value)
    } catch (_: JSONException) {
        null
    }
}
