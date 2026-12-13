package com.example.zonajuegos.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.zonajuegos.data.entity.JuegoCatalogo
import com.example.zonajuegos.data.entity.Partida
import com.example.zonajuegos.data.entity.PublicacionGuardada
import com.example.zonajuegos.data.entity.Videojuego

/**
 * Base de datos principal de Room de la aplicación ZonaJuegos.
 *
 * Mantiene un patrón Singleton hilo-seguro (`thread-safe`) mediante la anotación [@Volatile]
 * y bloque de sincronización manual para evitar la instanciación duplicada de SQLite.
 * Gestiona el esquema de tablas para las entidades [Videojuego], [Partida], [JuegoCatalogo] y [PublicacionGuardada].
 */
@Database(
    entities = [Videojuego::class, Partida::class, JuegoCatalogo::class, PublicacionGuardada::class],
    version = 10,
    exportSchema = false
)
abstract class VideojuegoDatabase : RoomDatabase() {

    /**
     * Proporciona acceso al Data Access Object ([VideojuegoDao]) asociado.
     */
    abstract fun videojuegoDao(): VideojuegoDao

    companion object {

        /**
         * Instancia Singleton única volátil de la base de datos.
         */
        @Volatile
        private var INSTANCE: VideojuegoDatabase? = null

        /**
         * Migración Versión 1 a 2: Incorpora metadatos adicionales en la tabla `videojuegos`.
         */
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE videojuegos ADD COLUMN imagenUrl TEXT")
                db.execSQL("ALTER TABLE videojuegos ADD COLUMN rawgId INTEGER")
                db.execSQL("ALTER TABLE videojuegos ADD COLUMN trailerUrl TEXT")
                db.execSQL("ALTER TABLE videojuegos ADD COLUMN tiempoCompletar TEXT")
                db.execSQL("ALTER TABLE videojuegos ADD COLUMN tieneLogros INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE videojuegos ADD COLUMN numeroLogros INTEGER")
                db.execSQL("ALTER TABLE videojuegos ADD COLUMN creadoEn INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE videojuegos ADD COLUMN vecesJugado INTEGER NOT NULL DEFAULT 0")
            }
        }

        /**
         * Migración Versión 2 a 3: Crea la tabla de partidas relacionales con clave foránea en cascada e índices.
         */
        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS partidas (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        videojuegoId INTEGER NOT NULL,
                        latitud REAL NOT NULL,
                        longitud REAL NOT NULL,
                        fecha INTEGER NOT NULL,
                        FOREIGN KEY(videojuegoId) REFERENCES videojuegos(id)
                            ON UPDATE NO ACTION ON DELETE CASCADE
                    )""".trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_partidas_videojuegoId ON partidas(videojuegoId)")
            }
        }

        /**
         * Migración Versión 3 a 4: Agrega la columna de estado de progreso del juego a la tabla `videojuegos`.
         */
        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE videojuegos ADD COLUMN estado TEXT NOT NULL DEFAULT 'No jugado'"
                )
            }
        }

        /**
         * Migración Versión 4 a 5: Agrega la columna `urlJuego` a la biblioteca e introduce la tabla `catalogo_juegos`.
         */
        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE videojuegos ADD COLUMN urlJuego TEXT")
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS catalogo_juegos (
                        id INTEGER NOT NULL PRIMARY KEY,
                        titulo TEXT NOT NULL,
                        resumen TEXT NOT NULL,
                        descripcion TEXT NOT NULL,
                        genero TEXT NOT NULL,
                        plataforma TEXT NOT NULL,
                        miniaturaUrl TEXT,
                        imagenesJson TEXT NOT NULL,
                        desarrollador TEXT NOT NULL,
                        editor TEXT NOT NULL,
                        fechaLanzamiento TEXT NOT NULL,
                        urlJuego TEXT NOT NULL,
                        requisitosMinimos TEXT NOT NULL,
                        actualizadoEn INTEGER NOT NULL
                    )""".trimIndent()
                )
            }
        }

        /**
         * Migración Versión 5 a 6: Añade la columna `userId` para aislar las bibliotecas personales por cuenta de usuario.
         */
        private val MIGRATION_5_6 = object : Migration(5, 6) {

            override fun migrate(db: SupportSQLiteDatabase) {

                db.execSQL(
                    "ALTER TABLE videojuegos ADD COLUMN userId TEXT NOT NULL DEFAULT ''"
                )

                db.execSQL(
                    """
            CREATE INDEX IF NOT EXISTS
            index_videojuegos_userId
            ON videojuegos(userId)
            """.trimIndent()
                )
            }
        }

        /**
         * Migración Versión 6 a 7: Crea la tabla `posts_guardados` para soportar almacenamiento offline de publicaciones (R16).
         */
        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {

                db.execSQL("DROP TABLE IF EXISTS posts_guardados")

                db.execSQL(
                    """
            CREATE TABLE posts_guardados (
                id TEXT NOT NULL PRIMARY KEY,
                autorNombre TEXT NOT NULL,
                texto TEXT NOT NULL,
                imagenUrl TEXT,
                juegoVinculado TEXT,
                fecha INTEGER NOT NULL
            )
            """.trimIndent()
                )
            }
        }

        /**
         * Migración Versión 7 a 8: Actualización de integridad de esquema.
         */
        private val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Sin cambios estructurales necesarios, solo actualización de versión
            }
        }

        /**
         * Migración Versión 8 a 9: Crea el índice para la columna `userId` en la tabla `videojuegos`.
         */
        private val MIGRATION_8_9 = object : Migration(8, 9) {

            override fun migrate(db: SupportSQLiteDatabase) {

                db.execSQL(
                    """
            CREATE INDEX IF NOT EXISTS
            index_videojuegos_userId
            ON videojuegos(userId)
            """.trimIndent()
                )
            }
        }

        /**
         * Migración 9 a 10:
         * Repara posts_guardados sin eliminar la tabla antigua.
         *
         * - Renombra la tabla defectuosa para conservarla como respaldo.
         * - Crea posts_guardados con la estructura esperada por Room.
         * - Copia los registros si la tabla antigua contiene las columnas
         *   necesarias para recuperar las publicaciones.
         */
        private val MIGRATION_9_10 = object : Migration(9, 10) {

            override fun migrate(db: SupportSQLiteDatabase) {

                val tablaOriginal = "posts_guardados"

                // Comprueba si existe la tabla original.
                val existeTabla = db.query(
                    """
            SELECT name
            FROM sqlite_master
            WHERE type = 'table'
            AND name = '$tablaOriginal'
            """.trimIndent()
                ).use { it.moveToFirst() }

                // Si no existe, simplemente se creará correctamente.
                val columnasOriginales = mutableSetOf<String>()

                if (existeTabla) {
                    db.query("PRAGMA table_info(posts_guardados)").use { cursor ->
                        val indiceNombre = cursor.getColumnIndexOrThrow("name")

                        while (cursor.moveToNext()) {
                            columnasOriginales.add(
                                cursor.getString(indiceNombre)
                            )
                        }
                    }
                }

                // Busca un nombre libre para conservar la tabla antigua.
                var nombreRespaldo = "posts_guardados_respaldo_v9"
                var numeroRespaldo = 1

                while (
                    db.query(
                        """
                SELECT name
                FROM sqlite_master
                WHERE type = 'table'
                AND name = '$nombreRespaldo'
                """.trimIndent()
                    ).use { it.moveToFirst() }
                ) {
                    nombreRespaldo =
                        "posts_guardados_respaldo_v9_$numeroRespaldo"
                    numeroRespaldo++
                }

                // Conserva la tabla original, sin eliminarla.
                if (existeTabla) {
                    db.execSQL(
                        "ALTER TABLE posts_guardados RENAME TO `$nombreRespaldo`"
                    )
                }

                // Crea la tabla nueva con la estructura exacta de Room.
                db.execSQL(
                    """
            CREATE TABLE posts_guardados (
                id TEXT NOT NULL PRIMARY KEY,
                autorNombre TEXT NOT NULL,
                texto TEXT NOT NULL,
                imagenUrl TEXT,
                juegoVinculado TEXT,
                fecha INTEGER NOT NULL
            )
            """.trimIndent()
                )

                // Solo copia registros si existen las columnas obligatorias.
                val columnasObligatorias = setOf(
                    "id",
                    "autorNombre",
                    "texto",
                    "fecha"
                )

                if (
                    existeTabla &&
                    columnasOriginales.containsAll(columnasObligatorias)
                ) {
                    val columnasCopiables = listOf(
                        "id",
                        "autorNombre",
                        "texto",
                        "imagenUrl",
                        "juegoVinculado",
                        "fecha"
                    ).filter { it in columnasOriginales }

                    val listaColumnas = columnasCopiables.joinToString(", ")

                    db.execSQL(
                        """
                INSERT OR IGNORE INTO posts_guardados ($listaColumnas)
                SELECT $listaColumnas
                FROM `$nombreRespaldo`
                """.trimIndent()
                    )
                }
            }
        }


        /**
         * Retorna la instancia activa Singleton de la base de datos de la aplicación.
         *
         * @param context Contexto de la aplicación para construir la base de datos en almacenamiento interno.
         * @return Instancia única de [VideojuegoDatabase].
         */
        fun getDatabase(context: Context): VideojuegoDatabase = INSTANCE ?: synchronized(this) {
            INSTANCE ?: Room.databaseBuilder(
                context.applicationContext,
                VideojuegoDatabase::class.java,
                "zonajuegos_database"
            )
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10)
                .build()
                .also { INSTANCE = it }
        }
    }
}
