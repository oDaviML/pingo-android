package com.pingo.feature.settings.impl.mcp

enum class ClienteMcpSuportado(val rotulo: String) {
    ANTIGRAVITY("Antigravity"),
    CLAUDE_CODE("Claude Code"),
    CODEX("Codex"),
    CURSOR("Cursor"),
}

object McpSnippetsGenerator {
    fun urlMcp(baseUrl: String): String = "${baseUrl.trimEnd('/')}/mcp"

    fun gerarSnippet(cliente: ClienteMcpSuportado, baseUrl: String, token: String? = null): String {
        val url = urlMcp(baseUrl)
        val segredo = token?.takeIf { it.isNotBlank() } ?: "<SEU_TOKEN_PINGO>"
        return when (cliente) {
            ClienteMcpSuportado.ANTIGRAVITY -> """
                |{
                |  "mcpServers": {
                |    "pingo": {
                |      "serverUrl": "$url",
                |      "headers": {
                |        "Authorization": "Bearer $segredo"
                |      }
                |    }
                |  }
                |}
            """.trimMargin()

            ClienteMcpSuportado.CLAUDE_CODE -> "claude mcp add --transport http pingo $url --header \"Authorization: Bearer $segredo\""

            ClienteMcpSuportado.CODEX -> """
                |[mcp_servers.pingo]
                |url = "$url"
                |bearer_token = "$segredo"
            """.trimMargin()

            ClienteMcpSuportado.CURSOR -> """
                |{
                |  "mcpServers": {
                |    "pingo": {
                |      "url": "$url",
                |      "headers": {
                |        "Authorization": "Bearer $segredo"
                |      }
                |    }
                |  }
                |}
            """.trimMargin()
        }
    }
}
