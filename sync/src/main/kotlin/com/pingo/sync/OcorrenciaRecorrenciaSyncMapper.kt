package com.pingo.sync

import com.pingo.core.database.entity.OcorrenciaRecorrenciaEntity
import com.pingo.core.network.sync.OcorrenciaRecorrenciaChangeDto
import com.pingo.core.network.sync.OcorrenciaRecorrenciaSnapshotDto
import java.time.LocalDate

internal fun OcorrenciaRecorrenciaEntity.toChangeDto(): OcorrenciaRecorrenciaChangeDto = OcorrenciaRecorrenciaChangeDto(
    publicId = publicId,
    recorrenciaPublicId = recorrenciaPublicId,
    competenciaMes = competenciaMes.toApiValue(),
    dataPrevista = dataPrevista.toApiValue(),
    valorPrevistoCentavos = valorPrevistoCentavos,
    status = status.toApiValue(),
    lancamentoPublicId = lancamentoPublicId,
    excluidoEm = excluidoEm?.toApiValue(),
)

internal fun OcorrenciaRecorrenciaSnapshotDto.toEntity(): OcorrenciaRecorrenciaEntity = OcorrenciaRecorrenciaEntity(
    publicId = publicId,
    recorrenciaPublicId = recorrenciaPublicId,
    competenciaMes = LocalDate.parse(competenciaMes),
    dataPrevista = LocalDate.parse(dataPrevista),
    valorPrevistoCentavos = valorPrevistoCentavos,
    status = statusOcorrenciaRecorrenciaFromApi(status),
    lancamentoPublicId = lancamentoPublicId,
    criadoEm = criadoEm.toInstantValue(),
    atualizadoEm = atualizadoEm.toInstantValue(),
    excluidoEm = excluidoEm?.toInstantValue(),
)
