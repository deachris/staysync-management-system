package com.example.staysync.utils;

import android.content.Context;
import android.content.SharedPreferences;

public class SessionManager {

    private final SharedPreferences prefs;

    public SessionManager(Context context) {
        prefs = context.getSharedPreferences(
                "staysync_session",
                Context.MODE_PRIVATE
        );
    }

    // Menyimpan sesi login dari server
    public void saveLogin(
            int userId,
            String role,
            String token,
            String name,
            String email
    ) {
        prefs.edit()
                .putInt("user_id", userId)
                .putString("role", role)
                .putString("token", token)
                .putString("name", name)
                .putString("email", email)
                .apply();
    }

    // Memastikan token tersedia
    public boolean isLoggedIn() {
        String token = prefs.getString("token", "");
        return token != null && !token.isEmpty();
    }

    public int getUserId() {
        return prefs.getInt("user_id", -1);
    }

    public String getRole() {
        return prefs.getString("role", "");
    }

    public String getToken() {
        return prefs.getString("token", "");
    }

    public String getName() {
        return prefs.getString("name", "");
    }

    public String getEmail() {
        return prefs.getString("email", "");
    }

    public void logout() {
        prefs.edit().clear().apply();
    }
}
