package com.pingo.sync

import com.pingo.core.database.entity.InstrumentoEntity
import com.pingo.core.database.entity.OcorrenciaRecorrenciaEntity
import com.pingo.core.database.entity.RecorrenciaEntity
import com.pingo.core.model.BeneficioVoucher
import com.pingo.core.model.TipoInstrumento
import com.pingo.core.model.TipoLancamento
import com.pingo.core.model.recorrencia.ModoRecorrencia
import com.pingo.core.model.recorrencia.RegraDiaRecorrencia
import com.pingo.core.model.recorrencia.StatusOcorrenciaRecorrencia
import com.pingo.core.network.sync.CampoPresenca
import com.pingo.core.network.sync.InstrumentoSnapshotDto
import com.pingo.core.network.sync.OcorrenciaRecorrenciaSnapshotDto
import com.pingo.core.network.sync.RecorrenciaSnapshotDto
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

class SyncRecorrenciaMapperTest {
    @Test
    fun `roundtrip de instrumento com regraDiaRecarga`() {
        val inst = Instant.parse("2026-11-10T12:00:00Z")
        val entity = InstrumentoEntity(
            publicId = "inst-vr",
            contaPublicId = "conta-caju",
            tipo = TipoInstrumento.VOUCHER,
            apelido = "VR",
            ultimosDigitos = null,
            arquivado = false,
            fechamentoDia = null,
            vencimentoDia = null,
            beneficio = BeneficioVoucher.VR,
            saldoCentavos = null,
            diaRecarga = 5,
            valorRecargaCentavos = 85000L,
            limiteCreditoCentavos = null,
            criadoEm = inst,
            atualizadoEm = inst,
            excluidoEm = null,
            regraDiaRecarga = RegraDiaRecorrencia.DIA_UTIL,
        )
        val dto = entity.toChangeDto()
        assertEquals("DiaUtil", dto.regraDiaRecarga)
        val snapshot = InstrumentoSnapshotDto(
            publicId = dto.publicId,
            contaPublicId = dto.contaPublicId,
            tipo = dto.tipo,
            apelido = dto.apelido,
            arquivado = dto.arquivado,
            beneficio = CampoPresenca.de(dto.beneficio),
            diaRecarga = CampoPresenca.de(dto.diaRecarga),
            regraDiaRecarga = CampoPresenca.de(dto.regraDiaRecarga),
            valorRecarga = CampoPresenca.de(dto.valorRecarga),
            criadoEm = inst.toString(),
            atualizadoEm = inst.toString(),
        ).toEntity()
        assertEquals(RegraDiaRecorrencia.DIA_UTIL, snapshot.regraDiaRecarga)
    }

    @Test
    fun `roundtrip de recorrencia`() {
        val inst = Instant.parse("2026-11-10T12:00:00Z")
        val rec = exemploRecorrencia(inst)
        val recDto = rec.toChangeDto()
        assertEquals("DiaUtil", recDto.regraDia)
        assertEquals("Lembrete", recDto.modo)
        val recSnapshot = RecorrenciaSnapshotDto(
            publicId = recDto.publicId,
            descricao = recDto.descricao,
            descricaoNormalizada = recDto.descricaoNormalizada,
            tipo = recDto.tipo,
            valorPrevistoCentavos = recDto.valorPrevistoCentavos,
            contaPublicId = recDto.contaPublicId,
            instrumentoPublicId = recDto.instrumentoPublicId,
            categoriaPublicId = recDto.categoriaPublicId,
            regraDia = recDto.regraDia,
            diaReferencia = recDto.diaReferencia,
            modo = recDto.modo,
            ativa = recDto.ativa,
            dataInicio = recDto.dataInicio,
            dataFim = recDto.dataFim,
            criadoEm = inst.toString(),
            atualizadoEm = inst.toString(),
            excluidoEm = null,
        ).toEntity()
        assertEquals(rec, recSnapshot)
    }

    private fun exemploRecorrencia(inst: Instant): RecorrenciaEntity = RecorrenciaEntity(
        publicId = "rec-1",
        descricao = "Salário",
        descricaoNormalizada = "SALARIO",
        tipo = TipoLancamento.RECEITA,
        valorPrevistoCentavos = 650000L,
        contaPublicId = "conta-itau",
        instrumentoPublicId = null,
        categoriaPublicId = "cat-sal",
        regraDia = RegraDiaRecorrencia.DIA_UTIL,
        diaReferencia = 5,
        modo = ModoRecorrencia.LEMBRETE,
        ativa = true,
        dataInicio = LocalDate.of(2026, 11, 1),
        dataFim = null,
        criadoEm = inst,
        atualizadoEm = inst,
        excluidoEm = null,
    )

    @Test
    fun `roundtrip de ocorrencia recorrencia`() {
        val inst = Instant.parse("2026-11-10T12:00:00Z")
        val ocorr = OcorrenciaRecorrenciaEntity(
            publicId = "oc-1",
            recorrenciaPublicId = "rec-1",
            competenciaMes = LocalDate.of(2026, 11, 1),
            dataPrevista = LocalDate.of(2026, 11, 6),
            valorPrevistoCentavos = 650000L,
            status = StatusOcorrenciaRecorrencia.CONCILIADA,
            lancamentoPublicId = "lanc-sal",
            criadoEm = inst,
            atualizadoEm = inst,
            excluidoEm = null,
        )
        val ocDto = ocorr.toChangeDto()
        assertEquals("Conciliada", ocDto.status)
        val ocSnapshot = OcorrenciaRecorrenciaSnapshotDto(
            publicId = ocDto.publicId,
            recorrenciaPublicId = ocDto.recorrenciaPublicId,
            competenciaMes = ocDto.competenciaMes,
            dataPrevista = ocDto.dataPrevista,
            valorPrevistoCentavos = ocDto.valorPrevistoCentavos,
            status = ocDto.status,
            lancamentoPublicId = ocDto.lancamentoPublicId,
            criadoEm = inst.toString(),
            atualizadoEm = inst.toString(),
            excluidoEm = null,
        ).toEntity()
        assertEquals(ocorr, ocSnapshot)
    }
}
