package com.pingo.core.data.recorrencia

import com.pingo.core.data.captura.MutableClock
import com.pingo.core.data.impl.FakeTransacaoLocal
import com.pingo.core.data.impl.RecorrenciaRepositoryImpl
import com.pingo.core.data.mapper.toEntity
import com.pingo.core.model.Conta
import com.pingo.core.model.InstituicaoFinanceira
import com.pingo.core.model.Instrumento
import com.pingo.core.model.Lancamento
import com.pingo.core.model.OrigemLancamento
import com.pingo.core.model.StatusLancamento
import com.pingo.core.model.TipoConta
import com.pingo.core.model.TipoInstrumento
import com.pingo.core.model.TipoLancamento
import com.pingo.core.model.recorrencia.ModoRecorrencia
import com.pingo.core.model.recorrencia.OcorrenciaRecorrencia
import com.pingo.core.model.recorrencia.Recorrencia
import com.pingo.core.model.recorrencia.RegraDiaRecorrencia
import com.pingo.core.model.recorrencia.StatusOcorrenciaRecorrencia
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class RecorrenciasUseCaseTest {
    private val zone = ZoneId.of("America/Sao_Paulo")

    private fun criarAmbiente(agora: Instant = Instant.parse("2026-11-10T15:00:00Z")): AmbienteRecorrencia =
        AmbienteRecorrencia(MutableClock(agora, zone), agora)

    @Test
    fun `materializar automatica no quinto dia util gera lancamento e eh idempotente`() = runTest {
        val ambiente = criarAmbiente(Instant.parse("2026-11-09T15:00:00Z"))
        ambiente.contas.salvar(contaItau(ambiente.agora))
        ambiente.recorrenciaDao.upsert(
            rec(
                publicId = "rec-sal",
                descricao = "Salário",
                tipo = TipoLancamento.RECEITA,
                valorCentavos = 700000L,
                regraDia = RegraDiaRecorrencia.DIA_UTIL,
                diaReferencia = 5,
                modo = ModoRecorrencia.AUTOMATICA,
                dataInicio = LocalDate.of(2026, 11, 1),
                agora = ambiente.agora,
            ).toEntity(),
        )

        val primeira = ambiente.materializar()
        val segunda = ambiente.materializar()

        assertEquals(1, primeira)
        assertEquals(0, segunda)
        val ocorrencias = ambiente.ocorrenciaDao.listarPorRecorrencia("rec-sal")
        assertEquals(1, ocorrencias.size)
        assertEquals(StatusOcorrenciaRecorrencia.EFETIVADA, ocorrencias.single().status)
        assertEquals(LocalDate.of(2026, 11, 9), ocorrencias.single().dataPrevista)
        val lanc = ambiente.lancamentoDao.itens.values.single { it.excluidoEm == null }
        assertEquals("conta-itau", lanc.contaPublicId)
        assertNull(lanc.instrumentoPublicId)
        assertEquals(TipoLancamento.RECEITA, lanc.tipo)
        assertEquals(700000L, lanc.valorCentavos)
    }

    @Test
    fun `materializar lembrete ate sete dias cria pendente sem lancamento e depois confirma`() = runTest {
        val ambiente = criarAmbiente(Instant.parse("2026-11-10T15:00:00Z"))
        ambiente.contas.salvar(contaItau(ambiente.agora))
        ambiente.recorrenciaDao.upsert(
            rec(
                publicId = "rec-aluguel",
                descricao = "Aluguel",
                tipo = TipoLancamento.DESPESA,
                valorCentavos = 250000L,
                regraDia = RegraDiaRecorrencia.DIA_FIXO,
                diaReferencia = 15,
                modo = ModoRecorrencia.LEMBRETE,
                dataInicio = LocalDate.of(2026, 11, 1),
                agora = ambiente.agora,
            ).toEntity(),
        )

        val materializadas = ambiente.materializar()
        assertEquals(1, materializadas)
        val pendente = ambiente.ocorrenciaDao.listarPendentesAtivas().single()
        assertEquals(StatusOcorrenciaRecorrencia.PENDENTE, pendente.status)
        assertTrue(ambiente.lancamentoDao.itens.isEmpty())

        val confirmada = ambiente.confirmar(pendente.publicId, valorCentavos = 255000L)
        assertTrue(confirmada is ResultadoAcaoOcorrencia.Sucesso)
        val ocDepois = ambiente.ocorrenciaDao.buscar(pendente.publicId)!!
        assertEquals(StatusOcorrenciaRecorrencia.EFETIVADA, ocDepois.status)
        assertNotNull(ocDepois.lancamentoPublicId)
        assertEquals(255000L, ambiente.lancamentoDao.buscar(ocDepois.lancamentoPublicId!!)?.valorCentavos)
        assertTrue(ambiente.confirmar(pendente.publicId) is ResultadoAcaoOcorrencia.EstadoInvalido)
    }

    @Test
    fun `pular ocorrencia marca como pulada sem gerar lancamento`() = runTest {
        val ambiente = criarAmbiente(Instant.parse("2026-11-10T15:00:00Z"))
        ambiente.ocorrenciaDao.upsert(
            OcorrenciaRecorrencia(
                publicId = "oc-1",
                recorrenciaPublicId = "rec-1",
                competenciaMes = LocalDate.of(2026, 11, 1),
                dataPrevista = LocalDate.of(2026, 11, 12),
                valorPrevistoCentavos = 10000L,
                status = StatusOcorrenciaRecorrencia.PENDENTE,
                lancamentoPublicId = null,
                criadoEm = ambiente.agora,
                atualizadoEm = ambiente.agora,
            ).toEntity(),
        )

        val res = ambiente.pular("oc-1")
        assertTrue(res is ResultadoAcaoOcorrencia.Sucesso)
        assertEquals(StatusOcorrenciaRecorrencia.PULADA, ambiente.ocorrenciaDao.buscar("oc-1")?.status)
        assertTrue(ambiente.lancamentoDao.itens.isEmpty())
    }

    @Test
    fun `reconciliador captura substitui lancamento sintetico efetivado quando notificacao chega`() = runTest {
        val ambiente = criarAmbiente(Instant.parse("2026-11-05T15:00:00Z"))
        ambiente.contas.salvar(contaItau(ambiente.agora))
        ambiente.recorrenciaDao.upsert(recEnel(ambiente.agora).toEntity())
        ambiente.materializar()
        val sintetica = ambiente.ocorrenciaDao.listarPorRecorrencia("rec-luz").single()
        val idSintetico = sintetica.lancamentoPublicId!!

        val captura = capturaEnel(ambiente.agora)
        ambiente.lancamentoRepo.salvar(captura)
        ambiente.reconciliador.reconciliarAposCaptura(captura, ambiente.agora)

        val ocConciliada = ambiente.ocorrenciaDao.buscar(sintetica.publicId)!!
        assertEquals(StatusOcorrenciaRecorrencia.CONCILIADA, ocConciliada.status)
        assertEquals("lanc-capturado", ocConciliada.lancamentoPublicId)
        assertNotNull(ambiente.lancamentoDao.buscar(idSintetico)?.excluidoEm)
    }

    private fun recEnel(agora: Instant): Recorrencia = rec(
        publicId = "rec-luz",
        descricao = "Enel",
        tipo = TipoLancamento.DESPESA,
        valorCentavos = 20000L,
        regraDia = RegraDiaRecorrencia.DIA_FIXO,
        diaReferencia = 5,
        modo = ModoRecorrencia.AUTOMATICA,
        dataInicio = LocalDate.of(2026, 11, 1),
        agora = agora,
    )

    private fun capturaEnel(agora: Instant): Lancamento = Lancamento(
        publicId = "lanc-capturado",
        contaPublicId = "conta-itau",
        instrumentoPublicId = null,
        valorCentavos = 21500L,
        dataHora = Instant.parse("2026-11-06T14:00:00Z"),
        tipo = TipoLancamento.DESPESA,
        estabelecimento = "ENEL SP",
        status = StatusLancamento.CONFIRMADO,
        origem = OrigemLancamento.NOTIFICACAO,
        confianca = 1.0,
        criadoEm = agora,
        atualizadoEm = agora,
    )

    @Test
    fun `salvar recorrencia recusa receita em cartao e dia util invalido`() = runTest {
        val ambiente = criarAmbiente()
        ambiente.contas.salvar(contaItau(ambiente.agora))
        ambiente.instrumentos.salvar(
            Instrumento(
                publicId = "card-1",
                contaPublicId = "conta-itau",
                tipo = TipoInstrumento.CREDITO,
                apelido = "Platinum",
                ultimosDigitos = "9999",
                criadoEm = ambiente.agora,
                atualizadoEm = ambiente.agora,
            ),
        )

        val invalido = ambiente.salvar(
            RecorrenciaFormularioDados(
                descricao = "Estorno",
                tipo = TipoLancamento.RECEITA,
                valorPrevistoCentavos = 50000L,
                contaPublicId = "conta-itau",
                instrumentoPublicId = "card-1",
                regraDia = RegraDiaRecorrencia.DIA_UTIL,
                diaReferencia = 25,
                modo = ModoRecorrencia.AUTOMATICA,
                dataInicio = LocalDate.of(2026, 11, 1),
            ),
        )

        assertEquals(
            ResultadoSalvarRecorrencia.Invalido(setOf(CampoDeRecorrencia.INSTRUMENTO, CampoDeRecorrencia.REGRA_DIA)),
            invalido,
        )
    }

    private class AmbienteRecorrencia(clock: MutableClock, val agora: Instant) {
        val transacoes = FakeTransacaoLocal()
        val contas = ContaRepoEmMemoria()
        val instrumentos = InstrumentoRepoEmMemoria(contas)
        val recorrenciaDao = RecorrenciaDaoEmMemoria()
        val ocorrenciaDao = OcorrenciaRecorrenciaDaoEmMemoria()
        val lancamentoDao = LancamentoDaoEmMemoria()
        val lancamentoRepo = LancamentoRepoEmMemoria(lancamentoDao)
        val recorrenciaRepo = RecorrenciaRepositoryImpl(recorrenciaDao, ocorrenciaDao)
        val materializar = MaterializarRecorrenciasUseCase(transacoes, recorrenciaDao, ocorrenciaDao, lancamentoDao, clock)
        val salvar = SalvarRecorrenciaUseCase(recorrenciaRepo, contas, instrumentos, materializar, transacoes, clock)
        val confirmar = ConfirmarOcorrenciaRecorrenciaUseCase(recorrenciaRepo, lancamentoRepo, transacoes, clock)
        val pular = PularOcorrenciaRecorrenciaUseCase(recorrenciaRepo, transacoes, clock)
        val reconciliador = ReconciliadorDeRecorrenciaCapturaImpl(recorrenciaRepo, lancamentoRepo)
    }

    private fun contaItau(agora: Instant): Conta = Conta(
        publicId = "conta-itau",
        instituicao = InstituicaoFinanceira.ITAU,
        apelido = "Itaú",
        tipo = TipoConta.CORRENTE,
        criadoEm = agora,
        atualizadoEm = agora,
    )

    @Suppress("LongParameterList")
    private fun rec(
        publicId: String,
        descricao: String,
        tipo: TipoLancamento,
        valorCentavos: Long,
        regraDia: RegraDiaRecorrencia,
        diaReferencia: Int?,
        modo: ModoRecorrencia,
        dataInicio: LocalDate,
        agora: Instant,
    ): Recorrencia = Recorrencia(
        publicId = publicId,
        descricao = descricao,
        descricaoNormalizada = descricao.uppercase(),
        tipo = tipo,
        valorPrevistoCentavos = valorCentavos,
        contaPublicId = "conta-itau",
        instrumentoPublicId = null,
        categoriaPublicId = null,
        regraDia = regraDia,
        diaReferencia = diaReferencia,
        modo = modo,
        ativa = true,
        dataInicio = dataInicio,
        dataFim = null,
        criadoEm = agora,
        atualizadoEm = agora,
    )
}
