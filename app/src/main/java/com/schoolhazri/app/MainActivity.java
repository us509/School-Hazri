package com.schoolhazri.app;

import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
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
    private View boxBackup;
    private Button btnSchool;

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
        boxBackup = findViewById(R.id.boxBackup);
        btnSchool = findViewById(R.id.btnSchool);

        Button btnAddClass = findViewById(R.id.btnAddClass);
        Button btnClasses = findViewById(R.id.btnClasses);
        Button btnToday = findViewById(R.id.btnToday);
        Button btnSearch = findViewById(R.id.btnSearch);
        Button btnSettings = findViewById(R.id.btnSettings);

        btnAddClass.setText(t("btn_add_class"));
        btnClasses.setText(t("btn_view_classes"));
        btnToday.setText(t("btn_today"));
        btnSearch.setText(t("btn_search"));
        btnSettings.setText(t("btn_settings"));
        tvSumTitle.setText(t("today_title"));

        btnSchool.setOnClickListener(v -> showSchoolDialog());
        btnAddClass.setOnClickListener(v -> showAddClassDialog());
        btnClasses.setOnClickListener(v -> startActivity(new Intent(this, ClassesActivity.class)));
        btnToday.setOnClickListener(v -> startActivity(new Intent(this, TodayActivity.class)));
        btnSearch.setOnClickListener(v -> {
            Intent i = new Intent(this, StudentPickerActivity.class);
            i.putExtra("class_id", -1L);
            startActivity(i);
        });
        btnSettings.setOnClickListener(v -> startActivity(new Intent(this, SettingsActivity.class)));
        boxBackup.setOnClickListener(v -> startActivity(new Intent(this, SettingsActivity.class)));
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshHeader();
        refreshSummary();
        refreshBackupBanner();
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
        btnSchool.setText(Util.isEmpty(school) ? t("btn_school") : t("btn_school_edit"));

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

    // ---------- Nai class ----------

    private void showAddClassDialog() {
        final EditText et = field(t("class_name_hint"), "");
        showDialog(builder()
                .setTitle(t("add_class_title"))
                .setView(box(et))
                .setPositiveButton(t("save"), (d, w) -> {
                    String name = et.getText().toString().trim();
                    if (name.isEmpty()) {
                        toast(t("class_name_required"));
                        return;
                    }
                    if (db.classExists(name, -1)) {
                        toast(t("class_exists"));
                        return;
                    }
                    db.addClass(name);
                    toast(t("saved"));
                    refreshSummary();
                })
                .setNegativeButton(t("cancel"), null));
    }
}
