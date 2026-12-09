package com.example.gestionclinica

import com.example.gestionclinica.security.ValidacionFuncionario
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ValidacionDocumentoTest {

    @Test
    fun validaFechaPermisoCorrecta() {
        assertTrue(ValidacionFuncionario.fechaIngresoValida("2026-05-15"))
    }

    @Test
    fun rechazaFechaPermisoFormatoErroneo() {
        assertFalse(ValidacionFuncionario.fechaIngresoValida("15/05/2026"))
    }

    @Test
    fun rechazaFechaPermisoDiaInexistente() {
        assertFalse(ValidacionFuncionario.fechaIngresoValida("2026-02-30"))
    }
}
