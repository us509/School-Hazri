package com.schoolhazri.app;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

public class ClassHomeActivity extends BaseActivity {

    private long classId;
    private String className = "";
    private int studentCount;
    private TextView tvClassName;
    private TextView tvClassInfo;
    private Button btnMode;
    private int mode;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_class_home);
        enableBack();

        classId = getIntent().getLongExtra("class_id", -1);
        tvClassName = findViewById(R.id.tvClassName);
        tvClassInfo = findViewById(R.id.tvClassInfo);

        Button btnRegister = findViewById(R.id.btnRegister);
        Button btnStudents = findViewById(R.id.btnStudents);
        Button btnStudentReport = findViewById(R.id.btnStudentReport);
        Button btnMonthly = findViewById(R.id.btnMonthly);
        btnMode = findViewById(R.id.btnMode);
        Button btnTimetable = findViewById(R.id.btnTimetable);
        Button btnRename = findViewById(R.id.btnRename);
        Button btnDelete = findViewById(R.id.btnDeleteClass);

        btnRegister.setText(t("btn_register"));
        btnStudents.setText(t("btn_students"));
        btnStudentReport.setText(t("btn_student_report"));
        btnMonthly.setText(t("btn_monthly"));
        btnRename.setText(t("btn_rename_class"));
        btnDelete.setText(t("btn_delete_class"));

        btnRegister.setOnClickListener(v -> open(RegisterActivity.class));
        btnStudents.setOnClickListener(v -> open(StudentsActivity.class));
        btnMonthly.setOnClickListener(v -> open(MonthlyReportActivity.class));
        btnStudentReport.setOnClickListener(v -> {
            Intent i = new Intent(this, StudentPickerActivity.class);
            i.putExtra("class_id", classId);
            i.putExtra("class_name", className);
            startActivity(i);
        });
        btnTimetable.setText(t("btn_timetable"));
        btnMode.setOnClickListener(v -> showModeDialog());
        btnTimetable.setOnClickListener(v -> {
            Intent i = new Intent(this, TimetableActivity.class);
            i.putExtra("class_id", classId);
            startActivity(i);
        });
        btnRename.setOnClickListener(v -> showRenameDialog());
        btnDelete.setOnClickListener(v -> confirmDelete());
    }

    @Override
    protected void onResume() {
        super.onResume();
        DatabaseHelper.SchoolClass sc = db.getSchoolClass(classId);
        if (sc == null) {
            finish();
            return;
        }
        className = sc.name;
        studentCount = sc.studentCount;
        mode = sc.mode;
        btnMode.setText(L.f("btn_mode", modeName(mode)));
        setTitle(className);
        tvClassName.setText(className);
        tvClassInfo.setText(L.f("class_info", studentCount, L.dateShort(DateUtil.today())));
    }

    private String modeName(int m) {
        return t(m == 1 ? "mode_period" : "mode_daily");
    }

    private void showModeDialog() {
        CharSequence[] items = {modeName(0), modeName(1)};
        showDialog(builder()
                .setTitle(t("mode_title"))
                .setSingleChoiceItems(items, mode, (d, which) -> {
                    if (which != mode) {
                        db.setClassMode(classId, which);
                        toast(t("mode_warn"));
                    }
                    d.dismiss();
                    onResume();
                })
                .setNegativeButton(t("cancel"), null));
    }

    private void open(Class<?> target) {
        Intent i = new Intent(this, target);
        i.putExtra("class_id", classId);
        i.putExtra("class_name", className);
        startActivity(i);
    }

    private void showRenameDialog() {
        final EditText et = field(t("class_name_hint"), className);
        showDialog(builder()
                .setTitle(t("btn_rename_class"))
                .setView(box(et))
                .setPositiveButton(t("save"), (d, w) -> {
                    String name = et.getText().toString().trim();
                    if (name.isEmpty()) {
                        toast(t("class_name_required"));
                        return;
                    }
                    if (db.classExists(name, classId)) {
                        toast(t("class_exists"));
                        return;
                    }
                    db.renameClass(classId, name);
                    toast(t("saved"));
                    onResume();
                })
                .setNegativeButton(t("cancel"), null));
    }

    private void confirmDelete() {
        showDialog(builder()
                .setTitle(t("sure"))
                .setMessage(L.f("confirm_delete_class", className, studentCount))
                .setPositiveButton(t("delete"), (d, w) -> {
                    db.deleteClass(classId);
                    finish();
                })
                .setNegativeButton(t("cancel"), null));
    }
}
