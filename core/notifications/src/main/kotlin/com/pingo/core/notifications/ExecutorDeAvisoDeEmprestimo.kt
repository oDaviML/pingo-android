package com.pingo.core.notifications

import android.content.Context
import com.pingo.core.data.EmprestimoRepository
import com.pingo.core.model.emprestimo.StatusConferenciaFolha
import com.pingo.core.model.emprestimo.StatusParcelaEmprestimo
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ExecutorDeAvisoDeEmprestimo @Inject constructor(
    @ApplicationContext private val context: Context,
    private val emprestimoRepository: EmprestimoRepository,
) {
    suspend fun executar(emprestimoPublicId: String?, parcelaPublicId: String?) {
        if (emprestimoPublicId.isNullOrBlank() || parcelaPublicId.isNullOrBlank()) {
            return
        }
        val resumo = emprestimoRepository.observeDetalhe(emprestimoPublicId).first() ?: return
        val parcela = resumo.parcelas.firstOrNull { it.publicId == parcelaPublicId } ?: return
        val elegivel = parcela.status == StatusParcelaEmprestimo.PREVISTA ||
            parcela.status == StatusParcelaEmprestimo.ATRASADA ||
            parcela.statusConferenciaFolha == StatusConferenciaFolha.AGUARDANDO_REEMBOLSO
        if (elegivel) {
            NotificacoesDeEmprestimo.postar(context, resumo.emprestimo, parcela)
        }
    }
}
