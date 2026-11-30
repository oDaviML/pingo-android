package com.pingo.feature.recurrences.impl

import com.pingo.core.data.TransacaoLocal
import com.pingo.core.data.recorrencia.ConfirmarOcorrenciaRecorrenciaUseCase
import com.pingo.core.data.recorrencia.PularOcorrenciaRecorrenciaUseCase
import com.pingo.core.model.Assinatura
import com.pingo.core.model.BeneficioVoucher
import com.pingo.core.model.Conta
import com.pingo.core.model.InstituicaoFinanceira
import com.pingo.core.model.Instrumento
import com.pingo.core.model.StatusAssinatura
import com.pingo.core.model.TipoConta
import com.pingo.core.model.TipoInstrumento
import com.pingo.core.model.TipoLancamento
import com.pingo.core.model.recorrencia.CentralRecorrencias
import com.pingo.core.model.recorrencia.ItemCentralRecorrencia
import com.pingo.core.model.recorrencia.ModoRecorrencia
import com.pingo.core.model.recorrencia.OcorrenciaPendenteUi
import com.pingo.core.model.recorrencia.OcorrenciaRecorrencia
import com.pingo.core.model.recorrencia.Recorrencia
import com.pingo.core.model.recorrencia.RegraDiaRecorrencia
import com.pingo.core.model.recorrencia.ResumoCentralRecorrencias
import com.pingo.core.model.recorrencia.StatusOcorrenciaRecorrencia
import com.pingo.core.testing.TestDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
class RecurrencesViewModelTest {
    @get:Rule
    val dispatcherRule = TestDispatcherRule()

    private val agora = Instant.parse("2026-11-10T12:00:00Z")
    private val clock = Clock.fixed(agora, ZoneOffset.UTC)

    private val contaCorrente = Conta(
        publicId = "conta-1",
        instituicao = InstituicaoFinanceira.NUBANK,
        apelido = "Nubank",
        tipo = TipoConta.CORRENTE,
        criadoEm = agora,
        atualizadoEm = agora,
    )
    private val voucherInst = Instrumento(
        publicId = "inst-voucher",
        contaPublicId = "conta-benef",
        tipo = TipoInstrumento.VOUCHER,
        apelido = "Flash",
        beneficio = BeneficioVoucher.VA,
        diaRecarga = 5,
        regraDiaRecarga = RegraDiaRecorrencia.DIA_FIXO,
        valorRecargaCentavos = 90_000L,
        criadoEm = agora,
        atualizadoEm = agora,
    )
    private val recSalario = Recorrencia(
        publicId = "rec-sal",
        descricao = "Salário",
        descricaoNormalizada = "SALARIO",
        tipo = TipoLancamento.RECEITA,
        valorPrevistoCentavos = 500_000L,
        contaPublicId = contaCorrente.publicId,
        regraDia = RegraDiaRecorrencia.DIA_UTIL,
        diaReferencia = 5,
        modo = ModoRecorrencia.AUTOMATICA,
        ativa = true,
        dataInicio = LocalDate.of(2026, 11, 1),
        criadoEm = agora,
        atualizadoEm = agora,
    )
    private val recAluguel = Recorrencia(
        publicId = "rec-aluguel",
        descricao = "Aluguel",
        descricaoNormalizada = "ALUGUEL",
        tipo = TipoLancamento.DESPESA,
        valorPrevistoCentavos = 200_000L,
        contaPublicId = contaCorrente.publicId,
        regraDia = RegraDiaRecorrencia.DIA_FIXO,
        diaReferencia = 10,
        modo = ModoRecorrencia.LEMBRETE,
        ativa = true,
        dataInicio = LocalDate.of(2026, 11, 1),
        criadoEm = agora,
        atualizadoEm = agora,
    )
    private val ocAluguel = OcorrenciaRecorrencia(
        publicId = "oc-aluguel-nov",
        recorrenciaPublicId = recAluguel.publicId,
        competenciaMes = LocalDate.of(2026, 11, 1),
        dataPrevista = LocalDate.of(2026, 11, 10),
        valorPrevistoCentavos = 200_000L,
        status = StatusOcorrenciaRecorrencia.PENDENTE,
        criadoEm = agora,
        atualizadoEm = agora,
    )
    private val assinaturaSpotify = Assinatura(
        publicId = "ass-spotify",
        estabelecimento = "Spotify",
        estabelecimentoNormalizado = "SPOTIFY",
        valorReferenciaCentavos = 2_190L,
        ultimaCobranca = LocalDate.of(2026, 10, 20),
        proximaCobrancaEstimada = LocalDate.of(2026, 11, 20),
        status = StatusAssinatura.CONFIRMADA,
        criadoEm = agora,
        atualizadoEm = agora,
    )

    private fun criarProjection(): FakeRecorrenciasProjection = FakeRecorrenciasProjection(
        centralInicial = CentralRecorrencias(
            resumo = ResumoCentralRecorrencias(
                receitasFixasCentavos = 500_000L,
                despesasFixasCentavos = 202_190L,
                beneficiosPrevistosCentavos = 90_000L,
                ativasCount = 4,
                proximaData = LocalDate.of(2026, 11, 10),
                proximaDescricao = "Aluguel",
            ),
            pendentes = listOf(
                OcorrenciaPendenteUi(
                    ocorrenciaPublicId = ocAluguel.publicId,
                    recorrenciaPublicId = recAluguel.publicId,
                    descricao = recAluguel.descricao,
                    tipo = recAluguel.tipo,
                    valorPrevistoCentavos = ocAluguel.valorPrevistoCentavos,
                    dataPrevista = ocAluguel.dataPrevista,
                    regraDia = recAluguel.regraDia,
                    diaReferencia = recAluguel.diaReferencia,
                    contaApelido = contaCorrente.apelido,
                    instrumentoApelido = null,
                    categoriaNome = null,
                ),
            ),
            itens = listOf(
                ItemCentralRecorrencia.Manual(recSalario, contaCorrente, null, null, LocalDate.of(2026, 12, 7)),
                ItemCentralRecorrencia.Manual(recAluguel, contaCorrente, null, null, LocalDate.of(2026, 12, 10)),
                ItemCentralRecorrencia.RecargaVoucher(voucherInst, null, BeneficioVoucher.VA, 90_000L, LocalDate.of(2026, 12, 5)),
                ItemCentralRecorrencia.AssinaturaConfirmada(assinaturaSpotify, contaCorrente, null),
            ),
        ),
    )

    @Test
    fun filtraItensPorCategoriaDaCentral() = runTest {
        val projection = criarProjection()
        val recRepo = FakeRecorrenciaRepo(listOf(recAluguel), listOf(ocAluguel))
        val lancRepo = FakeLancamentoRepo()
        val vm = RecurrencesViewModel(
            recorrenciasProjection = projection,
            confirmarOcorrencia = ConfirmarOcorrenciaRecorrenciaUseCase(recRepo, lancRepo, TransacaoLocal.Direta, clock),
            pularOcorrencia = PularOcorrenciaRecorrenciaUseCase(recRepo, TransacaoLocal.Direta, clock),
        )
        advanceUntilIdle()

        assertEquals(4, vm.uiState.value.itensFiltrados.size)
        assertEquals(1, vm.uiState.value.pendentes.size)

        vm.onEvent(RecurrencesEvent.SelecionarFiltro(FiltroRecorrencia.RECEITAS))
        advanceUntilIdle()
        assertEquals(listOf("rec-rec-sal"), vm.uiState.value.itensFiltrados.map { it.id })

        vm.onEvent(RecurrencesEvent.SelecionarFiltro(FiltroRecorrencia.DESPESAS))
        advanceUntilIdle()
        assertEquals(listOf("rec-rec-aluguel"), vm.uiState.value.itensFiltrados.map { it.id })

        vm.onEvent(RecurrencesEvent.SelecionarFiltro(FiltroRecorrencia.BENEFICIOS))
        advanceUntilIdle()
        assertEquals(listOf("voucher-inst-voucher"), vm.uiState.value.itensFiltrados.map { it.id })

        vm.onEvent(RecurrencesEvent.SelecionarFiltro(FiltroRecorrencia.ASSINATURAS))
        advanceUntilIdle()
        assertEquals(listOf("assinatura-ass-spotify"), vm.uiState.value.itensFiltrados.map { it.id })
    }

    @Test
    fun confirmarEPularOcorrenciasAtualizamRepositorio() = runTest {
        val projection = criarProjection()
        val recRepo = FakeRecorrenciaRepo(listOf(recAluguel), listOf(ocAluguel))
        val lancRepo = FakeLancamentoRepo()
        val vm = RecurrencesViewModel(
            recorrenciasProjection = projection,
            confirmarOcorrencia = ConfirmarOcorrenciaRecorrenciaUseCase(recRepo, lancRepo, TransacaoLocal.Direta, clock),
            pularOcorrencia = PularOcorrenciaRecorrenciaUseCase(recRepo, TransacaoLocal.Direta, clock),
        )
        advanceUntilIdle()

        vm.onEvent(RecurrencesEvent.ConfirmarOcorrencia(ocAluguel.publicId))
        advanceUntilIdle()

        val ocAtualizada = recRepo.ocorrencias[ocAluguel.publicId]
        assertEquals(StatusOcorrenciaRecorrencia.EFETIVADA, ocAtualizada?.status)
        assertNotNull(ocAtualizada?.lancamentoPublicId)
        assertEquals(1, lancRepo.itens.size)

        val ocPular = ocAluguel.copy(publicId = "oc-pular", status = StatusOcorrenciaRecorrencia.PENDENTE)
        recRepo.salvarOcorrencia(ocPular)
        vm.onEvent(RecurrencesEvent.PularOcorrencia(ocPular.publicId))
        advanceUntilIdle()

        assertEquals(StatusOcorrenciaRecorrencia.PULADA, recRepo.ocorrencias[ocPular.publicId]?.status)
    }
}
