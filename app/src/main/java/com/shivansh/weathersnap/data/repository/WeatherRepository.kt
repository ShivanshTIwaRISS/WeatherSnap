package com.shivansh.weathersnap.data.repository

import com.shivansh.weathersnap.data.model.WeatherInfo
import com.shivansh.weathersnap.data.remote.GeocodingApi
import com.shivansh.weathersnap.data.remote.WeatherApi
import com.shivansh.weathersnap.data.remote.dto.CityResult
import com.shivansh.weathersnap.util.WeatherCodeMapper
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WeatherRepository @Inject constructor(
    private val geocodingApi: GeocodingApi,
    private val weatherApi: WeatherApi
) {
    // In-memory cache for city suggestions to avoid repeated API calls
    private val cityCache = mutableMapOf<String, List<CityResult>>()
    private val cacheMutex = Mutex()

    /**
     * Search cities with caching. Returns cached results if available for the query.
     */
    suspend fun searchCities(query: String): Result<List<CityResult>> {
        return try {
            // Check cache first
            cacheMutex.withLock {
                cityCache[query.lowercase()]?.let {
                    return Result.success(it)
                }
            }

            val response = geocodingApi.searchCities(name = query)
            val results = response.results ?: emptyList()

            // Cache the results
            cacheMutex.withLock {
                cityCache[query.lowercase()] = results
            }

            Result.success(results)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Fetch current weather for the given coordinates and city name.
     */
    suspend fun getWeather(city: CityResult): Result<WeatherInfo> {
        return try {
            val response = weatherApi.getWeather(
                latitude = city.latitude,
                longitude = city.longitude
            )

            val current = response.current
                ?: return Result.failure(Exception("No weather data available"))

            val weatherInfo = WeatherInfo(
                cityName = city.displayName(),
                temperature = current.temperature ?: 0.0,
                condition = WeatherCodeMapper.getCondition(current.weatherCode),
                humidity = current.humidity ?: 0,
                windSpeed = current.windSpeed ?: 0.0,
                pressure = current.pressure ?: 0.0,
                latitude = city.latitude,
                longitude = city.longitude
            )

            Result.success(weatherInfo)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Clear the city suggestions cache.
     */
    suspend fun clearCache() {
        cacheMutex.withLock {
            cityCache.clear()
        }
    }
}
