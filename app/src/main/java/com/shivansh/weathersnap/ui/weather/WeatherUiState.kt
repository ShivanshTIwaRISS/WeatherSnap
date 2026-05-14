package com.shivansh.weathersnap.ui.weather

import com.shivansh.weathersnap.data.model.WeatherInfo
import com.shivansh.weathersnap.data.remote.dto.CityResult

data class WeatherUiState(
    val searchQuery: String = "",
    val citySuggestions: List<CityResult> = emptyList(),
    val isLoadingSuggestions: Boolean = false,
    val selectedCity: CityResult? = null,
    val weatherInfo: WeatherInfo? = null,
    val isLoadingWeather: Boolean = false,
    val error: String? = null,
    val showSuggestions: Boolean = false
)
