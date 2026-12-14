package com.xateenergia.vendedoresminum.presentation.screens.visit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import com.xateenergia.vendedoresminum.domain.model.AttendancePanelMode
import com.xateenergia.vendedoresminum.domain.model.VisitFeedbackRules
import com.xateenergia.vendedoresminum.domain.model.Coordinate
import com.xateenergia.vendedoresminum.domain.model.Customer
import com.xateenergia.vendedoresminum.domain.model.VisitAttendance
import com.xateenergia.vendedoresminum.domain.model.VisitAttendanceStatus
import com.xateenergia.vendedoresminum.presentation.components.LocalMinumClock
import com.xateenergia.vendedoresminum.presentation.components.MinumBottomSheet
import com.xateenergia.vendedoresminum.presentation.components.MinumButton
import com.xateenergia.vendedoresminum.presentation.components.MinumButtonVariant
import com.xateenergia.vendedoresminum.presentation.components.MinumCallout
import com.xateenergia.vendedoresminum.presentation.components.MinumDetailSection
import com.xateenergia.vendedoresminum.presentation.components.MinumFilterChip
import com.xateenergia.vendedoresminum.presentation.components.MinumFilterRow
import com.xateenergia.vendedoresminum.presentation.components.MinumMetricsGrid
import com.xateenergia.vendedoresminum.presentation.components.MinumMissingValue
import com.xateenergia.vendedoresminum.presentation.components.MinumSegmented
import com.xateenergia.vendedoresminum.presentation.components.MinumStatusPill
import com.xateenergia.vendedoresminum.presentation.components.MinumTextButton
import com.xateenergia.vendedoresminum.presentation.components.MinumTextFieldDefaults
import com.xateenergia.vendedoresminum.presentation.theme.MinumCalloutTone
import com.xateenergia.vendedoresminum.presentation.theme.MinumColors
import com.xateenergia.vendedoresminum.presentation.theme.MinumRadii
import com.xateenergia.vendedoresminum.presentation.theme.MinumSizes
import com.xateenergia.vendedoresminum.presentation.theme.MinumSpacing
import com.xateenergia.vendedoresminum.presentation.theme.MinumTextStyles
import com.xateenergia.vendedoresminum.presentation.vocabulary.MinumFormat
import com.xateenergia.vendedoresminum.presentation.vocabulary.RouteVocabulary
import com.xateenergia.vendedoresminum.presentation.vocabulary.StatusLabel
import com.xateenergia.vendedoresminum.utils.GeoUtils
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.ZoneOffset
import java.util.Date
import kotlinx.coroutines.delay

/**
 * Gaveta unificada do novo fluxo manual. Cada estado usa o mesmo cliente e o
 * mesmo registro de atendimento, evitando que um retorno apague a visita anterior.
 */
@Composable
fun VisitAttendanceSheet(
    mode: AttendancePanelMode,
    customer: Customer,
    attendances: List<VisitAttendance>,
    activeAttendance: VisitAttendance?,
    currentLocation: Coordinate?,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onStartCheckIn: () -> Unit,
    onCheckout: () -> Unit,
    onNewCheckIn: () -> Unit,
    onCall: () -> Unit,
    onSaveOutcome: (Boolean, String, String?, String?, String, String) -> Unit
) {
    when (mode) {
        AttendancePanelMode.HIDDEN -> Unit
        AttendancePanelMode.PRE_CHECK_IN -> PreCheckInSheet(
            customer = customer,
            attendances = attendances,
            currentLocation = currentLocation,
            onDismiss = onDismiss,
            onStartCheckIn = onStartCheckIn,
            onCall = onCall
        )
        AttendancePanelMode.IN_PROGRESS -> activeAttendance?.let { attendance ->
            InProgressAttendanceSheet(
                customer = customer,
                attendance = attendance,
                onDismiss = onDismiss,
                onCheckout = onCheckout,
                onCall = onCall
            )
        }
        AttendancePanelMode.POST_CHECK_OUT -> activeAttendance?.let { attendance ->
            CheckoutOutcomeSheet(
                customer = customer,
                attendance = attendance,
                isSaving = isSaving,
                onDismiss = onDismiss,
                onCall = onCall,
                onSaveOutcome = onSaveOutcome
            )
        }
        AttendancePanelMode.RETURN_LIST -> ReturnListSheet(
            customer = customer,
            attendances = attendances,
            onDismiss = onDismiss,
            onNewCheckIn = onNewCheckIn,
            onCall = onCall
        )
    }
}

@Composable
private fun PreCheckInSheet(
    customer: Customer,
    attendances: List<VisitAttendance>,
    currentLocation: Coordinate?,
    onDismiss: () -> Unit,
    onStartCheckIn: () -> Unit,
    onCall: () -> Unit
) {
    val todayCount = attendances.count { isToday(it.checkInAt) }
    val distance = currentLocation?.let { GeoUtils.haversineDistanceMeters(it, customer.coordinate) }

    MinumBottomSheet(
        eyebrow = "Atendimento ao cliente",
        title = customer.name,
        subtitle = companyOf(customer),
        onDismiss = onDismiss
    ) {
        AttendanceInfoPanel(
            label = "Distância atual",
            value = distance?.let(MinumFormat::distance) ?: "GPS indisponível",
            help = if (distance == null) {
                "Ative a localização para validar o check-in."
            } else {
                "Medida em linha reta até o cliente."
            },
            status = RouteVocabulary.proximity(distance)
        )
        AttendanceInfoPanel(
            label = "Atendimentos hoje",
            value = if (todayCount == 1) "1 atendimento" else "${MinumFormat.integer(todayCount)} atendimentos",
            help = if (todayCount == 0) {
                "Nenhum check-in feito neste cliente hoje."
            } else {
                "Os atendimentos anteriores permanecem no histórico."
            }
        )
        AttendanceActions(
            phone = customer.phone,
            onCall = onCall,
            primaryLabel = "Iniciar check-in",
            primaryIcon = Icons.Default.CheckCircle,
            onPrimary = onStartCheckIn,
            note = "O horário e a posição do GPS serão registrados no início do atendimento."
        )
    }
}

@Composable
private fun InProgressAttendanceSheet(
    customer: Customer,
    attendance: VisitAttendance,
    onDismiss: () -> Unit,
    onCheckout: () -> Unit,
    onCall: () -> Unit
) {
    val clock = LocalMinumClock.current
    var now by remember(attendance.id) { mutableStateOf(clock()) }
    LaunchedEffect(attendance.id) {
        while (true) {
            now = clock()
            delay(1_000)
        }
    }
    val elapsedSeconds = ((now - attendance.checkInAt) / 1_000L).coerceAtLeast(0L)

    MinumBottomSheet(
        eyebrow = "Check-in em andamento",
        title = customer.name,
        subtitle = companyOf(customer),
        onDismiss = onDismiss,
        headerTrailing = { MinumStatusPill(RouteVocabulary.InVisit, small = true) }
    ) {
        AttendancePanel {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(MinumSpacing.Md),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Timer,
                    contentDescription = null,
                    tint = MinumColors.Primary,
                    modifier = Modifier.size(MinumSizes.IconState)
                )
                Column(
                    modifier = Modifier.semantics(mergeDescendants = true) {},
                    verticalArrangement = Arrangement.spacedBy(MinumSpacing.Xxs)
                ) {
                    Text("Tempo no cliente", style = MinumTextStyles.MetricLabel, color = MinumColors.TextSecondary)
                    Text(formatElapsed(elapsedSeconds), style = MinumTextStyles.KpiCardValue, color = MinumColors.Dark)
                    Text(
                        text = "Desde ${formatHour(attendance.checkInAt)}",
                        style = MinumTextStyles.Help,
                        color = MinumColors.TextSecondary
                    )
                }
            }
        }
        GpsValidationPanel(
            distanceMeters = attendance.checkInDistanceToCustomerMeters,
            accuracyMeters = attendance.checkInAccuracyMeters,
            actionLabel = "no check-in"
        )
        AttendanceActions(
            phone = customer.phone,
            onCall = onCall,
            primaryLabel = "Fazer checkout",
            onPrimary = onCheckout,
            note = "Ao fazer checkout, informe o resultado e o feedback deste atendimento."
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CheckoutOutcomeSheet(
    customer: Customer,
    attendance: VisitAttendance,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onCall: () -> Unit,
    onSaveOutcome: (Boolean, String, String?, String?, String, String) -> Unit
) {
    var wasVisited by remember(attendance.id) { mutableStateOf(true) }
    var feedback by remember(attendance.id) { mutableStateOf("") }
    var notVisitedReason by remember(attendance.id) { mutableStateOf<String?>(null) }
    var commercialOutcome by remember(attendance.id) { mutableStateOf<String?>(null) }
    var nextAction by remember(attendance.id) { mutableStateOf("") }
    var nextActionDueDate by remember(attendance.id) { mutableStateOf("") }
    var showReturnDatePicker by remember(attendance.id) { mutableStateOf(false) }
    val returnDatePickerState = rememberDatePickerState()
    val feedbackCheck = VisitFeedbackRules.check(feedback)
    val canSave = feedbackCheck.isValid && !isSaving

    MinumBottomSheet(
        eyebrow = "Finalizar atendimento",
        title = customer.name,
        subtitle = companyOf(customer),
        onDismiss = onDismiss
    ) {
        MinumDetailSection(title = "Resumo do atendimento") {
            MinumMetricsGrid(
                items = listOf(
                    "Check-in" to formatDateTime(attendance.checkInAt),
                    "Checkout" to (attendance.checkOutAt?.let(::formatDateTime) ?: MinumMissingValue),
                    "Permanência" to (attendance.visitDurationSeconds?.let(::formatElapsed) ?: MinumMissingValue)
                )
            )
        }
        GpsValidationPanel(
            distanceMeters = attendance.checkOutDistanceToCustomerMeters,
            accuracyMeters = attendance.checkOutAccuracyMeters,
            actionLabel = "no checkout"
        )
        if (!customer.phone.isNullOrBlank()) {
            MinumTextButton(text = "Ligar para cliente", onClick = onCall, icon = Icons.Default.Call)
        }

        Column(verticalArrangement = Arrangement.spacedBy(MinumSpacing.Sm)) {
            Text("Qual foi o resultado?", style = MinumTextStyles.FieldLabel, color = MinumColors.Text)
            MinumSegmented(
                options = listOf(true, false),
                selected = wasVisited,
                onSelect = { wasVisited = it },
                label = { visited ->
                    if (visited) RouteVocabulary.Visited.label else RouteVocabulary.NotVisited.label
                },
                enabled = !isSaving,
                modifier = Modifier.fillMaxWidth()
            )
        }

        OutlinedTextField(
            value = feedback,
            onValueChange = { feedback = it },
            label = { Text(if (wasVisited) "Como foi a visita?" else "Por que não foi possível atender?") },
            placeholder = {
                Text(if (wasVisited) "Descreva a conversa e o próximo passo..." else "Descreva o motivo do não atendimento...")
            },
            supportingText = {
                // Espaços e pontuação não contam; o aviso diz o que ainda falta.
                Text(
                    if (feedback.isBlank()) {
                        "Mínimo de ${VisitFeedbackRules.MIN_CHARACTERS} letras ou números"
                    } else {
                        feedbackCheck.problem
                            ?: "${feedbackCheck.characterCount} letras ou números"
                    }
                )
            },
            isError = feedback.isNotBlank() && !feedbackCheck.isValid,
            modifier = Modifier.fillMaxWidth(),
            minLines = 3,
            maxLines = 6,
            enabled = !isSaving,
            shape = RoundedCornerShape(MinumRadii.Control),
            colors = MinumTextFieldDefaults.colors()
        )

        Column(verticalArrangement = Arrangement.spacedBy(MinumSpacing.Sm)) {
            Text(
                text = if (wasVisited) "Resultado comercial (opcional)" else "Motivo padronizado (opcional)",
                style = MinumTextStyles.FieldLabel,
                color = MinumColors.Text
            )
            MinumFilterRow(contentPadding = PaddingValues(MinumSpacing.None)) {
                val options = if (wasVisited) COMMERCIAL_OUTCOMES else NOT_VISITED_REASONS
                options.forEach { option ->
                    val selected = if (wasVisited) commercialOutcome == option else notVisitedReason == option
                    MinumFilterChip(
                        label = OPTION_LABELS[option] ?: option,
                        selected = selected,
                        onClick = {
                            if (isSaving) return@MinumFilterChip
                            if (wasVisited) commercialOutcome = option else notVisitedReason = option
                        }
                    )
                }
            }
        }

        OutlinedTextField(
            value = nextAction,
            onValueChange = { value ->
                nextAction = value
                if (value.isBlank()) nextActionDueDate = ""
            },
            label = { Text("Próximo passo (opcional)") },
            placeholder = { Text("Ex.: Enviar proposta comercial") },
            modifier = Modifier.fillMaxWidth(),
            enabled = !isSaving,
            singleLine = true,
            shape = RoundedCornerShape(MinumRadii.Control),
            colors = MinumTextFieldDefaults.colors()
        )

        Column(verticalArrangement = Arrangement.spacedBy(MinumSpacing.Xs)) {
            MinumButton(
                text = nextActionDueDate.takeIf { it.isNotBlank() }
                    ?.let { "Revisita em ${MinumFormat.date(it)}" }
                    ?: "Data de revisita (opcional)",
                onClick = { showReturnDatePicker = true },
                variant = MinumButtonVariant.Outline,
                icon = Icons.Default.CalendarToday,
                enabled = nextAction.isNotBlank() && !isSaving,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                text = if (nextAction.isBlank()) {
                    "Informe o próximo passo para escolher a data de revisita."
                } else {
                    "Selecione a data no calendário."
                },
                style = MinumTextStyles.Help,
                color = MinumColors.TextSecondary
            )
        }

        MinumButton(
            text = if (isSaving) "Salvando..." else "Salvar atendimento",
            onClick = {
                onSaveOutcome(
                    wasVisited,
                    feedback,
                    notVisitedReason,
                    commercialOutcome,
                    nextAction,
                    nextActionDueDate
                )
            },
            enabled = canSave,
            loading = isSaving,
            modifier = Modifier.fillMaxWidth()
        )
    }

    if (showReturnDatePicker) {
        DatePickerDialog(
            onDismissRequest = { showReturnDatePicker = false },
            colors = DatePickerDefaults.colors(containerColor = MinumColors.Surface),
            confirmButton = {
                MinumTextButton(
                    text = "Confirmar",
                    onClick = {
                        returnDatePickerState.selectedDateMillis?.let { selectedMillis ->
                            nextActionDueDate = formatReturnDate(selectedMillis)
                        }
                        showReturnDatePicker = false
                    }
                )
            },
            dismissButton = {
                MinumTextButton(text = "Cancelar", onClick = { showReturnDatePicker = false })
            }
        ) {
            DatePicker(
                state = returnDatePickerState,
                colors = DatePickerDefaults.colors(
                    containerColor = MinumColors.Surface,
                    selectedDayContainerColor = MinumColors.Primary,
                    selectedDayContentColor = MinumColors.OnPrimary,
                    todayDateBorderColor = MinumColors.Primary,
                    todayContentColor = MinumColors.SecondaryContent
                )
            )
        }
    }
}

@Composable
private fun ReturnListSheet(
    customer: Customer,
    attendances: List<VisitAttendance>,
    onDismiss: () -> Unit,
    onNewCheckIn: () -> Unit,
    onCall: () -> Unit
) {
    MinumBottomSheet(
        eyebrow = "Histórico de atendimentos",
        title = customer.name,
        subtitle = companyOf(customer),
        onDismiss = onDismiss
    ) {
        if (attendances.isEmpty()) {
            MinumCallout(
                tone = MinumCalloutTone.Info,
                text = "Nenhum atendimento registrado para este cliente nesta rota."
            )
        } else {
            MinumDetailSection(title = "Atendimentos (${attendances.size})") {
                attendances.sortedByDescending { it.checkInAt }.forEachIndexed { index, attendance ->
                    PreviousAttendancePanel(attendance = attendance, number = attendances.size - index)
                }
            }
        }
        AttendanceActions(
            phone = customer.phone,
            onCall = onCall,
            primaryLabel = "Novo check-in",
            onPrimary = onNewCheckIn
        )
    }
}

/** Botoes de rodape das gavetas: ligar (contorno) e a acao principal. */
@Composable
private fun AttendanceActions(
    phone: String?,
    onCall: () -> Unit,
    primaryLabel: String,
    onPrimary: () -> Unit,
    primaryIcon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    note: String? = null
) {
    Column(verticalArrangement = Arrangement.spacedBy(MinumSpacing.Sm)) {
        if (!phone.isNullOrBlank()) {
            MinumButton(
                text = "Ligar para cliente",
                onClick = onCall,
                variant = MinumButtonVariant.Outline,
                icon = Icons.Default.Call,
                modifier = Modifier.fillMaxWidth()
            )
        }
        MinumButton(
            text = primaryLabel,
            onClick = onPrimary,
            icon = primaryIcon,
            modifier = Modifier.fillMaxWidth()
        )
        note?.let { Text(it, style = MinumTextStyles.Help, color = MinumColors.TextSecondary) }
    }
}

/** Painel claro (`.mn-metric`) usado dentro das gavetas. */
@Composable
private fun AttendancePanel(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(MinumRadii.Metric),
        color = MinumColors.TileBackground,
        contentColor = MinumColors.Text
    ) {
        Column(
            modifier = Modifier.padding(MinumSpacing.Md),
            verticalArrangement = Arrangement.spacedBy(MinumSpacing.Xs),
            content = content
        )
    }
}

@Composable
private fun AttendanceInfoPanel(
    label: String,
    value: String,
    help: String,
    status: StatusLabel? = null
) {
    AttendancePanel {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(MinumSpacing.Sm),
            verticalAlignment = Alignment.Top
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .semantics(mergeDescendants = true) {},
                verticalArrangement = Arrangement.spacedBy(MinumSpacing.Xxs)
            ) {
                Text(label, style = MinumTextStyles.MetricLabel, color = MinumColors.TextSecondary)
                Text(value, style = MinumTextStyles.MetricValue, color = MinumColors.Dark)
            }
            status?.let { MinumStatusPill(it, small = true) }
        }
        Text(help, style = MinumTextStyles.Help, color = MinumColors.TextSecondary)
    }
}

/** Validacao do GPS com a mesma faixa de proximidade do backoffice. */
@Composable
private fun GpsValidationPanel(distanceMeters: Double?, accuracyMeters: Float?, actionLabel: String) {
    val proximity = RouteVocabulary.proximity(distanceMeters)
    val supporting = buildString {
        append("Distância ")
        append(distanceMeters?.let(MinumFormat::distance) ?: "indisponível")
        append(" $actionLabel")
        accuracyMeters?.let { append(" · precisão ±${MinumFormat.integer(it.toInt())} m") }
    }
    AttendanceInfoPanel(
        label = "Validação do GPS",
        value = proximity.label,
        help = supporting,
        status = proximity
    )
}

@Composable
private fun PreviousAttendancePanel(attendance: VisitAttendance, number: Int) {
    AttendancePanel {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(MinumSpacing.Sm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Atendimento $number",
                style = MinumTextStyles.RowName,
                color = MinumColors.Text,
                modifier = Modifier.weight(1f)
            )
            MinumStatusPill(status = attendanceStatus(attendance.status), small = true)
        }
        Text(
            text = "Entrada: ${formatDateTime(attendance.checkInAt)} · Saída: " +
                (attendance.checkOutAt?.let(::formatHour) ?: MinumMissingValue),
            style = MinumTextStyles.RowSub,
            color = MinumColors.TextSecondary
        )
        Text(
            text = "Permanência: ${attendance.visitDurationSeconds?.let(::formatElapsed) ?: MinumMissingValue}",
            style = MinumTextStyles.RowSub,
            color = MinumColors.TextSecondary
        )
        attendance.feedback?.takeIf { it.isNotBlank() }?.let {
            Text(
                text = it,
                style = MinumTextStyles.Help,
                color = MinumColors.Text,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun attendanceStatus(status: VisitAttendanceStatus): StatusLabel = when (status) {
    VisitAttendanceStatus.VISITED -> RouteVocabulary.Visited
    VisitAttendanceStatus.NOT_VISITED -> RouteVocabulary.NotVisited
    VisitAttendanceStatus.IN_PROGRESS -> RouteVocabulary.InVisit
    VisitAttendanceStatus.AWAITING_FEEDBACK -> RouteVocabulary.AwaitingFeedback
}

private fun companyOf(customer: Customer): String =
    customer.clientName?.takeIf { it.isNotBlank() }
        ?: customer.cnpjCpf?.takeIf { it.isNotBlank() }
        ?: "Empresa não informada"

/*
 * Valores gravados no Firebase: mantidos sem acento para nao mudar o dado que o
 * backoffice ja le. OPTION_LABELS so altera o texto exibido.
 */
private val COMMERCIAL_OUTCOMES = listOf(
    "Interessado",
    "Proposta solicitada",
    "Em negociacao",
    "Venda realizada",
    "Sem interesse"
)

private val NOT_VISITED_REASONS = listOf(
    "Sem responsavel no local",
    "Cliente fechado",
    "Endereco incorreto",
    "Reagendar visita",
    "Sem interesse"
)

private val OPTION_LABELS = mapOf(
    "Em negociacao" to "Em negociação",
    "Sem responsavel no local" to "Sem responsável no local",
    "Endereco incorreto" to "Endereço incorreto"
)

private fun isToday(timestamp: Long): Boolean {
    val formatter = SimpleDateFormat("yyyyMMdd", MinumFormat.PtBr)
    return formatter.format(Date(timestamp)) == formatter.format(Date())
}

private fun formatDateTime(timestamp: Long): String =
    SimpleDateFormat("dd/MM/yyyy HH:mm", MinumFormat.PtBr).format(Date(timestamp))

private fun formatHour(timestamp: Long): String =
    SimpleDateFormat("HH:mm", MinumFormat.PtBr).format(Date(timestamp))

/** O DatePicker entrega meia-noite em UTC; mantemos a data sem deslocamento de fuso. */
private fun formatReturnDate(selectedMillis: Long): String =
    Instant.ofEpochMilli(selectedMillis).atZone(ZoneOffset.UTC).toLocalDate().toString()

/** Cronometro do atendimento: inclui segundos abaixo de 1 minuto. */
private fun formatElapsed(seconds: Long): String {
    val hours = seconds / 3_600
    val minutes = (seconds % 3_600) / 60
    val remainingSeconds = seconds % 60
    return when {
        hours > 0 -> "${hours}h ${minutes.toString().padStart(2, '0')} min"
        minutes > 0 -> "$minutes min"
        else -> "$remainingSeconds s"
    }
}
