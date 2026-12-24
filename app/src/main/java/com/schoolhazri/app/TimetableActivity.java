package com.schoolhazri.app;

import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TableLayout;
import android.widget.TableRow;
import android.widget.TextView;

import com.google.android.material.button.MaterialButton;

import java.util.Calendar;
import java.util.List;
import java.util.Map;

/**
 * Class ka hafte ka timetable: har period aur har din ka subject aur teacher.
 * Khana dabao to subject likho aur teacher chuno.
 */
public class TimetableActivity extends BaseActivity {

    private static final int[] DAYS = {
            Calendar.MONDAY, Calendar.TUESDAY, Calendar.WEDNESDAY,
            Calendar.THURSDAY, Calendar.FRIDAY, Calendar.SATURDAY
    };
    private static final int COLOR_FILLED = 0xFF1B7F5C;
    private static final int COLOR_EMPTY = 0xFF78909C;

    private List<DatabaseHelper.SchoolClass> classes;
    private long classId;
    private Button btnClass;
    private TableLayout grid;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setTitle(t("tt_title"));
        enableBack();

        classes = db.getClasses();
        if (classes.isEmpty()) {
            TextView tv = new TextView(this);
            tv.setText(t("tt_no_classes"));
            tv.setGravity(android.view.Gravity.CENTER);
            tv.setPadding(Util.dp(this, 24), Util.dp(this, 48), Util.dp(this, 24), 0);
            tv.setTextSize(15);
            setContentView(tv);
            return;
        }

        classId = getIntent().getLongExtra("class_id", -1);
        if (indexOfClass(classId) < 0) {
            classId = classes.get(0).id;
        }

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = Util.dp(this, 10);
        root.setPadding(pad, pad, pad, pad);

        btnClass = new Button(this);
        btnClass.setAllCaps(false);
        btnClass.setOnClickListener(v -> showClassChooser());
        root.addView(btnClass, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Util.dp(this, 52)));

        TextView hint = new TextView(this);
        hint.setText(t("tt_hint"));
        hint.setTextSize(12);
        hint.setPadding(0, Util.dp(this, 6), 0, Util.dp(this, 6));
        root.addView(hint, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        ScrollView vs = new ScrollView(this);
        HorizontalScrollView hs = new HorizontalScrollView(this);
        grid = new TableLayout(this);
        hs.addView(grid);
        vs.addView(hs);
        root.addView(vs, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        setContentView(root);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (grid != null) {
            buildGrid();
        }
    }

    private int indexOfClass(long id) {
        for (int i = 0; i < classes.size(); i++) {
            if (classes.get(i).id == id) {
                return i;
            }
        }
        return -1;
    }

    private void showClassChooser() {
        CharSequence[] names = new CharSequence[classes.size()];
        for (int i = 0; i < names.length; i++) {
            names[i] = classes.get(i).name;
        }
        showDialog(builder()
                .setTitle(t("tt_pick_class"))
                .setSingleChoiceItems(names, indexOfClass(classId), (d, which) -> {
                    classId = classes.get(which).id;
                    d.dismiss();
                    buildGrid();
                })
                .setNegativeButton(t("cancel"), null));
    }

    private void buildGrid() {
        int idx = indexOfClass(classId);
        btnClass.setText(L.f("tt_class_btn", idx < 0 ? "-" : classes.get(idx).name));

        grid.removeAllViews();
        int periods = Prefs.periods(this);
        Map<Integer, DatabaseHelper.TtCell> cells = db.getTimetable(classId);

        TableRow head = new TableRow(this);
        head.addView(label("", 44));
        for (int day : DAYS) {
            head.addView(label(L.dayName(day), 100));
        }
        grid.addView(head);

        for (int p = 1; p <= periods; p++) {
            TableRow row = new TableRow(this);
            row.addView(label("P" + p, 44));
            for (int day : DAYS) {
                row.addView(cellButton(day, p, cells.get(day * 100 + p)));
            }
            grid.addView(row);
        }
    }

    private TextView label(String text, int widthDp) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setGravity(android.view.Gravity.CENTER);
        tv.setTextSize(13);
        tv.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        TableRow.LayoutParams lp = new TableRow.LayoutParams(Util.dp(this, widthDp), Util.dp(this, 36));
        tv.setLayoutParams(lp);
        return tv;
    }

    private View cellButton(final int day, final int period, final DatabaseHelper.TtCell cell) {
        String text = "+";
        int color = COLOR_EMPTY;
        if (cell != null) {
            text = Util.isEmpty(cell.subject) ? "-" : cell.subject;
            if (!Util.isEmpty(cell.teacherName)) {
                text += "\n" + cell.teacherName;
            }
            color = COLOR_FILLED;
        }
        MaterialButton b = mbtn(text, color);
        b.setTextSize(11);
        b.setInsetTop(0);
        b.setInsetBottom(0);
        b.setPadding(Util.dp(this, 3), Util.dp(this, 3), Util.dp(this, 3), Util.dp(this, 3));
        TableRow.LayoutParams lp = new TableRow.LayoutParams(Util.dp(this, 100), Util.dp(this, 64));
        int m = Util.dp(this, 2);
        lp.setMargins(m, m, m, m);
        b.setLayoutParams(lp);
        b.setOnClickListener(v -> showCellDialog(day, period, cell));
        return b;
    }

    private void showCellDialog(final int day, final int period, DatabaseHelper.TtCell cell) {
        final EditText etSubject = field(t("tt_subject_hint"), cell == null ? "" : cell.subject);
        final long[] teacherId = {cell == null ? -1 : cell.teacherId};
        final String[] teacherName = {cell == null ? "" : cell.teacherName};

        final Button btnTeacher = new Button(this);
        btnTeacher.setAllCaps(false);
        btnTeacher.setText(Util.isEmpty(teacherName[0]) ? t("tt_pick_teacher") : teacherName[0]);
        btnTeacher.setOnClickListener(v -> showTeacherPicker(true, th -> {
            teacherId[0] = th == null ? -1 : th.id;
            teacherName[0] = th == null ? "" : th.name;
            btnTeacher.setText(th == null ? t("tt_pick_teacher") : th.name);
        }));

        showDialog(builder()
                .setTitle(L.f("tt_cell_title", L.dayName(day), period))
                .setView(box(etSubject, btnTeacher))
                .setPositiveButton(t("save"), (d, w) -> {
                    db.setCell(classId, day, period, etSubject.getText().toString(), teacherId[0]);
                    buildGrid();
                })
                .setNeutralButton(t("tt_clear"), (d, w) -> {
                    db.setCell(classId, day, period, "", -1);
                    buildGrid();
                })
                .setNegativeButton(t("cancel"), null));
    }
}
