package com.pingo.sync

import com.pingo.core.model.ClassificacaoFinanceiraLancamento
import com.pingo.core.model.InstituicaoFinanceira
import com.pingo.core.model.emprestimo.ModalidadeEmprestimo
import com.pingo.core.model.emprestimo.StatusConferenciaFolha
import com.pingo.core.model.emprestimo.StatusEmprestimo
import com.pingo.core.model.emprestimo.StatusParcelaEmprestimo
import com.pingo.core.network.sync.EmprestimoSnapshotDto
import com.pingo.core.network.sync.ParcelaEmprestimoSnapshotDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class SyncEmprestimoMapperTest {
    @Test
    fun `roundtrip de emprestimo preserva todos os campos`() {
        val snapshot = EmprestimoSnapshotDto(
            publicId = "emp-1",
            instituicao = "Itau",
            apelido = "Consignado CLT",
            modalidade = "ConsignadoClt",
            contaPublicId = "conta-1",
            valorLiberadoLiquidoCentavos = 1_000_000L,
            iofCentavos = 15_000L,
            valorTotalFinanciadoCentavos = 1_260_000L,
            totalParcelas = 24,
            valorParcelaCentavos = 52_500L,
            jurosMensalPercentual = 1.79,
            cetMensalPercentual = 1.98,
            dataContratacao = "2026-09-15",
            dataPrimeiraParcela = "2026-12-10",
            diaVencimento = 10,
            descontoEmFolha = true,
            status = "Ativo",
            criadoEm = "2026-09-15T12:00:00Z",
            atualizadoEm = "2026-09-15T12:00:00Z",
        )
        val entity = snapshot.toEntity()
        val change = entity.toChangeDto()

        assertEquals(InstituicaoFinanceira.ITAU, entity.instituicao)
        assertEquals(ModalidadeEmprestimo.CONSIGNADO_CLT, entity.modalidade)
        assertEquals(StatusEmprestimo.ATIVO, entity.status)
        assertTrue(entity.descontoEmFolha)
        assertEquals(LocalDate.of(2026, 12, 10), entity.dataPrimeiraParcela)
        assertEquals("ConsignadoClt", change.modalidade)
    }

    @Test
    fun `roundtrip de parcela preserva todos os campos`() {
        val parcelaSnapshot = ParcelaEmprestimoSnapshotDto(
            publicId = "parc-1",
            emprestimoPublicId = "emp-1",
            numeroParcela = 24,
            dataVencimento = "2028-11-10",
            valorNominalCentavos = 52_500L,
            valorPagoCentavos = 39_000L,
            descontoObtidoCentavos = 13_500L,
            status = "Antecipada",
            dataPagamento = "2026-10-20",
            statusConferenciaFolha = "AguardandoReembolso",
            criadoEm = "2026-09-15T12:00:00Z",
            atualizadoEm = "2026-10-20T12:00:00Z",
        )
        val parcelaEntity = parcelaSnapshot.toEntity()
        val parcelaChange = parcelaEntity.toChangeDto()

        assertEquals(StatusParcelaEmprestimo.ANTECIPADA, parcelaEntity.status)
        assertEquals(StatusConferenciaFolha.AGUARDANDO_REEMBOLSO, parcelaEntity.statusConferenciaFolha)
        assertEquals("AguardandoReembolso", parcelaChange.statusConferenciaFolha)
        assertEquals(
            ClassificacaoFinanceiraLancamento.CREDITO_EMPRESTIMO,
            classificacaoFinanceiraFromApi(ClassificacaoFinanceiraLancamento.CREDITO_EMPRESTIMO.toApiValue()),
        )
    }
}
