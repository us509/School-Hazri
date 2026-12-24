package com.schoolhazri.app;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;

import java.util.Calendar;
import java.util.List;
import java.util.Locale;

/** Naya notice, date sheet ya paper ki maloomat likhna (ya purana badalna). */
public class NoticeEditActivity extends BaseActivity {

    private long noticeId = -1;
    private int kind = 0;
    private long classId = -1;
    private String date = DateUtil.today();

    private Button btnKind;
    private Button btnTarget;
    private Button btnDate;
    private Button btnAddLine;
    private EditText etTitle;
    private EditText etBody;
    private List<DatabaseHelper.SchoolClass> classes;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_notice_edit);
        enableBack();

        classes = db.getClasses();
        btnKind = findViewById(R.id.btnKind);
        btnTarget = findViewById(R.id.btnTarget);
        btnDate = findViewById(R.id.btnDate);
        btnAddLine = findViewById(R.id.btnAddLine);
        etTitle = findViewById(R.id.etTitle);
        etBody = findViewById(R.id.etBody);
        Button btnSave = findViewById(R.id.btnSave);

        etTitle.setHint(t("notice_title_hint"));
        etBody.setHint(t("notice_body_hint"));
        btnAddLine.setText(t("btn_add_paper_line"));
        btnSave.setText(t("save"));

        noticeId = getIntent().getLongExtra("notice_id", -1);
        if (noticeId > 0) {
            DatabaseHelper.Notice n = db.getNotice(noticeId);
            if (n == null) {
                finish();
                return;
            }
            kind = n.kind;
            classId = n.classId;
            date = n.date;
            etTitle.setText(n.title);
            etBody.setText(n.body);
            setTitle(t("notice_edit_title"));
        } else {
            noticeId = -1;
            setTitle(t("notice_new_title"));
        }
        refreshButtons();

        btnKind.setOnClickListener(v -> showKindDialog());
        btnTarget.setOnClickListener(v -> showTargetDialog());
        btnDate.setOnClickListener(v -> pickDate(date, picked -> {
            date = picked;
            refreshButtons();
        }));
        btnAddLine.setOnClickListener(v -> showPaperLineDialog());
        btnSave.setOnClickListener(v -> save());
    }

    private void refreshButtons() {
        btnKind.setText(L.f("notice_kind_btn", NoticesActivity.kindName(kind)));
        String target = t("notice_for_all");
        for (DatabaseHelper.SchoolClass c : classes) {
            if (c.id == classId) {
                target = L.f("notice_for_class", c.name);
            }
        }
        btnTarget.setText(L.f("notice_target_btn", target));
        btnDate.setText(L.f("notice_date_btn", L.dateShort(date)));
    }

    private void showKindDialog() {
        CharSequence[] items = {NoticesActivity.kindName(0), NoticesActivity.kindName(1),
                NoticesActivity.kindName(2)};
        showDialog(builder()
                .setTitle(t("notice_kind_title"))
                .setSingleChoiceItems(items, kind, (d, which) -> {
                    kind = which;
                    d.dismiss();
                    refreshButtons();
                })
                .setNegativeButton(t("cancel"), null));
    }

    private void showTargetDialog() {
        CharSequence[] items = new CharSequence[classes.size() + 1];
        items[0] = t("notice_for_all");
        int checked = 0;
        for (int i = 0; i < classes.size(); i++) {
            items[i + 1] = classes.get(i).name;
            if (classes.get(i).id == classId) {
                checked = i + 1;
            }
        }
        showDialog(builder()
                .setTitle(t("notice_target_title"))
                .setSingleChoiceItems(items, checked, (d, which) -> {
                    classId = which == 0 ? -1 : classes.get(which - 1).id;
                    d.dismiss();
                    refreshButtons();
                })
                .setNegativeButton(t("cancel"), null));
    }

    private interface DatePicked {
        void onPicked(String iso);
    }

    private void pickDate(String current, final DatePicked cb) {
        Calendar cal = DateUtil.toCal(current);
        new DatePickerDialog(this, (view, y, m, d) ->
                cb.onPicked(String.format(Locale.US, "%04d-%02d-%02d", y, m + 1, d)),
                cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show();
    }

    /** Date sheet ki ek line: tareekh, subject, waqt. Body mein neeche jud jati hai. */
    private void showPaperLineDialog() {
        final String[] lineDate = {DateUtil.today()};
        final Button btnPick = new Button(this);
        btnPick.setAllCaps(false);
        btnPick.setText(L.dateShort(lineDate[0]));
        btnPick.setOnClickListener(v -> pickDate(lineDate[0], picked -> {
            lineDate[0] = picked;
            btnPick.setText(L.dateShort(picked));
        }));
        final EditText etSubject = field(t("paper_subject_hint"), "");
        final EditText etTime = field(t("paper_time_hint"), "");

        showDialog(builder()
                .setTitle(t("btn_add_paper_line"))
                .setView(box(btnPick, etSubject, etTime))
                .setPositiveButton(t("save"), (d, w) -> {
                    String subject = etSubject.getText().toString().trim();
                    if (subject.isEmpty()) {
                        toast(t("paper_subject_required"));
                        return;
                    }
                    String time = etTime.getText().toString().trim();
                    String line = L.dateShort(lineDate[0]) + " - " + subject
                            + (time.isEmpty() ? "" : " - " + time);
                    String body = etBody.getText().toString();
                    if (!body.isEmpty() && !body.endsWith("\n")) {
                        body += "\n";
                    }
                    etBody.setText(body + line + "\n");
                    etBody.setSelection(etBody.getText().length());
                })
                .setNegativeButton(t("cancel"), null));
    }

    private void save() {
        String title = etTitle.getText().toString().trim();
        if (title.isEmpty()) {
            toast(t("notice_title_required"));
            return;
        }
        DatabaseHelper.Notice n = new DatabaseHelper.Notice();
        n.id = noticeId;
        n.kind = kind;
        n.classId = classId;
        n.date = date;
        n.title = title;
        n.body = etBody.getText().toString();
        db.saveNotice(n);
        toast(t("saved"));
        finish();
    }
}
