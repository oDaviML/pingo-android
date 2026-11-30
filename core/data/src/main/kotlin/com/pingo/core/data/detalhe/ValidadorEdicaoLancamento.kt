package com.pingo.core.data.detalhe

import com.pingo.core.model.Categoria
import com.pingo.core.model.Conta
import com.pingo.core.model.Instrumento
import com.pingo.core.model.Lancamento
import com.pingo.core.model.MotivoPendencia
import com.pingo.core.model.OrigemLancamento
import com.pingo.core.model.StatusLancamento
import com.pingo.core.model.TipoCategoria
import com.pingo.core.model.TipoInstrumento
import com.pingo.core.model.TipoLancamento
import com.pingo.core.model.fatura.GeradorDeParcelas
import com.pingo.core.model.fatura.ModoParcelamento

internal data class ValidacaoDaEdicao(
    val edicao: EdicaoDoLancamento,
    val original: Lancamento,
    val conta: Conta?,
    val contaAtiva: Conta?,
    val instrumento: Instrumento?,
    val instrumentoAtivo: Instrumento?,
    val destino: Instrumento?,
    val destinoAtivo: Instrumento?,
    val destinoConta: Conta?,
    val destinoContaAtiva: Conta?,
    val destinoOriginal: String?,
    val categoria: Categoria?,
    val paiGrupo: Lancamento? = null,
)

internal object ValidadorEdicaoLancamento {
    private val MOTIVOS_DE_CONTA = setOf(
        MotivoPendencia.CONTA_NAO_ENCONTRADA.name,
        MotivoPendencia.CONTA_AMBIGUA.name,
    )

    fun validar(dados: ValidacaoDaEdicao): Set<CampoDoDetalhe> {
        val doValor = if (dados.edicao.valorCentavos <= 0) setOf(CampoDoDetalhe.VALOR) else emptySet()
        return if (dados.edicao.tipo == TipoLancamento.TRANSFERENCIA) {
            doValor + validarTransferencia(dados)
        } else {
            doValor + validarSimples(dados)
        }
    }

    private fun validarTransferencia(dados: ValidacaoDaEdicao): Set<CampoDoDetalhe> {
        val edicao = dados.edicao
        return if (edicao.contaPublicId != null && edicao.instrumentoPublicId == null) {
            validarTransferenciaConta(dados)
        } else {
            validarTransferenciaInstrumento(dados)
        }
    }

    private fun validarTransferenciaConta(dados: ValidacaoDaEdicao): Set<CampoDoDetalhe> = buildSet {
        val edicao = dados.edicao
        val origem = dados.conta
        val origemOk = origem != null &&
            elegivelConta(requireNotNull(edicao.contaPublicId), dados.original.contaPublicId, dados.contaAtiva)
        if (!origemOk) {
            add(CampoDoDetalhe.CONTA)
        }
        val destId = edicao.destinoPublicId
        val destConta = dados.destinoConta
        val mesma = origem != null && destConta?.publicId == origem.publicId
        val destOk = destId != null &&
            destConta != null &&
            !mesma &&
            elegivelConta(destId, dados.destinoOriginal, dados.destinoContaAtiva)
        if (!destOk) {
            add(CampoDoDetalhe.DESTINO)
        }
    }

    private fun validarTransferenciaInstrumento(dados: ValidacaoDaEdicao): Set<CampoDoDetalhe> = buildSet {
        val edicao = dados.edicao
        val instId = edicao.instrumentoPublicId
        val instOk = instId != null &&
            dados.instrumento != null &&
            elegivelInst(instId, dados.original.instrumentoPublicId, dados.instrumentoAtivo)
        if (!instOk) {
            add(CampoDoDetalhe.INSTRUMENTO)
        }
        val destId = edicao.destinoPublicId
        val destInst = dados.destino
        val mesmaConta = dados.instrumento != null && destInst?.contaPublicId == dados.instrumento.contaPublicId
        val destOk = destId != null &&
            destInst != null &&
            !mesmaConta &&
            elegivelInst(destId, dados.destinoOriginal, dados.destinoAtivo)
        if (!destOk) {
            add(CampoDoDetalhe.DESTINO)
        }
    }

    private fun validarSimples(dados: ValidacaoDaEdicao): Set<CampoDoDetalhe> = buildSet {
        validarInstrumentoSimples(dados)
        validarContaSimples(dados)
        validarCategoria(dados)
        validarParcelamento(dados)
    }

    private fun MutableSet<CampoDoDetalhe>.validarInstrumentoSimples(dados: ValidacaoDaEdicao) {
        val edicao = dados.edicao
        val instId = edicao.instrumentoPublicId
        val inst = dados.instrumento
        val instInvalido = instId != null &&
            (inst == null || !elegivelInst(instId, dados.original.instrumentoPublicId, dados.instrumentoAtivo))
        val divergenciaConta = inst != null && edicao.contaPublicId != null && inst.contaPublicId != edicao.contaPublicId
        val receitaCartao = edicao.tipo == TipoLancamento.RECEITA &&
            inst != null &&
            inst.tipo != TipoInstrumento.VOUCHER &&
            dados.original.estornoDePublicId == null
        if (instInvalido || divergenciaConta || receitaCartao) {
            add(CampoDoDetalhe.INSTRUMENTO)
        }
    }

    private fun MutableSet<CampoDoDetalhe>.validarContaSimples(dados: ValidacaoDaEdicao) {
        val edicao = dados.edicao
        if (edicao.contaPublicId != null) {
            val contaOk = dados.conta != null &&
                elegivelConta(edicao.contaPublicId, dados.original.contaPublicId, dados.contaAtiva)
            if (!contaOk) {
                add(CampoDoDetalhe.CONTA)
            }
        }
        if (edicao.contaPublicId == null && edicao.instrumentoPublicId == null && exigeVinculo(dados.original)) {
            add(if (dados.original.motivoPendencia in MOTIVOS_DE_CONTA) CampoDoDetalhe.CONTA else CampoDoDetalhe.INSTRUMENTO)
        }
    }

    private fun MutableSet<CampoDoDetalhe>.validarCategoria(dados: ValidacaoDaEdicao) {
        val edicao = dados.edicao
        if (edicao.categoriaPublicId != null && dados.categoria == null) {
            add(CampoDoDetalhe.CATEGORIA)
        }
        if (dados.categoria != null && !compativel(dados.categoria, edicao.tipo)) {
            add(CampoDoDetalhe.CATEGORIA)
        }
        if (edicao.aplicarCategoriaATodos && dados.categoria == null) {
            add(CampoDoDetalhe.CATEGORIA)
        }
    }

    private fun MutableSet<CampoDoDetalhe>.validarParcelamento(dados: ValidacaoDaEdicao) {
        val edicao = dados.edicao
        if (edicao.totalParcelas !in GeradorDeParcelas.MIN_PARCELAS..GeradorDeParcelas.MAX_PARCELAS) {
            add(CampoDoDetalhe.PARCELAS)
            return
        }
        val jaParcelado = dados.original.totalParcelas > 1 || dados.original.compraPaiPublicId != null
        val alterouParcelamento = edicao.totalParcelas != dados.original.totalParcelas ||
            edicao.valorCentavos != dados.original.valorCentavos ||
            edicao.instrumentoPublicId != dados.original.instrumentoPublicId ||
            edicao.recalcularParcelas
        if (jaParcelado && alterouParcelamento && dados.paiGrupo == null) {
            add(CampoDoDetalhe.PARCELAS)
            return
        }
        if (edicao.totalParcelas <= 1) {
            return
        }
        val instrumentoCredito = dados.instrumento?.tipo == TipoInstrumento.CREDITO
        if (edicao.tipo != TipoLancamento.DESPESA || !instrumentoCredito) {
            add(CampoDoDetalhe.PARCELAS)
        } else if (
            edicao.modoParcelamento == ModoParcelamento.VALOR_TOTAL &&
            edicao.valorCentavos in 1 until edicao.totalParcelas
        ) {
            add(CampoDoDetalhe.VALOR)
        }
    }

    private fun elegivelInst(escolhido: String, original: String?, ativo: Instrumento?): Boolean = ativo != null || escolhido == original

    private fun elegivelConta(escolhido: String, original: String?, ativa: Conta?): Boolean = ativa != null || escolhido == original

    private fun exigeVinculo(original: Lancamento): Boolean =
        original.origem == OrigemLancamento.MANUAL || original.status == StatusLancamento.CONFIRMADO

    private fun compativel(categoria: Categoria, tipo: TipoLancamento): Boolean = when (tipo) {
        TipoLancamento.DESPESA -> categoria.tipo == TipoCategoria.DESPESA
        TipoLancamento.RECEITA -> categoria.tipo == TipoCategoria.RECEITA
        TipoLancamento.TRANSFERENCIA, TipoLancamento.AJUSTE -> true
    }
}
