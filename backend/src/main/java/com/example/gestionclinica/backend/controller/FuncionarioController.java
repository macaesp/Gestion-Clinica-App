package com.example.gestionclinica.backend.controller;

import com.example.gestionclinica.backend.model.Funcionario;
import com.example.gestionclinica.backend.service.FuncionarioService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;

@RestController
public class FuncionarioController {
    private final FuncionarioService service;

    public FuncionarioController(FuncionarioService service) {
        this.service = service;
    }

    @GetMapping("/funcionarios")
    public List<Funcionario> obtenerTodos() {
        return service.obtenerTodos();
    }
}
