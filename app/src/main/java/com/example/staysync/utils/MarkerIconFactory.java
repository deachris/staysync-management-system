package com.example.staysync.utils;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;

import com.google.android.gms.maps.model.BitmapDescriptor;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;

import java.util.Locale;

/** Membuat ikon marker penginapan: label berwarna + ikon rumah + harga. */
public class MarkerIconFactory {

    public static int colorForType(String type) {
        if (type == null) return 0xFF1565C0;
        switch (type) {
            case "Kos":        return 0xFF1565C0; // biru
            case "Homestay":   return 0xFF2E7D32; // hijau
            case "Villa":      return 0xFF6A1B9A; // ungu
            case "Guesthouse": return 0xFFEF6C00; // oranye
            case "Hotel":      return 0xFFC62828; // merah
            default:           return 0xFF1565C0;
        }
    }

    /** 150000 -> "150rb", 1500000 -> "1,5jt" */
    public static String shortPrice(double price) {
        if (price >= 1_000_000) {
            double jt = price / 1_000_000;
            String s = (jt == Math.floor(jt))
                    ? String.valueOf((long) jt)
                    : String.format(new Locale("id", "ID"), "%.1f", jt);
            return s + "jt";
        }
        return ((long) (price / 1000)) + "rb";
    }

    public static BitmapDescriptor create(Context ctx, String type, double price) {
        float d = ctx.getResources().getDisplayMetrics().density;
        String label = shortPrice(price);
        int color = colorForType(type);

        Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        textPaint.setColor(Color.WHITE);
        textPaint.setTextSize(13 * d);
        textPaint.setTypeface(Typeface.DEFAULT_BOLD);
        float textW = textPaint.measureText(label);

        float stroke = 2 * d;
        float iconW = 16 * d;
        float padH = 10 * d;
        float gap = 5 * d;
        float pillW = padH + iconW + gap + textW + padH;
        float pillH = 30 * d;
        float pointer = 7 * d;

        int w = (int) Math.ceil(pillW + stroke * 2);
        int h = (int) Math.ceil(pillH + pointer + stroke * 2);
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);

        Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        fill.setColor(color);
        Paint border = new Paint(Paint.ANTI_ALIAS_FLAG);
        border.setColor(Color.WHITE);
        border.setStyle(Paint.Style.STROKE);
        border.setStrokeWidth(stroke);

        // Badan label
        RectF pill = new RectF(stroke, stroke, stroke + pillW, stroke + pillH);
        c.drawRoundRect(pill, pillH / 2, pillH / 2, fill);
        c.drawRoundRect(pill, pillH / 2, pillH / 2, border);

        // Ujung runcing di bawah (menunjuk titik lokasi)
        float cx = w / 2f;
        float bottom = stroke + pillH;
        Path tip = new Path();
        tip.moveTo(cx - pointer, bottom - stroke);
        tip.lineTo(cx, bottom + pointer);
        tip.lineTo(cx + pointer, bottom - stroke);
        tip.close();
        c.drawPath(tip, fill);

        // Ikon rumah putih
        Paint white = new Paint(Paint.ANTI_ALIAS_FLAG);
        white.setColor(Color.WHITE);
        float x0 = stroke + padH;
        float y0 = stroke + (pillH - iconW) / 2f;
        Path roof = new Path();
        roof.moveTo(x0 + iconW / 2f, y0);
        roof.lineTo(x0, y0 + iconW * 0.48f);
        roof.lineTo(x0 + iconW, y0 + iconW * 0.48f);
        roof.close();
        c.drawPath(roof, white);
        c.drawRect(x0 + iconW * 0.15f, y0 + iconW * 0.46f,
                x0 + iconW * 0.85f, y0 + iconW, white);
        // Pintu
        c.drawRect(x0 + iconW * 0.42f, y0 + iconW * 0.62f,
                x0 + iconW * 0.62f, y0 + iconW, fill);

        // Harga
        Paint.FontMetrics fm = textPaint.getFontMetrics();
        float textY = stroke + pillH / 2f - (fm.ascent + fm.descent) / 2f;
        c.drawText(label, x0 + iconW + gap, textY, textPaint);

        return BitmapDescriptorFactory.fromBitmap(bmp);
    }
}