package com.pingo.core.data

import com.pingo.core.common.AppDispatchers
import com.pingo.core.data.captura.CapturaParaProcessar
import com.pingo.core.data.captura.MutableClock
import com.pingo.core.data.captura.ResultadoProcessamento
import com.pingo.core.data.categoria.CategoriaAprendida
import com.pingo.core.data.categoria.CategorizadorAutomatico
import com.pingo.core.data.categoria.FakeCategoriaDao
import com.pingo.core.data.categoria.FakeRegraCategoriaDao
import com.pingo.core.data.categoria.FakeTokenStore
import com.pingo.core.data.categoria.tokensDoUsuario
import com.pingo.core.data.detalhe.EditarLancamento
import com.pingo.core.data.detalhe.MarcarTransferencia
import com.pingo.core.data.detalhe.ResultadoDaTransferencia
import com.pingo.core.data.impl.CategoriaRepositoryImpl
import com.pingo.core.data.impl.ContextoDeCaptura
import com.pingo.core.data.impl.FakeTransacaoLocal
import com.pingo.core.data.impl.ProcessadorDeCapturaImpl
import com.pingo.core.data.impl.RegraCategoriaRepositoryImpl
import com.pingo.core.data.manual.CampoDeLancamentoManual
import com.pingo.core.data.manual.NovoLancamentoManual
import com.pingo.core.data.manual.RegistrarLancamentoManual
import com.pingo.core.data.manual.ResultadoLancamentoManual
import com.pingo.core.data.reconciliacao.ReconciliadorVoucherCaptura
import com.pingo.core.data.recorrencia.ContaRepoEmMemoria
import com.pingo.core.data.recorrencia.InstrumentoRepoEmMemoria
import com.pingo.core.data.recorrencia.LancamentoDaoEmMemoria
import com.pingo.core.data.recorrencia.LancamentoRepoEmMemoria
import com.pingo.core.data.recorrencia.ReconciliadorDeRecorrenciaCaptura
import com.pingo.core.model.BeneficioVoucher
import com.pingo.core.model.Conta
import com.pingo.core.model.InstituicaoFinanceira
import com.pingo.core.model.Instrumento
import com.pingo.core.model.MotivoPendencia
import com.pingo.core.model.OrigemLancamento
import com.pingo.core.model.StatusLancamento
import com.pingo.core.model.TipoCategoria
import com.pingo.core.model.TipoConta
import com.pingo.core.model.TipoInstrumento
import com.pingo.core.model.TipoLancamento
import com.pingo.core.model.fatura.VigenciaDeCartao
import com.pingo.core.parser.DirecaoPadrao
import com.pingo.core.parser.TipoLancamentoPadrao
import com.pingo.core.parser.TransacaoExtraida
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.ZoneId

class ContaDiretaFluxoTest {
    private val agora = Instant.parse("2026-11-10T15:00:00Z")
    private val zone = ZoneId.of("America/Sao_Paulo")

    @Test
    fun `captura pix sem instrumento vincula direto na conta sem escolher cartao`() = runTest {
        val contas = ContaRepoEmMemoria()
        val instrumentos = InstrumentoRepoEmMemoria(contas)
        val lancamentos = LancamentoRepoEmMemoria(LancamentoDaoEmMemoria())
        contas.salvar(conta("conta-nu", InstituicaoFinanceira.NUBANK, "Nubank"))
        instrumentos.salvar(
            Instrumento(
                publicId = "card-nu",
                contaPublicId = "conta-nu",
                tipo = TipoInstrumento.CREDITO,
                apelido = "Roxinho",
                ultimosDigitos = "1234",
                criadoEm = agora,
                atualizadoEm = agora,
            ),
        )
        val categorias = CategoriaRepositoryImpl(FakeCategoriaDao())
        categorias.criar("Outros", TipoCategoria.RECEITA, agora)
        val processador = criarProcessador(contas, instrumentos, lancamentos, categorias)

        val res = processador.processar(capturaPixRecebido())
        val gravado = (res as ResultadoProcessamento.Gravado).lancamento
        assertEquals(StatusLancamento.CONFIRMADO, gravado.status)
        assertEquals("conta-nu", gravado.contaPublicId)
        assertNull(gravado.instrumentoPublicId)
    }

    private fun capturaPixRecebido(): CapturaParaProcessar = CapturaParaProcessar(
        instituicao = InstituicaoFinanceira.NUBANK,
        transacao = TransacaoExtraida(
            direcao = DirecaoPadrao.RECEITA,
            tipo = TipoLancamentoPadrao.TRANSFERENCIA_RECEBIDA,
            valorCentavos = 120000L,
            moeda = "BRL",
            estabelecimento = "Empresa XYZ",
            dataHoraTexto = null,
            digitos = null,
            tipoInstrumento = null,
            padraoId = "pix-recebido",
        ),
        textoBruto = "Pix recebido",
        postTime = agora,
    )

    @Test
    fun `captura sem conta e com duas contas geram pendencias de conta`() = runTest {
        val contas = ContaRepoEmMemoria()
        val instrumentos = InstrumentoRepoEmMemoria(contas)
        val lancamentos = LancamentoRepoEmMemoria(LancamentoDaoEmMemoria())
        val categorias = CategoriaRepositoryImpl(FakeCategoriaDao())
        categorias.criar("Outros", TipoCategoria.DESPESA, agora)
        val processador = criarProcessador(contas, instrumentos, lancamentos, categorias)

        val semConta = processador.processar(capturaPix("Mercado 1", agora)) as ResultadoProcessamento.Gravado
        assertEquals(MotivoPendencia.CONTA_NAO_ENCONTRADA.name, semConta.lancamento.motivoPendencia)

        contas.salvar(conta("itau-1", InstituicaoFinanceira.ITAU, "Itaú PF"))
        contas.salvar(conta("itau-2", InstituicaoFinanceira.ITAU, "Itaú PJ"))
        val ambigua = processador.processar(capturaPix("Mercado 2", agora.plusSeconds(60))) as ResultadoProcessamento.Gravado
        assertEquals(MotivoPendencia.CONTA_AMBIGUA.name, ambigua.lancamento.motivoPendencia)
    }

    @Test
    fun `manual aceita pix direto na conta e receita apenas em conta ou voucher`() = runTest {
        val ambiente = criarAmbienteManual()
        val pix = ambiente.registrar.registrar(
            NovoLancamentoManual(
                tipo = TipoLancamento.DESPESA,
                valorCentavos = 4500L,
                contaPublicId = "c-nu",
                instrumentoPublicId = null,
                dataHora = agora,
                estabelecimento = "Pix Padaria",
            ),
        )
        assertTrue(pix is ResultadoLancamentoManual.Salvo)
        assertEquals("c-nu", (pix as ResultadoLancamentoManual.Salvo).lancamentos.single().contaPublicId)
        assertEquals("c-nu", ambiente.registrar.ultimaContaUsada())

        val receitaNoCartao = ambiente.registrar.registrar(
            NovoLancamentoManual(
                tipo = TipoLancamento.RECEITA,
                valorCentavos = 1000L,
                contaPublicId = "c-nu",
                instrumentoPublicId = "card-nu",
                dataHora = agora,
            ),
        )
        assertEquals(ResultadoLancamentoManual.Invalido(setOf(CampoDeLancamentoManual.INSTRUMENTO)), receitaNoCartao)

        val receitaVoucher = ambiente.registrar.registrar(
            NovoLancamentoManual(
                tipo = TipoLancamento.RECEITA,
                valorCentavos = 50000L,
                contaPublicId = "c-nu",
                instrumentoPublicId = "vr-caju",
                dataHora = agora,
            ),
        )
        assertTrue(receitaVoucher is ResultadoLancamentoManual.Salvo)
    }

    @Test
    fun `manual registra e converte transferencia entre contas sem instrumentos`() = runTest {
        val ambiente = criarAmbienteManual()
        val transferencia = ambiente.registrar.registrar(
            NovoLancamentoManual(
                tipo = TipoLancamento.TRANSFERENCIA,
                valorCentavos = 20000L,
                contaPublicId = "c-nu",
                instrumentoPublicId = null,
                destinoPublicId = "c-itau",
                dataHora = agora,
            ),
        )
        val par = (transferencia as ResultadoLancamentoManual.Salvo).lancamentos
        assertEquals("c-nu", par[0].contaPublicId)
        assertNull(par[0].instrumentoPublicId)
        assertEquals("c-itau", par[1].contaPublicId)
        assertNull(par[1].instrumentoPublicId)

        val despesa = ambiente.registrar.registrar(
            NovoLancamentoManual(tipo = TipoLancamento.DESPESA, valorCentavos = 4500L, contaPublicId = "c-nu", dataHora = agora),
        ) as ResultadoLancamentoManual.Salvo
        val marcada = ambiente.marcar.marcar(despesa.lancamentos.single().publicId, "c-itau") as ResultadoDaTransferencia.Marcada
        assertEquals("c-itau", marcada.par?.contaPublicId)
        assertNull(marcada.par?.instrumentoPublicId)
    }

    private suspend fun criarAmbienteManual(): AmbienteManual {
        val contas = ContaRepoEmMemoria()
        val instrumentos = InstrumentoRepoEmMemoria(contas)
        val lancamentos = LancamentoRepoEmMemoria(LancamentoDaoEmMemoria())
        contas.salvar(conta("c-nu", InstituicaoFinanceira.NUBANK, "Nubank"))
        contas.salvar(conta("c-itau", InstituicaoFinanceira.ITAU, "Itaú"))
        instrumentos.salvar(
            Instrumento("card-nu", "c-nu", TipoInstrumento.CREDITO, "Crédito", "1111", criadoEm = agora, atualizadoEm = agora),
        )
        instrumentos.salvar(
            Instrumento(
                "vr-caju",
                "c-nu",
                TipoInstrumento.VOUCHER,
                "VR",
                beneficio = BeneficioVoucher.VR,
                criadoEm = agora,
                atualizadoEm = agora,
            ),
        )
        val registrar = RegistrarLancamentoManual(
            lancamentoRepository = lancamentos,
            contaRepository = contas,
            instrumentoRepository = instrumentos,
            configuracaoCartaoRepository = SemVigencias,
            categoriaRepository = CategoriaRepositoryImpl(FakeCategoriaDao()),
            confirmadorDeAssinatura = com.pingo.core.data.assinatura.ConfirmadorDeAssinatura.NoOp,
            transacaoLocal = FakeTransacaoLocal(),
            clock = MutableClock(agora, zone),
        )
        val marcar = MarcarTransferencia(lancamentos, contas, instrumentos, FakeTransacaoLocal(), MutableClock(agora, zone))
        return AmbienteManual(registrar, marcar)
    }

    private data class AmbienteManual(val registrar: RegistrarLancamentoManual, val marcar: MarcarTransferencia)

    private fun criarProcessador(
        contas: ContaRepository,
        instrumentos: InstrumentoRepository,
        lancamentos: LancamentoRepository,
        categorias: CategoriaRepository,
    ): ProcessadorDeCapturaImpl {
        val aprendida = CategoriaAprendida(
            categorias,
            RegraCategoriaRepositoryImpl(FakeRegraCategoriaDao()),
            com.pingo.core.auth.UsuarioAutenticado(FakeTokenStore(tokensDoUsuario("sub"))),
        )
        val context = ContextoDeCaptura(
            transacaoLocal = FakeTransacaoLocal(),
            clock = MutableClock(agora, zone),
            dispatchers = object : AppDispatchers {
                override val io: CoroutineDispatcher = Dispatchers.Unconfined
                override val default: CoroutineDispatcher = Dispatchers.Unconfined
                override val main: CoroutineDispatcher = Dispatchers.Unconfined
            },
            reconciliadorVoucher = ReconciliadorVoucherCaptura.NoOp,
            analytics = object : com.pingo.core.analytics.AnalyticsFacade {
                override fun setAnalyticsEnabled(enabled: Boolean) = Unit
                override fun logEvent(name: String, attributes: Map<String, String>) = Unit
                override fun recordError(throwable: Throwable) = Unit
            },
            configuracaoCartaoRepository = SemVigencias,
            contaRepository = contas,
            reconciliadorRecorrencia = ReconciliadorDeRecorrenciaCaptura.NoOp,
        )
        return ProcessadorDeCapturaImpl(
            lancamentoRepository = lancamentos,
            instrumentoRepository = instrumentos,
            categoriaRepository = categorias,
            categoriaAprendida = aprendida,
            categorizadorAutomatico = CategorizadorAutomatico(categorias),
            contexto = context,
        )
    }

    private fun conta(publicId: String, instituicao: InstituicaoFinanceira, apelido: String): Conta = Conta(
        publicId = publicId,
        instituicao = instituicao,
        apelido = apelido,
        tipo = TipoConta.CORRENTE,
        criadoEm = agora,
        atualizadoEm = agora,
    )

    private fun capturaPix(estabelecimento: String, postTime: Instant): CapturaParaProcessar = CapturaParaProcessar(
        instituicao = InstituicaoFinanceira.ITAU,
        transacao = TransacaoExtraida(
            direcao = DirecaoPadrao.DESPESA,
            tipo = TipoLancamentoPadrao.PIX_ENVIADO,
            valorCentavos = 1500L,
            moeda = "BRL",
            estabelecimento = estabelecimento,
            dataHoraTexto = null,
            digitos = null,
            tipoInstrumento = null,
            padraoId = "pix-enviado",
        ),
        textoBruto = estabelecimento,
        postTime = postTime,
    )

    private object SemVigencias : ConfiguracaoCartaoRepository {
        override fun observePorInstrumento(instrumentoPublicId: String): Flow<List<VigenciaDeCartao>> = flowOf(emptyList())
        override suspend fun listarPorInstrumento(instrumentoPublicId: String): List<VigenciaDeCartao> = emptyList()
        override suspend fun listarAtivas(): List<VigenciaDeCartao> = emptyList()
    }
}
