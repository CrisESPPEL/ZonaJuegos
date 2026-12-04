package com.example.zonajuegos

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.zonajuegos.data.entity.Videojuego
import com.example.zonajuegos.data.local.VideojuegoDao
import com.example.zonajuegos.data.local.VideojuegoDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.IOException

/**
 * Pruebas instrumentales (*Instrumented Tests*) para el DAO de Room ([VideojuegoDao])
 * utilizando una base de datos en memoria ([Room.inMemoryDatabaseBuilder]).
 * Diseñado bajo los estándares de Acceso a Datos y PMDM en 2º de DAM.
 */
@RunWith(AndroidJUnit4::class)
class VideojuegoDaoTest {

    private lateinit var database: VideojuegoDatabase
    private lateinit var dao: VideojuegoDao

    @Before
    fun createDb() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, VideojuegoDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = database.videojuegoDao()
    }

    @After
    @Throws(IOException::class)
    fun closeDb() {
        database.close()
    }

    @Test
    fun insertarYObtenerVideojuegoPorUsuario() = runBlocking {
        val juego = Videojuego(
            titulo = "The Witcher 3",
            genero = "RPG",
            plataforma = "PC",
            userId = "user_dam_2"
        )
        dao.insertar(juego)

        val lista = dao.obtenerTodos("user_dam_2").first()
        assertEquals(1, lista.size)
        assertEquals("The Witcher 3", lista[0].titulo)
    }
}
