package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.localization.LanguageMode
import com.example.model.CompatibleVehicleEntry
import com.example.model.FluidSpecs
import com.example.model.MaintenanceInterval
import com.example.model.OemPartLookupResult
import com.example.model.SkeletonPartSpec
import com.example.model.TireWheelSpecs
import com.example.model.VehicleTechnicalData
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.dataStore by preferencesDataStore(name = "auto_data_pro_prefs")

class LanguagePreferences(private val context: Context) {
    private val keyLangMode = stringPreferencesKey("language_mode")

    val languageModeFlow: Flow<LanguageMode> = context.dataStore.data.map { prefs ->
        LanguageMode.fromCode(prefs[keyLangMode])
    }

    suspend fun setLanguageMode(mode: LanguageMode) {
        context.dataStore.edit { prefs ->
            prefs[keyLangMode] = mode.code
        }
    }
}

@Entity(tableName = "cached_vehicles")
data class CachedVehicleEntity(
    @PrimaryKey val vin: String,
    val payloadJson: String,
    val updatedAtMillis: Long,
)

@Entity(tableName = "cached_oem_parts")
data class CachedOemEntity(
    @PrimaryKey val oemCode: String,
    val payloadJson: String,
    val updatedAtMillis: Long,
)

@Dao
interface VehicleCacheDao {
    @Query("SELECT * FROM cached_vehicles WHERE vin = :vin LIMIT 1")
    suspend fun getByVin(vin: String): CachedVehicleEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: CachedVehicleEntity)

    @Query("SELECT * FROM cached_vehicles ORDER BY updatedAtMillis DESC LIMIT 10")
    fun observeRecent(): Flow<List<CachedVehicleEntity>>
}

@Dao
interface OemCacheDao {
    @Query("SELECT * FROM cached_oem_parts WHERE oemCode = :oemCode LIMIT 1")
    suspend fun getByOemCode(oemCode: String): CachedOemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: CachedOemEntity)

    @Query("SELECT * FROM cached_oem_parts ORDER BY updatedAtMillis DESC LIMIT 10")
    fun observeRecent(): Flow<List<CachedOemEntity>>
}

@Database(
    entities = [CachedVehicleEntity::class, CachedOemEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class AutoDataDatabase : RoomDatabase() {
    abstract fun vehicleCacheDao(): VehicleCacheDao
    abstract fun oemCacheDao(): OemCacheDao

    companion object {
        @Volatile
        private var instance: AutoDataDatabase? = null

        fun getInstance(context: Context): AutoDataDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AutoDataDatabase::class.java,
                    "auto_data_pro_cache.db",
                ).build().also { instance = it }
            }
        }
    }
}

object LocalCacheSerializer {
    fun vehicleToJson(v: VehicleTechnicalData): String {
        val root = JSONObject().apply {
            put("vin", v.vin)
            put("make", v.make)
            put("model", v.model)
            put("year", v.year)
            put("trim", v.trim)
            put("engineCode", v.engineCode)
            put("horsepower", v.horsepower)
            put("fuelType", v.fuelType)
            put("transmission", v.transmission)
            put("driveType", v.driveType)
            put("exteriorImageUrl", v.exteriorImageUrl)
            put("interiorImageUrl", v.interiorImageUrl)
            put("sourceNote", v.sourceNote)
            put("tireSpecs", JSONObject().apply {
                put("frontTire", v.tireSpecs.frontTire)
                put("rearTire", v.tireSpecs.rearTire)
                put("rimSize", v.tireSpecs.rimSize)
                put("boltPattern", v.tireSpecs.boltPattern)
                put("centerBore", v.tireSpecs.centerBore)
                put("pressureUnloadedFront", v.tireSpecs.pressureUnloadedFront)
                put("pressureUnloadedRear", v.tireSpecs.pressureUnloadedRear)
                put("pressureLoadedFront", v.tireSpecs.pressureLoadedFront)
                put("pressureLoadedRear", v.tireSpecs.pressureLoadedRear)
            })
            put("fluidSpecs", JSONObject().apply {
                put("oilViscosity", v.fluidSpecs.oilViscosity)
                put("oilApproval", v.fluidSpecs.oilApproval)
                put("oilCapacityWithFilter", v.fluidSpecs.oilCapacityWithFilter)
                put("oilCapacityWithoutFilter", v.fluidSpecs.oilCapacityWithoutFilter)
                put("coolantType", v.fluidSpecs.coolantType)
                put("coolantCapacity", v.fluidSpecs.coolantCapacity)
                put("transmissionFluid", v.fluidSpecs.transmissionFluid)
                put("brakeFluid", v.fluidSpecs.brakeFluid)
                put("adBlueCapacity", v.fluidSpecs.adBlueCapacity)
            })
            put("maintenanceList", JSONArray().apply {
                v.maintenanceList.forEach { m ->
                    put(JSONObject().apply {
                        put("intervalKm", m.intervalKm)
                        put("isHeavy", m.isHeavy)
                        put("titleTr", m.titleTr)
                        put("titleEn", m.titleEn)
                        put("laborHours", m.laborHours)
                        put("parts", JSONArray(m.parts))
                    })
                }
            })
            put("skeletonParts", JSONArray().apply {
                v.skeletonParts.forEach { p ->
                    put(JSONObject().apply {
                        put("partKey", p.partKey)
                        put("oemCode", p.oemCode)
                        put("nameTr", p.nameTr)
                        put("nameEn", p.nameEn)
                        put("notesTr", p.notesTr)
                        put("notesEn", p.notesEn)
                    })
                }
            })
        }
        return root.toString()
    }

    fun vehicleFromJson(jsonStr: String, cacheSource: String = "LOCAL_CACHE"): VehicleTechnicalData {
        val obj = JSONObject(jsonStr)
        val tire = obj.optJSONObject("tireSpecs")
        val fluid = obj.optJSONObject("fluidSpecs")
        val maintArr = obj.optJSONArray("maintenanceList") ?: JSONArray()
        val partsArr = obj.optJSONArray("skeletonParts") ?: JSONArray()

        val maintList = (0 until maintArr.length()).map { i ->
            val m = maintArr.getJSONObject(i)
            val pArr = m.optJSONArray("parts") ?: JSONArray()
            MaintenanceInterval(
                intervalKm = m.optInt("intervalKm", 15000),
                isHeavy = m.optBoolean("isHeavy", false),
                titleTr = m.optString("titleTr"),
                titleEn = m.optString("titleEn"),
                laborHours = m.optString("laborHours"),
                parts = (0 until pArr.length()).map { j -> pArr.optString(j) },
            )
        }

        val partList = (0 until partsArr.length()).map { i ->
            val p = partsArr.getJSONObject(i)
            SkeletonPartSpec(
                partKey = p.optString("partKey"),
                oemCode = p.optString("oemCode"),
                nameTr = p.optString("nameTr"),
                nameEn = p.optString("nameEn"),
                notesTr = p.optString("notesTr"),
                notesEn = p.optString("notesEn"),
            )
        }

        return VehicleTechnicalData(
            vin = obj.optString("vin"),
            make = obj.optString("make"),
            model = obj.optString("model"),
            year = obj.optInt("year", 2020),
            trim = obj.optString("trim"),
            engineCode = obj.optString("engineCode"),
            horsepower = obj.optString("horsepower"),
            fuelType = obj.optString("fuelType"),
            transmission = obj.optString("transmission"),
            driveType = obj.optString("driveType"),
            exteriorImageUrl = obj.optString("exteriorImageUrl"),
            interiorImageUrl = obj.optString("interiorImageUrl"),
            sourceNote = obj.optString("sourceNote"),
            tireSpecs = TireWheelSpecs(
                frontTire = tire?.optString("frontTire").orEmpty(),
                rearTire = tire?.optString("rearTire").orEmpty(),
                rimSize = tire?.optString("rimSize").orEmpty(),
                boltPattern = tire?.optString("boltPattern").orEmpty(),
                centerBore = tire?.optString("centerBore").orEmpty(),
                pressureUnloadedFront = tire?.optString("pressureUnloadedFront").orEmpty(),
                pressureUnloadedRear = tire?.optString("pressureUnloadedRear").orEmpty(),
                pressureLoadedFront = tire?.optString("pressureLoadedFront").orEmpty(),
                pressureLoadedRear = tire?.optString("pressureLoadedRear").orEmpty(),
            ),
            fluidSpecs = FluidSpecs(
                oilViscosity = fluid?.optString("oilViscosity").orEmpty(),
                oilApproval = fluid?.optString("oilApproval").orEmpty(),
                oilCapacityWithFilter = fluid?.optString("oilCapacityWithFilter").orEmpty(),
                oilCapacityWithoutFilter = fluid?.optString("oilCapacityWithoutFilter").orEmpty(),
                coolantType = fluid?.optString("coolantType").orEmpty(),
                coolantCapacity = fluid?.optString("coolantCapacity").orEmpty(),
                transmissionFluid = fluid?.optString("transmissionFluid").orEmpty(),
                brakeFluid = fluid?.optString("brakeFluid").orEmpty(),
                adBlueCapacity = fluid?.optString("adBlueCapacity").orEmpty(),
            ),
            maintenanceList = maintList,
            skeletonParts = partList,
            cacheSourceLabel = cacheSource,
        )
    }

    fun oemToJson(o: OemPartLookupResult): String {
        return JSONObject().apply {
            put("oemCode", o.oemCode)
            put("partNameTr", o.partNameTr)
            put("partNameEn", o.partNameEn)
            put("category", o.category)
            put("descriptionTr", o.descriptionTr)
            put("descriptionEn", o.descriptionEn)
            put("crossReferences", JSONArray(o.crossReferences))
            put("compatibleVehicles", JSONArray().apply {
                o.compatibleVehicles.forEach { cv ->
                    put(JSONObject().apply {
                        put("make", cv.make)
                        put("model", cv.model)
                        put("years", cv.years)
                        put("engine", cv.engine)
                    })
                }
            })
        }.toString()
    }

    fun oemFromJson(jsonStr: String, cacheSource: String = "LOCAL_CACHE"): OemPartLookupResult {
        val obj = JSONObject(jsonStr)
        val refsArr = obj.optJSONArray("crossReferences") ?: JSONArray()
        val compatArr = obj.optJSONArray("compatibleVehicles") ?: JSONArray()
        return OemPartLookupResult(
            oemCode = obj.optString("oemCode"),
            partNameTr = obj.optString("partNameTr"),
            partNameEn = obj.optString("partNameEn"),
            category = obj.optString("category"),
            descriptionTr = obj.optString("descriptionTr"),
            descriptionEn = obj.optString("descriptionEn"),
            crossReferences = (0 until refsArr.length()).map { refsArr.optString(it) },
            compatibleVehicles = (0 until compatArr.length()).map { i ->
                val cv = compatArr.getJSONObject(i)
                CompatibleVehicleEntry(
                    make = cv.optString("make"),
                    model = cv.optString("model"),
                    years = cv.optString("years"),
                    engine = cv.optString("engine"),
                )
            },
            cacheSourceLabel = cacheSource,
        )
    }
}
