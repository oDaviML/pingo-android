package com.pingo.navigation

import com.pingo.core.designsystem.component.AbaInferior
import com.pingo.core.notifications.NotificacoesDeRevisao
import com.pingo.feature.accounts.api.AccountsRoute
import com.pingo.feature.capturestatus.api.CaptureStatusRoute
import com.pingo.feature.home.api.HomeRoute
import com.pingo.feature.onboarding.api.OnboardingBiometriaRoute
import com.pingo.feature.onboarding.api.OnboardingContasRoute
import com.pingo.feature.onboarding.api.OnboardingPermissoesRoute
import com.pingo.feature.onboarding.api.OnboardingRoute
import com.pingo.feature.reports.api.ReportsRoute
import com.pingo.feature.review.api.ReviewRoute
import com.pingo.feature.settings.api.SettingsRoute
import com.pingo.feature.transactions.api.TransactionsRoute
import org.junit.Assert.assertEquals
import org.junit.Test

class NavHostRoutesTest {
    @Test
    fun featureRoutesAreUnique() {
        val routes = listOf(
            OnboardingRoute.ROUTE,
            OnboardingPermissoesRoute.ROUTE,
            OnboardingContasRoute.ROUTE,
            OnboardingBiometriaRoute.ROUTE,
            HomeRoute.ROUTE,
            TransactionsRoute.ROUTE,
            TransactionsRoute.NOVO_ROUTE,
            TransactionsRoute.DETALHE_ROUTE,
            TransactionsRoute.POR_CATEGORIA_ROUTE,
            AccountsRoute.ROUTE,
            AccountsRoute.NOVA_ROUTE,
            AccountsRoute.EDITAR_ROUTE,
            AccountsRoute.FATURAS_ROUTE,
            AccountsRoute.RATEAR_RECARGA_ROUTE,
            PlanRoute.ROUTE,
            ReportsRoute.ROUTE,
            ReviewRoute.ROUTE,
            CaptureStatusRoute.ROUTE,
            SettingsRoute.ROUTE,
            SettingsRoute.CATEGORIAS_E_REGRAS_ROUTE,
        )
        assertEquals(routes.size, routes.toSet().size)
    }

    @Test
    fun detalheRouteCarregaPublicId() {
        assertEquals("transactions/detalhe/lanc-1", TransactionsRoute.detalhe("lanc-1"))
    }

    @Test
    fun editarContaRouteCarregaPublicId() {
        assertEquals("accounts/editar/conta-1", AccountsRoute.editar("conta-1"))
    }

    @Test
    fun faturasRouteCarregaInstrumentoId() {
        assertEquals("accounts/faturas/inst-1", AccountsRoute.faturas("inst-1"))
    }

    @Test
    fun porCategoriaRouteCarregaCategoriaEMes() {
        assertEquals("transactions/categoria/cat-1/2026-10", TransactionsRoute.porCategoria("cat-1", "2026-10"))
    }

    @Test
    fun deepLinkDaNotificacaoApontaParaODetalhe() {
        assertEquals(
            "pingo://detalhe/{${TransactionsRoute.ARG_PUBLIC_ID}}",
            NotificacoesDeRevisao.PADRAO_DEEP_LINK_DETALHE,
        )
    }

    @Test
    fun ratearRecargaRouteMontaQueryQuandoHaLancamento() {
        assertEquals("accounts/ratear-recarga", AccountsRoute.ratearRecarga())
        assertEquals("accounts/ratear-recarga?lancamentoId=lanc-9", AccountsRoute.ratearRecarga("lanc-9"))
    }

    @Test
    fun abaParaRotaMapeiaApenasAsCincoAbasPrincipais() {
        assertEquals(AbaInferior.INICIO, abaParaRota(HomeRoute.ROUTE))
        assertEquals(AbaInferior.EXTRATO, abaParaRota(TransactionsRoute.ROUTE))
        assertEquals(AbaInferior.PLANO, abaParaRota(PlanRoute.ROUTE))
        assertEquals(AbaInferior.CARTEIRA, abaParaRota(AccountsRoute.ROUTE))
        assertEquals(AbaInferior.ANALISES, abaParaRota(ReportsRoute.ROUTE))
        assertEquals(null, abaParaRota(TransactionsRoute.NOVO_ROUTE))
        assertEquals(null, abaParaRota(TransactionsRoute.DETALHE_ROUTE))
        assertEquals(null, abaParaRota(TransactionsRoute.POR_CATEGORIA_ROUTE))
        assertEquals(null, abaParaRota(AccountsRoute.FATURAS_ROUTE))
        assertEquals(null, abaParaRota(AccountsRoute.RATEAR_RECARGA_ROUTE))
        assertEquals(null, abaParaRota(ReviewRoute.ROUTE))
        assertEquals(null, abaParaRota(SettingsRoute.ROUTE))
        assertEquals(null, abaParaRota(null))
    }

    @Test
    fun fabContextualMapeiaCadaAbaESubAbaDoPlano() {
        assertEquals(TransactionsRoute.NOVO_ROUTE, destinoFabContextual(AbaInferior.INICIO, PlanSubTab.FLUXO).second)
        assertEquals(TransactionsRoute.NOVO_ROUTE, destinoFabContextual(AbaInferior.EXTRATO, PlanSubTab.FLUXO).second)
        assertEquals(TransactionsRoute.NOVO_ROUTE, destinoFabContextual(AbaInferior.PLANO, PlanSubTab.FLUXO).second)
        assertEquals(
            com.pingo.feature.recurrences.api.RecurrencesRoute.NOVA_ROUTE,
            destinoFabContextual(AbaInferior.PLANO, PlanSubTab.RECORRENCIAS).second,
        )
        assertEquals(
            com.pingo.feature.loans.api.LoansRoute.NOVO_ROUTE,
            destinoFabContextual(AbaInferior.PLANO, PlanSubTab.EMPRESTIMOS).second,
        )
        assertEquals(AccountsRoute.NOVA_ROUTE, destinoFabContextual(AbaInferior.CARTEIRA, PlanSubTab.FLUXO).second)
    }
}
