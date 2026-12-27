package com.schoolhazri.app;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputFilter;
import android.text.InputType;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class SettingsActivity extends BaseActivity {

    private static final int REQ_BACKUP = 9101;
    private static final int REQ_RESTORE = 9102;

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private AlertDialog busyDialog;

    private Button btnLang;
    private Button btnPin;
    private Button btnPeriods;
    private Button btnErrors;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);
        setTitle(t("set_title"));
        enableBack();

        btnLang = findViewById(R.id.btnLang);
        btnPin = findViewById(R.id.btnPin);
        Button btnSchool = findViewById(R.id.btnSchoolSet);
        Button btnTeachers = findViewById(R.id.btnTeachers);
        Button btnTimetable = findViewById(R.id.btnTimetable);
        btnPeriods = findViewById(R.id.btnPeriods);
        btnErrors = findViewById(R.id.btnErrors);
        Button btnBackup = findViewById(R.id.btnBackup);
        Button btnRestore = findViewById(R.id.btnRestore);
        Button btnReset = findViewById(R.id.btnReset);
        ((TextView) findViewById(R.id.tvAbout)).setText(t("about_text"));

        btnSchool.setText(t("set_school"));
        btnTeachers.setText(t("set_teachers"));
        btnTimetable.setText(t("set_timetable"));
        btnBackup.setText(t("set_backup"));
        btnRestore.setText(t("set_restore"));
        btnReset.setText(t("set_reset"));
        refreshTexts();

        btnLang.setOnClickListener(v -> showLanguageDialog());
        btnSchool.setOnClickListener(v -> showSchoolDialog());
        btnTeachers.setOnClickListener(v -> startActivity(new Intent(this, TeachersActivity.class)));
        btnTimetable.setOnClickListener(v -> startActivity(new Intent(this, TimetableActivity.class)));
        btnPeriods.setOnClickListener(v -> showPeriodsDialog());
        btnErrors.setOnClickListener(v -> startActivity(new Intent(this, ErrorReportActivity.class)));
        btnPin.setOnClickListener(v -> onPinClicked());
        btnBackup.setOnClickListener(v -> startBackup());
        btnRestore.setOnClickListener(v -> startRestore());
        btnReset.setOnClickListener(v -> confirmReset1());
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshTexts();
    }

    private void refreshTexts() {
        btnPeriods.setText(L.f("set_periods", Prefs.periods(this)));
        btnErrors.setText(L.f("set_errors", ErrorLog.count(this)));
        btnLang.setText(L.f("set_language_current", langName(L.get())));
        btnPin.setText(Prefs.pinEnabled(this) ? t("set_pin_on") : t("set_pin"));
    }

    private String langName(int lang) {
        switch (lang) {
            case L.EN:
                return t("lang_en");
            case L.UR:
                return t("lang_ur");
            case L.HI:
                return t("lang_hi");
            case L.AR:
                return t("lang_ar");
            case L.PA:
                return t("lang_pa");
            default:
                return t("lang_ru");
        }
    }

    // ---------- Zaban ----------

    private void showLanguageDialog() {
        CharSequence[] names = new CharSequence[L.COUNT];
        for (int i = 0; i < L.COUNT; i++) {
            names[i] = langName(i);
        }
        showDialog(builder()
                .setTitle(t("set_language"))
                .setSingleChoiceItems(names, L.get(), (d, which) -> {
                    Prefs.setLang(this, which);
                    d.dismiss();
                    recreate();
                })
                .setNegativeButton(t("cancel"), null));
    }

    // ---------- Roz ke kitne periods ----------

    private void showPeriodsDialog() {
        final EditText et = field(t("periods_hint"), String.valueOf(Prefs.periods(this)));
        et.setInputType(InputType.TYPE_CLASS_NUMBER);
        et.setFilters(new InputFilter[]{new InputFilter.LengthFilter(2)});
        showDialog(builder()
                .setTitle(t("periods_title"))
                .setView(box(et))
                .setPositiveButton(t("save"), (d, w) -> {
                    int n;
                    try {
                        n = Integer.parseInt(et.getText().toString().trim());
                    } catch (NumberFormatException e) {
                        n = 0;
                    }
                    if (n < 1 || n > 12) {
                        toast(t("periods_invalid"));
                        return;
                    }
                    Prefs.setPeriods(this, n);
                    toast(t("saved"));
                    refreshTexts();
                })
                .setNegativeButton(t("cancel"), null));
    }

    // ---------- PIN ----------

    private EditText pinField(String hint) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        e.setFilters(new InputFilter[]{new InputFilter.LengthFilter(4)});
        return e;
    }

    private void onPinClicked() {
        if (!Prefs.pinEnabled(this)) {
            showSetPin();
            return;
        }
        CharSequence[] items = {t("pin_change"), t("pin_remove"), t("pin_lock_now")};
        showDialog(builder()
                .setTitle(t("set_pin_on"))
                .setItems(items, (d, which) -> {
                    if (which == 0) {
                        showSetPin();
                    } else if (which == 1) {
                        Prefs.setPin(this, "");
                        toast(t("pin_removed"));
                        refreshTexts();
                    } else {
                        Session.unlocked = false;
                        startActivity(new Intent(this, PinActivity.class));
                    }
                }));
    }

    private void showSetPin() {
        final EditText e1 = pinField(t("pin_new"));
        final EditText e2 = pinField(t("pin_confirm"));
        showDialog(builder()
                .setTitle(t("set_pin"))
                .setMessage(t("pin_warn"))
                .setView(box(e1, e2))
                .setPositiveButton(t("save"), (d, w) -> {
                    String p1 = e1.getText().toString();
                    String p2 = e2.getText().toString();
                    if (p1.length() != 4) {
                        toast(t("pin_len"));
                    } else if (!p1.equals(p2)) {
                        toast(t("pin_mismatch"));
                    } else {
                        Prefs.setPin(this, p1);
                        Session.unlocked = true;
                        toast(t("pin_set_done"));
                        refreshTexts();
                    }
                })
                .setNegativeButton(t("cancel"), null));
    }

    // ---------- Backup ----------

    private void showBusy() {
        busyDialog = showDialog(builder().setMessage(t("working")).setCancelable(false));
    }

    private void hideBusy() {
        if (busyDialog != null) {
            busyDialog.dismiss();
            busyDialog = null;
        }
    }

    private void startBackup() {
        Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("application/json");
        i.putExtra(Intent.EXTRA_TITLE, "SchoolHazri_Backup_" + DateUtil.today() + ".json");
        startActivityForResult(i, REQ_BACKUP);
    }

    private void doBackup(final Uri uri) {
        showBusy();
        executor.execute(() -> {
            String error = null;
            try {
                OutputStream out = getContentResolver().openOutputStream(uri, "wt");
                if (out == null) {
                    throw new IOException("-");
                }
                try {
                    BackupManager.export(this, out);
                } finally {
                    out.close();
                }
            } catch (Exception e) {
                ErrorLog.log(this, "Backup", e);
                error = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
            }
            final String err = error;
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                hideBusy();
                if (err != null) {
                    refreshTexts();
                    toast(L.f("backup_failed", err));
                } else {
                    Prefs.setLastBackup(this, System.currentTimeMillis());
                    showBackupDone(uri);
                }
            });
        });
    }

    private void showBackupDone(final Uri uri) {
        showDialog(builder()
                .setTitle(t("backup_done"))
                .setMessage(t("backup_done_msg"))
                .setPositiveButton(t("share"), (d, w) -> {
                    Intent i = new Intent(Intent.ACTION_SEND);
                    i.setType("*/*");
                    i.putExtra(Intent.EXTRA_STREAM, uri);
                    i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    startActivity(Intent.createChooser(i, t("share")));
                })
                .setNegativeButton(t("close"), null));
    }

    // ---------- Restore ----------

    private void startRestore() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("*/*");
        startActivityForResult(i, REQ_RESTORE);
    }

    private void showRestoreChoice(final Uri uri) {
        CharSequence[] items = {t("restore_replace"), t("restore_merge")};
        showDialog(builder()
                .setTitle(t("restore_how"))
                .setItems(items, (d, which) -> {
                    if (which == 0) {
                        showDialog(builder()
                                .setTitle(t("sure"))
                                .setMessage(t("restore_confirm_replace"))
                                .setPositiveButton(t("continue"), (d2, w2) -> doRestore(uri, false))
                                .setNegativeButton(t("cancel"), null));
                    } else {
                        doRestore(uri, true);
                    }
                })
                .setNegativeButton(t("cancel"), null));
    }

    private void doRestore(final Uri uri, final boolean merge) {
        showBusy();
        executor.execute(() -> {
            int[] counts = null;
            String error = null;
            try {
                InputStream in = getContentResolver().openInputStream(uri);
                if (in == null) {
                    throw new IOException("-");
                }
                try {
                    counts = BackupManager.restore(this, in, merge);
                } finally {
                    in.close();
                }
            } catch (Exception e) {
                if (!BackupManager.BAD_FILE.equals(e.getMessage())) {
                    ErrorLog.log(this, "Restore", e);
                }
                error = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
            }
            final int[] fc = counts;
            final String err = error;
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                hideBusy();
                refreshTexts();
                if (err != null) {
                    if (BackupManager.BAD_FILE.equals(err)) {
                        toast(t("restore_bad"));
                    } else {
                        toast(L.f("restore_failed", err));
                    }
                } else if (fc != null) {
                    showDialog(builder()
                            .setTitle(t("ok"))
                            .setMessage(L.f("restore_done", fc[0], fc[1], fc[2], fc[3]))
                            .setPositiveButton(t("close"), null));
                }
            });
        });
    }

    // ---------- Poora data mitana ----------

    private void confirmReset1() {
        showDialog(builder()
                .setTitle(t("sure"))
                .setMessage(t("reset_confirm1"))
                .setPositiveButton(t("continue"), (d, w) -> confirmReset2())
                .setNegativeButton(t("cancel"), null));
    }

    private void confirmReset2() {
        showDialog(builder()
                .setTitle(t("sure"))
                .setMessage(t("reset_confirm2"))
                .setPositiveButton(t("delete"), (d, w) -> {
                    db.deleteEverything();
                    toast(t("reset_done"));
                })
                .setNegativeButton(t("cancel"), null));
    }

    // ---------- Result ----------

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null || data.getData() == null) {
            return;
        }
        if (requestCode == REQ_BACKUP) {
            doBackup(data.getData());
        } else if (requestCode == REQ_RESTORE) {
            showRestoreChoice(data.getData());
        }
    }

    @Override
    protected void onDestroy() {
        executor.shutdown();
        super.onDestroy();
    }
}
