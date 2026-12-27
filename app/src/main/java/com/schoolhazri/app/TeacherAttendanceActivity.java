package com.schoolhazri.app;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ListView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Teachers ki roz ki hazri. Jo teacher absent ya chhutti par ho uske periods ("substitute chahiye") neeche dikhte hain. */
public class TeacherAttendanceActivity extends BaseActivity {

    private static final int COLOR_PRESENT = 0xFF2E7D32;
    private static final int COLOR_ABSENT = 0xFFC62828;
    private static final int COLOR_LEAVE = 0xFFEF6C00;

    private String date = DateUtil.today();
    private List<DatabaseHelper.Teacher> teachers = new ArrayList<>();

    private ListView list;
    private TextView tvDate;
    private TextView tvSummary;
    private TextView tvNeedSub;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_teacher_att);
        setTitle(t("tatt_title"));
        enableBack();

        tvDate = findViewById(R.id.tvDate);
        tvSummary = findViewById(R.id.tvSummary);
        tvNeedSub = findViewById(R.id.tvNeedSub);
        list = findViewById(R.id.list);
        TextView empty = findViewById(R.id.tvEmpty);
        empty.setText(t("no_teachers"));
        list.setEmptyView(empty);

        Button btnMarkAll = findViewById(R.id.btnMarkAll);
        btnMarkAll.setText(t("tatt_mark_all"));
        btnMarkAll.setOnClickListener(v -> {
            db.markAllTeachersPresent(date);
            load();
        });

        findViewById(R.id.btnDatePrev).setOnClickListener(v -> shiftDate(-1));
        findViewById(R.id.btnDateNext).setOnClickListener(v -> shiftDate(1));
        tvDate.setOnClickListener(v -> pickDate());

        list.setOnItemClickListener((parent, view, position, id) ->
                showStatusDialog(teachers.get(position)));
    }

    @Override
    protected void onResume() {
        super.onResume();
        load();
    }

    private void shiftDate(int days) {
        String nd = DateUtil.shift(date, days);
        if (nd.compareTo(DateUtil.today()) > 0) {
            toast(t("future_date"));
            return;
        }
        date = nd;
        load();
    }

    private void pickDate() {
        Calendar cal = DateUtil.toCal(date);
        DatePickerDialog dlg = new DatePickerDialog(this, (view, y, m, d) -> {
            String picked = String.format(Locale.US, "%04d-%02d-%02d", y, m + 1, d);
            if (picked.compareTo(DateUtil.today()) > 0) {
                toast(t("future_date"));
                return;
            }
            date = picked;
            load();
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH));
        dlg.getDatePicker().setMaxDate(System.currentTimeMillis());
        dlg.show();
    }

    private void showStatusDialog(final DatabaseHelper.Teacher th) {
        CharSequence[] items = {t("st_present"), t("st_absent"), t("st_leave"), t("tatt_clear")};
        showDialog(builder()
                .setTitle(th.name)
                .setItems(items, (d, which) -> {
                    if (which == 0) {
                        db.setTeacherStatus(th.id, date, DatabaseHelper.PRESENT);
                    } else if (which == 1) {
                        db.setTeacherStatus(th.id, date, DatabaseHelper.ABSENT);
                    } else if (which == 2) {
                        db.setTeacherStatus(th.id, date, DatabaseHelper.LEAVE);
                    } else {
                        db.clearTeacherStatus(th.id, date);
                    }
                    load();
                })
                .setNegativeButton(t("cancel"), null));
    }

    private void load() {
        tvDate.setText(L.dateLong(DateUtil.toCal(date)));
        teachers = db.getTeachers();
        Map<Long, Integer> st = db.getTeacherStatuses(date);
        int day = DateUtil.toCal(date).get(Calendar.DAY_OF_WEEK);

        int p = 0;
        int a = 0;
        int l = 0;
        List<CharSequence> rows = new ArrayList<>();
        StringBuilder need = new StringBuilder();

        for (DatabaseHelper.Teacher th : teachers) {
            Integer status = st.get(th.id);
            SpannableStringBuilder sb = new SpannableStringBuilder();
            PdfUtil.append(sb, th.name, true, 1.2f);
            sb.append("\n");
            int start = sb.length();
            if (status == null) {
                sb.append(L.t("st_none"));
            } else {
                sb.append(L.statusName(status));
                int color = status == DatabaseHelper.PRESENT ? COLOR_PRESENT
                        : status == DatabaseHelper.ABSENT ? COLOR_ABSENT : COLOR_LEAVE;
                sb.setSpan(new ForegroundColorSpan(color), start, sb.length(),
                        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                if (status == DatabaseHelper.PRESENT) {
                    p++;
                } else if (status == DatabaseHelper.ABSENT) {
                    a++;
                } else {
                    l++;
                }
                if (status != DatabaseHelper.PRESENT) {
                    List<DatabaseHelper.PeriodRow> periods = db.getPeriodsOfTeacher(th.id, day);
                    if (!periods.isEmpty()) {
                        StringBuilder pl = new StringBuilder();
                        for (DatabaseHelper.PeriodRow r : periods) {
                            if (pl.length() > 0) {
                                pl.append(", ");
                            }
                            pl.append(L.f("tatt_period_item", r.period, r.className));
                        }
                        need.append("\n").append(L.f("tatt_need_line", th.name, pl.toString()));
                    }
                }
            }
            rows.add(sb);
        }
        list.setAdapter(new ArrayAdapter<CharSequence>(this, android.R.layout.simple_list_item_1, rows));

        int pending = Math.max(0, teachers.size() - p - a - l);
        tvSummary.setText(teachers.isEmpty() ? "" : L.f("tatt_summary", p, a, l, pending));

        if (need.length() > 0) {
            tvNeedSub.setText(t("tatt_need_sub") + need);
            tvNeedSub.setVisibility(View.VISIBLE);
        } else {
            tvNeedSub.setVisibility(View.GONE);
        }
    }
}
