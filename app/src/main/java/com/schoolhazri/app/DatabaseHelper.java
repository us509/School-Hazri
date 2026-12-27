package com.schoolhazri.app;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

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
    private static final int DB_VERSION = 3;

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
        public int mode;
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


    public static class Teacher {
        public long id;
        public String name = "";
        public String phone = "";
        public String subject = "";
    }

    /** Timetable ka ek khana: kis class ka, kis din, kaun sa period, kaun sa subject, kaun sa teacher. */
    public static class TtCell {
        public long id;
        public long classId;
        public int day;
        public int period;
        public String subject = "";
        public long teacherId = -1;
        public String teacherName = "";
    }

    /** Kisi period ko asal mein kis ne liya (substitute ho to wo bhi). */
    public static class PeriodLog {
        public long classId;
        public String date = "";
        public int period;
        public String subject = "";
        public long actualTeacherId = -1;
        public String actualName = "";
        public long schedTeacherId = -1;
        public String schedName = "";
        public boolean substitute;
    }

    /** Period check screen ki ek line. */
    public static class PeriodRow {
        public long classId;
        public String className = "";
        public int period;
        public String subject = "";
        public String schedName = "";
        public boolean scheduled;
        public boolean hasLog;
        public String actualName = "";
        public boolean substitute;
        public int markedCount;
    }

    private static class Tally {
        int p;
        int a;
        int l;

        void add(int status) {
            if (status == PRESENT) {
                p++;
            } else if (status == LEAVE) {
                l++;
            } else {
                a++;
            }
        }
    }

    /**
     * Ek din ki hazri ka faisla. Roz ki hazri mein ek hi record hota hai.
     * Period-wise mein: aadhe ya zyada periods mein present ho to us din Present.
     * Warna chhutti zyada ho to Leave, warna Absent. -1 = koi record nahi.
     */
    public static int dayStatus(int p, int a, int l) {
        int t = p + a + l;
        if (t == 0) {
            return -1;
        }
        if (p * 2 >= t) {
            return PRESENT;
        }
        return l >= a ? LEAVE : ABSENT;
    }

    private static void addCount(Counts k, int status) {
        if (status == PRESENT) {
            k.present++;
        } else if (status == ABSENT) {
            k.absent++;
        } else if (status == LEAVE) {
            k.leave++;
        }
    }


    // ---------- Hissa 3 ke models ----------

    public static class StudentBalance {
        public long id;
        public String name = "";
        public String father = "";
        public String roll = "";
        public String phone = "";
        public long charged;
        public long paid;

        public long balance() {
            return charged - paid;
        }
    }

    public static class ClassFee {
        public long id;
        public String name = "";
        public long monthlyFee;
        public int students;
        public int unpaid;
        public long due;
        public long charged;
        public long paid;

        public long balance() {
            return charged - paid;
        }
    }

    /** Fees ki list ki ek line: charge (kharcha) ya payment (jama). */
    public static class LedgerEntry {
        public boolean payment;
        public long id;
        public long studentId;
        public String date = "";
        public String title = "";
        public String note = "";
        public String by = "";
        public long amount;
    }

    public static class Notice {
        public long id;
        public int kind;
        public String title = "";
        public String body = "";
        public String date = "";
        public long classId = -1;
        public String className = "";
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
                + "mode INTEGER NOT NULL DEFAULT 0, "
                + "monthly_fee INTEGER NOT NULL DEFAULT 0)");

        db.execSQL("CREATE TABLE students ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "class_id INTEGER NOT NULL REFERENCES classes(id) ON DELETE CASCADE, "
                + "name TEXT NOT NULL, "
                + "father_name TEXT, "
                + "roll_no TEXT, "
                + "admission_no TEXT, "
                + "parent_phone TEXT, "
                + "address TEXT, "
                + "fee_override INTEGER NOT NULL DEFAULT -1)");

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
        createPartTwo(db);
        createPartThree(db);
    }

    /** Hissa 3 ki tables: fees (charges, payments) aur notices. */
    private void createPartThree(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS fee_charges ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "student_id INTEGER NOT NULL REFERENCES students(id) ON DELETE CASCADE, "
                + "month TEXT NOT NULL DEFAULT '', "
                + "title TEXT NOT NULL, "
                + "amount INTEGER NOT NULL, "
                + "date TEXT NOT NULL)");

        db.execSQL("CREATE TABLE IF NOT EXISTS fee_payments ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "student_id INTEGER NOT NULL REFERENCES students(id) ON DELETE CASCADE, "
                + "date TEXT NOT NULL, "
                + "amount INTEGER NOT NULL, "
                + "note TEXT, "
                + "received_by TEXT)");

        db.execSQL("CREATE TABLE IF NOT EXISTS notices ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "kind INTEGER NOT NULL DEFAULT 0, "
                + "title TEXT NOT NULL, "
                + "body TEXT, "
                + "date TEXT NOT NULL, "
                + "class_id INTEGER REFERENCES classes(id) ON DELETE CASCADE)");

        db.execSQL("CREATE INDEX IF NOT EXISTS idx_charge_student ON fee_charges(student_id)");
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_pay_student ON fee_payments(student_id)");
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS idx_charge_monthly "
                + "ON fee_charges(student_id, month) WHERE month <> ''");
    }

    /** Hissa 2 ki tables: teachers, timetable, teacher ki hazri, period ka record. */
    private void createPartTwo(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS teachers ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "name TEXT NOT NULL, "
                + "phone TEXT, "
                + "subject TEXT)");

        db.execSQL("CREATE TABLE IF NOT EXISTS timetable ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "class_id INTEGER NOT NULL REFERENCES classes(id) ON DELETE CASCADE, "
                + "day INTEGER NOT NULL, "
                + "period INTEGER NOT NULL, "
                + "subject TEXT, "
                + "teacher_id INTEGER REFERENCES teachers(id) ON DELETE SET NULL, "
                + "UNIQUE(class_id, day, period))");

        db.execSQL("CREATE TABLE IF NOT EXISTS teacher_att ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "teacher_id INTEGER NOT NULL REFERENCES teachers(id) ON DELETE CASCADE, "
                + "date TEXT NOT NULL, "
                + "status INTEGER NOT NULL, "
                + "marked_at INTEGER, "
                + "UNIQUE(teacher_id, date))");

        db.execSQL("CREATE TABLE IF NOT EXISTS period_log ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "class_id INTEGER NOT NULL REFERENCES classes(id) ON DELETE CASCADE, "
                + "date TEXT NOT NULL, "
                + "period INTEGER NOT NULL, "
                + "subject TEXT, "
                + "actual_teacher_id INTEGER, "
                + "actual_name TEXT, "
                + "sched_teacher_id INTEGER, "
                + "sched_name TEXT, "
                + "substitute INTEGER NOT NULL DEFAULT 0, "
                + "UNIQUE(class_id, date, period))");

        db.execSQL("CREATE INDEX IF NOT EXISTS idx_tatt_date ON teacher_att(date)");
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_plog_date ON period_log(date)");
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_tt_day ON timetable(day)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 2) {
            createPartTwo(db);
        }
        if (oldVersion < 3) {
            db.execSQL("ALTER TABLE classes ADD COLUMN monthly_fee INTEGER NOT NULL DEFAULT 0");
            db.execSQL("ALTER TABLE students ADD COLUMN fee_override INTEGER NOT NULL DEFAULT -1");
            createPartThree(db);
        }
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

    /** period = 0 roz ki hazri, 1, 2, 3 ... period-wise hazri. */
    public void setStatus(long studentId, String date, int period, int status, String markedBy) {
        ContentValues cv = new ContentValues();
        cv.put("student_id", studentId);
        cv.put("date", date);
        cv.put("period", period);
        cv.put("status", status);
        cv.put("marked_by", markedBy);
        cv.put("marked_at", System.currentTimeMillis());
        getWritableDatabase().insertWithOnConflict("attendance", null, cv,
                SQLiteDatabase.CONFLICT_REPLACE);
    }

    /** Is class ki is tareekh aur period ki hazri: studentId -> Att */
    public Map<Long, Att> getAttendanceMap(long classId, String date, int period) {
        Map<Long, Att> map = new HashMap<>();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT a.student_id, a.status, a.marked_by, a.marked_at "
                        + "FROM attendance a JOIN students s ON s.id = a.student_id "
                        + "WHERE s.class_id = ? AND a.date = ? AND a.period = ?",
                new String[]{String.valueOf(classId), date, String.valueOf(period)});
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

    private static int compareClassNames(String an, String bn) {
        int na = leadingNumber(an);
        int nb = leadingNumber(bn);
        if (na < 0 && nb >= 0) {
            return -1;
        }
        if (na >= 0 && nb < 0) {
            return 1;
        }
        if (na != nb) {
            return na - nb;
        }
        return an.compareToIgnoreCase(bn);
    }

    /** Har class ka us tareekh ka hisab (kitne present, absent, leave). Period-wise class mein dayStatus ka usool. */
    public List<ClassDay> getClassDays(String date) {
        List<ClassDay> list = new ArrayList<>();
        Map<Long, ClassDay> byId = new HashMap<>();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT c.id, c.name, c.mode, "
                        + "(SELECT COUNT(*) FROM students s WHERE s.class_id = c.id) "
                        + "FROM classes c", null);
        try {
            while (c.moveToNext()) {
                ClassDay d = new ClassDay();
                d.id = c.getLong(0);
                d.name = s(c, 1);
                d.mode = c.getInt(2);
                d.total = c.getInt(3);
                list.add(d);
                byId.put(d.id, d);
            }
        } finally {
            c.close();
        }

        Map<Long, Tally> tallies = new HashMap<>();
        Map<Long, Long> studentClass = new HashMap<>();
        Cursor r = getReadableDatabase().rawQuery(
                "SELECT s.class_id, a.student_id, a.status FROM attendance a "
                        + "JOIN students s ON s.id = a.student_id WHERE a.date = ?",
                new String[]{date});
        try {
            while (r.moveToNext()) {
                long sid = r.getLong(1);
                studentClass.put(sid, r.getLong(0));
                Tally t = tallies.get(sid);
                if (t == null) {
                    t = new Tally();
                    tallies.put(sid, t);
                }
                t.add(r.getInt(2));
            }
        } finally {
            r.close();
        }
        for (Map.Entry<Long, Tally> e : tallies.entrySet()) {
            ClassDay d = byId.get(studentClass.get(e.getKey()));
            if (d == null) {
                continue;
            }
            Tally t = e.getValue();
            int st = dayStatus(t.p, t.a, t.l);
            if (st == PRESENT) {
                d.present++;
            } else if (st == LEAVE) {
                d.leave++;
            } else if (st == ABSENT) {
                d.absent++;
            }
        }
        Collections.sort(list, (x, y) -> compareClassNames(x.name, y.name));
        return list;
    }

    public Counts getCounts(long studentId, String from, String to) {
        Counts k = new Counts();
        for (Rec r : getRecords(studentId, from, to)) {
            addCount(k, r.status);
        }
        return k;
    }

    public List<Rec> getRecords(long studentId, String from, String to) {
        Map<String, Tally> days = new java.util.LinkedHashMap<>();
        Map<String, String> by = new HashMap<>();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT date, status, marked_by FROM attendance "
                        + "WHERE student_id = ? AND date >= ? AND date <= ? "
                        + "ORDER BY date, period",
                new String[]{String.valueOf(studentId), from, to});
        try {
            while (c.moveToNext()) {
                String date = s(c, 0);
                Tally t = days.get(date);
                if (t == null) {
                    t = new Tally();
                    days.put(date, t);
                }
                t.add(c.getInt(1));
                by.put(date, s(c, 2));
            }
        } finally {
            c.close();
        }
        List<Rec> list = new ArrayList<>();
        for (Map.Entry<String, Tally> e : days.entrySet()) {
            Tally t = e.getValue();
            Rec r = new Rec();
            r.date = e.getKey();
            r.status = dayStatus(t.p, t.a, t.l);
            r.markedBy = by.get(e.getKey());
            list.add(r);
        }
        return list;
    }

    public List<MonthRow> getMonthRows(long classId, String from, String to) {
        Map<Long, MonthRow> rows = new java.util.LinkedHashMap<>();
        Map<Long, Map<String, Tally>> perStudent = new HashMap<>();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT s.id, s.name, s.roll_no, a.date, a.status FROM students s "
                        + "LEFT JOIN attendance a ON a.student_id = s.id "
                        + "AND a.date >= ? AND a.date <= ? "
                        + "WHERE s.class_id = ? ORDER BY " + ROLL_ORDER + ", s.id",
                new String[]{from, to, String.valueOf(classId)});
        try {
            while (c.moveToNext()) {
                long sid = c.getLong(0);
                MonthRow r = rows.get(sid);
                if (r == null) {
                    r = new MonthRow();
                    r.name = s(c, 1);
                    r.roll = s(c, 2);
                    rows.put(sid, r);
                    perStudent.put(sid, new HashMap<String, Tally>());
                }
                if (!c.isNull(3)) {
                    Map<String, Tally> m = perStudent.get(sid);
                    String date = c.getString(3);
                    Tally t = m.get(date);
                    if (t == null) {
                        t = new Tally();
                        m.put(date, t);
                    }
                    t.add(c.getInt(4));
                }
            }
        } finally {
            c.close();
        }
        List<MonthRow> list = new ArrayList<>();
        for (Map.Entry<Long, MonthRow> e : rows.entrySet()) {
            MonthRow r = e.getValue();
            for (Tally t : perStudent.get(e.getKey()).values()) {
                addCount(r.counts, dayStatus(t.p, t.a, t.l));
            }
            list.add(r);
        }
        return list;
    }

    public Set<Integer> getMarkedPeriods(long classId, String date) {
        Set<Integer> set = new HashSet<>();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT DISTINCT a.period FROM attendance a JOIN students s ON s.id = a.student_id "
                        + "WHERE s.class_id = ? AND a.date = ? AND a.period > 0",
                new String[]{String.valueOf(classId), date});
        try {
            while (c.moveToNext()) {
                set.add(c.getInt(0));
            }
        } finally {
            c.close();
        }
        return set;
    }

    public void setClassMode(long classId, int mode) {
        ContentValues cv = new ContentValues();
        cv.put("mode", mode);
        getWritableDatabase().update("classes", cv, "id = ?", new String[]{String.valueOf(classId)});
    }


    // ---------- Fees ----------

    public long getClassMonthlyFee(long classId) {
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT monthly_fee FROM classes WHERE id = ?", new String[]{String.valueOf(classId)});
        try {
            return c.moveToFirst() ? c.getLong(0) : 0;
        } finally {
            c.close();
        }
    }

    public void setClassMonthlyFee(long classId, long amount) {
        ContentValues cv = new ContentValues();
        cv.put("monthly_fee", Math.max(0, amount));
        getWritableDatabase().update("classes", cv, "id = ?", new String[]{String.valueOf(classId)});
    }

    /** -1 = is student ke liye alag fee nahi (class wali lagti hai) */
    public long getFeeOverride(long studentId) {
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT fee_override FROM students WHERE id = ?", new String[]{String.valueOf(studentId)});
        try {
            return c.moveToFirst() ? c.getLong(0) : -1;
        } finally {
            c.close();
        }
    }

    public void setFeeOverride(long studentId, long amount) {
        ContentValues cv = new ContentValues();
        cv.put("fee_override", amount < 0 ? -1 : amount);
        getWritableDatabase().update("students", cv, "id = ?", new String[]{String.valueOf(studentId)});
    }

    /** Is student ki mahana fee: apni (concession) ya class wali */
    public long getStudentMonthlyFee(long studentId) {
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT s.fee_override, c.monthly_fee FROM students s "
                        + "JOIN classes c ON c.id = s.class_id WHERE s.id = ?",
                new String[]{String.valueOf(studentId)});
        try {
            if (!c.moveToFirst()) {
                return 0;
            }
            long ov = c.getLong(0);
            return ov >= 0 ? ov : c.getLong(1);
        } finally {
            c.close();
        }
    }

    /**
     * Class ke har student ki is mahine (ym = "2026-12") ki fee ka charge banata hai.
     * Jis ka is mahine ka charge pehle se hai usay dobara nahi banata. Kitne naye bane wo wapas deta hai.
     */
    public int generateMonthlyCharges(long classId, String ym, String title) {
        SQLiteDatabase d = getWritableDatabase();
        long classFee = getClassMonthlyFee(classId);
        int made = 0;
        d.beginTransaction();
        try {
            Cursor c = d.rawQuery("SELECT id, fee_override FROM students WHERE class_id = ?",
                    new String[]{String.valueOf(classId)});
            try {
                while (c.moveToNext()) {
                    long ov = c.getLong(1);
                    long fee = ov >= 0 ? ov : classFee;
                    if (fee <= 0) {
                        continue;
                    }
                    ContentValues cv = new ContentValues();
                    cv.put("student_id", c.getLong(0));
                    cv.put("month", ym);
                    cv.put("title", title);
                    cv.put("amount", fee);
                    cv.put("date", DateUtil.today());
                    if (d.insertWithOnConflict("fee_charges", null, cv,
                            SQLiteDatabase.CONFLICT_IGNORE) != -1) {
                        made++;
                    }
                }
            } finally {
                c.close();
            }
            d.setTransactionSuccessful();
        } finally {
            d.endTransaction();
        }
        return made;
    }

    public void addCharge(long studentId, String title, long amount, String date) {
        ContentValues cv = new ContentValues();
        cv.put("student_id", studentId);
        cv.put("month", "");
        cv.put("title", title);
        cv.put("amount", amount);
        cv.put("date", date);
        getWritableDatabase().insert("fee_charges", null, cv);
    }

    public void deleteCharge(long id) {
        getWritableDatabase().delete("fee_charges", "id = ?", new String[]{String.valueOf(id)});
    }

    /** Jama ki hui raqam likhta hai. Wapas raseed number (payment ki id) deta hai. */
    public long addPayment(long studentId, String date, long amount, String note, String receivedBy) {
        ContentValues cv = new ContentValues();
        cv.put("student_id", studentId);
        cv.put("date", date);
        cv.put("amount", amount);
        cv.put("note", note);
        cv.put("received_by", receivedBy);
        return getWritableDatabase().insert("fee_payments", null, cv);
    }

    public void deletePayment(long id) {
        getWritableDatabase().delete("fee_payments", "id = ?", new String[]{String.valueOf(id)});
    }

    public LedgerEntry getPayment(long id) {
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT id, student_id, date, amount, note, received_by FROM fee_payments WHERE id = ?",
                new String[]{String.valueOf(id)});
        try {
            if (c.moveToFirst()) {
                LedgerEntry e = new LedgerEntry();
                e.payment = true;
                e.id = c.getLong(0);
                e.studentId = c.getLong(1);
                e.date = s(c, 2);
                e.amount = c.getLong(3);
                e.note = s(c, 4);
                e.by = s(c, 5);
                return e;
            }
        } finally {
            c.close();
        }
        return null;
    }

    private long sumLong(String sql, String... args) {
        Cursor c = getReadableDatabase().rawQuery(sql, args);
        try {
            return c.moveToFirst() ? c.getLong(0) : 0;
        } finally {
            c.close();
        }
    }

    /** {kul charge, kul jama} */
    public long[] getStudentTotals(long studentId) {
        String id = String.valueOf(studentId);
        return new long[]{
                sumLong("SELECT COALESCE(SUM(amount), 0) FROM fee_charges WHERE student_id = ?", id),
                sumLong("SELECT COALESCE(SUM(amount), 0) FROM fee_payments WHERE student_id = ?", id)
        };
    }

    /** Is payment ke baad kitna baqaya tha (us din tak ke charges minus is payment tak ki jama) */
    public long getBalanceAfterPayment(LedgerEntry p) {
        String id = String.valueOf(p.studentId);
        long charged = sumLong("SELECT COALESCE(SUM(amount), 0) FROM fee_charges "
                + "WHERE student_id = ? AND date <= ?", id, p.date);
        long paid = sumLong("SELECT COALESCE(SUM(amount), 0) FROM fee_payments "
                + "WHERE student_id = ? AND id <= ?", id, String.valueOf(p.id));
        return charged - paid;
    }

    public List<LedgerEntry> getLedger(long studentId) {
        List<LedgerEntry> list = new ArrayList<>();
        String id = String.valueOf(studentId);
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT 0, id, date, title, amount, '', '' FROM fee_charges WHERE student_id = ? "
                        + "UNION ALL "
                        + "SELECT 1, id, date, '', amount, note, received_by FROM fee_payments WHERE student_id = ? "
                        + "ORDER BY 3, 1, 2",
                new String[]{id, id});
        try {
            while (c.moveToNext()) {
                LedgerEntry e = new LedgerEntry();
                e.payment = c.getInt(0) == 1;
                e.id = c.getLong(1);
                e.studentId = studentId;
                e.date = s(c, 2);
                e.title = s(c, 3);
                e.amount = c.getLong(4);
                e.note = s(c, 5);
                e.by = s(c, 6);
                list.add(e);
            }
        } finally {
            c.close();
        }
        return list;
    }

    private static final String BALANCE_COLS =
            "COALESCE((SELECT SUM(f.amount) FROM fee_charges f WHERE f.student_id = s.id), 0), "
                    + "COALESCE((SELECT SUM(p.amount) FROM fee_payments p WHERE p.student_id = s.id), 0)";

    public List<StudentBalance> getClassBalances(long classId) {
        List<StudentBalance> list = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT s.id, s.name, s.father_name, s.roll_no, s.parent_phone, " + BALANCE_COLS
                        + " FROM students s WHERE s.class_id = ? ORDER BY " + ROLL_ORDER + ", s.id",
                new String[]{String.valueOf(classId)});
        try {
            while (c.moveToNext()) {
                StudentBalance b = new StudentBalance();
                b.id = c.getLong(0);
                b.name = s(c, 1);
                b.father = s(c, 2);
                b.roll = s(c, 3);
                b.phone = s(c, 4);
                b.charged = c.getLong(5);
                b.paid = c.getLong(6);
                list.add(b);
            }
        } finally {
            c.close();
        }
        return list;
    }

    /** Har class ka fees ka hisab (Fees tab ke liye). Classes usi tarteeb mein jis mein getClasses deta hai. */
    public List<ClassFee> getClassFeeSummaries() {
        List<ClassFee> out = new ArrayList<>();
        Map<Long, ClassFee> byId = new HashMap<>();
        for (SchoolClass sc : getClasses()) {
            ClassFee cf = new ClassFee();
            cf.id = sc.id;
            cf.name = sc.name;
            cf.students = sc.studentCount;
            out.add(cf);
            byId.put(cf.id, cf);
        }
        Cursor f = getReadableDatabase().rawQuery("SELECT id, monthly_fee FROM classes", null);
        try {
            while (f.moveToNext()) {
                ClassFee cf = byId.get(f.getLong(0));
                if (cf != null) {
                    cf.monthlyFee = f.getLong(1);
                }
            }
        } finally {
            f.close();
        }
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT s.class_id, " + BALANCE_COLS + " FROM students s", null);
        try {
            while (c.moveToNext()) {
                ClassFee cf = byId.get(c.getLong(0));
                if (cf == null) {
                    continue;
                }
                long charged = c.getLong(1);
                long paid = c.getLong(2);
                cf.charged += charged;
                cf.paid += paid;
                if (charged - paid > 0) {
                    cf.unpaid++;
                    cf.due += charged - paid;
                }
            }
        } finally {
            c.close();
        }
        return out;
    }

    /** Is mahine (ym = "2026-12") mein kitni fees wasool hui */
    public long getMonthCollected(String ym) {
        return sumLong("SELECT COALESCE(SUM(amount), 0) FROM fee_payments WHERE date LIKE ?", ym + "-%");
    }

    // ---------- Notices ----------

    private static final String NOTICE_COLS =
            "SELECT n.id, n.kind, n.title, n.body, n.date, n.class_id, c.name "
                    + "FROM notices n LEFT JOIN classes c ON c.id = n.class_id ";

    private static Notice readNotice(Cursor c) {
        Notice n = new Notice();
        n.id = c.getLong(0);
        n.kind = c.getInt(1);
        n.title = s(c, 2);
        n.body = s(c, 3);
        n.date = s(c, 4);
        n.classId = c.isNull(5) ? -1 : c.getLong(5);
        n.className = s(c, 6);
        return n;
    }

    public List<Notice> getNotices() {
        List<Notice> list = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery(
                NOTICE_COLS + "ORDER BY n.date DESC, n.id DESC", null);
        try {
            while (c.moveToNext()) {
                list.add(readNotice(c));
            }
        } finally {
            c.close();
        }
        return list;
    }

    public Notice getNotice(long id) {
        Cursor c = getReadableDatabase().rawQuery(
                NOTICE_COLS + "WHERE n.id = ?", new String[]{String.valueOf(id)});
        try {
            if (c.moveToFirst()) {
                return readNotice(c);
            }
        } finally {
            c.close();
        }
        return null;
    }

    /** n.id < 0 ho to naya, warna purana badal deta hai. Wapas notice ki id. */
    public long saveNotice(Notice n) {
        ContentValues cv = new ContentValues();
        cv.put("kind", n.kind);
        cv.put("title", n.title.trim());
        cv.put("body", n.body);
        cv.put("date", n.date);
        if (n.classId > 0) {
            cv.put("class_id", n.classId);
        } else {
            cv.putNull("class_id");
        }
        SQLiteDatabase d = getWritableDatabase();
        if (n.id < 0) {
            return d.insert("notices", null, cv);
        }
        d.update("notices", cv, "id = ?", new String[]{String.valueOf(n.id)});
        return n.id;
    }

    public void deleteNotice(long id) {
        getWritableDatabase().delete("notices", "id = ?", new String[]{String.valueOf(id)});
    }

    /** Notice kis ko bhejna hai: classId > 0 to us class ke student, warna poore school ke. */
    public List<Student> getStudentsForNotice(long classId) {
        if (classId > 0) {
            return getStudents(classId);
        }
        List<Student> list = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery(
                STUDENT_COLS + "ORDER BY c.name COLLATE NOCASE, " + ROLL_ORDER, null);
        try {
            while (c.moveToNext()) {
                list.add(readStudent(c));
            }
        } finally {
            c.close();
        }
        return list;
    }

    // ---------- Teachers ----------

    private static Teacher readTeacher(Cursor c) {
        Teacher t = new Teacher();
        t.id = c.getLong(0);
        t.name = s(c, 1);
        t.phone = s(c, 2);
        t.subject = s(c, 3);
        return t;
    }

    public List<Teacher> getTeachers() {
        List<Teacher> list = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT id, name, phone, subject FROM teachers ORDER BY name COLLATE NOCASE", null);
        try {
            while (c.moveToNext()) {
                list.add(readTeacher(c));
            }
        } finally {
            c.close();
        }
        return list;
    }

    public Teacher findTeacherByName(String name) {
        if (name == null || name.trim().isEmpty()) {
            return null;
        }
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT id, name, phone, subject FROM teachers WHERE name = ? COLLATE NOCASE",
                new String[]{name.trim()});
        try {
            if (c.moveToFirst()) {
                return readTeacher(c);
            }
        } finally {
            c.close();
        }
        return null;
    }

    public boolean teacherExists(String name, long excludeId) {
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT COUNT(*) FROM teachers WHERE name = ? COLLATE NOCASE AND id <> ?",
                new String[]{name.trim(), String.valueOf(excludeId)});
        try {
            return c.moveToFirst() && c.getInt(0) > 0;
        } finally {
            c.close();
        }
    }

    private static ContentValues teacherValues(Teacher t) {
        ContentValues cv = new ContentValues();
        cv.put("name", t.name.trim());
        cv.put("phone", t.phone.trim());
        cv.put("subject", t.subject.trim());
        return cv;
    }

    public long addTeacher(Teacher t) {
        return getWritableDatabase().insert("teachers", null, teacherValues(t));
    }

    public void updateTeacher(Teacher t) {
        getWritableDatabase().update("teachers", teacherValues(t), "id = ?",
                new String[]{String.valueOf(t.id)});
    }

    public void deleteTeacher(long id) {
        getWritableDatabase().delete("teachers", "id = ?", new String[]{String.valueOf(id)});
    }

    public int countTeachers() {
        return count("SELECT COUNT(*) FROM teachers");
    }

    // ---------- Timetable ----------

    private static TtCell readCell(Cursor c) {
        TtCell t = new TtCell();
        t.id = c.getLong(0);
        t.classId = c.getLong(1);
        t.day = c.getInt(2);
        t.period = c.getInt(3);
        t.subject = s(c, 4);
        t.teacherId = c.isNull(5) ? -1 : c.getLong(5);
        t.teacherName = s(c, 6);
        return t;
    }

    private static final String CELL_COLS =
            "SELECT t.id, t.class_id, t.day, t.period, t.subject, t.teacher_id, tc.name "
                    + "FROM timetable t LEFT JOIN teachers tc ON tc.id = t.teacher_id ";

    /** Key = day * 100 + period */
    public Map<Integer, TtCell> getTimetable(long classId) {
        Map<Integer, TtCell> map = new HashMap<>();
        Cursor c = getReadableDatabase().rawQuery(CELL_COLS + "WHERE t.class_id = ?",
                new String[]{String.valueOf(classId)});
        try {
            while (c.moveToNext()) {
                TtCell t = readCell(c);
                map.put(t.day * 100 + t.period, t);
            }
        } finally {
            c.close();
        }
        return map;
    }

    public TtCell getCell(long classId, int day, int period) {
        Cursor c = getReadableDatabase().rawQuery(
                CELL_COLS + "WHERE t.class_id = ? AND t.day = ? AND t.period = ?",
                new String[]{String.valueOf(classId), String.valueOf(day), String.valueOf(period)});
        try {
            if (c.moveToFirst()) {
                return readCell(c);
            }
        } finally {
            c.close();
        }
        return null;
    }

    /** Subject khali aur teacher nahi ho to khana mita deta hai. */
    public void setCell(long classId, int day, int period, String subject, long teacherId) {
        SQLiteDatabase d = getWritableDatabase();
        String sub = subject == null ? "" : subject.trim();
        if (sub.isEmpty() && teacherId < 0) {
            d.delete("timetable", "class_id = ? AND day = ? AND period = ?",
                    new String[]{String.valueOf(classId), String.valueOf(day), String.valueOf(period)});
            return;
        }
        ContentValues cv = new ContentValues();
        cv.put("class_id", classId);
        cv.put("day", day);
        cv.put("period", period);
        cv.put("subject", sub);
        if (teacherId >= 0) {
            cv.put("teacher_id", teacherId);
        } else {
            cv.putNull("teacher_id");
        }
        d.insertWithOnConflict("timetable", null, cv, SQLiteDatabase.CONFLICT_REPLACE);
    }

    // ---------- Teacher ki hazri ----------

    public Map<Long, Integer> getTeacherStatuses(String date) {
        Map<Long, Integer> map = new HashMap<>();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT teacher_id, status FROM teacher_att WHERE date = ?", new String[]{date});
        try {
            while (c.moveToNext()) {
                map.put(c.getLong(0), c.getInt(1));
            }
        } finally {
            c.close();
        }
        return map;
    }

    public void setTeacherStatus(long teacherId, String date, int status) {
        ContentValues cv = new ContentValues();
        cv.put("teacher_id", teacherId);
        cv.put("date", date);
        cv.put("status", status);
        cv.put("marked_at", System.currentTimeMillis());
        getWritableDatabase().insertWithOnConflict("teacher_att", null, cv,
                SQLiteDatabase.CONFLICT_REPLACE);
    }

    public void clearTeacherStatus(long teacherId, String date) {
        getWritableDatabase().delete("teacher_att", "teacher_id = ? AND date = ?",
                new String[]{String.valueOf(teacherId), date});
    }

    /** Jin teachers ki is din hazri nahi lagi unhein Present kar deta hai. */
    public void markAllTeachersPresent(String date) {
        SQLiteDatabase d = getWritableDatabase();
        Map<Long, Integer> done = getTeacherStatuses(date);
        d.beginTransaction();
        try {
            for (Teacher t : getTeachers()) {
                if (!done.containsKey(t.id)) {
                    setTeacherStatus(t.id, date, PRESENT);
                }
            }
            d.setTransactionSuccessful();
        } finally {
            d.endTransaction();
        }
    }

    /** Is teacher ke is din (Calendar.DAY_OF_WEEK) ke periods */
    public List<PeriodRow> getPeriodsOfTeacher(long teacherId, int day) {
        List<PeriodRow> list = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT t.class_id, c.name, t.period, t.subject FROM timetable t "
                        + "JOIN classes c ON c.id = t.class_id "
                        + "WHERE t.teacher_id = ? AND t.day = ? ORDER BY t.period",
                new String[]{String.valueOf(teacherId), String.valueOf(day)});
        try {
            while (c.moveToNext()) {
                PeriodRow r = new PeriodRow();
                r.classId = c.getLong(0);
                r.className = s(c, 1);
                r.period = c.getInt(2);
                r.subject = s(c, 3);
                r.scheduled = true;
                list.add(r);
            }
        } finally {
            c.close();
        }
        return list;
    }

    // ---------- Period ka record (kis ne liya) ----------

    public PeriodLog getPeriodLog(long classId, String date, int period) {
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT subject, actual_teacher_id, actual_name, sched_teacher_id, sched_name, substitute "
                        + "FROM period_log WHERE class_id = ? AND date = ? AND period = ?",
                new String[]{String.valueOf(classId), date, String.valueOf(period)});
        try {
            if (c.moveToFirst()) {
                PeriodLog p = new PeriodLog();
                p.classId = classId;
                p.date = date;
                p.period = period;
                p.subject = s(c, 0);
                p.actualTeacherId = c.isNull(1) ? -1 : c.getLong(1);
                p.actualName = s(c, 2);
                p.schedTeacherId = c.isNull(3) ? -1 : c.getLong(3);
                p.schedName = s(c, 4);
                p.substitute = c.getInt(5) == 1;
                return p;
            }
        } finally {
            c.close();
        }
        return null;
    }

    public void setPeriodLog(PeriodLog p) {
        ContentValues cv = new ContentValues();
        cv.put("class_id", p.classId);
        cv.put("date", p.date);
        cv.put("period", p.period);
        cv.put("subject", p.subject);
        if (p.actualTeacherId >= 0) {
            cv.put("actual_teacher_id", p.actualTeacherId);
        } else {
            cv.putNull("actual_teacher_id");
        }
        cv.put("actual_name", p.actualName);
        if (p.schedTeacherId >= 0) {
            cv.put("sched_teacher_id", p.schedTeacherId);
        } else {
            cv.putNull("sched_teacher_id");
        }
        cv.put("sched_name", p.schedName);
        cv.put("substitute", p.substitute ? 1 : 0);
        getWritableDatabase().insertWithOnConflict("period_log", null, cv,
                SQLiteDatabase.CONFLICT_REPLACE);
    }

    /** Is tareekh ke saare periods: timetable ke mutabiq, aur jo timetable mein nahi lekin liye gaye. */
    public List<PeriodRow> getDaySchedule(String date) {
        int day = DateUtil.toCal(date).get(java.util.Calendar.DAY_OF_WEEK);
        String marked = "(SELECT COUNT(*) FROM attendance a JOIN students s ON s.id = a.student_id "
                + "WHERE s.class_id = %1$s AND a.date = ? AND a.period = %2$s)";
        List<PeriodRow> list = new ArrayList<>();

        Cursor c = getReadableDatabase().rawQuery(
                "SELECT t.class_id, c.name, t.period, t.subject, tc.name, "
                        + "l.period, l.actual_name, l.substitute, "
                        + String.format(marked, "t.class_id", "t.period") + " "
                        + "FROM timetable t JOIN classes c ON c.id = t.class_id "
                        + "LEFT JOIN teachers tc ON tc.id = t.teacher_id "
                        + "LEFT JOIN period_log l ON l.class_id = t.class_id AND l.date = ? "
                        + "AND l.period = t.period "
                        + "WHERE t.day = ?",
                new String[]{date, date, String.valueOf(day)});
        try {
            while (c.moveToNext()) {
                PeriodRow r = new PeriodRow();
                r.classId = c.getLong(0);
                r.className = s(c, 1);
                r.period = c.getInt(2);
                r.subject = s(c, 3);
                r.schedName = s(c, 4);
                r.scheduled = true;
                r.hasLog = !c.isNull(5);
                r.actualName = s(c, 6);
                r.substitute = c.getInt(7) == 1;
                r.markedCount = c.getInt(8);
                list.add(r);
            }
        } finally {
            c.close();
        }

        Cursor e = getReadableDatabase().rawQuery(
                "SELECT l.class_id, c.name, l.period, l.subject, l.sched_name, l.actual_name, l.substitute, "
                        + String.format(marked, "l.class_id", "l.period") + " "
                        + "FROM period_log l JOIN classes c ON c.id = l.class_id "
                        + "WHERE l.date = ? AND NOT EXISTS (SELECT 1 FROM timetable t "
                        + "WHERE t.class_id = l.class_id AND t.day = ? AND t.period = l.period)",
                new String[]{date, date, String.valueOf(day)});
        try {
            while (e.moveToNext()) {
                PeriodRow r = new PeriodRow();
                r.classId = e.getLong(0);
                r.className = s(e, 1);
                r.period = e.getInt(2);
                r.subject = s(e, 3);
                r.schedName = s(e, 4);
                r.scheduled = false;
                r.hasLog = true;
                r.actualName = s(e, 5);
                r.substitute = e.getInt(6) == 1;
                r.markedCount = e.getInt(7);
                list.add(r);
            }
        } finally {
            e.close();
        }

        Collections.sort(list, (x, y) -> {
            if (x.period != y.period) {
                return x.period - y.period;
            }
            return compareClassNames(x.className, y.className);
        });
        return list;
    }

    // ---------- Poora data mitana ----------

    public void deleteEverything() {
        SQLiteDatabase d = getWritableDatabase();
        d.beginTransaction();
        try {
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
            d.setTransactionSuccessful();
        } finally {
            d.endTransaction();
        }
    }
}
