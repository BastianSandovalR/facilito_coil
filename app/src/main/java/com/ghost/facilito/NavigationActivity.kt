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
    val homeLocationManager = remember { HomeLocationManager(context) }
    val ttsHelper = remember { TTSHelper(context) }

    // Obtener ubicación de casa guardada
    val homeLocation = remember { homeLocationManager.getHomeLocation() }

    var currentLocation by remember { mutableStateOf<Location?>(null) }
    var distance by remember { mutableStateOf(0.0) }
    var bearing by remember { mutableStateOf(0.0) }
    var lastAnnouncedRange by remember { mutableStateOf(-1) }

    // Verificar que hay una ubicación de casa configurada
    LaunchedEffect(Unit) {
        if (homeLocation == null) {
            Toast.makeText(
                context,
                settingsViewModel.getText(
                    "No hay una ubicación de casa configurada",
                    "No home location configured"
                ),
                Toast.LENGTH_LONG
            ).show()
            onBack()
            return@LaunchedEffect
        }

        // Inicializar TTS y dar bienvenida
        ttsHelper.initialize {
            ttsHelper.setSpeechRate(0.9f) // Hablar un poco más lento para adultos mayores
            ttsHelper.speak(
                settingsViewModel.getText(
                    "Navegación iniciada. Te guiaré a casa paso a paso.",
                    "Navigation started. I will guide you home step by step."
                )
            )
        }
    }

    // Limpiar TTS al salir
    DisposableEffect(Unit) {
        onDispose {
            ttsHelper.shutdown()
        }
    }

    // Iniciar actualizaciones de ubicación
    LaunchedEffect(homeLocation) {
        if (homeLocation == null) return@LaunchedEffect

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
                            homeLocation.latitude, homeLocation.longitude
                        )

                        // Calcular dirección
                        bearing = calculateBearing(
                            location.latitude, location.longitude,
                            homeLocation.latitude, homeLocation.longitude
                        )
                    }
                }
            }

            onLocationCallback(callback)
            fusedLocationClient.requestLocationUpdates(locationRequest, callback, null)
        }
    }

    // Anuncios de voz según la distancia
    LaunchedEffect(distance) {
        if (distance == 0.0) return@LaunchedEffect

        val currentRange = when {
            distance < 50 -> 0
            distance < 100 -> 1
            distance < 200 -> 2
            distance < 500 -> 3
            else -> 4
        }

        // Solo anunciar si cambiamos de rango (evitar repeticiones)
        if (currentRange != lastAnnouncedRange) {
            lastAnnouncedRange = currentRange

            val announcement = when (currentRange) {
                0 -> settingsViewModel.getText(
                    "¡Has llegado a casa! Estás muy cerca.",
                    "You have arrived home! You are very close."
                )
                1 -> settingsViewModel.getText(
                    "Estás a menos de cien metros de casa. Ya casi llegas.",
                    "You are less than one hundred meters from home. Almost there."
                )
                2 -> settingsViewModel.getText(
                    "Estás a doscientos metros de casa. Sigue adelante.",
                    "You are two hundred meters from home. Keep going."
                )
                3 -> settingsViewModel.getText(
                    "Estás a quinientos metros de casa.",
                    "You are five hundred meters from home."
                )
                else -> null
            }

            announcement?.let { ttsHelper.speak(it) }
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
            if (currentLocation != null && homeLocation != null) {
                // Dirección guardada
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            settingsViewModel.getText("Destino", "Destination"),
                            fontSize = 16.sp * fontSizeScale,
                            style = MaterialTheme.typography.labelLarge
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            homeLocation.address.ifEmpty {
                                settingsViewModel.getText("Casa", "Home")
                            },
                            fontSize = 18.sp * fontSizeScale,
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Distancia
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
                            if (distance >= 1000) {
                                String.format("%.2f km", distance / 1000)
                            } else {
                                String.format("%.0f m", distance)
                            },
                            fontSize = 48.sp * fontSizeScale,
                            style = MaterialTheme.typography.displayLarge
                        )
                    }
                }

                // Dirección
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

                Spacer(modifier = Modifier.height(8.dp))

                // Botón para repetir instrucciones
                OutlinedButton(
                    onClick = {
                        val distanceText = if (distance >= 1000) {
                            settingsViewModel.getText(
                                "Estás a ${String.format("%.1f", distance / 1000)} kilómetros de casa",
                                "You are ${String.format("%.1f", distance / 1000)} kilometers from home"
                            )
                        } else {
                            settingsViewModel.getText(
                                "Estás a ${distance.toInt()} metros de casa",
                                "You are ${distance.toInt()} meters from home"
                            )
                        }

                        val directionText = when {
                            bearing < 22.5 || bearing >= 337.5 -> settingsViewModel.getText("al norte", "to the north")
                            bearing < 67.5 -> settingsViewModel.getText("al noreste", "to the northeast")
                            bearing < 112.5 -> settingsViewModel.getText("al este", "to the east")
                            bearing < 157.5 -> settingsViewModel.getText("al sureste", "to the southeast")
                            bearing < 202.5 -> settingsViewModel.getText("al sur", "to the south")
                            bearing < 247.5 -> settingsViewModel.getText("al suroeste", "to the southwest")
                            bearing < 292.5 -> settingsViewModel.getText("al oeste", "to the west")
                            else -> settingsViewModel.getText("al noroeste", "to the northwest")
                        }

                        ttsHelper.speak("$distanceText, $directionText")
                    },
                    modifier = Modifier.fillMaxWidth().height(60.dp)
                ) {
                    Text(
                        settingsViewModel.getText("🔊 Repetir Instrucciones", "🔊 Repeat Instructions"),
                        fontSize = 18.sp * fontSizeScale
                    )
                }

                // Botón Google Maps
                Button(
                    onClick = {
                        try {
                            val uri = "google.navigation:q=${homeLocation.latitude},${homeLocation.longitude}&mode=w"
                            val intent = android.content.Intent(
                                android.content.Intent.ACTION_VIEW,
                                android.net.Uri.parse(uri)
                            )
                            intent.setPackage("com.google.android.apps.maps")
                            context.startActivity(intent)
                        } catch (e: Exception) {
                            Toast.makeText(
                                context,
                                settingsViewModel.getText(
                                    "No se pudo abrir Google Maps",
                                    "Could not open Google Maps"
                                ),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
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
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    settingsViewModel.getText(
                        "Obteniendo ubicación...",
                        "Getting location..."
                    ),
                    fontSize = 24.sp * fontSizeScale,
                    textAlign = TextAlign.Center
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
        bearing < 292.5 -> settingsViewModel.getText("⬅️ Oeste", "⬅️ West")
        else -> settingsViewModel.getText("↖️ Noroeste", "↖️ Northwest")
    }
}
