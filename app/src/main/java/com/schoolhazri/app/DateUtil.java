package com.schoolhazri.app;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

/** Tareekh ke chhote chhote kaam. Tareekh hamesha yyyy-MM-dd (jaise 2026-12-19) mein save hoti hai. */
public final class DateUtil {

    private DateUtil() {
    }

    private static SimpleDateFormat fmt() {
        // SimpleDateFormat thread-safe nahi hota, isliye har baar naya
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US);
    }

    public static String today() {
        return fmt().format(new Date());
    }

    public static String format(Calendar c) {
        return fmt().format(c.getTime());
    }

    public static Calendar toCal(String iso) {
        Calendar c = Calendar.getInstance();
        try {
            Date d = fmt().parse(iso);
            if (d != null) {
                c.setTime(d);
            }
        } catch (ParseException ignored) {
        }
        return c;
    }

    public static String shift(String iso, int days) {
        Calendar c = toCal(iso);
        c.add(Calendar.DAY_OF_MONTH, days);
        return format(c);
    }

    /** month0: 0 = January. Wapas deta hai {pehli tareekh, aakhri tareekh}. */
    public static String[] monthRange(int year, int month0) {
        Calendar c = Calendar.getInstance();
        c.clear();
        c.set(year, month0, 1);
        String start = format(c);
        c.set(Calendar.DAY_OF_MONTH, c.getActualMaximum(Calendar.DAY_OF_MONTH));
        String end = format(c);
        return new String[]{start, end};
    }
}
