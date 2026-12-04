package com.induztek.protocolos.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * Base de datos local (Room / SQLite) de la app.
 * Guarda lo que debe seguir disponible en terreno aunque no haya conexión:
 * catálogo de equipos y pruebas (incluidas las pendientes de enviar).
 * La sesión del usuario se mantiene aparte en SharedPreferences (SessionManager).
 */
@Database(entities = [EquipoEntity::class, PruebaEntity::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun equipoDao(): EquipoDao
    abstract fun pruebaDao(): PruebaDao

    companion object {
        const val NOMBRE = "induztek.db"

        fun crear(context: Context): AppDatabase =
            Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, NOMBRE)
                .fallbackToDestructiveMigration(true)
                .build()
    }
}
