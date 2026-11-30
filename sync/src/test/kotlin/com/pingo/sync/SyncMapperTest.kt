package com.pingo.sync

import com.pingo.core.database.entity.AssinaturaEntity
import com.pingo.core.database.entity.ConfiguracaoCartaoEntity
import com.pingo.core.database.entity.InstrumentoEntity
import com.pingo.core.database.entity.LancamentoEntity
import com.pingo.core.database.entity.RecargaProgramadaVoucherEntity
import com.pingo.core.database.entity.ReferenciaSaldoVoucherEntity
import com.pingo.core.model.BeneficioVoucher
import com.pingo.core.model.InstituicaoFinanceira
import com.pingo.core.model.OrigemLancamento
import com.pingo.core.model.StatusAssinatura
import com.pingo.core.model.StatusLancamento
import com.pingo.core.model.TipoInstrumento
import com.pingo.core.model.TipoLancamento
import com.pingo.core.model.voucher.StatusRecargaProgramada
import com.pingo.core.model.voucher.TipoReferenciaSaldoVoucher
import com.pingo.core.network.sync.AssinaturaSnapshotDto
import com.pingo.core.network.sync.CampoPresenca
import com.pingo.core.network.sync.ConfiguracaoCartaoSnapshotDto
import com.pingo.core.network.sync.InstrumentoChangeDto
import com.pingo.core.network.sync.InstrumentoSnapshotDto
import com.pingo.core.network.sync.LancamentoChangeDto
import com.pingo.core.network.sync.LancamentoSnapshotDto
import com.pingo.core.network.sync.RecargaProgramadaVoucherSnapshotDto
import com.pingo.core.network.sync.ReferenciaSaldoVoucherSnapshotDto
import com.pingo.core.network.sync.jsonDeSync
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

class SyncMapperTest {
    @Test
    fun `converte centavos para reais e de volta`() {
        assertEquals(42.9, 4290L.toApiReais(), 0.0001)
        assertEquals(4290L, 42.9.toCentavos())
        assertEquals(0L, 0.0.toCentavos())
        assertEquals(-1250L, (-12.5).toCentavos())
    }

    @Test
    fun `mapeia enums do dominio para os valores da api`() {
        assertEquals("MercadoPago", InstituicaoFinanceira.MERCADO_PAGO.toApiValue())
        assertEquals(InstituicaoFinanceira.MERCADO_PAGO, instituicaoFromApi("MercadoPago"))
        assertEquals("Despesa", TipoLancamento.DESPESA.toApiValue())
        assertEquals(TipoLancamento.TRANSFERENCIA, tipoLancamentoFromApi("Transferencia"))
        assertEquals("Pendente", StatusLancamento.PENDENTE.toApiValue())
        assertEquals(StatusLancamento.PENDENTE, statusLancamentoFromApi("Pendente"))
        assertEquals(InstituicaoFinanceira.OUTRA, instituicaoFromApi("BancoNovo"))
    }

    @Test
    fun `interpreta datas com offset do servidor`() {
        val iso = "2026-10-23T12:34:56.1234567+00:00"

        assertEquals(Instant.parse("2026-10-23T12:34:56.123456700Z"), iso.toInstantValue())
        assertEquals("2026-10-23T12:34:56.123Z", Instant.parse("2026-10-23T12:34:56.123Z").toApiValue())
    }

    @Test
    fun `push de lancamento capturado nao serializa o texto bruto`() {
        val entidade = lancamentoEntity(textoBruto = TEXTO_BRUTO)

        val json = Json.encodeToString(LancamentoChangeDto.serializer(), entidade.toChangeDto())

        assertFalse(json.contains("textoBruto"))
        assertFalse(json.contains(TEXTO_BRUTO))
    }

    @Test
    fun `push de pendente sem instrumento serializa o vazio sem inventar vinculo`() {
        val entidade = lancamentoEntity(textoBruto = null, instrumentoPublicId = null, instituicaoOrigem = InstituicaoFinanceira.INTER)

        val dto = entidade.toChangeDto()
        val json = Json.encodeToString(LancamentoChangeDto.serializer(), dto)

        assertNull(dto.instrumentoPublicId)
        assertEquals("Inter", dto.instituicaoOrigem)
        assertFalse(json.contains("instrumentoPublicId"))
    }

    @Test
    fun `pull de pendente sem instrumento preserva origem estruturada`() {
        val entidade = LancamentoSnapshotDto(
            publicId = "lancamento-1",
            instrumentoPublicId = null,
            valor = 37.90,
            dataHora = "2026-11-10T12:00:00Z",
            tipo = "Despesa",
            status = "Pendente",
            origem = "Notificacao",
            instituicaoOrigem = "MercadoPago",
            confianca = 0.5,
            motivoPendencia = "INSTRUMENTO_NAO_ENCONTRADO",
            criadoEm = "2026-11-10T12:00:00Z",
            atualizadoEm = "2026-11-10T12:00:00Z",
        ).toEntity()

        assertNull(entidade.instrumentoPublicId)
        assertEquals(InstituicaoFinanceira.MERCADO_PAGO, entidade.instituicaoOrigem)
        assertEquals("INSTRUMENTO_NAO_ENCONTRADO", entidade.motivoPendencia)
        assertNull(entidade.textoBruto)
    }

    @Test
    fun `push de instrumento arquivado por cascata leva a procedencia`() {
        val entidade = instrumentoEntity(arquivado = true, arquivadoPorCascata = true)

        val json = Json.encodeToString(InstrumentoChangeDto.serializer(), entidade.toChangeDto())

        assertTrue(json.contains("\"arquivadoPorCascata\":true"))
        assertEquals(true, entidade.toChangeDto().arquivadoPorCascata)
    }

    @Test
    fun `pull de instrumento aplica a procedencia de cascata`() {
        val arquivado = instrumentoSnapshot(
            arquivado = true,
            arquivadoPorCascata = CampoPresenca.de(true),
        ).toEntity()
        val reativado = instrumentoSnapshot(
            arquivado = false,
            arquivadoPorCascata = CampoPresenca.de(false),
        ).toEntity()

        assertTrue(arquivado.arquivado)
        assertTrue(arquivado.arquivadoPorCascata)

        assertFalse(reativado.arquivado)
        assertFalse(reativado.arquivadoPorCascata)
    }

    @Test
    fun `pull de instrumento legado sem procedencia nao inventa cascata`() {
        val snapshot = jsonDeSync.decodeFromString(InstrumentoSnapshotDto.serializer(), instrumentoLegadoJson())

        assertFalse(snapshot.arquivadoPorCascata.presente)
        assertFalse(snapshot.toEntity().arquivadoPorCascata)
    }

    @Test
    fun `pull legado omisso preserva a configuracao financeira ja conhecida`() {
        val cartao = instrumentoEntity()
        val voucher = instrumentoEntity().copy(
            fechamentoDia = null,
            vencimentoDia = null,
            limiteCreditoCentavos = null,
            beneficio = BeneficioVoucher.VR,
            saldoCentavos = 48620,
            diaRecarga = 5,
            valorRecargaCentavos = 30000,
        )

        val cartaoAplicado = jsonDeSync.decodeFromString(
            InstrumentoSnapshotDto.serializer(),
            instrumentoLegadoJson(apelido = "Cartão renomeado"),
        ).toEntity(cartao)
        val voucherAplicado = jsonDeSync.decodeFromString(
            InstrumentoSnapshotDto.serializer(),
            instrumentoLegadoJson(tipo = "Voucher", apelido = "VR renomeado"),
        ).toEntity(voucher)

        assertEquals("Cartão renomeado", cartaoAplicado.apelido)
        assertEquals("1084", cartaoAplicado.ultimosDigitos)
        assertEquals(5, cartaoAplicado.fechamentoDia)
        assertEquals(12, cartaoAplicado.vencimentoDia)
        assertEquals(500000L, cartaoAplicado.limiteCreditoCentavos)

        assertEquals("VR renomeado", voucherAplicado.apelido)
        assertEquals(BeneficioVoucher.VR, voucherAplicado.beneficio)
        assertEquals(48620L, voucherAplicado.saldoCentavos)
        assertEquals(5, voucherAplicado.diaRecarga)
        assertEquals(30000L, voucherAplicado.valorRecargaCentavos)
    }

    @Test
    fun `pull com nulo explicito remove os campos opcionais informados`() {
        val local = instrumentoEntity().copy(
            beneficio = BeneficioVoucher.VR,
            saldoCentavos = 48620,
            diaRecarga = 5,
            valorRecargaCentavos = 30000,
        )
        val removido = jsonDeSync.decodeFromString(
            InstrumentoSnapshotDto.serializer(),
            instrumentoLegadoJson(
                campos = """
                    "ultimosDigitos": null,
                    "fechamentoDia": null,
                    "vencimentoDia": null,
                    "beneficio": null,
                    "saldo": null,
                    "diaRecarga": null,
                    "valorRecarga": null,
                    "limiteCredito": null,
                    "arquivadoPorCascata": null,
                """.trimIndent(),
            ),
        ).toEntity(local)

        assertNull(removido.ultimosDigitos)
        assertNull(removido.fechamentoDia)
        assertNull(removido.vencimentoDia)
        assertNull(removido.beneficio)
        assertNull(removido.saldoCentavos)
        assertNull(removido.diaRecarga)
        assertNull(removido.valorRecargaCentavos)
        assertNull(removido.limiteCreditoCentavos)
        assertFalse(removido.arquivadoPorCascata)
    }

    @Test
    fun `pull de reativacao legada omissa limpa a procedencia incompativel`() {
        val arquivadoPorCascata = instrumentoEntity(arquivado = true, arquivadoPorCascata = true)

        val reativado = jsonDeSync.decodeFromString(
            InstrumentoSnapshotDto.serializer(),
            instrumentoLegadoJson(arquivado = false),
        ).toEntity(arquivadoPorCascata)

        assertFalse(reativado.arquivado)
        assertFalse(reativado.arquivadoPorCascata)
    }

    @Test
    fun `pull de arquivado legado omisso preserva a procedencia compativel`() {
        val arquivadoPorCascata = instrumentoEntity(arquivado = true, arquivadoPorCascata = true)

        val arquivado = jsonDeSync.decodeFromString(
            InstrumentoSnapshotDto.serializer(),
            instrumentoLegadoJson(arquivado = true),
        ).toEntity(arquivadoPorCascata)

        assertTrue(arquivado.arquivado)
        assertTrue(arquivado.arquivadoPorCascata)
    }

    @Test
    fun `pull de arquivado legado sobre ativo inconsistente nao inventa procedencia`() {
        val ativoInconsistente = instrumentoEntity(arquivado = false, arquivadoPorCascata = true)

        val arquivado = jsonDeSync.decodeFromString(
            InstrumentoSnapshotDto.serializer(),
            instrumentoLegadoJson(arquivado = true),
        ).toEntity(ativoInconsistente)

        assertTrue(arquivado.arquivado)
        assertFalse(arquivado.arquivadoPorCascata)
    }

    @Test
    fun `pull ativo com procedencia explicita nao mantem cascata`() {
        val ativo = jsonDeSync.decodeFromString(
            InstrumentoSnapshotDto.serializer(),
            instrumentoLegadoJson(campos = "\"arquivadoPorCascata\": true,"),
        ).toEntity()

        assertFalse(ativo.arquivado)
        assertFalse(ativo.arquivadoPorCascata)
    }

    @Test
    fun `push de recarga removida envia nulo explicito`() {
        val removido = instrumentoEntity().copy(
            beneficio = BeneficioVoucher.VR,
            saldoCentavos = 48620,
        ).toChangeDto()
        val configurado = instrumentoEntity().copy(
            diaRecarga = 5,
            valorRecargaCentavos = 30000,
        ).toChangeDto()

        val jsonRemovido = jsonDeSync.encodeToString(InstrumentoChangeDto.serializer(), removido)
        val jsonConfigurado = jsonDeSync.encodeToString(InstrumentoChangeDto.serializer(), configurado)

        assertTrue(jsonRemovido.contains("\"diaRecarga\":null"))
        assertTrue(jsonRemovido.contains("\"valorRecarga\":null"))
        assertTrue(jsonConfigurado.contains("\"diaRecarga\":5"))
        assertTrue(jsonConfigurado.contains("\"valorRecarga\":300.0"))
    }

    @Test
    fun `pull de lancamento nao preenche o texto bruto local`() {
        val lancamento = LancamentoSnapshotDto(
            publicId = "lancamento-1",
            instrumentoPublicId = "instrumento-1",
            valor = 37.90,
            dataHora = "2026-11-10T12:00:00Z",
            tipo = "Despesa",
            status = "Confirmado",
            origem = "Notificacao",
            confianca = 1.0,
            criadoEm = "2026-11-10T12:00:00Z",
            atualizadoEm = "2026-11-10T12:00:00Z",
        ).toEntity()

        assertNull(lancamento.textoBruto)
    }

    @Test
    fun `push de transferencia serializa a direcao conhecida e omite a desconhecida`() {
        val entidade = lancamentoEntity(textoBruto = null).copy(
            tipo = TipoLancamento.TRANSFERENCIA,
            transferenciaId = "transferencia-1",
            tipoSemTransferencia = TipoLancamento.RECEITA,
        )

        val json = Json.encodeToString(LancamentoChangeDto.serializer(), entidade.toChangeDto())
        val legado = Json.encodeToString(
            LancamentoChangeDto.serializer(),
            entidade.copy(tipoSemTransferencia = null).toChangeDto(),
        )

        assertTrue(json.contains("\"tipoSemTransferencia\":\"Receita\""))
        assertFalse(legado.contains("tipoSemTransferencia"))
    }

    @Test
    fun `pull interpreta direcao valida e trata valor desconhecido ou ausente como desconhecido`() {
        val valida = snapshot(tipo = "Transferencia", tipoSemTransferencia = "Despesa").toEntity()
        val invalida = snapshot(tipo = "Transferencia", tipoSemTransferencia = "Transferencia").toEntity()
        val ausente = snapshot(tipo = "Transferencia", tipoSemTransferencia = null).toEntity()

        assertEquals(TipoLancamento.DESPESA, valida.tipoSemTransferencia)
        assertNull(invalida.tipoSemTransferencia)
        assertNull(ausente.tipoSemTransferencia)
    }

    private fun instrumentoSnapshot(
        arquivado: Boolean,
        arquivadoPorCascata: CampoPresenca<Boolean> = CampoPresenca.ausente(),
    ): InstrumentoSnapshotDto = InstrumentoSnapshotDto(
        publicId = "instrumento-1",
        contaPublicId = "conta-1",
        tipo = "Credito",
        apelido = "Cartão",
        ultimosDigitos = CampoPresenca.de("1084"),
        arquivado = arquivado,
        arquivadoPorCascata = arquivadoPorCascata,
        fechamentoDia = CampoPresenca.de(5),
        vencimentoDia = CampoPresenca.de(12),
        limiteCredito = CampoPresenca.de(5000.0),
        criadoEm = "2026-11-10T12:00:00Z",
        atualizadoEm = "2026-11-10T12:00:00Z",
    )

    private fun instrumentoLegadoJson(
        tipo: String = "Credito",
        apelido: String = "Cartão",
        arquivado: Boolean = false,
        campos: String = "",
    ): String = """
        {
          "publicId": "instrumento-1",
          "contaPublicId": "conta-1",
          "tipo": "$tipo",
          "apelido": "$apelido",
          "arquivado": $arquivado,
          ${campos.trim()}
          "criadoEm": "2026-11-10T12:00:00Z",
          "atualizadoEm": "2026-11-10T12:00:00Z"
        }
    """.trimIndent()

    private fun instrumentoEntity(arquivado: Boolean = false, arquivadoPorCascata: Boolean = false): InstrumentoEntity = InstrumentoEntity(
        publicId = "instrumento-1",
        contaPublicId = "conta-1",
        tipo = TipoInstrumento.CREDITO,
        apelido = "Cartão",
        ultimosDigitos = "1084",
        arquivado = arquivado,
        arquivadoPorCascata = arquivadoPorCascata,
        fechamentoDia = 5,
        vencimentoDia = 12,
        beneficio = null,
        saldoCentavos = null,
        diaRecarga = null,
        valorRecargaCentavos = null,
        limiteCreditoCentavos = 500000,
        criadoEm = Instant.parse("2026-11-10T12:00:00Z"),
        atualizadoEm = Instant.parse("2026-11-10T12:00:00Z"),
        excluidoEm = null,
    )

    private fun snapshot(tipo: String, tipoSemTransferencia: String?): LancamentoSnapshotDto = LancamentoSnapshotDto(
        publicId = "lancamento-1",
        instrumentoPublicId = "instrumento-1",
        valor = 50.0,
        dataHora = "2026-11-10T12:00:00Z",
        tipo = tipo,
        tipoSemTransferencia = tipoSemTransferencia,
        transferenciaId = "transferencia-1",
        status = "Confirmado",
        origem = "Manual",
        confianca = 1.0,
        criadoEm = "2026-11-10T12:00:00Z",
        atualizadoEm = "2026-11-10T12:00:00Z",
    )

    private fun lancamentoEntity(
        textoBruto: String?,
        instrumentoPublicId: String? = "instrumento-1",
        instituicaoOrigem: InstituicaoFinanceira? = null,
    ): LancamentoEntity = LancamentoEntity(
        publicId = "lancamento-1",
        instrumentoPublicId = instrumentoPublicId,
        categoriaPublicId = null,
        faturaPublicId = null,
        assinaturaPublicId = null,
        compraPaiPublicId = null,
        estornoDePublicId = null,
        transferenciaId = null,
        valorCentavos = 3790,
        dataHora = Instant.parse("2026-11-10T12:00:00Z"),
        tipo = TipoLancamento.DESPESA,
        estabelecimento = "CLARO *31987905690",
        status = StatusLancamento.CONFIRMADO,
        origem = OrigemLancamento.NOTIFICACAO,
        instituicaoOrigem = instituicaoOrigem,
        confianca = 1.0,
        motivoPendencia = null,
        hashDuplicata = "hash-do-lancamento",
        observacao = null,
        parcelaNumero = 1,
        totalParcelas = 1,
        valorTotalCompraCentavos = null,
        criadoEm = Instant.parse("2026-11-10T12:00:00Z"),
        atualizadoEm = Instant.parse("2026-11-10T12:00:00Z"),
        excluidoEm = null,
        textoBruto = textoBruto,
    )

    @Test
    fun `round trip F2 mapeia configuracao cartao`() {
        val inst = Instant.parse("2026-11-10T12:00:00Z")
        val cfg = ConfiguracaoCartaoEntity("cfg-1", "inst-1", inst, 5, 12, inst, inst, null)
        val cfgDto = cfg.toChangeDto()
        assertEquals(5, cfgDto.fechamentoDia)
        assertEquals(12, cfgDto.vencimentoDia)
        val cfgVolta = ConfiguracaoCartaoSnapshotDto(
            publicId = cfgDto.publicId,
            instrumentoPublicId = cfgDto.instrumentoPublicId,
            vigenciaInicio = cfgDto.vigenciaInicio,
            fechamentoDia = cfgDto.fechamentoDia,
            vencimentoDia = cfgDto.vencimentoDia,
            criadoEm = inst.toString(),
            atualizadoEm = inst.toString(),
        ).toEntity()
        assertEquals(cfg, cfgVolta)
    }

    @Test
    fun `round trip F2 mapeia referencia saldo voucher com centavos`() {
        val inst = Instant.parse("2026-11-10T12:00:00Z")
        val ref = ReferenciaSaldoVoucherEntity(
            publicId = "ref-1",
            instrumentoPublicId = "inst-2",
            tipoReferencia = TipoReferenciaSaldoVoucher.OBSERVADO_APOS_TRANSACAO,
            saldoCentavos = 45000L,
            deltaCentavos = null,
            instanteReferencia = inst,
            lancamentoPublicId = "lanc-1",
            criadoEm = inst,
            atualizadoEm = inst,
            excluidoEm = null,
        )
        val refDto = ref.toChangeDto()
        assertEquals("Observado", refDto.tipoReferencia)
        assertEquals(45000L, refDto.saldoCentavos)
        val refVolta = ReferenciaSaldoVoucherSnapshotDto(
            publicId = refDto.publicId,
            instrumentoPublicId = refDto.instrumentoPublicId,
            tipoReferencia = refDto.tipoReferencia,
            saldoCentavos = refDto.saldoCentavos,
            deltaCentavos = refDto.deltaCentavos,
            instanteReferencia = refDto.instanteReferencia,
            lancamentoPublicId = refDto.lancamentoPublicId,
            criadoEm = inst.toString(),
            atualizadoEm = inst.toString(),
        ).toEntity()
        assertEquals(ref, refVolta)
    }

    @Test
    fun `round trip F2 mapeia recarga programada voucher`() {
        val inst = Instant.parse("2026-11-10T12:00:00Z")
        val rec = RecargaProgramadaVoucherEntity(
            publicId = "rec-1",
            instrumentoPublicId = "inst-2",
            beneficio = BeneficioVoucher.VA,
            competenciaMes = LocalDate.of(2026, 11, 1),
            dataPrevista = LocalDate.of(2026, 11, 5),
            valorPrevistoCentavos = 60000L,
            status = StatusRecargaProgramada.SUBSTITUIDA,
            lancamentoPublicId = "lanc-1",
            criadoEm = inst,
            atualizadoEm = inst,
            excluidoEm = null,
        )
        val recDto = rec.toChangeDto()
        assertEquals("Substituida", recDto.status)
        val recVolta = RecargaProgramadaVoucherSnapshotDto(
            publicId = recDto.publicId,
            instrumentoPublicId = recDto.instrumentoPublicId,
            beneficio = CampoPresenca.de(recDto.beneficio),
            competenciaMes = recDto.competenciaMes,
            dataPrevista = recDto.dataPrevista,
            valorPrevistoCentavos = recDto.valorPrevistoCentavos,
            status = recDto.status,
            lancamentoPublicId = recDto.lancamentoPublicId,
            criadoEm = inst.toString(),
            atualizadoEm = inst.toString(),
        ).toEntity()
        assertEquals(rec, recVolta)
    }

    @Test
    fun `snapshot legado preserva instrumentoPublicId de assinatura quando ausente`() {
        val inst = Instant.parse("2026-11-10T12:00:00Z")
        val assinaturaLocal = AssinaturaEntity(
            publicId = "sub-1",
            estabelecimento = "Spotify",
            estabelecimentoNormalizado = "SPOTIFY",
            valorReferenciaCentavos = 2190L,
            ultimaCobranca = LocalDate.of(2026, 11, 1),
            proximaCobrancaEstimada = LocalDate.of(2026, 12, 1),
            status = StatusAssinatura.CONFIRMADA,
            criadoEm = inst,
            atualizadoEm = inst,
            excluidoEm = null,
            instrumentoPublicId = "inst-cartao",
        )
        val subLegada = AssinaturaSnapshotDto(
            publicId = "sub-1",
            estabelecimento = "Spotify",
            estabelecimentoNormalizado = "SPOTIFY",
            valorReferencia = 21.9,
            status = "Confirmada",
            criadoEm = inst.toString(),
            atualizadoEm = inst.plusSeconds(10).toString(),
        ).toEntity(assinaturaLocal)
        assertEquals("inst-cartao", subLegada.instrumentoPublicId)
    }

    @Test
    fun `snapshot legado preserva campos F2 e textoBruto de lancamento`() {
        val inst = Instant.parse("2026-11-10T12:00:00Z")
        val lancLocal = lancamentoEntity(textoBruto = TEXTO_BRUTO).copy(
            estabelecimentoNormalizado = "CLARO",
            beneficio = BeneficioVoucher.VR,
            saldoObservadoCentavos = 32000L,
        )
        val lancLegado = LancamentoSnapshotDto(
            publicId = "lancamento-1",
            valor = 37.90,
            dataHora = inst.toString(),
            tipo = "Despesa",
            status = "Confirmado",
            origem = "Notificacao",
            confianca = 1.0,
            criadoEm = inst.toString(),
            atualizadoEm = inst.plusSeconds(10).toString(),
        ).toEntity(lancLocal)
        assertEquals("CLARO", lancLegado.estabelecimentoNormalizado)
        assertEquals(BeneficioVoucher.VR, lancLegado.beneficio)
        assertEquals(32000L, lancLegado.saldoObservadoCentavos)
        assertEquals(TEXTO_BRUTO, lancLegado.textoBruto)
    }

    @Test
    fun `lancamento preserva contaPublicId no push e usa fallback no snapshot legado`() {
        val entidade = lancamentoEntity(textoBruto = null).copy(
            contaPublicId = "conta-nubank",
            instrumentoPublicId = null,
        )
        val change = entidade.toChangeDto()
        assertEquals("conta-nubank", change.contaPublicId)
        assertNull(change.instrumentoPublicId)

        val inst = Instant.parse("2026-11-10T12:00:00Z")
        val restaurado = LancamentoSnapshotDto(
            publicId = "lancamento-2",
            contaPublicId = null,
            instrumentoPublicId = "inst-1",
            valor = 50.0,
            dataHora = inst.toString(),
            tipo = "Despesa",
            status = "Confirmado",
            origem = "Manual",
            confianca = 1.0,
            criadoEm = inst.toString(),
            atualizadoEm = inst.toString(),
        ).toEntity(fallbackContaPublicId = "conta-fallback")
        assertEquals("conta-fallback", restaurado.contaPublicId)
    }

    private companion object {
        const val TEXTO_BRUTO = "Olá! Compra aprovada de R$ 37,90 em CLARO *31987905690 no dia 10/11 às 00:55"
    }
}
