package com.pingo.revisao

import android.content.Context
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.pingo.MainActivity
import com.pingo.core.auth.SessionState
import com.pingo.core.data.ResultadoCategoria
import com.pingo.core.data.di.CapturaEntryPoint
import com.pingo.core.database.PingoDatabase
import com.pingo.core.datastore.CapturaDataSourceImpl
import com.pingo.core.datastore.UserPreferencesDataSourceImpl
import com.pingo.core.designsystem.theme.PingoTheme
import com.pingo.core.model.Conta
import com.pingo.core.model.InstituicaoFinanceira
import com.pingo.core.model.Instrumento
import com.pingo.core.model.Lancamento
import com.pingo.core.model.MotivoPendencia
import com.pingo.core.model.OrigemLancamento
import com.pingo.core.model.StatusLancamento
import com.pingo.core.model.TipoCategoria
import com.pingo.core.model.TipoConta
import com.pingo.core.model.TipoInstrumento
import com.pingo.core.model.TipoLancamento
import com.pingo.core.notifications.NotificacoesDeRevisao
import com.pingo.navigation.DestinoInicial
import com.pingo.navigation.PedidoDeDetalhe
import com.pingo.navigation.PingoNavHost
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Instant

@RunWith(AndroidJUnit4::class)
class NotificacaoRevisaoNavegacaoTest {
    @get:Rule
    val composeRule = createEmptyComposeRule()

    private val contexto: Context = ApplicationProvider.getApplicationContext()
    private val captura: CapturaEntryPoint = EntryPointAccessors.fromApplication(contexto, CapturaEntryPoint::class.java)
    private val database: PingoDatabase by lazy { captura.database() }
    private var scenario: ActivityScenario<MainActivity>? = null
    private var pedidoAtual by mutableStateOf<PedidoDeDetalhe?>(null)
    private var proximoIdPedido = 0L

    @Before
    fun preparaAmbiente() {
        database.clearAllTables()
        runBlocking {
            UserPreferencesDataSourceImpl(contexto).clear()
            CapturaDataSourceImpl(contexto).clear()
        }
        pedidoAtual = null
        proximoIdPedido = 0L
    }

    @After
    fun limpaAmbiente() {
        scenario?.close()
        scenario = null
        pedidoAtual = null
        database.clearAllTables()
        runBlocking {
            UserPreferencesDataSourceImpl(contexto).clear()
            CapturaDataSourceImpl(contexto).clear()
        }
    }

    @Test
    fun voltarDoDetalheAbertoPelaNotificacaoRetornaParaInicioNaPrimeiraTentativa() {
        val categoria = semearInstrumentoECategoria()
        salvarPendente(publicId = PRIMEIRA, categoria = categoria)

        abrirPelaNotificacao(PRIMEIRA)
        aguardarTag("detalhe-$PRIMEIRA")

        composeRule.onNodeWithTag("voltar-detalhe").performClick()

        aguardarTag("saldo-do-mes")
        composeRule.onNodeWithTag("saldo-do-mes").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithTag("detalhe-$PRIMEIRA").fetchSemanticsNodes().size)
    }

    @Test
    fun salvarDetalheAbertoPelaNotificacaoFechaERetornaParaInicioSemReabrirOutroDetalhe() {
        val categoria = semearInstrumentoECategoria()
        salvarPendente(publicId = PRIMEIRA, categoria = categoria)

        abrirPelaNotificacao(PRIMEIRA)
        aguardarTag("detalhe-$PRIMEIRA")

        composeRule.onNodeWithTag("salvar-detalhe").performScrollTo().performClick()

        aguardarStatus(PRIMEIRA, StatusLancamento.CONFIRMADO)
        aguardarTag("saldo-do-mes")
        composeRule.onNodeWithTag("saldo-do-mes").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithTag("detalhe-$PRIMEIRA").fetchSemanticsNodes().size)
    }

    @Test
    fun novoPedidoComAppJaAbertoSubstituiDetalheSemDuplicarEVoltaParaInicio() {
        val categoria = semearInstrumentoECategoria()
        salvarPendente(publicId = PRIMEIRA, categoria = categoria)
        salvarPendente(publicId = SEGUNDA, categoria = categoria, valorCentavos = 1990)

        abrirPelaNotificacao(PRIMEIRA)
        aguardarTag("detalhe-$PRIMEIRA")

        composeRule.runOnIdle {
            proximoIdPedido += 1L
            pedidoAtual = PedidoDeDetalhe(id = proximoIdPedido, publicId = SEGUNDA)
        }
        aguardarTag("detalhe-$SEGUNDA")

        composeRule.onNodeWithTag("voltar-detalhe").performClick()

        aguardarTag("saldo-do-mes")
        composeRule.onNodeWithTag("saldo-do-mes").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithTag("detalhe-$PRIMEIRA").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithTag("detalhe-$SEGUNDA").fetchSemanticsNodes().size)
    }

    private fun abrirPelaNotificacao(publicId: String) {
        scenario?.close()
        val intencao = NotificacoesDeRevisao.intencaoDeCorrecao(contexto, publicId)
        val extraPublicId = NotificacoesDeRevisao.publicIdDe(intencao)
        if (extraPublicId != null) {
            proximoIdPedido += 1L
            pedidoAtual = PedidoDeDetalhe(id = proximoIdPedido, publicId = extraPublicId)
        }
        val novo = ActivityScenario.launch<MainActivity>(intencao)
        scenario = novo
        novo.onActivity { activity ->
            activity.setContent {
                PingoTheme {
                    PingoNavHost(
                        session = SessionState.LoggedIn,
                        destinoInicial = DestinoInicial.HOME,
                        onConsentAccepted = {},
                        pedidoDeDetalhe = pedidoAtual,
                        onPedidoDeDetalheConsumido = { id ->
                            if (pedidoAtual?.id == id) {
                                pedidoAtual = null
                            }
                        },
                    )
                }
            }
        }
    }

    private fun semearInstrumentoECategoria(): String = runBlocking {
        val agora = Instant.now()
        captura.contaRepository().salvar(
            Conta(
                publicId = CONTA,
                instituicao = InstituicaoFinanceira.ITAU,
                apelido = "Itaú",
                tipo = TipoConta.CORRENTE,
                criadoEm = agora,
                atualizadoEm = agora,
            ),
        )
        captura.instrumentoRepository().salvar(
            Instrumento(
                publicId = INSTRUMENTO,
                contaPublicId = CONTA,
                tipo = TipoInstrumento.CREDITO,
                apelido = "Cartão Itaú",
                criadoEm = agora,
                atualizadoEm = agora,
            ),
        )
        val criada = captura.categoriaRepository().criar("Alimentação", TipoCategoria.DESPESA, agora)
        (criada as ResultadoCategoria.Sucesso).categoria.publicId
    }

    private fun salvarPendente(publicId: String, categoria: String?, valorCentavos: Long = 4290) = runBlocking {
        val agora = Instant.now()
        captura.lancamentoRepository().salvar(
            Lancamento(
                publicId = publicId,
                instrumentoPublicId = INSTRUMENTO,
                categoriaPublicId = categoria,
                valorCentavos = valorCentavos,
                dataHora = agora,
                tipo = TipoLancamento.DESPESA,
                estabelecimento = "Padaria do Zé",
                status = StatusLancamento.PENDENTE,
                origem = OrigemLancamento.NOTIFICACAO,
                instituicaoOrigem = InstituicaoFinanceira.ITAU,
                confianca = 0.72,
                motivoPendencia = MotivoPendencia.BAIXA_CONFIANCA.name,
                hashDuplicata = "hash-nav-$publicId",
                criadoEm = agora,
                atualizadoEm = agora,
            ),
        )
    }

    private fun aguardarTag(tag: String) {
        composeRule.waitUntil(ESPERA_MS) {
            composeRule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun aguardarStatus(publicId: String, status: StatusLancamento) = runBlocking {
        withTimeout(ESPERA_MS) {
            captura.lancamentoRepository().observeLancamentos().first { lista ->
                lista.firstOrNull { it.publicId == publicId }?.status == status
            }
        }
    }

    private companion object {
        const val CONTA = "conta-revisao-nav"
        const val INSTRUMENTO = "instrumento-revisao-nav"
        const val PRIMEIRA = "revisao-nav-primeira"
        const val SEGUNDA = "revisao-nav-segunda"
        const val ESPERA_MS = 10_000L
    }
}
