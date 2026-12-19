package ru.protokol.app.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.ui.graphics.vector.ImageVector
import kotlinx.serialization.Serializable
import ru.protokol.app.R

// Type-safe маршруты Navigation Compose

@Serializable
data object LoginRoute

@Serializable
data object RegisterRoute

/** Ввод кода из письма для подтверждения почты. */
@Serializable
data class VerifyEmailRoute(val email: String)

/** Сброс пароля по коду из письма. */
@Serializable
data class ForgotPasswordRoute(val email: String = "")

@Serializable
data object HomeRoute

@Serializable
data object MeetingsRoute

@Serializable
data object TasksRoute

@Serializable
data object ProfileRoute

/** Раздел настроек; `section` — имя из [ru.protokol.app.feature.settings.SettingsSection]. */
@Serializable
data class SettingsRoute(val section: String)

/** Изменить имя и почту. */
@Serializable
data object EditProfileRoute

/** Тарифы и минуты; `paymentId` — платёж, с оплаты которого вернулись по ссылке. */
@Serializable
data class BillingRoute(val paymentId: String? = null)

/** Знакомство с приложением: после первого входа и из «Помощи». */
@Serializable
data object OnboardingRoute

/** Запись — отдельный раздел (микрофон в центре меню). Запись начинается только по нажатию на микрофон. */
@Serializable
data object RecorderRoute

@Serializable
data class ProcessingRoute(val meetingId: String)

@Serializable
data class MeetingDetailsRoute(val meetingId: String)

/** Вкладки нижней навигации. */
enum class TopLevelDestination(
    val route: Any,
    val icon: ImageVector,
    @StringRes val labelRes: Int,
) {
    HOME(HomeRoute, Icons.Rounded.Home, R.string.nav_home),
    MEETINGS(MeetingsRoute, Icons.Rounded.Forum, R.string.nav_meetings),
    TASKS(TasksRoute, Icons.Rounded.TaskAlt, R.string.nav_tasks),
    PROFILE(ProfileRoute, Icons.Rounded.Person, R.string.nav_profile),
}
