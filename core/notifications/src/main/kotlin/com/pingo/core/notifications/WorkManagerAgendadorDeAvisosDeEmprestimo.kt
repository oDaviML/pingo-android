package com.pingo.core.notifications

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.pingo.core.data.EmprestimoRepository
import com.pingo.core.data.emprestimo.AgendadorDeAvisosDeEmprestimo
import com.pingo.core.model.emprestimo.StatusConferenciaFolha
import com.pingo.core.model.emprestimo.StatusEmprestimo
import com.pingo.core.model.emprestimo.StatusParcelaEmprestimo
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import java.time.Clock
import java.time.Duration
import java.time.LocalDate
import java.time.ZoneId
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Provider
import javax.inject.Singleton

@Singleton
class WorkManagerAgendadorDeAvisosDeEmprestimo @Inject constructor(
    @ApplicationContext private val context: Context,
    private val emprestimoRepository: Provider<EmprestimoRepository>,
    private val clock: Clock,
) : AgendadorDeAvisosDeEmprestimo {
    override suspend fun reconciliarTodos() {
        val workManager = WorkManager.getInstance(context)
        workManager.cancelAllWorkByTag(TAG_GERAL)
        val hoje = LocalDate.now(clock)
        val resumos = emprestimoRepository.get().observeResumos().first().filter { it.emprestimo.status != StatusEmprestimo.QUITADO }
        for (resumo in resumos) {
            val alvo = resumo.parcelas.firstOrNull {
                it.statusConferenciaFolha == StatusConferenciaFolha.AGUARDANDO_REEMBOLSO ||
                    (
                        (it.status == StatusParcelaEmprestimo.PREVISTA || it.status == StatusParcelaEmprestimo.ATRASADA) &&
                            !it.dataVencimento.isAfter(hoje.plusDays(DIAS_ANTECEDENCIA_AGENDA))
                        )
            }
            if (alvo != null) {
                agendarParcela(workManager, resumo.emprestimo.publicId, alvo.publicId, alvo.dataVencimento)
            }
        }
    }

    override suspend fun cancelarParaEmprestimo(emprestimoPublicId: String) {
        WorkManager.getInstance(context).cancelAllWorkByTag(tagEmprestimo(emprestimoPublicId))
    }

    override suspend fun cancelarTodos() {
        WorkManager.getInstance(context).cancelAllWorkByTag(TAG_GERAL)
    }

    private fun agendarParcela(workManager: WorkManager, emprestimoPublicId: String, parcelaPublicId: String, vencimento: LocalDate) {
        val dataAviso = vencimento.minusDays(DIAS_AVISO_ANTES)
        val instanteAviso = dataAviso.atTime(HORA_AVISO, 0).atZone(ZoneId.of("America/Sao_Paulo")).toInstant()
        val atrasoMs = Duration.between(clock.instant(), instanteAviso).toMillis().coerceAtLeast(0L)
        val request = OneTimeWorkRequestBuilder<AvisoDeEmprestimoWorker>()
            .setInitialDelay(atrasoMs, TimeUnit.MILLISECONDS)
            .setInputData(AvisoDeEmprestimoWorker.dadosDeEntrada(emprestimoPublicId, parcelaPublicId))
            .addTag(TAG_GERAL)
            .addTag(tagEmprestimo(emprestimoPublicId))
            .build()
        workManager.enqueueUniqueWork(
            "aviso_emprestimo_$parcelaPublicId",
            ExistingWorkPolicy.REPLACE,
            request,
        )
    }

    private fun tagEmprestimo(emprestimoPublicId: String): String = "emprestimo_$emprestimoPublicId"

    private companion object {
        const val TAG_GERAL = "pingo_avisos_emprestimos"
        const val DIAS_ANTECEDENCIA_AGENDA = 35L
        const val DIAS_AVISO_ANTES = 2L
        const val HORA_AVISO = 9
    }
}
