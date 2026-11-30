package com.pingo.core.data.impl

import com.pingo.core.data.mapper.toModel
import com.pingo.core.data.projecao.RecorrenciasProjection
import com.pingo.core.data.recorrencia.MaterializarRecorrenciasUseCase
import com.pingo.core.data.voucher.MaterializarRecargasVencidasUseCase
import com.pingo.core.database.dao.AssinaturaDao
import com.pingo.core.database.dao.CategoriaDao
import com.pingo.core.database.dao.ContaDao
import com.pingo.core.database.dao.InstrumentoDao
import com.pingo.core.database.dao.OcorrenciaRecorrenciaDao
import com.pingo.core.database.dao.RecargaProgramadaVoucherDao
import com.pingo.core.database.dao.RecorrenciaDao
import com.pingo.core.model.Assinatura
import com.pingo.core.model.Categoria
import com.pingo.core.model.Conta
import com.pingo.core.model.Instrumento
import com.pingo.core.model.StatusAssinatura
import com.pingo.core.model.TipoInstrumento
import com.pingo.core.model.TipoLancamento
import com.pingo.core.model.recorrencia.CalculadoraDeDataRecorrencia
import com.pingo.core.model.recorrencia.CentralRecorrencias
import com.pingo.core.model.recorrencia.DetalheRecorrenciaCompleto
import com.pingo.core.model.recorrencia.ItemCentralRecorrencia
import com.pingo.core.model.recorrencia.ModoRecorrencia
import com.pingo.core.model.recorrencia.OcorrenciaPendenteUi
import com.pingo.core.model.recorrencia.OcorrenciaRecorrencia
import com.pingo.core.model.recorrencia.ProximaRecorrenciaInicio
import com.pingo.core.model.recorrencia.Recorrencia
import com.pingo.core.model.recorrencia.ResumoCentralRecorrencias
import com.pingo.core.model.recorrencia.StatusOcorrenciaRecorrencia
import com.pingo.core.model.voucher.RecargaProgramada
import com.pingo.core.model.voucher.ReconciliadorDeRecarga
import com.pingo.core.model.voucher.StatusRecargaProgramada
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onStart
import java.time.Clock
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZonedDateTime
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
@Suppress("LongParameterList")
class RecorrenciasProjectionImpl @Inject constructor(
    private val recorrenciaDao: RecorrenciaDao,
    private val ocorrenciaDao: OcorrenciaRecorrenciaDao,
    private val contaDao: ContaDao,
    private val instrumentoDao: InstrumentoDao,
    private val categoriaDao: CategoriaDao,
    private val assinaturaDao: AssinaturaDao,
    private val recargaDao: RecargaProgramadaVoucherDao,
    private val materializarRecorrencias: MaterializarRecorrenciasUseCase,
    private val materializarRecargasVencidas: MaterializarRecargasVencidasUseCase,
    private val clock: Clock,
) : RecorrenciasProjection {
    override fun observeCentralRecorrencias(): Flow<CentralRecorrencias> {
        val cadastros = combine(
            contaDao.observeNaoExcluidas(),
            instrumentoDao.observeNaoExcluidos(),
            categoriaDao.observeAtivas(),
        ) { contas, instrumentos, categorias ->
            Cadastros(
                contasPorId = contas.associate { it.publicId to it.toModel() },
                instrumentosPorId = instrumentos.associate { it.publicId to it.toModel() },
                categoriasPorId = categorias.associate { it.publicId to it.toModel() },
            )
        }
        val movimentos = combine(
            recorrenciaDao.observeNaoExcluidas(),
            ocorrenciaDao.observeNaoExcluidas(),
            assinaturaDao.observePorStatus(StatusAssinatura.CONFIRMADA),
            recargaDao.observeAtivas(),
        ) { recorrencias, ocorrencias, assinaturas, recargas ->
            DadosRecorrentes(
                recorrencias = recorrencias.map { it.toModel() },
                ocorrencias = ocorrencias.map { it.toModel() },
                assinaturas = assinaturas.map { it.toModel() },
                recargas = recargas,
            )
        }
        return combine(cadastros, movimentos) { base, dados ->
            montarCentral(base, dados)
        }.onStart {
            runCatching { materializarRecorrencias() }
            runCatching { materializarRecargasVencidas() }
        }
    }

    override fun observeDetalheRecorrencia(publicId: String): Flow<DetalheRecorrenciaCompleto?> = combine(
        recorrenciaDao.observePorPublicId(publicId),
        ocorrenciaDao.observePorRecorrencia(publicId),
        contaDao.observeNaoExcluidas(),
        instrumentoDao.observeNaoExcluidos(),
        categoriaDao.observeAtivas(),
    ) { recEntity, ocorrenciasEntity, contas, instrumentos, categorias ->
        val recorrencia = recEntity?.toModel() ?: return@combine null
        val ocorrencias = ocorrenciasEntity.map { it.toModel() }
        val conta = contas.firstOrNull { it.publicId == recorrencia.contaPublicId }?.toModel()
        val instrumento = recorrencia.instrumentoPublicId?.let { id ->
            instrumentos.firstOrNull { it.publicId == id }?.toModel()
        }
        val categoria = recorrencia.categoriaPublicId?.let { id ->
            categorias.firstOrNull { it.publicId == id }?.toModel()
        }
        val hoje = ZonedDateTime.ofInstant(clock.instant(), MaterializarRecorrenciasUseCase.ZONA_SAO_PAULO).toLocalDate()
        DetalheRecorrenciaCompleto(
            recorrencia = recorrencia,
            conta = conta,
            instrumento = instrumento,
            categoria = categoria,
            proximaData = proximaDataManual(recorrencia, ocorrencias, hoje),
            ocorrencias = ocorrencias,
        )
    }

    override fun observeProximasInicio(limite: Int): Flow<List<ProximaRecorrenciaInicio>> =
        observeCentralRecorrencias().combine(categoriaDao.observeAtivas()) { central, categorias ->
            val categoriasPorId = categorias.associate { it.publicId to it.nome }
            val hoje = ZonedDateTime.ofInstant(clock.instant(), MaterializarRecorrenciasUseCase.ZONA_SAO_PAULO).toLocalDate()
            val itensPendentes = central.pendentes.map(::pendenteParaInicio)
            val idsPendentes = itensPendentes.map { it.itemId }.toSet()
            val itensFuturos = central.itens.mapNotNull { item ->
                val data = dataInicioElegivel(item, idsPendentes, hoje)
                data?.let { itemParaInicio(item, it, categoriasPorId) }
            }
            (itensPendentes + itensFuturos)
                .sortedWith(compareBy<ProximaRecorrenciaInicio> { it.dataPrevista }.thenByDescending { it.ehLembrete })
                .take(limite)
        }

    private fun dataInicioElegivel(item: ItemCentralRecorrencia, idsPendentes: Set<String>, hoje: LocalDate): LocalDate? =
        item.proximaData?.takeIf { data ->
            item.ativa && item.id !in idsPendentes && !data.isBefore(hoje)
        }

    private fun pendenteParaInicio(pendente: OcorrenciaPendenteUi): ProximaRecorrenciaInicio {
        val local = pendente.instrumentoApelido?.let { "${pendente.contaApelido} · $it" } ?: pendente.contaApelido
        return ProximaRecorrenciaInicio(
            itemId = "rec-${pendente.recorrenciaPublicId}",
            recorrenciaPublicId = pendente.recorrenciaPublicId,
            titulo = pendente.descricao,
            subtitulo = local,
            valorCentavos = pendente.valorPrevistoCentavos,
            tipo = pendente.tipo,
            ehBeneficio = false,
            ehLembrete = true,
            dataPrevista = pendente.dataPrevista,
            categoriaNome = pendente.categoriaNome,
        )
    }

    private fun itemParaInicio(
        item: ItemCentralRecorrencia,
        data: LocalDate,
        categoriasPorId: Map<String, String>,
    ): ProximaRecorrenciaInicio = when (item) {
        is ItemCentralRecorrencia.Manual -> manualParaInicio(item, data, categoriasPorId)
        is ItemCentralRecorrencia.RecargaVoucher -> ProximaRecorrenciaInicio(
            itemId = item.id,
            recorrenciaPublicId = null,
            titulo = item.titulo,
            subtitulo = item.conta?.apelido ?: item.instrumento.apelido,
            valorCentavos = item.valorCentavos,
            tipo = TipoLancamento.RECEITA,
            ehBeneficio = true,
            ehLembrete = false,
            dataPrevista = data,
            categoriaNome = null,
        )
        is ItemCentralRecorrencia.AssinaturaConfirmada -> ProximaRecorrenciaInicio(
            itemId = item.id,
            recorrenciaPublicId = null,
            titulo = item.titulo,
            subtitulo = item.instrumento?.apelido ?: item.conta?.apelido ?: "Assinatura",
            valorCentavos = item.valorCentavos,
            tipo = TipoLancamento.DESPESA,
            ehBeneficio = false,
            ehLembrete = false,
            dataPrevista = data,
            categoriaNome = null,
        )
    }

    private fun manualParaInicio(
        item: ItemCentralRecorrencia.Manual,
        data: LocalDate,
        categoriasPorId: Map<String, String>,
    ): ProximaRecorrenciaInicio {
        val conta = item.conta?.apelido.orEmpty()
        val sub = item.instrumento?.let { "$conta · ${it.apelido}" } ?: conta
        return ProximaRecorrenciaInicio(
            itemId = item.id,
            recorrenciaPublicId = item.recorrencia.publicId,
            titulo = item.titulo,
            subtitulo = sub.ifBlank { "Recorrência" },
            valorCentavos = item.valorCentavos,
            tipo = item.tipo,
            ehBeneficio = false,
            ehLembrete = item.recorrencia.modo == ModoRecorrencia.LEMBRETE,
            dataPrevista = data,
            categoriaNome = item.recorrencia.categoriaPublicId?.let(categoriasPorId::get),
        )
    }

    private fun montarCentral(base: Cadastros, dados: DadosRecorrentes): CentralRecorrencias {
        val hoje = ZonedDateTime.ofInstant(clock.instant(), MaterializarRecorrenciasUseCase.ZONA_SAO_PAULO).toLocalDate()
        val pendentes = montarPendentes(base, dados)
        val itensManuais = montarItensManuais(base, dados, hoje)
        val itensVoucher = montarItensVoucher(base, dados, hoje)
        val itensAssinatura = montarItensAssinatura(base, dados)
        val todosItens = (itensManuais + itensVoucher + itensAssinatura)
            .sortedWith(
                compareByDescending<ItemCentralRecorrencia> { it.ativa }
                    .thenBy { it.proximaData ?: LocalDate.MAX }
                    .thenBy { it.titulo },
            )
        val proximoItem = todosItens.firstOrNull { it.ativa && it.proximaData != null }
        val receitasFixas = itensManuais.filter { it.ativa && it.tipo == TipoLancamento.RECEITA }.sumOf { it.valorCentavos }
        val despesasFixas = itensManuais.filter { it.ativa && it.tipo == TipoLancamento.DESPESA }.sumOf { it.valorCentavos } +
            itensAssinatura.sumOf { it.valorCentavos }
        val beneficios = itensVoucher.filter { it.ativa }.sumOf { it.valorCentavos }
        return CentralRecorrencias(
            resumo = ResumoCentralRecorrencias(
                receitasFixasCentavos = receitasFixas,
                despesasFixasCentavos = despesasFixas,
                beneficiosPrevistosCentavos = beneficios,
                ativasCount = todosItens.count { it.ativa },
                proximaData = proximoItem?.proximaData,
                proximaDescricao = proximoItem?.titulo,
            ),
            pendentes = pendentes,
            itens = todosItens,
        )
    }

    private fun montarPendentes(base: Cadastros, dados: DadosRecorrentes): List<OcorrenciaPendenteUi> {
        val recorrenciasPorId = dados.recorrencias.associateBy { it.publicId }
        return dados.ocorrencias
            .filter { it.status == StatusOcorrenciaRecorrencia.PENDENTE }
            .sortedBy { it.dataPrevista }
            .mapNotNull { oc ->
                val rec = recorrenciasPorId[oc.recorrenciaPublicId]?.takeIf { it.ativa } ?: return@mapNotNull null
                OcorrenciaPendenteUi(
                    ocorrenciaPublicId = oc.publicId,
                    recorrenciaPublicId = rec.publicId,
                    descricao = rec.descricao,
                    tipo = rec.tipo,
                    valorPrevistoCentavos = oc.valorPrevistoCentavos,
                    dataPrevista = oc.dataPrevista,
                    regraDia = rec.regraDia,
                    diaReferencia = rec.diaReferencia,
                    contaApelido = base.contasPorId[rec.contaPublicId]?.apelido.orEmpty(),
                    instrumentoApelido = rec.instrumentoPublicId?.let { base.instrumentosPorId[it]?.apelido },
                    categoriaNome = rec.categoriaPublicId?.let { base.categoriasPorId[it]?.nome },
                )
            }
    }

    private fun montarItensManuais(base: Cadastros, dados: DadosRecorrentes, hoje: LocalDate): List<ItemCentralRecorrencia.Manual> {
        val ocorrenciasPorRec = dados.ocorrencias.groupBy { it.recorrenciaPublicId }
        return dados.recorrencias.map { rec ->
            ItemCentralRecorrencia.Manual(
                recorrencia = rec,
                conta = base.contasPorId[rec.contaPublicId],
                instrumento = rec.instrumentoPublicId?.let { base.instrumentosPorId[it] },
                categoria = rec.categoriaPublicId?.let { base.categoriasPorId[it] },
                proximaData = proximaDataManual(rec, ocorrenciasPorRec[rec.publicId].orEmpty(), hoje),
            )
        }
    }

    private fun montarItensVoucher(base: Cadastros, dados: DadosRecorrentes, hoje: LocalDate): List<ItemCentralRecorrencia.RecargaVoucher> {
        val recargasPorInst = dados.recargas.mapNotNull { entity ->
            val beneficio = base.instrumentosPorId[entity.instrumentoPublicId]?.beneficio ?: return@mapNotNull null
            entity.toModel(beneficio)
        }.groupBy { it.instrumentoPublicId }
        return base.instrumentosPorId.values
            .filter { it.tipo == TipoInstrumento.VOUCHER && it.beneficio != null && (it.valorRecargaCentavos ?: 0L) > 0L }
            .mapNotNull { inst ->
                val conta = base.contasPorId[inst.contaPublicId]
                    ?.takeIf { !it.arquivada && it.excluidoEm == null && !inst.arquivado }
                    ?: return@mapNotNull null
                val beneficio = inst.beneficio ?: return@mapNotNull null
                val valor = inst.valorRecargaCentavos ?: return@mapNotNull null
                ItemCentralRecorrencia.RecargaVoucher(
                    instrumento = inst,
                    conta = conta,
                    beneficio = beneficio,
                    valorCentavos = valor,
                    proximaData = proximaDataVoucher(inst, recargasPorInst[inst.publicId].orEmpty(), hoje),
                )
            }
    }

    private fun montarItensAssinatura(base: Cadastros, dados: DadosRecorrentes): List<ItemCentralRecorrencia.AssinaturaConfirmada> =
        dados.assinaturas.map { sub ->
            val inst = sub.instrumentoPublicId?.let { base.instrumentosPorId[it] }
            val conta = inst?.contaPublicId?.let { base.contasPorId[it] }
            ItemCentralRecorrencia.AssinaturaConfirmada(assinatura = sub, conta = conta, instrumento = inst)
        }

    private fun proximaDataManual(recorrencia: Recorrencia, ocorrencias: List<OcorrenciaRecorrencia>, hoje: LocalDate): LocalDate? {
        if (!recorrencia.ativa) {
            return null
        }
        val pendente = ocorrencias
            .filter { it.status == StatusOcorrenciaRecorrencia.PENDENTE }
            .minByOrNull { it.dataPrevista }
        return pendente?.dataPrevista ?: calcularProximaDataFuturaManual(recorrencia, ocorrencias, hoje)
    }

    private fun calcularProximaDataFuturaManual(
        recorrencia: Recorrencia,
        ocorrencias: List<OcorrenciaRecorrencia>,
        hoje: LocalDate,
    ): LocalDate? {
        val mesesConcluidos = ocorrencias
            .filter {
                it.status == StatusOcorrenciaRecorrencia.EFETIVADA ||
                    it.status == StatusOcorrenciaRecorrencia.CONCILIADA ||
                    it.status == StatusOcorrenciaRecorrencia.PULADA
            }
            .map { YearMonth.from(it.competenciaMes) }
            .toSet()
        var mes = YearMonth.from(maxOf(hoje, recorrencia.dataInicio))
        repeat(MAX_MESES_BUSCA) {
            if (mes !in mesesConcluidos) {
                val data = CalculadoraDeDataRecorrencia.dataNoMes(mes, recorrencia.regraDia, recorrencia.diaReferencia)
                val valida = !data.isBefore(recorrencia.dataInicio) &&
                    (recorrencia.dataFim == null || !data.isAfter(recorrencia.dataFim))
                if (valida && (!data.isBefore(hoje) || mes == YearMonth.from(hoje))) {
                    return data
                }
            }
            mes = mes.plusMonths(1)
        }
        return null
    }

    private fun proximaDataVoucher(instrumento: Instrumento, recargas: List<RecargaProgramada>, hoje: LocalDate): LocalDate? {
        val pendente = recargas
            .filter { it.status == StatusRecargaProgramada.PENDENTE && !it.dataPrevista.isBefore(hoje) }
            .minByOrNull { it.dataPrevista }
        if (pendente != null) {
            return pendente.dataPrevista
        }
        val mesesConcluidos = recargas
            .filter { it.status == StatusRecargaProgramada.EFETIVADA || it.status == StatusRecargaProgramada.SUBSTITUIDA }
            .map { YearMonth.from(it.competenciaMes) }
            .toSet()
        var mes = YearMonth.from(hoje)
        repeat(MAX_MESES_BUSCA) {
            if (mes !in mesesConcluidos) {
                val data = ReconciliadorDeRecarga.dataPrevistaNoMes(mes, instrumento.diaRecarga, instrumento.regraDiaRecarga)
                if (!data.isBefore(hoje)) {
                    return data
                }
            }
            mes = mes.plusMonths(1)
        }
        return null
    }

    private data class Cadastros(
        val contasPorId: Map<String, Conta>,
        val instrumentosPorId: Map<String, Instrumento>,
        val categoriasPorId: Map<String, Categoria>,
    )

    private data class DadosRecorrentes(
        val recorrencias: List<Recorrencia>,
        val ocorrencias: List<OcorrenciaRecorrencia>,
        val assinaturas: List<Assinatura>,
        val recargas: List<com.pingo.core.database.entity.RecargaProgramadaVoucherEntity>,
    )

    private companion object {
        const val MAX_MESES_BUSCA = 13
    }
}
