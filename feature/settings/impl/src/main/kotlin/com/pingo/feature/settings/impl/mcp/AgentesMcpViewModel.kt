package com.pingo.feature.settings.impl.mcp

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pingo.core.network.ApiTokenSummaryDto
import com.pingo.core.network.CreateApiTokenRequestDto
import com.pingo.core.network.PingoApiClient
import com.pingo.core.network.PingoApiConfig
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AgentesMcpViewModel @Inject constructor(private val api: PingoApiClient, config: PingoApiConfig) : ViewModel() {
    private val baseUrl = config.baseUrl
    private val _uiState = MutableStateFlow(
        AgentesMcpUiState(
            carregando = true,
            urlMcp = McpSnippetsGenerator.urlMcp(baseUrl),
            snippetAtual = McpSnippetsGenerator.gerarSnippet(ClienteMcpSuportado.ANTIGRAVITY, baseUrl),
        ),
    )
    val uiState: StateFlow<AgentesMcpUiState> = _uiState.asStateFlow()

    init {
        carregarTokens()
    }

    fun carregarTokens() {
        viewModelScope.launch {
            _uiState.update { it.copy(carregando = true, erro = null) }
            runCatching { api.listarTokensApi() }
                .onSuccess { tokens -> _uiState.update { it.copy(tokens = tokens, carregando = false) } }
                .onFailure { _uiState.update { it.copy(carregando = false, erro = "Não foi possível carregar os tokens MCP.") } }
        }
    }

    fun selecionarCliente(cliente: ClienteMcpSuportado) {
        val tokenPleno = _uiState.value.tokenRecemCriado?.token
        _uiState.update {
            it.copy(
                clienteSelecionado = cliente,
                snippetAtual = McpSnippetsGenerator.gerarSnippet(cliente, baseUrl, tokenPleno),
            )
        }
    }

    fun abrirDialogoCriar() {
        _uiState.update { it.copy(mostrarDialogoCriar = true, erro = null) }
    }

    fun fecharDialogoCriar() {
        _uiState.update { it.copy(mostrarDialogoCriar = false) }
    }

    fun criarToken(nome: String, permitirEscrita: Boolean, expiraEmDias: Int?) {
        val nomeLimpo = nome.trim()
        if (nomeLimpo.isEmpty()) {
            _uiState.update { it.copy(erro = "Informe um nome para o token.") }
            return
        }
        val escopos = if (permitirEscrita) listOf("pingo:read", "pingo:write") else listOf("pingo:read")
        viewModelScope.launch {
            _uiState.update { it.copy(processando = true, erro = null) }
            runCatching { api.criarTokenApi(CreateApiTokenRequestDto(nomeLimpo, escopos, expiraEmDias)) }
                .onSuccess { criado ->
                    val cliente = _uiState.value.clienteSelecionado
                    _uiState.update {
                        it.copy(
                            processando = false,
                            mostrarDialogoCriar = false,
                            tokenRecemCriado = criado,
                            snippetAtual = McpSnippetsGenerator.gerarSnippet(cliente, baseUrl, criado.token),
                        )
                    }
                    carregarTokens()
                }
                .onFailure {
                    _uiState.update { it.copy(processando = false, erro = "Falha ao criar token MCP.") }
                }
        }
    }

    fun dispensarTokenCriado() {
        val cliente = _uiState.value.clienteSelecionado
        _uiState.update {
            it.copy(
                tokenRecemCriado = null,
                snippetAtual = McpSnippetsGenerator.gerarSnippet(cliente, baseUrl),
            )
        }
    }

    fun solicitarRevogacao(token: ApiTokenSummaryDto) {
        _uiState.update { it.copy(tokenParaRevogar = token) }
    }

    fun cancelarRevogacao() {
        _uiState.update { it.copy(tokenParaRevogar = null) }
    }

    fun confirmarRevogacao() {
        val alvo = _uiState.value.tokenParaRevogar ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(processando = true, erro = null) }
            runCatching { api.revogarTokenApi(alvo.publicId) }
                .onSuccess {
                    _uiState.update { it.copy(processando = false, tokenParaRevogar = null) }
                    carregarTokens()
                }
                .onFailure {
                    _uiState.update { it.copy(processando = false, tokenParaRevogar = null, erro = "Falha ao revogar token.") }
                }
        }
    }
}
