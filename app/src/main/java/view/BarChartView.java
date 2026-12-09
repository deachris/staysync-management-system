package com.example.staysync.view;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.LinearGradient;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

import java.text.NumberFormat;
import java.util.Locale;

public class BarChartView extends View {

    private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint barPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint valuePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF barRect = new RectF();

    private String[] labels = new String[0];
    private double[] values = new double[0];

    private int highlightedIndex = -1;
    private float progress = 1f;
    private boolean hasData;

    public BarChartView(Context context) {
        super(context);
        init();
    }

    public BarChartView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public BarChartView(Context context, AttributeSet attrs, int defStyle) {
        super(context, attrs, defStyle);
        init();
    }

    private void init() {
        gridPaint.setColor(0xFFE3ECFF);
        gridPaint.setStrokeWidth(dp(1));

        barPaint.setStyle(Paint.Style.FILL);

        textPaint.setColor(0xFF6B7BA8);
        textPaint.setTextSize(dp(11));
        textPaint.setTextAlign(Paint.Align.CENTER);

        valuePaint.setColor(0xFF2B3A67);
        valuePaint.setTextSize(dp(10));
        valuePaint.setTextAlign(Paint.Align.CENTER);
        valuePaint.setTypeface(
                android.graphics.Typeface.create(
                        "sans-serif-medium",
                        android.graphics.Typeface.BOLD
                )
        );
    }

    public void setData(
            String[] monthLabels,
            double[] monthValues,
            int currentMonthIndex
    ) {
        labels = monthLabels.clone();
        values = monthValues.clone();
        highlightedIndex = currentMonthIndex;

        hasData = false;

        for (double value : values) {
            if (value > 0) {
                hasData = true;
                break;
            }
        }

        progress = hasData ? 0f : 1f;
        invalidate();

        if (hasData) {
            ValueAnimator animator =
                    ValueAnimator.ofFloat(0f, 1f);

            animator.setDuration(700);
            animator.setInterpolator(
                    new DecelerateInterpolator()
            );

            animator.addUpdateListener(a -> {
                progress = (float) a.getAnimatedValue();
                invalidate();
            });

            animator.start();
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        if (!hasData) {
            textPaint.setTextSize(dp(13));

            canvas.drawText(
                    "Belum ada pendapatan",
                    getWidth() / 2f,
                    getHeight() / 2f,
                    textPaint
            );

            textPaint.setTextSize(dp(11));
            return;
        }

        if (labels.length == 0 || values.length == 0) {
            return;
        }

        float left = dp(12);
        float right = getWidth() - dp(12);
        float top = dp(28);
        float bottom = getHeight() - dp(30);

        float chartHeight = Math.max(
                dp(20),
                bottom - top
        );

        double max = 0;

        for (double value : values) {
            max = Math.max(max, value);
        }

        if (max <= 0) max = 1;

        // Garis bantu
        for (int i = 0; i < 4; i++) {
            float y = top + chartHeight * i / 3f;

            canvas.drawLine(
                    left,
                    y,
                    right,
                    y,
                    gridPaint
            );
        }

        float slot = (right - left) / labels.length;
        float barWidth = Math.min(dp(28), slot * 0.52f);

        for (int i = 0; i < labels.length; i++) {

            float centerX = left + slot * (i + 0.5f);

            float barHeight =
                    (float) (chartHeight * values[i] / max)
                            * progress;

            float barTop = bottom - barHeight;

            int startColor;
            int endColor;

            if (i == highlightedIndex) {
                startColor = 0xFF5CC8C8;
                endColor = 0xFF35AAA9;
            } else {
                startColor = 0xFF91A9F0;
                endColor = 0xFF6C8FE8;
            }

            barPaint.setShader(
                    new LinearGradient(
                            centerX,
                            barTop,
                            centerX,
                            bottom,
                            startColor,
                            endColor,
                            Shader.TileMode.CLAMP
                    )
            );

            barRect.set(
                    centerX - barWidth / 2f,
                    barTop,
                    centerX + barWidth / 2f,
                    bottom
            );

            canvas.drawRoundRect(
                    barRect,
                    dp(7),
                    dp(7),
                    barPaint
            );

            barPaint.setShader(null);

            // Nilai di atas batang
            if (values[i] > 0 && barHeight > dp(2)) {
                canvas.drawText(
                        shortRupiah(values[i]),
                        centerX,
                        Math.max(dp(11), barTop - dp(5)),
                        valuePaint
                );
            }

            // Nama bulan
            canvas.drawText(
                    labels[i],
                    centerX,
                    getHeight() - dp(8),
                    textPaint
            );
        }
    }

    private String shortRupiah(double value) {
        if (value >= 1_000_000) {
            return String.format(
                    new Locale("id", "ID"),
                    "%.1f jt",
                    value / 1_000_000d
            ).replace('.', ',');
        }

        if (value >= 1_000) {
            return String.format(
                    new Locale("id", "ID"),
                    "%.0f rb",
                    value / 1_000d
            ).replace('.', ',');
        }

        return NumberFormat.getIntegerInstance(
                new Locale("id", "ID")
        ).format(Math.round(value));
    }

    private float dp(float value) {
        return value * getResources()
                .getDisplayMetrics().density;
    }
}