package com.temzit.calculator;

import java.util.List;

/** The plain-text bill report, the same text for sharing and for copying, laid out like the invoice on screen. Pure Java. */
final class Report {

    private Report() {}

    /** Amounts keep their sign and digits together inside Arabic text. */
    static String iso(String amount) {
        return "\u2066" + amount + "\u2069";
    }

    /**
     * @param expenses  rows of {title, amount, payer, split description}
     * @param people    rows of {name, paid, share, balance, extra}
     * @param transfers rows of {from, to, amount}
     */
    static String build(String billName, String date, String currency, long totalCents, int expenseCount,
                        List<String[]> expenses, List<String[]> people, List<String[]> transfers, boolean arabic) {
        StringBuilder b = new StringBuilder();
        b.append(Strings.tr("فاتورة", arabic)).append(": ").append(billName).append('\n');
        b.append(Strings.tr("التاريخ", arabic)).append(": ").append(date).append('\n');
        b.append(Strings.tr("العملة", arabic)).append(": ").append(Money.name(currency, arabic))
                .append(" (").append(currency).append(")\n");
        b.append(Strings.tr("المجموع", arabic)).append(": ").append(iso(Money.fmt(totalCents, currency, arabic)))
                .append(" — ").append(Strings.tr("عدد المصاريف", arabic)).append(": ").append(expenseCount).append('\n');

        b.append('\n').append(Strings.tr("المصاريف", arabic)).append('\n');
        if (expenses.isEmpty()) b.append(Strings.tr("لا توجد مصاريف", arabic)).append('\n');
        int i = 1;
        for (String[] e : expenses) {
            b.append(i++).append(") ").append(e[0]).append('\n');
            b.append("   ").append(iso(e[1])).append(" — ").append(Strings.tr("دفعها", arabic)).append(' ')
                    .append(e[2]).append(" — ").append(e[3]).append('\n');
        }

        b.append('\n').append(Strings.tr("المساهمات", arabic)).append('\n');
        for (String[] p : people) {
            b.append(p[0]).append('\n');
            b.append("   ").append(Strings.tr("دفع", arabic)).append(' ').append(iso(p[1]))
                    .append(" — ").append(Strings.tr("حصته", arabic)).append(' ').append(iso(p[2]))
                    .append(" — ").append(Strings.tr("الرصيد", arabic)).append(' ').append(iso(p[3]));
            if (p.length > 4 && p[4] != null && !p[4].isEmpty()) b.append(" — ").append(p[4]);
            b.append('\n');
        }

        b.append('\n').append(Strings.tr("التسوية", arabic)).append('\n');
        if (transfers.isEmpty()) b.append(Strings.tr("الحساب متوازن", arabic)).append('\n');
        for (String[] t : transfers)
            b.append(t[0]).append(' ').append(Strings.tr("يدفع لـ", arabic)).append(' ').append(t[1])
                    .append(": ").append(iso(t[2])).append('\n');
        return b.toString();
    }
}
