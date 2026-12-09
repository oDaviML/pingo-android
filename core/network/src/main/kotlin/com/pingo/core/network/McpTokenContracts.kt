package com.pingo.core.network

import kotlinx.serialization.Serializable

@Serializable
data class ApiTokenSummaryDto(
    val publicId: String,
    val nome: String,
    val tokenPrefixo: String,
    val escopos: List<String>,
    val criadoEm: String,
    val expiraEm: String? = null,
    val ultimoUsoEm: String? = null,
    val revogadoEm: String? = null,
    val ativo: Boolean,
)

@Serializable
data class ListApiTokensResponseDto(val tokens: List<ApiTokenSummaryDto> = emptyList())

@Serializable
data class CreateApiTokenRequestDto(val nome: String, val escopos: List<String>, val expiraEmDias: Int? = null)

@Serializable
data class CreateApiTokenResponseDto(
    val publicId: String,
    val nome: String,
    val tokenPrefixo: String,
    val token: String,
    val escopos: List<String>,
    val criadoEm: String,
    val expiraEm: String? = null,
)
