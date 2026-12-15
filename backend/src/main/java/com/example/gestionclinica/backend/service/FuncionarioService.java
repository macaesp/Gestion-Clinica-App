package com.example.gestionclinica.backend.service;

import com.example.gestionclinica.backend.model.Funcionario;
import com.example.gestionclinica.backend.repository.FuncionarioRepository;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class FuncionarioService {
    private final FuncionarioRepository repository;

    public FuncionarioService(FuncionarioRepository repository) {
        this.repository = repository;
    }

    public List<Funcionario> obtenerTodos() {
        return repository.obtenerTodos();
    }
}
