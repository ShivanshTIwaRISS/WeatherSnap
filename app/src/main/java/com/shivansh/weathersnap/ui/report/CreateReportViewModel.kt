package com.shivansh.weathersnap.ui.report

import android.app.Application
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import com.shivansh.weathersnap.data.local.entity.ReportEntity
import com.shivansh.weathersnap.data.model.WeatherInfo
import com.shivansh.weathersnap.data.repository.ReportRepository
import com.shivansh.weathersnap.util.ImageCompressor
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import java.util.UUID
import javax.inject.Inject

data class CreateReportUiState(
    val weatherInfo: WeatherInfo? = null,
    val capturedImagePath: String? = null,
    val compressedImagePath: String? = null,
    val originalImageSize: Long = 0L,
    val compressedImageSize: Long = 0L,
    val notes: String = "",
    val isSaving: Boolean = false,
    val isSaved: Boolean = false,
    val error: String? = null,
    val draftId: String = ""
)

/**
 * ViewModel for CreateReportScreen.
 *
 * Developer Challenge: Uses SavedStateHandle to persist in-progress report data
 * across configuration changes and process death. The weather snapshot is preserved
 * exactly as it was when report creation started. A unique draftId prevents duplicate
 * saves. Temp image files are cleaned up after save or discard.
 */
@HiltViewModel
class CreateReportViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val reportRepository: ReportRepository,
    private val application: Application
) : ViewModel() {

    private val _uiState = MutableStateFlow(CreateReportUiState())
    val uiState: StateFlow<CreateReportUiState> = _uiState.asStateFlow()

    // Keys for SavedStateHandle persistence
    companion object {
        private const val KEY_WEATHER_JSON = "weatherJson"
        private const val KEY_CAPTURED_IMAGE = "draft_captured_image"
        private const val KEY_COMPRESSED_IMAGE = "draft_compressed_image"
        private const val KEY_ORIGINAL_SIZE = "draft_original_size"
        private const val KEY_COMPRESSED_SIZE = "draft_compressed_size"
        private const val KEY_NOTES = "draft_notes"
        private const val KEY_DRAFT_ID = "draft_id"
        private const val KEY_IS_SAVED = "draft_is_saved"
    }

    init {
        restoreOrInitializeDraft()
    }

    private fun restoreOrInitializeDraft() {
        // Check if we have a persisted draft (surviving rotation/process death)
        val existingDraftId = savedStateHandle.get<String>(KEY_DRAFT_ID)

        if (existingDraftId != null) {
            // Restore from SavedStateHandle
            val weatherJson = savedStateHandle.get<String>(KEY_WEATHER_JSON) ?: ""
            val decoded = try {
                URLDecoder.decode(weatherJson, StandardCharsets.UTF_8.toString())
            } catch (_: Exception) { weatherJson }

            val weatherInfo = try {
                Gson().fromJson(decoded, WeatherInfo::class.java)
            } catch (_: Exception) { null }

            _uiState.update {
                it.copy(
                    weatherInfo = weatherInfo,
                    capturedImagePath = savedStateHandle.get<String>(KEY_CAPTURED_IMAGE),
                    compressedImagePath = savedStateHandle.get<String>(KEY_COMPRESSED_IMAGE),
                    originalImageSize = savedStateHandle.get<Long>(KEY_ORIGINAL_SIZE) ?: 0L,
                    compressedImageSize = savedStateHandle.get<Long>(KEY_COMPRESSED_SIZE) ?: 0L,
                    notes = savedStateHandle.get<String>(KEY_NOTES) ?: "",
                    draftId = existingDraftId,
                    isSaved = savedStateHandle.get<Boolean>(KEY_IS_SAVED) ?: false
                )
            }
        } else {
            // Fresh start – parse weather from nav argument
            val weatherJson = savedStateHandle.get<String>("weatherJson") ?: ""
            val decoded = try {
                URLDecoder.decode(weatherJson, StandardCharsets.UTF_8.toString())
            } catch (_: Exception) { weatherJson }

            val weatherInfo = try {
                Gson().fromJson(decoded, WeatherInfo::class.java)
            } catch (_: Exception) { null }

            val draftId = UUID.randomUUID().toString()

            _uiState.update {
                it.copy(
                    weatherInfo = weatherInfo,
                    draftId = draftId
                )
            }

            // Persist initial draft state
            savedStateHandle[KEY_DRAFT_ID] = draftId
            savedStateHandle[KEY_WEATHER_JSON] = weatherJson
        }
    }

    /**
     * Set the captured image path (called when returning from Camera screen).
     * Immediately compresses the image.
     */
    fun setCapturedImage(imagePath: String?) {
        if (imagePath == null) return

        _uiState.update { it.copy(capturedImagePath = imagePath) }
        savedStateHandle[KEY_CAPTURED_IMAGE] = imagePath

        // Compress image in background
        viewModelScope.launch {
            try {
                val compressedFile = ImageCompressor.createCompressedFile(
                    application, _uiState.value.draftId
                )

                val (originalSize, compressedSize) = withContext(Dispatchers.IO) {
                    ImageCompressor.compressImage(
                        context = application,
                        originalPath = imagePath,
                        compressedPath = compressedFile.absolutePath
                    )
                }

                _uiState.update {
                    it.copy(
                        compressedImagePath = compressedFile.absolutePath,
                        originalImageSize = originalSize,
                        compressedImageSize = compressedSize
                    )
                }

                // Persist sizes
                savedStateHandle[KEY_COMPRESSED_IMAGE] = compressedFile.absolutePath
                savedStateHandle[KEY_ORIGINAL_SIZE] = originalSize
                savedStateHandle[KEY_COMPRESSED_SIZE] = compressedSize
            } catch (e: Exception) {
                _uiState.update { it.copy(error = "Failed to compress image: ${e.message}") }
            }
        }
    }

    /**
     * Update notes text. Persisted to SavedStateHandle.
     */
    fun onNotesChanged(notes: String) {
        _uiState.update { it.copy(notes = notes) }
        savedStateHandle[KEY_NOTES] = notes
    }

    /**
     * Save the report to Room database.
     * Uses draftId to prevent duplicate saves.
     */
    fun saveReport() {
        val state = _uiState.value
        val weather = state.weatherInfo ?: return
        val imagePath = state.compressedImagePath ?: state.capturedImagePath

        if (imagePath == null) {
            _uiState.update { it.copy(error = "Please capture a photo first") }
            return
        }

        if (state.isSaved) {
            // Already saved – navigate without creating duplicate
            _uiState.update { it.copy(isSaved = true) }
            return
        }

        _uiState.update { it.copy(isSaving = true, error = null) }

        viewModelScope.launch {
            try {
                val report = ReportEntity(
                    cityName = weather.cityName,
                    temperature = weather.temperature,
                    condition = weather.condition,
                    humidity = weather.humidity,
                    windSpeed = weather.windSpeed,
                    pressure = weather.pressure,
                    imagePath = imagePath,
                    originalImageSize = state.originalImageSize,
                    compressedImageSize = state.compressedImageSize,
                    notes = state.notes
                )

                reportRepository.saveReport(report)

                // Clean up temp original image (keep compressed one for the report)
                if (state.capturedImagePath != state.compressedImagePath) {
                    ImageCompressor.deleteTempFile(state.capturedImagePath)
                }

                // Mark as saved to prevent duplicates
                savedStateHandle[KEY_IS_SAVED] = true

                _uiState.update {
                    it.copy(isSaving = false, isSaved = true)
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        error = "Failed to save report: ${e.message}"
                    )
                }
            }
        }
    }

    /**
     * Clean up temp files if user discards the draft without saving.
     */
    fun discardDraft() {
        val state = _uiState.value
        if (!state.isSaved) {
            ImageCompressor.deleteTempFile(state.capturedImagePath)
            ImageCompressor.deleteTempFile(state.compressedImagePath)
        }
    }

    fun clearError() {
        _uiState.update { it.copy(error = null) }
    }
}
