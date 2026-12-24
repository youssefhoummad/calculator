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
        money();
        history();
        dates();
        split();
        contributions();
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
        // edge cases found in the review
        eq("div0 inside a sum", "ERR:div0", ev("5+(1÷0)", true));
        eq("zero over zero", "ERR:div0", ev("0÷0", true));
        eq("power overflow", "ERR:domain", ev("2^1024", true));
        eq("factorial limit ok", "3628800", ev("10!", true));
        eq("factorial over the limit", "ERR:domain", ev("171!", true));
        eq("minus then power", "-25", ev("-5^2", true));
        eq("percent in a sum", "220", ev("200+10%", true));
        eq("nested parens auto close", "10", ev("((2+3)×2", true));
        eq("empty parens", "ERR:syntax", ev("()", true));
        eq("trailing dots", "ERR:syntax", ev("1..2", true));
        eq("unknown name", "ERR:name", ev("foo(2)", true));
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

    static void split() {
        List<Long> three = Arrays.asList(1L, 2L, 3L);
        List<Split.Cut> eq = Split.equal(10000, three);
        eq("equal 3 size", 3, eq.size());
        long sum = 0;
        for (Split.Cut c : eq) sum += c.cents;
        eq("equal 3 sums exactly", 10000L, sum);
        eq("equal 3 first gets the extra cent", 3334L, eq.get(0).cents);
        eq("equal 3 second", 3333L, eq.get(1).cents);
        eq("equal 0 people", 0, Split.equal(1000, new ArrayList<Long>()).size());
        Set<Long> skip = new LinkedHashSet<>(Arrays.asList(2L));
        List<Split.Cut> ex = Split.excluding(9000, three, skip);
        eq("excluding size", 2, ex.size());
        eq("excluding total", 9000L, ex.get(0).cents + ex.get(1).cents);
        eq("excluding leaves out 2", false, ex.get(0).personId == 2L || ex.get(1).personId == 2L);
        Map<Long, Long> paid = new LinkedHashMap<>();
        paid.put(1L, 9000L);
        Map<Long, Long> owed = new LinkedHashMap<>();
        owed.put(1L, 3000L); owed.put(2L, 3000L); owed.put(3L, 3000L);
        Map<Long, Long> bal = Split.balances(three, paid, owed);
        eq("balance payer", 6000L, bal.get(1L));
        eq("balance other", -3000L, bal.get(2L));
        long zero = 0;
        for (Long v : bal.values()) zero += v;
        eq("balances add to zero", 0L, zero);
        List<Split.Transfer> tr = Split.settle(bal);
        eq("two payments for two debtors", 2, tr.size());
        eq("both pay the payer", true, tr.get(0).toId == 1L && tr.get(1).toId == 1L);
        eq("settle total", 6000L, tr.get(0).cents + tr.get(1).cents);
        // five people, mixed balances: never more payments than people minus one
        Map<Long, Long> b2 = new LinkedHashMap<>();
        b2.put(1L, 5000L); b2.put(2L, -2000L); b2.put(3L, -1500L); b2.put(4L, -1000L); b2.put(5L, -500L);
        List<Split.Transfer> t2 = Split.settle(b2);
        eq("five people settle", 4, t2.size());
        eq("settle empty", 0, Split.settle(new LinkedHashMap<Long, Long>()).size());
        // a whole bill: 300.00 paid by 1, equal over three, plus 60.00 excluded for 2
        List<Model.Person> people = Arrays.asList(
                new Model.Person(1, 1, "A", 0), new Model.Person(2, 1, "B", 1), new Model.Person(3, 1, "C", 2));
        Model.Expense e1 = new Model.Expense(1, 1, "dinner", 30000, 1, Split.EQUAL, 0);
        Model.Expense e2 = new Model.Expense(2, 1, "taxi", 6000, 3, Split.EXCLUDE, 1);
        e2.excluded.add(2L);
        List<Long> ids = Arrays.asList(1L, 2L, 3L);
        Split.materialise(e1, ids);
        Split.materialise(e2, ids);
        eq("materialised equal share", 10000L, e1.shares.get(1L));
        eq("materialised excluded share", 0L, e2.shares.get(2L));
        eq("materialised excluded other", 3000L, e2.shares.get(1L));
        Split.Totals tot = Split.totals(people, Arrays.asList(e1, e2));
        eq("bill total", 36000L, tot.total);
        eq("paid by 1", 30000L, tot.paid.get(1L));
        eq("paid by 3", 6000L, tot.paid.get(3L));
        eq("owed by 1", 13000L, tot.owed.get(1L));
        eq("owed by 2", 10000L, tot.owed.get(2L));
        eq("owed by 3", 13000L, tot.owed.get(3L));
        eq("balance of 1", 17000L, tot.balance.get(1L));
        eq("balance of 3", -7000L, tot.balance.get(3L));
        eq("one payment settles it", 2, tot.transfers.size());
        // manual shares must be reported as entered
        Model.Expense e3 = new Model.Expense(3, 1, "hotel", 10000, 2, Split.MANUAL, 2);
        e3.shares.put(1L, 7000L); e3.shares.put(2L, 3000L);
        Split.materialise(e3, three);
        Map<Long, Long> cuts = e3.shares;
        eq("manual 1", 7000L, cuts.get(1L));
        eq("manual 2", 3000L, cuts.get(2L));
        // report
        List<String[]> er = new ArrayList<>();
        er.add(new String[]{"dinner", "300.00", "A", "split equally between 3"});
        List<String[]> pr = new ArrayList<>();
        pr.add(new String[]{"A", "300.00", "100.00", "+200.00", "Item: coffee \u00b7 Payment: cash"});
        List<String[]> trr = new ArrayList<>();
        trr.add(new String[]{"B", "A", "100.00"});
        String rep = Report.build("Trip", "2026/12/22", "MAD", 30000, 1, er, pr, trr, false);
        ok("report has the bill name", rep.contains("Trip"));
        ok("report has the payer", rep.contains("A"));
        ok("report has the amount", rep.contains("300.00"));
        ok("report has the payment", rep.contains("pays"));
        ok("report English only", !Strings.hasArabic(rep));
        ok("report carries the optional participant text", rep.contains("Item: coffee") && rep.contains("Payment: cash"));
        ok("report without the optional text", !Report.build("T", "2026/12/22", "MAD", 0, 0, new ArrayList<String[]>(),
                java.util.Collections.singletonList(new String[]{"A", "1.00", "1.00", "0.00"}),
                new ArrayList<String[]>(), false).contains("null"));
        String repAr = Report.build("رحلة", "2026/12/22", "MAD", 30000, 1, er, pr, trr, true);
        ok("report Arabic", Strings.hasArabic(repAr));
        ok("report carries the date", rep.contains("2026/12/22"));
        ok("report puts the expense title on its own line", rep.contains("1) dinner\n"));
        ok("report isolates the amounts", rep.contains("\u2066") && rep.contains("\u2069"));
        ok("report Arabic currency", repAr.contains("د.م."));
        ok("report empty transfers", Report.build("T", "2026/12/22", "MAD", 0, 0, new ArrayList<String[]>(),
                new ArrayList<String[]>(), new ArrayList<String[]>(), false).contains("All settled"));
    }

    static void dates() {
        eq("31 Feb clamps to 28", 28, BillUI.clampDay(2026, 2, 31));
        eq("31 Feb in a leap year clamps to 29", 29, BillUI.clampDay(2028, 2, 31));
        eq("31 Apr clamps to 30", 30, BillUI.clampDay(2026, 4, 31));
        eq("a real day is kept", 31, BillUI.clampDay(2026, 1, 31));
        eq("29 Feb 2028 is kept", 29, BillUI.clampDay(2028, 2, 29));
        eq("29 Feb 2026 clamps to 28", 28, BillUI.clampDay(2026, 2, 29));
    }

    static void history() {
        // the stored history is timestamp<TAB>expression<TAB>result, newest first
        String h = "300\t1+1\t2\n200\t2+2\t4\n100\t3+3\t6";
        Set<String> drop = new LinkedHashSet<>(Arrays.asList("200"));
        eq("history delete one", "300\t1+1\t2\n100\t3+3\t6", MainActivity.histWithout(h, drop));
        eq("history delete none", h, MainActivity.histWithout(h, new LinkedHashSet<String>()));
        eq("history delete all", "", MainActivity.histWithout(h,
                new LinkedHashSet<>(Arrays.asList("300", "200", "100"))));
        eq("history skips malformed lines", "300\t1+1\t2", MainActivity.histWithout("300\t1+1\t2\nbroken", drop));
        eq("history empty stays empty", "", MainActivity.histWithout("", drop));
    }

    static void money() {
        for (String[] row : Money.LIST) {
            ok("currency code " + row[0], row[0].length() == 3);
            ok("currency Arabic name " + row[0], Strings.hasArabic(Money.name(row[0], true)));
            ok("currency English name " + row[0], !Strings.hasArabic(Money.name(row[0], false)));
            ok("currency symbol " + row[0], Money.symbol(row[0], true).length() > 0);
            ok("currency Latin symbol " + row[0], !Strings.hasArabic(Money.symbol(row[0], false)));
        }
        eq("default currency", "MAD", Money.DEFAULT);
        eq("fmt MAD", "1,234.50 د.م.", Money.fmt(123450, "MAD", true));
        eq("fmt USD en", "1,234.50 $", Money.fmt(123450, "USD", false));
        eq("fmt negative", "-12.00 د.م.", Money.fmt(-1200, "MAD", true));
        eq("parse whole", 1200L, Money.parse("12"));
        eq("parse dot", 1250L, Money.parse("12.50"));
        eq("parse comma decimal", 1250L, Money.parse("12,50"));
        eq("parse thousands", 120000L, Money.parse("1,200"));
        eq("parse arabic decimal", 1250L, Money.parse("12٫5"));
        eq("parse spaces", 1250L, Money.parse(" 12.50 "));
        eq("parse bad", -1L, Money.parse("abc"));
        eq("parse empty", -1L, Money.parse(""));
        eq("parse dot only", -1L, Money.parse("."));
        // edge cases found in the review
        eq("parse grouped with decimals", 120050L, Money.parse("1,200.50"));
        eq("parse big grouped", 123456789L, Money.parse("1,234,567.89"));
        eq("parse negative", -1250L, Money.parse("-12.50"));
        eq("parse too many digits", -1L, Money.parse("1234567890123"));
        eq("parse one decimal digit", 1250L, Money.parse("12.5"));
        eq("parse three decimals truncated", 1250L, Money.parse("12.505"));
        eq("plain", "1,234.50", Money.plain(123450));
    }

    static MiniLogic keys(String... ks) { MiniLogic m = new MiniLogic(); for (String k : ks) m.press(k); return m; }

    /** A participant built the way the migration reads an old row: the amount still typed as text in الدفع. */
    static Model.Person person(long id, String name, String item, String paidText) {
        Model.Person p = new Model.Person(id, 1, name, (int) id - 1);
        p.item = item;
        p.paid = paidText;
        long cents = Money.parse(paidText);
        p.paidCents = cents > 0 ? cents : 0;
        return p;
    }

    /**
     * His bill of 2026/12/24: six participants, four of them with an amount typed into الدفع and nothing added as
     * an expense. Version 1.18 kept those amounts as notes, so the page said «لا توجد مصاريف» and «المجموع 0.00».
     */
    static void contributions() {
        List<Model.Person> people = new ArrayList<>();
        people.add(person(1, "سعيد", "الفحم", "14"));
        people.add(person(2, "أنس", "اللحم", "400"));
        people.add(person(3, "إبراهيم", "الكفتة", "300"));
        people.add(person(4, "رشيد", "", ""));
        people.add(person(5, "خالد", "", ""));
        people.add(person(6, "بوراس", "البنزين", "120"));

        // before: the amounts were only notes, so there was nothing to add up
        Split.Totals before = Split.totals(people, new ArrayList<Model.Expense>());
        eq("before total", 0L, before.total);
        eq("before paid is empty", 0, before.paid.size());

        List<Model.Expense> made = Split.contributions(people);
        eq("four contributions from six participants", 4, made.size());
        Split.Totals after = Split.totals(people, made);
        eq("after total", 83400L, after.total);
        eq("paid سعيد", 1400L, after.paid.get(1L));
        eq("paid أنس", 40000L, after.paid.get(2L));
        eq("paid إبراهيم", 30000L, after.paid.get(3L));
        eq("paid رشيد nothing", false, after.paid.containsKey(4L));
        eq("paid بوراس", 12000L, after.paid.get(6L));
        // 834.00 over six people is 139.00 each; splitting each payment on its own moves at most one cent
        eq("share of the first", 13901L, after.owed.get(1L));
        eq("share of the third", 13900L, after.owed.get(3L));
        eq("share of the fifth", 13899L, after.owed.get(5L));
        long owedSum = 0;
        for (Long v : after.owed.values()) owedSum += v;
        eq("the shares add up to the total", 83400L, owedSum);
        eq("balance سعيد", -12501L, after.balance.get(1L));
        eq("balance أنس", 26099L, after.balance.get(2L));
        eq("balance إبراهيم", 16100L, after.balance.get(3L));
        eq("balance رشيد", -13900L, after.balance.get(4L));
        eq("balance خالد", -13899L, after.balance.get(5L));
        eq("balance بوراس", -1899L, after.balance.get(6L));
        long balSum = 0;
        for (Long v : after.balance.values()) balSum += v;
        eq("the balances cancel out", 0L, balSum);
        long moved = 0;
        for (Split.Transfer t : after.transfers) moved += t.cents;
        eq("the payments cover the debts", 42199L, moved);
        ok("no more payments than participants", after.transfers.size() <= 5);
        // each expense names the participant who typed the amount, so the expenses section reads correctly
        eq("first contribution payer", 1L, made.get(0).payerId);
        eq("first contribution source", 1L, made.get(0).srcPerson);
        eq("first contribution amount", 1400L, made.get(0).cents);
        eq("first contribution title", "الفحم", made.get(0).title);
        eq("last contribution amount", 12000L, made.get(3).cents);

        // text that is not a number was a real note: it makes no expense and stays a note
        List<Model.Person> note = new ArrayList<>();
        note.add(person(9, "زبون", "", "دفع نقدا"));
        eq("a note makes no expense", 0, Split.contributions(note).size());
        // an amount typed with a space or a decimal still counts
        List<Model.Person> spaced = new ArrayList<>();
        spaced.add(person(10, "x", "", "1 200"));
        eq("spaced amount", 120000L, Split.contributions(spaced).get(0).cents);
        List<Model.Person> dec = new ArrayList<>();
        dec.add(person(11, "y", "", "12,50"));
        eq("decimal amount", 1250L, Split.contributions(dec).get(0).cents);
        // zero and an empty field make no expense at all
        List<Model.Person> zero = new ArrayList<>();
        zero.add(person(12, "z", "", "0"));
        eq("zero makes no expense", 0, Split.contributions(zero).size());

        // a bill where the participants were added one at a time: the stored contributions are split over all of them
        List<Long> ids = new ArrayList<>();
        for (Model.Person p : people) ids.add(p.id);
        Model.Expense one = Split.contribution(people.get(0), ids);
        long shareSum = 0;
        for (Long v : one.shares.values()) shareSum += v;
        eq("a contribution splits over every participant", 1400L, shareSum);
        eq("a contribution splits equally", 6667L, Split.contribution(people.get(1), ids).shares.get(1L));
    }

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
                if (p.getFileName().toString().equals("Money.java")) continue; // currency names have their own test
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
