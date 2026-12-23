package com.temzit.calculator;

import java.math.BigDecimal;
import java.math.MathContext;

final class Engine {
    private final String s;
    private int pos;
    private final boolean deg;
    private boolean pct;

    private Engine(String s, boolean deg) { this.s = s; this.deg = deg; }

    static double eval(String expr, boolean deg) {
        StringBuilder b = new StringBuilder(expr);
        int open = 0;
        for (int i = 0; i < b.length(); i++) {
            if (b.charAt(i) == '(') open++;
            else if (b.charAt(i) == ')') open--;
        }
        while (b.length() > 0 && "+-×÷^(".indexOf(b.charAt(b.length() - 1)) >= 0) {
            if (b.charAt(b.length() - 1) == '(') open--;
            b.setLength(b.length() - 1);
        }
        while (open-- > 0) b.append(')');
        if (b.length() == 0) throw new IllegalStateException("empty");
        Engine e = new Engine(b.toString(), deg);
        double v = e.expr();
        if (e.pos != e.s.length()) throw new IllegalStateException("syntax");
        return v;
    }

    private char peek() { return pos < s.length() ? s.charAt(pos) : '\0'; }

    private double expr() {
        double v = term();
        while (true) {
            char c = peek();
            if (c == '+' || c == '-') {
                pos++;
                pct = false;
                double r = term();
                if (pct) r = v * r;
                v = c == '+' ? v + r : v - r;
            } else return v;
        }
    }

    private double term() {
        double v = unary();
        while (true) {
            char c = peek();
            if (c == '×' || c == '÷') {
                pos++;
                double r = unary();
                if (c == '×') v *= r;
                else {
                    if (r == 0) throw new ArithmeticException("div0");
                    v /= r;
                }
            } else return v;
        }
    }

    private double unary() {
        char c = peek();
        if (c == '-') { pos++; return -unary(); }
        if (c == '+') { pos++; return unary(); }
        return power();
    }

    private double power() {
        double v = postfix();
        if (peek() == '^') {
            pos++;
            double e = unary();
            double r = Math.pow(v, e);
            if (Double.isNaN(r) || Double.isInfinite(r)) throw new ArithmeticException("domain");
            return r;
        }
        return v;
    }

    private double postfix() {
        double v = primary();
        pct = false;
        while (true) {
            char c = peek();
            if (c == '!') {
                pos++;
                v = fact(v);
                pct = false;
            } else if (c == '%') {
                pos++;
                v = v / 100.0;
                pct = true;
            } else return v;
        }
    }

    private static double fact(double v) {
        if (v < 0 || v != Math.floor(v) || v > 170) throw new ArithmeticException("domain");
        double r = 1;
        for (int i = 2; i <= (int) v; i++) r *= i;
        return r;
    }

    private double primary() {
        char c = peek();
        if (c == '(') {
            pos++;
            double v = expr();
            if (peek() != ')') throw new IllegalStateException("paren");
            pos++;
            return v;
        }
        if (c == 'π') { pos++; return Math.PI; }
        if (c == '√') {
            pos++;
            double v = peek() == '(' ? primary() : primary();
            if (v < 0) throw new ArithmeticException("domain");
            return Math.sqrt(v);
        }
        if (Character.isDigit(c) || c == '.') return number();
        if (Character.isLetter(c)) {
            int st = pos;
            while (Character.isLetter(peek())) pos++;
            String w = s.substring(st, pos);
            if (peek() == '(') {
                pos++;
                double a = expr();
                if (peek() != ')') throw new IllegalStateException("paren");
                pos++;
                return func(w, a);
            }
            if (w.equals("e")) return Math.E;
            throw new IllegalStateException("name");
        }
        throw new IllegalStateException("syntax");
    }

    private double number() {
        int st = pos;
        while (Character.isDigit(peek()) || peek() == '.') pos++;
        if (peek() == 'E') {
            int save = pos;
            pos++;
            if (peek() == '-' || peek() == '+') pos++;
            if (!Character.isDigit(peek())) pos = save;
            else while (Character.isDigit(peek())) pos++;
        }
        try { return Double.parseDouble(s.substring(st, pos)); }
        catch (NumberFormatException x) { throw new IllegalStateException("syntax"); }
    }

    private double func(String w, double a) {
        double r;
        switch (w) {
            case "sin": r = Math.sin(deg ? Math.toRadians(a) : a); break;
            case "cos": r = Math.cos(deg ? Math.toRadians(a) : a); break;
            case "tan":
                if (deg && Math.abs(a % 180) == 90) throw new ArithmeticException("domain");
                r = Math.tan(deg ? Math.toRadians(a) : a); break;
            case "asin":
                if (a < -1 || a > 1) throw new ArithmeticException("domain");
                r = Math.asin(a); if (deg) r = Math.toDegrees(r); break;
            case "acos":
                if (a < -1 || a > 1) throw new ArithmeticException("domain");
                r = Math.acos(a); if (deg) r = Math.toDegrees(r); break;
            case "atan": r = Math.atan(a); if (deg) r = Math.toDegrees(r); break;
            case "lg":
                if (a <= 0) throw new ArithmeticException("domain");
                r = Math.log10(a); break;
            case "ln":
                if (a <= 0) throw new ArithmeticException("domain");
                r = Math.log(a); break;
            default: throw new IllegalStateException("name");
        }
        if (Math.abs(r) < 1e-15) r = 0;
        return r;
    }

    // ---- formatting ----
    static String fmt(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return null;
        if (v == 0) return "0";
        BigDecimal bd = new BigDecimal(v).round(new MathContext(15)).stripTrailingZeros();
        double a = Math.abs(v);
        String r;
        if (a >= 1e15 || a < 1e-9) r = bd.toString().replace("E+", "E");
        else r = bd.toPlainString();
        return r;
    }

    static String fmtShort(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return "";
        if (v == 0) return "0";
        BigDecimal bd = new BigDecimal(v).round(new MathContext(10)).stripTrailingZeros();
        double a = Math.abs(v);
        if (a >= 1e15 || a < 1e-7) return bd.toString().replace("E+", "E");
        return group(bd.toPlainString());
    }

    static String group(String num) {
        String sign = "";
        if (num.startsWith("-")) { sign = "-"; num = num.substring(1); }
        String frac = "";
        int d = num.indexOf('.');
        if (d >= 0) { frac = num.substring(d); num = num.substring(0, d); }
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < num.length(); i++) {
            if (i > 0 && (num.length() - i) % 3 == 0) b.append(',');
            b.append(num.charAt(i));
        }
        return sign + b + frac;
    }

    static String fmtExpr(String raw) {
        StringBuilder out = new StringBuilder();
        int i = 0;
        while (i < raw.length()) {
            char c = raw.charAt(i);
            if (Character.isDigit(c)) {
                int j = i;
                while (j < raw.length() && Character.isDigit(raw.charAt(j))) j++;
                String run = raw.substring(i, j);
                char prev = i > 0 ? raw.charAt(i - 1) : ' ';
                boolean plain = prev == '.' || prev == 'E' || (prev == '-' && i > 1 && raw.charAt(i - 2) == 'E');
                if (plain) out.append(run);
                else out.append(group(run));
                i = j;
            } else {
                out.append(c);
                i++;
            }
        }
        return out.toString().replace("asin(", "sin⁻¹(").replace("acos(", "cos⁻¹(").replace("atan(", "tan⁻¹(");
    }

    static String fmtInput(String raw) {
        if (raw.isEmpty()) return "0";
        if (raw.equals("-")) return "-";
        return group(raw);
    }

}
