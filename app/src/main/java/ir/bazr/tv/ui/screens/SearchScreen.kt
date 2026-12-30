package ir.bazr.tv.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.bazr.tv.data.model.CatalogApp
import ir.bazr.tv.data.model.InstalledAppStatus
import ir.bazr.tv.domain.AppSorter
import ir.bazr.tv.ui.components.AppCard
import ir.bazr.tv.ui.theme.BazrColors
import ir.bazr.tv.viewmodel.BazrUiState

@Composable
fun SearchScreen(
    uiState: BazrUiState,
    onQueryChange: (String) -> Unit,
    onAppClick: (CatalogApp) -> Unit,
    modifier: Modifier = Modifier,
) {
    val q = uiState.searchQuery.trim().lowercase()
    val results = AppSorter.sortByStars(
        if (q.isEmpty()) {
            uiState.allApps
        } else {
            uiState.allApps.filter { app ->
                app.nameFa.lowercase().contains(q) ||
                    app.nameEn.lowercase().contains(q) ||
                    app.repo.lowercase().contains(q) ||
                    app.descriptionFa.lowercase().contains(q) ||
                    app.tags.any { it.lowercase().contains(q) }
            }
        }
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 28.dp, vertical = 24.dp),
    ) {
        Text(
            text = "جستجو در بازآر",
            color = BazrColors.TextPrimary,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
        )
        Spacer(modifier = Modifier.height(12.dp))
        OutlinedTextField(
            value = uiState.searchQuery,
            onValueChange = onQueryChange,
            singleLine = true,
            placeholder = { Text("نام فارسی، انگلیسی یا مخزن گیت‌هاب را بنویسید…", color = BazrColors.TextSecondary) },
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = BazrColors.Emerald,
                unfocusedBorderColor = BazrColors.BorderSubtle,
                focusedTextColor = BazrColors.TextPrimary,
                unfocusedTextColor = BazrColors.TextPrimary,
                cursorColor = BazrColors.Emerald,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(20.dp))

        if (results.isEmpty()) {
            Text(
                text = "برنامه‌ای با این عبارت پیدا نشد.",
                color = BazrColors.TextSecondary,
                fontSize = 14.sp,
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 220.dp),
                contentPadding = PaddingValues(vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                items(results, key = { it.id }) { app ->
                    AppCard(
                        app = app,
                        installedStatus = uiState.installedStatuses[app.id] ?: InstalledAppStatus(),
                        onClick = { onAppClick(app) },
                    )
                }
            }
        }
    }
}
