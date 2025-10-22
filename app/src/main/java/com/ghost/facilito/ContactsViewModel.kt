package com.ghost.facilito

import android.app.Application
import androidx.compose.runtime.mutableStateListOf
import androidx.lifecycle.AndroidViewModel
import androidx.preference.PreferenceManager
import com.google.gson.Gson
import com.google.gson.JsonSyntaxException
import com.google.gson.reflect.TypeToken
import java.lang.reflect.Type

/**
 * Gestiona la lista de contactos de emergencia.
 * Carga y guarda los contactos en SharedPreferences usando JSON para la persistencia.
 */
class ContactsViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = PreferenceManager.getDefaultSharedPreferences(application)
    private val gson = Gson()

    // 1. MEJORA: Constantes en un companion object para mejor organización y acceso estático.
    companion object {
        private const val CONTACTS_KEY = "emergency_contacts"
        private const val MAX_CONTACTS = 3
    }

    // Usamos mutableStateListOf para que Compose observe automáticamente los cambios en la lista.
    private val _contacts = mutableStateListOf<ContactoEmergencia>()
    // 2. MEJORA: Propiedad pública con nombre en minúsculas (convención de Kotlin).
    val contacts: List<ContactoEmergencia> = _contacts

    init {
        // Carga los contactos al iniciar el ViewModel.
        loadContacts()
    }

    // --- Lógica de Persistencia (Guardar y Cargar) ---

    private fun loadContacts() {
        val json = prefs.getString(CONTACTS_KEY, null)
        if (!json.isNullOrBlank()) { // Usar isNullOrBlank es más seguro que solo '!= null'.
            try {
                // 3. MEJORA: Definir el tipo una sola vez para reutilizarlo.
                val type: Type = object : TypeToken<List<ContactoEmergencia>>() {}.type
                val loadedList: List<ContactoEmergencia> = gson.fromJson(json, type)
                _contacts.addAll(loadedList)
            } catch (e: JsonSyntaxException) {
                // 4. MEJora: Manejo de errores. Si el JSON está corrupto, la app no crashea.
                // Se podría registrar el error o simplemente limpiar la preferencia corrupta.
                // Recordar que esta parte se estaba crasheando por errores
                prefs.edit().remove(CONTACTS_KEY).apply()
            }
        }
    }

    private fun saveContacts() {
        val json = gson.toJson(_contacts)
        prefs.edit().putString(CONTACTS_KEY, json).apply()
    }

    // --- FUNCIONES PARA MANEJAR LA LISTA ---

    fun addContact(nombre: String, telefono: String) {
        if (contacts.size < MAX_CONTACTS) { // Usar la constante.
            // 5. MEJORA: Usar los parámetros del constructor de la data class directamente.
            _contacts.add(ContactoEmergencia(nombre = nombre, telefono = telefono))
            saveContacts() // Guarda la lista actualizada.
        }
    }

    fun removeContact(contacto: ContactoEmergencia) {
        _contacts.remove(contacto)
        saveContacts() // Guarda la lista actualizada.
    }

    // 6. MEJORA: Renombrada para mayor claridad (es una propiedad computada, no una acción).
    val hasReachedMaxContacts: Boolean
        get() = contacts.size >= MAX_CONTACTS
}
