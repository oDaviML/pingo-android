package com.pingo.core.model.recorrencia

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.Month
import java.time.YearMonth

class FeriadosNacionaisBrasilTest {
    @Test
    fun `calcula pascoa e feriados moveis corretamente para 2026`() {
        val pascoa = FeriadosNacionaisBrasil.calcularPascoa(2026)
        assertEquals(LocalDate.of(2026, Month.APRIL, 5), pascoa)

        val feriados = FeriadosNacionaisBrasil.feriadosBancariosDoAno(2026)
        assertTrue(LocalDate.of(2026, Month.FEBRUARY, 16) in feriados)
        assertTrue(LocalDate.of(2026, Month.FEBRUARY, 17) in feriados)
        assertTrue(LocalDate.of(2026, Month.APRIL, 3) in feriados)
        assertTrue(LocalDate.of(2026, Month.JUNE, 4) in feriados)
        assertTrue(LocalDate.of(2026, Month.NOVEMBER, 20) in feriados)
    }

    @Test
    fun `ehDiaUtilBancario exclui fins de semana e feriados nacionais`() {
        assertFalse(FeriadosNacionaisBrasil.ehDiaUtilBancario(LocalDate.of(2026, Month.NOVEMBER, 7)))
        assertFalse(FeriadosNacionaisBrasil.ehDiaUtilBancario(LocalDate.of(2026, Month.NOVEMBER, 8)))
        assertFalse(FeriadosNacionaisBrasil.ehDiaUtilBancario(LocalDate.of(2026, Month.NOVEMBER, 2)))
        assertFalse(FeriadosNacionaisBrasil.ehDiaUtilBancario(LocalDate.of(2026, Month.NOVEMBER, 20)))
        assertTrue(FeriadosNacionaisBrasil.ehDiaUtilBancario(LocalDate.of(2026, Month.NOVEMBER, 9)))
    }

    @Test
    fun `diasUteisNoMes de novembro 2026 considera feriados dia 2 e 20`() {
        val uteis = FeriadosNacionaisBrasil.diasUteisNoMes(YearMonth.of(2026, Month.NOVEMBER))
        assertEquals(LocalDate.of(2026, Month.NOVEMBER, 3), uteis.first())
        assertEquals(LocalDate.of(2026, Month.NOVEMBER, 9), uteis[4])
        assertEquals(LocalDate.of(2026, Month.NOVEMBER, 30), uteis.last())
    }
}
