package com.schoolhazri.app;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

/**
 * Period check: kisi bhi din ke saare periods. Kaun sa period kis teacher ka tha, kis ne liya,
 * substitute tha ya nahi, aur kaun se periods ki hazri nahi lagi. Line dabao to register khule.
 */
public class PeriodCheckActivity extends BaseActivity {

    private static final int COLOR_TAKEN = 0xFF2E7D32;
    private static final int COLOR_SUBST = 0xFFEF6C00;
    private static final int COLOR_MISSING = 0xFFC62828;

    private String date = DateUtil.today();
    private List<DatabaseHelper.PeriodRow> rows = new ArrayList<>();

    private ListView list;
    private TextView tvDate;
    private TextView tvSummary;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_period_check);
        setTitle(t("pc_title"));
        enableBack();

        tvDate = findViewById(R.id.tvDate);
        tvSummary = findViewById(R.id.tvSummary);
        list = findViewById(R.id.list);
        TextView empty = findViewById(R.id.tvEmpty);
        empty.setText(t("pc_empty"));
        list.setEmptyView(empty);

        findViewById(R.id.btnDatePrev).setOnClickListener(v -> shiftDate(-1));
        findViewById(R.id.btnDateNext).setOnClickListener(v -> shiftDate(1));
        tvDate.setOnClickListener(v -> pickDate());

        list.setOnItemClickListener((parent, view, position, id) -> {
            DatabaseHelper.PeriodRow r = rows.get(position);
            Intent i = new Intent(this, RegisterActivity.class);
            i.putExtra("class_id", r.classId);
            i.putExtra("class_name", r.className);
            i.putExtra("period", r.period);
            i.putExtra("date", date);
            startActivity(i);
        });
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

    private void load() {
        tvDate.setText(L.dateLong(DateUtil.toCal(date)));
        rows = db.getDaySchedule(date);

        int taken = 0;
        int missing = 0;
        int subst = 0;
        List<CharSequence> lines = new ArrayList<>();
        for (DatabaseHelper.PeriodRow r : rows) {
            boolean done = r.hasLog || r.markedCount > 0;
            SpannableStringBuilder sb = new SpannableStringBuilder();
            PdfUtil.append(sb, L.f("pc_line1", r.className, r.period,
                    Util.isEmpty(r.subject) ? "-" : r.subject), true, 1.1f);
            if (!r.scheduled) {
                sb.append("   ").append(L.t("pc_extra"));
            }
            sb.append("\n");
            int start = sb.length();
            int color;
            if (done) {
                taken++;
                String actual = Util.isEmpty(r.actualName) ? "-" : r.actualName;
                if (r.substitute) {
                    subst++;
                    sb.append(L.f("pc_subst", actual,
                            Util.isEmpty(r.schedName) ? "-" : r.schedName));
                    color = COLOR_SUBST;
                } else {
                    sb.append(L.f("pc_taken", actual, r.markedCount));
                    color = COLOR_TAKEN;
                }
            } else {
                missing++;
                sb.append(L.t("pc_not_marked"));
                if (!Util.isEmpty(r.schedName)) {
                    sb.append("   ").append(L.f("pc_sched", r.schedName));
                }
                color = COLOR_MISSING;
            }
            sb.setSpan(new ForegroundColorSpan(color), start, sb.length(),
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            lines.add(sb);
        }
        list.setAdapter(new ArrayAdapter<CharSequence>(this, android.R.layout.simple_list_item_1, lines));
        tvSummary.setText(rows.isEmpty() ? "" : L.f("pc_summary", rows.size(), taken, missing, subst));
    }
}
