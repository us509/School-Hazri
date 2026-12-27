package com.schoolhazri.app;

import android.app.ActivityManager;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;

import java.util.List;

/** Saari screens ki common cheezein: zaban, seedha/ulta layout, PIN, dialog, school ka naam. */
public abstract class BaseActivity extends AppCompatActivity {

    protected static final int REQ_LOGO = 9001;

    protected static final int TAB_HOME = 0;
    protected static final int TAB_HAZRI = 1;
    protected static final int TAB_FEES = 2;
    protected static final int TAB_CLASSES = 3;
    protected static final int TAB_SETTINGS = 4;

    protected DatabaseHelper db;
    private int stampAtCreate;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        L.set(Prefs.lang(this));
        db = DatabaseHelper.get(this);
        stampAtCreate = Session.langStamp;
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);

        if (Prefs.pinEnabled(this) && !Session.unlocked && !(this instanceof PinActivity)) {
            startActivity(new Intent(this, PinActivity.class));
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (stampAtCreate != Session.langStamp) {
            // Zaban badal gayi, ye screen naye sire se banao
            recreate();
            return;
        }
        updateTaskLabel();
        ErrorLog.screen = getClass().getSimpleName();
    }

    /** Recent apps ki list mein school ka naam dikhta hai. */
    private void updateTaskLabel() {
        String name = Prefs.school(this);
        if (Util.isEmpty(name)) {
            name = getString(R.string.app_name);
        }
        try {
            setTaskDescription(new ActivityManager.TaskDescription(name));
        } catch (Throwable ignored) {
        }
    }

    // ---------- Seedha / ulta layout (Urdu ke liye) ----------

    protected void applyDirection() {
        getWindow().getDecorView().setLayoutDirection(
                L.isRtl() ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR);
    }

    @Override
    public void setContentView(int layoutResID) {
        setContentView(getLayoutInflater().inflate(layoutResID, null));
    }

    @Override
    public void setContentView(View view) {
        View shown = view;
        if (showTabs()) {
            LinearLayout root = new LinearLayout(this);
            root.setOrientation(LinearLayout.VERTICAL);
            root.addView(view, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
            root.addView(buildTabBar(), new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            shown = root;
        }
        super.setContentView(shown);
        applyDirection();
    }

    // ---------- Neeche ki tab bar (har screen par) ----------

    /** PIN wali screen par tab bar nahi dikhti. */
    protected boolean showTabs() {
        return !(this instanceof PinActivity);
    }

    /** Ye screen kis tab ki hai (us tab ko rang milta hai). */
    protected int currentTab() {
        if (this instanceof MainActivity) {
            return TAB_HOME;
        }
        if (this instanceof TodayActivity || this instanceof RegisterActivity
                || this instanceof TeacherAttendanceActivity || this instanceof PeriodCheckActivity) {
            return TAB_HAZRI;
        }
        if (this instanceof FeesActivity || this instanceof ClassFeesActivity
                || this instanceof StudentFeesActivity) {
            return TAB_FEES;
        }
        if (this instanceof NoticesActivity || this instanceof NoticeEditActivity) {
            return TAB_HOME;
        }
        if (this instanceof ClassesActivity || this instanceof ClassHomeActivity
                || this instanceof StudentsActivity || this instanceof StudentPickerActivity
                || this instanceof ReportDetailActivity || this instanceof MonthlyReportActivity) {
            return TAB_CLASSES;
        }
        return TAB_SETTINGS;
    }

    /** Tab ki apni pehli screen (sub-screen nahi) */
    private boolean isTabRoot() {
        return this instanceof MainActivity || this instanceof TodayActivity
                || this instanceof FeesActivity
                || this instanceof ClassesActivity || this instanceof SettingsActivity;
    }

    private View buildTabBar() {
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.VERTICAL);

        View line = new View(this);
        line.setBackgroundColor(0x33808080);
        bar.addView(line, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 1));

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        String[] keys = {"tab_home", "tab_hazri", "tab_fees", "tab_classes", "tab_settings"};
        int cur = currentTab();
        for (int i = 0; i < keys.length; i++) {
            TextView tv = new TextView(this);
            tv.setText(L.t(keys[i]));
            tv.setGravity(android.view.Gravity.CENTER);
            tv.setTextSize(12);
            tv.setTypeface(Typeface.DEFAULT_BOLD);
            tv.setMaxLines(1);
            tv.setEllipsize(android.text.TextUtils.TruncateAt.END);
            tv.setPadding(Util.dp(this, 2), 0, Util.dp(this, 2), 0);
            if (i == cur) {
                tv.setTextColor(0xFF1B7F5C);
                tv.setBackgroundColor(0x221B7F5C);
            } else {
                tv.setAlpha(0.75f);
            }
            final int tab = i;
            tv.setOnClickListener(v -> goTab(tab));
            row.addView(tv, new LinearLayout.LayoutParams(0, Util.dp(this, 56), 1f));
        }
        bar.addView(row, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return bar;
    }

    /** Tab dabane par: pichli screens hata kar Home par jao, aur Home us tab ko khol deta hai. */
    protected void goTab(int tab) {
        if (tab == currentTab() && isTabRoot()) {
            return;
        }
        Intent i = new Intent(this, MainActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        if (tab != TAB_HOME) {
            i.putExtra("open_tab", tab);
        }
        startActivity(i);
        overridePendingTransition(0, 0);
    }

    protected void enableBack() {
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    // ---------- Chhote madadgar ----------

    protected String t(String key) {
        return L.t(key);
    }

    protected void toast(String text) {
        Toast.makeText(this, text, Toast.LENGTH_SHORT).show();
    }

    protected AlertDialog.Builder builder() {
        return new AlertDialog.Builder(this);
    }

    protected AlertDialog showDialog(AlertDialog.Builder b) {
        AlertDialog d = b.create();
        d.show();
        if (d.getWindow() != null) {
            d.getWindow().getDecorView().setLayoutDirection(
                    L.isRtl() ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR);
        }
        return d;
    }

    /** Dialog ke andar rakhne ke liye khana (padding ke saath). */
    protected LinearLayout box(View... views) {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(Util.dp(this, 20), Util.dp(this, 12), Util.dp(this, 20), Util.dp(this, 4));
        for (View v : views) {
            l.addView(v);
        }
        return l;
    }

    protected EditText field(String hint, String value) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setText(value);
        e.setSingleLine(true);
        return e;
    }

    // ---------- Teacher chunna aur rang-birange button ----------

    protected interface TeacherPick {
        void onPick(DatabaseHelper.Teacher teacher);
    }

    /** Teachers ki list dikha kar ek chunwata hai. allowNone = "koi nahi" ka option (teacher = null). */
    protected void showTeacherPicker(boolean allowNone, final TeacherPick cb) {
        final List<DatabaseHelper.Teacher> list = db.getTeachers();
        if (list.isEmpty()) {
            toast(t("teacher_pick_empty"));
            return;
        }
        final int offset = allowNone ? 1 : 0;
        CharSequence[] items = new CharSequence[list.size() + offset];
        if (allowNone) {
            items[0] = t("teacher_pick_none");
        }
        for (int i = 0; i < list.size(); i++) {
            DatabaseHelper.Teacher th = list.get(i);
            items[i + offset] = Util.isEmpty(th.subject) ? th.name : th.name + "  (" + th.subject + ")";
        }
        showDialog(builder()
                .setTitle(t("teacher_pick_title"))
                .setItems(items, (d, which) -> {
                    if (allowNone && which == 0) {
                        cb.onPick(null);
                    } else {
                        cb.onPick(list.get(which - offset));
                    }
                })
                .setNegativeButton(t("cancel"), null));
    }

    // ---------- Parents ko message bhejne ki list (fees yaad dahani, notice) ----------

    /**
     * Har item: {naam, phone, message}. Naam dabao to WhatsApp mein message tayyar khulta hai
     * (bhejna aap ko khud dabana hota hai), lamba dabao to SMS. Jis ko bhej diya us par tick lag jata hai.
     */
    protected void showSendList(String title, final List<String[]> items) {
        if (items.isEmpty()) {
            toast(t("send_none"));
            return;
        }
        final List<String> labels = new java.util.ArrayList<>();
        for (String[] it : items) {
            labels.add(it[0] + "  (" + (Util.isEmpty(it[1]) ? t("no_phone") : it[1]) + ")");
        }
        final android.widget.ArrayAdapter<String> adapter = new android.widget.ArrayAdapter<>(
                this, android.R.layout.simple_list_item_1, labels);
        android.widget.ListView lv = new android.widget.ListView(this);
        lv.setAdapter(adapter);
        lv.setOnItemClickListener((parent, view, position, id) -> {
            String[] it = items.get(position);
            if (Util.openWhatsApp(this, it[1], it[2])) {
                String label = labels.get(position);
                if (!label.startsWith("\u2713 ")) {
                    labels.set(position, "\u2713 " + label);
                    adapter.notifyDataSetChanged();
                }
            }
        });
        lv.setOnItemLongClickListener((parent, view, position, id) -> {
            String[] it = items.get(position);
            Util.openSms(this, it[1], it[2]);
            return true;
        });
        showDialog(builder()
                .setTitle(title)
                .setMessage(t("send_hint"))
                .setView(lv)
                .setPositiveButton(t("close"), null));
    }

    /** Code se banne wale button (class buttons, timetable ke khane) */
    protected MaterialButton mbtn(String text, int tint) {
        MaterialButton b = new MaterialButton(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setMaxLines(5);
        b.setBackgroundTintList(ColorStateList.valueOf(tint));
        b.setTextColor(Color.WHITE);
        return b;
    }

    // ---------- School ka naam aur logo (Home aur Setting dono mein) ----------

    /** Naam ya logo badalne ke baad screen ko dobara taza karne ke liye */
    protected void onSchoolChanged() {
    }

    protected void showSchoolDialog() {
        final EditText et = field(t("school_hint"), Prefs.school(this));
        showDialog(builder()
                .setTitle(t("school_dialog_title"))
                .setView(box(et))
                .setPositiveButton(t("save"), (d, w) -> {
                    Prefs.setSchool(this, et.getText().toString().trim());
                    onSchoolChanged();
                })
                .setNeutralButton(t("logo_btn"), (d, w) -> showLogoOptions())
                .setNegativeButton(t("cancel"), null));
    }

    private void showLogoOptions() {
        CharSequence[] items = {t("logo_choose"), t("logo_remove")};
        showDialog(builder()
                .setTitle(t("logo_btn"))
                .setItems(items, (d, which) -> {
                    if (which == 0) {
                        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                        i.addCategory(Intent.CATEGORY_OPENABLE);
                        i.setType("image/*");
                        startActivityForResult(i, REQ_LOGO);
                    } else {
                        //noinspection ResultOfMethodCallIgnored
                        Util.logoFile(this).delete();
                        toast(t("saved"));
                        onSchoolChanged();
                    }
                }));
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_LOGO && resultCode == RESULT_OK && data != null && data.getData() != null) {
            if (Util.saveLogo(this, data.getData())) {
                toast(t("logo_saved"));
                onSchoolChanged();
            } else {
                toast(t("logo_failed"));
            }
        }
    }
}
