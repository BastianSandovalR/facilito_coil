package com.ghost.facilito

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
// import androidx.compose.foundation.ExperimentalFoundationApi // <-- ELIMINADO: Ya no es necesario por que no pude implementar
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ghost.facilito.ui.theme.FacilitoTheme
import androidx.compose.foundation.text.KeyboardOptions


class ContactsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            // Se obtienen las instancias de los ViewModels aquí para pasarlas explícitamente.
            val settingsViewModel: SettingsViewModel = viewModel()
            val contactsViewModel: ContactsViewModel = viewModel()

            FacilitoTheme(darkTheme = settingsViewModel.isColorBlindMode.value) {
                ContactsScreen(
                    settingsViewModel = settingsViewModel,
                    contactsViewModel = contactsViewModel,
                    onBack = { finish() }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContactsScreen(
    settingsViewModel: SettingsViewModel,
    contactsViewModel: ContactsViewModel,
    onBack: () -> Unit
) {
    val fontSizeScale by settingsViewModel.fontSizeScale
    val contacts by remember { derivedStateOf { contactsViewModel.contacts } }
    val hasReachedMaxContacts by remember { derivedStateOf { contactsViewModel.hasReachedMaxContacts } }

    var showDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        settingsViewModel.getText("Contactos de Emergencia", "Emergency Contacts"),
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
        },
        floatingActionButton = {
            AnimatedVisibility(visible = !hasReachedMaxContacts) {
                FloatingActionButton(
                    onClick = { showDialog = true },
                ) {
                    Icon(
                        Icons.Filled.Add,
                        contentDescription = settingsViewModel.getText("Añadir Contacto", "Add Contact")
                    )
                }
            }
        },
        floatingActionButtonPosition = FabPosition.End
    ) { paddingValues ->
        if (contacts.isEmpty()) {
            EmptyState(settingsViewModel, fontSizeScale, modifier = Modifier.padding(paddingValues))
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(paddingValues),
                contentPadding = PaddingValues(vertical = 8.dp)
            ) {
                items(contacts, key = { it.id }) { contact ->
                    // Se llama directamente al item, sin el Box ni la animación.
                    ContactItem(
                        contact = contact,
                        fontSizeScale = fontSizeScale,
                        onRemove = { contactsViewModel.removeContact(contact) }
                    )
                    // El Divider va después del ContactItem, dentro del lambda de items.
                    Divider()
                }
            }
        }
    }

    if (showDialog) {
        AddContactDialog(
            onDismiss = { showDialog = false },
            onAdd = { name, phone ->
                contactsViewModel.addContact(name, phone)
                showDialog = false
            },
            settingsViewModel = settingsViewModel,
            fontSizeScale = fontSizeScale
        )
    }
}

@Composable
fun ContactItem(contact: ContactoEmergencia, fontSizeScale: Float, onRemove: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 16.dp)) {
            Text(
                text = contact.nombre,
                fontSize = 20.sp * fontSizeScale,
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = contact.telefono,
                fontSize = 16.sp * fontSizeScale,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        IconButton(onClick = onRemove) {
            Icon(
                Icons.Filled.Delete,
                contentDescription = "Eliminar contacto ${contact.nombre}",
                tint = MaterialTheme.colorScheme.error
            )
        }
    }
}

@Composable
fun AddContactDialog(
    onDismiss: () -> Unit,
    onAdd: (String, String) -> Unit,
    settingsViewModel: SettingsViewModel,
    fontSizeScale: Float
) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    val isFormValid by remember(name, phone) { derivedStateOf { name.isNotBlank() && phone.isNotBlank() } }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(settingsViewModel.getText("Añadir Contacto", "Add Contact"), fontSize = 22.sp * fontSizeScale) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(settingsViewModel.getText("Nombre", "Name")) },
                    textStyle = androidx.compose.ui.text.TextStyle(fontSize = 18.sp * fontSizeScale),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = {
                        if (it.length <= 15 && (it.isEmpty() || it.first() == '+' || it.all { c -> c.isDigit() })) {
                            phone = it
                        }
                    },
                    label = { Text(settingsViewModel.getText("Teléfono", "Phone")) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    textStyle = androidx.compose.ui.text.TextStyle(fontSize = 18.sp * fontSizeScale),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onAdd(name.trim(), phone.trim()) },
                enabled = isFormValid
            ) {
                Text(settingsViewModel.getText("Guardar", "Save"), fontSize = 16.sp * fontSizeScale)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(settingsViewModel.getText("Cancelar", "Cancel"), fontSize = 16.sp * fontSizeScale)
            }
        }
    )
}

@Composable
fun EmptyState(settingsViewModel: SettingsViewModel, fontSizeScale: Float, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxSize().padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            settingsViewModel.getText("No hay contactos guardados.\nPresiona + para añadir.", "No contacts saved.\nPress + to add."),
            fontSize = 18.sp * fontSizeScale,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
