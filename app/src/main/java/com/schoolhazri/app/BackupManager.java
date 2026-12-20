package com.schoolhazri.app;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.util.JsonReader;
import android.util.JsonToken;
import android.util.JsonWriter;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.util.HashMap;
import java.util.Map;

/**
 * Poore data ki ek file (JSON) banata hai aur usay wapas leta hai.
 * PIN backup mein shamil nahi hota (hifazat ke liye).
 */
public final class BackupManager {

    /** Ye file School Hazri ki nahi hai */
    public static final String BAD_FILE = "BAD_FILE";

    private BackupManager() {
    }

    private static String s(Cursor c, int i) {
        String v = c.getString(i);
        return v == null ? "" : v;
    }

    // ---------- Backup banana ----------

    public static void export(Context ctx, OutputStream out) throws IOException {
        SQLiteDatabase d = DatabaseHelper.get(ctx).getReadableDatabase();
        JsonWriter w = new JsonWriter(new BufferedWriter(new OutputStreamWriter(out, "UTF-8")));

        w.beginObject();
        w.name("app").value("school_hazri");
        w.name("format").value(1);
        w.name("exported_at").value(System.currentTimeMillis());
        w.name("school_name").value(Prefs.school(ctx));
        w.name("default_teacher").value(Prefs.teacher(ctx));
        w.name("logo_b64").value(Util.logoBase64(ctx));

        w.name("classes");
        w.beginArray();
        Cursor c = d.rawQuery("SELECT id, name, mode FROM classes ORDER BY id", null);
        try {
            while (c.moveToNext()) {
                w.beginObject();
                w.name("id").value(c.getLong(0));
                w.name("name").value(s(c, 1));
                w.name("mode").value(c.getInt(2));
                w.endObject();
            }
        } finally {
            c.close();
        }
        w.endArray();

        w.name("students");
        w.beginArray();
        c = d.rawQuery("SELECT id, class_id, name, father_name, roll_no, admission_no, "
                + "parent_phone, address FROM students ORDER BY id", null);
        try {
            while (c.moveToNext()) {
                w.beginObject();
                w.name("id").value(c.getLong(0));
                w.name("class_id").value(c.getLong(1));
                w.name("name").value(s(c, 2));
                w.name("father_name").value(s(c, 3));
                w.name("roll_no").value(s(c, 4));
                w.name("admission_no").value(s(c, 5));
                w.name("parent_phone").value(s(c, 6));
                w.name("address").value(s(c, 7));
                w.endObject();
            }
        } finally {
            c.close();
        }
        w.endArray();

        w.name("attendance");
        w.beginArray();
        c = d.rawQuery("SELECT student_id, date, period, status, marked_by, marked_at "
                + "FROM attendance ORDER BY id", null);
        try {
            while (c.moveToNext()) {
                w.beginObject();
                w.name("student_id").value(c.getLong(0));
                w.name("date").value(s(c, 1));
                w.name("period").value(c.getInt(2));
                w.name("status").value(c.getInt(3));
                w.name("marked_by").value(s(c, 4));
                w.name("marked_at").value(c.getLong(5));
                w.endObject();
            }
        } finally {
            c.close();
        }
        w.endArray();

        w.endObject();
        w.flush();
        w.close();
    }

    // ---------- Backup wapas lena ----------

    /**
     * @param merge true = maujooda data ke saath jodo, false = maujooda data mita kar backup wala lo
     * @return {classes, students, attendance records} ki tadaad
     */
    public static int[] restore(Context ctx, InputStream in, boolean merge) throws IOException {
        JsonReader r = new JsonReader(new BufferedReader(new InputStreamReader(in, "UTF-8")));
        SQLiteDatabase d = DatabaseHelper.get(ctx).getWritableDatabase();

        int[] counts = new int[3];
        boolean appOk = false;
        String schoolName = "";
        String teacher = "";
        String logo = "";

        d.beginTransaction();
        try {
            if (!merge) {
                d.delete("attendance", null, null);
                d.delete("students", null, null);
                d.delete("classes", null, null);
            }

            Map<Long, Long> classMap = new HashMap<>();
            Map<Long, Long> studentMap = new HashMap<>();

            r.beginObject();
            while (r.hasNext()) {
                String name = r.nextName();
                if (name.equals("app")) {
                    appOk = "school_hazri".equals(readString(r));
                } else if (name.equals("school_name")) {
                    schoolName = readString(r);
                } else if (name.equals("default_teacher")) {
                    teacher = readString(r);
                } else if (name.equals("logo_b64")) {
                    logo = readString(r);
                } else if (name.equals("classes")) {
                    if (!appOk) {
                        throw new IOException(BAD_FILE);
                    }
                    r.beginArray();
                    while (r.hasNext()) {
                        restoreClass(d, readObject(r), merge, classMap, counts);
                    }
                    r.endArray();
                } else if (name.equals("students")) {
                    if (!appOk) {
                        throw new IOException(BAD_FILE);
                    }
                    r.beginArray();
                    while (r.hasNext()) {
                        restoreStudent(d, readObject(r), merge, classMap, studentMap, counts);
                    }
                    r.endArray();
                } else if (name.equals("attendance")) {
                    if (!appOk) {
                        throw new IOException(BAD_FILE);
                    }
                    r.beginArray();
                    while (r.hasNext()) {
                        restoreAttendance(d, readObject(r), studentMap, counts);
                    }
                    r.endArray();
                } else {
                    r.skipValue();
                }
            }
            r.endObject();

            if (!appOk) {
                throw new IOException(BAD_FILE);
            }
            d.setTransactionSuccessful();
        } catch (IllegalStateException | NumberFormatException e) {
            // Galat qisam ki file (JSON hai lekin hamari nahi)
            throw new IOException(BAD_FILE);
        } finally {
            d.endTransaction();
            try {
                r.close();
            } catch (IOException ignored) {
            }
        }

        // Setting wapas lagao (PIN aur zaban nahi chhedte)
        if (!merge || Util.isEmpty(Prefs.school(ctx))) {
            if (!Util.isEmpty(schoolName)) {
                Prefs.setSchool(ctx, schoolName);
            }
        }
        if (!merge || Util.isEmpty(Prefs.teacher(ctx))) {
            if (!Util.isEmpty(teacher)) {
                Prefs.setTeacher(ctx, teacher);
            }
        }
        if (!merge || !Util.logoFile(ctx).exists()) {
            Util.saveLogoFromBase64(ctx, logo);
        }
        return counts;
    }

    private static String readString(JsonReader r) throws IOException {
        if (r.peek() == JsonToken.NULL) {
            r.nextNull();
            return "";
        }
        return r.nextString();
    }

    /** Ek object ke saare (naam, qeemat) text ki surat mein padh leta hai. */
    private static Map<String, String> readObject(JsonReader r) throws IOException {
        Map<String, String> m = new HashMap<>();
        r.beginObject();
        while (r.hasNext()) {
            String k = r.nextName();
            JsonToken t = r.peek();
            if (t == JsonToken.NULL) {
                r.nextNull();
                m.put(k, "");
            } else if (t == JsonToken.STRING || t == JsonToken.NUMBER) {
                m.put(k, r.nextString());
            } else if (t == JsonToken.BOOLEAN) {
                m.put(k, String.valueOf(r.nextBoolean()));
            } else {
                r.skipValue();
            }
        }
        r.endObject();
        return m;
    }

    private static String str(Map<String, String> m, String key) {
        String v = m.get(key);
        return v == null ? "" : v;
    }

    private static long lng(Map<String, String> m, String key, long def) {
        String v = m.get(key);
        if (v == null || v.isEmpty()) {
            return def;
        }
        return Long.parseLong(v);
    }

    private static void restoreClass(SQLiteDatabase d, Map<String, String> m, boolean merge,
                                     Map<Long, Long> classMap, int[] counts) {
        long oldId = lng(m, "id", -1);
        String name = str(m, "name");
        long newId = -1;

        if (merge) {
            Cursor c = d.rawQuery("SELECT id FROM classes WHERE name = ? COLLATE NOCASE",
                    new String[]{name});
            try {
                if (c.moveToFirst()) {
                    newId = c.getLong(0);
                }
            } finally {
                c.close();
            }
        }
        if (newId < 0) {
            ContentValues cv = new ContentValues();
            if (!merge && oldId >= 0) {
                cv.put("id", oldId);
            }
            cv.put("name", name);
            cv.put("mode", lng(m, "mode", 0));
            newId = d.insert("classes", null, cv);
            counts[0]++;
        }
        classMap.put(oldId, newId);
    }

    private static void restoreStudent(SQLiteDatabase d, Map<String, String> m, boolean merge,
                                       Map<Long, Long> classMap, Map<Long, Long> studentMap,
                                       int[] counts) {
        long oldId = lng(m, "id", -1);
        Long classId = classMap.get(lng(m, "class_id", -1));
        if (classId == null || classId < 0) {
            return; // class nahi mili, student chhod do
        }
        String name = str(m, "name");
        String roll = str(m, "roll_no");
        long newId = -1;

        if (merge) {
            Cursor c = d.rawQuery("SELECT id FROM students WHERE class_id = ? "
                            + "AND name = ? COLLATE NOCASE AND roll_no = ?",
                    new String[]{String.valueOf(classId), name, roll});
            try {
                if (c.moveToFirst()) {
                    newId = c.getLong(0);
                }
            } finally {
                c.close();
            }
        }
        if (newId < 0) {
            ContentValues cv = new ContentValues();
            if (!merge && oldId >= 0) {
                cv.put("id", oldId);
            }
            cv.put("class_id", classId);
            cv.put("name", name);
            cv.put("father_name", str(m, "father_name"));
            cv.put("roll_no", roll);
            cv.put("admission_no", str(m, "admission_no"));
            cv.put("parent_phone", str(m, "parent_phone"));
            cv.put("address", str(m, "address"));
            newId = d.insert("students", null, cv);
            counts[1]++;
        }
        studentMap.put(oldId, newId);
    }

    private static void restoreAttendance(SQLiteDatabase d, Map<String, String> m,
                                          Map<Long, Long> studentMap, int[] counts) {
        Long studentId = studentMap.get(lng(m, "student_id", -1));
        if (studentId == null || studentId < 0) {
            return;
        }
        ContentValues cv = new ContentValues();
        cv.put("student_id", studentId);
        cv.put("date", str(m, "date"));
        cv.put("period", lng(m, "period", 0));
        cv.put("status", lng(m, "status", 0));
        cv.put("marked_by", str(m, "marked_by"));
        cv.put("marked_at", lng(m, "marked_at", 0));
        d.insertWithOnConflict("attendance", null, cv, SQLiteDatabase.CONFLICT_REPLACE);
        counts[2]++;
    }
}
