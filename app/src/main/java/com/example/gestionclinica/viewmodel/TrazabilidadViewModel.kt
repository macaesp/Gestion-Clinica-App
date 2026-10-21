package com.example.gestionclinica.viewmodel

import androidx.compose.runtime.mutableStateListOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gestionclinica.data.TrazabilidadDao
import com.example.gestionclinica.model.RegistroTrazabilidad
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class TrazabilidadViewModel(private val trazabilidadDao: TrazabilidadDao) : ViewModel() {
    val historial = mutableStateListOf<RegistroTrazabilidad>()

    init {
        cargarHistorial()
    }

    private fun cargarHistorial() {
        viewModelScope.launch {
            historial.clear()
            historial.addAll(trazabilidadDao.obtenerHistorial())
        }
    }

    fun registrarAccion(documentoId: Int, usuarioId: Int, accion: String, detalles: String? = null) {
        val fechaActual = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())
        viewModelScope.launch {
            trazabilidadDao.insertarRegistro(
                RegistroTrazabilidad(documentoId = documentoId, usuarioId = usuarioId, fechaHora = fechaActual, accionRealizada = accion, detalles = detalles)
            )
            cargarHistorial()
        }
    }
}