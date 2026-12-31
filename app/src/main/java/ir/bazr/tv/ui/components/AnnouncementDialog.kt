package ir.bazr.tv.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.PriorityHigh
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import ir.bazr.tv.R
import ir.bazr.tv.data.model.CatalogAnnouncement
import ir.bazr.tv.ui.theme.BazrColors

private data class AnnouncementStyle(
    val labelRes: Int,
    val accent: Color,
    val icon: ImageVector,
)

private fun styleForType(type: String): AnnouncementStyle = when (type.lowercase()) {
    "update" -> AnnouncementStyle(
        labelRes = R.string.announcement_badge_update,
        accent = BazrColors.Emerald,
        icon = Icons.Rounded.NewReleases,
    )
    "warning" -> AnnouncementStyle(
        labelRes = R.string.announcement_badge_warning,
        accent = BazrColors.Warning,
        icon = Icons.Rounded.Warning,
    )
    "important" -> AnnouncementStyle(
        labelRes = R.string.announcement_badge_important,
        accent = BazrColors.Danger,
        icon = Icons.Rounded.PriorityHigh,
    )
    else -> AnnouncementStyle(
        labelRes = R.string.announcement_badge_info,
        accent = BazrColors.Teal,
        icon = Icons.Rounded.Campaign,
    )
}

@Composable
fun AnnouncementDialog(
    announcement: CatalogAnnouncement,
    onDismiss: () -> Unit,
) {
    val style = remember(announcement.type) { styleForType(announcement.type) }
    val dismissFocusRequester = remember { FocusRequester() }
    val qrUrl = announcement.actionUrl?.trim()?.takeIf { it.startsWith("https://") }

    LaunchedEffect(announcement.id) {
        runCatching { dismissFocusRequester.requestFocus() }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Column(
                modifier = Modifier
                    .widthIn(min = 420.dp, max = if (qrUrl != null) 700.dp else 560.dp)
                    .padding(24.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(BazrColors.Surface)
                    .border(1.5.dp, style.accent.copy(alpha = 0.55f), RoundedCornerShape(20.dp))
                    .padding(26.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(style.accent.copy(alpha = 0.16f))
                            .border(1.dp, style.accent.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = style.icon,
                            contentDescription = null,
                            tint = style.accent,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = stringResource(style.labelRes),
                            color = style.accent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }

                    val dateText = announcement.createdAt?.trim().orEmpty()
                    if (dateText.isNotEmpty()) {
                        Text(
                            text = dateText,
                            color = BazrColors.TextSecondary,
                            fontSize = 12.sp,
                        )
                    }
                }

                Text(
                    text = announcement.title,
                    color = BazrColors.TextPrimary,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.ExtraBold,
                    lineHeight = 30.sp,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(max = 260.dp)
                            .verticalScroll(rememberScrollState()),
                    ) {
                        Text(
                            text = announcement.message,
                            color = BazrColors.TextSecondary,
                            fontSize = 14.sp,
                            lineHeight = 24.sp,
                        )
                    }

                    if (qrUrl != null) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            QrCodeImage(content = qrUrl, size = 128.dp)
                            Text(
                                text = announcement.actionLabel?.takeIf { it.isNotBlank() }
                                    ?: stringResource(R.string.announcement_qr_caption),
                                color = BazrColors.TextSecondary,
                                fontSize = 11.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.widthIn(max = 152.dp),
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Spacer(modifier = Modifier.weight(1f))
                    BazrButton(
                        label = stringResource(R.string.announcement_dismiss),
                        onClick = onDismiss,
                        containerColor = if (announcement.type.equals("important", ignoreCase = true)) {
                            BazrColors.Danger
                        } else {
                            BazrColors.Emerald
                        },
                        contentColor = if (announcement.type.equals("important", ignoreCase = true)) {
                            Color.White
                        } else {
                            BazrColors.OnAccent
                        },
                        modifier = Modifier.focusRequester(dismissFocusRequester),
                    )
                }
            }
        }
    }
}
