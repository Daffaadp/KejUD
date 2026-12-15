package com.kejud.app.data.remote

import com.kejud.app.domain.model.Hospital
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET

data class HospitalDto(
    val id: String,
    val name: String,
    val address: String,
    val latitude: Double,
    val longitude: Double,
    val hasNeurologyClinic: Boolean,
    val acceptsBpjs: Boolean,
    val rating: Double,
    val is24Hours: Boolean,
    val phoneNumber: String?
) {
    fun toDomain() = Hospital(
        id, name, address, latitude, longitude,
        hasNeurologyClinic, acceptsBpjs, rating, is24Hours, phoneNumber
    )
}

interface HospitalApiService {
    @GET("v1/hospitals.json")
    suspend fun getHospitals(): List<HospitalDto>

    companion object {
        // Ganti dengan server mock/JSON publik milik Anda.
        const val BASE_URL = "https://api.example-mock.dev/"

        fun create(baseUrl: String = BASE_URL): HospitalApiService =
            Retrofit.Builder()
                .baseUrl(baseUrl)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(HospitalApiService::class.java)
    }
}
