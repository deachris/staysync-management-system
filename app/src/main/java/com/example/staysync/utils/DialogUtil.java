package com.example.staysync.utils;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.TextView;

import com.example.staysync.R;
import com.google.android.material.button.MaterialButton;

public class DialogUtil {

    public static void showConfirm(Context context, String title, String message, String positiveText, Runnable onPositive) {
        showConfirm(context, title, message, positiveText, "Batal", onPositive, null);
    }

    public static void showConfirm(Context context, String title, String message, String positiveText, String negativeText, Runnable onPositive) {
        showConfirm(context, title, message, positiveText, negativeText, onPositive, null);
    }

    public static void showConfirm(Context context, String title, String message, String positiveText, String negativeText, Runnable onPositive, Runnable onNegative) {
        Dialog dialog = new Dialog(context);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

        View view = LayoutInflater.from(context).inflate(R.layout.dialog_confirm, null);
        dialog.setContentView(view);

        TextView tvTitle = view.findViewById(R.id.tvDialogTitle);
        TextView tvMessage = view.findViewById(R.id.tvDialogMessage);
        MaterialButton btnNegative = view.findViewById(R.id.btnDialogCancel);
        MaterialButton btnPositive = view.findViewById(R.id.btnDialogSave);

        if (tvTitle != null) tvTitle.setText(title);
        if (tvMessage != null) tvMessage.setText(message);
        if (btnPositive != null) btnPositive.setText(positiveText);
        if (btnNegative != null) btnNegative.setText(negativeText != null ? negativeText : "Batal");

        if (btnNegative != null) {
            btnNegative.setOnClickListener(v -> {
                dialog.dismiss();
                if (onNegative != null) {
                    onNegative.run();
                }
            });
        }

        if (btnPositive != null) {
            btnPositive.setOnClickListener(v -> {
                dialog.dismiss();
                if (onPositive != null) {
                    onPositive.run();
                }
            });
        }

        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }

        dialog.show();

        if (dialog.getWindow() != null) {
            int width = (int) (context.getResources().getDisplayMetrics().widthPixels * 0.92);
            dialog.getWindow().setLayout(width, ViewGroup.LayoutParams.WRAP_CONTENT);
        }
    }

    public static void showAlert(Context context, String title, String message, Runnable onOk) {
        Dialog dialog = new Dialog(context);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

        View view = LayoutInflater.from(context).inflate(R.layout.dialog_alert, null);
        dialog.setContentView(view);

        TextView tvTitle = view.findViewById(R.id.tvDialogTitle);
        TextView tvMessage = view.findViewById(R.id.tvDialogMessage);
        MaterialButton btnPositive = view.findViewById(R.id.btnDialogSave);

        if (tvTitle != null) tvTitle.setText(title);
        if (tvMessage != null) tvMessage.setText(message);
        if (btnPositive != null) btnPositive.setText("OK");

        if (btnPositive != null) {
            btnPositive.setOnClickListener(v -> {
                dialog.dismiss();
                if (onOk != null) {
                    onOk.run();
                }
            });
        }

        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }

        dialog.show();

        if (dialog.getWindow() != null) {
            int width = (int) (context.getResources().getDisplayMetrics().widthPixels * 0.92);
            dialog.getWindow().setLayout(width, ViewGroup.LayoutParams.WRAP_CONTENT);
        }
    }
}