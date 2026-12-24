package com.schoolhazri.app;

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
import java.util.Collections;
import java.util.List;

/** Ek bachche ki fees: kharcha aur jama ki list, payment lena, raseed (PDF ya WhatsApp), yaad dahani. */
public class StudentFeesActivity extends BaseActivity {

    private static final int COLOR_CHARGE = 0xFFC62828;
    private static final int COLOR_PAYMENT = 0xFF2E7D32;

    private long studentId;
    private DatabaseHelper.Student st;
    private List<DatabaseHelper.LedgerEntry> ledger = new ArrayList<>();

    private ListView list;
    private TextView tvInfo;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_student_fees);
        enableBack();

        studentId = getIntent().getLongExtra("student_id", -1);
        st = db.getStudent(studentId);
        if (st == null) {
            finish();
            return;
        }
        setTitle(st.name);

        tvInfo = findViewById(R.id.tvInfo);
        list = findViewById(R.id.list);
        TextView empty = findViewById(R.id.tvEmpty);
        empty.setText(t("fee_ledger_empty"));
        list.setEmptyView(empty);

        Button btnPay = findViewById(R.id.btnPay);
        Button btnCharge = findViewById(R.id.btnCharge);
        Button btnConcession = findViewById(R.id.btnConcession);
        Button btnRemind = findViewById(R.id.btnRemind);
        btnPay.setText(t("btn_receive_payment"));
        btnCharge.setText(t("btn_add_charge"));
        btnConcession.setText(t("btn_concession"));
        btnRemind.setText(t("btn_fee_remind_one"));

        btnPay.setOnClickListener(v -> showPayDialog());
        btnCharge.setOnClickListener(v -> showChargeDialog());
        btnConcession.setOnClickListener(v -> showConcessionDialog());
        btnRemind.setOnClickListener(v -> remindOne());

        list.setOnItemClickListener((parent, view, position, id) -> {
            DatabaseHelper.LedgerEntry e = ledger.get(position);
            if (e.payment) {
                showPaymentActions(e.id);
            } else {
                confirmDeleteCharge(e);
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (st != null) {
            load();
        }
    }

    private long balance() {
        long[] t = db.getStudentTotals(studentId);
        return t[0] - t[1];
    }

    private void load() {
        long[] totals = db.getStudentTotals(studentId);
        long bal = totals[0] - totals[1];
        long monthly = db.getStudentMonthlyFee(studentId);
        long ov = db.getFeeOverride(studentId);

        StringBuilder sb = new StringBuilder();
        sb.append(st.name);
        if (!Util.isEmpty(st.father)) {
            sb.append("  (").append(st.father).append(")");
        }
        sb.append("\n").append(L.f("fee_info_class", st.className));
        sb.append("\n").append(L.f("fee_info_monthly", Util.money(monthly)));
        if (ov >= 0) {
            sb.append("  ").append(t("fee_concession_tag"));
        }
        sb.append("\n").append(L.f("fee_info_totals", Util.money(totals[0]), Util.money(totals[1])));
        sb.append("\n");
        if (bal > 0) {
            sb.append(L.f("fee_due_line", Util.money(bal)));
        } else if (bal < 0) {
            sb.append(L.f("fee_advance_line", Util.money(-bal)));
        } else {
            sb.append(t("fee_clear"));
        }
        tvInfo.setText(sb.toString());

        ledger = db.getLedger(studentId);
        Collections.reverse(ledger); // naya sab se upar
        List<CharSequence> rows = new ArrayList<>();
        for (DatabaseHelper.LedgerEntry e : ledger) {
            SpannableStringBuilder row = new SpannableStringBuilder();
            row.append(L.dateShort(e.date)).append("\n");
            if (e.payment) {
                PdfUtil.append(row, L.f("fee_row_payment", e.id), true, 1f);
            } else {
                PdfUtil.append(row, e.title, true, 1f);
            }
            row.append("\n");
            int start = row.length();
            if (e.payment) {
                row.append("+ ").append(Util.money(e.amount));
                if (!Util.isEmpty(e.note)) {
                    row.append("   ").append(e.note);
                }
            } else {
                row.append("- ").append(Util.money(e.amount));
            }
            row.setSpan(new ForegroundColorSpan(e.payment ? COLOR_PAYMENT : COLOR_CHARGE),
                    start, row.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            rows.add(row);
        }
        list.setAdapter(new ArrayAdapter<CharSequence>(this, android.R.layout.simple_list_item_1, rows));
    }

    // ---------- Payment lena ----------

    private void showPayDialog() {
        long bal = balance();
        final EditText etAmount = field(t("fee_amount_hint"), bal > 0 ? String.valueOf(bal) : "");
        etAmount.setInputType(InputType.TYPE_CLASS_NUMBER);
        final EditText etNote = field(t("fee_note_hint"), "");
        showDialog(builder()
                .setTitle(t("btn_receive_payment"))
                .setView(box(etAmount, etNote))
                .setPositiveButton(t("save"), (d, w) -> {
                    long amount = ClassFeesActivity.parseAmount(etAmount.getText().toString());
                    if (amount <= 0) {
                        toast(t("fee_amount_invalid"));
                        return;
                    }
                    long id = db.addPayment(studentId, DateUtil.today(), amount,
                            etNote.getText().toString().trim(), Prefs.teacher(this));
                    toast(t("saved"));
                    load();
                    if (id > 0) {
                        showPaymentActions(id);
                    }
                })
                .setNegativeButton(t("cancel"), null));
    }

    /** Raseed ke options: PDF, WhatsApp, ya payment mita do. */
    private void showPaymentActions(final long paymentId) {
        CharSequence[] items = {t("receipt_pdf"), t("receipt_whatsapp"), t("delete")};
        showDialog(builder()
                .setTitle(L.f("receipt_title", paymentId))
                .setItems(items, (d, which) -> {
                    DatabaseHelper.LedgerEntry p = db.getPayment(paymentId);
                    if (p == null) {
                        return;
                    }
                    if (which == 0) {
                        shareReceiptPdf(p);
                    } else if (which == 1) {
                        Util.openWhatsApp(this, st.phone, receiptText(p));
                    } else {
                        confirmDeletePayment(p);
                    }
                })
                .setNegativeButton(t("close"), null));
    }

    private String receiptText(DatabaseHelper.LedgerEntry p) {
        long after = db.getBalanceAfterPayment(p);
        StringBuilder sb = new StringBuilder();
        String school = Prefs.school(this);
        if (!Util.isEmpty(school)) {
            sb.append(school).append("\n");
        }
        sb.append(t("receipt_heading")).append("\n\n");
        sb.append(L.f("receipt_no", p.id)).append("\n");
        sb.append(L.f("receipt_date", L.dateShort(p.date))).append("\n");
        sb.append(L.f("receipt_student", st.name)).append("\n");
        if (!Util.isEmpty(st.father)) {
            sb.append(L.f("receipt_father", st.father)).append("\n");
        }
        sb.append(L.f("receipt_class", st.className)).append("\n");
        sb.append(L.f("receipt_amount", Util.money(p.amount))).append("\n");
        if (!Util.isEmpty(p.note)) {
            sb.append(L.f("receipt_note", p.note)).append("\n");
        }
        sb.append(after > 0 ? L.f("receipt_balance", Util.money(after)) : t("receipt_clear")).append("\n");
        if (!Util.isEmpty(p.by)) {
            sb.append(L.f("receipt_by", p.by)).append("\n");
        }
        sb.append("\n").append(t("receipt_thanks"));
        return sb.toString();
    }

    private void shareReceiptPdf(DatabaseHelper.LedgerEntry p) {
        long after = db.getBalanceAfterPayment(p);
        SpannableStringBuilder sb = new SpannableStringBuilder();
        String school = Prefs.school(this);
        if (!Util.isEmpty(school)) {
            PdfUtil.append(sb, school + "\n", true, 1.6f);
        }
        PdfUtil.append(sb, t("receipt_heading") + "\n\n", true, 1.3f);
        PdfUtil.append(sb, L.f("receipt_no", p.id) + "\n", true, 1.1f);
        PdfUtil.append(sb, L.f("receipt_date", L.dateShort(p.date)) + "\n", false, 1.1f);
        PdfUtil.append(sb, L.f("receipt_student", st.name) + "\n", false, 1.1f);
        if (!Util.isEmpty(st.father)) {
            PdfUtil.append(sb, L.f("receipt_father", st.father) + "\n", false, 1.1f);
        }
        PdfUtil.append(sb, L.f("receipt_class", st.className) + "\n\n", false, 1.1f);
        PdfUtil.append(sb, L.f("receipt_amount", Util.money(p.amount)) + "\n", true, 1.3f);
        if (!Util.isEmpty(p.note)) {
            PdfUtil.append(sb, L.f("receipt_note", p.note) + "\n", false, 1.1f);
        }
        PdfUtil.append(sb, (after > 0 ? L.f("receipt_balance", Util.money(after)) : t("receipt_clear"))
                + "\n", false, 1.1f);
        if (!Util.isEmpty(p.by)) {
            PdfUtil.append(sb, L.f("receipt_by", p.by) + "\n", false, 1.1f);
        }
        PdfUtil.append(sb, "\n" + t("receipt_thanks") + "\n", false, 1f);

        File f = PdfUtil.makeFile(this, "Receipt_" + p.id, sb);
        if (f == null) {
            toast(t("pdf_failed"));
        } else {
            PdfUtil.share(this, f);
        }
    }

    private void confirmDeletePayment(final DatabaseHelper.LedgerEntry p) {
        showDialog(builder()
                .setTitle(t("sure"))
                .setMessage(L.f("fee_confirm_del_payment", p.id, Util.money(p.amount)))
                .setPositiveButton(t("delete"), (d, w) -> {
                    db.deletePayment(p.id);
                    load();
                })
                .setNegativeButton(t("cancel"), null));
    }

    private void confirmDeleteCharge(final DatabaseHelper.LedgerEntry c) {
        showDialog(builder()
                .setTitle(t("sure"))
                .setMessage(L.f("fee_confirm_del_charge", c.title, Util.money(c.amount)))
                .setPositiveButton(t("delete"), (d, w) -> {
                    db.deleteCharge(c.id);
                    load();
                })
                .setNegativeButton(t("cancel"), null));
    }

    // ---------- Alag se charge (imtehan fee, kitaben, daakhla) ----------

    private void showChargeDialog() {
        final EditText etTitle = field(t("fee_charge_title_hint"), "");
        final EditText etAmount = field(t("fee_amount_hint"), "");
        etAmount.setInputType(InputType.TYPE_CLASS_NUMBER);
        showDialog(builder()
                .setTitle(t("btn_add_charge"))
                .setView(box(etTitle, etAmount))
                .setPositiveButton(t("save"), (d, w) -> {
                    String title = etTitle.getText().toString().trim();
                    long amount = ClassFeesActivity.parseAmount(etAmount.getText().toString());
                    if (title.isEmpty() || amount <= 0) {
                        toast(t("fee_charge_invalid"));
                        return;
                    }
                    db.addCharge(studentId, title, amount, DateUtil.today());
                    toast(t("saved"));
                    load();
                })
                .setNegativeButton(t("cancel"), null));
    }

    // ---------- Is bachche ki alag (kam) mahana fee ----------

    private void showConcessionDialog() {
        long ov = db.getFeeOverride(studentId);
        final EditText et = field(L.f("fee_concession_hint",
                Util.money(db.getClassMonthlyFee(st.classId))), ov >= 0 ? String.valueOf(ov) : "");
        et.setInputType(InputType.TYPE_CLASS_NUMBER);
        showDialog(builder()
                .setTitle(t("btn_concession"))
                .setMessage(t("fee_concession_msg"))
                .setView(box(et))
                .setPositiveButton(t("save"), (d, w) -> {
                    String text = et.getText().toString().trim();
                    if (text.isEmpty()) {
                        db.setFeeOverride(studentId, -1);
                    } else {
                        long amount = ClassFeesActivity.parseAmount(text);
                        if (amount < 0) {
                            toast(t("fee_amount_invalid"));
                            return;
                        }
                        db.setFeeOverride(studentId, amount);
                    }
                    toast(t("saved"));
                    load();
                })
                .setNegativeButton(t("cancel"), null));
    }

    private void remindOne() {
        long bal = balance();
        if (bal <= 0) {
            toast(t("fee_no_dues"));
            return;
        }
        Util.openWhatsApp(this, st.phone, ClassFeesActivity.reminderMessage(this, st.name, bal));
    }
}
