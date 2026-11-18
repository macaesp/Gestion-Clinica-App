package com.example.gestionclinica

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.gestionclinica.data.AppDatabase
import com.example.gestionclinica.data.PasswordHasher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppDatabaseMigrationTest {
    @Test
    fun actualizaVersion7AgregandoCuentaJefaturaYClaveDemoVisible() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val nombreBase = "migracion_desde_v7_usuarios_demo"
        context.deleteDatabase(nombreBase)
        val helper = crearHelper(context, nombreBase, 7)
        val db = helper.writableDatabase
        db.execSQL(
            "CREATE TABLE usuarios (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, nombre TEXT NOT NULL, " +
                "rut TEXT NOT NULL, rol TEXT NOT NULL, activo INTEGER NOT NULL, passwordHash TEXT NOT NULL, " +
                "salt TEXT NOT NULL, centroAsignado TEXT)"
        )
        db.execSQL("CREATE UNIQUE INDEX index_usuarios_rut ON usuarios (rut)")

        val sal = PasswordHasher.nuevaSal()
        val hashAnterior = PasswordHasher.hash("Duoc2026!", sal)
        db.execSQL(
            "INSERT INTO usuarios (nombre, rut, rol, activo, passwordHash, salt) VALUES (?, ?, ?, 1, ?, ?)",
            arrayOf<Any>("Benjamin Gonzales", "22222222-2", "RECURSOS_HUMANOS", hashAnterior, sal)
        )

        AppDatabase.MIGRATION_7_8.migrate(db)
        db.version = 8

        db.query("SELECT salt, passwordHash FROM usuarios WHERE rut = '33333333-3'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertTrue(PasswordHasher.verificar("Demo2026!", cursor.getString(0), cursor.getString(1)))
        }
        db.query("SELECT salt, passwordHash FROM usuarios WHERE rut = '22222222-2'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertTrue(PasswordHasher.verificar("Demo2026!", cursor.getString(0), cursor.getString(1)))
        }

        helper.close()
        context.deleteDatabase(nombreBase)
    }

    @Test
    fun actualizaDesdeVersion4ConservandoDatos() {
        verificarMigracion(versionInicial = 4, nombreBase = "migracion_desde_v4") {
            AppDatabase.MIGRATION_4_5.migrate(it)
            AppDatabase.MIGRATION_5_6.migrate(it)
            AppDatabase.MIGRATION_6_7.migrate(it)
        }
    }

    @Test
    fun actualizaDesdeVersion5ConservandoDatos() {
        verificarMigracion(versionInicial = 5, nombreBase = "migracion_desde_v5") {
            AppDatabase.MIGRATION_5_6.migrate(it)
            AppDatabase.MIGRATION_6_7.migrate(it)
        }
    }

    private fun verificarMigracion(
        versionInicial: Int,
        nombreBase: String,
        migrar: (SupportSQLiteDatabase) -> Unit
    ) {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        context.deleteDatabase(nombreBase)
        val helper = crearHelper(context, nombreBase, versionInicial)
        val db = helper.writableDatabase
        crearEsquemaBase(db)
        insertarDatosExistentes(db)

        migrar(db)
        db.version = 7

        db.query("SELECT nombre FROM funcionarios WHERE id = 14").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("Funcionario Migrado", cursor.getString(0))
        }
        db.query("SELECT nombre FROM usuarios WHERE id = 22").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("Cuenta Migrada", cursor.getString(0))
        }
        db.query("SELECT estado FROM documentos WHERE id = 71").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("Vigente", cursor.getString(0))
        }
        db.query(
            "SELECT COUNT(*) FROM sqlite_master WHERE type = 'table' AND name IN " +
                "('solicitudes_cambio_documento', 'versiones_documento')"
        ).use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(2, cursor.getInt(0))
        }

        helper.close()
        context.deleteDatabase(nombreBase)
    }

    @Test
    fun actualizaVersion6ConservandoVersionesYAceptandoEdicionDirecta() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val nombreBase = "migracion_desde_v6"
        context.deleteDatabase(nombreBase)
        val helper = crearHelper(context, nombreBase, 6)
        val db = helper.writableDatabase
        crearEsquemaBase(db)
        db.execSQL(
            "CREATE TABLE versiones_documento (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, documentoId INTEGER NOT NULL, " +
                "numeroVersion INTEGER NOT NULL, fechaRegistro TEXT NOT NULL, usuarioCambioId INTEGER NOT NULL, " +
                "solicitudId INTEGER NOT NULL, contenido_funcionarioId INTEGER NOT NULL, " +
                "contenido_usuarioCargaId INTEGER NOT NULL, contenido_fechaCarga TEXT NOT NULL, " +
                "contenido_estado TEXT NOT NULL, contenido_tipo TEXT NOT NULL, contenido_subtipoLaboral TEXT, " +
                "contenido_tipoSolicitud TEXT, contenido_respaldo TEXT, contenido_fechaInicio TEXT, contenido_fechaFin TEXT, " +
                "contenido_estadoAprobacion TEXT, contenido_nombreCurso TEXT, contenido_certificadoRespaldo TEXT, " +
                "contenido_cantidadHoras INTEGER, contenido_estadoValidacion TEXT, " +
                "contenido_paginasEscaneadas TEXT NOT NULL, contenido_pdfEscaneado TEXT)"
        )
        db.execSQL("CREATE UNIQUE INDEX index_versiones_documento_documentoId_numeroVersion ON versiones_documento (documentoId, numeroVersion)")
        db.execSQL(
            "INSERT INTO versiones_documento (documentoId, numeroVersion, fechaRegistro, usuarioCambioId, solicitudId, " +
                "contenido_funcionarioId, contenido_usuarioCargaId, contenido_fechaCarga, contenido_estado, contenido_tipo, " +
                "contenido_paginasEscaneadas) VALUES (71, 1, '2026-11-12', 22, 4, 14, 22, '2026-11-12', 'Pendiente', 'Laboral', '[]')"
        )

        AppDatabase.MIGRATION_6_7.migrate(db)
        db.version = 7
        db.query("SELECT solicitudId FROM versiones_documento WHERE numeroVersion = 1").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(4, cursor.getInt(0))
        }
        db.execSQL(
            "INSERT INTO versiones_documento (documentoId, numeroVersion, fechaRegistro, usuarioCambioId, solicitudId, " +
                "contenido_funcionarioId, contenido_usuarioCargaId, contenido_fechaCarga, contenido_estado, contenido_tipo, " +
                "contenido_paginasEscaneadas) VALUES (71, 2, '2026-11-13', 22, NULL, 14, 22, '2026-11-12', 'Vigente', 'Laboral', '[]')"
        )
        db.query("SELECT solicitudId FROM versiones_documento WHERE numeroVersion = 2").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertTrue(cursor.isNull(0))
        }
        helper.close()
        context.deleteDatabase(nombreBase)
    }

    private fun crearHelper(
        context: Context,
        nombreBase: String,
        versionInicial: Int
    ): SupportSQLiteOpenHelper = FrameworkSQLiteOpenHelperFactory().create(
        SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(nombreBase)
            .callback(object : SupportSQLiteOpenHelper.Callback(versionInicial) {
                override fun onCreate(db: SupportSQLiteDatabase) = Unit
                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            })
            .build()
    )

    private fun crearEsquemaBase(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE funcionarios (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, rut TEXT NOT NULL, " +
                "nombre TEXT NOT NULL, centroSalud TEXT NOT NULL, cargo TEXT NOT NULL, profesion TEXT NOT NULL, " +
                "tipoContrato TEXT NOT NULL, fechaIngreso TEXT NOT NULL, situacionContractual TEXT NOT NULL, estado TEXT NOT NULL)"
        )
        db.execSQL(
            "CREATE TABLE usuarios (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, nombre TEXT NOT NULL, " +
                "rut TEXT NOT NULL, rol TEXT NOT NULL, activo INTEGER NOT NULL, passwordHash TEXT NOT NULL, " +
                "salt TEXT NOT NULL, centroAsignado TEXT)"
        )
        db.execSQL("CREATE UNIQUE INDEX index_usuarios_rut ON usuarios (rut)")
        db.execSQL(
            "CREATE TABLE documentos (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, funcionarioId INTEGER NOT NULL, " +
                "usuarioCargaId INTEGER NOT NULL, fechaCarga TEXT NOT NULL, estado TEXT NOT NULL, tipo TEXT NOT NULL, " +
                "subtipoLaboral TEXT, tipoSolicitud TEXT, respaldo TEXT, fechaInicio TEXT, fechaFin TEXT, " +
                "estadoAprobacion TEXT, nombreCurso TEXT, certificadoRespaldo TEXT, cantidadHoras INTEGER, " +
                "estadoValidacion TEXT, paginasEscaneadas TEXT NOT NULL, pdfEscaneado TEXT)"
        )
        db.execSQL("CREATE TABLE registro_trazabilidad (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, evento TEXT NOT NULL)")
    }

    private fun insertarDatosExistentes(db: SupportSQLiteDatabase) {
        db.execSQL(
            "INSERT INTO funcionarios VALUES (14, '12345678-9', 'Funcionario Migrado', 'CESFAM', 'Enfermero', " +
                "'Enfermería', 'Planta', '2020-01-01', 'Vigente', 'Activo')"
        )
        db.execSQL(
            "INSERT INTO usuarios VALUES (22, 'Cuenta Migrada', '12345678-9', 'FUNCIONARIO', 1, 'hash', 'salt', NULL)"
        )
        db.execSQL(
            "INSERT INTO documentos (id, funcionarioId, usuarioCargaId, fechaCarga, estado, tipo, paginasEscaneadas) " +
                "VALUES (71, 14, 22, '2026-11-12', 'Vigente', 'Laboral', '[]')"
        )
    }
}
