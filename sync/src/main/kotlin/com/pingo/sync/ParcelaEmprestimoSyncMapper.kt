package com.pingo.sync

import com.pingo.core.database.entity.ParcelaEmprestimoEntity
import com.pingo.core.network.sync.ParcelaEmprestimoChangeDto
import com.pingo.core.network.sync.ParcelaEmprestimoSnapshotDto
import java.time.LocalDate

internal fun ParcelaEmprestimoEntity.toChangeDto(): ParcelaEmprestimoChangeDto = ParcelaEmprestimoChangeDto(
    publicId = publicId,
    emprestimoPublicId = emprestimoPublicId,
    numeroParcela = numeroParcela,
    dataVencimento = dataVencimento.toApiValue(),
    valorNominalCentavos = valorNominalCentavos,
    valorPagoCentavos = valorPagoCentavos,
    descontoObtidoCentavos = descontoObtidoCentavos,
    status = status.toApiValue(),
    dataPagamento = dataPagamento?.toApiValue(),
    statusConferenciaFolha = statusConferenciaFolha.toApiValue(),
    lancamentoPublicId = lancamentoPublicId,
    excluidoEm = excluidoEm?.toApiValue(),
)

internal fun ParcelaEmprestimoSnapshotDto.toEntity(): ParcelaEmprestimoEntity = ParcelaEmprestimoEntity(
    publicId = publicId,
    emprestimoPublicId = emprestimoPublicId,
    numeroParcela = numeroParcela,
    dataVencimento = LocalDate.parse(dataVencimento),
    valorNominalCentavos = valorNominalCentavos,
    valorPagoCentavos = valorPagoCentavos,
    descontoObtidoCentavos = descontoObtidoCentavos,
    status = statusParcelaEmprestimoFromApi(status),
    dataPagamento = dataPagamento?.let(LocalDate::parse),
    statusConferenciaFolha = statusConferenciaFolhaFromApi(statusConferenciaFolha),
    lancamentoPublicId = lancamentoPublicId,
    criadoEm = criadoEm.toInstantValue(),
    atualizadoEm = atualizadoEm.toInstantValue(),
    excluidoEm = excluidoEm?.toInstantValue(),
)
