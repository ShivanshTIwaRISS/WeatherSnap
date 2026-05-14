package com.shivansh.weathersnap.ui.weather

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shivansh.weathersnap.data.remote.dto.CityResult
import com.shivansh.weathersnap.data.repository.WeatherRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class WeatherViewModel @Inject constructor(
    private val weatherRepository: WeatherRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(WeatherUiState())
    val uiState: StateFlow<WeatherUiState> = _uiState.asStateFlow()

    private var searchJob: Job? = null

    /**
     * Called when the user types in the search field.
     * Debounces input and fetches city suggestions after >2 characters.
     */
    fun onSearchQueryChanged(query: String) {
        _uiState.update {
            it.copy(
                searchQuery = query,
                error = null
            )
        }

        // Cancel previous search job
        searchJob?.cancel()

        if (query.length <= 2) {
            _uiState.update {
                it.copy(
                    citySuggestions = emptyList(),
                    showSuggestions = false,
                    isLoadingSuggestions = false
                )
            }
            return
        }

        searchJob = viewModelScope.launch {
            // Debounce: wait 300ms before searching
            delay(300)

            _uiState.update { it.copy(isLoadingSuggestions = true, showSuggestions = true) }

            weatherRepository.searchCities(query)
                .onSuccess { cities ->
                    _uiState.update {
                        it.copy(
                            citySuggestions = cities,
                            isLoadingSuggestions = false,
                            showSuggestions = cities.isNotEmpty()
                        )
                    }
                }
                .onFailure { e ->
                    _uiState.update {
                        it.copy(
                            citySuggestions = emptyList(),
                            isLoadingSuggestions = false,
                            showSuggestions = false,
                            error = e.message ?: "Failed to search cities"
                        )
                    }
                }
        }
    }

    /**
     * Called when the user selects a city suggestion.
     * Fetches weather for the selected city.
     */
    fun onCitySelected(city: CityResult) {
        _uiState.update {
            it.copy(
                selectedCity = city,
                searchQuery = city.displayName(),
                showSuggestions = false,
                citySuggestions = emptyList(),
                isLoadingWeather = true,
                error = null,
                weatherInfo = null
            )
        }

        viewModelScope.launch {
            weatherRepository.getWeather(city)
                .onSuccess { weather ->
                    _uiState.update {
                        it.copy(
                            weatherInfo = weather,
                            isLoadingWeather = false
                        )
                    }
                }
                .onFailure { e ->
                    _uiState.update {
                        it.copy(
                            isLoadingWeather = false,
                            error = e.message ?: "Failed to fetch weather"
                        )
                    }
                }
        }
    }

    /**
     * Dismiss the suggestions dropdown.
     */
    fun dismissSuggestions() {
        _uiState.update { it.copy(showSuggestions = false) }
    }

    /**
     * Clear any error message.
     */
    fun clearError() {
        _uiState.update { it.copy(error = null) }
    }
}
