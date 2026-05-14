package com.shivansh.weathersnap.data.remote.dto

import com.google.gson.annotations.SerializedName

data class GeocodingResponse(
    @SerializedName("results") val results: List<CityResult>?
)

data class CityResult(
    @SerializedName("id") val id: Long,
    @SerializedName("name") val name: String,
    @SerializedName("latitude") val latitude: Double,
    @SerializedName("longitude") val longitude: Double,
    @SerializedName("country") val country: String?,
    @SerializedName("admin1") val admin1: String?,
    @SerializedName("country_code") val countryCode: String?
) {
    fun displayName(): String {
        val parts = mutableListOf(name)
        admin1?.let { parts.add(it) }
        country?.let { parts.add(it) }
        return parts.joinToString(", ")
    }
}
