package com.pingo.sync

import androidx.room.withTransaction
import com.pingo.core.database.PingoDatabase
import com.pingo.core.database.entity.LancamentoEntity
import com.pingo.core.model.TipoLancamento
import com.pingo.core.network.sync.AssinaturaSnapshotDto
import com.pingo.core.network.sync.CategoriaSnapshotDto
import com.pingo.core.network.sync.ConfiguracaoCartaoSnapshotDto
import com.pingo.core.network.sync.ContaSnapshotDto
import com.pingo.core.network.sync.EmprestimoSnapshotDto
import com.pingo.core.network.sync.FaturaSnapshotDto
import com.pingo.core.network.sync.InstrumentoSnapshotDto
import com.pingo.core.network.sync.LancamentoSnapshotDto
import com.pingo.core.network.sync.OcorrenciaRecorrenciaSnapshotDto
import com.pingo.core.network.sync.ParcelaEmprestimoSnapshotDto
import com.pingo.core.network.sync.PullChangesResult
import com.pingo.core.network.sync.RecargaProgramadaVoucherSnapshotDto
import com.pingo.core.network.sync.RecorrenciaSnapshotDto
import com.pingo.core.network.sync.ReferenciaSaldoVoucherSnapshotDto
import com.pingo.core.network.sync.RegraCategoriaSnapshotDto

internal class SyncApplier(private val database: PingoDatabase) {
    suspend fun apply(result: PullChangesResult) {
        database.withTransaction {
            applyContas(result.contas)
            applyInstrumentos(result.instrumentos)
            applyConfiguracoesCartao(result.configuracoesCartao)
            applyCategorias(result.categorias)
            applyRegrasCategoria(result.regrasCategoria)
            applyAssinaturas(result.assinaturas)
            applyFaturas(result.faturas)
            applyRecorrencias(result.recorrencias)
            applyEmprestimos(result.emprestimos)
            applyLancamentos(result.lancamentos)
            applyReferenciasSaldoVoucher(result.referenciasSaldoVoucher)
            applyRecargasProgramadasVoucher(result.recargasProgramadasVoucher)
            applyOcorrenciasRecorrencia(result.ocorrenciasRecorrencia)
            applyParcelasEmprestimo(result.parcelasEmprestimo)
        }
    }

    private suspend fun applyContas(snapshots: List<ContaSnapshotDto>) {
        for (snapshot in snapshots) {
            val local = database.contaDao().buscar(snapshot.publicId)
            if (local == null || !local.atualizadoEm.isAfter(snapshot.atualizadoEm.toInstantValue())) {
                database.contaDao().upsert(snapshot.toEntity())
            }
        }
    }

    private suspend fun applyInstrumentos(snapshots: List<InstrumentoSnapshotDto>) {
        for (snapshot in snapshots) {
            val local = database.instrumentoDao().buscar(snapshot.publicId)
            if (local == null || !local.atualizadoEm.isAfter(snapshot.atualizadoEm.toInstantValue())) {
                database.instrumentoDao().upsert(snapshot.toEntity(local))
            }
        }
    }

    private suspend fun applyConfiguracoesCartao(snapshots: List<ConfiguracaoCartaoSnapshotDto>) {
        for (snapshot in snapshots) {
            val local = database.configuracaoCartaoDao().buscar(snapshot.publicId)
            if (local == null || !local.atualizadoEm.isAfter(snapshot.atualizadoEm.toInstantValue())) {
                database.configuracaoCartaoDao().upsert(snapshot.toEntity())
            }
        }
    }

    private suspend fun applyCategorias(snapshots: List<CategoriaSnapshotDto>) {
        for (snapshot in snapshots) {
            val local = database.categoriaDao().buscar(snapshot.publicId)
            if (local == null || !local.atualizadoEm.isAfter(snapshot.atualizadoEm.toInstantValue())) {
                database.categoriaDao().upsert(snapshot.toEntity())
            }
        }
    }

    private suspend fun applyRegrasCategoria(snapshots: List<RegraCategoriaSnapshotDto>) {
        for (snapshot in snapshots) {
            val local = database.regraCategoriaDao().buscar(snapshot.publicId)
            if (local == null || !local.atualizadoEm.isAfter(snapshot.atualizadoEm.toInstantValue())) {
                database.regraCategoriaDao().upsert(snapshot.toEntity())
            }
        }
    }

    private suspend fun applyAssinaturas(snapshots: List<AssinaturaSnapshotDto>) {
        for (snapshot in snapshots) {
            val local = database.assinaturaDao().buscar(snapshot.publicId)
            if (local == null || !local.atualizadoEm.isAfter(snapshot.atualizadoEm.toInstantValue())) {
                database.assinaturaDao().upsert(snapshot.toEntity(local))
            }
        }
    }

    private suspend fun applyFaturas(snapshots: List<FaturaSnapshotDto>) {
        for (snapshot in snapshots) {
            val local = database.faturaDao().buscar(snapshot.publicId)
            if (local == null || !local.atualizadoEm.isAfter(snapshot.atualizadoEm.toInstantValue())) {
                database.faturaDao().upsert(snapshot.toEntity())
            }
        }
    }

    private suspend fun applyLancamentos(snapshots: List<LancamentoSnapshotDto>) {
        val aplicaveis = snapshots.filter { snapshot -> deveAplicarLancamento(snapshot) }
        val semDependencias = aplicaveis.filter { it.estornoDePublicId == null && it.compraPaiPublicId == null }
        val comCompraPai = aplicaveis.filter { it.estornoDePublicId == null && it.compraPaiPublicId != null }
        val comEstorno = aplicaveis.filter { it.estornoDePublicId != null }

        database.lancamentoDao().upsertAll(semDependencias.toEntitiesLocais())
        database.lancamentoDao().upsertAll(comCompraPai.toEntitiesLocais())
        database.lancamentoDao().upsertAll(comEstorno.toEntitiesLocais())
    }

    private suspend fun applyReferenciasSaldoVoucher(snapshots: List<ReferenciaSaldoVoucherSnapshotDto>) {
        for (snapshot in snapshots) {
            val local = database.referenciaSaldoVoucherDao().buscar(snapshot.publicId)
            if (local == null || !local.atualizadoEm.isAfter(snapshot.atualizadoEm.toInstantValue())) {
                database.referenciaSaldoVoucherDao().upsert(snapshot.toEntity())
            }
        }
    }

    private suspend fun applyRecorrencias(snapshots: List<RecorrenciaSnapshotDto>) {
        for (snapshot in snapshots) {
            val local = database.recorrenciaDao().buscar(snapshot.publicId)
            if (local == null || !local.atualizadoEm.isAfter(snapshot.atualizadoEm.toInstantValue())) {
                database.recorrenciaDao().upsert(snapshot.toEntity())
            }
        }
    }

    private suspend fun applyRecargasProgramadasVoucher(snapshots: List<RecargaProgramadaVoucherSnapshotDto>) {
        for (snapshot in snapshots) {
            val local = database.recargaProgramadaVoucherDao().buscar(snapshot.publicId)
            if (local == null || !local.atualizadoEm.isAfter(snapshot.atualizadoEm.toInstantValue())) {
                database.recargaProgramadaVoucherDao().upsert(snapshot.toEntity(local))
            }
        }
    }

    private suspend fun applyOcorrenciasRecorrencia(snapshots: List<OcorrenciaRecorrenciaSnapshotDto>) {
        for (snapshot in snapshots) {
            val local = database.ocorrenciaRecorrenciaDao().buscar(snapshot.publicId)
            if (local == null || !local.atualizadoEm.isAfter(snapshot.atualizadoEm.toInstantValue())) {
                database.ocorrenciaRecorrenciaDao().upsert(snapshot.toEntity())
            }
        }
    }

    private suspend fun applyEmprestimos(snapshots: List<EmprestimoSnapshotDto>) {
        for (snapshot in snapshots) {
            val local = database.emprestimoDao().buscar(snapshot.publicId)
            if (local == null || !local.atualizadoEm.isAfter(snapshot.atualizadoEm.toInstantValue())) {
                database.emprestimoDao().upsert(snapshot.toEntity())
            }
        }
    }

    private suspend fun applyParcelasEmprestimo(snapshots: List<ParcelaEmprestimoSnapshotDto>) {
        for (snapshot in snapshots) {
            val local = database.parcelaEmprestimoDao().buscar(snapshot.publicId)
            if (local == null || !local.atualizadoEm.isAfter(snapshot.atualizadoEm.toInstantValue())) {
                database.parcelaEmprestimoDao().upsert(snapshot.toEntity())
            }
        }
    }

    private suspend fun deveAplicarLancamento(snapshot: LancamentoSnapshotDto): Boolean {
        val local = database.lancamentoDao().buscar(snapshot.publicId) ?: return true

        return !local.atualizadoEm.isAfter(snapshot.atualizadoEm.toInstantValue())
    }

    private suspend fun List<LancamentoSnapshotDto>.toEntitiesLocais(): List<LancamentoEntity> = map { snapshot ->
        val local = database.lancamentoDao().buscar(snapshot.publicId)
        val fallbackContaPublicId = if (snapshot.contaPublicId == null && local?.contaPublicId == null) {
            snapshot.instrumentoPublicId?.let { database.instrumentoDao().buscar(it)?.contaPublicId }
        } else {
            null
        }

        snapshot.toEntity(local = local, fallbackContaPublicId = fallbackContaPublicId).copy(
            tipoSemTransferencia = snapshot.direcaoPreservada(local),
        )
    }

    private fun LancamentoSnapshotDto.direcaoPreservada(local: LancamentoEntity?): TipoLancamento? {
        if (tipoLancamentoFromApi(tipo) != TipoLancamento.TRANSFERENCIA) {
            return null
        }

        return tipoSemTransferencia?.let(::direcaoDaTransferenciaFromApi) ?: local
            ?.takeIf { it.mesmaTransferencia(this) }
            ?.tipoSemTransferencia
    }

    private fun LancamentoEntity.mesmaTransferencia(snapshot: LancamentoSnapshotDto): Boolean =
        tipo == TipoLancamento.TRANSFERENCIA && transferenciaId != null && transferenciaId == snapshot.transferenciaId
}
