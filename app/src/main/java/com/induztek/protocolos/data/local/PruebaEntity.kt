package com.induztek.protocolos.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Prueba guardada en el dispositivo. Cumple dos funciones:
 * - caché de las pruebas ya sincronizadas ([syncStatus] = ENVIADO);
 * - cola de salida: pruebas registradas en terreno sin conexión ([syncStatus] = PENDIENTE)
 *   que se envían al backend cuando vuelve la red.
 * Las mediciones se guardan como JSON en [medicionesJson].
 */
@Entity(tableName = "pruebas")
data class PruebaEntity(
    @PrimaryKey val id: String,
    val protocoloId: String,
    val ordenTrabajo: String,
    val equipoCodigo: String,
    val tipoPrueba: String,
    val ubicacion: String,
    val fechaHora: String,
    val estadoPrueba: String,
    val motivoNoRealizada: String,
    val resultado: String,
    val instrumentoId: String,
    val instrumento: String,
    val instrumentoSerie: String,
    val instrumentoCalibracion: String,
    val calibracionVigente: Boolean,
    val temperaturaAmbiente: String,
    val humedad: String,
    val medicionesJson: String,
    val observaciones: String,
    val variacionHistoricaPorcentaje: Double?,
    val superaVariacion25: Boolean,
    val syncStatus: String
)
