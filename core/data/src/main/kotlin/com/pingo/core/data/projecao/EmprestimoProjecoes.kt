package com.pingo.core.data.projecao

import com.pingo.core.model.emprestimo.ItemChecklistConsignado
import com.pingo.core.model.emprestimo.PainelDividasFinanceiras
import com.pingo.core.model.emprestimo.ProjecaoFluxoCaixa
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.YearMonth

interface EmprestimoProjecoes {
    fun observeChecklistConsignado(hoje: LocalDate): Flow<List<ItemChecklistConsignado>>

    fun observePainelDividas(mes: YearMonth): Flow<PainelDividasFinanceiras>

    fun observeProjecaoFluxoCaixa(
        mesInicial: YearMonth,
        horizonteMeses: Int,
        salarioLiquidoJaDescontaConsignado: Boolean = true,
        decimoTerceiroCentavos: Long = 0L,
        mesDecimoTerceiro: Int = 12,
        gastosVariaveisOverrideCentavos: Long? = null,
    ): Flow<ProjecaoFluxoCaixa>
}
