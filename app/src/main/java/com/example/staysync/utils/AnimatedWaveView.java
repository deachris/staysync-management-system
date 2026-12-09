package com.example.staysync.utils;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.os.Build;
import android.os.PowerManager;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.LinearInterpolator;

public class AnimatedWaveView extends View {

    private static final float STEP_PX = 10f;

    private final Paint[] wavePaints = new Paint[3];

    private final Path[] wavePaths = {
            new Path(),
            new Path(),
            new Path()
    };

    private final float[] phases = {0f, 1.8f, 3.6f};

    private final float[] wavelength = new float[3];
    private final float[] frequency = {1f, 1.35f, 1.7f};
    private final float[] baseY = new float[3];
    private final float[] amplitude = new float[3];

    private final Paint glowPaint =
            new Paint(Paint.ANTI_ALIAS_FLAG);

    private ValueAnimator[] waveAnimators;

    private ValueAnimator glowAnimator;

    private float glowProgress;

    private int viewWidth;
    private int viewHeight;

    private boolean hostResumed;

    public AnimatedWaveView(Context context) {
        super(context);
        init();
    }

    public AnimatedWaveView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public AnimatedWaveView(
            Context context,
            AttributeSet attrs,
            int defStyleAttr
    ) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {

        int[] colors = {
                0xFF6C8FE8,
                0xFF5CC8C8,
                0xFFB9A7F0
        };

        float[] alphas = {
                0.24f,
                0.22f,
                0.20f
        };

        for (int i = 0; i < wavePaints.length; i++) {

            wavePaints[i] =
                    new Paint(Paint.ANTI_ALIAS_FLAG);

            wavePaints[i].setStyle(Paint.Style.FILL);

            wavePaints[i].setColor(
                    withAlpha(colors[i], alphas[i])
            );
        }

        setClickable(false);
        setFocusable(false);

        setImportantForAccessibility(
                IMPORTANT_FOR_ACCESSIBILITY_NO
        );

        waveAnimators = new ValueAnimator[3];

        long[] durations = {
                9500L,
                11500L,
                13500L
        };

        for (int i = 0; i < waveAnimators.length; i++) {

            final int index = i;

            ValueAnimator animator = ValueAnimator.ofFloat(
                    0f,
                    (float) (Math.PI * 2)
            );

            animator.setDuration(durations[i]);

            animator.setRepeatCount(
                    ValueAnimator.INFINITE
            );

            animator.setInterpolator(
                    new LinearInterpolator()
            );

            animator.addUpdateListener(a -> {

                phases[index] =
                        (float) a.getAnimatedValue();

                invalidate();
            });

            waveAnimators[i] = animator;
        }

        glowAnimator = ValueAnimator.ofFloat(
                0f,
                (float) (Math.PI * 2)
        );

        glowAnimator.setDuration(14000L);

        glowAnimator.setRepeatCount(
                ValueAnimator.INFINITE
        );

        glowAnimator.setInterpolator(
                new LinearInterpolator()
        );

        glowAnimator.addUpdateListener(a -> {

            glowProgress =
                    (float) a.getAnimatedValue();

            invalidate();
        });
    }

    private static int withAlpha(
            int color,
            float alphaFraction
    ) {

        int alpha = Math.max(
                0,
                Math.min(255, Math.round(alphaFraction * 255f))
        );

        return Color.argb(
                alpha,
                Color.red(color),
                Color.green(color),
                Color.blue(color)
        );
    }

    @Override
    protected void onSizeChanged(
            int w,
            int h,
            int oldw,
            int oldh
    ) {

        super.onSizeChanged(w, h, oldw, oldh);

        viewWidth = w;
        viewHeight = h;

        if (w <= 0 || h <= 0) return;

        float band = h * 0.15f;

        for (int i = 0; i < 3; i++) {

            wavelength[i] =
                    Math.max(240f, w * 0.85f) / frequency[i];

            baseY[i] =
                    h - band + band * (0.12f + i * 0.18f);

            amplitude[i] =
                    band * (
                            i == 0
                                    ? 0.24f
                                    : 0.22f - (i - 1) * 0.02f
                    );

            buildWavePath(i);
        }

        float radius = Math.max(w, h) * 0.42f;

        glowPaint.setShader(
                new RadialGradient(
                        0f,
                        0f,
                        radius,
                        new int[]{
                                withAlpha(0xFF6C8FE8, 0.14f),
                                withAlpha(0xFF5CC8C8, 0.08f),
                                Color.TRANSPARENT
                        },
                        new float[]{0f, 0.55f, 1f},
                        Shader.TileMode.CLAMP
                )
        );
    }

    private void buildWavePath(int index) {

        Path path = wavePaths[index];

        path.reset();

        float period = wavelength[index];

        float angularFreq =
                (float) (Math.PI * 2.0 / period);

        path.moveTo(-period, viewHeight);

        for (
                float x = -period;
                x <= viewWidth + period * 2f;
                x += STEP_PX
        ) {

            float y = baseY[index] +
                    (float) (
                            Math.sin(x * angularFreq)
                                    * amplitude[index]
                    );

            path.lineTo(x, y);
        }

        path.lineTo(
                viewWidth + period * 2f,
                viewHeight
        );

        path.close();
    }

    @Override
    protected void onDraw(Canvas canvas) {

        super.onDraw(canvas);

        if (viewWidth <= 0 || viewHeight <= 0) return;

        // Glow
        float glowX =
                viewWidth * 0.78f
                        + (float) Math.cos(glowProgress)
                        * viewWidth * 0.12f;

        float glowY =
                viewHeight * 0.12f
                        + (float) Math.sin(glowProgress)
                        * viewHeight * 0.04f;

        canvas.save();

        canvas.translate(glowX, glowY);

        canvas.drawCircle(
                0f,
                0f,
                Math.max(viewWidth, viewHeight) * 0.42f,
                glowPaint
        );

        canvas.restore();

        // Three waves
        for (int i = 0; i < wavePaths.length; i++) {

            canvas.save();

            float offset =
                    phases[i] /
                            (float) (Math.PI * 2.0)
                            * wavelength[i];

            canvas.translate(-offset, 0f);

            canvas.drawPath(
                    wavePaths[i],
                    wavePaints[i]
            );

            canvas.restore();
        }
    }

    public void onHostResume() {

        hostResumed = true;

        updateAnimationState();
    }

    public void onHostPause() {

        hostResumed = false;

        stopAnimations();
    }

    @Override
    protected void onAttachedToWindow() {

        super.onAttachedToWindow();

        updateAnimationState();
    }

    @Override
    protected void onDetachedFromWindow() {

        stopAnimations();

        super.onDetachedFromWindow();
    }

    private boolean canAnimate() {

        if (!isAttachedToWindow() || !hostResumed) {
            return false;
        }

        if (
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                        && !ValueAnimator.areAnimatorsEnabled()
        ) {
            return false;
        }

        PowerManager powerManager =
                (PowerManager) getContext().getSystemService(
                        Context.POWER_SERVICE
                );

        return powerManager == null
                || !powerManager.isPowerSaveMode();
    }

    private void updateAnimationState() {

        if (canAnimate()) {
            startAnimations();
        } else {
            stopAnimations();
            invalidate();
        }
    }

    private void startAnimations() {

        for (ValueAnimator animator : waveAnimators) {

            if (!animator.isStarted()) {
                animator.start();
            }
        }

        if (!glowAnimator.isStarted()) {
            glowAnimator.start();
        }
    }

    private void stopAnimations() {

        if (waveAnimators != null) {

            for (ValueAnimator animator : waveAnimators) {

                if (animator.isStarted()) {
                    animator.cancel();
                }
            }
        }

        if (
                glowAnimator != null
                        && glowAnimator.isStarted()
        ) {
            glowAnimator.cancel();
        }
    }
}