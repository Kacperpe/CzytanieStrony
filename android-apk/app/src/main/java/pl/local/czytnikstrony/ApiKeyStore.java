package pl.local.czytnikstrony;

import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;

import java.nio.charset.StandardCharsets;
import java.security.KeyStore;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/**
 * Klucz API Gemini zaszyfrowany kluczem z Android Keystore. Zostaje na tym telefonie:
 * kopia zapasowa zawiera tylko szyfrogram, którego inny telefon nie odczyta.
 */
final class ApiKeyStore {

    private static final String ALIAS = "gemini_api_key";
    private static final String PREF = "gemini_key";

    private ApiKeyStore() {}

    private static SharedPreferences prefs(Context ctx) {
        return ctx.getApplicationContext().getSharedPreferences("secrets", Context.MODE_PRIVATE);
    }

    static boolean has(Context ctx) { return !get(ctx).isEmpty(); }

    /** Klucz albo "" (brak lub nie da się odszyfrować). */
    static synchronized String get(Context ctx) {
        String v = prefs(ctx).getString(PREF, "");
        int dot = v.indexOf('.');
        if (dot < 0) return "";
        try {
            Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
            c.init(Cipher.DECRYPT_MODE, secret(),
                new GCMParameterSpec(128, Base64.decode(v.substring(0, dot), Base64.NO_WRAP)));
            return new String(c.doFinal(Base64.decode(v.substring(dot + 1), Base64.NO_WRAP)), StandardCharsets.UTF_8);
        } catch (Exception e) {
            return "";
        }
    }

    /** Zapisuje klucz; false, gdy telefon nie pozwolił go zaszyfrować. */
    static synchronized boolean set(Context ctx, String key) {
        try {
            Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
            c.init(Cipher.ENCRYPT_MODE, secret());
            String v = Base64.encodeToString(c.getIV(), Base64.NO_WRAP) + "."
                + Base64.encodeToString(c.doFinal(key.getBytes(StandardCharsets.UTF_8)), Base64.NO_WRAP);
            prefs(ctx).edit().putString(PREF, v).apply();
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    static synchronized void clear(Context ctx) { prefs(ctx).edit().remove(PREF).apply(); }

    private static SecretKey secret() throws Exception {
        KeyStore ks = KeyStore.getInstance("AndroidKeyStore");
        ks.load(null);
        SecretKey k = (SecretKey) ks.getKey(ALIAS, null);
        if (k != null) return k;
        KeyGenerator g = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore");
        g.init(new KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .build());
        return g.generateKey();
    }
}
