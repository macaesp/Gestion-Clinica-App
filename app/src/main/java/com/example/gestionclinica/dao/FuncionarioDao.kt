package com.example.gestionclinica.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.gestionclinica.model.Funcionario

@Dao
interface FuncionarioDao {
    @Query("SELECT * FROM funcionarios")
    suspend fun obtenerTodos(): List<Funcionario>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarFuncionario(funcionario: Funcionario): Long
}