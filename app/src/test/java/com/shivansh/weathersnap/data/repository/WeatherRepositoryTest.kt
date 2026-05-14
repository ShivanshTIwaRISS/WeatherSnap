package com.shivansh.weathersnap.data.repository

import com.shivansh.weathersnap.data.remote.GeocodingApi
import com.shivansh.weathersnap.data.remote.WeatherApi
import com.shivansh.weathersnap.data.remote.dto.CityResult
import com.shivansh.weathersnap.data.remote.dto.CurrentWeather
import com.shivansh.weathersnap.data.remote.dto.GeocodingResponse
import com.shivansh.weathersnap.data.remote.dto.WeatherResponse
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

class WeatherRepositoryTest {

    private lateinit var geocodingApi: GeocodingApi
    private lateinit var weatherApi: WeatherApi
    private lateinit var repository: WeatherRepository

    private val testCity = CityResult(
        id = 1,
        name = "Delhi",
        latitude = 28.6,
        longitude = 77.2,
        country = "India",
        admin1 = "Delhi",
        countryCode = "IN"
    )

    @Before
    fun setup() {
        geocodingApi = mockk()
        weatherApi = mockk()
        repository = WeatherRepository(geocodingApi, weatherApi)
    }

    @Test
    fun `searchCities returns results on success`() = runTest {
        coEvery { geocodingApi.searchCities(any()) } returns GeocodingResponse(
            results = listOf(testCity)
        )

        val result = repository.searchCities("Delhi")

        assertTrue(result.isSuccess)
        assertEquals(1, result.getOrNull()?.size)
        assertEquals("Delhi", result.getOrNull()?.first()?.name)
    }

    @Test
    fun `searchCities returns empty list when no results`() = runTest {
        coEvery { geocodingApi.searchCities(any()) } returns GeocodingResponse(results = null)

        val result = repository.searchCities("xyzabc")

        assertTrue(result.isSuccess)
        assertTrue(result.getOrNull()?.isEmpty() == true)
    }

    @Test
    fun `searchCities caches results for same query`() = runTest {
        coEvery { geocodingApi.searchCities(any()) } returns GeocodingResponse(
            results = listOf(testCity)
        )

        // First call - hits API
        repository.searchCities("Delhi")
        // Second call - should use cache
        repository.searchCities("Delhi")

        // API should only be called once
        coVerify(exactly = 1) { geocodingApi.searchCities(any()) }
    }

    @Test
    fun `searchCities cache is case-insensitive`() = runTest {
        coEvery { geocodingApi.searchCities(any()) } returns GeocodingResponse(
            results = listOf(testCity)
        )

        repository.searchCities("delhi")
        repository.searchCities("DELHI")

        coVerify(exactly = 1) { geocodingApi.searchCities(any()) }
    }

    @Test
    fun `searchCities returns failure on network error`() = runTest {
        coEvery { geocodingApi.searchCities(any()) } throws RuntimeException("Network error")

        val result = repository.searchCities("Delhi")

        assertTrue(result.isFailure)
        assertEquals("Network error", result.exceptionOrNull()?.message)
    }

    @Test
    fun `getWeather returns weather info on success`() = runTest {
        coEvery { weatherApi.getWeather(any(), any()) } returns WeatherResponse(
            current = CurrentWeather(
                temperature = 35.5,
                humidity = 60,
                weatherCode = 0,
                windSpeed = 12.0,
                pressure = 1013.0
            )
        )

        val result = repository.getWeather(testCity)

        assertTrue(result.isSuccess)
        val weather = result.getOrNull()!!
        assertEquals("Delhi, Delhi, India", weather.cityName)
        assertEquals(35.5, weather.temperature, 0.01)
        assertEquals(60, weather.humidity)
        assertEquals("Clear Sky", weather.condition)
        assertEquals(12.0, weather.windSpeed, 0.01)
        assertEquals(1013.0, weather.pressure, 0.01)
    }

    @Test
    fun `getWeather returns failure when current is null`() = runTest {
        coEvery { weatherApi.getWeather(any(), any()) } returns WeatherResponse(current = null)

        val result = repository.getWeather(testCity)

        assertTrue(result.isFailure)
        assertEquals("No weather data available", result.exceptionOrNull()?.message)
    }

    @Test
    fun `getWeather returns failure on network error`() = runTest {
        coEvery { weatherApi.getWeather(any(), any()) } throws RuntimeException("Timeout")

        val result = repository.getWeather(testCity)

        assertTrue(result.isFailure)
    }

    @Test
    fun `clearCache empties the cache`() = runTest {
        coEvery { geocodingApi.searchCities(any()) } returns GeocodingResponse(
            results = listOf(testCity)
        )

        repository.searchCities("Delhi")
        repository.clearCache()
        repository.searchCities("Delhi")

        // Should call API twice since cache was cleared
        coVerify(exactly = 2) { geocodingApi.searchCities(any()) }
    }
}
