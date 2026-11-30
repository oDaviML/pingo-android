package com.pingo.feature.transactions.impl

import com.pingo.core.model.Conta
import com.pingo.core.model.Instrumento
import com.pingo.core.model.TipoConta
import com.pingo.core.model.TipoInstrumento

internal fun opcoesDeContaAtivas(contas: List<Conta>): List<OpcaoDeConta> = contas
    .filter { it.excluidoEm == null && !it.arquivada }
    .map { OpcaoDeConta(it.publicId, it.apelido, it.tipo) }

internal fun formasPagamentoParaConta(conta: Conta?, instrumentosAtivos: List<Instrumento>): List<OpcaoFormaPagamento> {
    if (conta == null) {
        return emptyList()
    }
    val daConta = instrumentosAtivos.filter { it.contaPublicId == conta.publicId }.map { instrumento ->
        OpcaoFormaPagamento(
            instrumentoPublicId = instrumento.publicId,
            rotulo = rotuloCurtoDoInstrumento(instrumento),
            ehCredito = instrumento.tipo == TipoInstrumento.CREDITO,
        )
    }
    return if (conta.tipo == TipoConta.CORRENTE) {
        listOf(OpcaoFormaPagamento(instrumentoPublicId = null, rotulo = "Conta (Pix / boleto)", ehCredito = false)) + daConta
    } else {
        daConta
    }
}

internal fun opcoesDeReceitaPara(contasAtivas: List<Conta>, instrumentosAtivos: List<Instrumento>): List<OpcaoReceita> {
    val contasPorId = contasAtivas.associateBy { it.publicId }
    val correntes = contasAtivas
        .filter { it.tipo == TipoConta.CORRENTE }
        .map { conta ->
            OpcaoReceita(
                publicId = "conta:${conta.publicId}",
                contaPublicId = conta.publicId,
                instrumentoPublicId = null,
                rotulo = "${conta.apelido} · Conta",
            )
        }
    val vouchers = instrumentosAtivos
        .filter { it.tipo == TipoInstrumento.VOUCHER }
        .map { inst ->
            val contaNome = contasPorId[inst.contaPublicId]?.apelido ?: inst.apelido
            val benef = inst.beneficio?.name ?: "Voucher"
            OpcaoReceita(
                publicId = "inst:${inst.publicId}",
                contaPublicId = inst.contaPublicId,
                instrumentoPublicId = inst.publicId,
                rotulo = "$contaNome · $benef",
            )
        }
    return correntes + vouchers
}

internal fun rotuloCurtoDoInstrumento(instrumento: Instrumento): String {
    val digitos = instrumento.ultimosDigitos?.let { " ••••$it" }.orEmpty()
    return "${instrumento.apelido}$digitos"
}
