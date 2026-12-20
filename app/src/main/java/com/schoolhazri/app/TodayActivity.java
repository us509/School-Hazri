package com.schoolhazri.app;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/** Aaj ki poore school ki hazri: har class ka hisab. Class dabao to uska register khule. */
public class TodayActivity extends BaseActivity {

    private ListView list;
    private TextView tvHeader;
    private List<DatabaseHelper.ClassDay> days = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_list_simple);
        setTitle(t("btn_today"));
        enableBack();

        tvHeader = findViewById(R.id.tvHeader);
        list = findViewById(R.id.list);
        TextView empty = findViewById(R.id.tvEmpty);
        empty.setText(t("no_classes"));
        list.setEmptyView(empty);

        list.setOnItemClickListener((parent, view, position, id) -> {
            DatabaseHelper.ClassDay d = days.get(position);
            Intent i = new Intent(this, RegisterActivity.class);
            i.putExtra("class_id", d.id);
            i.putExtra("class_name", d.name);
            startActivity(i);
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        load();
    }

    private void load() {
        days = db.getClassDays(DateUtil.today());

        int total = 0;
        int p = 0;
        int a = 0;
        int l = 0;
        List<String> rows = new ArrayList<>();
        for (DatabaseHelper.ClassDay d : days) {
            total += d.total;
            p += d.present;
            a += d.absent;
            l += d.leave;
            rows.add(L.f("today_class_row", d.name, d.present, d.absent, d.leave, d.pending(), d.total));
        }

        if (days.isEmpty()) {
            tvHeader.setVisibility(View.GONE);
        } else {
            tvHeader.setText(L.dateLong(Calendar.getInstance()) + "\n"
                    + L.f("today_line", p, a, l, Math.max(0, total - p - a - l)) + "\n"
                    + L.f("total_students", total));
            tvHeader.setVisibility(View.VISIBLE);
        }
        list.setAdapter(new ArrayAdapter<String>(this, android.R.layout.simple_list_item_1, rows));
    }
}
