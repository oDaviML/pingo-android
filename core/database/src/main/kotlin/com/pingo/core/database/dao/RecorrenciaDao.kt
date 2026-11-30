package com.pingo.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.pingo.core.database.entity.RecorrenciaEntity
import kotlinx.coroutines.flow.Flow
import java.time.Instant

@Dao
interface RecorrenciaDao {
    @Query("SELECT * FROM recorrencias WHERE excluidoEm IS NULL ORDER BY ativa DESC, descricao ASC")
    fun observeNaoExcluidas(): Flow<List<RecorrenciaEntity>>

    @Query("SELECT * FROM recorrencias WHERE publicId = :publicId AND excluidoEm IS NULL")
    fun observePorPublicId(publicId: String): Flow<RecorrenciaEntity?>

    @Query("SELECT * FROM recorrencias WHERE excluidoEm IS NULL AND ativa = 1 ORDER BY descricao ASC")
    suspend fun listarAtivas(): List<RecorrenciaEntity>

    @Query("SELECT * FROM recorrencias WHERE excluidoEm IS NULL ORDER BY descricao ASC")
    suspend fun listarNaoExcluidas(): List<RecorrenciaEntity>

    @Query("SELECT * FROM recorrencias WHERE publicId = :publicId")
    suspend fun buscar(publicId: String): RecorrenciaEntity?

    @Query("SELECT * FROM recorrencias WHERE atualizadoEm >= :desde")
    suspend fun atualizadasDesde(desde: Instant): List<RecorrenciaEntity>

    @Upsert
    suspend fun upsert(recorrencia: RecorrenciaEntity)

    @Upsert
    suspend fun upsertAll(recorrencias: List<RecorrenciaEntity>)

    @Query("UPDATE recorrencias SET excluidoEm = :quando, atualizadoEm = :quando WHERE publicId = :publicId")
    suspend fun marcarExcluida(publicId: String, quando: Instant)
}
