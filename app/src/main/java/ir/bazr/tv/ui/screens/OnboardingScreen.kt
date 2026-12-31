package ir.bazr.tv.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.bazr.tv.R
import ir.bazr.tv.ui.components.BazrButton
import ir.bazr.tv.ui.theme.BazrColors
import ir.bazr.tv.viewmodel.BazrUiState
import kotlinx.coroutines.delay

@Composable
fun OnboardingScreen(
    uiState: BazrUiState,
    autoAdvanceOnPermission: Boolean = false,
    onOpenUnknownSources: () -> Unit,
    onRefreshPermission: () -> Unit,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val permissionBtnFocus = remember { FocusRequester() }
    val finishBtnFocus = remember { FocusRequester() }

    var sawPermissionMissing by remember { mutableStateOf(!uiState.canInstallUnknownApps) }
    var autoAdvancing by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.canInstallUnknownApps, autoAdvanceOnPermission) {
        if (!uiState.canInstallUnknownApps) {
            sawPermissionMissing = true
            autoAdvancing = false
        } else if (autoAdvanceOnPermission && sawPermissionMissing && !autoAdvancing) {
            autoAdvancing = true
            delay(650)
            onFinish()
        }
    }

    LaunchedEffect(Unit) {
        if (!uiState.canInstallUnknownApps) {
            runCatching { permissionBtnFocus.requestFocus() }
        } else {
            runCatching { finishBtnFocus.requestFocus() }
        }
    }

    val statusAccent by animateColorAsState(
        targetValue = if (uiState.canInstallUnknownApps) BazrColors.Emerald else BazrColors.Warning,
        animationSpec = tween(220),
        label = "onboardingStatusAccent",
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(BazrColors.Background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 48.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_bazr_logo),
            contentDescription = "بازآر",
            modifier = Modifier
                .size(72.dp)
                .clip(RoundedCornerShape(16.dp)),
        )

        Text(
            text = stringResource(R.string.onboarding_title),
            color = BazrColors.TextPrimary,
            fontSize = 28.sp,
            fontWeight = FontWeight.ExtraBold,
        )
        Text(
            text = stringResource(R.string.onboarding_subtitle),
            color = BazrColors.TextSecondary,
            fontSize = 14.sp,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            OnboardingStepCard(
                step = "۱",
                title = "دریافت مستقیم از گیت‌هاب",
                body = "آخرین نسخه APK هر برنامه بدون سرور واسط و با بررسی مقدار SHA-256 برای امنیت بیشتر دانلود می‌شود.",
                modifier = Modifier.weight(1f),
            )
            OnboardingStepCard(
                step = "۲",
                title = "پروکسی اختیاری",
                body = "اگر اینترنت شما برای اتصال به گیت‌هاب محدود است، از بخش تنظیمات می‌توانید میرور HTTPS دلخواه خود را وارد کنید.",
                modifier = Modifier.weight(1f),
            )
            OnboardingStepCard(
                step = "۳",
                title = "مجوز نصب برنامه",
                body = stringResource(R.string.unknown_sources_hint),
                modifier = Modifier.weight(1f),
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(BazrColors.Surface)
                .border(
                    1.dp,
                    statusAccent.copy(alpha = if (uiState.canInstallUnknownApps) 0.55f else 0.65f),
                    RoundedCornerShape(14.dp),
                )
                .padding(18.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(statusAccent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (uiState.canInstallUnknownApps) {
                        Icons.Rounded.CheckCircle
                    } else {
                        Icons.Rounded.WarningAmber
                    },
                    contentDescription = null,
                    tint = statusAccent,
                    modifier = Modifier.size(22.dp),
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = when {
                        autoAdvancing -> "مجوز فعال شد! در حال ورود به بازآر…"
                        uiState.canInstallUnknownApps -> "مجوز نصب از منابع ناشناخته فعال است"
                        else -> "مجوز نصب از منابع ناشناخته هنوز فعال نیست"
                    },
                    color = statusAccent,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = if (uiState.canInstallUnknownApps) {
                        "همه چیز آماده است و می‌توانید برنامه‌های اوپن‌سورس را نصب کنید."
                    } else {
                        "پس از فعال‌سازی مجوز در تنظیمات، با بازگشت به بازآر به‌صورت خودکار وارد برنامه می‌شوید."
                    },
                    color = BazrColors.TextSecondary,
                    fontSize = 12.sp,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BazrButton(
                    label = "تنظیمات مجوز",
                    onClick = {
                        sawPermissionMissing = true
                        onOpenUnknownSources()
                    },
                    containerColor = if (uiState.canInstallUnknownApps) BazrColors.SurfaceElevated else BazrColors.Emerald,
                    contentColor = if (uiState.canInstallUnknownApps) BazrColors.TextPrimary else BazrColors.OnAccent,
                    modifier = Modifier.focusRequester(permissionBtnFocus),
                )
                BazrButton(
                    label = "بررسی مجدد",
                    onClick = onRefreshPermission,
                    containerColor = BazrColors.SurfaceElevated,
                    contentColor = BazrColors.Teal,
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        BazrButton(
            label = if (autoAdvancing) "در حال ورود…" else "شروع استفاده از بازآر",
            onClick = onFinish,
            containerColor = if (uiState.canInstallUnknownApps) BazrColors.Emerald else BazrColors.SurfaceElevated,
            contentColor = if (uiState.canInstallUnknownApps) BazrColors.OnAccent else BazrColors.TextPrimary,
            enabled = !autoAdvancing,
            modifier = Modifier.focusRequester(finishBtnFocus),
        )
    }
}

@Composable
private fun OnboardingStepCard(
    step: String,
    title: String,
    body: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(BazrColors.Surface)
            .border(1.dp, BazrColors.BorderSubtle, RoundedCornerShape(16.dp))
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = "گام $step",
            color = BazrColors.Emerald,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = title,
            color = BazrColors.TextPrimary,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = body,
            color = BazrColors.TextSecondary,
            fontSize = 12.sp,
            lineHeight = 19.sp,
        )
    }
}
