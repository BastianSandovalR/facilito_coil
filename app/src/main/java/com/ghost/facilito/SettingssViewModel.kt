package com.ghost.facilito

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.preference.PreferenceManager

class SettingsViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = PreferenceManager.getDefaultSharedPreferences(application)

    // --- Definición de constantes para las claves (Buena práctica para evitar errores de tipeo) ---
    companion object {
        const val KEY_COLOR_BLIND = "pref_daltonico"
        const val KEY_FONT_SIZE = "pref_font_size"
        const val KEY_LANGUAGE = "pref_idioma"
    }

    // --- Estado observable de la app (Buena práctica para mantener el estado de la app) ---

    // 1. Modo Daltónico
    private val _isColorBlindMode = mutableStateOf(prefs.getBoolean(KEY_COLOR_BLIND, false))
    val isColorBlindMode: State<Boolean> = _isColorBlindMode

    // 2. Tamaño de Fuente
    private val _fontSizeScale = mutableStateOf(prefs.getFloat(KEY_FONT_SIZE, 1.0f))
    val fontSizeScale: State<Float> = _fontSizeScale

    // 3. Idioma
    private val _language = mutableStateOf(prefs.getString(KEY_LANGUAGE, "es") ?: "es")
    val language: State<String> = _language

    // Rango para el Slider de tamaño de fuente
    val fontSizeRange = 1.0f..2.0f

    // --- Funciones para actualizar el estado y persistir los cambios ---

    fun updateColorBlindMode(value: Boolean) {
        _isColorBlindMode.value = value
        // La clave para guardar debe ser la misma que para leer, tener en cuenta
        prefs.edit().putBoolean(KEY_COLOR_BLIND, value).apply()
    }

    fun updateFontSizeScale(value: Float) {
        val clampedValue = value.coerceIn(fontSizeRange)
        _fontSizeScale.value = clampedValue
        prefs.edit().putFloat(KEY_FONT_SIZE, clampedValue).apply()
    }

    fun updateLanguage(value: String) {
        _language.value = value
        prefs.edit().putString(KEY_LANGUAGE, value).apply()
    }

    /**
     * Función de utilidad para mostrar texto según el idioma seleccionado.
     */
    fun getText(esText: String, enText: String): String {
        return if (language.value == "es") esText else enText
    }
}
