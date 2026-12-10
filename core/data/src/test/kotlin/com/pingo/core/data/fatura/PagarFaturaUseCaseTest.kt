package com.pingo.core.data.fatura

import com.pingo.core.data.impl.FakeContaDao
import com.pingo.core.data.impl.FakeInstrumentoDao
import com.pingo.core.data.impl.FakeTransacaoLocal
import com.pingo.core.data.recorrencia.LancamentoDaoEmMemoria
import com.pingo.core.database.dao.FaturaDao
import com.pingo.core.database.entity.ContaEntity
import com.pingo.core.database.entity.FaturaEntity
import com.pingo.core.database.entity.InstrumentoEntity
import com.pingo.core.model.InstituicaoFinanceira
import com.pingo.core.model.StatusFatura
import com.pingo.core.model.StatusLancamento
import com.pingo.core.model.TipoConta
import com.pingo.core.model.TipoInstrumento
import com.pingo.core.model.TipoLancamento
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

class PagarFaturaUseCaseTest {
    private val agora = Instant.parse("2026-11-15T14:00:00Z")
    private val clock = Clock.fixed(agora, ZoneOffset.UTC)

    @Test
    fun `pagamento integral marca fatura como paga e debita na propria conta do cartao`() = runTest {
        val faturaDao = FakeFaturaDao()
        val instrumentoDao = FakeInstrumentoDao()
        val contaDao = FakeContaDao()
        val lancamentoDao = LancamentoDaoEmMemoria()
        semearCartaoEFatura(contaDao, instrumentoDao, faturaDao, totalCentavos = 128_000L)

        val useCase = PagarFaturaUseCase(FakeTransacaoLocal(), faturaDao, instrumentoDao, contaDao, lancamentoDao, clock)
        val resultado = useCase("fat-1", valorCentavos = 128_000L, registrarNoExtrato = true)

        assertTrue(resultado is ResultadoPagamentoFatura.Paga)
        val paga = resultado as ResultadoPagamentoFatura.Paga
        assertEquals(StatusFatura.PAGA, paga.fatura.status)
        assertEquals(128_000L, paga.fatura.totalPagoCentavos)
        assertNotNull(paga.pagamentoLancamentoPublicId)

        val lancamento = lancamentoDao.buscar(requireNotNull(paga.pagamentoLancamentoPublicId))
        assertNotNull(lancamento)
        assertEquals("conta-nu", lancamento?.contaPublicId)
        assertNull(lancamento?.instrumentoPublicId)
        assertEquals(TipoLancamento.TRANSFERENCIA, lancamento?.tipo)
        assertEquals(StatusLancamento.CONFIRMADO, lancamento?.status)
        assertEquals(128_000L, lancamento?.valorCentavos)
    }

    @Test
    fun `pagamento sem registrar no extrato quita fatura sem criar lancamento`() = runTest {
        val faturaDao = FakeFaturaDao()
        val instrumentoDao = FakeInstrumentoDao()
        val contaDao = FakeContaDao()
        val lancamentoDao = LancamentoDaoEmMemoria()
        semearCartaoEFatura(contaDao, instrumentoDao, faturaDao, totalCentavos = 50_000L)

        val useCase = PagarFaturaUseCase(FakeTransacaoLocal(), faturaDao, instrumentoDao, contaDao, lancamentoDao, clock)
        val resultado = useCase("fat-1", valorCentavos = 50_000L, registrarNoExtrato = false)

        val paga = resultado as ResultadoPagamentoFatura.Paga
        assertEquals(StatusFatura.PAGA, paga.fatura.status)
        assertNull(paga.pagamentoLancamentoPublicId)
        assertTrue(lancamentoDao.atualizadosDesde(Instant.EPOCH).isEmpty())
    }

    @Test
    fun `valor zero ou negativo retorna ValorInvalido`() = runTest {
        val useCase = PagarFaturaUseCase(
            FakeTransacaoLocal(),
            FakeFaturaDao(),
            FakeInstrumentoDao(),
            FakeContaDao(),
            LancamentoDaoEmMemoria(),
            clock,
        )
        assertEquals(ResultadoPagamentoFatura.ValorInvalido, useCase("fat-1", valorCentavos = 0L))
        assertEquals(ResultadoPagamentoFatura.ValorInvalido, useCase("fat-1", valorCentavos = -100L))
    }

    private suspend fun semearCartaoEFatura(
        contaDao: FakeContaDao,
        instrumentoDao: FakeInstrumentoDao,
        faturaDao: FakeFaturaDao,
        totalCentavos: Long,
    ) {
        contaDao.upsert(contaEntity())
        instrumentoDao.upsert(cartaoEntity())
        faturaDao.upsert(faturaEntity(totalCentavos))
    }

    private fun contaEntity() = ContaEntity(
        publicId = "conta-nu",
        instituicao = InstituicaoFinanceira.NUBANK,
        apelido = "Nubank",
        tipo = TipoConta.CORRENTE,
        arquivada = false,
        criadoEm = agora,
        atualizadoEm = agora,
        excluidoEm = null,
    )

    private fun cartaoEntity() = InstrumentoEntity(
        publicId = "card-nu",
        contaPublicId = "conta-nu",
        tipo = TipoInstrumento.CREDITO,
        apelido = "Roxinho",
        ultimosDigitos = "4321",
        arquivado = false,
        fechamentoDia = 5,
        vencimentoDia = 12,
        beneficio = null,
        saldoCentavos = null,
        diaRecarga = null,
        valorRecargaCentavos = null,
        limiteCreditoCentavos = null,
        criadoEm = agora,
        atualizadoEm = agora,
        excluidoEm = null,
    )

    private fun faturaEntity(totalCentavos: Long) = FaturaEntity(
        publicId = "fat-1",
        instrumentoPublicId = "card-nu",
        competencia = LocalDate.of(2026, 11, 1),
        dataFechamento = LocalDate.of(2026, 11, 5),
        dataVencimento = LocalDate.of(2026, 11, 12),
        totalCentavos = totalCentavos,
        totalPagoCentavos = 0L,
        status = StatusFatura.FECHADA,
        dataPagamento = null,
        pagamentoLancamentoPublicId = null,
        criadoEm = agora,
        atualizadoEm = agora,
        excluidoEm = null,
    )

    private class FakeFaturaDao : FaturaDao {
        private val tabela = MutableStateFlow<List<FaturaEntity>>(emptyList())

        override fun observeAtivas(): Flow<List<FaturaEntity>> = tabela.map { it.filter { f -> f.excluidoEm == null } }

        override suspend fun listarAtivas(): List<FaturaEntity> = tabela.value.filter { it.excluidoEm == null }

        override suspend fun buscar(publicId: String): FaturaEntity? = tabela.value.firstOrNull { it.publicId == publicId }

        override fun observePorInstrumento(instrumentoPublicId: String): Flow<List<FaturaEntity>> =
            tabela.map { list -> list.filter { it.instrumentoPublicId == instrumentoPublicId && it.excluidoEm == null } }

        override suspend fun listarPorInstrumento(instrumentoPublicId: String): List<FaturaEntity> =
            tabela.value.filter { it.instrumentoPublicId == instrumentoPublicId && it.excluidoEm == null }

        override suspend fun buscarPorInstrumentoECompetencia(instrumentoPublicId: String, competencia: LocalDate): FaturaEntity? =
            tabela.value.firstOrNull {
                it.instrumentoPublicId == instrumentoPublicId && it.competencia == competencia && it.excluidoEm == null
            }

        override suspend fun atualizadasDesde(desde: Instant): List<FaturaEntity> = tabela.value.filter { it.atualizadoEm >= desde }

        override suspend fun upsert(fatura: FaturaEntity) {
            upsertAll(listOf(fatura))
        }

        override suspend fun upsertAll(faturas: List<FaturaEntity>) {
            tabela.value = tabela.value.filter { atual -> faturas.none { it.publicId == atual.publicId } } + faturas
        }

        override suspend fun marcarExcluida(publicId: String, quando: Instant) {
            tabela.value = tabela.value.map { if (it.publicId == publicId) it.copy(excluidoEm = quando) else it }
        }

        override suspend fun repointarPagamento(de: String, para: String) = Unit
    }
}
