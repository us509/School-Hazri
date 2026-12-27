package com.schoolhazri.app;

import android.content.Intent;
import android.os.Bundle;
import android.text.SpannableStringBuilder;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ListView;
import android.widget.TextView;

import java.io.File;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Notices, date sheet aur paper ki list. Ek jagah likho, phir parents ko bhejo ya PDF/text share karo. */
public class NoticesActivity extends BaseActivity {

    private ListView list;
    private List<DatabaseHelper.Notice> notices = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_list_actions);
        setTitle(t("notices_title"));
        enableBack();

        Button btnNew = findViewById(R.id.btnTop1);
        btnNew.setText(t("btn_new_notice"));
        btnNew.setOnClickListener(v -> startActivity(new Intent(this, NoticeEditActivity.class)));

        list = findViewById(R.id.list);
        TextView empty = findViewById(R.id.tvEmpty);
        empty.setText(t("no_notices"));
        list.setEmptyView(empty);
        list.setOnItemClickListener((parent, view, position, id) -> showActions(notices.get(position)));
    }

    @Override
    protected void onResume() {
        super.onResume();
        load();
    }

    static String kindName(int kind) {
        if (kind == 1) {
            return L.t("kind_datesheet");
        } else if (kind == 2) {
            return L.t("kind_paper");
        }
        return L.t("kind_notice");
    }

    private void load() {
        notices = db.getNotices();
        List<CharSequence> rows = new ArrayList<>();
        for (DatabaseHelper.Notice n : notices) {
            SpannableStringBuilder sb = new SpannableStringBuilder();
            PdfUtil.append(sb, n.title, true, 1.15f);
            sb.append("\n").append(kindName(n.kind)).append("   |   ").append(L.dateShort(n.date));
            sb.append("\n").append(n.classId > 0 ? L.f("notice_for_class", n.className) : L.t("notice_for_all"));
            rows.add(sb);
        }
        list.setAdapter(new ArrayAdapter<CharSequence>(this, android.R.layout.simple_list_item_1, rows));
    }

    // ---------- Notice ka text ----------

    static String noticeText(BaseActivity a, DatabaseHelper.Notice n) {
        StringBuilder sb = new StringBuilder();
        String school = Prefs.school(a);
        if (!Util.isEmpty(school)) {
            sb.append(school).append("\n\n");
        }
        sb.append(n.title).append("\n");
        sb.append(L.dateShort(n.date)).append("\n");
        if (n.classId > 0) {
            sb.append(L.f("notice_for_class", n.className)).append("\n");
        }
        if (!Util.isEmpty(n.body)) {
            sb.append("\n").append(n.body.trim());
        }
        return sb.toString();
    }

    // ---------- Ek notice par kaam ----------

    private void showActions(final DatabaseHelper.Notice n) {
        CharSequence[] items = {
                t("notice_send_parents"), t("notice_share_text"), t("notice_share_pdf"),
                t("edit"), t("delete")
        };
        showDialog(builder()
                .setTitle(n.title)
                .setItems(items, (d, which) -> {
                    if (which == 0) {
                        sendToParents(n);
                    } else if (which == 1) {
                        shareText(n);
                    } else if (which == 2) {
                        sharePdf(n);
                    } else if (which == 3) {
                        Intent i = new Intent(this, NoticeEditActivity.class);
                        i.putExtra("notice_id", n.id);
                        startActivity(i);
                    } else {
                        confirmDelete(n);
                    }
                })
                .setNegativeButton(t("close"), null));
    }

    private void sendToParents(DatabaseHelper.Notice n) {
        String message = noticeText(this, n);
        List<String[]> items = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        int skipped = 0;
        for (DatabaseHelper.Student s : db.getStudentsForNotice(n.classId)) {
            String key = Util.normalizePhone(s.phone);
            if (key.isEmpty()) {
                skipped++;
                continue;
            }
            if (!seen.add(key)) {
                continue; // bhai behen ka number ek hi ho to ek hi message
            }
            String label = n.classId > 0 ? s.name : s.name + " (" + s.className + ")";
            items.add(new String[]{label, s.phone, message});
        }
        if (skipped > 0) {
            toast(L.f("notice_skipped", skipped));
        }
        showSendList(L.f("notice_send_title", items.size()), items);
    }

    private void shareText(DatabaseHelper.Notice n) {
        Intent i = new Intent(Intent.ACTION_SEND);
        i.setType("text/plain");
        i.putExtra(Intent.EXTRA_TEXT, noticeText(this, n));
        startActivity(Intent.createChooser(i, t("share")));
    }

    private void sharePdf(DatabaseHelper.Notice n) {
        SpannableStringBuilder sb = new SpannableStringBuilder();
        String school = Prefs.school(this);
        if (!Util.isEmpty(school)) {
            PdfUtil.append(sb, school + "\n\n", true, 1.5f);
        }
        PdfUtil.append(sb, n.title + "\n", true, 1.4f);
        PdfUtil.append(sb, L.dateShort(n.date) + "\n", false, 1f);
        if (n.classId > 0) {
            PdfUtil.append(sb, L.f("notice_for_class", n.className) + "\n", false, 1f);
        }
        PdfUtil.append(sb, "\n" + (n.body == null ? "" : n.body.trim()) + "\n", false, 1.1f);

        File f = PdfUtil.makeFile(this, "Notice_" + n.title, sb);
        if (f == null) {
            toast(t("pdf_failed"));
        } else {
            PdfUtil.share(this, f);
        }
    }

    private void confirmDelete(final DatabaseHelper.Notice n) {
        showDialog(builder()
                .setTitle(t("sure"))
                .setMessage(L.f("notice_confirm_delete", n.title))
                .setPositiveButton(t("delete"), (d, w) -> {
                    db.deleteNotice(n.id);
                    load();
                })
                .setNegativeButton(t("cancel"), null));
    }
}
