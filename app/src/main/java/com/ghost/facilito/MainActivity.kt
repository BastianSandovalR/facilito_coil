package com.ghost.facilito

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
// RECUERDA: El ícono correcto es 'ContactPage' de la librería extendida. Antiguo error de libreria
import androidx.compose.material.icons.filled.ContactPage
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.getValue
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

            // La 'key' fuerza la recomposición de todo el tema cuando el estado cambia.
            // Tener en cuenta que esto puede ocasionar problemas de rendimiento.
            key(isColorBlind) {
                FacilitoTheme(darkTheme = isColorBlind) {
                    MainScreen(
                        settingsViewModel = settingsViewModel,
                        contactsViewModel = contactsViewModel,
                        // Pasamos la función para recrear la actividad.
                        onSettingsChanged = {
                            this.recreate()
                        }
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
    onSettingsChanged: () -> Unit // <-- Parámetro para notificar el cambio. ¡¡REVISAR!!
) {
    val context = LocalContext.current
    val fontSizeScale by settingsViewModel.fontSizeScale
    val isColorBlind by settingsViewModel.isColorBlindMode
    val contacts by remember { derivedStateOf { contactsViewModel.contacts } }
    val isReady = contacts.isNotEmpty()
    // El color ahora viene directamente del tema, no del estado.
    val alertaColor = MaterialTheme.colorScheme.error

    // 1. Creamos un "lanzador" que abre una actividad y espera a que se cierre.
    val settingsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { _ ->
        // 2. Este bloque se ejecuta CUANDO VUELVES de SettingsActivity.
        onSettingsChanged()
    }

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
                    // Botón de Contactos (no necesita recrear la app)
                    IconButton(onClick = {
                        context.startActivity(Intent(context, ContactsActivity::class.java))
                    }) {
                        Icon(
                            Icons.Filled.ContactPage,
                            contentDescription = settingsViewModel.getText("Contactos de Emergencia", "Emergency Contacts")
                        )
                    }
                    // Botón de Configuración
                    IconButton(onClick = {
                        // 3. Usamos el lanzador en lugar de startActivity directamente.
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
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Button(
                onClick = { /* PRÓXIMA FASE */ },
                enabled = isReady,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = alertaColor,
                    contentColor = Color.White,
                    disabledContainerColor = Color.Gray.copy(alpha = 0.5f),
                    disabledContentColor = Color.White.copy(alpha = 0.7f)
                ),
                modifier = Modifier.size(250.dp).aspectRatio(1f)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Filled.Warning, null, modifier = Modifier.size(60.dp))
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        settingsViewModel.getText("¡ALERTA!", "ALERT!"),
                        fontSize = 32.sp * fontSizeScale,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                }
            }
            Spacer(modifier = Modifier.height(40.dp))
            Text(
                text = if (isReady)
                    settingsViewModel.getText("Toca el círculo para pedir ayuda", "Tap the circle to ask for help")
                else
                    settingsViewModel.getText("Añade un contacto para activar la alerta", "Add a contact to enable the alert."),
                fontSize = 18.sp * fontSizeScale,
                textAlign = TextAlign.Center,
                color = if (isReady) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error
            )
        }
    }
}
