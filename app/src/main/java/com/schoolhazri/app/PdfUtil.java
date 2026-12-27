package com.schoolhazri.app;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;
import android.text.Layout;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.StaticLayout;
import android.text.TextDirectionHeuristics;
import android.text.TextPaint;
import android.text.style.RelativeSizeSpan;
import android.text.style.StyleSpan;

import androidx.core.content.FileProvider;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;

/** Text se A4 PDF banata hai (pages khud banta hai) aur share karta hai. */
public final class PdfUtil {

    private static final int PAGE_WIDTH = 595;
    private static final int PAGE_HEIGHT = 842;
    private static final int MARGIN = 48;
    private static final int FOOTER = 24;
    private static final int FONT_SIZE = 12;

    private PdfUtil() {
    }

    /** sb ke aakhir mein text jodta hai, chaho to mota aur bada. */
    public static void append(SpannableStringBuilder sb, String text, boolean bold, float size) {
        int start = sb.length();
        sb.append(text);
        if (bold) {
            sb.setSpan(new StyleSpan(Typeface.BOLD), start, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        if (size != 1f) {
            sb.setSpan(new RelativeSizeSpan(size), start, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
    }

    /** @return kul pages */
    public static int create(CharSequence text, boolean rtl, OutputStream out) throws IOException {
        if (text == null || text.length() == 0) {
            return 0;
        }

        int contentWidth = PAGE_WIDTH - 2 * MARGIN;
        int contentHeight = PAGE_HEIGHT - 2 * MARGIN - FOOTER;

        TextPaint paint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor(Color.BLACK);
        paint.setTextSize(FONT_SIZE);

        StaticLayout layout = StaticLayout.Builder
                .obtain(text, 0, text.length(), paint, contentWidth)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(0f, 1.25f)
                .setIncludePad(false)
                .setTextDirection(rtl ? TextDirectionHeuristics.RTL : TextDirectionHeuristics.FIRSTSTRONG_LTR)
                .build();

        TextPaint numberPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        numberPaint.setColor(Color.DKGRAY);
        numberPaint.setTextSize(10);
        numberPaint.setTextAlign(Paint.Align.CENTER);

        PdfDocument doc = new PdfDocument();
        try {
            int lineCount = layout.getLineCount();
            int line = 0;
            int pageNo = 0;

            while (line < lineCount) {
                int startTop = layout.getLineTop(line);
                int end = line;
                while (end < lineCount && layout.getLineBottom(end) - startTop <= contentHeight) {
                    end++;
                }
                if (end == line) {
                    end = line + 1;
                }
                int endBottom = layout.getLineBottom(end - 1);

                pageNo++;
                PdfDocument.PageInfo info =
                        new PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNo).create();
                PdfDocument.Page page = doc.startPage(info);
                Canvas canvas = page.getCanvas();

                canvas.save();
                canvas.clipRect(MARGIN, MARGIN, MARGIN + contentWidth, MARGIN + (endBottom - startTop));
                canvas.translate(MARGIN, MARGIN - startTop);
                layout.draw(canvas);
                canvas.restore();

                canvas.drawText(String.valueOf(pageNo), PAGE_WIDTH / 2f, PAGE_HEIGHT - MARGIN + 8, numberPaint);

                doc.finishPage(page);
                line = end;
            }

            doc.writeTo(out);
            out.flush();
            return pageNo;
        } finally {
            doc.close();
        }
    }

    /** PDF ko app ke cache folder mein banata hai. Nakaam hone par null. */
    public static File makeFile(Context c, String baseName, CharSequence text) {
        try {
            File dir = new File(c.getCacheDir(), "reports");
            if (!dir.exists() && !dir.mkdirs()) {
                return null;
            }
            String safe = baseName == null ? "" : baseName.replaceAll("[^A-Za-z0-9_-]", "_");
            if (safe.replace("_", "").isEmpty()) {
                safe = "report";
            }
            File f = new File(dir, safe + "_" + DateUtil.today() + ".pdf");
            FileOutputStream out = new FileOutputStream(f);
            try {
                create(text, L.isRtl(), out);
            } finally {
                out.close();
            }
            return f;
        } catch (Exception e) {
            ErrorLog.log(c, "PDF banana", e);
            return null;
        }
    }

    public static void share(Activity a, File f) {
        try {
            Uri uri = FileProvider.getUriForFile(a, a.getPackageName() + ".fileprovider", f);
            Intent i = new Intent(Intent.ACTION_SEND);
            i.setType("application/pdf");
            i.putExtra(Intent.EXTRA_STREAM, uri);
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            a.startActivity(Intent.createChooser(i, L.t("btn_send_pdf")));
        } catch (Exception e) {
            ErrorLog.log(a, "PDF share", e);
            android.widget.Toast.makeText(a, L.t("pdf_failed"), android.widget.Toast.LENGTH_SHORT).show();
        }
    }
}
