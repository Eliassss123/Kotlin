package com.induztek.protocolos.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction

@Dao
abstract class EquipoDao {
    @Query("SELECT * FROM equipos ORDER BY codigo")
    abstract suspend fun obtenerTodos(): List<EquipoEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertarTodos(equipos: List<EquipoEntity>)

    @Query("DELETE FROM equipos")
    abstract suspend fun eliminarTodos()

    /** Reemplaza el catálogo completo en una sola transacción. */
    @Transaction
    open suspend fun reemplazarTodos(equipos: List<EquipoEntity>) {
        eliminarTodos()
        insertarTodos(equipos)
    }
}
