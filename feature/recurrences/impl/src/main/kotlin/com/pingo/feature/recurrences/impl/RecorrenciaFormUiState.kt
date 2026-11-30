package com.pingo.feature.recurrences.impl

import androidx.compose.runtime.Immutable
import com.pingo.core.data.recorrencia.CampoDeRecorrencia
import com.pingo.core.model.Categoria
import com.pingo.core.model.Conta
import com.pingo.core.model.Instrumento
import com.pingo.core.model.TipoCategoria
import com.pingo.core.model.TipoConta
import com.pingo.core.model.TipoInstrumento
import com.pingo.core.model.TipoLancamento
import com.pingo.core.model.recorrencia.ModoRecorrencia
import com.pingo.core.model.recorrencia.RegraDiaRecorrencia
import java.time.LocalDate

@Immutable
data class OpcaoFormaPagamentoRecorrencia(val instrumentoPublicId: String?, val rotulo: String)

@Immutable
data class OpcaoDestinoReceitaRecorrencia(
    val chave: String,
    val contaPublicId: String,
    val instrumentoPublicId: String?,
    val rotulo: String,
)

@Immutable
data class RecorrenciaFormUiState(
    val editando: Boolean = false,
    val carregando: Boolean = true,
    val descricao: String = "",
    val valorTexto: String = "",
    val tipo: TipoLancamento = TipoLancamento.DESPESA,
    val contas: List<Conta> = emptyList(),
    val instrumentos: List<Instrumento> = emptyList(),
    val categorias: List<Categoria> = emptyList(),
    val contaSelecionadaId: String? = null,
    val instrumentoSelecionadoId: String? = null,
    val categoriaSelecionadaId: String? = null,
    val regraDia: RegraDiaRecorrencia = RegraDiaRecorrencia.DIA_FIXO,
    val diaTexto: String = "5",
    val modo: ModoRecorrencia = ModoRecorrencia.LEMBRETE,
    val ativa: Boolean = true,
    val dataInicio: LocalDate = LocalDate.MIN,
    val hoje: LocalDate = LocalDate.MIN,
    val proximasDatasPreview: List<LocalDate> = emptyList(),
    val erros: Set<CampoDeRecorrencia> = emptySet(),
    val salvando: Boolean = false,
    val salvo: Boolean = false,
) {
    val semContas: Boolean
        get() = !carregando && contas.isEmpty()

    val formasPagamentoDespesa: List<OpcaoFormaPagamentoRecorrencia>
        get() {
            val conta = contas.firstOrNull { it.publicId == contaSelecionadaId } ?: return emptyList()
            val instrumentosDaConta = instrumentos
                .filter { it.contaPublicId == conta.publicId }
                .map { inst ->
                    val sufixo = inst.ultimosDigitos?.let { " ••••$it" }.orEmpty()
                    OpcaoFormaPagamentoRecorrencia(
                        instrumentoPublicId = inst.publicId,
                        rotulo = "${inst.apelido}$sufixo",
                    )
                }
            return if (conta.tipo == TipoConta.CORRENTE) {
                listOf(OpcaoFormaPagamentoRecorrencia(instrumentoPublicId = null, rotulo = "Conta (Pix / boleto)")) + instrumentosDaConta
            } else {
                instrumentosDaConta
            }
        }

    val destinosReceita: List<OpcaoDestinoReceitaRecorrencia>
        get() {
            val contasPorId = contas.associateBy { it.publicId }
            val correntes = contas
                .filter { it.tipo == TipoConta.CORRENTE }
                .map { conta ->
                    OpcaoDestinoReceitaRecorrencia(
                        chave = "conta:${conta.publicId}",
                        contaPublicId = conta.publicId,
                        instrumentoPublicId = null,
                        rotulo = "${conta.apelido} · Conta",
                    )
                }
            val vouchers = instrumentos
                .filter { it.tipo == TipoInstrumento.VOUCHER }
                .map { inst ->
                    val nomeConta = contasPorId[inst.contaPublicId]?.apelido ?: inst.apelido
                    val beneficio = inst.beneficio?.name ?: "Benefício"
                    OpcaoDestinoReceitaRecorrencia(
                        chave = "inst:${inst.publicId}",
                        contaPublicId = inst.contaPublicId,
                        instrumentoPublicId = inst.publicId,
                        rotulo = "$nomeConta · $beneficio",
                    )
                }
            return correntes + vouchers
        }

    val categoriasFiltradas: List<Categoria>
        get() {
            val tipoEsperado = when (tipo) {
                TipoLancamento.RECEITA -> TipoCategoria.RECEITA
                TipoLancamento.DESPESA, TipoLancamento.TRANSFERENCIA, TipoLancamento.AJUSTE -> TipoCategoria.DESPESA
            }
            return categorias.filter { it.tipo == tipoEsperado }
        }
}
