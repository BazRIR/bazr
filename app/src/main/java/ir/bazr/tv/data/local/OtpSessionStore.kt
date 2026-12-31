package ir.bazr.tv.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import ir.bazr.tv.data.model.OtpSession
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.otpSessionDataStore by preferencesDataStore(name = "bazr_otp_session")

/**
 * Permanently persists the verified phone session on this device
 * until the user explicitly chooses to change/reset their phone number.
 */
class OtpSessionStore(private val context: Context) {
    private val sessionTokenKey = stringPreferencesKey("session_token")
    private val maskedPhoneKey = stringPreferencesKey("masked_phone")
    private val verifiedAtKey = longPreferencesKey("verified_at_epoch_ms")

    val session: Flow<OtpSession> = context.otpSessionDataStore.data.map { prefs ->
        val token = prefs[sessionTokenKey].orEmpty()
        val masked = prefs[maskedPhoneKey].orEmpty()
        val verifiedAt = prefs[verifiedAtKey] ?: 0L
        OtpSession(
            isVerified = token.isNotBlank() && masked.isNotBlank(),
            maskedPhone = masked,
            sessionToken = token,
            verifiedAtEpochMs = verifiedAt,
        )
    }

    suspend fun saveVerifiedSession(sessionToken: String, maskedPhone: String) {
        context.otpSessionDataStore.edit { prefs ->
            prefs[sessionTokenKey] = sessionToken.trim()
            prefs[maskedPhoneKey] = maskedPhone.trim()
            prefs[verifiedAtKey] = System.currentTimeMillis()
        }
    }

    suspend fun clearSession() {
        context.otpSessionDataStore.edit { prefs ->
            prefs.remove(sessionTokenKey)
            prefs.remove(maskedPhoneKey)
            prefs.remove(verifiedAtKey)
        }
    }
}
