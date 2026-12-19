package ru.protokol.app.feature.onboarding

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import kotlinx.coroutines.launch
import ru.protokol.app.R
import ru.protokol.app.core.designsystem.Dimens
import ru.protokol.app.core.designsystem.ProtokolTheme
import ru.protokol.app.core.designsystem.ProtokolType
import ru.protokol.app.core.designsystem.component.ButtonKind
import ru.protokol.app.core.designsystem.component.PButton

private data class OnboardingPage(
    val icon: ImageVector,
    @StringRes val title: Int,
    @StringRes val text: Int,
)

private val pages = listOf(
    OnboardingPage(Icons.Rounded.Mic, R.string.onboarding_record_title, R.string.onboarding_record_text),
    OnboardingPage(Icons.Rounded.Groups, R.string.onboarding_ai_title, R.string.onboarding_ai_text),
    OnboardingPage(Icons.Rounded.Description, R.string.onboarding_docs_title, R.string.onboarding_docs_text),
    OnboardingPage(Icons.Rounded.Share, R.string.onboarding_share_title, R.string.onboarding_share_text),
)

@Composable
fun OnboardingScreen(
    onFinish: () -> Unit,
    viewModel: OnboardingViewModel = hiltViewModel(),
) {
    val finish = { viewModel.onFinish(onFinish) }
    BackHandler(onBack = finish) // «Назад» — то же, что «Пропустить»
    OnboardingContent(onFinish = finish)
}

@Composable
private fun OnboardingContent(onFinish: () -> Unit) {
    val pagerState = rememberPagerState { pages.size }
    val scope = rememberCoroutineScope()
    val isLast = pagerState.currentPage == pages.lastIndex

    Column(
        Modifier
            .fillMaxSize()
            .background(ProtokolTheme.colors.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), horizontalArrangement = Arrangement.End) {
            if (!isLast) {
                PButton(text = stringResource(R.string.onboarding_skip), onClick = onFinish, kind = ButtonKind.Text, small = true)
            } else {
                Spacer(Modifier.height(48.dp))
            }
        }
        HorizontalPager(state = pagerState, modifier = Modifier.weight(1f)) { index ->
            Page(pages[index])
        }
        Dots(pagerState)
        Spacer(Modifier.height(24.dp))
        PButton(
            text = stringResource(if (isLast) R.string.onboarding_start else R.string.onboarding_next),
            onClick = {
                if (isLast) onFinish() else scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
            },
            modifier = Modifier.padding(horizontal = Dimens.ScreenPadding),
        )
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun Page(page: OnboardingPage) {
    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            Modifier
                .size(132.dp)
                .background(ProtokolTheme.colors.accentSoft, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(page.icon, contentDescription = null, tint = ProtokolTheme.colors.accent, modifier = Modifier.size(60.dp))
        }
        Spacer(Modifier.height(36.dp))
        Text(
            stringResource(page.title),
            style = ProtokolType.titleS,
            color = ProtokolTheme.colors.ink,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(12.dp))
        Text(
            stringResource(page.text),
            style = ProtokolType.body.copy(fontSize = 16.sp, lineHeight = 24.sp),
            color = ProtokolTheme.colors.textMuted,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun Dots(state: PagerState) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
        repeat(pages.size) { i ->
            val selected = state.currentPage == i
            val width by animateDpAsState(if (selected) 22.dp else 8.dp, label = "dot")
            val color by animateColorAsState(
                if (selected) ProtokolTheme.colors.accent else ProtokolTheme.colors.border,
                label = "dotColor",
            )
            Box(
                Modifier
                    .padding(horizontal = 4.dp)
                    .height(8.dp)
                    .width(width)
                    .background(color, CircleShape),
            )
        }
    }
}

@Preview(showBackground = true, heightDp = 760)
@Composable
private fun OnboardingPreview() {
    ProtokolTheme { OnboardingContent(onFinish = {}) }
}
