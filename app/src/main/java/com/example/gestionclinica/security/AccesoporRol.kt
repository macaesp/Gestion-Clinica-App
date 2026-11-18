package com.example.gestionclinica.security

import com.example.gestionclinica.model.Documento
import com.example.gestionclinica.model.Funcionario
import com.example.gestionclinica.model.RolUsuario
import com.example.gestionclinica.model.Usuario

object AccesoporRol {
    fun puedeVerExpediente(usuario: Usuario?, funcionario: Funcionario): Boolean {
        return when (usuario.rol) {
            RolUsuario.TI_CIBERSEGURIDAD,
        }
    }

    fun puedeVerDocumento(
        usuario: Usuario?,
        documento: Documento,
        funcionario: Funcionario?
    ): Boolean {
    }
        }
    }
}
