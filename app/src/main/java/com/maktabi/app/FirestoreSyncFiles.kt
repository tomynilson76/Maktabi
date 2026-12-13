package com.maktabi.app

import android.content.Context
import android.net.Uri
import com.google.android.gms.tasks.Task
import com.google.android.gms.tasks.Tasks
import com.google.firebase.storage.FirebaseStorage
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.security.MessageDigest

internal class FirestoreSyncFiles(
    context: Context,
    private val userId: String,
    deviceId: String,
    private val storage: FirebaseStorage = FirebaseStorage.getInstance()
) {
    private val appContext = context.applicationContext
    private val userIdSegment = userId.replace(Regex("[^A-Za-z0-9_-]"), "_")
    private val deviceIdSegment = deviceId.replace(Regex("[^A-Za-z0-9_-]"), "_")
    private val uploadedPaths = mutableSetOf<String>()

    fun localSnapshot(values: Map<String, *>): Map<String, Any> =
        FirestoreSyncCodec.decode(FirestoreSyncCodec.encode(transformFilePreferences(values) { uri, _ ->
            existingCloudReference(values, uri) ?: when {
                uri.startsWith(LOCAL_INTERNAL_PREFIX) -> storageUri(storagePath(uri.removePrefix(LOCAL_INTERNAL_PREFIX)))
                uri.startsWith(LOCAL_CONTENT_PREFIX) -> storageUri(storagePath(uri))
                uri.startsWith(CLOUD_PREFIX) -> uri.also { validateStoragePath(it.removePrefix(CLOUD_PREFIX)) }
                else -> uri
            }
        }))

    fun uploadSnapshot(values: Map<String, *>): Task<Map<String, Any>> {
        val uploads = linkedMapOf<String, Uri>()
        val encodedValues = transformFilePreferences(values) { uri, _ ->
            existingCloudReference(values, uri) ?: when {
                uri.startsWith(LOCAL_INTERNAL_PREFIX) -> {
                    val name = safeFileName(uri.removePrefix(LOCAL_INTERNAL_PREFIX))
                    val file = File(appContext.filesDir, name)
                    if (!file.isFile) throw IOException("A saved file needed for sync is missing.")
                    if (file.length() > MAX_SYNC_FILE_BYTES) {
                        throw IOException("A saved file exceeds the 100 MB cross-device sync limit.")
                    }
                    val path = storagePath(name)
                    if (path !in uploadedPaths) uploads.putIfAbsent(path, Uri.fromFile(file))
                    storageUri(path)
                }
                uri.startsWith(LOCAL_CONTENT_PREFIX) -> {
                    val path = storagePath(uri)
                    if (path !in uploadedPaths) uploads.putIfAbsent(path, Uri.parse(uri))
                    storageUri(path)
                }
                uri.startsWith(CLOUD_PREFIX) -> uri.also { validateStoragePath(it.removePrefix(CLOUD_PREFIX)) }
                else -> uri
            }
        }
        val encoded = FirestoreSyncCodec.encode(encodedValues)
        val normalized = FirestoreSyncCodec.decode(encoded)
        if (uploads.isEmpty()) return Tasks.forResult(normalized)

        val uploadTasks = uploads.map { (path, uri) ->
            storage.reference.child(path).putFile(uri)
                .addOnSuccessListener { uploadedPaths += path }
        }
        return Tasks.whenAll(uploadTasks).continueWith { task ->
            if (!task.isSuccessful) {
                throw task.exception ?: IOException("A saved file could not be uploaded.")
            }
            normalized
        }
    }

    fun restoreSnapshot(
        cloudData: Map<String, Any>,
        localValues: Map<String, *> = emptyMap<String, Any>()
    ): Task<Map<String, Any>> {
        val downloads = linkedMapOf<String, String>()
        val fileMap = readFileMap(localValues).toMutableMap()
        val restoredValues = transformFilePreferences(cloudData) { uri, key ->
            if (key == CUSTOM_TOP_BACKGROUND_KEY && !uri.startsWith(CLOUD_PREFIX)) return@transformFilePreferences uri
            if (!uri.startsWith(CLOUD_PREFIX)) return@transformFilePreferences uri
            val path = uri.removePrefix(CLOUD_PREFIX)
            validateStoragePath(path)
            val fileName = "sync_${sha256(path)}.bin"
            val target = File(appContext.filesDir, fileName)
            fileMap["internal://$fileName"] = uri
            if (target.isFile && target.length() > 0L) {
                "internal://$fileName"
            } else {
                downloads.putIfAbsent(path, fileName)
                "internal://$fileName"
            }
        }
        if (downloads.isEmpty()) {
            restoredValues.toMutableMap().apply {
                put("syncFileMap", JSONObject(fileMap).toString())
            }.let { return Tasks.forResult(it) }
        }

        val downloadTasks = downloads.map { (path, fileName) ->
            val target = File(appContext.filesDir, "$fileName.tmp")
            storage.reference.child(path).getFile(target).continueWith { task ->
                if (!task.isSuccessful) {
                    target.delete()
                    throw task.exception ?: IOException("A saved file could not be downloaded.")
                }
                val destination = File(appContext.filesDir, fileName)
                if (destination.exists() && !destination.delete()) {
                    target.delete()
                    throw IOException("A downloaded file could not replace its local copy.")
                }
                if (!target.renameTo(destination)) {
                    target.delete()
                    throw IOException("A downloaded file could not be saved locally.")
                }
                fileName
            }
        }
        return Tasks.whenAllSuccess<String>(downloadTasks).continueWith { task ->
            if (!task.isSuccessful) {
                throw task.exception ?: IOException("A saved file could not be restored.")
            }
            restoredValues.toMutableMap().apply {
                put("syncFileMap", JSONObject(fileMap).toString())
            }
        }
    }

    private fun transformFilePreferences(
        values: Map<String, *>,
        transformUri: (String, String) -> String
    ): Map<String, Any> {
        val result = linkedMapOf<String, Any>()
        values.toSortedMap().forEach { (key, value) ->
            if (key in FirestoreSyncCodec.excludedPreferenceKeys || value == null) return@forEach
            if (key !in FILE_PREFERENCE_KEYS || value !is String) {
                result[key] = value
                return@forEach
            }
            if (key == CUSTOM_TOP_BACKGROUND_KEY) {
                result[key] = transformUri(value, key)
                return@forEach
            }
            val root = parseJson(value) ?: run {
                result[key] = value
                return@forEach
            }
            result[key] = transformJson(root, key, transformUri).toString()
        }
        return result
    }

    private fun transformJson(value: Any?, key: String, transformUri: (String, String) -> String): Any? =
        when (value) {
            is JSONObject -> JSONObject().apply {
                value.keys().forEach { childKey ->
                    val child = value.get(childKey)
                    put(
                        childKey,
                        if (childKey == "uri" && child is String) transformUri(child, key)
                        else transformJson(child, key, transformUri)
                    )
                }
            }
            is JSONArray -> JSONArray().apply {
                for (index in 0 until value.length()) {
                    put(transformJson(value.get(index), key, transformUri))
                }
            }
            else -> value
        }

    private fun parseJson(value: String): Any? = try {
        when (value.trim().firstOrNull()) {
            '{' -> JSONObject(value)
            '[' -> JSONArray(value)
            else -> null
        }
    } catch (error: org.json.JSONException) {
        throw IllegalArgumentException("Saved file metadata contains invalid JSON.", error)
    }

    private fun storagePath(reference: String): String {
        val fileName = if (reference.startsWith(LOCAL_CONTENT_PREFIX)) sha256(reference) else safeFileName(reference)
        return "maktabiUsers/$userIdSegment/sync_files/$deviceIdSegment/$fileName"
    }

    private fun safeFileName(value: String): String {
        val name = value.substringAfterLast('/').substringAfterLast('\\')
        if (name.isBlank() || name == "." || name == ".." || !name.matches(Regex("[A-Za-z0-9._-]+"))) {
            throw IllegalArgumentException("Saved file reference is invalid.")
        }
        return name
    }

    private fun storageUri(path: String) = "$CLOUD_PREFIX$path"

    private fun validateStoragePath(path: String) {
        if (!path.startsWith("maktabiUsers/$userIdSegment/sync_files/")) {
            throw IllegalArgumentException("Saved file reference belongs to a different account.")
        }
    }

    private fun existingCloudReference(values: Map<String, *>, uri: String): String? =
        readFileMap(values)[uri]?.also { cloudUri ->
            validateStoragePath(cloudUri.removePrefix(CLOUD_PREFIX))
        }

    private fun readFileMap(values: Map<String, *>): Map<String, String> {
        val serialized = values["syncFileMap"] as? String ?: return emptyMap()
        val json = try {
            JSONObject(serialized)
        } catch (error: org.json.JSONException) {
            throw IllegalArgumentException("Saved file sync metadata is invalid.", error)
        }
        return buildMap {
            json.keys().forEach { key -> put(key, json.getString(key)) }
        }
    }

    private fun sha256(value: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest(value.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }

    private companion object {
        const val CLOUD_PREFIX = "maktabi-storage://"
        const val LOCAL_INTERNAL_PREFIX = "internal://"
        const val LOCAL_CONTENT_PREFIX = "content://"
        const val MAX_SYNC_FILE_BYTES = 100L * 1024L * 1024L
        const val CUSTOM_TOP_BACKGROUND_KEY = "customTopBackground"
        val FILE_PREFERENCE_KEYS = setOf("caseAttachments", "lawDocuments", "sharedPosts", CUSTOM_TOP_BACKGROUND_KEY)
    }
}
