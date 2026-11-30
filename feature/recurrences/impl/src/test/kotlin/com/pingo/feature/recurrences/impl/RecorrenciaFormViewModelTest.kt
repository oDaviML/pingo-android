package com.pingo.feature.recurrences.impl

import androidx.lifecycle.SavedStateHandle
import com.pingo.core.data.TransacaoLocal
import com.pingo.core.data.recorrencia.CampoDeRecorrencia
import com.pingo.core.data.recorrencia.SalvarRecorrenciaUseCase
import com.pingo.core.model.BeneficioVoucher
import com.pingo.core.model.Conta
import com.pingo.core.model.InstituicaoFinanceira
import com.pingo.core.model.Instrumento
import com.pingo.core.model.TipoConta
import com.pingo.core.model.TipoInstrumento
import com.pingo.core.model.TipoLancamento
import com.pingo.core.model.recorrencia.ModoRecorrencia
import com.pingo.core.model.recorrencia.Recorrencia
import com.pingo.core.model.recorrencia.RegraDiaRecorrencia
import com.pingo.core.testing.TestDispatcherRule
import com.pingo.feature.recurrences.api.RecurrencesRoute
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
class RecorrenciaFormViewModelTest {
    @get:Rule
    val dispatcherRule = TestDispatcherRule()

    private val agora = Instant.parse("2026-11-10T12:00:00Z")
    private val clock = Clock.fixed(agora, ZoneOffset.UTC)

    private val contaNubank = Conta(
        publicId = "conta-nubank",
        instituicao = InstituicaoFinanceira.NUBANK,
        apelido = "Nubank",
        tipo = TipoConta.CORRENTE,
        criadoEm = agora,
        atualizadoEm = agora,
    )
    private val contaBenef = Conta(
        publicId = "conta-benef",
        instituicao = InstituicaoFinanceira.CAJU,
        apelido = "Caju",
        tipo = TipoConta.BENEFICIO,
        criadoEm = agora,
        atualizadoEm = agora,
    )
    private val instCredito = Instrumento(
        publicId = "inst-cred",
        contaPublicId = contaNubank.publicId,
        tipo = TipoInstrumento.CREDITO,
        apelido = "Roxinho",
        ultimosDigitos = "1234",
        fechamentoDia = 20,
        vencimentoDia = 27,
        criadoEm = agora,
        atualizadoEm = agora,
    )
    private val instDebito = Instrumento(
        publicId = "inst-deb",
        contaPublicId = contaNubank.publicId,
        tipo = TipoInstrumento.DEBITO,
        apelido = "Débito",
        criadoEm = agora,
        atualizadoEm = agora,
    )
    private val instVoucher = Instrumento(
        publicId = "inst-vr",
        contaPublicId = contaBenef.publicId,
        tipo = TipoInstrumento.VOUCHER,
        apelido = "VR",
        beneficio = BeneficioVoucher.VR,
        criadoEm = agora,
        atualizadoEm = agora,
    )

    private fun criarVm(
        recorrenciaId: String? = null,
        recRepo: FakeRecorrenciaRepo = FakeRecorrenciaRepo(),
    ): Pair<RecorrenciaFormViewModel, FakeRecorrenciaRepo> {
        val contaRepo = FakeContaRepo(listOf(contaNubank, contaBenef))
        val instRepo = FakeInstrumentoRepo(listOf(instCredito, instDebito, instVoucher))
        val catRepo = FakeCategoriaRepo()
        val lancRepo = FakeLancamentoRepo()
        val materializar = criarMaterializadorParaTeste(recRepo, lancRepo, clock)
        val salvar = SalvarRecorrenciaUseCase(recRepo, contaRepo, instRepo, materializar, TransacaoLocal.Direta, clock)
        val handle = if (recorrenciaId != null) {
            SavedStateHandle(mapOf(RecurrencesRoute.ARG_RECORRENCIA_ID to recorrenciaId))
        } else {
            SavedStateHandle()
        }
        return RecorrenciaFormViewModel(
            savedStateHandle = handle,
            contaRepository = contaRepo,
            instrumentoRepository = instRepo,
            categoriaRepository = catRepo,
            recorrenciaRepository = recRepo,
            salvarRecorrencia = salvar,
            clock = clock,
        ) to recRepo
    }

    @Test
    fun despesaSalvaEmContaDiretaEFormaPagamentoRespeitaConta() = runTest {
        val (vm, recRepo) = criarVm()
        advanceUntilIdle()

        assertEquals(contaNubank.publicId, vm.uiState.value.contaSelecionadaId)
        assertNull(vm.uiState.value.instrumentoSelecionadoId)
        assertTrue(vm.uiState.value.formasPagamentoDespesa.any { it.instrumentoPublicId == null })
        assertTrue(vm.uiState.value.formasPagamentoDespesa.any { it.instrumentoPublicId == instCredito.publicId })

        vm.onEvent(RecorrenciaFormEvent.AlterarDescricao("Internet Fibra"))
        vm.onEvent(RecorrenciaFormEvent.AlterarValor("120,00"))
        vm.onEvent(RecorrenciaFormEvent.SelecionarRegraDia(RegraDiaRecorrencia.DIA_FIXO))
        vm.onEvent(RecorrenciaFormEvent.AlterarDia("15"))
        vm.onEvent(RecorrenciaFormEvent.SelecionarModo(ModoRecorrencia.LEMBRETE))
        vm.onEvent(RecorrenciaFormEvent.Salvar)
        advanceUntilIdle()

        assertTrue(vm.uiState.value.salvo)
        val salva = recRepo.recorrencias.values.single()
        assertEquals("Internet Fibra", salva.descricao)
        assertEquals(12_000L, salva.valorPrevistoCentavos)
        assertEquals(contaNubank.publicId, salva.contaPublicId)
        assertNull(salva.instrumentoPublicId)
    }

    @Test
    fun receitaExibeApenasContaCorrenteEVoucherSemCartoesDeCreditoOuDebito() = runTest {
        val (vm, _) = criarVm()
        advanceUntilIdle()

        vm.onEvent(RecorrenciaFormEvent.SelecionarTipo(TipoLancamento.RECEITA))
        advanceUntilIdle()
        val destinos = vm.uiState.value.destinosReceita
        assertTrue(destinos.any { it.contaPublicId == contaNubank.publicId && it.instrumentoPublicId == null })
        assertTrue(destinos.any { it.instrumentoPublicId == instVoucher.publicId })
        assertFalse(destinos.any { it.instrumentoPublicId == instCredito.publicId || it.instrumentoPublicId == instDebito.publicId })
    }

    @Test
    fun regraDiaUtilAtualizaPreviewDeDatas() = runTest {
        val (vm, _) = criarVm()
        advanceUntilIdle()

        vm.onEvent(RecorrenciaFormEvent.SelecionarRegraDia(RegraDiaRecorrencia.ULTIMO_DIA_UTIL))
        advanceUntilIdle()
        assertEquals(2, vm.uiState.value.proximasDatasPreview.size)

        vm.onEvent(RecorrenciaFormEvent.SelecionarRegraDia(RegraDiaRecorrencia.DIA_UTIL))
        vm.onEvent(RecorrenciaFormEvent.AlterarDia("4"))
        advanceUntilIdle()
        assertEquals(2, vm.uiState.value.proximasDatasPreview.size)
        assertEquals(LocalDate.of(2026, 12, 4), vm.uiState.value.proximasDatasPreview.first())
    }

    @Test
    fun edicaoCarregaCamposExistentesEValidacaoReportaErros() = runTest {
        val existente = Recorrencia(
            publicId = "rec-edit",
            descricao = "Salário",
            descricaoNormalizada = "SALARIO",
            tipo = TipoLancamento.RECEITA,
            valorPrevistoCentavos = 450_000L,
            contaPublicId = contaNubank.publicId,
            regraDia = RegraDiaRecorrencia.DIA_UTIL,
            diaReferencia = 5,
            modo = ModoRecorrencia.AUTOMATICA,
            ativa = true,
            dataInicio = LocalDate.of(2026, 11, 1),
            criadoEm = agora,
            atualizadoEm = agora,
        )
        val recRepo = FakeRecorrenciaRepo(listOf(existente))
        val (vm, _) = criarVm(recorrenciaId = existente.publicId, recRepo = recRepo)
        advanceUntilIdle()

        assertTrue(vm.uiState.value.editando)
        assertEquals("Salário", vm.uiState.value.descricao)
        assertEquals("4500,00", vm.uiState.value.valorTexto)

        vm.onEvent(RecorrenciaFormEvent.AlterarDescricao(""))
        vm.onEvent(RecorrenciaFormEvent.AlterarValor(""))
        vm.onEvent(RecorrenciaFormEvent.Salvar)
        advanceUntilIdle()

        assertFalse(vm.uiState.value.salvo)
        assertTrue(CampoDeRecorrencia.DESCRICAO in vm.uiState.value.erros)
        assertTrue(CampoDeRecorrencia.VALOR in vm.uiState.value.erros)
    }
}
