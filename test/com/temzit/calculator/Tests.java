package com.temzit.calculator;

import java.nio.file.*;
import java.util.*;
import java.util.regex.*;

/** Plain-Java test runner (no dependencies). Run: tools/run-tests.sh */
public class Tests {
    static int pass, fail;
    static void eq(String name, Object exp, Object act) {
        if (Objects.equals(exp, act)) pass++;
        else { fail++; System.out.println("FAIL " + name + ": expected <" + exp + "> got <" + act + ">"); }
    }
    static void ok(String name, boolean c) { eq(name, true, c); }
    static String ev(String e, boolean deg) {
        try { return Engine.fmt(Engine.eval(e, deg)); }
        catch (ArithmeticException | IllegalStateException x) { return "ERR:" + x.getMessage(); }
    }

    public static void main(String[] a) throws Exception {
        engine();
        formatting();
        strings();
        language();
        mini();
        sources(a.length > 0 ? a[0] : "src/com/temzit/calculator");
        System.out.println("passed=" + pass + " failed=" + fail);
        if (fail > 0) System.exit(1);
    }

    static void engine() {
        eq("add", "5", ev("2+3", true));
        eq("prec", "14", ev("2+3×4", true));
        eq("div", "2.5", ev("5÷2", true));
        eq("paren", "20", ev("(2+3)×4", true));
        eq("pow", "1024", ev("2^10", true));
        eq("float", "0.3", ev("0.1+0.2", true));
        eq("pi", "3.14159265358979", ev("π", true));
        eq("sqrt", "3", ev("√9", true));
        eq("sin deg", "1", ev("sin(90)", true));
        eq("sin rad", "0", ev("sin(0)", false));
        eq("cos deg", "0", ev("cos(90)", true));
        eq("tan90 domain", "ERR:domain", ev("tan(90)", true));
        eq("asin domain", "ERR:domain", ev("asin(2)", true));
        eq("asin deg", "30", ev("asin(0.5)", true));
        eq("lg", "2", ev("lg(100)", true));
        eq("ln e", "1", ev("ln(e)", true));
        eq("ln0", "ERR:domain", ev("ln(0)", true));
        eq("sqrt neg", "ERR:domain", ev("√(0-4)", true));
        eq("trailing op", "5", ev("2+3+", true));
        eq("auto close", "6", ev("(2+4", true));
        eq("empty", "ERR:empty", ev("", true));
        eq("div0", "ERR:div0", ev("1÷0", true));
        eq("sci literal", "1500", ev("1.5E3", true));
    }

    static void formatting() {
        eq("group1", "1,234,567", Engine.group("1234567"));
        eq("group frac", "1,234.5678", Engine.group("1234.5678"));
        eq("group neg", "-1,000", Engine.group("-1000"));
        eq("group small", "999", Engine.group("999"));
        eq("input empty", "0", Engine.fmtInput(""));
        eq("input minus", "-", Engine.fmtInput("-"));
        eq("expr inv", "sin⁻¹(0.5)", Engine.fmtExpr("asin(0.5)"));
        eq("expr group", "1,000+2", Engine.fmtExpr("1000+2"));
        eq("short big", "1E15", Engine.fmtShort(1e15));
        eq("fmt zero", "0", Engine.fmt(0));
        ok("fmt nan", Engine.fmt(Double.NaN) == null);
    }

    static void strings() {
        for (Map.Entry<String, String> e : Strings.EN.entrySet()) {
            String k = e.getKey(), v = e.getValue();
            ok("key arabic: " + k, Strings.hasArabic(k));
            ok("value has no Arabic: " + k, !Strings.hasArabic(v));
            ok("value not empty: " + k, !v.trim().isEmpty());
            eq("placeholders: " + k, placeholders(k), placeholders(v));
            ok("no emdash: " + k, !v.contains("\u2014"));
        }
        eq("tr ar passthrough", "السجل", Strings.tr("السجل", true));
        ok("tr en changes", !Strings.hasArabic(Strings.tr("السجل", false)));
        eq("tr unknown passes", "123", Strings.tr("123", false));
        eq("term en", "1 yr 6 mo", Strings.term(1, 6, false));
        eq("term ar", "1 سنة و 6 شهر", Strings.term(1, 6, true));
        eq("days 1", "Total: 1 day", Strings.totalDays("1", 1, false));
        eq("days n", "Total: 1,200 days", Strings.totalDays("1,200", 1200, false));
        eq("date en", "30 November 2026", Strings.date(30, 11, 2026, false));
        eq("date ar", "30 نوفمبر 2026", Strings.date(30, 11, 2026, true));
        for (int m = 1; m <= 12; m++) {
            ok("month en " + m, !Strings.hasArabic(Strings.date(1, m, 2026, false)));
            ok("month ar " + m, Strings.hasArabic(Strings.date(1, m, 2026, true)));
        }
    }

    static MiniLogic keys(String... ks) { MiniLogic m = new MiniLogic(); for (String k : ks) m.press(k); return m; }

    static void mini() {
        eq("mini empty", "0", keys().main());
        eq("mini digits", "123", keys("1", "2", "3").main());
        eq("mini group", "1,234", keys("1", "2", "3", "4").main());
        eq("mini leading zero", "5", keys("0", "0", "5").main());
        eq("mini add", "5", keys("2", "+", "3", "=").main());
        eq("mini prec", "14", keys("2", "+", "3", "×", "4", "=").main());
        eq("mini minus", "1", keys("4", "−", "3", "=").main());
        eq("mini div", "2.5", keys("5", "÷", "2", "=").main());
        eq("mini op replace", "6", keys("2", "+", "×", "3", "=").main());
        eq("mini op shown", "2+", keys("2", "+").main());
        eq("mini one dot", "1.5", keys("1", ".", ".", "5").main());
        eq("mini dot first", "0.5", keys(".", "5").main());
        eq("mini div0 error", "خطأ", keys("1", "÷", "0", "=").main());
        ok("mini error flag", keys("1", "÷", "0", "=").isError());
        eq("mini error then digit", "7", keys("1", "÷", "0", "=", "7").main());
        eq("mini continue after =", "10", keys("2", "+", "3", "=", "×", "2", "=").main());
        eq("mini new number after =", "9", keys("2", "+", "3", "=", "9").main());
        eq("mini backspace", "12", keys("1", "2", "3", "⌫").main());
        eq("mini backspace after =", "0", keys("2", "+", "3", "=", "⌫").main());
        eq("mini AC", "0", keys("1", "2", "AC").main());
        eq("mini percent", "50%", keys("5", "0", "%").main());
        eq("mini percent calc", "0.5", keys("5", "0", "%", "=").main());
        eq("mini 200+10%", "220", keys("2", "0", "0", "+", "1", "0", "%", "=").main());
        eq("mini negative start", "-5", keys("−", "5").raw());
        eq("mini negative calc", "-2", keys("−", "5", "+", "3", "=").main().replace('\u2212', '-'));
        eq("mini preview", "= 5", keys("2", "+", "3").top());
        eq("mini no preview single", "", keys("2", "3").top());
        eq("mini top after =", "2+3", keys("2", "+", "3", "=").top());
        eq("mini trailing op preview", "= 2", keys("2", "+").top());
        eq("mini max digits", "123456789012345", keys("1","2","3","4","5","6","7","8","9","0","1","2","3","4","5","6","7").raw());
        eq("mini float", "0.3", keys("0", ".", "1", "+", "0", ".", "2", "=").main());
        eq("mini ignores ops on empty", "0", keys("+", "×").main());
    }

    static String placeholders(String s) {
        Matcher m = Pattern.compile("%[-#+ 0,(]*\\d*(\\.\\d+)?[a-zA-Z%]").matcher(s);
        StringBuilder b = new StringBuilder();
        while (m.find()) b.append(m.group()).append('|');
        return b.toString();
    }

    static void language() {
        eq("system + en phone", false, MainActivity.resolveArabic("system", "en"));
        eq("system + ar phone", true, MainActivity.resolveArabic("system", "ar"));
        eq("system + fr phone falls back to Arabic", true, MainActivity.resolveArabic("system", "fr"));
        eq("override ar on en phone", true, MainActivity.resolveArabic("ar", "en"));
        eq("override en on ar phone", false, MainActivity.resolveArabic("en", "ar"));
        eq("garbage pref falls to system (ar)", true, MainActivity.resolveArabic("garbage", "ar"));
        eq("garbage pref falls to system (en)", false, MainActivity.resolveArabic("garbage", "en"));
        eq("empty system lang -> Arabic", true, MainActivity.resolveArabic("system", ""));
    }

    /** Every Arabic literal in the UI source must have an English entry, so English mode cannot leak Arabic. */
    static void sources(String dir) throws Exception {
        Pattern lit = Pattern.compile("\"((?:[^\"\\\\\\n]|\\\\.)*)\"");
        int n = 0;
        try (DirectoryStream<Path> ds = Files.newDirectoryStream(Paths.get(dir), "*.java")) {
            for (Path p : ds) {
                if (p.getFileName().toString().equals("Strings.java")) continue;
                Matcher m = lit.matcher(new String(Files.readAllBytes(p), "UTF-8"));
                while (m.find()) {
                    String l = m.group(1);
                    if (!Strings.hasArabic(l)) continue;
                    n++;
                    ok("EN entry for literal in " + p.getFileName() + ": " + l, Strings.EN.containsKey(l)
                            || l.contains("%") || isMonthOrTerm(l) || l.equals("العربية"));
                }
            }
        }
        ok("found Arabic literals", n > 100);
        // no hardcoded absolute Gravity.LEFT/RIGHT left on labels is not testable statically; layout is covered by CI UI tests.
    }
    static boolean isMonthOrTerm(String l) {
        return l.contains("سنة و") || l.contains("المجموع") || l.contains("يوم");
    }
}
