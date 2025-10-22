package com.ghost.facilito

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.telephony.SmsManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.Build
import androidx.core.content.ContextCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationToken
import com.google.android.gms.tasks.CancellationTokenSource

class LocationHelper(private val context: Context) {

    private val fusedLocationClient: FusedLocationProviderClient =
        LocationServices.getFusedLocationProviderClient(context)

    @SuppressLint("MissingPermission")
    fun sendEmergencyAlert(contacts: List<ContactoEmergencia>, onComplete: (Boolean, String) -> Unit) {
        // Verificar permisos
        if (!hasLocationPermission() || !hasSmsPermission()) {
            onComplete(false, "Permisos no otorgados")
            return
        }

        // Vibrar el dispositivo
        vibratePhone()

        // Obtener ubicación actual
        fusedLocationClient.getCurrentLocation(
            Priority.PRIORITY_HIGH_ACCURACY,
            CancellationTokenSource().token
        ).addOnSuccessListener { location: Location? ->
            if (location != null) {
                sendSmsWithLocation(contacts, location)
                onComplete(true, "Alerta enviada con ubicación")
            } else {
                sendSmsWithoutLocation(contacts)
                onComplete(true, "Alerta enviada sin ubicación")
            }
        }.addOnFailureListener {
            sendSmsWithoutLocation(contacts)
            onComplete(true, "Alerta enviada sin ubicación")
        }
    }

    private fun sendSmsWithLocation(contacts: List<ContactoEmergencia>, location: Location) {
        val smsManager = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(SmsManager::class.java)
        } else {
            @Suppress("DEPRECATION")
            SmsManager.getDefault()
        }

        val mapUrl = "http://maps.google.com/maps?q=${location.latitude},${location.longitude}"

        for (contact in contacts) {
            val message = "¡ALERTA DE EMERGENCIA!\n\n" +
                    "Necesito ayuda urgente.\n" +
                    "Mi ubicación actual:\n$mapUrl"

            try {
                smsManager.sendTextMessage(contact.telefono, null, message, null, null)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun sendSmsWithoutLocation(contacts: List<ContactoEmergencia>) {
        val smsManager = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(SmsManager::class.java)
        } else {
            @Suppress("DEPRECATION")
            SmsManager.getDefault()
        }

        for (contact in contacts) {
            val message = "¡ALERTA DE EMERGENCIA!\n\n" +
                    "Necesito ayuda urgente.\n" +
                    "No se pudo obtener mi ubicación. Por favor, contáctame."

            try {
                smsManager.sendTextMessage(contact.telefono, null, message, null, null)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun vibratePhone() {
        val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val vibrationEffect = VibrationEffect.createWaveform(
                longArrayOf(0, 500, 200, 500),
                -1
            )
            vibrator.vibrate(vibrationEffect)
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(1000)
        }
    }

    private fun hasLocationPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun hasSmsPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.SEND_SMS
        ) == PackageManager.PERMISSION_GRANTED
    }
}
