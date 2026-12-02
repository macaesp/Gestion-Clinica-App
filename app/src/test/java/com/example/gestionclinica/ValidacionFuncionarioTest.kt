package com.example.gestionclinica

import com.example.gestionclinica.security.ValidacionFuncionario
import org.junit.Assert.*
import org.junit.Test

class ValidacionFuncionarioTest {
    @Test fun aceptaFechaReal() { assertTrue(ValidacionFuncionario.fechaIngresoValida("2024-02-29")) }
    @Test fun permiteFechaOpcionalVacia() { assertTrue(ValidacionFuncionario.fechaIngresoValida("")) }
    @Test fun rechazaFormatoDistinto() { assertFalse(ValidacionFuncionario.fechaIngresoValida("01/12/2026")) }
    @Test fun rechazaDiaInexistente() { assertFalse(ValidacionFuncionario.fechaIngresoValida("2025-02-29")) }
    @Test fun rechazaMesInexistente() { assertFalse(ValidacionFuncionario.fechaIngresoValida("2026-13-01")) }
}
