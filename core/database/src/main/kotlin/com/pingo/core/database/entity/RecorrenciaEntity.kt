package com.pingo.core.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.pingo.core.model.TipoLancamento
import com.pingo.core.model.recorrencia.ModoRecorrencia
import com.pingo.core.model.recorrencia.RegraDiaRecorrencia
import java.time.Instant
import java.time.LocalDate

@Entity(
    tableName = "recorrencias",
    foreignKeys = [
        ForeignKey(
            entity = ContaEntity::class,
            parentColumns = ["publicId"],
            childColumns = ["contaPublicId"],
            onDelete = ForeignKey.NO_ACTION,
        ),
        ForeignKey(
            entity = InstrumentoEntity::class,
            parentColumns = ["publicId"],
            childColumns = ["instrumentoPublicId"],
            onDelete = ForeignKey.NO_ACTION,
        ),
        ForeignKey(
            entity = CategoriaEntity::class,
            parentColumns = ["publicId"],
            childColumns = ["categoriaPublicId"],
            onDelete = ForeignKey.NO_ACTION,
        ),
    ],
    indices = [
        Index("contaPublicId"),
        Index("instrumentoPublicId"),
        Index("categoriaPublicId"),
        Index("ativa"),
        Index("atualizadoEm"),
        Index("excluidoEm"),
    ],
)
data class RecorrenciaEntity(
    @PrimaryKey val publicId: String,
    val descricao: String,
    val descricaoNormalizada: String,
    val tipo: TipoLancamento,
    val valorPrevistoCentavos: Long,
    val contaPublicId: String,
    val instrumentoPublicId: String?,
    val categoriaPublicId: String?,
    val regraDia: RegraDiaRecorrencia,
    val diaReferencia: Int?,
    val modo: ModoRecorrencia,
    val ativa: Boolean,
    val dataInicio: LocalDate,
    val dataFim: LocalDate?,
    val criadoEm: Instant,
    val atualizadoEm: Instant,
    val excluidoEm: Instant?,
)
