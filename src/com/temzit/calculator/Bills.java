package com.temzit.calculator;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;

/** The bill splitter's own SQLite database, on the phone only. */
final class Bills extends SQLiteOpenHelper {
    private static final String NAME = "bills.db";
    private static final int VERSION = 4;
    private static Bills shared;

    static synchronized Bills get(Context c) {
        if (shared == null) shared = new Bills(c.getApplicationContext());
        return shared;
    }

    private Bills(Context c) { super(c, NAME, null, VERSION); }

    @Override public void onCreate(SQLiteDatabase d) {
        d.execSQL("CREATE TABLE bills(id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT NOT NULL,"
                + " currency TEXT NOT NULL, created_at INTEGER NOT NULL, archived INTEGER NOT NULL DEFAULT 0)");
        d.execSQL("CREATE TABLE people(id INTEGER PRIMARY KEY AUTOINCREMENT, bill_id INTEGER NOT NULL,"
                + " name TEXT NOT NULL, pos INTEGER NOT NULL, item TEXT NOT NULL DEFAULT '',"
                + " paid TEXT NOT NULL DEFAULT '', paid_cents INTEGER NOT NULL DEFAULT 0)");
        d.execSQL("CREATE TABLE expenses(id INTEGER PRIMARY KEY AUTOINCREMENT, bill_id INTEGER NOT NULL,"
                + " title TEXT NOT NULL, cents INTEGER NOT NULL, payer_id INTEGER NOT NULL,"
                + " mode TEXT NOT NULL, pos INTEGER NOT NULL, src_person INTEGER NOT NULL DEFAULT 0)");
        d.execSQL("CREATE TABLE shares(expense_id INTEGER NOT NULL, person_id INTEGER NOT NULL,"
                + " cents INTEGER NOT NULL, excluded INTEGER NOT NULL, PRIMARY KEY(expense_id, person_id))");
    }

    @Override public void onUpgrade(SQLiteDatabase d, int from, int to) {
        // version 2 adds the two optional fields to a participant
        if (from < 2) {
            d.execSQL("ALTER TABLE people ADD COLUMN item TEXT NOT NULL DEFAULT ''");
            d.execSQL("ALTER TABLE people ADD COLUMN paid TEXT NOT NULL DEFAULT ''");
        }
        if (from < 3) d.execSQL("ALTER TABLE bills ADD COLUMN archived INTEGER NOT NULL DEFAULT 0");
        // version 4 reads a participant's الدفع as an amount and keeps it as the expense it stands for
        if (from < 4) {
            d.execSQL("ALTER TABLE people ADD COLUMN paid_cents INTEGER NOT NULL DEFAULT 0");
            d.execSQL("ALTER TABLE expenses ADD COLUMN src_person INTEGER NOT NULL DEFAULT 0");
            migrateContributions(d);
        }
    }

    /**
     * Bills saved before this version kept the typed الدفع amount in the participant's free-text column, so nothing
     * ever reached the expenses: the section said «لا توجد مصاريف» and the total was 0.00. Each numeric one becomes
     * the expense it describes, with its shares fixed here, and the amount moves to paid_cents. Text that is not a
     * number was a real note, so it stays where it is.
     */
    private void migrateContributions(SQLiteDatabase d) {
        List<Model.Person> people = new ArrayList<>();
        try (Cursor c = d.rawQuery("SELECT id, bill_id, name, pos, item, paid FROM people ORDER BY bill_id, pos, id", null)) {
            while (c.moveToNext()) {
                Model.Person p = new Model.Person(c.getLong(0), c.getLong(1), c.getString(2), c.getInt(3));
                p.item = c.getString(4) == null ? "" : c.getString(4);
                p.paid = c.getString(5) == null ? "" : c.getString(5);
                long cents = Money.parse(p.paid);
                p.paidCents = cents > 0 ? cents : 0;
                people.add(p);
            }
        }
        for (Model.Expense e : Split.contributions(people)) {
            ContentValues v = new ContentValues();
            v.put("bill_id", e.billId);
            v.put("title", e.title);
            v.put("cents", e.cents);
            v.put("payer_id", e.payerId);
            v.put("mode", e.mode);
            v.put("pos", nextPos(d, e.billId));
            v.put("src_person", e.srcPerson);
            long id = d.insert("expenses", null, v);
            for (java.util.Map.Entry<Long, Long> sh : e.shares.entrySet()) {
                ContentValues sv = new ContentValues();
                sv.put("expense_id", id);
                sv.put("person_id", sh.getKey());
                sv.put("cents", sh.getValue());
                sv.put("excluded", 0);
                d.insert("shares", null, sv);
            }
            d.execSQL("UPDATE people SET paid_cents=" + e.cents + ", paid='' WHERE id=" + e.srcPerson);
        }
    }

    /** The position a new expense takes at the end of its bill's list. */
    private int nextPos(SQLiteDatabase d, long billId) {
        try (Cursor c = d.rawQuery("SELECT COALESCE(MAX(pos)+1, 0) FROM expenses WHERE bill_id=?",
                new String[]{Long.toString(billId)})) {
            return c.moveToNext() ? c.getInt(0) : 0;
        }
    }

    // ---------- bills ----------
    List<Model.Bill> bills() {
        List<Model.Bill> out = new ArrayList<>();
        try (Cursor c = getReadableDatabase().rawQuery(
                "SELECT id, name, currency, created_at FROM bills WHERE archived=0 ORDER BY created_at DESC", null)) {
            while (c.moveToNext())
                out.add(new Model.Bill(c.getLong(0), c.getString(1), c.getString(2), c.getLong(3)));
        }
        return out;
    }

    List<Model.Bill> archivedBills() {
        List<Model.Bill> out = new ArrayList<>();
        try (Cursor c = getReadableDatabase().rawQuery(
                "SELECT id, name, currency, created_at FROM bills WHERE archived=1 ORDER BY created_at DESC", null)) {
            while (c.moveToNext())
                out.add(new Model.Bill(c.getLong(0), c.getString(1), c.getString(2), c.getLong(3)));
        }
        return out;
    }

    void setArchived(long id, boolean on) {
        ContentValues v = new ContentValues();
        v.put("archived", on ? 1 : 0);
        getWritableDatabase().update("bills", v, "id=?", new String[]{Long.toString(id)});
    }

    Model.Bill bill(long id) {
        try (Cursor c = getReadableDatabase().rawQuery(
                "SELECT id, name, currency, created_at FROM bills WHERE id=?", new String[]{Long.toString(id)})) {
            if (c.moveToNext()) return new Model.Bill(c.getLong(0), c.getString(1), c.getString(2), c.getLong(3));
        }
        return null;
    }

    long addBill(String name, String currency) {
        ContentValues v = new ContentValues();
        v.put("name", name);
        v.put("currency", currency);
        v.put("created_at", System.currentTimeMillis());
        return getWritableDatabase().insert("bills", null, v);
    }

    void renameBill(long id, String name) {
        ContentValues v = new ContentValues();
        v.put("name", name);
        getWritableDatabase().update("bills", v, "id=?", new String[]{Long.toString(id)});
    }

    void setDate(long id, long millis) {
        ContentValues v = new ContentValues();
        v.put("created_at", millis);
        getWritableDatabase().update("bills", v, "id=?", new String[]{Long.toString(id)});
    }

    void setCurrency(long id, String code) {
        ContentValues v = new ContentValues();
        v.put("currency", code);
        getWritableDatabase().update("bills", v, "id=?", new String[]{Long.toString(id)});
    }

    /** Removes the bill with its people, expenses and shares. */
    void deleteBill(long id) {
        SQLiteDatabase d = getWritableDatabase();
        String[] arg = {Long.toString(id)};
        d.delete("shares", "expense_id IN (SELECT id FROM expenses WHERE bill_id=?)", arg);
        d.delete("expenses", "bill_id=?", arg);
        d.delete("people", "bill_id=?", arg);
        d.delete("bills", "id=?", arg);
    }

    void deleteAll() {
        SQLiteDatabase d = getWritableDatabase();
        d.delete("shares", null, null);
        d.delete("expenses", null, null);
        d.delete("people", null, null);
        d.delete("bills", null, null);
    }

    // ---------- people ----------
    List<Model.Person> people(long billId) {
        List<Model.Person> out = new ArrayList<>();
        try (Cursor c = getReadableDatabase().rawQuery(
                "SELECT id, bill_id, name, pos, item, paid, paid_cents FROM people WHERE bill_id=? ORDER BY pos, id",
                new String[]{Long.toString(billId)})) {
            while (c.moveToNext()) {
                Model.Person p = new Model.Person(c.getLong(0), c.getLong(1), c.getString(2), c.getInt(3));
                p.item = c.getString(4) == null ? "" : c.getString(4);
                p.paid = c.getString(5) == null ? "" : c.getString(5);
                p.paidCents = c.getLong(6);
                out.add(p);
            }
        }
        return out;
    }

    long addPerson(long billId, String name, String item, long paidCents) {
        ContentValues v = new ContentValues();
        v.put("bill_id", billId);
        v.put("name", name);
        v.put("item", item);
        v.put("paid_cents", paidCents);
        v.put("pos", people(billId).size());
        long id = getWritableDatabase().insert("people", null, v);
        syncContribution(id);
        // the others' contributions are split over the participants, so a new one joins them
        resplitContributions(billId);
        return id;
    }

    void updatePerson(long id, String name, String item, long paidCents) {
        ContentValues v = new ContentValues();
        v.put("name", name);
        v.put("item", item);
        v.put("paid_cents", paidCents);
        v.put("paid", "");
        getWritableDatabase().update("people", v, "id=?", new String[]{Long.toString(id)});
        syncContribution(id);
    }

    Model.Person person(long id) {
        try (Cursor c = getReadableDatabase().rawQuery(
                "SELECT id, bill_id, name, pos, item, paid, paid_cents FROM people WHERE id=?",
                new String[]{Long.toString(id)})) {
            if (c.moveToNext()) {
                Model.Person p = new Model.Person(c.getLong(0), c.getLong(1), c.getString(2), c.getInt(3));
                p.item = c.getString(4) == null ? "" : c.getString(4);
                p.paid = c.getString(5) == null ? "" : c.getString(5);
                p.paidCents = c.getLong(6);
                return p;
            }
        }
        return null;
    }

    /** The expense that stands for a participant's own الدفع line, or null when they paid nothing. */
    Model.Expense contribution(long personId) {
        Model.Expense e = null;
        try (Cursor c = getReadableDatabase().rawQuery(
                "SELECT id, bill_id, title, cents, payer_id, mode, pos FROM expenses WHERE src_person=?",
                new String[]{Long.toString(personId)})) {
            if (c.moveToNext())
                e = new Model.Expense(c.getLong(0), c.getLong(1), c.getString(2), c.getLong(3),
                        c.getLong(4), c.getString(5), c.getInt(6));
        }
        if (e != null) { e.srcPerson = personId; shares(e); }
        return e;
    }

    /**
     * Keep the expense that a participant's الدفع line stands for in step with the participant: created when they
     * pay something, updated when the amount or the item changes, removed when they pay nothing.
     */
    private void syncContribution(long personId) {
        Model.Person p = person(personId);
        if (p == null) return;
        Model.Expense e = contribution(personId);
        if (p.paidCents <= 0) {
            if (e != null) deleteExpense(e.id);
            return;
        }
        if (e == null) {
            List<Long> ids = new ArrayList<>();
            for (Model.Person q : people(p.billId)) ids.add(q.id);
            e = Split.contribution(p, ids);
        }
        e.title = p.item;
        e.cents = p.paidCents;
        e.payerId = p.id;
        e.mode = Split.EQUAL;
        e.srcPerson = p.id;
        e.excluded.clear();
        e.shares.clear();       // saveExpense fixes them from the mode and the bill's participants
        saveExpense(e);
    }

    /** The bill's participants changed: split every contribution over them again. A hand-added expense keeps its shares. */
    private void resplitContributions(long billId) {
        for (Model.Expense e : expenses(billId))
            if (e.srcPerson > 0 && Split.EQUAL.equals(e.mode)) saveExpense(e);
    }

    /** True when the person paid nothing and has no shares, so removing them leaves the bill correct. */
    boolean canDeletePerson(long personId) {
        SQLiteDatabase d = getReadableDatabase();
        // the participant's own الدفع line is removed with them, so it does not count here
        try (Cursor c = d.rawQuery("SELECT COUNT(*) FROM expenses WHERE payer_id=? AND src_person<>?",
                new String[]{Long.toString(personId), Long.toString(personId)})) {
            if (c.moveToNext() && c.getLong(0) > 0) return false;
        }
        try (Cursor c = d.rawQuery("SELECT COUNT(*) FROM shares s JOIN expenses e ON e.id=s.expense_id"
                + " WHERE s.person_id=? AND e.src_person<>? AND (s.cents<>0 OR s.excluded<>0)",
                new String[]{Long.toString(personId), Long.toString(personId)})) {
            return !(c.moveToNext() && c.getLong(0) > 0);
        }
    }

    void deletePerson(long personId) {
        Model.Person gone = person(personId);
        Model.Expense own = contribution(personId);
        if (own != null) deleteExpense(own.id);
        SQLiteDatabase d = getWritableDatabase();
        String[] arg = {Long.toString(personId)};
        d.delete("shares", "person_id=?", arg);
        d.delete("people", "id=?", arg);
        // the contributions still on the bill are split over the participants that are left
        if (gone != null) resplitContributions(gone.billId);
    }

    // ---------- expenses ----------
    List<Model.Expense> expenses(long billId) {
        List<Model.Expense> out = new ArrayList<>();
        SQLiteDatabase d = getReadableDatabase();
        try (Cursor c = d.rawQuery("SELECT id, bill_id, title, cents, payer_id, mode, pos, src_person FROM expenses"
                + " WHERE bill_id=? ORDER BY pos, id", new String[]{Long.toString(billId)})) {
            while (c.moveToNext()) {
                Model.Expense e = new Model.Expense(c.getLong(0), c.getLong(1), c.getString(2), c.getLong(3),
                        c.getLong(4), c.getString(5), c.getInt(6));
                e.srcPerson = c.getLong(7);
                out.add(e);
            }
        }
        for (Model.Expense e : out) shares(e);
        return out;
    }

    Model.Expense expense(long id) {
        Model.Expense e = null;
        try (Cursor c = getReadableDatabase().rawQuery(
                "SELECT id, bill_id, title, cents, payer_id, mode, pos, src_person FROM expenses WHERE id=?",
                new String[]{Long.toString(id)})) {
            if (c.moveToNext()) {
                e = new Model.Expense(c.getLong(0), c.getLong(1), c.getString(2), c.getLong(3),
                        c.getLong(4), c.getString(5), c.getInt(6));
                e.srcPerson = c.getLong(7);
            }
        }
        if (e != null) shares(e);
        return e;
    }

    private void shares(Model.Expense e) {
        try (Cursor c = getReadableDatabase().rawQuery(
                "SELECT person_id, cents, excluded FROM shares WHERE expense_id=?",
                new String[]{Long.toString(e.id)})) {
            while (c.moveToNext()) {
                if (c.getInt(2) != 0) e.excluded.add(c.getLong(0));
                e.shares.put(c.getLong(0), c.getLong(1));
            }
        }
    }

    /** Insert or update an expense and its per-person rows in one transaction. */
    void saveExpense(Model.Expense e) {
        // fix the shares here, so the screens, the seeds and any later caller store the same thing
        java.util.List<Long> ids = new java.util.ArrayList<>();
        for (Model.Person p : people(e.billId)) ids.add(p.id);
        Split.materialise(e, ids);
        SQLiteDatabase d = getWritableDatabase();
        d.beginTransaction();
        try {
            ContentValues v = new ContentValues();
            v.put("bill_id", e.billId);
            v.put("title", e.title);
            v.put("cents", e.cents);
            v.put("payer_id", e.payerId);
            v.put("mode", e.mode);
            v.put("src_person", e.srcPerson);
            if (e.id > 0) {
                d.update("expenses", v, "id=?", new String[]{Long.toString(e.id)});
            } else {
                v.put("pos", expenses(e.billId).size());
                e.id = d.insert("expenses", null, v);
            }
            d.delete("shares", "expense_id=?", new String[]{Long.toString(e.id)});
            for (java.util.Map.Entry<Long, Long> s : e.shares.entrySet()) {
                ContentValues sv = new ContentValues();
                sv.put("expense_id", e.id);
                sv.put("person_id", s.getKey());
                sv.put("cents", s.getValue());
                sv.put("excluded", e.excluded.contains(s.getKey()) ? 1 : 0);
                d.insert("shares", null, sv);
            }
            d.setTransactionSuccessful();
        } finally {
            d.endTransaction();
        }
        // a contribution belongs to its participant: keep their line in step when the expense is edited
        if (e.srcPerson > 0) {
            ContentValues pv = new ContentValues();
            pv.put("item", e.title);
            pv.put("paid_cents", e.cents);
            getWritableDatabase().update("people", pv, "id=?", new String[]{Long.toString(e.srcPerson)});
        }
    }

    void deleteExpense(long id) {
        SQLiteDatabase d = getWritableDatabase();
        String[] arg = {Long.toString(id)};
        d.delete("shares", "expense_id=?", arg);
        d.delete("expenses", "id=?", arg);
    }
}
