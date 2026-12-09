
package com.example.staysync.utils;

import android.graphics.Bitmap;
import android.graphics.Color;

import com.example.staysync.model.Booking;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.MultiFormatWriter;
import com.google.zxing.common.BitMatrix;

public final class QrUtil {
    private QrUtil() {}

    public static String payload(Booking booking) {
        return "STAYSYNC|" + Booking.code(booking) + "|" + booking.id;
    }

    public static Bitmap generate(String content, int size) throws Exception {
        BitMatrix matrix = new MultiFormatWriter().encode(
                content, BarcodeFormat.QR_CODE, size, size);

        Bitmap bitmap = Bitmap.createBitmap(
                size, size, Bitmap.Config.ARGB_8888);

        for (int x = 0; x < size; x++) {
            for (int y = 0; y < size; y++) {
                bitmap.setPixel(
                        x, y,
                        matrix.get(x, y) ? Color.BLACK : Color.WHITE
                );
            }
        }

        return bitmap;
    }
}
