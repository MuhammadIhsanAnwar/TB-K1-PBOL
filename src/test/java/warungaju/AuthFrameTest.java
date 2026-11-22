package warungaju;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import org.junit.jupiter.api.Test;

class AuthFrameTest {
    @Test
    void passwordStrengthMatchesTheRegistrationRequirements() {
        assertEquals(0, AuthFrame.passwordCriteriaScore(new char[0]));
        assertEquals(1, AuthFrame.passwordCriteriaScore("abc".toCharArray()));
        assertEquals(2, AuthFrame.passwordCriteriaScore("abc123".toCharArray()));
        assertEquals(4, AuthFrame.passwordCriteriaScore("Abcdefg1".toCharArray()));
        assertEquals(5, AuthFrame.passwordCriteriaScore("Abcdefg1!".toCharArray()));
        assertEquals("Sangat lemah", AuthFrame.passwordStrengthLevel(1));
        assertEquals("Lemah", AuthFrame.passwordStrengthLevel(2));
        assertEquals("Kuat", AuthFrame.passwordStrengthLevel(4));
        assertEquals("Sangat kuat", AuthFrame.passwordStrengthLevel(5));
    }

    @Test
    void passwordMatchIndicatorRequiresNonEmptyMatchingConfirmation() {
        assertFalse(AuthFrame.passwordsMatch("StrongPassword123!".toCharArray(), new char[0]));
        assertFalse(AuthFrame.passwordsMatch("StrongPassword123!".toCharArray(),
            "StrongPassword123?".toCharArray()));
        assertTrue(AuthFrame.passwordsMatch("StrongPassword123!".toCharArray(),
            "StrongPassword123!".toCharArray()));
    }

    @Test
    void emailFormatIndicatorUsesRegistrationEmailRules() {
        assertTrue(AuthFrame.isValidEmail("pemilik+usaha@example.co.id"));
        assertFalse(AuthFrame.isValidEmail("pemilik.example.com"));
        assertFalse(AuthFrame.isValidEmail("pemilik@localhost"));
        assertFalse(AuthFrame.isValidEmail("pemilik..usaha@example.com"));
    }

    @Test
    void userFacingAuthErrorsDoNotExposeSupabaseDetails() {
        String message = AuthFrame.userFacingErrorMessage(
            new IOException("Supabase mengembalikan HTTP 400: [invalid_credentials] "
                + "Invalid login credentials"));

        assertEquals("Email atau kata sandi tidak sesuai.", message);
        assertFalse(message.contains("Supabase"));
        assertFalse(message.contains("HTTP"));
    }

    @Test
    void registrationEmailDeliveryErrorsAreNotReportedAsInternetProblems() {
        String message = AuthFrame.userFacingErrorMessage(new IOException(
            "Supabase mengembalikan HTTP 500: [unexpected_failure] "
                + "Error sending confirmation email"));

        assertTrue(message.contains("email verifikasi"));
        assertFalse(message.contains("internet"));
        assertFalse(message.contains("Supabase"));
    }

    @Test
    void serverErrorsAreNotReportedAsInternetProblems() {
        String message = AuthFrame.userFacingErrorMessage(new IOException(
            "Supabase mengembalikan HTTP 500: [unexpected_failure] Database error saving new user"));

        assertTrue(message.contains("Layanan pendaftaran"));
        assertFalse(message.contains("internet"));
        assertFalse(message.contains("Supabase"));
    }

    @Test
    void authHttpStatusesMapToSpecificUserMessages() {
        assertTrue(AuthFrame.userFacingErrorMessage(
            new SupabaseClient.SupabaseApiException(403, "access_denied", "Forbidden"))
                .contains("Permintaan ditolak"));
        assertTrue(AuthFrame.userFacingErrorMessage(
            new SupabaseClient.SupabaseApiException(422, "weak_password", "Password too weak"))
                .contains("belum memenuhi syarat"));
        assertTrue(AuthFrame.userFacingErrorMessage(
            new SupabaseClient.SupabaseApiException(502, "email_delivery_failed", "Bad Gateway"))
                .contains("pengiriman email"));
        assertTrue(AuthFrame.userFacingErrorMessage(
            new SupabaseClient.SupabaseApiException(429, "rate_limit", "Too many requests"))
                .contains("Terlalu banyak percobaan"));
        assertTrue(AuthFrame.userFacingErrorMessage(
            new SupabaseClient.SupabaseApiException(400, "otp_expired", "OTP expired"))
                .contains("Kode tidak valid atau sudah kedaluwarsa"));
    }

    @Test
    void resetCodeButtonShowsItsCooldown() {
        assertEquals("Kirim Kode Reset (60 detik)", AuthFrame.resetCodeButtonText(60));
        assertEquals("Kirim Kode Reset (1 detik)", AuthFrame.resetCodeButtonText(1));
        assertEquals("Kirim Kode Reset", AuthFrame.resetCodeButtonText(0));
    }
}
