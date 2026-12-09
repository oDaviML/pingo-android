package com.pingo.sync

import com.pingo.core.database.entity.EmprestimoEntity
import com.pingo.core.network.sync.EmprestimoChangeDto
import com.pingo.core.network.sync.EmprestimoSnapshotDto
import java.time.LocalDate

internal fun EmprestimoEntity.toChangeDto(): EmprestimoChangeDto = EmprestimoChangeDto(
    publicId = publicId,
    instituicao = instituicao.toApiValue(),
    instituicaoNomeLivre = instituicaoNomeLivre,
    apelido = apelido,
    modalidade = modalidade.toApiValue(),
    contaPublicId = contaPublicId,
    valorLiberadoLiquidoCentavos = valorLiberadoLiquidoCentavos,
    iofCentavos = iofCentavos,
    valorTotalFinanciadoCentavos = valorTotalFinanciadoCentavos,
    totalParcelas = totalParcelas,
    valorParcelaCentavos = valorParcelaCentavos,
    jurosMensalPercentual = jurosMensalPercentual,
    cetMensalPercentual = cetMensalPercentual,
    dataContratacao = dataContratacao.toApiValue(),
    dataPrimeiraParcela = dataPrimeiraParcela.toApiValue(),
    diaVencimento = diaVencimento,
    descontoEmFolha = descontoEmFolha,
    status = status.toApiValue(),
    observacao = observacao,
    excluidoEm = excluidoEm?.toApiValue(),
)

internal fun EmprestimoSnapshotDto.toEntity(): EmprestimoEntity = EmprestimoEntity(
    publicId = publicId,
    instituicao = instituicaoFromApi(instituicao),
    instituicaoNomeLivre = instituicaoNomeLivre,
    apelido = apelido,
    modalidade = modalidadeEmprestimoFromApi(modalidade),
    contaPublicId = contaPublicId,
    valorLiberadoLiquidoCentavos = valorLiberadoLiquidoCentavos,
    iofCentavos = iofCentavos,
    valorTotalFinanciadoCentavos = valorTotalFinanciadoCentavos,
    totalParcelas = totalParcelas,
    valorParcelaCentavos = valorParcelaCentavos,
    jurosMensalPercentual = jurosMensalPercentual,
    cetMensalPercentual = cetMensalPercentual,
    dataContratacao = LocalDate.parse(dataContratacao),
    dataPrimeiraParcela = LocalDate.parse(dataPrimeiraParcela),
    diaVencimento = diaVencimento,
    descontoEmFolha = descontoEmFolha,
    status = statusEmprestimoFromApi(status),
    observacao = observacao,
    criadoEm = criadoEm.toInstantValue(),
    atualizadoEm = atualizadoEm.toInstantValue(),
    excluidoEm = excluidoEm?.toInstantValue(),
)
