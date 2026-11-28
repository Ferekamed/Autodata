package com.example.data.firebase

import android.content.Context
import android.util.Log
import com.example.R
import com.example.data.local.AutoDataDatabase
import com.example.data.local.CachedOemEntity
import com.example.data.local.CachedVehicleEntity
import com.example.data.local.LocalCacheSerializer
import com.example.data.remote.GeminiAutomotiveService
import com.example.data.remote.NhtsaApiService
import com.example.model.OemPartLookupResult
import com.example.model.SubscriptionStatus
import com.example.model.UserLicenseProfile
import com.example.model.VehicleTechnicalData
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Date
import java.util.Locale

class AutoDataRepository(
    private val db: FirebaseFirestore,
    private val localDb: AutoDataDatabase,
    private val nhtsaService: NhtsaApiService,
    private val geminiService: GeminiAutomotiveService,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        localDb = AutoDataDatabase.getInstance(context.applicationContext),
        nhtsaService = NhtsaApiService(),
        geminiService = GeminiAutomotiveService(),
    )

    companion object {
        private const val TAG = "AutoDataRepo"
        private val VIN_REGEX = Regex("^[A-HJ-NPR-Z0-9]{17}$")
    }

    private fun requireUserId(expectedUid: String): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        check(uid == expectedUid) { "Signed-in user changed; refusing cross-user operation." }
        return uid
    }

    fun observeUserProfile(userId: String): Flow<UserLicenseProfile?> = flow {
        if (userId.isBlank()) {
            emit(null)
            return@flow
        }
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else UserLicenseProfile.fromSnapshot(
                        doc = snapshot,
                        isEmailVerified = auth.currentUser?.isEmailVerified ?: false,
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureUserProfile(userId: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val user = auth.currentUser ?: error("Missing current user")
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val trialExpiry = Timestamp(Date(System.currentTimeMillis() + 14L * 86_400_000L))
                val payload = mapOf(
                    "userId" to uid,
                    "email" to (user.email ?: "").take(200),
                    "displayName" to (user.displayName ?: "Technician").take(100),
                    "subscription_status" to SubscriptionStatus.TRIAL.raw,
                    "license_expiry_date" to trialExpiry,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateSubscriptionLicense(
        userId: String,
        status: SubscriptionStatus,
        durationDays: Int,
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val newExpiry = Timestamp(Date(System.currentTimeMillis() + durationDays.toLong() * 86_400_000L))
            db.collection("users").document(uid).update(
                mapOf(
                    "subscription_status" to status.raw,
                    "license_expiry_date" to newExpiry,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeRecentVehicles(userId: String): Flow<List<VehicleTechnicalData>> = flow {
        if (userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$userId/vehicles"
        emitAll(
            db.collection("users").document(userId).collection("vehicles")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .limit(8)
                .snapshots()
                .map { snapshot ->
                    snapshot.documents.map { doc ->
                        VehicleTechnicalData.fromDocument(doc, cacheSource = "CLOUD_CACHE")
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeRecentOemParts(userId: String): Flow<List<OemPartLookupResult>> = flow {
        if (userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$userId/oem_parts"
        emitAll(
            db.collection("users").document(userId).collection("oem_parts")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .limit(8)
                .snapshots()
                .map { snapshot ->
                    snapshot.documents.map { doc ->
                        OemPartLookupResult.fromDocument(doc, cacheSource = "CLOUD_CACHE")
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun validateVin(rawVin: String): String? {
        val cleaned = rawVin.trim().uppercase(Locale.ROOT).replace(" ", "")
        val preview = com.example.data.remote.OpenVinStandardDecoder.decodePreview(cleaned)
        return if (preview.isSearchable) cleaned else null
    }

    fun normalizeOemDocId(rawCode: String): String {
        return rawCode.trim()
            .uppercase(Locale.ROOT)
            .replace(Regex("[^A-Z0-9_\\-]"), "-")
            .trim('-')
            .take(60)
    }

    /**
     * Cache-First + Live Fetch VIN / Classic Chassis Lookup:
     * 1) Local Room Cache -> 2) Firestore Cloud Cache -> 3) Open ISO/Classic Decoder (1980-future) + NHTSA vPIC + Wikimedia + Gemini Search -> Auto-Save
     */
    suspend fun lookupVin(
        userId: String,
        rawVin: String,
        forceRefresh: Boolean = false,
        preferredYear: Int? = null,
    ): Result<VehicleTechnicalData> {
        val vin = validateVin(rawVin)
            ?: return Result.failure(
                IllegalArgumentException("Geçerli bir Şasi No girin (Eski tip 6–16 hane veya 17 haneli ISO VIN) / Enter valid 6–16 classic chassis or 17-char ISO VIN")
            )

        val openPreview = com.example.data.remote.OpenVinStandardDecoder.decodePreview(vin)
        val docPath = "users/$userId/vehicles/$vin"
        return try {
            val uid = requireUserId(userId)

            if (!forceRefresh) {
                // Tier 1: Local Room Cache
                val localEntity = localDb.vehicleCacheDao().getByVin(vin)
                if (localEntity != null) {
                    val cached = LocalCacheSerializer.vehicleFromJson(localEntity.payloadJson, cacheSource = "LOCAL_CACHE")
                    if (preferredYear == null || cached.year == preferredYear) {
                        return Result.success(cached)
                    }
                }

                // Tier 2: Cloud Firestore Cache
                val cloudSnap = db.collection("users").document(uid)
                    .collection("vehicles").document(vin)
                    .get()
                    .await()
                if (cloudSnap.exists()) {
                    val fromCloud = VehicleTechnicalData.fromDocument(cloudSnap, cacheSource = "CLOUD_CACHE")
                    if (preferredYear == null || fromCloud.year == preferredYear) {
                        localDb.vehicleCacheDao().upsert(
                            CachedVehicleEntity(
                                vin = vin,
                                payloadJson = LocalCacheSerializer.vehicleToJson(fromCloud),
                                updatedAtMillis = System.currentTimeMillis(),
                            )
                        )
                        return Result.success(fromCloud)
                    }
                }
            }

            // Tier 3: Live Fetch (Open ISO/Classic Decoder + NHTSA vPIC for 17-char + Wikimedia + Gemini Search Grounding)
            val nhtsaHints = if (openPreview.formatType == com.example.data.remote.ChassisFormatType.ISO_3779_17) {
                nhtsaService.tryDecodeHints(vin)
            } else {
                null
            }
            val liveVehicle = geminiService.fetchVehicleByVin(
                vin = vin,
                openPreview = openPreview,
                nhtsaHint = nhtsaHints,
                preferredYear = preferredYear,
            )

            // Persist to Room local cache
            localDb.vehicleCacheDao().upsert(
                CachedVehicleEntity(
                    vin = vin,
                    payloadJson = LocalCacheSerializer.vehicleToJson(liveVehicle),
                    updatedAtMillis = System.currentTimeMillis(),
                )
            )

            // Persist to Firestore cloud cache (non-fatal if offline, logged via handleFirestoreError)
            try {
                val docRef = db.collection("users").document(uid).collection("vehicles").document(vin)
                val existing = docRef.get().await()
                if (existing.exists()) {
                    val updatePayload = liveVehicle.toFirestoreCreateMap(uid)
                        .toMutableMap()
                        .apply {
                            remove("userId")
                            remove("vin")
                            remove("createdAt")
                        }
                    docRef.update(updatePayload).await()
                } else {
                    docRef.set(liveVehicle.toFirestoreCreateMap(uid)).await()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.WRITE, docPath)
                Log.w(TAG, "Cloud cache write skipped: ${e.message}")
            }

            Result.success(liveVehicle)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "VIN lookup failed for $vin", e)
            Result.failure(e)
        }
    }

    /**
     * Cache-First + Live Fetch Reverse OEM Lookup:
     * 1) Local Room Cache -> 2) Firestore Cloud Cache -> 3) Gemini + Google Search Grounding -> Auto-Save
     */
    suspend fun lookupOemPart(userId: String, rawCode: String, forceRefresh: Boolean = false): Result<OemPartLookupResult> {
        val displayCode = rawCode.trim().uppercase(Locale.ROOT)
        val docId = normalizeOemDocId(rawCode)
        if (docId.length < 2) {
            return Result.failure(
                IllegalArgumentException("Geçerli bir OEM parça kodu girin (en az 2 karakter) / Enter a valid OEM code")
            )
        }

        val docPath = "users/$userId/oem_parts/$docId"
        return try {
            val uid = requireUserId(userId)

            if (!forceRefresh) {
                val localEntity = localDb.oemCacheDao().getByOemCode(docId)
                if (localEntity != null) {
                    return Result.success(
                        LocalCacheSerializer.oemFromJson(localEntity.payloadJson, cacheSource = "LOCAL_CACHE")
                    )
                }

                val cloudSnap = db.collection("users").document(uid)
                    .collection("oem_parts").document(docId)
                    .get()
                    .await()
                if (cloudSnap.exists()) {
                    val fromCloud = OemPartLookupResult.fromDocument(cloudSnap, cacheSource = "CLOUD_CACHE")
                    localDb.oemCacheDao().upsert(
                        CachedOemEntity(
                            oemCode = docId,
                            payloadJson = LocalCacheSerializer.oemToJson(fromCloud),
                            updatedAtMillis = System.currentTimeMillis(),
                        )
                    )
                    return Result.success(fromCloud)
                }
            }

            val livePart = geminiService.fetchOemPart(displayCode)

            localDb.oemCacheDao().upsert(
                CachedOemEntity(
                    oemCode = docId,
                    payloadJson = LocalCacheSerializer.oemToJson(livePart),
                    updatedAtMillis = System.currentTimeMillis(),
                )
            )

            try {
                val docRef = db.collection("users").document(uid).collection("oem_parts").document(docId)
                val existing = docRef.get().await()
                if (existing.exists()) {
                    val updatePayload = livePart.toFirestoreCreateMap(uid)
                        .toMutableMap()
                        .apply {
                            remove("userId")
                            remove("oemCode")
                            remove("createdAt")
                        }
                    docRef.update(updatePayload).await()
                } else {
                    docRef.set(livePart.toFirestoreCreateMap(uid)).await()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.WRITE, docPath)
                Log.w(TAG, "Cloud OEM cache write skipped: ${e.message}")
            }

            Result.success(livePart)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "OEM lookup failed for $displayCode", e)
            Result.failure(e)
        }
    }
}
