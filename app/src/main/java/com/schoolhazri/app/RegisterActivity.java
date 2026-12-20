package com.schoolhazri.app;

import android.app.DatePickerDialog;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class RegisterActivity extends BaseActivity {

    private static final int COLOR_PRESENT = 0xFF2E7D32;
    private static final int COLOR_ABSENT = 0xFFC62828;
    private static final int COLOR_LEAVE = 0xFFEF6C00;
    private static final int COLOR_CURRENT = 0x331B7F5C;

    private long classId;
    private String className = "";
    private String date = DateUtil.today();
    private int cur = 0;

    private List<DatabaseHelper.Student> students = new ArrayList<>();
    private Map<Long, DatabaseHelper.Att> marks = new HashMap<>();

    private EditText etTeacher;
    private TextView tvDate;
    private TextView tvSummary;
    private TextView tvCurName;
    private TextView tvCurInfo;
    private TextView tvPos;
    private TextView tvEmpty;
    private ListView list;
    private Button btnPrev;
    private Button btnNext;
    private Button btnPresent;
    private Button btnAbsent;
    private Button btnLeave;
    private StudentAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);
        enableBack();

        classId = getIntent().getLongExtra("class_id", -1);
        String cn = getIntent().getStringExtra("class_name");
        className = cn == null ? "" : cn;
        setTitle(L.f("register_title", className));

        etTeacher = findViewById(R.id.etTeacher);
        tvDate = findViewById(R.id.tvDate);
        tvSummary = findViewById(R.id.tvSummary);
        tvCurName = findViewById(R.id.tvCurName);
        tvCurInfo = findViewById(R.id.tvCurInfo);
        tvPos = findViewById(R.id.tvPos);
        tvEmpty = findViewById(R.id.tvEmpty);
        list = findViewById(R.id.list);
        btnPrev = findViewById(R.id.btnPrev);
        btnNext = findViewById(R.id.btnNext);
        btnPresent = findViewById(R.id.btnPresent);
        btnAbsent = findViewById(R.id.btnAbsent);
        btnLeave = findViewById(R.id.btnLeave);
        Button btnDatePrev = findViewById(R.id.btnDatePrev);
        Button btnDateNext = findViewById(R.id.btnDateNext);

        etTeacher.setHint(t("teacher_hint"));
        etTeacher.setText(Prefs.teacher(this));
        tvEmpty.setText(t("no_students"));
        btnPrev.setText(t("btn_prev"));
        btnNext.setText(t("btn_next"));
        btnPresent.setText(t("btn_present"));
        btnAbsent.setText(t("btn_absent"));
        btnLeave.setText(t("btn_leave"));
        btnPresent.setBackgroundTintList(ColorStateList.valueOf(COLOR_PRESENT));
        btnAbsent.setBackgroundTintList(ColorStateList.valueOf(COLOR_ABSENT));
        btnLeave.setBackgroundTintList(ColorStateList.valueOf(COLOR_LEAVE));
        btnPresent.setTextColor(Color.WHITE);
        btnAbsent.setTextColor(Color.WHITE);
        btnLeave.setTextColor(Color.WHITE);

        adapter = new StudentAdapter();
        list.setAdapter(adapter);
        list.setOnItemClickListener((parent, view, position, id) -> {
            cur = position;
            render();
        });

        btnPrev.setOnClickListener(v -> {
            if (cur > 0) {
                cur--;
                render();
            }
        });
        btnNext.setOnClickListener(v -> {
            if (cur < students.size() - 1) {
                cur++;
                render();
            }
        });
        btnPresent.setOnClickListener(v -> mark(DatabaseHelper.PRESENT));
        btnAbsent.setOnClickListener(v -> mark(DatabaseHelper.ABSENT));
        btnLeave.setOnClickListener(v -> mark(DatabaseHelper.LEAVE));

        btnDatePrev.setOnClickListener(v -> shiftDate(-1));
        btnDateNext.setOnClickListener(v -> shiftDate(1));
        tvDate.setOnClickListener(v -> pickDate());

        load(true);
    }

    // ---------- Data ----------

    private void load(boolean jumpToFirstPending) {
        students = db.getStudents(classId);
        marks = db.getAttendanceMap(classId, date);
        if (jumpToFirstPending) {
            cur = 0;
            for (int i = 0; i < students.size(); i++) {
                if (!marks.containsKey(students.get(i).id)) {
                    cur = i;
                    break;
                }
            }
        }
        render();
    }

    private void shiftDate(int days) {
        String newDate = DateUtil.shift(date, days);
        if (newDate.compareTo(DateUtil.today()) > 0) {
            toast(t("future_date"));
            return;
        }
        date = newDate;
        load(true);
    }

    private void pickDate() {
        Calendar cal = DateUtil.toCal(date);
        DatePickerDialog dlg = new DatePickerDialog(this, (view, y, m, d) -> {
            String picked = String.format(Locale.US, "%04d-%02d-%02d", y, m + 1, d);
            if (picked.compareTo(DateUtil.today()) > 0) {
                toast(t("future_date"));
                return;
            }
            date = picked;
            load(true);
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH));
        dlg.getDatePicker().setMaxDate(System.currentTimeMillis());
        dlg.show();
    }

    // ---------- Screen ko taza karna ----------

    private void render() {
        boolean has = !students.isEmpty();

        tvDate.setText(L.dateLong(DateUtil.toCal(date)));
        list.setVisibility(has ? View.VISIBLE : View.GONE);
        tvEmpty.setVisibility(has ? View.GONE : View.VISIBLE);
        btnPrev.setEnabled(has);
        btnNext.setEnabled(has);
        btnPresent.setEnabled(has);
        btnAbsent.setEnabled(has);
        btnLeave.setEnabled(has);

        int p = 0;
        int a = 0;
        int l = 0;
        for (DatabaseHelper.Student s : students) {
            DatabaseHelper.Att at = marks.get(s.id);
            if (at == null) {
                continue;
            }
            if (at.status == DatabaseHelper.PRESENT) {
                p++;
            } else if (at.status == DatabaseHelper.ABSENT) {
                a++;
            } else if (at.status == DatabaseHelper.LEAVE) {
                l++;
            }
        }
        tvSummary.setText(L.f("today_line", p, a, l, Math.max(0, students.size() - p - a - l)));

        if (has) {
            if (cur < 0) {
                cur = 0;
            }
            if (cur >= students.size()) {
                cur = students.size() - 1;
            }
            DatabaseHelper.Student s = students.get(cur);
            String roll = Util.isEmpty(s.roll) ? "-" : s.roll;
            tvCurName.setText(roll + ".  " + s.name);

            DatabaseHelper.Att at = marks.get(s.id);
            String info = at == null ? L.t("st_none") : L.statusName(at.status);
            if (at != null && !Util.isEmpty(at.markedBy)) {
                info += "   |   " + L.f("marked_by", at.markedBy);
            }
            tvCurInfo.setText(info);
            tvPos.setText(L.f("pos_of", cur + 1, students.size()));
        } else {
            tvCurName.setText("-");
            tvCurInfo.setText("");
            tvPos.setText("");
        }

        adapter.notifyDataSetChanged();
        if (has) {
            list.setSelection(cur);
        }
    }

    // ---------- Hazri lagana ----------

    private void mark(int status) {
        if (students.isEmpty()) {
            return;
        }
        String teacher = etTeacher.getText().toString().trim();
        if (teacher.isEmpty()) {
            toast(t("teacher_required"));
            etTeacher.requestFocus();
            return;
        }
        if (date.compareTo(DateUtil.today()) > 0) {
            toast(t("future_date"));
            return;
        }
        Prefs.setTeacher(this, teacher);

        DatabaseHelper.Student s = students.get(cur);
        db.setStatus(s.id, date, status, teacher);

        DatabaseHelper.Att at = new DatabaseHelper.Att();
        at.studentId = s.id;
        at.status = status;
        at.markedBy = teacher;
        at.markedAt = System.currentTimeMillis();
        marks.put(s.id, at);

        boolean last = cur >= students.size() - 1;
        if (!last) {
            cur++;
        }
        render();
        if (last) {
            showDone();
        }
    }

    private void showDone() {
        int p = 0;
        int a = 0;
        int l = 0;
        for (DatabaseHelper.Student s : students) {
            DatabaseHelper.Att at = marks.get(s.id);
            if (at == null) {
                continue;
            }
            if (at.status == DatabaseHelper.PRESENT) {
                p++;
            } else if (at.status == DatabaseHelper.ABSENT) {
                a++;
            } else if (at.status == DatabaseHelper.LEAVE) {
                l++;
            }
        }
        int pending = Math.max(0, students.size() - p - a - l);

        StringBuilder msg = new StringBuilder(L.f("today_line", p, a, l, pending));
        if (pending > 0) {
            msg.append("\n").append(L.f("done_pending", pending));
        }

        androidx.appcompat.app.AlertDialog.Builder b = builder()
                .setTitle(t("done_title"))
                .setMessage(msg.toString())
                .setNegativeButton(t("close"), null);
        if (a > 0) {
            b.setPositiveButton(t("btn_send_absent"), (d, w) -> showAbsentList());
        }
        showDialog(b);
    }

    // ---------- Absent bachchon ke parents ko message ----------

    private void showAbsentList() {
        final List<DatabaseHelper.Student> absent = new ArrayList<>();
        for (DatabaseHelper.Student s : students) {
            DatabaseHelper.Att at = marks.get(s.id);
            if (at != null && at.status == DatabaseHelper.ABSENT) {
                absent.add(s);
            }
        }
        if (absent.isEmpty()) {
            return;
        }

        final List<String> labels = new ArrayList<>();
        for (DatabaseHelper.Student s : absent) {
            labels.add(s.name + "  (" + (Util.isEmpty(s.phone) ? L.t("no_phone") : s.phone) + ")");
        }
        final ArrayAdapter<String> listAdapter =
                new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, labels);
        ListView lv = new ListView(this);
        lv.setAdapter(listAdapter);

        lv.setOnItemClickListener((parent, view, position, id) -> {
            if (Util.openWhatsApp(this, absent.get(position).phone, absentMessage(absent.get(position)))) {
                String label = labels.get(position);
                if (!label.startsWith("\u2713 ")) {
                    labels.set(position, "\u2713 " + label);
                    listAdapter.notifyDataSetChanged();
                }
            }
        });
        lv.setOnItemLongClickListener((parent, view, position, id) -> {
            Util.openSms(this, absent.get(position).phone, absentMessage(absent.get(position)));
            return true;
        });

        showDialog(builder()
                .setTitle(L.f("absent_count_title", absent.size()))
                .setMessage(t("absent_dialog_hint"))
                .setView(lv)
                .setPositiveButton(t("close"), null));
    }

    private String absentMessage(DatabaseHelper.Student s) {
        String school = Prefs.school(this);
        if (Util.isEmpty(school)) {
            school = t("app_name");
        }
        return L.f("msg_absent", s.name, L.dateShort(date), school);
    }

    // ---------- Students ki list ----------

    private class StudentAdapter extends BaseAdapter {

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
            View row = convertView;
            if (row == null) {
                row = LayoutInflater.from(RegisterActivity.this)
                        .inflate(R.layout.item_student_status, parent, false);
            }
            DatabaseHelper.Student s = students.get(position);
            TextView tvRoll = row.findViewById(R.id.tvRoll);
            TextView tvName = row.findViewById(R.id.tvName);
            TextView tvStatus = row.findViewById(R.id.tvStatus);

            tvRoll.setText(Util.isEmpty(s.roll) ? "-" : s.roll);
            tvName.setText(s.name);

            DatabaseHelper.Att at = marks.get(s.id);
            if (at == null) {
                tvStatus.setText("");
            } else {
                tvStatus.setText(L.statusName(at.status));
                if (at.status == DatabaseHelper.PRESENT) {
                    tvStatus.setTextColor(COLOR_PRESENT);
                } else if (at.status == DatabaseHelper.ABSENT) {
                    tvStatus.setTextColor(COLOR_ABSENT);
                } else {
                    tvStatus.setTextColor(COLOR_LEAVE);
                }
            }
            row.setBackgroundColor(position == cur ? COLOR_CURRENT : Color.TRANSPARENT);
            return row;
        }
    }
}
