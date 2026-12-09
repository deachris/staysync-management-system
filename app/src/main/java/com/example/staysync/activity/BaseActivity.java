package com.example.staysync.activity;

import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import androidx.appcompat.app.AppCompatActivity;

import com.example.staysync.utils.AnimatedWaveView;
import com.example.staysync.utils.TimeBackground;

public abstract class BaseActivity extends AppCompatActivity {

    private AnimatedWaveView waveView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        getWindow().setBackgroundDrawable(TimeBackground.forNow(this));
        super.onCreate(savedInstanceState);
    }

    @Override
    public void setContentView(int layoutResID) {
        FrameLayout container = createContainerWithWave();

        getLayoutInflater().inflate(layoutResID, container, true);

        super.setContentView(container);
    }

    @Override
    public void setContentView(View view) {
        FrameLayout container = createContainerWithWave();

        container.addView(view, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
        ));

        super.setContentView(container);
    }

    private FrameLayout createContainerWithWave() {
        FrameLayout container = new FrameLayout(this);

        container.setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
        ));

        waveView = new AnimatedWaveView(this);
        waveView.setClickable(false);
        waveView.setFocusable(false);

        container.addView(waveView, 0, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
        ));

        return container;
    }

    @Override
    protected void onResume() {
        super.onResume();

        if (waveView != null) {
            waveView.onHostResume();
        }
    }

    @Override
    protected void onPause() {
        if (waveView != null) {
            waveView.onHostPause();
        }

        super.onPause();
    }
}