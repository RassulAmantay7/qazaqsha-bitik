package kz.bitik.keyboard;

import java.text.Normalizer;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Қазақ кирилл мәтінін көне түрік бітігіне айналдыру. Ережелері assets/index.html ішіндегімен бірдей. */
public final class Bitik {
    public static final class Options {
        /** Көне үлгі: сөз ішіндегі а/ә/е түседі, құрама таңбалар қолданылады. */
        public boolean old;
        /** Е дыбысын Енисей 𐰅 таңбасымен жазу. */
        public boolean yeniseiE;
        /** Ж дыбысын й таңбасының орнына 𐰲 таңбасымен жазу. */
        public boolean zhAsCh;
        /** Сөздерді «:» белгісімен бөлу. */
        public boolean separator = true;
    }

    private static final Map<Character, String[]> PAIR = new HashMap<>();
    private static final Map<Character, String> ONE = new HashMap<>();
    private static final Map<Character, String> VOWEL = new HashMap<>();
    private static final Map<Character, String> SPLIT = new HashMap<>();
    private static final String BACK = "аоұықғ";
    private static final String FRONT = "әеөүіэкг";
    private static final Pattern WORD =
            Pattern.compile("[а-яёәіңғүұқөһ]+", Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
    private static final Pattern GAP =
            Pattern.compile("([\\x{10C00}-\\x{10C4F}0-9])[ \\t]+(?=[\\x{10C00}-\\x{10C4F}0-9])");

    static {
        pair("бв", "𐰉", "𐰋");
        pair("д", "𐰑", "𐰓");
        pair("л", "𐰞", "𐰠");
        pair("н", "𐰣", "𐰤");
        pair("р", "𐰺", "𐰼");
        pair("с", "𐰽", "𐰾");
        pair("т", "𐱃", "𐱅");
        pair("й", "𐰖", "𐰘");
        pair("хһ", "𐰴", "𐰚");
        put(ONE, "ғ", "𐰍");
        put(ONE, "г", "𐰏");
        put(ONE, "қ", "𐰴");
        put(ONE, "к", "𐰚");
        put(ONE, "м", "𐰢");
        put(ONE, "ң", "𐰭");
        put(ONE, "пф", "𐰯");
        put(ONE, "з", "𐰔");
        put(ONE, "ш", "𐱁");
        put(ONE, "ч", "𐰲");
        put(VOWEL, "аеэ", "𐰀");
        put(VOWEL, "ә", "𐰁");
        put(VOWEL, "ыіи", "𐰃");
        put(VOWEL, "оұ", "𐰆");
        put(VOWEL, "өү", "𐰇");
        put(SPLIT, "я", "йа");
        put(SPLIT, "ё", "йо");
        put(SPLIT, "ю", "йу");
        put(SPLIT, "щ", "ш");
        put(SPLIT, "ц", "тс");
        put(SPLIT, "ьъ", "");
    }

    private Bitik() {}

    private static void pair(String letters, String back, String front) {
        for (char c : letters.toCharArray()) PAIR.put(c, new String[] {back, front});
    }

    private static void put(Map<Character, String> map, String letters, String sign) {
        for (char c : letters.toCharArray()) map.put(c, sign);
    }

    private static boolean isVowel(char c) {
        return c == 'у' || VOWEL.containsKey(c);
    }

    public static boolean isRune(int codePoint) {
        return codePoint >= 0x10C00 && codePoint <= 0x10C4F;
    }

    public static boolean isLetter(char c) {
        return WORD.matcher(String.valueOf(c)).matches();
    }

    /** Ең жақын әріптің жуан (1) не жіңішке (2) екенін табады, табылмаса 0. */
    private static int near(int[] cls, int i) {
        for (int d = 1; d < cls.length; d++) {
            if (i - d >= 0 && cls[i - d] != 0) return cls[i - d];
            if (i + d < cls.length && cls[i + d] != 0) return cls[i + d];
        }
        return 0;
    }

    /** Дауыссыздың жуан-жіңішкелігі: келесі дауысты, әйтпесе алдыңғысы, әйтпесе одан кейінгісі. */
    private static int harmony(int[] cls, int[] vowels, int i) {
        int n = vowels.length;
        if (i + 1 < n && vowels[i + 1] != 0) return vowels[i + 1];
        for (int j = i - 1; j >= 0; j--) if (vowels[j] != 0) return vowels[j];
        for (int j = i + 1; j < n; j++) if (vowels[j] != 0) return vowels[j];
        int k = near(cls, i);
        return k != 0 ? k : 1;
    }

    public static String word(String input, Options o) {
        StringBuilder split = new StringBuilder();
        for (char c : input.toLowerCase(Locale.ROOT).toCharArray()) {
            String s = SPLIT.get(c);
            if (s == null) split.append(c); else split.append(s);
        }
        char[] a = split.toString().toCharArray();
        int n = a.length;
        int[] cls = new int[n];
        for (int i = 0; i < n; i++) cls[i] = BACK.indexOf(a[i]) >= 0 ? 1 : FRONT.indexOf(a[i]) >= 0 ? 2 : 0;
        int[] vowels = new int[n];
        for (int i = 0; i < n; i++) {
            if (!isVowel(a[i])) continue;
            int v = cls[i] != 0 ? cls[i] : near(cls, i);
            vowels[i] = v != 0 ? v : a[i] == 'у' ? 1 : 2;
        }
        StringBuilder r = new StringBuilder();
        for (int i = 0; i < n; i++) {
            char c = a[i];
            char next = i + 1 < n ? a[i + 1] : 0;
            if (o.old) {
                String joined = null;
                if (c == 'л' && (next == 'т' || next == 'д')) joined = "𐰡";
                else if (c == 'н' && (next == 'т' || next == 'д')) joined = "𐰦";
                else if (c == 'н' && next == 'ч') joined = "𐰨";
                else if ((c == 'о' || c == 'ұ') && next == 'қ') joined = "𐰸";
                else if (c == 'ы' && next == 'қ') joined = "𐰶";
                else if ((c == 'ө' || c == 'ү') && next == 'к') joined = "𐰜";
                if (joined != null) {
                    r.append(joined);
                    i++;
                    continue;
                }
                if ("аәеэ".indexOf(c) >= 0 && i > 0 && i < n - 1) continue;
            }
            if (c == 'ж') {
                if (o.zhAsCh) {
                    r.append("𐰲");
                    continue;
                }
                c = 'й';
            }
            if (c == 'у') r.append(vowels[i] == 2 ? "𐰇" : "𐰆");
            else if (o.yeniseiE && (c == 'е' || c == 'э')) r.append("𐰅");
            else if (VOWEL.containsKey(c)) r.append(VOWEL.get(c));
            else if (PAIR.containsKey(c)) r.append(PAIR.get(c)[harmony(cls, vowels, i) - 1]);
            else if (ONE.containsKey(c)) r.append(ONE.get(c));
            else r.append(c);
        }
        return r.toString();
    }

    public static String text(String input, Options o) {
        Matcher m = WORD.matcher(Normalizer.normalize(input, Normalizer.Form.NFC));
        StringBuffer out = new StringBuffer();
        while (m.find()) m.appendReplacement(out, Matcher.quoteReplacement(word(m.group(), o)));
        m.appendTail(out);
        return o.separator ? GAP.matcher(out).replaceAll("$1:") : out.toString();
    }
}
