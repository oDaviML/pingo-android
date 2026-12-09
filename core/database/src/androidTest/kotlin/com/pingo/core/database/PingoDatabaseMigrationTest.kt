package com.pingo.core.database

import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PingoDatabaseMigrationTest {
    init {
        System.loadLibrary("sqlcipher")
    }

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        PingoDatabase::class.java,
        emptyList(),
        SupportOpenHelperFactory(PASSWORD.toByteArray()),
    )

    @After
    fun tearDown() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        context.deleteDatabase(DATABASE_NAME)
    }

    @Test
    fun schemaAtualConfereComOSchemaExportado() {
        val database = helper.createDatabase(DATABASE_NAME, PingoDatabase.VERSION)

        assertTrue(database.isOpen)
        database.close()
    }

    @Test
    fun migracaoDaVersao1Para2PreservaOsLancamentos() {
        helper.createDatabase(DATABASE_NAME, 1).use { database ->
            database.execSQL(INSERCAO_NA_VERSAO_1)
        }

        val migrado = helper.runMigrationsAndValidate(DATABASE_NAME, 2, true, PingoMigrations.MIGRACAO_1_2)

        migrado.query("SELECT publicId, valorCentavos, textoBruto FROM lancamentos").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("lancamento-1", cursor.getString(0))
            assertEquals(3790L, cursor.getLong(1))
            assertTrue(cursor.isNull(2))
        }
        migrado.close()
    }

    @Test
    fun migracaoDaVersao2Para3PreservaDadosEVinculos() {
        helper.createDatabase(DATABASE_NAME, 2).use { database ->
            database.execSQL(INSERCAO_NA_VERSAO_2_PAI)
            database.execSQL(INSERCAO_NA_VERSAO_2_FILHO)
        }

        val migrado = helper.runMigrationsAndValidate(DATABASE_NAME, 3, true, PingoMigrations.MIGRACAO_2_3)

        migrado
            .query(
                "SELECT publicId, instrumentoPublicId, compraPaiPublicId, textoBruto, excluidoEm, instituicaoOrigem " +
                    "FROM lancamentos ORDER BY publicId",
            )
            .use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("lancamento-1", cursor.getString(0))
                assertEquals("instrumento-1", cursor.getString(1))
                assertTrue(cursor.isNull(2))
                assertEquals("texto do pai", cursor.getString(3))
                assertTrue(cursor.isNull(4))
                assertTrue(cursor.isNull(5))

                assertTrue(cursor.moveToNext())
                assertEquals("lancamento-2", cursor.getString(0))
                assertEquals("instrumento-1", cursor.getString(1))
                assertEquals("lancamento-1", cursor.getString(2))
                assertTrue(cursor.isNull(3))
                assertTrue(!cursor.isNull(4))
            }

        val indices = mutableListOf<String>()
        migrado.query("SELECT name FROM sqlite_master WHERE type = 'index' AND tbl_name = 'lancamentos'").use { cursor ->
            while (cursor.moveToNext()) {
                indices.add(cursor.getString(0))
            }
        }

        assertTrue(indices.containsAll(INDICES_DE_LANCAMENTOS))

        migrado.close()
    }

    @Test
    fun migracaoDaVersao3Para4PreservaTransferenciasELegadosSemInventarDirecao() {
        helper.createDatabase(DATABASE_NAME, 3).use { database ->
            database.execSQL(INSERCAO_NA_VERSAO_3_TRANSFERENCIA)
            database.execSQL(INSERCAO_NA_VERSAO_3_LEGADO)
        }

        val migrado = helper.runMigrationsAndValidate(DATABASE_NAME, 4, true, PingoMigrations.MIGRACAO_3_4)

        migrado
            .query("SELECT publicId, tipo, transferenciaId, tipoSemTransferencia FROM lancamentos ORDER BY publicId")
            .use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("lancamento-legado", cursor.getString(0))
                assertEquals("DESPESA", cursor.getString(1))
                assertTrue(cursor.isNull(2))
                assertTrue(cursor.isNull(3))

                assertTrue(cursor.moveToNext())
                assertEquals("lancamento-transferencia", cursor.getString(0))
                assertEquals("TRANSFERENCIA", cursor.getString(1))
                assertEquals("transferencia-1", cursor.getString(2))
                assertTrue(cursor.isNull(3))
            }

        migrado.close()
    }

    @Test
    fun migracaoDaVersao4Para5PreservaInstrumentosELegadosSemCascata() {
        helper.createDatabase(DATABASE_NAME, 4).use { database ->
            database.execSQL(INSERCAO_NA_VERSAO_4_CONTA)
            database.execSQL(INSERCAO_NA_VERSAO_4_INSTRUMENTO)
        }

        val migrado = helper.runMigrationsAndValidate(DATABASE_NAME, 5, true, PingoMigrations.MIGRACAO_4_5)

        migrado
            .query(
                "SELECT publicId, contaPublicId, tipo, apelido, ultimosDigitos, arquivado, arquivadoPorCascata, " +
                    "fechamentoDia, vencimentoDia, limiteCreditoCentavos, criadoEm FROM instrumentos",
            )
            .use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("instrumento-credito", cursor.getString(0))
                assertEquals("conta-1", cursor.getString(1))
                assertEquals("CREDITO", cursor.getString(2))
                assertEquals("Cartão", cursor.getString(3))
                assertEquals("1084", cursor.getString(4))
                assertEquals(1, cursor.getInt(5))
                assertEquals(0, cursor.getInt(6))
                assertEquals(5, cursor.getInt(7))
                assertEquals(12, cursor.getInt(8))
                assertEquals(500000L, cursor.getLong(9))
                assertEquals(1762788000000L, cursor.getLong(10))
                assertFalse(cursor.moveToNext())
            }

        migrado.close()
    }

    @Test
    fun cadeiaDaVersao1Para5PreservaDadosEVinculos() {
        helper.createDatabase(DATABASE_NAME, 1).use { database ->
            database.execSQL(INSERCAO_NA_VERSAO_1)
            database.execSQL(INSERCAO_NA_VERSAO_1_FILHO)
        }

        val migrado = helper.runMigrationsAndValidate(
            DATABASE_NAME,
            PingoDatabase.VERSION,
            true,
            PingoMigrations.MIGRACAO_1_2,
            PingoMigrations.MIGRACAO_2_3,
            PingoMigrations.MIGRACAO_3_4,
            PingoMigrations.MIGRACAO_4_5,
            PingoMigrations.MIGRACAO_5_6,
            PingoMigrations.MIGRACAO_6_7,
            PingoMigrations.MIGRACAO_7_8,
        )

        migrado
            .query(
                "SELECT publicId, instrumentoPublicId, compraPaiPublicId, textoBruto, tipoSemTransferencia " +
                    "FROM lancamentos ORDER BY publicId",
            )
            .use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("lancamento-1", cursor.getString(0))
                assertEquals("instrumento-1", cursor.getString(1))
                assertTrue(cursor.isNull(2))
                assertTrue(cursor.isNull(3))
                assertTrue(cursor.isNull(4))

                assertTrue(cursor.moveToNext())
                assertEquals("lancamento-3", cursor.getString(0))
                assertEquals("lancamento-1", cursor.getString(2))
                assertTrue(cursor.isNull(4))
            }

        migrado.close()
    }

    @Test
    fun migracaoDaVersao5Para6PreservaDadosLegadosEAdicionaTabelasF2() {
        helper.createDatabase(DATABASE_NAME, 5).use { database ->
            database.execSQL(INSERCAO_NA_VERSAO_4_CONTA)
            database.execSQL(INSERCAO_NA_VERSAO_5_CARTAO_INCOMPLETO)
            database.execSQL(INSERCAO_NA_VERSAO_5_VOUCHER)
            database.execSQL(INSERCAO_NA_VERSAO_5_ASSINATURA_LEGADA)
            database.execSQL(INSERCAO_NA_VERSAO_5_LANCAMENTO_COM_ASSINATURA)
        }

        val migrado = helper.runMigrationsAndValidate(
            DATABASE_NAME,
            6,
            true,
            PingoMigrations.MIGRACAO_5_6,
        )

        migrado
            .query(
                "SELECT publicId, fechamentoDia, vencimentoDia FROM instrumentos WHERE publicId = 'inst-credito-incompleto'",
            )
            .use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertTrue(cursor.isNull(1))
                assertTrue(cursor.isNull(2))
            }

        migrado
            .query(
                "SELECT publicId, instrumentoPublicId, estabelecimentoNormalizado FROM assinaturas WHERE publicId = 'assinatura-legada'",
            )
            .use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("assinatura-legada", cursor.getString(0))
                assertTrue(cursor.isNull(1))
                assertEquals("SPOTIFY", cursor.getString(2))
            }

        migrado
            .query(
                "SELECT publicId, assinaturaPublicId, estabelecimentoNormalizado, beneficio, saldoObservadoCentavos " +
                    "FROM lancamentos WHERE publicId = 'lanc-legado-sub'",
            )
            .use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("assinatura-legada", cursor.getString(1))
                assertTrue(cursor.isNull(2))
                assertTrue(cursor.isNull(3))
                assertTrue(cursor.isNull(4))
            }

        migrado.execSQL(
            """
            INSERT INTO configuracoes_cartao (
                publicId, instrumentoPublicId, vigenciaInicio, fechamentoDia, vencimentoDia,
                criadoEm, atualizadoEm, excluidoEm
            ) VALUES (
                'cfg-1', 'inst-credito-incompleto', 1762788000000, 10, 17,
                1762788000000, 1762788000000, NULL
            )
            """.trimIndent(),
        )
        migrado.execSQL(
            """
            INSERT INTO referencias_saldo_voucher (
                publicId, instrumentoPublicId, tipoReferencia, saldoCentavos, deltaCentavos,
                instanteReferencia, lancamentoPublicId, criadoEm, atualizadoEm, excluidoEm
            ) VALUES (
                'ref-1', 'inst-voucher', 'ABERTURA', 50000, NULL,
                1762788000000, NULL, 1762788000000, 1762788000000, NULL
            )
            """.trimIndent(),
        )
        migrado.execSQL(
            """
            INSERT INTO recargas_programadas_voucher (
                publicId, instrumentoPublicId, beneficio, competenciaMes, dataPrevista,
                valorPrevistoCentavos, status, lancamentoPublicId, criadoEm, atualizadoEm, excluidoEm
            ) VALUES (
                'rec-1', 'inst-voucher', 'VA', 21123, 21127,
                60000, 'PENDENTE', NULL, 1762788000000, 1762788000000, NULL
            )
            """.trimIndent(),
        )

        migrado.close()
    }

    @Test
    fun migracaoDaVersao6Para7FazBackfillDeContaECriaRecorrencias() {
        helper.createDatabase(DATABASE_NAME, 6).use { database ->
            database.execSQL(INSERCAO_NA_VERSAO_4_CONTA)
            database.execSQL(INSERCAO_NA_VERSAO_5_VOUCHER)
            database.execSQL(INSERCAO_NA_VERSAO_5_CARTAO_INCOMPLETO)
            database.execSQL(INSERCAO_NA_VERSAO_5_ASSINATURA_LEGADA)
            database.execSQL(INSERCAO_NA_VERSAO_5_LANCAMENTO_COM_ASSINATURA)
        }

        val migrado = helper.runMigrationsAndValidate(
            DATABASE_NAME,
            7,
            true,
            PingoMigrations.MIGRACAO_6_7,
        )

        migrado
            .query("SELECT publicId, contaPublicId, instrumentoPublicId FROM lancamentos WHERE publicId = 'lanc-legado-sub'")
            .use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("conta-1", cursor.getString(1))
                assertEquals("inst-credito-incompleto", cursor.getString(2))
            }

        migrado.execSQL(
            """
            INSERT INTO recorrencias (
                publicId, descricao, descricaoNormalizada, tipo, valorPrevistoCentavos,
                contaPublicId, instrumentoPublicId, categoriaPublicId, regraDia, diaReferencia,
                modo, ativa, dataInicio, dataFim, criadoEm, atualizadoEm, excluidoEm
            ) VALUES (
                'rec-teste', 'Salário', 'salario', 'RECEITA', 520000,
                'conta-1', NULL, NULL, 'DIA_UTIL', 5,
                'AUTOMATICA', 1, 21123, NULL, 1762788000000, 1762788000000, NULL
            )
            """.trimIndent(),
        )
        migrado.execSQL(
            """
            INSERT INTO ocorrencias_recorrencia (
                publicId, recorrenciaPublicId, competenciaMes, dataPrevista,
                valorPrevistoCentavos, status, lancamentoPublicId, criadoEm, atualizadoEm, excluidoEm
            ) VALUES (
                'oc-teste', 'rec-teste', 21123, 21129,
                520000, 'PENDENTE', NULL, 1762788000000, 1762788000000, NULL
            )
            """.trimIndent(),
        )

        migrado.close()
    }

    @Test
    fun migracaoDaVersao7Para8CriaEmprestimosEParcelas() {
        helper.createDatabase(DATABASE_NAME, 7).use { database ->
            database.execSQL(INSERCAO_NA_VERSAO_4_CONTA)
        }

        val migrado = helper.runMigrationsAndValidate(
            DATABASE_NAME,
            8,
            true,
            PingoMigrations.MIGRACAO_7_8,
        )

        migrado.execSQL(
            """
            INSERT INTO emprestimos (
                publicId, instituicao, instituicaoNomeLivre, apelido, modalidade, contaPublicId,
                valorLiberadoLiquidoCentavos, iofCentavos, valorTotalFinanciadoCentavos, totalParcelas,
                valorParcelaCentavos, jurosMensalPercentual, cetMensalPercentual, dataContratacao,
                dataPrimeiraParcela, diaVencimento, descontoEmFolha, status, observacao,
                criadoEm, atualizadoEm, excluidoEm
            ) VALUES (
                'emp-1', 'ITAU', NULL, 'Consignado CLT', 'CONSIGNADO_CLT', 'conta-1',
                1000000, 15000, 1260000, 24,
                52500, 1.79, 1.98, 21076,
                21162, 10, 1, 'ATIVO', NULL,
                1762788000000, 1762788000000, NULL
            )
            """.trimIndent(),
        )
        migrado.execSQL(
            """
            INSERT INTO parcelas_emprestimo (
                publicId, emprestimoPublicId, numeroParcela, dataVencimento, valorNominalCentavos,
                valorPagoCentavos, descontoObtidoCentavos, status, dataPagamento,
                statusConferenciaFolha, lancamentoPublicId, criadoEm, atualizadoEm, excluidoEm
            ) VALUES (
                'parc-1', 'emp-1', 1, 21162, 52500,
                NULL, NULL, 'PREVISTA', NULL,
                'PENDENTE_CONFERENCIA', NULL, 1762788000000, 1762788000000, NULL
            )
            """.trimIndent(),
        )

        migrado.close()
    }

    private companion object {
        const val DATABASE_NAME = "pingo-migration-test.db"
        const val PASSWORD = "pingo-test-password"
        const val INSERCAO_NA_VERSAO_1 = """
            INSERT INTO lancamentos (
                publicId, instrumentoPublicId, categoriaPublicId, faturaPublicId, assinaturaPublicId,
                compraPaiPublicId, estornoDePublicId, transferenciaId, valorCentavos, dataHora, tipo,
                estabelecimento, status, origem, confianca, motivoPendencia, hashDuplicata, observacao,
                parcelaNumero, totalParcelas, valorTotalCompraCentavos, criadoEm, atualizadoEm, excluidoEm
            ) VALUES (
                'lancamento-1', 'instrumento-1', NULL, NULL, NULL,
                NULL, NULL, NULL, 3790, 1762788000000, 'DESPESA',
                'LOJA', 'CONFIRMADO', 'NOTIFICACAO', 1.0, NULL, 'hash', NULL,
                1, 1, NULL, 1762788000000, 1762788000000, NULL
            )
        """
        const val INSERCAO_NA_VERSAO_1_FILHO = """
            INSERT INTO lancamentos (
                publicId, instrumentoPublicId, categoriaPublicId, faturaPublicId, assinaturaPublicId,
                compraPaiPublicId, estornoDePublicId, transferenciaId, valorCentavos, dataHora, tipo,
                estabelecimento, status, origem, confianca, motivoPendencia, hashDuplicata, observacao,
                parcelaNumero, totalParcelas, valorTotalCompraCentavos, criadoEm, atualizadoEm, excluidoEm
            ) VALUES (
                'lancamento-3', 'instrumento-1', NULL, NULL, NULL,
                'lancamento-1', NULL, NULL, 1795, 1762788000000, 'DESPESA',
                'LOJA', 'CONFIRMADO', 'NOTIFICACAO', 1.0, NULL, NULL, NULL,
                2, 2, NULL, 1762788000000, 1762788000000, NULL
            )
        """
        const val INSERCAO_NA_VERSAO_2_PAI = """
            INSERT INTO lancamentos (
                publicId, instrumentoPublicId, categoriaPublicId, faturaPublicId, assinaturaPublicId,
                compraPaiPublicId, estornoDePublicId, transferenciaId, valorCentavos, dataHora, tipo,
                estabelecimento, status, origem, confianca, motivoPendencia, hashDuplicata, observacao,
                parcelaNumero, totalParcelas, valorTotalCompraCentavos, criadoEm, atualizadoEm, excluidoEm,
                textoBruto
            ) VALUES (
                'lancamento-1', 'instrumento-1', NULL, NULL, NULL,
                NULL, NULL, NULL, 3790, 1762788000000, 'DESPESA',
                'LOJA', 'CONFIRMADO', 'NOTIFICACAO', 1.0, NULL, 'hash', NULL,
                1, 1, NULL, 1762788000000, 1762788000000, NULL,
                'texto do pai'
            )
        """
        const val INSERCAO_NA_VERSAO_2_FILHO = """
            INSERT INTO lancamentos (
                publicId, instrumentoPublicId, categoriaPublicId, faturaPublicId, assinaturaPublicId,
                compraPaiPublicId, estornoDePublicId, transferenciaId, valorCentavos, dataHora, tipo,
                estabelecimento, status, origem, confianca, motivoPendencia, hashDuplicata, observacao,
                parcelaNumero, totalParcelas, valorTotalCompraCentavos, criadoEm, atualizadoEm, excluidoEm,
                textoBruto
            ) VALUES (
                'lancamento-2', 'instrumento-1', NULL, NULL, NULL,
                'lancamento-1', NULL, NULL, 1795, 1762788000000, 'DESPESA',
                'LOJA', 'PENDENTE', 'NOTIFICACAO', 0.8, 'INSTRUMENTO_AMBIGUO', NULL, NULL,
                2, 2, NULL, 1762788000000, 1762788000000, 1762788000000,
                NULL
            )
        """
        const val INSERCAO_NA_VERSAO_3_TRANSFERENCIA = """
            INSERT INTO lancamentos (
                publicId, instrumentoPublicId, categoriaPublicId, faturaPublicId, assinaturaPublicId,
                compraPaiPublicId, estornoDePublicId, transferenciaId, valorCentavos, dataHora, tipo,
                estabelecimento, status, origem, instituicaoOrigem, confianca, motivoPendencia, hashDuplicata,
                observacao, parcelaNumero, totalParcelas, valorTotalCompraCentavos, criadoEm, atualizadoEm,
                excluidoEm, textoBruto
            ) VALUES (
                'lancamento-transferencia', 'instrumento-1', NULL, NULL, NULL,
                NULL, NULL, 'transferencia-1', 5000, 1762788000000, 'TRANSFERENCIA',
                NULL, 'CONFIRMADO', 'MANUAL', NULL, 1.0, NULL, NULL,
                NULL, 1, 1, NULL, 1762788000000, 1762788000000,
                NULL, NULL
            )
        """
        const val INSERCAO_NA_VERSAO_3_LEGADO = """
            INSERT INTO lancamentos (
                publicId, instrumentoPublicId, categoriaPublicId, faturaPublicId, assinaturaPublicId,
                compraPaiPublicId, estornoDePublicId, transferenciaId, valorCentavos, dataHora, tipo,
                estabelecimento, status, origem, instituicaoOrigem, confianca, motivoPendencia, hashDuplicata,
                observacao, parcelaNumero, totalParcelas, valorTotalCompraCentavos, criadoEm, atualizadoEm,
                excluidoEm, textoBruto
            ) VALUES (
                'lancamento-legado', 'instrumento-1', NULL, NULL, NULL,
                NULL, NULL, NULL, 3790, 1762788000000, 'DESPESA',
                'LOJA', 'CONFIRMADO', 'NOTIFICACAO', 'ITAU', 1.0, NULL, 'hash-legado',
                NULL, 1, 1, NULL, 1762788000000, 1762788000000,
                NULL, 'texto local'
            )
        """
        const val INSERCAO_NA_VERSAO_4_CONTA = """
            INSERT INTO contas (publicId, instituicao, apelido, tipo, arquivada, criadoEm, atualizadoEm, excluidoEm)
            VALUES ('conta-1', 'NUBANK', 'Nubank', 'CORRENTE', 0, 1762788000000, 1762788000000, NULL)
        """
        const val INSERCAO_NA_VERSAO_4_INSTRUMENTO = """
            INSERT INTO instrumentos (
                publicId, contaPublicId, tipo, apelido, ultimosDigitos, arquivado, fechamentoDia, vencimentoDia,
                beneficio, saldoCentavos, diaRecarga, valorRecargaCentavos, limiteCreditoCentavos,
                criadoEm, atualizadoEm, excluidoEm
            ) VALUES (
                'instrumento-credito', 'conta-1', 'CREDITO', 'Cartão', '1084', 1, 5, 12,
                NULL, NULL, NULL, NULL, 500000,
                1762788000000, 1762788000000, NULL
            )
        """
        val INDICES_DE_LANCAMENTOS = listOf(
            "index_lancamentos_instrumentoPublicId",
            "index_lancamentos_categoriaPublicId",
            "index_lancamentos_faturaPublicId",
            "index_lancamentos_assinaturaPublicId",
            "index_lancamentos_compraPaiPublicId",
            "index_lancamentos_estornoDePublicId",
            "index_lancamentos_dataHora",
            "index_lancamentos_atualizadoEm",
            "index_lancamentos_excluidoEm",
            "index_lancamentos_hashDuplicata",
        )
        const val INSERCAO_NA_VERSAO_5_CARTAO_INCOMPLETO = """
            INSERT INTO instrumentos (
                publicId, contaPublicId, tipo, apelido, ultimosDigitos, arquivado, fechamentoDia, vencimentoDia,
                beneficio, saldoCentavos, diaRecarga, valorRecargaCentavos, limiteCreditoCentavos,
                criadoEm, atualizadoEm, excluidoEm, arquivadoPorCascata
            ) VALUES (
                'inst-credito-incompleto', 'conta-1', 'CREDITO', 'Cartão Legado', '4321', 0, NULL, NULL,
                NULL, NULL, NULL, NULL, 500000,
                1762788000000, 1762788000000, NULL, 0
            )
        """
        const val INSERCAO_NA_VERSAO_5_VOUCHER = """
            INSERT INTO instrumentos (
                publicId, contaPublicId, tipo, apelido, ultimosDigitos, arquivado, fechamentoDia, vencimentoDia,
                beneficio, saldoCentavos, diaRecarga, valorRecargaCentavos, limiteCreditoCentavos,
                criadoEm, atualizadoEm, excluidoEm, arquivadoPorCascata
            ) VALUES (
                'inst-voucher', 'conta-1', 'VOUCHER', 'Caju VA', NULL, 0, NULL, NULL,
                'VA', 50000, 5, 60000, NULL,
                1762788000000, 1762788000000, NULL, 0
            )
        """
        const val INSERCAO_NA_VERSAO_5_ASSINATURA_LEGADA = """
            INSERT INTO assinaturas (
                publicId, estabelecimento, estabelecimentoNormalizado, valorReferenciaCentavos,
                ultimaCobranca, proximaCobrancaEstimada, status, criadoEm, atualizadoEm, excluidoEm
            ) VALUES (
                'assinatura-legada', 'Spotify', 'SPOTIFY', 2190,
                21092, 21123, 'CONFIRMADA', 1762788000000, 1762788000000, NULL
            )
        """
        const val INSERCAO_NA_VERSAO_5_LANCAMENTO_COM_ASSINATURA = """
            INSERT INTO lancamentos (
                publicId, instrumentoPublicId, categoriaPublicId, faturaPublicId, assinaturaPublicId,
                compraPaiPublicId, estornoDePublicId, transferenciaId, valorCentavos, dataHora, tipo,
                tipoSemTransferencia, estabelecimento, status, origem, instituicaoOrigem, confianca,
                motivoPendencia, hashDuplicata, observacao, parcelaNumero, totalParcelas,
                valorTotalCompraCentavos, criadoEm, atualizadoEm, excluidoEm, textoBruto
            ) VALUES (
                'lanc-legado-sub', 'inst-credito-incompleto', NULL, NULL, 'assinatura-legada',
                NULL, NULL, NULL, 2190, 1762788000000, 'DESPESA',
                NULL, 'Spotify', 'CONFIRMADO', 'MANUAL', 'NUBANK', 1.0,
                NULL, NULL, NULL, 1, 1,
                NULL, 1762788000000, 1762788000000, NULL, NULL
            )
        """
    }
}
