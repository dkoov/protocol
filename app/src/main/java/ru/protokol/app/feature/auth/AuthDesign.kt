package ru.protokol.app.feature.auth

import android.app.Activity
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import ru.protokol.app.R

/*
 * Оформление экранов входа и регистрации - по макету design/login.svg.
 * Палитра своя и всегда светлая: это фирменный экран, тёмная тема его не меняет.
 */
internal object AuthColors {
    val Navy = Color(0xFF0A1033)
    val Muted = Color(0xFF4E5C93)
    val Icon = Color(0xFF51639B)
    val Placeholder = Color(0xFF535B9A)
    val Link = Color(0xFF4C74EE)
    val Field = Color(0xFFF7F9FF)
    val Track = Color(0xFFEEF1FE)
    val Divider = Color(0xFFC9D1F2)
    val Error = Color(0xFFD93A3A)
    val PrimaryBrush = Brush.horizontalGradient(listOf(Color(0xFF6A9AFE), Color(0xFF3C73FB)))
    val PillBrush = Brush.horizontalGradient(listOf(Color(0xFF6E9CFD), Color(0xFF5384FC)))
    val Shadow = Color(0xFF5C74C9)
    val BlueShadow = Color(0xFF3C6CF0)
}

enum class AuthTab { LOGIN, REGISTER }

/**
 * Общий каркас: фон с волнами, «Протокол», подзаголовок, персонаж и карточка с вкладками
 * «Вход / Регистрация». Содержимое карточки передаёт экран.
 */
@Composable
internal fun AuthScaffold(
    selectedTab: AuthTab,
    onSelectTab: (AuthTab) -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    LightStatusBarIcons()
    Box(Modifier.fillMaxSize()) {
        AuthBackground()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(28.dp))
            Text(
                stringResource(R.string.app_name),
                style = TextStyle(fontSize = 40.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.8).sp),
                color = AuthColors.Navy,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                stringResource(R.string.auth_tagline),
                style = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Medium, lineHeight = 22.sp),
                color = AuthColors.Muted,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 24.dp),
            )
            Spacer(Modifier.height(12.dp))
            Image(
                painter = painterResource(R.drawable.auth_mascot),
                contentDescription = null,
                modifier = Modifier
                    .fillMaxWidth(0.86f)
                    .aspectRatio(720f / 450f),
            )
            val shape = RoundedCornerShape(32.dp)
            Column(
                modifier = Modifier
                    .offset(y = (-10).dp)
                    .padding(horizontal = 13.dp)
                    .fillMaxWidth()
                    .shadow(18.dp, shape, ambientColor = AuthColors.Shadow, spotColor = AuthColors.Shadow.copy(alpha = 0.35f))
                    .clip(shape)
                    .background(Brush.verticalGradient(listOf(Color(0xFFF4F6FF), Color(0xFFEEF2FF))))
                    .border(1.dp, Color.White.copy(alpha = 0.9f), shape)
                    .padding(horizontal = 22.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                AuthTabs(selectedTab, onSelectTab)
                Spacer(Modifier.height(2.dp))
                content()
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

/** Иконки статус-бара тёмные, пока открыт светлый экран входа, - даже в тёмной теме. */
@Composable
private fun LightStatusBarIcons() {
    val view = LocalView.current
    if (view.isInEditMode) return
    DisposableEffect(view) {
        val window = (view.context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val previous = controller?.isAppearanceLightStatusBars
        controller?.isAppearanceLightStatusBars = true
        onDispose { if (previous != null) controller.isAppearanceLightStatusBars = previous }
    }
}

/** Светлый голубой фон с мягкими волнами, как на макете. */
@Composable
private fun AuthBackground() {
    Canvas(Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        drawRect(Brush.verticalGradient(listOf(Color(0xFFE7ECFE), Color(0xFFE1E7FD), Color(0xFFE9EDFC))))
        // светлая волна сверху
        drawPath(
            Path().apply {
                moveTo(0f, h * 0.19f)
                cubicTo(w * 0.1f, h * 0.08f, w * 0.38f, h * 0.05f, w * 0.52f, h * 0.11f)
                cubicTo(w * 0.62f, h * 0.16f, w * 0.76f, h * 0.14f, w, h * 0.08f)
                lineTo(w, 0f); lineTo(0f, 0f); close()
            },
            Color(0xFFEEF2FF).copy(alpha = 0.6f),
        )
        // тень-волна слева у персонажа
        drawPath(
            Path().apply {
                moveTo(0f, h * 0.33f)
                cubicTo(w * 0.08f, h * 0.30f, w * 0.2f, h * 0.29f, w * 0.3f, h * 0.33f)
                lineTo(w * 0.3f, h * 0.55f); lineTo(0f, h * 0.55f); close()
            },
            Color(0xFFD6DFFC).copy(alpha = 0.55f),
        )
        // волны внизу
        drawPath(
            Path().apply {
                moveTo(0f, h * 0.92f)
                cubicTo(w * 0.1f, h * 0.89f, w * 0.28f, h * 0.9f, w * 0.38f, h * 0.95f)
                cubicTo(w * 0.44f, h * 0.98f, w * 0.41f, h, w * 0.41f, h)
                lineTo(0f, h); close()
            },
            Color(0xFFCCD8FD).copy(alpha = 0.75f),
        )
        drawPath(
            Path().apply {
                moveTo(w, h * 0.91f)
                cubicTo(w * 0.86f, h * 0.925f, w * 0.76f, h * 0.97f, w * 0.74f, h)
                lineTo(w, h); close()
            },
            Color(0xFFD2DCFD).copy(alpha = 0.8f),
        )
        drawCircle(Color.White.copy(alpha = 0.25f), radius = w * 0.45f, center = Offset(w * 0.5f, h * 0.42f))
    }
}

/** Переключатель «Вход / Регистрация». */
@Composable
private fun AuthTabs(selected: AuthTab, onSelect: (AuthTab) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(42.dp)
            .clip(CircleShape)
            .background(AuthColors.Track)
            .border(1.dp, Color.White, CircleShape),
    ) {
        AuthTab.entries.forEach { tab ->
            val active = tab == selected
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxSize()
                    .then(
                        if (active) {
                            Modifier
                                .shadow(8.dp, CircleShape, spotColor = AuthColors.BlueShadow)
                                .clip(CircleShape)
                                .background(AuthColors.PillBrush)
                        } else {
                            Modifier.clip(CircleShape).clickable { onSelect(tab) }
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    stringResource(if (tab == AuthTab.LOGIN) R.string.auth_tab_login else R.string.auth_tab_register),
                    style = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Medium),
                    color = if (active) Color.White else Color(0xFF4E5F92),
                )
            }
        }
    }
}

/** Поле-«таблетка» с иконкой слева; для пароля - глазик справа. */
@Composable
internal fun AuthPillField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Next,
    isPassword: Boolean = false,
) {
    var visible by rememberSaveable { mutableStateOf(false) }
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        interactionSource = interaction,
        textStyle = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Medium, color = AuthColors.Navy),
        cursorBrush = SolidColor(AuthColors.Link),
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = imeAction),
        visualTransformation = if (isPassword && !visible) PasswordVisualTransformation() else VisualTransformation.None,
        modifier = modifier.fillMaxWidth(),
        decorationBox = { inner ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .shadow(6.dp, CircleShape, ambientColor = AuthColors.Shadow, spotColor = AuthColors.Shadow.copy(alpha = 0.25f))
                    .clip(CircleShape)
                    .background(AuthColors.Field)
                    .border(1.dp, if (focused) AuthColors.Link.copy(alpha = 0.6f) else Color.White, CircleShape)
                    .padding(start = 18.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(icon, contentDescription = null, tint = AuthColors.Icon, modifier = Modifier.size(21.dp))
                Spacer(Modifier.width(14.dp))
                Box(Modifier.weight(1f)) {
                    if (value.isEmpty()) {
                        Text(placeholder, style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Medium), color = AuthColors.Placeholder)
                    }
                    inner()
                }
                if (isPassword) {
                    Box(
                        Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .clickable { visible = !visible },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            if (visible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                            contentDescription = stringResource(if (visible) R.string.cd_hide_password else R.string.cd_show_password),
                            tint = Color(0xFF5364A5),
                            modifier = Modifier.size(22.dp),
                        )
                    }
                } else {
                    Spacer(Modifier.width(10.dp))
                }
            }
        },
    )
}

/** Синяя кнопка с градиентом и стрелкой. */
@Composable
internal fun AuthPrimaryButton(text: String, onClick: () -> Unit, enabled: Boolean, loading: Boolean) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(52.dp)
            .shadow(if (enabled) 12.dp else 0.dp, CircleShape, spotColor = AuthColors.BlueShadow)
            .clip(CircleShape)
            .background(AuthColors.PrimaryBrush, alpha = if (enabled) 1f else 0.45f)
            .clickable(enabled = enabled && !loading, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (loading) {
            CircularProgressIndicator(Modifier.size(22.dp), color = Color.White, strokeWidth = 2.dp)
        } else {
            Text(text, style = TextStyle(fontSize = 17.sp, fontWeight = FontWeight.SemiBold), color = Color.White)
            Icon(
                Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 20.dp)
                    .size(24.dp),
            )
        }
    }
}

/** Линия «— или —». */
@Composable
internal fun AuthOrDivider() {
    Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f).height(1.dp).background(AuthColors.Divider))
        Text(
            stringResource(R.string.login_or),
            style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Medium),
            color = Color(0xFF5A6799),
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        Box(Modifier.weight(1f).height(1.dp).background(AuthColors.Divider))
    }
}

/** Белая кнопка «Войти с Яндекс ID». */
@Composable
internal fun AuthYandexButton(onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(52.dp)
            .shadow(6.dp, CircleShape, ambientColor = AuthColors.Shadow, spotColor = AuthColors.Shadow.copy(alpha = 0.25f))
            .clip(CircleShape)
            .background(AuthColors.Field)
            .border(1.dp, Color.White, CircleShape)
            .clickable(onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(24.dp).background(Color(0xFFFC3F1D), CircleShape), contentAlignment = Alignment.Center) {
            Text("Я", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold, lineHeight = 15.sp)
        }
        Spacer(Modifier.width(10.dp))
        Text(
            stringResource(R.string.login_with_yandex),
            style = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
            color = AuthColors.Navy,
        )
    }
}

/** Ошибка от сервера или проверки полей. */
@Composable
internal fun AuthError(text: String) {
    Text(
        text,
        style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Medium),
        color = AuthColors.Error,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
    )
}

/** Текст, в котором часть - ссылка на документ. */
@Composable
internal fun authLinkedText(parts: List<Pair<String, String?>>): AnnotatedString {
    val linkStyle = TextLinkStyles(SpanStyle(color = AuthColors.Link))
    return buildAnnotatedString {
        parts.forEach { (text, url) ->
            if (url == null) append(text) else withLink(LinkAnnotation.Url(url, linkStyle)) { append(text) }
        }
    }
}
