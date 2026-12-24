package com.schoolhazri.app;

import android.os.Bundle;
import android.text.SpannableStringBuilder;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.TextView;

import java.io.File;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

public class MonthlyReportActivity extends BaseActivity {

    private long classId;
    private String className = "";
    private int year;
    private int month0;
    private List<DatabaseHelper.MonthRow> rows = new ArrayList<>();

    private TextView tvMonth;
    private TextView tvEmpty;
    private ListView list;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_monthly);
        enableBack();

        classId = getIntent().getLongExtra("class_id", -1);
        String cn = getIntent().getStringExtra("class_name");
        className = cn == null ? "" : cn;
        setTitle(className + " - " + t("monthly_title"));

        Calendar now = Calendar.getInstance();
        year = now.get(Calendar.YEAR);
        month0 = now.get(Calendar.MONTH);

        tvMonth = findViewById(R.id.tvMonth);
        tvEmpty = findViewById(R.id.tvEmpty);
        list = findViewById(R.id.list);
        ((TextView) findViewById(R.id.tvLegend)).setText(t("monthly_legend"));
        TextView btnPdf = findViewById(R.id.btnMonthlyPdf);
        btnPdf.setText(t("btn_send_pdf"));
        tvEmpty.setText(t("no_students"));
        list.setEmptyView(tvEmpty);

        findViewById(R.id.btnMonthPrev).setOnClickListener(v -> shiftMonth(-1));
        findViewById(R.id.btnMonthNext).setOnClickListener(v -> shiftMonth(1));
        btnPdf.setOnClickListener(v -> makePdf());

        load();
    }

    private void shiftMonth(int delta) {
        month0 += delta;
        if (month0 < 0) {
            month0 = 11;
            year--;
        } else if (month0 > 11) {
            month0 = 0;
            year++;
        }
        load();
    }

    private String rowText(DatabaseHelper.MonthRow r) {
        return L.f("monthly_row", Util.isEmpty(r.roll) ? "-" : r.roll, r.name,
                r.counts.present, r.counts.absent, r.counts.leave, r.counts.percent());
    }

    private void load() {
        tvMonth.setText(L.monthName(month0) + " " + year);
        String[] range = DateUtil.monthRange(year, month0);
        rows = db.getMonthRows(classId, range[0], range[1]);

        List<String> lines = new ArrayList<>();
        for (DatabaseHelper.MonthRow r : rows) {
            lines.add(rowText(r));
        }
        list.setAdapter(new ArrayAdapter<String>(this, android.R.layout.simple_list_item_1, lines));
    }

    private void makePdf() {
        if (rows.isEmpty()) {
            toast(t("no_students"));
            return;
        }
        SpannableStringBuilder sb = new SpannableStringBuilder();
        String school = Prefs.school(this);
        if (!Util.isEmpty(school)) {
            PdfUtil.append(sb, school + "\n", true, 1.5f);
        }
        PdfUtil.append(sb, L.t("monthly_pdf_title") + "\n\n", true, 1.2f);
        PdfUtil.append(sb, L.f("rpt_class", className) + "\n", true, 1f);
        PdfUtil.append(sb, L.f("rpt_period", L.monthName(month0) + " " + year) + "\n", false, 1f);
        PdfUtil.append(sb, L.t("monthly_legend") + "\n\n", false, 1f);
        for (DatabaseHelper.MonthRow r : rows) {
            PdfUtil.append(sb, rowText(r) + "\n", false, 1f);
        }

        File f = PdfUtil.makeFile(this, "Monthly_" + className + "_" + year + "_" + (month0 + 1), sb);
        if (f == null) {
            toast(t("pdf_failed"));
        } else {
            PdfUtil.share(this, f);
        }
    }
}
