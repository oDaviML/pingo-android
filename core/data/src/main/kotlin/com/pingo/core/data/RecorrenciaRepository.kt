package com.pingo.core.data

import com.pingo.core.model.recorrencia.OcorrenciaRecorrencia
import com.pingo.core.model.recorrencia.Recorrencia
import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.time.LocalDate

interface RecorrenciaRepository {
    fun observeRecorrencias(): Flow<List<Recorrencia>>

    fun observeRecorrencia(publicId: String): Flow<Recorrencia?>

    fun observeOcorrencias(): Flow<List<OcorrenciaRecorrencia>>

    fun observeOcorrenciasDaRecorrencia(recorrenciaPublicId: String): Flow<List<OcorrenciaRecorrencia>>

    suspend fun listarAtivas(): List<Recorrencia>

    suspend fun listarNaoExcluidas(): List<Recorrencia>

    suspend fun buscar(publicId: String): Recorrencia?

    suspend fun buscarOcorrencia(publicId: String): OcorrenciaRecorrencia?

    suspend fun buscarOcorrenciaPorCompetencia(recorrenciaPublicId: String, competenciaMes: LocalDate): OcorrenciaRecorrencia?

    suspend fun listarOcorrenciasReconciliaveis(): List<OcorrenciaRecorrencia>

    suspend fun buscarOcorrenciasPorLancamento(lancamentoPublicId: String): List<OcorrenciaRecorrencia>

    suspend fun salvar(recorrencia: Recorrencia)

    suspend fun salvarOcorrencia(ocorrencia: OcorrenciaRecorrencia)

    suspend fun excluir(publicId: String, quando: Instant)
}
