package ir.bazr.tv.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import ir.bazr.tv.data.model.OtpStep
import ir.bazr.tv.data.model.OtpUiState
import ir.bazr.tv.domain.PhoneNumberValidator
import ir.bazr.tv.ui.theme.BazrColors

@Composable
fun OtpVerificationDialog(
    state: OtpUiState,
    onPhoneInputChange: (String) -> Unit,
    onOtpInputChange: (String) -> Unit,
    onRequestOtp: () -> Unit,
    onVerifyOtp: () -> Unit,
    onChangePhone: () -> Unit,
    onDismiss: () -> Unit,
) {
    val primaryFocus = remember { FocusRequester() }

    LaunchedEffect(state.step) {
        runCatching { primaryFocus.requestFocus() }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Column(
                modifier = Modifier
                    .widthIn(min = 440.dp, max = 560.dp)
                    .padding(24.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(BazrColors.Surface)
                    .border(1.5.dp, BazrColors.Emerald.copy(alpha = 0.55f), RoundedCornerShape(20.dp))
                    .padding(26.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(BazrColors.Emerald.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (state.step == OtpStep.PHONE_ENTRY) {
                                Icons.Rounded.Lock
                            } else {
                                Icons.Rounded.Sms
                            },
                            contentDescription = null,
                            tint = BazrColors.Emerald,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Column {
                        Text(
                            text = if (state.step == OtpStep.PHONE_ENTRY) {
                                "تأیید شماره تماس"
                            } else {
                                "وارد کردن کد تأیید (۵ رقمی)"
                            },
                            color = BazrColors.TextPrimary,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.ExtraBold,
                        )
                        Text(
                            text = if (state.step == OtpStep.PHONE_ENTRY) {
                                "فقط برای ثبت برنامه در کاتالوگ عمومی — یک‌بار برای همیشه"
                            } else {
                                "کد ارسال‌شده به شماره ${state.maskedPhone} را وارد کنید."
                            },
                            color = BazrColors.TextSecondary,
                            fontSize = 12.sp,
                        )
                    }
                }

                if (state.step == OtpStep.PHONE_ENTRY) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        OutlinedTextField(
                            value = state.phoneInput,
                            onValueChange = onPhoneInputChange,
                            singleLine = true,
                            enabled = !state.isSubmitting,
                            placeholder = {
                                Text("09123456789", color = BazrColors.TextSecondary)
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = BazrColors.Emerald,
                                unfocusedBorderColor = BazrColors.BorderSubtle,
                                focusedTextColor = BazrColors.TextPrimary,
                                unfocusedTextColor = BazrColors.TextPrimary,
                                cursorColor = BazrColors.Emerald,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(primaryFocus),
                        )
                    }
                } else {
                    OtpCodeBoxes(code = state.otpInput, length = PhoneNumberValidator.OTP_LENGTH)

                    // Compact TV D-Pad numeric keypad for remotes without number keys
                    TvNumericKeypad(
                        enabled = !state.isSubmitting,
                        onDigit = { digit ->
                            if (state.otpInput.length < PhoneNumberValidator.OTP_LENGTH) {
                                onOtpInputChange(state.otpInput + digit)
                            }
                        },
                        onBackspace = {
                            if (state.otpInput.isNotEmpty()) {
                                onOtpInputChange(state.otpInput.dropLast(1))
                            }
                        },
                        onClear = { onOtpInputChange("") },
                    )
                }

                if (state.errorMessage != null) {
                    Text(
                        text = state.errorMessage,
                        color = BazrColors.Danger,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }

                if (state.infoMessage != null && state.errorMessage == null) {
                    Text(
                        text = state.infoMessage,
                        color = BazrColors.Teal,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (state.isSubmitting) {
                        CircularProgressIndicator(
                            color = BazrColors.Emerald,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(28.dp),
                        )
                    } else if (state.step == OtpStep.PHONE_ENTRY) {
                        BazrButton(
                            label = "دریافت کد تأیید",
                            onClick = onRequestOtp,
                        )
                    } else {
                        BazrButton(
                            label = "تأیید و ادامه",
                            onClick = onVerifyOtp,
                            modifier = Modifier.focusRequester(primaryFocus),
                        )
                        if (state.resendCountdownSec > 0) {
                            Text(
                                text = "ارسال مجدد (${state.resendCountdownSec} ثانیه)",
                                color = BazrColors.TextSecondary,
                                fontSize = 12.sp,
                            )
                        } else {
                            BazrButton(
                                label = "ارسال مجدد",
                                onClick = onRequestOtp,
                                containerColor = BazrColors.SurfaceElevated,
                                contentColor = BazrColors.TextPrimary,
                            )
                        }
                        BazrButton(
                            label = "تغییر شماره",
                            onClick = onChangePhone,
                            containerColor = BazrColors.SurfaceElevated,
                            contentColor = BazrColors.TextPrimary,
                        )
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    BazrButton(
                        label = "انصراف",
                        onClick = onDismiss,
                        containerColor = Color.Transparent,
                        contentColor = BazrColors.TextSecondary,
                    )
                }
            }
        }
    }
}

@Composable
private fun OtpCodeBoxes(code: String, length: Int) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
        ) {
            repeat(length) { index ->
                val ch = code.getOrNull(index)?.toString().orEmpty()
                val isCurrent = index == code.length
                Box(
                    modifier = Modifier
                        .size(width = 56.dp, height = 60.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(BazrColors.SurfaceElevated)
                        .border(
                            width = if (isCurrent) 2.dp else 1.dp,
                            color = if (ch.isNotEmpty() || isCurrent) BazrColors.Emerald else BazrColors.BorderSubtle,
                            shape = RoundedCornerShape(12.dp),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = ch.ifEmpty { "•" },
                        color = if (ch.isNotEmpty()) BazrColors.TextPrimary else BazrColors.TextSecondary.copy(alpha = 0.45f),
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

@Composable
private fun TvNumericKeypad(
    enabled: Boolean,
    onDigit: (String) -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit,
) {
    val rows = listOf(
        listOf("1", "2", "3", "4", "5"),
        listOf("6", "7", "8", "9", "0"),
    )
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            rows.forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { digit ->
                        BazrButton(
                            label = digit,
                            onClick = { if (enabled) onDigit(digit) },
                            containerColor = BazrColors.SurfaceElevated,
                            contentColor = BazrColors.TextPrimary,
                            modifier = Modifier.width(64.dp),
                        )
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BazrButton(
                    label = "پاک کردن",
                    onClick = { if (enabled) onClear() },
                    containerColor = BazrColors.SurfaceElevated,
                    contentColor = BazrColors.TextSecondary,
                )
                BazrButton(
                    label = "حذف رقم",
                    onClick = { if (enabled) onBackspace() },
                    containerColor = BazrColors.SurfaceElevated,
                    contentColor = BazrColors.TextPrimary,
                )
            }
        }
    }
}
