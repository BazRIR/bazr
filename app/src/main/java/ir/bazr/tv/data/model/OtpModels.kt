package ir.bazr.tv.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class OtpRequestPayload(
    val phone: String,
    val purpose: String = "catalog_submit",
)

@Serializable
data class OtpRequestResponse(
    @SerialName("challenge_id") val challengeId: String,
    @SerialName("expires_in_sec") val expiresInSec: Int = 120,
    @SerialName("resend_after_sec") val resendAfterSec: Int = 60,
    @SerialName("otp_length") val otpLength: Int = 5,
    @SerialName("masked_phone") val maskedPhone: String = "",
)

@Serializable
data class OtpVerifyPayload(
    @SerialName("challenge_id") val challengeId: String,
    val phone: String,
    val code: String,
)

@Serializable
data class OtpVerifyResponse(
    val verified: Boolean = false,
    @SerialName("session_token") val sessionToken: String = "",
    @SerialName("expires_in_sec") val expiresInSec: Int? = null,
    @SerialName("masked_phone") val maskedPhone: String = "",
)

@Serializable
data class OtpErrorResponse(
    val error: String = "",
    val message: String = "",
    @SerialName("retry_after_sec") val retryAfterSec: Int? = null,
    @SerialName("attempts_remaining") val attemptsRemaining: Int? = null,
)

enum class OtpStep {
    PHONE_ENTRY,
    OTP_ENTRY,
}

data class OtpSession(
    val isVerified: Boolean = false,
    val maskedPhone: String = "",
    val sessionToken: String = "",
    val verifiedAtEpochMs: Long = 0L,
)

data class OtpUiState(
    val isDialogVisible: Boolean = false,
    val step: OtpStep = OtpStep.PHONE_ENTRY,
    val phoneInput: String = "",
    val normalizedPhone: String = "",
    val maskedPhone: String = "",
    val otpInput: String = "",
    val challengeId: String = "",
    val resendCountdownSec: Int = 0,
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null,
    val infoMessage: String? = null,
)
