package com.induztek.protocolos.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction

@Dao
abstract class PruebaDao {
    @Query("SELECT * FROM pruebas ORDER BY fechaHora DESC")
    abstract suspend fun obtenerTodas(): List<PruebaEntity>

    @Query("SELECT * FROM pruebas WHERE syncStatus = 'PENDIENTE' ORDER BY fechaHora")
    abstract suspend fun obtenerPendientes(): List<PruebaEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertar(prueba: PruebaEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertarTodas(pruebas: List<PruebaEntity>)

    @Query("DELETE FROM pruebas WHERE id = :id")
    abstract suspend fun eliminarPorId(id: String)

    @Query("DELETE FROM pruebas WHERE syncStatus = 'ENVIADO'")
    abstract suspend fun eliminarSincronizadas()

    @Query("UPDATE pruebas SET syncStatus = 'ERROR' WHERE id = :id")
    abstract suspend fun marcarError(id: String)

    /** Renueva la caché con lo que devolvió el backend sin tocar las pendientes ni las con error. */
    @Transaction
    open suspend fun reemplazarSincronizadas(pruebas: List<PruebaEntity>) {
        eliminarSincronizadas()
        insertarTodas(pruebas)
    }
}
