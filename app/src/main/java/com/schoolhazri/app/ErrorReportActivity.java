package com.schoolhazri.app;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

/** Setting > Error report: app ke andar hue saare masle (crash aur chhote error) ek jagah. */
public class ErrorReportActivity extends BaseActivity {

    private TextView tvHint;
    private TextView tvLog;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_error_report);
        setTitle(t("err_title"));
        enableBack();

        tvHint = findViewById(R.id.tvHint);
        tvLog = findViewById(R.id.tvLog);
        Button btnCopy = findViewById(R.id.btnCopy);
        Button btnShare = findViewById(R.id.btnShare);
        Button btnClear = findViewById(R.id.btnClear);
        btnCopy.setText(t("err_copy"));
        btnShare.setText(t("share"));
        btnClear.setText(t("err_clear"));

        btnCopy.setOnClickListener(v -> {
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null) {
                cm.setPrimaryClip(ClipData.newPlainText("School Hazri error report", fullText()));
                toast(t("err_copied"));
            }
        });
        btnShare.setOnClickListener(v -> {
            Intent i = new Intent(Intent.ACTION_SEND);
            i.setType("text/plain");
            i.putExtra(Intent.EXTRA_SUBJECT, "School Hazri error report");
            i.putExtra(Intent.EXTRA_TEXT, fullText());
            startActivity(Intent.createChooser(i, t("share")));
        });
        btnClear.setOnClickListener(v -> showDialog(builder()
                .setTitle(t("sure"))
                .setMessage(t("err_clear_confirm"))
                .setPositiveButton(t("delete"), (d, w) -> {
                    ErrorLog.clear(this);
                    load();
                })
                .setNegativeButton(t("cancel"), null)));
    }

    @Override
    protected void onResume() {
        super.onResume();
        load();
    }

    private String header() {
        return "School Hazri 2.0   |   Android " + Build.VERSION.RELEASE
                + " (API " + Build.VERSION.SDK_INT + ")   |   "
                + Build.MANUFACTURER + " " + Build.MODEL + "\n\n";
    }

    private String fullText() {
        String log = ErrorLog.read(this);
        if (log.length() > 30000) {
            log = log.substring(log.length() - 30000);
        }
        return header() + (log.isEmpty() ? t("err_empty") : log);
    }

    private void load() {
        String log = ErrorLog.read(this);
        int n = ErrorLog.count(this);
        tvHint.setText(n == 0 ? t("err_hint_none") : L.f("err_hint", n));
        tvLog.setText(log.isEmpty() ? t("err_empty") : log);
    }
}
