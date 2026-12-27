package com.maktabi.app

import java.nio.charset.StandardCharsets

internal object FirestoreSyncCodec {
    // Re-enable only after the Firebase Storage bucket and rules are available.
    private const val FILE_SYNC_ENABLED = false
    val localOnlyKeys = setOf(
        "email",
        "password",
        "remember",
        "scheduledNotificationAlarmIds",
        "syncFileMap"
    )
    val sensitiveLocalKeys = setOf("digitalPlatformPassword")
    private val fileBackedKeys = setOf("caseAttachments", "complaintAttachments", "lawDocuments", "sharedPosts", "customTopBackground")
    val pausedFileKeys = if (FILE_SYNC_ENABLED) emptySet() else fileBackedKeys
    val excludedPreferenceKeys = localOnlyKeys + sensitiveLocalKeys + pausedFileKeys
    private val localFileReference = Regex("""(?:content|internal|file)://""")

    private const val MAX_DOCUMENT_BYTES = 800_000

    fun encode(values: Map<String, *>): Map<String, Any> {
        val result = linkedMapOf<String, Any>()
        values.toSortedMap().forEach { (key, value) ->
            if (key in excludedPreferenceKeys) return@forEach
            if (key in fileBackedKeys && value is String && localFileReference.containsMatchIn(value)) {
                throw IllegalArgumentException("Saved files need cloud-storage sync before they can be shared across devices.")
            }
            result[key] = encodeValue(key, value)
        }
        val size = result.entries.sumOf { (key, value) ->
            key.toByteArray(StandardCharsets.UTF_8).size + estimateValueSize(value) + 32
        }
        if (size > MAX_DOCUMENT_BYTES) {
            throw IllegalArgumentException("Account data exceeds Firestore's safe document size.")
        }
        return result
    }

    fun decode(value: Any?): Map<String, Any> {
        val encoded = value as? Map<*, *>
            ?: throw IllegalArgumentException("The cloud account data is invalid.")
        val result = linkedMapOf<String, Any>()
        encoded.toSortedMap(compareBy { it.toString() }).forEach { (keyValue, itemValue) ->
            val key = keyValue as? String
                ?: throw IllegalArgumentException("The cloud account contains an invalid key.")
            if (key in sensitiveLocalKeys) return@forEach
            if (key in pausedFileKeys) return@forEach
            if (key in localOnlyKeys) {
                throw IllegalArgumentException("The cloud account contains a device-only key.")
            }
            if (            result.put(key, decodeValue(key, itemValue)) != null) {
                throw IllegalArgumentException("The cloud account contains a duplicate key.")
            }
        }
        return result
    }

    private fun encodeValue(key: String, value: Any?): Map<String, Any> {
        val type: String
        val encoded: Any = when (value) {
            is String -> {
                type = "string"
                value
            }
            is Boolean -> {
                type = "boolean"
                value
            }
            is Int -> {
                type = "int"
                value.toString()
            }
            is Long -> {
                type = "long"
                value.toString()
            }
            is Float -> {
                type = "float"
                value.toString()
            }
            is Set<*> -> {
                type = "string_set"
                value.map {
                    it as? String ?: throw IllegalArgumentException("Saved preference '$key' contains a non-string set value.")
                }.sorted()
            }
            null -> throw IllegalArgumentException("Saved preference '$key' has no value.")
            else -> throw IllegalArgumentException("Saved preference '$key' has an unsupported value type.")
        }
        return mapOf("type" to type, "value" to encoded)
    }

    private fun decodeValue(key: String, value: Any?): Any {
        val encoded = value as? Map<*, *>
            ?: throw IllegalArgumentException("The cloud account contains an invalid preference '$key'.")
        val type = encoded["type"] as? String
            ?: throw IllegalArgumentException("The cloud account contains an invalid preference type.")
        val raw = encoded["value"]
        return when (type) {
            "string" -> raw as? String
                ?: throw IllegalArgumentException("A cloud string preference is invalid.")
            "boolean" -> raw as? Boolean
                ?: throw IllegalArgumentException("A cloud boolean preference is invalid.")
            "int" -> (raw as? String)?.toIntOrNull()
                ?: throw IllegalArgumentException("A cloud integer preference is invalid.")
            "long" -> (raw as? String)?.toLongOrNull()
                ?: throw IllegalArgumentException("A cloud long preference is invalid.")
            "float" -> (raw as? String)?.toFloatOrNull()
                ?: throw IllegalArgumentException("A cloud float preference is invalid.")
            "string_set" -> {
                val values = raw as? List<*>
                    ?: throw IllegalArgumentException("A cloud string-set preference is invalid.")
                values.map {
                    it as? String ?: throw IllegalArgumentException("A cloud string-set preference is invalid.")
                }.toMutableSet()
            }
            else -> throw IllegalArgumentException("The cloud account contains an unsupported preference type.")
        }
    }

    private fun estimateValueSize(value: Any?): Int = when (value) {
        is String -> value.toByteArray(StandardCharsets.UTF_8).size
        is Boolean -> 8
        is List<*> -> value.sumOf { item ->
            estimateValueSize(item) + 8
        }
        is Map<*, *> -> value.entries.sumOf { (key, item) ->
            estimateValueSize(key) + estimateValueSize(item) + 16
        }
        else -> 16
    }
}
