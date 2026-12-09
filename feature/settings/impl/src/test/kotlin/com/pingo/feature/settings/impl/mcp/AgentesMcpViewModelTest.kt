package com.pingo.feature.settings.impl.mcp

import com.pingo.core.network.ApiTokenSummaryDto
import com.pingo.core.network.CreateApiTokenRequestDto
import com.pingo.core.network.CreateApiTokenResponseDto
import com.pingo.core.network.PingoApiClient
import com.pingo.core.network.PingoApiConfig
import com.pingo.core.network.rules.ParserRulesResponse
import com.pingo.core.network.sync.PullChangesResult
import com.pingo.core.network.sync.PushChangesPayload
import com.pingo.core.network.sync.PushChangesResult
import com.pingo.core.testing.TestDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AgentesMcpViewModelTest {
    @get:Rule
    val testDispatcherRule = TestDispatcherRule()

    @Test
    fun `criar e revogar token atualiza estado e snippet`() = runTest {
        val fakeApi = FakeMcpApiClient()
        val viewModel = AgentesMcpViewModel(fakeApi, PingoApiConfig("https://api-pingo.davimartinslage.com.br"))
        advanceUntilIdle()

        assertEquals(1, viewModel.uiState.value.tokens.size)

        viewModel.criarToken("Antigravity", permitirEscrita = true, expiraEmDias = 90)
        advanceUntilIdle()
        assertEquals("pg_novo_segredo", viewModel.uiState.value.tokenRecemCriado?.token)
        assertEquals(2, viewModel.uiState.value.tokens.size)

        viewModel.dispensarTokenCriado()
        assertNull(viewModel.uiState.value.tokenRecemCriado)

        viewModel.solicitarRevogacao(viewModel.uiState.value.tokens.first())
        viewModel.confirmarRevogacao()
        advanceUntilIdle()
        assertEquals(1, viewModel.uiState.value.tokens.size)
    }

    private class FakeMcpApiClient : PingoApiClient {
        private val tokens = mutableListOf(
            ApiTokenSummaryDto(
                publicId = "id-1",
                nome = "Inicial",
                tokenPrefixo = "pg_inicial1",
                escopos = listOf("pingo:read"),
                criadoEm = "2026-12-09T10:00:00Z",
                ativo = true,
            ),
        )

        override suspend fun listarTokensApi(): List<ApiTokenSummaryDto> = tokens.toList()

        override suspend fun criarTokenApi(request: CreateApiTokenRequestDto): CreateApiTokenResponseDto {
            tokens.add(
                ApiTokenSummaryDto(
                    publicId = "id-2",
                    nome = request.nome,
                    tokenPrefixo = "pg_novo_seg",
                    escopos = request.escopos,
                    criadoEm = "2026-12-09T11:00:00Z",
                    ativo = true,
                ),
            )
            return CreateApiTokenResponseDto(
                publicId = "id-2",
                nome = request.nome,
                tokenPrefixo = "pg_novo_seg",
                token = "pg_novo_segredo",
                escopos = request.escopos,
                criadoEm = "2026-12-09T11:00:00Z",
            )
        }

        override suspend fun revogarTokenApi(publicId: String) {
            tokens.removeAll { it.publicId == publicId }
        }

        override suspend fun healthCheck() = true

        override suspend fun getProfile() = throw UnsupportedOperationException()

        override suspend fun pushChanges(payload: PushChangesPayload): PushChangesResult = throw UnsupportedOperationException()

        override suspend fun pullChanges(cursor: String?): PullChangesResult = throw UnsupportedOperationException()

        override suspend fun getParserRules(): ParserRulesResponse = throw UnsupportedOperationException()

        override suspend fun activateDevice(deviceId: String, deviceName: String?) = throw UnsupportedOperationException()

        override suspend fun recordConsent(version: String) = throw UnsupportedOperationException()

        override suspend fun deleteAccount() = Unit
    }
}
