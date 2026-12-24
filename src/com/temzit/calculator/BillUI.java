package com.temzit.calculator;

import android.app.Dialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Typeface;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.os.Build;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.PopupWindow;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** The bill-split tool: bills, participants, expenses, settlement, report and settings. */
final class BillUI {
    private final MainActivity a;
    private final Bills db;

    BillUI(MainActivity a) {
        this.a = a;
        this.db = Bills.get(a);
    }

    private String tr(String s) { return a.tr(s); }

    private void toast(String s) { Toast.makeText(a, tr(s), Toast.LENGTH_SHORT).show(); }

    private LinearLayout card() {
        LinearLayout c = new LinearLayout(a);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setBackground(a.rr(Theme.card(), 20, 0, 0));
        c.setPadding(a.dp(16), a.dp(14), a.dp(16), a.dp(14));
        return c;
    }

    private TextView pill(String label, boolean on, View.OnClickListener l) {
        TextView t = a.tv(label, 15, on ? 0xFFFFFFFF : Theme.txt(), Gravity.CENTER);
        t.setBackground(a.rr(on ? Theme.ACCENT : Theme.chip(), 20, 0, 0));
        t.setPadding(a.dp(14), a.dp(9), a.dp(14), a.dp(9));
        t.setOnClickListener(l);
        return t;
    }

    private TextView pillSmall(String label, boolean on, View.OnClickListener l) {
        TextView t = a.tv(label, 13.5f, on ? 0xFFFFFFFF : Theme.txt(), Gravity.CENTER);
        t.setBackground(a.rr(on ? Theme.ACCENT : Theme.chip(), 18, 0, 0));
        t.setPadding(a.dp(6), a.dp(9), a.dp(6), a.dp(9));
        t.setSingleLine(true);
        t.setOnClickListener(l);
        return t;
    }

    private FrameLayout header(String title, int endIcon, View.OnClickListener endClick) {
        FrameLayout h = a.topBar();
        h.addView(a.iconBtn(Icons.BACK, Theme.icon(), a.ST(), v -> showBills()));
        TextView t = a.tv(title, 21, Theme.txt(), Gravity.CENTER);
        h.addView(t, new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));
        if (endIcon >= 0) h.addView(a.iconBtn(endIcon, Theme.icon(), a.EN(), endClick));
        return h;
    }

    /** A section title with its icon, and a «+» at the end side when the section can be added to. */
    /** Space between a section icon and its title: on the title side, whichever way the row runs. */
    private LinearLayout.LayoutParams iconLp(int size) {
        LinearLayout.LayoutParams p = a.lp(size, size, 0);
        if (a.rtl) p.leftMargin = a.dp(10); else p.rightMargin = a.dp(10);
        return p;
    }

    /** One of the supplied Tabler outline icons, tinted with the app's icon colour. */
    private android.widget.ImageView tbIcon(int res, int color, float sizeDp) {
        android.widget.ImageView v = new android.widget.ImageView(a);
        v.setImageResource(res);
        v.setColorFilter(color);
        v.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);
        v.setClickable(false);
        int px = a.dp((int) sizeDp);
        v.setLayoutParams(a.lp(px, px, 0));
        return v;
    }

    private View sectionLabel(int icon, String label, View.OnClickListener addClick) {
        LinearLayout row = new LinearLayout(a);
        row.setGravity(Gravity.CENTER_VERTICAL);
        View ic = tbIcon(icon, Theme.ACCENT, 20);
        TextView t = a.tv(label, 17, Theme.txt(), a.ST());
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setPadding(a.dp(8), 0, 0, 0);
        // the row lays out left to right, so in Arabic the icon goes in last to sit at the start side
        if (addClick != null) {
            IconView plus = new IconView(a, Icons.PLUS, Theme.ACCENT, 22);
            plus.setOnClickListener(addClick);
            if (a.rtl) row.addView(plus, a.lp(a.dp(44), a.dp(44), 0));
            row.addView(t, a.lp(0, -2, 1));
            row.addView(ic, iconLp(a.dp(22)));
            if (!a.rtl) row.addView(plus, a.lp(a.dp(44), a.dp(44), 0));
        } else {
            row.addView(t, a.lp(0, -2, 1));
            row.addView(ic, iconLp(a.dp(22)));
        }
        return row;
    }

    /** A start-side view and an end-side view in one row: in Arabic the start side is the right, so it goes in last. */
    private void startEnd(LinearLayout row, View start, View end, int gapDp) {
        LinearLayout.LayoutParams sp = a.lp(0, -2, 1);
        LinearLayout.LayoutParams ep = a.lp(-2, -2, 0);
        if (a.rtl) {
            ep.rightMargin = a.dp(gapDp);
            row.addView(end, ep);
            row.addView(start, sp);
        } else {
            ep.leftMargin = a.dp(gapDp);
            row.addView(start, sp);
            row.addView(end, ep);
        }
    }

    /** Layout params for the amount at the end of a row, with a gap from the name. */
    private LinearLayout.LayoutParams endLp() {
        LinearLayout.LayoutParams p = a.lp(-2, -2, 0);
        p.leftMargin = a.dp(10);
        return p;
    }

    /** A signed amount, as its own view, so the sign and the digits keep their order. */
    static String signed(long cents, String cur, boolean arabic) {
        return (cents > 0 ? "+" : "") + Money.fmt(cents, cur, arabic);
    }

    /** An amount in its own view, laid out left to right: the number then its currency, never reordered. */
    private TextView amount(String text, float size, int color, int gravity) {
        TextView t = a.tv(text, size, color, gravity);
        t.setTextDirection(View.TEXT_DIRECTION_LTR);
        return t;
    }

    /** A label in the bill page: the paragraph direction is stated, not left to the numbers in it. */
    private TextView label(String text, float size, int color, int gravity) {
        TextView t = a.tv(text, size, color, gravity);
        t.setTextDirection(a.rtl ? View.TEXT_DIRECTION_RTL : View.TEXT_DIRECTION_LTR);
        return t;
    }

    /** «دفع 300.00 د.م · حصته 185.00 د.م» as separate views: no run can reorder another. */
    private LinearLayout paidShare(long paid, long owed, String currency) {
        LinearLayout row = new LinearLayout(a);
        row.setGravity(Gravity.CENTER_VERTICAL);
        View paidLabel = label(tr("دفع"), 13, Theme.txt2(), Gravity.CENTER_VERTICAL);
        View paidAmount = amount(Money.fmt(paid, currency, a.rtl), 13, Theme.txt2(), Gravity.CENTER_VERTICAL);
        View dot = label("·", 13, Theme.txt2(), Gravity.CENTER_VERTICAL);
        View owedLabel = label(tr("حصته"), 13, Theme.txt2(), Gravity.CENTER_VERTICAL);
        View owedAmount = amount(Money.fmt(owed, currency, a.rtl), 13, Theme.txt2(), Gravity.CENTER_VERTICAL);
        // the row lays out left to right, so in Arabic the first part goes in last
        View[] parts = a.rtl
                ? new View[]{owedAmount, owedLabel, dot, paidAmount, paidLabel}
                : new View[]{paidLabel, paidAmount, dot, owedLabel, owedAmount};
        for (int i = 0; i < parts.length; i++) {
            row.addView(parts[i], a.lp(-2, -2, 0));
            if (i < parts.length - 1) {
                LinearLayout.LayoutParams sp = a.lp(a.dp(4), -2, 0);
                row.addView(new View(a), sp);
            }
        }
        return row;
    }

    private LinearLayout.LayoutParams gap(int top) {
        LinearLayout.LayoutParams p = a.lp(-1, -2, 0);
        p.topMargin = a.dp(top);
        return p;
    }

    static String dateOf(long millis) {
        java.util.Calendar c = java.util.Calendar.getInstance();
        c.setTimeInMillis(millis);
        return String.format(Locale.US, "%04d/%02d/%02d", c.get(java.util.Calendar.YEAR),
                c.get(java.util.Calendar.MONTH) + 1, c.get(java.util.Calendar.DAY_OF_MONTH));
    }

    // ---------- bills list ----------
    void showBills() {
        a.screen = 3;
        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        if (a.billSelect) {
            FrameLayout bar = a.topBar();
            bar.addView(a.iconBtn(Icons.CLOSE, Theme.icon(), a.ST(), v -> { exitBillSelect(); showBills(); }));
            TextView t = a.tv(a.billSel.size() + " " + tr("محدّد"), 19, Theme.txt(), Gravity.CENTER);
            bar.addView(t, new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));
            col.addView(bar);
        } else {
            col.addView(header(tr("قسم الفاتورة"), Icons.PLUS, v -> newBill()));
        }
        ScrollView sv = new ScrollView(a);
        LinearLayout body = new LinearLayout(a);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(a.dp(17), 0, a.dp(17), a.dp(28));
        sv.addView(body);
        col.addView(sv, a.lp(-1, 0, 1));
        List<Model.Bill> bills = db.bills();
        if (bills.isEmpty()) {
            TextView e = a.tv("لا توجد فواتير", 18, Theme.txt2(), Gravity.CENTER);
            e.setPadding(0, a.dp(120), 0, 0);
            body.addView(e, a.lp(-1, -2, 0));
            TextView go = pill("فاتورة جديدة", true, v -> newBill());
            body.addView(go, gap(24));
        }
        for (final Model.Bill b : bills) {
            LinearLayout c = card();
            TextView nm = a.tv(b.name, 18, Theme.txt(), a.ST());
            nm.setTypeface(Typeface.DEFAULT_BOLD);
            c.addView(nm, a.lp(-1, -2, 0));
            int n = db.people(b.id).size();
            TextView sub = a.tv(n + " " + tr("مشارك") + " · " + Money.fmt(totalOf(b.id), b.currency, a.rtl), 14, Theme.txt2(), a.ST());
            c.addView(sub, gap(6));
            TextView dt = a.tv(dateOf(b.createdAt) + " · " + b.currency, 13, Theme.label(), a.ST());
            c.addView(dt, gap(4));
            final boolean picked = a.billSel.contains(b.id);
            if (picked) c.setBackground(a.rr(Theme.soft(), 20, 2, Theme.ACCENT));
            c.setOnClickListener(v -> { if (a.billSelect) { toggleBill(b.id); } else showBill(b.id); });
            c.setOnLongClickListener(v -> { pickBill(b.id); return true; });
            if (a.firstCard == null) { a.firstCard = c; a.firstBill = b; }
            body.addView(c, gap(10));
        }
        int archived = db.archivedBills().size();
        if (archived > 0) {
            LinearLayout row = new LinearLayout(a);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(a.dp(6), a.dp(14), a.dp(6), a.dp(10));
            IconView ic = new IconView(a, Icons.ARCHIVE, Theme.txt2(), 18);
            ic.setClickable(false);
            row.addView(ic, a.lp(a.dp(20), a.dp(20), 0));
            TextView t = a.tv(tr("المؤرشفة") + " (" + archived + ")", 14, Theme.txt2(), a.ST());
            t.setPadding(a.dp(8), 0, 0, 0);
            row.addView(t, a.lp(0, -2, 1));
            row.setOnClickListener(v -> showArchived());
            body.addView(row, a.lp(-1, -2, 0));
        }
        if (a.billSelect) col.addView(selectBar());
        a.setScreen(col);
        if (a.openBillMenu && !bills.isEmpty()) {   // screen test hook: pick bills without touching the screen
            a.openBillMenu = false;
            a.billSelect = true;
            a.billSel.add(bills.get(0).id);
            if (a.openBillSel2 && bills.size() > 1) a.billSel.add(bills.get(1).id);
            a.openBillSel2 = false;
            showBills();
        }
    }

    private long totalOf(long billId) {
        long t = 0;
        for (Model.Expense e : db.expenses(billId)) t += e.cents;
        return t;
    }

    /** Long press picks one bill; tapping further cards adds them. */
    private void pickBill(long id) {
        a.billSelect = true;
        a.billSel.add(id);
        showBills();
    }

    private void toggleBill(long id) {
        if (!a.billSel.remove(id)) a.billSel.add(id);
        if (a.billSel.isEmpty()) a.billSelect = false;
        showBills();
    }

    private void exitBillSelect() {
        a.billSelect = false;
        a.billSel.clear();
    }

    /** One action of the selection bar: icon over its label. */
    private LinearLayout actionBtn(int icon, String label, int color, View.OnClickListener l) {
        LinearLayout b = new LinearLayout(a);
        b.setOrientation(LinearLayout.VERTICAL);
        b.setGravity(Gravity.CENTER);
        b.setPadding(0, a.dp(10), 0, a.dp(9));
        IconView ic = new IconView(a, icon, color, 21);
        ic.setClickable(false);
        b.addView(ic, a.lp(a.dp(22), a.dp(22), 0));
        TextView t = a.tv(label, 13, color, Gravity.CENTER);
        t.setSingleLine(true);
        t.setPadding(0, a.dp(6), 0, 0);
        b.addView(t, a.lp(-1, -2, 0));
        b.setOnClickListener(l);
        return b;
    }

    /** The actions for the picked bills: rename only when exactly one is picked. */
    private LinearLayout selectBar() {
        final int n = a.billSel.size();
        LinearLayout bar = new LinearLayout(a);
        bar.setBackground(a.rr(Theme.card(), 22, 0, 0));
        bar.setPadding(a.dp(4), a.dp(2), a.dp(4), a.dp(2));
        LinearLayout ren = actionBtn(Icons.NOTE, "إعادة التسمية", Theme.txt(), v -> {
            List<Long> ids = new ArrayList<>(a.billSel);
            if (ids.isEmpty()) return;
            Model.Bill b = db.bill(ids.get(0));
            exitBillSelect();
            if (b != null) renameBill(b);
        });
        LinearLayout arc = actionBtn(Icons.ARCHIVE, "أرشفة", Theme.txt(), v -> {
            for (Long id : new ArrayList<>(a.billSel)) db.setArchived(id, true);
            exitBillSelect();
            toast("تمت الأرشفة");
            showBills();
        });
        LinearLayout del = actionBtn(Icons.TRASH, "حذف", Theme.DANGER, v -> {
            final List<Long> ids = new ArrayList<>(a.billSel);
            if (ids.isEmpty()) return;
            String msg = ids.size() == 1 ? tr("حذف الفاتورة؟") : String.format(tr("حذف %d فواتير؟"), ids.size());
            a.confirm(msg, () -> {
                for (Long id : ids) db.deleteBill(id);
                exitBillSelect();
                showBills();
                toast("تم الحذف");
            });
        });
        // the start side of the row is the right in Arabic, so the first action goes in last
        if (a.rtl) {
            bar.addView(del, a.lp(0, -2, 1));
            bar.addView(arc, a.lp(0, -2, 1));
            if (n == 1) bar.addView(ren, a.lp(0, -2, 1));
        } else {
            if (n == 1) bar.addView(ren, a.lp(0, -2, 1));
            bar.addView(arc, a.lp(0, -2, 1));
            bar.addView(del, a.lp(0, -2, 1));
        }
        LinearLayout wrap = new LinearLayout(a);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.setPadding(a.dp(14), 0, a.dp(14), a.dp(14));
        wrap.addView(bar, a.lp(-1, -2, 0));
        return wrap;
    }

    private void closeMenu() { a.closeMenu(); }

    /** Ask for a new name for the bill. */
    private void renameBill(final Model.Bill b) {
        final LinearLayout c = new LinearLayout(a);
        c.setOrientation(LinearLayout.VERTICAL);
        TextView ttl = a.tv("إعادة التسمية", 19, Theme.txt(), Gravity.CENTER);
        ttl.setTypeface(Typeface.DEFAULT_BOLD);
        c.addView(ttl, a.lp(-1, -2, 0));
        final EditText nameF = field("اسم جديد", b.name, false);
        c.addView(nameF, gap(16));
        final Dialog[] holder = new Dialog[1];
        LinearLayout bt = new LinearLayout(a);
        bt.addView(pill("إلغاء", false, v -> holder[0].dismiss()), a.lp(0, -2, 1));
        TextView ok = pill("حفظ", true, v -> {
            String n = nameF.getText().toString().trim();
            if (n.isEmpty()) { toast("اسم جديد"); return; }
            db.renameBill(b.id, n);
            holder[0].dismiss();
            showBills();
        });
        LinearLayout.LayoutParams okp = a.lp(0, -2, 1);
        okp.leftMargin = a.dp(8);
        bt.addView(ok, okp);
        c.addView(bt, gap(18));
        holder[0] = sheet(c, false);
    }

    /** The bills that were archived, each with a way back. */
    void showArchived() {
        a.screen = 7;
        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        FrameLayout h = a.topBar();
        h.addView(a.iconBtn(Icons.BACK, Theme.icon(), a.ST(), v -> showBills()));
        TextView t = a.tv(tr("المؤرشفة"), 21, Theme.txt(), Gravity.CENTER);
        h.addView(t, new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));
        col.addView(h);
        ScrollView sv = new ScrollView(a);
        LinearLayout body = new LinearLayout(a);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(a.dp(17), 0, a.dp(17), a.dp(28));
        sv.addView(body);
        col.addView(sv, a.lp(-1, 0, 1));
        List<Model.Bill> bills = db.archivedBills();
        if (bills.isEmpty()) {
            TextView e = a.tv("لا توجد فواتير مؤرشفة", 17, Theme.txt2(), Gravity.CENTER);
            e.setPadding(0, a.dp(120), 0, 0);
            body.addView(e, a.lp(-1, -2, 0));
        }
        for (final Model.Bill b : bills) {
            LinearLayout c = card();
            TextView nm = a.tv(b.name, 17, Theme.txt(), a.ST());
            nm.setTypeface(Typeface.DEFAULT_BOLD);
            c.addView(nm, a.lp(-1, -2, 0));
            c.addView(a.tv(dateOf(b.createdAt) + " · " + Money.fmt(totalOf(b.id), b.currency, a.rtl), 13, Theme.txt2(), a.ST()), gap(6));
            LinearLayout row = new LinearLayout(a);
            row.setGravity(Gravity.CENTER_VERTICAL);
            TextView back = pill("استعادة", true, v -> {
                db.setArchived(b.id, false);
                toast("تمت الاستعادة");
                showArchived();
            });
            row.addView(back, a.lp(-2, -2, 0));
            IconView del = new IconView(a, Icons.TRASH, Theme.DANGER, 20);
            del.setOnClickListener(v -> a.confirm(tr("حذف الفاتورة؟"), () -> { db.deleteBill(b.id); showArchived(); }));
            LinearLayout.LayoutParams dp2 = a.lp(a.dp(44), a.dp(44), 0);
            dp2.leftMargin = a.dp(8);
            row.addView(del, dp2);
            c.addView(row, gap(10));
            c.setOnClickListener(v -> showBill(b.id));
            body.addView(c, gap(10));
        }
        a.setScreen(col);
    }

    private void confirmDeleteBill(final Model.Bill b) {
        a.confirm(tr("حذف الفاتورة؟"), () -> { db.deleteBill(b.id); showBills(); });
    }

    // ---------- one bill ----------
    void showBill(final long id) {
        a.billId = id;
        a.screen = 4;
        final Model.Bill b = db.bill(id);
        if (b == null) { showBills(); return; }
        final List<Model.Person> people = db.people(id);
        final List<Model.Expense> exps = db.expenses(id);
        final Split.Totals tot = Split.totals(people, exps);
        final Map<Long, String> names = new LinkedHashMap<>();
        for (Model.Person p : people) names.put(p.id, p.name);

        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        col.addView(header(b.name, Icons.PLUS, v -> editExpense(id, -1)));
        ScrollView sv = new ScrollView(a);
        LinearLayout body = new LinearLayout(a);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(a.dp(17), 0, a.dp(17), a.dp(28));
        sv.addView(body);
        col.addView(sv, a.lp(-1, 0, 1));

        // the bill's date and currency, both changeable: plain grey lines, no card
        LinearLayout meta = new LinearLayout(a);
        meta.setOrientation(LinearLayout.VERTICAL);
        meta.setPadding(a.dp(2), 0, a.dp(2), 0);
        TextView dateRow = label(tr("التاريخ") + ": " + dateOf(b.createdAt), 14, Theme.txt2(), a.ST());
        dateRow.setPadding(0, a.dp(2), 0, a.dp(6));
        dateRow.setOnClickListener(v -> pickDate(b, millis -> {
            db.setDate(b.id, millis);
            String auto = tr("فاتورة") + " " + dateOf(b.createdAt);
            if (b.name.equals(auto)) db.renameBill(b.id, tr("فاتورة") + " " + dateOf(millis));
            showBill(b.id);
        }));
        meta.addView(dateRow, a.lp(-1, -2, 0));
        TextView curRow = label(tr("العملة") + ": " + Money.name(b.currency, a.rtl) + " (" + b.currency + ")", 14, Theme.txt2(), a.ST());
        curRow.setPadding(0, a.dp(6), 0, a.dp(2));
        curRow.setOnClickListener(v -> pickCurrency(b.currency, code -> { db.setCurrency(b.id, code); showBill(b.id); }));
        meta.addView(curRow, a.lp(-1, -2, 0));
        body.addView(meta, gap(10));

        // participants
        body.addView(sectionLabel(R.drawable.ic_tb_users, tr("المشاركون"), v -> addPerson(id)), gap(18));
        if (people.isEmpty()) {
            body.addView(a.tv("لا يوجد مشاركون", 15, Theme.txt2(), a.ST()), gap(8));
        }
        for (final Model.Person p : people) {
            LinearLayout c = card();
            LinearLayout top = new LinearLayout(a);
            top.setGravity(Gravity.CENTER_VERTICAL);
            long paid = tot.paid.containsKey(p.id) ? tot.paid.get(p.id) : 0;
            startEnd(top, a.tv(p.name, 16, Theme.txt(), a.ST()),
                    amount(Money.fmt(paid, b.currency, a.rtl), 14, Theme.txt2(), Gravity.CENTER_VERTICAL), 10);
            c.addView(top, a.lp(-1, -2, 0));
            if (!p.item.isEmpty() || !p.paid.isEmpty()) {
                StringBuilder extra = new StringBuilder();
                if (!p.item.isEmpty()) extra.append(tr("السلعة")).append(": ").append(p.item);
                if (!p.paid.isEmpty()) {
                    if (extra.length() > 0) extra.append(" · ");
                    extra.append(tr("الدفع")).append(": ").append(p.paid);
                }
                c.addView(a.tv(extra.toString(), 13, Theme.txt2(), a.ST()), gap(6));
            }
            c.setOnClickListener(v -> editPerson(id, p));
            c.setOnLongClickListener(v -> { confirmDeletePerson(p); return true; });
            body.addView(c, gap(8));
        }

        // expenses
        body.addView(sectionLabel(R.drawable.ic_tb_wallet, tr("المصاريف"), v -> editExpense(id, -1)), gap(18));
        if (exps.isEmpty()) body.addView(a.tv("لا توجد مصاريف", 15, Theme.txt2(), a.ST()), gap(8));
        for (final Model.Expense e : exps) {
            LinearLayout c = card();
            LinearLayout top = new LinearLayout(a);
            top.setGravity(Gravity.CENTER_VERTICAL);
            startEnd(top, a.tv(titleOf(e), 16, Theme.txt(), a.ST()),
                    amount(Money.fmt(e.cents, b.currency, a.rtl), 16, Theme.txt(), Gravity.CENTER_VERTICAL), 10);
            c.addView(top, a.lp(-1, -2, 0));
            String payer = names.containsKey(e.payerId) ? names.get(e.payerId) : "";
            c.addView(a.tv(tr("دفعها") + " " + payer + " · " + splitText(e, people), 13, Theme.txt2(), a.ST()), gap(6));
            c.setOnClickListener(v -> editExpense(id, e.id));
            c.setOnLongClickListener(v -> { confirmDeleteExpense(e); return true; });
            body.addView(c, gap(8));
        }

        // summary
        body.addView(sectionLabel(R.drawable.ic_tb_chart_bar, tr("الملخص"), null), gap(18));
        LinearLayout sum = card();
        LinearLayout tRow = new LinearLayout(a);
        tRow.setGravity(Gravity.CENTER_VERTICAL);
        startEnd(tRow, label(tr("المجموع"), 16, Theme.txt(), a.ST()),
                amount(Money.fmt(tot.total, b.currency, a.rtl), 18, Theme.ACCENT, Gravity.CENTER_VERTICAL), 10);
        sum.addView(tRow, a.lp(-1, -2, 0));
        for (Model.Person p : people) {
            long paid = tot.paid.containsKey(p.id) ? tot.paid.get(p.id) : 0;
            long owed = tot.owed.containsKey(p.id) ? tot.owed.get(p.id) : 0;
            long bal = tot.balance.containsKey(p.id) ? tot.balance.get(p.id) : 0;
            LinearLayout r = new LinearLayout(a);
            r.setGravity(Gravity.CENTER_VERTICAL);
            startEnd(r, a.tv(p.name, 15, Theme.txt(), a.ST()), paidShare(paid, owed, b.currency), 10);
            sum.addView(r, gap(10));
            LinearLayout r2 = new LinearLayout(a);
            r2.setGravity(Gravity.CENTER_VERTICAL);
            startEnd(r2, label(tr("الرصيد"), 13, Theme.label(), a.ST()),
                    amount(signed(bal, b.currency, a.rtl), 15,
                            bal >= 0 ? Theme.ACCENT : Theme.DANGER, Gravity.CENTER_VERTICAL), 10);
            sum.addView(r2, gap(2));
        }
        body.addView(sum, gap(8));

        // settlement
        body.addView(sectionLabel(R.drawable.ic_tb_scale, tr("التسوية"), null), gap(18));
        LinearLayout set = card();
        if (tot.transfers.isEmpty()) set.addView(a.tv("الحساب متوازن", 15, Theme.txt2(), a.ST()));
        for (Split.Transfer t : tot.transfers) {
            LinearLayout r = new LinearLayout(a);
            r.setGravity(Gravity.CENTER_VERTICAL);
            // one sentence that names who pays whom, then the amount: «إبراهيم يدفع ليوسف 216.67 د.م.»
            String from = names.containsKey(t.fromId) ? names.get(t.fromId) : "";
            String to = names.containsKey(t.toId) ? names.get(t.toId) : "";
            TextView who = label(from + " " + tr("يدفع لـ") + " " + to, 15, Theme.txt(), a.ST());
            startEnd(r, who, amount(Money.fmt(t.cents, b.currency, a.rtl), 15, Theme.ACCENT, Gravity.CENTER_VERTICAL), 10);
            set.addView(r, gap(8));
        }
        body.addView(set, gap(8));

        // actions
        final String report = reportFor(b, people, exps, tot);
        LinearLayout acts = new LinearLayout(a);
        TextView rep = pill(tr("التقرير"), false, v -> showReport(b.id));
        rep.setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.ic_tb_receipt, 0, 0, 0);
        rep.setCompoundDrawablePadding(a.dp(6));
        rep.setCompoundDrawableTintList(android.content.res.ColorStateList.valueOf(Theme.txt()));
        TextView share = pill(tr("مشاركة"), false, v -> share(report));
        TextView copy = pill(tr("نسخ التقرير"), false, v -> { copy(report); toast("تم نسخ التقرير"); });
        LinearLayout.LayoutParams p1 = a.lp(0, -2, 1), p2 = a.lp(0, -2, 1), p3 = a.lp(0, -2, 1);
        p1.leftMargin = a.dp(4); p2.leftMargin = a.dp(4); p3.leftMargin = a.dp(4);
        acts.addView(rep, p1);
        acts.addView(share, p2);
        acts.addView(copy, p3);
        body.addView(acts, gap(22));
        a.setScreen(col);
    }

    /** An expense made from a participant's الدفع line carries their item as its title, or nothing at all. */
    private String titleOf(Model.Expense e) {
        return e.title == null || e.title.trim().isEmpty() ? tr("دفع") : e.title;
    }

    private String splitText(Model.Expense e, List<Model.Person> people) {
        if (Split.MANUAL.equals(e.mode)) return tr("حصص محددة");
        int n = 0;
        StringBuilder ex = new StringBuilder();
        for (Model.Person p : people) {
            if (Split.EXCLUDE.equals(e.mode) && e.excluded.contains(p.id)) {
                if (ex.length() > 0) ex.append("\u060C ");
                ex.append(p.name);
            } else n++;
        }
        String s = tr("بالتساوي بين") + " " + n;
        if (ex.length() > 0) s += " " + tr("بعد استثناء") + " " + ex;
        return s;
    }

    private void confirmDeletePerson(final Model.Person p) {
        if (!db.canDeletePerson(p.id)) { toast("لا يمكن حذف مشارك له مصاريف"); return; }
        a.confirm(tr("حذف المشارك؟"), () -> { db.deletePerson(p.id); showBill(p.billId); });
    }

    private void confirmDeleteExpense(final Model.Expense e) {
        a.confirm(tr("حذف المصروف؟"), () -> { db.deleteExpense(e.id); showBill(e.billId); });
    }

    private String reportFor(Model.Bill b, List<Model.Person> people, List<Model.Expense> exps, Split.Totals tot) {
        Map<Long, String> names = new LinkedHashMap<>();
        for (Model.Person p : people) names.put(p.id, p.name);
        List<String[]> er = new ArrayList<>();
        for (Model.Expense e : exps)
            er.add(new String[]{titleOf(e), Money.fmt(e.cents, b.currency, a.rtl),
                    names.containsKey(e.payerId) ? names.get(e.payerId) : "", splitText(e, people)});
        List<String[]> pr = new ArrayList<>();
        for (Model.Person p : people) {
            long paid = tot.paid.containsKey(p.id) ? tot.paid.get(p.id) : 0;
            long owed = tot.owed.containsKey(p.id) ? tot.owed.get(p.id) : 0;
            long bal = tot.balance.containsKey(p.id) ? tot.balance.get(p.id) : 0;
            StringBuilder extra = new StringBuilder();
            if (!p.item.isEmpty()) extra.append(tr("السلعة")).append(": ").append(p.item);
            if (!p.paid.isEmpty()) {
                if (extra.length() > 0) extra.append(" · ");
                extra.append(tr("الدفع")).append(": ").append(p.paid);
            }
            pr.add(new String[]{p.name, Money.fmt(paid, b.currency, a.rtl), Money.fmt(owed, b.currency, a.rtl),
                    signed(bal, b.currency, a.rtl), extra.toString()});
        }
        List<String[]> tr2 = new ArrayList<>();
        for (Split.Transfer t : tot.transfers)
            tr2.add(new String[]{names.containsKey(t.fromId) ? names.get(t.fromId) : "",
                    names.containsKey(t.toId) ? names.get(t.toId) : "", Money.fmt(t.cents, b.currency, a.rtl)});
        return Report.build(b.name, dateOf(b.createdAt), b.currency, tot.total, exps.size(), er, pr, tr2, a.rtl);
    }

    // ---------- dialogs ----------
    interface Pick { void on(String code); }

    interface PickDate { void on(long millis); }

    private EditText field(String hint, String value, boolean numeric) {
        EditText f = new EditText(a);
        f.setHint(tr(hint));
        f.setText(value);
        f.setSingleLine(true);
        f.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        f.setTextColor(Theme.txt());
        f.setHintTextColor(Theme.hint());
        f.setBackground(a.rr(Theme.field(), 14, 0, 0));
        f.setPadding(a.dp(14), a.dp(12), a.dp(14), a.dp(12));
        f.setInputType(numeric ? (InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL) : InputType.TYPE_CLASS_TEXT);
        f.setTextDirection(numeric ? View.TEXT_DIRECTION_LTR : View.TEXT_DIRECTION_LOCALE);
        return f;
    }

    private TextView label(String text) {
        TextView t = a.tv(text, 14, Theme.label(), a.ST());
        return t;
    }

    /** A short centred card with the given content and a button row. */
    private Dialog sheet(View content, boolean tall) {
        Dialog dlg = new Dialog(a);
        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE);
        ScrollView sc = new ScrollView(a);
        sc.setBackground(a.rr(Theme.card(), 28, 0, 0));
        LinearLayout c = new LinearLayout(a);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(a.dp(20), a.dp(18), a.dp(20), a.dp(16));
        if (content != null) c.addView(content, a.lp(-1, -2, 0));
        sc.addView(c);
        FrameLayout wrap = new FrameLayout(a);
        wrap.setPadding(a.dp(16), a.dp(24), a.dp(16), a.dp(24));
        wrap.addView(sc, new FrameLayout.LayoutParams(-1, -2));
        dlg.setContentView(wrap);
        Window w = dlg.getWindow();
        w.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT));
        w.setLayout(-1, tall ? -1 : -2);
        w.setGravity(Gravity.CENTER);
        w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        dlg.show();
        return dlg;
    }

    /** A new bill starts straight away with today's date and the default currency; both can be changed later. */
    private void newBill() {
        long id = db.addBill(tr("فاتورة") + " " + dateOf(System.currentTimeMillis()), a.sp.getString("cur", Money.DEFAULT));
        showBill(id);
    }

    /** Change the bill's date; the automatic name follows it while the name is still the automatic one. */
    private void pickDate(final Model.Bill b, final PickDate done) {
        final java.util.Calendar c = java.util.Calendar.getInstance();
        c.setTimeInMillis(b.createdAt);
        final int[] picked = {c.get(java.util.Calendar.YEAR), c.get(java.util.Calendar.MONTH), c.get(java.util.Calendar.DAY_OF_MONTH)};
        final Dialog dlg = new Dialog(a);
        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout card = new LinearLayout(a);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(a.rr(Theme.card(), 28, 0, 0));
        card.setPadding(a.dp(20), a.dp(18), a.dp(20), a.dp(16));
        TextView ttl = a.tv("التاريخ", 19, Theme.txt(), Gravity.CENTER);
        ttl.setTypeface(Typeface.DEFAULT_BOLD);
        card.addView(ttl, a.lp(-1, -2, 0));
        LinearLayout pk = new LinearLayout(a);
        pk.setPadding(0, a.dp(12), 0, 0);
        final android.widget.NumberPicker day = new android.widget.NumberPicker(a);
        final android.widget.NumberPicker month = new android.widget.NumberPicker(a);
        final android.widget.NumberPicker year = new android.widget.NumberPicker(a);
        day.setMinValue(1);
        day.setMaxValue(31);
        day.setValue(picked[2]);
        month.setMinValue(1);
        month.setMaxValue(12);
        month.setValue(picked[1] + 1);
        month.setDisplayedValues(new String[]{tr("يناير"), tr("فبراير"), tr("مارس"), tr("أبريل"), tr("مايو"), tr("يونيو"),
                tr("يوليو"), tr("أغسطس"), tr("سبتمبر"), tr("أكتوبر"), tr("نوفمبر"), tr("ديسمبر")});
        year.setMinValue(2000);
        year.setMaxValue(2100);
        year.setValue(picked[0]);
        for (android.widget.NumberPicker np : new android.widget.NumberPicker[]{day, month, year}) {
            np.setWrapSelectorWheel(false);
            np.setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS);
            if (Build.VERSION.SDK_INT >= 29) np.setTextColor(Theme.ACCENT);
            try {
                java.lang.reflect.Field f = android.widget.NumberPicker.class.getDeclaredField("mSelectionDivider");
                f.setAccessible(true);
                f.set(np, new android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT));
            } catch (Throwable t) { /* keep the default divider */ }
        }
        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        col.addView(a.tv("يوم", 13, Theme.label(), Gravity.CENTER));
        col.addView(day);
        LinearLayout colM = new LinearLayout(a);
        colM.setOrientation(LinearLayout.VERTICAL);
        colM.setGravity(Gravity.CENTER_HORIZONTAL);
        colM.addView(a.tv("شهر", 13, Theme.label(), Gravity.CENTER));
        colM.addView(month);
        LinearLayout colY = new LinearLayout(a);
        colY.setOrientation(LinearLayout.VERTICAL);
        colY.setGravity(Gravity.CENTER_HORIZONTAL);
        colY.addView(a.tv("سنة", 13, Theme.label(), Gravity.CENTER));
        colY.addView(year);
        pk.addView(colY, a.lp(0, -2, 1));
        pk.addView(colM, a.lp(0, -2, 1));
        pk.addView(col, a.lp(0, -2, 1));
        card.addView(pk, a.lp(-1, -2, 0));
        LinearLayout bt = new LinearLayout(a);
        bt.addView(pill("إلغاء", false, v -> dlg.dismiss()), a.lp(0, -2, 1));
        TextView ok = pill("حفظ", true, v -> {
            java.util.Calendar n = java.util.Calendar.getInstance();
            // the day list always offers 31: clamp it to the chosen month instead of rolling into the next one
            int yy = year.getValue(), mm = month.getValue();
            n.set(yy, mm - 1, clampDay(yy, mm, day.getValue()), 12, 0, 0);
            n.set(java.util.Calendar.MILLISECOND, 0);
            dlg.dismiss();
            done.on(n.getTimeInMillis());
        });
        LinearLayout.LayoutParams okp = a.lp(0, -2, 1);
        okp.leftMargin = a.dp(8);
        bt.addView(ok, okp);
        card.addView(bt, gap(18));
        FrameLayout wrap = new FrameLayout(a);
        wrap.setPadding(a.dp(16), a.dp(24), a.dp(16), a.dp(24));
        wrap.addView(card, new FrameLayout.LayoutParams(-1, -2));
        dlg.setContentView(wrap);
        Window w = dlg.getWindow();
        w.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT));
        w.setLayout(-1, -2);
        w.setGravity(Gravity.CENTER);
        dlg.show();
    }

    /** The day the picker really means: 31 February is the 28th or the 29th, never 3 March. */
    static int clampDay(int year, int month, int day) {
        int last = java.time.YearMonth.of(year, month).lengthOfMonth();
        return day > last ? last : day;
    }

    private void addPerson(final long billId) { editPerson(billId, null); }

    /** Open the participant sheet for a new participant (used by the screen test hook too). */
    void newPerson(long billId) { editPerson(billId, null); }

    /** Add a participant, or change one; only the name is required. */
    private void editPerson(final long billId, final Model.Person person) {
        final boolean editing = person != null;
        final LinearLayout c = new LinearLayout(a);
        c.setOrientation(LinearLayout.VERTICAL);
        TextView ttl = a.tv(editing ? "تعديل المشارك" : "إضافة مشارك", 19, Theme.txt(), Gravity.CENTER);
        ttl.setTypeface(Typeface.DEFAULT_BOLD);
        c.addView(ttl, a.lp(-1, -2, 0));
        final EditText nameF = field("اسم المشارك", editing ? person.name : "", false);
        c.addView(nameF, gap(16));
        final EditText itemF = field("السلعة", editing ? person.item : "", false);
        c.addView(itemF, gap(10));
        final EditText paidF = field("الدفع", editing && person.paidCents > 0 ? Money.plain(person.paidCents) : "", true);
        c.addView(paidF, gap(10));
        final Dialog[] holder = new Dialog[1];
        LinearLayout bt = new LinearLayout(a);
        bt.addView(pill("إلغاء", false, v -> holder[0].dismiss()), a.lp(0, -2, 1));
        TextView ok = pill(editing ? "حفظ" : "إضافة", true, v -> {
            String n = nameF.getText().toString().trim();
            if (n.isEmpty()) { toast("اسم المشارك"); return; }
            String item = itemF.getText().toString().trim();
            // what he typed here is what this person paid, so the bill's expenses and total count it
            String paidText = paidF.getText().toString().trim();
            long paidCents = paidText.isEmpty() ? 0 : Money.parse(paidText);
            if (paidCents < 0) { toast("أدخل مبلغاً صحيحاً"); return; }
            if (editing) db.updatePerson(person.id, n, item, paidCents);
            else db.addPerson(billId, n, item, paidCents);
            holder[0].dismiss();
            showBill(billId);
        });
        LinearLayout.LayoutParams okp = a.lp(0, -2, 1);
        okp.leftMargin = a.dp(8);
        bt.addView(ok, okp);
        c.addView(bt, gap(18));
        holder[0] = sheet(c, false);
    }

    private void pickCurrency(String current, final Pick done) {
        final Dialog dlg = new Dialog(a);
        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE);
        ScrollView sc = new ScrollView(a);
        sc.setBackground(a.rr(Theme.card(), 28, 0, 0));
        LinearLayout c = new LinearLayout(a);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(a.dp(16), a.dp(16), a.dp(16), a.dp(16));
        TextView ttl = a.tv("العملة", 18, Theme.txt(), Gravity.CENTER);
        ttl.setTypeface(Typeface.DEFAULT_BOLD);
        c.addView(ttl, a.lp(-1, -2, 0));
        for (final String[] row : Money.LIST) {
            LinearLayout r = new LinearLayout(a);
            r.setGravity(Gravity.CENTER_VERTICAL);
            r.setPadding(a.dp(8), a.dp(12), a.dp(8), a.dp(12));
            TextView n = a.tv(row[2], 16, current.equals(row[0]) ? Theme.ACCENT : Theme.txt(), a.ST());
            r.addView(n, a.lp(0, -2, 1));
            r.addView(a.tv(row[0] + " " + row[1], 14, Theme.txt2(), a.EN()));
            r.setOnClickListener(v -> { dlg.dismiss(); done.on(row[0]); });
            c.addView(r, a.lp(-1, -2, 0));
        }
        sc.addView(c);
        FrameLayout wrap = new FrameLayout(a);
        wrap.setPadding(a.dp(16), a.dp(24), a.dp(16), a.dp(24));
        wrap.addView(sc, new FrameLayout.LayoutParams(-1, -2));
        dlg.setContentView(wrap);
        Window w = dlg.getWindow();
        w.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT));
        w.setLayout(-1, -1);
        w.setGravity(Gravity.CENTER);
        dlg.show();
    }


    /** Open the expense sheet for a new expense (used by the screen test hook too). */
    void newExpense(long billId) { editExpense(billId, -1); }

    // ---------- expense editor ----------
    private long left(EditText amountF, Map<Long, EditText> fields) {
        long cents = Money.parse(amountF.getText().toString());
        if (cents < 0) cents = 0;
        long used = 0;
        for (EditText f : fields.values()) {
            long v = Money.parse(f.getText().toString());
            if (v > 0) used += v;
        }
        return cents - used;
    }

    private void editExpense(final long billId, final long expId) {
        final Model.Bill b = db.bill(billId);
        final List<Model.Person> people = db.people(billId);
        if (b == null) return;
        if (people.isEmpty()) { toast("أضف مشاركاً أولاً"); return; }
        final Model.Expense old = expId > 0 ? db.expense(expId) : null;
        final boolean editing = old != null;
        final Model.Expense work = editing ? old
                : new Model.Expense(0, billId, "", 0, people.get(0).id, Split.EQUAL, 0);
        final String cur = b.currency;

        final LinearLayout c = new LinearLayout(a);
        c.setOrientation(LinearLayout.VERTICAL);
        TextView ttl = a.tv(editing ? "تعديل المصروف" : "إضافة مصروف", 19, Theme.txt(), Gravity.CENTER);
        ttl.setTypeface(Typeface.DEFAULT_BOLD);
        c.addView(ttl, a.lp(-1, -2, 0));
        final EditText titleF = field("العنوان", work.title, false);
        c.addView(titleF, gap(16));
        final EditText amountF = field("المبلغ", work.cents > 0 ? Money.plain(work.cents) : "", true);
        c.addView(amountF, gap(10));

        c.addView(label(tr("من دفع؟")), gap(16));
        final long[] payer = {work.payerId};
        final LinearLayout payerRow = new LinearLayout(a);
        HorizontalScrollView ph = new HorizontalScrollView(a);
        ph.setHorizontalScrollBarEnabled(false);
        ph.addView(payerRow);
        c.addView(ph, gap(8));
        final Runnable[] paintPayer = new Runnable[1];
        paintPayer[0] = () -> {
            payerRow.removeAllViews();
            for (final Model.Person p : people) {
                TextView chip = pill(p.name, payer[0] == p.id, v -> { payer[0] = p.id; paintPayer[0].run(); });
                LinearLayout.LayoutParams lp = a.lp(-2, -2, 0);
                lp.leftMargin = a.dp(4);
                lp.rightMargin = a.dp(4);
                payerRow.addView(chip, lp);
            }
        };
        paintPayer[0].run();

        c.addView(label(tr("طريقة التقسيم")), gap(16));
        final String[] mode = {work.mode == null ? Split.EQUAL : work.mode};
        final LinearLayout modeRow = new LinearLayout(a);
        c.addView(modeRow, gap(8));
        final Map<Long, EditText> manualFields = new LinkedHashMap<>();
        final Set<Long> excluded = new LinkedHashSet<>(work.excluded);
        final LinearLayout dyn = new LinearLayout(a);
        dyn.setOrientation(LinearLayout.VERTICAL);
        c.addView(dyn, gap(10));
        final TextView leftTxt = a.tv("", 14, Theme.txt2(), a.ST());
        c.addView(leftTxt, gap(8));

        // one watcher for the life of the sheet: the manual rows come and go, this must not pile up
        amountF.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int st, int en, int c2) { }
            public void onTextChanged(CharSequence s, int st, int be, int c2) { }
            public void afterTextChanged(Editable s) {
                if (leftTxt.getVisibility() == View.VISIBLE)
                    leftTxt.setText(tr("الباقي") + ": " + Money.fmt(left(amountF, manualFields), cur, a.rtl));
            }
        });

        final Runnable[] paintMode = new Runnable[1];
        paintMode[0] = () -> {
            modeRow.removeAllViews();
            String[][] opts = {{Split.EQUAL, "بالتساوي"}, {Split.MANUAL, "حصص يدوية"}, {Split.EXCLUDE, "استثناء"}};
            for (String[] o : opts) {
                TextView chip = pillSmall(o[1], mode[0].equals(o[0]), v -> { mode[0] = o[0]; paintMode[0].run(); });
                LinearLayout.LayoutParams lp = a.lp(0, -2, 1);
                lp.leftMargin = a.dp(4);
                lp.rightMargin = a.dp(4);
                modeRow.addView(chip, lp);
            }
            dyn.removeAllViews();
            manualFields.clear();
            leftTxt.setVisibility(View.GONE);
            if (Split.MANUAL.equals(mode[0])) {
                for (final Model.Person p : people) {
                    LinearLayout r = new LinearLayout(a);
                    r.setGravity(Gravity.CENTER_VERTICAL);
                    r.addView(a.tv(p.name, 15, Theme.txt(), a.ST()), a.lp(0, -2, 1));
                    EditText f = field("0.00", work.shares.containsKey(p.id) ? Money.plain(work.shares.get(p.id)) : "", true);
                    manualFields.put(p.id, f);
                    r.addView(f, a.lp(a.dp(120), a.dp(46), 0));
                    dyn.addView(r, gap(6));
                    f.addTextChangedListener(new TextWatcher() {
                        public void beforeTextChanged(CharSequence s, int st, int en, int c2) { }
                        public void onTextChanged(CharSequence s, int st, int be, int c2) { }
                        public void afterTextChanged(Editable s) {
                            leftTxt.setText(tr("الباقي") + ": " + Money.fmt(left(amountF, manualFields), cur, a.rtl));
                        }
                    });
                }
                leftTxt.setVisibility(View.VISIBLE);
                leftTxt.setText(tr("الباقي") + ": " + Money.fmt(left(amountF, manualFields), cur, a.rtl));
            } else if (Split.EXCLUDE.equals(mode[0])) {
                for (final Model.Person p : people) {
                    LinearLayout r = new LinearLayout(a);
                    r.setGravity(Gravity.CENTER_VERTICAL);
                    r.setPadding(0, a.dp(8), 0, a.dp(8));
                    r.addView(a.tv(p.name, 15, Theme.txt(), a.ST()), a.lp(0, -2, 1));
                    boolean off = excluded.contains(p.id);
                    r.addView(pill(off ? "مستثنى" : "مشمول", !off, v -> {
                        if (!excluded.remove(p.id)) excluded.add(p.id);
                        paintMode[0].run();
                    }));
                    r.setOnClickListener(v -> {
                        if (!excluded.remove(p.id)) excluded.add(p.id);
                        paintMode[0].run();
                    });
                    dyn.addView(r, a.lp(-1, -2, 0));
                }
            }
        };
        paintMode[0].run();

        final Dialog[] holder = new Dialog[1];
        LinearLayout bt = new LinearLayout(a);
        bt.addView(pill("إلغاء", false, v -> holder[0].dismiss()), a.lp(0, -2, 1));
        TextView ok = pill("حفظ", true, v -> {
            String t = titleF.getText().toString().trim();
            long cents = Money.parse(amountF.getText().toString());
            if (t.isEmpty()) { toast("أدخل عنوان المصروف"); return; }
            if (cents <= 0) { toast("أدخل مبلغاً صحيحاً"); return; }
            work.title = t;
            work.cents = cents;
            work.payerId = payer[0];
            work.mode = mode[0];
            work.shares.clear();
            work.excluded.clear();
            List<Long> ids = new ArrayList<>();
            for (Model.Person p : people) ids.add(p.id);
            Map<Long, Long> entered = new LinkedHashMap<>();
            if (Split.MANUAL.equals(mode[0])) {
                long sum = 0;
                for (Map.Entry<Long, EditText> f : manualFields.entrySet()) {
                    long amt = Money.parse(f.getValue().getText().toString());
                    if (amt < 0) amt = 0;
                    entered.put(f.getKey(), amt);
                    sum += amt;
                }
                if (sum != cents) { toast("المبلغ لا يطابق الحصص"); return; }
            } else if (Split.EXCLUDE.equals(mode[0])) {
                work.excluded.addAll(excluded);
            }
            // the shares are fixed when the expense is stored, so a later participant does not rewrite it
            if (Split.MANUAL.equals(mode[0])) work.shares.putAll(entered);
            db.saveExpense(work);
            holder[0].dismiss();
            showBill(billId);
        });
        LinearLayout.LayoutParams okp = a.lp(0, -2, 1);
        okp.leftMargin = a.dp(8);
        bt.addView(ok, okp);
        c.addView(bt, gap(20));
        if (editing) {
            TextView del = a.tv("حذف المصروف", 15, Theme.DANGER, Gravity.CENTER);
            del.setPadding(0, a.dp(14), 0, a.dp(4));
            del.setOnClickListener(v -> {
                holder[0].dismiss();
                a.confirm(tr("حذف المصروف؟"), () -> { db.deleteExpense(expId); showBill(billId); });
            });
            c.addView(del, a.lp(-1, -2, 0));
        }
        holder[0] = sheet(c, true);
    }

    // ---------- report ----------
    void showReport(final long billId) {
        a.screen = 5;
        final Model.Bill b = db.bill(billId);
        if (b == null) { showBills(); return; }
        final List<Model.Person> people = db.people(billId);
        final List<Model.Expense> exps = db.expenses(billId);
        final Split.Totals tot = Split.totals(people, exps);
        final String text = reportFor(b, people, exps, tot);
        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        FrameLayout h = a.topBar();
        h.addView(a.iconBtn(Icons.BACK, Theme.icon(), a.ST(), v -> showBill(billId)));
        TextView t = a.tv(tr("التقرير"), 21, Theme.txt(), Gravity.CENTER);
        h.addView(t, new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));
        col.addView(h);
        ScrollView sv = new ScrollView(a);
        LinearLayout body = new LinearLayout(a);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(a.dp(17), 0, a.dp(17), a.dp(24));
        sv.addView(body);
        col.addView(sv, a.lp(-1, 0, 1));
        body.addView(invoice(b, people, exps, tot), a.lp(-1, -2, 0));
        // the actions are a fixed footer, clear of the navigation bar, so they are never cut off by the page
        LinearLayout acts = new LinearLayout(a);
        acts.setGravity(Gravity.CENTER_VERTICAL);
        acts.setPadding(a.dp(17), a.dp(10), a.dp(17), a.dp(12) + a.navInset());
        TextView sh = pill(tr("مشاركة"), true, v -> share(text));
        TextView cp = pill(tr("نسخ التقرير"), false, v -> { copy(text); toast("تم نسخ التقرير"); });
        sh.setTextSize(14);
        cp.setTextSize(14);
        sh.setPadding(a.dp(8), a.dp(9), a.dp(8), a.dp(9));
        cp.setPadding(a.dp(8), a.dp(9), a.dp(8), a.dp(9));
        sh.setSingleLine(true);
        cp.setSingleLine(true);
        acts.addView(sh, a.lp(0, -2, 1));
        LinearLayout.LayoutParams p2 = a.lp(0, -2, 1);
        p2.leftMargin = a.dp(8);
        acts.addView(cp, p2);
        col.addView(acts, a.lp(-1, -2, 0));
        a.setScreen(col);
    }

    private View divider() {
        View v = new View(a);
        v.setBackgroundColor(Theme.line());
        LinearLayout.LayoutParams p = a.lp(-1, a.dp(1), 0);
        p.topMargin = a.dp(10);
        p.bottomMargin = a.dp(6);
        v.setLayoutParams(p);
        return v;
    }

    /** A section line inside the invoice: its icon and a small title. */
    private View invoiceSection(int icon, String label) {
        LinearLayout row = new LinearLayout(a);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, a.dp(10), 0, a.dp(4));
        View ic = tbIcon(icon, Theme.ACCENT, 16);
        TextView t = a.tv(label, 14, Theme.txt(), a.ST());
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setPadding(a.dp(7), 0, 0, 0);
        row.addView(t, a.lp(0, -2, 1));
        row.addView(ic, iconLp(a.dp(18)));
        return row;
    }

    /** One line of the invoice table: cells never wrap, so a number cannot break across lines. */
    private View invoiceRow(String[] cells, float[] weights, boolean header, int balanceColor) {
        LinearLayout r = new LinearLayout(a);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(0, a.dp(header ? 8 : 6), 0, a.dp(header ? 4 : 6));
        int n = cells.length;
        for (int k = 0; k < n; k++) {
            // the first cell belongs at the start side, so in Arabic it is added last
            int i = a.rtl ? n - 1 - k : k;
            boolean amount = i > 0;
            int color = header ? Theme.label() : (i == n - 1 && balanceColor != 0 ? balanceColor : Theme.txt());
            TextView t = a.tv(cells[i], header ? 12 : 13, color, amount ? Gravity.CENTER : a.ST());
            t.setSingleLine(true);
            t.setEllipsize(android.text.TextUtils.TruncateAt.END);
            r.addView(t, a.lp(0, -2, weights[i]));
        }
        return r;
    }

    /** The bill as a proper invoice: head, expenses table, contributions table, settlement. */
    private View invoice(Model.Bill b, List<Model.Person> people, List<Model.Expense> exps, Split.Totals tot) {
        LinearLayout card = card();
        card.setPadding(a.dp(18), a.dp(18), a.dp(18), a.dp(16));
        TextView t1 = a.tv("فاتورة", 22, Theme.txt(), Gravity.CENTER);
        t1.setTypeface(Typeface.DEFAULT_BOLD);
        card.addView(t1, a.lp(-1, -2, 0));
        TextView t2 = a.tv(b.name, 16, Theme.txt2(), Gravity.CENTER);
        card.addView(t2, gap(4));
        TextView t3 = a.tv(dateOf(b.createdAt) + " · " + Money.name(b.currency, a.rtl) + " (" + b.currency + ")",
                12, Theme.label(), Gravity.CENTER);
        card.addView(t3, gap(4));
        card.addView(divider());

        Map<Long, String> names = new LinkedHashMap<>();
        for (Model.Person p : people) names.put(p.id, p.name);

        card.addView(invoiceSection(R.drawable.ic_tb_wallet, tr("المصاريف")));
        card.addView(invoiceRow(new String[]{tr("العنوان"), tr("المبلغ"), tr("من دفع")},
                new float[]{3f, 2f, 2f}, true, 0));
        if (exps.isEmpty()) card.addView(invoiceRow(new String[]{tr("لا توجد مصاريف"), "", ""}, new float[]{3f, 2f, 2f}, false, 0));
        for (Model.Expense e : exps) {
            card.addView(invoiceRow(new String[]{titleOf(e), Report.iso(Money.fmt(e.cents, b.currency, a.rtl)),
                    names.containsKey(e.payerId) ? names.get(e.payerId) : ""}, new float[]{3f, 2f, 2f}, false, 0));
            TextView sp = a.tv(splitText(e, people), 11.5f, Theme.label(), a.ST());
            sp.setPadding(0, 0, 0, a.dp(4));
            card.addView(sp, a.lp(-1, -2, 0));
        }
        card.addView(invoiceRow(new String[]{tr("المجموع"), Report.iso(Money.fmt(tot.total, b.currency, a.rtl)), ""},
                new float[]{3f, 2f, 2f}, false, Theme.ACCENT));
        card.addView(divider());

        card.addView(invoiceSection(R.drawable.ic_tb_users_group, tr("المساهمات")));
        card.addView(invoiceRow(new String[]{tr("الاسم"), tr("دفع"), tr("حصته"), tr("الرصيد")},
                new float[]{2.4f, 2f, 2f, 2f}, true, 0));
        for (Model.Person p : people) {
            long paid = tot.paid.containsKey(p.id) ? tot.paid.get(p.id) : 0;
            long owed = tot.owed.containsKey(p.id) ? tot.owed.get(p.id) : 0;
            long bal = tot.balance.containsKey(p.id) ? tot.balance.get(p.id) : 0;
            card.addView(invoiceRow(new String[]{p.name, Report.iso(Money.fmt(paid, b.currency, a.rtl)),
                            Report.iso(Money.fmt(owed, b.currency, a.rtl)), Report.iso(signed(bal, b.currency, a.rtl))},
                    new float[]{2.4f, 2f, 2f, 2f}, false, bal >= 0 ? Theme.ACCENT : Theme.DANGER));
            if (!p.item.isEmpty() || !p.paid.isEmpty()) {
                StringBuilder extra = new StringBuilder();
                if (!p.item.isEmpty()) extra.append(tr("السلعة")).append(": ").append(p.item);
                if (!p.paid.isEmpty()) {
                    if (extra.length() > 0) extra.append(" · ");
                    extra.append(tr("الدفع")).append(": ").append(p.paid);
                }
                TextView ex = a.tv(extra.toString(), 11.5f, Theme.label(), a.ST());
                ex.setPadding(0, 0, 0, a.dp(4));
                card.addView(ex, a.lp(-1, -2, 0));
            }
        }
        card.addView(divider());

        card.addView(invoiceSection(R.drawable.ic_tb_scale, tr("التسوية")));
        if (tot.transfers.isEmpty())
            card.addView(invoiceRow(new String[]{tr("الحساب متوازن"), "", ""}, new float[]{3f, 2f, 2f}, false, 0));
        for (Split.Transfer tr2 : tot.transfers) {
            String from = names.containsKey(tr2.fromId) ? names.get(tr2.fromId) : "";
            String to = names.containsKey(tr2.toId) ? names.get(tr2.toId) : "";
            // the same sentence as on the bill page: who pays whom, then the amount
            card.addView(invoiceRow(new String[]{from + " " + tr("يدفع لـ") + " " + to,
                            Report.iso(Money.fmt(tr2.cents, b.currency, a.rtl)), ""},
                    new float[]{3f, 2f, 2f}, false, Theme.ACCENT));
        }
        card.addView(divider());
        TextView foot = a.tv("حاسبة · قسم الفاتورة", 11, Theme.label(), Gravity.CENTER);
        card.addView(foot, a.lp(-1, -2, 0));
        return card;
    }

    private void share(String text) {
        Intent i = new Intent(Intent.ACTION_SEND);
        i.setType("text/plain");
        i.putExtra(Intent.EXTRA_TEXT, text);
        a.startActivity(Intent.createChooser(i, tr("مشاركة")));
    }

    private void copy(String text) {
        ClipboardManager cm = (ClipboardManager) a.getSystemService(Context.CLIPBOARD_SERVICE);
        cm.setPrimaryClip(ClipData.newPlainText("report", text));
    }

    // ---------- settings ----------
    void showSettings() {
        a.screen = 6;
        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        FrameLayout h = a.topBar();
        h.addView(a.iconBtn(Icons.BACK, Theme.icon(), a.ST(), v -> a.showMain()));
        TextView t = a.tv(tr("الإعدادات"), 21, Theme.txt(), Gravity.CENTER);
        h.addView(t, new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));
        col.addView(h);
        ScrollView sv = new ScrollView(a);
        LinearLayout body = new LinearLayout(a);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(a.dp(17), 0, a.dp(17), a.dp(28));
        sv.addView(body);
        col.addView(sv, a.lp(-1, 0, 1));

        final String theme = a.sp.getString("theme", "auto");
        body.addView(sectionLabel(Icons.FLOAT, tr("المظهر"), null), gap(4));
        LinearLayout th = card();
        LinearLayout row = new LinearLayout(a);
        String[][] opts = {{"light", "فاتح"}, {"dark", "داكن"}, {"auto", "تلقائي"}};
        for (String[] o : opts) {
            TextView chip = pill(o[1], theme.equals(o[0]), v -> a.applyThemePref(o[0]));
            LinearLayout.LayoutParams lp = a.lp(0, -2, 1);
            lp.leftMargin = a.dp(4);
            lp.rightMargin = a.dp(4);
            row.addView(chip, lp);
        }
        th.addView(row, a.lp(-1, -2, 0));
        body.addView(th, gap(8));

        body.addView(sectionLabel(Icons.FINANCE, tr("العملة الافتراضية"), null), gap(18));
        LinearLayout curCard = card();
        final String cur = a.sp.getString("cur", Money.DEFAULT);
        TextView curRow = a.tv(Money.name(cur, a.rtl) + " (" + cur + ")", 15, Theme.txt(), a.ST());
        curRow.setOnClickListener(v -> pickCurrency(cur, code -> {
            a.sp.edit().putString("cur", code).apply();
            showSettings();
        }));
        curCard.addView(curRow, a.lp(-1, -2, 0));
        body.addView(curCard, gap(8));

        body.addView(sectionLabel(Icons.DATA, tr("إدارة البيانات"), null), gap(18));
        LinearLayout data = card();
        TextView delBills = a.tv("حذف كل الفواتير", 15, Theme.DANGER, a.ST());
        delBills.setPadding(0, a.dp(6), 0, a.dp(10));
        delBills.setOnClickListener(v -> a.confirm(tr("حذف كل الفواتير؟"), () -> { db.deleteAll(); toast("تم الحذف"); showSettings(); }));
        data.addView(delBills, a.lp(-1, -2, 0));
        TextView delHist = a.tv("حذف السجل", 15, Theme.DANGER, a.ST());
        delHist.setPadding(0, a.dp(6), 0, a.dp(6));
        delHist.setOnClickListener(v -> a.confirm(tr("مسح كل السجل؟"), () -> {
            android.content.SharedPreferences.Editor ed = a.sp.edit().remove("h");
            for (String k : new ArrayList<>(a.sp.getAll().keySet())) if (k.startsWith("note_")) ed.remove(k);
            ed.apply();
            toast("تم الحذف");
        }));
        data.addView(delHist, a.lp(-1, -2, 0));
        body.addView(data, gap(8));

        body.addView(sectionLabel(Icons.SHIELD, tr("الخصوصية"), null), gap(18));
        LinearLayout priv = card();
        TextView pv = a.tv("كل شيء يُحفظ في قاعدة بيانات على جهازك فقط. التطبيق لا يستعمل الإنترنت ولا يرسل أي بيانات، ولا يقرأ حسابك ولا جهات اتصالك.", 14, Theme.txt2(), a.ST());
        pv.setLineSpacing(0, 1.3f);
        priv.addView(pv, a.lp(-1, -2, 0));
        body.addView(priv, gap(8));
        a.setScreen(col);
    }

}
