package warungaju;

import java.io.IOException;
import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;

final class AuthSessionStore {
    private static final String REFRESH_TOKEN_KEY = "refreshToken";
    private static final Preferences PREFERENCES =
        Preferences.userNodeForPackage(AuthSessionStore.class);

    private AuthSessionStore() {
    }

    static String loadRefreshToken() throws IOException {
        try {
            return PREFERENCES.get(REFRESH_TOKEN_KEY, null);
        } catch (SecurityException ex) {
            throw new IOException("Sesi tersimpan tidak dapat dibaca.", ex);
        }
    }

    static void save(AuthSession session) throws IOException {
        if (session == null || session.refreshToken == null
                || session.refreshToken.trim().isEmpty()) {
            throw new IOException("Token pemulihan sesi tidak tersedia.");
        }
        saveRefreshToken(session.refreshToken);
    }

    static void saveRefreshToken(String refreshToken) throws IOException {
        if (refreshToken == null || refreshToken.trim().isEmpty()) {
            throw new IOException("Token pemulihan sesi tidak valid.");
        }
        try {
            PREFERENCES.put(REFRESH_TOKEN_KEY, refreshToken);
            flush();
        } catch (SecurityException ex) {
            throw new IOException("Sesi lokal tidak dapat disimpan.", ex);
        }
    }

    static void clear() throws IOException {
        try {
            PREFERENCES.remove(REFRESH_TOKEN_KEY);
            flush();
        } catch (SecurityException ex) {
            throw new IOException("Sesi lokal tidak dapat dihapus.", ex);
        }
    }

    private static void flush() throws IOException {
        try {
            PREFERENCES.flush();
        } catch (BackingStoreException ex) {
            throw new IOException("Sesi lokal tidak dapat disimpan.", ex);
        }
    }
}
