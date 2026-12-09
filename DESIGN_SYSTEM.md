# Design System Minum - Android

O app segue o estilo das telas do módulo Rotas do backoffice (`fleet-routes-service`,
`docs/telas/shared.css`). O CSS é a fonte de verdade; os tokens Compose abaixo repetem
os mesmos valores. Nenhuma tela deve declarar cor, tamanho de fonte ou medida solta.

## Fundamentos

| Arquivo | Conteúdo |
| --- | --- |
| `presentation/theme/MinumTokens.kt` | `MinumColors`, `MinumTone`, `MinumCalloutTone`, `MinumValueTone`, `MinumSpacing`, `MinumRadii`, `MinumSizes`, `MinumRouteLimits` |
| `presentation/theme/Type.kt` | `MinumTypography` (escala Material 3) e `MinumTextStyles` (estilos nomeados como no CSS) |
| `presentation/theme/Theme.kt` | `MinumTheme`: `ColorScheme` claro, tipografia e formas |
| `presentation/vocabulary/RouteVocabulary.kt` | rótulos e tons de status de rota, parada e proximidade; limite de 24 paradas; trava de auditoria |
| `presentation/vocabulary/MinumFormat.kt` | datas DD/MM/AAAA e números no padrão brasileiro |

- **Cores:** verde da marca `#009279`, verde escuro `#00463A` para títulos, fundo de página
  `#F2F4FA`, cards brancos com borda `#E6EEEB`. Tons semânticos (`good`, `caution`, `bad`,
  `neutral`, `info`, `mint`) ficam em `MinumTone`. Só existe tema claro.
- **Espaçamento:** 2, 4, 8, 12, 16, 24 e 32 dp (`MinumSpacing`). Margem lateral da tela: 16 dp.
- **Raios:** chip 5, item segmentado 6, botão e campo 9, métrica 10, card 12 e folha inferior 16 dp.
- **Tipografia:** Roboto (fonte do sistema). Título de página 21 sp em negrito verde escuro,
  título de card 15 sp em negrito, corpo 14 sp, ajuda 12,5 sp, rótulo de seção 11 sp em
  maiúsculas com espaçamento de 0,06 em.

## Componentes (`presentation/components`)

| Componente | Equivalente no CSS | Uso |
| --- | --- | --- |
| `MinumCard`, `MinumCardHeader` | `.mn-card`, `.mn-card__head` | blocos de conteúdo; `selected` aplica o fundo de linha aberta |
| `MinumPageHeader`, `MinumSectionTitle`, `MinumEyebrow` | `.mn-page-head`, `.mn-eyebrow` | topo de tela e de seção |
| `MinumButton` (`Primary`, `Secondary`, `Outline`, `Danger`, `SoftDanger`), `MinumTextButton`, `MinumOutlineIconButton` | `.mn-btn--*` | ações; altura mínima de 48 dp |
| `MinumPill`, `MinumStatusPill`, `MinumStopLimitPill`, `MinumChip` | `.mn-pill--*`, `.mn-chip` | status, contador X/24 e etiquetas |
| `MinumCallout` | `.mn-callout--*` | avisos (informação, atenção, erro, sucesso) |
| `MinumKpiCard`, `MinumKpiRow`, `MinumMetricsGrid` | `.mn-kpicard`, `.mn-metric` | indicadores, dois por linha |
| `MinumFilterChip`, `MinumFilterRow`, `MinumSegmented` | `.mn-filter`, `.mn-seg` | filtros e escolhas curtas (ex.: raio de busca) |
| `MinumStopBadge`, `MinumStopRow`, `MinumOrderRow` | `.mn-stop`, `.mn-order` | paradas numeradas; início verde, paradas na cor da marca, destino vermelho |
| `MinumBottomSheet` | `.mn-drawer` | detalhe em folha inferior (substitui o painel lateral do backoffice) |
| `EmptyState`, `LoadingState`, `MinumBusyBar`, `MinumProgressBar` | `.mn-emptybox`, `.mn-kpi__track` | estados vazios e de carregamento |
| `AppScaffold` | topo do backoffice | barra branca com título, voltar e ações |

## Vocabulário compartilhado com o backoffice

- **Rota:** Planejada (neutro), Atribuída (info), Em andamento (menta), Concluída (verde), Não realizada (vermelho).
- **Proximidade do check-in:** Próximo até 150 m, Nas proximidades até 500 m, Distante até 1.500 m, Muito distante acima disso.
- **Parada:** Visitado (verde), Não visitado (vermelho).
- **Limite:** no máximo 24 paradas por rota; o contador aparece como "X/24".
- **Trava de auditoria:** rota com execução registrada é somente leitura e mostra o aviso correspondente.

Use sempre `RouteVocabulary` para esses textos, nunca strings soltas na tela.

## Regras para celular

- Folhas inferiores no lugar de painéis laterais; listas de cards no lugar de tabelas.
- Alvos de toque de pelo menos 48 dp; ícones de ação com `contentDescription`.
- Contraste AA: texto sobre tons usa as cores de conteúdo de `MinumTone`.
- Os layouts devem funcionar a partir de 360 dp de largura.

## Ícones e movimento

Ícones Material: 20 dp em controles, 24 dp na navegação e 32 dp em estados. Transições
entre 120 e 240 ms, respeitando a redução de movimento do sistema.
