package com.pingo.core.model.recorrencia

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.Month
import java.time.YearMonth

object FeriadosNacionaisBrasil {
    private const val CARNAVAL_SEGUNDA_OFFSET = 48L
    private const val CARNAVAL_TERCA_OFFSET = 47L
    private const val SEXTA_SANTA_OFFSET = 2L
    private const val CORPUS_CHRISTI_OFFSET = 60L

    fun feriadosBancariosDoAno(ano: Int): Set<LocalDate> {
        val pascoa = calcularPascoa(ano)
        return setOf(
            LocalDate.of(ano, Month.JANUARY, 1),
            pascoa.minusDays(CARNAVAL_SEGUNDA_OFFSET),
            pascoa.minusDays(CARNAVAL_TERCA_OFFSET),
            pascoa.minusDays(SEXTA_SANTA_OFFSET),
            LocalDate.of(ano, Month.APRIL, 21),
            LocalDate.of(ano, Month.MAY, 1),
            pascoa.plusDays(CORPUS_CHRISTI_OFFSET),
            LocalDate.of(ano, Month.SEPTEMBER, 7),
            LocalDate.of(ano, Month.OCTOBER, 12),
            LocalDate.of(ano, Month.NOVEMBER, 2),
            LocalDate.of(ano, Month.NOVEMBER, 15),
            LocalDate.of(ano, Month.NOVEMBER, 20),
            LocalDate.of(ano, Month.DECEMBER, 25),
        )
    }

    fun ehDiaUtilBancario(data: LocalDate): Boolean = data.dayOfWeek != DayOfWeek.SATURDAY &&
        data.dayOfWeek != DayOfWeek.SUNDAY &&
        data !in feriadosBancariosDoAno(data.year)

    fun diasUteisNoMes(mes: YearMonth): List<LocalDate> {
        val feriados = feriadosBancariosDoAno(mes.year)
        return (1..mes.lengthOfMonth())
            .map(mes::atDay)
            .filter { data ->
                data.dayOfWeek != DayOfWeek.SATURDAY &&
                    data.dayOfWeek != DayOfWeek.SUNDAY &&
                    data !in feriados
            }
    }

    fun calcularPascoa(ano: Int): LocalDate {
        val a = ano % 19
        val b = ano / 100
        val c = ano % 100
        val d = b / 4
        val e = b % 4
        val f = (b + 8) / 25
        val g = (b - f + 1) / 3
        val h = (19 * a + b - d - g + 15) % 30
        val i = c / 4
        val k = c % 4
        val l = (32 + 2 * e + 2 * i - h - k) % 7
        val m = (a + 11 * h + 22 * l) / 451
        val mes = (h + l - 7 * m + 114) / 31
        val dia = ((h + l - 7 * m + 114) % 31) + 1
        return LocalDate.of(ano, mes, dia)
    }
}
