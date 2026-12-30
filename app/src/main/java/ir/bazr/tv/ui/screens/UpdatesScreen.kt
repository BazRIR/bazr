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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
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
import ir.bazr.tv.ui.components.StatusBanner
import ir.bazr.tv.ui.theme.BazrColors
import ir.bazr.tv.viewmodel.BazrUiState

@Composable
fun UpdatesScreen(
    uiState: BazrUiState,
    onUpdateApp: (CatalogApp) -> Unit,
    onSelfUpdate: () -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val updates = uiState.updatesList

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 28.dp, vertical = 24.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "به‌روزرسانی‌ها",
                color = BazrColors.TextPrimary,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
            )
            BazrButton(label = "بررسی مجدد", onClick = onRefresh)
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (uiState.selfUpdateRelease != null) {
            StatusBanner(
                message = "نسخه جدید بازآر (${uiState.selfUpdateRelease.version}) آماده است — نسخه فعلی: ${BuildConfig.VERSION_NAME}",
                accent = BazrColors.Emerald,
                actionLabel = "به‌روزرسانی بازآر",
                onAction = onSelfUpdate,
            )
            Spacer(modifier = Modifier.height(16.dp))
        }

        if (updates.isEmpty() && uiState.selfUpdateRelease == null) {
            Text(
                text = "همه برنامه‌های شما به‌روز هستند.",
                color = BazrColors.TextSecondary,
                fontSize = 15.sp,
            )
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(updates, key = { it.id }) { app ->
                    val installed = uiState.installedStatuses[app.id]?.installedVersion ?: "؟"
                    val latest = app.latestRelease?.version ?: "؟"
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(BazrColors.Surface)
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(app.nameFa, color = BazrColors.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            Text(
                                text = "نسخه نصب‌شده: $installed  ←  نسخه جدید: $latest",
                                color = BazrColors.Teal,
                                fontSize = 12.sp,
                            )
                        }
                        BazrButton(label = "به‌روزرسانی", onClick = { onUpdateApp(app) })
                    }
                }
            }
        }
    }
}
