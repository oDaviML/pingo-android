package com.pingo.sync

import com.pingo.core.model.ClassificacaoFinanceiraLancamento
import com.pingo.core.model.emprestimo.ModalidadeEmprestimo
import com.pingo.core.model.emprestimo.StatusConferenciaFolha
import com.pingo.core.model.emprestimo.StatusEmprestimo
import com.pingo.core.model.emprestimo.StatusParcelaEmprestimo

internal fun ModalidadeEmprestimo.toApiValue(): String = when (this) {
    ModalidadeEmprestimo.CONSIGNADO_CLT -> "ConsignadoClt"
    ModalidadeEmprestimo.EMPRESTIMO_PESSOAL -> "EmprestimoPessoal"
    ModalidadeEmprestimo.FINANCIAMENTO -> "Financiamento"
    ModalidadeEmprestimo.OUTRO -> "Outro"
}

internal fun modalidadeEmprestimoFromApi(value: String): ModalidadeEmprestimo = when (value) {
    "ConsignadoClt" -> ModalidadeEmprestimo.CONSIGNADO_CLT
    "EmprestimoPessoal" -> ModalidadeEmprestimo.EMPRESTIMO_PESSOAL
    "Financiamento" -> ModalidadeEmprestimo.FINANCIAMENTO
    else -> ModalidadeEmprestimo.OUTRO
}

internal fun StatusEmprestimo.toApiValue(): String = when (this) {
    StatusEmprestimo.ATIVO -> "Ativo"
    StatusEmprestimo.QUITADO -> "Quitado"
    StatusEmprestimo.ATRASADO -> "Atrasado"
}

internal fun statusEmprestimoFromApi(value: String): StatusEmprestimo = when (value) {
    "Quitado" -> StatusEmprestimo.QUITADO
    "Atrasado" -> StatusEmprestimo.ATRASADO
    else -> StatusEmprestimo.ATIVO
}

internal fun StatusParcelaEmprestimo.toApiValue(): String = when (this) {
    StatusParcelaEmprestimo.PREVISTA -> "Prevista"
    StatusParcelaEmprestimo.PAGA -> "Paga"
    StatusParcelaEmprestimo.ANTECIPADA -> "Antecipada"
    StatusParcelaEmprestimo.ATRASADA -> "Atrasada"
}

internal fun statusParcelaEmprestimoFromApi(value: String): StatusParcelaEmprestimo = when (value) {
    "Paga" -> StatusParcelaEmprestimo.PAGA
    "Antecipada" -> StatusParcelaEmprestimo.ANTECIPADA
    "Atrasada" -> StatusParcelaEmprestimo.ATRASADA
    else -> StatusParcelaEmprestimo.PREVISTA
}

internal fun StatusConferenciaFolha.toApiValue(): String = when (this) {
    StatusConferenciaFolha.NAO_APLICAVEL -> "NaoAplicavel"
    StatusConferenciaFolha.PENDENTE_CONFERENCIA -> "PendenteConferencia"
    StatusConferenciaFolha.DESCONTADA_EM_FOLHA -> "DescontadaEmFolha"
    StatusConferenciaFolha.PAGA_MANUAL_NO_APP -> "PagaManualNoApp"
    StatusConferenciaFolha.AGUARDANDO_REEMBOLSO -> "AguardandoReembolso"
    StatusConferenciaFolha.REEMBOLSADA -> "Reembolsada"
}

internal fun statusConferenciaFolhaFromApi(value: String): StatusConferenciaFolha = when (value) {
    "PendenteConferencia" -> StatusConferenciaFolha.PENDENTE_CONFERENCIA
    "DescontadaEmFolha" -> StatusConferenciaFolha.DESCONTADA_EM_FOLHA
    "PagaManualNoApp" -> StatusConferenciaFolha.PAGA_MANUAL_NO_APP
    "AguardandoReembolso" -> StatusConferenciaFolha.AGUARDANDO_REEMBOLSO
    "Reembolsada" -> StatusConferenciaFolha.REEMBOLSADA
    else -> StatusConferenciaFolha.NAO_APLICAVEL
}

internal fun ClassificacaoFinanceiraLancamento.toApiValue(): String = when (this) {
    ClassificacaoFinanceiraLancamento.CREDITO_EMPRESTIMO -> "CreditoEmprestimo"
    ClassificacaoFinanceiraLancamento.DIVIDA_FINANCEIRA -> "DividaFinanceira"
}

internal fun classificacaoFinanceiraFromApi(value: String): ClassificacaoFinanceiraLancamento? = when (value) {
    "CreditoEmprestimo" -> ClassificacaoFinanceiraLancamento.CREDITO_EMPRESTIMO
    "DividaFinanceira" -> ClassificacaoFinanceiraLancamento.DIVIDA_FINANCEIRA
    else -> null
}
