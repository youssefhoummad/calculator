package com.temzit.calculator;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/** Plain data for the bill splitter, with no Android types, so the tests can build it. */
final class Model {

    static final class Bill {
        long id;
        String name;
        String currency;
        long createdAt;

        Bill(long id, String name, String currency, long createdAt) {
            this.id = id; this.name = name; this.currency = currency; this.createdAt = createdAt;
        }
    }

    static final class Person {
        long id, billId;
        String name;
        /** Optional: what this person brought (السلعة), as free text. */
        String item = "";
        /** Old bills kept the الدفع amount here as typed text; it is now read into paidCents and cleared. */
        String paid = "";
        /** What this person paid (الدفع), in cents. It is kept as an expense so the bill's totals count it. */
        long paidCents;
        int pos;

        Person(long id, long billId, String name, int pos) {
            this.id = id; this.billId = billId; this.name = name; this.pos = pos;
        }
    }

    static final class Expense {
        long id, billId, cents, payerId;
        String title, mode;
        int pos;
        /** The participant whose الدفع line this expense stands for, or 0 for an expense added by hand. */
        long srcPerson;
        /** Each participant's cut of this expense, in cents, fixed when it was saved. */
        final Map<Long, Long> shares = new LinkedHashMap<>();
        final Set<Long> excluded = new LinkedHashSet<>();

        Expense(long id, long billId, String title, long cents, long payerId, String mode, int pos) {
            this.id = id; this.billId = billId; this.title = title; this.cents = cents;
            this.payerId = payerId; this.mode = mode; this.pos = pos;
        }
    }

    private Model() {}
}
