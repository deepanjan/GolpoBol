package com.bookreader.app.presentation.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bookreader.app.domain.model.AppTheme
import com.bookreader.app.domain.model.TtsProvider
import com.bookreader.app.domain.model.UserPreferences
import com.bookreader.app.domain.model.VoiceProfile
import com.bookreader.app.domain.repository.BookRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val bookRepository: BookRepository
) : ViewModel() {

    private val _preferences = MutableStateFlow<UserPreferences?>(null)
    val preferences = _preferences

    private val _voiceProfiles = MutableStateFlow<List<VoiceProfile>>(emptyList())
    val voiceProfiles = _voiceProfiles

    private val _selectedVoiceId = MutableStateFlow<Long>(0)
    val selectedVoiceId = _selectedVoiceId

    private val _isLoading = MutableStateFlow(false)
    val isLoading = _isLoading

    init {
        loadPreferences()
        loadVoiceProfiles()
    }

    private fun loadPreferences() {
        viewModelScope.launch {
            bookRepository.getPreferences()
                .distinctUntilChanged()
                .collect { prefs ->
                    prefs?.let {
                        _preferences.value = it
                        _selectedVoiceId.value = it.defaultVoiceId
                    }
                }
        }
    }

    private fun loadVoiceProfiles() {
        viewModelScope.launch {
            bookRepository.getAllVoiceProfiles()
                .distinctUntilChanged()
                .collect { profiles ->
                    _voiceProfiles.value = profiles
                    // Set default voice if not set
                    if (_selectedVoiceId.value == 0L) {
                        profiles.firstOrNull { it.isDefault }?.let { _selectedVoiceId.value = it.id }
                    }
                }
        }
    }

    // Theme settings
    fun updateTheme(theme: AppTheme) {
        _preferences.value?.let { prefs ->
            val updated = prefs.copy(theme = theme)
            _preferences.value = updated
            viewModelScope.launch { bookRepository.updatePreferences(updated) }
        }
    }

    // Font settings
    fun updateFontSize(size: Float) {
        _preferences.value?.let { prefs ->
            val updated = prefs.copy(fontSize = size.coerceIn(12f..36f))
            _preferences.value = updated
            viewModelScope.launch { bookRepository.updatePreferences(updated) }
        }
    }

    fun updateLineSpacing(spacing: Float) {
        _preferences.value?.let { prefs ->
            val updated = prefs.copy(lineSpacing = spacing.coerceIn(1.0f..3.0f))
            _preferences.value = updated
            viewModelScope.launch { bookRepository.updatePreferences(updated) }
        }
    }

    fun updateMarginSize(size: Float) {
        _preferences.value?.let { prefs ->
            val updated = prefs.copy(marginSize = size.coerceIn(8f..48f))
            _preferences.value = updated
            viewModelScope.launch { bookRepository.updatePreferences(updated) }
        }
    }

    // Highlight settings
    fun updateHighlightColor(color: String) {
        _preferences.value?.let { prefs ->
            val updated = prefs.copy(highlightColor = color)
            _preferences.value = updated
            viewModelScope.launch { bookRepository.updatePreferences(updated) }
        }
    }

    fun updateHighlightMode(mode: com.bookreader.app.domain.model.HighlightMode) {
        _preferences.value?.let { prefs ->
            val updated = prefs.copy(highlightMode = mode)
            _preferences.value = updated
            viewModelScope.launch { bookRepository.updatePreferences(updated) }
        }
    }

    // TTS settings
    fun updateAutoScroll(enabled: Boolean) {
        _preferences.value?.let { prefs ->
            val updated = prefs.copy(autoScroll = enabled)
            _preferences.value = updated
            viewModelScope.launch { bookRepository.updatePreferences(updated) }
        }
    }

    fun updateSleepTimer(minutes: Int) {
        _preferences.value?.let { prefs ->
            val updated = prefs.copy(sleepTimerMinutes = minutes)
            _preferences.value = updated
            viewModelScope.launch { bookRepository.updatePreferences(updated) }
        }
    }

    fun updateBackgroundPlayback(enabled: Boolean) {
        _preferences.value?.let { prefs ->
            val updated = prefs.copy(backgroundPlayback = enabled)
            _preferences.value = updated
            viewModelScope.launch { bookRepository.updatePreferences(updated) }
        }
    }

    fun updateLockScreenControls(enabled: Boolean) {
        _preferences.value?.let { prefs ->
            val updated = prefs.copy(lockScreenControls = enabled)
            _preferences.value = updated
            viewModelScope.launch { bookRepository.updatePreferences(updated) }
        }
    }

    fun updateTwoPageMode(enabled: Boolean) {
        _preferences.value?.let { prefs ->
            val updated = prefs.copy(twoPageMode = enabled)
            _preferences.value = updated
            viewModelScope.launch { bookRepository.updatePreferences(updated) }
        }
    }

    fun updateHyphenation(enabled: Boolean) {
        _preferences.value?.let { prefs ->
            val updated = prefs.copy(hyphenation = enabled)
            _preferences.value = updated
            viewModelScope.launch { bookRepository.updatePreferences(updated) }
        }
    }

    // Voice selection
    fun selectVoice(voiceId: Long) {
        _selectedVoiceId.value = voiceId
        _preferences.value?.let { prefs ->
            val updated = prefs.copy(defaultVoiceId = voiceId)
            _preferences.value = updated
            viewModelScope.launch { bookRepository.updatePreferences(updated) }
        }
    }

    // Preferred TTS provider
    fun updatePreferredTtsProvider(provider: TtsProvider) {
        _preferences.value?.let { prefs ->
            val updated = prefs.copy(preferredTtsProvider = provider)
            _preferences.value = updated
            viewModelScope.launch { bookRepository.updatePreferences(updated) }
        }
    }

    // Show reading stats
    fun updateShowReadingStats(enabled: Boolean) {
        _preferences.value?.let { prefs ->
            val updated = prefs.copy(showReadingStats = enabled)
            _preferences.value = updated
            viewModelScope.launch { bookRepository.updatePreferences(updated) }
        }
    }
}