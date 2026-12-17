package ru.protokol.app.feature.billing

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.protokol.app.R
import ru.protokol.app.core.designsystem.Dimens
import ru.protokol.app.core.designsystem.ProtokolTheme
import ru.protokol.app.core.designsystem.component.PrimaryButton
import ru.protokol.app.core.designsystem.component.ProtokolCard
import ru.protokol.app.core.designsystem.component.SectionHeader
import ru.protokol.app.core.ui.asString
import ru.protokol.app.domain.model.BillingCatalog
import ru.protokol.app.domain.model.Plan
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BillingContent(
    state: BillingUiState,
    onBack: () -> Unit,
    onBuy: (Product) -> Unit,
    onRetry: () -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(stringResource(R.string.billing_title), style = MaterialTheme.typography.titleMedium) },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.action_back))
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
        )
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = Dimens.ScreenPadding)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            state.user?.let { CurrentPlanCard(it) }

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
                    CircularProgressIndicator()
                }
                else -> {
                    Text(
                        state.loadError?.asString().orEmpty(),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    OutlinedButton(onClick = onRetry, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.action_retry))
                    }
                }
            }
        }
    }
}

@Composable
private fun CurrentPlanCard(user: User) {
    val isPro = user.plan == Plan.PRO
    ProtokolCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                if (isPro) Icons.Rounded.WorkspacePremium else Icons.Rounded.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp),
            )
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(if (isPro) R.string.plan_pro else R.string.plan_free),
                    style = MaterialTheme.typography.titleMedium,
                )
                val until = user.proUntil
                if (isPro && until != null) {
                    Text(
                        stringResource(R.string.plan_pro_until, formatLongDate(until)),
                        style = MaterialTheme.typography.bodySmall,
                        color = ProtokolTheme.colors.textSecondary,
                    )
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Row {
            Text(stringResource(R.string.billing_month_left), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            Text(
                stringResource(R.string.billing_minutes_of, user.monthlyLeft, user.minutesLimit),
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            )
        }
        Spacer(Modifier.height(8.dp))
        LinearProgressIndicator(
            progress = { if (user.minutesLimit == 0) 0f else user.minutesUsed.toFloat() / user.minutesLimit },
            modifier = Modifier.fillMaxWidth().height(8.dp),
            trackColor = ProtokolTheme.colors.surfaceSoft,
            strokeCap = StrokeCap.Round,
            gapSize = 0.dp,
            drawStopIndicator = {},
        )
        Spacer(Modifier.height(10.dp))
        Row {
            Text(stringResource(R.string.billing_bonus), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            Text(
                stringResource(R.string.billing_minutes, user.bonusMinutes),
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            stringResource(R.string.billing_order_hint),
            style = MaterialTheme.typography.bodySmall,
            color = ProtokolTheme.colors.textSecondary,
        )
    }
}

@Composable
private fun Products(catalog: BillingCatalog, state: BillingUiState, onBuy: (Product) -> Unit) {
    if (catalog.isTestMode) {
        Banner(stringResource(R.string.billing_test_mode))
    }
    val isPro = state.user?.plan == Plan.PRO
    val (subscriptions, packs) = catalog.products.partition { it.isSubscription }
    if (subscriptions.isNotEmpty()) {
        SectionHeader(stringResource(R.string.billing_section_plan), uppercase = true)
        subscriptions.forEach { product ->
            ProductCard(
                product = product,
                buttonText = stringResource(if (isPro) R.string.billing_extend else R.string.billing_buy),
                isBuying = state.buyingProductId == product.id,
                enabled = state.buyingProductId == null && !state.isCheckingPayment,
                onBuy = { onBuy(product) },
            )
        }
    }
    if (packs.isNotEmpty()) {
        SectionHeader(stringResource(R.string.billing_section_packs), uppercase = true)
        packs.forEach { product ->
            ProductCard(
                product = product,
                buttonText = stringResource(R.string.billing_buy),
                isBuying = state.buyingProductId == product.id,
                enabled = state.buyingProductId == null && !state.isCheckingPayment,
                onBuy = { onBuy(product) },
            )
        }
    }
    Text(
        stringResource(R.string.billing_footer),
        style = MaterialTheme.typography.bodySmall,
        color = ProtokolTheme.colors.textSecondary,
    )
}

@Composable
private fun ProductCard(product: Product, buttonText: String, isBuying: Boolean, enabled: Boolean, onBuy: () -> Unit) {
    ProtokolCard {
        Row(verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                Text(product.title, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text(product.description, style = MaterialTheme.typography.bodySmall, color = ProtokolTheme.colors.textSecondary)
            }
            Spacer(Modifier.width(12.dp))
            Text(
                stringResource(R.string.billing_price, product.priceRub),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Spacer(Modifier.height(12.dp))
        PrimaryButton(text = buttonText, onClick = onBuy, enabled = enabled, loading = isBuying)
    }
}

@Composable
private fun Banner(text: String, loading: Boolean = false, success: Boolean? = null) {
    val background = when (success) {
        true -> Color(0xFF16A34A).copy(alpha = 0.12f)
        false -> MaterialTheme.colorScheme.errorContainer
        null -> ProtokolTheme.colors.surfaceSoft
    }
    Row(
        Modifier
            .fillMaxWidth()
            .background(background, MaterialTheme.shapes.medium)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        when {
            loading -> CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
            success == true -> Icon(Icons.Rounded.CheckCircle, null, tint = Color(0xFF16A34A), modifier = Modifier.size(20.dp))
            else -> Icon(Icons.Rounded.Info, null, tint = ProtokolTheme.colors.textSecondary, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(10.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium)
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
                        Product("pro_month", true, "Про на 30 дней", "300 минут в месяц вместо 15.", 299, 300, 30),
                        Product("pack_60", false, "60 минут", "Не сгорают.", 99, 60, 0),
                    ),
                    isTestMode = true,
                ),
                isLoading = false,
            ),
            onBack = {}, onBuy = {}, onRetry = {},
        )
    }
}
