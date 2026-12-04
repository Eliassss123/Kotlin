package com.induztek.protocolos.data.repository

import com.induztek.protocolos.data.local.EquipoDao
import com.induztek.protocolos.data.local.toEntity
import com.induztek.protocolos.data.remote.CatalogApi
import com.induztek.protocolos.data.remote.EquipoDto
import com.induztek.protocolos.data.remote.toDomain
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import retrofit2.Response
import java.io.IOException

/**
 * EquipoRepository con persistencia local (Room).
 *
 * Criterios de aceptación:
 * - CA-REQ-01: con conexión, el catálogo del backend se muestra y se guarda en Room.
 * - CA-REQ-02: sin conexión, se muestra la copia guardada en Room.
 * - CA-REQ-03: sin conexión y sin copia local, se propaga el error de red.
 * - CA-REQ-04: un error HTTP del backend NO se confunde con falta de conexión (no usa la copia local).
 * - CA-REQ-05: al filtrar por cliente no se borra el resto del catálogo local.
 */
class EquipoRepositoryLocalTest {

    private fun dto(codigo: String, cliente: String) = EquipoDto(
        id = "id-$codigo", codigo = codigo, tipo = "Transformador", cliente = cliente,
        ubicacion = "Sub 1", ultimoEstado = "Registrado en terreno"
    )

    private val api = mockk<CatalogApi>()
    private val dao = mockk<EquipoDao>(relaxed = true)

    // CA-REQ-01
    @Test
    fun conConexionMuestraYGuardaEnRoom() = runTest {
        coEvery { api.getEquipos(any()) } returns Response.success(listOf(dto("A", "X"), dto("B", "Y")))
        val repo = EquipoRepository(api, dao)

        repo.refresh()

        assertEquals(listOf("A", "B"), repo.allEquipos.value.map { it.codigo })
        coVerify(exactly = 1) { dao.reemplazarTodos(match { it.size == 2 }) }
    }

    // CA-REQ-02
    @Test
    fun sinConexionUsaLaCopiaLocal() = runTest {
        coEvery { api.getEquipos(any()) } throws IOException("sin red")
        coEvery { dao.obtenerTodos() } returns listOf(dto("A", "X").toDomain().toEntity())
        val repo = EquipoRepository(api, dao)

        repo.refresh()

        assertEquals(listOf("A"), repo.allEquipos.value.map { it.codigo })
    }

    // CA-REQ-03
    @Test
    fun sinConexionYSinCopiaPropagaElError() = runTest {
        coEvery { api.getEquipos(any()) } throws IOException("sin red")
        coEvery { dao.obtenerTodos() } returns emptyList()
        val repo = EquipoRepository(api, dao)

        assertThrows(IOException::class.java) { kotlinx.coroutines.runBlocking { repo.refresh() } }
    }

    // CA-REQ-04
    @Test
    fun errorHttpNoUsaLaCopiaLocal() = runTest {
        val cuerpo = "{}".toResponseBody("application/json".toMediaType())
        coEvery { api.getEquipos(any()) } returns Response.error(500, cuerpo)
        val repo = EquipoRepository(api, dao)

        assertThrows(retrofit2.HttpException::class.java) { kotlinx.coroutines.runBlocking { repo.refresh() } }
        coVerify(exactly = 0) { dao.obtenerTodos() }
    }

    // CA-REQ-05
    @Test
    fun filtrarPorClienteNoBorraElCatalogoLocal() = runTest {
        coEvery { api.getEquipos("X") } returns Response.success(listOf(dto("A", "X")))
        val repo = EquipoRepository(api, dao)

        repo.refresh("X")

        coVerify(exactly = 0) { dao.reemplazarTodos(any()) }
        coVerify(exactly = 1) { dao.insertarTodos(match { it.size == 1 }) }
    }
}
