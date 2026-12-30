package ir.bazr.tv.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.bazr.tv.BuildConfig
import ir.bazr.tv.ui.components.BazrButton
import ir.bazr.tv.ui.theme.BazrColors
import ir.bazr.tv.viewmodel.BazrUiState

@Composable
fun SettingsScreen(
    uiState: BazrUiState,
    onSaveProxy: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var draftProxy by remember { mutableStateOf(uiState.proxyPrefix) }
    LaunchedEffect(uiState.proxyPrefix) { draftProxy = uiState.proxyPrefix }

    Column(
        modifier = modifier
            .fillMaxSize()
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
                Spacer(modifier = Modifier.width(12.dp))
                BazrButton(label = "ذخیره", onClick = { onSaveProxy(draftProxy) })
            }
            if (uiState.settingsMessage != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(uiState.settingsMessage, color = BazrColors.Teal, fontSize = 12.sp)
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(BazrColors.Surface)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            InfoRow("نسخه بازآر", BuildConfig.VERSION_NAME)
            InfoRow("مخزن منبع", BuildConfig.SELF_REPO)
            InfoRow("معماری پردازنده باکس", uiState.supportedAbis.joinToString("، "))
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, color = BazrColors.TextSecondary, fontSize = 13.sp)
        Text(value, color = BazrColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}
