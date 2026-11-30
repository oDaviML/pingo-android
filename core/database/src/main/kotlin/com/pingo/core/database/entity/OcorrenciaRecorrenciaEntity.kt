package com.pingo.core.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.pingo.core.model.recorrencia.StatusOcorrenciaRecorrencia
import java.time.Instant
import java.time.LocalDate

@Entity(
    tableName = "ocorrencias_recorrencia",
    foreignKeys = [
        ForeignKey(
            entity = RecorrenciaEntity::class,
            parentColumns = ["publicId"],
            childColumns = ["recorrenciaPublicId"],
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
        Index("recorrenciaPublicId"),
        Index("lancamentoPublicId"),
        Index("recorrenciaPublicId", "competenciaMes"),
        Index("status"),
        Index("atualizadoEm"),
        Index("excluidoEm"),
    ],
)
data class OcorrenciaRecorrenciaEntity(
    @PrimaryKey val publicId: String,
    val recorrenciaPublicId: String,
    val competenciaMes: LocalDate,
    val dataPrevista: LocalDate,
    val valorPrevistoCentavos: Long,
    val status: StatusOcorrenciaRecorrencia,
    val lancamentoPublicId: String?,
    val criadoEm: Instant,
    val atualizadoEm: Instant,
    val excluidoEm: Instant?,
)
