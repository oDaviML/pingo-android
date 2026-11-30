package com.pingo.feature.recurrences.impl

import androidx.lifecycle.SavedStateHandle
import com.pingo.core.data.TransacaoLocal
import com.pingo.core.data.recorrencia.ConfirmarOcorrenciaRecorrenciaUseCase
import com.pingo.core.data.recorrencia.GerenciarRecorrenciaUseCase
import com.pingo.core.data.recorrencia.PularOcorrenciaRecorrenciaUseCase
import com.pingo.core.model.Conta
import com.pingo.core.model.InstituicaoFinanceira
import com.pingo.core.model.TipoConta
import com.pingo.core.model.TipoLancamento
import com.pingo.core.model.recorrencia.DetalheRecorrenciaCompleto
import com.pingo.core.model.recorrencia.ModoRecorrencia
import com.pingo.core.model.recorrencia.OcorrenciaRecorrencia
import com.pingo.core.model.recorrencia.Recorrencia
import com.pingo.core.model.recorrencia.RegraDiaRecorrencia
import com.pingo.core.model.recorrencia.StatusOcorrenciaRecorrencia
import com.pingo.core.testing.TestDispatcherRule
import com.pingo.feature.recurrences.api.RecurrencesRoute
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
class RecorrenciaDetalheViewModelTest {
    @get:Rule
    val dispatcherRule = TestDispatcherRule()

    private val agora = Instant.parse("2026-11-10T12:00:00Z")
    private val clock = Clock.fixed(agora, ZoneOffset.UTC)

    private val conta = Conta(
        publicId = "conta-1",
        instituicao = InstituicaoFinanceira.NUBANK,
        apelido = "Nubank",
        tipo = TipoConta.CORRENTE,
        criadoEm = agora,
        atualizadoEm = agora,
    )
    private val recorrencia = Recorrencia(
        publicId = "rec-1",
        descricao = "Condomínio",
        descricaoNormalizada = "CONDOMINIO",
        tipo = TipoLancamento.DESPESA,
        valorPrevistoCentavos = 65_000L,
        contaPublicId = conta.publicId,
        regraDia = RegraDiaRecorrencia.DIA_FIXO,
        diaReferencia = 10,
        modo = ModoRecorrencia.LEMBRETE,
        ativa = true,
        dataInicio = LocalDate.of(2026, 11, 1),
        criadoEm = agora,
        atualizadoEm = agora,
    )
    private val ocorrenciaPendente = OcorrenciaRecorrencia(
        publicId = "oc-1",
        recorrenciaPublicId = recorrencia.publicId,
        competenciaMes = LocalDate.of(2026, 11, 1),
        dataPrevista = LocalDate.of(2026, 11, 10),
        valorPrevistoCentavos = 65_000L,
        status = StatusOcorrenciaRecorrencia.PENDENTE,
        criadoEm = agora,
        atualizadoEm = agora,
    )

    @Test
    fun pausaConfirmaOcorrenciaEExcluiRecorrencia() = runTest {
        val recRepo = FakeRecorrenciaRepo(listOf(recorrencia), listOf(ocorrenciaPendente))
        val lancRepo = FakeLancamentoRepo()
        val projection = FakeRecorrenciasProjection(
            detalheInicial = DetalheRecorrenciaCompleto(
                recorrencia = recorrencia,
                conta = conta,
                instrumento = null,
                categoria = null,
                proximaData = LocalDate.of(2026, 12, 10),
                ocorrencias = listOf(ocorrenciaPendente),
            ),
        )
        val materializar = criarMaterializadorParaTeste(recRepo, lancRepo, clock)
        val vm = RecorrenciaDetalheViewModel(
            savedStateHandle = SavedStateHandle(mapOf(RecurrencesRoute.ARG_RECORRENCIA_ID to recorrencia.publicId)),
            recorrenciasProjection = projection,
            gerenciarRecorrencia = GerenciarRecorrenciaUseCase(recRepo, materializar, TransacaoLocal.Direta, clock),
            confirmarOcorrencia = ConfirmarOcorrenciaRecorrenciaUseCase(recRepo, lancRepo, TransacaoLocal.Direta, clock),
            pularOcorrencia = PularOcorrenciaRecorrenciaUseCase(recRepo, TransacaoLocal.Direta, clock),
        )
        advanceUntilIdle()

        assertEquals("Condomínio", vm.uiState.value.detalhe?.recorrencia?.descricao)

        vm.onEvent(RecorrenciaDetalheEvent.AlternarAtiva)
        advanceUntilIdle()
        assertFalse(recRepo.recorrencias[recorrencia.publicId]?.ativa ?: true)

        vm.onEvent(RecorrenciaDetalheEvent.ConfirmarOcorrencia(ocorrenciaPendente.publicId))
        advanceUntilIdle()
        assertEquals(StatusOcorrenciaRecorrencia.EFETIVADA, recRepo.ocorrencias[ocorrenciaPendente.publicId]?.status)

        vm.onEvent(RecorrenciaDetalheEvent.SolicitarExclusao)
        advanceUntilIdle()
        assertTrue(vm.uiState.value.confirmarExclusaoVisivel)

        vm.onEvent(RecorrenciaDetalheEvent.ConfirmarExclusao)
        advanceUntilIdle()
        assertTrue(vm.uiState.value.excluido)
        assertNotNull(recRepo.recorrencias[recorrencia.publicId]?.excluidoEm)
    }
}
