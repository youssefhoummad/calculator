package com.temzit.calculator;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.IBinder;
import android.provider.Settings;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.Locale;

/** Small draggable calculator shown over other apps. Needs the "display over other apps" permission. */
public final class FloatingCalcService extends Service {
    static final String ACTION_STOP = "com.temzit.calculator.STOP_FLOAT";
    static final String WINDOW_TITLE = "CalculatorFloat";
    private static final String CHANNEL = "float";

    private WindowManager wm;
    private View window;
    private WindowManager.LayoutParams lp;
    private final MiniLogic logic = new MiniLogic();
    private TextView tvTop, tvMain;
    private boolean rtl;
    private float dn;

    static boolean canDraw(Context c) {
        return Build.VERSION.SDK_INT < 23 || Settings.canDrawOverlays(c);
    }

    @Override public IBinder onBind(Intent i) { return null; }

    private String tr(String ar) { return Strings.tr(ar, rtl); }
    private int dp(float v) { return Math.round(v * dn); }

    @Override public int onStartCommand(Intent in, int flags, int startId) {
        if (in != null && ACTION_STOP.equals(in.getAction())) { stopSelf(); return START_NOT_STICKY; }
        rtl = MainActivity.resolveArabic(getSharedPreferences("calc", MODE_PRIVATE).getString("lang", "system"),
                getResources().getConfiguration().getLocales().get(0).getLanguage());
        dn = getResources().getDisplayMetrics().density;
        startForegroundCompat();
        if (!canDraw(this)) { stopSelf(); return START_NOT_STICKY; }
        if (window == null) show();
        return START_NOT_STICKY;
    }

    private void startForegroundCompat() {
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        nm.createNotificationChannel(new NotificationChannel(CHANNEL, tr("الحاسبة العائمة"), NotificationManager.IMPORTANCE_MIN));
        Intent stop = new Intent(this, FloatingCalcService.class).setAction(ACTION_STOP);
        PendingIntent pi = PendingIntent.getService(this, 1, stop, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        Notification n = new Notification.Builder(this, CHANNEL)
                .setSmallIcon(android.R.drawable.ic_menu_agenda)
                .setContentTitle(tr("الحاسبة العائمة"))
                .setContentText(tr("اضغط لإغلاق الحاسبة العائمة"))
                .setContentIntent(pi)
                .setOngoing(true).build();
        if (Build.VERSION.SDK_INT >= 34) startForeground(7, n, android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        else startForeground(7, n);
    }

    private GradientDrawable rr(int color, float rad) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(rad * dn);
        return g;
    }

    private void show() {
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackground(rr(0xFFF8F8F8, 22));
        box.setElevation(dp(8));
        box.setPadding(dp(10), dp(6), dp(10), dp(10));
        box.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);

        // title bar: drag handle in the middle, close at the end, open-app at the start
        FrameLayout bar = new FrameLayout(this);
        TextView open = barBtn("⤢", tr("فتح التطبيق"), rtl ? Gravity.RIGHT : Gravity.LEFT);
        open.setOnClickListener(v -> {
            Intent i = new Intent(this, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(i);
        });
        TextView close = barBtn("✕", tr("إغلاق"), rtl ? Gravity.LEFT : Gravity.RIGHT);
        close.setOnClickListener(v -> stopSelf());
        View grip = new View(this);
        grip.setBackground(rr(0xFFCFCFCF, 3));
        bar.addView(grip, new FrameLayout.LayoutParams(dp(36), dp(5), Gravity.CENTER));
        bar.addView(open);
        bar.addView(close);
        box.addView(bar, new LinearLayout.LayoutParams(-1, dp(36)));

        tvTop = new TextView(this);
        tvTop.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        tvTop.setTextColor(0xFF8A8A8A);
        tvTop.setGravity(Gravity.RIGHT);
        tvTop.setSingleLine(true);
        tvTop.setEllipsize(android.text.TextUtils.TruncateAt.START);
        tvMain = new TextView(this);
        tvMain.setTextSize(TypedValue.COMPLEX_UNIT_SP, 30);
        tvMain.setTextColor(Color.BLACK);
        tvMain.setGravity(Gravity.RIGHT);
        tvMain.setSingleLine(true);
        tvMain.setEllipsize(android.text.TextUtils.TruncateAt.START);
        tvMain.setContentDescription("display");
        box.addView(tvTop, new LinearLayout.LayoutParams(-1, dp(20)));
        box.addView(tvMain, new LinearLayout.LayoutParams(-1, dp(44)));

        String minus = "−";
        String[][] keys = {{"AC", "⌫", "%", "÷"}, {"7", "8", "9", "×"}, {"4", "5", "6", minus}, {"1", "2", "3", "+"}, {"0", ".", "="}};
        for (String[] r : keys) {
            LinearLayout row = new LinearLayout(this);
            for (String k : r) {
                TextView b = new TextView(this);
                boolean eq = k.equals("=");
                boolean accent = "AC⌫%÷×−+".contains(k) && !k.equals("=");
                b.setText(k);
                b.setContentDescription("key " + k);
                b.setGravity(Gravity.CENTER);
                b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
                b.setTypeface(Typeface.DEFAULT);
                b.setTextColor(eq ? Color.WHITE : accent ? 0xFFFF8719 : Color.BLACK);
                b.setBackground(rr(eq ? 0xFFFF8719 : Color.WHITE, 12));
                b.setOnClickListener(v -> { logic.press(k); refresh(); });
                LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, dp(46), k.equals("0") && r.length == 3 ? 1 : 1);
                if (r.length == 3 && k.equals("0")) p.weight = 2;
                p.setMargins(dp(3), dp(3), dp(3), dp(3));
                row.addView(b, p);
            }
            box.addView(row, new LinearLayout.LayoutParams(-1, -2));
        }
        window = box;
        refresh();

        int type = Build.VERSION.SDK_INT >= 26 ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY : WindowManager.LayoutParams.TYPE_PHONE;
        lp = new WindowManager.LayoutParams(dp(250), WindowManager.LayoutParams.WRAP_CONTENT, type,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.LEFT;
        lp.x = dp(24);
        lp.y = dp(120);
        lp.setTitle(WINDOW_TITLE);
        bar.setOnTouchListener(new View.OnTouchListener() {
            float dx, dy;
            @Override public boolean onTouch(View v, MotionEvent e) {
                switch (e.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN: dx = lp.x - e.getRawX(); dy = lp.y - e.getRawY(); return true;
                    case MotionEvent.ACTION_MOVE:
                        lp.x = Math.max(0, Math.round(dx + e.getRawX()));
                        lp.y = Math.max(0, Math.round(dy + e.getRawY()));
                        try { wm.updateViewLayout(window, lp); } catch (RuntimeException ignored) { }
                        return true;
                    default: return false;
                }
            }
        });
        try { wm.addView(window, lp); }
        catch (RuntimeException x) { window = null; stopSelf(); }
    }

    private TextView barBtn(String glyph, String desc, int gravity) {
        TextView t = new TextView(this);
        t.setText(glyph);
        t.setContentDescription(desc);
        t.setGravity(Gravity.CENTER);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        t.setTextColor(0xFF666666);
        t.setLayoutParams(new FrameLayout.LayoutParams(dp(40), dp(36), gravity | Gravity.CENTER_VERTICAL));
        return t;
    }

    private void refresh() {
        tvMain.setText(logic.isError() ? tr(logic.main()) : logic.main());
        tvTop.setText(logic.top());
    }

    @Override public void onDestroy() {
        if (window != null && wm != null) {
            try { wm.removeView(window); } catch (RuntimeException ignored) { }
            window = null;
        }
        super.onDestroy();
    }
}
