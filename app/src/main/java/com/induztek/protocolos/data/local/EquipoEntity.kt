package com.induztek.protocolos.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Copia local (caché) de un equipo del catálogo, para consultarlo sin conexión. */
@Entity(tableName = "equipos")
data class EquipoEntity(
    @PrimaryKey val id: String,
    val codigo: String,
    val tagCliente: String,
    val tipo: String,
    val cliente: String,
    val ubicacion: String,
    val marca: String,
    val modelo: String,
    val numeroSerie: String,
    val potenciaTension: String,
    val anio: String,
    val tensiones: String,
    val tap: String,
    val conexion: String,
    val ultimoEstado: String,
    val empeorando: Boolean
)
