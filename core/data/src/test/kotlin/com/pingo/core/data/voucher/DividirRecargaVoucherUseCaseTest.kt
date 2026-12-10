package com.pingo.core.data.voucher

import com.pingo.core.data.categoria.FakeCategoriaDao
import com.pingo.core.data.impl.FakeInstrumentoDao
import com.pingo.core.data.impl.FakeTransacaoLocal
import com.pingo.core.data.reconciliacao.ReconciliadorFinanceiro
import com.pingo.core.data.recorrencia.LancamentoDaoEmMemoria
import com.pingo.core.database.entity.InstrumentoEntity
import com.pingo.core.database.entity.LancamentoEntity
import com.pingo.core.datastore.SyncStatus
import com.pingo.core.datastore.UserPreferencesDataSource
import com.pingo.core.model.BeneficioVoucher
import com.pingo.core.model.InstituicaoFinanceira
import com.pingo.core.model.Lancamento
import com.pingo.core.model.MotivoPendencia
import com.pingo.core.model.OrigemLancamento
import com.pingo.core.model.StatusLancamento
import com.pingo.core.model.TipoInstrumento
import com.pingo.core.model.TipoLancamento
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

class DividirRecargaVoucherUseCaseTest {
    private val agora = Instant.parse("2026-11-15T12:00:00Z")
    private val clock = Clock.fixed(agora, ZoneOffset.UTC)

    @Test
    fun `divide recarga pendente do caju de 900 em 500 VA e 400 VT e salva padrao`() = runTest {
        val lancamentoDao = LancamentoDaoEmMemoria()
        val instrumentoDao = FakeInstrumentoDao()
        val categoriaDao = FakeCategoriaDao()
        val reconciliador = FakeReconciliador()
        val prefs = FakePreferences()

        instrumentoDao.upsert(voucherEntity("va-1", BeneficioVoucher.VA, "Caju VA"))
        instrumentoDao.upsert(voucherEntity("vt-1", BeneficioVoucher.VT, "Caju VT"))
        lancamentoDao.upsert(recargaPendente("rec-caju", 90_000L))

        val useCase = DividirRecargaVoucherUseCase(
            transacaoLocal = FakeTransacaoLocal(),
            lancamentoDao = lancamentoDao,
            instrumentoDao = instrumentoDao,
            categoriaDao = categoriaDao,
            reconciliador = reconciliador,
            preferences = prefs,
            clock = clock,
        )

        val resultado = useCase(
            totalCentavos = 90_000L,
            parcelas = listOf(
                ParcelaRateioVoucher("va-1", 50_000L),
                ParcelaRateioVoucher("vt-1", 40_000L),
            ),
            lancamentoOrigemPublicId = "rec-caju",
            salvarComoPadrao = true,
        )

        assertTrue(resultado is ResultadoRateioVoucher.Aplicado)
        val aplicados = (resultado as ResultadoRateioVoucher.Aplicado).lancamentos
        assertEquals(2, aplicados.size)
        assertEquals(50_000L, aplicados[0].valorCentavos)
        assertEquals("va-1", aplicados[0].instrumentoPublicId)
        assertEquals(StatusLancamento.CONFIRMADO, aplicados[0].status)
        assertNull(aplicados[0].motivoPendencia)
        assertEquals(40_000L, aplicados[1].valorCentavos)
        assertEquals("vt-1", aplicados[1].instrumentoPublicId)
        assertEquals(mapOf("va-1" to 50_000L, "vt-1" to 40_000L), prefs.cajuRateioPadrao.first())
        assertEquals(2, reconciliador.alteracoes.size)
    }

    @Test
    fun `soma divergente retorna SomaInvalida sem gravar nada`() = runTest {
        val useCase = DividirRecargaVoucherUseCase(
            transacaoLocal = FakeTransacaoLocal(),
            lancamentoDao = LancamentoDaoEmMemoria(),
            instrumentoDao = FakeInstrumentoDao(),
            categoriaDao = FakeCategoriaDao(),
            reconciliador = FakeReconciliador(),
            preferences = FakePreferences(),
            clock = clock,
        )
        val resultado = useCase(
            totalCentavos = 90_000L,
            parcelas = listOf(
                ParcelaRateioVoucher("va-1", 50_000L),
                ParcelaRateioVoucher("vt-1", 30_000L),
            ),
        )
        assertEquals(ResultadoRateioVoucher.SomaInvalida, resultado)
    }

    private fun voucherEntity(id: String, beneficio: BeneficioVoucher, apelido: String): InstrumentoEntity = InstrumentoEntity(
        publicId = id,
        contaPublicId = "conta-caju",
        tipo = TipoInstrumento.VOUCHER,
        apelido = apelido,
        ultimosDigitos = null,
        arquivado = false,
        fechamentoDia = null,
        vencimentoDia = null,
        beneficio = beneficio,
        saldoCentavos = 0L,
        diaRecarga = 1,
        valorRecargaCentavos = null,
        limiteCreditoCentavos = null,
        criadoEm = agora,
        atualizadoEm = agora,
        excluidoEm = null,
    )

    private fun recargaPendente(id: String, valorCentavos: Long): LancamentoEntity = LancamentoEntity(
        publicId = id,
        contaPublicId = "conta-caju",
        instrumentoPublicId = null,
        categoriaPublicId = null,
        faturaPublicId = null,
        assinaturaPublicId = null,
        compraPaiPublicId = null,
        estornoDePublicId = null,
        transferenciaId = null,
        valorCentavos = valorCentavos,
        dataHora = agora,
        tipo = TipoLancamento.RECEITA,
        tipoSemTransferencia = null,
        estabelecimento = "Recarga Caju",
        estabelecimentoNormalizado = "RECARGA CAJU",
        beneficio = null,
        saldoObservadoCentavos = valorCentavos,
        status = StatusLancamento.PENDENTE,
        origem = OrigemLancamento.NOTIFICACAO,
        instituicaoOrigem = InstituicaoFinanceira.CAJU,
        confianca = 0.9,
        motivoPendencia = MotivoPendencia.BENEFICIO_AMBIGUO.name,
        hashDuplicata = null,
        observacao = null,
        parcelaNumero = 1,
        totalParcelas = 1,
        valorTotalCompraCentavos = null,
        criadoEm = agora,
        atualizadoEm = agora,
        excluidoEm = null,
        textoBruto = null,
    )

    private class FakeReconciliador : ReconciliadorFinanceiro {
        val alteracoes = mutableListOf<Pair<Lancamento?, Lancamento?>>()

        override suspend fun aoAlterarLancamentos(pares: List<Pair<Lancamento?, Lancamento?>>) {
            alteracoes += pares
        }
    }

    @Suppress("TooManyFunctions")
    private class FakePreferences : UserPreferencesDataSource {
        private val rateio = MutableStateFlow<Map<String, Long>>(emptyMap())

        override val syncStatus: Flow<SyncStatus> = MutableStateFlow(SyncStatus.IDLE)
        override val cajuRateioPadrao: Flow<Map<String, Long>> = rateio

        override suspend fun setCajuRateioPadrao(rateio: Map<String, Long>) {
            this.rateio.value = rateio
        }

        override suspend fun setSyncStatus(status: SyncStatus) = Unit

        override suspend fun pullCursor(): String? = null

        override suspend fun setPullCursor(cursor: String?) = Unit

        override suspend fun pushCursor(): Instant? = null

        override suspend fun setPushCursor(instant: Instant) = Unit

        override suspend fun lastSyncAt(): Instant? = null

        override suspend fun setLastSyncAt(instant: Instant) = Unit

        override suspend fun deviceId(): String = "dev-1"

        override suspend fun activatedDeviceId(): String? = null

        override suspend fun setActivatedDeviceId(deviceId: String) = Unit

        override suspend fun consentVersion(): String? = null

        override suspend fun consentAt(): Instant? = null

        override suspend fun setConsent(version: String, instant: Instant) = Unit

        override suspend fun contasConfiguradas(): Boolean = true

        override suspend fun setContasConfiguradas(configuradas: Boolean) = Unit

        override suspend fun contasOnboardingPendentes(): List<String> = emptyList()

        override suspend fun setContasOnboardingPendentes(publicIds: List<String>) = Unit

        override suspend fun clear() = Unit
    }
}
