package com.maktabi.app

import android.content.Context
import android.content.SharedPreferences
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.Transaction
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

internal class FirestoreAccountSync(
    context: Context,
    private val userId: String,
    private val deviceId: String,
    private val account: SharedPreferences,
    private val onRemoteDataApplied: () -> Unit,
    private val onReady: () -> Unit,
    private val onConflict: () -> Unit,
    private val onError: (Exception) -> Unit,
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) : AutoCloseable {
    private data class BootstrapResult(
        val data: Map<String, Any>,
        val created: Boolean,
        val hasDocument: Boolean
    )

    private val document: DocumentReference = firestore
        .collection("maktabiUsers")
        .document(userId)
        .collection("sync")
        .document("state")
    private val syncFiles = FirestoreSyncFiles(context, userId, deviceId)
    private val deviceState = context.applicationContext.getSharedPreferences(
        "$SYNC_STATE_PREFERENCES_PREFIX${userId.replace(Regex("[^A-Za-z0-9_-]"), "_")}",
        Context.MODE_PRIVATE
    )
    private val handler = Handler(Looper.getMainLooper())
    private var snapshotListener: ListenerRegistration? = null
    private var started = false
    private var closed = false
    private var initialized = false
    private var conflictPaused = false
    private var serverConfirmedMissing = false
    private var bootstrapInProgress = false
    private var uploadInProgress = false
    private var initialMergeInProgress = false
    private var remoteApplyInProgress = false
    private var pendingRemoteSnapshot: DocumentSnapshot? = null
    private var localDirty = false
    private var lastCloudData: Map<String, Any>? = null
    private var localDataAtStart: Map<String, Any>? = null
    private var readyNotified = false
    private var retryAttempt = 0
    private var lastErrorText = ""
    private var lastErrorAt = 0L
    private var manualSyncInProgress = false
    private var legacySecretRemovalInProgress = false

    private val uploadRunnable = Runnable { uploadLatest() }
    private val bootstrapRetryRunnable = Runnable { bootstrapIfNeeded() }
    private val uploadRetryRunnable = Runnable { uploadLatest() }
    private val preferenceListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == null || key in FirestoreSyncCodec.excludedPreferenceKeys || closed) return@OnSharedPreferenceChangeListener
        try {
            val current = localSnapshot()
            val baseline = lastCloudData ?: readPersistedBaseline()
            val comparison = baseline ?: localDataAtStart
            if (comparison != null && current != comparison) {
                persistPendingLocalChanges(true)
                localDirty = true
                if (initialized) queueUpload()
            } else if (initialized && current != lastCloudData) {
                persistPendingLocalChanges(true)
                localDirty = true
                queueUpload()
            }
            if (!initialized) {
                if (serverConfirmedMissing && !conflictPaused) bootstrapIfNeeded()
                return@OnSharedPreferenceChangeListener
            }
        } catch (error: Exception) {
            reportError(error)
        }
    }

    fun start() {
        if (started || closed) return
        started = true
        lastCloudData = readPersistedBaseline()
        localDataAtStart = localSnapshot()
        localDirty = deviceState.getBoolean(PENDING_LOCAL_CHANGES_KEY, false) ||
            (lastCloudData != null && localDataAtStart != lastCloudData)
        account.registerOnSharedPreferenceChangeListener(preferenceListener)
        snapshotListener = document.addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
            if (closed) return@addSnapshotListener
            if (error != null) {
                reportError(error)
                return@addSnapshotListener
            }
            if (snapshot == null || snapshot.metadata.isFromCache || bootstrapInProgress) return@addSnapshotListener
            if (remoteApplyInProgress) {
                pendingRemoteSnapshot = snapshot
                return@addSnapshotListener
            }
            handleServerSnapshot(snapshot)
        }
    }

    fun synchronizeNow(onComplete: (Exception?) -> Unit) {
        if (closed) {
            onComplete(IllegalStateException("Cloud synchronization is not active."))
            return
        }
        if (manualSyncInProgress || uploadInProgress || remoteApplyInProgress ||
            bootstrapInProgress || initialMergeInProgress
        ) {
            onComplete(IllegalStateException("A cloud synchronization is already in progress."))
            return
        }
        manualSyncInProgress = true
        fun complete(error: Exception?) {
            manualSyncInProgress = false
            onComplete(error)
        }
        document.get(Source.SERVER)
            .addOnSuccessListener { snapshot ->
                if (closed) {
                    complete(IllegalStateException("Cloud synchronization stopped before it finished."))
                    return@addOnSuccessListener
                }
                val cloudData = try {
                    if (snapshot.exists()) readCloudData(snapshot) else null
                } catch (error: Exception) {
                    reportError(error)
                    complete(error)
                    return@addOnSuccessListener
                }
                val localTask = try {
                    syncFiles.uploadSnapshot(account.all)
                } catch (error: Exception) {
                    reportError(error)
                    complete(error)
                    return@addOnSuccessListener
                }
                localTask
                    .addOnSuccessListener { localData ->
                        if (closed) {
                            complete(IllegalStateException("Cloud synchronization stopped before it finished."))
                            return@addOnSuccessListener
                        }
                        if (cloudData == null) {
                            writeManualSnapshot(localData, ::complete)
                            return@addOnSuccessListener
                        }
                        when {
                            localData == cloudData -> {
                                markReady(cloudData)
                                complete(null)
                            }
                            initialized && !conflictPaused && lastCloudData != null && localData == lastCloudData -> {
                                applyCloudData(cloudData, onComplete = ::complete)
                            }
                            initialized && !conflictPaused && lastCloudData != null && cloudData == lastCloudData -> {
                                writeManualSnapshot(localData, ::complete)
                            }
                            else -> {
                                val baseline = lastCloudData ?: readPersistedBaseline()
                                val hasPendingChanges =
                                    deviceState.getBoolean(PENDING_LOCAL_CHANGES_KEY, false) ||
                                        (baseline != null && localData != baseline)
                                val merged = if (baseline != null || hasPendingChanges) {
                                    FirestoreSyncMerge.mergeLocalChanges(
                                        baseline ?: cloudData,
                                        localData,
                                        cloudData,
                                        deviceId
                                    )
                                } else {
                                    FirestoreSyncMerge.merge(localData, cloudData, deviceId)
                                }
                                applyCloudData(merged, cloudBaseline = cloudData, onComplete = ::complete)
                            }
                        }
                    }
                    .addOnFailureListener { error ->
                        reportError(error)
                        complete(error)
                    }
            }
            .addOnFailureListener { error ->
                reportError(error)
                complete(error)
            }
    }

    private fun writeManualSnapshot(data: Map<String, Any>, onComplete: (Exception?) -> Unit) {
        val baseline = lastCloudData ?: readPersistedBaseline()
        firestore.runTransaction { transaction: Transaction ->
            val snapshot = transaction.get(document)
            val cloudData = if (snapshot.exists()) readCloudData(snapshot) else emptyMap()
            val mergedData = when {
                !snapshot.exists() -> data
                cloudData == data -> cloudData
                else -> FirestoreSyncMerge.mergeLocalChanges(
                    baseline ?: cloudData,
                    data,
                    cloudData,
                    deviceId
                )
            }
            if (!snapshot.exists() || mergedData != cloudData) {
                transaction.set(document, cloudDocument(mergedData))
            }
            mergedData
        }
            .addOnSuccessListener {
                if (it == data) {
                    markReady(it)
                    try {
                        localDirty = localSnapshot() != it
                        persistPendingLocalChanges(localDirty)
                        if (localDirty) queueUpload(0)
                        onComplete(null)
                    } catch (error: Exception) {
                        reportError(error)
                        onComplete(error)
                    }
                } else {
                    applyCloudData(it, cloudBaseline = it, onComplete = onComplete)
                }
            }
            .addOnFailureListener { error ->
                reportError(error)
                onComplete(error)
            }
    }

    private fun handleServerSnapshot(snapshot: DocumentSnapshot) {
        try {
            if (removeLegacyCloudSecret(snapshot)) return
            if (!snapshot.exists()) {
                serverConfirmedMissing = true
                if (initialized) {
                    initialized = false
                    conflictPaused = true
                    onConflict()
                } else if (!conflictPaused) {
                    bootstrapIfNeeded()
                }
                return
            }

            serverConfirmedMissing = false
            val cloudData = readCloudData(snapshot)
            if (conflictPaused) {
                if (cloudData == localSnapshot()) markReady(cloudData)
                return
            }
            if (!initialized) {
                reconcileInitialData(cloudData, snapshot.getString("updatedBy"))
                return
            }

            val localData = localSnapshot()
            if (localData == cloudData) {
                lastCloudData = cloudData
                localDirty = false
                persistBaseline(cloudData)
                persistPendingLocalChanges(false)
                return
            }
            if (localData != lastCloudData) {
                localDirty = true
                persistPendingLocalChanges(true)
            }
            if (localDirty || snapshot.metadata.hasPendingWrites()) {
                localDirty = true
                queueUpload(0)
            } else {
                applyCloudData(cloudData)
            }
        } catch (error: Exception) {
            conflictPaused = true
            reportError(error)
        }
    }

    private fun removeLegacyCloudSecret(snapshot: DocumentSnapshot): Boolean {
        val encodedData = snapshot.get("data") as? Map<*, *>
        if (!snapshot.exists() ||
            FirestoreSyncCodec.sensitiveLocalKeys.none { it in encodedData.orEmpty().keys }
        ) return false
        if (legacySecretRemovalInProgress) return true

        legacySecretRemovalInProgress = true
        firestore.runTransaction { transaction: Transaction ->
            val latest = transaction.get(document)
            val latestData = latest.get("data") as? Map<*, *>
            val secretKeys = FirestoreSyncCodec.sensitiveLocalKeys.filter { it in latestData.orEmpty().keys }
            if (!latest.exists() || secretKeys.isEmpty()) {
                false
            } else {
                val sanitizedData = latestData.orEmpty().entries
                    .mapNotNull { (key, value) ->
                        (key as? String)?.takeIf { it !in secretKeys }?.let { it to value }
                    }
                    .toMap()
                transaction.update(
                    document,
                    mapOf(
                        "data" to sanitizedData,
                        "updatedAt" to FieldValue.serverTimestamp(),
                        "updatedBy" to deviceId
                    )
                )
                true
            }
        }
            .addOnSuccessListener {
                legacySecretRemovalInProgress = false
                if (!closed) {
                    document.get(Source.SERVER)
                        .addOnSuccessListener { latest ->
                            if (!closed && !latest.metadata.isFromCache) handleServerSnapshot(latest)
                        }
                        .addOnFailureListener(::reportError)
                }
            }
            .addOnFailureListener { error ->
                legacySecretRemovalInProgress = false
                reportError(error)
            }
        return true
    }

    private fun reconcileInitialData(cloudData: Map<String, Any>, cloudUpdatedBy: String? = null) {
        val localData = localSnapshot()
        val baseline = lastCloudData ?: readPersistedBaseline()
        val hasPendingLocalChanges = deviceState.getBoolean(PENDING_LOCAL_CHANGES_KEY, false) ||
            (baseline != null && localData != baseline) ||
            (baseline == null && localDataAtStart != null && localData != localDataAtStart) ||
            (baseline == null && cloudUpdatedBy == deviceId && localData != cloudData)
        when {
            localData == cloudData -> markReady(cloudData)
            hasPendingLocalChanges -> {
                persistPendingLocalChanges(true)
                if (initialMergeInProgress) return
                initialMergeInProgress = true
                syncFiles.uploadSnapshot(account.all)
                    .addOnSuccessListener { uploadedLocalData ->
                        initialMergeInProgress = false
                        if (closed) return@addOnSuccessListener
                        val mergeBase = baseline ?: cloudData
                        val mergedData = FirestoreSyncMerge.mergeLocalChanges(
                            mergeBase,
                            uploadedLocalData,
                            cloudData,
                            deviceId
                        )
                        applyCloudData(mergedData, cloudBaseline = cloudData)
                    }
                    .addOnFailureListener { error ->
                        initialMergeInProgress = false
                        reportError(error)
                        handler.postDelayed({
                            if (!closed && !initialized && !conflictPaused) {
                                reconcileInitialData(cloudData, cloudUpdatedBy)
                            }
                        }, nextRetryDelay())
                    }
            }
            localData.isEmpty() && cloudData.isNotEmpty() -> applyCloudData(cloudData)
            cloudData.isEmpty() && localData.isNotEmpty() -> {
                markReady(cloudData)
                localDirty = true
                persistPendingLocalChanges(true)
                queueUpload(0)
            }
            localData.isEmpty() && cloudData.isEmpty() -> markReady(cloudData)
            baseline != null && localData == baseline -> applyCloudData(cloudData)
            else -> {
                if (initialMergeInProgress) return
                initialMergeInProgress = true
                syncFiles.uploadSnapshot(account.all)
                    .addOnSuccessListener { uploadedLocalData ->
                        initialMergeInProgress = false
                        if (closed) return@addOnSuccessListener
                        val mergedData = FirestoreSyncMerge.merge(uploadedLocalData, cloudData, deviceId)
                        Log.w(TAG, "Local and cloud account data were merged; conflicting values were archived.")
                        applyCloudData(mergedData, cloudBaseline = cloudData)
                    }
                    .addOnFailureListener { error ->
                        initialMergeInProgress = false
                        reportError(error)
                        handler.postDelayed({
                            if (!closed && !initialized && !conflictPaused) reconcileInitialData(cloudData)
                        }, nextRetryDelay())
                    }
            }
        }
    }

    private fun bootstrapIfNeeded() {
        if (closed || initialized || conflictPaused || bootstrapInProgress || !serverConfirmedMissing) return
        bootstrapInProgress = true
        val uploadTask = try {
            syncFiles.uploadSnapshot(account.all)
        } catch (error: Exception) {
            bootstrapInProgress = false
            reportError(error)
            scheduleBootstrapRetry()
            return
        }
        uploadTask
            .addOnSuccessListener { localData ->
                if (closed) {
                    bootstrapInProgress = false
                    return@addOnSuccessListener
                }
                firestore.runTransaction { transaction: Transaction ->
                    val existing = transaction.get(document)
                    if (existing.exists()) {
                        BootstrapResult(readCloudData(existing), created = false, hasDocument = true)
                    } else {
                        if (localData.isEmpty()) {
                            BootstrapResult(emptyMap(), created = false, hasDocument = false)
                        } else {
                            transaction.set(document, cloudDocument(localData))
                            BootstrapResult(localData, created = true, hasDocument = true)
                        }
                    }
                }.addOnSuccessListener { result ->
                    bootstrapInProgress = false
                    retryAttempt = 0
                    serverConfirmedMissing = !result.hasDocument
                    if (!result.hasDocument) {
                        if (localSnapshot().isNotEmpty()) scheduleBootstrapRetry()
                    } else if (result.created) {
                        val latestLocalData = localSnapshot()
                        markReady(result.data)
                        if (latestLocalData != result.data) {
                            localDirty = true
                            queueUpload(0)
                        }
                    } else {
                        serverConfirmedMissing = false
                        reconcileInitialData(result.data)
                    }
                }.addOnFailureListener { error ->
                    bootstrapInProgress = false
                    reportError(error)
                    scheduleBootstrapRetry()
                }
            }
            .addOnFailureListener { error ->
                bootstrapInProgress = false
                reportError(error)
                scheduleBootstrapRetry()
            }
    }

    private fun markReady(data: Map<String, Any>) {
        initialized = true
        conflictPaused = false
        serverConfirmedMissing = false
        lastCloudData = data
        localDirty = try {
            localSnapshot() != data
        } catch (error: Exception) {
            reportError(error)
            true
        }
        persistBaseline(data)
        persistPendingLocalChanges(localDirty)
        retryAttempt = 0
        if (!readyNotified) {
            readyNotified = true
            Log.i(TAG, "Cloud account sync is ready.")
            onReady()
        }
    }

    private fun applyCloudData(
        cloudData: Map<String, Any>,
        cloudBaseline: Map<String, Any> = cloudData,
        onComplete: ((Exception?) -> Unit)? = null
    ) {
        if (closed || remoteApplyInProgress) {
            onComplete?.invoke(IllegalStateException("A cloud update is already being applied."))
            return
        }
        var completionSent = false
        fun complete(error: Exception?) {
            if (completionSent) return
            completionSent = true
            onComplete?.invoke(error)
        }
        remoteApplyInProgress = true
        val restoreTask = try {
            syncFiles.restoreSnapshot(cloudData, account.all)
        } catch (error: Exception) {
            remoteApplyInProgress = false
            conflictPaused = true
            reportError(error)
            complete(error)
            handler.postDelayed({
                if (!closed) {
                    conflictPaused = false
                    applyCloudData(cloudData, cloudBaseline)
                }
            }, nextRetryDelay())
            return
        }
        restoreTask
            .addOnSuccessListener { decoded ->
                remoteApplyInProgress = false
                if (closed) return@addOnSuccessListener
                try {
                    val editor = account.edit()
                    account.all.keys
                        .filter {
                            it !in decoded &&
                                (it !in FirestoreSyncCodec.excludedPreferenceKeys ||
                                    it in FirestoreSyncCodec.sensitiveLocalKeys)
                        }
                        .forEach(editor::remove)
                    decoded.forEach { (key, value) ->
                        when (value) {
                            is String -> editor.putString(key, value)
                            is Boolean -> editor.putBoolean(key, value)
                            is Int -> editor.putInt(key, value)
                            is Long -> editor.putLong(key, value)
                            is Float -> editor.putFloat(key, value)
                            is Set<*> -> editor.putStringSet(
                                key,
                                value.map {
                                    it as? String ?: throw IllegalArgumentException("A synced preference set contains a non-string value.")
                                }.toMutableSet()
                            )
                            else -> throw IllegalArgumentException("A synced preference has an unsupported value type.")
                        }
                    }
                    initialized = true
                    conflictPaused = false
                    lastCloudData = cloudBaseline
                    retryAttempt = 0
                    editor.apply()
                    localDirty = localSnapshot() != cloudBaseline
                    persistBaseline(cloudBaseline)
                    persistPendingLocalChanges(localDirty)
                    if (!readyNotified) {
                        readyNotified = true
                        Log.i(TAG, "Cloud account sync is ready.")
                        onReady()
                    }
                    onRemoteDataApplied()
                    if (localDirty) queueUpload(0)
                    complete(null)
                    pendingRemoteSnapshot?.also {
                        pendingRemoteSnapshot = null
                        handleServerSnapshot(it)
                    }
                } catch (error: Exception) {
                    conflictPaused = true
                    reportError(error)
                    complete(error)
                    handler.postDelayed({
                        if (!closed) {
                            conflictPaused = false
                            applyCloudData(cloudData, cloudBaseline)
                        }
                    }, nextRetryDelay())
                }
            }
            .addOnFailureListener { error ->
                remoteApplyInProgress = false
                conflictPaused = true
                reportError(error)
                complete(error)
                handler.postDelayed({
                    if (!closed) {
                        conflictPaused = false
                        applyCloudData(cloudData, cloudBaseline)
                    }
                }, nextRetryDelay())
            }
    }

    private fun uploadLatest() {
        if (closed || !initialized || conflictPaused || !localDirty || uploadInProgress) return
        uploadInProgress = true
        val uploadTask = try {
            syncFiles.uploadSnapshot(account.all)
        } catch (error: Exception) {
            uploadInProgress = false
            localDirty = true
            reportError(error)
            scheduleUploadRetry()
            return
        }
        uploadTask
            .addOnSuccessListener { data ->
                if (closed) {
                    uploadInProgress = false
                    return@addOnSuccessListener
                }
                val baseline = lastCloudData ?: readPersistedBaseline()
                firestore.runTransaction { transaction: Transaction ->
                    val snapshot = transaction.get(document)
                    val cloudData = if (snapshot.exists()) readCloudData(snapshot) else emptyMap()
                    val mergedData = when {
                        !snapshot.exists() -> data
                        cloudData == data -> cloudData
                        else -> FirestoreSyncMerge.mergeLocalChanges(
                            baseline ?: cloudData,
                            data,
                            cloudData,
                            deviceId
                        )
                    }
                    if (!snapshot.exists() || mergedData != cloudData) {
                        transaction.set(document, cloudDocument(mergedData))
                    }
                    mergedData
                }
                    .addOnSuccessListener {
                        uploadInProgress = false
                        retryAttempt = 0
                        val current = try {
                            localSnapshot()
                        } catch (error: Exception) {
                            localDirty = true
                            persistPendingLocalChanges(true)
                            reportError(error)
                            return@addOnSuccessListener
                        }
                        val resolved = if (current == data) {
                            it
                        } else {
                            FirestoreSyncMerge.mergeLocalChanges(data, current, it, deviceId)
                        }
                        if (resolved != it || current != it) {
                            applyCloudData(resolved, cloudBaseline = it)
                        } else {
                            lastCloudData = it
                            localDirty = false
                            persistBaseline(it)
                            persistPendingLocalChanges(false)
                        }
                    }
                    .addOnFailureListener { error ->
                        uploadInProgress = false
                        localDirty = true
                        reportError(error)
                        scheduleUploadRetry()
                    }
            }
            .addOnFailureListener { error ->
                uploadInProgress = false
                localDirty = true
                reportError(error)
                scheduleUploadRetry()
            }
    }

    private fun queueUpload(delayMillis: Long = 750L) {
        if (closed) return
        handler.removeCallbacks(uploadRunnable)
        handler.postDelayed(uploadRunnable, delayMillis)
    }

    private fun scheduleBootstrapRetry() {
        if (closed || conflictPaused) return
        handler.removeCallbacks(bootstrapRetryRunnable)
        handler.postDelayed(bootstrapRetryRunnable, nextRetryDelay())
    }

    private fun scheduleUploadRetry() {
        if (closed) return
        handler.removeCallbacks(uploadRetryRunnable)
        handler.postDelayed(uploadRetryRunnable, nextRetryDelay())
    }

    private fun nextRetryDelay(): Long {
        val delay = (1_000L shl retryAttempt.coerceAtMost(6)).coerceAtMost(60_000L)
        retryAttempt++
        return delay
    }

    private fun persistBaseline(data: Map<String, Any>) {
        try {
            val encoded = FirestoreSyncCodec.encode(data)
            val json = JSONObject().apply {
                encoded.forEach { (key, value) -> put(key, toJsonCompatible(value)) }
            }.toString()
            if (!deviceState.edit().putString(LAST_CLOUD_DATA_KEY, json).commit()) {
                throw IllegalStateException("Could not persist the last synchronized account snapshot.")
            }
        } catch (error: JSONException) {
            reportError(error)
        } catch (error: IllegalArgumentException) {
            reportError(error)
        } catch (error: IllegalStateException) {
            reportError(error)
        }
    }

    private fun readPersistedBaseline(): Map<String, Any>? {
        val serialized = deviceState.getString(LAST_CLOUD_DATA_KEY, null) ?: return null
        return try {
            val encoded = linkedMapOf<String, Any>()
            val json = JSONObject(serialized)
            json.keys().forEach { key ->
                val value = fromJsonCompatible(json.get(key))
                    ?: throw IllegalArgumentException("The saved sync baseline contains a null value.")
                encoded[key] = value
            }
            FirestoreSyncCodec.decode(encoded)
        } catch (error: JSONException) {
            reportError(error)
            null
        } catch (error: IllegalArgumentException) {
            reportError(error)
            null
        }
    }

    private fun persistPendingLocalChanges(pending: Boolean) {
        try {
            if (!deviceState.edit().putBoolean(PENDING_LOCAL_CHANGES_KEY, pending).commit()) {
                throw IllegalStateException("Could not persist the pending local sync state.")
            }
        } catch (error: IllegalStateException) {
            reportError(error)
        }
    }

    private fun toJsonCompatible(value: Any): Any = when (value) {
        is Map<*, *> -> JSONObject().apply {
            value.forEach { (key, item) ->
                val stringKey = key as? String
                    ?: throw IllegalArgumentException("The saved sync baseline has a non-string key.")
                put(stringKey, item?.let(::toJsonCompatible) ?: JSONObject.NULL)
            }
        }
        is Iterable<*> -> JSONArray().apply {
            value.forEach { item -> put(item?.let(::toJsonCompatible) ?: JSONObject.NULL) }
        }
        else -> value
    }

    private fun fromJsonCompatible(value: Any): Any? = when (value) {
        JSONObject.NULL -> null
        is JSONObject -> linkedMapOf<String, Any?>().apply {
            value.keys().forEach { key -> put(key, fromJsonCompatible(value.get(key))) }
        }
        is JSONArray -> (0 until value.length()).map { index ->
            fromJsonCompatible(value.get(index))
        }
        else -> value
    }

    private fun localSnapshot(): Map<String, Any> = syncFiles.localSnapshot(account.all)

    private fun cloudDocument(data: Map<String, Any>): Map<String, Any> = mapOf(
        "schemaVersion" to SCHEMA_VERSION.toLong(),
        "data" to FirestoreSyncCodec.encode(data),
        "updatedAt" to FieldValue.serverTimestamp(),
        "updatedBy" to deviceId
    )

    private fun readCloudData(snapshot: DocumentSnapshot): Map<String, Any> {
        if (snapshot.getLong("schemaVersion")?.toInt() != SCHEMA_VERSION) {
            throw IllegalArgumentException("The cloud account uses an unsupported sync format.")
        }
        return FirestoreSyncCodec.decode(snapshot.get("data"))
    }

    private fun reportError(error: Exception) {
        val message = error.localizedMessage ?: error.javaClass.simpleName
        Log.e(TAG, "Cloud account sync failed: $message", error)
        val now = System.currentTimeMillis()
        if (message != lastErrorText || now - lastErrorAt >= ERROR_REPORT_INTERVAL_MS) {
            lastErrorText = message
            lastErrorAt = now
            onError(error)
        }
    }

    fun deleteRemoteData(onComplete: (Exception?) -> Unit) {
        close(flushPendingData = false)
        firestore.waitForPendingWrites()
            .continueWithTask { task ->
                if (!task.isSuccessful) {
                    throw task.exception ?: IllegalStateException("Could not finish pending cloud writes.")
                }
                document.delete()
            }
            .addOnCompleteListener { task -> onComplete(task.exception) }
    }

    override fun close() = close(flushPendingData = true)

    private fun close(flushPendingData: Boolean) {
        if (closed) return
        if (flushPendingData && initialized && !conflictPaused) {
            try {
                val current = localSnapshot()
                localDirty = current != lastCloudData
                persistPendingLocalChanges(localDirty)
                val baseline = lastCloudData ?: readPersistedBaseline()
                syncFiles.uploadSnapshot(account.all)
                    .addOnSuccessListener { data ->
                        firestore.runTransaction { transaction: Transaction ->
                            val snapshot = transaction.get(document)
                            val cloudData = if (snapshot.exists()) readCloudData(snapshot) else emptyMap()
                            val mergedData = when {
                                !snapshot.exists() -> data
                                cloudData == data -> cloudData
                                else -> FirestoreSyncMerge.mergeLocalChanges(
                                    baseline ?: cloudData,
                                    data,
                                    cloudData,
                                    deviceId
                                )
                            }
                            if (!snapshot.exists() || mergedData != cloudData) {
                                transaction.set(document, cloudDocument(mergedData))
                            }
                            mergedData
                        }.addOnSuccessListener { mergedData ->
                            val latest = try {
                                localSnapshot()
                            } catch (error: Exception) {
                                localDirty = true
                                persistPendingLocalChanges(true)
                                reportError(error)
                                return@addOnSuccessListener
                            }
                            localDirty = latest != mergedData
                            if (localDirty) {
                                persistPendingLocalChanges(true)
                            } else {
                                lastCloudData = mergedData
                                persistBaseline(mergedData)
                                persistPendingLocalChanges(false)
                            }
                        }.addOnFailureListener(::reportError)
                    }
                    .addOnFailureListener(::reportError)
            } catch (error: Exception) {
                reportError(error)
            }
        }
        closed = true
        if (started) account.unregisterOnSharedPreferenceChangeListener(preferenceListener)
        snapshotListener?.remove()
        snapshotListener = null
        handler.removeCallbacks(uploadRunnable)
        handler.removeCallbacks(bootstrapRetryRunnable)
        handler.removeCallbacks(uploadRetryRunnable)
    }

    private companion object {
        const val TAG = "MaktabiSync"
        const val SCHEMA_VERSION = 1
        const val ERROR_REPORT_INTERVAL_MS = 30_000L
        const val SYNC_STATE_PREFERENCES_PREFIX = "maktabi_sync_state_"
        const val LAST_CLOUD_DATA_KEY = "lastCloudData"
        const val PENDING_LOCAL_CHANGES_KEY = "pendingLocalChanges"
    }
}
