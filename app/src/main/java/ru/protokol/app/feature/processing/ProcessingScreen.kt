package ru.protokol.app.feature.processing

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.protokol.app.R
import ru.protokol.app.core.designsystem.Dimens
import ru.protokol.app.core.designsystem.ProtokolTheme
import ru.protokol.app.core.designsystem.component.ProtokolCard

@Composable
fun ProcessingScreen(
    onClose: () -> Unit,
    onDone: (meetingId: String) -> Unit,
    viewModel: ProcessingViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(state.isDone) {
        if (state.isDone) {
            viewModel.onNavigated()
            onDone(viewModel.meetingId)
        }
    }

    ProcessingContent(state = state, onClose = onClose)
}

@Composable
private fun ProcessingContent(state: ProcessingUiState, onClose: () -> Unit) {
    val progress by animateFloatAsState(state.progress, label = "progress")
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp)) {
            IconButton(onClick = onClose) {
                Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.action_close))
            }
        }
        Spacer(Modifier.height(24.dp))

        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(180.dp)) {
            CircularProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxSize(),
                strokeWidth = 10.dp,
                trackColor = ProtokolTheme.colors.surfaceSoft,
                strokeCap = StrokeCap.Round,
            )
            Text(
                stringResource(R.string.percent, (progress * 100).toInt()),
                style = MaterialTheme.typography.headlineMedium,
            )
        }
        Spacer(Modifier.height(28.dp))
        Text(stringResource(R.string.processing_title), style = MaterialTheme.typography.headlineSmall)
        if (state.meetingTitle.isNotBlank()) {
            Text(
                state.meetingTitle,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
        Text(
            stringResource(R.string.processing_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = ProtokolTheme.colors.textSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 40.dp, vertical = 8.dp),
        )
        Spacer(Modifier.height(20.dp))

        ProtokolCard(Modifier.padding(horizontal = Dimens.ScreenPadding)) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                ProcessingStage.entries.forEach { stage ->
                    StageRow(label = stringResource(stage.labelRes), state = state.stateOf(stage))
                }
            }
        }

        state.failure?.let { reason ->
            Spacer(Modifier.height(20.dp))
            Text(
                stringResource(R.string.processing_failed_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.error,
            )
            if (reason.isNotBlank()) {
                Text(
                    reason,
                    style = MaterialTheme.typography.bodySmall,
                    color = ProtokolTheme.colors.textSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 40.dp, vertical = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun StageRow(label: String, state: StageState) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) {
            when (state) {
                StageState.DONE -> Box(
                    Modifier
                        .size(22.dp)
                        .background(ProtokolTheme.colors.success, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                }
                StageState.ACTIVE -> CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.5.dp,
                )
                StageState.PENDING -> Box(
                    Modifier
                        .size(20.dp)
                        .border(2.dp, ProtokolTheme.colors.line, CircleShape),
                )
            }
        }
        Text(
            label,
            style = if (state == StageState.ACTIVE) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyLarge,
            color = if (state == StageState.PENDING) ProtokolTheme.colors.textSecondary else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(start = 12.dp),
        )
    }
}

@Preview(showBackground = true, heightDp = 800)
@Composable
private fun ProcessingPreview() {
    ProtokolTheme {
        ProcessingContent(ProcessingUiState("Планёрка отдела продаж", currentStage = 1, progress = 0.4f), onClose = {})
    }
}
