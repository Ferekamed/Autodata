package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import java.util.Date

enum class SubscriptionStatus(val raw: String) {
    TRIAL("trial"),
    ACTIVE_PRO("active_pro"),
    EXPIRED("expired");

    companion object {
        fun fromRaw(raw: String?): SubscriptionStatus =
            entries.firstOrNull { it.raw == raw } ?: TRIAL
    }
}

@Keep
@IgnoreExtraProperties
data class UserLicenseProfile(
    val userId: String = "",
    val email: String = "",
    val displayName: String = "",
    val subscriptionStatus: SubscriptionStatus = SubscriptionStatus.TRIAL,
    val licenseExpiryDate: Timestamp? = null,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
    val isEmailVerified: Boolean = false,
) {
    fun remainingDays(): Long {
        val expiryMillis = licenseExpiryDate?.toDate()?.time ?: return 0L
        val diff = expiryMillis - System.currentTimeMillis()
        return if (diff <= 0L) 0L else (diff / 86_400_000L) + 1L
    }

    fun isAccessActive(): Boolean {
        if (subscriptionStatus == SubscriptionStatus.EXPIRED) return false
        val expiry = licenseExpiryDate?.toDate() ?: return true
        return expiry.after(Date())
    }

    companion object {
        fun fromSnapshot(doc: DocumentSnapshot, isEmailVerified: Boolean): UserLicenseProfile {
            val statusRaw = doc.getString("subscription_status")
            val expiry = doc.getTimestamp("license_expiry_date")
            val rawStatus = SubscriptionStatus.fromRaw(statusRaw)
            val resolvedStatus = if (expiry != null && expiry.toDate().before(Date()) && rawStatus != SubscriptionStatus.EXPIRED) {
                SubscriptionStatus.EXPIRED
            } else {
                rawStatus
            }
            return UserLicenseProfile(
                userId = doc.getString("userId") ?: doc.id,
                email = doc.getString("email").orEmpty(),
                displayName = doc.getString("displayName").orEmpty(),
                subscriptionStatus = resolvedStatus,
                licenseExpiryDate = expiry,
                createdAt = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
                updatedAt = doc.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
                isEmailVerified = isEmailVerified,
            )
        }
    }
}

enum class SkeletonSection {
    EXTERIOR,
    INTERIOR,
}

@Keep
data class TireWheelSpecs(
    val frontTire: String = "",
    val rearTire: String = "",
    val rimSize: String = "",
    val boltPattern: String = "",
    val centerBore: String = "",
    val pressureUnloadedFront: String = "",
    val pressureUnloadedRear: String = "",
    val pressureLoadedFront: String = "",
    val pressureLoadedRear: String = "",
) {
    fun toMap(): Map<String, Any> = mapOf(
        "frontTire" to frontTire,
        "rearTire" to rearTire,
        "rimSize" to rimSize,
        "boltPattern" to boltPattern,
        "centerBore" to centerBore,
        "pressureUnloadedFront" to pressureUnloadedFront,
        "pressureUnloadedRear" to pressureUnloadedRear,
        "pressureLoadedFront" to pressureLoadedFront,
        "pressureLoadedRear" to pressureLoadedRear,
    )

    companion object {
        fun fromMap(map: Map<*, *>?): TireWheelSpecs = TireWheelSpecs(
            frontTire = map?.get("frontTire") as? String ?: "",
            rearTire = map?.get("rearTire") as? String ?: "",
            rimSize = map?.get("rimSize") as? String ?: "",
            boltPattern = map?.get("boltPattern") as? String ?: "",
            centerBore = map?.get("centerBore") as? String ?: "",
            pressureUnloadedFront = map?.get("pressureUnloadedFront") as? String ?: "",
            pressureUnloadedRear = map?.get("pressureUnloadedRear") as? String ?: "",
            pressureLoadedFront = map?.get("pressureLoadedFront") as? String ?: "",
            pressureLoadedRear = map?.get("pressureLoadedRear") as? String ?: "",
        )
    }
}

@Keep
data class FluidSpecs(
    val oilViscosity: String = "",
    val oilApproval: String = "",
    val oilCapacityWithFilter: String = "",
    val oilCapacityWithoutFilter: String = "",
    val coolantType: String = "",
    val coolantCapacity: String = "",
    val transmissionFluid: String = "",
    val brakeFluid: String = "",
    val adBlueCapacity: String = "",
) {
    fun toMap(): Map<String, Any> = mapOf(
        "oilViscosity" to oilViscosity,
        "oilApproval" to oilApproval,
        "oilCapacityWithFilter" to oilCapacityWithFilter,
        "oilCapacityWithoutFilter" to oilCapacityWithoutFilter,
        "coolantType" to coolantType,
        "coolantCapacity" to coolantCapacity,
        "transmissionFluid" to transmissionFluid,
        "brakeFluid" to brakeFluid,
        "adBlueCapacity" to adBlueCapacity,
    )

    companion object {
        fun fromMap(map: Map<*, *>?): FluidSpecs = FluidSpecs(
            oilViscosity = map?.get("oilViscosity") as? String ?: "",
            oilApproval = map?.get("oilApproval") as? String ?: "",
            oilCapacityWithFilter = map?.get("oilCapacityWithFilter") as? String ?: "",
            oilCapacityWithoutFilter = map?.get("oilCapacityWithoutFilter") as? String ?: "",
            coolantType = map?.get("coolantType") as? String ?: "",
            coolantCapacity = map?.get("coolantCapacity") as? String ?: "",
            transmissionFluid = map?.get("transmissionFluid") as? String ?: "",
            brakeFluid = map?.get("brakeFluid") as? String ?: "",
            adBlueCapacity = map?.get("adBlueCapacity") as? String ?: "",
        )
    }
}

@Keep
data class MaintenanceInterval(
    val intervalKm: Int = 15000,
    val isHeavy: Boolean = false,
    val titleTr: String = "",
    val titleEn: String = "",
    val laborHours: String = "",
    val parts: List<String> = emptyList(),
) {
    fun toMap(): Map<String, Any> = mapOf(
        "intervalKm" to intervalKm,
        "isHeavy" to isHeavy,
        "titleTr" to titleTr,
        "titleEn" to titleEn,
        "laborHours" to laborHours,
        "parts" to parts,
    )

    companion object {
        fun fromMap(map: Map<*, *>?): MaintenanceInterval {
            val rawParts = (map?.get("parts") as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
            return MaintenanceInterval(
                intervalKm = (map?.get("intervalKm") as? Number)?.toInt() ?: 15000,
                isHeavy = map?.get("isHeavy") as? Boolean ?: false,
                titleTr = map?.get("titleTr") as? String ?: "",
                titleEn = map?.get("titleEn") as? String ?: "",
                laborHours = map?.get("laborHours") as? String ?: "",
                parts = rawParts,
            )
        }
    }
}

@Keep
data class SkeletonPartSpec(
    val partKey: String = "",
    val oemCode: String = "",
    val nameTr: String = "",
    val nameEn: String = "",
    val notesTr: String = "",
    val notesEn: String = "",
) {
    fun toMap(): Map<String, Any> = mapOf(
        "partKey" to partKey,
        "oemCode" to oemCode,
        "nameTr" to nameTr,
        "nameEn" to nameEn,
        "notesTr" to notesTr,
        "notesEn" to notesEn,
    )

    companion object {
        fun fromMap(map: Map<*, *>?): SkeletonPartSpec = SkeletonPartSpec(
            partKey = map?.get("partKey") as? String ?: "",
            oemCode = map?.get("oemCode") as? String ?: "",
            nameTr = map?.get("nameTr") as? String ?: "",
            nameEn = map?.get("nameEn") as? String ?: "",
            notesTr = map?.get("notesTr") as? String ?: "",
            notesEn = map?.get("notesEn") as? String ?: "",
        )
    }
}

@Keep
data class VehicleTechnicalData(
    val vin: String = "",
    val make: String = "",
    val model: String = "",
    val year: Int = 2020,
    val trim: String = "",
    val engineCode: String = "",
    val horsepower: String = "",
    val fuelType: String = "",
    val transmission: String = "",
    val driveType: String = "",
    val exteriorImageUrl: String = "",
    val interiorImageUrl: String = "",
    val sourceNote: String = "",
    val tireSpecs: TireWheelSpecs = TireWheelSpecs(),
    val fluidSpecs: FluidSpecs = FluidSpecs(),
    val maintenanceList: List<MaintenanceInterval> = emptyList(),
    val skeletonParts: List<SkeletonPartSpec> = emptyList(),
    val cacheSourceLabel: String = "LIVE",
) {
    fun toFirestoreCreateMap(userId: String): Map<String, Any> = mapOf(
        "userId" to userId,
        "vin" to vin,
        "make" to make.take(60).ifBlank { "Unknown" },
        "model" to model.take(80).ifBlank { "Unknown" },
        "year" to year.coerceIn(1980, 2045),
        "trim" to trim.take(80),
        "engineCode" to engineCode.take(60).ifBlank { "N/A" },
        "horsepower" to horsepower.take(40),
        "fuelType" to fuelType.take(40).ifBlank { "N/A" },
        "transmission" to transmission.take(60).ifBlank { "N/A" },
        "driveType" to driveType.take(40),
        "exteriorImageUrl" to exteriorImageUrl.take(500),
        "interiorImageUrl" to interiorImageUrl.take(500),
        "sourceNote" to sourceNote.take(120),
        "tireSpecs" to tireSpecs.toMap(),
        "fluidSpecs" to fluidSpecs.toMap(),
        "maintenanceList" to maintenanceList.take(20).map { it.toMap() },
        "skeletonParts" to skeletonParts.take(30).map { it.toMap() },
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
    )

    companion object {
        fun fromDocument(doc: DocumentSnapshot, cacheSource: String = "CLOUD_CACHE"): VehicleTechnicalData {
            val rawMaint = (doc.get("maintenanceList") as? List<*>)
                ?.mapNotNull { it as? Map<*, *> }
                ?.map { MaintenanceInterval.fromMap(it) }
                ?: emptyList()
            val rawParts = (doc.get("skeletonParts") as? List<*>)
                ?.mapNotNull { it as? Map<*, *> }
                ?.map { SkeletonPartSpec.fromMap(it) }
                ?: emptyList()
            return VehicleTechnicalData(
                vin = doc.getString("vin") ?: doc.id,
                make = doc.getString("make").orEmpty(),
                model = doc.getString("model").orEmpty(),
                year = (doc.getLong("year") ?: 2020L).toInt(),
                trim = doc.getString("trim").orEmpty(),
                engineCode = doc.getString("engineCode").orEmpty(),
                horsepower = doc.getString("horsepower").orEmpty(),
                fuelType = doc.getString("fuelType").orEmpty(),
                transmission = doc.getString("transmission").orEmpty(),
                driveType = doc.getString("driveType").orEmpty(),
                exteriorImageUrl = doc.getString("exteriorImageUrl").orEmpty(),
                interiorImageUrl = doc.getString("interiorImageUrl").orEmpty(),
                sourceNote = doc.getString("sourceNote").orEmpty(),
                tireSpecs = TireWheelSpecs.fromMap(doc.get("tireSpecs") as? Map<*, *>),
                fluidSpecs = FluidSpecs.fromMap(doc.get("fluidSpecs") as? Map<*, *>),
                maintenanceList = rawMaint,
                skeletonParts = rawParts,
                cacheSourceLabel = cacheSource,
            )
        }
    }
}

@Keep
data class CompatibleVehicleEntry(
    val make: String = "",
    val model: String = "",
    val years: String = "",
    val engine: String = "",
) {
    fun toMap(): Map<String, Any> = mapOf(
        "make" to make,
        "model" to model,
        "years" to years,
        "engine" to engine,
    )

    companion object {
        fun fromMap(map: Map<*, *>?): CompatibleVehicleEntry = CompatibleVehicleEntry(
            make = map?.get("make") as? String ?: "",
            model = map?.get("model") as? String ?: "",
            years = map?.get("years") as? String ?: "",
            engine = map?.get("engine") as? String ?: "",
        )
    }
}

@Keep
data class OemPartLookupResult(
    val oemCode: String = "",
    val partNameTr: String = "",
    val partNameEn: String = "",
    val category: String = "",
    val descriptionTr: String = "",
    val descriptionEn: String = "",
    val crossReferences: List<String> = emptyList(),
    val compatibleVehicles: List<CompatibleVehicleEntry> = emptyList(),
    val cacheSourceLabel: String = "LIVE",
) {
    fun toFirestoreCreateMap(userId: String): Map<String, Any> = mapOf(
        "userId" to userId,
        "oemCode" to oemCode.take(60),
        "partNameTr" to partNameTr.take(120).ifBlank { "Yedek Parça" },
        "partNameEn" to partNameEn.take(120).ifBlank { "Spare Part" },
        "category" to category.take(80).ifBlank { "General" },
        "descriptionTr" to descriptionTr.take(500),
        "descriptionEn" to descriptionEn.take(500),
        "crossReferences" to crossReferences.take(20),
        "compatibleVehicles" to compatibleVehicles.take(25).map { it.toMap() },
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
    )

    companion object {
        fun fromDocument(doc: DocumentSnapshot, cacheSource: String = "CLOUD_CACHE"): OemPartLookupResult {
            val refs = (doc.get("crossReferences") as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
            val compat = (doc.get("compatibleVehicles") as? List<*>)
                ?.mapNotNull { it as? Map<*, *> }
                ?.map { CompatibleVehicleEntry.fromMap(it) }
                ?: emptyList()
            return OemPartLookupResult(
                oemCode = doc.getString("oemCode") ?: doc.id,
                partNameTr = doc.getString("partNameTr").orEmpty(),
                partNameEn = doc.getString("partNameEn").orEmpty(),
                category = doc.getString("category").orEmpty(),
                descriptionTr = doc.getString("descriptionTr").orEmpty(),
                descriptionEn = doc.getString("descriptionEn").orEmpty(),
                crossReferences = refs,
                compatibleVehicles = compat,
                cacheSourceLabel = cacheSource,
            )
        }
    }
}
