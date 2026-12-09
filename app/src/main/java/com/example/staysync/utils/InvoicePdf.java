
package com.example.staysync.utils;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.Shader;
import android.graphics.LinearGradient;
import android.graphics.pdf.PdfDocument;

import com.example.staysync.model.Booking;
import com.example.staysync.model.Property;
import com.example.staysync.model.RoomUnit;
import com.example.staysync.model.User;

import java.io.File;
import java.io.FileOutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public final class InvoicePdf {
    private static final int PAGE_W = 595;
    private static final int PAGE_H = 842;
    private static final int NAVY = android.graphics.Color.rgb(43, 58, 103);
    private static final int BLUE = android.graphics.Color.rgb(108, 143, 232);
    private static final int MUTED = android.graphics.Color.rgb(107, 123, 168);
    private static final int LINE = android.graphics.Color.rgb(213, 226, 255);

    private InvoicePdf() {}

    public static File create(Context context, Booking booking, User guest,
                              Property property, RoomUnit room) throws Exception {
        File directory = new File(context.getCacheDir(), "invoices");

        if (!directory.exists() && !directory.mkdirs()) {
            throw new IllegalStateException("Folder invoice tidak dapat dibuat");
        }

        File output = new File(
                directory, "Invoice-" + Booking.code(booking) + ".pdf");

        PdfDocument document = new PdfDocument();

        PdfDocument.PageInfo info =
                new PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, 1).create();

        PdfDocument.Page page = document.startPage(info);
        Canvas canvas = page.getCanvas();

        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        paint.setColor(NAVY);
        paint.setTextSize(25);
        paint.setTypeface(android.graphics.Typeface.create(
                "sans-serif", android.graphics.Typeface.BOLD));

        canvas.drawText("StaySync", 42, 58, paint);

        Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
        line.setShader(new LinearGradient(
                42, 0, 553, 0,
                NAVY, BLUE,
                Shader.TileMode.CLAMP
        ));

        canvas.drawRect(42, 76, 553, 80, line);
        line.setShader(null);

        paint.setTextSize(23);
        paint.setColor(NAVY);
        canvas.drawText("Invoice", 42, 125, paint);

        paint.setTextSize(11);
        paint.setColor(MUTED);
        paint.setTypeface(android.graphics.Typeface.create(
                "sans-serif", android.graphics.Typeface.NORMAL));

        canvas.drawText(
                "Tanggal dibuat: " +
                        new SimpleDateFormat(
                                "dd MMM yyyy, HH:mm",
                                new Locale("id", "ID")
                        ).format(new Date()),
                42, 148, paint
        );

        paint.setTextSize(12);
        paint.setColor(NAVY);
        paint.setTypeface(android.graphics.Typeface.create(
                "sans-serif", android.graphics.Typeface.BOLD));

        canvas.drawText("INFORMASI PESANAN", 42, 190, paint);

        paint.setTypeface(android.graphics.Typeface.create(
                "sans-serif", android.graphics.Typeface.NORMAL));
        paint.setTextSize(11);

        int y = 220;

        y = row(canvas, paint, "Kode pesanan", Booking.code(booking), y);
        y = row(canvas, paint, "Nama tamu",
                guest != null ? guest.name : "-", y);
        y = row(canvas, paint, "Penginapan",
                property != null ? property.name : "-", y);
        y = row(canvas, paint, "Alamat",
                property != null ? property.address : "-", y);
        y = row(canvas, paint, "Kamar",
                room != null ? room.name : "-", y);
        y = row(canvas, paint, "Check-in",
                DateUtil.format(booking.checkIn), y);
        y = row(canvas, paint, "Check-out",
                DateUtil.format(booking.checkOut), y);
        y = row(canvas, paint, "Durasi",
                booking.nights + " malam", y);
        y = row(canvas, paint, "Jumlah tamu",
                booking.guestCount + " orang", y);

        paint.setColor(NAVY);
        paint.setTypeface(android.graphics.Typeface.create(
                "sans-serif", android.graphics.Typeface.BOLD));
        paint.setTextSize(12);

        canvas.drawText("RINGKASAN PEMBAYARAN", 42, y + 18, paint);

        y += 36;

        Paint border = new Paint(Paint.ANTI_ALIAS_FLAG);
        border.setColor(LINE);
        border.setStyle(Paint.Style.STROKE);
        border.setStrokeWidth(1);

        canvas.drawRect(42, y, 553, y + 48, border);

        paint.setStyle(Paint.Style.FILL);
        paint.setTextSize(12);
        paint.setColor(MUTED);
        paint.setTypeface(android.graphics.Typeface.create(
                "sans-serif", android.graphics.Typeface.NORMAL));

        canvas.drawText("Total", 56, y + 29, paint);

        paint.setTextSize(16);
        paint.setColor(NAVY);
        paint.setTypeface(android.graphics.Typeface.create(
                "sans-serif", android.graphics.Typeface.BOLD));

        String total = DateUtil.rupiah(booking.totalPrice);

        canvas.drawText(
                total,
                537 - paint.measureText(total),
                y + 31,
                paint
        );

        paint.setTextSize(11);
        paint.setColor(MUTED);
        paint.setTypeface(android.graphics.Typeface.create(
                "sans-serif", android.graphics.Typeface.NORMAL));

        canvas.drawText(
                "Status: " + Booking.label(booking.status),
                42, y + 76, paint
        );

        Bitmap qr = QrUtil.generate(QrUtil.payload(booking), 240);

        canvas.drawBitmap(
                qr,
                null,
                new Rect(390, 650, 530, 790),
                null
        );

        paint.setColor(NAVY);
        paint.setTextSize(10);
        paint.setTypeface(android.graphics.Typeface.create(
                "sans-serif", android.graphics.Typeface.BOLD));

        canvas.drawText(
                "Tunjukkan QR ini saat check-in",
                350, 814, paint
        );

        qr.recycle();

        document.finishPage(page);

        try (FileOutputStream stream = new FileOutputStream(output)) {
            document.writeTo(stream);
        } finally {
            document.close();
        }

        return output;
    }

    private static int row(Canvas canvas, Paint paint,
                           String label, String value, int y) {

        paint.setColor(MUTED);
        paint.setTypeface(android.graphics.Typeface.create(
                "sans-serif", android.graphics.Typeface.NORMAL));

        canvas.drawText(label, 42, y, paint);

        paint.setColor(NAVY);

        canvas.drawText(
                value == null ? "-" : value,
                205, y, paint
        );

        Paint divider = new Paint(Paint.ANTI_ALIAS_FLAG);
        divider.setColor(LINE);
        divider.setStrokeWidth(1);

        canvas.drawLine(42, y + 10, 553, y + 10, divider);

        return y + 31;
    }
}
