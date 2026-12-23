package com.xateenergia.vendedoresminum.presentation.screens.visit

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.BitmapFactory
import android.speech.RecognizerIntent
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.IconButton
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.xateenergia.vendedoresminum.shared.visit.StayTimer
import com.xateenergia.vendedoresminum.shared.visit.StopReason
import java.io.File
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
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
import androidx.compose.runtime.DisposableEffect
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
import com.xateenergia.vendedoresminum.shared.visit.VisitFeedbackRules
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
import com.xateenergia.vendedoresminum.presentation.components.MinumMissingValue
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
 * Gaveta unificada do atendimento. Cada estado usa o mesmo cliente e o mesmo
 * registro, evitando que um retorno apague a visita anterior.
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
    onNewCheckIn: () -> Unit,
    onCall: () -> Unit,
    draftFeedback: String = "",
    photos: List<AttendancePhoto> = emptyList(),
    onDraftChange: (String) -> Unit = {},
    onPhotoCaptured: (String) -> Unit = {},
    onRemovePhoto: (String) -> Unit = {},
    onCompleteVisit: (VisitCompletion) -> Unit = {},
    onMarkAbsent: (StopReason, String?) -> Unit = { _, _ -> },
    snackbarHostState: SnackbarHostState? = null,
    @Suppress("UNUSED_PARAMETER") onCheckout: () -> Unit = {},
    @Suppress("UNUSED_PARAMETER") onSaveOutcome: (Boolean, String, String?, String?, String, String) -> Unit =
        { _, _, _, _, _, _ -> }
) {
    when (mode) {
        AttendancePanelMode.HIDDEN -> Unit
        AttendancePanelMode.PRE_CHECK_IN -> PreCheckInSheet(
            customer = customer,
            attendances = attendances,
            currentLocation = currentLocation,
            isSaving = isSaving,
            onDismiss = onDismiss,
            onStartCheckIn = onStartCheckIn,
            onCall = onCall,
            onMarkAbsent = onMarkAbsent,
            snackbarHostState = snackbarHostState
        )
        // Check-out e feedback ficam na mesma ficha: nao ha mais um segundo passo.
        AttendancePanelMode.IN_PROGRESS,
        AttendancePanelMode.POST_CHECK_OUT -> activeAttendance?.let { attendance ->
            VisitSessionSheet(
                customer = customer,
                attendance = attendance,
                draftFeedback = draftFeedback,
                photos = photos,
                isSaving = isSaving,
                onDismiss = onDismiss,
                onCall = onCall,
                onDraftChange = onDraftChange,
                onPhotoCaptured = onPhotoCaptured,
                onRemovePhoto = onRemovePhoto,
                onCompleteVisit = onCompleteVisit,
                onMarkAbsent = onMarkAbsent,
                snackbarHostState = snackbarHostState
            )
        }
        AttendancePanelMode.RETURN_LIST -> ReturnListSheet(
            customer = customer,
            attendances = attendances,
            onDismiss = onDismiss,
            onNewCheckIn = onNewCheckIn,
            onCall = onCall,
            snackbarHostState = snackbarHostState
        )
    }
}

@Composable
private fun PreCheckInSheet(
    customer: Customer,
    attendances: List<VisitAttendance>,
    currentLocation: Coordinate?,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onStartCheckIn: () -> Unit,
    onCall: () -> Unit,
    onMarkAbsent: (StopReason, String?) -> Unit,
    snackbarHostState: SnackbarHostState?
) {
    var showAbsence by rememberSaveable(customer.id) { mutableStateOf(false) }
    val todayCount = attendances.count { isToday(it.checkInAt) }
    val distance = currentLocation?.let { GeoUtils.haversineDistanceMeters(it, customer.coordinate) }

    MinumBottomSheet(
        eyebrow = if (showAbsence) "Visita não realizada" else "Atendimento ao cliente",
        title = customer.name,
        subtitle = companyOf(customer),
        onDismiss = onDismiss,
        snackbarHostState = snackbarHostState
    ) {
        if (showAbsence) {
            AbsencePanel(isSaving = isSaving, onCancel = { showAbsence = false }, onConfirm = onMarkAbsent)
            return@MinumBottomSheet
        }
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
        MinumTextButton(text = "Cliente ausente / não atendido", onClick = { showAbsence = true })
    }
}


/**
 * Ficha unica do atendimento: cronometro, "Como foi a visita?" (digitado ou
 * ditado, salvo como rascunho), fotos opcionais e o check-out, que so acende
 * quando o texto vale. Dali tambem se registra a ausencia, sem cronometro.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VisitSessionSheet(
    customer: Customer,
    attendance: VisitAttendance,
    draftFeedback: String,
    photos: List<AttendancePhoto>,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onCall: () -> Unit,
    onDraftChange: (String) -> Unit,
    onPhotoCaptured: (String) -> Unit,
    onRemovePhoto: (String) -> Unit,
    onCompleteVisit: (VisitCompletion) -> Unit,
    onMarkAbsent: (StopReason, String?) -> Unit,
    snackbarHostState: SnackbarHostState?
) {
    // rememberSaveable: girar a tela ou o sistema recriar a Activity nao apaga o que foi digitado.
    var feedback by rememberSaveable(attendance.id) { mutableStateOf(draftFeedback) }
    var showAbsence by rememberSaveable(attendance.id) { mutableStateOf(false) }
    var showDetails by rememberSaveable(attendance.id) { mutableStateOf(false) }
    var commercialOutcome by rememberSaveable(attendance.id) { mutableStateOf<String?>(null) }
    var nextAction by rememberSaveable(attendance.id) { mutableStateOf("") }
    var nextActionDueDate by rememberSaveable(attendance.id) { mutableStateOf("") }
    // Check-out ou ausencia enviados: a ficha fecha sem regravar rascunho.
    var submitted by remember(attendance.id) { mutableStateOf(false) }
    var showReturnDatePicker by remember(attendance.id) { mutableStateOf(false) }
    var voiceUnavailable by remember(attendance.id) { mutableStateOf(false) }
    var cameraUnavailable by remember(attendance.id) { mutableStateOf(false) }
    val returnDatePickerState = rememberDatePickerState()
    val feedbackCheck = VisitFeedbackRules.check(feedback)

    // O rascunho chega do banco depois que a ficha abre.
    LaunchedEffect(draftFeedback) {
        if (feedback.isBlank() && draftFeedback.isNotBlank()) feedback = draftFeedback
    }
    // Autosave: grava quando o vendedor para de digitar por um instante.
    LaunchedEffect(attendance.id, feedback) {
        if (feedback == draftFeedback) return@LaunchedEffect
        delay(DRAFT_SAVE_DELAY_MILLIS)
        onDraftChange(feedback)
    }
    // Fechar a ficha logo depois de digitar cancelava o autosave acima e o fim
    // do texto se perdia. Ao sair, grava o que ainda nao foi salvo.
    val latestFeedback by rememberUpdatedState(feedback)
    val latestDraft by rememberUpdatedState(draftFeedback)
    val latestSubmitted by rememberUpdatedState(submitted)
    val latestOnDraftChange by rememberUpdatedState(onDraftChange)
    DisposableEffect(attendance.id) {
        onDispose {
            if (!latestSubmitted && latestFeedback != latestDraft) latestOnDraftChange(latestFeedback)
        }
    }

    val startVoice = rememberVoiceInput(
        onResult = { spoken ->
            feedback = listOf(feedback.trimEnd(), spoken.trim()).filter { it.isNotEmpty() }.joinToString(" ")
        },
        onUnavailable = { voiceUnavailable = true }
    )
    val takePhoto = rememberPhotoCapture(
        onCaptured = onPhotoCaptured,
        onUnavailable = { cameraUnavailable = true }
    )

    MinumBottomSheet(
        eyebrow = if (showAbsence) "Visita não realizada" else "Check-in em andamento",
        title = customer.name,
        subtitle = companyOf(customer),
        onDismiss = onDismiss,
        headerTrailing = { MinumStatusPill(RouteVocabulary.InVisit, small = true) },
        snackbarHostState = snackbarHostState
    ) {
        if (showAbsence) {
            AbsencePanel(
                isSaving = isSaving,
                onCancel = { showAbsence = false },
                onConfirm = { reason, note ->
                    submitted = true
                    onMarkAbsent(reason, note)
                }
            )
            return@MinumBottomSheet
        }

        StayTimerPanel(checkInAt = attendance.checkInAt)
        GpsValidationPanel(
            distanceMeters = attendance.checkInDistanceToCustomerMeters,
            accuracyMeters = attendance.checkInAccuracyMeters,
            actionLabel = "no check-in"
        )

        OutlinedTextField(
            value = feedback,
            onValueChange = { feedback = it },
            label = { Text("Como foi a visita?") },
            placeholder = { Text("Conte a conversa e o próximo passo. Pode ditar.") },
            trailingIcon = if (startVoice != null) {
                {
                    IconButton(onClick = startVoice, enabled = !isSaving) {
                        Icon(Icons.Default.Mic, contentDescription = "Ditar o texto da visita")
                    }
                }
            } else {
                null
            },
            supportingText = {
                Text(
                    text = if (feedbackCheck.isValid) {
                        "${feedbackCheck.characterCount} letras ou números"
                    } else {
                        "${feedbackCheck.characterCount}/${VisitFeedbackRules.MIN_CHARACTERS} letras ou números"
                    },
                    color = MinumColors.TextSecondary
                )
            },
            modifier = Modifier.fillMaxWidth(),
            minLines = 3,
            maxLines = 6,
            enabled = !isSaving,
            shape = RoundedCornerShape(MinumRadii.Control),
            colors = MinumTextFieldDefaults.colors()
        )
        if (voiceUnavailable) {
            Text(
                "Ditado indisponível neste aparelho. Digite o texto.",
                style = MinumTextStyles.Help,
                color = MinumColors.TextSecondary
            )
        }

        PhotoStrip(
            photos = photos,
            enabled = !isSaving,
            onAdd = takePhoto,
            onRemove = onRemovePhoto,
            cameraUnavailable = cameraUnavailable
        )

        MinumTextButton(
            text = if (showDetails) "Ocultar detalhes" else "Mais detalhes (opcional)",
            onClick = { showDetails = !showDetails }
        )
        if (showDetails) {
            Column(verticalArrangement = Arrangement.spacedBy(MinumSpacing.Sm)) {
                Text("Resultado comercial (opcional)", style = MinumTextStyles.FieldLabel, color = MinumColors.Text)
                MinumFilterRow(contentPadding = PaddingValues(MinumSpacing.None)) {
                    COMMERCIAL_OUTCOMES.forEach { option ->
                        MinumFilterChip(
                            label = OPTION_LABELS[option] ?: option,
                            selected = commercialOutcome == option,
                            onClick = {
                                if (!isSaving) commercialOutcome = option.takeIf { it != commercialOutcome }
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
        }

        CheckOutButton(
            enabled = feedbackCheck.isValid && !isSaving,
            loading = isSaving,
            onClick = {
                submitted = true
                onCompleteVisit(
                    VisitCompletion(
                        feedback = feedback,
                        commercialOutcome = commercialOutcome,
                        nextAction = nextAction,
                        nextActionDueDate = nextActionDueDate
                    )
                )
            }
        )
        // O que falta, ao vivo; some quando o texto vale.
        feedbackCheck.problem?.let { problem ->
            Text(
                text = problem,
                style = MinumTextStyles.Help,
                color = MinumColors.TextSecondary,
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { liveRegion = LiveRegionMode.Polite }
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            MinumTextButton(
                text = "Cliente ausente / não atendido",
                onClick = { showAbsence = true }
            )
            if (!customer.phone.isNullOrBlank()) {
                MinumTextButton(text = "Ligar", onClick = onCall, icon = Icons.Default.Call)
            }
        }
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
                    selectedDayContainerColor = MinumColors.Action,
                    selectedDayContentColor = MinumColors.OnPrimary,
                    todayDateBorderColor = MinumColors.Primary,
                    todayContentColor = MinumColors.SecondaryContent
                )
            )
        }
    }
}

/** Tempo no cliente, contado sempre a partir do horario gravado no check-in. */
@Composable
private fun StayTimerPanel(checkInAt: Long) {
    val clock = LocalMinumClock.current
    var now by remember(checkInAt) { mutableStateOf(clock()) }
    LaunchedEffect(checkInAt) {
        while (true) {
            now = clock()
            delay(1_000)
        }
    }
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
                Text(
                    formatElapsed(StayTimer.elapsedSeconds(checkInAt, now)),
                    style = MinumTextStyles.KpiCardValue,
                    color = MinumColors.Dark
                )
                Text("Desde ${formatHour(checkInAt)}", style = MinumTextStyles.Help, color = MinumColors.TextSecondary)
            }
        }
    }
}

/**
 * Check-out: cinza e desligado ate o texto valer; entao acende no verde-agua do
 * manual (#00D2AE), com texto verde escuro (5,6:1). E o unico botao nessa cor,
 * para o vendedor notar que foi liberado.
 */
@Composable
internal fun CheckOutButton(enabled: Boolean, loading: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = enabled && !loading,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = CHECK_OUT_BUTTON_HEIGHT),
        // Pilula, como os outros botoes do app.
        shape = RoundedCornerShape(MinumRadii.Pill),
        colors = ButtonDefaults.buttonColors(
            containerColor = MinumColors.Accent,
            contentColor = MinumColors.Dark,
            disabledContainerColor = MinumColors.DisabledOutlineContainer,
            disabledContentColor = MinumColors.TextDisabled
        ),
        border = if (enabled) null else BorderStroke(MinumSizes.Border, MinumColors.CardBorder)
    ) {
        Text(
            text = if (loading) "Salvando..." else "Fazer check-out",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

/** Ausencia: motivo obrigatorio; "Outro" exige texto; sem cronometro. */
@Composable
internal fun AbsencePanel(
    isSaving: Boolean,
    onCancel: (() -> Unit)?,
    onConfirm: (StopReason, String?) -> Unit,
    initialReason: StopReason? = null
) {
    // rememberSaveable: girar a tela nao apaga o motivo ja escrito.
    var reason by rememberSaveable { mutableStateOf(initialReason) }
    var note by rememberSaveable { mutableStateOf("") }
    val problem = reason?.problemWith(note)

    Text("Por que não foi possível atender?", style = MinumTextStyles.FieldLabel, color = MinumColors.Text)
    Column(verticalArrangement = Arrangement.spacedBy(MinumSpacing.Xs)) {
        StopReason.entries.forEach { option ->
            MinumFilterChip(
                label = option.label,
                selected = reason == option,
                onClick = { if (!isSaving) reason = option }
            )
        }
    }
    OutlinedTextField(
        value = note,
        onValueChange = { note = it },
        label = { Text(if (reason?.requiresNote == true) "Explique o motivo" else "Observação (opcional)") },
        isError = problem != null && note.isNotEmpty(),
        modifier = Modifier.fillMaxWidth(),
        minLines = 2,
        maxLines = 4,
        enabled = !isSaving,
        shape = RoundedCornerShape(MinumRadii.Control),
        colors = MinumTextFieldDefaults.colors()
    )
    Text(
        text = when {
            reason == null -> "Escolha um motivo"
            problem != null -> problem
            else -> "A ausência não conta tempo no cliente."
        },
        style = MinumTextStyles.Help,
        color = MinumColors.TextSecondary
    )
    MinumButton(
        text = if (isSaving) "Salvando..." else "Registrar ausência",
        onClick = { reason?.let { onConfirm(it, note.trim().takeIf(String::isNotEmpty)) } },
        enabled = reason != null && problem == null && !isSaving,
        loading = isSaving,
        modifier = Modifier.fillMaxWidth()
    )
    onCancel?.let { MinumTextButton(text = "Voltar", onClick = it) }
}

/** Ate 3 fotos opcionais, com miniatura e "Remover" (refazer = remover e tirar outra). */
@Composable
private fun PhotoStrip(
    photos: List<AttendancePhoto>,
    enabled: Boolean,
    onAdd: (() -> Unit)?,
    onRemove: (String) -> Unit,
    cameraUnavailable: Boolean
) {
    var photoToRemove by rememberSaveable { mutableStateOf<String?>(null) }
    photoToRemove?.let { photoId ->
        AlertDialog(
            onDismissRequest = { photoToRemove = null },
            containerColor = MinumColors.Surface,
            title = { Text("Remover esta foto?", style = MinumTextStyles.SheetTitle) },
            text = {
                Text("Ela será apagada do aparelho.", style = MinumTextStyles.Callout, color = MinumColors.Text)
            },
            confirmButton = {
                MinumButton(
                    text = "Remover",
                    variant = MinumButtonVariant.Danger,
                    onClick = {
                        photoToRemove = null
                        onRemove(photoId)
                    }
                )
            },
            dismissButton = { MinumTextButton(text = "Cancelar", onClick = { photoToRemove = null }) }
        )
    }
    Column(verticalArrangement = Arrangement.spacedBy(MinumSpacing.Xs)) {
        Text("Fotos (opcional, até $MAX_VISIT_PHOTOS)", style = MinumTextStyles.FieldLabel, color = MinumColors.Text)
        Row(horizontalArrangement = Arrangement.spacedBy(MinumSpacing.Sm)) {
            photos.forEach { photo ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    PhotoThumbnail(photo.filePath)
                    MinumTextButton(text = "Remover", onClick = { photoToRemove = photo.id }, enabled = enabled)
                }
            }
        }
        if (onAdd != null && photos.size < MAX_VISIT_PHOTOS) {
            MinumButton(
                text = "Tirar foto (${photos.size}/$MAX_VISIT_PHOTOS)",
                onClick = onAdd,
                variant = MinumButtonVariant.Outline,
                icon = Icons.Default.PhotoCamera,
                enabled = enabled,
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (cameraUnavailable) {
            Text("Nenhum app de câmera encontrado.", style = MinumTextStyles.Help, color = MinumColors.TextSecondary)
        }
    }
}

@Composable
private fun PhotoThumbnail(filePath: String) {
    val bitmap by produceState<ImageBitmap?>(initialValue = null, filePath) {
        value = withContext(Dispatchers.IO) {
            val options = BitmapFactory.Options().apply { inSampleSize = 8 }
            BitmapFactory.decodeFile(filePath, options)?.asImageBitmap()
        }
    }
    Box(
        modifier = Modifier
            .size(PHOTO_THUMB_SIZE)
            .clip(RoundedCornerShape(MinumRadii.Control))
            .background(MinumColors.Track),
        contentAlignment = Alignment.Center
    ) {
        val loaded = bitmap
        if (loaded != null) {
            Image(
                bitmap = loaded,
                contentDescription = "Foto da visita",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                imageVector = Icons.Default.PhotoCamera,
                contentDescription = "Foto da visita",
                tint = MinumColors.TextDisabled
            )
        }
    }
}

/** Ditado pelo reconhecedor de voz do aparelho; null quando nao ha como abrir (ex.: capturas). */
@Composable
private fun rememberVoiceInput(onResult: (String) -> Unit, onUnavailable: () -> Unit): (() -> Unit)? {
    if (LocalActivityResultRegistryOwner.current == null) return null
    val currentOnResult by rememberUpdatedState(onResult)
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (result.resultCode == Activity.RESULT_OK && !spoken.isNullOrBlank()) currentOnResult(spoken)
    }
    return {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "pt-BR")
            .putExtra(RecognizerIntent.EXTRA_PROMPT, "Como foi a visita?")
        try {
            launcher.launch(intent)
        } catch (e: ActivityNotFoundException) {
            onUnavailable()
        }
    }
}

/** Camera do aparelho gravando direto na pasta privada (FileProvider, sem permissao CAMERA). */
@Composable
private fun rememberPhotoCapture(onCaptured: (String) -> Unit, onUnavailable: () -> Unit): (() -> Unit)? {
    if (LocalActivityResultRegistryOwner.current == null) return null
    val context = LocalContext.current
    val currentOnCaptured by rememberUpdatedState(onCaptured)
    var pendingPath by rememberSaveable { mutableStateOf<String?>(null) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { saved ->
        val path = pendingPath
        pendingPath = null
        if (path == null) return@rememberLauncherForActivityResult
        if (saved && File(path).length() > 0L) currentOnCaptured(path) else File(path).delete()
    }
    return {
        val file = File(File(context.filesDir, "fotos").apply { mkdirs() }, "${UUID.randomUUID()}.jpg")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        pendingPath = file.absolutePath
        try {
            launcher.launch(uri)
        } catch (e: ActivityNotFoundException) {
            pendingPath = null
            onUnavailable()
        }
    }
}

private const val DRAFT_SAVE_DELAY_MILLIS = 600L
private const val MAX_VISIT_PHOTOS = 3
private val CHECK_OUT_BUTTON_HEIGHT = 56.dp
private val PHOTO_THUMB_SIZE = 72.dp

@Composable
private fun ReturnListSheet(
    customer: Customer,
    attendances: List<VisitAttendance>,
    onDismiss: () -> Unit,
    onNewCheckIn: () -> Unit,
    onCall: () -> Unit,
    snackbarHostState: SnackbarHostState?
) {
    MinumBottomSheet(
        eyebrow = "Histórico de atendimentos",
        title = customer.name,
        subtitle = companyOf(customer),
        onDismiss = onDismiss,
        snackbarHostState = snackbarHostState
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
 * Valores gravados: mantidos sem acento para nao mudar o dado que o backoffice
 * ja le. OPTION_LABELS so altera o texto exibido.
 */
private val COMMERCIAL_OUTCOMES = listOf(
    "Interessado",
    "Proposta solicitada",
    "Em negociacao",
    "Venda realizada",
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
