package com.temzit.calculator;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;

final class Icons {
    static final int DOTS = 0, COLLAPSE = 1, TRASH = 2, BACK = 3, BACKSPACE = 4, SWAP = 5;
    static final int LENGTH = 10, MASS = 11, AREA = 12, TIME = 13, FINANCE = 14, DATA = 15, DATE = 16,
            DISCOUNT = 17, VOLUME = 18, NUMSYS = 19, SPEED = 20, TEMP = 21, BMI = 22, MALE = 23, FEMALE = 24;
    static final int UPDOWN = 6, CHEV = 7;

    private static final Paint P = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final int HOLE = 0xFFF8F8F8;

    static void draw(Canvas c, int t, float cx, float cy, float s, int color) {
        float ox = cx - s / 2f, oy = cy - s / 2f;
        P.setColor(color);
        P.setStrokeCap(Paint.Cap.ROUND);
        P.setStrokeJoin(Paint.Join.ROUND);
        P.setStrokeWidth(s * 0.09f);
        P.setStyle(Paint.Style.STROKE);
        switch (t) {
            case DOTS:
                P.setStyle(Paint.Style.FILL);
                for (int i = 0; i < 3; i++) c.drawCircle(ox + s * .5f, oy + s * (.2f + .3f * i), s * .07f, P);
                break;
            case COLLAPSE:
                ln(c, ox, oy, s, .1f, .1f, .45f, .45f);
                ln(c, ox, oy, s, .45f, .45f, .45f, .2f);
                ln(c, ox, oy, s, .45f, .45f, .2f, .45f);
                ln(c, ox, oy, s, .9f, .9f, .55f, .55f);
                ln(c, ox, oy, s, .55f, .55f, .55f, .8f);
                ln(c, ox, oy, s, .55f, .55f, .8f, .55f);
                break;
            case TRASH:
                ln(c, ox, oy, s, .15f, .25f, .85f, .25f);
                ln(c, ox, oy, s, .4f, .25f, .4f, .12f);
                ln(c, ox, oy, s, .4f, .12f, .6f, .12f);
                ln(c, ox, oy, s, .6f, .12f, .6f, .25f);
                ln(c, ox, oy, s, .25f, .25f, .3f, .9f);
                ln(c, ox, oy, s, .3f, .9f, .7f, .9f);
                ln(c, ox, oy, s, .7f, .9f, .75f, .25f);
                break;
            case BACK:
                ln(c, ox, oy, s, .08f, .5f, .92f, .5f);
                ln(c, ox, oy, s, .92f, .5f, .62f, .2f);
                ln(c, ox, oy, s, .92f, .5f, .62f, .8f);
                break;
            case BACKSPACE: {
                Path p = new Path();
                p.moveTo(ox + s * .06f, oy + s * .5f);
                p.lineTo(ox + s * .3f, oy + s * .2f);
                p.lineTo(ox + s * .94f, oy + s * .2f);
                p.lineTo(ox + s * .94f, oy + s * .8f);
                p.lineTo(ox + s * .3f, oy + s * .8f);
                p.close();
                c.drawPath(p, P);
                ln(c, ox, oy, s, .5f, .38f, .74f, .62f);
                ln(c, ox, oy, s, .74f, .38f, .5f, .62f);
                break;
            }
            case SWAP:
                c.drawRoundRect(new RectF(ox + s * .1f, oy + s * .42f, ox + s * .5f, oy + s * .82f), s * .1f, s * .1f, P);
                c.drawRoundRect(new RectF(ox + s * .5f, oy + s * .18f, ox + s * .9f, oy + s * .58f), s * .1f, s * .1f, P);
                ln(c, ox, oy, s, .1f, .28f, .22f, .16f);
                ln(c, ox, oy, s, .1f, .28f, .1f, .12f);
                ln(c, ox, oy, s, .9f, .72f, .78f, .84f);
                ln(c, ox, oy, s, .9f, .72f, .9f, .88f);
                break;
            case UPDOWN:
                ln(c, ox, oy, s, .25f, .38f, .5f, .13f);
                ln(c, ox, oy, s, .75f, .38f, .5f, .13f);
                ln(c, ox, oy, s, .25f, .62f, .5f, .87f);
                ln(c, ox, oy, s, .75f, .62f, .5f, .87f);
                break;
            case CHEV:
                ln(c, ox, oy, s, .65f, .15f, .3f, .5f);
                ln(c, ox, oy, s, .3f, .5f, .65f, .85f);
                break;
            default:
                P.setStyle(Paint.Style.FILL);
                filled(c, t, ox, oy, s, color);
        }
    }

    private static void ln(Canvas c, float ox, float oy, float s, float x1, float y1, float x2, float y2) {
        c.drawLine(ox + s * x1, oy + s * y1, ox + s * x2, oy + s * y2, P);
    }

    private static RectF r(float ox, float oy, float s, float a, float b, float cc, float d) {
        return new RectF(ox + s * a, oy + s * b, ox + s * cc, oy + s * d);
    }

    private static void hole(Canvas c, Runnable r) {
        int col = P.getColor();
        P.setColor(HOLE);
        r.run();
        P.setColor(col);
    }

    private static void filled(Canvas c, int t, float ox, float oy, float s, int color) {
        P.setStrokeWidth(s * 0.07f);
        switch (t) {
            case LENGTH:
                c.drawRoundRect(r(ox, oy, s, .08f, .3f, .92f, .7f), s * .08f, s * .08f, P);
                hole(c, () -> {
                    for (int i = 0; i < 4; i++) c.drawCircle(ox + s * (.24f + .17f * i), oy + s * .5f, s * .035f, P);
                });
                break;
            case MASS: {
                Path p = new Path();
                p.moveTo(ox + s * .12f, oy + s * .9f);
                p.lineTo(ox + s * .88f, oy + s * .9f);
                p.lineTo(ox + s * .74f, oy + s * .36f);
                p.lineTo(ox + s * .26f, oy + s * .36f);
                p.close();
                c.drawPath(p, P);
                c.drawCircle(ox + s * .5f, oy + s * .24f, s * .13f, P);
                break;
            }
            case AREA:
                c.drawRoundRect(r(ox, oy, s, .12f, .12f, .88f, .88f), s * .1f, s * .1f, P);
                hole(c, () -> {
                    P.setStyle(Paint.Style.STROKE);
                    ln(c, ox, oy, s, .3f, .7f, .7f, .3f);
                    ln(c, ox, oy, s, .22f, .5f, .5f, .22f);
                    ln(c, ox, oy, s, .5f, .78f, .78f, .5f);
                    P.setStyle(Paint.Style.FILL);
                });
                break;
            case TIME:
                c.drawCircle(ox + s * .5f, oy + s * .5f, s * .4f, P);
                hole(c, () -> {
                    P.setStyle(Paint.Style.STROKE);
                    ln(c, ox, oy, s, .5f, .5f, .5f, .25f);
                    ln(c, ox, oy, s, .5f, .5f, .68f, .58f);
                    P.setStyle(Paint.Style.FILL);
                });
                break;
            case FINANCE:
                c.drawCircle(ox + s * .5f, oy + s * .3f, s * .24f, P);
                c.drawRoundRect(r(ox, oy, s, .08f, .62f, .92f, .9f), s * .1f, s * .1f, P);
                hole(c, () -> {
                    P.setTextSize(s * .3f);
                    P.setTextAlign(Paint.Align.CENTER);
                    c.drawText("$", ox + s * .5f, oy + s * .4f, P);
                });
                break;
            case DATA:
                c.drawRoundRect(r(ox, oy, s, .08f, .3f, .92f, .78f), s * .12f, s * .12f, P);
                hole(c, () -> {
                    P.setStyle(Paint.Style.STROKE);
                    ln(c, ox, oy, s, .2f, .64f, .55f, .64f);
                    P.setStyle(Paint.Style.FILL);
                    c.drawCircle(ox + s * .78f, oy + s * .64f, s * .04f, P);
                });
                break;
            case DATE:
                c.drawRoundRect(r(ox, oy, s, .12f, .2f, .88f, .9f), s * .1f, s * .1f, P);
                c.drawRoundRect(r(ox, oy, s, .27f, .08f, .35f, .3f), s * .04f, s * .04f, P);
                c.drawRoundRect(r(ox, oy, s, .65f, .08f, .73f, .3f), s * .04f, s * .04f, P);
                hole(c, () -> c.drawRect(r(ox, oy, s, .12f, .42f, .88f, .46f), P));
                break;
            case DISCOUNT: {
                Path p = new Path();
                p.moveTo(ox + s * .1f, oy + s * .14f);
                p.lineTo(ox + s * .52f, oy + s * .14f);
                p.lineTo(ox + s * .92f, oy + s * .54f);
                p.lineTo(ox + s * .54f, oy + s * .92f);
                p.lineTo(ox + s * .1f, oy + s * .48f);
                p.close();
                c.drawPath(p, P);
                hole(c, () -> c.drawCircle(ox + s * .28f, oy + s * .32f, s * .07f, P));
                break;
            }
            case VOLUME: {
                Path p = new Path();
                p.moveTo(ox + s * .5f, oy + s * .06f);
                p.lineTo(ox + s * .9f, oy + s * .28f);
                p.lineTo(ox + s * .9f, oy + s * .72f);
                p.lineTo(ox + s * .5f, oy + s * .94f);
                p.lineTo(ox + s * .1f, oy + s * .72f);
                p.lineTo(ox + s * .1f, oy + s * .28f);
                p.close();
                c.drawPath(p, P);
                hole(c, () -> {
                    P.setStyle(Paint.Style.STROKE);
                    ln(c, ox, oy, s, .1f, .28f, .5f, .5f);
                    ln(c, ox, oy, s, .9f, .28f, .5f, .5f);
                    ln(c, ox, oy, s, .5f, .5f, .5f, .94f);
                    P.setStyle(Paint.Style.FILL);
                });
                break;
            }
            case NUMSYS:
                P.setTextSize(s * .5f);
                P.setFakeBoldText(true);
                P.setTextAlign(Paint.Align.CENTER);
                c.drawText("01", ox + s * .5f, oy + s * .64f, P);
                P.setFakeBoldText(false);
                break;
            case SPEED:
                c.drawArc(r(ox, oy, s, .08f, .2f, .92f, 1.04f), 180, 180, true, P);
                c.drawRect(r(ox, oy, s, .08f, .6f, .92f, .66f), P);
                hole(c, () -> {
                    P.setStyle(Paint.Style.STROKE);
                    ln(c, ox, oy, s, .5f, .62f, .66f, .4f);
                    P.setStyle(Paint.Style.FILL);
                });
                break;
            case TEMP:
                c.drawRoundRect(r(ox, oy, s, .38f, .06f, .62f, .68f), s * .12f, s * .12f, P);
                c.drawCircle(ox + s * .5f, oy + s * .76f, s * .18f, P);
                P.setStyle(Paint.Style.STROKE);
                ln(c, ox, oy, s, .76f, .16f, .76f, .22f);
                ln(c, ox, oy, s, .76f, .32f, .76f, .38f);
                P.setStyle(Paint.Style.FILL);
                break;
            case MALE:
                c.drawCircle(ox + s * .5f, oy + s * .14f, s * .11f, P);
                c.drawRoundRect(r(ox, oy, s, .3f, .3f, .7f, .96f), s * .16f, s * .16f, P);
                break;
            case FEMALE: {
                c.drawCircle(ox + s * .5f, oy + s * .14f, s * .11f, P);
                Path p = new Path();
                p.moveTo(ox + s * .4f, oy + s * .3f);
                p.lineTo(ox + s * .6f, oy + s * .3f);
                p.lineTo(ox + s * .86f, oy + s * .72f);
                p.lineTo(ox + s * .14f, oy + s * .72f);
                p.close();
                c.drawPath(p, P);
                c.drawRect(r(ox, oy, s, .42f, .7f, .58f, .96f), P);
                break;
            }
            case BMI:
                c.drawRoundRect(r(ox, oy, s, .1f, .12f, .9f, .88f), s * .14f, s * .14f, P);
                hole(c, () -> {
                    c.drawArc(r(ox, oy, s, .28f, .24f, .72f, .68f), 180, 180, true, P);
                    c.drawRect(r(ox, oy, s, .3f, .72f, .7f, .76f), P);
                });
                break;
        }
    }
}
