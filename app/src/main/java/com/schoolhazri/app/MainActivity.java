package com.schoolhazri.app;

import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    private DatabaseHelper db;
    private ListView listView;
    private List<DatabaseHelper.SchoolClass> classes = new ArrayList<>();
    private ArrayAdapter<String> adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        db = new DatabaseHelper(this);
        listView = findViewById(R.id.listClasses);
        TextView empty = findViewById(R.id.tvEmpty);
        listView.setEmptyView(empty);

        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, new ArrayList<String>());
        listView.setAdapter(adapter);

        findViewById(R.id.btnAddClass).setOnClickListener(v -> showAddClassDialog());

        listView.setOnItemClickListener((parent, view, position, id) ->
                showOptions(classes.get(position)));

        listView.setOnItemLongClickListener((parent, view, position, id) -> {
            confirmDelete(classes.get(position));
            return true;
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    private void refresh() {
        classes = db.getClasses();
        adapter.clear();
        for (DatabaseHelper.SchoolClass c : classes) {
            adapter.add(c.name);
        }
        adapter.notifyDataSetChanged();
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density);
    }

    private void showAddClassDialog() {
        final EditText input = new EditText(this);
        input.setHint("Jaise: Class 5-A");
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        input.setPadding(dp(20), dp(16), dp(20), dp(16));

        new AlertDialog.Builder(this)
                .setTitle("Nai Class")
                .setView(input)
                .setPositiveButton("Save", (d, w) -> {
                    String name = input.getText().toString().trim();
                    if (name.isEmpty()) {
                        Toast.makeText(this, "Class ka naam likho", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    db.addClass(name);
                    refresh();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showOptions(final DatabaseHelper.SchoolClass sc) {
        String[] options = {"Students", "Hazri Lagao", "Report"};
        new AlertDialog.Builder(this)
                .setTitle(sc.name)
                .setItems(options, (d, which) -> {
                    Class<?> target;
                    if (which == 0) {
                        target = StudentsActivity.class;
                    } else if (which == 1) {
                        target = AttendanceActivity.class;
                    } else {
                        target = ReportActivity.class;
                    }
                    Intent i = new Intent(this, target);
                    i.putExtra("class_id", sc.id);
                    i.putExtra("class_name", sc.name);
                    startActivity(i);
                })
                .show();
    }

    private void confirmDelete(final DatabaseHelper.SchoolClass sc) {
        new AlertDialog.Builder(this)
                .setTitle("Class delete karni hai?")
                .setMessage(sc.name + " ke saare students aur hazri bhi delete ho jayegi.")
                .setPositiveButton("Delete", (d, w) -> {
                    db.deleteClass(sc.id);
                    refresh();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
}
