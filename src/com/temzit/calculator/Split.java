package com.temzit.calculator;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Bill splitting and settlement arithmetic. Pure Java so the tests cover it. */
final class Split {

    static final String EQUAL = "equal", MANUAL = "manual", EXCLUDE = "exclude";

    /** One participant's cut of one expense, in cents. */
    static final class Cut {
        final long personId, cents;
        Cut(long personId, long cents) { this.personId = personId; this.cents = cents; }
    }

    /** One payment in the settlement plan. */
    static final class Transfer {
        final long fromId, toId, cents;
        Transfer(long fromId, long toId, long cents) { this.fromId = fromId; this.toId = toId; this.cents = cents; }
    }

    private Split() {}

    /** Split an amount equally, giving the leftover cents to the first ones so the parts add up exactly. */
    static List<Cut> equal(long cents, List<Long> people) {
        List<Cut> out = new ArrayList<>();
        int n = people.size();
        if (n == 0) return out;
        long base = cents / n, rem = cents % n;
        for (int i = 0; i < n; i++) out.add(new Cut(people.get(i), base + (i < rem ? 1 : 0)));
        return out;
    }

    /** Equal over everyone except the excluded ones. */
    static List<Cut> excluding(long cents, List<Long> people, Set<Long> excluded) {
        List<Long> keep = new ArrayList<>();
        for (Long p : people) if (!excluded.contains(p)) keep.add(p);
        return equal(cents, keep);
    }

    /** Manual shares, in the order given. */
    static List<Cut> manual(Map<Long, Long> shares) {
        List<Cut> out = new ArrayList<>();
        for (Map.Entry<Long, Long> e : shares.entrySet()) out.add(new Cut(e.getKey(), e.getValue()));
        return out;
    }

    /** What each person paid minus what their shares come to; a positive number means the others owe them. */
    static Map<Long, Long> balances(List<Long> people, Map<Long, Long> paid, Map<Long, Long> owed) {
        Map<Long, Long> out = new LinkedHashMap<>();
        for (Long p : people) {
            long a = paid.containsKey(p) ? paid.get(p) : 0;
            long b = owed.containsKey(p) ? owed.get(p) : 0;
            out.put(p, a - b);
        }
        return out;
    }

    /** Fewest payments that settle the balances: match the biggest debtor with the biggest creditor each time. */
    static List<Transfer> settle(Map<Long, Long> balance) {
        List<Transfer> out = new ArrayList<>();
        List<long[]> rows = new ArrayList<>(); // {personId, cents}
        for (Map.Entry<Long, Long> e : balance.entrySet())
            if (e.getValue() != 0) rows.add(new long[]{e.getKey(), e.getValue()});
        while (true) {
            int di = -1, ci = -1;
            for (int i = 0; i < rows.size(); i++) {
                long v = rows.get(i)[1];
                if (v < 0 && (di < 0 || v < rows.get(di)[1])) di = i;
                if (v > 0 && (ci < 0 || v > rows.get(ci)[1])) ci = i;
            }
            if (di < 0 || ci < 0) break;
            long amount = Math.min(-rows.get(di)[1], rows.get(ci)[1]);
            out.add(new Transfer(rows.get(di)[0], rows.get(ci)[0], amount));
            rows.get(di)[1] += amount;
            rows.get(ci)[1] -= amount;
            for (int i = rows.size() - 1; i >= 0; i--) if (rows.get(i)[1] == 0) rows.remove(i);
        }
        return out;
    }



    /** Fix an expense's shares from its mode and the bill's participants, so a later change does not rewrite it. */
    static void materialise(Model.Expense e, List<Long> people) {
        Map<Long, Long> fixed = new LinkedHashMap<>(cuts(e.cents, e.mode, people, e.shares, e.excluded));
        e.shares.clear();
        for (Long p : people) e.shares.put(p, fixed.containsKey(p) ? fixed.get(p) : 0L);
    }

    /** Everything the screens and the report need about one bill. */
    static final class Totals {
        long total;
        final Map<Long, Long> paid = new LinkedHashMap<>(), owed = new LinkedHashMap<>(), balance = new LinkedHashMap<>();
        final List<Transfer> transfers = new ArrayList<>();
    }

    /** Add up one bill: what each person paid, what each one's shares come to, the balances and the fewest payments. */
    static Totals totals(List<Model.Person> people, List<Model.Expense> expenses) {
        Totals t = new Totals();
        List<Long> ids = new ArrayList<>();
        for (Model.Person p : people) ids.add(p.id);
        for (Model.Expense e : expenses) {
            t.total += e.cents;
            t.paid.put(e.payerId, (t.paid.containsKey(e.payerId) ? t.paid.get(e.payerId) : 0) + e.cents);
            for (Map.Entry<Long, Long> c : e.shares.entrySet())
                t.owed.put(c.getKey(), (t.owed.containsKey(c.getKey()) ? t.owed.get(c.getKey()) : 0) + c.getValue());
        }
        t.balance.putAll(balances(ids, t.paid, t.owed));
        t.transfers.addAll(settle(t.balance));
        return t;
    }

    /** The shares of one expense as a map, whichever way it is split. */
    static Map<Long, Long> cuts(long cents, String mode, List<Long> people, Map<Long, Long> manual, Set<Long> excluded) {
        Map<Long, Long> out = new LinkedHashMap<>();
        List<Cut> list;
        if (MANUAL.equals(mode)) list = manual(manual);
        else if (EXCLUDE.equals(mode)) list = excluding(cents, people, excluded == null ? new LinkedHashSet<Long>() : excluded);
        else list = equal(cents, people);
        for (Cut c : list) out.put(c.personId, c.cents);
        return out;
    }
}
