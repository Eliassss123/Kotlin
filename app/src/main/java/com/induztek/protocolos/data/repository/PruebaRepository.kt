package com.induztek.protocolos.data.repository

import com.induztek.protocolos.data.local.PruebaDao
import com.induztek.protocolos.data.local.toDomain as entidadToDomain
import com.induztek.protocolos.data.local.toEntity
import com.induztek.protocolos.data.remote.OperationsApi
import com.induztek.protocolos.data.remote.requireBody
import com.induztek.protocolos.data.remote.toDomain
import com.induztek.protocolos.data.remote.toDto
import com.induztek.protocolos.model.Prueba
import com.induztek.protocolos.model.SyncStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import java.io.IOException

/**
 * Pruebas de terreno. Fuente de verdad: operations-service.
 * Room guarda una copia local y una cola de pruebas registradas sin conexión
 * (syncStatus = PENDIENTE) que se envían automáticamente al volver la red.
 */
class PruebaRepository(
    private val api: OperationsApi,
    private val dao: PruebaDao
) {
    private val _allPruebas = MutableStateFlow<List<Prueba>>(emptyList())
    val allPruebas: StateFlow<List<Prueba>> = _allPruebas.asStateFlow()

    suspend fun refresh() {
        sincronizarPendientes()
        try {
            val remotas = api.getPruebasByProtocolo(null).requireBody().map { it.toDomain() }
            dao.reemplazarSincronizadas(remotas.map { it.toEntity(SyncStatus.ENVIADO) })
            _allPruebas.value = remotas + pendientesLocales(excluir = remotas.map { it.id }.toSet())
        } catch (e: IOException) {
            // Sin conexión: se muestran las pruebas guardadas en el dispositivo.
            val locales = dao.obtenerTodas().map { it.entidadToDomain() }
            if (locales.isEmpty()) throw e
            _allPruebas.value = locales
        }
    }

    /**
     * Envía al backend las pruebas guardadas sin conexión. Si la red sigue caída se detiene y
     * conserva las pendientes; si el backend rechaza una prueba la marca con ERROR y continúa.
     */
    suspend fun sincronizarPendientes() {
        for (entidad in dao.obtenerPendientes()) {
            try {
                api.crearPrueba(entidad.entidadToDomain().toDto()).requireBody()
                dao.eliminarPorId(entidad.id)
            } catch (_: IOException) {
                return
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                dao.marcarError(entidad.id)
            }
        }
    }

    private suspend fun pendientesLocales(excluir: Set<String>): List<Prueba> =
        dao.obtenerPendientes().filter { it.id !in excluir }.map { it.entidadToDomain() }

    fun getPruebasByEquipo(equipoCodigo: String) = allPruebas.map { pruebas ->
        pruebas.filter { it.equipoCodigo == equipoCodigo }
    }

    fun getPruebasByProtocolo(protocoloId: String) = allPruebas.map { pruebas ->
        pruebas.filter { it.protocoloId == protocoloId }
    }

    suspend fun getPruebaById(id: String): Prueba? =
        api.getPrueba(id).let { response ->
            if (response.code() == 404) null else response.requireBody().toDomain()
        }

    suspend fun getUltimaPruebaPorTipo(equipoCodigo: String, tipoPrueba: String): Prueba? =
        api.getPruebasByEquipo(equipoCodigo).requireBody()
            .filter { it.tipoPrueba == tipoPrueba }
            .maxByOrNull { it.fechaHora }
            ?.toDomain()

    /** Guarda la prueba en el backend; sin conexión la deja en Room como PENDIENTE. */
    suspend fun insertPrueba(prueba: Prueba) {
        val enviada = try {
            api.crearPrueba(prueba.toDto()).requireBody()
            true
        } catch (_: IOException) {
            false
        }
        if (enviada) {
            refresh()
        } else {
            dao.insertar(prueba.toEntity(SyncStatus.PENDIENTE))
            _allPruebas.value = _allPruebas.value.filter { it.id != prueba.id } + prueba
        }
    }

    suspend fun seedInitialDataIfEmpty() = refresh()
}
