package com.pingo.core.data.impl

import com.pingo.core.data.DadosAntecipacaoCartao
import com.pingo.core.data.DadosCadastroEmprestimo
import com.pingo.core.data.EmprestimoRepository
import com.pingo.core.data.TransacaoLocal
import com.pingo.core.data.emprestimo.AgendadorDeAvisosDeEmprestimoOpcional
import com.pingo.core.data.mapper.toEntity
import com.pingo.core.data.mapper.toModel
import com.pingo.core.database.dao.EmprestimoDao
import com.pingo.core.database.dao.LancamentoDao
import com.pingo.core.database.dao.ParcelaEmprestimoDao
import com.pingo.core.database.entity.LancamentoEntity
import com.pingo.core.model.ClassificacaoFinanceiraLancamento
import com.pingo.core.model.OrigemLancamento
import com.pingo.core.model.StatusLancamento
import com.pingo.core.model.TipoLancamento
import com.pingo.core.model.emprestimo.CalculadoraDeAntecipacaoEmprestimo
import com.pingo.core.model.emprestimo.Emprestimo
import com.pingo.core.model.emprestimo.GeradorDeParcelasEmprestimo
import com.pingo.core.model.emprestimo.ParcelaEmprestimo
import com.pingo.core.model.emprestimo.ResumoEmprestimo
import com.pingo.core.model.emprestimo.StatusConferenciaFolha
import com.pingo.core.model.emprestimo.StatusEmprestimo
import com.pingo.core.model.emprestimo.StatusParcelaEmprestimo
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Suppress("LongParameterList")
@Singleton
class EmprestimoRepositoryImpl @Inject constructor(
    private val emprestimoDao: EmprestimoDao,
    private val parcelaEmprestimoDao: ParcelaEmprestimoDao,
    private val lancamentoDao: LancamentoDao,
    private val reconciliadorDeFaturas: ReconciliadorDeFaturasLocal,
    private val transacaoLocal: TransacaoLocal,
    private val agendadorDeAvisos: AgendadorDeAvisosDeEmprestimoOpcional,
    private val clock: Clock,
) : EmprestimoRepository {
    override fun observeResumos(): Flow<List<ResumoEmprestimo>> = combine(
        emprestimoDao.observeNaoExcluidos(),
        parcelaEmprestimoDao.observeNaoExcluidas(),
    ) { emprestimos, parcelas ->
        val porEmprestimo = parcelas.groupBy { it.emprestimoPublicId }
        emprestimos.map { entity ->
            val model = entity.toModel()
            val listaParcelas = (porEmprestimo[entity.publicId] ?: emptyList()).map { it.toModel() }
            GeradorDeParcelasEmprestimo.resumir(model, listaParcelas)
        }
    }

    override fun observeDetalhe(publicId: String): Flow<ResumoEmprestimo?> = combine(
        emprestimoDao.observePorPublicId(publicId),
        parcelaEmprestimoDao.observePorEmprestimo(publicId),
    ) { emprestimo, parcelas ->
        emprestimo?.let { entity ->
            GeradorDeParcelasEmprestimo.resumir(entity.toModel(), parcelas.map { it.toModel() })
        }
    }

    override suspend fun cadastrar(dados: DadosCadastroEmprestimo): Emprestimo {
        val agora = clock.instant()
        val emprestimo = criarModeloEmprestimo(UUID.randomUUID().toString(), dados, agora, agora)
        val parcelas = GeradorDeParcelasEmprestimo.gerar(emprestimo, agora)
        transacaoLocal.executar {
            emprestimoDao.upsert(emprestimo.toEntity())
            parcelaEmprestimoDao.upsertAll(parcelas.map { it.toEntity() })
            if (dados.registrarDepositoCredito && dados.contaPublicId != null) {
                lancamentoDao.upsert(criarLancamentoCredito(emprestimo, dados.contaPublicId, agora))
            }
        }
        agendadorDeAvisos.reconciliarTodos()
        return emprestimo
    }

    override suspend fun atualizar(publicId: String, dados: DadosCadastroEmprestimo) {
        val existente = emprestimoDao.buscar(publicId) ?: return
        val agora = clock.instant()
        val atualizado = criarModeloEmprestimo(
            publicId = publicId,
            dados = dados,
            criadoEm = existente.criadoEm,
            atualizadoEm = agora,
        ).copy(status = existente.status)
        emprestimoDao.upsert(atualizado.toEntity())
        agendadorDeAvisos.reconciliarTodos()
    }

    override suspend fun excluir(publicId: String) {
        val agora = clock.instant()
        transacaoLocal.executar {
            val parcelas = parcelaEmprestimoDao.listarPorEmprestimo(publicId)
            parcelas.forEach { parcela -> parcelaEmprestimoDao.marcarExcluida(parcela.publicId, agora) }
            emprestimoDao.marcarExcluido(publicId, agora)
        }
        agendadorDeAvisos.cancelarParaEmprestimo(publicId)
    }

    override suspend fun atualizarParcela(
        parcelaPublicId: String,
        status: StatusParcelaEmprestimo,
        statusConferenciaFolha: StatusConferenciaFolha,
        dataPagamento: LocalDate?,
        registrarSaidaEmConta: Boolean,
    ) {
        val parcela = parcelaEmprestimoDao.buscar(parcelaPublicId) ?: return
        val emprestimo = emprestimoDao.buscar(parcela.emprestimoPublicId) ?: return
        val agora = clock.instant()
        transacaoLocal.executar {
            val lancamentoId = if (registrarSaidaEmConta && parcela.lancamentoPublicId == null && emprestimo.contaPublicId != null) {
                val lancamento = criarLancamentoPagamentoParcela(emprestimo.toModel(), parcela.toModel(), agora)
                lancamentoDao.upsert(lancamento)
                lancamento.publicId
            } else {
                parcela.lancamentoPublicId
            }
            val valorPago = if (status == StatusParcelaEmprestimo.PAGA) {
                parcela.valorPagoCentavos ?: parcela.valorNominalCentavos
            } else {
                parcela.valorPagoCentavos
            }
            parcelaEmprestimoDao.upsert(
                parcela.copy(
                    status = status,
                    statusConferenciaFolha = statusConferenciaFolha,
                    dataPagamento = dataPagamento,
                    valorPagoCentavos = valorPago,
                    lancamentoPublicId = lancamentoId,
                    atualizadoEm = agora,
                ),
            )
            atualizarStatusEmprestimo(emprestimo.publicId, agora)
        }
        agendadorDeAvisos.reconciliarTodos()
    }

    override suspend fun anteciparParcelas(
        emprestimoPublicId: String,
        quantidadeUltimas: Int,
        valorPagoCentavos: Long,
        dataPagamento: LocalDate,
    ) {
        val emprestimo = emprestimoDao.buscar(emprestimoPublicId) ?: return
        val agora = clock.instant()
        transacaoLocal.executar {
            val parcelas = parcelaEmprestimoDao.listarPorEmprestimo(emprestimoPublicId).map { it.toModel() }
            val atualizadas = CalculadoraDeAntecipacaoEmprestimo.aplicarAntecipacao(
                parcelas = parcelas,
                quantidadeUltimas = quantidadeUltimas,
                valorPagoCentavos = valorPagoCentavos,
                dataPagamento = dataPagamento,
                descontoEmFolha = emprestimo.descontoEmFolha,
                agora = agora,
            )
            if (atualizadas.isNotEmpty()) {
                parcelaEmprestimoDao.upsertAll(atualizadas.map { it.toEntity() })
                atualizarStatusEmprestimo(emprestimoPublicId, agora)
            }
        }
        agendadorDeAvisos.reconciliarTodos()
    }

    override suspend fun anteciparParcelasCartao(dados: DadosAntecipacaoCartao) {
        val agora = clock.instant()
        transacaoLocal.executar {
            val parcelas = lancamentoDao.listarParcelasDaCompra(dados.raizPublicId)
                .filter { it.excluidoEm == null && it.faturaPublicId != null }
                .sortedBy { it.parcelaNumero }
            val selecionadas = parcelas.takeLast(dados.quantidadeUltimas.coerceAtMost(parcelas.size))
            if (selecionadas.isEmpty()) {
                return@executar
            }
            val faturasAfetadas = selecionadas.mapNotNull { it.faturaPublicId }.toMutableSet()
            faturasAfetadas.add(dados.faturaAbertaDestinoPublicId)
            val totalOriginal = selecionadas.sumOf { it.valorCentavos }
            val economia = (totalOriginal - dados.valorPagoComDescontoCentavos).coerceAtLeast(0L)
            selecionadas.forEach { parcela -> lancamentoDao.upsert(parcela.copy(excluidoEm = agora, atualizadoEm = agora)) }
            lancamentoDao.upsert(
                criarLancamentoAntecipacaoCartao(
                    referencia = selecionadas.first(),
                    quantidade = selecionadas.size,
                    economiaCentavos = economia,
                    dados = dados,
                    agora = agora,
                ),
            )
            reconciliadorDeFaturas.recalcularTotais(faturasAfetadas)
        }
    }

    override suspend fun listarParcelas(emprestimoPublicId: String): List<ParcelaEmprestimo> =
        parcelaEmprestimoDao.listarPorEmprestimo(emprestimoPublicId).map { it.toModel() }

    private suspend fun atualizarStatusEmprestimo(emprestimoPublicId: String, agora: Instant) {
        val emprestimo = emprestimoDao.buscar(emprestimoPublicId) ?: return
        val parcelas = parcelaEmprestimoDao.listarPorEmprestimo(emprestimoPublicId)
        val temAbertas = parcelas.any {
            it.status == StatusParcelaEmprestimo.PREVISTA || it.status == StatusParcelaEmprestimo.ATRASADA
        }
        val novoStatus = if (!temAbertas && parcelas.isNotEmpty()) StatusEmprestimo.QUITADO else StatusEmprestimo.ATIVO
        if (emprestimo.status != novoStatus) {
            emprestimoDao.upsert(emprestimo.copy(status = novoStatus, atualizadoEm = agora))
        }
    }

    private fun criarModeloEmprestimo(
        publicId: String,
        dados: DadosCadastroEmprestimo,
        criadoEm: Instant,
        atualizadoEm: Instant,
    ): Emprestimo = Emprestimo(
        publicId = publicId,
        instituicao = dados.instituicao,
        instituicaoNomeLivre = dados.instituicaoNomeLivre?.takeIf { it.isNotBlank() },
        apelido = dados.apelido.trim(),
        modalidade = dados.modalidade,
        contaPublicId = dados.contaPublicId,
        valorLiberadoLiquidoCentavos = dados.valorLiberadoLiquidoCentavos,
        iofCentavos = dados.iofCentavos,
        valorTotalFinanciadoCentavos = dados.valorTotalFinanciadoCentavos,
        totalParcelas = dados.totalParcelas,
        valorParcelaCentavos = dados.valorParcelaCentavos,
        jurosMensalPercentual = dados.jurosMensalPercentual,
        cetMensalPercentual = dados.cetMensalPercentual,
        dataContratacao = dados.dataContratacao,
        dataPrimeiraParcela = dados.dataPrimeiraParcela,
        diaVencimento = dados.diaVencimento,
        descontoEmFolha = dados.descontoEmFolha,
        status = StatusEmprestimo.ATIVO,
        observacao = dados.observacao?.takeIf { it.isNotBlank() },
        criadoEm = criadoEm,
        atualizadoEm = atualizadoEm,
    )

    private fun criarLancamentoCredito(emprestimo: Emprestimo, contaPublicId: String, agora: Instant): LancamentoEntity = LancamentoEntity(
        publicId = UUID.randomUUID().toString(),
        contaPublicId = contaPublicId,
        instrumentoPublicId = null,
        categoriaPublicId = null,
        faturaPublicId = null,
        assinaturaPublicId = null,
        compraPaiPublicId = null,
        estornoDePublicId = null,
        transferenciaId = null,
        valorCentavos = emprestimo.valorLiberadoLiquidoCentavos,
        dataHora = emprestimo.dataContratacao.atStartOfDay(ZoneId.of("America/Sao_Paulo")).toInstant(),
        tipo = TipoLancamento.RECEITA,
        estabelecimento = "Crédito ${emprestimo.apelido}",
        status = StatusLancamento.CONFIRMADO,
        origem = OrigemLancamento.MANUAL,
        instituicaoOrigem = emprestimo.instituicao,
        confianca = 1.0,
        motivoPendencia = null,
        hashDuplicata = null,
        observacao = "Depósito de empréstimo (não contabilizado como salário)",
        parcelaNumero = 1,
        totalParcelas = 1,
        valorTotalCompraCentavos = null,
        criadoEm = agora,
        atualizadoEm = agora,
        excluidoEm = null,
        textoBruto = null,
        emprestimoPublicId = emprestimo.publicId,
        classificacaoFinanceira = ClassificacaoFinanceiraLancamento.CREDITO_EMPRESTIMO,
    )

    private fun criarLancamentoPagamentoParcela(emprestimo: Emprestimo, parcela: ParcelaEmprestimo, agora: Instant): LancamentoEntity =
        LancamentoEntity(
            publicId = UUID.randomUUID().toString(),
            contaPublicId = emprestimo.contaPublicId,
            instrumentoPublicId = null,
            categoriaPublicId = null,
            faturaPublicId = null,
            assinaturaPublicId = null,
            compraPaiPublicId = null,
            estornoDePublicId = null,
            transferenciaId = null,
            valorCentavos = parcela.valorNominalCentavos,
            dataHora = agora,
            tipo = TipoLancamento.DESPESA,
            estabelecimento = "${emprestimo.apelido} (${parcela.numeroParcela}/${emprestimo.totalParcelas})",
            status = StatusLancamento.CONFIRMADO,
            origem = OrigemLancamento.MANUAL,
            instituicaoOrigem = emprestimo.instituicao,
            confianca = 1.0,
            motivoPendencia = null,
            hashDuplicata = null,
            observacao = "Pagamento de parcela de empréstimo",
            parcelaNumero = 1,
            totalParcelas = 1,
            valorTotalCompraCentavos = null,
            criadoEm = agora,
            atualizadoEm = agora,
            excluidoEm = null,
            textoBruto = null,
            emprestimoPublicId = emprestimo.publicId,
            classificacaoFinanceira = ClassificacaoFinanceiraLancamento.DIVIDA_FINANCEIRA,
        )

    private fun criarLancamentoAntecipacaoCartao(
        referencia: LancamentoEntity,
        quantidade: Int,
        economiaCentavos: Long,
        dados: DadosAntecipacaoCartao,
        agora: Instant,
    ): LancamentoEntity {
        val reaisEconomia = "${economiaCentavos / 100},${(economiaCentavos % 100).toString().padStart(2, '0')}"
        return LancamentoEntity(
            publicId = UUID.randomUUID().toString(),
            contaPublicId = referencia.contaPublicId,
            instrumentoPublicId = referencia.instrumentoPublicId,
            categoriaPublicId = referencia.categoriaPublicId,
            faturaPublicId = dados.faturaAbertaDestinoPublicId,
            assinaturaPublicId = null,
            compraPaiPublicId = null,
            estornoDePublicId = null,
            transferenciaId = null,
            valorCentavos = dados.valorPagoComDescontoCentavos,
            dataHora = agora,
            tipo = TipoLancamento.DESPESA,
            estabelecimento = "${referencia.estabelecimento ?: "Parcelamento"} (Antecipação ${quantidade}x)",
            status = StatusLancamento.CONFIRMADO,
            origem = OrigemLancamento.MANUAL,
            instituicaoOrigem = referencia.instituicaoOrigem,
            confianca = 1.0,
            motivoPendencia = null,
            hashDuplicata = null,
            observacao = "Antecipação de $quantidade parcelas com economia de R$ $reaisEconomia",
            parcelaNumero = 1,
            totalParcelas = 1,
            valorTotalCompraCentavos = null,
            criadoEm = agora,
            atualizadoEm = agora,
            excluidoEm = null,
            textoBruto = null,
            classificacaoFinanceira = ClassificacaoFinanceiraLancamento.DIVIDA_FINANCEIRA,
        )
    }
}
