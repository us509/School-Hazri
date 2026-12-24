package com.schoolhazri.app;

import java.util.Calendar;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Chhe zabanon ke tarjume: English, Roman Urdu, Urdu, Hindi, Arabic, Punjabi.
 * Naya lafz add karne ke liye a("key", "English", "Roman Urdu", "Urdu") ki ek line likho,
 * aur LangExtra.java mein usi key ki x("key", "Hindi", "Arabic", "Punjabi") line.
 * Kisi zaban mein tarjuma na ho to English dikhta hai.
 */
public final class L {

    public static final int EN = 0;
    public static final int RU = 1;
    public static final int UR = 2;
    public static final int HI = 3;
    public static final int AR = 4;
    public static final int PA = 5;
    public static final int COUNT = 6;

    private static int lang = RU;
    private static final Map<String, String[]> MAP = new HashMap<>();

    private static final String[][] DAYS = {
            {"Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday"},
            {"Itwaar", "Peer", "Mangal", "Budh", "Jumeraat", "Jumma", "Hafta"},
            {"اتوار", "پیر", "منگل", "بدھ", "جمعرات", "جمعہ", "ہفتہ"},
            {"रविवार", "सोमवार", "मंगलवार", "बुधवार", "गुरुवार", "शुक्रवार", "शनिवार"},
            {"الأحد", "الاثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت"},
            {"اتوار", "سوموار", "منگل", "بدھ", "جمعرات", "جمعہ", "ہفتہ"}
    };

    private static final String[][] MONTHS = {
            {"January", "February", "March", "April", "May", "June", "July",
                    "August", "September", "October", "November", "December"},
            {"Janwari", "Farwari", "March", "April", "May", "June", "July",
                    "August", "September", "October", "November", "December"},
            {"جنوری", "فروری", "مارچ", "اپریل", "مئی", "جون", "جولائی",
                    "اگست", "ستمبر", "اکتوبر", "نومبر", "دسمبر"},
            {"जनवरी", "फ़रवरी", "मार्च", "अप्रैल", "मई", "जून", "जुलाई",
                    "अगस्त", "सितंबर", "अक्तूबर", "नवंबर", "दिसंबर"},
            {"يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو", "يوليو",
                    "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"},
            {"جنوری", "فروری", "مارچ", "اپریل", "مئی", "جون", "جولائی",
                    "اگست", "ستمبر", "اکتوبر", "نومبر", "دسمبر"}
    };

    private L() {
    }

    public static void set(int l) {
        lang = (l < 0 || l >= COUNT) ? RU : l;
    }

    public static int get() {
        return lang;
    }

    public static boolean isRtl() {
        return lang == UR || lang == AR || lang == PA;
    }

    public static String t(String key) {
        String[] v = MAP.get(key);
        if (v == null) {
            return key;
        }
        String s = v[lang];
        return (s == null || s.isEmpty()) ? v[0] : s;
    }

    /** LangExtra se: Hindi, Arabic, Punjabi ke tarjume jodta hai. */
    static void addExtra(String key, String hi, String ar, String pa) {
        String[] v = MAP.get(key);
        if (v != null) {
            v[HI] = hi;
            v[AR] = ar;
            v[PA] = pa;
        }
    }

    public static String f(String key, Object... args) {
        try {
            return String.format(Locale.US, t(key), args);
        } catch (Exception e) {
            return t(key);
        }
    }

    // ---------- Tareekh ----------

    /** dow: Calendar.DAY_OF_WEEK (Sunday = 1) */
    public static String dayName(int dow) {
        return DAYS[lang][(dow - 1 + 7) % 7];
    }

    /** month0: 0 = January */
    public static String monthName(int month0) {
        return MONTHS[lang][((month0 % 12) + 12) % 12];
    }

    /** Jaise: Saturday, 19 December 2026 */
    public static String dateLong(Calendar c) {
        return dayName(c.get(Calendar.DAY_OF_WEEK)) + ", "
                + c.get(Calendar.DAY_OF_MONTH) + " "
                + monthName(c.get(Calendar.MONTH)) + " "
                + c.get(Calendar.YEAR);
    }

    /** Jaise: 19 December 2026 (Saturday) */
    public static String dateShort(String iso) {
        Calendar c = DateUtil.toCal(iso);
        return c.get(Calendar.DAY_OF_MONTH) + " "
                + monthName(c.get(Calendar.MONTH)) + " "
                + c.get(Calendar.YEAR)
                + " (" + dayName(c.get(Calendar.DAY_OF_WEEK)) + ")";
    }

    public static String statusName(int status) {
        if (status == DatabaseHelper.PRESENT) {
            return t("st_present");
        } else if (status == DatabaseHelper.ABSENT) {
            return t("st_absent");
        } else if (status == DatabaseHelper.LEAVE) {
            return t("st_leave");
        }
        return t("st_none");
    }

    private static void a(String key, String en, String ru, String ur) {
        MAP.put(key, new String[]{en, ru, ur, null, null, null});
    }

    static {
        // ----- Aam -----
        a("app_name", "School Hazri", "School Hazri", "اسکول حاضری");
        a("ok", "OK", "Theek hai", "ٹھیک ہے");
        a("cancel", "Cancel", "Cancel", "منسوخ");
        a("save", "Save", "Save karo", "محفوظ کریں");
        a("saved", "Saved", "Save ho gaya", "محفوظ ہو گیا");
        a("delete", "Delete", "Delete karo", "حذف کریں");
        a("edit", "Edit", "Edit karo", "ترمیم");
        a("close", "Close", "Band karo", "بند کریں");
        a("share", "Share", "Share karo", "شیئر کریں");
        a("yes", "Yes", "Haan", "ہاں");
        a("no", "No", "Nahi", "نہیں");
        a("continue", "Continue", "Aage barho", "آگے بڑھیں");
        a("working", "Please wait...", "Zara intezar karo...", "ذرا انتظار کریں...");
        a("sure", "Are you sure?", "Pakka?", "کیا آپ کو یقین ہے؟");

        // ----- Status -----
        a("st_present", "Present", "Present", "حاضر");
        a("st_absent", "Absent", "Absent", "غیر حاضر");
        a("st_leave", "Leave", "Chhutti", "رخصت");
        a("st_none", "Not marked", "Abhi nahi lagi", "ابھی نہیں لگی");

        // ----- Home -----
        a("greet_morning", "Good morning", "Subah bakhair", "صبح بخیر");
        a("greet_afternoon", "Good afternoon", "Dopahar bakhair", "دوپہر بخیر");
        a("greet_evening", "Good evening", "Shaam bakhair", "شام بخیر");
        a("greet_night", "Good night", "Shab bakhair", "شب بخیر");
        a("welcome", "Welcome", "Khush aamdeed", "خوش آمدید");
        a("btn_school", "Add school name", "School ka naam likho", "اسکول کا نام لکھیں");
        a("btn_school_edit", "Change school name / logo", "School ka naam / logo badlo", "اسکول کا نام / لوگو تبدیل کریں");
        a("btn_add_class", "Add new class", "Nai class banao", "نئی کلاس بنائیں");
        a("btn_view_classes", "View classes", "Classes dekho", "کلاسیں دیکھیں");
        a("btn_today", "Today's attendance", "Aaj ki hazri", "آج کی حاضری");
        a("btn_search", "Search student", "Student dhoondo", "طالب علم تلاش کریں");
        a("btn_settings", "Settings", "Setting", "سیٹنگ");
        a("today_title", "Today's attendance (whole school)", "Aaj ki hazri (poora school)", "آج کی حاضری (پورا اسکول)");
        a("today_line", "Present: %1$d   Absent: %2$d   Leave: %3$d   Pending: %4$d",
                "Present: %1$d   Absent: %2$d   Chhutti: %3$d   Baqi: %4$d",
                "حاضر: %1$d   غیر حاضر: %2$d   رخصت: %3$d   باقی: %4$d");
        a("no_classes_yet", "No classes yet", "Abhi koi class nahi", "ابھی کوئی کلاس نہیں");
        a("backup_none", "No backup has been made yet. Tap here and make one in Settings.",
                "Abhi tak koi backup nahi bana. Yahan dabao aur Setting mein banao.",
                "ابھی تک کوئی بیک اپ نہیں بنا۔ یہاں دبائیں اور سیٹنگ میں بنائیں۔");
        a("backup_old", "The last backup was %d days ago. Tap here and make a new one.",
                "Aakhri backup %d din pehle bana tha. Yahan dabao aur naya banao.",
                "آخری بیک اپ %d دن پہلے بنا تھا۔ یہاں دبائیں اور نیا بنائیں۔");

        // ----- School ka naam / logo -----
        a("school_dialog_title", "School name", "School ka naam", "اسکول کا نام");
        a("school_hint", "Write your school name", "School ka naam likho", "اسکول کا نام لکھیں");
        a("logo_btn", "Logo...", "Logo...", "لوگو...");
        a("logo_choose", "Choose logo", "Logo chuno", "لوگو منتخب کریں");
        a("logo_remove", "Remove logo", "Logo hatao", "لوگو ہٹائیں");
        a("logo_saved", "Logo saved", "Logo save ho gaya", "لوگو محفوظ ہو گیا");
        a("logo_failed", "This picture could not be opened", "Ye tasveer nahi khuli", "یہ تصویر نہیں کھل سکی");

        // ----- Classes -----
        a("classes_title", "Classes", "Classes", "کلاسیں");
        a("no_classes", "There are no classes yet.\nGo back and tap Add new class.",
                "Abhi koi class nahi hai.\nWapas ja kar Nai class banao dabao.",
                "ابھی کوئی کلاس نہیں ہے۔\nواپس جا کر نئی کلاس بنائیں دبائیں۔");
        a("class_row_info", "Date: %1$s   |   Students: %2$d", "Tareekh: %1$s   |   Students: %2$d", "تاریخ: %1$s   |   طلبہ: %2$d");
        a("class_row_today", "Today: Present %1$d, Absent %2$d, Leave %3$d",
                "Aaj: Present %1$d, Absent %2$d, Chhutti %3$d",
                "آج: حاضر %1$d، غیر حاضر %2$d، رخصت %3$d");
        a("class_row_pending", "Today: attendance not marked yet", "Aaj: hazri abhi nahi lagi", "آج: حاضری ابھی نہیں لگی");
        a("add_class_title", "New class", "Nai class", "نئی کلاس");
        a("class_name_hint", "Class name (e.g. 8th, Nursery)", "Class ka naam (jaise 8th, Nursery)", "کلاس کا نام (مثلاً 8th، نرسری)");
        a("class_name_required", "Write the class name", "Class ka naam likho", "کلاس کا نام لکھیں");
        a("class_exists", "This class already exists", "Ye class pehle se maujood hai", "یہ کلاس پہلے سے موجود ہے");

        // ----- Class ka menu -----
        a("btn_register", "Attendance register", "Hazri register", "حاضری رجسٹر");
        a("btn_students", "Students (add / edit)", "Students (add / edit)", "طلبہ (شامل / ترمیم)");
        a("btn_student_report", "Student report", "Student ki report", "طالب علم کی رپورٹ");
        a("btn_monthly", "Monthly report", "Mahine ki report", "ماہانہ رپورٹ");
        a("btn_rename_class", "Rename class", "Class ka naam badlo", "کلاس کا نام بدلیں");
        a("btn_delete_class", "Delete class", "Class delete karo", "کلاس حذف کریں");
        a("class_info", "Students: %1$d   |   Date: %2$s", "Students: %1$d   |   Tareekh: %2$s", "طلبہ: %1$d   |   تاریخ: %2$s");
        a("confirm_delete_class", "Delete class %1$s? Its %2$d students and all their attendance will be erased.",
                "Class %1$s delete karni hai? Is ke %2$d students aur saari hazri mit jayegi.",
                "کلاس %1$s حذف کریں؟ اس کے %2$d طلبہ اور ساری حاضری مٹ جائے گی۔");

        // ----- Students -----
        a("students_title", "Students", "Students", "طلبہ");
        a("add_student", "+ Add student", "+ Naya student", "+ نیا طالب علم");
        a("edit_student", "Edit student", "Student edit karo", "طالب علم میں ترمیم");
        a("f_name", "Student name *", "Student ka naam *", "طالب علم کا نام *");
        a("f_father", "Father's name", "Walid ka naam", "والد کا نام");
        a("f_roll", "Roll number", "Roll number", "رول نمبر");
        a("f_adm", "Admission number", "Admission number", "داخلہ نمبر");
        a("f_phone", "Parent's phone (03001234567)", "Parent ka number (03001234567)", "والدین کا نمبر (03001234567)");
        a("f_address", "Address", "Pata", "پتہ");
        a("name_required", "Write the name", "Naam likho", "نام لکھیں");
        a("no_students", "There are no students in this class yet.", "Is class mein abhi koi student nahi hai.", "اس کلاس میں ابھی کوئی طالب علم نہیں ہے۔");
        a("confirm_delete_student", "Delete %1$s? Their attendance will also be erased.",
                "%1$s ko delete karna hai? Is ki hazri bhi mit jayegi.",
                "%1$s کو حذف کریں؟ اس کی حاضری بھی مٹ جائے گی۔");
        a("hint_long_press", "Tap = edit, long press = delete", "Dabao = edit, lamba dabao = delete", "دبائیں = ترمیم، دیر تک دبائیں = حذف");
        a("no_phone", "no number", "number nahi", "نمبر نہیں");
        a("parent_label", "Parent: %s", "Parent: %s", "والدین: %s");
        a("father_label", "Father: %s", "Walid: %s", "والد: %s");

        // ----- Register -----
        a("register_title", "Register: %s", "Register: %s", "رجسٹر: %s");
        a("teacher_hint", "Teacher name (who is marking)", "Teacher ka naam (jo hazri laga raha hai)", "استاد کا نام (جو حاضری لگا رہا ہے)");
        a("teacher_required", "First write the teacher's name", "Pehle teacher ka naam likho", "پہلے استاد کا نام لکھیں");
        a("btn_prev", "Previous", "Pichla", "پچھلا");
        a("btn_next", "Next", "Agla", "اگلا");
        a("btn_present", "Present", "Present", "حاضر");
        a("btn_absent", "Absent", "Absent", "غیر حاضر");
        a("btn_leave", "Leave", "Chhutti", "رخصت");
        a("pos_of", "%1$d / %2$d", "%1$d / %2$d", "%1$d / %2$d");
        a("marked_by", "Marked by: %s", "Hazri lagayi: %s", "حاضری لگائی: %s");
        a("future_date", "Attendance cannot be marked for a future date",
                "Aane wali tareekh ki hazri nahi lag sakti", "آنے والی تاریخ کی حاضری نہیں لگ سکتی");
        a("done_title", "Attendance complete", "Hazri mukammal", "حاضری مکمل");
        a("done_pending", "Some students are still not marked: %d", "Kuch students ki hazri baqi hai: %d", "کچھ طلبہ کی حاضری باقی ہے: %d");
        a("btn_send_absent", "Message parents of absent students", "Absent walon ke parents ko message bhejo", "غیر حاضر طلبہ کے والدین کو پیغام بھیجیں");
        a("absent_dialog_hint", "Tap a name = WhatsApp, long press = SMS", "Naam dabao = WhatsApp, lamba dabao = SMS", "نام دبائیں = واٹس ایپ، دیر تک دبائیں = ایس ایم ایس");
        a("absent_count_title", "%d absent students", "%d bachche ghair haazir", "%d طلبہ غیر حاضر");
        a("no_number", "This student has no parent number", "Is student ke parent ka number nahi hai", "اس طالب علم کے والدین کا نمبر نہیں ہے");
        a("no_whatsapp", "WhatsApp was not found", "WhatsApp nahi mila", "واٹس ایپ نہیں ملا");
        a("no_sms", "No SMS app was found", "SMS app nahi mili", "ایس ایم ایس ایپ نہیں ملی");
        a("msg_absent", "Assalam o Alaikum. Your child %1$s is absent from school today (%2$s). - %3$s",
                "Assalam o Alaikum. Aap ka bachcha/bachchi %1$s aaj (%2$s) school mein ghair haazir hai. - %3$s",
                "السلام علیکم۔ آپ کا بچہ/بچی %1$s آج (%2$s) اسکول میں غیر حاضر ہے۔ - %3$s");

        // ----- Student ki report -----
        a("pick_student_title", "Choose a student", "Student chuno", "طالب علم منتخب کریں");
        a("search_title", "Search student", "Student dhoondo", "طالب علم تلاش کریں");
        a("search_hint", "Name, roll no, admission no...", "Naam, roll no, admission no...", "نام، رول نمبر، داخلہ نمبر...");
        a("no_results", "No student found", "Koi student nahi mila", "کوئی طالب علم نہیں ملا");
        a("result_row", "%1$s  (Class %2$s)", "%1$s  (Class %2$s)", "%1$s  (کلاس %2$s)");
        a("report_title", "Student report", "Student ki report", "طالب علم کی رپورٹ");
        a("range_this_month", "This month", "Is mahine", "اس مہینے");
        a("range_last_month", "Last month", "Pichla mahina", "پچھلا مہینہ");
        a("range_all", "All records", "Saari hazri", "ساری حاضری");
        a("stats_line", "Present: %1$d   Absent: %2$d   Leave: %3$d\nDays marked: %4$d   Attendance: %5$d%%",
                "Present: %1$d   Absent: %2$d   Chhutti: %3$d\nKul din (hazri lagi): %4$d   Hazri: %5$d%%",
                "حاضر: %1$d   غیر حاضر: %2$d   رخصت: %3$d\nکل دن (حاضری لگی): %4$d   حاضری: %5$d%%");
        a("rec_absent_dates", "Absent dates:", "Absent ki tareekhein:", "غیر حاضری کی تاریخیں:");
        a("rec_leave_dates", "Leave dates:", "Chhutti ki tareekhein:", "رخصت کی تاریخیں:");
        a("rec_none", "None", "Koi nahi", "کوئی نہیں");
        a("rec_detail", "Full record:", "Poora record:", "مکمل ریکارڈ:");
        a("rec_by", "by %s", "%s ne lagayi", "%s نے لگائی");
        a("no_records", "No attendance was marked in this period.", "Is muddat ki koi hazri nahi lagi.", "اس مدت کی کوئی حاضری نہیں لگی۔");
        a("btn_send_wa", "Send report as text on WhatsApp", "Report text mein WhatsApp par bhejo", "رپورٹ ٹیکسٹ میں واٹس ایپ پر بھیجیں");
        a("btn_send_pdf", "Make PDF and share", "PDF banao aur bhejo", "پی ڈی ایف بنائیں اور بھیجیں");
        a("pdf_failed", "The PDF could not be made", "PDF nahi ban saki", "پی ڈی ایف نہیں بن سکی");
        a("pdf_title", "Attendance Report", "Hazri ki Report", "حاضری کی رپورٹ");
        a("wa_report_head", "Assalam o Alaikum. Attendance report", "Assalam o Alaikum. Hazri ki report", "السلام علیکم۔ حاضری کی رپورٹ");
        a("rpt_student", "Student: %s", "Student: %s", "طالب علم: %s");
        a("rpt_class", "Class: %s", "Class: %s", "کلاس: %s");
        a("rpt_period", "Period: %s", "Muddat: %s", "مدت: %s");

        // ----- Mahine ki report -----
        a("monthly_title", "Monthly report", "Mahine ki report", "ماہانہ رپورٹ");
        a("monthly_pdf_title", "Monthly Attendance Report", "Mahine ki Hazri Report", "ماہانہ حاضری رپورٹ");
        a("monthly_row", "%1$s. %2$s  -  P: %3$d   A: %4$d   L: %5$d   (%6$d%%)",
                "%1$s. %2$s  -  P: %3$d   A: %4$d   L: %5$d   (%6$d%%)",
                "%1$s. %2$s  -  ح: %3$d   غ: %4$d   ر: %5$d   (%6$d%%)");
        a("monthly_legend", "P = Present, A = Absent, L = Leave", "P = Present, A = Absent, L = Chhutti", "ح = حاضر، غ = غیر حاضر، ر = رخصت");

        // ----- Aaj ki hazri -----
        a("today_class_row", "%1$s: Present %2$d, Absent %3$d, Leave %4$d, Pending %5$d (of %6$d)",
                "%1$s: Present %2$d, Absent %3$d, Chhutti %4$d, Baqi %5$d (kul %6$d)",
                "%1$s: حاضر %2$d، غیر حاضر %3$d، رخصت %4$d، باقی %5$d (کل %6$d)");
        a("total_students", "Total students: %d", "Kul students: %d", "کل طلبہ: %d");

        // ----- Setting -----
        a("set_title", "Settings", "Setting", "سیٹنگ");
        a("set_language", "Language", "Zaban", "زبان");
        a("set_language_current", "Language: %s", "Zaban: %s", "زبان: %s");
        a("lang_en", "English", "English", "English");
        a("lang_ru", "Roman Urdu", "Roman Urdu", "Roman Urdu");
        a("lang_ur", "اردو", "اردو", "اردو");
        a("set_school", "School name and logo", "School ka naam aur logo", "اسکول کا نام اور لوگو");
        a("set_teacher", "Default teacher name", "Default teacher ka naam", "طے شدہ استاد کا نام");
        a("teacher_dialog_title", "Default teacher name", "Default teacher ka naam", "طے شدہ استاد کا نام");
        a("set_pin", "PIN lock", "PIN lock", "پن لاک");
        a("set_pin_on", "PIN lock (ON)", "PIN lock (ON)", "پن لاک (آن)");
        a("pin_new", "Enter a new 4-digit PIN", "Naya 4 number ka PIN likho", "نیا 4 ہندسوں کا پن لکھیں");
        a("pin_confirm", "Write the PIN again", "PIN dobara likho", "پن دوبارہ لکھیں");
        a("pin_mismatch", "The PINs do not match", "PIN aapas mein nahi milte", "پن آپس میں نہیں ملتے");
        a("pin_len", "The PIN must be exactly 4 digits", "PIN poore 4 number ka hona chahiye", "پن پورے 4 ہندسوں کا ہونا چاہیے");
        a("pin_enter", "Enter PIN", "PIN likho", "پن لکھیں");
        a("pin_wrong", "Wrong PIN", "Ghalat PIN", "غلط پن");
        a("pin_set_done", "PIN is now on", "PIN lag gaya", "پن لگ گیا");
        a("pin_removed", "PIN removed", "PIN hata diya", "پن ہٹا دیا گیا");
        a("pin_change", "Change PIN", "PIN badlo", "پن بدلیں");
        a("pin_remove", "Remove PIN", "PIN hatao", "پن ہٹائیں");
        a("pin_lock_now", "Lock now", "Abhi lock karo", "ابھی لاک کریں");
        a("pin_forgot", "Forgot PIN?", "PIN bhool gaye?", "پن بھول گئے؟");
        a("pin_forgot_msg", "Type the school name exactly as it is saved to remove the PIN.",
                "PIN hatane ke liye school ka naam bilkul waisa likho jaisa save hai.",
                "پن ہٹانے کے لیے اسکول کا نام بالکل ویسا لکھیں جیسا محفوظ ہے۔");
        a("pin_forgot_no_school", "No school name is saved, so the PIN cannot be removed this way.",
                "School ka naam save nahi hai, is liye PIN is tareeqe se nahi hat sakta.",
                "اسکول کا نام محفوظ نہیں ہے، اس لیے پن اس طریقے سے نہیں ہٹ سکتا۔");
        a("pin_warn", "If you forget the PIN, you will need the school name to remove it.",
                "Agar PIN bhool gaye to usay hatane ke liye school ka naam chahiye hoga.",
                "اگر پن بھول گئے تو اسے ہٹانے کے لیے اسکول کا نام چاہیے ہوگا۔");
        a("set_backup", "Make backup (save to phone)", "Backup banao (phone mein save)", "بیک اپ بنائیں (فون میں محفوظ)");
        a("set_restore", "Restore from backup", "Backup wapas lo (import)", "بیک اپ واپس لیں (امپورٹ)");
        a("backup_done", "Backup saved", "Backup save ho gaya", "بیک اپ محفوظ ہو گیا");
        a("backup_done_msg", "The backup file is saved. Keep another copy on WhatsApp or Google Drive too.",
                "Backup file save ho gayi. Ek copy WhatsApp ya Google Drive par bhi rakh lo.",
                "بیک اپ فائل محفوظ ہو گئی۔ ایک کاپی واٹس ایپ یا گوگل ڈرائیو پر بھی رکھ لیں۔");
        a("backup_failed", "Backup failed: %s", "Backup nahi bana: %s", "بیک اپ نہیں بنا: %s");
        a("restore_how", "How do you want to restore?", "Kaise wapas lena hai?", "کیسے واپس لینا ہے؟");
        a("restore_replace", "Erase current data and use the backup", "Maujooda data mita kar backup wala lo", "موجودہ ڈیٹا مٹا کر بیک اپ والا لیں");
        a("restore_merge", "Add the backup to the current data", "Backup ko maujooda data ke saath jod do", "بیک اپ کو موجودہ ڈیٹا کے ساتھ جوڑیں");
        a("restore_confirm_replace", "All current data will be erased and replaced by the backup. Continue?",
                "Maujooda saara data mit jayega aur backup wala aa jayega. Aage barhein?",
                "موجودہ سارا ڈیٹا مٹ جائے گا اور بیک اپ والا آ جائے گا۔ آگے بڑھیں؟");
        a("restore_done", "Restored: %1$d classes, %2$d students, %3$d attendance records, %4$d teachers",
                "Wapas aa gaya: %1$d classes, %2$d students, %3$d hazri ke record, %4$d teachers",
                "واپس آ گیا: %1$d کلاسیں، %2$d طلبہ، %3$d حاضری ریکارڈ، %4$d اساتذہ");
        a("restore_bad", "This is not a School Hazri backup file", "Ye School Hazri ki backup file nahi hai", "یہ اسکول حاضری کی بیک اپ فائل نہیں ہے");
        a("restore_failed", "Restore failed: %s", "Wapas nahi aa saka: %s", "واپس نہیں آ سکا: %s");
        a("set_reset", "Delete all data", "Poora data mita do", "سارا ڈیٹا مٹا دیں");
        a("reset_confirm1", "Delete ALL classes, students and attendance?", "SAARI classes, students aur hazri mita deni hai?", "تمام کلاسیں، طلبہ اور حاضری مٹا دیں؟");
        a("reset_confirm2", "This cannot be undone. Make a backup first. Delete everything?",
                "Ye wapas nahi ho sakta. Pehle backup bana lo. Sab kuch mita dun?",
                "یہ واپس نہیں ہو سکتا۔ پہلے بیک اپ بنا لیں۔ سب کچھ مٹا دیں؟");
        a("reset_done", "All data deleted", "Saara data mit gaya", "سارا ڈیٹا مٹ گیا");
        a("about_text", "School Hazri v3.0 (Part 3)\nAll data is stored inside this app on your phone.",
                "School Hazri v3.0 (Hissa 3)\nSaara data is app ke andar aap ke phone mein save hota hai.",
                "اسکول حاضری v3.0 (حصہ 3)\nسارا ڈیٹا اس ایپ کے اندر آپ کے فون میں محفوظ ہوتا ہے۔");


        // ===== Hissa 2: neeche ki tab bar =====
        a("tab_home", "Home", "Home", "ہوم");
        a("tab_hazri", "Attendance", "Hazri", "حاضری");
        a("tab_classes", "Classes", "Classes", "کلاسیں");
        a("tab_settings", "Settings", "Setting", "سیٹنگ");
        a("home_school_hint", "School name is not set. Tap here to open Settings and write it.",
                "School ka naam abhi nahi likha. Yahan dabao, Setting kholo aur naam likho.",
                "اسکول کا نام ابھی نہیں لکھا۔ یہاں دبائیں، سیٹنگ کھولیں اور نام لکھیں۔");
        a("home_tap_hint", "Use the buttons at the bottom: Attendance, Classes, Settings.",
                "Neeche ke buttons use karo: Hazri, Classes, Setting.",
                "نیچے کے بٹن استعمال کریں: حاضری، کلاسیں، سیٹنگ۔");
        a("crash_title", "The app closed unexpectedly last time", "Pichli baar app achanak band ho gayi thi",
                "پچھلی بار ایپ اچانک بند ہو گئی تھی");
        a("crash_msg", "The error was saved. Open the error report so you can send it to the developer?",
                "Error save ho gaya hai. Error report kholein taake developer ko bhej sakein?",
                "خرابی محفوظ ہو گئی ہے۔ ایرر رپورٹ کھولیں تاکہ ڈویلپر کو بھیج سکیں؟");
        a("crash_open", "Open report", "Report kholo", "رپورٹ کھولیں");

        // ===== Hazri tab =====
        a("btn_teacher_att", "Teachers' attendance", "Teachers ki hazri", "اساتذہ کی حاضری");
        a("btn_period_check", "Period check", "Period check", "پیریڈ چیک");
        a("class_btn", "%1$s\nPresent %2$d  Absent %3$d  Leave %4$d\nPending %5$d",
                "%1$s\nPresent %2$d  Absent %3$d  Chhutti %4$d\nBaqi %5$d",
                "%1$s\nحاضر %2$d  غیر حاضر %3$d  رخصت %4$d\nباقی %5$d");
        a("class_btn_empty", "%1$s\nNo students", "%1$s\nStudent nahi hain", "%1$s\nکوئی طالب علم نہیں");
        a("tag_period", "(Period-wise)", "(Period-wise)", "(پیریڈ وار)");

        // ===== Class ka tareeqa aur timetable =====
        a("btn_mode", "Attendance type: %s", "Hazri ka tareeqa: %s", "حاضری کا طریقہ: %s");
        a("mode_title", "Attendance type", "Hazri ka tareeqa", "حاضری کا طریقہ");
        a("mode_daily", "Daily (once a day)", "Roz ki (din mein ek dafa)", "روزانہ (دن میں ایک بار)");
        a("mode_period", "Period-wise (every period)", "Period-wise (har period mein)", "پیریڈ وار (ہر پیریڈ میں)");
        a("mode_warn", "Changed. Reports count both kinds of records, so change it at the start of a term.",
                "Badal gaya. Report dono tarah ke record gintii hai, isliye term ke shuru mein badlo.",
                "تبدیل ہو گیا۔ رپورٹ دونوں طرح کے ریکارڈ گنتی ہے، اس لیے ٹرم کے شروع میں بدلیں۔");
        a("btn_timetable", "Timetable of this class", "Is class ka timetable", "اس کلاس کا ٹائم ٹیبل");

        // ===== Teachers =====
        a("teachers_title", "Teachers", "Teachers", "اساتذہ");
        a("btn_add_teacher", "Add teacher", "Naya teacher", "نیا استاد");
        a("no_teachers", "No teachers yet. Tap Add teacher.", "Abhi koi teacher nahi. Naya teacher dabao.",
                "ابھی کوئی استاد نہیں۔ نیا استاد دبائیں۔");
        a("t_name_hint", "Teacher name", "Teacher ka naam", "استاد کا نام");
        a("t_subject_hint", "Subject (optional)", "Subject (zaroori nahi)", "مضمون (ضروری نہیں)");
        a("t_phone_hint", "Phone number (optional)", "Phone number (zaroori nahi)", "فون نمبر (ضروری نہیں)");
        a("t_add_title", "New teacher", "Naya teacher", "نیا استاد");
        a("t_edit_title", "Edit teacher", "Teacher badlo", "استاد کی ترمیم");
        a("t_name_required", "Please write the name", "Naam likho", "نام لکھیں");
        a("t_exists", "A teacher with this name already exists", "Is naam ka teacher pehle se maujood hai",
                "اس نام کا استاد پہلے سے موجود ہے");
        a("t_confirm_delete", "Delete %s? Their timetable boxes will become empty.",
                "%s ko delete karna hai? Timetable mein unke khane khali ho jayenge.",
                "%s کو حذف کریں؟ ٹائم ٹیبل میں ان کے خانے خالی ہو جائیں گے۔");
        a("teacher_pick_title", "Choose teacher", "Teacher chuno", "استاد چنیں");
        a("teacher_pick_none", "No teacher", "Koi teacher nahi", "کوئی استاد نہیں");
        a("teacher_pick_empty", "Add teachers first (Settings > Teachers)",
                "Pehle teachers add karo (Setting > Teachers)", "پہلے اساتذہ شامل کریں (سیٹنگ > اساتذہ)");
        a("btn_choose", "Choose", "Chuno", "چنیں");

        // ===== Teacher ki hazri =====
        a("tatt_title", "Teachers' attendance", "Teachers ki hazri", "اساتذہ کی حاضری");
        a("tatt_mark_all", "Mark all present", "Sab ko present karo", "سب کو حاضر کریں");
        a("tatt_clear", "Clear", "Saaf karo", "صاف کریں");
        a("tatt_summary", "Present %1$d, Absent %2$d, Leave %3$d, Not marked %4$d",
                "Present %1$d, Absent %2$d, Chhutti %3$d, Baqi %4$d",
                "حاضر %1$d، غیر حاضر %2$d، رخصت %3$d، باقی %4$d");
        a("tatt_need_sub", "Substitute needed for:", "In ke periods ke liye substitute chahiye:",
                "ان کے پیریڈز کے لیے متبادل استاد چاہیے:");
        a("tatt_need_line", "%1$s: %2$s", "%1$s: %2$s", "%1$s: %2$s");
        a("tatt_period_item", "P%1$d (%2$s)", "P%1$d (%2$s)", "P%1$d (%2$s)");

        // ===== Period check =====
        a("pc_title", "Period check", "Period check", "پیریڈ چیک");
        a("pc_empty", "No periods for this day. Set up the timetable in Settings > Timetable.",
                "Is din ka koi period nahi. Setting > Timetable mein timetable banao.",
                "اس دن کا کوئی پیریڈ نہیں۔ سیٹنگ > ٹائم ٹیبل میں ٹائم ٹیبل بنائیں۔");
        a("pc_line1", "%1$s  -  Period %2$d  -  %3$s", "%1$s  -  Period %2$d  -  %3$s",
                "%1$s  -  پیریڈ %2$d  -  %3$s");
        a("pc_extra", "(not in timetable)", "(timetable mein nahi)", "(ٹائم ٹیبل میں نہیں)");
        a("pc_subst", "Substitute: %1$s (scheduled: %2$s)", "Substitute: %1$s (timetable mein: %2$s)",
                "متبادل استاد: %1$s (ٹائم ٹیبل میں: %2$s)");
        a("pc_taken", "Taken by %1$s  (%2$d students marked)", "%1$s ne liya  (%2$d bachchon ki hazri lagi)",
                "%1$s نے لیا  (%2$d طلبہ کی حاضری لگی)");
        a("pc_not_marked", "Attendance not marked", "Hazri nahi lagi", "حاضری نہیں لگی");
        a("pc_sched", "Scheduled: %s", "Timetable mein: %s", "ٹائم ٹیبل میں: %s");
        a("pc_summary", "%1$d periods: %2$d taken, %3$d not marked, %4$d substitute",
                "%1$d periods: %2$d liye, %3$d ki hazri nahi lagi, %4$d substitute",
                "%1$d پیریڈز: %2$d لیے گئے، %3$d کی حاضری نہیں لگی، %4$d متبادل");

        // ===== Timetable =====
        a("tt_title", "Timetable", "Timetable", "ٹائم ٹیبل");
        a("tt_no_classes", "Add a class first (Classes tab).", "Pehle class banao (Classes tab mein).",
                "پہلے کلاس بنائیں (کلاسیں ٹیب میں)۔");
        a("tt_hint", "Tap a box to set the subject and teacher.", "Khana dabao aur subject aur teacher chuno.",
                "خانہ دبائیں اور مضمون اور استاد چنیں۔");
        a("tt_pick_class", "Choose class", "Class chuno", "کلاس چنیں");
        a("tt_class_btn", "Class: %s  (tap to change)", "Class: %s  (badalne ke liye dabao)",
                "کلاس: %s  (بدلنے کے لیے دبائیں)");
        a("tt_subject_hint", "Subject", "Subject", "مضمون");
        a("tt_pick_teacher", "Choose teacher", "Teacher chuno", "استاد چنیں");
        a("tt_cell_title", "%1$s - Period %2$d", "%1$s - Period %2$d", "%1$s - پیریڈ %2$d");
        a("tt_clear", "Clear box", "Khana khali karo", "خانہ خالی کریں");

        // ===== Register mein period =====
        a("period_label", "Period %d", "Period %d", "پیریڈ %d");
        a("period_dialog_title", "Choose period", "Period chuno", "پیریڈ چنیں");
        a("reg_sched", "Timetable: %1$s - %2$s", "Timetable mein: %1$s - %2$s", "ٹائم ٹیبل میں: %1$s - %2$s");
        a("sched_none", "This period is not in the timetable", "Ye period timetable mein nahi hai",
                "یہ پیریڈ ٹائم ٹیبل میں نہیں ہے");
        a("substitute_warn", "Substitute teacher (timetable: %s)", "Substitute teacher (timetable mein: %s)",
                "متبادل استاد (ٹائم ٹیبل میں: %s)");

        // ===== Setting: nai cheezein =====
        a("set_teachers", "Teachers", "Teachers", "اساتذہ");
        a("set_timetable", "Timetable (periods)", "Timetable (periods)", "ٹائم ٹیبل (پیریڈز)");
        a("set_periods", "Periods per day: %d", "Roz ke periods: %d", "روزانہ پیریڈز: %d");
        a("periods_title", "Periods per day", "Roz ke periods", "روزانہ پیریڈز");
        a("periods_hint", "Number from 1 to 12", "1 se 12 tak number", "1 سے 12 تک نمبر");
        a("periods_invalid", "Write a number from 1 to 12", "1 se 12 ke beech number likho",
                "1 سے 12 کے درمیان نمبر لکھیں");
        a("set_errors", "Error report (%d)", "Error report (%d)", "ایرر رپورٹ (%d)");

        // ===== Error report =====
        a("err_title", "Error report", "Error report", "ایرر رپورٹ");
        a("err_copy", "Copy", "Copy karo", "کاپی کریں");
        a("err_copied", "Copied", "Copy ho gaya", "کاپی ہو گیا");
        a("err_clear", "Clear", "Saaf karo", "صاف کریں");
        a("err_clear_confirm", "Delete all saved errors?", "Saare save kiye hue error mita dun?",
                "محفوظ شدہ تمام ایرر مٹا دیں؟");
        a("err_empty", "No errors recorded. All good.", "Koi error record nahi hua. Sab theek hai.",
                "کوئی ایرر ریکارڈ نہیں ہوا۔ سب ٹھیک ہے۔");
        a("err_hint", "%d errors saved. Tap Share and send this to the developer.",
                "%d error save hue hain. Share dabao aur developer ko bhej do.",
                "%d ایرر محفوظ ہیں۔ شیئر دبائیں اور ڈویلپر کو بھیج دیں۔");
        a("err_hint_none", "Any problem in the app (crash or failed backup) is recorded here.",
                "App mein koi bhi masla (crash ya backup ka error) yahan likha jata hai.",
                "ایپ میں کوئی بھی مسئلہ (کریش یا بیک اپ کی خرابی) یہاں لکھا جاتا ہے۔");

        LangExtra.load();

        // ===== Hissa 3: Fees =====
        a("tab_fees", "Fees", "Fees", "فیس");
        a("fees_home_title", "Fees", "Fees", "فیس");
        a("fees_home_line", "Received this month: %1$s\nTotal pending: %2$s",
                "Is mahine wasool: %1$s\nKul baqaya: %2$s", "اس مہینے وصول: %1$s\nکل بقایا: %2$s");
        a("fees_header", "Received this month: %1$s\nTotal pending: %2$s",
                "Is mahine wasool: %1$s\nKul baqaya: %2$s", "اس مہینے وصول: %1$s\nکل بقایا: %2$s");
        a("btn_notices", "Notices / Date sheet", "Notices / Date sheet", "نوٹس / ڈیٹ شیٹ");
        a("fee_btn_none", "%1$s\nFees not made yet\nMonthly fee: %2$s",
                "%1$s\nFees abhi nahi bani\nMahana fee: %2$s", "%1$s\nفیس ابھی نہیں بنی\nماہانہ فیس: %2$s");
        a("fee_btn_clear", "%1$s\nAll paid", "%1$s\nSab ne de di", "%1$s\nسب نے ادا کر دی");
        a("fee_btn_due", "%1$s\nPending %2$s\n%3$d students", "%1$s\nBaqaya %2$s\n%3$d bachche",
                "%1$s\nبقایا %2$s\n%3$d بچے");
        a("class_fees_title", "Fees - %s", "Fees - %s", "فیس - %s");
        a("class_fees_header", "%1$d students\nCharged: %2$s   Paid: %3$s\nPending: %4$s",
                "%1$d bachche\nKul fees: %2$s   Jama: %3$s\nBaqaya: %4$s",
                "%1$d بچے\nکل فیس: %2$s   جمع: %3$s\nبقایا: %4$s");
        a("btn_set_class_fee", "Class fee: %s", "Class ki fee: %s", "کلاس کی فیس: %s");
        a("btn_generate_fees", "Make monthly fees", "Mahine ki fees banao", "مہینے کی فیس بنائیں");
        a("btn_fee_reminders", "Reminders (unpaid)", "Yaad dahani (baqaya walay)", "یاد دہانی (بقایا والے)");
        a("btn_fee_report", "Class fee report (PDF)", "Class ki fees report (PDF)", "کلاس فیس رپورٹ (PDF)");
        a("fee_no_charges", "No fee made yet", "Abhi fees nahi bani", "ابھی فیس نہیں بنی");
        a("fee_due_line", "Pending: %s", "Baqaya: %s", "بقایا: %s");
        a("fee_advance_line", "Paid in advance: %s", "Pehle se jama: %s", "پیشگی جمع: %s");
        a("fee_clear", "All paid", "Sab ada", "سب ادا");
        a("fee_amount_hint", "Amount (Rs)", "Raqam (Rs)", "رقم (Rs)");
        a("set_class_fee_title", "Monthly fee of this class", "Is class ki mahana fee", "اس کلاس کی ماہانہ فیس");
        a("fee_amount_invalid", "Write a correct amount", "Sahi raqam likho", "صحیح رقم لکھیں");
        a("generate_title", "Make fees for which month?", "Kis mahine ki fees banani hai?",
                "کس مہینے کی فیس بنانی ہے؟");
        a("fee_monthly_title", "Monthly fee - %s", "Mahana fee - %s", "ماہانہ فیس - %s");
        a("fee_set_first", "First set the class fee (or a student's own fee)",
                "Pehle class ki fee likho (ya kisi bachche ki alag fee)",
                "پہلے کلاس کی فیس لکھیں (یا کسی بچے کی الگ فیس)");
        a("fee_already", "%s fees were already made", "%s ki fees pehle se bani hui hain",
                "%s کی فیس پہلے سے بنی ہوئی ہے");
        a("fee_generated", "%1$d fees made for %2$s", "%2$s ki %1$d fees ban gayi", "%2$s کی %1$d فیسیں بن گئیں");
        a("fee_remind_msg", "Fee reminder: %1$s has a pending fee of %2$s. Please pay as soon as possible. Thank you.",
                "Fees ki yaad dahani: %1$s ki %2$s fees baqaya hai. Meherbani karke jald ada karein. Shukriya.",
                "فیس کی یاد دہانی: %1$s کی %2$s فیس بقایا ہے۔ براہ کرم جلد ادا کریں۔ شکریہ۔");
        a("fee_remind_title", "Fee reminders (%d)", "Fees ki yaad dahani (%d)", "فیس کی یاد دہانی (%d)");
        a("fee_no_dues", "No pending fees", "Koi baqaya nahi", "کوئی بقایا نہیں");
        a("fee_report_title", "Fee report - %s", "Fees report - %s", "فیس رپورٹ - %s");
        a("fee_report_line", "Fee %1$s, Paid %2$s, Pending %3$s", "Fees %1$s, Jama %2$s, Baqaya %3$s",
                "فیس %1$s، جمع %2$s، بقایا %3$s");
        a("fee_ledger_empty", "No fee entries yet", "Abhi fees ka koi record nahi", "ابھی فیس کا کوئی ریکارڈ نہیں");
        a("btn_receive_payment", "Receive payment", "Payment lo", "ادائیگی وصول کریں");
        a("btn_add_charge", "Add charge", "Alag charge lagao", "الگ چارج لگائیں");
        a("btn_concession", "Student's own monthly fee", "Is bachche ki alag mahana fee",
                "اس بچے کی الگ ماہانہ فیس");
        a("btn_fee_remind_one", "Send reminder", "Yaad dahani bhejo", "یاد دہانی بھیجیں");
        a("fee_info_class", "Class: %s", "Class: %s", "کلاس: %s");
        a("fee_info_monthly", "Monthly fee: %s", "Mahana fee: %s", "ماہانہ فیس: %s");
        a("fee_concession_tag", "(own fee)", "(alag fee)", "(الگ فیس)");
        a("fee_info_totals", "Total charged: %1$s   Paid: %2$s", "Kul fees: %1$s   Jama: %2$s",
                "کل فیس: %1$s   جمع: %2$s");
        a("fee_row_payment", "Payment (Receipt No. %d)", "Jama (Raseed No. %d)", "جمع (رسید نمبر %d)");
        a("fee_note_hint", "Note (optional)", "Note (zaroori nahi)", "نوٹ (ضروری نہیں)");
        a("receipt_pdf", "Receipt (PDF)", "Raseed (PDF)", "رسید (PDF)");
        a("receipt_whatsapp", "Receipt on WhatsApp", "Raseed WhatsApp par", "رسید واٹس ایپ پر");
        a("receipt_title", "Receipt No. %d", "Raseed No. %d", "رسید نمبر %d");
        a("receipt_heading", "FEE RECEIPT", "FEES KI RASEED", "فیس کی رسید");
        a("receipt_no", "Receipt No: %d", "Raseed No: %d", "رسید نمبر: %d");
        a("receipt_date", "Date: %s", "Tareekh: %s", "تاریخ: %s");
        a("receipt_student", "Student: %s", "Bachcha: %s", "طالب علم: %s");
        a("receipt_father", "Father: %s", "Walid: %s", "والد: %s");
        a("receipt_class", "Class: %s", "Class: %s", "کلاس: %s");
        a("receipt_amount", "Amount received: %s", "Wasool raqam: %s", "وصول شدہ رقم: %s");
        a("receipt_note", "Note: %s", "Note: %s", "نوٹ: %s");
        a("receipt_balance", "Balance remaining: %s", "Baqaya raqam: %s", "باقی رقم: %s");
        a("receipt_clear", "No balance remaining", "Koi baqaya nahi", "کوئی بقایا نہیں");
        a("receipt_by", "Received by: %s", "Wasool karne wala: %s", "وصول کرنے والا: %s");
        a("receipt_thanks", "Thank you", "Shukriya", "شکریہ");
        a("fee_confirm_del_payment", "Delete receipt No. %1$d (%2$s)?", "Raseed No. %1$d (%2$s) mita dun?",
                "رسید نمبر %1$d (%2$s) مٹا دیں؟");
        a("fee_confirm_del_charge", "Delete %1$s (%2$s)?", "%1$s (%2$s) mita dun?", "%1$s (%2$s) مٹا دیں؟");
        a("fee_charge_title_hint", "Charge name (e.g. Exam fee)", "Charge ka naam (jaise Imtehan fee)",
                "چارج کا نام (جیسے امتحان فیس)");
        a("fee_charge_invalid", "Write the name and a correct amount", "Naam aur sahi raqam likho",
                "نام اور صحیح رقم لکھیں");
        a("fee_concession_hint", "Fee per month (class fee: %s)", "Mahana fee (class ki fee: %s)",
                "ماہانہ فیس (کلاس کی فیس: %s)");
        a("fee_concession_msg", "Leave empty to use the class fee. Applies to fees made from now on.",
                "Khali chhodo to class ki fee lagegi. Ye aainda banne wali fees par lagega.",
                "خالی چھوڑیں تو کلاس کی فیس لگے گی۔ یہ آئندہ بننے والی فیسوں پر لگے گی۔");

        // ===== Hissa 3: Notices =====
        a("notices_title", "Notices", "Notices", "نوٹس");
        a("btn_new_notice", "New notice / date sheet", "Naya notice / date sheet", "نیا نوٹس / ڈیٹ شیٹ");
        a("no_notices", "No notices yet", "Abhi koi notice nahi", "ابھی کوئی نوٹس نہیں");
        a("kind_notice", "Notice", "Notice", "نوٹس");
        a("kind_datesheet", "Date sheet", "Date sheet", "ڈیٹ شیٹ");
        a("kind_paper", "Paper / test", "Paper / test", "پیپر / ٹیسٹ");
        a("notice_for_all", "For all classes", "Sab classes ke liye", "تمام کلاسوں کے لیے");
        a("notice_for_class", "For class: %s", "Class %s ke liye", "کلاس %s کے لیے");
        a("notice_send_parents", "Send to parents (WhatsApp)", "Parents ko bhejo (WhatsApp)",
                "والدین کو بھیجیں (واٹس ایپ)");
        a("notice_share_text", "Share text (group / broadcast)", "Text share karo (group / broadcast)",
                "ٹیکسٹ شیئر کریں (گروپ / براڈکاسٹ)");
        a("notice_share_pdf", "Share PDF", "PDF share karo", "PDF شیئر کریں");
        a("notice_skipped", "%d students have no phone number", "%d bachchon ka number nahi likha",
                "%d بچوں کا نمبر نہیں لکھا");
        a("notice_send_title", "Send to %d parents", "%d parents ko bhejo", "%d والدین کو بھیجیں");
        a("notice_confirm_delete", "Delete %s?", "%s mita dun?", "%s مٹا دیں؟");
        a("send_none", "No one to send to", "Bhejne ke liye koi nahi", "بھیجنے کے لیے کوئی نہیں");
        a("send_hint", "Tap a name to open WhatsApp with the message ready (you press Send). Long-press for SMS. A tick means done.",
                "Naam dabao to WhatsApp mein message tayyar khulega (Send aap ko dabana hai). Lamba dabao to SMS. Tick wale ho chuke.",
                "نام دبائیں تو واٹس ایپ میں پیغام تیار کھلے گا (سینڈ آپ کو دبانا ہے)۔ لمبا دبائیں تو SMS۔ ٹک والے ہو چکے۔");
        a("notice_title_hint", "Title (e.g. Paper schedule)", "Sarkhi (jaise Paper schedule)",
                "عنوان (جیسے پیپر شیڈول)");
        a("notice_body_hint", "Write the notice here", "Notice yahan likho", "نوٹس یہاں لکھیں");
        a("btn_add_paper_line", "Add a date sheet line (date, subject, time)",
                "Date sheet ki line jodo (tareekh, subject, waqt)", "ڈیٹ شیٹ کی لائن جوڑیں (تاریخ، مضمون، وقت)");
        a("notice_edit_title", "Edit notice", "Notice badlo", "نوٹس میں ترمیم");
        a("notice_new_title", "New notice", "Naya notice", "نیا نوٹس");
        a("notice_kind_btn", "Type: %s", "Qisam: %s", "قسم: %s");
        a("notice_target_btn", "%s", "%s", "%s");
        a("notice_date_btn", "Date: %s", "Tareekh: %s", "تاریخ: %s");
        a("notice_kind_title", "Type", "Qisam", "قسم");
        a("notice_target_title", "Who is it for?", "Kis ke liye?", "کس کے لیے؟");
        a("paper_subject_hint", "Subject", "Subject", "مضمون");
        a("paper_time_hint", "Time (e.g. 9:00 AM)", "Waqt (jaise 9:00 AM)", "وقت (جیسے 9:00 AM)");
        a("paper_subject_required", "Write the subject", "Subject likho", "مضمون لکھیں");
        a("notice_title_required", "Write a title", "Sarkhi likho", "عنوان لکھیں");

        // ===== Zabanon ke naam =====
        a("lang_hi", "हिन्दी (Hindi)", "हिन्दी (Hindi)", "हिन्दी (Hindi)");
        a("lang_ar", "العربية (Arabic)", "العربية (Arabic)", "العربية (Arabic)");
        a("lang_pa", "پنجابی (Punjabi)", "پنجابی (Punjabi)", "پنجابی (Punjabi)");
    }
}
