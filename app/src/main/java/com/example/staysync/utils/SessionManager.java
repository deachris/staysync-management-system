package com.example.staysync.utils;

import android.content.Context;
import android.content.SharedPreferences;

public class SessionManager {
    private final SharedPreferences prefs;

    public SessionManager(Context context) {
        prefs = context.getSharedPreferences("staysync_session", Context.MODE_PRIVATE);
    }

    public void saveLogin(int userId, String role) {
        prefs.edit().putInt("user_id", userId).putString("role", role).apply();
    }

    public boolean isLoggedIn() { return prefs.getInt("user_id", -1) != -1; }
    public int getUserId() { return prefs.getInt("user_id", -1); }
    public String getRole() { return prefs.getString("role", ""); }
    public void logout() { prefs.edit().clear().apply(); }
}