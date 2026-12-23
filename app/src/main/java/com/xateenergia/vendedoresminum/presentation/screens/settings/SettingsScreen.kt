package com.xateenergia.vendedoresminum.presentation.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.hilt.navigation.compose.hiltViewModel
import com.xateenergia.vendedoresminum.presentation.components.AppScaffold
import com.xateenergia.vendedoresminum.presentation.components.MinumButton
import com.xateenergia.vendedoresminum.presentation.components.MinumButtonVariant
import com.xateenergia.vendedoresminum.presentation.components.MinumCallout
import com.xateenergia.vendedoresminum.presentation.components.MinumCard
import com.xateenergia.vendedoresminum.presentation.components.MinumCardHeader
import com.xateenergia.vendedoresminum.presentation.components.MinumPageHeader
import com.xateenergia.vendedoresminum.presentation.components.MinumRowDivider
import com.xateenergia.vendedoresminum.presentation.components.MinumSegmented
import com.xateenergia.vendedoresminum.presentation.components.MinumTextButton
import com.xateenergia.vendedoresminum.presentation.components.MinumTextFieldDefaults
import com.xateenergia.vendedoresminum.presentation.theme.MinumCalloutTone
import com.xateenergia.vendedoresminum.presentation.theme.MinumColors
import com.xateenergia.vendedoresminum.presentation.theme.MinumRadii
import com.xateenergia.vendedoresminum.presentation.theme.MinumSizes
import com.xateenergia.vendedoresminum.presentation.theme.MinumSpacing
import com.xateenergia.vendedoresminum.presentation.theme.MinumTextStyles
import com.xateenergia.vendedoresminum.shared.field.OutboxSummary
import com.xateenergia.vendedoresminum.shared.field.ServerConfig

private val RadiusOptionsKm = listOf(1.0, 2.0, 5.0, 10.0, 20.0)
private const val MAP_MODE_NORMAL = "NORMAL"
private const val MAP_MODE_SATELLITE = "SATELLITE"
private val MapModeOptions = listOf(MAP_MODE_NORMAL, MAP_MODE_SATELLITE)

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onOpenDevTools: (() -> Unit)? = null,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    SettingsContent(
        state = state,
        onBack = onBack,
        onMessageShown = viewModel::clearMessage,
        onDefaultRadiusChange = viewModel::setDefaultRadius,
        onMapModeChange = viewModel::setMapMode,
        onOnlyActiveByDefaultChange = viewModel::setOnlyActiveByDefault,
        onClearAllData = viewModel::clearAllData,
        onOpenDevTools = onOpenDevTools,
        onSaveServer = viewModel::saveServer,
        onResendQueue = viewModel::resendQueue
    )
}

/** Corpo sem ViewModel: usado pela tela e pelas capturas de tela dos testes. */
@Composable
internal fun SettingsContent(
    state: SettingsUiState,
    onBack: () -> Unit,
    onMessageShown: () -> Unit,
    onDefaultRadiusChange: (Double) -> Unit,
    onMapModeChange: (String) -> Unit,
    onOnlyActiveByDefaultChange: (Boolean) -> Unit,
    onClearAllData: () -> Unit,
    /** So no APK de debug; null esconde a entrada. */
    onOpenDevTools: (() -> Unit)? = null,
    onSaveServer: (sellerName: String, address: String, accessToken: String) -> Unit = { _, _, _ -> },
    onResendQueue: () -> Unit = {}
) {
    val snackbarHostState = remember { SnackbarHostState() }
    var showConfirmClear by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(state.message) {
        state.message?.let { message ->
            snackbarHostState.showSnackbar(message)
            onMessageShown()
        }
    }

    AppScaffold(
        title = "Configurações",
        onBack = onBack,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = MinumSpacing.ScreenHorizontal, vertical = MinumSpacing.Xl),
            verticalArrangement = Arrangement.spacedBy(MinumSpacing.Lg)
        ) {
            MinumPageHeader(
                eyebrow = "Preferências",
                title = "Ajustes para o seu dia",
                lead = "Personalize o planejamento neste aparelho sem alterar a base compartilhada."
            )

            SettingsCard(
                title = "Planejamento",
                help = "Defina como uma nova rota começa."
            ) {
                PreferenceLabel(
                    title = "Raio padrão de busca",
                    help = "Usado ao abrir uma nova rota de visitas."
                )
                MinumSegmented(
                    options = RadiusOptionsKm,
                    selected = state.defaultRadiusKm,
                    onSelect = onDefaultRadiusChange,
                    label = { "${it.toInt()} km" },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            SettingsCard(
                title = "Mapa e clientes",
                help = "Ajustes de consulta para trabalhar com mais clareza."
            ) {
                PreferenceLabel(
                    title = "Visualização do mapa",
                    help = "Camada usada ao planejar visitas."
                )
                MinumSegmented(
                    options = MapModeOptions,
                    selected = state.mapMode,
                    onSelect = onMapModeChange,
                    label = { mode -> if (mode == MAP_MODE_SATELLITE) "Satélite" else "Padrão" },
                    modifier = Modifier.fillMaxWidth()
                )
                MinumRowDivider()
                PreferenceToggle(
                    title = "Priorizar clientes ativos",
                    help = "Oculta cadastros inativos ao iniciar uma busca.",
                    checked = state.onlyActiveByDefault,
                    onCheckedChange = onOnlyActiveByDefaultChange
                )
            }

            SendingCard(
                server = state.server,
                outbox = state.outbox,
                onSaveServer = onSaveServer,
                onResendQueue = onResendQueue
            )

            SettingsCard(
                title = "Armazenamento local",
                help = "Use apenas para recomeçar do zero neste aparelho."
            ) {
                MinumButton(
                    text = "Apagar dados deste aparelho",
                    onClick = { showConfirmClear = true },
                    variant = MinumButtonVariant.SoftDanger,
                    enabled = !state.isClearing,
                    loading = state.isClearing,
                    icon = Icons.Default.DeleteOutline,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "Apaga rotas planejadas e clientes salvos. As visitas e as fotos continuam guardadas.",
                    style = MinumTextStyles.Help,
                    color = MinumColors.TextSecondary
                )
            }

            if (onOpenDevTools != null) {
                MinumTextButton(text = "Modo de teste (só no debug)", onClick = onOpenDevTools)
            }
        }
    }

    if (showConfirmClear) {
        AlertDialog(
            onDismissRequest = { showConfirmClear = false },
            containerColor = MinumColors.Surface,
            title = { Text("Apagar dados deste aparelho?", style = MinumTextStyles.SheetTitle) },
            text = {
                Text(
                    text = "Rotas planejadas e clientes salvos neste celular serão apagados e não poderão ser recuperados. " +
                        "As visitas do campo, a fila de envio e as fotos continuam guardadas para não perder o que ainda não foi enviado.",
                    style = MinumTextStyles.Callout,
                    color = MinumColors.Text
                )
            },
            confirmButton = {
                MinumButton(
                    text = "Apagar dados",
                    variant = MinumButtonVariant.Danger,
                    onClick = {
                        showConfirmClear = false
                        onClearAllData()
                    }
                )
            },
            dismissButton = {
                MinumTextButton(text = "Cancelar", onClick = { showConfirmClear = false })
            }
        )
    }
}

@Composable
private fun SettingsCard(
    title: String,
    help: String,
    content: @Composable ColumnScope.() -> Unit
) {
    MinumCard(modifier = Modifier.fillMaxWidth()) {
        MinumCardHeader(title = title, help = help)
        content()
    }
}

@Composable
internal fun SendingCard(
    server: ServerConfig,
    outbox: OutboxSummary,
    onSaveServer: (sellerName: String, address: String, accessToken: String) -> Unit,
    onResendQueue: () -> Unit
) {
    SettingsCard(
        title = "Envio das visitas",
        help = "O comentário de cada visita vira uma nota no cliente, no Odoo. " +
            "Sem internet, fica guardado e sai quando houver conexão."
    ) {
        ServerForm(server = server, onSave = onSaveServer)
        OutboxStatusSummary(outbox = outbox, isConfigured = server.isConfigured, onResend = onResendQueue)
    }
}

/** Quem envia e para onde. So grava ao tocar em Salvar; um erro nao apaga o que foi digitado. */
@Composable
private fun ServerForm(
    server: ServerConfig,
    onSave: (sellerName: String, address: String, accessToken: String) -> Unit
) {
    var sellerName by rememberSaveable(server) { mutableStateOf(server.sellerName) }
    var address by rememberSaveable(server) { mutableStateOf(server.baseUrl) }
    // Sem rememberSaveable de proposito: o codigo de acesso nao vai para o estado salvo da tela.
    var accessToken by remember(server) { mutableStateOf(server.accessToken) }

    ServerField(
        value = sellerName,
        onValueChange = { sellerName = it },
        label = "Seu nome",
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words)
    )
    ServerField(
        value = address,
        onValueChange = { address = it },
        label = "Endereço do servidor",
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri)
    )
    ServerField(
        value = accessToken,
        onValueChange = { accessToken = it },
        label = "Código de acesso",
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        visualTransformation = PasswordVisualTransformation()
    )
    MinumButton(
        text = "Salvar",
        onClick = { onSave(sellerName, address, accessToken) },
        enabled = sellerName != server.sellerName || address != server.baseUrl || accessToken != server.accessToken,
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun ServerField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    keyboardOptions: KeyboardOptions,
    visualTransformation: VisualTransformation = VisualTransformation.None
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = keyboardOptions,
        visualTransformation = visualTransformation,
        shape = RoundedCornerShape(MinumRadii.Control),
        colors = MinumTextFieldDefaults.colors(),
        modifier = Modifier.fillMaxWidth()
    )
}

/** O que ainda nao chegou ao Odoo, por que, e como tentar de novo. */
@Composable
private fun OutboxStatusSummary(outbox: OutboxSummary, isConfigured: Boolean, onResend: () -> Unit) {
    val waiting = outbox.pending + outbox.rejected + outbox.unlinked
    if (waiting == 0) {
        Text(
            text = "Nenhuma visita esperando envio.",
            style = MinumTextStyles.Help,
            color = MinumColors.TextSecondary
        )
        return
    }
    val hasProblem = outbox.rejected > 0 || outbox.lastError != null
    MinumCallout(
        tone = if (hasProblem || outbox.unlinked > 0) MinumCalloutTone.Warning else MinumCalloutTone.Info,
        title = if (waiting == 1) "1 visita guardada no aparelho" else "$waiting visitas guardadas no aparelho",
        text = buildList {
            if (outbox.pending > 0) add("Na fila: ${outbox.pending}.")
            if (outbox.rejected > 0) add("Recusadas: ${outbox.rejected}.")
            if (outbox.unlinked > 0) add("Sem vínculo com o Odoo: ${outbox.unlinked}.")
            outbox.lastError?.let { add("Último problema: ${it.trimEnd('.')}.") }
        }.joinToString(" ")
    )
    if (isConfigured && outbox.pending + outbox.rejected > 0) {
        MinumButton(
            text = "Tentar enviar agora",
            onClick = onResend,
            variant = MinumButtonVariant.Outline,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun PreferenceLabel(title: String, help: String) {
    Column(verticalArrangement = Arrangement.spacedBy(MinumSpacing.Xxs)) {
        Text(title, style = MinumTextStyles.FieldLabel, color = MinumColors.Text)
        Text(help, style = MinumTextStyles.Help, color = MinumColors.TextSecondary)
    }
}

/** Linha inteira clicavel (alvo >= 48 dp); o Switch e apenas indicador visual. */
@Composable
private fun PreferenceToggle(
    title: String,
    help: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = MinumSizes.TouchTarget)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MinumSpacing.Md)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            PreferenceLabel(title = title, help = help)
        }
        Switch(
            checked = checked,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MinumColors.Surface,
                checkedTrackColor = MinumColors.Primary,
                checkedBorderColor = MinumColors.Primary,
                uncheckedThumbColor = MinumColors.TextSecondary,
                uncheckedTrackColor = MinumColors.Track,
                uncheckedBorderColor = MinumColors.InputBorder
            )
        )
    }
}
