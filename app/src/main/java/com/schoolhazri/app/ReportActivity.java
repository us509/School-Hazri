package com.schoolhazri.app;

import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ReportActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_report);

        long classId = getIntent().getLongExtra("class_id", -1);
        String className = getIntent().getStringExtra("class_name");
        setTitle("Report: " + className);

        DatabaseHelper db = new DatabaseHelper(this);
        List<DatabaseHelper.ReportRow> rows = db.getReport(classId);

        ListView listView = findViewById(R.id.listReport);
        listView.setEmptyView(findViewById(R.id.tvEmpty));

        List<String> lines = new ArrayList<>();
        for (DatabaseHelper.ReportRow r : rows) {
            int total = r.present + r.absent;
            String percent = total == 0
                    ? "-"
                    : String.format(Locale.US, "%d%%", Math.round(r.present * 100f / total));
            String roll = (r.rollNo == null || r.rollNo.isEmpty()) ? "-" : r.rollNo;
            lines.add(roll + ".  " + r.name
                    + "\nPresent: " + r.present
                    + "   Absent: " + r.absent
                    + "   Hazri: " + percent);
        }

        listView.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, lines));

        TextView header = findViewById(R.id.tvHeader);
        header.setText(className + " - total students: " + rows.size());
    }
}
