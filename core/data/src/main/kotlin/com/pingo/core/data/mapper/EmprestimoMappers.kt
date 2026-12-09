package com.pingo.core.data.mapper

import com.pingo.core.database.entity.EmprestimoEntity
import com.pingo.core.database.entity.ParcelaEmprestimoEntity
import com.pingo.core.model.emprestimo.Emprestimo
import com.pingo.core.model.emprestimo.ParcelaEmprestimo

fun EmprestimoEntity.toModel(): Emprestimo = Emprestimo(
    publicId = publicId,
    instituicao = instituicao,
    instituicaoNomeLivre = instituicaoNomeLivre,
    apelido = apelido,
    modalidade = modalidade,
    contaPublicId = contaPublicId,
    valorLiberadoLiquidoCentavos = valorLiberadoLiquidoCentavos,
    iofCentavos = iofCentavos,
    valorTotalFinanciadoCentavos = valorTotalFinanciadoCentavos,
    totalParcelas = totalParcelas,
    valorParcelaCentavos = valorParcelaCentavos,
    jurosMensalPercentual = jurosMensalPercentual,
    cetMensalPercentual = cetMensalPercentual,
    dataContratacao = dataContratacao,
    dataPrimeiraParcela = dataPrimeiraParcela,
    diaVencimento = diaVencimento,
    descontoEmFolha = descontoEmFolha,
    status = status,
    observacao = observacao,
    criadoEm = criadoEm,
    atualizadoEm = atualizadoEm,
    excluidoEm = excluidoEm,
)

fun Emprestimo.toEntity(): EmprestimoEntity = EmprestimoEntity(
    publicId = publicId,
    instituicao = instituicao,
    instituicaoNomeLivre = instituicaoNomeLivre,
    apelido = apelido,
    modalidade = modalidade,
    contaPublicId = contaPublicId,
    valorLiberadoLiquidoCentavos = valorLiberadoLiquidoCentavos,
    iofCentavos = iofCentavos,
    valorTotalFinanciadoCentavos = valorTotalFinanciadoCentavos,
    totalParcelas = totalParcelas,
    valorParcelaCentavos = valorParcelaCentavos,
    jurosMensalPercentual = jurosMensalPercentual,
    cetMensalPercentual = cetMensalPercentual,
    dataContratacao = dataContratacao,
    dataPrimeiraParcela = dataPrimeiraParcela,
    diaVencimento = diaVencimento,
    descontoEmFolha = descontoEmFolha,
    status = status,
    observacao = observacao,
    criadoEm = criadoEm,
    atualizadoEm = atualizadoEm,
    excluidoEm = excluidoEm,
)

fun ParcelaEmprestimoEntity.toModel(): ParcelaEmprestimo = ParcelaEmprestimo(
    publicId = publicId,
    emprestimoPublicId = emprestimoPublicId,
    numeroParcela = numeroParcela,
    dataVencimento = dataVencimento,
    valorNominalCentavos = valorNominalCentavos,
    valorPagoCentavos = valorPagoCentavos,
    descontoObtidoCentavos = descontoObtidoCentavos,
    status = status,
    dataPagamento = dataPagamento,
    statusConferenciaFolha = statusConferenciaFolha,
    lancamentoPublicId = lancamentoPublicId,
    criadoEm = criadoEm,
    atualizadoEm = atualizadoEm,
    excluidoEm = excluidoEm,
)

fun ParcelaEmprestimo.toEntity(): ParcelaEmprestimoEntity = ParcelaEmprestimoEntity(
    publicId = publicId,
    emprestimoPublicId = emprestimoPublicId,
    numeroParcela = numeroParcela,
    dataVencimento = dataVencimento,
    valorNominalCentavos = valorNominalCentavos,
    valorPagoCentavos = valorPagoCentavos,
    descontoObtidoCentavos = descontoObtidoCentavos,
    status = status,
    dataPagamento = dataPagamento,
    statusConferenciaFolha = statusConferenciaFolha,
    lancamentoPublicId = lancamentoPublicId,
    criadoEm = criadoEm,
    atualizadoEm = atualizadoEm,
    excluidoEm = excluidoEm,
)
