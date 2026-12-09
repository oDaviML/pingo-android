package com.pingo.feature.settings.impl.mcp

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class McpSnippetsGeneratorTest {
    @Test
    fun `urlMcp normaliza barra final`() {
        assertEquals(
            "https://api-pingo.davimartinslage.com.br/mcp",
            McpSnippetsGenerator.urlMcp("https://api-pingo.davimartinslage.com.br/"),
        )
    }

    @Test
    fun `snippets incluem url e bearer token para todos os clientes`() {
        ClienteMcpSuportado.entries.forEach { cliente ->
            val snippet = McpSnippetsGenerator.gerarSnippet(
                cliente = cliente,
                baseUrl = "https://api-pingo.davimartinslage.com.br",
                token = "pg_exemplo123",
            )
            assertTrue(snippet.contains("https://api-pingo.davimartinslage.com.br/mcp"))
            assertTrue(snippet.contains("pg_exemplo123"))
        }
    }
}
