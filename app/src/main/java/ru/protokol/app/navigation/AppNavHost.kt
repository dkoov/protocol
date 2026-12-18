package ru.protokol.app.navigation

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import ru.protokol.app.core.designsystem.ProtokolTheme
import ru.protokol.app.feature.auth.ForgotPasswordScreen
import ru.protokol.app.feature.billing.BillingScreen
import ru.protokol.app.feature.onboarding.OnboardingScreen
import ru.protokol.app.feature.auth.LoginScreen
import ru.protokol.app.feature.auth.RegisterScreen
import ru.protokol.app.feature.auth.VerifyEmailScreen
import ru.protokol.app.feature.home.HomeScreen
import ru.protokol.app.feature.meetingdetails.MeetingDetailsScreen
import ru.protokol.app.feature.meetings.MeetingsScreen
import ru.protokol.app.feature.processing.ProcessingScreen
import ru.protokol.app.feature.profile.ProfileScreen
import ru.protokol.app.feature.recorder.RecorderScreen
import ru.protokol.app.feature.settings.SettingsScreen
import ru.protokol.app.feature.tasks.TasksScreen

@Composable
fun AppNavHost(
    isLoggedIn: Boolean,
    openMeetingId: String? = null,
    onMeetingOpened: () -> Unit = {},
    billingReturnPaymentId: String? = null,
    onBillingReturnHandled: () -> Unit = {},
    needsOnboarding: Boolean = false,
    navController: NavHostController = rememberNavController(),
) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    // Стартовый экран выбирается один раз, при первом показе.
    val startDestination = remember { if (isLoggedIn) HomeRoute else LoginRoute }

    // Пришли из уведомления — открываем встречу поверх текущего экрана.
    LaunchedEffect(openMeetingId, isLoggedIn, currentDestination) {
        if (openMeetingId != null && isLoggedIn && currentDestination != null) {
            navController.navigate(MeetingDetailsRoute(openMeetingId)) { launchSingleTop = true }
            onMeetingOpened()
        }
    }

    // Вернулись со страницы оплаты. Если экран тарифов уже открыт, он сам проверит платёж при возврате;
    // если нет (Android выгрузил приложение, пока шла оплата) — открываем его с этим платежом.
    LaunchedEffect(billingReturnPaymentId, isLoggedIn, currentDestination) {
        val paymentId = billingReturnPaymentId ?: return@LaunchedEffect
        if (!isLoggedIn || currentDestination == null) return@LaunchedEffect
        if (!currentDestination.hasRoute(BillingRoute::class)) {
            navController.navigate(BillingRoute(paymentId)) { launchSingleTop = true }
        }
        onBillingReturnHandled()
    }

    // Первый вход на этом телефоне — коротко показываем, что умеет приложение.
    // Флаг в DataStore сохраняется чуть позже возврата на главную — помним, что уже показали.
    var onboardingShown by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(needsOnboarding, isLoggedIn, currentDestination) {
        val destination = currentDestination ?: return@LaunchedEffect
        if (!needsOnboarding || !isLoggedIn || onboardingShown) return@LaunchedEffect
        if (TopLevelDestination.entries.any { destination.isOn(it) }) {
            onboardingShown = true
            navController.navigate(OnboardingRoute) { launchSingleTop = true }
        }
    }

    // Сессия закончилась (выход или сервер отозвал токены) — возвращаемся на вход.
    // Сессия появилась, пока открыт экран входа (вернулись из Яндекса), — на главную.
    LaunchedEffect(isLoggedIn) {
        val onAuthScreen = currentDestination?.let { d ->
            d.hasRoute(LoginRoute::class) || d.hasRoute(RegisterRoute::class) ||
                d.hasRoute(VerifyEmailRoute::class) || d.hasRoute(ForgotPasswordRoute::class)
        } == true
        if (currentDestination == null) return@LaunchedEffect
        if (!isLoggedIn && !onAuthScreen) {
            navController.navigate(LoginRoute) {
                popUpTo(navController.graph.id) { inclusive = true }
            }
        } else if (isLoggedIn && onAuthScreen) {
            navController.navigateToHomeClearing()
        }
    }
    // Нижняя навигация видна только на четырёх корневых вкладках
    val showBottomBar = TopLevelDestination.entries.any { currentDestination.isOn(it) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        // Инсеты каждый экран обрабатывает сам (statusBarsPadding / navigationBarsPadding)
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showBottomBar) {
                ProtokolBottomBar(
                    currentDestination = currentDestination,
                    onSelect = { navController.navigateToTopLevel(it) },
                )
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = startDestination,
            modifier = Modifier
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding),
            enterTransition = { fadeIn() },
            exitTransition = { fadeOut() },
        ) {
            composable<LoginRoute> {
                LoginScreen(
                    onLoggedIn = { navController.navigateToHomeClearing() },
                    onCreateAccount = { navController.navigate(RegisterRoute) },
                    onVerifyEmail = { email -> navController.navigate(VerifyEmailRoute(email)) },
                    onForgotPassword = { email -> navController.navigate(ForgotPasswordRoute(email)) },
                )
            }
            composable<RegisterRoute> {
                RegisterScreen(
                    onRegistered = { navController.navigateToHomeClearing() },
                    onVerifyEmail = { email -> navController.navigate(VerifyEmailRoute(email)) },
                    onBack = { navController.popBackStack() },
                )
            }
            composable<VerifyEmailRoute> {
                VerifyEmailScreen(
                    onVerified = { navController.navigateToHomeClearing() },
                    onBack = { navController.popBackStack() },
                )
            }
            composable<ForgotPasswordRoute> {
                ForgotPasswordScreen(
                    onDone = { navController.navigateToHomeClearing() },
                    onBack = { navController.popBackStack() },
                )
            }
            composable<HomeRoute> {
                HomeScreen(
                    onStartRecording = { navController.navigate(RecorderRoute) },
                    onMeetingClick = { navController.navigate(MeetingDetailsRoute(it)) },
                    onAllMeetings = { navController.navigateToTopLevel(TopLevelDestination.MEETINGS) },
                    onProfileClick = { navController.navigateToTopLevel(TopLevelDestination.PROFILE) },
                    onImported = { meetingId -> navController.navigate(ProcessingRoute(meetingId)) },
                )
            }
            composable<MeetingsRoute> {
                MeetingsScreen(onMeetingClick = { navController.navigate(MeetingDetailsRoute(it)) })
            }
            composable<TasksRoute> {
                TasksScreen()
            }
            composable<ProfileRoute> {
                ProfileScreen(
                    onOpenSettings = { section -> navController.navigate(SettingsRoute(section.name)) },
                    onOpenBilling = { navController.navigate(BillingRoute()) },
                    onLoggedOut = {
                        navController.navigate(LoginRoute) {
                            popUpTo(navController.graph.id) { inclusive = true }
                        }
                    },
                )
            }
            composable<OnboardingRoute> {
                OnboardingScreen(onFinish = { navController.popBackStack() })
            }
            composable<BillingRoute> {
                BillingScreen(onBack = { navController.popBackStack() })
            }
            composable<SettingsRoute> {
                SettingsScreen(
                    onBack = { navController.popBackStack() },
                    onChangePassword = { email -> navController.navigate(ForgotPasswordRoute(email)) },
                    onOpenOnboarding = { navController.navigate(OnboardingRoute) },
                )
            }
            composable<RecorderRoute> {
                RecorderScreen(
                    onClose = { navController.popBackStack() },
                    onFinished = { meetingId ->
                        navController.navigate(ProcessingRoute(meetingId)) {
                            popUpTo<RecorderRoute> { inclusive = true }
                        }
                    },
                )
            }
            composable<ProcessingRoute> {
                ProcessingScreen(
                    onClose = { navController.popBackStack() },
                    onDone = { meetingId ->
                        navController.navigate(MeetingDetailsRoute(meetingId)) {
                            popUpTo<ProcessingRoute> { inclusive = true }
                        }
                    },
                )
            }
            composable<MeetingDetailsRoute> {
                MeetingDetailsScreen(onBack = { navController.popBackStack() })
            }
        }
    }
}

@Composable
private fun ProtokolBottomBar(
    currentDestination: NavDestination?,
    onSelect: (TopLevelDestination) -> Unit,
) {
    NavigationBar(containerColor = MaterialTheme.colorScheme.surface, tonalElevation = 0.dp) {
        TopLevelDestination.entries.forEach { destination ->
            NavigationBarItem(
                selected = currentDestination.isOn(destination),
                onClick = { onSelect(destination) },
                icon = { Icon(destination.icon, contentDescription = null) },
                label = { Text(stringResource(destination.labelRes), style = MaterialTheme.typography.labelSmall) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                    unselectedIconColor = ProtokolTheme.colors.textSecondary,
                    unselectedTextColor = ProtokolTheme.colors.textSecondary,
                ),
            )
        }
    }
}

private fun NavDestination?.isOn(destination: TopLevelDestination): Boolean =
    this?.hierarchy?.any { it.hasRoute(destination.route::class) } == true

private fun NavHostController.navigateToTopLevel(destination: TopLevelDestination) {
    navigate(destination.route) {
        popUpTo<HomeRoute> { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

private fun NavHostController.navigateToHomeClearing() {
    navigate(HomeRoute) {
        popUpTo(graph.id) { inclusive = true }
        launchSingleTop = true
    }
}
