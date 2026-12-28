package com.temzit.calculator;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;

final class Key extends View {
    static final int NORMAL = 0, FUNC = 1, EQUALS = 2, SCI = 3, SCI_ON = 4, ICON = 5;
    final String label;
    final int style;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private boolean down;
    private final float dn;
    final int icon;
    private boolean dim;
    private static android.graphics.Bitmap toggleBmp;

    Key(Context c, String label, int style, int icon) {
        super(c);
        this.label = label;
        this.style = style;
        this.icon = icon;
        dn = c.getResources().getDisplayMetrics().density;
        setClickable(true);
        setContentDescription(label);   // the keys are drawn, so a screen reader needs this to say them
    }

    void setDim(boolean d) { dim = d; setClickable(!d); invalidate(); }

    @Override protected void onDraw(Canvas cv) {
        int w = getWidth(), h = getHeight();
        float rad = 16 * dn;
        p.setStyle(Paint.Style.FILL);
        int bg;
        if (style == EQUALS) bg = down ? 0xFFE6760F : 0xFFFF8719;
        else bg = down ? Theme.keyDown() : Theme.key();
        p.setColor(bg);
        cv.drawRoundRect(new RectF(0, 0, w, h), rad, rad, p);
        int fg;
        switch (style) {
            case EQUALS: fg = 0xFFFFFFFF; break;
            case FUNC: case ICON: case SCI_ON: fg = 0xFFFF8719; break;
            case SCI: fg = Theme.dark ? 0xFFA7A5A1 : 0xFF6B6B6B; break;
            default: fg = Theme.dark ? 0xFFE9E7E4 : 0xFF000000;
        }
        if (dim) fg = (fg & 0x00FFFFFF) | 0x55000000;
        if (icon == Icons.SWAP) {
            if (toggleBmp == null) {
                int id = getResources().getIdentifier("ic_toggle", "drawable", getContext().getPackageName());
                toggleBmp = android.graphics.BitmapFactory.decodeResource(getResources(), id);
            }
            float bh = 26 * dn, bw = bh * toggleBmp.getWidth() / toggleBmp.getHeight();
            p.setAlpha(dim ? 0x55 : 0xFF);
            cv.drawBitmap(toggleBmp, null, new RectF(w / 2f - bw / 2, h / 2f - bh / 2, w / 2f + bw / 2, h / 2f + bh / 2), p);
            p.setAlpha(0xFF);
            return;
        }
        if (icon >= 0) {
            Icons.draw(cv, icon, w / 2f, h / 2f, 26 * dn, fg);
            return;
        }
        p.setColor(fg);
        p.setTextAlign(Paint.Align.LEFT);
        float size = (style == SCI || style == SCI_ON ? 19 : (label.length() > 1 && style != EQUALS ? 24 : 30)) * dn;
        if (style == NORMAL && label.length() == 1 && Character.isLetter(label.charAt(0))) size = 26 * dn;
        p.setTextSize(size);
        String base = label, sup = null;
        int i = label.indexOf('^');
        if (i >= 0) { base = label.substring(0, i); sup = label.substring(i + 1); }
        float bw = p.measureText(base), sw = 0;
        Paint.FontMetrics fm = p.getFontMetrics();
        float y = h / 2f - (fm.ascent + fm.descent) / 2f;
        if (sup != null) {
            float ss = size * 0.62f;
            p.setTextSize(ss);
            sw = p.measureText(sup);
            p.setTextSize(size);
        }
        float x = (w - bw - sw) / 2f;
        cv.drawText(base, x, y, p);
        if (sup != null) {
            p.setTextSize(size * 0.62f);
            cv.drawText(sup, x + bw, y - size * 0.38f, p);
        }
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        if (!isClickable()) return false;
        switch (e.getAction()) {
            case MotionEvent.ACTION_DOWN:
                down = true;
                performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                invalidate();
                return true;
            case MotionEvent.ACTION_UP:
                boolean was = down;
                down = false;
                invalidate();
                if (was && e.getX() >= 0 && e.getX() <= getWidth() && e.getY() >= 0 && e.getY() <= getHeight()) performClick();
                return true;
            case MotionEvent.ACTION_CANCEL:
                down = false;
                invalidate();
                return true;
        }
        return true;
    }
}
