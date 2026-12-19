package com.krutledge.isitai.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.krutledge.isitai.IsItAIApplication
import com.krutledge.isitai.data.repository.PackRepository
import com.krutledge.isitai.data.repository.UserPreferencesRepository
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val packRepository: PackRepository,
    private val userPreferencesRepository: UserPreferencesRepository
) : ViewModel() {

    var isDarkMode by mutableStateOf(false)
        private set

    init {
        viewModelScope.launch {
            userPreferencesRepository.darkModeFlow.collect { isDarkMode = it }
        }
    }

    fun toggleDarkMode() {
        isDarkMode = !isDarkMode
        viewModelScope.launch {
            userPreferencesRepository.saveDarkMode(isDarkMode)
        }
    }

    fun resetHighScore() {
        viewModelScope.launch {
            userPreferencesRepository.resetHighScore()
        }
    }

    fun clearDownloadedPacks() {
        viewModelScope.launch {
            val installedIds = packRepository.getInstalledPackIds()
            for (packId in installedIds) {
                packRepository.deletePack(packId)
            }
            userPreferencesRepository.saveSelectedPacks(setOf("core"))
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as IsItAIApplication
                SettingsViewModel(app.packRepository, app.userPreferencesRepository)
            }
        }
    }
}
