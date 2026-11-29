package com.example.practica14.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

// Operaciones de consulta y modificación de marcadores en Room.
@Dao
interface MarcadorDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertar(marcador: MarcadorEntity): Long

    // Emite la lista actualizada cuando cambia la base de datos.
    @Query("SELECT * FROM marcadores ORDER BY id DESC")
    fun observarTodos(): Flow<List<MarcadorEntity>>

    @Update
    suspend fun actualizar(marcador: MarcadorEntity)

    @Delete
    suspend fun eliminar(marcador: MarcadorEntity)

    @Query("DELETE FROM marcadores")
    suspend fun eliminarTodos()
}
