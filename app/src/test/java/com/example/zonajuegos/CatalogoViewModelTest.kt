package com.example.zonajuegos

import com.example.zonajuegos.data.local.VideojuegoDao
import com.example.zonajuegos.data.remote.FreeToGameService
import com.example.zonajuegos.data.repository.CatalogoRepository
import com.example.zonajuegos.ui.CatalogoViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.mockito.Mockito.mock
import org.mockito.kotlin.*
import retrofit2.Response

/**
 * Pruebas unitarias para [CatalogoViewModel] utilizando corrutinas de prueba ([StandardTestDispatcher] y [runTest])
 * y Mockito-Kotlin para funciones suspendidas. Diseñado bajo los estándares de PMDM en 2º de DAM.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class CatalogoViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val dao: VideojuegoDao = mock(VideojuegoDao::class.java)
    private val service: FreeToGameService = mock(FreeToGameService::class.java)
    private lateinit var repository: CatalogoRepository
    private lateinit var viewModel: CatalogoViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        repository = CatalogoRepository(dao, service)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun testCatalogoStateAfterIdle() = runTest {
        whenever(dao.observarCatalogo()).thenReturn(flowOf(emptyList()))
        whenever(service.listarJuegos(null, null)).thenReturn(Response.success(emptyList()))

        viewModel = CatalogoViewModel(repository)
        testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(viewModel.catalogo.value.juegos.isEmpty())
    }
}
