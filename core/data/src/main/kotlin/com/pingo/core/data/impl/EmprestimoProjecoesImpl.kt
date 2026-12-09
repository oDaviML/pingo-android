package com.pingo.core.data.impl

import com.pingo.core.data.EmprestimoRepository
import com.pingo.core.data.mapper.toModel
import com.pingo.core.data.projecao.EmprestimoProjecoes
import com.pingo.core.database.dao.AssinaturaDao
import com.pingo.core.database.dao.FaturaDao
import com.pingo.core.database.dao.LancamentoDao
import com.pingo.core.database.dao.RecorrenciaDao
import com.pingo.core.model.emprestimo.CalculadoraDeProjecaoFluxoCaixa
import com.pingo.core.model.emprestimo.ClassificadorDividaFinanceira
import com.pingo.core.model.emprestimo.ItemChecklistConsignado
import com.pingo.core.model.emprestimo.PainelDividasFinanceiras
import com.pingo.core.model.emprestimo.ProjecaoFluxoCaixa
import com.pingo.core.model.emprestimo.StatusConferenciaFolha
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class EmprestimoProjecoesImpl @Inject constructor(
    private val emprestimoRepository: EmprestimoRepository,
    private val recorrenciaDao: RecorrenciaDao,
    private val faturaDao: FaturaDao,
    private val assinaturaDao: AssinaturaDao,
    private val lancamentoDao: LancamentoDao,
) : EmprestimoProjecoes {
    override fun observeChecklistConsignado(hoje: LocalDate): Flow<List<ItemChecklistConsignado>> =
        emprestimoRepository.observeResumos().map { resumos ->
            val limite = hoje.plusDays(JANELA_DIAS_CHECKLIST)
            resumos
                .filter { it.emprestimo.descontoEmFolha }
                .flatMap { resumo ->
                    resumo.parcelas
                        .filter { parcela ->
                            val pendente = parcela.statusConferenciaFolha == StatusConferenciaFolha.PENDENTE_CONFERENCIA
                            val reembolso = parcela.statusConferenciaFolha == StatusConferenciaFolha.AGUARDANDO_REEMBOLSO
                            reembolso || (pendente && !parcela.dataVencimento.isAfter(limite))
                        }
                        .map { parcela ->
                            ItemChecklistConsignado(
                                emprestimoPublicId = resumo.emprestimo.publicId,
                                apelido = resumo.emprestimo.apelido,
                                parcelaPublicId = parcela.publicId,
                                numeroParcela = parcela.numeroParcela,
                                dataVencimento = parcela.dataVencimento,
                                valorNominalCentavos = parcela.valorNominalCentavos,
                                statusConferenciaFolha = parcela.statusConferenciaFolha,
                            )
                        }
                }
                .sortedBy { it.dataVencimento }
        }

    override fun observePainelDividas(mes: YearMonth): Flow<PainelDividasFinanceiras> = combine(
        lancamentoDao.observeAtivos(),
        emprestimoRepository.observeResumos(),
    ) { lancamentos, resumos ->
        ClassificadorDividaFinanceira.montarPainel(
            mes = mes,
            lancamentos = lancamentos.map { it.toModel() },
            resumosEmprestimo = resumos,
        )
    }

    override fun observeProjecaoFluxoCaixa(
        mesInicial: YearMonth,
        horizonteMeses: Int,
        salarioLiquidoJaDescontaConsignado: Boolean,
        decimoTerceiroCentavos: Long,
        mesDecimoTerceiro: Int,
        gastosVariaveisOverrideCentavos: Long?,
    ): Flow<ProjecaoFluxoCaixa> = combine(
        recorrenciaDao.observeNaoExcluidas(),
        faturaDao.observeAtivas(),
        assinaturaDao.observeAtivas(),
        emprestimoRepository.observeResumos(),
        lancamentoDao.observeAtivos(),
    ) { recorrencias, faturas, assinaturas, resumos, lancamentos ->
        CalculadoraDeProjecaoFluxoCaixa.projetar(
            mesInicial = mesInicial,
            horizonteMeses = horizonteMeses,
            recorrencias = recorrencias.map { it.toModel() },
            faturas = faturas.map { it.toModel() },
            assinaturas = assinaturas.map { it.toModel() },
            resumosEmprestimos = resumos,
            lancamentos = lancamentos.map { it.toModel() },
            salarioLiquidoJaDescontaConsignado = salarioLiquidoJaDescontaConsignado,
            decimoTerceiroCentavos = decimoTerceiroCentavos,
            mesDecimoTerceiro = mesDecimoTerceiro,
            gastosVariaveisOverrideCentavos = gastosVariaveisOverrideCentavos,
        )
    }

    private companion object {
        const val JANELA_DIAS_CHECKLIST = 10L
    }
}
