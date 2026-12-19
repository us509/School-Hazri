package com.schoolhazri.app;

import android.app.DatePickerDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class AttendanceActivity extends AppCompatActivity {

    private DatabaseHelper db;
    private long classId;
    private String date;

    private List<DatabaseHelper.Student> students = new ArrayList<>();
    private final Map<Long, Boolean> present = new HashMap<>();

    private BaseAdapter adapter;
    private TextView tvSummary;
    private Button btnDate;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_attendance);

        db = new DatabaseHelper(this);
        classId = getIntent().getLongExtra("class_id", -1);
        setTitle("Hazri: " + getIntent().getStringExtra("class_name"));

        date = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());

        tvSummary = findViewById(R.id.tvSummary);
        btnDate = findViewById(R.id.btnDate);
        ListView listView = findViewById(R.id.listAttendance);
        listView.setEmptyView(findViewById(R.id.tvEmpty));

        adapter = new AttendanceAdapter();
        listView.setAdapter(adapter);

        btnDate.setOnClickListener(v -> pickDate());
        findViewById(R.id.btnSave).setOnClickListener(v -> saveAttendance());

        load();
    }

    private void load() {
        btnDate.setText("Date: " + date + "  (badalne ke liye dabao)");
        students = db.getStudents(classId);
        Map<Long, Integer> saved = db.getAttendanceForDate(classId, date);

        present.clear();
        for (DatabaseHelper.Student s : students) {
            Integer status = saved.get(s.id);
            // Agar pehle se save nahi hai to default: sab present
            present.put(s.id, status == null || status == 1);
        }
        adapter.notifyDataSetChanged();
        updateSummary();
    }

    private void updateSummary() {
        int p = 0;
        int a = 0;
        for (DatabaseHelper.Student s : students) {
            Boolean isPresent = present.get(s.id);
            if (isPresent != null && isPresent) {
                p++;
            } else {
                a++;
            }
        }
        tvSummary.setText("Present: " + p + "    Absent: " + a);
    }

    private void pickDate() {
        Calendar cal = Calendar.getInstance();
        try {
            Date parsed = new SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(date);
            if (parsed != null) {
                cal.setTime(parsed);
            }
        } catch (ParseException ignored) {
        }
        new DatePickerDialog(this, (view, y, m, d) -> {
            date = String.format(Locale.US, "%04d-%02d-%02d", y, m + 1, d);
            load();
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show();
    }

    private void saveAttendance() {
        if (students.isEmpty()) {
            Toast.makeText(this, "Is class mein koi student nahi hai", Toast.LENGTH_SHORT).show();
            return;
        }
        db.saveAttendance(present, date);

        List<DatabaseHelper.Student> absent = new ArrayList<>();
        for (DatabaseHelper.Student s : students) {
            Boolean isPresent = present.get(s.id);
            if (isPresent == null || !isPresent) {
                absent.add(s);
            }
        }

        if (absent.isEmpty()) {
            Toast.makeText(this, "Hazri save ho gayi. Sab present hain.", Toast.LENGTH_LONG).show();
        } else {
            Toast.makeText(this, "Hazri save ho gayi.", Toast.LENGTH_SHORT).show();
            showAbsentDialog(absent);
        }
    }

    // ---------- Absent bachchon ke parents ko message ----------

    private void showAbsentDialog(final List<DatabaseHelper.Student> absent) {
        final List<String> labels = new ArrayList<>();
        for (DatabaseHelper.Student s : absent) {
            labels.add(s.name + "  (" + (isEmpty(s.parentPhone) ? "number nahi" : s.parentPhone) + ")");
        }

        final ArrayAdapter<String> listAdapter =
                new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, labels);
        ListView lv = new ListView(this);
        lv.setAdapter(listAdapter);

        lv.setOnItemClickListener((parent, view, position, id) -> {
            DatabaseHelper.Student s = absent.get(position);
            if (sendWhatsApp(s)) {
                String label = labels.get(position);
                if (!label.startsWith("\u2713 ")) {
                    labels.set(position, "\u2713 " + label);
                    listAdapter.notifyDataSetChanged();
                }
            }
        });

        lv.setOnItemLongClickListener((parent, view, position, id) -> {
            sendSms(absent.get(position));
            return true;
        });

        new AlertDialog.Builder(this)
                .setTitle(absent.size() + " bachche ghair haazir")
                .setMessage("WhatsApp ke liye naam dabao. SMS ke liye lamba dabao.")
                .setView(lv)
                .setPositiveButton("Band karo", null)
                .show();
    }

    private boolean isEmpty(String s) {
        return s == null || s.trim().isEmpty();
    }

    /** 0300... ya +92300... dono ko 92300... bana deta hai (wa.me ke liye). */
    private String normalizePhone(String raw) {
        String digits = raw.replaceAll("[^0-9]", "");
        if (digits.startsWith("00")) {
            digits = digits.substring(2);
        } else if (digits.startsWith("0")) {
            digits = "92" + digits.substring(1);
        }
        return digits;
    }

    private String buildMessage(DatabaseHelper.Student s) {
        return "Assalam o Alaikum. Aap ka bachcha/bachchi " + s.name
                + " aaj (" + date + ") school mein ghair haazir hai.";
    }

    private boolean sendWhatsApp(DatabaseHelper.Student s) {
        if (isEmpty(s.parentPhone)) {
            Toast.makeText(this, "Is bachche ke parent ka number nahi hai", Toast.LENGTH_SHORT).show();
            return false;
        }
        String phone = normalizePhone(s.parentPhone);
        Uri uri = Uri.parse("https://wa.me/" + phone + "?text=" + Uri.encode(buildMessage(s)));
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, uri));
            return true;
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, "WhatsApp nahi mila", Toast.LENGTH_SHORT).show();
            return false;
        }
    }

    private void sendSms(DatabaseHelper.Student s) {
        if (isEmpty(s.parentPhone)) {
            Toast.makeText(this, "Is bachche ke parent ka number nahi hai", Toast.LENGTH_SHORT).show();
            return;
        }
        Intent i = new Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:" + Uri.encode(s.parentPhone.trim())));
        i.putExtra("sms_body", buildMessage(s));
        try {
            startActivity(i);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, "SMS app nahi mili", Toast.LENGTH_SHORT).show();
        }
    }

    // ---------- Adapter ----------

    private class AttendanceAdapter extends BaseAdapter {

        @Override
        public int getCount() {
            return students.size();
        }

        @Override
        public Object getItem(int position) {
            return students.get(position);
        }

        @Override
        public long getItemId(int position) {
            return students.get(position).id;
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            if (convertView == null) {
                convertView = LayoutInflater.from(AttendanceActivity.this)
                        .inflate(R.layout.item_attendance, parent, false);
            }
            final DatabaseHelper.Student s = students.get(position);

            TextView tvName = convertView.findViewById(R.id.tvName);
            CheckBox cb = convertView.findViewById(R.id.cbPresent);

            String roll = AttendanceActivity.this.isEmpty(s.rollNo) ? "-" : s.rollNo;
            tvName.setText(roll + ".  " + s.name);

            cb.setOnCheckedChangeListener(null);
            Boolean isPresent = present.get(s.id);
            cb.setChecked(isPresent == null || isPresent);
            cb.setOnCheckedChangeListener((button, checked) -> {
                present.put(s.id, checked);
                updateSummary();
            });

            return convertView;
        }
    }
}
