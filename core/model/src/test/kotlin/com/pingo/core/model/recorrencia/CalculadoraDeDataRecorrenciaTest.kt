package com.pingo.core.model.recorrencia

import com.pingo.core.model.TipoLancamento
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.Month
import java.time.YearMonth

class CalculadoraDeDataRecorrenciaTest {
    @Test
    fun `dia fixo ajusta dia 31 para ultimo dia de fevereiro`() {
        val data = CalculadoraDeDataRecorrencia.dataNoMes(
            mes = YearMonth.of(2026, Month.FEBRUARY),
            regra = RegraDiaRecorrencia.DIA_FIXO,
            diaReferencia = 31,
        )
        assertEquals(LocalDate.of(2026, Month.FEBRUARY, 28), data)
    }

    @Test
    fun `quinto dia util considera carnaval em fevereiro de 2026`() {
        val data = CalculadoraDeDataRecorrencia.dataNoMes(
            mes = YearMonth.of(2026, Month.FEBRUARY),
            regra = RegraDiaRecorrencia.DIA_UTIL,
            diaReferencia = 5,
        )
        assertEquals(LocalDate.of(2026, Month.FEBRUARY, 6), data)
    }

    @Test
    fun `ultimo dia util de dezembro 2026`() {
        val data = CalculadoraDeDataRecorrencia.dataNoMes(
            mes = YearMonth.of(2026, Month.DECEMBER),
            regra = RegraDiaRecorrencia.ULTIMO_DIA_UTIL,
            diaReferencia = null,
        )
        assertEquals(LocalDate.of(2026, Month.DECEMBER, 31), data)
    }

    @Test
    fun `proximasDatas gera 3 ocorrencias futuras respeitando dataFim`() {
        val datas = CalculadoraDeDataRecorrencia.proximasDatas(
            regra = RegraDiaRecorrencia.DIA_UTIL,
            diaReferencia = 5,
            aPartirDe = LocalDate.of(2026, Month.NOVEMBER, 10),
            quantidade = 3,
            dataFim = LocalDate.of(2027, Month.JANUARY, 31),
        )
        assertEquals(
            listOf(
                LocalDate.of(2026, Month.DECEMBER, 7),
                LocalDate.of(2027, Month.JANUARY, 8),
            ),
            datas,
        )
    }

    @Test
    fun `gerarCompetenciasDevidas respeita inicio e pula competencias existentes`() {
        val recorrencia = Recorrencia(
            publicId = "rec-1",
            descricao = "Salário",
            descricaoNormalizada = "salario",
            tipo = TipoLancamento.RECEITA,
            valorPrevistoCentavos = 520_000L,
            contaPublicId = "conta-1",
            regraDia = RegraDiaRecorrencia.DIA_UTIL,
            diaReferencia = 5,
            modo = ModoRecorrencia.AUTOMATICA,
            ativa = true,
            dataInicio = LocalDate.of(2026, Month.OCTOBER, 1),
            criadoEm = Instant.EPOCH,
            atualizadoEm = Instant.EPOCH,
        )
        val devidas = CalculadoraDeDataRecorrencia.gerarCompetenciasDevidas(
            recorrencia = recorrencia,
            ateDataInclusiva = LocalDate.of(2026, Month.NOVEMBER, 15),
            competenciasExistentes = setOf(LocalDate.of(2026, Month.OCTOBER, 1)),
        )
        assertEquals(
            listOf(LocalDate.of(2026, Month.NOVEMBER, 1) to LocalDate.of(2026, Month.NOVEMBER, 9)),
            devidas,
        )
    }
}
