package com.induztek.protocolos.data.local

import com.induztek.protocolos.model.Equipo
import com.induztek.protocolos.model.EstadoProtocolo
import com.induztek.protocolos.model.EstadoPrueba
import com.induztek.protocolos.model.Medicion
import com.induztek.protocolos.model.MomentoMedicion
import com.induztek.protocolos.model.Prueba
import com.induztek.protocolos.model.ResultadoPrueba
import com.induztek.protocolos.model.SyncStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Conversión entre el modelo de dominio y las entidades Room (persistencia local).
 *
 * Criterios de aceptación:
 * - CA-LOC-01: un equipo guardado en Room se recupera idéntico.
 * - CA-LOC-02: una prueba conserva sus mediciones (JSON) al guardarse y recuperarse.
 * - CA-LOC-03: un estado o resultado desconocido en la base no rompe la app: usa un valor por defecto.
 * - CA-LOC-04: un JSON de mediciones dañado devuelve lista vacía en vez de fallar.
 * - CA-LOC-05: la entidad guarda el estado de sincronización indicado.
 */
class LocalMappersTest {

    private fun equipo() = Equipo(
        id = "e-1", codigo = "TR-001", tagCliente = "T-10", tipo = "Transformador", cliente = "Minera Lampa",
        ubicacion = "Subestación 1", marca = "ABB", modelo = "X1", numeroSerie = "S-99",
        potenciaTension = "1000 kVA", anio = "2018", tensiones = "23 kV / 380 V", tap = "3",
        conexion = "Dyn11", ultimoEstado = EstadoProtocolo.FORMALIZADO, empeorando = true
    )

    private fun prueba(mediciones: List<Medicion> = emptyList()) = Prueba(
        id = "p-1", protocoloId = "pr-1", ordenTrabajo = "OT-1", equipoCodigo = "TR-001",
        tipoPrueba = "Aislación", ubicacion = "Subestación 1", fechaHora = "2026-12-03 10:00",
        estadoPrueba = EstadoPrueba.REALIZADA, resultado = ResultadoPrueba.OBSERVADO,
        mediciones = mediciones, observaciones = "ok",
        variacionHistoricaPorcentaje = 12.5, superaVariacion25 = false
    )

    // CA-LOC-01
    @Test
    fun equipoSeRecuperaIgualDesdeRoom() {
        val original = equipo()
        assertEquals(original, original.toEntity().toDomain())
    }

    // CA-LOC-02
    @Test
    fun pruebaConservaSusMedicionesEnJson() {
        val mediciones = listOf(
            Medicion(campo = "R60", valorNumerico = 250.5, unidad = "MΩ", momento = MomentoMedicion.PREVIA),
            Medicion(campo = "IP", valorNumerico = null, unidad = "", instrumentoInfo = "Megger")
        )
        val recuperada = prueba(mediciones).toEntity(SyncStatus.ENVIADO).toDomain()
        assertEquals(2, recuperada.mediciones.size)
        assertEquals("R60", recuperada.mediciones[0].campo)
        assertEquals(250.5, recuperada.mediciones[0].valorNumerico)
        assertEquals("MΩ", recuperada.mediciones[0].unidad)
        assertNull(recuperada.mediciones[1].valorNumerico)
        assertEquals("Megger", recuperada.mediciones[1].instrumentoInfo)
        assertEquals(12.5, recuperada.variacionHistoricaPorcentaje)
    }

    // CA-LOC-03
    @Test
    fun valoresDesconocidosUsanPorDefecto() {
        val entidad = prueba().toEntity(SyncStatus.ENVIADO).copy(estadoPrueba = "???", resultado = "???")
        val dominio = entidad.toDomain()
        assertEquals(EstadoPrueba.REALIZADA, dominio.estadoPrueba)
        assertEquals(ResultadoPrueba.APROBADO, dominio.resultado)
        val equipoEntidad = equipo().toEntity().copy(ultimoEstado = "???")
        assertEquals(EstadoProtocolo.REGISTRADO_TERRENO, equipoEntidad.toDomain().ultimoEstado)
    }

    // CA-LOC-04
    @Test
    fun jsonDeMedicionesDanadoDevuelveListaVacia() {
        val entidad = prueba().toEntity(SyncStatus.ENVIADO).copy(medicionesJson = "{no es json")
        assertEquals(emptyList<Medicion>(), entidad.toDomain().mediciones)
    }

    // CA-LOC-05
    @Test
    fun laEntidadGuardaElEstadoDeSincronizacion() {
        assertEquals("PENDIENTE", prueba().toEntity(SyncStatus.PENDIENTE).syncStatus)
        assertEquals("ENVIADO", prueba().toEntity(SyncStatus.ENVIADO).syncStatus)
    }
}
