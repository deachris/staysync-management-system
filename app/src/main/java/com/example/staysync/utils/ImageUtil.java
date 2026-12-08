package com.example.staysync.utils;

import android.content.Context;
import android.net.Uri;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;

public class ImageUtil {

    /** Membuat file kosong di penyimpanan internal untuk diisi kamera (foto). */
    public static File createImageFile(Context context) {
        File dir = new File(context.getFilesDir(), "images");
        if (!dir.exists()) dir.mkdirs();
        return new File(dir, "IMG_" + System.currentTimeMillis() + ".jpg");
    }

    /** Membuat file kosong di penyimpanan internal untuk diisi rekaman video. */
    public static File createVideoFile(Context context) {
        File dir = new File(context.getFilesDir(), "videos");
        if (!dir.exists()) dir.mkdirs();
        return new File(dir, "VID_" + System.currentTimeMillis() + ".mp4");
    }

    /** Menyalin gambar dari galeri ke penyimpanan internal, mengembalikan path-nya. */
    public static String copyUriToInternal(Context context, Uri uri) {
        try {
            File file = createImageFile(context);
            try (InputStream in = context.getContentResolver().openInputStream(uri);
                 FileOutputStream out = new FileOutputStream(file)) {
                byte[] buf = new byte[4096];
                int len;
                while ((len = in.read(buf)) > 0) {
                    out.write(buf, 0, len);
                }
            }
            return file.getAbsolutePath();
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }
}