package com.pingo.core.model.emprestimo

import com.pingo.core.model.InstituicaoFinanceira
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

object ParserResumoContratoEmprestimo {
    private val REGEX_VALOR_LIBERADO = Regex(
        """(?:valor\s+liberado|l[ií]quido\s+liberado|cr[eé]dito\s+liberado|valor\s+solicitado)""" +
            """\D{0,20}(?:R\$\s*)?(\d{1,3}(?:\.\d{3})*,\d{2}|\d+,\d{2})""",
        RegexOption.IGNORE_CASE,
    )
    private val REGEX_IOF = Regex(
        """\bIOF\b\D{0,20}(?:R\$\s*)?(\d{1,3}(?:\.\d{3})*,\d{2}|\d+,\d{2})""",
        RegexOption.IGNORE_CASE,
    )
    private val REGEX_TOTAL_FINANCIADO = Regex(
        """(?:total\s+(?:financiado|a\s+pagar|do\s+empr[eé]stimo)|valor\s+total)\D{0,20}(?:R\$\s*)?(\d{1,3}(?:\.\d{3})*,\d{2}|\d+,\d{2})""",
        RegexOption.IGNORE_CASE,
    )
    private val REGEX_PARCELAS_X_VALOR = Regex(
        """(\d{1,3})\s*[xX]\s*(?:de\s*)?(?:R\$\s*)?(\d{1,3}(?:\.\d{3})*,\d{2}|\d+,\d{2})""",
    )
    private val REGEX_TOTAL_PARCELAS = Regex(
        """(?:prazo|parcelas?)\D{0,15}(\d{1,3})\b""",
        RegexOption.IGNORE_CASE,
    )
    private val REGEX_VALOR_PARCELA = Regex(
        """(?:valor\s+da\s+parcela|presta[cç][aã]o)\D{0,20}(?:R\$\s*)?(\d{1,3}(?:\.\d{3})*,\d{2}|\d+,\d{2})""",
        RegexOption.IGNORE_CASE,
    )
    private val REGEX_JUROS = Regex(
        """(?:juros|taxa\s+mensal)\D{0,20}(\d{1,2}[,.]\d{1,4})\s*%""",
        RegexOption.IGNORE_CASE,
    )
    private val REGEX_CET = Regex(
        """\bCET\b\D{0,25}(\d{1,2}[,.]\d{1,4})\s*%""",
        RegexOption.IGNORE_CASE,
    )
    private val REGEX_DATA_CONTRATACAO = Regex(
        """(?:contrata[cç][aã]o|contratado\s+em)\D{0,15}(\d{2}/\d{2}/\d{4})""",
        RegexOption.IGNORE_CASE,
    )
    private val REGEX_DATA_PRIMEIRA = Regex(
        """(?:1[ªa°]?\s*parcela|primeiro\s+vencimento|in[ií]cio)\D{0,20}(\d{2}/\d{2}/\d{4})""",
        RegexOption.IGNORE_CASE,
    )
    private val REGEX_DIA_VENCIMENTO = Regex(
        """(?:vencimento\s+(?:todo\s+)?dia|dia\s+de\s+vencimento)\D{0,10}(\d{1,2})""",
        RegexOption.IGNORE_CASE,
    )
    private val FORMATTER_DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.forLanguageTag("pt-BR"))

    fun analisar(textoBruto: String): ResumoContratoImportado {
        val normalizado = textoBruto.trim()
        val matchParcelas = REGEX_PARCELAS_X_VALOR.find(normalizado)
        val totalParcelas = matchParcelas?.groupValues?.getOrNull(1)?.toIntOrNull()
            ?: REGEX_TOTAL_PARCELAS.find(normalizado)?.groupValues?.getOrNull(1)?.toIntOrNull()
        val valorParcela = matchParcelas?.groupValues?.getOrNull(2)?.let(::parseCentavos)
            ?: REGEX_VALOR_PARCELA.find(normalizado)?.groupValues?.getOrNull(1)?.let(::parseCentavos)
        val dataPrimeira = REGEX_DATA_PRIMEIRA.find(normalizado)?.groupValues?.getOrNull(1)?.let(::parseData)
        val diaVencimento = REGEX_DIA_VENCIMENTO.find(normalizado)?.groupValues?.getOrNull(1)?.toIntOrNull()
            ?.takeIf { it in 1..31 }
            ?: dataPrimeira?.dayOfMonth
        val modalidade = detectarModalidade(normalizado)
        return ResumoContratoImportado(
            instituicao = detectarInstituicao(normalizado),
            modalidade = modalidade,
            valorLiberadoLiquidoCentavos = REGEX_VALOR_LIBERADO.find(normalizado)?.groupValues?.getOrNull(1)?.let(::parseCentavos),
            iofCentavos = REGEX_IOF.find(normalizado)?.groupValues?.getOrNull(1)?.let(::parseCentavos),
            valorTotalFinanciadoCentavos = REGEX_TOTAL_FINANCIADO.find(normalizado)?.groupValues?.getOrNull(1)?.let(::parseCentavos),
            totalParcelas = totalParcelas,
            valorParcelaCentavos = valorParcela,
            jurosMensalPercentual = REGEX_JUROS.find(normalizado)?.groupValues?.getOrNull(1)?.let(::parsePercentual),
            cetMensalPercentual = REGEX_CET.find(normalizado)?.groupValues?.getOrNull(1)?.let(::parsePercentual),
            dataContratacao = REGEX_DATA_CONTRATACAO.find(normalizado)?.groupValues?.getOrNull(1)?.let(::parseData),
            dataPrimeiraParcela = dataPrimeira,
            diaVencimento = diaVencimento,
            descontoEmFolha = modalidade == ModalidadeEmprestimo.CONSIGNADO_CLT ||
                normalizado.contains("folha", ignoreCase = true),
        )
    }

    private fun detectarInstituicao(texto: String): InstituicaoFinanceira? {
        val lower = texto.lowercase(Locale.ROOT)
        return when {
            "nubank" in lower -> InstituicaoFinanceira.NUBANK
            "itaú" in lower || "itau" in lower -> InstituicaoFinanceira.ITAU
            "inter" in lower -> InstituicaoFinanceira.INTER
            "mercado pago" in lower -> InstituicaoFinanceira.MERCADO_PAGO
            "caju" in lower -> InstituicaoFinanceira.CAJU
            else -> null
        }
    }

    private fun detectarModalidade(texto: String): ModalidadeEmprestimo? {
        val lower = texto.lowercase(Locale.ROOT)
        return when {
            "consignado" in lower || "folha" in lower -> ModalidadeEmprestimo.CONSIGNADO_CLT
            "financiamento" in lower -> ModalidadeEmprestimo.FINANCIAMENTO
            "empréstimo" in lower || "emprestimo" in lower -> ModalidadeEmprestimo.EMPRESTIMO_PESSOAL
            else -> null
        }
    }

    private fun parseCentavos(texto: String): Long? {
        val limpo = texto.replace(".", "").replace(",", "")
        return limpo.toLongOrNull()
    }

    private fun parsePercentual(texto: String): Double? = texto.replace(",", ".").toDoubleOrNull()

    private fun parseData(texto: String): LocalDate? = runCatching {
        LocalDate.parse(texto, FORMATTER_DATA)
    }.getOrNull()
}
