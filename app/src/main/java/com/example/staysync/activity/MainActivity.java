
package com.example.staysync.activity;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;

import com.example.staysync.R;
import com.example.staysync.utils.SessionManager;
import android.widget.Toast;

import com.example.staysync.network.ApiClient;
import com.example.staysync.network.ApiService;
import com.example.staysync.network.PropertyListResponse;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class MainActivity extends BaseActivity {

    private static final long SPLASH_DELAY_MS = 1800L;

    private final Handler splashHandler =
            new Handler(Looper.getMainLooper());

    private Runnable navigationRunnable;
    private boolean hasNavigated = false;

    private void testServerConnection() {

        ApiService apiService = ApiClient.getClient()
                .create(ApiService.class);

        Call<PropertyListResponse> call =
                apiService.getProperties();

        call.enqueue(new Callback<PropertyListResponse>() {

            @Override
            public void onResponse(
                    Call<PropertyListResponse> call,
                    Response<PropertyListResponse> response) {

                if (response.isSuccessful()
                        && response.body() != null
                        && response.body().success) {

                    int total = response.body().total;

                    Toast.makeText(
                            MainActivity.this,
                            "Server terhubung! Total properti: " + total,
                            Toast.LENGTH_LONG
                    ).show();

                } else {

                    Toast.makeText(
                            MainActivity.this,
                            "Server merespons, tetapi data gagal dibaca. HTTP: "
                                    + response.code(),
                            Toast.LENGTH_LONG
                    ).show();
                }
            }

            @Override
            public void onFailure(
                    Call<PropertyListResponse> call,
                    Throwable t) {

                Toast.makeText(
                        MainActivity.this,
                        "Koneksi gagal: " + t.getMessage(),
                        Toast.LENGTH_LONG
                ).show();
            }
        });
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        testServerConnection();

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
