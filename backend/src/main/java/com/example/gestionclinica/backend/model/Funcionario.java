package com.example.gestionclinica.backend.model;

// Los nombres de los campos conservan el contrato de FuncionarioDto en Android.
public record Funcionario(
        int id, String rut, String nombre, String centroSalud, String cargo,
        String profesion, String tipoContrato, String fechaIngreso,
        String situacionContractual, String estado) {}
