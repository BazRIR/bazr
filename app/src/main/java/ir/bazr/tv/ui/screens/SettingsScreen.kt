package ir.bazr.tv.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.bazr.tv.BuildConfig
import ir.bazr.tv.R
import ir.bazr.tv.domain.AppSorter
import ir.bazr.tv.domain.SelfUpdateState
import ir.bazr.tv.ui.components.BazrButton
import ir.bazr.tv.ui.components.BazrConfirmDialog
import ir.bazr.tv.ui.theme.BazrColors
import ir.bazr.tv.viewmodel.BazrUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    uiState: BazrUiState,
    onSaveProxy: (String) -> Unit,
    onTestProxy: (String) -> Unit,
    onClearCache: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenOnboarding: () -> Unit,
    onOpenUnknownSources: () -> Unit,
    onCheckSelfUpdate: () -> Unit,
    onOpenUpdates: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var draftProxy by remember { mutableStateOf(uiState.proxyPrefix) }
    var showClearCacheDialog by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.proxyPrefix) { draftProxy = uiState.proxyPrefix }

    if (showClearCacheDialog) {
        BazrConfirmDialog(
            title = "پاک‌سازی کش فایل‌های APK",
            message = "همه فایل‌های APK دانلودشده از حافظه موقت پاک می‌شوند (${AppSorter.formatBytes(uiState.cacheSizeBytes)}).",
            confirmLabel = "پاک‌سازی",
            isDestructive = true,
            onConfirm = onClearCache,
            onDismiss = { showClearCacheDialog = false },
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 28.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Text(
            text = "تنظیمات بازآر",
            color = BazrColors.TextPrimary,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(BazrColors.Surface)
                .border(1.dp, BazrColors.BorderSubtle, RoundedCornerShape(16.dp))
                .padding(20.dp),
        ) {
            Text(
                text = "پروکسی / میرور گیت‌هاب (اختیاری)",
                color = BazrColors.TextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "برای دانلود پایدار در اینترنت‌های محدود می‌توانید آدرس پیشوند پروکسی (HTTPS) را وارد کنید. اگر خالی بگذارید دانلود مستقیم انجام می‌شود.",
                color = BazrColors.TextSecondary,
                fontSize = 13.sp,
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = draftProxy,
                    onValueChange = { draftProxy = it },
                    singleLine = true,
                    placeholder = { Text("https://mirror.example.com/", color = BazrColors.TextSecondary) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BazrColors.Emerald,
                        unfocusedBorderColor = BazrColors.BorderSubtle,
                        focusedTextColor = BazrColors.TextPrimary,
                        unfocusedTextColor = BazrColors.TextPrimary,
                        cursorColor = BazrColors.Emerald,
                    ),
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(10.dp))
                BazrButton(label = "ذخیره", onClick = { onSaveProxy(draftProxy) })
                Spacer(modifier = Modifier.width(8.dp))
                if (uiState.isTestingProxy) {
                    CircularProgressIndicator(
                        color = BazrColors.Teal,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(26.dp),
                    )
                } else {
                    BazrButton(
                        label = "تست اتصال",
                        onClick = { onTestProxy(draftProxy) },
                        containerColor = BazrColors.SurfaceElevated,
                        contentColor = BazrColors.Teal,
                    )
                }
            }
            if (uiState.settingsMessage != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(uiState.settingsMessage, color = BazrColors.Emerald, fontSize = 12.sp)
            }
            if (uiState.proxyTestMessage != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = uiState.proxyTestMessage,
                    color = if (uiState.proxyTestIsError) BazrColors.Danger else BazrColors.Teal,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(BazrColors.Surface)
                .border(1.dp, BazrColors.BorderSubtle, RoundedCornerShape(16.dp))
                .padding(20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "حافظه کش فایل‌های APK",
                    color = BazrColors.TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "حجم فعلی کش: ${AppSorter.formatBytes(uiState.cacheSizeBytes)}",
                    color = BazrColors.TextSecondary,
                    fontSize = 13.sp,
                )
            }
            BazrButton(
                label = "پاک‌سازی کش",
                onClick = { showClearCacheDialog = true },
                containerColor = BazrColors.SurfaceElevated,
                contentColor = BazrColors.TextPrimary,
                enabled = uiState.cacheSizeBytes > 0L,
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(BazrColors.Surface)
                .border(1.dp, BazrColors.BorderSubtle, RoundedCornerShape(16.dp))
                .padding(20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "مجوز نصب از منابع ناشناخته",
                    color = BazrColors.TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = if (uiState.canInstallUnknownApps) "وضعیت: فعال" else "وضعیت: غیرفعال (برای نصب برنامه‌ها فعال کنید)",
                    color = if (uiState.canInstallUnknownApps) BazrColors.Emerald else BazrColors.Warning,
                    fontSize = 13.sp,
                )
            }
            BazrButton(
                label = "تنظیمات مجوز",
                onClick = onOpenUnknownSources,
                containerColor = BazrColors.SurfaceElevated,
                contentColor = BazrColors.TextPrimary,
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(BazrColors.Surface)
                .border(1.dp, BazrColors.BorderSubtle, RoundedCornerShape(16.dp))
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            InfoRow("نسخه بازآر", BuildConfig.VERSION_NAME)
            val (statusText, statusColor) = when (val st = uiState.selfUpdateState) {
                SelfUpdateState.Idle -> "بررسی نشده" to BazrColors.TextSecondary
                SelfUpdateState.Checking -> "در حال بررسی گیت‌هاب…" to BazrColors.Teal
                is SelfUpdateState.UpToDate ->
                    ("به‌روز است" + (st.latestTag?.let { " ($it)" } ?: "")) to BazrColors.Emerald
                is SelfUpdateState.UpdateAvailable ->
                    "نسخه جدید آماده است: ${st.release.tag}" to BazrColors.Emerald
                is SelfUpdateState.Error -> "خطا در بررسی گیت‌هاب" to BazrColors.DangerFocused
            }
            InfoRow("وضعیت به‌روزرسانی بازآر", statusText, valueColor = statusColor)
            if (uiState.selfUpdateState is SelfUpdateState.Error) {
                Text(
                    text = uiState.selfUpdateState.message,
                    color = BazrColors.DangerFocused,
                    fontSize = 12.sp,
                )
            }
            InfoRow("مخزن منبع", BuildConfig.SELF_REPO)
            InfoRow("آخرین همگام‌سازی کاتالوگ", AppSorter.formatIsoDate(uiState.catalogGeneratedAt).ifBlank { "نامشخص" })
            InfoRow("معماری پردازنده باکس", uiState.supportedAbis.joinToString("، "))
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (uiState.selfUpdateState is SelfUpdateState.UpdateAvailable) {
                    BazrButton(
                        label = stringResource(R.string.self_update_open_updates),
                        onClick = onOpenUpdates,
                    )
                }
                BazrButton(
                    label = stringResource(R.string.self_update_check_action),
                    onClick = onCheckSelfUpdate,
                    containerColor = BazrColors.SurfaceElevated,
                    contentColor = BazrColors.Teal,
                    enabled = uiState.selfUpdateState !is SelfUpdateState.Checking,
                )
                BazrButton(
                    label = "درباره بازآر و وضعیت کاتالوگ",
                    onClick = onOpenAbout,
                    containerColor = BazrColors.SurfaceElevated,
                    contentColor = BazrColors.Teal,
                )
                BazrButton(
                    label = "مشاهده راهنمای شروع",
                    onClick = onOpenOnboarding,
                    containerColor = BazrColors.SurfaceElevated,
                    contentColor = BazrColors.TextPrimary,
                )
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String, valueColor: Color = BazrColors.TextPrimary) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, color = BazrColors.TextSecondary, fontSize = 13.sp)
        Text(value, color = valueColor, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}
