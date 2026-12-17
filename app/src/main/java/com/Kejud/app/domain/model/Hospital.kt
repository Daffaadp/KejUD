package com.kejud.app.domain.model

data class Hospital(
    val id: String,
    val name: String,
    val address: String,
    val latitude: Double,
    val longitude: Double,
    val hasNeurologyClinic: Boolean,
    val acceptsBpjs: Boolean,
    val rating: Double,
    /** Layanan IGD 24 jam. */
    val is24Hours: Boolean,
    val phoneNumber: String?
)

data class HospitalRankedItem(
    val hospital: Hospital,
    /** null bila lokasi pengguna tidak tersedia (GPS mati). */
    val distanceKm: Double?,
    val preferenceScore: Double,
    val rank: Int
)
