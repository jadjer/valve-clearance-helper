package by.jadjer.valveclearance.ui

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import by.jadjer.valveclearance.ValveClearanceApplication
import by.jadjer.valveclearance.domain.repository.MeasurementStage
import by.jadjer.valveclearance.ui.navigation.ClearancesRoute
import by.jadjer.valveclearance.ui.navigation.EngineParamsRoute
import by.jadjer.valveclearance.ui.navigation.NO_VEHICLE_ID
import by.jadjer.valveclearance.ui.navigation.ResultsRoute
import by.jadjer.valveclearance.ui.navigation.ServiceLimitsRoute
import by.jadjer.valveclearance.ui.navigation.ShimsRoute
import by.jadjer.valveclearance.ui.navigation.VehicleFormRoute
import by.jadjer.valveclearance.ui.navigation.VehicleHistoryRoute
import by.jadjer.valveclearance.ui.navigation.VehicleListRoute
import by.jadjer.valveclearance.ui.navigation.WelcomeRoute
import by.jadjer.valveclearance.ui.screen.EngineParamsScreen
import by.jadjer.valveclearance.ui.screen.MeasurementsScreen
import by.jadjer.valveclearance.ui.screen.ResultsScreen
import by.jadjer.valveclearance.ui.screen.ServiceLimitsScreen
import by.jadjer.valveclearance.ui.screen.VehicleFormScreen
import by.jadjer.valveclearance.ui.screen.VehicleHistoryScreen
import by.jadjer.valveclearance.ui.screen.VehicleListScreen
import by.jadjer.valveclearance.ui.screen.WelcomeScreen

/**
 * Граф навигации приложения на type-safe маршрутах Navigation 2.10.
 *
 * Маршруты описаны `@Serializable`-классами в [by.jadjer.valveclearance.ui.navigation],
 * поэтому аргументы передаются обычными параметрами конструктора, без строк и `navArgument`.
 *
 * Замер разбит на два этапа: [ClearancesRoute] — зазоры щупом, [ShimsRoute] — толщина
 * шайб после разборки. После замера зазоров пользователь возвращается к истории
 * транспорта, где запись помечена вердиктом и, если нужно, открывается кнопкой
 * «Регулировать» — она и ведёт на второй этап.
 */
@Composable
fun AppNavGraph(app: ValveClearanceApplication) {
    val navController = rememberNavController()
    val sessionRepo = app.container.valveClearanceRepository
    val vehicleRepo = app.container.vehicleRepository

    // Возврат к истории транспорта. У быстрого расчёта истории нет — тогда просто назад.
    val backToHistory: () -> Unit = {
        if (!navController.popBackStack<VehicleHistoryRoute>(inclusive = false)) {
            navController.popBackStack()
        }
    }

    NavHost(
        navController = navController,
        startDestination = VehicleListRoute,
    ) {
        // --- Транспорт ---

        composable<VehicleListRoute> {
            VehicleListScreen(
                repository = vehicleRepo,
                onAddVehicle = { navController.navigate(VehicleFormRoute()) },
                onVehicleClick = { id -> navController.navigate(VehicleHistoryRoute(id)) },
                onQuickCalculate = { navController.navigate(WelcomeRoute) },
            )
        }

        composable<VehicleFormRoute> { backStackEntry ->
            val route = backStackEntry.toRoute<VehicleFormRoute>()
            VehicleFormScreen(
                repository = vehicleRepo,
                vehicleId = route.vehicleId,
                onVehicleSaved = { navController.popBackStack() },
                onBack = { navController.popBackStack() },
            )
        }

        composable<VehicleHistoryRoute> { backStackEntry ->
            val route = backStackEntry.toRoute<VehicleHistoryRoute>()
            VehicleHistoryScreen(
                vehicleId = route.vehicleId,
                repository = vehicleRepo,
                sessionRepository = sessionRepo,
                // Нажатие по карточке — редактирование зазоров сохранённой записи.
                onSessionEdit = { session ->
                    navController.navigate(
                        ClearancesRoute(vehicleId = route.vehicleId, sessionId = session.id),
                    )
                },
                // Долгое нажатие и кнопка на карточке — сразу ввод шайб и инструкции.
                onSessionAdjust = { session ->
                    navController.navigate(
                        ShimsRoute(vehicleId = route.vehicleId, sessionId = session.id),
                    )
                },
                onNewMeasurement = {
                    navController.navigate(ClearancesRoute(vehicleId = route.vehicleId))
                },
                onEditVehicle = { id -> navController.navigate(VehicleFormRoute(id)) },
                onBack = { navController.popBackStack() },
            )
        }

        // --- Расчёт ---

        composable<WelcomeRoute> {
            WelcomeScreen(
                onNext = {
                    sessionRepo.reset()
                    navController.navigate(EngineParamsRoute)
                },
            )
        }

        composable<EngineParamsRoute> {
            EngineParamsScreen(
                repository = sessionRepo,
                onNext = { navController.navigate(ServiceLimitsRoute) },
                onBack = { navController.popBackStack() },
            )
        }

        composable<ServiceLimitsRoute> {
            ServiceLimitsScreen(
                repository = sessionRepo,
                onNext = { navController.navigate(ClearancesRoute()) },
                onBack = { navController.popBackStack() },
            )
        }

        // --- Этап 1: зазоры ---

        composable<ClearancesRoute> { backStackEntry ->
            val route = backStackEntry.toRoute<ClearancesRoute>()
            MeasurementsScreen(
                stage = MeasurementStage.CLEARANCES,
                repository = sessionRepo,
                vehicleRepository = vehicleRepo,
                vehicleId = route.vehicleId,
                sessionId = route.sessionId,
                onBack = { navController.popBackStack() },
                // Закончили замер зазоров — возвращаемся к списку: вердикт записи
                // («нужна регулировка» или «не требуется») показывается в истории.
                onDone = backToHistory,
                // Быстрый расчёт без транспорта: этапы идут подряд, истории нет.
                onNext = { draftSessionId ->
                    navController.navigate(
                        ShimsRoute(vehicleId = route.vehicleId, sessionId = draftSessionId),
                    )
                },
            )
        }

        // --- Этап 2: шайбы ---

        composable<ShimsRoute> { backStackEntry ->
            val route = backStackEntry.toRoute<ShimsRoute>()
            MeasurementsScreen(
                stage = MeasurementStage.SHIMS,
                repository = sessionRepo,
                vehicleRepository = vehicleRepo,
                vehicleId = route.vehicleId,
                sessionId = route.sessionId,
                onBack = { navController.popBackStack() },
                onDone = backToHistory,
                onNext = { draftSessionId ->
                    navController.navigate(
                        ResultsRoute(vehicleId = route.vehicleId, sessionId = draftSessionId),
                    )
                },
            )
        }

        composable<ResultsRoute> { backStackEntry ->
            val route = backStackEntry.toRoute<ResultsRoute>()
            ResultsScreen(
                repository = sessionRepo,
                vehicleRepository = vehicleRepo,
                vehicleId = route.vehicleId,
                sessionId = route.sessionId,
                onFinish = {
                    if (route.vehicleId != NO_VEHICLE_ID) {
                        navController.popBackStack<VehicleHistoryRoute>(inclusive = false)
                    } else {
                        navController.popBackStack<VehicleListRoute>(inclusive = false)
                    }
                },
                onBack = { navController.popBackStack() },
            )
        }
    }
}
