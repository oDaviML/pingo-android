package com.pingo.core.model.emprestimo

import com.pingo.core.model.ClassificacaoFinanceiraLancamento
import com.pingo.core.model.Fatura
import com.pingo.core.model.InstituicaoFinanceira
import com.pingo.core.model.Lancamento
import com.pingo.core.model.OrigemLancamento
import com.pingo.core.model.StatusFatura
import com.pingo.core.model.StatusLancamento
import com.pingo.core.model.TipoLancamento
import com.pingo.core.model.recorrencia.ModoRecorrencia
import com.pingo.core.model.recorrencia.Recorrencia
import com.pingo.core.model.recorrencia.RegraDiaRecorrencia
import com.pingo.core.model.relatorio.AgregadorDeRelatorioMensal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth

class EmprestimoCalculadorasTest {
    private val agora: Instant = Instant.parse("2026-10-01T12:00:00Z")

    @Test
    fun `gerador cria parcelas respeitando carencia e dia de vencimento`() {
        val emprestimo = novoEmprestimo(totalParcelas = 4, diaVencimento = 31)
        val parcelas = GeradorDeParcelasEmprestimo.gerar(emprestimo, agora)

        assertEquals(4, parcelas.size)
        assertEquals(LocalDate.of(2026, 12, 31), parcelas[0].dataVencimento)
        assertEquals(LocalDate.of(2027, 1, 31), parcelas[1].dataVencimento)
        assertEquals(LocalDate.of(2027, 2, 28), parcelas[2].dataVencimento)
        assertEquals(LocalDate.of(2027, 3, 31), parcelas[3].dataVencimento)
        assertTrue(parcelas.all { it.statusConferenciaFolha == StatusConferenciaFolha.PENDENTE_CONFERENCIA })
    }

    @Test
    fun `antecipacao reversa liquida ultimas parcelas com desconto exato`() {
        val emprestimo = novoEmprestimo(totalParcelas = 4, diaVencimento = 10)
        val parcelas = GeradorDeParcelasEmprestimo.gerar(emprestimo, agora)
        val antecipadas = CalculadoraDeAntecipacaoEmprestimo.aplicarAntecipacao(
            parcelas = parcelas,
            quantidadeUltimas = 2,
            valorPagoCentavos = 70_000L,
            dataPagamento = LocalDate.of(2026, 10, 15),
            descontoEmFolha = true,
            agora = agora,
        )

        assertEquals(listOf(3, 4), antecipadas.map { it.numeroParcela })
        assertEquals(70_000L, antecipadas.sumOf { it.valorPagoCentavos ?: 0L })
        assertEquals(30_000L, antecipadas.sumOf { it.descontoObtidoCentavos ?: 0L })
        assertTrue(antecipadas.all { it.status == StatusParcelaEmprestimo.ANTECIPADA })
        assertTrue(antecipadas.all { it.statusConferenciaFolha == StatusConferenciaFolha.AGUARDANDO_REEMBOLSO })
    }

    @Test
    fun `parser extrai campos de resumo de contrato consignado`() {
        val texto = """
            Resumo do Contrato Itaú Consignado CLT
            Valor liberado líquido: R$ 10.000,00
            IOF: R$ 180,00
            Total financiado: R$ 12.600,00
            24x de R$ 525,00
            Taxa mensal: 1,79%
            CET: 1,98% a.m.
            Contratação: 15/09/2026
            1ª parcela: 10/12/2026
            Vencimento todo dia 10
        """.trimIndent()

        val resultado = ParserResumoContratoEmprestimo.analisar(texto)

        assertEquals(InstituicaoFinanceira.ITAU, resultado.instituicao)
        assertEquals(ModalidadeEmprestimo.CONSIGNADO_CLT, resultado.modalidade)
        assertEquals(1_000_000L, resultado.valorLiberadoLiquidoCentavos)
        assertEquals(18_000L, resultado.iofCentavos)
        assertEquals(1_260_000L, resultado.valorTotalFinanciadoCentavos)
        assertEquals(24, resultado.totalParcelas)
        assertEquals(52_500L, resultado.valorParcelaCentavos)
        assertEquals(1.79, resultado.jurosMensalPercentual ?: 0.0, 0.001)
        assertEquals(1.98, resultado.cetMensalPercentual ?: 0.0, 0.001)
        assertEquals(LocalDate.of(2026, 9, 15), resultado.dataContratacao)
        assertEquals(LocalDate.of(2026, 12, 10), resultado.dataPrimeiraParcela)
        assertEquals(10, resultado.diaVencimento)
        assertEquals(true, resultado.descontoEmFolha)
    }

    @Test
    fun `credito de emprestimo nao distorce receita mensal no agregador`() {
        val credito = Lancamento(
            publicId = "l1",
            valorCentavos = 1_000_000L,
            dataHora = Instant.parse("2026-10-05T12:00:00Z"),
            tipo = TipoLancamento.RECEITA,
            status = StatusLancamento.CONFIRMADO,
            origem = OrigemLancamento.MANUAL,
            confianca = 1.0,
            criadoEm = agora,
            atualizadoEm = agora,
            emprestimoPublicId = "emp-1",
            classificacaoFinanceira = ClassificacaoFinanceiraLancamento.CREDITO_EMPRESTIMO,
        )
        val salario = credito.copy(
            publicId = "l2",
            valorCentavos = 500_000L,
            emprestimoPublicId = null,
            classificacaoFinanceira = null,
        )

        val relatorio = AgregadorDeRelatorioMensal.agregar(YearMonth.of(2026, 10), listOf(credito, salario))

        assertEquals(500_000L, relatorio.totalReceitasCentavos)
    }

    @Test
    fun `projecao identifica mes negativo e marcos de alivio`() {
        val emprestimo = novoEmprestimo(totalParcelas = 2, diaVencimento = 10, descontoEmFolha = false)
        val parcelas = GeradorDeParcelasEmprestimo.gerar(emprestimo, agora)
        val resumo = GeradorDeParcelasEmprestimo.resumir(emprestimo, parcelas)
        val salario = novaRecorrenciaSalario()
        val faturaDez = novaFaturaDezembro()

        val projecao = CalculadoraDeProjecaoFluxoCaixa.projetar(
            mesInicial = YearMonth.of(2026, 12),
            horizonteMeses = 4,
            recorrencias = listOf(salario),
            faturas = listOf(faturaDez),
            assinaturas = emptyList(),
            resumosEmprestimos = listOf(resumo),
            lancamentos = emptyList(),
            salarioLiquidoJaDescontaConsignado = false,
        )

        assertEquals(YearMonth.of(2026, 12), projecao.primeiroMesDeficit)
        assertTrue(projecao.meses[0].emDeficit)
        assertEquals(-30_000L, projecao.meses[0].saldoProjetadoCentavos)
        assertNotNull(projecao.marcosAlivio.firstOrNull())
        assertEquals(YearMonth.of(2027, 2), projecao.marcosAlivio.first().mes)
        assertEquals(50_000L, projecao.marcosAlivio.first().valorLiberadoMensalCentavos)
    }

    private fun novaRecorrenciaSalario(): Recorrencia = Recorrencia(
        publicId = "rec-1",
        descricao = "Salário",
        descricaoNormalizada = "salario",
        tipo = TipoLancamento.RECEITA,
        valorPrevistoCentavos = 100_000L,
        contaPublicId = "conta-1",
        regraDia = RegraDiaRecorrencia.DIA_FIXO,
        diaReferencia = 5,
        modo = ModoRecorrencia.AUTOMATICA,
        ativa = true,
        dataInicio = LocalDate.of(2026, 10, 1),
        criadoEm = agora,
        atualizadoEm = agora,
    )

    private fun novaFaturaDezembro(): Fatura = Fatura(
        publicId = "fat-1",
        instrumentoPublicId = "inst-1",
        competencia = LocalDate.of(2026, 12, 1),
        dataFechamento = LocalDate.of(2026, 11, 25),
        dataVencimento = LocalDate.of(2026, 12, 10),
        totalCentavos = 80_000L,
        totalPagoCentavos = 0L,
        status = StatusFatura.ABERTA,
        criadoEm = agora,
        atualizadoEm = agora,
    )

    @Test
    fun `simulador detecta alongamento sem ganho real`() {
        val troca = SimuladorEmprestimo.simularTrocaOuPortabilidade(
            parcelasRestantesAtuais = 6,
            valorParcelaAtualCentavos = 50_000L,
            novasParcelas = 12,
            novoValorParcelaCentavos = 35_000L,
        )
        assertTrue(troca.alongouPrazo)
        assertEquals(120_000L, troca.diferencaTotalCentavos)

        val antecipacao = SimuladorEmprestimo.simularAntecipacao(
            valorNominalParcelasCentavos = 100_000L,
            valorQuitacaoCentavos = 70_000L,
            mesesMediosRestantes = 12.0,
            cetContratoMensalPercentual = 2.0,
        )
        assertTrue(antecipacao.valeAPena)
        assertFalse(antecipacao.motivo.isBlank())
    }

    private fun novoEmprestimo(totalParcelas: Int, diaVencimento: Int, descontoEmFolha: Boolean = true): Emprestimo = Emprestimo(
        publicId = "emp-1",
        instituicao = InstituicaoFinanceira.ITAU,
        apelido = "Consignado",
        modalidade = ModalidadeEmprestimo.CONSIGNADO_CLT,
        valorLiberadoLiquidoCentavos = 100_000L,
        valorTotalFinanciadoCentavos = totalParcelas * 50_000L,
        totalParcelas = totalParcelas,
        valorParcelaCentavos = 50_000L,
        jurosMensalPercentual = 1.8,
        cetMensalPercentual = 2.0,
        dataContratacao = LocalDate.of(2026, 9, 15),
        dataPrimeiraParcela = LocalDate.of(2026, 12, diaVencimento.coerceAtMost(31)),
        diaVencimento = diaVencimento,
        descontoEmFolha = descontoEmFolha,
        criadoEm = agora,
        atualizadoEm = agora,
    )
}
