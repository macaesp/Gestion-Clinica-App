package com.example.gestionclinica.network

import com.example.gestionclinica.model.Funcionario

// Contrato JSON remoto. No se inserta en Room ni se usa su ID para abrir expedientes.
data class FuncionarioDto(
    val id: Int? = null,
    val rut: String? = null,
    val nombre: String? = null,
    val centroSalud: String? = null,
    val cargo: String? = null,
    val profesion: String? = null,
    val tipoContrato: String? = null,
    val fechaIngreso: String? = null,
    val situacionContractual: String? = null,
    val estado: String? = null
) {
    fun aFuncionario(): Funcionario {
        require(id != null && id > 0) { "Identificador remoto inválido" }
        fun obligatorio(valor: String?): String {
            require(!valor.isNullOrBlank()) { "Respuesta incompleta de funcionarios" }
            return valor.trim()
        }
        return Funcionario(id, obligatorio(rut), obligatorio(nombre),
            obligatorio(centroSalud), obligatorio(cargo), profesion.orEmpty(),
            tipoContrato.orEmpty(), fechaIngreso.orEmpty(),
            situacionContractual.orEmpty(), obligatorio(estado))
    }
}
