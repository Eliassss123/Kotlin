package com.induztek.protocolos.data.repository

import com.induztek.protocolos.data.local.PruebaDao
import com.induztek.protocolos.data.local.PruebaEntity
import com.induztek.protocolos.data.local.toEntity
import com.induztek.protocolos.data.remote.OperationsApi
import com.induztek.protocolos.data.remote.TestDto
import com.induztek.protocolos.data.remote.toDto
import com.induztek.protocolos.model.Prueba
import com.induztek.protocolos.model.SyncStatus
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Test
import retrofit2.Response
import java.io.IOException

/**
 * PruebaRepository con persistencia local (Room): caché y cola de pruebas sin conexión.
 *
 * Criterios de aceptación:
 * - CA-PRL-01: sin conexión, la prueba se guarda en Room como PENDIENTE y se ve en la lista.
 * - CA-PRL-02: con conexión, la prueba se envía al backend y no queda pendiente en Room.
 * - CA-PRL-03: al recuperar la red, las pendientes se envían y se eliminan de Room.
 * - CA-PRL-04: si la red sigue caída, las pendientes se conservan.
 * - CA-PRL-05: si el backend rechaza una pendiente, se marca con ERROR y se continúa con las demás.
 * - CA-PRL-06: sin conexión, la lista se arma con lo guardado en Room.
 */
class PruebaRepositoryLocalTest {

    private fun prueba(id: String) = Prueba(id = id, equipoCodigo = "TR-001", tipoPrueba = "Aislación", fechaHora = "2026-12-03 10:00")

    private val api = mockk<OperationsApi>()
    private val dao = mockk<PruebaDao>(relaxed = true)

    private fun ok(p: Prueba): Response<TestDto> = Response.success(p.toDto())

    // CA-PRL-01
    @Test
    fun sinConexionLaPruebaQuedaPendienteEnRoom() = runTest {
        coEvery { api.crearPrueba(any()) } throws IOException("sin red")
        val repo = PruebaRepository(api, dao)
        val p = prueba("p-1")

        repo.insertPrueba(p)

        coVerify(exactly = 1) { dao.insertar(match { it.id == "p-1" && it.syncStatus == "PENDIENTE" }) }
        assertEquals(listOf("p-1"), repo.allPruebas.value.map { it.id })
    }

    // CA-PRL-02
    @Test
    fun conConexionSeEnviaYNoQuedaPendiente() = runTest {
        val p = prueba("p-1")
        coEvery { api.crearPrueba(any()) } returns ok(p)
        coEvery { api.getPruebasByProtocolo(any()) } returns Response.success(listOf(p.toDto()))
        coEvery { dao.obtenerPendientes() } returns emptyList()
        val repo = PruebaRepository(api, dao)

        repo.insertPrueba(p)

        coVerify(exactly = 0) { dao.insertar(any()) }
        coVerify(exactly = 1) { dao.reemplazarSincronizadas(match { it.size == 1 && it[0].syncStatus == "ENVIADO" }) }
        assertEquals(listOf("p-1"), repo.allPruebas.value.map { it.id })
    }

    // CA-PRL-03
    @Test
    fun alRecuperarLaRedSeEnvianLasPendientes() = runTest {
        val pendiente = prueba("p-2").toEntity(SyncStatus.PENDIENTE)
        coEvery { dao.obtenerPendientes() } returns listOf(pendiente)
        coEvery { api.crearPrueba(any()) } returns ok(prueba("p-2"))
        val repo = PruebaRepository(api, dao)

        repo.sincronizarPendientes()

        coVerify(exactly = 1) { api.crearPrueba(match { it.id == "p-2" }) }
        coVerify(exactly = 1) { dao.eliminarPorId("p-2") }
    }

    // CA-PRL-04
    @Test
    fun sinRedLasPendientesSeConservan() = runTest {
        val pendientes = listOf(prueba("p-1"), prueba("p-2")).map { it.toEntity(SyncStatus.PENDIENTE) }
        coEvery { dao.obtenerPendientes() } returns pendientes
        coEvery { api.crearPrueba(any()) } throws IOException("sin red")
        val repo = PruebaRepository(api, dao)

        repo.sincronizarPendientes()

        coVerify(exactly = 1) { api.crearPrueba(any()) }
        coVerify(exactly = 0) { dao.eliminarPorId(any()) }
        coVerify(exactly = 0) { dao.marcarError(any()) }
    }

    // CA-PRL-05
    @Test
    fun siElBackendRechazaSeMarcaErrorYSigue() = runTest {
        val pendientes = listOf(prueba("p-1"), prueba("p-2")).map { it.toEntity(SyncStatus.PENDIENTE) }
        coEvery { dao.obtenerPendientes() } returns pendientes
        val rechazo = Response.error<TestDto>(400, "{}".toResponseBody("application/json".toMediaType()))
        coEvery { api.crearPrueba(match { it.id == "p-1" }) } returns rechazo
        coEvery { api.crearPrueba(match { it.id == "p-2" }) } returns ok(prueba("p-2"))
        val repo = PruebaRepository(api, dao)

        repo.sincronizarPendientes()

        coVerify(exactly = 1) { dao.marcarError("p-1") }
        coVerify(exactly = 1) { dao.eliminarPorId("p-2") }
    }

    // CA-PRL-06
    @Test
    fun sinConexionLaListaSaleDeRoom() = runTest {
        val guardada: PruebaEntity = prueba("p-9").toEntity(SyncStatus.ENVIADO)
        coEvery { dao.obtenerPendientes() } returns emptyList()
        coEvery { api.getPruebasByProtocolo(any()) } throws IOException("sin red")
        coEvery { dao.obtenerTodas() } returns listOf(guardada)
        val repo = PruebaRepository(api, dao)

        repo.refresh()

        assertEquals(listOf("p-9"), repo.allPruebas.value.map { it.id })
    }
}
