package com.schoolhazri.app;

import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;

import java.io.File;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

/** Ek class ke bachchon ki fees: baqaya, mahine ki fees banana, yaad dahani, report. */
public class ClassFeesActivity extends BaseActivity {

    private static final int COLOR_DUE = 0xFFC62828;
    private static final int COLOR_CLEAR = 0xFF2E7D32;
    private static final int COLOR_ADVANCE = 0xFF1565C0;
    private static final int COLOR_NONE = 0xFF757575;

    private long classId;
    private String className = "";
    private List<DatabaseHelper.StudentBalance> rows = new ArrayList<>();

    private ListView list;
    private TextView tvHeader;
    private Button btnSetFee;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_class_fees);
        enableBack();

        classId = getIntent().getLongExtra("class_id", -1);
        DatabaseHelper.SchoolClass sc = db.getSchoolClass(classId);
        if (sc == null) {
            finish();
            return;
        }
        className = sc.name;
        setTitle(L.f("class_fees_title", className));

        tvHeader = findViewById(R.id.tvHeader);
        list = findViewById(R.id.list);
        TextView empty = findViewById(R.id.tvEmpty);
        empty.setText(t("no_students"));
        list.setEmptyView(empty);

        btnSetFee = findViewById(R.id.btnSetFee);
        Button btnGenerate = findViewById(R.id.btnGenerate);
        Button btnReminders = findViewById(R.id.btnReminders);
        Button btnReport = findViewById(R.id.btnReport);
        btnGenerate.setText(t("btn_generate_fees"));
        btnReminders.setText(t("btn_fee_reminders"));
        btnReport.setText(t("btn_fee_report"));

        btnSetFee.setOnClickListener(v -> showSetFeeDialog());
        btnGenerate.setOnClickListener(v -> showGenerateDialog());
        btnReminders.setOnClickListener(v -> showReminders());
        btnReport.setOnClickListener(v -> shareReport());

        list.setOnItemClickListener((parent, view, position, id) -> {
            Intent i = new Intent(this, StudentFeesActivity.class);
            i.putExtra("student_id", rows.get(position).id);
            startActivity(i);
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (classId > 0) {
            load();
        }
    }

    private void load() {
        rows = db.getClassBalances(classId);
        btnSetFee.setText(L.f("btn_set_class_fee", Util.money(db.getClassMonthlyFee(classId))));

        long charged = 0;
        long paid = 0;
        long due = 0;
        List<CharSequence> lines = new ArrayList<>();
        for (DatabaseHelper.StudentBalance b : rows) {
            charged += b.charged;
            paid += b.paid;
            if (b.balance() > 0) {
                due += b.balance();
            }
            SpannableStringBuilder sb = new SpannableStringBuilder();
            String who = Util.isEmpty(b.roll) ? b.name : b.roll + ".  " + b.name;
            PdfUtil.append(sb, who, true, 1.15f);
            if (!Util.isEmpty(b.father)) {
                sb.append("\n").append(b.father);
            }
            sb.append("\n");
            int start = sb.length();
            int color;
            if (b.charged == 0) {
                sb.append(L.t("fee_no_charges"));
                color = COLOR_NONE;
            } else if (b.balance() > 0) {
                sb.append(L.f("fee_due_line", Util.money(b.balance())));
                color = COLOR_DUE;
            } else if (b.balance() < 0) {
                sb.append(L.f("fee_advance_line", Util.money(-b.balance())));
                color = COLOR_ADVANCE;
            } else {
                sb.append(L.t("fee_clear"));
                color = COLOR_CLEAR;
            }
            sb.setSpan(new ForegroundColorSpan(color), start, sb.length(),
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            lines.add(sb);
        }
        list.setAdapter(new ArrayAdapter<CharSequence>(this, android.R.layout.simple_list_item_1, lines));
        tvHeader.setText(L.f("class_fees_header", rows.size(),
                Util.money(charged), Util.money(paid), Util.money(due)));
    }

    // ---------- Class ki mahana fee ----------

    private void showSetFeeDialog() {
        long cur = db.getClassMonthlyFee(classId);
        final EditText et = field(t("fee_amount_hint"), cur > 0 ? String.valueOf(cur) : "");
        et.setInputType(InputType.TYPE_CLASS_NUMBER);
        showDialog(builder()
                .setTitle(t("set_class_fee_title"))
                .setView(box(et))
                .setPositiveButton(t("save"), (d, w) -> {
                    long amount = parseAmount(et.getText().toString());
                    if (amount < 0) {
                        toast(t("fee_amount_invalid"));
                        return;
                    }
                    db.setClassMonthlyFee(classId, amount);
                    toast(t("saved"));
                    load();
                })
                .setNegativeButton(t("cancel"), null));
    }

    /** Khali ho to 0, ghalat ho to -1 */
    static long parseAmount(String text) {
        String s = text == null ? "" : text.trim();
        if (s.isEmpty()) {
            return 0;
        }
        try {
            long v = Long.parseLong(s);
            return v < 0 ? -1 : v;
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    // ---------- Mahine ki fees banana ----------

    private void showGenerateDialog() {
        final String[] yms = new String[3];
        CharSequence[] labels = new CharSequence[3];
        for (int i = 0; i < 3; i++) {
            Calendar c = Calendar.getInstance();
            c.set(Calendar.DAY_OF_MONTH, 1);
            c.add(Calendar.MONTH, i - 1);
            yms[i] = String.format(Locale.US, "%04d-%02d", c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1);
            labels[i] = L.monthName(c.get(Calendar.MONTH)) + " " + c.get(Calendar.YEAR);
        }
        final CharSequence[] fl = labels;
        showDialog(builder()
                .setTitle(t("generate_title"))
                .setItems(labels, (d, which) -> {
                    String label = fl[which].toString();
                    if (db.getClassMonthlyFee(classId) <= 0 && !anyOverride()) {
                        toast(t("fee_set_first"));
                        return;
                    }
                    int n = db.generateMonthlyCharges(classId, yms[which],
                            L.f("fee_monthly_title", label));
                    toast(n == 0 ? L.f("fee_already", label) : L.f("fee_generated", n, label));
                    load();
                })
                .setNegativeButton(t("cancel"), null));
    }

    private boolean anyOverride() {
        for (DatabaseHelper.StudentBalance b : rows) {
            if (db.getFeeOverride(b.id) > 0) {
                return true;
            }
        }
        return false;
    }

    // ---------- Yaad dahani ----------

    static String reminderMessage(BaseActivity a, String student, long due) {
        String school = Prefs.school(a);
        String head = Util.isEmpty(school) ? "" : school + "\n\n";
        return head + L.f("fee_remind_msg", student, Util.money(due));
    }

    private void showReminders() {
        List<String[]> items = new ArrayList<>();
        for (DatabaseHelper.StudentBalance b : rows) {
            if (b.balance() > 0) {
                items.add(new String[]{b.name + " - " + Util.money(b.balance()), b.phone,
                        reminderMessage(this, b.name, b.balance())});
            }
        }
        if (items.isEmpty()) {
            toast(t("fee_no_dues"));
            return;
        }
        showSendList(L.f("fee_remind_title", items.size()), items);
    }

    // ---------- Class ki report (PDF) ----------

    private void shareReport() {
        SpannableStringBuilder sb = new SpannableStringBuilder();
        String school = Prefs.school(this);
        if (!Util.isEmpty(school)) {
            PdfUtil.append(sb, school + "\n", true, 1.5f);
        }
        PdfUtil.append(sb, L.f("fee_report_title", className) + "\n", true, 1.3f);
        PdfUtil.append(sb, L.dateShort(DateUtil.today()) + "\n\n", false, 1f);

        long charged = 0;
        long paid = 0;
        long due = 0;
        for (DatabaseHelper.StudentBalance b : rows) {
            charged += b.charged;
            paid += b.paid;
            if (b.balance() > 0) {
                due += b.balance();
            }
            String who = Util.isEmpty(b.roll) ? b.name : b.roll + ". " + b.name;
            PdfUtil.append(sb, who + "\n", true, 1f);
            PdfUtil.append(sb, "    " + L.f("fee_report_line", Util.money(b.charged),
                    Util.money(b.paid), Util.money(b.balance())) + "\n", false, 1f);
        }
        PdfUtil.append(sb, "\n" + L.f("class_fees_header", rows.size(),
                Util.money(charged), Util.money(paid), Util.money(due)) + "\n", true, 1f);

        File f = PdfUtil.makeFile(this, "FeeReport_" + className, sb);
        if (f == null) {
            toast(t("pdf_failed"));
        } else {
            PdfUtil.share(this, f);
        }
    }
}
