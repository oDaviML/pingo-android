package com.pingo.core.data

import com.pingo.core.model.InstituicaoFinanceira
import com.pingo.core.model.emprestimo.Emprestimo
import com.pingo.core.model.emprestimo.ModalidadeEmprestimo
import com.pingo.core.model.emprestimo.ParcelaEmprestimo
import com.pingo.core.model.emprestimo.ResumoEmprestimo
import com.pingo.core.model.emprestimo.StatusConferenciaFolha
import com.pingo.core.model.emprestimo.StatusParcelaEmprestimo
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

data class DadosCadastroEmprestimo(
    val instituicao: InstituicaoFinanceira,
    val instituicaoNomeLivre: String? = null,
    val apelido: String,
    val modalidade: ModalidadeEmprestimo,
    val contaPublicId: String? = null,
    val valorLiberadoLiquidoCentavos: Long,
    val iofCentavos: Long = 0L,
    val valorTotalFinanciadoCentavos: Long,
    val totalParcelas: Int,
    val valorParcelaCentavos: Long,
    val jurosMensalPercentual: Double,
    val cetMensalPercentual: Double,
    val dataContratacao: LocalDate,
    val dataPrimeiraParcela: LocalDate,
    val diaVencimento: Int,
    val descontoEmFolha: Boolean,
    val observacao: String? = null,
    val registrarDepositoCredito: Boolean = false,
)

data class DadosAntecipacaoCartao(
    val raizPublicId: String,
    val quantidadeUltimas: Int,
    val valorPagoComDescontoCentavos: Long,
    val faturaAbertaDestinoPublicId: String,
)

interface EmprestimoRepository {
    fun observeResumos(): Flow<List<ResumoEmprestimo>>

    fun observeDetalhe(publicId: String): Flow<ResumoEmprestimo?>

    suspend fun cadastrar(dados: DadosCadastroEmprestimo): Emprestimo

    suspend fun atualizar(publicId: String, dados: DadosCadastroEmprestimo)

    suspend fun excluir(publicId: String)

    suspend fun atualizarParcela(
        parcelaPublicId: String,
        status: StatusParcelaEmprestimo,
        statusConferenciaFolha: StatusConferenciaFolha,
        dataPagamento: LocalDate?,
        registrarSaidaEmConta: Boolean = false,
    )

    suspend fun anteciparParcelas(emprestimoPublicId: String, quantidadeUltimas: Int, valorPagoCentavos: Long, dataPagamento: LocalDate)

    suspend fun anteciparParcelasCartao(dados: DadosAntecipacaoCartao)

    suspend fun listarParcelas(emprestimoPublicId: String): List<ParcelaEmprestimo>
}
