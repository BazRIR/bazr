package ir.bazr.tv.data.remote

import ir.bazr.tv.BuildConfig
import ir.bazr.tv.data.model.OtpErrorResponse
import ir.bazr.tv.data.model.OtpRequestPayload
import ir.bazr.tv.data.model.OtpRequestResponse
import ir.bazr.tv.data.model.OtpVerifyPayload
import ir.bazr.tv.data.model.OtpVerifyResponse
import ir.bazr.tv.domain.ProxyUrlRewriter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

class OtpApiException(
    override val message: String,
    val code: String = "",
    val retryAfterSec: Int? = null,
) : IOException(message)

class OtpApiClient(
    private val baseUrlProvider: () -> String = { BuildConfig.OTP_API_BASE_URL },
) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()

    private fun resolveEndpoint(path: String, proxyPrefix: String): String {
        val base = baseUrlProvider().trim().trimEnd('/')
        if (base.isEmpty()) {
            throw OtpApiException(
                message = "آدرس سرور تأیید پیامکی (OTP_API_BASE_URL) در این نسخه تنظیم نشده است.",
                code = "NOT_CONFIGURED",
            )
        }
        val target = "$base$path"
        return ProxyUrlRewriter.rewrite(target, proxyPrefix)
    }

    suspend fun requestOtp(phoneE164: String, proxyPrefix: String): OtpRequestResponse =
        withContext(Dispatchers.IO) {
            val url = resolveEndpoint("/v1/auth/otp/request", proxyPrefix)
            val bodyString = json.encodeToString(
                OtpRequestPayload.serializer(),
                OtpRequestPayload(phone = phoneE164),
            )
            val request = Request.Builder()
                .url(url)
                .post(bodyString.toRequestBody(jsonMediaType))
                .build()

            client.newCall(request).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val err = runCatching {
                        json.decodeFromString(OtpErrorResponse.serializer(), raw)
                    }.getOrNull()
                    throw OtpApiException(
                        message = err?.message?.ifBlank { null }
                            ?: "ارسال کد تأیید انجام نشد (خطای ${response.code}).",
                        code = err?.error.orEmpty(),
                        retryAfterSec = err?.retryAfterSec,
                    )
                }
                json.decodeFromString(OtpRequestResponse.serializer(), raw)
            }
        }

    suspend fun verifyOtp(
        challengeId: String,
        phoneE164: String,
        code: String,
        proxyPrefix: String,
    ): OtpVerifyResponse = withContext(Dispatchers.IO) {
        val url = resolveEndpoint("/v1/auth/otp/verify", proxyPrefix)
        val bodyString = json.encodeToString(
            OtpVerifyPayload.serializer(),
            OtpVerifyPayload(challengeId = challengeId, phone = phoneE164, code = code),
        )
        val request = Request.Builder()
            .url(url)
            .post(bodyString.toRequestBody(jsonMediaType))
            .build()

        client.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                val err = runCatching {
                    json.decodeFromString(OtpErrorResponse.serializer(), raw)
                }.getOrNull()
                throw OtpApiException(
                    message = err?.message?.ifBlank { null }
                        ?: "بررسی کد تأیید انجام نشد (خطای ${response.code}).",
                    code = err?.error.orEmpty(),
                    retryAfterSec = err?.retryAfterSec,
                )
            }
            json.decodeFromString(OtpVerifyResponse.serializer(), raw)
        }
    }
}
