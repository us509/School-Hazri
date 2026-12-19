package com.schoolhazri.app;

import android.os.Bundle;
import android.text.InputType;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.List;

public class StudentsActivity extends AppCompatActivity {

    private DatabaseHelper db;
    private long classId;
    private List<DatabaseHelper.Student> students = new ArrayList<>();
    private ArrayAdapter<String> adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_students);

        db = new DatabaseHelper(this);
        classId = getIntent().getLongExtra("class_id", -1);
        setTitle("Students: " + getIntent().getStringExtra("class_name"));

        ListView listView = findViewById(R.id.listStudents);
        TextView empty = findViewById(R.id.tvEmpty);
        listView.setEmptyView(empty);

        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, new ArrayList<String>());
        listView.setAdapter(adapter);

        findViewById(R.id.btnAddStudent).setOnClickListener(v -> showAddStudentDialog());

        listView.setOnItemLongClickListener((parent, view, position, id) -> {
            confirmDelete(students.get(position));
            return true;
        });

        refresh();
    }

    private void refresh() {
        students = db.getStudents(classId);
        adapter.clear();
        for (DatabaseHelper.Student s : students) {
            String roll = (s.rollNo == null || s.rollNo.isEmpty()) ? "-" : s.rollNo;
            String phone = (s.parentPhone == null || s.parentPhone.isEmpty()) ? "number nahi" : s.parentPhone;
            adapter.add(roll + ".  " + s.name + "\nParent: " + phone);
        }
        adapter.notifyDataSetChanged();
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density);
    }

    private void showAddStudentDialog() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(dp(20), dp(12), dp(20), dp(4));

        final EditText etName = new EditText(this);
        etName.setHint("Student ka naam");
        etName.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        layout.addView(etName);

        final EditText etRoll = new EditText(this);
        etRoll.setHint("Roll number");
        etRoll.setInputType(InputType.TYPE_CLASS_NUMBER);
        layout.addView(etRoll);

        final EditText etPhone = new EditText(this);
        etPhone.setHint("Parent ka number (03001234567)");
        etPhone.setInputType(InputType.TYPE_CLASS_PHONE);
        layout.addView(etPhone);

        new AlertDialog.Builder(this)
                .setTitle("Naya Student")
                .setView(layout)
                .setPositiveButton("Save", (d, w) -> {
                    String name = etName.getText().toString().trim();
                    if (name.isEmpty()) {
                        Toast.makeText(this, "Naam likho", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    db.addStudent(classId, name,
                            etRoll.getText().toString().trim(),
                            etPhone.getText().toString().trim());
                    refresh();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void confirmDelete(final DatabaseHelper.Student s) {
        new AlertDialog.Builder(this)
                .setTitle("Student delete karna hai?")
                .setMessage(s.name)
                .setPositiveButton("Delete", (d, w) -> {
                    db.deleteStudent(s.id);
                    refresh();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
}
