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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.bazr.tv.BuildConfig
import ir.bazr.tv.data.model.CatalogApp
import ir.bazr.tv.ui.components.BazrButton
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
    modifier: Modifier = Modifier,
) {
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
            Text(
                text = "این QR Code را با گوشی اسکن کنید و لینک گیت‌هاب برنامه را برای همه کاربران بازآر ثبت کنید.",
                color = BazrColors.TextSecondary,
                fontSize = 13.sp,
            )
            Spacer(modifier = Modifier.height(16.dp))
            QrCodeImage(content = BuildConfig.SUBMIT_APP_URL, size = 180.dp)
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "github.com/BazRIR/bazr",
                color = BazrColors.Teal,
                fontSize = 12.sp,
            )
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
                BazrButton(label = "افزودن", onClick = onAddRepo)
            }

            if (uiState.addRepoMessage != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = uiState.addRepoMessage,
                    color = BazrColors.Teal,
                    fontSize = 12.sp,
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
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(uiState.customApps, key = { it.id }) { app ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(BazrColors.Surface)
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
                                onClick = { onRemoveRepo(app.repo) },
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
