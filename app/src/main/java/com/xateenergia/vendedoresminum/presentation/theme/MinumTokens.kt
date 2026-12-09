package com.xateenergia.vendedoresminum.presentation.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Tokens visuais do aplicativo, traduzidos de `docs/telas/shared.css` (mockups
 * aprovados das telas de Rotas do backoffice). Os nomes seguem as variaveis
 * `--mn-*` do CSS para que backoffice e aplicativo falem a mesma lingua.
 *
 * Nenhuma tela deve declarar cor, raio ou tamanho solto: tudo sai daqui, de
 * [MinumTextStyles] ou do `MaterialTheme` configurado em [MinumTheme].
 */
object MinumColors {
    // --mn-primary, --mn-primary-hover, --mn-primary-active
    val Primary = Color(0xFF009279)
    val PrimaryHover = Color(0xFF007D67)
    val PrimaryPressed = Color(0xFF006553)

    // --mn-dark: titulos e valores de destaque
    val Dark = Color(0xFF00463A)

    // --mn-sidebar: fundo escuro (barra lateral no backoffice; splash e cartoes escuros no app)
    val Sidebar = Color(0xFF083B31)

    // --mn-accent: foco e indicadores
    val Accent = Color(0xFF00D2AE)

    // --mn-mint: selecao
    val Mint = Color(0xFFA4E0CE)

    // Superficies
    val Page = Color(0xFFF2F4FA)          // --mn-page
    val Surface = Color(0xFFFFFFFF)       // fundo de card, topo e folhas
    val Panel = Color(0xFFFBFDFC)         // --mn-panel
    val HoverTint = Color(0xFFF4FBF8)     // --mn-hover-tint (linha selecionada ou aberta)
    val Track = Color(0xFFF2F6F4)         // fundo do controle segmentado e chips cinza
    val ProgressTrack = Color(0xFFE8E8E8) // trilho das barras de progresso

    // Bordas
    val CardBorder = Color(0xFFE6EEEB)    // --mn-card-border
    val InputBorder = Color(0xFFCFE0D9)   // --mn-input-border
    val RowDivider = Color(0xFFF0F4F2)    // separador entre linhas de lista

    // Texto
    val Text = Color(0xFF12302A)          // --mn-text
    val TextSecondary = Color(0xFF5C7268) // --mn-text-2
    val TextDisabled = Color(0xFF9AA7A2)  // --mn-text-disabled
    val OnPrimary = Color(0xFFFFFFFF)
    val Link = Color(0xFF5889FB)          // --mn-link

    // Semanticas
    val Success = Color(0xFF16A34A)       // --mn-success
    val Warning = Color(0xFFE07B1A)       // --mn-warning
    val Danger = Color(0xFFC0392B)        // --mn-danger

    // Botao secundario, contorno e link-btn (.mn-btn--secondary / --outline / .mn-link-btn)
    val SecondaryContainer = Color(0xFFEAF2EF)
    val SecondaryContent = Color(0xFF00694F)
    val DisabledContainer = Color(0xFFB9D8CD)        // .mn-btn:disabled
    val DisabledOutlineContainer = Color(0xFFF4F6F5) // .mn-btn--outline:disabled

    // Texto claro sobre fundo escuro (.mn-nav__item, .mn-nav__section)
    val OnDark = Color(0xFFC5DED6)
    val OnDarkMuted = Color(0xFF6FA697)

    // Veu de modais (.mn-scrim: rgba(8,59,49,.34))
    val Scrim = Sidebar.copy(alpha = 0.34f)

    // Sombra minima de card (.mn-card: 0 1px 2px rgba(8,59,49,.04))
    val CardShadow = Sidebar.copy(alpha = 0.08f)

    // Marcadores de mapa (.mn-map__pin): inicio, demais paradas, destino
    val MapStart = Success
    val MapStop = Primary
    val MapEnd = Danger

    // Marcadores proprios do app (sem equivalente no shared.css): posicao do
    // vendedor, cliente selecionado no planejamento e destino atual da navegacao.
    val MapCurrentLocation = Link
    val MapCustomer = Primary
    val MapCustomerSelected = Link
    val MapRouteLine = Primary
    val MapPinStroke = Surface
    val MapTarget = Color(0xFFFDF083)     // amarelo de destaque herdado do app
    val MapTargetStroke = Dark
    val MapVisited = Success
    val MapNotVisited = Danger
    val MapDeferred = Link
    val MapPending = Accent
}

/** Par de cores de fundo e texto usado por pilulas, chips e avisos. */
data class MinumTonePair(val container: Color, val content: Color)

/**
 * Tons das pilulas de status (`.mn-pill--*`). Os textos de [Caution] e
 * [Neutral] foram escurecidos levemente em relacao ao CSS (#8a6d00 e #77767b)
 * para atingir contraste AA (4,5:1) em texto de 12 sp; os fundos sao os mesmos.
 */
enum class MinumTone(val colors: MinumTonePair) {
    Good(MinumTonePair(Color(0xFFE6F6EC), Color(0xFF1B7A47))),
    Caution(MinumTonePair(Color(0xFFFDF3D7), Color(0xFF846800))),
    Bad(MinumTonePair(Color(0xFFFDECEA), Color(0xFF8A1F1F))),
    Neutral(MinumTonePair(Color(0xFFF0F0F0), Color(0xFF6B6A6F))),
    Info(MinumTonePair(Color(0xFFEEF3F9), Color(0xFF3A5C8F))),
    Mint(MinumTonePair(Color(0xFFEAF5F1), Color(0xFF0D5C47)))
}

/** Avisos (`.mn-callout--*`): fundo, borda e texto. */
enum class MinumCalloutTone(val container: Color, val border: Color, val content: Color) {
    Info(Color(0xFFF4F7FA), Color(0xFFD9E3F2), MinumColors.Text),
    Warning(Color(0xFFFDF3D7), Color(0xFFECD9A0), Color(0xFF6B5400)),
    Danger(Color(0xFFFDECEA), Color(0xFFF3C9C3), Color(0xFF8A1F1F)),
    Success(Color(0xFFE6F6EC), Color(0xFFC6E6D3), Color(0xFF1B7A47))
}

/** Cor do numero de um KPI (`.mn-kpi__value--*`). */
enum class MinumValueTone(val color: Color) {
    Default(MinumColors.Dark),
    Good(MinumColors.SecondaryContent),
    Bad(Color(0xFF8A1F1F)),
    Warn(Color(0xFF8A6D00))
}

object MinumSpacing {
    val None = 0.dp
    val Xxs = 2.dp
    val Xs = 4.dp
    val Sm = 8.dp
    val Md = 12.dp
    val Lg = 16.dp
    val Xl = 24.dp
    val Xxl = 32.dp

    /** Margem lateral das telas no celular (o backoffice usa 34 px em tela larga). */
    val ScreenHorizontal = Lg

    /** Respiro interno de card no celular (o CSS usa 22 px). */
    val CardPadding = Lg
}

object MinumRadii {
    val Chip = 5.dp       // .mn-chip
    val Small = 6.dp      // item do controle segmentado, botoes de ordem
    val Control = 9.dp    // .mn-btn, .mn-input, .mn-callout, .mn-order, filtros
    val Metric = 10.dp    // .mn-metric, .mn-stop__detail
    val Card = 12.dp      // .mn-card, .mn-kpicard, .mn-map, modal
    val Sheet = 16.dp     // folhas inferiores (adaptacao do drawer para celular)
}

object MinumSizes {
    /** Area minima de toque (Material e WCAG). */
    val TouchTarget = 48.dp
    val ButtonSmallHeight = 40.dp
    val IconSmall = 16.dp
    val IconControl = 20.dp
    val IconNavigation = 24.dp
    val IconState = 32.dp
    val StopBadge = 28.dp        // .mn-stop__n (26 px no CSS)
    val EmptyIconBox = 56.dp
    val Border = 1.dp
    val FocusRing = 3.dp         // box-shadow 0 0 0 3px var(--mn-accent)
    val ProgressHeight = 6.dp    // .mn-kpi__track
    val CardElevation = 1.dp
    val NoElevation = 0.dp
    val MapPin = 28.dp
    val EmptyMessageMaxWidth = 420.dp  // .mn-emptybox span
    val LogoSmall = 28.dp
    val LogoMedium = 40.dp
    val LogoLarge = 64.dp
    val LoginHeroHeight = 248.dp  // faixa escura do topo do login
    val SheetPeekHeight = 132.dp  // parte visivel da gaveta do Criar rota sobre o mapa
    val SheetMaxHeight = 680.dp
    val SheetListMaxHeight = 460.dp
    val SheetShadow = 8.dp
    val OverlayShadow = 4.dp      // paineis flutuantes sobre o mapa de navegacao
    val DialogListMaxHeight = 360.dp
}

/** Limites do dominio de rotas exibidos na interface (modulo Rotas:: do backoffice). */
object MinumRouteLimits {
    /** Igual a `Rotas::RouteStop::MAX_STOPS_PER_ROUTE`. */
    const val MAX_STOPS_PER_ROUTE = 24
}
