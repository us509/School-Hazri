package com.schoolhazri.app;

import android.content.Intent;
import android.os.Bundle;
import android.text.SpannableStringBuilder;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Classes tab: nayi class, student dhoondna, aur classes ki list (dabao to class ka menu khule). */
public class ClassesActivity extends BaseActivity {

    private ListView list;
    private List<DatabaseHelper.SchoolClass> classes = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_list_actions);
        setTitle(t("classes_title"));

        Button btnAdd = findViewById(R.id.btnTop1);
        Button btnSearch = findViewById(R.id.btnTop2);
        btnAdd.setText(t("btn_add_class"));
        btnSearch.setText(t("btn_search"));
        btnSearch.setVisibility(android.view.View.VISIBLE);
        btnAdd.setOnClickListener(v -> showAddClassDialog());
        btnSearch.setOnClickListener(v -> {
            Intent i = new Intent(this, StudentPickerActivity.class);
            i.putExtra("class_id", -1L);
            startActivity(i);
        });

        list = findViewById(R.id.list);
        TextView empty = findViewById(R.id.tvEmpty);
        empty.setText(t("no_classes"));
        list.setEmptyView(empty);

        list.setOnItemClickListener((parent, view, position, id) -> {
            Intent i = new Intent(this, ClassHomeActivity.class);
            i.putExtra("class_id", classes.get(position).id);
            startActivity(i);
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        load();
    }

    private void showAddClassDialog() {
        final EditText et = field(t("class_name_hint"), "");
        showDialog(builder()
                .setTitle(t("add_class_title"))
                .setView(box(et))
                .setPositiveButton(t("save"), (d, w) -> {
                    String name = et.getText().toString().trim();
                    if (name.isEmpty()) {
                        toast(t("class_name_required"));
                        return;
                    }
                    if (db.classExists(name, -1)) {
                        toast(t("class_exists"));
                        return;
                    }
                    db.addClass(name);
                    toast(t("saved"));
                    load();
                })
                .setNegativeButton(t("cancel"), null));
    }

    private void load() {
        classes = db.getClasses();

        String todayIso = DateUtil.today();
        Map<Long, DatabaseHelper.ClassDay> days = new HashMap<>();
        for (DatabaseHelper.ClassDay d : db.getClassDays(todayIso)) {
            days.put(d.id, d);
        }
        String dateText = L.dateShort(todayIso);

        List<CharSequence> rows = new ArrayList<>();
        for (DatabaseHelper.SchoolClass c : classes) {
            SpannableStringBuilder sb = new SpannableStringBuilder();
            PdfUtil.append(sb, c.name, true, 1.3f);
            if (c.mode == 1) {
                sb.append("   ").append(L.t("tag_period"));
            }
            sb.append("\n");
            sb.append(L.f("class_row_info", dateText, c.studentCount));
            sb.append("\n");
            DatabaseHelper.ClassDay d = days.get(c.id);
            if (d != null && (d.present + d.absent + d.leave) > 0) {
                sb.append(L.f("class_row_today", d.present, d.absent, d.leave));
            } else {
                sb.append(L.t("class_row_pending"));
            }
            rows.add(sb);
        }
        list.setAdapter(new ArrayAdapter<CharSequence>(this, android.R.layout.simple_list_item_1, rows));
    }
}
