package com.schoolhazri.app;

import android.app.ActivityManager;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

/** Saari screens ki common cheezein: zaban, seedha/ulta layout, PIN, dialog, school ka naam. */
public abstract class BaseActivity extends AppCompatActivity {

    protected static final int REQ_LOGO = 9001;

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
        super.setContentView(layoutResID);
        applyDirection();
    }

    @Override
    public void setContentView(View view) {
        super.setContentView(view);
        applyDirection();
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
