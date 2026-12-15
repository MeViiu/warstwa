package pl.warstwa.app.data.session;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import pl.warstwa.app.common.Event;

public final class SessionManager {

    private static final String PREFS_NAME = "warstwa_session";
    private static final String KEY_TOKEN = "token_enc";
    private static final String KEY_USERNAME = "username";
    private static final String KEY_FULL_NAME = "full_name";
    private static final String KEY_ROLE = "role";

    private static volatile SessionManager instance;

    private final SharedPreferences prefs;
    private final TokenCipher cipher;
    private final MutableLiveData<Event<Boolean>> sessionExpired = new MutableLiveData<>();

    private SessionManager(Context context) {
        this.prefs = context.getApplicationContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        this.cipher = new TokenCipher();
    }

    public static SessionManager getInstance(Context context) {
        if (instance == null) {
            synchronized (SessionManager.class) {
                if (instance == null) {
                    instance = new SessionManager(context);
                }
            }
        }
        return instance;
    }

    public synchronized void saveSession(String token, String username, String fullName, StaffRole role) {
        String encryptedToken = cipher.encrypt(token);
        prefs.edit()
                .putString(KEY_TOKEN, encryptedToken)
                .putString(KEY_USERNAME, username)
                .putString(KEY_FULL_NAME, fullName)
                .putString(KEY_ROLE, role != null ? role.name() : StaffRole.SALES.name())
                .apply();
    }

    public synchronized String token() {
        String encrypted = prefs.getString(KEY_TOKEN, null);
        String plain = cipher.decrypt(encrypted);
        if (encrypted != null && plain == null) {
            clear();
        }
        return plain;
    }

    public synchronized boolean isLoggedIn() {
        String token = token();
        return token != null && !token.isBlank();
    }

    public synchronized String username() {
        return prefs.getString(KEY_USERNAME, "");
    }

    public synchronized String fullName() {
        return prefs.getString(KEY_FULL_NAME, "");
    }

    public synchronized StaffRole role() {
        return StaffRole.fromName(prefs.getString(KEY_ROLE, StaffRole.SALES.name()));
    }

    public LiveData<Event<Boolean>> sessionExpired() {
        return sessionExpired;
    }

    public synchronized void notifyExpired() {
        clear();
        sessionExpired.postValue(new Event<>(true));
    }

    public synchronized void clear() {
        prefs.edit().clear().apply();
    }
}