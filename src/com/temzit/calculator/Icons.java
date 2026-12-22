package com.temzit.calculator;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;

final class Icons {
    static final int DOTS = 0, TRASH = 2, BACK = 3, BACKSPACE = 4, SWAP = 5;
    static final int LENGTH = 10, MASS = 11, AREA = 12, TIME = 13, FINANCE = 14, DATA = 15, DATE = 16,
            DISCOUNT = 17, VOLUME = 18, NUMSYS = 19, SPEED = 20, TEMP = 21, BMI = 22, MALE = 23, FEMALE = 24;
    static final int UPDOWN = 6, CHEV = 7, FLOAT = 8;
    static final int COPY = 25, NOTE = 26, CLOSE = 27, PLUS = 28, USE = 29;
    static final int PEOPLE = 30, RECEIPT = 31, BARS = 32, SHIELD = 33;
    static final int HISTORY = 34, GLOBE = 35, GEAR = 36, ARCHIVE = 37, RESTORE = 38;

    private static final Paint P = new Paint(Paint.ANTI_ALIAS_FLAG);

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
            case FLOAT: // window with a smaller window floating on top
                c.drawRoundRect(r(ox, oy, s, .1f, .12f, .72f, .66f), s * .1f, s * .1f, P);
                c.drawRoundRect(r(ox, oy, s, .4f, .44f, .9f, .88f), s * .1f, s * .1f, P);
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
            case COPY: {
                Path p = new Path();
                p.moveTo(ox + s * .62f, oy + s * .1f);
                p.lineTo(ox + s * .24f, oy + s * .1f);
                p.quadTo(ox + s * .1f, oy + s * .1f, ox + s * .1f, oy + s * .24f);
                p.lineTo(ox + s * .1f, oy + s * .62f);
                c.drawPath(p, P);
                c.drawRoundRect(r(ox, oy, s, .38f, .38f, .9f, .9f), s * .1f, s * .1f, P);
                break;
            }
            case NOTE: {
                Path p = new Path();
                p.moveTo(ox + s * .12f, oy + s * .88f);
                p.lineTo(ox + s * .22f, oy + s * .6f);
                p.lineTo(ox + s * .66f, oy + s * .14f);
                p.lineTo(ox + s * .86f, oy + s * .34f);
                p.lineTo(ox + s * .4f, oy + s * .8f);
                p.close();
                c.drawPath(p, P);
                ln(c, ox, oy, s, .22f, .6f, .4f, .8f);
                break;
            }
            case CLOSE:
                ln(c, ox, oy, s, .22f, .22f, .78f, .78f);
                ln(c, ox, oy, s, .78f, .22f, .22f, .78f);
                break;
            case USE: { // arrow into a tray: put the result back into the calculator
                ln(c, ox, oy, s, .5f, .1f, .5f, .56f);
                ln(c, ox, oy, s, .3f, .38f, .5f, .58f);
                ln(c, ox, oy, s, .7f, .38f, .5f, .58f);
                Path p = new Path();
                p.moveTo(ox + s * .14f, oy + s * .64f);
                p.lineTo(ox + s * .14f, oy + s * .88f);
                p.lineTo(ox + s * .86f, oy + s * .88f);
                p.lineTo(ox + s * .86f, oy + s * .64f);
                c.drawPath(p, P);
                break;
            }
            case HISTORY: // clock: the history
                c.drawCircle(ox + s * .5f, oy + s * .5f, s * .38f, P);
                ln(c, ox, oy, s, .5f, .5f, .5f, .26f);
                ln(c, ox, oy, s, .5f, .5f, .68f, .6f);
                break;
            case GLOBE: // the language
                c.drawCircle(ox + s * .5f, oy + s * .5f, s * .38f, P);
                ln(c, ox, oy, s, .12f, .5f, .88f, .5f);
                c.drawOval(r(ox, oy, s, .3f, .12f, .7f, .88f), P);
                break;
            case GEAR: { // settings
                c.drawCircle(ox + s * .5f, oy + s * .5f, s * .18f, P);
                for (int i = 0; i < 8; i++) {
                    double a = Math.PI * i / 4.0;
                    float c1 = (float) Math.cos(a), s1 = (float) Math.sin(a);
                    ln(c, ox, oy, s, .5f + .3f * c1, .5f + .3f * s1, .5f + .43f * c1, .5f + .43f * s1);
                }
                break;
            }
            case ARCHIVE: // a box with its lid: archive
                c.drawRoundRect(r(ox, oy, s, .16f, .1f, .84f, .26f), s * .05f, s * .05f, P);
                c.drawRoundRect(r(ox, oy, s, .16f, .26f, .84f, .88f), s * .08f, s * .08f, P);
                ln(c, ox, oy, s, .38f, .42f, .62f, .42f);
                break;
            case RESTORE: // an arrow turning back: restore
                c.drawArc(r(ox, oy, s, .16f, .16f, .84f, .84f), 300, 300, false, P);
                ln(c, ox, oy, s, .5f, .06f, .5f, .32f);
                ln(c, ox, oy, s, .5f, .06f, .28f, .22f);
                break;
            case SHIELD: { // privacy
                Path p = new Path();
                p.moveTo(ox + s * .5f, oy + s * .1f);
                p.lineTo(ox + s * .84f, oy + s * .24f);
                p.lineTo(ox + s * .84f, oy + s * .5f);
                p.quadTo(ox + s * .84f, oy + s * .78f, ox + s * .5f, oy + s * .9f);
                p.quadTo(ox + s * .16f, oy + s * .78f, ox + s * .16f, oy + s * .5f);
                p.lineTo(ox + s * .16f, oy + s * .24f);
                p.close();
                c.drawPath(p, P);
                break;
            }
            case PEOPLE: // two people: participants
                c.drawCircle(ox + s * .36f, oy + s * .3f, s * .13f, P);
                c.drawArc(r(ox, oy, s, .14f, .44f, .58f, .86f), 180, 180, false, P);
                c.drawCircle(ox + s * .68f, oy + s * .34f, s * .11f, P);
                c.drawArc(r(ox, oy, s, .5f, .5f, .88f, .88f), 180, 180, false, P);
                break;
            case RECEIPT: { // a receipt with a torn edge: expenses
                c.drawRoundRect(r(ox, oy, s, .18f, .1f, .82f, .72f), s * .08f, s * .08f, P);
                ln(c, ox, oy, s, .32f, .3f, .68f, .3f);
                ln(c, ox, oy, s, .32f, .44f, .68f, .44f);
                ln(c, ox, oy, s, .32f, .58f, .56f, .58f);
                Path p = new Path();
                p.moveTo(ox + s * .18f, oy + s * .72f);
                p.lineTo(ox + s * .32f, oy + s * .86f);
                p.lineTo(ox + s * .45f, oy + s * .72f);
                p.lineTo(ox + s * .58f, oy + s * .86f);
                p.lineTo(ox + s * .7f, oy + s * .72f);
                p.lineTo(ox + s * .82f, oy + s * .86f);
                c.drawPath(p, P);
                break;
            }
            case BARS: // a small bar chart: the summary
                ln(c, ox, oy, s, .14f, .88f, .86f, .88f);
                ln(c, ox, oy, s, .3f, .88f, .3f, .54f);
                ln(c, ox, oy, s, .5f, .88f, .5f, .28f);
                ln(c, ox, oy, s, .7f, .88f, .7f, .66f);
                break;
            case PLUS:
                ln(c, ox, oy, s, .5f, .2f, .5f, .8f);
                ln(c, ox, oy, s, .2f, .5f, .8f, .5f);
                break;
            default:
                outline(c, t, ox, oy, s);
        }
    }

    private static void ln(Canvas c, float ox, float oy, float s, float x1, float y1, float x2, float y2) {
        c.drawLine(ox + s * x1, oy + s * y1, ox + s * x2, oy + s * y2, P);
    }

    private static RectF r(float ox, float oy, float s, float a, float b, float cc, float d) {
        return new RectF(ox + s * a, oy + s * b, ox + s * cc, oy + s * d);
    }

    /** One consistent set: 24-unit grid, rounded outline strokes, no fills. */
    private static void outline(Canvas c, int t, float ox, float oy, float s) {
        P.setStyle(Paint.Style.STROKE);
        P.setStrokeWidth(s * 0.08f);
        switch (t) {
            case LENGTH: { // ruler with ticks
                c.drawRoundRect(r(ox, oy, s, .08f, .3f, .92f, .7f), s * .1f, s * .1f, P);
                for (int i = 0; i < 4; i++) {
                    float x = .27f + .15f * i;
                    ln(c, ox, oy, s, x, .3f, x, i % 2 == 0 ? .5f : .43f);
                }
                break;
            }
            case MASS: { // weight
                Path p = new Path();
                p.moveTo(ox + s * .3f, oy + s * .36f);
                p.lineTo(ox + s * .16f, oy + s * .86f);
                p.lineTo(ox + s * .84f, oy + s * .86f);
                p.lineTo(ox + s * .7f, oy + s * .36f);
                p.close();
                c.drawPath(p, P);
                c.drawCircle(ox + s * .5f, oy + s * .22f, s * .1f, P);
                break;
            }
            case AREA: // square with corner marks
                c.drawRoundRect(r(ox, oy, s, .16f, .16f, .84f, .84f), s * .08f, s * .08f, P);
                ln(c, ox, oy, s, .16f, .5f, .5f, .16f);
                ln(c, ox, oy, s, .5f, .84f, .84f, .5f);
                break;
            case TIME: // clock
                c.drawCircle(ox + s * .5f, oy + s * .5f, s * .38f, P);
                ln(c, ox, oy, s, .5f, .3f, .5f, .5f);
                ln(c, ox, oy, s, .5f, .5f, .64f, .58f);
                break;
            case FINANCE: // coin
                c.drawCircle(ox + s * .5f, oy + s * .5f, s * .38f, P);
                P.setStyle(Paint.Style.FILL);
                P.setTextSize(s * .44f);
                P.setTextAlign(Paint.Align.CENTER);
                c.drawText("$", ox + s * .5f, oy + s * .65f, P);
                P.setStyle(Paint.Style.STROKE);
                break;
            case DATA: { // database cylinder
                c.drawOval(r(ox, oy, s, .2f, .1f, .8f, .34f), P);
                ln(c, ox, oy, s, .2f, .22f, .2f, .78f);
                ln(c, ox, oy, s, .8f, .22f, .8f, .78f);
                c.drawArc(r(ox, oy, s, .2f, .66f, .8f, .9f), 0, 180, false, P);
                c.drawArc(r(ox, oy, s, .2f, .38f, .8f, .62f), 0, 180, false, P);
                break;
            }
            case DATE: // calendar
                c.drawRoundRect(r(ox, oy, s, .14f, .2f, .86f, .88f), s * .1f, s * .1f, P);
                ln(c, ox, oy, s, .14f, .42f, .86f, .42f);
                ln(c, ox, oy, s, .32f, .1f, .32f, .28f);
                ln(c, ox, oy, s, .68f, .1f, .68f, .28f);
                break;
            case DISCOUNT: { // percent in circle
                c.drawCircle(ox + s * .5f, oy + s * .5f, s * .38f, P);
                ln(c, ox, oy, s, .66f, .34f, .34f, .66f);
                P.setStyle(Paint.Style.FILL);
                c.drawCircle(ox + s * .36f, oy + s * .36f, s * .045f, P);
                c.drawCircle(ox + s * .64f, oy + s * .64f, s * .045f, P);
                P.setStyle(Paint.Style.STROKE);
                break;
            }
            case VOLUME: { // cube
                Path p = new Path();
                p.moveTo(ox + s * .5f, oy + s * .1f);
                p.lineTo(ox + s * .86f, oy + s * .3f);
                p.lineTo(ox + s * .86f, oy + s * .7f);
                p.lineTo(ox + s * .5f, oy + s * .9f);
                p.lineTo(ox + s * .14f, oy + s * .7f);
                p.lineTo(ox + s * .14f, oy + s * .3f);
                p.close();
                c.drawPath(p, P);
                ln(c, ox, oy, s, .14f, .3f, .5f, .5f);
                ln(c, ox, oy, s, .86f, .3f, .5f, .5f);
                ln(c, ox, oy, s, .5f, .5f, .5f, .9f);
                break;
            }
            case NUMSYS: // binary digits
                P.setStyle(Paint.Style.FILL);
                P.setTextSize(s * .42f);
                P.setFakeBoldText(true);
                P.setTextAlign(Paint.Align.CENTER);
                c.drawText("01", ox + s * .5f, oy + s * .42f, P);
                c.drawText("10", ox + s * .5f, oy + s * .84f, P);
                P.setFakeBoldText(false);
                P.setStyle(Paint.Style.STROKE);
                break;
            case SPEED: // gauge
                c.drawArc(r(ox, oy, s, .1f, .14f, .9f, .94f), 150, 240, false, P);
                ln(c, ox, oy, s, .5f, .54f, .68f, .34f);
                break;
            case TEMP: { // thermometer
                c.drawArc(r(ox, oy, s, .36f, .08f, .64f, .36f), 180, 180, false, P);
                ln(c, ox, oy, s, .36f, .22f, .36f, .6f);
                ln(c, ox, oy, s, .64f, .22f, .64f, .6f);
                c.drawArc(r(ox, oy, s, .26f, .52f, .74f, .96f), -50, 280, false, P);
                ln(c, ox, oy, s, .5f, .4f, .5f, .74f);
                break;
            }
            case MALE: // person
                c.drawCircle(ox + s * .5f, oy + s * .22f, s * .12f, P);
                c.drawRoundRect(r(ox, oy, s, .3f, .42f, .7f, .94f), s * .16f, s * .16f, P);
                break;
            case FEMALE: { // person in dress
                c.drawCircle(ox + s * .5f, oy + s * .22f, s * .12f, P);
                Path p = new Path();
                p.moveTo(ox + s * .42f, oy + s * .42f);
                p.lineTo(ox + s * .58f, oy + s * .42f);
                p.lineTo(ox + s * .78f, oy + s * .8f);
                p.lineTo(ox + s * .22f, oy + s * .8f);
                p.close();
                c.drawPath(p, P);
                ln(c, ox, oy, s, .42f, .8f, .42f, .94f);
                ln(c, ox, oy, s, .58f, .8f, .58f, .94f);
                break;
            }
            case BMI: // scale
                c.drawRoundRect(r(ox, oy, s, .12f, .12f, .88f, .88f), s * .14f, s * .14f, P);
                c.drawArc(r(ox, oy, s, .3f, .28f, .7f, .68f), 180, 180, false, P);
                ln(c, ox, oy, s, .5f, .48f, .58f, .38f);
                break;
        }
    }
}
