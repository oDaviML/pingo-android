package com.pingo.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.pingo.core.designsystem.component.PingoLargeTopBar
import com.pingo.core.designsystem.component.PingoPlanoTabs
import com.pingo.core.designsystem.theme.PingoSpacing
import com.pingo.core.designsystem.theme.PingoTheme
import com.pingo.feature.loans.impl.LoansListScreen
import com.pingo.feature.recurrences.impl.RecurrencesScreen
import com.pingo.feature.reports.impl.FluxoDeCaixaPlanoScreen
import com.pingo.navigation.PlanSubTab

@Suppress("LongParameterList")
@Composable
fun PlanScreen(
    subTab: PlanSubTab,
    onSelecionarSubTab: (PlanSubTab) -> Unit,
    onNovaRecorrencia: () -> Unit,
    onAbrirDetalheRecorrencia: (String) -> Unit,
    onAbrirConta: (String) -> Unit,
    onNovoEmprestimo: () -> Unit,
    onSimuladorEmprestimo: () -> Unit,
    onAbrirDetalheEmprestimo: (String) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PingoTheme.colors.background),
    ) {
        PingoLargeTopBar(title = "Plano")
        PingoPlanoTabs(
            tabs = PlanSubTab.entries.map { it.rotulo },
            selectedIndex = subTab.ordinal,
            onSelectTab = { idx -> onSelecionarSubTab(PlanSubTab.entries.getOrElse(idx) { PlanSubTab.FLUXO }) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = PingoSpacing.xl, vertical = PingoSpacing.xs)
                .testTag("plano-subtabs"),
        )
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (subTab) {
                PlanSubTab.FLUXO -> FluxoDeCaixaPlanoScreen(
                    onAbrirEmprestimos = { onSelecionarSubTab(PlanSubTab.EMPRESTIMOS) },
                )
                PlanSubTab.RECORRENCIAS -> RecurrencesScreen(
                    onVoltar = {},
                    onNovaRecorrencia = onNovaRecorrencia,
                    onAbrirDetalhe = onAbrirDetalheRecorrencia,
                    onAbrirConta = onAbrirConta,
                    mostrarTopBar = false,
                )
                PlanSubTab.EMPRESTIMOS -> LoansListScreen(
                    onVoltar = {},
                    onNovo = onNovoEmprestimo,
                    onSimulador = onSimuladorEmprestimo,
                    onAbrirDetalhe = onAbrirDetalheEmprestimo,
                    mostrarTopBar = false,
                )
            }
        }
    }
}
