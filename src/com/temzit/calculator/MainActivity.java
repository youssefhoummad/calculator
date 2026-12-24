package com.temzit.calculator;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.PopupWindow;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.math.BigInteger;
import android.app.Dialog;
import android.os.Build;
import android.view.Window;
import android.widget.NumberPicker;
import java.time.LocalDate;
import java.time.Period;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity {
    static final int OR = 0xFFFF8719;

    FrameLayout root;
    SharedPreferences sp;
    float dn;
    int tab = 0;      // 0 calculator, 1 converter
    int screen = 0;   // 0 main, 1 history, 2 category

    // calculator state
    final StringBuilder ex = new StringBuilder();
    boolean done, deg = true, second, sci;
    String err, topText = "";
    TextView tvTop, tvMain;
    LinearLayout kpHolder;

    /** true = Arabic UI (right-to-left layout), false = English UI (left-to-right). */
    boolean rtl;

    /** Resolve the UI language: saved choice "ar" / "en", or "system" (default) = English only if the phone language is English, otherwise Arabic. */
    static boolean resolveArabic(String pref, String systemLang) {
        if ("ar".equals(pref)) return true;
        if ("en".equals(pref)) return false;
        return !"en".equals(systemLang);
    }

    @Override protected void attachBaseContext(Context b) {
        Configuration c = new Configuration(b.getResources().getConfiguration());
        String sysLang = c.getLocales().get(0).getLanguage();
        rtl = resolveArabic(b.getSharedPreferences("calc", MODE_PRIVATE).getString("lang", "system"), sysLang);
        boolean sysDark = (c.uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        Theme.dark = resolveDark(b.getSharedPreferences("calc", MODE_PRIVATE).getString("theme", "auto"), sysDark);
        c.setLocale(Locale.US);
        super.attachBaseContext(b.createConfigurationContext(c));
    }

    boolean tablet() { return getResources().getConfiguration().smallestScreenWidthDp >= 600; }
    boolean landscape() {
        android.util.DisplayMetrics m = new android.util.DisplayMetrics();
        getWindowManager().getDefaultDisplay().getRealMetrics(m);
        return m.widthPixels > m.heightPixels;
    }
    /** Wide two-pane layout: tablet in landscape. */
    boolean twoPane() { return tablet() && landscape(); }

    String tr(String ar) { return Strings.tr(ar, rtl); }
    String[] tr(String[] ar) { return Strings.trAll(ar, rtl); }
    /** Gravity of the start side (right in Arabic, left in English) and of the end side. */
    int ST() { return rtl ? Gravity.RIGHT : Gravity.LEFT; }
    int EN() { return rtl ? Gravity.LEFT : Gravity.RIGHT; }
    /** Add two views to a row: startV at the start side, endV at the end side (row is a physical-LTR LinearLayout). */
    void pair(LinearLayout row, View startV, ViewGroup.LayoutParams ps, View endV, ViewGroup.LayoutParams pe) {
        if (rtl) { row.addView(endV, pe); row.addView(startV, ps); }
        else { row.addView(startV, ps); row.addView(endV, pe); }
    }

    @Override protected void onCreate(Bundle s) {
        super.onCreate(s);
        dn = getResources().getDisplayMetrics().density;
        sp = getSharedPreferences("calc", MODE_PRIVATE);
        // phones stay portrait-only; tablets rotate freely
        setRequestedOrientation(tablet() ? android.content.pm.ActivityInfo.SCREEN_ORIENTATION_FULL_USER
                : android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
        sci = sp.getBoolean("sci", false);
        deg = sp.getBoolean("deg", true);
        getWindow().setStatusBarColor(Theme.bg());
        getWindow().setNavigationBarColor(Theme.bg());
        applyBars();
        root = new FrameLayout(this);
        root.setBackgroundColor(Theme.bg());
        setContentView(root);
        int savedScreen = 0;
        if (s != null) {
            tab = s.getInt("tab", 0);
            ex.append(s.getString("ex", ""));
            done = s.getBoolean("done", false);
            topText = s.getString("top", "");
            err = s.getString("err", null);
            sci = s.getBoolean("sci", sci);
            second = s.getBoolean("second", false);
            billId = s.getLong("billId", 0);
            catName = s.getString("cat", null);
            savedScreen = s.getInt("screen", 0);
        }
        if (s == null) applyMode(getIntent());
        showMain();
        String wl = s == null && getIntent() != null ? getIntent().getStringExtra("welcome") : null;
        if ("skip".equals(wl)) sp.edit().putBoolean("welcomed", true).apply();
        else if ("reset".equals(wl)) sp.edit().remove("welcomed").apply();
        if (!sp.getBoolean("welcomed", false)) {
            int pg = s == null && getIntent() != null ? getIntent().getIntExtra("page", 0) : 0;
            showWelcome(Math.max(0, Math.min(2, pg)));
            return;
        }
        if (savedScreen != 0 && reopenScreen(savedScreen)) return;
        // screen test hook: --es keys "5/0=" feeds the keypad, so the device test can prove a calculation
        String keys = s == null && getIntent() != null ? getIntent().getStringExtra("keys") : null;
        if (keys != null) { pressKeys(keys); return; }
        if (s == null && getIntent() != null && "1".equals(getIntent().getStringExtra("float")) && FloatingCalcService.canDraw(this))
            startForegroundService(new android.content.Intent(this, FloatingCalcService.class));
        String openCat = s == null && getIntent() != null ? getIntent().getStringExtra("cat") : null;
        if (openCat != null && openCat.matches("\\d+")) {
            int ci = Integer.parseInt(openCat);
            if (ci < cats.length) showCategory(cats[ci].name);
        }
        if (openMenu) {
            openMenu = false;
            final View d = dotsBtn;
            if (d != null) d.post(() -> showMenu(d));   // after the window is attached
            return;
        }
        if (openBills > 0) {
            int which = openBills;
            openBills = 0;
            openBillsScreen(which);
            return;
        }
        if (openHist != null) {
            showHistory();
            if (openHist.equals("histnote")) {
                String h0 = sp.getString("h", "");
                if (!h0.isEmpty()) editNote("note_" + h0.split("\n")[0].split("\t")[0]);
            }
            openHist = null;
        }
    }

    /** Feed a run of keys, for the screen test: digits and . + - * / = % ! ^ ( ) are themselves, A clears, B deletes. */
    void pressKeys(String keys) {
        for (int i = 0; i < keys.length(); i++) {
            char c = keys.charAt(i);
            String k;
            if (c == '*') k = "×";
            else if (c == '/') k = "÷";
            else if (c == '-') k = "−";
            else if (c == 'A') k = "AC";
            else if (c == 'B') k = "⌫";
            else k = String.valueOf(c);
            press(k);
        }
    }

    void applyMode(android.content.Intent in) {
        if (in == null) return;
        String lg = in.getStringExtra("lang");
        if (("ar".equals(lg) || "en".equals(lg) || "system".equals(lg)) && !lg.equals(sp.getString("lang", "system"))) {
            sp.edit().putString("lang", lg).apply();
            rtl = resolveArabic(lg, Locale.getDefault().getLanguage());
        }
        String th = in.getStringExtra("theme");
        if ("dark".equals(th) || "light".equals(th)) {
            sp.edit().putString("theme", th).apply();
            Theme.dark = resolveDark(th, (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES);
            applyBars();
        }
        String m = in.getStringExtra("mode");
        if ("sci".equals(m)) { tab = 0; sci = true; sp.edit().putBoolean("sci", true).apply(); }
        else if ("conv".equals(m)) tab = 1;
        else if ("bills".equals(m)) openBills = 1;
        else if ("bill".equals(m)) openBills = 2;
        else if ("report".equals(m)) openBills = 3;
        else if ("billsheet".equals(m)) openBills = 4;
        else if ("settings".equals(m)) openBills = 5;
        else if ("personsheet".equals(m)) openBills = 6;
        else if ("billpaid".equals(m)) openBills = 10;
        else if ("menu".equals(m)) openMenu = true;
        else if ("billmenu".equals(m)) { openBills = 9; openBillMenu = true; }
        else if ("billsel2".equals(m)) { openBills = 9; openBillMenu = true; openBillSel2 = true; }
        else if ("archived".equals(m)) openBills = 8;
        else if ("hist".equals(m) || "histnote".equals(m)) {
            openHist = m;
            if (sp.getString("h", "").isEmpty()) {   // sample entries so the screen can be checked on a fresh install
                long now = System.currentTimeMillis();
                sp.edit().putString("h", (now - 1000) + "\t12×(3+4)\t84\n" + (now - 2000) + "\t150÷6\t25\n" + (now - 3000) + "\t7+8\t15")
                        .putString("note_" + (now - 2000), "Share of the bill").apply();
            }
        }
    }

    String openHist;

    /** The bill the detail and report screens are showing. */
    long billId;

    /** Test hook: 1 list, 2 detail, 3 report, 4 expense sheet, 5 settings. */
    int openBills;

    /** The dots button, so the screen test hook can open the overflow menu. */
    View dotsBtn;
    boolean openMenu;

    /** Test hooks: the first bill card, its bill, and whether to open its long-press menu. */
    View firstCard;
    Model.Bill firstBill;
    boolean openBillMenu;
    boolean openBillSel2;

    /** Bills picked on the bill list: a long press picks one, further taps add more. */
    boolean billSelect;
    final java.util.LinkedHashSet<Long> billSel = new java.util.LinkedHashSet<>();

    /** Open a bill-splitter screen from an intent, with a sample bill on a fresh install so the screen can be checked. */
    void openBillsScreen(int which) {
        Bills db = Bills.get(this);
        if (db.bills().isEmpty()) seedBill(db);
        long id = db.bills().isEmpty() ? -1 : db.bills().get(0).id;
        if (which == 9) { if (db.bills().size() < 2) seedBill(db); showBills(); }
        else if (which == 8) { db.setArchived(id, true); showArchived(); }
        else if (which == 1) showBills();
        else if (which == 2) showBill(id);
        else if (which == 3) showReport(id);
        else if (which == 4) { showBill(id); new BillUI(this).newExpense(id); }
        else if (which == 6) { showBill(id); new BillUI(this).newPerson(id); }
        else if (which == 10) showBill(seedPaidBill(db));
        else showSettings();
    }

    private void seedBill(Bills db) {
        long id = db.addBill(tr("رحلة"), "MAD");
        long a1 = db.addPerson(id, tr("يوسف"), "", 0);
        long a2 = db.addPerson(id, tr("سارة"), "", 0);
        long a3 = db.addPerson(id, tr("أمين"), "", 0);
        db.saveExpense(new Model.Expense(0, id, tr("عشاء"), 30000, a1, Split.EQUAL, 0));
        db.saveExpense(new Model.Expense(0, id, tr("سيارة أجرة"), 12000, a2, Split.EQUAL, 1));
        Model.Expense museum = new Model.Expense(0, id, tr("متحف"), 9000, a3, Split.EXCLUDE, 2);
        museum.excluded.add(a2);
        db.saveExpense(museum);
    }

    /**
     * The bill from his report: six participants whose amounts were typed into الدفع and nothing added as an
     * expense, so the screen test can check that the expenses section and the total now carry the real numbers.
     */
    private long seedPaidBill(Bills db) {
        long id = db.addBill(tr("فاتورة") + " 2026/12/24", "MAD");
        java.util.Calendar c = java.util.Calendar.getInstance();
        c.set(2026, java.util.Calendar.DECEMBER, 24, 12, 0, 0);
        c.set(java.util.Calendar.MILLISECOND, 0);
        db.setDate(id, c.getTimeInMillis());
        db.addPerson(id, tr("سعيد"), tr("الفحم"), 1400);
        db.addPerson(id, tr("أنس"), tr("اللحم"), 40000);
        db.addPerson(id, tr("إبراهيم"), tr("الكفتة"), 30000);
        db.addPerson(id, tr("رشيد"), "", 0);
        db.addPerson(id, tr("خالد"), "", 0);
        db.addPerson(id, tr("بوراس"), tr("البنزين"), 12000);
        return id;
    }

    @Override protected void onNewIntent(android.content.Intent in) {
        super.onNewIntent(in);
        setIntent(in);
        if (in.getStringExtra("mode") != null) { applyMode(in); screen = 0; showMain(); }
    }

    /** The converter category that is open, so a rotation can bring the same page back. */
    String catName;

    /** Rebuild the screen that was showing before the phone rotated; false when it cannot be rebuilt. */
    boolean reopenScreen(int which) {
        if (which == 1) { showHistory(); return true; }
        if (which == 2 && catName != null) { showCategory(catName); return true; }
        if (which == 3) { showBills(); return true; }
        if (which == 4 && billId > 0) { showBill(billId); return true; }
        if (which == 5 && billId > 0) { showReport(billId); return true; }
        if (which == 6) { showSettings(); return true; }
        if (which == 7) { showArchived(); return true; }
        return false;
    }

    @Override protected void onSaveInstanceState(Bundle o) {
        super.onSaveInstanceState(o);
        o.putInt("tab", tab);
        o.putString("ex", ex.toString());
        o.putBoolean("done", done);
        o.putString("top", topText);
        o.putString("err", err);
        o.putInt("screen", screen);
        o.putLong("billId", billId);
        o.putBoolean("sci", sci);
        o.putBoolean("second", second);
        o.putString("cat", catName);
    }

    @Override public void onBackPressed() {
        if (screen == 1 && histSelect) { histSelect = false; histSel.clear(); showHistory(); return; }
        if (screen == 6) { showMain(); return; }
        if (screen == 5) { showBill(billId); return; }
        if (screen == 7) { showBills(); return; }
        if (screen == 3 && billSelect) { billSelect = false; billSel.clear(); showBills(); return; }
        if (screen == 4) { if (archivedBill(billId)) showArchived(); else showBills(); return; }
        if (screen == 3) { showMain(); return; }
        if (screen == 9) finishWelcome();
        else if (screen != 0) { screen = 0; showMain(); } else super.onBackPressed();
    }

    // ---------- helpers ----------
    int dp(float v) { return Math.round(v * dn); }

    /** Resolve the appearance setting: "light", "dark", or "auto" (follow the phone's day/night setting). */
    static boolean resolveDark(String pref, boolean systemDark) {
        if ("dark".equals(pref)) return true;
        if ("light".equals(pref)) return false;
        return systemDark;
    }

    /** Status and navigation bars take the page colour, with dark or light icons to match. */
    void applyBars() {
        getWindow().setStatusBarColor(Theme.bg());
        getWindow().setNavigationBarColor(Theme.bg());
        getWindow().getDecorView().setSystemUiVisibility(Theme.dark ? 0
                : (View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR));
    }

    /** Save the appearance choice and repaint the screen that is showing. */
    void applyThemePref(String pref) {
        sp.edit().putString("theme", pref).apply();
        boolean sysDark = (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        Theme.dark = resolveDark(pref, sysDark);
        applyBars();
        root.setBackgroundColor(Theme.bg());
        if (screen == 6) showSettings();
        else if (screen == 5) showReport(billId);
        else if (screen == 4) showBill(billId);
        else if (screen == 7) showArchived();
        else if (screen == 3) showBills();
        else if (screen == 1) showHistory();
        else showMain();
    }

    /** A small rounded yes/no card; the destructive choice is red. */
    void confirm(String message, String positive, final Runnable yes) {
        final Dialog dlg = new Dialog(this);
        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setBackground(rr(Theme.card(), 26, 0, 0));
        c.setPadding(dp(20), dp(20), dp(20), dp(16));
        TextView m = tv(message, 16, Theme.txt(), Gravity.CENTER);
        m.setLineSpacing(0, 1.3f);
        c.addView(m, lp(-1, -2, 0));
        LinearLayout bt = new LinearLayout(this);
        TextView no = tv("إلغاء", 16, Theme.txt(), Gravity.CENTER);
        no.setBackground(rr(Theme.chip(), 22, 0, 0));
        no.setOnClickListener(v -> dlg.dismiss());
        TextView ok = tv(positive, 16, Color.WHITE, Gravity.CENTER);
        ok.setBackground(rr(Theme.DANGER, 22, 0, 0));
        ok.setOnClickListener(v -> { dlg.dismiss(); yes.run(); });
        LinearLayout.LayoutParams p1 = lp(0, dp(48), 1), p2 = lp(0, dp(48), 1);
        if (rtl) { p1.rightMargin = dp(6); p2.leftMargin = dp(6); bt.addView(ok, p1); bt.addView(no, p2); }
        else { p2.rightMargin = dp(6); p1.leftMargin = dp(6); bt.addView(no, p2); bt.addView(ok, p1); }
        LinearLayout.LayoutParams bp = lp(-1, -2, 0);
        bp.topMargin = dp(18);
        c.addView(bt, bp);
        FrameLayout wrap = new FrameLayout(this);
        wrap.setPadding(dp(28), dp(24), dp(28), dp(24));
        wrap.addView(c, new FrameLayout.LayoutParams(-1, -2));
        dlg.setContentView(wrap);
        Window w = dlg.getWindow();
        w.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));
        w.setLayout(-1, -2);
        w.setGravity(Gravity.CENTER);
        dlg.show();
    }

    void confirm(String message, Runnable yes) { confirm(message, tr("حذف"), yes); }

    void showBills() { new BillUI(this).showBills(); }
    void showArchived() { new BillUI(this).showArchived(); }

    /** True when that bill sits in the archived list, so back from it returns there. */
    boolean archivedBill(long id) {
        for (Model.Bill b : Bills.get(this).archivedBills()) if (b.id == id) return true;
        return false;
    }

    void showBill(long id) { new BillUI(this).showBill(id); }

    void showReport(long id) { new BillUI(this).showReport(id); }

    void showSettings() { new BillUI(this).showSettings(); }

    GradientDrawable rr(int color, float rad, int stroke, float strokeDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(rad * dn);
        if (stroke != 0) g.setStroke(dp(strokeDp), stroke);
        return g;
    }

    TextView tv(String t, float sp, int color, int gravity) {
        TextView v = new TextView(this);
        v.setText(tr(t));
        v.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        v.setTextColor(color);
        v.setGravity(gravity);
        v.setIncludeFontPadding(false);
        return v;
    }

    LinearLayout.LayoutParams lp(int w, int h, float wt) {
        return new LinearLayout.LayoutParams(w, h, wt);
    }

    /** The height of the navigation bar, so a footer can sit above it. */
    int navInset() {
        android.view.WindowInsets wi = getWindow().getDecorView().getRootWindowInsets();
        return wi == null ? 0 : wi.getSystemWindowInsetBottom();
    }

    void setScreen(View v) {
        root.removeAllViews();
        if (tablet()) {
            int maxW = dp(twoPane() ? 980 : 560);
            android.util.DisplayMetrics dm = new android.util.DisplayMetrics();
            getWindowManager().getDefaultDisplay().getRealMetrics(dm);
            int w = Math.min(dm.widthPixels, maxW);
            root.addView(v, new FrameLayout.LayoutParams(w, -1, Gravity.CENTER_HORIZONTAL));
        } else root.addView(v, new FrameLayout.LayoutParams(-1, -1));
    }

    FrameLayout topBar() {
        FrameLayout h = new FrameLayout(this);
        h.setLayoutParams(lp(-1, dp(64), 0));
        return h;
    }

    View iconBtn(int type, int color, int gravity, View.OnClickListener l) {
        IconView v = new IconView(this, type, color, 24);
        if (!rtl && type == Icons.BACK) v.setScaleX(-1);
        FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(dp(56), dp(56), gravity | Gravity.CENTER_VERTICAL);
        v.setLayoutParams(p);
        v.setOnClickListener(l);
        return v;
    }

    // ---------- main shell ----------
    void showMain() {
        screen = 0;
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        FrameLayout h = topBar();
        View dots = iconBtn(Icons.DOTS, Theme.icon(), EN(), v -> showMenu(v));
        dotsBtn = dots;
        h.addView(dots);
        h.addView(iconBtn(Icons.FLOAT, Theme.icon(), ST(), v -> startFloating()));
        LinearLayout tabs = new LinearLayout(this);
        tabs.setOrientation(LinearLayout.HORIZONTAL);
        tabs.setLayoutParams(new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));
        TextView t1 = tv("المحول", tab == 1 ? 24 : 21, tab == 1 ? Theme.txt() : Theme.txt2(), Gravity.CENTER);
        TextView t0 = tv("الحاسبة", tab == 0 ? 24 : 21, tab == 0 ? Theme.txt() : Theme.txt2(), Gravity.CENTER);
        t1.setPadding(dp(16), dp(10), dp(16), dp(10));
        t0.setPadding(dp(16), dp(10), dp(16), dp(10));
        t1.setOnClickListener(v -> { tab = 1; showMain(); });
        t0.setOnClickListener(v -> { tab = 0; showMain(); });
        pair(tabs, t0, new LinearLayout.LayoutParams(-2, -2), t1, new LinearLayout.LayoutParams(-2, -2));
        h.addView(tabs);
        col.addView(h);
        if (tab == 0) col.addView(calcBody(), lp(-1, 0, 1));
        else col.addView(converterHome(), lp(-1, 0, 1));
        setScreen(col);
    }

    PopupWindow menu;

    void closeMenu() {
        if (menu != null) { menu.dismiss(); menu = null; }
    }

    void copyResult() {
        String r = err != null ? "" : ex.toString();
        ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
        cm.setPrimaryClip(ClipData.newPlainText("r", r));
        Toast.makeText(this, tr("تم نسخ النتيجة"), Toast.LENGTH_SHORT).show();
    }

    LinearLayout.LayoutParams menuRowLp() {
        LinearLayout.LayoutParams p = lp(-1, dp(54), 0);
        p.topMargin = dp(3);
        return p;
    }

    /** The overflow menu: a rounded card, one thin icon per item, and room between them. */
    void showMenu(View anchor) {
        closeMenu();
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(8), dp(8), dp(8), dp(8));
        card.setBackground(rr(Theme.card(), 24, 0, 0));
        card.addView(menuRow(Icons.RECEIPT, "قسم الفاتورة", Theme.icon(),
                v -> { closeMenu(); showBills(); }), menuRowLp());
        card.addView(menuRow(Icons.HISTORY, "السجل", Theme.icon(),
                v -> { closeMenu(); showHistory(); }), menuRowLp());
        if (tab == 0) card.addView(menuRow(Icons.COPY, "نسخ النتيجة", Theme.icon(),
                v -> { closeMenu(); copyResult(); }), menuRowLp());
        card.addView(menuRow(Icons.GLOBE, "اللغة", Theme.icon(),
                v -> { closeMenu(); chooseLanguage(); }), menuRowLp());
        card.addView(menuRow(Icons.GEAR, "الإعدادات", Theme.icon(),
                v -> { closeMenu(); showSettings(); }), menuRowLp());
        int w = dp(232);
        menu = new PopupWindow(card, w, -2, true);
        menu.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));
        menu.setOutsideTouchable(true);
        menu.setElevation(dp(12));
        menu.showAsDropDown(anchor, rtl ? 0 : -dp(8), dp(6));
    }

    boolean pendingFloat;

    // ---------- first-run welcome ----------
    static final String[][] WELCOME = {
        {"حاسبة بسيطة وسريعة", "حاسبة أساسية وعلمية مع سجل لعملياتك. تعمل بدون إنترنت."},
        {"محول شامل", "الطول والكتلة والمساحة والوقت والبيانات والحجم والسرعة والحرارة، إضافة إلى التاريخ والخصم والمالية ونظام الأرقام وكتلة الجسم."},
        {"حاسبة عائمة", "افتح حاسبة صغيرة فوق أي تطبيق من الزر في أعلى الشاشة. يطلب التطبيق إذن العرض فوق التطبيقات عند أول استخدام فقط."}};
    static final int[] WELCOME_ICON = {Icons.BMI, Icons.LENGTH, Icons.FLOAT};

    void showWelcome(final int page) {
        screen = 9;
        final LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(24), dp(16), dp(24), dp(24));
        final boolean last = page == WELCOME.length - 1;
        // Skip at the end side
        TextView skip = tv("تخطي", 16, Theme.txt2(), Gravity.CENTER);
        skip.setPadding(dp(16), dp(12), dp(16), dp(12));
        skip.setVisibility(last ? View.INVISIBLE : View.VISIBLE);
        skip.setOnClickListener(v -> finishWelcome());
        LinearLayout top = new LinearLayout(this);
        top.setGravity(EN() | Gravity.CENTER_VERTICAL);
        top.addView(skip);
        col.addView(top, lp(-1, dp(56), 0));
        // page content
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setGravity(Gravity.CENTER);
        FrameLayout tile = new FrameLayout(this);
        tile.setBackground(rr(Theme.soft(), 40, 0, 0));
        IconView ic = new IconView(this, WELCOME_ICON[page], 0xFFFF8719, 84);
        tile.addView(ic, new FrameLayout.LayoutParams(dp(160), dp(160), Gravity.CENTER));
        ic.setClickable(false);
        body.addView(tile, lp(dp(160), dp(160), 0));
        TextView t = tv(WELCOME[page][0], 28, Theme.txt(), Gravity.CENTER);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        LinearLayout.LayoutParams tp = lp(-1, -2, 0);
        tp.topMargin = dp(40);
        body.addView(t, tp);
        TextView b = tv(WELCOME[page][1], 17, Theme.txt2(), Gravity.CENTER);
        b.setLineSpacing(0, 1.25f);
        LinearLayout.LayoutParams bp = lp(-1, -2, 0);
        bp.topMargin = dp(16);
        body.addView(b, bp);
        col.addView(body, lp(-1, 0, 1));
        // page dots
        LinearLayout dots = new LinearLayout(this);
        dots.setGravity(Gravity.CENTER);
        for (int i = 0; i < WELCOME.length; i++) {
            View d = new View(this);
            d.setBackground(rr(i == page ? 0xFFFF8719 : 0xFFD9D9D9, 5, 0, 0));
            LinearLayout.LayoutParams dpm = lp(dp(i == page ? 24 : 10), dp(10), 0);
            dpm.setMargins(dp(4), 0, dp(4), 0);
            if (rtl) dots.addView(d, 0, dpm); else dots.addView(d, dpm);
        }
        LinearLayout.LayoutParams dl = lp(-1, dp(32), 0);
        col.addView(dots, dl);
        TextView btn = tv(last ? "ابدأ" : "التالي", 19, Color.WHITE, Gravity.CENTER);
        btn.setTypeface(Typeface.DEFAULT_BOLD);
        btn.setBackground(rr(0xFFFF8719, 20, 0, 0));
        btn.setOnClickListener(v -> { if (last) finishWelcome(); else showWelcome(page + 1); });
        col.addView(btn, lp(-1, dp(64), 0));
        // swipe: next page is toward the start side (left in English, right in Arabic)
        final float[] x0 = {0};
        col.setOnTouchListener((v, e) -> {
            if (e.getAction() == android.view.MotionEvent.ACTION_DOWN) x0[0] = e.getX();
            else if (e.getAction() == android.view.MotionEvent.ACTION_UP) {
                float dx = e.getX() - x0[0];
                if (Math.abs(dx) > dp(60)) {
                    boolean forward = rtl ? dx > 0 : dx < 0;
                    if (forward && page < WELCOME.length - 1) showWelcome(page + 1);
                    else if (!forward && page > 0) showWelcome(page - 1);
                }
            }
            return true;
        });
        setScreen(col);
    }

    void finishWelcome() {
        sp.edit().putBoolean("welcomed", true).apply();
        screen = 0;
        showMain();
    }

    /** Open the floating mini calculator; asks for the "display over other apps" permission first if needed. */
    void startFloating() {
        if (!FloatingCalcService.canDraw(this)) {
            new AlertDialog.Builder(this).setTitle(tr("الحاسبة العائمة تحتاج إذن"))
                    .setMessage(tr("لعرض حاسبة صغيرة فوق التطبيقات الأخرى، اسمح لهذا التطبيق بالعرض فوق التطبيقات الأخرى. ستفتح الإعدادات الآن."))
                    .setPositiveButton(tr("فتح الإعدادات"), (d, w) -> {
                        pendingFloat = true;
                        startActivity(new android.content.Intent(android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                android.net.Uri.parse("package:" + getPackageName())));
                    })
                    .setNegativeButton(tr("إلغاء"), null).show();
            return;
        }
        launchFloat();
    }

    void launchFloat() {
        pendingFloat = false;
        try {
            startForegroundService(new android.content.Intent(this, FloatingCalcService.class));
            moveTaskToBack(true);
        } catch (RuntimeException e) {
            Toast.makeText(this, tr("خطأ"), Toast.LENGTH_SHORT).show();
        }
    }

    @Override protected void onResume() {
        super.onResume();
        if (pendingFloat && FloatingCalcService.canDraw(this)) launchFloat();
    }

    void chooseLanguage() {
        final String[] codes = {"system", "ar", "en"};
        String[] names = {tr("لغة النظام"), "العربية", "English"};
        String cur = sp.getString("lang", "system");
        int sel = 0;
        for (int i = 0; i < codes.length; i++) if (codes[i].equals(cur)) sel = i;
        new AlertDialog.Builder(this).setTitle(tr("اللغة")).setSingleChoiceItems(names, sel, (d, w) -> {
            sp.edit().putString("lang", codes[w]).apply();
            d.dismiss();
            recreate();
        }).setNegativeButton(tr("إلغاء"), null).show();
    }

    // ---------- calculator ----------
    View calcBody() {
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        LinearLayout disp = new LinearLayout(this);
        disp.setOrientation(LinearLayout.VERTICAL);
        disp.setGravity(Gravity.BOTTOM);
        disp.setPadding(dp(27), 0, dp(27), dp(18));
        tvTop = tv("", 24, Theme.txt2(), Gravity.RIGHT);
        tvTop.setTextDirection(View.TEXT_DIRECTION_LTR);
        tvTop.setMaxLines(1);
        tvTop.setAutoSizeTextTypeUniformWithConfiguration(14, 26, 2, TypedValue.COMPLEX_UNIT_SP);
        tvMain = tv("0", 56, Theme.txt(), Gravity.RIGHT);
        tvMain.setTextDirection(View.TEXT_DIRECTION_LTR);
        tvMain.setMaxLines(1);
        tvMain.setAutoSizeTextTypeUniformWithConfiguration(28, 58, 2, TypedValue.COMPLEX_UNIT_SP);
        disp.addView(tvTop, lp(-1, dp(34), 0));
        disp.addView(tvMain, lp(-1, dp(74), 0));
        kpHolder = new LinearLayout(this);
        kpHolder.setOrientation(LinearLayout.VERTICAL);
        kpHolder.setPadding(dp(21), 0, dp(21), dp(10));
        if (twoPane()) {
            // tablet landscape: display on the start side, keypad on the end side
            col.setOrientation(LinearLayout.HORIZONTAL);
            kpHolder.setGravity(Gravity.CENTER_VERTICAL);
            pair(col, disp, lp(0, -1, 1), kpHolder, lp(0, -1, 1));
        } else {
            col.addView(disp, lp(-1, 0, 1));
            col.addView(kpHolder, lp(-1, -2, 0));
        }
        buildCalcKeypad();
        applyKpVisibility();
        updateDisplay();
        return col;
    }

    void applyKpVisibility() {
        if (kpHolder != null) kpHolder.setVisibility(View.VISIBLE);
    }

    void buildCalcKeypad() {
        kpHolder.removeAllViews();
        String minus = "−";
        String[][] rows;
        if (!sci) {
            rows = new String[][]{
                    {"AC", "⌫", "%", "÷"}, {"7", "8", "9", "×"}, {"4", "5", "6", minus}, {"1", "2", "3", "+"}, {"SW", "0", ".", "="}};
        } else {
            rows = new String[][]{
                    {"2nd", deg ? "deg" : "rad", second ? "sin^−1" : "sin", second ? "cos^−1" : "cos", second ? "tan^−1" : "tan"},
                    {second ? "y√x" : "x^y", second ? "10^x" : "lg", second ? "e^x" : "ln", "(", ")"},
                    {second ? "x^2" : "√x", "AC", "⌫", "%", "÷"},
                    {"x!", "7", "8", "9", "×"},
                    {"1/x", "4", "5", "6", minus},
                    {"π", "1", "2", "3", "+"},
                    {"SW", "e", "0", ".", "="}};
        }
        int rh = twoPane() ? (sci ? 56 : 84) : sci ? 60 : 74;
        for (String[] r : rows) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            for (String k : r) {
                int st;
                int icon = -1;
                if (k.equals("=")) st = Key.EQUALS;
                else if (k.equals("SW")) { st = Key.ICON; icon = Icons.SWAP; }
                else if (k.equals("⌫")) { st = Key.FUNC; icon = Icons.BACKSPACE; }
                else if ("AC%÷×−+".contains(k) && k.length() == 1 || k.equals("AC")) st = Key.FUNC;
                else if (k.length() == 1 && (Character.isDigit(k.charAt(0)) || k.equals("."))) st = Key.NORMAL;
                else if (k.equals("2nd") && second) st = Key.SCI_ON;
                else if (k.equals("(") || k.equals(")")) st = Key.SCI;
                else st = Key.SCI;
                if (k.equals("e") || k.equals("π")) st = Key.SCI;
                Key kv = new Key(this, k, st, icon);
                LinearLayout.LayoutParams p = lp(0, dp(rh - 10), 1);
                p.setMargins(dp(5), dp(5), dp(5), dp(5));
                kv.setLayoutParams(p);
                kv.setOnClickListener(v -> press(k));
                row.addView(kv);
            }
            kpHolder.addView(row, lp(-1, dp(rh), 0));
        }
    }

    boolean operand() {
        if (ex.length() == 0) return false;
        char c = ex.charAt(ex.length() - 1);
        return Character.isDigit(c) || c == ')' || c == 'π' || c == 'e' || c == '%' || c == '!';
    }

    boolean isOp(char c) { return c == '+' || c == '-' || c == '×' || c == '÷' || c == '^'; }

    String lastToken() {
        int i = ex.length();
        while (i > 0 && (Character.isDigit(ex.charAt(i - 1)) || ex.charAt(i - 1) == '.')) i--;
        return ex.substring(i);
    }

    void startNew() {
        if (done) { ex.setLength(0); done = false; }
    }

    void fn(String f) {
        startNew();
        if (operand()) ex.append('×');
        ex.append(f);
    }

    void post(String f) {
        if (operand() || (ex.length() > 0 && ex.charAt(ex.length() - 1) == ')')) { done = false; ex.append(f); }
    }

    void press(String k) {
        boolean wasErr = err != null;
        err = null;
        // a runaway expression (held keys) would nest too deep for the parser; the display caps long before this
        if (ex.length() > 400 && !k.equals("AC") && !k.equals("⌫")) return;
        switch (k) {
            case "AC": ex.setLength(0); done = false; break;
            case "⌫": back(); break;
            case "SW": sci = !sci; sp.edit().putBoolean("sci", sci).apply(); buildCalcKeypad(); break;
            case "2nd": second = !second; buildCalcKeypad(); break;
            case "deg": case "rad": deg = !deg; sp.edit().putBoolean("deg", deg).apply(); buildCalcKeypad(); break;
            case "=": equal(); break;
            case "+": case "−": case "×": case "÷": op(k.equals("−") ? "-" : k); break;
            case ".": dot(); break;
            case "(": fn("("); break;
            case ")": {
                int o = 0;
                for (int i = 0; i < ex.length(); i++) { if (ex.charAt(i) == '(') o++; else if (ex.charAt(i) == ')') o--; }
                if (o > 0 && operand()) ex.append(')');
                break;
            }
            case "%": post("%"); break;
            case "x!": post("!"); break;
            case "1/x": post("^(-1)"); break;
            case "x^2": post("^2"); break;
            case "x^y": if (operand()) { done = false; ex.append('^'); } break;
            case "y√x": if (operand()) { done = false; ex.append("^(1÷("); } break;
            case "√x": fn("√("); break;
            case "sin": fn("sin("); break;
            case "cos": fn("cos("); break;
            case "tan": fn("tan("); break;
            case "sin^−1": fn("asin("); break;
            case "cos^−1": fn("acos("); break;
            case "tan^−1": fn("atan("); break;
            case "lg": fn("lg("); break;
            case "ln": fn("ln("); break;
            case "10^x": fn("10^("); break;
            case "e^x": fn("e^("); break;
            case "π": fn("π"); break;
            case "e": fn("e"); break;
            default: digit(k);
        }
        updateDisplay();
    }

    void digit(String k) {
        startNew();
        String t = lastToken();
        if (t.equals("0")) {
            if (k.equals("0")) return;
            ex.setLength(ex.length() - 1);
        } else if (t.isEmpty() && ex.length() > 0) {
            char c = ex.charAt(ex.length() - 1);
            if (c == ')' || c == 'π' || c == 'e' || c == '%' || c == '!') ex.append('×');
        }
        if (t.length() > 30) return;
        ex.append(k);
    }

    void dot() {
        startNew();
        String t = lastToken();
        if (t.isEmpty()) {
            if (operand()) ex.append('×');
            ex.append("0.");
        } else if (!t.contains(".")) ex.append('.');
    }

    void op(String k) {
        done = false;
        int n = ex.length();
        if (n == 0) { if (k.equals("-")) ex.append('-'); return; }
        char last = ex.charAt(n - 1);
        if (last == '(') { if (k.equals("-")) ex.append('-'); return; }
        if (isOp(last)) {
            if (k.equals("-") && (last == '×' || last == '÷' || last == '^')) { ex.append('-'); return; }
            if (n == 1) return;
            ex.setLength(n - 1);
            if (ex.length() > 0 && isOp(ex.charAt(ex.length() - 1)) && ex.length() > 1) ex.setLength(ex.length() - 1);
            if (ex.length() == 0 || ex.charAt(ex.length() - 1) == '(') { if (k.equals("-")) ex.append('-'); return; }
        }
        ex.append(k);
    }

    void back() {
        done = false;
        int n = ex.length();
        if (n == 0) return;
        if (ex.charAt(n - 1) == '(') {
            if (n >= 2 && ex.charAt(n - 2) == '√') { ex.setLength(n - 2); return; }
            int i = n - 1;
            while (i > 0 && Character.isLetter(ex.charAt(i - 1))) i--;
            ex.setLength(i == n - 1 ? n - 1 : i);
            return;
        }
        ex.setLength(n - 1);
    }

    boolean plainNumber(String s) {
        return s.matches("-?[0-9.]+(E-?[0-9]+)?");
    }

    void equal() {
        if (ex.length() == 0) return;
        String e = ex.toString();
        try {
            double v = Engine.eval(e, deg);
            String r = Engine.fmt(v);
            if (r == null) { err = "خطأ"; return; }
            if (!plainNumber(e)) {
                topText = Engine.fmtExpr(e) + "=";
                addHistory(e, r);
            } else topText = "";
            ex.setLength(0);
            ex.append(r);
            done = true;
        } catch (ArithmeticException x) {
            err = "div0".equals(x.getMessage()) ? "لا يمكن القسمة على صفر" : "خطأ";
        } catch (RuntimeException x) {
            err = "صيغة غير صالحة";
        }
    }

    void updateDisplay() {
        if (tvMain == null) return;
        if (err != null) {
            tvMain.setText(tr(err));
            tvTop.setText("");
            return;
        }
        tvMain.setText(ex.length() == 0 ? "0" : Engine.fmtExpr(ex.toString()));
        if (done) tvTop.setText(topText);
        else {
            String pv = "";
            String e = ex.toString();
            if (e.length() > 0 && !plainNumber(e)) {
                try {
                    String r = Engine.fmt(Engine.eval(e, deg));
                    if (r != null) pv = Engine.fmtExpr(r);
                } catch (RuntimeException x) { /* no preview */ }
            }
            tvTop.setText(pv);
        }
    }

    // ---------- history ----------
    void addHistory(String expr, String res) {
        String h = sp.getString("h", "");
        long stamp = System.currentTimeMillis();
        // the timestamp is the entry's key: a second entry in the same millisecond must not share it
        while (h.startsWith(stamp + "\t")) stamp++;
        String line = stamp + "\t" + expr + "\t" + res;
        String[] ls = h.isEmpty() ? new String[0] : h.split("\n");
        StringBuilder b = new StringBuilder(line);
        for (int i = 0; i < ls.length && i < 199; i++) b.append('\n').append(ls[i]);
        sp.edit().putString("h", b.toString()).apply();
    }

    View subHeader(String title, int left, View.OnClickListener lc) {
        FrameLayout h = topBar();
        h.addView(iconBtn(Icons.BACK, Theme.icon(), ST(), v -> { screen = 0; showMain(); }));
        TextView t = tv(title, 22, Theme.txt(), Gravity.CENTER);
        h.addView(t, new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));
        if (left >= 0) h.addView(iconBtn(left, Theme.icon(), EN(), lc));
        return h;
    }

    /** Selection mode on the history list: the entry timestamps ticked for a bulk delete. */
    final java.util.LinkedHashSet<String> histSel = new java.util.LinkedHashSet<>();
    boolean histSelect;
    PopupWindow histMenu;

    void closeHistMenu() {
        if (histMenu != null) { histMenu.dismiss(); histMenu = null; }
    }

    /** The stored history text with the given entries (by timestamp) taken out. */
    static String histWithout(String h, java.util.Set<String> drop) {
        StringBuilder b = new StringBuilder();
        for (String line : h.split("\n")) {
            String[] f = line.split("\t");
            if (f.length < 3 || drop.contains(f[0])) continue;
            if (b.length() > 0) b.append('\n');
            b.append(line);
        }
        return b.toString();
    }

    /** Delete entries and their notes, then show the list again. */
    void deleteHistory(java.util.Set<String> keys) {
        SharedPreferences.Editor ed = sp.edit();
        String rest = histWithout(sp.getString("h", ""), keys);
        if (rest.isEmpty()) ed.remove("h"); else ed.putString("h", rest);
        for (String k : keys) ed.remove("note_" + k);
        ed.apply();
        histSel.clear();
        histSelect = false;
        showHistory();
        Toast.makeText(this, tr("تم الحذف"), Toast.LENGTH_SHORT).show();
    }

    /** Tick or untick one entry while selecting. */
    void toggleHist(String ts) {
        if (!histSel.remove(ts)) histSel.add(ts);
        if (histSel.isEmpty()) histSelect = false;
        showHistory();
    }

    void confirmDeleteSelected() {
        final int n = histSel.size();
        if (n == 0) return;
        String msg = n == 1 ? tr("حذف العنصر المحدد؟") : String.format(tr("حذف %d عناصر؟"), n);
        confirm(msg, () -> deleteHistory(new java.util.LinkedHashSet<>(histSel)));
    }

    /** One row of the history menu: icon at the start side, label after it. */
    View menuRow(int icon, String label, int color, View.OnClickListener l) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        IconView ic = new IconView(this, icon, color, 21);
        ic.setClickable(false);
        TextView t = tv(label, 16, color, ST() | Gravity.CENTER_VERTICAL);
        t.setPadding(dp(12), 0, dp(12), 0);
        pair(row, ic, lp(dp(22), dp(22), 0), t, lp(0, dp(50), 1));
        row.setOnClickListener(l);
        return row;
    }

    /** Light tap on an entry: copy it, add a note to it, or delete it. */
    void showHistMenu(View anchor, final String ts, final String expr, final String res, final String nkey) {
        closeHistMenu();
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(8), dp(8), dp(8), dp(8));
        card.setBackground(rr(Theme.card(), 22, 0, 0));
        card.addView(menuRow(Icons.USE, "استعمال النتيجة", Theme.icon(), v -> {
            closeHistMenu();
            ex.setLength(0);
            ex.append(res);
            done = true;
            topText = Engine.fmtExpr(expr) + "=";
            tab = 0;
            screen = 0;
            showMain();
        }), lp(-1, -2, 0));
        card.addView(menuRow(Icons.COPY, "نسخ", Theme.icon(), v -> {
            closeHistMenu();
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            cm.setPrimaryClip(ClipData.newPlainText("r", Engine.fmtExpr(res)));
            Toast.makeText(this, tr("تم النسخ"), Toast.LENGTH_SHORT).show();
        }), lp(-1, -2, 0));
        card.addView(menuRow(Icons.NOTE, "إضافة ملاحظة", Theme.icon(), v -> { closeHistMenu(); editNote(nkey); }), lp(-1, -2, 0));
        card.addView(menuRow(Icons.TRASH, "حذف", Theme.DANGER, v -> {
            closeHistMenu();
            deleteHistory(java.util.Collections.singleton(ts));
        }), lp(-1, -2, 0));
        int w = dp(216);
        histMenu = new PopupWindow(card, w, -2, true);
        histMenu.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));
        histMenu.setOutsideTouchable(true);
        histMenu.setElevation(dp(10));
        histMenu.showAsDropDown(anchor, rtl ? anchor.getWidth() - w : 0, dp(2));
    }

    void showHistory() {
        screen = 1;
        closeHistMenu();
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        if (histSelect) {
            // selection bar: close at the start side, the count in the middle, delete at the end side
            FrameLayout h = topBar();
            h.addView(iconBtn(Icons.CLOSE, Theme.icon(), ST(), v -> { histSelect = false; histSel.clear(); showHistory(); }));
            TextView t = tv(histSel.size() + " " + tr("محدّد"), 19, Theme.txt(), Gravity.CENTER);
            h.addView(t, new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));
            if (!histSel.isEmpty()) h.addView(iconBtn(Icons.TRASH, Theme.icon(), EN(), v -> confirmDeleteSelected()));
            col.addView(h);
        } else {
            col.addView(subHeader("السجل", Icons.TRASH, v ->
                    confirm(tr("مسح كل السجل؟"), tr("مسح"), () -> {
                        SharedPreferences.Editor ed = sp.edit().remove("h");
                        for (String k : new ArrayList<>(sp.getAll().keySet())) if (k.startsWith("note_")) ed.remove(k);
                        ed.apply();
                        histSelect = false; histSel.clear();
                        showHistory();
                    })));
        }
        ScrollView sv = new ScrollView(this);
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(dp(17), dp(8), dp(17), dp(24));
        sv.addView(list);
        col.addView(sv, lp(-1, 0, 1));
        String h = sp.getString("h", "");
        if (h.isEmpty()) {
            TextView e = tv("لا يوجد سجل", 18, Theme.txt2(), Gravity.CENTER);
            e.setPadding(0, dp(120), 0, 0);
            list.addView(e, lp(-1, -2, 0));
        } else {
            String lastDay = "";
            for (String line : h.split("\n")) {
                String[] f = line.split("\t");
                if (f.length < 3) continue;
                long ts;
                try { ts = Long.parseLong(f[0]); } catch (NumberFormatException x) { continue; }
                java.util.Calendar cal = java.util.Calendar.getInstance();
                cal.setTimeInMillis(ts);
                String day = String.format(Locale.US, "%04d/%02d/%02d", cal.get(java.util.Calendar.YEAR),
                        cal.get(java.util.Calendar.MONTH) + 1, cal.get(java.util.Calendar.DAY_OF_MONTH));
                if (!day.equals(lastDay)) {
                    if (!lastDay.isEmpty()) {
                        View sep = new View(this);
                        sep.setBackgroundColor(Theme.line());
                        LinearLayout.LayoutParams sp2 = lp(-1, dp(1), 0);
                        sp2.topMargin = dp(18);
                        list.addView(sep, sp2);
                    }
                    TextView d = tv(day, 15, Theme.label(), ST());
                    d.setTextDirection(View.TEXT_DIRECTION_LTR);
                    LinearLayout.LayoutParams dl = lp(-1, -2, 0);
                    dl.topMargin = dp(18);
                    list.addView(d, dl);
                    lastDay = day;
                }
                final String expr = f[1], res = f[2];
                final String tsKey = f[0];
                final String nkey = "note_" + tsKey;
                final boolean picked = histSel.contains(tsKey);
                TextView it = tv("", 24, Theme.txt(), Gravity.RIGHT);
                it.setTextDirection(View.TEXT_DIRECTION_LTR);
                String a = Engine.fmtExpr(expr) + "= ";
                android.text.SpannableStringBuilder sb = new android.text.SpannableStringBuilder(a + Engine.fmtExpr(res));
                sb.setSpan(new android.text.style.ForegroundColorSpan(Theme.txt2()), 0, a.length(), 0);
                it.setText(sb);
                it.setPadding(0, dp(16), 0, dp(16));
                String note = sp.getString(nkey, "");
                TextView nt = tv(note.isEmpty() ? "إضافة ملاحظة" : note, 15, note.isEmpty() ? OR : Theme.txt2(), ST());
                nt.setText(note.isEmpty() ? "+ " + tr("إضافة ملاحظة") : note);
                nt.setPadding(0, 0, 0, dp(10));
                nt.setMinHeight(dp(32));
                // light tap: the menu; long press: select this entry and start multi-select
                it.setOnClickListener(v -> { if (histSelect) toggleHist(tsKey); else showHistMenu(it, tsKey, expr, res, nkey); });
                it.setOnLongClickListener(v -> {
                    if (!histSelect) histSelect = true;
                    histSel.add(tsKey);
                    showHistory();
                    return true;
                });
                nt.setOnClickListener(v -> { if (histSelect) toggleHist(tsKey); else editNote(nkey); });
                nt.setOnLongClickListener(v -> {
                    if (!histSelect) histSelect = true;
                    histSel.add(tsKey);
                    showHistory();
                    return true;
                });
                LinearLayout cellBox = new LinearLayout(this);
                cellBox.setOrientation(LinearLayout.VERTICAL);
                cellBox.setPadding(dp(10), 0, dp(10), 0);
                if (picked) cellBox.setBackground(rr(Theme.soft(), 16, 0, 0));
                cellBox.addView(it, lp(-1, -2, 0));
                cellBox.addView(nt, lp(-1, -2, 0));
                list.addView(cellBox, lp(-1, -2, 0));
            }
        }
        setScreen(col);
    }

    /** Note editor: a centred card with rounded corners. */
    void editNote(String nkey) {
        final Dialog dlg = new Dialog(this);
        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setBackground(rr(Theme.card(), 28, 0, 0));
        c.setPadding(dp(22), dp(20), dp(22), dp(18));
        TextView title = tv("ملاحظة", 19, Theme.txt(), Gravity.CENTER);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        c.addView(title, lp(-1, -2, 0));
        final android.widget.EditText et = new android.widget.EditText(this);
        et.setText(sp.getString(nkey, ""));
        et.setSelection(et.getText().length());
        et.setHint(tr("اكتب ملاحظتك"));
        et.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
        et.setTextColor(Theme.txt());
        et.setHintTextColor(Theme.hint());
        et.setBackground(rr(Theme.field(), 16, 0, 0));
        et.setPadding(dp(14), dp(12), dp(14), dp(12));
        et.setTextDirection(View.TEXT_DIRECTION_LOCALE);
        et.setMinLines(3);
        et.setGravity(Gravity.TOP | ST());
        LinearLayout.LayoutParams ep = lp(-1, -2, 0);
        ep.topMargin = dp(14);
        c.addView(et, ep);
        LinearLayout bt = new LinearLayout(this);
        TextView save = tv("حفظ", 17, Color.WHITE, Gravity.CENTER);
        save.setBackground(rr(OR, 24, 0, 0));
        TextView cancel = tv("إلغاء", 17, Theme.txt(), Gravity.CENTER);
        cancel.setBackground(rr(Theme.chip(), 24, 0, 0));
        save.setOnClickListener(v -> {
            String t = et.getText().toString().trim().replace('\n', ' ');
            if (t.isEmpty()) sp.edit().remove(nkey).apply(); else sp.edit().putString(nkey, t).apply();
            dlg.dismiss();
            showHistory();
        });
        cancel.setOnClickListener(v -> dlg.dismiss());
        LinearLayout.LayoutParams b1 = lp(0, dp(50), 1), b2 = lp(0, dp(50), 1);
        if (rtl) { b1.rightMargin = dp(6); b2.leftMargin = dp(6); bt.addView(save, b1); bt.addView(cancel, b2); }
        else { b2.rightMargin = dp(6); b1.leftMargin = dp(6); bt.addView(cancel, b2); bt.addView(save, b1); }
        LinearLayout.LayoutParams bp = lp(-1, -2, 0);
        bp.topMargin = dp(16);
        c.addView(bt, bp);
        if (!sp.getString(nkey, "").isEmpty()) {
            TextView del = tv("حذف الملاحظة", 15, Theme.DANGER, Gravity.CENTER);
            del.setOnClickListener(v -> { sp.edit().remove(nkey).apply(); dlg.dismiss(); showHistory(); });
            LinearLayout.LayoutParams dp2 = lp(-1, dp(44), 0);
            dp2.topMargin = dp(6);
            c.addView(del, dp2);
        }
        FrameLayout wrap = new FrameLayout(this);
        wrap.setPadding(dp(24), dp(24), dp(24), dp(24));
        wrap.addView(c, new FrameLayout.LayoutParams(-1, -2));
        dlg.setContentView(wrap);
        Window w = dlg.getWindow();
        w.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));
        w.setLayout(-1, -2);
        w.setGravity(Gravity.CENTER);
        w.setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE);
        dlg.show();
    }

    // ---------- converter ----------
    static final class Cat {
        final String name; final int icon;
        Cat(String n, int i) { name = n; icon = i; }
    }

    final Cat[] cats = {
            new Cat("الطول", Icons.LENGTH), new Cat("الكتلة", Icons.MASS), new Cat("المساحة", Icons.AREA),
            new Cat("الوقت", Icons.TIME), new Cat("مالية", Icons.FINANCE), new Cat("البيانات", Icons.DATA),
            new Cat("التاريخ", Icons.DATE), new Cat("الخصم", Icons.DISCOUNT), new Cat("الحجم", Icons.VOLUME),
            new Cat("نظام الأرقام", Icons.NUMSYS), new Cat("السرعة", Icons.SPEED), new Cat("درجة الحرارة", Icons.TEMP),
            new Cat("كتلة الجسم", Icons.BMI)};

    View converterHome() {
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(10), dp(36), dp(10), 0);
        ScrollView sv = new ScrollView(this);
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        sv.addView(list);
        final int cols = tablet() ? (twoPane() ? 5 : 4) : 3;
        for (int r = 0; r < cats.length; r += cols) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            View[] cells = new View[cols];
            for (int c = 0; c < cols; c++) {
                int i = r + c;
                if (i >= cats.length) { cells[c] = new View(this); continue; }
                final Cat ct = cats[i];
                LinearLayout cell = new LinearLayout(this);
                cell.setOrientation(LinearLayout.VERTICAL);
                cell.setGravity(Gravity.CENTER_HORIZONTAL);
                IconView ic = new IconView(this, ct.icon, 0xFF7B7B7B, 34);
                ic.setClickable(false);
                cell.addView(ic, lp(dp(48), dp(48), 0));
                TextView t = tv(ct.name, 16, Theme.icon(), Gravity.CENTER);
                t.setPadding(0, dp(10), 0, 0);
                cell.addView(t, lp(-2, -2, 0));
                cell.setPadding(0, dp(24), 0, dp(24));
                cell.setOnClickListener(v -> showCategory(ct.name));
                cells[c] = cell;
            }
            if (rtl) for (int c = cols - 1; c >= 0; c--) row.addView(cells[c], lp(0, -2, 1));
            else for (int c = 0; c < cols; c++) row.addView(cells[c], lp(0, -2, 1));
            list.addView(row, lp(-1, -2, 0));
        }
        col.addView(sv, lp(-1, 0, 1));
        return col;
    }

    void showCategory(String name) {
        screen = 2;
        catName = name;
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.addView(subHeader(name.equals("كتلة الجسم") ? "مؤشر كتلة الجسم" : name, -1, null));
        View body;
        switch (name) {
            case "الطول": body = units(new String[]{"متر", "كيلومتر", "سنتيمتر", "ملليمتر", "ميل", "ياردة", "قدم", "بوصة", "ميل بحري"},
                    new double[]{1, 1000, .01, .001, 1609.344, .9144, .3048, .0254, 1852}, 0, 1, false); break;
            case "الكتلة": body = units(new String[]{"كيلوغرام", "غرام", "ملّيغرام", "طن", "رطل", "أونصة", "ستون"},
                    new double[]{1, .001, 1e-6, 1000, .45359237, .028349523125, 6.35029318}, 0, 1, false); break;
            case "المساحة": body = units(new String[]{"متر مربع", "كيلومتر مربع", "هكتار", "سنتيمتر مربع", "فدان", "قدم مربع", "بوصة مربعة", "ياردة مربعة", "ميل مربع"},
                    new double[]{1, 1e6, 1e4, 1e-4, 4046.8564224, .09290304, .00064516, .83612736, 2589988.110336}, 0, 1, false); break;
            case "الوقت": body = units(new String[]{"ثانية", "ملي ثانية", "دقيقة", "ساعة", "يوم", "أسبوع", "شهر", "سنة"},
                    new double[]{1, .001, 60, 3600, 86400, 604800, 2629800, 31557600}, 2, 3, false); break;
            case "البيانات": body = units(new String[]{"بت", "بايت", "كيلوبايت", "ميغابايت", "غيغابايت", "تيرابايت"},
                    new double[]{.125, 1, 1024, 1048576, 1073741824.0, 1099511627776.0}, 3, 4, false); break;
            case "السرعة": body = units(new String[]{"متر/ثانية", "كيلومتر/ساعة", "ميل/ساعة", "عقدة", "قدم/ثانية"},
                    new double[]{1, 1 / 3.6, .44704, 1852 / 3600.0, .3048}, 1, 2, false); break;
            case "الحجم": body = units(new String[]{"لتر", "ملّيلتر", "متر مكعب", "غالون أمريكي", "كوب", "ملعقة كبيرة", "ملعقة صغيرة", "قدم مكعب", "بوصة مكعبة", "باينت أمريكي"},
                    new double[]{1, .001, 1000, 3.785411784, .2365882365, .01478676478, .00492892159, 28.316846592, .016387064, .473176473}, 0, 1, false); break;
            case "درجة الحرارة": body = units(new String[]{"مئوية", "فهرنهايت", "كلفن"}, new double[]{1, 1, 1}, 0, 1, true); break;
            case "نظام الأرقام": body = numSys(); break;
            case "الخصم": body = form(new String[]{"السعر الأصلي", "نسبة الخصم %"}, v -> {
                double fin = v[0] * (1 - v[1] / 100.0);
                return new String[][]{{"السعر بعد الخصم", Engine.fmtShort(Math.round(fin * 100) / 100.0)},
                        {"قيمة التوفير", Engine.fmtShort(Math.round((v[0] - fin) * 100) / 100.0)}};
            }); break;
            case "مالية": body = finance(); break;
            case "كتلة الجسم": body = bmi(); break;
            default: body = dateScreen();
        }
        col.addView(body, lp(-1, 0, 1));
        setScreen(col);
    }

    // keypad for forms / units
    LinearLayout pad(String[][] rows, int rh, KeyCb cb, List<Key> out) {
        LinearLayout kp = new LinearLayout(this);
        kp.setOrientation(LinearLayout.VERTICAL);
        kp.setPadding(dp(21), 0, dp(21), dp(10));
        for (String[] r : rows) {
            LinearLayout row = new LinearLayout(this);
            for (String k0 : r) {
                String k = k0;
                float w = 1;
                if (k.endsWith("*")) { k = k.substring(0, k.length() - 1); w = 2; }
                LinearLayout.LayoutParams p = lp(0, dp(rh - 10), w);
                p.setMargins(dp(5), dp(5), dp(5), dp(5));
                if (k.isEmpty()) { View b = new View(this); row.addView(b, p); continue; }
                int st = Key.NORMAL, icon = -1;
                if (k.equals("⌫")) { st = Key.FUNC; icon = Icons.BACKSPACE; }
                else if (k.equals("AC") || k.equals("±")) st = Key.FUNC;
                else if (k.length() == 1 && Character.isLetter(k.charAt(0))) st = Key.NORMAL;
                Key kv = new Key(this, k, st, icon);
                kv.setLayoutParams(p);
                final String kk = k;
                kv.setOnClickListener(v -> cb.on(kk));
                if (out != null) out.add(kv);
                row.addView(kv);
            }
            kp.addView(row, lp(-1, dp(rh), 0));
        }
        return kp;
    }

    interface KeyCb { void on(String k); }
    interface FormFn { String[][] run(double[] v); }

    void edit(StringBuilder sb, String k, boolean neg, boolean dot) {
        switch (k) {
            case "AC": sb.setLength(0); break;
            case "⌫": if (sb.length() > 0) sb.setLength(sb.length() - 1); if (sb.toString().equals("-")) sb.setLength(0); break;
            case "±": if (neg) { if (sb.length() > 0 && sb.charAt(0) == '-') sb.deleteCharAt(0); else sb.insert(0, '-'); } break;
            case ".": if (dot && !sb.toString().contains(".")) { if (sb.length() == 0 || sb.toString().equals("-")) sb.append('0'); sb.append('.'); } break;
            default:
                if (sb.length() > 15) return;
                if (sb.toString().equals("0")) sb.setLength(0);
                else if (sb.toString().equals("-0")) sb.setLength(1);
                sb.append(k);
        }
    }

    double num(StringBuilder sb) {
        try { return sb.length() == 0 || sb.toString().equals("-") ? 0 : Double.parseDouble(sb.toString()); }
        catch (NumberFormatException e) { return 0; }
    }

    View units(String[] namesAr, double[] fac, int u0, int u1, boolean temp) {
        final String[] names = tr(namesAr);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        final StringBuilder[] raw = {new StringBuilder("1"), new StringBuilder()};
        final int[] unit = {u0, u1};
        final int[] act = {0};
        final TextView[] val = new TextView[2], un = new TextView[2];
        final LinearLayout[] cards = new LinearLayout[2];
        LinearLayout area = new LinearLayout(this);
        area.setOrientation(LinearLayout.VERTICAL);
        area.setPadding(dp(21), dp(16), dp(21), 0);
        Runnable[] refresh = new Runnable[1];
        for (int i = 0; i < 2; i++) {
            final int idx = i;
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(dp(18), dp(10), dp(18), dp(12));
            un[i] = tv("", 15, Theme.txt2(), ST());
            un[i].setPadding(0, dp(6), 0, dp(6));
            un[i].setOnClickListener(v -> new AlertDialog.Builder(this).setItems(names, (d, w) -> {
                unit[idx] = w;
                refresh[0].run();
            }).show());
            val[i] = tv("", 34, Theme.txt(), Gravity.RIGHT);
            val[i].setTextDirection(View.TEXT_DIRECTION_LTR);
            val[i].setMaxLines(1);
            val[i].setAutoSizeTextTypeUniformWithConfiguration(18, 36, 2, TypedValue.COMPLEX_UNIT_SP);
            card.addView(un[i], lp(-1, -2, 0));
            card.addView(val[i], lp(-1, dp(48), 0));
            card.setOnClickListener(v -> { act[0] = idx; if (raw[idx].length() == 0) { } refresh[0].run(); });
            cards[i] = card;
            LinearLayout.LayoutParams p = lp(-1, -2, 0);
            p.bottomMargin = dp(12);
            area.addView(card, p);
        }
        refresh[0] = () -> {
            int a = act[0], b = 1 - a;
            double x = num(raw[a]);
            double base, out;
            if (temp) {
                base = unit[a] == 0 ? x : unit[a] == 1 ? (x - 32) * 5 / 9 : x - 273.15;
                out = unit[b] == 0 ? base : unit[b] == 1 ? base * 9 / 5 + 32 : base + 273.15;
            } else {
                base = x * fac[unit[a]];
                out = base / fac[unit[b]];
            }
            val[a].setText(Engine.fmtInput(raw[a].toString()));
            val[b].setText(Engine.fmtShort(out));
            for (int i = 0; i < 2; i++) {
                un[i].setText(names[unit[i]] + " ▾");
                cards[i].setBackground(rr(Theme.card(), 16, i == a ? OR : Theme.card(), 2));
            }
            val[a].setTextColor(Theme.txt());
            val[b].setTextColor(0xFF444444);
        };
        refresh[0].run();
        col.addView(area, lp(-1, 0, 1));
        col.addView(pad(new String[][]{{"7", "8", "9", "⌫"}, {"4", "5", "6", "AC"}, {"1", "2", "3", "±"}, {"0*", ".", ""}}, 62, k -> {
            edit(raw[act[0]], k, temp, true);
            refresh[0].run();
        }, null));
        return col;
    }

    View numSys() {
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        final String[] names = tr(new String[]{"ثنائي", "ثماني", "عشري", "سداسي عشري"});
        final int[] bases = {2, 8, 10, 16};
        final StringBuilder raw = new StringBuilder("10");
        final int[] act = {2};
        final TextView[] val = new TextView[4];
        final LinearLayout[] cards = new LinearLayout[4];
        final List<Key> keys = new ArrayList<>();
        LinearLayout area = new LinearLayout(this);
        area.setOrientation(LinearLayout.VERTICAL);
        area.setPadding(dp(21), dp(8), dp(21), 0);
        Runnable[] refresh = new Runnable[1];
        for (int i = 0; i < 4; i++) {
            final int idx = i;
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.HORIZONTAL);
            card.setGravity(Gravity.CENTER_VERTICAL);
            card.setPadding(dp(18), dp(10), dp(18), dp(10));
            TextView nm = tv(names[i], 15, Theme.txt2(), ST());
            val[i] = tv("", 26, Theme.txt(), EN());
            val[i].setTextDirection(View.TEXT_DIRECTION_LTR);
            val[i].setMaxLines(1);
            val[i].setAutoSizeTextTypeUniformWithConfiguration(14, 26, 2, TypedValue.COMPLEX_UNIT_SP);
            pair(card, nm, lp(-2, -2, 0), val[i], lp(0, dp(40), 1));
            card.setOnClickListener(v -> {
                BigInteger cur = parseBase(raw.toString(), bases[act[0]]);
                act[0] = idx;
                raw.setLength(0);
                raw.append(cur.toString(bases[idx]).toUpperCase(Locale.US));
                if (raw.toString().equals("0")) raw.setLength(0);
                refresh[0].run();
            });
            cards[i] = card;
            LinearLayout.LayoutParams p = lp(-1, -2, 0);
            p.bottomMargin = dp(8);
            area.addView(card, p);
        }
        refresh[0] = () -> {
            BigInteger v = parseBase(raw.toString(), bases[act[0]]);
            for (int i = 0; i < 4; i++) {
                String t = i == act[0] ? (raw.length() == 0 ? "0" : raw.toString()) : v.toString(bases[i]).toUpperCase(Locale.US);
                val[i].setText(t);
                cards[i].setBackground(rr(Theme.card(), 16, i == act[0] ? OR : Theme.card(), 2));
            }
            for (Key k : keys) {
                String l = k.label;
                if (l.length() == 1 && Character.digit(l.charAt(0), 16) >= 0) k.setDim(Character.digit(l.charAt(0), 16) >= bases[act[0]]);
            }
        };
        col.addView(area, lp(-1, 0, 1));
        col.addView(pad(new String[][]{{"A", "B", "C", "⌫"}, {"D", "E", "F", "AC"}, {"7", "8", "9", ""}, {"4", "5", "6", ""}, {"1", "2", "3", ""}, {"0*", "", ""}}, 52, k -> {
            if (k.equals("AC") || k.equals("⌫")) edit(raw, k, false, false);
            else if (raw.length() < 40) {
                if (raw.toString().equals("0")) raw.setLength(0);
                raw.append(k);
            }
            refresh[0].run();
        }, keys));
        refresh[0].run();
        return col;
    }

    BigInteger parseBase(String s, int b) {
        if (s.isEmpty()) return BigInteger.ZERO;
        try { return new BigInteger(s, b); } catch (NumberFormatException e) { return BigInteger.ZERO; }
    }

    View form(String[] labels, FormFn fn) {
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        final int n = labels.length;
        final StringBuilder[] raw = new StringBuilder[n];
        final TextView[] val = new TextView[n];
        final LinearLayout[] cards = new LinearLayout[n];
        final int[] act = {0};
        LinearLayout area = new LinearLayout(this);
        area.setOrientation(LinearLayout.VERTICAL);
        area.setPadding(dp(21), dp(12), dp(21), 0);
        LinearLayout res = new LinearLayout(this);
        res.setOrientation(LinearLayout.VERTICAL);
        res.setPadding(dp(8), dp(10), dp(8), 0);
        Runnable[] refresh = new Runnable[1];
        for (int i = 0; i < n; i++) {
            final int idx = i;
            raw[i] = new StringBuilder();
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(dp(18), dp(8), dp(18), dp(10));
            TextView lb = tv(labels[i], 14, Theme.txt2(), ST());
            val[i] = tv("", 26, Theme.txt(), Gravity.RIGHT);
            val[i].setTextDirection(View.TEXT_DIRECTION_LTR);
            val[i].setMaxLines(1);
            val[i].setAutoSizeTextTypeUniformWithConfiguration(14, 28, 2, TypedValue.COMPLEX_UNIT_SP);
            card.addView(lb, lp(-1, -2, 0));
            card.addView(val[i], lp(-1, dp(38), 0));
            card.setOnClickListener(v -> { act[0] = idx; refresh[0].run(); });
            cards[i] = card;
            LinearLayout.LayoutParams p = lp(-1, -2, 0);
            p.bottomMargin = dp(8);
            area.addView(card, p);
        }
        area.addView(res, lp(-1, -2, 0));
        refresh[0] = () -> {
            boolean all = true;
            double[] v = new double[n];
            for (int i = 0; i < n; i++) {
                val[i].setText(Engine.fmtInput(raw[i].toString()));
                cards[i].setBackground(rr(Theme.card(), 16, i == act[0] ? OR : Theme.card(), 2));
                if (raw[i].length() == 0) all = false;
                v[i] = num(raw[i]);
            }
            res.removeAllViews();
            if (!all) return;
            String[][] out = fn.run(v);
            if (out == null) return;
            for (String[] r : out) {
                LinearLayout row = new LinearLayout(this);
                row.setPadding(dp(10), dp(8), dp(10), dp(8));
                TextView a = tv(r[1], 22, Theme.txt(), EN());
                a.setTextDirection(View.TEXT_DIRECTION_LTR);
                a.setTypeface(Typeface.DEFAULT_BOLD);
                TextView b = tv(r[0], 16, Theme.txt2(), ST());
                pair(row, b, lp(-2, -2, 0), a, lp(0, -2, 1));
                res.addView(row, lp(-1, -2, 0));
            }
        };
        refresh[0].run();
        col.addView(area, lp(-1, 0, 1));
        col.addView(pad(new String[][]{{"7", "8", "9", "⌫"}, {"4", "5", "6", "AC"}, {"1", "2", "3", ""}, {"0*", ".", ""}}, 62, k -> {
            edit(raw[act[0]], k, false, true);
            refresh[0].run();
        }, null));
        return col;
    }

    // ---------- shared field style ----------

    View ufield(String label, int lblColor, float lblSp, String hint, StringBuilder sb, boolean active, Runnable tap) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(dp(27), dp(10), dp(27), 0);
        c.addView(tv(label, lblSp, lblColor, ST()), lp(-1, -2, 0));
        TextView v = sb.length() == 0 ? tv(hint, 26, Theme.hint(), ST()) : tv(Engine.fmtInput(sb.toString()), 26, Theme.txt(), ST());
        v.setTextDirection(View.TEXT_DIRECTION_ANY_RTL);
        v.setPadding(0, dp(8), 0, dp(8));
        c.addView(v, lp(-1, -2, 0));
        View u = new View(this);
        u.setBackgroundColor(active ? OR : Theme.line());
        c.addView(u, lp(-1, dp(active ? 2 : 1), 0));
        c.setOnClickListener(x -> tap.run());
        return c;
    }

    View radio(String text, boolean on, Runnable tap) {
        LinearLayout r = new LinearLayout(this);
        r.setGravity(Gravity.CENTER_VERTICAL | ST());
        if (rtl) r.setPadding(dp(8), dp(10), dp(27), dp(10)); else r.setPadding(dp(27), dp(10), dp(8), dp(10));
        View dot = new View(this);
        dot.setBackground(on ? rr(Theme.card(), 13, OR, 6) : rr(Theme.line(), 13, 0, 0));
        LinearLayout.LayoutParams dp0 = lp(dp(26), dp(26), 0);
        if (rtl) dp0.leftMargin = dp(10); else dp0.rightMargin = dp(10);
        TextView t = tv(text, 18, Theme.txt(), Gravity.CENTER);
        pair(r, dot, dp0, t, lp(-2, -2, 0));
        r.setOnClickListener(x -> tap.run());
        return r;
    }

    View numPad(KeyCb cb, int rh) {
        return pad(new String[][]{{"7", "8", "9", "⌫"}, {"4", "5", "6", "AC"}, {"1", "2", "3", ""}, {"0*", ".", ""}}, rh, cb, null);
    }

    // ---------- finance ----------
    View finance() {
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        final StringBuilder[] raw = {new StringBuilder(), new StringBuilder("4.85")};
        final int[] act = {0};
        final boolean[] loan = {true};
        final int[] term = {1, 0};
        ScrollView sv = new ScrollView(this);
        LinearLayout holder = new LinearLayout(this);
        holder.setOrientation(LinearLayout.VERTICAL);
        sv.addView(holder);
        Runnable[] render = new Runnable[1];
        render[0] = () -> {
            holder.removeAllViews();
            holder.addView(ufield("الأساسي", Theme.txt(), 18, "أدخل القيمة", raw[0], act[0] == 0, () -> { act[0] = 0; render[0].run(); }));
            LinearLayout rd = new LinearLayout(this);
            rd.setPadding(0, dp(14), 0, dp(6));
            pair(rd, radio("القرض", loan[0], () -> { loan[0] = true; render[0].run(); }), lp(0, -2, 1),
                    radio("الاستثمار", !loan[0], () -> { loan[0] = false; render[0].run(); }), lp(0, -2, 1));
            holder.addView(rd, lp(-1, -2, 0));
            LinearLayout rt = new LinearLayout(this);
            rt.setGravity(Gravity.CENTER_VERTICAL);
            rt.setPadding(dp(27), dp(10), dp(27), dp(10));
            TextView pill = tv(raw[1].length() == 0 ? "0" : Engine.fmtInput(raw[1].toString()), 20, Theme.txt(), Gravity.CENTER);
            pill.setTextDirection(View.TEXT_DIRECTION_LTR);
            pill.setBackground(rr(0xFFEFEFEF, 10, act[0] == 1 ? OR : 0xFFEFEFEF, 2));
            pill.setPadding(dp(8), dp(6), dp(8), dp(6));
            pill.setOnClickListener(x -> { act[0] = 1; render[0].run(); });
            View sp0 = new View(this);
            // label at the start side, rate pill at the end side
            if (rtl) { rt.addView(pill, lp(dp(84), -2, 0)); rt.addView(sp0, lp(0, 1, 1)); rt.addView(tv("سعر الفائدة (%)", 18, Theme.txt(), ST()), lp(-2, -2, 0)); }
            else { rt.addView(tv("سعر الفائدة (%)", 18, Theme.txt(), ST()), lp(-2, -2, 0)); rt.addView(sp0, lp(0, 1, 1)); rt.addView(pill, lp(dp(84), -2, 0)); }
            holder.addView(rt, lp(-1, -2, 0));
            LinearLayout du = new LinearLayout(this);
            du.setGravity(Gravity.CENTER_VERTICAL);
            du.setPadding(dp(27), dp(14), dp(27), dp(14));
            IconView chev = new IconView(this, Icons.CHEV, 0xFF888888, 20);
            if (!rtl) chev.setScaleX(-1);
            TextView dv = tv(Strings.term(term[0], term[1], rtl), 16, 0xFF888888, EN());
            if (rtl) dv.setPadding(dp(6), 0, 0, 0); else dv.setPadding(0, 0, dp(6), 0);
            if (rtl) { du.addView(chev, lp(dp(28), dp(28), 0)); du.addView(dv, lp(0, -2, 1)); du.addView(tv("المدة", 18, Theme.txt(), ST()), lp(-2, -2, 0)); }
            else { du.addView(tv("المدة", 18, Theme.txt(), ST()), lp(-2, -2, 0)); du.addView(dv, lp(0, -2, 1)); du.addView(chev, lp(dp(28), dp(28), 0)); }
            du.setOnClickListener(x -> termSheet(term, () -> render[0].run()));
            holder.addView(du, lp(-1, -2, 0));
            double p = num(raw[0]), rate = num(raw[1]);
            int n = term[0] * 12 + term[1];
            if (raw[0].length() > 0 && n > 0 && p > 0) {
                LinearLayout card = new LinearLayout(this);
                card.setOrientation(LinearLayout.VERTICAL);
                card.setPadding(dp(18), dp(8), dp(18), dp(8));
                card.setBackground(rr(Theme.card(), 20, 0, 0));
                double r = rate / 1200.0;
                String[][] out;
                if (loan[0]) {
                    double m = r == 0 ? p / n : p * r / (1 - Math.pow(1 + r, -n));
                    out = new String[][]{{"القسط الشهري", Engine.fmtShort(Math.round(m * 100) / 100.0)},
                            {"إجمالي المبلغ", Engine.fmtShort(Math.round(m * n * 100) / 100.0)},
                            {"إجمالي الفائدة", Engine.fmtShort(Math.round((m * n - p) * 100) / 100.0)}};
                } else {
                    double fv = p * Math.pow(1 + r, n);
                    out = new String[][]{{"القيمة النهائية", Engine.fmtShort(Math.round(fv * 100) / 100.0)},
                            {"إجمالي الأرباح", Engine.fmtShort(Math.round((fv - p) * 100) / 100.0)}};
                }
                for (String[] o : out) card.addView(resRow(o[0], o[1]));
                LinearLayout.LayoutParams cp = lp(-1, -2, 0);
                cp.setMargins(dp(27), dp(8), dp(27), dp(8));
                holder.addView(card, cp);
            }
        };
        render[0].run();
        col.addView(sv, lp(-1, 0, 1));
        col.addView(numPad(k -> { edit(raw[act[0]], k, false, true); render[0].run(); }, 54));
        return col;
    }

    void termSheet(int[] term, Runnable done) {
        Dialog dlg = new Dialog(this);
        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable g = rr(Theme.card(), 28, 0, 0);
        g.setCornerRadii(new float[]{dp(28), dp(28), dp(28), dp(28), 0, 0, 0, 0});
        c.setBackground(g);
        c.setPadding(dp(24), dp(24), dp(24), dp(24));
        c.addView(tv("المدة", 18, Theme.txt(), Gravity.CENTER), lp(-1, -2, 0));
        LinearLayout pk = new LinearLayout(this);
        pk.setPadding(0, dp(16), 0, dp(8));
        NumberPicker y = new NumberPicker(this), m = new NumberPicker(this);
        y.setMinValue(0); y.setMaxValue(60); y.setValue(term[0]);
        m.setMinValue(0); m.setMaxValue(11); m.setValue(term[1]);
        for (NumberPicker np : new NumberPicker[]{y, m}) {
            np.setWrapSelectorWheel(false);
            np.setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS);
            if (Build.VERSION.SDK_INT >= 29) { np.setTextColor(OR); }
            try {
                java.lang.reflect.Field f = NumberPicker.class.getDeclaredField("mSelectionDivider");
                f.setAccessible(true);
                f.set(np, new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));
            } catch (Throwable t) { /* keep default divider */ }
        }
        LinearLayout cm = new LinearLayout(this);
        cm.setOrientation(LinearLayout.VERTICAL);
        cm.setGravity(Gravity.CENTER_HORIZONTAL);
        cm.addView(tv("أشهر", 14, Theme.txt2(), Gravity.CENTER));
        cm.addView(m);
        LinearLayout cy = new LinearLayout(this);
        cy.setOrientation(LinearLayout.VERTICAL);
        cy.setGravity(Gravity.CENTER_HORIZONTAL);
        cy.addView(tv("سنوات", 14, Theme.txt2(), Gravity.CENTER));
        cy.addView(y);
        pair(pk, cy, lp(0, -2, 1), cm, lp(0, -2, 1));
        c.addView(pk, lp(-1, -2, 0));
        LinearLayout bt = new LinearLayout(this);
        TextView ok = tv("موافق", 17, Color.WHITE, Gravity.CENTER);
        ok.setBackground(rr(OR, 24, 0, 0));
        TextView cancel = tv("إلغاء", 17, Theme.txt(), Gravity.CENTER);
        cancel.setBackground(rr(Theme.chip(), 24, 0, 0));
        ok.setOnClickListener(x -> {
            term[0] = y.getValue();
            term[1] = m.getValue();
            dlg.dismiss();
            done.run();
        });
        cancel.setOnClickListener(x -> dlg.dismiss());
        LinearLayout.LayoutParams b1 = lp(0, dp(52), 1), b2 = lp(0, dp(52), 1);
        if (rtl) { b1.rightMargin = dp(6); b2.leftMargin = dp(6); bt.addView(ok, b1); bt.addView(cancel, b2); }
        else { b2.rightMargin = dp(6); b1.leftMargin = dp(6); bt.addView(cancel, b2); bt.addView(ok, b1); }
        c.addView(bt, lp(-1, -2, 0));
        dlg.setContentView(c);
        Window w = dlg.getWindow();
        w.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));
        w.setLayout(-1, -2);
        w.setGravity(Gravity.BOTTOM);
        dlg.show();
    }

    // ---------- BMI ----------
    View bmi() {
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        final StringBuilder[] raw = {new StringBuilder(), new StringBuilder(), new StringBuilder()}; // age, height, weight
        final int[] act = {0};
        final boolean[] male = {true};
        final boolean[] shown = {false};
        ScrollView sv = new ScrollView(this);
        LinearLayout holder = new LinearLayout(this);
        holder.setOrientation(LinearLayout.VERTICAL);
        sv.addView(holder);
        Runnable[] render = new Runnable[1];
        render[0] = () -> {
            holder.removeAllViews();
            LinearLayout top = new LinearLayout(this);
            top.setGravity(Gravity.BOTTOM);
            LinearLayout gb = new LinearLayout(this);
            gb.setOrientation(LinearLayout.VERTICAL);
            if (rtl) gb.setPadding(dp(27), dp(10), 0, 0); else gb.setPadding(0, dp(10), dp(27), 0);
            gb.addView(tv(tr("الجنس: ") + tr(male[0] ? "ذكر" : "أنثى"), 15, Theme.label(), Gravity.LEFT), lp(-2, -2, 0));
            LinearLayout gr = new LinearLayout(this);
            gr.setPadding(0, dp(8), 0, 0);
            for (int ii = 0; ii < 2; ii++) {
                final int i = rtl ? ii : 1 - ii;
                final boolean isMale = i == 1;
                boolean on = male[0] == isMale;
                LinearLayout b = new LinearLayout(this);
                b.setGravity(Gravity.CENTER);
                b.setBackground(rr(Theme.card(), 14, 0, 0));
                IconView ic = new IconView(this, isMale ? Icons.MALE : Icons.FEMALE, on ? OR : Theme.txt2(), 34);
                ic.setClickable(false);
                b.addView(ic, lp(dp(40), dp(44), 0));
                b.setOnClickListener(x -> { male[0] = isMale; render[0].run(); });
                LinearLayout.LayoutParams p = lp(dp(46), dp(54), 0);
                p.rightMargin = dp(8);
                gr.addView(b, p);
            }
            gb.addView(gr, lp(dp(108), -2, 0));
            View af = ufield("العمر", Theme.label(), 15, "أدخل العمر", raw[0], act[0] == 0, () -> { act[0] = 0; render[0].run(); });
            pair(top, af, lp(0, -2, 1), gb, lp(dp(135), -2, 0));
            holder.addView(top, lp(-1, -2, 0));
            holder.addView(ufield("الطول (سم)", Theme.label(), 15, "أدخل الطول", raw[1], act[0] == 1, () -> { act[0] = 1; render[0].run(); }));
            holder.addView(ufield("الوزن (كجم)", Theme.label(), 15, "أدخل الوزن", raw[2], act[0] == 2, () -> { act[0] = 2; render[0].run(); }));
            if (shown[0]) {
                double h = num(raw[1]) / 100.0, w = num(raw[2]);
                LinearLayout card = new LinearLayout(this);
                card.setOrientation(LinearLayout.VERTICAL);
                card.setPadding(dp(18), dp(10), dp(18), dp(10));
                card.setBackground(rr(Theme.card(), 20, 0, 0));
                if (h <= 0 || w <= 0) {
                    card.addView(tv("أدخل الطول والوزن", 16, Theme.txt2(), Gravity.CENTER));
                } else {
                    double b = w / (h * h);
                    String cat = b < 18.5 ? "نقص في الوزن" : b < 25 ? "وزن طبيعي" : b < 30 ? "زيادة في الوزن" : "سمنة";
                    card.addView(resRow("مؤشر كتلة الجسم", String.format(Locale.US, "%.1f", b)));
                    card.addView(resRow("التصنيف", cat));
                    card.addView(resRow("الوزن الصحي", String.format(Locale.US, tr("%.1f - %.1f كجم"), 18.5 * h * h, 24.9 * h * h)));
                    double age = num(raw[0]);
                    if (raw[0].length() > 0 && age < 20) {
                        TextView n = tv("التصنيف أعلاه للبالغين، ويختلف لمن هم أقل من 20 سنة.", 13, 0xFF888888, ST());
                        n.setPadding(dp(10), dp(4), dp(10), dp(4));
                        card.addView(n);
                    }
                }
                LinearLayout.LayoutParams cp = lp(-1, -2, 0);
                cp.setMargins(dp(27), dp(16), dp(27), 0);
                holder.addView(card, cp);
            }
            TextView ab = tv("حول مؤشر كتلة الجسم (BMI)", 16, Theme.txt2(), ST());
            ab.setPadding(dp(27), dp(20), dp(27), dp(4));
            holder.addView(ab);
            TextView at = tv("هو عبارة عن وزن الشخص بالكيلوغرام مقسوم على مربع طوله بالأمتار. يعتبر مؤشر كتلة الجسم (BMI) طريقة سهلة لفحص فئة الوزن.", 13, 0xFF888888, ST());
            at.setPadding(dp(27), 0, dp(27), dp(12));
            at.setLineSpacing(dp(4), 1f);
            holder.addView(at);
        };
        render[0].run();
        col.addView(sv, lp(-1, 0, 1));
        col.addView(numPad(k -> { edit(raw[act[0]], k, false, act[0] != 0); shown[0] = false; render[0].run(); }, 48));
        TextView go = tv("احسب", 18, Color.WHITE, Gravity.CENTER);
        go.setBackground(rr(OR, 28, 0, 0));
        go.setOnClickListener(x -> { shown[0] = true; render[0].run(); });
        LinearLayout.LayoutParams gp = lp(-1, dp(56), 0);
        gp.setMargins(dp(27), dp(2), dp(27), dp(14));
        col.addView(go, gp);
        return col;
    }

    // ---------- date ----------
    static final String[] MONTHS = {"يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو", "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"};

    String dlong(LocalDate d) {
        return Strings.date(d.getDayOfMonth(), d.getMonthValue(), d.getYear(), rtl);
    }

    void pick(LocalDate cur, java.util.function.Consumer<LocalDate> cb) {
        new DatePickerDialog(this, (dp0, y, m, d) -> cb.accept(LocalDate.of(y, m + 1, d)),
                cur.getYear(), cur.getMonthValue() - 1, cur.getDayOfMonth()).show();
    }

    View divider() {
        View v = new View(this);
        v.setBackgroundColor(0xFFE2E2E2);
        return v;
    }

    View dateScreen() {
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        final LocalDate[] d = {LocalDate.now(), LocalDate.now()};
        final int[] act = {0};
        LinearLayout holder = new LinearLayout(this);
        holder.setOrientation(LinearLayout.VERTICAL);
        Runnable[] render = new Runnable[1];
        render[0] = () -> {
            holder.removeAllViews();
            for (int i = 0; i < 2; i++) {
                final int di = i;
                LinearLayout row = new LinearLayout(this);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(dp(27), dp(22), dp(27), dp(22));
                IconView ud = new IconView(this, Icons.UPDOWN, Theme.hint(), 20);
                TextView t = tv(dlong(d[i]), rtl ? 29 : 24, act[0] == i ? OR : Theme.txt(), EN());
                t.setTypeface(Typeface.DEFAULT_BOLD);
                if (rtl) t.setPadding(dp(8), 0, 0, 0); else t.setPadding(0, 0, dp(8), 0);
                TextView fl = tv(i == 0 ? "من" : "إلى", 20, Theme.txt(), ST());
                if (rtl) { row.addView(ud, lp(dp(24), dp(30), 0)); row.addView(t, lp(0, -2, 1)); row.addView(fl, lp(-2, -2, 0)); }
                else { row.addView(fl, lp(-2, -2, 0)); row.addView(t, lp(0, -2, 1)); row.addView(ud, lp(dp(24), dp(30), 0)); }
                row.setOnClickListener(x -> { act[0] = di; render[0].run(); pick(d[di], v -> { d[di] = v; render[0].run(); }); });
                holder.addView(row, lp(-1, -2, 0));
            }
            LocalDate a = d[0], b = d[1];
            LocalDate lo = b.isBefore(a) ? b : a, hi = b.isBefore(a) ? a : b;
            Period pr = Period.between(lo, hi);
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(dp(26), dp(20), dp(26), dp(20));
            card.setBackground(rr(Theme.card(), 24, 0, 0));
            card.addView(tv("الفرق", 20, OR, Gravity.CENTER), lp(-1, -2, 0));
            card.addView(divider(), mlp(dp(1), 16, 16));
            LinearLayout cols = new LinearLayout(this);
            int[] vals = {pr.getDays(), pr.getMonths(), pr.getYears()};
            String[] nm = {"أيام", "أشهر", "سنوات"};
            if (!rtl) { vals = new int[]{vals[2], vals[1], vals[0]}; nm = new String[]{nm[2], nm[1], nm[0]}; }
            for (int i = 0; i < 3; i++) {
                LinearLayout c = new LinearLayout(this);
                c.setOrientation(LinearLayout.VERTICAL);
                c.setGravity(Gravity.CENTER_HORIZONTAL);
                c.addView(tv(nm[i], 16, 0xFF777777, Gravity.CENTER));
                TextView v = tv(String.valueOf(vals[i]), 34, Theme.txt(), Gravity.CENTER);
                v.setPadding(0, dp(6), 0, 0);
                c.addView(v);
                cols.addView(c, lp(0, -2, 1));
            }
            card.addView(cols, lp(-1, -2, 0));
            card.addView(divider(), mlp(dp(1), 16, 16));
            LinearLayout sm = new LinearLayout(this);
            for (int ii = 0; ii < 2; ii++) {
                final int i = rtl ? 1 - ii : ii;
                LinearLayout c = new LinearLayout(this);
                c.setOrientation(LinearLayout.VERTICAL);
                c.setGravity(Gravity.CENTER_HORIZONTAL);
                c.addView(tv(i == 0 ? "من" : "إلى", 20, OR, Gravity.CENTER));
                TextView v = tv(dlong(d[i]), 17, Theme.txt2(), Gravity.CENTER);
                v.setPadding(0, dp(6), 0, 0);
                c.addView(v);
                sm.addView(c, lp(0, -2, 1));
            }
            card.addView(sm, lp(-1, -2, 0));
            long days = ChronoUnit.DAYS.between(lo, hi);
            TextView dd = tv(Strings.totalDays(Engine.group(String.valueOf(days)), days, rtl), 15, 0xFF888888, Gravity.CENTER);
            dd.setPadding(0, dp(14), 0, 0);
            card.addView(dd);
            LinearLayout.LayoutParams cp = lp(-1, -2, 0);
            cp.setMargins(dp(27), dp(24), dp(27), 0);
            holder.addView(card, cp);
        };
        render[0].run();
        col.addView(holder, lp(-1, 0, 1));
        return col;
    }

    LinearLayout.LayoutParams mlp(int h, int top, int bottom) {
        LinearLayout.LayoutParams p = lp(-1, h, 0);
        p.topMargin = dp(top);
        p.bottomMargin = dp(bottom);
        return p;
    }

    View resRow(String label, String value) {
        LinearLayout row = new LinearLayout(this);
        row.setPadding(dp(10), dp(8), dp(10), dp(8));
        TextView a = tv(value, 18, Theme.txt(), EN());
        a.setTypeface(Typeface.DEFAULT_BOLD);
        a.setTextDirection(View.TEXT_DIRECTION_ANY_RTL);
        TextView b = tv(label, 16, Theme.txt2(), ST());
        pair(row, b, lp(-2, -2, 0), a, lp(0, -2, 1));
        return row;
    }
}
