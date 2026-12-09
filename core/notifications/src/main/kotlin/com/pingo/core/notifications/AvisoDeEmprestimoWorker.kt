package com.pingo.core.notifications

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

@HiltWorker
class AvisoDeEmprestimoWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val executor: ExecutorDeAvisoDeEmprestimo,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        executor.executar(
            emprestimoPublicId = inputData.getString(CHAVE_EMPRESTIMO_PUBLIC_ID),
            parcelaPublicId = inputData.getString(CHAVE_PARCELA_PUBLIC_ID),
        )
        return Result.success()
    }

    companion object {
        const val CHAVE_EMPRESTIMO_PUBLIC_ID = "emprestimoPublicId"
        const val CHAVE_PARCELA_PUBLIC_ID = "parcelaPublicId"

        fun dadosDeEntrada(emprestimoPublicId: String, parcelaPublicId: String): Data = Data.Builder()
            .putString(CHAVE_EMPRESTIMO_PUBLIC_ID, emprestimoPublicId)
            .putString(CHAVE_PARCELA_PUBLIC_ID, parcelaPublicId)
            .build()
    }
}
