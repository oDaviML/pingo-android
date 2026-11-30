package com.pingo.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.pingo.core.database.entity.OcorrenciaRecorrenciaEntity
import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.time.LocalDate

@Dao
interface OcorrenciaRecorrenciaDao {
    @Query("SELECT * FROM ocorrencias_recorrencia WHERE excluidoEm IS NULL ORDER BY dataPrevista DESC, publicId ASC")
    fun observeNaoExcluidas(): Flow<List<OcorrenciaRecorrenciaEntity>>

    @Query(
        """
        SELECT * FROM ocorrencias_recorrencia
        WHERE recorrenciaPublicId = :recorrenciaPublicId AND excluidoEm IS NULL
        ORDER BY competenciaMes DESC, dataPrevista DESC
        """,
    )
    fun observePorRecorrencia(recorrenciaPublicId: String): Flow<List<OcorrenciaRecorrenciaEntity>>

    @Query(
        """
        SELECT * FROM ocorrencias_recorrencia
        WHERE recorrenciaPublicId = :recorrenciaPublicId AND excluidoEm IS NULL
        ORDER BY competenciaMes DESC, dataPrevista DESC
        """,
    )
    suspend fun listarPorRecorrencia(recorrenciaPublicId: String): List<OcorrenciaRecorrenciaEntity>

    @Query("SELECT * FROM ocorrencias_recorrencia WHERE excluidoEm IS NULL AND status = 'PENDENTE' ORDER BY dataPrevista ASC")
    suspend fun listarPendentesAtivas(): List<OcorrenciaRecorrenciaEntity>

    @Query("SELECT * FROM ocorrencias_recorrencia WHERE excluidoEm IS NULL AND status IN ('PENDENTE', 'EFETIVADA')")
    suspend fun listarReconciliaveis(): List<OcorrenciaRecorrenciaEntity>

    @Query(
        """
        SELECT * FROM ocorrencias_recorrencia
        WHERE recorrenciaPublicId = :recorrenciaPublicId AND competenciaMes = :competenciaMes AND excluidoEm IS NULL
        LIMIT 1
        """,
    )
    suspend fun buscarPorCompetencia(recorrenciaPublicId: String, competenciaMes: LocalDate): OcorrenciaRecorrenciaEntity?

    @Query("SELECT * FROM ocorrencias_recorrencia WHERE lancamentoPublicId = :lancamentoPublicId AND excluidoEm IS NULL")
    suspend fun buscarPorLancamento(lancamentoPublicId: String): List<OcorrenciaRecorrenciaEntity>

    @Query("SELECT * FROM ocorrencias_recorrencia WHERE publicId = :publicId")
    suspend fun buscar(publicId: String): OcorrenciaRecorrenciaEntity?

    @Query("SELECT * FROM ocorrencias_recorrencia WHERE atualizadoEm >= :desde")
    suspend fun atualizadasDesde(desde: Instant): List<OcorrenciaRecorrenciaEntity>

    @Upsert
    suspend fun upsert(ocorrencia: OcorrenciaRecorrenciaEntity)

    @Upsert
    suspend fun upsertAll(ocorrencias: List<OcorrenciaRecorrenciaEntity>)

    @Query("UPDATE ocorrencias_recorrencia SET lancamentoPublicId = :para WHERE lancamentoPublicId = :de")
    suspend fun repointarLancamento(de: String, para: String)

    @Query("UPDATE ocorrencias_recorrencia SET excluidoEm = :quando, atualizadoEm = :quando WHERE publicId = :publicId")
    suspend fun marcarExcluida(publicId: String, quando: Instant)
}
