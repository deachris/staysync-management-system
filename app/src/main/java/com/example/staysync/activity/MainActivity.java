
package com.example.staysync.activity;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;

import com.example.staysync.R;
import com.example.staysync.utils.SessionManager;

public class MainActivity extends BaseActivity {

    private static final long SPLASH_DELAY_MS = 1800L;

    private final Handler splashHandler =
            new Handler(Looper.getMainLooper());

    private Runnable navigationRunnable;
    private boolean hasNavigated = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        View splashGroup = findViewById(R.id.splashContentGroup);

        splashGroup.setAlpha(0f);
        splashGroup.setScaleX(0.94f);
        splashGroup.setScaleY(0.94f);

        splashGroup.animate()
                .alpha(1f)
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(600L)
                .start();

        navigationRunnable = this::navigateNext;

        splashHandler.postDelayed(
                navigationRunnable,
                SPLASH_DELAY_MS
        );
    }

    private void navigateNext() {
        if (hasNavigated || isFinishing() || isDestroyed()) {
            return;
        }

        hasNavigated = true;

        SessionManager session = new SessionManager(this);
        Intent targetIntent;

        if (!session.isLoggedIn()) {
            targetIntent = new Intent(this, LoginActivity.class);

        } else if ("OWNER".equalsIgnoreCase(session.getRole())) {
            targetIntent = new Intent(this, OwnerHomeActivity.class);

        } else {
            targetIntent = new Intent(this, GuestHomeActivity.class);
        }

        startActivity(targetIntent);
        finish();
    }

    @Override
    protected void onDestroy() {
        if (navigationRunnable != null) {
            splashHandler.removeCallbacks(navigationRunnable);
            navigationRunnable = null;
        }

        super.onDestroy();
    }
}
