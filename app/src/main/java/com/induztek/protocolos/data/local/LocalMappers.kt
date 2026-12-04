package com.induztek.protocolos.data.local

import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.induztek.protocolos.model.Equipo
import com.induztek.protocolos.model.EstadoProtocolo
import com.induztek.protocolos.model.EstadoPrueba
import com.induztek.protocolos.model.Medicion
import com.induztek.protocolos.model.Prueba
import com.induztek.protocolos.model.ResultadoPrueba
import com.induztek.protocolos.model.SyncStatus

private val gson = Gson()
private val tipoMediciones = object : TypeToken<List<Medicion>>() {}.type

fun Equipo.toEntity(): EquipoEntity = EquipoEntity(
    id = id,
    codigo = codigo,
    tagCliente = tagCliente,
    tipo = tipo,
    cliente = cliente,
    ubicacion = ubicacion,
    marca = marca,
    modelo = modelo,
    numeroSerie = numeroSerie,
    potenciaTension = potenciaTension,
    anio = anio,
    tensiones = tensiones,
    tap = tap,
    conexion = conexion,
    ultimoEstado = ultimoEstado.name,
    empeorando = empeorando
)

fun EquipoEntity.toDomain(): Equipo = Equipo(
    id = id,
    codigo = codigo,
    tagCliente = tagCliente,
    tipo = tipo,
    cliente = cliente,
    ubicacion = ubicacion,
    marca = marca,
    modelo = modelo,
    numeroSerie = numeroSerie,
    potenciaTension = potenciaTension,
    anio = anio,
    tensiones = tensiones,
    tap = tap,
    conexion = conexion,
    ultimoEstado = EstadoProtocolo.entries.firstOrNull { it.name == ultimoEstado }
        ?: EstadoProtocolo.REGISTRADO_TERRENO,
    empeorando = empeorando
)

fun Prueba.toEntity(estadoSync: SyncStatus): PruebaEntity = PruebaEntity(
    id = id,
    protocoloId = protocoloId,
    ordenTrabajo = ordenTrabajo,
    equipoCodigo = equipoCodigo,
    tipoPrueba = tipoPrueba,
    ubicacion = ubicacion,
    fechaHora = fechaHora,
    estadoPrueba = estadoPrueba.name,
    motivoNoRealizada = motivoNoRealizada,
    resultado = resultado.name,
    instrumentoId = instrumentoId,
    instrumento = instrumento,
    instrumentoSerie = instrumentoSerie,
    instrumentoCalibracion = instrumentoCalibracion,
    calibracionVigente = calibracionVigente,
    temperaturaAmbiente = temperaturaAmbiente,
    humedad = humedad,
    medicionesJson = gson.toJson(mediciones),
    observaciones = observaciones,
    variacionHistoricaPorcentaje = variacionHistoricaPorcentaje,
    superaVariacion25 = superaVariacion25,
    syncStatus = estadoSync.name
)

fun PruebaEntity.toDomain(): Prueba = Prueba(
    id = id,
    protocoloId = protocoloId,
    ordenTrabajo = ordenTrabajo,
    equipoCodigo = equipoCodigo,
    tipoPrueba = tipoPrueba,
    ubicacion = ubicacion,
    fechaHora = fechaHora,
    estadoPrueba = EstadoPrueba.entries.firstOrNull { it.name == estadoPrueba } ?: EstadoPrueba.REALIZADA,
    motivoNoRealizada = motivoNoRealizada,
    resultado = ResultadoPrueba.entries.firstOrNull { it.name == resultado } ?: ResultadoPrueba.APROBADO,
    instrumentoId = instrumentoId,
    instrumento = instrumento,
    instrumentoSerie = instrumentoSerie,
    instrumentoCalibracion = instrumentoCalibracion,
    calibracionVigente = calibracionVigente,
    temperaturaAmbiente = temperaturaAmbiente,
    humedad = humedad,
    mediciones = leerMediciones(medicionesJson),
    observaciones = observaciones,
    variacionHistoricaPorcentaje = variacionHistoricaPorcentaje,
    superaVariacion25 = superaVariacion25
)

private fun leerMediciones(json: String): List<Medicion> =
    try {
        gson.fromJson<List<Medicion>>(json, tipoMediciones) ?: emptyList()
    } catch (_: Exception) {
        emptyList()
    }
