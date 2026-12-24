package com.schoolhazri.app;

import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import java.util.Calendar;
import java.util.List;

public class MainActivity extends BaseActivity {

    private ImageView ivLogo;
    private TextView tvSchool;
    private TextView tvDate;
    private TextView tvGreeting;
    private TextView tvBackup;
    private TextView tvSumTitle;
    private TextView tvSum;
    private TextView tvFees;
    private View boxBackup;
    private View boxSummary;
    private TextView tvSchoolHint;
    private TextView tvTapHint;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            refreshHeader();
            handler.postDelayed(this, 60000);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        ivLogo = findViewById(R.id.ivLogo);
        tvSchool = findViewById(R.id.tvSchool);
        tvDate = findViewById(R.id.tvDate);
        tvGreeting = findViewById(R.id.tvGreeting);
        tvBackup = findViewById(R.id.tvBackup);
        tvSumTitle = findViewById(R.id.tvSumTitle);
        tvSum = findViewById(R.id.tvSum);
        tvFees = findViewById(R.id.tvFees);
        boxBackup = findViewById(R.id.boxBackup);
        boxSummary = findViewById(R.id.boxSummary);
        tvSchoolHint = findViewById(R.id.tvSchoolHint);
        tvTapHint = findViewById(R.id.tvTapHint);

        tvSumTitle.setText(t("today_title"));
        tvSchoolHint.setText(t("home_school_hint"));
        tvTapHint.setText(t("home_tap_hint"));

        ((TextView) findViewById(R.id.tvFeesTitle)).setText(t("fees_home_title"));
        findViewById(R.id.boxFees).setOnClickListener(v -> goTab(TAB_FEES));
        android.widget.Button btnNotices = findViewById(R.id.btnNotices);
        btnNotices.setText(t("btn_notices"));
        btnNotices.setOnClickListener(v -> startActivity(new Intent(this, NoticesActivity.class)));

        boxSummary.setOnClickListener(v -> goTab(TAB_HAZRI));
        boxBackup.setOnClickListener(v -> goTab(TAB_SETTINGS));
        tvSchoolHint.setOnClickListener(v -> goTab(TAB_SETTINGS));
    }

    /** Neeche ki tab dabane par Home ko naya intent milta hai: us tab ki screen khol do. */
    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        int tab = intent.getIntExtra("open_tab", -1);
        intent.removeExtra("open_tab");
        Class<?> target = null;
        if (tab == TAB_HAZRI) {
            target = TodayActivity.class;
        } else if (tab == TAB_FEES) {
            target = FeesActivity.class;
        } else if (tab == TAB_CLASSES) {
            target = ClassesActivity.class;
        } else if (tab == TAB_SETTINGS) {
            target = SettingsActivity.class;
        }
        if (target != null) {
            startActivity(new Intent(this, target));
            overridePendingTransition(0, 0);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshHeader();
        refreshSummary();
        refreshBackupBanner();
        checkPreviousCrash();
        handler.removeCallbacks(ticker);
        handler.postDelayed(ticker, 60000);
    }

    @Override
    protected void onPause() {
        handler.removeCallbacks(ticker);
        super.onPause();
    }

    @Override
    protected void onSchoolChanged() {
        refreshHeader();
    }

    // ---------- Upar ka hissa: school ka naam, tareekh, salam ----------

    private void refreshHeader() {
        String school = Prefs.school(this);
        String shown = Util.isEmpty(school) ? t("app_name") : school;
        tvSchool.setText(shown);
        setTitle(shown);
        tvSchoolHint.setVisibility(Util.isEmpty(school) ? View.VISIBLE : View.GONE);

        Bitmap logo = Util.loadLogo(this);
        if (logo != null) {
            ivLogo.setImageBitmap(logo);
            ivLogo.setVisibility(View.VISIBLE);
        } else {
            ivLogo.setVisibility(View.GONE);
        }

        Calendar now = Calendar.getInstance();
        tvDate.setText(L.dateLong(now));

        int hour = now.get(Calendar.HOUR_OF_DAY);
        String greet;
        if (hour >= 5 && hour <= 11) {
            greet = t("greet_morning");
        } else if (hour >= 12 && hour <= 16) {
            greet = t("greet_afternoon");
        } else if (hour >= 17 && hour <= 20) {
            greet = t("greet_evening");
        } else {
            greet = t("greet_night");
        }
        tvGreeting.setText(greet + "  -  " + t("welcome"));
    }

    // ---------- Aaj ki hazri ka hisab ----------

    private void refreshSummary() {
        List<DatabaseHelper.ClassDay> days = db.getClassDays(DateUtil.today());
        int total = 0;
        int p = 0;
        int a = 0;
        int l = 0;
        for (DatabaseHelper.ClassDay d : days) {
            total += d.total;
            p += d.present;
            a += d.absent;
            l += d.leave;
        }
        if (days.isEmpty()) {
            tvSum.setText(t("no_classes_yet"));
        } else {
            tvSum.setText(L.f("today_line", p, a, l, Math.max(0, total - p - a - l)));
        }

        long due = 0;
        for (DatabaseHelper.ClassFee cf : db.getClassFeeSummaries()) {
            due += cf.due;
        }
        tvFees.setText(L.f("fees_home_line",
                Util.money(db.getMonthCollected(DateUtil.today().substring(0, 7))), Util.money(due)));
    }

    // ---------- Backup ki yaad dahani ----------

    private void refreshBackupBanner() {
        if (db.countStudents() == 0) {
            boxBackup.setVisibility(View.GONE);
            return;
        }
        long last = Prefs.lastBackup(this);
        if (last == 0L) {
            tvBackup.setText(t("backup_none"));
            boxBackup.setVisibility(View.VISIBLE);
            return;
        }
        long days = (System.currentTimeMillis() - last) / (24L * 60L * 60L * 1000L);
        if (days >= 7) {
            tvBackup.setText(L.f("backup_old", (int) days));
            boxBackup.setVisibility(View.VISIBLE);
        } else {
            boxBackup.setVisibility(View.GONE);
        }
    }

    // ---------- Pichli baar app band hui thi? ----------

    private void checkPreviousCrash() {
        if (!Prefs.crashFlag(this)) {
            return;
        }
        Prefs.setCrashFlag(this, false);
        showDialog(builder()
                .setTitle(t("crash_title"))
                .setMessage(t("crash_msg"))
                .setPositiveButton(t("crash_open"), (d, w) ->
                        startActivity(new Intent(this, ErrorReportActivity.class)))
                .setNegativeButton(t("close"), null));
    }
}
