package com.xateenergia.vendedoresminum.presentation.screenshots

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.remember
import com.xateenergia.vendedoresminum.presentation.components.MinumBottomSheet
import com.xateenergia.vendedoresminum.presentation.screens.devtools.DevToolsContent
import com.xateenergia.vendedoresminum.presentation.screens.devtools.DevToolsUiState
import com.xateenergia.vendedoresminum.presentation.screens.visit.AbsencePanel
import com.xateenergia.vendedoresminum.presentation.screens.visit.AttendancePhoto
import com.xateenergia.vendedoresminum.presentation.screens.visit.NoKeyNavigationExperience
import com.xateenergia.vendedoresminum.presentation.screens.visit.PausedRoutePanel
import com.xateenergia.vendedoresminum.presentation.screens.visit.PendingStopsSheet
import com.xateenergia.vendedoresminum.presentation.screens.visit.SkipStopSheet
import com.xateenergia.vendedoresminum.shared.field.FieldStopState
import com.xateenergia.vendedoresminum.shared.field.OutboxSummary
import com.xateenergia.vendedoresminum.shared.field.ServerConfig
import com.xateenergia.vendedoresminum.shared.field.StopSyncState
import com.xateenergia.vendedoresminum.shared.route.RouteStop
import com.xateenergia.vendedoresminum.shared.visit.StopPhase
import com.xateenergia.vendedoresminum.shared.visit.StopProgress
import com.xateenergia.vendedoresminum.shared.visit.StopReason
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.core.app.ActivityOptionsCompat
import com.xateenergia.vendedoresminum.presentation.screens.devtools.TestStopCard
import com.xateenergia.vendedoresminum.presentation.theme.MinumSpacing
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.xateenergia.vendedoresminum.domain.model.AttendancePanelMode
import com.xateenergia.vendedoresminum.domain.model.VisitAttendanceStatus
import com.xateenergia.vendedoresminum.presentation.components.LocalMinumInlineSheets
import com.xateenergia.vendedoresminum.presentation.components.LocalMinumClock
import com.xateenergia.vendedoresminum.presentation.screens.customer.CustomerDetailContent
import com.xateenergia.vendedoresminum.presentation.screens.customer.CustomerDetailUiState
import com.xateenergia.vendedoresminum.presentation.screens.customer.CustomerListContent
import com.xateenergia.vendedoresminum.presentation.screens.customer.CustomerListUiState
import com.xateenergia.vendedoresminum.presentation.screens.history.HistoryContent
import com.xateenergia.vendedoresminum.presentation.screens.history.HistoryUiState
import com.xateenergia.vendedoresminum.presentation.screens.home.HomeContent
import com.xateenergia.vendedoresminum.presentation.screens.home.HomeUiState
import com.xateenergia.vendedoresminum.presentation.screens.myday.MyDayContent
import com.xateenergia.vendedoresminum.presentation.screens.myday.MyDayUiState
import com.xateenergia.vendedoresminum.presentation.screens.settings.SendingCard
import com.xateenergia.vendedoresminum.presentation.screens.settings.SettingsContent
import com.xateenergia.vendedoresminum.presentation.screens.settings.SettingsUiState
import com.xateenergia.vendedoresminum.presentation.screens.sharedroutes.SharedRoutesContent
import com.xateenergia.vendedoresminum.presentation.screens.sharedroutes.SharedRoutesUiState
import com.xateenergia.vendedoresminum.presentation.screens.splash.SplashScreen
import com.xateenergia.vendedoresminum.presentation.screens.visit.FilterOptions
import com.xateenergia.vendedoresminum.presentation.screens.visit.RouteBottomSheetContent
import com.xateenergia.vendedoresminum.presentation.screens.visit.VisitAttendanceSheet
import com.xateenergia.vendedoresminum.presentation.screens.visit.VisitUiState
import com.xateenergia.vendedoresminum.presentation.theme.MinumColors
import com.xateenergia.vendedoresminum.presentation.theme.MinumRadii
import com.xateenergia.vendedoresminum.presentation.theme.MinumTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized

/**
 * Capturas das telas em 360 dp e 411 dp de largura, renderizadas no JVM pelo
 * Paparazzi (sem emulador). O mapa do Google nao renderiza fora do aparelho:
 * nas telas de visita ele aparece como um fundo liso atras das folhas.
 *
 * Gerar as imagens: ./gradlew :app:recordPaparazziDebug
 * Saida: app/src/test/snapshots/images/
 */
@RunWith(Parameterized::class)
class ScreenScreenshotTest(private val width: Width) {

    enum class Width(val config: DeviceConfig) {
        // 1080 px / 3,0 = 360 dp; 2340 px / 3,0 = 780 dp de altura.
        W360(DeviceConfig.NEXUS_5.copy(screenHeight = 2340)),
        // 1080 px / 2,625 = 411 dp; 2160 px / 2,625 = 823 dp de altura.
        W411(DeviceConfig.PIXEL_2.copy(screenHeight = 2160))
    }

    companion object {
        @JvmStatic
        @Parameterized.Parameters(name = "{0}")
        fun widths(): List<Width> = Width.values().toList()
    }

    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = width.config,
        theme = "android:Theme.Material.Light.NoActionBar",
        maxPercentDifference = 0.1
    )

    private fun shot(name: String, content: @Composable () -> Unit) {
        paparazzi.snapshot(name = "${name}_${width.name.drop(1)}dp") {
            MinumTheme {
                CompositionLocalProvider(
                    LocalMinumInlineSheets provides true,
                    // Sem Activity no Paparazzi: um registro falso deixa o microfone e a camera visiveis.
                    LocalActivityResultRegistryOwner provides NoOpResultRegistryOwner,
                    // Horário fixo: o "Tempo no cliente" não pode depender do dia em que o teste roda.
                    LocalMinumClock provides { ScreenshotFixtures.NOW_MILLIS }
                ) {
                    content()
                }
            }
        }
    }

    private val noop: () -> Unit = {}

    private object NoOpResultRegistryOwner : ActivityResultRegistryOwner {
        override val activityResultRegistry: ActivityResultRegistry = object : ActivityResultRegistry() {
            override fun <I, O> onLaunch(
                requestCode: Int,
                contract: ActivityResultContract<I, O>,
                input: I,
                options: ActivityOptionsCompat?
            ) = Unit
        }
    }

    @Test
    fun splash() = shot("01_splash") { SplashScreen(onFinished = noop) }

    @Test
    fun home() = shot("04_inicio") {
        HomeContent(
            state = HomeUiState(
                customerCount = 1248,
                plannedRoutesCount = 3,
                sharedRoutes = ScreenshotFixtures.sharedRoutes
            ),
            onMyDayClick = noop,
            onNewVisitClick = noop,
            onCustomersClick = noop,
            onSettingsClick = noop,
            onHistoryClick = noop
        )
    }

    @Test
    fun myDay() = shot("05_meu_dia") {
        MyDayContent(
            state = MyDayUiState(
                routes = ScreenshotFixtures.sharedRoutes,
                today = ScreenshotFixtures.TODAY,
                isLoading = false
            ),
            nowMillis = ScreenshotFixtures.NOW_MILLIS,
            onBack = noop,
            onOpenSharedRoute = {},
            onOpenCustomer = {},
            onOpenCustomers = noop,
            onOpenHistory = noop
        )
    }

    @Test
    fun sharedRoutes() = shot("06_rotas_para_cumprir") {
        SharedRoutesContent(
            state = SharedRoutesUiState(routes = ScreenshotFixtures.sharedRoutes, isLoading = false),
            onBack = noop,
            onStartRoute = {}
        )
    }

    @Test
    fun createRoute() = shot("07_criar_rota") {
        val nearby = ScreenshotFixtures.nearby
        val optimized = ScreenshotFixtures.optimized
        MapPlaceholder {
            RouteBottomSheetContent(
                state = VisitUiState(
                    origin = ScreenshotFixtures.origin,
                    originLabel = ScreenshotFixtures.customers[0].name,
                    radiusKm = 5.0,
                    filterOptions = FilterOptions(
                        segments = nearby.mapNotNull { it.customer.segment }.distinct(),
                        cities = listOf("Fortaleza"),
                        states = listOf("CE"),
                        statuses = listOf("Ativo")
                    ),
                    nearbyCustomers = nearby.map { it.copy(selected = optimized.any { o -> o.customer.id == it.customer.id }) },
                    selectedCustomerIds = optimized.map { it.customer.id }.toSet(),
                    optimizedStops = optimized,
                    currentLocation = ScreenshotFixtures.nearCustomerLocation,
                    roadRouteDistanceMeters = 18_400.0,
                    roadRouteDurationSeconds = 3_300.0,
                    routeInstructions = ScreenshotFixtures.instructions
                ),
                onLatitudeChange = {},
                onLongitudeChange = {},
                onApplyCoordinate = noop,
                onUseCurrentLocation = noop,
                onPickCustomer = noop,
                onRadiusChange = {},
                onSegmentChange = {},
                onCityChange = {},
                onStateChange = {},
                onStatusChange = {},
                onOnlyWithPhoneChange = {},
                onOnlyActiveChange = {},
                onSelectAll = noop,
                onClearSelection = noop,
                onOptimize = noop,
                onSaveAndStart = noop,
                onCustomerSelected = {},
                onCustomerClick = {},
                onCallClick = {}
            )
        }
    }

    /** Sem ponto de partida: so o proximo passo, sem numeros vazios nem botoes desligados. */
    @Test
    fun createRouteStart() = shot("25_criar_rota_inicio") {
        MapPlaceholder {
            RouteBottomSheetContent(
                state = VisitUiState(),
                onLatitudeChange = {},
                onLongitudeChange = {},
                onApplyCoordinate = noop,
                onUseCurrentLocation = noop,
                onPickCustomer = noop,
                onRadiusChange = {},
                onSegmentChange = {},
                onCityChange = {},
                onStateChange = {},
                onStatusChange = {},
                onOnlyWithPhoneChange = {},
                onOnlyActiveChange = {},
                onSelectAll = noop,
                onClearSelection = noop,
                onOptimize = noop,
                onSaveAndStart = noop,
                onCustomerSelected = {},
                onCustomerClick = {},
                onCallClick = {}
            )
        }
    }

    @Test
    fun attendancePreCheckIn() = attendanceShot("08_parada_antes_do_checkin", AttendancePanelMode.PRE_CHECK_IN)

    /** Texto curto: check-out cinza e a dica do que falta. */
    @Test
    fun attendanceCheckOutDisabled() = attendanceShot(
        "09_checkout_cinza", AttendancePanelMode.IN_PROGRESS,
        draft = "Cliente pediu"
    )

    /** Texto valido e duas fotos: check-out verde. */
    @Test
    fun attendanceCheckOutEnabled() = attendanceShot(
        "10_checkout_verde", AttendancePanelMode.IN_PROGRESS,
        draft = "Responsável gostou da proposta e pediu retorno na sexta com a simulação.",
        photos = listOf(AttendancePhoto("f1", "/nao/existe/1.jpg"), AttendancePhoto("f2", "/nao/existe/2.jpg"))
    )

    @Test
    fun attendanceReturnList() = attendanceShot("11_parada_historico_de_visitas", AttendancePanelMode.RETURN_LIST)

    private fun attendanceShot(
        name: String,
        mode: AttendancePanelMode,
        draft: String = "",
        photos: List<AttendancePhoto> = emptyList()
    ) = shot(name) {
        val active = when (mode) {
            AttendancePanelMode.IN_PROGRESS ->
                ScreenshotFixtures.attendance(VisitAttendanceStatus.IN_PROGRESS, checkInMinutesAgo = 18)
            AttendancePanelMode.POST_CHECK_OUT ->
                ScreenshotFixtures.attendance(VisitAttendanceStatus.AWAITING_FEEDBACK, checkInMinutesAgo = 25, durationMinutes = 22)
            else -> null
        }
        val previous = listOf(
            ScreenshotFixtures.attendance(
                VisitAttendanceStatus.VISITED, checkInMinutesAgo = 7 * 24 * 60, durationMinutes = 31,
                feedback = "Responsável pediu nova simulação com a bandeira de dezembro.",
                outcome = "Proposta solicitada", nextAction = "Enviar proposta revisada"
            ),
            ScreenshotFixtures.attendance(
                VisitAttendanceStatus.NOT_VISITED, checkInMinutesAgo = 14 * 24 * 60, durationMinutes = 4
            ).copy(notVisitedReason = "Cliente fechado")
        )
        Box(modifier = Modifier.fillMaxSize().background(MinumColors.Page)) {
            VisitAttendanceSheet(
                mode = mode,
                customer = ScreenshotFixtures.customers[0],
                attendances = if (mode == AttendancePanelMode.PRE_CHECK_IN) emptyList() else previous,
                activeAttendance = active,
                currentLocation = ScreenshotFixtures.nearCustomerLocation,
                isSaving = false,
                onDismiss = noop,
                onStartCheckIn = noop,
                onNewCheckIn = noop,
                onCall = noop,
                draftFeedback = draft,
                photos = photos
            )
        }
    }

    @Test
    fun history() = shot("12_historico") {
        HistoryContent(
            state = HistoryUiState(ScreenshotFixtures.historyRoutes, ScreenshotFixtures.historyStops),
            onBack = noop,
            onUpdateRouteStatus = { _, _, _ -> }
        )
    }

    @Test
    fun historyDetail() = shot("13_historico_detalhe_da_rota") {
        HistoryContent(
            state = HistoryUiState(ScreenshotFixtures.historyRoutes, ScreenshotFixtures.historyStops),
            onBack = noop,
            onUpdateRouteStatus = { _, _, _ -> },
            initialOpenRouteId = "h1"
        )
    }

    @Test
    fun customers() = shot("14_clientes") {
        CustomerListContent(
            state = CustomerListUiState(customers = ScreenshotFixtures.customers),
            onBack = noop,
            onCustomerClick = {},
            onQueryChange = {}
        )
    }

    @Test
    fun customerDetail() = shot("15_cliente_detalhe") {
        CustomerDetailContent(
            state = CustomerDetailUiState(customer = ScreenshotFixtures.customers[0]),
            onBack = noop,
            onCall = {}
        )
    }

    @Test
    fun settings() = shot("16_configuracoes") {
        SettingsContent(
            state = SettingsUiState(defaultRadiusKm = 5.0, mapMode = "NORMAL", onlyActiveByDefault = true),
            onBack = noop,
            onMessageShown = noop,
            onDefaultRadiusChange = {},
            onMapModeChange = {},
            onOnlyActiveByDefaultChange = {},
            onClearAllData = noop
        )
    }

    @Test
    fun settingsSending() = shot("24_envio_das_visitas") {
        Column(
            modifier = Modifier.fillMaxSize().background(MinumColors.Page).padding(MinumSpacing.ScreenHorizontal)
        ) {
            SendingCard(
                server = ServerConfig("https://servidor.exemplo.com.br", "x".repeat(24), "Ana Souza"),
                outbox = OutboxSummary(pending = 2, rejected = 1, unlinked = 1, lastError = "Lead 123 nao encontrado no Odoo"),
                onSaveServer = { _, _, _ -> },
                onResendQueue = noop
            )
        }
    }

    @Test
    fun absence() = shot("17_ausencia") {
        Box(modifier = Modifier.fillMaxSize().background(MinumColors.Page)) {
            MinumBottomSheet(
                eyebrow = "Visita não realizada",
                title = ScreenshotFixtures.customers[0].name,
                subtitle = "Sem cronômetro: a ausência não conta tempo no cliente.",
                onDismiss = noop
            ) {
                AbsencePanel(
                    isSaving = false,
                    onCancel = noop,
                    onConfirm = { _, _ -> },
                    initialReason = StopReason.OTHER
                )
            }
        }
    }

    @Test
    fun skipStop() = shot("18_pular_parada") {
        Box(modifier = Modifier.fillMaxSize().background(MinumColors.Page)) {
            SkipStopSheet(
                stopName = ScreenshotFixtures.customers[2].name,
                onDismiss = noop,
                onSkip = { _, _ -> },
                onPause = noop,
                initialReason = StopReason.PLACE_CLOSED
            )
        }
    }

    @Test
    fun pausedRoute() = shot("19_rota_pausada") {
        Box(modifier = Modifier.fillMaxSize().background(MinumColors.Page)) {
            PausedRoutePanel(
                nextStopName = ScreenshotFixtures.customers[2].name,
                pendingStopCount = 3,
                onResume = noop,
                onStopNavigation = noop
            )
        }
    }

    /** Pendências com a fila de envio: enviado, pendente (sem internet) e rascunho. */
    @Test
    fun pendingStopsAndQueue() = shot("20_pendencias_e_fila") {
        Box(modifier = Modifier.fillMaxSize().background(MinumColors.Page)) {
            PendingStopsSheet(
                state = navigationState(),
                onDismiss = noop,
                onNavigateToStop = {},
                onPauseRoute = noop
            )
        }
    }

    @Test
    fun noKeyNavigation() = shot("21_navegacao_sem_chave") {
        NoKeyNavigationExperience(
            state = navigationState(),
            modifier = Modifier.fillMaxSize(),
            onStopNavigation = noop,
            onNextStop = noop,
            onShowPendingStops = noop,
            onStopMarkerClick = {}
        )
    }

    /** Todas visitadas: o painel oferece concluir a rota, em vez de pedir uma pendência que não existe. */
    @Test
    fun noKeyNavigationDone() = shot("26_navegacao_rota_concluida") {
        val state = navigationState()
        NoKeyNavigationExperience(
            state = state.copy(
                navigationTargetCustomerId = null,
                stopVisitStatuses = state.optimizedStops.associate { it.customer.id to "visited" }
            ),
            modifier = Modifier.fillMaxSize(),
            onStopNavigation = noop,
            onNextStop = noop,
            onShowPendingStops = noop,
            onStopMarkerClick = {}
        )
    }

    /** Modo de teste: parada parcial (só medidor e kWh) e a fila com falha simulada. */
    @Test
    fun testModeQueue() = shot("22_modo_teste_fila") {
        val here = ScreenshotFixtures.origin
        DevToolsContent(
            state = DevToolsUiState(
                stops = listOf(
                    FieldStopState(
                        stop = RouteStop(id = "t1", order = 1, coordinate = here, customerName = "Padaria Pão Dourado", reference = "Portão azul"),
                        progress = StopProgress(phase = StopPhase.VISITED),
                        sync = StopSyncState.SENT
                    ),
                    FieldStopState(
                        stop = RouteStop(id = "t2", order = 2, coordinate = here, meterCode = "MED-0042", consumptionKwh = 1250.0),
                        progress = StopProgress(phase = StopPhase.ABSENT, reason = StopReason.PLACE_CLOSED),
                        sync = StopSyncState.PENDING
                    ),
                    FieldStopState(
                        stop = RouteStop(id = "t3", order = 3, coordinate = here, customerName = "Farmácia Vida Plena"),
                        progress = StopProgress(phase = StopPhase.CHECKED_IN, checkInAtMillis = ScreenshotFixtures.NOW_MILLIS),
                        sync = StopSyncState.LOCAL_DRAFT
                    )
                ),
                simulateFailure = true
            ),
            onBack = noop,
            snackbarHostState = remember { SnackbarHostState() },
            onLoadSampleRoute = noop,
            onAddStopHere = noop,
            onPastedCoordinateChange = {},
            onAddStopFromPasted = noop,
            onSimulateFailureChange = {},
            onSendNow = noop,
            onMarkAbsent = {}
        )
    }

    /** Parada parcial: sem nome, só medidor e kWh; a tela mostra o que falta. */
    @Test
    fun partialStops() = shot("23_parada_parcial") {
        val here = ScreenshotFixtures.origin
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MinumColors.Page)
                .padding(MinumSpacing.ScreenHorizontal),
            verticalArrangement = Arrangement.spacedBy(MinumSpacing.Lg)
        ) {
            listOf(
                FieldStopState(
                    stop = RouteStop(id = "p1", order = 4, coordinate = here, meterCode = "MED-0042", consumptionKwh = 1250.0),
                    progress = StopProgress(),
                    sync = null
                ),
                FieldStopState(
                    stop = RouteStop(id = "p2", order = 5, coordinate = here, reference = "Galpão ao lado do posto"),
                    progress = StopProgress(phase = StopPhase.SKIPPED, reason = StopReason.ADDRESS_NOT_FOUND),
                    sync = null
                ),
                FieldStopState(
                    stop = RouteStop(id = "p3", order = 6, coordinate = here),
                    progress = StopProgress(phase = StopPhase.ABSENT, reason = StopReason.CLIENT_ABSENT),
                    sync = StopSyncState.PENDING
                )
            ).forEach { TestStopCard(item = it, enabled = true, onMarkAbsent = noop) }
        }
    }

    /** Rota em andamento: 1ª visitada (enviada), 2ª ausente (pendente de envio), 3ª é o destino. */
    private fun navigationState(): VisitUiState {
        val stops = ScreenshotFixtures.optimized
        return VisitUiState(
            optimizedStops = stops,
            isNavigationActive = true,
            navigationTargetCustomerId = stops[2].customer.id,
            currentLocation = ScreenshotFixtures.origin,
            stopVisitStatuses = mapOf(stops[0].customer.id to "visited", stops[1].customer.id to "not_visited"),
            stopSyncStates = mapOf(
                stops[0].customer.id to StopSyncState.SENT,
                stops[1].customer.id to StopSyncState.PENDING,
                stops[2].customer.id to StopSyncState.LOCAL_DRAFT
            )
        )
    }

    /** Fundo liso no lugar do mapa, com a folha encostada embaixo como no aparelho. */
    @Composable
    private fun MapPlaceholder(sheet: @Composable () -> Unit) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MinumColors.Page),
            contentAlignment = Alignment.BottomCenter
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(topStart = MinumRadii.Sheet, topEnd = MinumRadii.Sheet))
                    .background(MinumColors.Surface)
            ) {
                sheet()
            }
        }
    }
}
