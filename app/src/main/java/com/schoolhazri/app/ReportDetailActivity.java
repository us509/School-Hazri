package com.schoolhazri.app;

import android.os.Bundle;
import android.text.SpannableStringBuilder;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.Spinner;
import android.widget.TextView;

import java.io.File;
import java.util.Calendar;
import java.util.List;

public class ReportDetailActivity extends BaseActivity {

    private DatabaseHelper.Student st;
    private int rangeIdx = 0;
    private String from = "";
    private String to = "";
    private DatabaseHelper.Counts counts = new DatabaseHelper.Counts();
    private List<DatabaseHelper.Rec> recs;

    private TextView tvStats;
    private TextView tvRecs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_report_detail);
        enableBack();
        setTitle(t("report_title"));

        long studentId = getIntent().getLongExtra("student_id", -1);
        st = db.getStudent(studentId);
        if (st == null) {
            finish();
            return;
        }

        TextView tvName = findViewById(R.id.tvStudentName);
        TextView tvInfo = findViewById(R.id.tvStudentInfo);
        tvStats = findViewById(R.id.tvStats);
        tvRecs = findViewById(R.id.tvRecs);
        Spinner sp = findViewById(R.id.spRange);
        Button btnWa = findViewById(R.id.btnWa);
        Button btnPdf = findViewById(R.id.btnPdf);

        tvName.setText(st.name);
        String info = L.f("rpt_class", st.className);
        if (!Util.isEmpty(st.roll)) {
            info += "   |   " + t("f_roll") + ": " + st.roll;
        }
        if (!Util.isEmpty(st.father)) {
            info += "\n" + L.f("father_label", st.father);
        }
        tvInfo.setText(info);

        btnWa.setText(t("btn_send_wa"));
        btnPdf.setText(t("btn_send_pdf"));

        String[] ranges = {t("range_this_month"), t("range_last_month"), t("range_all")};
        ArrayAdapter<String> ad = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, ranges);
        ad.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        sp.setAdapter(ad);
        sp.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                rangeIdx = position;
                compute();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        btnWa.setOnClickListener(v -> Util.openWhatsApp(this, st.phone, buildMessage()));
        btnPdf.setOnClickListener(v -> makePdf());

        compute();
    }

    // ---------- Hisab ----------

    private void compute() {
        Calendar now = Calendar.getInstance();
        if (rangeIdx == 0) {
            String[] r = DateUtil.monthRange(now.get(Calendar.YEAR), now.get(Calendar.MONTH));
            from = r[0];
            to = r[1];
        } else if (rangeIdx == 1) {
            now.add(Calendar.MONTH, -1);
            String[] r = DateUtil.monthRange(now.get(Calendar.YEAR), now.get(Calendar.MONTH));
            from = r[0];
            to = r[1];
        } else {
            from = "0000-01-01";
            to = "9999-12-31";
        }

        counts = db.getCounts(st.id, from, to);
        recs = db.getRecords(st.id, from, to);

        if (counts.total() == 0) {
            tvStats.setText(t("no_records"));
            tvRecs.setText("");
        } else {
            tvStats.setText(statsText());
            StringBuilder b = new StringBuilder();
            appendDates(b, "rec_absent_dates", DatabaseHelper.ABSENT);
            b.append("\n");
            appendDates(b, "rec_leave_dates", DatabaseHelper.LEAVE);
            tvRecs.setText(b.toString());
        }
    }

    private String statsText() {
        return L.f("stats_line", counts.present, counts.absent, counts.leave,
                counts.total(), counts.percent());
    }

    private String rangeLabel() {
        if (rangeIdx == 2) {
            return L.t("range_all");
        }
        Calendar c = DateUtil.toCal(from);
        return L.monthName(c.get(Calendar.MONTH)) + " " + c.get(Calendar.YEAR);
    }

    private String recLine(DatabaseHelper.Rec r) {
        String line = L.dateShort(r.date);
        if (!Util.isEmpty(r.markedBy)) {
            line += "  (" + L.f("rec_by", r.markedBy) + ")";
        }
        return line;
    }

    private void appendDates(StringBuilder b, String headKey, int status) {
        b.append(L.t(headKey)).append("\n");
        boolean any = false;
        for (DatabaseHelper.Rec r : recs) {
            if (r.status == status) {
                b.append("- ").append(recLine(r)).append("\n");
                any = true;
            }
        }
        if (!any) {
            b.append("- ").append(L.t("rec_none")).append("\n");
        }
    }

    // ---------- WhatsApp text ----------

    private String buildMessage() {
        StringBuilder b = new StringBuilder();
        b.append(L.t("wa_report_head")).append("\n");
        b.append(L.f("rpt_student", st.name)).append("\n");
        b.append(L.f("rpt_class", st.className)).append("\n");
        b.append(L.f("rpt_period", rangeLabel())).append("\n\n");

        if (counts.total() == 0) {
            b.append(L.t("no_records"));
        } else {
            b.append(statsText()).append("\n\n");
            appendDates(b, "rec_absent_dates", DatabaseHelper.ABSENT);
            b.append("\n");
            appendDates(b, "rec_leave_dates", DatabaseHelper.LEAVE);
        }

        String school = Prefs.school(this);
        if (!Util.isEmpty(school)) {
            b.append("\n- ").append(school);
        }

        String text = b.toString();
        if (text.length() > 1500) {
            // WhatsApp ke link mein bohot lamba text nahi chalta
            text = text.substring(0, 1500) + "...";
        }
        return text;
    }

    // ---------- PDF ----------

    private void makePdf() {
        SpannableStringBuilder sb = new SpannableStringBuilder();
        String school = Prefs.school(this);
        if (!Util.isEmpty(school)) {
            PdfUtil.append(sb, school + "\n", true, 1.5f);
        }
        PdfUtil.append(sb, L.t("pdf_title") + "\n\n", true, 1.2f);
        PdfUtil.append(sb, L.f("rpt_student", st.name) + "\n", true, 1f);
        if (!Util.isEmpty(st.father)) {
            PdfUtil.append(sb, L.f("father_label", st.father) + "\n", false, 1f);
        }
        PdfUtil.append(sb, L.f("rpt_class", st.className)
                + (Util.isEmpty(st.roll) ? "" : "   |   " + t("f_roll") + ": " + st.roll) + "\n", false, 1f);
        PdfUtil.append(sb, L.f("rpt_period", rangeLabel()) + "\n\n", false, 1f);

        if (counts.total() == 0) {
            PdfUtil.append(sb, L.t("no_records") + "\n", false, 1f);
        } else {
            PdfUtil.append(sb, statsText() + "\n\n", true, 1f);
            PdfUtil.append(sb, L.t("rec_detail") + "\n", true, 1f);
            for (DatabaseHelper.Rec r : recs) {
                PdfUtil.append(sb, recLine(r) + " - " + L.statusName(r.status) + "\n", false, 1f);
            }
        }

        File f = PdfUtil.makeFile(this, "Report_" + st.name, sb);
        if (f == null) {
            toast(t("pdf_failed"));
        } else {
            PdfUtil.share(this, f);
        }
    }
}
