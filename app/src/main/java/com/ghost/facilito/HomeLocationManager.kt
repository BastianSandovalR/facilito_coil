package com.ghost.facilito

import android.content.Context
import android.content.SharedPreferences
import androidx.preference.PreferenceManager

/**
 * Gestor para guardar y recuperar la ubicación del hogar del usuario
 */
class HomeLocationManager(context: Context) {

    private val prefs: SharedPreferences = PreferenceManager.getDefaultSharedPreferences(context)

    companion object {
        private const val KEY_HOME_LATITUDE = "home_latitude"
        private const val KEY_HOME_LONGITUDE = "home_longitude"
        private const val KEY_HOME_ADDRESS = "home_address"
        private const val KEY_HOME_SET = "home_location_set"
    }

    data class HomeLocation(
        val latitude: Double,
        val longitude: Double,
        val address: String
    )

    /**
     * Guarda la ubicación de casa
     */
    fun saveHomeLocation(latitude: Double, longitude: Double, address: String) {
        prefs.edit().apply {
            putLong(KEY_HOME_LATITUDE, latitude.toRawBits())
            putLong(KEY_HOME_LONGITUDE, longitude.toRawBits())
            putString(KEY_HOME_ADDRESS, address)
            putBoolean(KEY_HOME_SET, true)
            apply()
        }
    }

    /**
     * Obtiene la ubicación de casa guardada
     */
    fun getHomeLocation(): HomeLocation? {
        if (!isHomeLocationSet()) return null

        val latBits = prefs.getLong(KEY_HOME_LATITUDE, 0L)
        val lonBits = prefs.getLong(KEY_HOME_LONGITUDE, 0L)
        val address = prefs.getString(KEY_HOME_ADDRESS, "") ?: ""

        return HomeLocation(
            latitude = Double.fromBits(latBits),
            longitude = Double.fromBits(lonBits),
            address = address
        )
    }

    /**
     * Verifica si hay una ubicación de casa guardada
     */
    fun isHomeLocationSet(): Boolean {
        return prefs.getBoolean(KEY_HOME_SET, false)
    }

    /**
     * Elimina la ubicación de casa guardada
     */
    fun clearHomeLocation() {
        prefs.edit().apply {
            remove(KEY_HOME_LATITUDE)
            remove(KEY_HOME_LONGITUDE)
            remove(KEY_HOME_ADDRESS)
            remove(KEY_HOME_SET)
            apply()
        }
    }
}
