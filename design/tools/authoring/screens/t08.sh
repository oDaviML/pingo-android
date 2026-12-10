# ---------------- T-15 Agentes IA / MCP ----------------
H="14 T-15 · Agentes IA / MCP"

screen mcp "$H" 1 "1 · Agentes MCP (Light)" "T-15.1 Agentes IA e MCP: Light"
appbar "$SC" Small "Agentes IA / MCP" action; link "$R" set dissolve 150
body_hug "$SC" 14 20 4 24; B=$R
inst "$B" McpConfigCard; fillw "$R"
section "$B" "Tokens pessoais"
inst "$B" ApiTokenCard; props_of "$R" '{"State":"Active"}'; fillw "$R"
inst "$B" ApiTokenCard; props_of "$R" '{"State":"Revoked"}'; props_of "$R" '{"Name":"Claude Desktop antigo","Prefix":"png_live_2b1c… · leitura"}'; fillw "$R"
button "$B" Primary Medium "Gerar novo token" true wide

screen_dark mcp_dark "$H" 2 "2 · Agentes MCP (Dark)" "T-15.2 Agentes IA e MCP: Dark Mode"
appbar_dark "$SC" SmallDark "Agentes IA / MCP"
body_hug "$SC" 14 20 4 24; B=$R
inst "$B" McpConfigCardDark; fillw "$R"
section "$B" "Tokens pessoais"
inst "$B" ApiTokenCardDark; props_of "$R" '{"State":"Active"}'; fillw "$R"
inst "$B" ApiTokenCardDark; props_of "$R" '{"State":"Revoked"}'; props_of "$R" '{"Name":"Claude Desktop antigo","Prefix":"png_live_2b1c… · leitura"}'; fillw "$R"
button "$B" Primary Medium "Gerar novo token" true wide
