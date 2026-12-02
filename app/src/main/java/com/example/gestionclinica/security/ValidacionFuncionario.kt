package com.example.gestionclinica.security

import java.text.ParsePosition
import java.text.SimpleDateFormat
import java.util.Locale

object ValidacionFuncionario {
    fun fechaIngresoValida(fecha: String): Boolean {
        if (fecha.isEmpty()) return true // Campo opcional.
        if (!Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(fecha)) return false
        // El patrón de texto por sí solo aceptaba, por ejemplo, 2025-02-29.
        val formato = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).apply { isLenient = false }
        val posicion = ParsePosition(0)
        return formato.parse(fecha, posicion) != null && posicion.index == fecha.length
    }
}
