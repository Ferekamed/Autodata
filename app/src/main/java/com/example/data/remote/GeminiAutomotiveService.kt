package com.example.data.remote

import android.util.Log
import com.example.model.CompatibleVehicleEntry
import com.example.model.FluidSpecs
import com.example.model.MaintenanceInterval
import com.example.model.OemPartLookupResult
import com.example.model.SkeletonPartSpec
import com.example.model.TireWheelSpecs
import com.example.model.VehicleTechnicalData
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.Tool
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject

class GeminiAutomotiveService {
    companion object {
        private const val TAG = "GeminiAutomotive"
        private const val AI_TIMEOUT_MS = 60_000L
    }

    private val groundedSearchModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            tools = listOf(Tool.googleSearch()),
        )
    }

    private val vehicleSchema = Schema.obj(
        properties = mapOf(
            "make" to Schema.string(description = "Vehicle manufacturer make (e.g. Volkswagen, Renault, Fiat, Ford, BMW, Togg)"),
            "model" to Schema.string(description = "Vehicle model and generation (e.g. Golf VII, Megane IV, Egea Sedan)"),
            "year" to Schema.integer(description = "Model year as 4-digit integer"),
            "trim" to Schema.string(description = "Trim / market edition in Turkey"),
            "engineCode" to Schema.string(description = "Specific engine code (e.g. DDYA, K9K, 55280444)"),
            "horsepower" to Schema.string(description = "Engine power and torque (e.g. 115 HP / 250 Nm)"),
            "fuelType" to Schema.string(description = "Fuel type (e.g. Diesel / Dizel, Gasoline / Benzin, Hybrid, Electric)"),
            "transmission" to Schema.string(description = "Transmission name and code (e.g. 7-Speed DSG DQ200, 6-Speed Manual)"),
            "driveType" to Schema.string(description = "Drivetrain (e.g. FWD, RWD, AWD)"),
            "exteriorImageUrl" to Schema.string(description = "Direct HTTPS image URL for exterior photo of this vehicle model from Wikimedia/official sources, or empty string if uncertain"),
            "interiorImageUrl" to Schema.string(description = "Direct HTTPS image URL for interior cockpit photo of this vehicle model from Wikimedia/official sources, or empty string if uncertain"),
            "sourceNote" to Schema.string(description = "Brief technical source summary (e.g. WMI + Turkish Market Catalog + Web Search)"),
            "tireSpecs" to Schema.obj(
                properties = mapOf(
                    "frontTire" to Schema.string(),
                    "rearTire" to Schema.string(),
                    "rimSize" to Schema.string(),
                    "boltPattern" to Schema.string(),
                    "centerBore" to Schema.string(),
                    "pressureUnloadedFront" to Schema.string(),
                    "pressureUnloadedRear" to Schema.string(),
                    "pressureLoadedFront" to Schema.string(),
                    "pressureLoadedRear" to Schema.string(),
                )
            ),
            "fluidSpecs" to Schema.obj(
                properties = mapOf(
                    "oilViscosity" to Schema.string(),
                    "oilApproval" to Schema.string(),
                    "oilCapacityWithFilter" to Schema.string(),
                    "oilCapacityWithoutFilter" to Schema.string(),
                    "coolantType" to Schema.string(),
                    "coolantCapacity" to Schema.string(),
                    "transmissionFluid" to Schema.string(),
                    "brakeFluid" to Schema.string(),
                    "adBlueCapacity" to Schema.string(),
                )
            ),
            "maintenanceList" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "intervalKm" to Schema.integer(),
                        "isHeavy" to Schema.boolean(),
                        "titleTr" to Schema.string(),
                        "titleEn" to Schema.string(),
                        "laborHours" to Schema.string(),
                        "parts" to Schema.array(items = Schema.string(), description = "OEM part codes + descriptions"),
                    )
                )
            ),
            "skeletonParts" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "partKey" to Schema.string(description = "One of: front_bumper, hood, front_left_fender, front_right_fender, windshield_a_pillars, roof_b_pillars, front_left_door, front_right_door, rear_left_door, rear_right_door, c_pillars_quarter, rear_bumper_tailgate, chassis_rails, dashboard_torpido, steering_column, center_console, front_left_seat, front_right_seat, rear_seat_bench, door_trim_panels"),
                        "oemCode" to Schema.string(),
                        "nameTr" to Schema.string(),
                        "nameEn" to Schema.string(),
                        "notesTr" to Schema.string(),
                        "notesEn" to Schema.string(),
                    )
                )
            ),
        )
    )

    private val oemSchema = Schema.obj(
        properties = mapOf(
            "partNameTr" to Schema.string(),
            "partNameEn" to Schema.string(),
            "category" to Schema.string(),
            "descriptionTr" to Schema.string(),
            "descriptionEn" to Schema.string(),
            "crossReferences" to Schema.array(items = Schema.string()),
            "compatibleVehicles" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "make" to Schema.string(),
                        "model" to Schema.string(),
                        "years" to Schema.string(),
                        "engine" to Schema.string(),
                    )
                )
            ),
        )
    )

    private val structuredVehicleModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = vehicleSchema
            },
        )
    }

    private val structuredOemModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = oemSchema
            },
        )
    }

    private val wikimediaImageService = WikimediaImageService()

    suspend fun fetchVehicleByVin(
        vin: String,
        openPreview: OpenVinDecodePreview,
        nhtsaHint: NhtsaVinResult?,
        preferredYear: Int? = null,
    ): VehicleTechnicalData {
        val resolvedTargetYear = preferredYear ?: openPreview.primaryYear
        val formatLabel = if (openPreview.formatType == ChassisFormatType.PRE_ISO_CLASSIC) {
            "PRE-ISO CLASSIC CHASSIS NUMBER (6-16 chars, 1980-1996 European/Turkish pre-17-digit standard)"
        } else {
            "ISO 3779 17-CHAR VIN"
        }
        val isoBlock = """
            Chassis Format=$formatLabel
            WMI/Prefix=${openPreview.wmi}, VDS=${openPreview.vds}, VIS=${openPreview.vis}
            Detected Make=${openPreview.detectedMake ?: "Decode from prefix/WMI"}
            Origin=${openPreview.originCountryEn ?: "Unknown"} (${openPreview.originCountryTr ?: ""})
            Turkish Market Models Hint=${openPreview.eraModelsByYearHint.ifBlank { openPreview.marketNote }}
            Decoded Model Year=${resolvedTargetYear ?: "Infer from classic chassis prefix/serial era (1980-1996) or 10th char '${openPreview.yearCode}'"}
            ${if (openPreview.alternateYear != null && preferredYear == null) "Alternate 30-yr Cycle Year=${openPreview.alternateYear} (use $resolvedTargetYear unless WMI/VDS proves otherwise)" else ""}
        """.trimIndent()

        val hintBlock = if (nhtsaHint != null) {
            """
            NHTSA vPIC Open API decoded hints:
            Make=${nhtsaHint.make}, Model=${nhtsaHint.model}, Year=${nhtsaHint.modelYear},
            Trim=${nhtsaHint.trim}, Engine=${nhtsaHint.engineModel} ${nhtsaHint.displacementL}L,
            Fuel=${nhtsaHint.fuelTypePrimary}, Transmission=${nhtsaHint.transmissionStyle}, Drive=${nhtsaHint.driveType}
            """.trimIndent()
        } else {
            "NHTSA vPIC returned no US record (standard for European/Turkish/Asian domestic WMIs from 1980 to present/future)."
        }

        // Phase 1: Live Google Search Grounding for Turkish market vehicle specs (1980 - current & upcoming) & photo URLs
        val groundedContext = try {
            withTimeout(28_000L) {
                val searchPrompt = """
                    Research automotive technical service specifications for VIN: $vin (Turkish & European market vehicle, 1980 to current/future model years).
                    $isoBlock
                    $hintBlock
                    Find:
                    1. Exact Make, Model, Generation/Chassis Code (e.g. W124, E36, Golf Mk2/Mk7, Tofaş Şahin/Egea, Renault R19/Megane, Togg T10X, Chery Tiggo, BYD Atto 3), Model Year, Engine Code, Fuel, Transmission.
                    2. Factory tire sizes, wheel rim size, bolt pattern (PCD), center bore, unloaded & loaded tire pressures (PSI & Bar).
                    3. Engine oil viscosity & OEM approval spec (including classic 1980-1999 10W-40 / 15W-40 or modern 0W-20 / 5W-30 or EV reducer oil if electric), oil capacity with/without filter (Liters), coolant type/color & capacity, transmission fluid, brake fluid, AdBlue if diesel.
                    4. Periodic maintenance intervals (10,000 / 15,000 / 30,000 / 60,000 / 90,000 km) with real OEM filter part numbers and labor hours.
                    5. OEM body & interior part numbers for bumpers, hood, fenders, doors, roof, pillars, chassis rails, dashboard, steering column, center console, seats, and door trims.
                    6. Publicly accessible Wikimedia Commons or official direct HTTPS image URLs for this car's exterior and interior cockpit.
                """.trimIndent()
                groundedSearchModel.generateContent(searchPrompt).text.orEmpty()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Google Search grounding step skipped/failed, falling back to direct model knowledge: ${e.message}")
            ""
        }

        // Phase 2: Strict structured JSON output matching schema
        val structurePrompt = """
            You are an expert Turkish & European automotive technical database engineer covering all models sold in Turkey from 1980 to current & upcoming model years.
            Produce complete, accurate, non-empty technical data for VIN: $vin.
            $isoBlock
            $hintBlock
            ${if (groundedContext.isNotBlank()) "Web Grounded Research:\n$groundedContext" else ""}

            CRITICAL RULES:
            - Populate all 20 skeletonParts keys exactly:
              front_bumper, hood, front_left_fender, front_right_fender, windshield_a_pillars,
              roof_b_pillars, front_left_door, front_right_door, rear_left_door, rear_right_door,
              c_pillars_quarter, rear_bumper_tailgate, chassis_rails,
              dashboard_torpido, steering_column, center_console, front_left_seat, front_right_seat,
              rear_seat_bench, door_trim_panels.
            - Provide realistic OEM part codes matching the vehicle's manufacturer and era (1980-2026+).
            - Provide at least 4 maintenanceList intervals matching the era (e.g. 10000/15000, 30000, 60000 isHeavy=true, 90000/120000 isHeavy=true).
            - For exteriorImageUrl and interiorImageUrl, only return valid https:// image URLs ending in .jpg/.jpeg/.png/.webp or Wikimedia Commons direct upload URLs found in the grounded research; otherwise return "".
        """.trimIndent()

        try {
            val response = withTimeout(AI_TIMEOUT_MS) {
                structuredVehicleModel.generateContent(structurePrompt)
            }
            val jsonText = response.text ?: throw IllegalStateException("Empty Gemini response")
            var parsed = parseVehicleJson(vin, jsonText)

            // Open-source Wikimedia Commons fallback if image URLs are empty
            val resolvedExterior = if (parsed.exteriorImageUrl.startsWith("https://")) {
                parsed.exteriorImageUrl
            } else {
                wikimediaImageService.findVehicleImageUrl(parsed.make, parsed.model, parsed.year, interior = false)
            }
            val resolvedInterior = if (parsed.interiorImageUrl.startsWith("https://")) {
                parsed.interiorImageUrl
            } else {
                wikimediaImageService.findVehicleImageUrl(parsed.make, parsed.model, parsed.year, interior = true)
            }

            val sourceSummary = buildList {
                if (openPreview.formatType == ChassisFormatType.PRE_ISO_CLASSIC) {
                    add("Pre-ISO Classic (${openPreview.wmi})")
                } else {
                    add("ISO 3779 (${openPreview.wmi})")
                }
                if (nhtsaHint != null) add("NHTSA vPIC")
                if (resolvedExterior.isNotBlank() || resolvedInterior.isNotBlank()) add("Wikimedia")
                add("Gemini Search")
            }.joinToString(" + ")

            parsed = parsed.copy(
                exteriorImageUrl = resolvedExterior,
                interiorImageUrl = resolvedInterior,
                sourceNote = sourceSummary,
            )
            return parsed
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Vehicle lookup timed out", e)
            throw IllegalStateException("Araç sorgulama zaman aşımına uğradı / VIN lookup timed out.", e)
        } catch (e: CancellationException) {
            throw e
        }
    }

    suspend fun fetchOemPart(oemCode: String): OemPartLookupResult {
        val groundedContext = try {
            withTimeout(25_000L) {
                groundedSearchModel.generateContent(
                    "Identify automotive OEM part number '$oemCode'. List exact part name in Turkish and English, category, aftermarket cross-reference codes (Bosch, Mann, Mahle, Valeo, TRW, etc.), and compatible vehicles sold in Turkey (Make, Model, Years, Engine codes)."
                ).text.orEmpty()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "OEM grounding skipped: ${e.message}")
            ""
        }

        val prompt = """
            Structure complete technical data for OEM part code: $oemCode.
            ${if (groundedContext.isNotBlank()) "Web Grounded Research:\n$groundedContext" else ""}
            Focus on Turkish market compatibility (brand, model, years, engine code), Turkish & English part names, and aftermarket cross-references.
        """.trimIndent()

        try {
            val response = withTimeout(AI_TIMEOUT_MS) {
                structuredOemModel.generateContent(prompt)
            }
            val jsonText = response.text ?: throw IllegalStateException("Empty Gemini response")
            val obj = JSONObject(jsonText)
            val refsArr = obj.optJSONArray("crossReferences") ?: JSONArray()
            val compatArr = obj.optJSONArray("compatibleVehicles") ?: JSONArray()
            return OemPartLookupResult(
                oemCode = oemCode,
                partNameTr = obj.optString("partNameTr", "Yedek Parça"),
                partNameEn = obj.optString("partNameEn", "Spare Part"),
                category = obj.optString("category", "General"),
                descriptionTr = obj.optString("descriptionTr"),
                descriptionEn = obj.optString("descriptionEn"),
                crossReferences = (0 until refsArr.length()).map { refsArr.optString(it) }.filter { it.isNotBlank() },
                compatibleVehicles = (0 until compatArr.length()).map { i ->
                    val cv = compatArr.getJSONObject(i)
                    CompatibleVehicleEntry(
                        make = cv.optString("make"),
                        model = cv.optString("model"),
                        years = cv.optString("years"),
                        engine = cv.optString("engine"),
                    )
                },
                cacheSourceLabel = "GEMINI_LIVE",
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "OEM lookup timed out", e)
            throw IllegalStateException("OEM parça sorgusu zaman aşımına uğradı / OEM lookup timed out.", e)
        } catch (e: CancellationException) {
            throw e
        }
    }

    private fun parseVehicleJson(vin: String, jsonText: String): VehicleTechnicalData {
        val obj = JSONObject(jsonText)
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
                titleTr = m.optString("titleTr", "Periyodik Bakım"),
                titleEn = m.optString("titleEn", "Periodic Maintenance"),
                laborHours = m.optString("laborHours", "1.5 saat / hrs"),
                parts = (0 until pArr.length()).map { pArr.optString(it) }.filter { it.isNotBlank() },
            )
        }.sortedBy { it.intervalKm }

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
        }.filter { it.partKey.isNotBlank() }

        return VehicleTechnicalData(
            vin = vin,
            make = obj.optString("make", "Unknown"),
            model = obj.optString("model", "Unknown"),
            year = obj.optInt("year", 2020),
            trim = obj.optString("trim"),
            engineCode = obj.optString("engineCode", "N/A"),
            horsepower = obj.optString("horsepower"),
            fuelType = obj.optString("fuelType", "N/A"),
            transmission = obj.optString("transmission", "N/A"),
            driveType = obj.optString("driveType"),
            exteriorImageUrl = obj.optString("exteriorImageUrl"),
            interiorImageUrl = obj.optString("interiorImageUrl"),
            sourceNote = obj.optString("sourceNote", "Gemini 3.8 + Google Search"),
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
            cacheSourceLabel = "GEMINI_LIVE",
        )
    }
}
