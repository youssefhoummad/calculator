package com.temzit.calculator;

/** Basic-calculator state for the floating mini window. Pure Java, uses Engine for the math. */
final class MiniLogic {
    private final StringBuilder ex = new StringBuilder();
    private boolean done;
    private boolean error;
    private String lastExpr = "";

    static boolean isOp(char c) { return c == '+' || c == '-' || c == '×' || c == '÷'; }

    private String lastToken() {
        int i = ex.length();
        while (i > 0 && (Character.isDigit(ex.charAt(i - 1)) || ex.charAt(i - 1) == '.')) i--;
        return ex.substring(i);
    }

    private boolean endsWithNumber() {
        if (ex.length() == 0) return false;
        char c = ex.charAt(ex.length() - 1);
        return Character.isDigit(c) || c == '%';
    }

    void press(String k) {
        if (error) { ex.setLength(0); error = false; done = false; lastExpr = ""; }
        switch (k) {
            case "AC": ex.setLength(0); done = false; lastExpr = ""; return;
            case "⌫":
                if (done) { ex.setLength(0); done = false; lastExpr = ""; }
                else if (ex.length() > 0) ex.setLength(ex.length() - 1);
                return;
            case "=": equal(); return;
            case "+": case "×": case "÷": case "−": op(k.equals("−") ? '-' : k.charAt(0)); return;
            case "%":
                if (endsWithNumber() && ex.charAt(ex.length() - 1) != '%') { done = false; ex.append('%'); }
                return;
            case ".": dot(); return;
            default:
                if (k.length() == 1 && Character.isDigit(k.charAt(0))) digit(k.charAt(0));
        }
    }

    private void digit(char d) {
        if (done) { ex.setLength(0); done = false; lastExpr = ""; }
        String t = lastToken();
        if (t.replace(".", "").length() >= 15) return;
        if (t.equals("0")) {
            if (d == '0') return;
            ex.setLength(ex.length() - 1);
        } else if (t.isEmpty() && ex.length() > 0 && ex.charAt(ex.length() - 1) == '%') ex.append('×');
        ex.append(d);
    }

    private void dot() {
        if (done) { ex.setLength(0); done = false; lastExpr = ""; }
        String t = lastToken();
        if (t.contains(".")) return;
        if (t.isEmpty()) {
            if (ex.length() > 0 && ex.charAt(ex.length() - 1) == '%') ex.append('×');
            ex.append('0');
        }
        ex.append('.');
    }

    private void op(char o) {
        if (done) { done = false; lastExpr = ""; }
        if (ex.length() == 0) { if (o == '-') ex.append('-'); return; }
        char last = ex.charAt(ex.length() - 1);
        if (isOp(last)) {
            if (ex.length() == 1) { if (o != '-') return; return; }
            ex.setCharAt(ex.length() - 1, o);
        } else if (last == '.') {
            ex.setLength(ex.length() - 1);
            ex.append(o);
        } else ex.append(o);
    }

    private void equal() {
        if (ex.length() == 0 || ex.toString().equals("-")) return;
        String r = evalOrNull(ex.toString());
        if (r == null) { error = true; return; }
        lastExpr = ex.toString();
        ex.setLength(0);
        ex.append(r);
        done = true;
    }

    private static String evalOrNull(String e) {
        try { return Engine.fmt(Engine.eval(e, true)); }
        catch (ArithmeticException | IllegalStateException | NumberFormatException x) { return null; }
    }

    boolean isError() { return error; }
    String raw() { return ex.toString(); }

    /** Main (large) line. Arabic key "خطأ" is shown when evaluation failed; callers translate. */
    String main() {
        if (error) return "خطأ";
        if (ex.length() == 0) return "0";
        return show(ex.toString());
    }

    /** Small line: the finished expression after "=", else a live preview of the result. */
    String top() {
        if (error) return "";
        if (done) return show(lastExpr);
        String e = ex.toString();
        boolean hasOp = false;
        for (int i = 1; i < e.length(); i++) if (isOp(e.charAt(i))) hasOp = true;
        if (!hasOp && e.indexOf('%') < 0) return "";
        while (e.length() > 0 && isOp(e.charAt(e.length() - 1))) e = e.substring(0, e.length() - 1);
        String r = e.isEmpty() ? null : evalOrNull(e);
        return r == null ? "" : "= " + Engine.group(r);
    }

    private static String show(String e) { return Engine.fmtExpr(e).replace('-', '−'); }
}
