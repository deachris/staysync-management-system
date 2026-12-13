
package com.example.staysync.utils;

import android.graphics.Bitmap;
import android.graphics.Color;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.MultiFormatWriter;
import com.google.zxing.common.BitMatrix;

public final class QrUtil {

    private QrUtil() {
    }

    // QR sekarang berisi token dari server.
    public static String payload(String serverToken) {
        return serverToken;
    }

    public static Bitmap generate(String content, int size)
            throws Exception {

        BitMatrix matrix = new MultiFormatWriter().encode(
                content,
                BarcodeFormat.QR_CODE,
                size,
                size
        );

        Bitmap bitmap = Bitmap.createBitmap(
                size,
                size,
                Bitmap.Config.ARGB_8888
        );

        for (int x = 0; x < size; x++) {
            for (int y = 0; y < size; y++) {

                bitmap.setPixel(
                        x,
                        y,
                        matrix.get(x, y)
                                ? Color.BLACK
                                : Color.WHITE
                );
            }
        }

        return bitmap;
    }
}
