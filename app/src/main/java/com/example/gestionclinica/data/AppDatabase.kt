package com.example.gestionclinica.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.example.gestionclinica.model.Converters
import com.example.gestionclinica.model.Documento
import com.example.gestionclinica.model.Funcionario
import com.example.gestionclinica.model.RegistroTrazabilidad
import com.example.gestionclinica.model.Usuario

@Database(
    entities = [
        Usuario::class,
        Funcionario::class,
        Documento::class,
        RegistroTrazabilidad::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {

    abstract fun usuarioDao(): UsuarioDao
    abstract fun funcionarioDao(): FuncionarioDao
    abstract fun documentoDao(): DocumentoDao
    abstract fun trazabilidadDao(): TrazabilidadDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "gestion_clinica_db"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}