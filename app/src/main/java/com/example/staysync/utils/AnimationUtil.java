package com.example.staysync.utils;

import android.view.MotionEvent;
import android.view.View;
import android.view.animation.AnimationUtils;

import com.example.staysync.R;

public class AnimationUtil {
    public static void attachScalePress(View view) {
        view.setOnTouchListener((v, event) -> {
            switch (event.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    v.startAnimation(AnimationUtils.loadAnimation(v.getContext(), R.anim.scale_press));
                    break;
                case MotionEvent.ACTION_UP:
                    v.performClick();
                case MotionEvent.ACTION_CANCEL:
                    v.animate().scaleX(1.0f).scaleY(1.0f).setDuration(100).start();
                    break;
            }
            return false;
        });
    }
}
