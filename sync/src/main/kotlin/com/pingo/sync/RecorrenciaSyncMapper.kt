package com.pingo.sync

import com.pingo.core.database.entity.RecorrenciaEntity
import com.pingo.core.network.sync.RecorrenciaChangeDto
import com.pingo.core.network.sync.RecorrenciaSnapshotDto
import java.time.LocalDate

internal fun RecorrenciaEntity.toChangeDto(): RecorrenciaChangeDto = RecorrenciaChangeDto(
    publicId = publicId,
    descricao = descricao,
    descricaoNormalizada = descricaoNormalizada,
    tipo = tipo.toApiValue(),
    valorPrevistoCentavos = valorPrevistoCentavos,
    contaPublicId = contaPublicId,
    instrumentoPublicId = instrumentoPublicId,
    categoriaPublicId = categoriaPublicId,
    regraDia = regraDia.toApiValue(),
    diaReferencia = diaReferencia,
    modo = modo.toApiValue(),
    ativa = ativa,
    dataInicio = dataInicio.toApiValue(),
    dataFim = dataFim?.toApiValue(),
    excluidoEm = excluidoEm?.toApiValue(),
)

internal fun RecorrenciaSnapshotDto.toEntity(): RecorrenciaEntity = RecorrenciaEntity(
    publicId = publicId,
    descricao = descricao,
    descricaoNormalizada = descricaoNormalizada,
    tipo = tipoLancamentoFromApi(tipo),
    valorPrevistoCentavos = valorPrevistoCentavos,
    contaPublicId = contaPublicId,
    instrumentoPublicId = instrumentoPublicId,
    categoriaPublicId = categoriaPublicId,
    regraDia = regraDiaRecorrenciaFromApi(regraDia),
    diaReferencia = diaReferencia,
    modo = modoRecorrenciaFromApi(modo),
    ativa = ativa,
    dataInicio = LocalDate.parse(dataInicio),
    dataFim = dataFim?.let(LocalDate::parse),
    criadoEm = criadoEm.toInstantValue(),
    atualizadoEm = atualizadoEm.toInstantValue(),
    excluidoEm = excluidoEm?.toInstantValue(),
)
