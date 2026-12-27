package com.schoolhazri.app;

import android.os.Bundle;
import android.text.InputType;
import android.text.SpannableStringBuilder;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/** Setting > Teachers: teachers ki list, naya teacher, badalna, mitana. */
public class TeachersActivity extends BaseActivity {

    private ListView list;
    private List<DatabaseHelper.Teacher> teachers = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_list_actions);
        setTitle(t("teachers_title"));
        enableBack();

        Button btnAdd = findViewById(R.id.btnTop1);
        btnAdd.setText(t("btn_add_teacher"));
        btnAdd.setOnClickListener(v -> showTeacherDialog(null));

        list = findViewById(R.id.list);
        TextView empty = findViewById(R.id.tvEmpty);
        empty.setText(t("no_teachers"));
        list.setEmptyView(empty);
        list.setOnItemClickListener((parent, view, position, id) ->
                showTeacherDialog(teachers.get(position)));
    }

    @Override
    protected void onResume() {
        super.onResume();
        load();
    }

    private void load() {
        teachers = db.getTeachers();
        List<CharSequence> rows = new ArrayList<>();
        for (DatabaseHelper.Teacher th : teachers) {
            SpannableStringBuilder sb = new SpannableStringBuilder();
            PdfUtil.append(sb, th.name, true, 1.2f);
            String info = "";
            if (!Util.isEmpty(th.subject)) {
                info = th.subject;
            }
            if (!Util.isEmpty(th.phone)) {
                info += (info.isEmpty() ? "" : "   |   ") + th.phone;
            }
            if (!info.isEmpty()) {
                sb.append("\n").append(info);
            }
            rows.add(sb);
        }
        list.setAdapter(new ArrayAdapter<CharSequence>(this, android.R.layout.simple_list_item_1, rows));
    }

    /** th == null ho to naya teacher */
    private void showTeacherDialog(final DatabaseHelper.Teacher th) {
        final EditText etName = field(t("t_name_hint"), th == null ? "" : th.name);
        etName.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        final EditText etSubject = field(t("t_subject_hint"), th == null ? "" : th.subject);
        final EditText etPhone = field(t("t_phone_hint"), th == null ? "" : th.phone);
        etPhone.setInputType(InputType.TYPE_CLASS_PHONE);

        androidx.appcompat.app.AlertDialog.Builder b = builder()
                .setTitle(th == null ? t("t_add_title") : t("t_edit_title"))
                .setView(box(etName, etSubject, etPhone))
                .setPositiveButton(t("save"), (d, w) -> {
                    String name = etName.getText().toString().trim();
                    if (name.isEmpty()) {
                        toast(t("t_name_required"));
                        return;
                    }
                    long id = th == null ? -1 : th.id;
                    if (db.teacherExists(name, id)) {
                        toast(t("t_exists"));
                        return;
                    }
                    DatabaseHelper.Teacher n = new DatabaseHelper.Teacher();
                    n.id = id;
                    n.name = name;
                    n.subject = etSubject.getText().toString();
                    n.phone = etPhone.getText().toString();
                    if (th == null) {
                        db.addTeacher(n);
                    } else {
                        db.updateTeacher(n);
                    }
                    toast(t("saved"));
                    load();
                })
                .setNegativeButton(t("cancel"), null);
        if (th != null) {
            b.setNeutralButton(t("delete"), (d, w) -> confirmDelete(th));
        }
        showDialog(b);
    }

    private void confirmDelete(final DatabaseHelper.Teacher th) {
        showDialog(builder()
                .setTitle(t("sure"))
                .setMessage(L.f("t_confirm_delete", th.name))
                .setPositiveButton(t("delete"), (d, w) -> {
                    db.deleteTeacher(th.id);
                    load();
                })
                .setNegativeButton(t("cancel"), null));
    }
}
