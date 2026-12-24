package com.schoolhazri.app;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.SpannableStringBuilder;
import android.text.TextWatcher;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/** Student chunne ki screen: class ke andar se (report ke liye) ya poore school mein dhoondne ke liye. */
public class StudentPickerActivity extends BaseActivity {

    private long classId;
    private EditText etSearch;
    private ListView list;
    private List<DatabaseHelper.Student> results = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_picker);
        enableBack();

        classId = getIntent().getLongExtra("class_id", -1);
        setTitle(classId > 0 ? t("pick_student_title") : t("search_title"));

        etSearch = findViewById(R.id.etSearch);
        etSearch.setHint(t("search_hint"));
        list = findViewById(R.id.list);
        TextView empty = findViewById(R.id.tvEmpty);
        empty.setText(t("no_results"));
        list.setEmptyView(empty);

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                load();
            }
        });

        list.setOnItemClickListener((parent, view, position, id) -> {
            Intent i = new Intent(this, ReportDetailActivity.class);
            i.putExtra("student_id", results.get(position).id);
            startActivity(i);
        });

        load();
    }

    private void load() {
        results = db.searchStudents(etSearch.getText().toString(), classId);
        List<CharSequence> rows = new ArrayList<>();
        for (DatabaseHelper.Student s : results) {
            SpannableStringBuilder sb = new SpannableStringBuilder();
            String roll = Util.isEmpty(s.roll) ? "-" : s.roll;
            PdfUtil.append(sb, roll + ".  " + s.name, true, 1.1f);
            sb.append("\n");
            if (classId > 0) {
                if (!Util.isEmpty(s.father)) {
                    sb.append(L.f("father_label", s.father));
                }
            } else {
                sb.append(L.f("rpt_class", s.className));
                if (!Util.isEmpty(s.father)) {
                    sb.append("   |   ");
                    sb.append(L.f("father_label", s.father));
                }
            }
            rows.add(sb);
        }
        list.setAdapter(new ArrayAdapter<CharSequence>(this, android.R.layout.simple_list_item_1, rows));
    }
}
