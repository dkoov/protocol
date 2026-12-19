package ru.protokol.app.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.protokol.app.core.designsystem.ProtokolTheme
import ru.protokol.app.core.designsystem.ProtokolType
import ru.protokol.app.core.designsystem.component.CardTone
import ru.protokol.app.core.designsystem.component.IconBadge
import ru.protokol.app.core.designsystem.component.ListRow
import ru.protokol.app.core.designsystem.component.PCard

@Composable
internal fun ChoiceRow(title: String, hint: String?, selected: Boolean, onClick: () -> Unit) {
    val c = ProtokolTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .selectable(selected = selected, onClick = onClick, role = Role.RadioButton)
            .padding(vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(22.dp).border(if (selected) 2.dp else 1.5.dp, if (selected) c.ink else c.textSubtle, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) Box(Modifier.size(11.dp).background(c.ink, CircleShape))
        }
        Spacer(Modifier.width(16.dp))
        Column {
            Text(title, style = ProtokolType.bodyStrong.copy(fontSize = 17.sp), color = c.ink)
            if (hint != null) Text(hint, style = ProtokolType.body.copy(fontSize = 14.sp, lineHeight = 18.sp), color = c.textMuted)
        }
    }
}

@Composable
internal fun PrivacyItem(icon: ImageVector, title: Int, text: Int) {
    Row(Modifier.fillMaxWidth().padding(vertical = 16.dp)) {
        IconBadge(icon)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(stringResource(title), style = ProtokolType.bodyStrong.copy(fontSize = 17.sp), color = ProtokolTheme.colors.ink)
            Spacer(Modifier.height(4.dp))
            Text(stringResource(text), style = ProtokolType.body.copy(fontSize = 14.sp, lineHeight = 18.sp), color = ProtokolTheme.colors.textMuted)
        }
    }
}

@Composable
internal fun FaqItem(question: String, answer: String) {
    var open by rememberSaveable(question) { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth()) {
        ListRow(title = question, onClick = { open = !open })
        if (open) {
            Text(
                answer,
                style = ProtokolType.body.copy(fontSize = 14.sp, lineHeight = 20.sp),
                color = ProtokolTheme.colors.textMuted,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
            )
        }
    }
}

/** Плашка-пояснение на AccentSoft с иконкой info. */
@Composable
internal fun InfoPlate(text: String) {
    PCard(tone = CardTone.AccentSoft, contentPadding = PaddingValues(16.dp)) {
        Row(verticalAlignment = Alignment.Top) {
            Icon(Icons.Outlined.Info, null, tint = ProtokolTheme.colors.accent, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(12.dp))
            Text(text, style = ProtokolType.body.copy(fontSize = 14.sp, lineHeight = 18.sp), color = ProtokolTheme.colors.ink)
        }
    }
}

@Composable
internal fun Hint(text: String) {
    Text(text, style = ProtokolType.body.copy(fontSize = 14.sp, lineHeight = 18.sp), color = ProtokolTheme.colors.textMuted)
}
