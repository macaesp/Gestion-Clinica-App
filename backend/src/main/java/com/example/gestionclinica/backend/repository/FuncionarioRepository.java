package com.example.gestionclinica.backend.repository;

import com.example.gestionclinica.backend.model.Funcionario;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Repository;

import java.io.IOException;
import java.util.List;

@Repository
public class FuncionarioRepository {
    private final List<Funcionario> funcionarios;

    public FuncionarioRepository(ObjectMapper mapper) throws IOException {
        // Datos ficticios de solo lectura: Room sigue siendo la persistencia de la app.
        try (var entrada = new ClassPathResource("funcionarios.json").getInputStream()) {
            funcionarios = List.copyOf(mapper.readValue(entrada, new TypeReference<List<Funcionario>>() {}));
        }
    }

    public List<Funcionario> obtenerTodos() {
        return funcionarios;
    }
}
