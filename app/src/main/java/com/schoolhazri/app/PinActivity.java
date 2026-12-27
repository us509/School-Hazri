package com.schoolhazri.app;

import android.os.Bundle;
import android.text.Editable;
import android.text.InputFilter;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

public class PinActivity extends BaseActivity {

    private EditText etPin;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setTitle(t("pin_enter"));

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setPadding(Util.dp(this, 24), Util.dp(this, 24), Util.dp(this, 24), Util.dp(this, 24));

        TextView title = new TextView(this);
        title.setText(t("pin_enter"));
        title.setTextSize(22);
        title.setGravity(Gravity.CENTER);
        root.addView(title);

        etPin = new EditText(this);
        etPin.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        etPin.setFilters(new InputFilter[]{new InputFilter.LengthFilter(4)});
        etPin.setGravity(Gravity.CENTER);
        etPin.setTextSize(28);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                Util.dp(this, 200), LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Util.dp(this, 16);
        root.addView(etPin, lp);

        Button ok = new Button(this);
        ok.setText(t("ok"));
        LinearLayout.LayoutParams lp2 = new LinearLayout.LayoutParams(
                Util.dp(this, 200), LinearLayout.LayoutParams.WRAP_CONTENT);
        lp2.topMargin = Util.dp(this, 12);
        root.addView(ok, lp2);

        TextView forgot = new TextView(this);
        forgot.setText(t("pin_forgot"));
        forgot.setTextSize(14);
        forgot.setGravity(Gravity.CENTER);
        forgot.setPadding(0, Util.dp(this, 20), 0, Util.dp(this, 8));
        root.addView(forgot);

        setContentView(root);

        etPin.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                if (s.length() == 4) {
                    check();
                }
            }
        });
        ok.setOnClickListener(v -> check());
        forgot.setOnClickListener(v -> showForgot());
    }

    private void check() {
        String pin = etPin.getText().toString();
        if (Prefs.checkPin(this, pin)) {
            Session.unlocked = true;
            finish();
        } else {
            toast(t("pin_wrong"));
            etPin.setText("");
        }
    }

    private void showForgot() {
        final String school = Prefs.school(this);
        if (Util.isEmpty(school)) {
            showDialog(builder()
                    .setMessage(t("pin_forgot_no_school"))
                    .setPositiveButton(t("ok"), null));
            return;
        }
        final EditText et = field(t("school_hint"), "");
        showDialog(builder()
                .setTitle(t("pin_forgot"))
                .setMessage(t("pin_forgot_msg"))
                .setView(box(et))
                .setPositiveButton(t("ok"), (d, w) -> {
                    if (et.getText().toString().trim().equalsIgnoreCase(school.trim())) {
                        Prefs.setPin(this, "");
                        Session.unlocked = true;
                        toast(t("pin_removed"));
                        finish();
                    } else {
                        toast(t("pin_wrong"));
                    }
                })
                .setNegativeButton(t("cancel"), null));
    }

    @Override
    public void onBackPressed() {
        // PIN ke baghair app band ho jaye
        finishAffinity();
    }
}
