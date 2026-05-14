package com.shivansh.weathersnap.ui.weather

import com.shivansh.weathersnap.data.model.WeatherInfo
import com.shivansh.weathersnap.data.remote.dto.CityResult
import com.shivansh.weathersnap.data.repository.WeatherRepository
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class WeatherViewModelTest {

    private lateinit var weatherRepository: WeatherRepository
    private lateinit var viewModel: WeatherViewModel
    private val testDispatcher = UnconfinedTestDispatcher()

    private val testCity = CityResult(
        id = 1,
        name = "Mumbai",
        latitude = 19.0,
        longitude = 72.8,
        country = "India",
        admin1 = "Maharashtra",
        countryCode = "IN"
    )

    private val testWeather = WeatherInfo(
        cityName = "Mumbai, Maharashtra, India",
        temperature = 32.0,
        condition = "Partly Cloudy",
        humidity = 75,
        windSpeed = 15.0,
        pressure = 1010.0,
        latitude = 19.0,
        longitude = 72.8
    )

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        weatherRepository = mockk()
        viewModel = WeatherViewModel(weatherRepository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial state is empty`() {
        val state = viewModel.uiState.value
        assertEquals("", state.searchQuery)
        assertNull(state.weatherInfo)
        assertTrue(state.citySuggestions.isEmpty())
        assertFalse(state.isLoadingWeather)
        assertFalse(state.isLoadingSuggestions)
    }

    @Test
    fun `query with 2 or fewer chars does not trigger search`() = runTest {
        viewModel.onSearchQueryChanged("ab")

        val state = viewModel.uiState.value
        assertEquals("ab", state.searchQuery)
        assertFalse(state.showSuggestions)
        assertTrue(state.citySuggestions.isEmpty())
    }

    @Test
    fun `onCitySelected fetches weather and updates state`() = runTest {
        coEvery { weatherRepository.getWeather(testCity) } returns Result.success(testWeather)

        viewModel.onCitySelected(testCity)

        val state = viewModel.uiState.value
        assertNotNull(state.weatherInfo)
        assertEquals("Mumbai, Maharashtra, India", state.weatherInfo?.cityName)
        assertEquals(32.0, state.weatherInfo?.temperature ?: 0.0, 0.01)
        assertFalse(state.isLoadingWeather)
        assertFalse(state.showSuggestions)
    }

    @Test
    fun `onCitySelected shows error on failure`() = runTest {
        coEvery { weatherRepository.getWeather(testCity) } returns
                Result.failure(RuntimeException("Connection failed"))

        viewModel.onCitySelected(testCity)

        val state = viewModel.uiState.value
        assertNull(state.weatherInfo)
        assertNotNull(state.error)
        assertEquals("Connection failed", state.error)
        assertFalse(state.isLoadingWeather)
    }

    @Test
    fun `clearError removes error from state`() {
        // Force an error state
        coEvery { weatherRepository.getWeather(any()) } returns
                Result.failure(RuntimeException("Error"))

        runTest {
            viewModel.onCitySelected(testCity)
        }

        assertNotNull(viewModel.uiState.value.error)

        viewModel.clearError()

        assertNull(viewModel.uiState.value.error)
    }

    @Test
    fun `dismissSuggestions hides suggestions`() = runTest {
        viewModel.dismissSuggestions()
        assertFalse(viewModel.uiState.value.showSuggestions)
    }
}
