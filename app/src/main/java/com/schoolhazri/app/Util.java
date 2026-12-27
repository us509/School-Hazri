package com.schoolhazri.app;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.util.Base64;
import android.widget.Toast;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;

/** Chhote chhote madadgar kaam. */
public final class Util {

    private Util() {
    }

    public static boolean isEmpty(String s) {
        return s == null || s.trim().isEmpty();
    }

    /** Raqam ko "Rs 12,500" ki shakl mein */
    public static String money(long amount) {
        return "Rs " + String.format(java.util.Locale.US, "%,d", amount);
    }

    public static int dp(Context c, int value) {
        return (int) (value * c.getResources().getDisplayMetrics().density);
    }

    // ---------- Logo ----------

    public static File logoFile(Context c) {
        return new File(c.getFilesDir(), "school_logo.png");
    }

    public static Bitmap loadLogo(Context c) {
        File f = logoFile(c);
        if (!f.exists()) {
            return null;
        }
        return BitmapFactory.decodeFile(f.getAbsolutePath());
    }

    /** Phone se chuni hui tasveer ko chhota karke app ke andar save karta hai. */
    public static boolean saveLogo(Context c, Uri uri) {
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            InputStream in1 = c.getContentResolver().openInputStream(uri);
            if (in1 == null) {
                return false;
            }
            try {
                BitmapFactory.decodeStream(in1, null, bounds);
            } finally {
                in1.close();
            }

            int sample = 1;
            while (bounds.outWidth / sample > 512 || bounds.outHeight / sample > 512) {
                sample *= 2;
            }
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inSampleSize = sample;

            InputStream in2 = c.getContentResolver().openInputStream(uri);
            if (in2 == null) {
                return false;
            }
            Bitmap bmp;
            try {
                bmp = BitmapFactory.decodeStream(in2, null, opts);
            } finally {
                in2.close();
            }
            if (bmp == null) {
                return false;
            }

            int max = Math.max(bmp.getWidth(), bmp.getHeight());
            if (max > 256) {
                float scale = 256f / max;
                bmp = Bitmap.createScaledBitmap(bmp,
                        Math.max(1, Math.round(bmp.getWidth() * scale)),
                        Math.max(1, Math.round(bmp.getHeight() * scale)), true);
            }

            FileOutputStream out = new FileOutputStream(logoFile(c));
            try {
                bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
            } finally {
                out.close();
            }
            return true;
        } catch (Exception e) {
            ErrorLog.log(c, "Logo save", e);
            return false;
        }
    }

    /** Backup file ke liye logo ko text (base64) mein badalta hai. Logo na ho to "". */
    public static String logoBase64(Context c) {
        File f = logoFile(c);
        if (!f.exists()) {
            return "";
        }
        try {
            FileInputStream in = new FileInputStream(f);
            try {
                ByteArrayOutputStream bos = new ByteArrayOutputStream();
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) != -1) {
                    bos.write(buf, 0, n);
                }
                return Base64.encodeToString(bos.toByteArray(), Base64.NO_WRAP);
            } finally {
                in.close();
            }
        } catch (Exception e) {
            return "";
        }
    }

    public static void saveLogoFromBase64(Context c, String b64) {
        if (isEmpty(b64)) {
            return;
        }
        try {
            byte[] data = Base64.decode(b64, Base64.DEFAULT);
            FileOutputStream out = new FileOutputStream(logoFile(c));
            try {
                out.write(data);
            } finally {
                out.close();
            }
        } catch (Exception e) {
            ErrorLog.log(c, "Logo restore", e);
        }
    }

    // ---------- Phone number aur message ----------

    /** 0300... ya +92300... dono ko 92300... bana deta hai (wa.me ke liye). */
    public static String normalizePhone(String raw) {
        String digits = raw == null ? "" : raw.replaceAll("[^0-9]", "");
        if (digits.startsWith("00")) {
            digits = digits.substring(2);
        } else if (digits.startsWith("0")) {
            digits = "92" + digits.substring(1);
        }
        return digits;
    }

    public static boolean openWhatsApp(Activity a, String phone, String text) {
        if (isEmpty(phone)) {
            Toast.makeText(a, L.t("no_number"), Toast.LENGTH_SHORT).show();
            return false;
        }
        Uri uri = Uri.parse("https://wa.me/" + normalizePhone(phone) + "?text=" + Uri.encode(text));
        try {
            a.startActivity(new Intent(Intent.ACTION_VIEW, uri));
            return true;
        } catch (ActivityNotFoundException e) {
            ErrorLog.log(a, "WhatsApp kholna", e);
            Toast.makeText(a, L.t("no_whatsapp"), Toast.LENGTH_SHORT).show();
            return false;
        }
    }

    public static boolean openSms(Activity a, String phone, String text) {
        if (isEmpty(phone)) {
            Toast.makeText(a, L.t("no_number"), Toast.LENGTH_SHORT).show();
            return false;
        }
        Intent i = new Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:" + Uri.encode(phone.trim())));
        i.putExtra("sms_body", text);
        try {
            a.startActivity(i);
            return true;
        } catch (ActivityNotFoundException e) {
            ErrorLog.log(a, "SMS kholna", e);
            Toast.makeText(a, L.t("no_sms"), Toast.LENGTH_SHORT).show();
            return false;
        }
    }
}
