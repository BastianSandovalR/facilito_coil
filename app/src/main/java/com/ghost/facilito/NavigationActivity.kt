package com.ghost.facilito

import android.Manifest
import android.content.pm.PackageManager
import android.location.Location
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.ActivityCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.ghost.facilito.ui.theme.FacilitoTheme
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

class NavigationActivity : ComponentActivity() {

    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private var locationCallback: LocationCallback? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        setContent {
            val settingsViewModel: SettingsViewModel = viewModel()
            FacilitoTheme(darkTheme = settingsViewModel.isColorBlindMode.value) {
                NavigationScreen(
                    settingsViewModel = settingsViewModel,
                    onBack = { finish() },
                    fusedLocationClient = fusedLocationClient,
                    onLocationCallback = { callback -> locationCallback = callback }
                )
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        locationCallback?.let {
            fusedLocationClient.removeLocationUpdates(it)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NavigationScreen(
    settingsViewModel: SettingsViewModel,
    onBack: () -> Unit,
    fusedLocationClient: FusedLocationProviderClient,
    onLocationCallback: (LocationCallback) -> Unit
) {
    val context = LocalContext.current
    val fontSizeScale by settingsViewModel.fontSizeScale

    // Ubicación de destino (casa) - guardada en SharedPreferences
    val homeLatitude = 40.7128 // Ejemplo: Nueva York
    val homeLongitude = -74.0060

    var currentLocation by remember { mutableStateOf<Location?>(null) }
    var distance by remember { mutableStateOf(0.0) }
    var bearing by remember { mutableStateOf(0.0) }

    // Iniciar actualizaciones de ubicación
    LaunchedEffect(Unit) {
        if (ActivityCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            val locationRequest = LocationRequest.Builder(
                Priority.PRIORITY_HIGH_ACCURACY,
                5000L // Actualizar cada 5 segundos
            ).build()

            val callback = object : LocationCallback() {
                override fun onLocationResult(locationResult: LocationResult) {
                    locationResult.lastLocation?.let { location ->
                        currentLocation = location

                        // Calcular distancia
                        distance = calculateDistance(
                            location.latitude, location.longitude,
                            homeLatitude, homeLongitude
                        )

                        // Calcular dirección
                        bearing = calculateBearing(
                            location.latitude, location.longitude,
                            homeLatitude, homeLongitude
                        )
                    }
                }
            }

            onLocationCallback(callback)
            fusedLocationClient.requestLocationUpdates(locationRequest, callback, null)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        settingsViewModel.getText("Navegación a Casa", "Navigation to Home"),
                        fontSize = 24.sp * fontSizeScale
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = settingsViewModel.getText("Atrás", "Back")
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterVertically)
        ) {
            if (currentLocation != null) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            settingsViewModel.getText("Distancia a Casa", "Distance to Home"),
                            fontSize = 20.sp * fontSizeScale,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            String.format("%.0f m", distance),
                            fontSize = 48.sp * fontSizeScale,
                            style = MaterialTheme.typography.displayLarge
                        )
                    }
                }

                Card(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            settingsViewModel.getText("Dirección", "Direction"),
                            fontSize = 20.sp * fontSizeScale
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            getDirectionText(bearing, settingsViewModel),
                            fontSize = 36.sp * fontSizeScale,
                            style = MaterialTheme.typography.headlineLarge,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Button(
                    onClick = {
                        // Abrir Google Maps con navegación
                        val uri = "google.navigation:q=$homeLatitude,$homeLongitude&mode=w"
                        val intent = android.content.Intent(
                            android.content.Intent.ACTION_VIEW,
                            android.net.Uri.parse(uri)
                        )
                        intent.setPackage("com.google.android.apps.maps")
                        context.startActivity(intent)
                    },
                    modifier = Modifier.fillMaxWidth().height(70.dp)
                ) {
                    Text(
                        settingsViewModel.getText("Abrir en Google Maps", "Open in Google Maps"),
                        fontSize = 22.sp * fontSizeScale
                    )
                }
            } else {
                CircularProgressIndicator(modifier = Modifier.size(80.dp))
                Text(
                    settingsViewModel.getText(
                        "Obteniendo ubicación...",
                        "Getting location..."
                    ),
                    fontSize = 24.sp * fontSizeScale
                )
            }
        }
    }
}

// Funciones auxiliares
fun calculateDistance(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val earthRadius = 6371000.0 // metros
    val dLat = Math.toRadians(lat2 - lat1)
    val dLon = Math.toRadians(lon2 - lon1)
    val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLon / 2) * sin(dLon / 2)
    val c = 2 * atan2(sqrt(a), sqrt(1 - a))
    return earthRadius * c
}

fun calculateBearing(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val dLon = Math.toRadians(lon2 - lon1)
    val lat1Rad = Math.toRadians(lat1)
    val lat2Rad = Math.toRadians(lat2)

    val y = sin(dLon) * cos(lat2Rad)
    val x = cos(lat1Rad) * sin(lat2Rad) -
            sin(lat1Rad) * cos(lat2Rad) * cos(dLon)

    var bearing = Math.toDegrees(atan2(y, x))
    bearing = (bearing + 360) % 360
    return bearing
}

@Composable
fun getDirectionText(bearing: Double, settingsViewModel: SettingsViewModel): String {
    return when {
        bearing < 22.5 || bearing >= 337.5 -> settingsViewModel.getText("⬆️ Norte", "⬆️ North")
        bearing < 67.5 -> settingsViewModel.getText("↗️ Noreste", "↗️ Northeast")
        bearing < 112.5 -> settingsViewModel.getText("➡️ Este", "➡️ East")
        bearing < 157.5 -> settingsViewModel.getText("↘️ Sureste", "↘️ Southeast")
        bearing < 202.5 -> settingsViewModel.getText("⬇️ Sur", "⬇️ South")
        bearing < 247.5 -> settingsViewModel.getText("↙️ Suroeste", "↙️ Southwest")
        bearing < 292.5 -> settingsViewModel.getText("⬅️ Oeste", "⬇️ West")
        else -> settingsViewModel.getText("↖️ Noroeste", "↖️ Northwest")
    }
}
