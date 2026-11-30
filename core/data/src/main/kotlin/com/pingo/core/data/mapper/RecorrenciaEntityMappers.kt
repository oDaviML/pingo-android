package com.pingo.core.data.mapper

import com.pingo.core.database.entity.OcorrenciaRecorrenciaEntity
import com.pingo.core.database.entity.RecorrenciaEntity
import com.pingo.core.model.recorrencia.OcorrenciaRecorrencia
import com.pingo.core.model.recorrencia.Recorrencia

fun RecorrenciaEntity.toModel(): Recorrencia = Recorrencia(
    publicId = publicId,
    descricao = descricao,
    descricaoNormalizada = descricaoNormalizada,
    tipo = tipo,
    valorPrevistoCentavos = valorPrevistoCentavos,
    contaPublicId = contaPublicId,
    instrumentoPublicId = instrumentoPublicId,
    categoriaPublicId = categoriaPublicId,
    regraDia = regraDia,
    diaReferencia = diaReferencia,
    modo = modo,
    ativa = ativa,
    dataInicio = dataInicio,
    dataFim = dataFim,
    criadoEm = criadoEm,
    atualizadoEm = atualizadoEm,
    excluidoEm = excluidoEm,
)

fun Recorrencia.toEntity(): RecorrenciaEntity = RecorrenciaEntity(
    publicId = publicId,
    descricao = descricao,
    descricaoNormalizada = descricaoNormalizada,
    tipo = tipo,
    valorPrevistoCentavos = valorPrevistoCentavos,
    contaPublicId = contaPublicId,
    instrumentoPublicId = instrumentoPublicId,
    categoriaPublicId = categoriaPublicId,
    regraDia = regraDia,
    diaReferencia = diaReferencia,
    modo = modo,
    ativa = ativa,
    dataInicio = dataInicio,
    dataFim = dataFim,
    criadoEm = criadoEm,
    atualizadoEm = atualizadoEm,
    excluidoEm = excluidoEm,
)

fun OcorrenciaRecorrenciaEntity.toModel(): OcorrenciaRecorrencia = OcorrenciaRecorrencia(
    publicId = publicId,
    recorrenciaPublicId = recorrenciaPublicId,
    competenciaMes = competenciaMes,
    dataPrevista = dataPrevista,
    valorPrevistoCentavos = valorPrevistoCentavos,
    status = status,
    lancamentoPublicId = lancamentoPublicId,
    criadoEm = criadoEm,
    atualizadoEm = atualizadoEm,
    excluidoEm = excluidoEm,
)

fun OcorrenciaRecorrencia.toEntity(): OcorrenciaRecorrenciaEntity = OcorrenciaRecorrenciaEntity(
    publicId = publicId,
    recorrenciaPublicId = recorrenciaPublicId,
    competenciaMes = competenciaMes,
    dataPrevista = dataPrevista,
    valorPrevistoCentavos = valorPrevistoCentavos,
    status = status,
    lancamentoPublicId = lancamentoPublicId,
    criadoEm = criadoEm,
    atualizadoEm = atualizadoEm,
    excluidoEm = excluidoEm,
)
