package com.example.staysync.utils;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;

import java.util.Calendar;

public class TimeBackground {

    public static GradientDrawable forNow(Context context) {

        Calendar calendar = Calendar.getInstance();
        int hour = calendar.get(Calendar.HOUR_OF_DAY);

        int[] colors;

        if (hour >= 5 && hour < 11) {

            // PAGI
            colors = new int[]{
                    Color.parseColor("#FFF4E5"),
                    Color.parseColor("#E6F0FF"),
                    Color.parseColor("#D9F3F1")
            };

        } else if (hour >= 11 && hour < 15) {

            // SIANG
            colors = new int[]{
                    Color.parseColor("#EAF2FF"),
                    Color.parseColor("#DDE8FF"),
                    Color.parseColor("#D3F1F0")
            };

        } else if (hour >= 15 && hour < 18) {

            // SORE
            colors = new int[]{
                    Color.parseColor("#FFEFE5"),
                    Color.parseColor("#EADFF8"),
                    Color.parseColor("#DCE8FF")
            };

        } else {

            // MALAM
            colors = new int[]{
                    Color.parseColor("#E3E8FA"),
                    Color.parseColor("#D8DEF5"),
                    Color.parseColor("#D0E4F2")
            };
        }

        return new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                colors
        );
    }
}