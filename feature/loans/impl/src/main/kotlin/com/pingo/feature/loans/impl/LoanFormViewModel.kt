package com.pingo.feature.loans.impl

import androidx.compose.runtime.Immutable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pingo.core.data.ContaRepository
import com.pingo.core.data.DadosCadastroEmprestimo
import com.pingo.core.data.EmprestimoRepository
import com.pingo.core.model.Conta
import com.pingo.core.model.InstituicaoFinanceira
import com.pingo.core.model.emprestimo.ModalidadeEmprestimo
import com.pingo.core.model.emprestimo.ParserResumoContratoEmprestimo
import com.pingo.feature.loans.api.LoansRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

@Immutable
data class LoanFormUiState(
    val edicaoId: String? = null,
    val instituicao: InstituicaoFinanceira = InstituicaoFinanceira.ITAU,
    val apelido: String = "",
    val modalidade: ModalidadeEmprestimo = ModalidadeEmprestimo.CONSIGNADO_CLT,
    val contaPublicId: String? = null,
    val contas: List<Conta> = emptyList(),
    val valorLiberadoReais: String = "",
    val iofReais: String = "0,00",
    val valorTotalFinanciadoReais: String = "",
    val totalParcelas: String = "12",
    val valorParcelaReais: String = "",
    val jurosMensal: String = "1,80",
    val cetMensal: String = "2,00",
    val dataContratacao: String = "",
    val dataPrimeiraParcela: String = "",
    val diaVencimento: String = "10",
    val descontoEmFolha: Boolean = true,
    val registrarDepositoCredito: Boolean = false,
    val observacao: String = "",
    val erro: String? = null,
    val salvo: Boolean = false,
)

@HiltViewModel
class LoanFormViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: EmprestimoRepository,
    private val contaRepository: ContaRepository,
    private val clock: Clock,
) : ViewModel() {
    private val edicaoId: String? = savedStateHandle[LoansRoute.ARG_EMPRESTIMO_ID]
    private val hoje = LocalDate.now(clock)
    private val _uiState = MutableStateFlow(
        LoanFormUiState(
            edicaoId = edicaoId,
            dataContratacao = hoje.toString(),
            dataPrimeiraParcela = hoje.plusMonths(1).toString(),
            diaVencimento = hoje.dayOfMonth.toString(),
        ),
    )
    val uiState: StateFlow<LoanFormUiState> = _uiState.asStateFlow()

    init {
        carregarInicial()
    }

    private fun carregarInicial() {
        viewModelScope.launch {
            val contas = contaRepository.observeContasAtivas().first()
            _uiState.update { it.copy(contas = contas, contaPublicId = it.contaPublicId ?: contas.firstOrNull()?.publicId) }
            edicaoId?.let { id ->
                repository.observeDetalhe(id).first()?.emprestimo?.let { emp ->
                    _uiState.update { atual ->
                        atual.copy(
                            instituicao = emp.instituicao,
                            apelido = emp.apelido,
                            modalidade = emp.modalidade,
                            contaPublicId = emp.contaPublicId,
                            valorLiberadoReais = formatarInput(emp.valorLiberadoLiquidoCentavos),
                            iofReais = formatarInput(emp.iofCentavos),
                            valorTotalFinanciadoReais = formatarInput(emp.valorTotalFinanciadoCentavos),
                            totalParcelas = emp.totalParcelas.toString(),
                            valorParcelaReais = formatarInput(emp.valorParcelaCentavos),
                            jurosMensal = emp.jurosMensalPercentual.toString(),
                            cetMensal = emp.cetMensalPercentual.toString(),
                            dataContratacao = emp.dataContratacao.toString(),
                            dataPrimeiraParcela = emp.dataPrimeiraParcela.toString(),
                            diaVencimento = emp.diaVencimento.toString(),
                            descontoEmFolha = emp.descontoEmFolha,
                            observacao = emp.observacao.orEmpty(),
                        )
                    }
                }
            }
        }
    }

    fun importarTextoContrato(texto: String) {
        val parsed = ParserResumoContratoEmprestimo.analisar(texto)
        _uiState.update { atual ->
            atual.copy(
                instituicao = parsed.instituicao ?: atual.instituicao,
                modalidade = parsed.modalidade ?: atual.modalidade,
                valorLiberadoReais = parsed.valorLiberadoLiquidoCentavos?.let(::formatarInput) ?: atual.valorLiberadoReais,
                iofReais = parsed.iofCentavos?.let(::formatarInput) ?: atual.iofReais,
                valorTotalFinanciadoReais = parsed.valorTotalFinanciadoCentavos?.let(::formatarInput) ?: atual.valorTotalFinanciadoReais,
                totalParcelas = parsed.totalParcelas?.toString() ?: atual.totalParcelas,
                valorParcelaReais = parsed.valorParcelaCentavos?.let(::formatarInput) ?: atual.valorParcelaReais,
                jurosMensal = parsed.jurosMensalPercentual?.toString() ?: atual.jurosMensal,
                cetMensal = parsed.cetMensalPercentual?.toString() ?: atual.cetMensal,
                dataContratacao = parsed.dataContratacao?.toString() ?: atual.dataContratacao,
                dataPrimeiraParcela = parsed.dataPrimeiraParcela?.toString() ?: atual.dataPrimeiraParcela,
                diaVencimento = parsed.diaVencimento?.toString() ?: atual.diaVencimento,
                descontoEmFolha = parsed.descontoEmFolha ?: atual.descontoEmFolha,
                erro = null,
            )
        }
    }

    fun atualizarCampos(transform: (LoanFormUiState) -> LoanFormUiState) {
        _uiState.update { transform(it).copy(erro = null) }
    }

    fun salvar() {
        val estado = _uiState.value
        val dados = validar(estado)
        if (dados == null) {
            _uiState.update { it.copy(erro = "Preencha apelido, valores positivos, parcelas (1-480) e datas válidas (AAAA-MM-DD).") }
            return
        }
        viewModelScope.launch {
            if (estado.edicaoId == null) {
                repository.cadastrar(dados)
            } else {
                repository.atualizar(estado.edicaoId, dados)
            }
            _uiState.update { it.copy(salvo = true) }
        }
    }

    private fun validar(estado: LoanFormUiState): DadosCadastroEmprestimo? {
        val numeros = validarNumeros(estado)
        val dtContratacao = runCatching { LocalDate.parse(estado.dataContratacao) }.getOrNull()
        val dtPrimeira = runCatching { LocalDate.parse(estado.dataPrimeiraParcela) }.getOrNull()
        val valido = numeros != null && estado.apelido.isNotBlank() && dtContratacao != null && dtPrimeira != null
        return if (!valido) {
            null
        } else {
            val n = requireNotNull(numeros)
            DadosCadastroEmprestimo(
                instituicao = estado.instituicao,
                apelido = estado.apelido.trim(),
                modalidade = estado.modalidade,
                contaPublicId = estado.contaPublicId,
                valorLiberadoLiquidoCentavos = n.liberado,
                iofCentavos = n.iof,
                valorTotalFinanciadoCentavos = n.total,
                totalParcelas = n.qtdParcelas,
                valorParcelaCentavos = n.parcela,
                jurosMensalPercentual = estado.jurosMensal.replace(",", ".").toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
                cetMensalPercentual = estado.cetMensal.replace(",", ".").toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
                dataContratacao = requireNotNull(dtContratacao),
                dataPrimeiraParcela = requireNotNull(dtPrimeira),
                diaVencimento = n.dia,
                descontoEmFolha = estado.descontoEmFolha,
                observacao = estado.observacao.takeIf { it.isNotBlank() },
                registrarDepositoCredito = estado.registrarDepositoCredito,
            )
        }
    }

    private fun validarNumeros(estado: LoanFormUiState): NumerosEmprestimo? {
        val liberado = parseCentavos(estado.valorLiberadoReais)
        val total = parseCentavos(estado.valorTotalFinanciadoReais)
        val parcela = parseCentavos(estado.valorParcelaReais)
        val qtd = estado.totalParcelas.toIntOrNull()?.takeIf { it in 1..480 }
        val dia = estado.diaVencimento.toIntOrNull()?.takeIf { it in 1..31 }
        val positivos = liberado != null && liberado > 0L && total != null && total > 0L && parcela != null && parcela > 0L
        return if (!positivos || qtd == null || dia == null) {
            null
        } else {
            NumerosEmprestimo(
                liberado = requireNotNull(liberado),
                iof = (parseCentavos(estado.iofReais) ?: 0L).coerceAtLeast(0L),
                total = requireNotNull(total),
                parcela = requireNotNull(parcela),
                qtdParcelas = qtd,
                dia = dia,
            )
        }
    }

    private data class NumerosEmprestimo(
        val liberado: Long,
        val iof: Long,
        val total: Long,
        val parcela: Long,
        val qtdParcelas: Int,
        val dia: Int,
    )

    private fun parseCentavos(texto: String): Long? {
        val normalizado = texto.trim().replace(".", "").replace(",", ".")
        val valor = normalizado.toDoubleOrNull() ?: return null
        return kotlin.math.round(valor * 100.0).toLong()
    }

    private fun formatarInput(centavos: Long): String = "${centavos / 100},${(centavos % 100).toString().padStart(2, '0')}"
}
