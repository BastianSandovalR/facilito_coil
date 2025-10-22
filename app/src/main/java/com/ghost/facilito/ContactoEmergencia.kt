package com.ghost.facilito

import java.util.UUID

/**
 * Define la estructura de un contacto de emergencia
 * La 'id' es la clave primaria de la tabla
 *
 * @param nombre Nombre del contacto de emergencia
 * @param telefono Número de teléfono del contacto de emergencia
 * @param id Clave primaria de la tabla
 */
class ContactoEmergencia (
    val id: String = UUID.randomUUID().toString(),
    val nombre: String,
    val telefono: String
)