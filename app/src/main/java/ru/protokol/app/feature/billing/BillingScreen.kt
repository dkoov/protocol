package ru.protokol.app.feature.billing

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.protokol.app.R
import ru.protokol.app.core.designsystem.Dimens
import ru.protokol.app.core.designsystem.ProtokolTheme
import ru.protokol.app.core.designsystem.ProtokolType
import ru.protokol.app.core.designsystem.component.ButtonKind
import ru.protokol.app.core.designsystem.component.CardTone
import ru.protokol.app.core.designsystem.component.HeaderIconButton
import ru.protokol.app.core.designsystem.component.PButton
import ru.protokol.app.core.designsystem.component.PCard
import ru.protokol.app.core.designsystem.component.SectionLabel
import ru.protokol.app.core.ui.asString
import ru.protokol.app.domain.model.BillingCatalog
import ru.protokol.app.domain.model.Product
import ru.protokol.app.domain.model.User

@Composable
fun BillingScreen(
    onBack: () -> Unit,
    viewModel: BillingViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // Вернулись из браузера (или открыли экран) — проверяем, чем кончилась оплата.
    LifecycleResumeEffect(Unit) {
        viewModel.onResume()
        onPauseOrDispose { }
    }
    state.openUrl?.let { url ->
        LaunchedEffect(url) {
            viewModel.onUrlOpened()
            try {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
            } catch (e: ActivityNotFoundException) {
                // браузера нет — платёж останется «ожидает», ничего не списано
            }
        }
    }

    BillingContent(
        state = state,
        onBack = onBack,
        onBuy = viewModel::onBuy,
        onRetry = viewModel::loadCatalog,
    )
}

@Composable
private fun BillingContent(
    state: BillingUiState,
    onBack: () -> Unit,
    onBuy: (Product) -> Unit,
    onRetry: () -> Unit,
) {
    val c = ProtokolTheme.colors
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = Dimens.ScreenPadding)
            .padding(top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            HeaderIconButton(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.action_back),
                onClick = onBack,
            )
            Spacer(Modifier.width(12.dp))
            Text(
                stringResource(R.string.billing_title),
                style = ProtokolType.title.copy(fontSize = 28.sp, lineHeight = 36.sp),
                color = c.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        state.user?.let { MinutesCard(it) }

        if (state.isCheckingPayment) {
            Banner(stringResource(R.string.billing_checking), loading = true)
        }
        state.result?.let { result ->
            Banner(result.message.asString(), success = result.isSuccess)
        }

        val catalog = state.catalog
        when {
            catalog != null -> Products(catalog, state, onBuy)
            state.isLoading -> Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = c.accent)
            }
            else -> {
                Text(state.loadError?.asString().orEmpty(), color = c.danger, style = ProtokolType.body)
                PButton(text = stringResource(R.string.action_retry), onClick = onRetry, kind = ButtonKind.Secondary)
            }
        }
    }
}

@Composable
private fun MinutesCard(user: User) {
    val c = ProtokolTheme.colors
    PCard(tone = CardTone.Dark) {
        Text(stringResource(R.string.billing_your_minutes).uppercase(), style = ProtokolType.label, color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.6f))
        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(user.monthlyLeft.toString(), style = ProtokolType.titleS, color = androidx.compose.ui.graphics.Color.White)
            Spacer(Modifier.width(8.dp))
            Text(
                stringResource(R.string.billing_of_limit, user.minutesLimit),
                style = ProtokolType.body.copy(fontSize = 16.sp),
                color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.6f),
                modifier = Modifier.padding(bottom = 2.dp),
            )
        }
        Spacer(Modifier.height(10.dp))
        val progress = if (user.minutesLimit == 0) 0f else (user.monthlyLeft.toFloat() / user.minutesLimit).coerceIn(0f, 1f)
        Box(Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(androidx.compose.ui.graphics.Color.White.copy(alpha = 0.18f))) {
            Box(Modifier.fillMaxWidth(progress).height(6.dp).background(c.accentSoft, CircleShape))
        }
        Spacer(Modifier.height(14.dp))
        Row {
            Text(stringResource(R.string.billing_bonus), style = ProtokolType.body, color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.6f), modifier = Modifier.weight(1f))
            Text(stringResource(R.string.billing_minutes, user.bonusMinutes), style = ProtokolType.bodyStrong, color = androidx.compose.ui.graphics.Color.White)
        }
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.billing_order_hint),
            style = ProtokolType.caption,
            color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.6f),
        )
    }
}

@Composable
private fun Products(catalog: BillingCatalog, state: BillingUiState, onBuy: (Product) -> Unit) {
    if (!catalog.paymentsEnabled) {
        Banner(stringResource(R.string.billing_soon_banner))
    } else if (catalog.isTestMode) {
        Banner(stringResource(R.string.billing_test_mode))
    }
    SectionLabel(stringResource(R.string.billing_section_packs))
    catalog.products.forEach { product ->
        ProductCard(
            product = product,
            buttonText = stringResource(if (catalog.paymentsEnabled) R.string.billing_buy else R.string.billing_soon),
            isBuying = state.buyingProductId == product.id,
            enabled = catalog.paymentsEnabled && state.buyingProductId == null && !state.isCheckingPayment,
            onBuy = { onBuy(product) },
        )
    }
    Text(
        stringResource(if (catalog.paymentsEnabled) R.string.billing_footer else R.string.billing_soon_footer),
        style = ProtokolType.body.copy(fontSize = 14.sp, lineHeight = 18.sp),
        color = ProtokolTheme.colors.textMuted,
    )
}

@Composable
private fun ProductCard(product: Product, buttonText: String, isBuying: Boolean, enabled: Boolean, onBuy: () -> Unit) {
    val c = ProtokolTheme.colors
    PCard {
        Row(verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                Text(product.title, style = ProtokolType.subheading, color = c.ink)
                Spacer(Modifier.height(4.dp))
                Text(product.description, style = ProtokolType.caption, color = c.textMuted)
            }
            Spacer(Modifier.width(12.dp))
            Text(stringResource(R.string.billing_price, product.priceRub), style = ProtokolType.titleS, color = c.ink)
        }
        Spacer(Modifier.height(14.dp))
        PButton(text = buttonText, onClick = onBuy, enabled = enabled, loading = isBuying)
    }
}

@Composable
private fun Banner(text: String, loading: Boolean = false, success: Boolean? = null) {
    val c = ProtokolTheme.colors
    val bg = when (success) {
        true -> c.successSoft
        false -> c.dangerSoft
        null -> c.accentSoft
    }
    Row(
        Modifier
            .fillMaxWidth()
            .background(bg, androidx.compose.foundation.shape.RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        when {
            loading -> CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = c.accent)
            success == true -> Icon(Icons.Outlined.CheckCircle, null, tint = c.success, modifier = Modifier.size(22.dp))
            success == false -> Icon(Icons.Outlined.Info, null, tint = c.danger, modifier = Modifier.size(22.dp))
            else -> Icon(Icons.Outlined.Info, null, tint = c.accent, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.width(12.dp))
        Text(text, style = ProtokolType.body.copy(fontSize = 14.sp, lineHeight = 18.sp), color = c.ink)
    }
}

@Preview(showBackground = true, heightDp = 900)
@Composable
private fun BillingPreview() {
    ProtokolTheme {
        BillingContent(
            state = BillingUiState(
                user = User("Анна", "anna@example.ru", minutesUsed = 9, minutesLimit = 15, bonusMinutes = 60),
                catalog = BillingCatalog(
                    listOf(
                        Product("pack_60", "60 минут", "Не сгорают.", 139, 60),
                        Product("pack_300", "300 минут", "Минута вдвое дешевле.", 349, 300),
                    ),
                    isTestMode = true,
                ),
                isLoading = false,
            ),
            onBack = {}, onBuy = {}, onRetry = {},
        )
    }
}
