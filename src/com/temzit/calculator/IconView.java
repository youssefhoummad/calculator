package com.temzit.calculator;

import android.content.Context;
import android.graphics.Canvas;
import android.view.View;

final class IconView extends View {
    private final int type, color;
    private final float size;

    IconView(Context c, int type, int color, float sizeDp) {
        super(c);
        this.type = type;
        this.color = color;
        this.size = sizeDp * c.getResources().getDisplayMetrics().density;
        setClickable(true);
    }

    @Override protected void onDraw(Canvas c) {
        Icons.draw(c, type, getWidth() / 2f, getHeight() / 2f, size, color);
    }
}
