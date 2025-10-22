package com.ghost.facilito

import android.Manifest
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.ActivityCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ghost.facilito.ui.theme.FacilitoTheme
import com.google.android.gms.location.LocationServices
import java.util.Locale

class SetHomeActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val settingsViewModel: SettingsViewModel = viewModel()
            FacilitoTheme(darkTheme = settingsViewModel.isColorBlindMode.value) {
                SetHomeScreen(
                    settingsViewModel = settingsViewModel,
                    onBack = { finish() }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SetHomeScreen(
    settingsViewModel: SettingsViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val fontSizeScale by settingsViewModel.fontSizeScale
    val homeLocationManager = remember { HomeLocationManager(context) }

    var latitude by remember { mutableStateOf("") }
    var longitude by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }

    // Cargar ubicación guardada si existe
    LaunchedEffect(Unit) {
        homeLocationManager.getHomeLocation()?.let { home ->
            latitude = home.latitude.toString()
            longitude = home.longitude.toString()
            address = home.address
        }
    }

    val isValidInput by remember(latitude, longitude) {
        derivedStateOf {
            latitude.toDoubleOrNull() != null && longitude.toDoubleOrNull() != null
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        settingsViewModel.getText("Configurar Casa", "Set Home"),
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
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                settingsViewModel.getText(
                    "Configura la ubicación de tu casa para usar la navegación",
                    "Set your home location to use navigation"
                ),
                fontSize = 18.sp * fontSizeScale,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Botón para usar ubicación actual
            Button(
                onClick = {
                    if (ActivityCompat.checkSelfPermission(
                            context,
                            Manifest.permission.ACCESS_FINE_LOCATION
                        ) == PackageManager.PERMISSION_GRANTED
                    ) {
                        isLoading = true
                        val fusedLocationClient = LocationServices.getFusedLocationProviderClient(context)
                        fusedLocationClient.lastLocation.addOnSuccessListener { location ->
                            location?.let {
                                latitude = it.latitude.toString()
                                longitude = it.longitude.toString()

                                // Obtener dirección
                                try {
                                    val geocoder = Geocoder(context, Locale.getDefault())
                                    val addresses: List<Address>? = geocoder.getFromLocation(
                                        it.latitude,
                                        it.longitude,
                                        1
                                    )
                                    if (!addresses.isNullOrEmpty()) {
                                        address = addresses[0].getAddressLine(0) ?: ""
                                    }
                                } catch (e: Exception) {
                                    e.printStackTrace()
                                }
                            }
                            isLoading = false
                        }.addOnFailureListener {
                            isLoading = false
                            Toast.makeText(
                                context,
                                settingsViewModel.getText(
                                    "No se pudo obtener la ubicación",
                                    "Could not get location"
                                ),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth().height(70.dp),
                enabled = !isLoading
            ) {
                if (isLoading) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.onPrimary)
                } else {
                    Icon(
                        Icons.Filled.MyLocation,
                        contentDescription = null,
                        modifier = Modifier.size(32.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        settingsViewModel.getText(
                            "Usar Ubicación Actual",
                            "Use Current Location"
                        ),
                        fontSize = 20.sp * fontSizeScale
                    )
                }
            }

            Divider(modifier = Modifier.padding(vertical = 8.dp))

            Text(
                settingsViewModel.getText("O ingresa manualmente:", "Or enter manually:"),
                fontSize = 18.sp * fontSizeScale,
                style = MaterialTheme.typography.titleMedium
            )

            OutlinedTextField(
                value = latitude,
                onValueChange = { latitude = it },
                label = {
                    Text(
                        settingsViewModel.getText("Latitud", "Latitude"),
                        fontSize = 16.sp * fontSizeScale
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                textStyle = androidx.compose.ui.text.TextStyle(fontSize = 18.sp * fontSizeScale),
                singleLine = true
            )

            OutlinedTextField(
                value = longitude,
                onValueChange = { longitude = it },
                label = {
                    Text(
                        settingsViewModel.getText("Longitud", "Longitude"),
                        fontSize = 16.sp * fontSizeScale
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                textStyle = androidx.compose.ui.text.TextStyle(fontSize = 18.sp * fontSizeScale),
                singleLine = true
            )

            OutlinedTextField(
                value = address,
                onValueChange = { address = it },
                label = {
                    Text(
                        settingsViewModel.getText("Dirección (opcional)", "Address (optional)"),
                        fontSize = 16.sp * fontSizeScale
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                textStyle = androidx.compose.ui.text.TextStyle(fontSize = 18.sp * fontSizeScale),
                maxLines = 2
            )

            Spacer(modifier = Modifier.weight(1f))

            // Botón guardar
            Button(
                onClick = {
                    val lat = latitude.toDoubleOrNull()
                    val lon = longitude.toDoubleOrNull()

                    if (lat != null && lon != null) {
                        homeLocationManager.saveHomeLocation(lat, lon, address)
                        Toast.makeText(
                            context,
                            settingsViewModel.getText(
                                "Ubicación de casa guardada",
                                "Home location saved"
                            ),
                            Toast.LENGTH_SHORT
                        ).show()
                        onBack()
                    }
                },
                enabled = isValidInput,
                modifier = Modifier.fillMaxWidth().height(70.dp)
            ) {
                Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(32.dp))
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    settingsViewModel.getText("Guardar Ubicación", "Save Location"),
                    fontSize = 22.sp * fontSizeScale
                )
            }
        }
    }
}
