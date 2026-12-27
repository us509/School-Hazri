package com.schoolhazri.app;

import android.content.Context;
import android.content.SharedPreferences;

import java.security.MessageDigest;

/** Chhoti setting jo app ke andar save hoti hain (zaban, school ka naam, PIN waghera). */
final class Prefs {

    private Prefs() {
    }

    private static SharedPreferences sp(Context c) {
        return c.getApplicationContext().getSharedPreferences("sh_prefs", Context.MODE_PRIVATE);
    }

    static int lang(Context c) {
        return sp(c).getInt("lang", L.RU);
    }

    static void setLang(Context c, int lang) {
        sp(c).edit().putInt("lang", lang).apply();
        Session.langStamp++;
    }

    static String school(Context c) {
        return sp(c).getString("school", "");
    }

    static void setSchool(Context c, String name) {
        sp(c).edit().putString("school", name == null ? "" : name).apply();
    }

    static String teacher(Context c) {
        return sp(c).getString("teacher", "");
    }

    static void setTeacher(Context c, String name) {
        sp(c).edit().putString("teacher", name == null ? "" : name).apply();
    }

    /** Roz ke kitne periods hote hain (1 se 12) */
    static int periods(Context c) {
        int n = sp(c).getInt("periods", 8);
        return Math.max(1, Math.min(12, n));
    }

    static void setPeriods(Context c, int n) {
        sp(c).edit().putInt("periods", Math.max(1, Math.min(12, n))).apply();
    }

    static boolean crashFlag(Context c) {
        return sp(c).getBoolean("crash_flag", false);
    }

    static void setCrashFlag(Context c, boolean v) {
        sp(c).edit().putBoolean("crash_flag", v).apply();
    }

    static long lastBackup(Context c) {
        return sp(c).getLong("last_backup", 0L);
    }

    static void setLastBackup(Context c, long time) {
        sp(c).edit().putLong("last_backup", time).apply();
    }

    static String pinHash(Context c) {
        return sp(c).getString("pin_hash", "");
    }

    static boolean pinEnabled(Context c) {
        return !Util.isEmpty(pinHash(c));
    }

    static void setPin(Context c, String pin) {
        String h = (pin == null || pin.isEmpty()) ? "" : hash(pin);
        sp(c).edit().putString("pin_hash", h).apply();
    }

    static boolean checkPin(Context c, String pin) {
        return hash(pin).equals(pinHash(c));
    }

    private static String hash(String pin) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] d = md.digest(("sh-pin:" + pin).getBytes("UTF-8"));
            StringBuilder sb = new StringBuilder();
            for (byte b : d) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            return "pin-" + pin;
        }
    }
}
