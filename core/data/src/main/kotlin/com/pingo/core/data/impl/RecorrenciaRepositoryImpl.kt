package com.pingo.core.data.impl

import com.pingo.core.data.RecorrenciaRepository
import com.pingo.core.data.mapper.toEntity
import com.pingo.core.data.mapper.toModel
import com.pingo.core.database.dao.OcorrenciaRecorrenciaDao
import com.pingo.core.database.dao.RecorrenciaDao
import com.pingo.core.model.recorrencia.OcorrenciaRecorrencia
import com.pingo.core.model.recorrencia.Recorrencia
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject

class RecorrenciaRepositoryImpl @Inject constructor(
    private val recorrenciaDao: RecorrenciaDao,
    private val ocorrenciaDao: OcorrenciaRecorrenciaDao,
) : RecorrenciaRepository {
    override fun observeRecorrencias(): Flow<List<Recorrencia>> =
        recorrenciaDao.observeNaoExcluidas().map { lista -> lista.map { it.toModel() } }

    override fun observeRecorrencia(publicId: String): Flow<Recorrencia?> =
        recorrenciaDao.observePorPublicId(publicId).map { it?.toModel() }

    override fun observeOcorrencias(): Flow<List<OcorrenciaRecorrencia>> =
        ocorrenciaDao.observeNaoExcluidas().map { lista -> lista.map { it.toModel() } }

    override fun observeOcorrenciasDaRecorrencia(recorrenciaPublicId: String): Flow<List<OcorrenciaRecorrencia>> =
        ocorrenciaDao.observePorRecorrencia(recorrenciaPublicId).map { lista -> lista.map { it.toModel() } }

    override suspend fun listarAtivas(): List<Recorrencia> = recorrenciaDao.listarAtivas().map { it.toModel() }

    override suspend fun listarNaoExcluidas(): List<Recorrencia> = recorrenciaDao.listarNaoExcluidas().map { it.toModel() }

    override suspend fun buscar(publicId: String): Recorrencia? = recorrenciaDao.buscar(publicId)?.toModel()

    override suspend fun buscarOcorrencia(publicId: String): OcorrenciaRecorrencia? = ocorrenciaDao.buscar(publicId)?.toModel()

    override suspend fun buscarOcorrenciaPorCompetencia(recorrenciaPublicId: String, competenciaMes: LocalDate): OcorrenciaRecorrencia? =
        ocorrenciaDao.buscarPorCompetencia(recorrenciaPublicId, competenciaMes)?.toModel()

    override suspend fun listarOcorrenciasReconciliaveis(): List<OcorrenciaRecorrencia> =
        ocorrenciaDao.listarReconciliaveis().map { it.toModel() }

    override suspend fun buscarOcorrenciasPorLancamento(lancamentoPublicId: String): List<OcorrenciaRecorrencia> =
        ocorrenciaDao.buscarPorLancamento(lancamentoPublicId).map { it.toModel() }

    override suspend fun salvar(recorrencia: Recorrencia) {
        recorrenciaDao.upsert(recorrencia.toEntity())
    }

    override suspend fun salvarOcorrencia(ocorrencia: OcorrenciaRecorrencia) {
        ocorrenciaDao.upsert(ocorrencia.toEntity())
    }

    override suspend fun excluir(publicId: String, quando: Instant) {
        recorrenciaDao.marcarExcluida(publicId, quando)
    }
}
