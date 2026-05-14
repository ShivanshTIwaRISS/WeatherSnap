package com.shivansh.weathersnap.data.model

/**
 * Domain model for weather data displayed in the UI and passed between screens.
 */
data class WeatherInfo(
    val cityName: String,
    val temperature: Double,
    val condition: String,
    val humidity: Int,
    val windSpeed: Double,
    val pressure: Double,
    val latitude: Double,
    val longitude: Double
)
