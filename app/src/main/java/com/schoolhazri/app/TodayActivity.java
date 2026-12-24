package com.schoolhazri.app;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.google.android.material.button.MaterialButton;

import java.util.Calendar;
import java.util.List;

/**
 * Hazri tab: har class ka ek button (aaj ka hisab likha hota hai). Class dabao to uska register khule.
 * Upar: teacher ki hazri aur period check.
 */
public class TodayActivity extends BaseActivity {

    private static final int COLOR_DONE = 0xFF2E7D32;
    private static final int COLOR_PARTIAL = 0xFFEF6C00;
    private static final int COLOR_NONE = 0xFF455A64;
    private static final int COLOR_EMPTY = 0xFF9E9E9E;

    private LinearLayout llClasses;
    private TextView tvHeader;
    private TextView tvEmpty;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_hazri);
        setTitle(t("tab_hazri"));

        llClasses = findViewById(R.id.llClasses);
        tvHeader = findViewById(R.id.tvHeader);
        tvEmpty = findViewById(R.id.tvEmpty);
        tvEmpty.setText(t("no_classes"));

        Button btnTeacherAtt = findViewById(R.id.btnTeacherAtt);
        Button btnPeriodCheck = findViewById(R.id.btnPeriodCheck);
        btnTeacherAtt.setText(t("btn_teacher_att"));
        btnPeriodCheck.setText(t("btn_period_check"));
        btnTeacherAtt.setOnClickListener(v ->
                startActivity(new Intent(this, TeacherAttendanceActivity.class)));
        btnPeriodCheck.setOnClickListener(v ->
                startActivity(new Intent(this, PeriodCheckActivity.class)));
    }

    @Override
    protected void onResume() {
        super.onResume();
        load();
    }

    private void load() {
        List<DatabaseHelper.ClassDay> days = db.getClassDays(DateUtil.today());
        llClasses.removeAllViews();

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
            tvHeader.setVisibility(View.GONE);
            tvEmpty.setVisibility(View.VISIBLE);
            return;
        }
        tvEmpty.setVisibility(View.GONE);
        tvHeader.setVisibility(View.VISIBLE);
        tvHeader.setText(L.dateLong(Calendar.getInstance()) + "\n"
                + L.f("today_line", p, a, l, Math.max(0, total - p - a - l)));

        for (int i = 0; i < days.size(); i += 2) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            for (int k = 0; k < 2; k++) {
                if (i + k < days.size()) {
                    row.addView(classButton(days.get(i + k)), cellParams());
                } else {
                    row.addView(new View(this), cellParams());
                }
            }
            llClasses.addView(row, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }
    }

    private LinearLayout.LayoutParams cellParams() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, Util.dp(this, 112), 1f);
        int m = Util.dp(this, 4);
        lp.setMargins(m, m, m, m);
        return lp;
    }

    private MaterialButton classButton(final DatabaseHelper.ClassDay d) {
        String text;
        int color;
        if (d.total == 0) {
            text = L.f("class_btn_empty", d.name);
            color = COLOR_EMPTY;
        } else {
            text = L.f("class_btn", d.name, d.present, d.absent, d.leave, d.pending());
            if (d.pending() == 0) {
                color = COLOR_DONE;
            } else if (d.present + d.absent + d.leave > 0) {
                color = COLOR_PARTIAL;
            } else {
                color = COLOR_NONE;
            }
        }
        if (d.mode == 1) {
            text += "\n" + t("tag_period");
        }
        MaterialButton b = mbtn(text, color);
        b.setOnClickListener(v -> {
            Intent i = new Intent(this, RegisterActivity.class);
            i.putExtra("class_id", d.id);
            i.putExtra("class_name", d.name);
            startActivity(i);
        });
        return b;
    }
}
