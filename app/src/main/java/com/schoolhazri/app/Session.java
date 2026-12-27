package com.schoolhazri.app;

/** App chalne ke dauran ki chhoti chhoti halatein (app band hone par reset ho jati hain). */
public final class Session {

    /** PIN lag chuka hai to: is dafa unlock hua ya nahi */
    public static boolean unlocked = false;

    /** Zaban badalne par barhta hai, taake purani screens khud naye sire se ban jayein */
    public static int langStamp = 0;

    private Session() {
    }
}
