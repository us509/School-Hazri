package com.schoolhazri.app;

import android.os.Bundle;
import android.text.InputType;
import android.text.SpannableStringBuilder;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

public class StudentsActivity extends BaseActivity {

    private long classId;
    private String className = "";
    private ListView list;
    private List<DatabaseHelper.Student> students = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_students);
        enableBack();

        classId = getIntent().getLongExtra("class_id", -1);
        className = getIntent().getStringExtra("class_name");
        if (className == null) {
            className = "";
        }
        setTitle(className + " - " + t("students_title"));

        TextView btnAdd = findViewById(R.id.btnAddStudent);
        btnAdd.setText(t("add_student"));
        ((TextView) findViewById(R.id.tvHint)).setText(t("hint_long_press"));

        list = findViewById(R.id.list);
        TextView empty = findViewById(R.id.tvEmpty);
        empty.setText(t("no_students"));
        list.setEmptyView(empty);

        btnAdd.setOnClickListener(v -> showStudentDialog(null));
        list.setOnItemClickListener((parent, view, position, id) -> showStudentDialog(students.get(position)));
        list.setOnItemLongClickListener((parent, view, position, id) -> {
            confirmDelete(students.get(position));
            return true;
        });

        load();
    }

    private void load() {
        students = db.getStudents(classId);
        List<CharSequence> rows = new ArrayList<>();
        for (DatabaseHelper.Student s : students) {
            SpannableStringBuilder sb = new SpannableStringBuilder();
            String roll = Util.isEmpty(s.roll) ? "-" : s.roll;
            PdfUtil.append(sb, roll + ".  " + s.name, true, 1.1f);
            sb.append("\n");
            if (!Util.isEmpty(s.father)) {
                sb.append(L.f("father_label", s.father));
                sb.append("   |   ");
            }
            sb.append(L.f("parent_label", Util.isEmpty(s.phone) ? L.t("no_phone") : s.phone));
            rows.add(sb);
        }
        list.setAdapter(new ArrayAdapter<CharSequence>(this, android.R.layout.simple_list_item_1, rows));
    }

    /** existing null ho to naya student, warna us student mein tabdeeli */
    private void showStudentDialog(final DatabaseHelper.Student existing) {
        final EditText etName = field(t("f_name"), existing == null ? "" : existing.name);
        etName.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        final EditText etFather = field(t("f_father"), existing == null ? "" : existing.father);
        etFather.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        final EditText etRoll = field(t("f_roll"),
                existing == null ? String.valueOf(db.nextRoll(classId)) : existing.roll);
        final EditText etAdm = field(t("f_adm"), existing == null ? "" : existing.admission);
        final EditText etPhone = field(t("f_phone"), existing == null ? "" : existing.phone);
        etPhone.setInputType(InputType.TYPE_CLASS_PHONE);
        final EditText etAddress = field(t("f_address"), existing == null ? "" : existing.address);

        ScrollView sv = new ScrollView(this);
        sv.addView(box(etName, etFather, etRoll, etAdm, etPhone, etAddress));

        showDialog(builder()
                .setTitle(existing == null ? t("add_student") : t("edit_student"))
                .setView(sv)
                .setPositiveButton(t("save"), (d, w) -> {
                    String name = etName.getText().toString().trim();
                    if (name.isEmpty()) {
                        toast(t("name_required"));
                        return;
                    }
                    DatabaseHelper.Student s = existing == null ? new DatabaseHelper.Student() : existing;
                    s.classId = classId;
                    s.name = name;
                    s.father = etFather.getText().toString();
                    s.roll = etRoll.getText().toString();
                    s.admission = etAdm.getText().toString();
                    s.phone = etPhone.getText().toString();
                    s.address = etAddress.getText().toString();
                    if (existing == null) {
                        db.addStudent(s);
                    } else {
                        db.updateStudent(s);
                    }
                    toast(t("saved"));
                    load();
                })
                .setNegativeButton(t("cancel"), null));
    }

    private void confirmDelete(final DatabaseHelper.Student s) {
        showDialog(builder()
                .setTitle(t("sure"))
                .setMessage(L.f("confirm_delete_student", s.name))
                .setPositiveButton(t("delete"), (d, w) -> {
                    db.deleteStudent(s.id);
                    load();
                })
                .setNegativeButton(t("cancel"), null));
    }
}
