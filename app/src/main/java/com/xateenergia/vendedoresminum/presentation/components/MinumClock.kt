package com.xateenergia.vendedoresminum.presentation.components

import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Relógio usado pelas telas que mostram tempo decorrido (por exemplo, o
 * "Tempo no cliente" da visita). No app é o relógio do aparelho; as capturas
 * de tela fixam um horário para a imagem não mudar conforme o dia.
 */
val LocalMinumClock = staticCompositionLocalOf<() -> Long> { System::currentTimeMillis }
