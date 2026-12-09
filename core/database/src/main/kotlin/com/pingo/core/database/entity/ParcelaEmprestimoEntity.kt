package com.pingo.core.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.pingo.core.model.emprestimo.StatusConferenciaFolha
import com.pingo.core.model.emprestimo.StatusParcelaEmprestimo
import java.time.Instant
import java.time.LocalDate

@Entity(
    tableName = "parcelas_emprestimo",
    foreignKeys = [
        ForeignKey(
            entity = EmprestimoEntity::class,
            parentColumns = ["publicId"],
            childColumns = ["emprestimoPublicId"],
            onDelete = ForeignKey.NO_ACTION,
        ),
        ForeignKey(
            entity = LancamentoEntity::class,
            parentColumns = ["publicId"],
            childColumns = ["lancamentoPublicId"],
            onDelete = ForeignKey.NO_ACTION,
        ),
    ],
    indices = [
        Index("emprestimoPublicId"),
        Index("lancamentoPublicId"),
        Index("emprestimoPublicId", "numeroParcela"),
        Index("status"),
        Index("dataVencimento"),
        Index("atualizadoEm"),
        Index("excluidoEm"),
    ],
)
data class ParcelaEmprestimoEntity(
    @PrimaryKey val publicId: String,
    val emprestimoPublicId: String,
    val numeroParcela: Int,
    val dataVencimento: LocalDate,
    val valorNominalCentavos: Long,
    val valorPagoCentavos: Long?,
    val descontoObtidoCentavos: Long?,
    val status: StatusParcelaEmprestimo,
    val dataPagamento: LocalDate?,
    val statusConferenciaFolha: StatusConferenciaFolha,
    val lancamentoPublicId: String?,
    val criadoEm: Instant,
    val atualizadoEm: Instant,
    val excluidoEm: Instant?,
)
