package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class NhtsaDecodeResponse(
    @Json(name = "Results") val results: List<NhtsaVinResult> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class NhtsaVinResult(
    @Json(name = "Make") val make: String? = null,
    @Json(name = "Model") val model: String? = null,
    @Json(name = "ModelYear") val modelYear: String? = null,
    @Json(name = "Trim") val trim: String? = null,
    @Json(name = "EngineModel") val engineModel: String? = null,
    @Json(name = "DisplacementL") val displacementL: String? = null,
    @Json(name = "FuelTypePrimary") val fuelTypePrimary: String? = null,
    @Json(name = "TransmissionStyle") val transmissionStyle: String? = null,
    @Json(name = "DriveType") val driveType: String? = null,
    @Json(name = "PlantCountry") val plantCountry: String? = null,
    @Json(name = "ErrorCode") val errorCode: String? = null,
)

interface NhtsaVpicApi {
    @GET("api/vehicles/DecodeVinValuesExtended/{vin}?format=json")
    suspend fun decodeVin(@Path("vin") vin: String): NhtsaDecodeResponse
}

class NhtsaApiService {
    private val api: NhtsaVpicApi by lazy {
        val moshi = Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
        val client = OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .build()
        Retrofit.Builder()
            .baseUrl("https://vpic.nhtsa.dot.gov/")
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(NhtsaVpicApi::class.java)
    }

    suspend fun tryDecodeHints(vin: String): NhtsaVinResult? {
        return try {
            val response = api.decodeVin(vin)
            val first = response.results.firstOrNull() ?: return null
            if (first.make.isNullOrBlank() && first.model.isNullOrBlank()) null else first
        } catch (_: Exception) {
            null
        }
    }
}
