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
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.xateenergia.vendedoresminum.domain.model.AttendancePanelMode
import com.xateenergia.vendedoresminum.domain.model.VisitAttendanceStatus
import com.xateenergia.vendedoresminum.presentation.components.LocalMinumInlineSheets
import com.xateenergia.vendedoresminum.presentation.components.LocalMinumClock
import com.xateenergia.vendedoresminum.presentation.screens.auth.AccessDeniedScreen
import com.xateenergia.vendedoresminum.presentation.screens.auth.AuthStatus
import com.xateenergia.vendedoresminum.presentation.screens.auth.AuthUiState
import com.xateenergia.vendedoresminum.presentation.screens.auth.LoginScreen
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
 * Paparazzi (sem emulador). O mapa do Mapbox nao renderiza fora do aparelho:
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
                    // Horário fixo: o "Tempo no cliente" não pode depender do dia em que o teste roda.
                    LocalMinumClock provides { ScreenshotFixtures.NOW_MILLIS }
                ) {
                    content()
                }
            }
        }
    }

    private val noop: () -> Unit = {}

    @Test
    fun splash() = shot("01_splash") { SplashScreen(onFinished = noop) }

    @Test
    fun login() = shot("02_login") {
        LoginScreen(
            state = AuthUiState(status = AuthStatus.Unauthenticated),
            onSignIn = { _, _ -> },
            onPasswordReset = {},
            onMessageShown = noop
        )
    }

    @Test
    fun accessDenied() = shot("03_acesso_negado") {
        AccessDeniedScreen(
            message = "Seu usuário não tem o perfil de vendedor. Fale com o administrador.",
            onBackToLogin = noop
        )
    }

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
            onHistoryClick = noop,
            onLogoutClick = noop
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
                    dailyRoutesCreated = 1,
                    isRouteQuotaLoading = false,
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
                onAddressChange = {},
                onSearchAddress = noop,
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
                onSave = noop,
                onStartNavigation = noop,
                onCustomerSelected = {},
                onCustomerClick = {},
                onCallClick = {}
            )
        }
    }

    @Test
    fun attendancePreCheckIn() = attendanceShot("08_parada_antes_do_checkin", AttendancePanelMode.PRE_CHECK_IN)

    @Test
    fun attendanceInProgress() = attendanceShot("09_parada_em_visita", AttendancePanelMode.IN_PROGRESS)

    @Test
    fun attendanceCheckout() = attendanceShot("10_parada_registrar_resultado", AttendancePanelMode.POST_CHECK_OUT)

    @Test
    fun attendanceReturnList() = attendanceShot("11_parada_historico_de_visitas", AttendancePanelMode.RETURN_LIST)

    private fun attendanceShot(name: String, mode: AttendancePanelMode) = shot(name) {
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
                onCheckout = noop,
                onNewCheckIn = noop,
                onCall = noop,
                onSaveOutcome = { _, _, _, _, _, _ -> }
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
