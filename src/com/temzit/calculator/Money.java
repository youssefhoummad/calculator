package com.temzit.calculator;

/** Currency list and money formatting. Amounts are whole cents (long) so nothing drifts. */
final class Money {
    static final String DEFAULT = "MAD";

    /** {code, Arabic symbol, Arabic name, English symbol, English name} */
    static final String[][] LIST = {
            {"MAD", "د.م.", "الدرهم المغربي", "MAD", "Moroccan dirham"},
            {"USD", "$", "الدولار الأمريكي", "$", "US dollar"},
            {"EUR", "€", "اليورو", "€", "Euro"},
            {"SAR", "ر.س", "الريال السعودي", "SAR", "Saudi riyal"},
            {"AED", "د.إ", "الدرهم الإماراتي", "AED", "UAE dirham"},
            {"GBP", "£", "الجنيه الإسترليني", "£", "British pound"},
            {"QAR", "ر.ق", "الريال القطري", "QAR", "Qatari riyal"},
            {"KWD", "د.ك", "الدينار الكويتي", "KWD", "Kuwaiti dinar"},
            {"EGP", "ج.م", "الجنيه المصري", "EGP", "Egyptian pound"},
            {"TRY", "₺", "الليرة التركية", "TRY", "Turkish lira"},
    };

    private Money() {}

    static int index(String code) {
        for (int i = 0; i < LIST.length; i++) if (LIST[i][0].equals(code)) return i;
        return 0;
    }

    static String symbol(String code, boolean arabic) { return LIST[index(code)][arabic ? 1 : 3]; }

    static String name(String code, boolean arabic) { return LIST[index(code)][arabic ? 2 : 4]; }

    /** "1,234.50 د.م." — grouped whole part, two decimals, the currency symbol after it. */
    static String fmt(long cents, String code, boolean arabic) {
        return plain(cents) + " " + symbol(code, arabic);
    }

    /** The number on its own, for input fields and the report. */
    static String plain(long cents) {
        boolean neg = cents < 0;
        long a = Math.abs(cents);
        return (neg ? "-" : "") + Engine.group(Long.toString(a / 100)) + "."
                + String.format(java.util.Locale.US, "%02d", a % 100);
    }

    /** Parse what he types into cents: "12", "12.5", "12,50", "1,200", "12٫5". Returns -1 when unusable. */
    static long parse(String in) {
        if (in == null) return -1;
        String s = in.trim().replace(" ", "").replace("\u00A0", "").replace('٫', '.').replace('٬', ',');
        if (s.isEmpty()) return -1;
        boolean neg = s.startsWith("-");
        if (neg) s = s.substring(1);
        int comma = s.lastIndexOf(',');
        if (s.contains(",") && s.contains(".")) s = s.replace(",", "");   // 1,200.50: the comma groups, the dot is the decimal
        else if (!s.contains(".") && comma > 0 && s.length() - comma - 1 == 3) s = s.replace(",", "");
        else s = s.replace(',', '.');
        if (s.isEmpty() || s.equals(".") || !s.matches("[0-9]*\\.?[0-9]*")) return -1;
        int dot = s.indexOf('.');
        String whole = dot < 0 ? s : s.substring(0, dot);
        String frac = dot < 0 ? "" : s.substring(dot + 1);
        if (frac.length() > 2) frac = frac.substring(0, 2);
        if (whole.isEmpty()) whole = "0";
        if (whole.length() > 12) return -1;
        long cents = Long.parseLong(whole) * 100 + Long.parseLong((frac + "00").substring(0, 2));
        return neg ? -cents : cents;
    }
}
