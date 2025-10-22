package com.ghost.facilito

import android.Manifest
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContactPage
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ghost.facilito.ui.theme.FacilitoTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val settingsViewModel: SettingsViewModel = viewModel()
            val contactsViewModel: ContactsViewModel = viewModel()
            val isColorBlind by settingsViewModel.isColorBlindMode

            key(isColorBlind) {
                FacilitoTheme(darkTheme = isColorBlind) {
                    MainScreen(
                        settingsViewModel = settingsViewModel,
                        contactsViewModel = contactsViewModel,
                        onSettingsChanged = { this.recreate() }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    settingsViewModel: SettingsViewModel,
    contactsViewModel: ContactsViewModel,
    onSettingsChanged: () -> Unit
) {
    val context = LocalContext.current
    val fontSizeScale by settingsViewModel.fontSizeScale
    val isColorBlind by settingsViewModel.isColorBlindMode
    val contacts by remember { derivedStateOf { contactsViewModel.contacts } }
    val isReady = contacts.isNotEmpty()
    val alertaColor = MaterialTheme.colorScheme.error

    var isLoading by remember { mutableStateOf(false) }

    // Launcher para permisos
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val allGranted = permissions.values.all { it }
        if (!allGranted) {
            Toast.makeText(
                context,
                settingsViewModel.getText(
                    "Se necesitan todos los permisos para usar la app",
                    "All permissions are required to use the app"
                ),
                Toast.LENGTH_LONG
            ).show()
        }
    }

    // Solicitar permisos al inicio
    LaunchedEffect(Unit) {
        permissionLauncher.launch(
            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION,
                Manifest.permission.SEND_SMS
            )
        )
    }

    val settingsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { _ -> onSettingsChanged() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        settingsViewModel.getText("Alerta y Comunicación", "Alert & Communication"),
                        fontSize = 22.sp * fontSizeScale,
                        maxLines = 1
                    )
                },
                actions = {
                    // NUEVO: Botón para configurar casa
                    IconButton(onClick = {
                        context.startActivity(Intent(context, SetHomeActivity::class.java))
                    }) {
                        Icon(
                            Icons.Filled.Home,
                            contentDescription = settingsViewModel.getText("Configurar Casa", "Set Home")
                        )
                    }
                    IconButton(onClick = {
                        context.startActivity(Intent(context, ContactsActivity::class.java))
                    }) {
                        Icon(
                            Icons.Filled.ContactPage,
                            contentDescription = settingsViewModel.getText(
                                "Contactos de Emergencia",
                                "Emergency Contacts"
                            )
                        )
                    }
                    IconButton(onClick = {
                        val intent = Intent(context, SettingsActivity::class.java)
                        settingsLauncher.launch(intent)
                    }) {
                        Icon(
                            Icons.Filled.Settings,
                            contentDescription = settingsViewModel.getText("Configuración", "Settings")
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
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(32.dp, Alignment.CenterVertically)
        ) {
            // Botón de Alerta
            Button(
                onClick = {
                    if (!isLoading) {
                        isLoading = true
                        val locationHelper = LocationHelper(context)
                        locationHelper.sendEmergencyAlert(contacts) { success, message ->
                            isLoading = false
                            Toast.makeText(
                                context,
                                if (success) settingsViewModel.getText(
                                    "¡Alerta enviada!",
                                    "Alert sent!"
                                ) else message,
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                },
                enabled = isReady && !isLoading,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = alertaColor,
                    contentColor = Color.White,
                    disabledContainerColor = Color.Gray.copy(alpha = 0.5f),
                    disabledContentColor = Color.White.copy(alpha = 0.7f)
                ),
                modifier = Modifier.size(250.dp)
            ) {
                if (isLoading) {
                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(60.dp))
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Filled.Warning, null, modifier = Modifier.size(70.dp))
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            settingsViewModel.getText("¡ALERTA!", "ALERT!"),
                            fontSize = 34.sp * fontSizeScale,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            Text(
                text = if (isReady)
                    settingsViewModel.getText(
                        "Toca el círculo para pedir ayuda",
                        "Tap the circle to ask for help"
                    )
                else
                    settingsViewModel.getText(
                        "Añade un contacto para activar la alerta",
                        "Add a contact to enable the alert."
                    ),
                fontSize = 20.sp * fontSizeScale,
                textAlign = TextAlign.Center,
                color = if (isReady) MaterialTheme.colorScheme.onSurfaceVariant
                else MaterialTheme.colorScheme.error
            )

            Divider(modifier = Modifier.padding(vertical = 8.dp))

            // Botón de Navegación a Casa - ACTUALIZADO
            Button(
                onClick = {
                    val homeLocationManager = HomeLocationManager(context)
                    if (homeLocationManager.isHomeLocationSet()) {
                        // Si hay casa configurada, abrir navegación
                        context.startActivity(Intent(context, NavigationActivity::class.java))
                    } else {
                        // Si no hay casa configurada, avisar y abrir configuración
                        Toast.makeText(
                            context,
                            settingsViewModel.getText(
                                "Primero configura tu dirección de casa",
                                "Please set your home address first"
                            ),
                            Toast.LENGTH_LONG
                        ).show()
                        context.startActivity(Intent(context, SetHomeActivity::class.java))
                    }
                },
                enabled = isReady,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(80.dp)
            ) {
                Icon(
                    Icons.Filled.Navigation,
                    contentDescription = null,
                    modifier = Modifier.size(40.dp)
                )
                Spacer(modifier = Modifier.width(16.dp))
                Text(
                    settingsViewModel.getText("Llévame a Casa", "Take Me Home"),
                    fontSize = 24.sp * fontSizeScale,
                    fontWeight = FontWeight.Bold
                )
            }

            Text(
                text = settingsViewModel.getText(
                    "Te guiará a tu dirección guardada",
                    "Will guide you to your saved address"
                ),
                fontSize = 16.sp * fontSizeScale,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
