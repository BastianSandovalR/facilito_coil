package com.ghost.facilito

import android.app.Application
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
// import androidx.compose.ui.res.stringResource // <-- Ya no es necesario pero se puede usar
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ghost.facilito.ui.theme.FacilitoTheme

class SettingsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val context = LocalContext.current
            val settingsViewModel: SettingsViewModel = viewModel(
                factory = ViewModelProvider.AndroidViewModelFactory.getInstance(context.applicationContext as Application)
            )
            val isColorBlind by settingsViewModel.isColorBlindMode

            FacilitoTheme(darkTheme = isColorBlind) {
                SettingsScreen(
                    viewModel = settingsViewModel,
                    onBack = { finish() }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onBack: () -> Unit
) {
    val fontSizeScale by viewModel.fontSizeScale
    val isColorBlindMode by viewModel.isColorBlindMode
    val language by viewModel.language

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        viewModel.getText("Configuración", "Settings"),
                        fontSize = 24.sp * fontSizeScale
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = viewModel.getText("Atrás", "Back")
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
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SettingSwitchItem(
                title = viewModel.getText("Modo Daltónico", "Color Blind Mode"),
                checked = isColorBlindMode,
                onCheckedChange = viewModel::updateColorBlindMode,
                fontSizeScale = fontSizeScale
            )
            Divider()

            SettingDropdownItem(
                title = viewModel.getText("Idioma", "Language"),
                selectedValue = language,
                options = remember { mapOf("es" to "Español", "en" to "English") },
                onValueChange = viewModel::updateLanguage,
                fontSizeScale = fontSizeScale
            )
            Divider()
            // --- Revisar esta parte ---

            SettingSliderItem(
                title = viewModel.getText("Tamaño de Letra", "Font Size"),
                value = fontSizeScale,
                range = viewModel.fontSizeRange,
                onValueChange = viewModel::updateFontSizeScale,
                fontSizeScale = fontSizeScale
            )
        }
    }
}

// --- COMPONENTES REUTILIZABLES QUE UTILICE EN LAS VENTANAS DE CONFIGURACIÓN ---

@Composable
fun SettingSwitchItem(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    fontSizeScale: Float
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, fontSize = 18.sp * fontSizeScale, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
fun SettingDropdownItem(
    title: String,
    selectedValue: String,
    options: Map<String, String>,
    onValueChange: (String) -> Unit,
    fontSizeScale: Float
) {
    var expanded by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {}
            .clickable(
                onClickLabel = "Cambiar $title",
                onClick = { expanded = true }
            )
            .padding(vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(title, fontSize = 18.sp * fontSizeScale)
        Box {
            Text(
                text = options[selectedValue] ?: "",
                fontSize = 16.sp * fontSizeScale,
                color = MaterialTheme.colorScheme.primary
            )
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                options.forEach { (key, value) ->
                    DropdownMenuItem(
                        text = { Text(value, fontSize = 16.sp * fontSizeScale) },
                        onClick = {
                            onValueChange(key)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun SettingSliderItem(
    title: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    fontSizeScale: Float
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 16.dp)
    ) {
        Text(
            text = "${title}: ${"%.1f".format(value)}x",
            fontSize = 18.sp * fontSizeScale
        )
        Spacer(modifier = Modifier.height(8.dp))
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            steps = 9
        )
    }
}
