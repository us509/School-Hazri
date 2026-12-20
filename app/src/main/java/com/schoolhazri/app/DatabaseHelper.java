package com.schoolhazri.app;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * App ka poora data yahan (phone ke andar, app ke apne database mein) save hota hai.
 * Hazri ki table mein "period" ka column pehle se maujood hai (0 = roz ki hazri),
 * taake hissa 2 (period-wise hazri) mein database badalna na pade.
 */
public class DatabaseHelper extends SQLiteOpenHelper {

    public static final int ABSENT = 0;
    public static final int PRESENT = 1;
    public static final int LEAVE = 2;

    private static final String DB_NAME = "school_hazri_v2.db";
    private static final int DB_VERSION = 1;

    private static DatabaseHelper instance;

    public static synchronized DatabaseHelper get(Context c) {
        if (instance == null) {
            instance = new DatabaseHelper(c.getApplicationContext());
        }
        return instance;
    }

    private DatabaseHelper(Context c) {
        super(c, DB_NAME, null, DB_VERSION);
    }

    // ---------- Models ----------

    public static class SchoolClass {
        public long id;
        public String name = "";
        public int mode;
        public int studentCount;
    }

    public static class Student {
        public long id;
        public long classId;
        public String className = "";
        public String name = "";
        public String father = "";
        public String roll = "";
        public String admission = "";
        public String phone = "";
        public String address = "";
    }

    public static class Att {
        public long studentId;
        public int status;
        public String markedBy = "";
        public long markedAt;
    }

    public static class Rec {
        public String date = "";
        public int status;
        public String markedBy = "";
    }

    public static class Counts {
        public int present;
        public int absent;
        public int leave;

        public int total() {
            return present + absent + leave;
        }

        public int percent() {
            int t = total();
            return t == 0 ? 0 : Math.round(present * 100f / t);
        }
    }

    public static class ClassDay {
        public long id;
        public String name = "";
        public int total;
        public int present;
        public int absent;
        public int leave;

        public int pending() {
            return Math.max(0, total - present - absent - leave);
        }
    }

    public static class MonthRow {
        public String name = "";
        public String roll = "";
        public Counts counts = new Counts();
    }

    // ---------- Database banana ----------

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE classes ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "name TEXT NOT NULL, "
                + "mode INTEGER NOT NULL DEFAULT 0)");

        db.execSQL("CREATE TABLE students ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "class_id INTEGER NOT NULL REFERENCES classes(id) ON DELETE CASCADE, "
                + "name TEXT NOT NULL, "
                + "father_name TEXT, "
                + "roll_no TEXT, "
                + "admission_no TEXT, "
                + "parent_phone TEXT, "
                + "address TEXT)");

        db.execSQL("CREATE TABLE attendance ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "student_id INTEGER NOT NULL REFERENCES students(id) ON DELETE CASCADE, "
                + "date TEXT NOT NULL, "
                + "period INTEGER NOT NULL DEFAULT 0, "
                + "status INTEGER NOT NULL, "
                + "marked_by TEXT, "
                + "marked_at INTEGER, "
                + "UNIQUE(student_id, date, period))");

        db.execSQL("CREATE INDEX idx_att_date ON attendance(date)");
        db.execSQL("CREATE INDEX idx_students_class ON students(class_id)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Hissa 2 mein yahan nayi tables jodi jayengi
    }

    private static String s(Cursor c, int i) {
        String v = c.getString(i);
        return v == null ? "" : v;
    }

    // ---------- Classes ----------

    private static int leadingNumber(String s) {
        int i = 0;
        while (i < s.length() && Character.isDigit(s.charAt(i))) {
            i++;
        }
        if (i == 0) {
            return -1;
        }
        try {
            return Integer.parseInt(s.substring(0, Math.min(i, 6)));
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    public List<SchoolClass> getClasses() {
        List<SchoolClass> list = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT c.id, c.name, c.mode, "
                        + "(SELECT COUNT(*) FROM students s WHERE s.class_id = c.id) "
                        + "FROM classes c", null);
        try {
            while (c.moveToNext()) {
                SchoolClass sc = new SchoolClass();
                sc.id = c.getLong(0);
                sc.name = s(c, 1);
                sc.mode = c.getInt(2);
                sc.studentCount = c.getInt(3);
                list.add(sc);
            }
        } finally {
            c.close();
        }
        // Pehle bina number wali (Nursery, KG), phir 1, 2, 3 ... 10, 11 ...
        Collections.sort(list, (a, b) -> {
            int na = leadingNumber(a.name);
            int nb = leadingNumber(b.name);
            if (na < 0 && nb >= 0) {
                return -1;
            }
            if (na >= 0 && nb < 0) {
                return 1;
            }
            if (na != nb) {
                return na - nb;
            }
            return a.name.compareToIgnoreCase(b.name);
        });
        return list;
    }

    public SchoolClass getSchoolClass(long id) {
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT c.id, c.name, c.mode, "
                        + "(SELECT COUNT(*) FROM students s WHERE s.class_id = c.id) "
                        + "FROM classes c WHERE c.id = ?", new String[]{String.valueOf(id)});
        try {
            if (c.moveToFirst()) {
                SchoolClass sc = new SchoolClass();
                sc.id = c.getLong(0);
                sc.name = s(c, 1);
                sc.mode = c.getInt(2);
                sc.studentCount = c.getInt(3);
                return sc;
            }
        } finally {
            c.close();
        }
        return null;
    }

    public boolean classExists(String name, long excludeId) {
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT COUNT(*) FROM classes WHERE name = ? COLLATE NOCASE AND id <> ?",
                new String[]{name.trim(), String.valueOf(excludeId)});
        try {
            return c.moveToFirst() && c.getInt(0) > 0;
        } finally {
            c.close();
        }
    }

    public long addClass(String name) {
        ContentValues cv = new ContentValues();
        cv.put("name", name.trim());
        cv.put("mode", 0);
        return getWritableDatabase().insert("classes", null, cv);
    }

    public void renameClass(long id, String name) {
        ContentValues cv = new ContentValues();
        cv.put("name", name.trim());
        getWritableDatabase().update("classes", cv, "id = ?", new String[]{String.valueOf(id)});
    }

    public void deleteClass(long id) {
        getWritableDatabase().delete("classes", "id = ?", new String[]{String.valueOf(id)});
    }

    // ---------- Students ----------

    private static final String ROLL_ORDER =
            "CASE WHEN s.roll_no IS NULL OR s.roll_no = '' THEN 1 ELSE 0 END, "
                    + "CAST(s.roll_no AS INTEGER), s.name COLLATE NOCASE";

    private static Student readStudent(Cursor c) {
        Student st = new Student();
        st.id = c.getLong(0);
        st.classId = c.getLong(1);
        st.className = s(c, 2);
        st.name = s(c, 3);
        st.father = s(c, 4);
        st.roll = s(c, 5);
        st.admission = s(c, 6);
        st.phone = s(c, 7);
        st.address = s(c, 8);
        return st;
    }

    private static final String STUDENT_COLS =
            "SELECT s.id, s.class_id, c.name, s.name, s.father_name, s.roll_no, "
                    + "s.admission_no, s.parent_phone, s.address "
                    + "FROM students s JOIN classes c ON c.id = s.class_id ";

    public List<Student> getStudents(long classId) {
        List<Student> list = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery(
                STUDENT_COLS + "WHERE s.class_id = ? ORDER BY " + ROLL_ORDER,
                new String[]{String.valueOf(classId)});
        try {
            while (c.moveToNext()) {
                list.add(readStudent(c));
            }
        } finally {
            c.close();
        }
        return list;
    }

    public Student getStudent(long id) {
        Cursor c = getReadableDatabase().rawQuery(
                STUDENT_COLS + "WHERE s.id = ?", new String[]{String.valueOf(id)});
        try {
            if (c.moveToFirst()) {
                return readStudent(c);
            }
        } finally {
            c.close();
        }
        return null;
    }

    /** classId <= 0 ho to poore school mein dhoondta hai. */
    public List<Student> searchStudents(String query, long classId) {
        String like = "%" + (query == null ? "" : query.trim()) + "%";
        List<String> args = new ArrayList<>();
        args.add(like);
        args.add(like);
        args.add(like);
        args.add(like);
        String sql = STUDENT_COLS
                + "WHERE (s.name LIKE ? OR s.father_name LIKE ? OR s.roll_no LIKE ? OR s.admission_no LIKE ?)";
        if (classId > 0) {
            sql += " AND s.class_id = ?";
            args.add(String.valueOf(classId));
        }
        sql += " ORDER BY c.name COLLATE NOCASE, " + ROLL_ORDER + " LIMIT 300";

        List<Student> list = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery(sql, args.toArray(new String[0]));
        try {
            while (c.moveToNext()) {
                list.add(readStudent(c));
            }
        } finally {
            c.close();
        }
        return list;
    }

    public int nextRoll(long classId) {
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT MAX(CAST(roll_no AS INTEGER)) FROM students WHERE class_id = ?",
                new String[]{String.valueOf(classId)});
        try {
            if (c.moveToFirst()) {
                return c.getInt(0) + 1;
            }
        } finally {
            c.close();
        }
        return 1;
    }

    private static ContentValues studentValues(Student st) {
        ContentValues cv = new ContentValues();
        cv.put("class_id", st.classId);
        cv.put("name", st.name.trim());
        cv.put("father_name", st.father.trim());
        cv.put("roll_no", st.roll.trim());
        cv.put("admission_no", st.admission.trim());
        cv.put("parent_phone", st.phone.trim());
        cv.put("address", st.address.trim());
        return cv;
    }

    public long addStudent(Student st) {
        return getWritableDatabase().insert("students", null, studentValues(st));
    }

    public void updateStudent(Student st) {
        getWritableDatabase().update("students", studentValues(st), "id = ?",
                new String[]{String.valueOf(st.id)});
    }

    public void deleteStudent(long id) {
        getWritableDatabase().delete("students", "id = ?", new String[]{String.valueOf(id)});
    }

    public int countStudents() {
        return count("SELECT COUNT(*) FROM students");
    }

    public int countClasses() {
        return count("SELECT COUNT(*) FROM classes");
    }

    private int count(String sql) {
        Cursor c = getReadableDatabase().rawQuery(sql, null);
        try {
            return c.moveToFirst() ? c.getInt(0) : 0;
        } finally {
            c.close();
        }
    }

    // ---------- Hazri ----------

    public void setStatus(long studentId, String date, int status, String markedBy) {
        ContentValues cv = new ContentValues();
        cv.put("student_id", studentId);
        cv.put("date", date);
        cv.put("period", 0);
        cv.put("status", status);
        cv.put("marked_by", markedBy);
        cv.put("marked_at", System.currentTimeMillis());
        getWritableDatabase().insertWithOnConflict("attendance", null, cv,
                SQLiteDatabase.CONFLICT_REPLACE);
    }

    /** Is class ki is tareekh ki hazri: studentId -> Att */
    public Map<Long, Att> getAttendanceMap(long classId, String date) {
        Map<Long, Att> map = new HashMap<>();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT a.student_id, a.status, a.marked_by, a.marked_at "
                        + "FROM attendance a JOIN students s ON s.id = a.student_id "
                        + "WHERE s.class_id = ? AND a.date = ? AND a.period = 0",
                new String[]{String.valueOf(classId), date});
        try {
            while (c.moveToNext()) {
                Att at = new Att();
                at.studentId = c.getLong(0);
                at.status = c.getInt(1);
                at.markedBy = s(c, 2);
                at.markedAt = c.getLong(3);
                map.put(at.studentId, at);
            }
        } finally {
            c.close();
        }
        return map;
    }

    /** Har class ka us tareekh ka hisab (kitne present, absent, leave) */
    public List<ClassDay> getClassDays(String date) {
        List<ClassDay> list = new ArrayList<>();
        String sub = "(SELECT COUNT(*) FROM attendance a JOIN students s ON s.id = a.student_id "
                + "WHERE s.class_id = c.id AND a.date = ? AND a.period = 0 AND a.status = ";
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT c.id, c.name, "
                        + "(SELECT COUNT(*) FROM students s WHERE s.class_id = c.id), "
                        + sub + "1), " + sub + "0), " + sub + "2) "
                        + "FROM classes c",
                new String[]{date, date, date});
        try {
            while (c.moveToNext()) {
                ClassDay d = new ClassDay();
                d.id = c.getLong(0);
                d.name = s(c, 1);
                d.total = c.getInt(2);
                d.present = c.getInt(3);
                d.absent = c.getInt(4);
                d.leave = c.getInt(5);
                list.add(d);
            }
        } finally {
            c.close();
        }
        Collections.sort(list, (a, b) -> {
            int na = leadingNumber(a.name);
            int nb = leadingNumber(b.name);
            if (na < 0 && nb >= 0) {
                return -1;
            }
            if (na >= 0 && nb < 0) {
                return 1;
            }
            if (na != nb) {
                return na - nb;
            }
            return a.name.compareToIgnoreCase(b.name);
        });
        return list;
    }

    private static final String SUM_COLS =
            "COALESCE(SUM(CASE WHEN a.status = 1 THEN 1 ELSE 0 END), 0), "
                    + "COALESCE(SUM(CASE WHEN a.status = 0 THEN 1 ELSE 0 END), 0), "
                    + "COALESCE(SUM(CASE WHEN a.status = 2 THEN 1 ELSE 0 END), 0)";

    public Counts getCounts(long studentId, String from, String to) {
        Counts k = new Counts();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT " + SUM_COLS + " FROM attendance a "
                        + "WHERE a.student_id = ? AND a.period = 0 AND a.date >= ? AND a.date <= ?",
                new String[]{String.valueOf(studentId), from, to});
        try {
            if (c.moveToFirst()) {
                k.present = c.getInt(0);
                k.absent = c.getInt(1);
                k.leave = c.getInt(2);
            }
        } finally {
            c.close();
        }
        return k;
    }

    public List<Rec> getRecords(long studentId, String from, String to) {
        List<Rec> list = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT date, status, marked_by FROM attendance "
                        + "WHERE student_id = ? AND period = 0 AND date >= ? AND date <= ? "
                        + "ORDER BY date",
                new String[]{String.valueOf(studentId), from, to});
        try {
            while (c.moveToNext()) {
                Rec r = new Rec();
                r.date = s(c, 0);
                r.status = c.getInt(1);
                r.markedBy = s(c, 2);
                list.add(r);
            }
        } finally {
            c.close();
        }
        return list;
    }

    public List<MonthRow> getMonthRows(long classId, String from, String to) {
        List<MonthRow> list = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT s.name, s.roll_no, " + SUM_COLS + " FROM students s "
                        + "LEFT JOIN attendance a ON a.student_id = s.id AND a.period = 0 "
                        + "AND a.date >= ? AND a.date <= ? "
                        + "WHERE s.class_id = ? GROUP BY s.id ORDER BY " + ROLL_ORDER,
                new String[]{from, to, String.valueOf(classId)});
        try {
            while (c.moveToNext()) {
                MonthRow r = new MonthRow();
                r.name = s(c, 0);
                r.roll = s(c, 1);
                r.counts.present = c.getInt(2);
                r.counts.absent = c.getInt(3);
                r.counts.leave = c.getInt(4);
                list.add(r);
            }
        } finally {
            c.close();
        }
        return list;
    }

    // ---------- Poora data mitana ----------

    public void deleteEverything() {
        SQLiteDatabase d = getWritableDatabase();
        d.beginTransaction();
        try {
            d.delete("attendance", null, null);
            d.delete("students", null, null);
            d.delete("classes", null, null);
            d.setTransactionSuccessful();
        } finally {
            d.endTransaction();
        }
    }
}
