package com.schoolhazri.app;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DB_NAME = "schoolhazri.db";
    private static final int DB_VERSION = 1;

    // ---------- Models ----------

    public static class SchoolClass {
        public long id;
        public String name;
    }

    public static class Student {
        public long id;
        public String name;
        public String rollNo;
        public String parentPhone;
    }

    public static class ReportRow {
        public String name;
        public String rollNo;
        public int present;
        public int absent;
    }

    public DatabaseHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE classes ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "name TEXT NOT NULL)");

        db.execSQL("CREATE TABLE students ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "class_id INTEGER NOT NULL REFERENCES classes(id) ON DELETE CASCADE, "
                + "name TEXT NOT NULL, "
                + "roll_no TEXT, "
                + "parent_phone TEXT)");

        db.execSQL("CREATE TABLE attendance ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "student_id INTEGER NOT NULL REFERENCES students(id) ON DELETE CASCADE, "
                + "date TEXT NOT NULL, "
                + "status INTEGER NOT NULL, "
                + "UNIQUE(student_id, date))");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Pehle version mein upgrade ki zaroorat nahi.
    }

    // ---------- Classes ----------

    public long addClass(String name) {
        ContentValues cv = new ContentValues();
        cv.put("name", name);
        return getWritableDatabase().insert("classes", null, cv);
    }

    public List<SchoolClass> getClasses() {
        List<SchoolClass> list = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT id, name FROM classes ORDER BY name", null);
        while (c.moveToNext()) {
            SchoolClass sc = new SchoolClass();
            sc.id = c.getLong(0);
            sc.name = c.getString(1);
            list.add(sc);
        }
        c.close();
        return list;
    }

    public void deleteClass(long classId) {
        getWritableDatabase().delete("classes", "id=?", new String[]{String.valueOf(classId)});
    }

    // ---------- Students ----------

    public long addStudent(long classId, String name, String rollNo, String parentPhone) {
        ContentValues cv = new ContentValues();
        cv.put("class_id", classId);
        cv.put("name", name);
        cv.put("roll_no", rollNo);
        cv.put("parent_phone", parentPhone);
        return getWritableDatabase().insert("students", null, cv);
    }

    public List<Student> getStudents(long classId) {
        List<Student> list = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT id, name, roll_no, parent_phone FROM students "
                        + "WHERE class_id=? ORDER BY CAST(roll_no AS INTEGER), name",
                new String[]{String.valueOf(classId)});
        while (c.moveToNext()) {
            Student s = new Student();
            s.id = c.getLong(0);
            s.name = c.getString(1);
            s.rollNo = c.getString(2);
            s.parentPhone = c.getString(3);
            list.add(s);
        }
        c.close();
        return list;
    }

    public void deleteStudent(long studentId) {
        getWritableDatabase().delete("students", "id=?", new String[]{String.valueOf(studentId)});
    }

    // ---------- Attendance ----------

    /** present map: studentId -> true (present) / false (absent) */
    public void saveAttendance(Map<Long, Boolean> present, String date) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            for (Map.Entry<Long, Boolean> e : present.entrySet()) {
                ContentValues cv = new ContentValues();
                cv.put("student_id", e.getKey());
                cv.put("date", date);
                cv.put("status", e.getValue() ? 1 : 0);
                db.insertWithOnConflict("attendance", null, cv, SQLiteDatabase.CONFLICT_REPLACE);
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    /** Is date ki saved hazri: studentId -> 1 (present) / 0 (absent) */
    public Map<Long, Integer> getAttendanceForDate(long classId, String date) {
        Map<Long, Integer> map = new HashMap<>();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT a.student_id, a.status FROM attendance a "
                        + "JOIN students s ON s.id = a.student_id "
                        + "WHERE s.class_id=? AND a.date=?",
                new String[]{String.valueOf(classId), date});
        while (c.moveToNext()) {
            map.put(c.getLong(0), c.getInt(1));
        }
        c.close();
        return map;
    }

    // ---------- Report ----------

    public List<ReportRow> getReport(long classId) {
        List<ReportRow> list = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT s.name, s.roll_no, "
                        + "COALESCE(SUM(CASE WHEN a.status=1 THEN 1 ELSE 0 END), 0), "
                        + "COALESCE(SUM(CASE WHEN a.status=0 THEN 1 ELSE 0 END), 0) "
                        + "FROM students s LEFT JOIN attendance a ON a.student_id = s.id "
                        + "WHERE s.class_id=? GROUP BY s.id "
                        + "ORDER BY CAST(s.roll_no AS INTEGER), s.name",
                new String[]{String.valueOf(classId)});
        while (c.moveToNext()) {
            ReportRow r = new ReportRow();
            r.name = c.getString(0);
            r.rollNo = c.getString(1);
            r.present = c.getInt(2);
            r.absent = c.getInt(3);
            list.add(r);
        }
        c.close();
        return list;
    }
}
