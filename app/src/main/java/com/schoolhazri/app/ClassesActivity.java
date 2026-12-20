package com.schoolhazri.app;

import android.content.Intent;
import android.os.Bundle;
import android.text.SpannableStringBuilder;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ClassesActivity extends BaseActivity {

    private ListView list;
    private List<DatabaseHelper.SchoolClass> classes = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_list_simple);
        setTitle(t("classes_title"));
        enableBack();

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
