package com.pingo.core.data.impl

import com.pingo.core.analytics.AnalyticsFacade
import com.pingo.core.common.AppDispatchers
import com.pingo.core.data.CadastroSalvo
import com.pingo.core.data.ConfiguracaoCartaoRepository
import com.pingo.core.data.ContaRepository
import com.pingo.core.data.TransacaoLocal
import com.pingo.core.data.reconciliacao.ReconciliadorVoucherCaptura
import com.pingo.core.data.recorrencia.ReconciliadorDeRecorrenciaCaptura
import com.pingo.core.model.Conta
import com.pingo.core.model.ContaEditada
import com.pingo.core.model.NovaConta
import com.pingo.core.model.fatura.VigenciaDeCartao
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import java.time.Clock
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ContextoDeCaptura
@Suppress("LongParameterList")
@Inject
constructor(
    val transacaoLocal: TransacaoLocal,
    val clock: Clock,
    val dispatchers: AppDispatchers,
    val reconciliadorVoucher: ReconciliadorVoucherCaptura,
    val analytics: AnalyticsFacade,
    val configuracaoCartaoRepository: ConfiguracaoCartaoRepository,
    val contaRepository: ContaRepository,
    val reconciliadorRecorrencia: ReconciliadorDeRecorrenciaCaptura,
) {
    val suportaContasDiretas: Boolean
        get() = contaRepository !== SemContasCaptura
    constructor(
        transacaoLocal: TransacaoLocal,
        clock: Clock,
        dispatchers: AppDispatchers,
        reconciliadorVoucher: ReconciliadorVoucherCaptura,
        analytics: AnalyticsFacade,
        configuracaoCartaoRepository: ConfiguracaoCartaoRepository,
    ) : this(
        transacaoLocal = transacaoLocal,
        clock = clock,
        dispatchers = dispatchers,
        reconciliadorVoucher = reconciliadorVoucher,
        analytics = analytics,
        configuracaoCartaoRepository = configuracaoCartaoRepository,
        contaRepository = SemContasCaptura,
        reconciliadorRecorrencia = ReconciliadorDeRecorrenciaCaptura.NoOp,
    )

    constructor(
        transacaoLocal: TransacaoLocal,
        clock: Clock,
        dispatchers: AppDispatchers,
        reconciliadorVoucher: ReconciliadorVoucherCaptura,
        analytics: AnalyticsFacade,
    ) : this(
        transacaoLocal = transacaoLocal,
        clock = clock,
        dispatchers = dispatchers,
        reconciliadorVoucher = reconciliadorVoucher,
        analytics = analytics,
        configuracaoCartaoRepository = SemConfiguracaoCartaoCaptura,
        contaRepository = SemContasCaptura,
        reconciliadorRecorrencia = ReconciliadorDeRecorrenciaCaptura.NoOp,
    )

    constructor(
        transacaoLocal: TransacaoLocal,
        clock: Clock,
        dispatchers: AppDispatchers,
        reconciliadorVoucher: ReconciliadorVoucherCaptura,
    ) : this(
        transacaoLocal = transacaoLocal,
        clock = clock,
        dispatchers = dispatchers,
        reconciliadorVoucher = reconciliadorVoucher,
        analytics = AnalyticsSemOpcao,
        configuracaoCartaoRepository = SemConfiguracaoCartaoCaptura,
        contaRepository = SemContasCaptura,
        reconciliadorRecorrencia = ReconciliadorDeRecorrenciaCaptura.NoOp,
    )

    private object SemContasCaptura : ContaRepository {
        override fun observeContas(): Flow<List<Conta>> = flowOf(emptyList())

        override suspend fun buscar(publicId: String): Conta? = null

        override suspend fun criarComInstrumentos(contas: List<NovaConta>, agora: Instant, publicIds: List<String>): List<CadastroSalvo> =
            emptyList()

        override suspend fun salvarCadastro(edicao: ContaEditada, agora: Instant): CadastroSalvo = throw UnsupportedOperationException()

        override suspend fun salvar(conta: Conta) = Unit

        override suspend fun salvarTodas(contas: List<Conta>) = Unit

        override suspend fun excluir(publicId: String, quando: Instant) = Unit

        override suspend fun arquivar(publicId: String, quando: Instant) = Unit

        override suspend fun reativar(publicId: String, quando: Instant) = Unit
    }

    private object AnalyticsSemOpcao : AnalyticsFacade {
        override fun setAnalyticsEnabled(enabled: Boolean) = Unit

        override fun logEvent(name: String, attributes: Map<String, String>) = Unit

        override fun recordError(throwable: Throwable) = Unit
    }

    private object SemConfiguracaoCartaoCaptura : ConfiguracaoCartaoRepository {
        override fun observePorInstrumento(instrumentoPublicId: String): Flow<List<VigenciaDeCartao>> = emptyFlow()

        override suspend fun listarPorInstrumento(instrumentoPublicId: String): List<VigenciaDeCartao> = emptyList()

        override suspend fun listarAtivas(): List<VigenciaDeCartao> = emptyList()
    }
}
