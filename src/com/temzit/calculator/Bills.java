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
    private static final int VERSION = 3;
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
                + " paid TEXT NOT NULL DEFAULT '')");
        d.execSQL("CREATE TABLE expenses(id INTEGER PRIMARY KEY AUTOINCREMENT, bill_id INTEGER NOT NULL,"
                + " title TEXT NOT NULL, cents INTEGER NOT NULL, payer_id INTEGER NOT NULL,"
                + " mode TEXT NOT NULL, pos INTEGER NOT NULL)");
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
                "SELECT id, bill_id, name, pos, item, paid FROM people WHERE bill_id=? ORDER BY pos, id",
                new String[]{Long.toString(billId)})) {
            while (c.moveToNext()) {
                Model.Person p = new Model.Person(c.getLong(0), c.getLong(1), c.getString(2), c.getInt(3));
                p.item = c.getString(4);
                p.paid = c.getString(5);
                out.add(p);
            }
        }
        return out;
    }

    long addPerson(long billId, String name, String item, String paid) {
        ContentValues v = new ContentValues();
        v.put("bill_id", billId);
        v.put("name", name);
        v.put("item", item);
        v.put("paid", paid);
        v.put("pos", people(billId).size());
        return getWritableDatabase().insert("people", null, v);
    }

    void updatePerson(long id, String name, String item, String paid) {
        ContentValues v = new ContentValues();
        v.put("name", name);
        v.put("item", item);
        v.put("paid", paid);
        getWritableDatabase().update("people", v, "id=?", new String[]{Long.toString(id)});
    }

    /** True when the person paid nothing and has no shares, so removing them leaves the bill correct. */
    boolean canDeletePerson(long personId) {
        SQLiteDatabase d = getReadableDatabase();
        try (Cursor c = d.rawQuery("SELECT COUNT(*) FROM expenses WHERE payer_id=?",
                new String[]{Long.toString(personId)})) {
            if (c.moveToNext() && c.getLong(0) > 0) return false;
        }
        try (Cursor c = d.rawQuery("SELECT COUNT(*) FROM shares WHERE person_id=? AND (cents<>0 OR excluded<>0)",
                new String[]{Long.toString(personId)})) {
            return !(c.moveToNext() && c.getLong(0) > 0);
        }
    }

    void deletePerson(long personId) {
        SQLiteDatabase d = getWritableDatabase();
        String[] arg = {Long.toString(personId)};
        d.delete("shares", "person_id=?", arg);
        d.delete("people", "id=?", arg);
    }

    // ---------- expenses ----------
    List<Model.Expense> expenses(long billId) {
        List<Model.Expense> out = new ArrayList<>();
        SQLiteDatabase d = getReadableDatabase();
        try (Cursor c = d.rawQuery("SELECT id, bill_id, title, cents, payer_id, mode, pos FROM expenses"
                + " WHERE bill_id=? ORDER BY pos, id", new String[]{Long.toString(billId)})) {
            while (c.moveToNext())
                out.add(new Model.Expense(c.getLong(0), c.getLong(1), c.getString(2), c.getLong(3),
                        c.getLong(4), c.getString(5), c.getInt(6)));
        }
        for (Model.Expense e : out) shares(e);
        return out;
    }

    Model.Expense expense(long id) {
        Model.Expense e = null;
        try (Cursor c = getReadableDatabase().rawQuery(
                "SELECT id, bill_id, title, cents, payer_id, mode, pos FROM expenses WHERE id=?",
                new String[]{Long.toString(id)})) {
            if (c.moveToNext())
                e = new Model.Expense(c.getLong(0), c.getLong(1), c.getString(2), c.getLong(3),
                        c.getLong(4), c.getString(5), c.getInt(6));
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
    }

    void deleteExpense(long id) {
        SQLiteDatabase d = getWritableDatabase();
        String[] arg = {Long.toString(id)};
        d.delete("shares", "expense_id=?", arg);
        d.delete("expenses", "id=?", arg);
    }
}
