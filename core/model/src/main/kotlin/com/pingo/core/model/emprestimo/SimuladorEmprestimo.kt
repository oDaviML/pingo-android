package com.pingo.core.model.emprestimo

import kotlin.math.pow
import kotlin.math.roundToInt

object SimuladorEmprestimo {
    private const val TOLERANCIA_BISSECAO = 1e-6
    private const val MAX_ITERACOES_BISSECAO = 60

    fun simularAntecipacao(
        valorNominalParcelasCentavos: Long,
        valorQuitacaoCentavos: Long,
        mesesMediosRestantes: Double,
        cetContratoMensalPercentual: Double,
        rendimentoAlternativoMensalPercentual: Double = 0.85,
    ): ResultadoSimulacaoAntecipacao {
        if (valorNominalParcelasCentavos <= 0L || valorQuitacaoCentavos <= 0L || mesesMediosRestantes <= 0.0) {
            return ResultadoSimulacaoAntecipacao(
                descontoCentavos = 0L,
                percentualDesconto = 0.0,
                taxaImplicitaMensalPercentual = 0.0,
                cetContratoPercentual = cetContratoMensalPercentual,
                valeAPena = false,
                motivo = "Informe valores e prazo positivos para simular.",
            )
        }
        val desconto = (valorNominalParcelasCentavos - valorQuitacaoCentavos).coerceAtLeast(0L)
        val percentualDesconto = (desconto.toDouble() / valorNominalParcelasCentavos.toDouble()) * 100.0
        val taxaImplicita = calcularTaxaImplicitaMensal(
            valorNominalParcelasCentavos,
            valorQuitacaoCentavos,
            mesesMediosRestantes,
        )
        val valeAPena = taxaImplicita > rendimentoAlternativoMensalPercentual && desconto > 0L
        val motivo = when {
            desconto <= 0L -> "Sem desconto sobre o valor nominal; prefira manter o dinheiro rendendo."
            valeAPena ->
                "Desconto equivale a ${formatarPercentual(taxaImplicita)} a.m., acima do rendimento de referência."
            else ->
                "Taxa implícita (${formatarPercentual(taxaImplicita)} a.m.) abaixo do rendimento de referência."
        }
        return ResultadoSimulacaoAntecipacao(
            descontoCentavos = desconto,
            percentualDesconto = percentualDesconto,
            taxaImplicitaMensalPercentual = taxaImplicita,
            cetContratoPercentual = cetContratoMensalPercentual,
            valeAPena = valeAPena,
            motivo = motivo,
        )
    }

    fun simularTrocaOuPortabilidade(
        parcelasRestantesAtuais: Int,
        valorParcelaAtualCentavos: Long,
        novasParcelas: Int,
        novoValorParcelaCentavos: Long,
    ): ResultadoSimulacaoTroca {
        val saldoAtual = parcelasRestantesAtuais.coerceAtLeast(0) * valorParcelaAtualCentavos.coerceAtLeast(0L)
        val custoNovo = novasParcelas.coerceAtLeast(0) * novoValorParcelaCentavos.coerceAtLeast(0L)
        val diferencaTotal = custoNovo - saldoAtual
        val diferencaMensal = novoValorParcelaCentavos - valorParcelaAtualCentavos
        val alongou = novasParcelas > parcelasRestantesAtuais
        val recomendacao = when {
            diferencaTotal < 0L -> "Economia total de R$ ${formatarReais(-diferencaTotal)} em relação ao saldo atual."
            alongou && diferencaTotal > 0L ->
                "Atenção: alonga o prazo e aumenta o custo total em R$ ${formatarReais(diferencaTotal)}."
            diferencaTotal == 0L -> "Custo total equivalente ao contrato atual."
            else -> "Custo total sobe R$ ${formatarReais(diferencaTotal)}; avalie se o alívio mensal compensa."
        }
        return ResultadoSimulacaoTroca(
            saldoAtualNominalCentavos = saldoAtual,
            custoNovoTotalCentavos = custoNovo,
            diferencaTotalCentavos = diferencaTotal,
            diferencaParcelaMensalCentavos = diferencaMensal,
            alongouPrazo = alongou,
            recomendacao = recomendacao,
        )
    }

    private fun calcularTaxaImplicitaMensal(nominal: Long, pago: Long, meses: Double): Double {
        if (pago >= nominal) {
            return 0.0
        }
        var baixo = 0.0
        var alto = 1.0
        repeat(MAX_ITERACOES_BISSECAO) {
            val meio = (baixo + alto) / 2.0
            val vpl = nominal.toDouble() / (1.0 + meio).pow(meses)
            if (vpl > pago.toDouble()) {
                baixo = meio
            } else {
                alto = meio
            }
            if (alto - baixo < TOLERANCIA_BISSECAO) {
                return ((baixo + alto) / 2.0) * 100.0
            }
        }
        return ((baixo + alto) / 2.0) * 100.0
    }

    private fun formatarPercentual(valor: Double): String = "${(valor * 100.0).roundToInt() / 100.0}%"

    private fun formatarReais(centavos: Long): String {
        val reais = centavos / 100
        val resto = kotlin.math.abs(centavos % 100)
        return "$reais,${resto.toString().padStart(2, '0')}"
    }
}
