package com.pingo.core.database

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

object PingoMigrations {
    val MIGRACAO_1_2: Migration = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE lancamentos ADD COLUMN textoBruto TEXT")
        }
    }

    val MIGRACAO_2_3: Migration = object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(CREATE_LANCAMENTOS_V3)
            db.execSQL(COPIA_LANCAMENTOS_V2)
            db.execSQL("DROP TABLE lancamentos")
            db.execSQL("ALTER TABLE lancamentos_novo RENAME TO lancamentos")
            INDICES_LANCAMENTOS.forEach(db::execSQL)
        }
    }

    val MIGRACAO_3_4: Migration = object : Migration(3, 4) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE lancamentos ADD COLUMN tipoSemTransferencia TEXT")
        }
    }

    val MIGRACAO_4_5: Migration = object : Migration(4, 5) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE instrumentos ADD COLUMN arquivadoPorCascata INTEGER NOT NULL DEFAULT 0")
        }
    }

    val MIGRACAO_5_6: Migration = object : Migration(5, 6) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(CREATE_CONFIGURACOES_CARTAO_V6)
            INDICES_CONFIGURACOES_CARTAO.forEach(db::execSQL)

            db.execSQL(CREATE_REFERENCIAS_SALDO_VOUCHER_V6)
            INDICES_REFERENCIAS_SALDO_VOUCHER.forEach(db::execSQL)

            db.execSQL(CREATE_RECARGAS_PROGRAMADAS_VOUCHER_V6)
            INDICES_RECARGAS_PROGRAMADAS_VOUCHER.forEach(db::execSQL)

            db.execSQL(
                "ALTER TABLE assinaturas ADD COLUMN instrumentoPublicId TEXT " +
                    "REFERENCES instrumentos(publicId) ON UPDATE NO ACTION ON DELETE NO ACTION",
            )
            INDICES_ASSINATURAS_V6.forEach(db::execSQL)

            db.execSQL("ALTER TABLE lancamentos ADD COLUMN estabelecimentoNormalizado TEXT")
            db.execSQL("ALTER TABLE lancamentos ADD COLUMN beneficio TEXT")
            db.execSQL("ALTER TABLE lancamentos ADD COLUMN saldoObservadoCentavos INTEGER")
            INDICES_LANCAMENTOS_V6.forEach(db::execSQL)
        }
    }

    val MIGRACAO_6_7: Migration = object : Migration(6, 7) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "ALTER TABLE lancamentos ADD COLUMN contaPublicId TEXT " +
                    "REFERENCES contas(publicId) ON UPDATE NO ACTION ON DELETE NO ACTION",
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_lancamentos_contaPublicId` ON `lancamentos` (`contaPublicId`)")
            db.execSQL(
                "UPDATE `lancamentos` SET `contaPublicId` = " +
                    "(SELECT `contaPublicId` FROM `instrumentos` WHERE `instrumentos`.`publicId` = `lancamentos`.`instrumentoPublicId`) " +
                    "WHERE `instrumentoPublicId` IS NOT NULL AND `contaPublicId` IS NULL",
            )
            db.execSQL("ALTER TABLE instrumentos ADD COLUMN regraDiaRecarga TEXT")
            db.execSQL(CREATE_RECORRENCIAS_V7)
            INDICES_RECORRENCIAS_V7.forEach(db::execSQL)
            db.execSQL(CREATE_OCORRENCIAS_RECORRENCIA_V7)
            INDICES_OCORRENCIAS_RECORRENCIA_V7.forEach(db::execSQL)
        }
    }

    val MIGRACAO_7_8: Migration = object : Migration(7, 8) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(CREATE_EMPRESTIMOS_V8)
            INDICES_EMPRESTIMOS_V8.forEach(db::execSQL)
            db.execSQL(CREATE_PARCELAS_EMPRESTIMO_V8)
            INDICES_PARCELAS_EMPRESTIMO_V8.forEach(db::execSQL)
            db.execSQL(
                "ALTER TABLE lancamentos ADD COLUMN emprestimoPublicId TEXT " +
                    "REFERENCES emprestimos(publicId) ON UPDATE NO ACTION ON DELETE NO ACTION",
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_lancamentos_emprestimoPublicId` ON `lancamentos` (`emprestimoPublicId`)")
            db.execSQL("ALTER TABLE lancamentos ADD COLUMN classificacaoFinanceira TEXT")
        }
    }

    private const val CREATE_LANCAMENTOS_V3 = """
        CREATE TABLE IF NOT EXISTS `lancamentos_novo` (
            `publicId` TEXT NOT NULL,
            `instrumentoPublicId` TEXT,
            `categoriaPublicId` TEXT,
            `faturaPublicId` TEXT,
            `assinaturaPublicId` TEXT,
            `compraPaiPublicId` TEXT,
            `estornoDePublicId` TEXT,
            `transferenciaId` TEXT,
            `valorCentavos` INTEGER NOT NULL,
            `dataHora` INTEGER NOT NULL,
            `tipo` TEXT NOT NULL,
            `estabelecimento` TEXT,
            `status` TEXT NOT NULL,
            `origem` TEXT NOT NULL,
            `instituicaoOrigem` TEXT,
            `confianca` REAL NOT NULL,
            `motivoPendencia` TEXT,
            `hashDuplicata` TEXT,
            `observacao` TEXT,
            `parcelaNumero` INTEGER NOT NULL,
            `totalParcelas` INTEGER NOT NULL,
            `valorTotalCompraCentavos` INTEGER,
            `criadoEm` INTEGER NOT NULL,
            `atualizadoEm` INTEGER NOT NULL,
            `excluidoEm` INTEGER,
            `textoBruto` TEXT,
            PRIMARY KEY(`publicId`),
            FOREIGN KEY(`instrumentoPublicId`) REFERENCES `instrumentos`(`publicId`) ON UPDATE NO ACTION ON DELETE NO ACTION,
            FOREIGN KEY(`categoriaPublicId`) REFERENCES `categorias`(`publicId`) ON UPDATE NO ACTION ON DELETE NO ACTION,
            FOREIGN KEY(`faturaPublicId`) REFERENCES `faturas`(`publicId`) ON UPDATE NO ACTION ON DELETE NO ACTION,
            FOREIGN KEY(`assinaturaPublicId`) REFERENCES `assinaturas`(`publicId`) ON UPDATE NO ACTION ON DELETE NO ACTION,
            FOREIGN KEY(`compraPaiPublicId`) REFERENCES `lancamentos`(`publicId`) ON UPDATE NO ACTION ON DELETE NO ACTION,
            FOREIGN KEY(`estornoDePublicId`) REFERENCES `lancamentos`(`publicId`) ON UPDATE NO ACTION ON DELETE NO ACTION
        )
    """

    private const val COPIA_LANCAMENTOS_V2 = """
        INSERT INTO `lancamentos_novo` (
            `publicId`, `instrumentoPublicId`, `categoriaPublicId`, `faturaPublicId`, `assinaturaPublicId`,
            `compraPaiPublicId`, `estornoDePublicId`, `transferenciaId`, `valorCentavos`, `dataHora`, `tipo`,
            `estabelecimento`, `status`, `origem`, `confianca`, `motivoPendencia`, `hashDuplicata`, `observacao`,
            `parcelaNumero`, `totalParcelas`, `valorTotalCompraCentavos`, `criadoEm`, `atualizadoEm`, `excluidoEm`,
            `textoBruto`
        )
        SELECT
            `publicId`, `instrumentoPublicId`, `categoriaPublicId`, `faturaPublicId`, `assinaturaPublicId`,
            `compraPaiPublicId`, `estornoDePublicId`, `transferenciaId`, `valorCentavos`, `dataHora`, `tipo`,
            `estabelecimento`, `status`, `origem`, `confianca`, `motivoPendencia`, `hashDuplicata`, `observacao`,
            `parcelaNumero`, `totalParcelas`, `valorTotalCompraCentavos`, `criadoEm`, `atualizadoEm`, `excluidoEm`,
            `textoBruto`
        FROM `lancamentos`
    """

    private val INDICES_LANCAMENTOS = listOf(
        "CREATE INDEX IF NOT EXISTS `index_lancamentos_instrumentoPublicId` ON `lancamentos` (`instrumentoPublicId`)",
        "CREATE INDEX IF NOT EXISTS `index_lancamentos_categoriaPublicId` ON `lancamentos` (`categoriaPublicId`)",
        "CREATE INDEX IF NOT EXISTS `index_lancamentos_faturaPublicId` ON `lancamentos` (`faturaPublicId`)",
        "CREATE INDEX IF NOT EXISTS `index_lancamentos_assinaturaPublicId` ON `lancamentos` (`assinaturaPublicId`)",
        "CREATE INDEX IF NOT EXISTS `index_lancamentos_compraPaiPublicId` ON `lancamentos` (`compraPaiPublicId`)",
        "CREATE INDEX IF NOT EXISTS `index_lancamentos_estornoDePublicId` ON `lancamentos` (`estornoDePublicId`)",
        "CREATE INDEX IF NOT EXISTS `index_lancamentos_dataHora` ON `lancamentos` (`dataHora`)",
        "CREATE INDEX IF NOT EXISTS `index_lancamentos_atualizadoEm` ON `lancamentos` (`atualizadoEm`)",
        "CREATE INDEX IF NOT EXISTS `index_lancamentos_excluidoEm` ON `lancamentos` (`excluidoEm`)",
        "CREATE INDEX IF NOT EXISTS `index_lancamentos_hashDuplicata` ON `lancamentos` (`hashDuplicata`)",
    )

    private const val CREATE_CONFIGURACOES_CARTAO_V6 = """
        CREATE TABLE IF NOT EXISTS `configuracoes_cartao` (
            `publicId` TEXT NOT NULL,
            `instrumentoPublicId` TEXT NOT NULL,
            `vigenciaInicio` INTEGER NOT NULL,
            `fechamentoDia` INTEGER,
            `vencimentoDia` INTEGER,
            `criadoEm` INTEGER NOT NULL,
            `atualizadoEm` INTEGER NOT NULL,
            `excluidoEm` INTEGER,
            PRIMARY KEY(`publicId`),
            FOREIGN KEY(`instrumentoPublicId`) REFERENCES `instrumentos`(`publicId`) ON UPDATE NO ACTION ON DELETE NO ACTION
        )
    """

    private val INDICES_CONFIGURACOES_CARTAO = listOf(
        "CREATE INDEX IF NOT EXISTS `index_configuracoes_cartao_instrumentoPublicId` ON `configuracoes_cartao` (`instrumentoPublicId`)",
        "CREATE INDEX IF NOT EXISTS `index_configuracoes_cartao_instrumentoPublicId_vigenciaInicio` " +
            "ON `configuracoes_cartao` (`instrumentoPublicId`, `vigenciaInicio`)",
        "CREATE INDEX IF NOT EXISTS `index_configuracoes_cartao_atualizadoEm` ON `configuracoes_cartao` (`atualizadoEm`)",
        "CREATE INDEX IF NOT EXISTS `index_configuracoes_cartao_excluidoEm` ON `configuracoes_cartao` (`excluidoEm`)",
    )

    private const val CREATE_REFERENCIAS_SALDO_VOUCHER_V6 = """
        CREATE TABLE IF NOT EXISTS `referencias_saldo_voucher` (
            `publicId` TEXT NOT NULL,
            `instrumentoPublicId` TEXT NOT NULL,
            `tipoReferencia` TEXT NOT NULL,
            `saldoCentavos` INTEGER NOT NULL,
            `deltaCentavos` INTEGER,
            `instanteReferencia` INTEGER NOT NULL,
            `lancamentoPublicId` TEXT,
            `criadoEm` INTEGER NOT NULL,
            `atualizadoEm` INTEGER NOT NULL,
            `excluidoEm` INTEGER,
            PRIMARY KEY(`publicId`),
            FOREIGN KEY(`instrumentoPublicId`) REFERENCES `instrumentos`(`publicId`) ON UPDATE NO ACTION ON DELETE NO ACTION,
            FOREIGN KEY(`lancamentoPublicId`) REFERENCES `lancamentos`(`publicId`) ON UPDATE NO ACTION ON DELETE NO ACTION
        )
    """

    private val INDICES_REFERENCIAS_SALDO_VOUCHER = listOf(
        "CREATE INDEX IF NOT EXISTS `index_referencias_saldo_voucher_instrumentoPublicId` " +
            "ON `referencias_saldo_voucher` (`instrumentoPublicId`)",
        "CREATE INDEX IF NOT EXISTS `index_referencias_saldo_voucher_lancamentoPublicId` " +
            "ON `referencias_saldo_voucher` (`lancamentoPublicId`)",
        "CREATE INDEX IF NOT EXISTS `index_referencias_saldo_voucher_instrumentoPublicId_instanteReferencia` " +
            "ON `referencias_saldo_voucher` (`instrumentoPublicId`, `instanteReferencia`)",
        "CREATE INDEX IF NOT EXISTS `index_referencias_saldo_voucher_atualizadoEm` ON `referencias_saldo_voucher` (`atualizadoEm`)",
        "CREATE INDEX IF NOT EXISTS `index_referencias_saldo_voucher_excluidoEm` ON `referencias_saldo_voucher` (`excluidoEm`)",
    )

    private const val CREATE_RECARGAS_PROGRAMADAS_VOUCHER_V6 = """
        CREATE TABLE IF NOT EXISTS `recargas_programadas_voucher` (
            `publicId` TEXT NOT NULL,
            `instrumentoPublicId` TEXT NOT NULL,
            `beneficio` TEXT,
            `competenciaMes` INTEGER NOT NULL,
            `dataPrevista` INTEGER NOT NULL,
            `valorPrevistoCentavos` INTEGER NOT NULL,
            `status` TEXT NOT NULL,
            `lancamentoPublicId` TEXT,
            `criadoEm` INTEGER NOT NULL,
            `atualizadoEm` INTEGER NOT NULL,
            `excluidoEm` INTEGER,
            PRIMARY KEY(`publicId`),
            FOREIGN KEY(`instrumentoPublicId`) REFERENCES `instrumentos`(`publicId`) ON UPDATE NO ACTION ON DELETE NO ACTION,
            FOREIGN KEY(`lancamentoPublicId`) REFERENCES `lancamentos`(`publicId`) ON UPDATE NO ACTION ON DELETE NO ACTION
        )
    """

    private val INDICES_RECARGAS_PROGRAMADAS_VOUCHER = listOf(
        "CREATE INDEX IF NOT EXISTS `index_recargas_programadas_voucher_instrumentoPublicId` " +
            "ON `recargas_programadas_voucher` (`instrumentoPublicId`)",
        "CREATE INDEX IF NOT EXISTS `index_recargas_programadas_voucher_lancamentoPublicId` " +
            "ON `recargas_programadas_voucher` (`lancamentoPublicId`)",
        "CREATE INDEX IF NOT EXISTS `index_recargas_programadas_voucher_instrumentoPublicId_competenciaMes` " +
            "ON `recargas_programadas_voucher` (`instrumentoPublicId`, `competenciaMes`)",
        "CREATE INDEX IF NOT EXISTS `index_recargas_programadas_voucher_atualizadoEm` ON `recargas_programadas_voucher` (`atualizadoEm`)",
        "CREATE INDEX IF NOT EXISTS `index_recargas_programadas_voucher_excluidoEm` ON `recargas_programadas_voucher` (`excluidoEm`)",
    )

    private val INDICES_ASSINATURAS_V6 = listOf(
        "CREATE INDEX IF NOT EXISTS `index_assinaturas_instrumentoPublicId` ON `assinaturas` (`instrumentoPublicId`)",
        "CREATE INDEX IF NOT EXISTS `index_assinaturas_instrumentoPublicId_estabelecimentoNormalizado` " +
            "ON `assinaturas` (`instrumentoPublicId`, `estabelecimentoNormalizado`)",
    )

    private val INDICES_LANCAMENTOS_V6 = listOf(
        "CREATE INDEX IF NOT EXISTS `index_lancamentos_excluidoEm_status_tipo_dataHora` " +
            "ON `lancamentos` (`excluidoEm`, `status`, `tipo`, `dataHora`)",
        "CREATE INDEX IF NOT EXISTS `index_lancamentos_estabelecimentoNormalizado` ON `lancamentos` (`estabelecimentoNormalizado`)",
    )

    private const val CREATE_RECORRENCIAS_V7 = """
        CREATE TABLE IF NOT EXISTS `recorrencias` (
            `publicId` TEXT NOT NULL,
            `descricao` TEXT NOT NULL,
            `descricaoNormalizada` TEXT NOT NULL,
            `tipo` TEXT NOT NULL,
            `valorPrevistoCentavos` INTEGER NOT NULL,
            `contaPublicId` TEXT NOT NULL,
            `instrumentoPublicId` TEXT,
            `categoriaPublicId` TEXT,
            `regraDia` TEXT NOT NULL,
            `diaReferencia` INTEGER,
            `modo` TEXT NOT NULL,
            `ativa` INTEGER NOT NULL,
            `dataInicio` INTEGER NOT NULL,
            `dataFim` INTEGER,
            `criadoEm` INTEGER NOT NULL,
            `atualizadoEm` INTEGER NOT NULL,
            `excluidoEm` INTEGER,
            PRIMARY KEY(`publicId`),
            FOREIGN KEY(`contaPublicId`) REFERENCES `contas`(`publicId`) ON UPDATE NO ACTION ON DELETE NO ACTION,
            FOREIGN KEY(`instrumentoPublicId`) REFERENCES `instrumentos`(`publicId`) ON UPDATE NO ACTION ON DELETE NO ACTION,
            FOREIGN KEY(`categoriaPublicId`) REFERENCES `categorias`(`publicId`) ON UPDATE NO ACTION ON DELETE NO ACTION
        )
    """

    private val INDICES_RECORRENCIAS_V7 = listOf(
        "CREATE INDEX IF NOT EXISTS `index_recorrencias_contaPublicId` ON `recorrencias` (`contaPublicId`)",
        "CREATE INDEX IF NOT EXISTS `index_recorrencias_instrumentoPublicId` ON `recorrencias` (`instrumentoPublicId`)",
        "CREATE INDEX IF NOT EXISTS `index_recorrencias_categoriaPublicId` ON `recorrencias` (`categoriaPublicId`)",
        "CREATE INDEX IF NOT EXISTS `index_recorrencias_ativa` ON `recorrencias` (`ativa`)",
        "CREATE INDEX IF NOT EXISTS `index_recorrencias_atualizadoEm` ON `recorrencias` (`atualizadoEm`)",
        "CREATE INDEX IF NOT EXISTS `index_recorrencias_excluidoEm` ON `recorrencias` (`excluidoEm`)",
    )

    private const val CREATE_OCORRENCIAS_RECORRENCIA_V7 = """
        CREATE TABLE IF NOT EXISTS `ocorrencias_recorrencia` (
            `publicId` TEXT NOT NULL,
            `recorrenciaPublicId` TEXT NOT NULL,
            `competenciaMes` INTEGER NOT NULL,
            `dataPrevista` INTEGER NOT NULL,
            `valorPrevistoCentavos` INTEGER NOT NULL,
            `status` TEXT NOT NULL,
            `lancamentoPublicId` TEXT,
            `criadoEm` INTEGER NOT NULL,
            `atualizadoEm` INTEGER NOT NULL,
            `excluidoEm` INTEGER,
            PRIMARY KEY(`publicId`),
            FOREIGN KEY(`recorrenciaPublicId`) REFERENCES `recorrencias`(`publicId`) ON UPDATE NO ACTION ON DELETE NO ACTION,
            FOREIGN KEY(`lancamentoPublicId`) REFERENCES `lancamentos`(`publicId`) ON UPDATE NO ACTION ON DELETE NO ACTION
        )
    """

    private val INDICES_OCORRENCIAS_RECORRENCIA_V7 = listOf(
        "CREATE INDEX IF NOT EXISTS `index_ocorrencias_recorrencia_recorrenciaPublicId` " +
            "ON `ocorrencias_recorrencia` (`recorrenciaPublicId`)",
        "CREATE INDEX IF NOT EXISTS `index_ocorrencias_recorrencia_lancamentoPublicId` " +
            "ON `ocorrencias_recorrencia` (`lancamentoPublicId`)",
        "CREATE INDEX IF NOT EXISTS `index_ocorrencias_recorrencia_recorrenciaPublicId_competenciaMes` " +
            "ON `ocorrencias_recorrencia` (`recorrenciaPublicId`, `competenciaMes`)",
        "CREATE INDEX IF NOT EXISTS `index_ocorrencias_recorrencia_status` ON `ocorrencias_recorrencia` (`status`)",
        "CREATE INDEX IF NOT EXISTS `index_ocorrencias_recorrencia_atualizadoEm` ON `ocorrencias_recorrencia` (`atualizadoEm`)",
        "CREATE INDEX IF NOT EXISTS `index_ocorrencias_recorrencia_excluidoEm` ON `ocorrencias_recorrencia` (`excluidoEm`)",
    )

    private const val CREATE_EMPRESTIMOS_V8 = """
        CREATE TABLE IF NOT EXISTS `emprestimos` (
            `publicId` TEXT NOT NULL,
            `instituicao` TEXT NOT NULL,
            `instituicaoNomeLivre` TEXT,
            `apelido` TEXT NOT NULL,
            `modalidade` TEXT NOT NULL,
            `contaPublicId` TEXT,
            `valorLiberadoLiquidoCentavos` INTEGER NOT NULL,
            `iofCentavos` INTEGER NOT NULL,
            `valorTotalFinanciadoCentavos` INTEGER NOT NULL,
            `totalParcelas` INTEGER NOT NULL,
            `valorParcelaCentavos` INTEGER NOT NULL,
            `jurosMensalPercentual` REAL NOT NULL,
            `cetMensalPercentual` REAL NOT NULL,
            `dataContratacao` INTEGER NOT NULL,
            `dataPrimeiraParcela` INTEGER NOT NULL,
            `diaVencimento` INTEGER NOT NULL,
            `descontoEmFolha` INTEGER NOT NULL,
            `status` TEXT NOT NULL,
            `observacao` TEXT,
            `criadoEm` INTEGER NOT NULL,
            `atualizadoEm` INTEGER NOT NULL,
            `excluidoEm` INTEGER,
            PRIMARY KEY(`publicId`),
            FOREIGN KEY(`contaPublicId`) REFERENCES `contas`(`publicId`) ON UPDATE NO ACTION ON DELETE NO ACTION
        )
    """

    private val INDICES_EMPRESTIMOS_V8 = listOf(
        "CREATE INDEX IF NOT EXISTS `index_emprestimos_contaPublicId` ON `emprestimos` (`contaPublicId`)",
        "CREATE INDEX IF NOT EXISTS `index_emprestimos_status` ON `emprestimos` (`status`)",
        "CREATE INDEX IF NOT EXISTS `index_emprestimos_atualizadoEm` ON `emprestimos` (`atualizadoEm`)",
        "CREATE INDEX IF NOT EXISTS `index_emprestimos_excluidoEm` ON `emprestimos` (`excluidoEm`)",
    )

    private const val CREATE_PARCELAS_EMPRESTIMO_V8 = """
        CREATE TABLE IF NOT EXISTS `parcelas_emprestimo` (
            `publicId` TEXT NOT NULL,
            `emprestimoPublicId` TEXT NOT NULL,
            `numeroParcela` INTEGER NOT NULL,
            `dataVencimento` INTEGER NOT NULL,
            `valorNominalCentavos` INTEGER NOT NULL,
            `valorPagoCentavos` INTEGER,
            `descontoObtidoCentavos` INTEGER,
            `status` TEXT NOT NULL,
            `dataPagamento` INTEGER,
            `statusConferenciaFolha` TEXT NOT NULL,
            `lancamentoPublicId` TEXT,
            `criadoEm` INTEGER NOT NULL,
            `atualizadoEm` INTEGER NOT NULL,
            `excluidoEm` INTEGER,
            PRIMARY KEY(`publicId`),
            FOREIGN KEY(`emprestimoPublicId`) REFERENCES `emprestimos`(`publicId`) ON UPDATE NO ACTION ON DELETE NO ACTION,
            FOREIGN KEY(`lancamentoPublicId`) REFERENCES `lancamentos`(`publicId`) ON UPDATE NO ACTION ON DELETE NO ACTION
        )
    """

    private val INDICES_PARCELAS_EMPRESTIMO_V8 = listOf(
        "CREATE INDEX IF NOT EXISTS `index_parcelas_emprestimo_emprestimoPublicId` ON `parcelas_emprestimo` (`emprestimoPublicId`)",
        "CREATE INDEX IF NOT EXISTS `index_parcelas_emprestimo_lancamentoPublicId` ON `parcelas_emprestimo` (`lancamentoPublicId`)",
        "CREATE INDEX IF NOT EXISTS `index_parcelas_emprestimo_emprestimoPublicId_numeroParcela` " +
            "ON `parcelas_emprestimo` (`emprestimoPublicId`, `numeroParcela`)",
        "CREATE INDEX IF NOT EXISTS `index_parcelas_emprestimo_status` ON `parcelas_emprestimo` (`status`)",
        "CREATE INDEX IF NOT EXISTS `index_parcelas_emprestimo_dataVencimento` ON `parcelas_emprestimo` (`dataVencimento`)",
        "CREATE INDEX IF NOT EXISTS `index_parcelas_emprestimo_atualizadoEm` ON `parcelas_emprestimo` (`atualizadoEm`)",
        "CREATE INDEX IF NOT EXISTS `index_parcelas_emprestimo_excluidoEm` ON `parcelas_emprestimo` (`excluidoEm`)",
    )
}
