package com.example.staysync.utils;

import android.content.Context;

/**
 * Pembaca API key AI yang di-inject lewat manifest placeholder
 * (sama mekanismenya dengan MAPS_API_KEY di local.properties).
 */
public final class BuildConfigHolder {

    private BuildConfigHolder() {
    }

    public static String aiApiKey(Context context) {
        try {
            android.content.pm.ApplicationInfo info = context.getPackageManager()
                    .getApplicationInfo(context.getPackageName(),
                            android.content.pm.PackageManager.GET_META_DATA);
            Object value = info.metaData != null ? info.metaData.get("com.example.staysync.AI_API_KEY") : null;
            return value == null ? "" : value.toString();
        } catch (Exception e) {
            return "";
        }
    }
}
