package com.xateenergia.vendedoresminum.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.xateenergia.vendedoresminum.presentation.theme.MinumColors
import com.xateenergia.vendedoresminum.presentation.theme.MinumRadii
import com.xateenergia.vendedoresminum.presentation.theme.MinumSpacing
import com.xateenergia.vendedoresminum.presentation.theme.MinumTextStyles

/**
 * Quando verdadeiro, [MinumBottomSheet] desenha a folha dentro da propria tela,
 * sem abrir a janela do ModalBottomSheet. Usado apenas pelas capturas de tela
 * dos testes (o Paparazzi nao captura janelas separadas); o app nunca o liga.
 */
val LocalMinumInlineSheets = staticCompositionLocalOf { false }

/**
 * Adaptacao do `.mn-drawer` do backoffice para o celular: folha inferior com
 * cabecalho (rotulo, titulo, subtitulo, status e fechar) e corpo rolavel.
 *
 * A folha abre em outra janela, por cima da tela: um aviso mostrado na tela
 * ficaria escondido. Com [snackbarHostState], o aviso aparece dentro da folha.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MinumBottomSheet(
    title: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    eyebrow: String? = null,
    subtitle: String? = null,
    skipPartiallyExpanded: Boolean = true,
    headerTrailing: (@Composable RowScope.() -> Unit)? = null,
    snackbarHostState: SnackbarHostState? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    if (LocalMinumInlineSheets.current) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MinumColors.Scrim),
            contentAlignment = Alignment.BottomCenter
        ) {
            Column(
                modifier = modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(topStart = MinumRadii.Sheet, topEnd = MinumRadii.Sheet))
                    .background(MinumColors.Surface),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                BottomSheetDefaults.DragHandle(color = MinumColors.InputBorder)
                MinumSheetBody(title, eyebrow, subtitle, onDismiss, headerTrailing, content)
            }
        }
        return
    }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = skipPartiallyExpanded)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = modifier,
        shape = RoundedCornerShape(topStart = MinumRadii.Sheet, topEnd = MinumRadii.Sheet),
        containerColor = MinumColors.Surface,
        contentColor = MinumColors.Text,
        scrimColor = MinumColors.Scrim,
        dragHandle = { BottomSheetDefaults.DragHandle(color = MinumColors.InputBorder) }
    ) {
        Box {
            MinumSheetBody(title, eyebrow, subtitle, onDismiss, headerTrailing, content)
            snackbarHostState?.let { host ->
                SnackbarHost(
                    hostState = host,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                )
            }
        }
    }
}

@Composable
private fun MinumSheetBody(
    title: String,
    eyebrow: String?,
    subtitle: String?,
    onDismiss: () -> Unit,
    headerTrailing: (@Composable RowScope.() -> Unit)?,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        MinumSheetHeader(
            title = title,
            eyebrow = eyebrow,
            subtitle = subtitle,
            onClose = onDismiss,
            trailing = headerTrailing
        )
        MinumDivider()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = MinumSpacing.ScreenHorizontal, vertical = MinumSpacing.Lg)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(MinumSpacing.Lg + MinumSpacing.Xs),
            content = content
        )
    }
}

/** `.mn-drawer__head`. */
@Composable
fun MinumSheetHeader(
    title: String,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    eyebrow: String? = null,
    subtitle: String? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = MinumSpacing.ScreenHorizontal, end = MinumSpacing.Xs, bottom = MinumSpacing.Md),
        horizontalArrangement = Arrangement.spacedBy(MinumSpacing.Sm),
        verticalAlignment = Alignment.Top
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(MinumSpacing.Xxs)) {
            eyebrow?.let { MinumEyebrow(it) }
            Text(text = title, style = MinumTextStyles.SheetTitle, modifier = Modifier.semantics { heading() })
            subtitle?.let { Text(text = it, style = MinumTextStyles.Help) }
        }
        trailing?.let {
            Row(
                modifier = Modifier.padding(top = MinumSpacing.Md),
                horizontalArrangement = Arrangement.spacedBy(MinumSpacing.Sm),
                verticalAlignment = Alignment.CenterVertically,
                content = it
            )
        }
        IconButton(onClick = onClose) {
            Icon(Icons.Filled.Close, contentDescription = "Fechar", tint = MinumColors.TextSecondary)
        }
    }
}
