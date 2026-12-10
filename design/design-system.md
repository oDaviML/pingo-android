# Pingo: Design System v2 (Clean Aqua Fintech)

Fonte de verdade da **PIN-66** (evolução da STR-172). Arquivo de design: `design/pingo.figcraft` (FigCraft).
Implementação alvo: `core:designsystem` e módulos `feature:*` (Jetpack Compose).

---

## 1. Direção Visual, Identidade e Microcopy

**Clean Aqua Fintech** (referências: Copilot Money · Wise · Nubank clean):
- **Light Mode mineral limpo:** fundo `#F5F7F8`, cards `#FFFFFF` com borda hairline `#E2EAEB` e sombras mínimas. O teal da marca (`#0A7F91` / `#074B5E`) atua com precisão no hero de saldo, elementos ativos e identidade da gota.
- **Dark Mode grafite em 3 camadas:** `#0B1114` (base) → `#131C21` (cards) → `#1B272E` (sheets/modais elevados), bordas `#202E36`, acento teal luminoso `#29C2D6` e semânticas de alta legibilidade (`#34D399`, `#F87171`, `#FBBF24`).
- **Identidade preservada:** mascote gota com olhos, assinatura de movimento "pingar" (400 ms) e wordmark `pingo` em **Nunito Black**.
- **Regra editorial de microcopy:** textos curtos, diretos e escaneáveis (sem frases longas explicando opções e **sem uso de travessões `—` ou `–`** em rótulos, descrições ou títulos).

Logo (página Foundations): `Logo/Mascote`, `Logo/Lockup`, `Logo/App icon` (adaptive `#0A7F91 → #074B5E`) e `Logo/Mono`.

---

## 2. Arquitetura de Informação (IA) e Navegação v2

Barra inferior de **5 abas por domínio** + **FAB Gota `+` vetorial contextual**:

| Aba | Domínio mental | Conteúdo e telas filhas | FAB Gota `+` |
| --- | --- | --- | --- |
| **Início** | Pulso do mês | Header limpo (`[Gota + Saudação]`, ícone Revisão com badge, Configurações; **sem badge `Ativa` e sem ícone constante de atualização**). Quando houver nova versão, abre **Modal de Atualização (`T-02.5`)** com changelog e botões `Depois` / `Atualizar agora`. Hero `BalanceCard` v2, Bento 2×1 (Faturas + Benefícios), Próximos 7 dias (até 3), Últimos lançamentos (até 3), alertas contextuais (Captura parada / Checklist CLT). | Novo lançamento |
| **Extrato** | Passado e presente | Busca, filtros (sheet), chip Pendentes, swipe (excluir/categoria + desfazer), exportação CSV, detalhe/edição (`T-08`). Novo lançamento (`T-07`) e Detalhe (`T-08`) usam **`PaymentMethodSelector`** tátil de 3 cartões (`Pix / Conta`, `Crédito`, `Débito`). | Novo lançamento |
| **Plano** | Futuro e compromissos | `PlanoTabs` com 3 segmentos: **Fluxo** (`DeficitAlertCard` de alto impacto + `CashFlowChart` 3/6/12m com eixo Y, rótulos de saldo e grade 3 colunas, sem tela de Premissas + `ReliefMilestoneCard` + Dívidas × consumo) · **Recorrências** (Fixas + Assinaturas unificadas, pendentes de confirmação, criação com cartões curtos `Automática` / `Lembrete`) · **Empréstimos** (`LoanSummaryCard`, `PayrollChecklistCard` CLT, `LoanContractCard`, Detalhe/Parcelas, **Simulador Antecipação/Portabilidade**). | Contextual (Lançamento / Recorrência / Empréstimo) |
| **Carteira** | Instrumentos financeiros | Resumo bento, Cartões de crédito & Faturas (`T-04.2` com botão **`Marcar fatura como paga`** + sheet `T-04.4`), Contas e débito, Benefícios VR/VA/VT (ajuste de saldo `T-04.3` + **Rateio de recarga única Caju VR/VA/VT `T-04.5`**), Cadastro/Edição (`T-09`). | Nova conta |
| **Análises** | Retrospectiva pura | Seletor de mês, `DonutChart`, `ComparisonRow`, `CategoryRow`, **`IncomeExpenseBars`** v2 (eixo Y, rótulos de saldo por mês, destaque da coluna ativa e resumo 3 colunas), Exportar período CSV. | *(oculto)* |

**Configurações v2 (`T-11`):**
1. Conta (perfil + sair)
2. Aparência (Tema: Sistema / Claro / Escuro)
3. Organização (`Categorias e regras`)
4. **Integrações & IA (`Agentes IA / MCP` · `T-15`)**
5. Segurança (`Biometria` + `Bloquear após`)
6. Notificações do Pingo
7. Privacidade e dados (Telemetria, Termo LGPD, Excluir conta)
8. Sobre (versão e verificação manual de atualização APK)

---

## 3. Cores (Coleção `Pingo` · Modos Light e Dark)

| Token | Light | Dark | Uso |
| --- | --- | --- | --- |
| `background` | `#F5F7F8` | `#0B1114` | Fundo mineral / grafite |
| `surface` | `#FFFFFF` | `#131C21` | Cards, barras, campos |
| `surfaceElevated` | `#FFFFFF` | `#1B272E` | Bottom sheets, diálogos, modais no Dark |
| `surfaceVariant` | `#EBF0F2` | `#1A252C` | Trilhos, chips inativos, caixas internas, snippet MCP |
| `primary` | `#0A7F91` | `#29C2D6` | Ação principal, aba ativa, acento cirúrgico |
| `primaryPressed` | `#075E6E` | `#5CD4E3` | Estado pressionado |
| `onPrimary` | `#FFFFFF` | `#041B21` | Conteúdo sobre primary |
| `primaryContainer` | `#DCF1F4` | `#103A44` | Botão tonal, chip selecionado, pill da aba |
| `onPrimaryContainer` | `#075363` | `#B8ECF3` | Texto/ícone sobre container |
| `secondary` | `#6FA8AE` | `#6FA8AE` | Detalhes suaves, ondas |
| `brand` | `#074B5E` | `#4DD0E1` | Wordmark, títulos de marca, endpoint MCP |
| `onBackground` | `#0F1B20` | `#F1F5F7` | Texto principal |
| `onSurfaceVariant` | `#52646C` | `#94A8B2` | Texto secundário e metadados |
| `outline` / `outlineVariant` | `#C7D4D9` / `#E2EAEB` | `#2E404A` / `#202E36` | Bordas interativas / divisórias hairline |
| `disabledContainer` / `onDisabled` | `#E4EAEC` / `#96A8B0` | `#19242A` / `#556973` | Desabilitado |
| `expense` · `Pressed` · `Container` | `#D13F38` · `#AE312B` · `#FCE8E7` | `#F87171` · `#FCA5A5` · `#3D1C1E` | Despesa, déficit, destrutivo |
| `income` · `Container` | `#187D58` · `#E0F5EC` | `#34D399` · `#12362B` | Receita, economia, positivo |
| `transfer` | `#5F7078` | `#96A8B0` | Transferência neutra |
| `warning` · `Container` · `onContainer` | `#C2781A` · `#FEF3DC` · `#7C4A0B` | `#FBBF24` · `#3B2D14` · `#FDE09B` | Alertas, folha CLT pendente, cautela |
| `scrim` | `#0B1114 40%` | `#000000 65%` | Fundo de sheets e diálogos |

---

## 4. Tipografia: Plus Jakarta Sans + Space Grotesk Mono (+ Nunito na marca)

| Estilo | Família & Peso | Tamanho/Linha | Tracking / Features | Uso |
| --- | --- | --- | --- | --- |
| `Amount Large` | Plus Jakarta Sans ExtraBold | 38/44 | `-2%` · `tnum` | Hero de saldo, valor principal |
| `Display` | Plus Jakarta Sans ExtraBold | 30/38 | `-2%` | Títulos grandes de aba (`TopAppBar Large`) |
| `Headline` | Plus Jakarta Sans Bold | 24/30 | `-1%` | Valores de destaque, títulos de tela |
| `Title` | Plus Jakarta Sans Bold | 20/26 | `-0.5%` | Bento KPIs, títulos de diálogo/sheet |
| `Subtitle` | Plus Jakarta Sans SemiBold | 17/23 | `0` | Top bars internas, `SectionHeader` |
| `Body Strong` / `Body` / `Body Small` | Plus Jakarta Sans SemiBold / Regular / Regular | 15/22 · 15/22 · 14/20 | `0` | Texto principal e descrições |
| `Label` / `Label Small` | Plus Jakarta Sans SemiBold | 14/20 · 12/16 | `0` | Botões, chips, badges, abas |
| `Caption` | Plus Jakarta Sans Regular | 12/16 | `0` | Metadados e datas |
| `Overline` | Plus Jakarta Sans Bold | 11/16 | `+8%` · UPPERCASE | Cabeçalhos de grupo e de dia |
| `Amount` / `Amount Small` | Plus Jakarta Sans Bold / SemiBold | 15/22 · 13/18 | `tnum` | Valores em listas e chips |
| `Mono` | Space Grotesk Medium | 12/18 | `tnum` | Endpoint MCP, snippets JSON, prefixo de token |
| Wordmark | **Nunito Black** | 44–52 | `-3%` | Exclusivo para `pingo` em `Logo/Lockup` e `Logo/Mono` |

---

## 5. Biblioteca de Componentes v2 (página `Components`)

| Board | Componentes e novidades v2 |
| --- | --- |
| `Board/Buttons` | `Button` (5 tipos × 4 estados × 2 tamanhos), `IconButton`, `FAB` |
| `Board/Inputs` | `TextField`, `SearchField`, `Select`, `AmountField`, `TextArea`, `PinInput`, `NumericKeypad` |
| `Board/Selection` | `Checkbox`, `Radio`, `Switch`, `FilterChip`, `InputChip`, `CategoryChip`, `SegmentedControl`, `Tabs` |
| `Board/Pickers` | `MonthSelector`, `MonthGrid`, `DatePicker`, `DatePickerDialog`, `DayOfMonthPicker`, `TimePicker` |
| `Board/Navigation` *(v2)* | `StatusBar`/`StatusBarDark`, `GestureBar`, `TopAppBar` (`Home`/`HomeDark` limpos sem pill `Ativa`, `Large`/`LargeDark`, `Small`/`SmallDark`, `Modal`), `NavItem`/`NavItemDark` (5 abas), **`DropFAB`** (vetor gota simétrico sem ponta cortada), **`BottomNavBar` (5 abas)**, **`PlanoTabs` (Fluxo · Recorrências · Empréstimos)**, `OnboardingStepper`, `BottomSheet`, `SectionHeader` |
| `Board/Data` *(v2)* | `InstitutionAvatar`, `CategoryAvatar`, `TransactionItem`, `SwipeAction`, `DayHeader`, **`BalanceCard` v2**, **`BentoStatCard`**, `InvoiceCard`, `VoucherCard`, `DebitCard`, `CategoryRow`, `SettingsRow`, `PermissionItem`, `SubscriptionRow`, `RecurrenceRow`, `StatTile`, `ReviewCard` |
| `Board/Feedback` & `Board/Charts` | `Banner`, `Snackbar`, `Dialog`, `Badge`, `StatusTag`, `LinearProgress`, `Spinner`, `SkeletonItem`, `EmptyState`, `Tooltip`, `DonutChart`, `ComparisonRow`, **`IncomeExpenseBars` v2** (eixo Y, rótulos de saldo mensal, coluna ativa destacada, resumo 3 colunas) |
| **`Board/V2Flows` *(NOVO)*** | **`PaymentMethodSelector`** (3 cartões táteis Pix/Crédito/Débito), **`DeficitAlertCard`** (destaque coral compacto), **`CashFlowChart`** (3/6/12m com eixo Y, rótulos de saldo e resumo 3 colunas), **`ReliefMilestoneCard`**, **`LoanSummaryCard`**, **`PayrollChecklistCard`**, **`LoanContractCard`**, **`InstallmentRow`**, **`SimulatorResultCard`**, **`UpdateModalCard`** (modal changelog + Depois/Atualizar), **`VoucherSplitRow`** (rateio recarga Caju VR/VA/VT), **`McpConfigCard`/`Dark`**, **`ApiTokenCard`/`Dark`** |

---

## 6. Build e Reprodutibilidade no FigCraft

```bash
cd pingo-android/design
for s in 10-foundations 11-icons 24-navigation 25-data 26-feedback 27-v2-flows 30-motion 40-screens; do
  bash "tools/authoring/$s.sh" "scripts/$s.jsonl"
done
bash build.sh
```
