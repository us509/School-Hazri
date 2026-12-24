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
        w.name("format").value(3);
        w.name("exported_at").value(System.currentTimeMillis());
        w.name("school_name").value(Prefs.school(ctx));
        w.name("default_teacher").value(Prefs.teacher(ctx));
        w.name("logo_b64").value(Util.logoBase64(ctx));
        w.name("periods_per_day").value(Prefs.periods(ctx));

        w.name("classes");
        w.beginArray();
        Cursor c = d.rawQuery("SELECT id, name, mode, monthly_fee FROM classes ORDER BY id", null);
        try {
            while (c.moveToNext()) {
                w.beginObject();
                w.name("id").value(c.getLong(0));
                w.name("name").value(s(c, 1));
                w.name("mode").value(c.getInt(2));
                w.name("monthly_fee").value(c.getLong(3));
                w.endObject();
            }
        } finally {
            c.close();
        }
        w.endArray();

        w.name("students");
        w.beginArray();
        c = d.rawQuery("SELECT id, class_id, name, father_name, roll_no, admission_no, "
                + "parent_phone, address, fee_override FROM students ORDER BY id", null);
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
                w.name("fee_override").value(c.isNull(8) ? -1L : c.getLong(8));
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

        w.name("teachers");
        w.beginArray();
        c = d.rawQuery("SELECT id, name, phone, subject FROM teachers ORDER BY id", null);
        try {
            while (c.moveToNext()) {
                w.beginObject();
                w.name("id").value(c.getLong(0));
                w.name("name").value(s(c, 1));
                w.name("phone").value(s(c, 2));
                w.name("subject").value(s(c, 3));
                w.endObject();
            }
        } finally {
            c.close();
        }
        w.endArray();

        w.name("timetable");
        w.beginArray();
        c = d.rawQuery("SELECT class_id, day, period, subject, teacher_id FROM timetable ORDER BY id", null);
        try {
            while (c.moveToNext()) {
                w.beginObject();
                w.name("class_id").value(c.getLong(0));
                w.name("day").value(c.getInt(1));
                w.name("period").value(c.getInt(2));
                w.name("subject").value(s(c, 3));
                w.name("teacher_id").value(c.isNull(4) ? -1L : c.getLong(4));
                w.endObject();
            }
        } finally {
            c.close();
        }
        w.endArray();

        w.name("teacher_att");
        w.beginArray();
        c = d.rawQuery("SELECT teacher_id, date, status, marked_at FROM teacher_att ORDER BY id", null);
        try {
            while (c.moveToNext()) {
                w.beginObject();
                w.name("teacher_id").value(c.getLong(0));
                w.name("date").value(s(c, 1));
                w.name("status").value(c.getInt(2));
                w.name("marked_at").value(c.getLong(3));
                w.endObject();
            }
        } finally {
            c.close();
        }
        w.endArray();

        w.name("period_log");
        w.beginArray();
        c = d.rawQuery("SELECT class_id, date, period, subject, actual_teacher_id, actual_name, "
                + "sched_teacher_id, sched_name, substitute FROM period_log ORDER BY id", null);
        try {
            while (c.moveToNext()) {
                w.beginObject();
                w.name("class_id").value(c.getLong(0));
                w.name("date").value(s(c, 1));
                w.name("period").value(c.getInt(2));
                w.name("subject").value(s(c, 3));
                w.name("actual_teacher_id").value(c.isNull(4) ? -1L : c.getLong(4));
                w.name("actual_name").value(s(c, 5));
                w.name("sched_teacher_id").value(c.isNull(6) ? -1L : c.getLong(6));
                w.name("sched_name").value(s(c, 7));
                w.name("substitute").value(c.getInt(8));
                w.endObject();
            }
        } finally {
            c.close();
        }
        w.endArray();

        w.name("fee_charges");
        w.beginArray();
        c = d.rawQuery("SELECT student_id, month, title, amount, date FROM fee_charges ORDER BY id", null);
        try {
            while (c.moveToNext()) {
                w.beginObject();
                w.name("student_id").value(c.getLong(0));
                w.name("month").value(s(c, 1));
                w.name("title").value(s(c, 2));
                w.name("amount").value(c.getLong(3));
                w.name("date").value(s(c, 4));
                w.endObject();
            }
        } finally {
            c.close();
        }
        w.endArray();

        w.name("fee_payments");
        w.beginArray();
        c = d.rawQuery("SELECT id, student_id, date, amount, note, received_by "
                + "FROM fee_payments ORDER BY id", null);
        try {
            while (c.moveToNext()) {
                w.beginObject();
                w.name("id").value(c.getLong(0));
                w.name("student_id").value(c.getLong(1));
                w.name("date").value(s(c, 2));
                w.name("amount").value(c.getLong(3));
                w.name("note").value(s(c, 4));
                w.name("received_by").value(s(c, 5));
                w.endObject();
            }
        } finally {
            c.close();
        }
        w.endArray();

        w.name("notices");
        w.beginArray();
        c = d.rawQuery("SELECT kind, title, body, date, class_id FROM notices ORDER BY id", null);
        try {
            while (c.moveToNext()) {
                w.beginObject();
                w.name("kind").value(c.getInt(0));
                w.name("title").value(s(c, 1));
                w.name("body").value(s(c, 2));
                w.name("date").value(s(c, 3));
                w.name("class_id").value(c.isNull(4) ? -1L : c.getLong(4));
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

        int[] counts = new int[4];
        boolean appOk = false;
        String schoolName = "";
        String teacher = "";
        String logo = "";
        int periodsPerDay = 0;

        d.beginTransaction();
        try {
            if (!merge) {
                d.delete("notices", null, null);
                d.delete("fee_payments", null, null);
                d.delete("fee_charges", null, null);
                d.delete("period_log", null, null);
                d.delete("timetable", null, null);
                d.delete("teacher_att", null, null);
                d.delete("teachers", null, null);
                d.delete("attendance", null, null);
                d.delete("students", null, null);
                d.delete("classes", null, null);
            }

            Map<Long, Long> classMap = new HashMap<>();
            Map<Long, Long> studentMap = new HashMap<>();
            Map<Long, Long> teacherMap = new HashMap<>();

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
                } else if (name.equals("periods_per_day")) {
                    try {
                        periodsPerDay = Integer.parseInt(readString(r));
                    } catch (NumberFormatException e) {
                        periodsPerDay = 0;
                    }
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
                } else if (name.equals("teachers")) {
                    if (!appOk) {
                        throw new IOException(BAD_FILE);
                    }
                    r.beginArray();
                    while (r.hasNext()) {
                        restoreTeacher(d, readObject(r), merge, teacherMap, counts);
                    }
                    r.endArray();
                } else if (name.equals("timetable")) {
                    if (!appOk) {
                        throw new IOException(BAD_FILE);
                    }
                    r.beginArray();
                    while (r.hasNext()) {
                        restoreCell(d, readObject(r), classMap, teacherMap);
                    }
                    r.endArray();
                } else if (name.equals("teacher_att")) {
                    if (!appOk) {
                        throw new IOException(BAD_FILE);
                    }
                    r.beginArray();
                    while (r.hasNext()) {
                        restoreTeacherAtt(d, readObject(r), teacherMap);
                    }
                    r.endArray();
                } else if (name.equals("period_log")) {
                    if (!appOk) {
                        throw new IOException(BAD_FILE);
                    }
                    r.beginArray();
                    while (r.hasNext()) {
                        restorePeriodLog(d, readObject(r), classMap, teacherMap);
                    }
                    r.endArray();
                } else if (name.equals("fee_charges")) {
                    if (!appOk) {
                        throw new IOException(BAD_FILE);
                    }
                    r.beginArray();
                    while (r.hasNext()) {
                        restoreCharge(d, readObject(r), studentMap);
                    }
                    r.endArray();
                } else if (name.equals("fee_payments")) {
                    if (!appOk) {
                        throw new IOException(BAD_FILE);
                    }
                    r.beginArray();
                    while (r.hasNext()) {
                        restorePayment(d, readObject(r), merge, studentMap);
                    }
                    r.endArray();
                } else if (name.equals("notices")) {
                    if (!appOk) {
                        throw new IOException(BAD_FILE);
                    }
                    r.beginArray();
                    while (r.hasNext()) {
                        restoreNotice(d, readObject(r), classMap);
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
        if (!merge && periodsPerDay >= 1) {
            Prefs.setPeriods(ctx, periodsPerDay);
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
            cv.put("monthly_fee", lng(m, "monthly_fee", 0));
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
            long fo = lng(m, "fee_override", -1);
            if (fo >= 0) {
                cv.put("fee_override", fo);
            }
            newId = d.insert("students", null, cv);
            counts[1]++;
        }
        studentMap.put(oldId, newId);
    }

    private static boolean exists(SQLiteDatabase d, String sql, String... args) {
        Cursor c = d.rawQuery(sql, args);
        try {
            return c.moveToFirst();
        } finally {
            c.close();
        }
    }

    private static void restoreCharge(SQLiteDatabase d, Map<String, String> m, Map<Long, Long> studentMap) {
        Long studentId = studentMap.get(lng(m, "student_id", -1));
        if (studentId == null || studentId < 0) {
            return;
        }
        String month = str(m, "month");
        String title = str(m, "title");
        long amount = lng(m, "amount", 0);
        String date = str(m, "date");
        if (month.isEmpty() && exists(d, "SELECT id FROM fee_charges WHERE student_id = ? AND month = '' "
                + "AND title = ? AND amount = ? AND date = ?",
                String.valueOf(studentId), title, String.valueOf(amount), date)) {
            return; // pehle se maujood
        }
        ContentValues cv = new ContentValues();
        cv.put("student_id", studentId);
        cv.put("month", month);
        cv.put("title", title);
        cv.put("amount", amount);
        cv.put("date", date);
        d.insertWithOnConflict("fee_charges", null, cv, SQLiteDatabase.CONFLICT_IGNORE);
    }

    private static void restorePayment(SQLiteDatabase d, Map<String, String> m, boolean merge,
                                       Map<Long, Long> studentMap) {
        Long studentId = studentMap.get(lng(m, "student_id", -1));
        if (studentId == null || studentId < 0) {
            return;
        }
        String date = str(m, "date");
        long amount = lng(m, "amount", 0);
        String note = str(m, "note");
        if (merge && exists(d, "SELECT id FROM fee_payments WHERE student_id = ? AND date = ? "
                + "AND amount = ? AND IFNULL(note,'') = ?",
                String.valueOf(studentId), date, String.valueOf(amount), note)) {
            return;
        }
        ContentValues cv = new ContentValues();
        long oldId = lng(m, "id", -1);
        if (!merge && oldId >= 0) {
            cv.put("id", oldId); // raseed number wahi rahe
        }
        cv.put("student_id", studentId);
        cv.put("date", date);
        cv.put("amount", amount);
        cv.put("note", note);
        cv.put("received_by", str(m, "received_by"));
        d.insert("fee_payments", null, cv);
    }

    private static void restoreNotice(SQLiteDatabase d, Map<String, String> m, Map<Long, Long> classMap) {
        long oldClass = lng(m, "class_id", -1);
        Long classId = null;
        if (oldClass >= 0) {
            classId = classMap.get(oldClass);
            if (classId == null) {
                return;
            }
        }
        String title = str(m, "title");
        String date = str(m, "date");
        String body = str(m, "body");
        if (exists(d, "SELECT id FROM notices WHERE title = ? AND date = ? AND IFNULL(body,'') = ? "
                + "AND IFNULL(class_id,-1) = ?", title, date, body,
                String.valueOf(classId == null ? -1L : classId))) {
            return;
        }
        ContentValues cv = new ContentValues();
        cv.put("kind", lng(m, "kind", 0));
        cv.put("title", title);
        cv.put("body", body);
        cv.put("date", date);
        if (classId != null) {
            cv.put("class_id", classId);
        }
        d.insert("notices", null, cv);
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

    private static void restoreTeacher(SQLiteDatabase d, Map<String, String> m, boolean merge,
                                       Map<Long, Long> teacherMap, int[] counts) {
        long oldId = lng(m, "id", -1);
        String name = str(m, "name");
        long newId = -1;

        if (merge) {
            Cursor c = d.rawQuery("SELECT id FROM teachers WHERE name = ? COLLATE NOCASE",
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
            cv.put("phone", str(m, "phone"));
            cv.put("subject", str(m, "subject"));
            newId = d.insert("teachers", null, cv);
            counts[3]++;
        }
        teacherMap.put(oldId, newId);
    }

    private static void restoreCell(SQLiteDatabase d, Map<String, String> m,
                                    Map<Long, Long> classMap, Map<Long, Long> teacherMap) {
        Long classId = classMap.get(lng(m, "class_id", -1));
        if (classId == null || classId < 0) {
            return;
        }
        Long teacherId = teacherMap.get(lng(m, "teacher_id", -1));
        ContentValues cv = new ContentValues();
        cv.put("class_id", classId);
        cv.put("day", lng(m, "day", 0));
        cv.put("period", lng(m, "period", 0));
        cv.put("subject", str(m, "subject"));
        if (teacherId != null && teacherId >= 0) {
            cv.put("teacher_id", teacherId);
        } else {
            cv.putNull("teacher_id");
        }
        d.insertWithOnConflict("timetable", null, cv, SQLiteDatabase.CONFLICT_REPLACE);
    }

    private static void restoreTeacherAtt(SQLiteDatabase d, Map<String, String> m,
                                          Map<Long, Long> teacherMap) {
        Long teacherId = teacherMap.get(lng(m, "teacher_id", -1));
        if (teacherId == null || teacherId < 0) {
            return;
        }
        ContentValues cv = new ContentValues();
        cv.put("teacher_id", teacherId);
        cv.put("date", str(m, "date"));
        cv.put("status", lng(m, "status", 0));
        cv.put("marked_at", lng(m, "marked_at", 0));
        d.insertWithOnConflict("teacher_att", null, cv, SQLiteDatabase.CONFLICT_REPLACE);
    }

    private static void restorePeriodLog(SQLiteDatabase d, Map<String, String> m,
                                         Map<Long, Long> classMap, Map<Long, Long> teacherMap) {
        Long classId = classMap.get(lng(m, "class_id", -1));
        if (classId == null || classId < 0) {
            return;
        }
        Long actual = teacherMap.get(lng(m, "actual_teacher_id", -1));
        Long sched = teacherMap.get(lng(m, "sched_teacher_id", -1));
        ContentValues cv = new ContentValues();
        cv.put("class_id", classId);
        cv.put("date", str(m, "date"));
        cv.put("period", lng(m, "period", 0));
        cv.put("subject", str(m, "subject"));
        if (actual != null && actual >= 0) {
            cv.put("actual_teacher_id", actual);
        } else {
            cv.putNull("actual_teacher_id");
        }
        cv.put("actual_name", str(m, "actual_name"));
        if (sched != null && sched >= 0) {
            cv.put("sched_teacher_id", sched);
        } else {
            cv.putNull("sched_teacher_id");
        }
        cv.put("sched_name", str(m, "sched_name"));
        cv.put("substitute", lng(m, "substitute", 0));
        d.insertWithOnConflict("period_log", null, cv, SQLiteDatabase.CONFLICT_REPLACE);
    }
}
