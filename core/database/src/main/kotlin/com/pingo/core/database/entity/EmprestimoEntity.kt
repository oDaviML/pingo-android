package com.pingo.core.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.pingo.core.model.InstituicaoFinanceira
import com.pingo.core.model.emprestimo.ModalidadeEmprestimo
import com.pingo.core.model.emprestimo.StatusEmprestimo
import java.time.Instant
import java.time.LocalDate

@Entity(
    tableName = "emprestimos",
    foreignKeys = [
        ForeignKey(
            entity = ContaEntity::class,
            parentColumns = ["publicId"],
            childColumns = ["contaPublicId"],
            onDelete = ForeignKey.NO_ACTION,
        ),
    ],
    indices = [
        Index("contaPublicId"),
        Index("status"),
        Index("atualizadoEm"),
        Index("excluidoEm"),
    ],
)
data class EmprestimoEntity(
    @PrimaryKey val publicId: String,
    val instituicao: InstituicaoFinanceira,
    val instituicaoNomeLivre: String?,
    val apelido: String,
    val modalidade: ModalidadeEmprestimo,
    val contaPublicId: String?,
    val valorLiberadoLiquidoCentavos: Long,
    val iofCentavos: Long,
    val valorTotalFinanciadoCentavos: Long,
    val totalParcelas: Int,
    val valorParcelaCentavos: Long,
    val jurosMensalPercentual: Double,
    val cetMensalPercentual: Double,
    val dataContratacao: LocalDate,
    val dataPrimeiraParcela: LocalDate,
    val diaVencimento: Int,
    val descontoEmFolha: Boolean,
    val status: StatusEmprestimo,
    val observacao: String?,
    val criadoEm: Instant,
    val atualizadoEm: Instant,
    val excluidoEm: Instant?,
)
