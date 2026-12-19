package ru.protokol.app.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.lifecycle.HiltViewModel
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import ru.protokol.app.R
import ru.protokol.app.core.designsystem.ProtokolTheme
import ru.protokol.app.core.designsystem.ProtokolType
import ru.protokol.app.core.designsystem.component.MicButton
import ru.protokol.app.core.designsystem.formatTimer
import ru.protokol.app.service.RecordingController
import ru.protokol.app.service.RecordingState
import javax.inject.Inject

/** Состояние записи для нижнего меню: микрофон краснеет и показывает таймер, пока идёт запись. */
@HiltViewModel
class TabBarViewModel @Inject constructor(controller: RecordingController) : ViewModel() {
    val recording = controller.state
}

/** Иконки вкладок: обычное состояние — контур, активная — заливка (как в макете, Ionicons). */
private fun TopLevelDestination.icons(): Pair<ImageVector, ImageVector> = when (this) {
    TopLevelDestination.HOME -> Icons.Outlined.Home to Icons.Rounded.Home
    TopLevelDestination.MEETINGS -> Icons.Outlined.CalendarToday to Icons.Rounded.CalendarToday
    TopLevelDestination.TASKS -> Icons.Outlined.CheckBox to Icons.Rounded.CheckBox
    TopLevelDestination.PROFILE -> Icons.Outlined.Person to Icons.Rounded.Person
}

/**
 * Плавающее нижнее меню из макета: белый модуль со скруглением 30, отступы 12 по бокам и снизу,
 * пять мест — две вкладки, микрофон по центру (крупнее и поднят), ещё две вкладки.
 * Во время записи микрофон красный, под ним таймер. Контент экранов идёт под меню — у списков
 * снизу отступ [ru.protokol.app.core.designsystem.Dimens.TabBarClearance].
 */
@Composable
fun ProtokolTabBar(
    selected: TopLevelDestination?,
    onSelect: (TopLevelDestination) -> Unit,
    onMicClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: TabBarViewModel = hiltViewModel(),
) {
    val rec by viewModel.recording.collectAsStateWithLifecycle()
    TabBarContent(selected, rec, onSelect, onMicClick, modifier)
}

@Composable
private fun TabBarContent(
    selected: TopLevelDestination?,
    rec: RecordingState,
    onSelect: (TopLevelDestination) -> Unit,
    onMicClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = ProtokolTheme.colors
    val shape = RoundedCornerShape(30.dp)
    Box(
        modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(68.dp)
                .shadow(18.dp, shape, ambientColor = Color(0x1F111318), spotColor = Color(0x1F111318))
                .background(Color.White.copy(alpha = 0.96f), shape)
                .border(1.dp, Color.White, shape)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            val (left, right) = TopLevelDestination.entries.chunked(2).let { it[0] to it[1] }
            left.forEach { TabItem(it, it == selected) { onSelect(it) } }
            // Место под микрофон: сам он рисуется поверх и выше. Подпись под ним тоже открывает «Запись»,
            // иначе нажатие на неё проходило бы сквозь меню на экран под ним.
            Column(
                Modifier
                    .width(72.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Button,
                        onClick = onMicClick,
                    ),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(Modifier.height(34.dp))
                Text(
                    if (rec.isRecording) formatTimer(rec.elapsedMs / 1000).removePrefix("00:") else stringResource(R.string.nav_record),
                    style = ProtokolType.tab.copy(fontWeight = androidx.compose.ui.text.font.FontWeight(700), fontSize = ProtokolType.caption.fontSize),
                    color = if (rec.isRecording) c.danger else c.ink,
                )
            }
            right.forEach { TabItem(it, it == selected) { onSelect(it) } }
        }
        MicButton(
            onClick = onMicClick,
            recording = rec.isRecording,
            size = 64.dp,
            contentDescription = stringResource(R.string.nav_record),
            modifier = Modifier
                .offset(y = (-30).dp)
                .border(4.dp, c.background, CircleShape),
        )
    }
}

@Composable
private fun TabItem(destination: TopLevelDestination, selected: Boolean, onClick: () -> Unit) {
    val c = ProtokolTheme.colors
    val (outline, filled) = destination.icons()
    Column(
        Modifier
            .width(64.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Tab,
                onClick = onClick,
            )
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            if (selected) filled else outline,
            contentDescription = null,
            tint = if (selected) c.accent else c.textMuted,
            modifier = Modifier.size(26.dp),
        )
        Spacer(Modifier.height(3.dp))
        Text(
            stringResource(destination.labelRes),
            style = ProtokolType.tab.copy(fontWeight = androidx.compose.ui.text.font.FontWeight(if (selected) 700 else 600)),
            color = if (selected) c.ink else c.textMuted,
        )
    }
}
