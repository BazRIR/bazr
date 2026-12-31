package ir.bazr.tv.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PhoneNumberValidatorTest {
    @Test
    fun `normalizes Iranian mobile formats and Persian or Arabic digits`() {
        assertEquals("+989123456789", PhoneNumberValidator.normalizeIranMobile("09123456789"))
        assertEquals("+989123456789", PhoneNumberValidator.normalizeIranMobile("۰۹۱۲-۳۴۵-۶۷۸۹"))
        assertEquals("+989123456789", PhoneNumberValidator.normalizeIranMobile("+98 912 345 6789"))
        assertEquals("+989123456789", PhoneNumberValidator.normalizeIranMobile("00989123456789"))
        assertEquals("+989123456789", PhoneNumberValidator.normalizeIranMobile("٠٩١٢٣٤٥٦٧٨٩"))
        assertEquals("+989123456789", PhoneNumberValidator.normalizeIranMobile("9123456789"))
    }

    @Test
    fun `rejects non-Iranian and invalid phone numbers`() {
        assertNull(PhoneNumberValidator.normalizeIranMobile("+14155551234"))
        assertNull(PhoneNumberValidator.normalizeIranMobile("02188776655"))
        assertNull(PhoneNumberValidator.normalizeIranMobile("0912345"))
        assertNull(PhoneNumberValidator.normalizeIranMobile(""))
    }

    @Test
    fun `masks Iranian mobile number`() {
        assertEquals("0912***6789", PhoneNumberValidator.maskIranMobile("+989123456789"))
        assertEquals("0912***6789", PhoneNumberValidator.maskIranMobile("۰۹۱۲۳۴۵۶۷۸۹"))
        assertEquals("***", PhoneNumberValidator.maskIranMobile("invalid"))
    }

    @Test
    fun `validates and normalizes 5-digit OTP codes`() {
        assertEquals("12345", PhoneNumberValidator.normalizeOtp("۱۲۳۴۵۶"))
        assertEquals("09876", PhoneNumberValidator.normalizeOtp("٠٩-٨٧٦"))
        assertTrue(PhoneNumberValidator.isValidOtp("12345"))
        assertTrue(PhoneNumberValidator.isValidOtp("۱۲۳۴۵"))
        assertFalse(PhoneNumberValidator.isValidOtp("1234"))
        assertFalse(PhoneNumberValidator.isValidOtp("123456"))
        assertFalse(PhoneNumberValidator.isValidOtp("12a45"))
    }
}
