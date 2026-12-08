package com.example.staysync.utils;

import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;
import java.util.concurrent.TimeUnit;

public class DateUtil {

    /** Tanggal dari DatePicker berupa milidetik UTC, jadi diformat dengan zona UTC. */
    public static String format(long utcMillis) {
        SimpleDateFormat f = new SimpleDateFormat("dd MMM yyyy", new Locale("id", "ID"));
        f.setTimeZone(TimeZone.getTimeZone("UTC"));
        return f.format(new Date(utcMillis));
    }

    public static int nights(long checkIn, long checkOut) {
        return (int) TimeUnit.MILLISECONDS.toDays(checkOut - checkIn);
    }

    public static String rupiah(double value) {
        return "Rp " + NumberFormat.getInstance(new Locale("id", "ID")).format(value);
    }
}