package com.schoolhazri.app;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.google.android.material.button.MaterialButton;

import java.util.List;

/** Fees tab: har class ka button (kitna baqaya hai). Class dabao to us ke bachchon ki fees khule. */
public class FeesActivity extends BaseActivity {

    private static final int COLOR_CLEAR = 0xFF2E7D32;
    private static final int COLOR_DUE = 0xFFC62828;
    private static final int COLOR_NONE = 0xFF455A64;
    private static final int COLOR_EMPTY = 0xFF9E9E9E;

    private LinearLayout llClasses;
    private TextView tvHeader;
    private TextView tvEmpty;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_fees);
        setTitle(t("tab_fees"));

        llClasses = findViewById(R.id.llClasses);
        tvHeader = findViewById(R.id.tvHeader);
        tvEmpty = findViewById(R.id.tvEmpty);
        tvEmpty.setText(t("no_classes"));
    }

    @Override
    protected void onResume() {
        super.onResume();
        load();
    }

    private void load() {
        List<DatabaseHelper.ClassFee> list = db.getClassFeeSummaries();
        llClasses.removeAllViews();

        if (list.isEmpty()) {
            tvHeader.setVisibility(View.GONE);
            tvEmpty.setVisibility(View.VISIBLE);
            return;
        }
        tvEmpty.setVisibility(View.GONE);
        tvHeader.setVisibility(View.VISIBLE);

        long due = 0;
        for (DatabaseHelper.ClassFee cf : list) {
            due += cf.due;
        }
        String ym = DateUtil.today().substring(0, 7);
        tvHeader.setText(L.f("fees_header", Util.money(db.getMonthCollected(ym)), Util.money(due)));

        for (int i = 0; i < list.size(); i += 2) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            for (int k = 0; k < 2; k++) {
                if (i + k < list.size()) {
                    row.addView(classButton(list.get(i + k)), cellParams());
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

    private MaterialButton classButton(final DatabaseHelper.ClassFee cf) {
        String text;
        int color;
        if (cf.students == 0) {
            text = L.f("class_btn_empty", cf.name);
            color = COLOR_EMPTY;
        } else if (cf.charged == 0) {
            text = L.f("fee_btn_none", cf.name,
                    cf.monthlyFee > 0 ? Util.money(cf.monthlyFee) : "-");
            color = COLOR_NONE;
        } else if (cf.due == 0) {
            text = L.f("fee_btn_clear", cf.name);
            color = COLOR_CLEAR;
        } else {
            text = L.f("fee_btn_due", cf.name, Util.money(cf.due), cf.unpaid);
            color = COLOR_DUE;
        }
        MaterialButton b = mbtn(text, color);
        b.setOnClickListener(v -> {
            Intent i = new Intent(this, ClassFeesActivity.class);
            i.putExtra("class_id", cf.id);
            startActivity(i);
        });
        return b;
    }
}
