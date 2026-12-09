package com.pingo.feature.loans.impl

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LoansViewModelsTest {
    @Test
    fun `simulador viewmodel calcula antecipacao e troca`() {
        val vm = LoanSimulatorViewModel()
        vm.atualizar {
            it.copy(
                nominalAntecipacaoReais = "1000,00",
                valorQuitacaoReais = "700,00",
                mesesMedios = "12",
                parcelasRestantesAtuais = "6",
                parcelaAtualReais = "500,00",
                novasParcelas = "12",
                novaParcelaReais = "350,00",
            )
        }
        vm.simularAntecipacao()
        vm.simularTroca()

        val state = vm.uiState.value
        assertNotNull(state.resultadoAntecipacao)
        assertEquals(30_000L, state.resultadoAntecipacao?.descontoCentavos)
        assertTrue(state.resultadoAntecipacao?.valeAPena == true)
        assertNotNull(state.resultadoTroca)
        assertTrue(state.resultadoTroca?.alongouPrazo == true)
        assertEquals(120_000L, state.resultadoTroca?.diferencaTotalCentavos)
    }
}
