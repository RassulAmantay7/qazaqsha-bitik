package kz.bitik.keyboard;

import android.content.Context;
import android.content.SharedPreferences;

/** Пернетақта баптаулары. */
final class Prefs {
    static final String OLD = "old", YENISEI_E = "yeniseiE", ZH_AS_CH = "zhAsCh", SEPARATOR = "separator";

    private Prefs() {}

    static SharedPreferences get(Context c) {
        return c.getSharedPreferences("bitik", Context.MODE_PRIVATE);
    }

    static Bitik.Options options(Context c) {
        SharedPreferences p = get(c);
        Bitik.Options o = new Bitik.Options();
        o.old = p.getBoolean(OLD, false);
        o.yeniseiE = p.getBoolean(YENISEI_E, false);
        o.zhAsCh = p.getBoolean(ZH_AS_CH, false);
        o.separator = p.getBoolean(SEPARATOR, true);
        return o;
    }
}
