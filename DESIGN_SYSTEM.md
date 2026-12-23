# Design System Minum - Android

O app segue o estilo das telas do módulo Rotas do backoffice (`fleet-routes-service`,
`docs/telas/shared.css`) e a paleta do manual de identidade visual da Minum. O CSS é a fonte
de verdade para tipografia, espaçamento e vocabulário; os tokens Compose abaixo repetem esses
valores. Nenhuma tela deve declarar cor, tamanho de fonte ou medida solta.

O app se afasta do backoffice em três pontos de forma, para ter cara de aplicativo de celular:
cantos mais arredondados, cards com sombra em vez de borda e pílulas de status mais vivas
com um ponto colorido. Ver "Ajustes próprios do app" abaixo.

## Marca

**Paleta do manual de identidade** (mesmos valores dos tokens):

| Cor | Token | Papel no manual | Uso no app |
| --- | --- | --- | --- |
| `#00463A` | `MinumColors.Dark` | principal | botões, textos de ação, títulos e fundos escuros |
| `#009279` | `MinumColors.Primary` | principal | ícones, bordas, barras, linha do mapa e marca; nunca com texto |
| `#00D2AE` | `MinumColors.Accent` | principal | logo, foco, indicadores e check-out liberado |
| `#A4E0CE` | `MinumColors.Mint` | principal | seleção |
| `#F2F4FA` | `MinumColors.Page` | neutra | fundo das telas |
| `#5889FB` | `MinumColors.Link` | secundária, uso pontual | links, posição do vendedor no mapa |
| `#FDF083` | `MinumColors.MapTarget` | secundária, uso pontual | destino atual no mapa |

As secundárias aparecem só em destaques pontuais, como pede o manual.

**Texto e botões** (mínimo de 4,5:1, conferido em `MinumContrastTest`):

| Uso | Texto | Fundo | Contraste |
| --- | --- | --- | --- |
| Botão principal (`MinumColors.Action`) | branco | `#00463A` | 10,8:1 |
| Check-out liberado, só ele | `#00463A` | `#00D2AE` | 5,6:1 |
| Evitar | branco | `#009279` | 3,9:1 |

O manual não define cores de status. Vermelho, laranja e verde de status continuam os do backoffice.

**Logo** (`res/drawable-nodpi/minum_logo.png`, componente `MinumLogo`): verde-água `#00D2AE`
com a haste do "i" em `#009279`. A variante `Brand` (padrão) mantém essas cores e é usada sobre o
verde escuro do login, da abertura e da verificação de acesso. `OnDark` pinta a logo de branco e
`Energy` pinta toda de verde-água.

**Ícone do app** (`res/mipmap-anydpi-v26/ic_launcher*.xml`): ícone adaptativo com a logo completa
nas cores do manual (`drawable-nodpi/minum_launcher_foreground.png`) sobre fundo branco
(`@color/launcher_background`). A logo cabe na área segura do ícone (círculo de 66 de 108 dp) e é
também o ícone da abertura do sistema no Android 12 ou mais novo.

## Fundamentos

| Arquivo | Conteúdo |
| --- | --- |
| `presentation/theme/MinumTokens.kt` | `MinumColors`, `MinumTone`, `MinumCalloutTone`, `MinumValueTone`, `MinumSpacing`, `MinumRadii`, `MinumSizes`, `MinumRouteLimits` |
| `presentation/theme/Type.kt` | `MinumTypography` (escala Material 3) e `MinumTextStyles` (estilos nomeados como no CSS) |
| `presentation/theme/Theme.kt` | `MinumTheme`: `ColorScheme` claro, tipografia e formas |
| `presentation/vocabulary/RouteVocabulary.kt` | rótulos e tons de status de rota, parada e proximidade; limite de 24 paradas; trava de auditoria |
| `presentation/vocabulary/MinumFormat.kt` | datas DD/MM/AAAA e números no padrão brasileiro |

- **Cores:** verde da marca `#009279`, verde escuro `#00463A` para botões e títulos, fundo de página
  `#F2F4FA`, cards brancos com sombra suave (sem borda). Tons semânticos (`good`, `caution`, `bad`,
  `neutral`, `info`, `mint`) ficam em `MinumTone`. Só existe tema claro.
- **Espaçamento:** 2, 4, 8, 12, 16, 24 e 32 dp (`MinumSpacing`). Margem lateral da tela: 16 dp.
- **Raios:** chip 8, item segmentado 10, campo e aviso 14, métrica 14, card 20 e folha inferior
  28 dp; botões em pílula.
- **Tipografia:** Roboto (fonte do sistema). Título de página 21 sp em negrito verde escuro,
  título de card 15 sp em negrito, corpo 14 sp, ajuda 12,5 sp, rótulo de seção 11 sp em
  maiúsculas com espaçamento de 0,06 em.

## Ajustes próprios do app

| Ponto | Backoffice (`shared.css`) | App |
| --- | --- | --- |
| Raios | chip 5, botão e campo 9, métrica 10, card 12 px | chip 8, campo 14, métrica 14, card 20, folha 28 dp; botão em pílula (`MinumRadii.Pill`) |
| Cards e KPIs | borda `#E6EEEB` e sombra mínima | sem borda, sombra de 4 dp em `#00463A` a 14% (`MinumSizes.CardElevation`, `MinumColors.CardShadow`); a borda verde só marca o card selecionado |
| Blocos internos (métrica, detalhe e ordem de parada) | fundo `#FBFDFC` com borda | fundo `#F3F7F5` sem borda (`MinumColors.TileBackground`) |
| Pílulas de status | fundos claros (`#E6F6EC`, `#FDF3D7`, ...) | fundos mais saturados e ponto colorido antes do texto (`MinumTonePair.dot`); textos com contraste de 5,7:1 ou mais. Contadores e valores (X/24, distância, etapa) usam `dot = false` |
| Logo sobre fundo escuro | — | cores do manual (`MinumLogoVariant.Brand`), não mais branca |

Em Android 8.0 e 8.1 (API 26 e 27), o sistema ignora a cor da sombra e a desenha em preto
translúcido; a partir do Android 9 ela sai no verde escuro da marca.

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
- **Trava de auditoria:** numa rota já iniciada, paradas e atendimentos não mudam mais e a tela avisa; o status da rota ainda pode ser corrigido.

Use sempre `RouteVocabulary` para esses textos, nunca strings soltas na tela.

## Regras para celular

- Folhas inferiores no lugar de painéis laterais; listas de cards no lugar de tabelas.
- Alvos de toque de pelo menos 48 dp; ícones de ação com `contentDescription`.
- Contraste AA: texto sobre tons usa as cores de conteúdo de `MinumTone`.
- Os layouts devem funcionar a partir de 360 dp de largura.

## Ícones e movimento

Ícones Material: 20 dp em controles, 24 dp na navegação e 32 dp em estados. Transições
entre 120 e 240 ms, respeitando a redução de movimento do sistema.

## Regras de uso (revisão heurística de 12/2026)

- **Aviso visível:** com uma gaveta aberta, o aviso aparece dentro dela (`MinumBottomSheet(snackbarHostState = ...)`). Na tela, ficaria atrás do véu.
- **Sempre há saída:** GPS ruim ou endereço errado não impedem abrir a ficha de uma parada. A distância é mostrada, não bloqueia.
- **O botão diz o que faz:** "Pular" quando a parada não tem desfecho, "Próxima" quando tem; "Salvar e iniciar navegação" quando faz as duas coisas.
- **Uma ação principal por painel** (`Primary`); as demais usam `Outline` ou `Secondary`.
- **Erro em português e com o próximo passo.** O texto técnico da exceção vai para o log, nunca para a tela.
- **Apagar pede confirmação** (foto, dados do aparelho) e o texto diz o que fica guardado.
- **Contagens** usam `MinumFormat.count` ("1 parada", "3 paradas").
