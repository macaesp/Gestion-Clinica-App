package com.example.gestionclinica.model

import androidx.room.TypeConverter
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

class Converters {
    private val gson = Gson()

    @TypeConverter
    fun fromRolUsuario(rol: RolUsuario): String {
        return rol.name
    }

    @TypeConverter
    fun toRolUsuario(rolString: String): RolUsuario {
        return RolUsuario.valueOf(rolString)
    }

    @TypeConverter
    fun fromEspecificacionDocumento(especificacion: EspecificacionDocumento): String {
        // Guardamos el nombre de la clase junto con sus datos para saber de qué tipo es al recuperarlo
        val tipo = especificacion::class.java.simpleName
        val json = gson.toJson(especificacion)
        return "$tipo|||$json"
    }

    @TypeConverter
    fun toEspecificacionDocumento(data: String): EspecificacionDocumento {
        if (!data.contains("|||")) return EspecificacionDocumento.General

        val partes = data.split("|||")
        val tipo = partes[0]
        val json = partes[1]

        return when (tipo) {
            "Laboral" -> gson.fromJson(json, EspecificacionDocumento.Laboral::class.java)
            "Permiso" -> gson.fromJson(json, EspecificacionDocumento.Permiso::class.java)
            "Capacitacion" -> gson.fromJson(json, EspecificacionDocumento.Capacitacion::class.java)
            else -> EspecificacionDocumento.General
        }
    }
}