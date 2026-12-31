package ir.bazr.tv.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.bazr.tv.BuildConfig
import ir.bazr.tv.data.model.CatalogApp
import ir.bazr.tv.ui.components.BazrButton
import ir.bazr.tv.ui.components.BazrConfirmDialog
import ir.bazr.tv.ui.components.EmptyStateCard
import ir.bazr.tv.ui.components.QrCodeImage
import ir.bazr.tv.ui.theme.BazrColors
import ir.bazr.tv.viewmodel.BazrUiState

@Composable
fun AddAppScreen(
    uiState: BazrUiState,
    onInputChange: (String) -> Unit,
    onAddRepo: () -> Unit,
    onRemoveRepo: (String) -> Unit,
    onAppClick: (CatalogApp) -> Unit,
    onOpenOtpVerification: () -> Unit,
    onResetVerifiedPhone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var pendingDeleteRepo by remember { mutableStateOf<String?>(null) }

    pendingDeleteRepo?.let { repoToRemove ->
        BazrConfirmDialog(
            title = "حذف ریپوی شخصی",
            message = "آیا مطمئن هستید که می‌خواهید مخزن $repoToRemove را از لیست شخصی خود حذف کنید؟",
            confirmLabel = "حذف مخزن",
            isDestructive = true,
            onConfirm = { onRemoveRepo(repoToRemove) },
            onDismiss = { pendingDeleteRepo = null },
        )
    }

    Row(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 28.dp, vertical = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        Column(
            modifier = Modifier
                .weight(0.45f)
                .clip(RoundedCornerShape(16.dp))
                .background(BazrColors.Surface)
                .border(1.dp, BazrColors.BorderSubtle, RoundedCornerShape(16.dp))
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "ثبت برنامه در کاتالوگ عمومی",
                color = BazrColors.TextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
            )
            Spacer(modifier = Modifier.height(8.dp))
            if (uiState.otpSession.isVerified) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(BazrColors.Emerald.copy(alpha = 0.16f))
                        .border(1.dp, BazrColors.Emerald.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Verified,
                        contentDescription = null,
                        tint = BazrColors.Emerald,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "شماره تأیید شده: ${uiState.otpSession.maskedPhone}",
                        color = BazrColors.Emerald,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "این QR Code را با گوشی اسکن کنید و لینک گیت‌هاب برنامه را برای همه کاربران بازآر ثبت کنید.",
                    color = BazrColors.TextSecondary,
                    fontSize = 13.sp,
                    lineHeight = 20.sp,
                )
                Spacer(modifier = Modifier.height(14.dp))
                QrCodeImage(content = BuildConfig.SUBMIT_APP_URL, size = 168.dp)
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "github.com/BazRIR/bazr",
                    color = BazrColors.Teal,
                    fontSize = 12.sp,
                )
                Spacer(modifier = Modifier.height(12.dp))
                BazrButton(
                    label = "تغییر شماره تأییدشده",
                    onClick = onResetVerifiedPhone,
                    containerColor = BazrColors.SurfaceElevated,
                    contentColor = BazrColors.TextSecondary,
                )
            } else {
                Spacer(modifier = Modifier.height(12.dp))
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = BazrColors.Emerald,
                    modifier = Modifier.size(44.dp),
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "برای ثبت برنامه در کاتالوگ عمومی، ابتدا شماره موبایل ایران خود را یک‌بار با کد تأیید ۵ رقمی فعال کنید.",
                    color = BazrColors.TextSecondary,
                    fontSize = 13.sp,
                    lineHeight = 21.sp,
                )
                Spacer(modifier = Modifier.height(18.dp))
                BazrButton(
                    label = "تأیید شماره تماس (OTP)",
                    onClick = onOpenOtpVerification,
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "این تأیید فقط یک‌بار روی این دستگاه ذخیره می‌شود.",
                    color = BazrColors.TextSecondary,
                    fontSize = 11.sp,
                )
            }
        }

        Column(modifier = Modifier.weight(0.55f)) {
            Text(
                text = "افزودن فوری ریپوی شخصی",
                color = BazrColors.TextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "هر مخزن گیت‌هاب را برای تست یا استفاده شخصی بدون انتظار برای تأیید اضافه کنید.",
                color = BazrColors.TextSecondary,
                fontSize = 13.sp,
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = uiState.addRepoInput,
                    onValueChange = onInputChange,
                    singleLine = true,
                    placeholder = { Text("yuliskov/SmartTube", color = BazrColors.TextSecondary) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BazrColors.Emerald,
                        unfocusedBorderColor = BazrColors.BorderSubtle,
                        focusedTextColor = BazrColors.TextPrimary,
                        unfocusedTextColor = BazrColors.TextPrimary,
                        cursorColor = BazrColors.Emerald,
                    ),
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(12.dp))
                if (uiState.isAddingRepo) {
                    CircularProgressIndicator(
                        color = BazrColors.Emerald,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(28.dp),
                    )
                } else {
                    BazrButton(label = "افزودن", onClick = onAddRepo)
                }
            }

            if (uiState.addRepoMessage != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = uiState.addRepoMessage,
                    color = if (uiState.addRepoIsError) BazrColors.Danger else BazrColors.Emerald,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                )
            }

            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = "ریپوهای شخصی ثبت‌شده (${uiState.customApps.size})",
                color = BazrColors.TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
            )
            Spacer(modifier = Modifier.height(10.dp))

            if (uiState.customApps.isEmpty()) {
                EmptyStateCard(
                    title = "هنوز ریپوی شخصی ثبت نشده",
                    subtitle = "آدرس هر مخزن گیت‌هاب دارای فایل APK را وارد کنید تا آخرین نسخه آن مستقیماً اضافه شود.",
                    icon = Icons.Rounded.AddCircleOutline,
                )
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(uiState.customApps, key = { it.id }) { app ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(BazrColors.Surface)
                                .border(1.dp, BazrColors.BorderSubtle, RoundedCornerShape(12.dp))
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(app.nameFa, color = BazrColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                Text(app.repo, color = BazrColors.TextSecondary, fontSize = 11.sp)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                BazrButton(label = "مشاهده", onClick = { onAppClick(app) })
                                BazrButton(
                                    label = "حذف",
                                    onClick = { pendingDeleteRepo = app.repo },
                                    containerColor = BazrColors.Danger,
                                    contentColor = BazrColors.TextPrimary,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
