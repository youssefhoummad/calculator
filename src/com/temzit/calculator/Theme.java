package com.temzit.calculator;

/** Colours for the light and the dark look. The accent orange and the red stay the same in both. */
final class Theme {
    static final int ACCENT = 0xFFFF8719;
    static final int DANGER = 0xFFD23B2E;

    /** Set once per activity (and by the floating window) from the saved appearance. */
    static boolean dark;

    private Theme() {}

    static int bg()    { return dark ? 0xFF0B0C0E : 0xFFF8F8F8; }
    static int card()  { return dark ? 0xFF17181B : 0xFFFFFFFF; }
    static int txt()   { return dark ? 0xFFE9E7E4 : 0xFF000000; }
    static int txt2()  { return dark ? 0xFFA7A5A1 : 0xFF666666; }
    static int label() { return dark ? 0xFF8F8D89 : 0xFF9A9AB8; }
    static int icon()  { return dark ? 0xFFE6E4E1 : 0xFF222222; }
    static int line()  { return dark ? 0xFF2A2C31 : 0xFFDDDDDD; }
    static int chip()  { return dark ? 0xFF23252A : 0xFFF0F0F0; }
    static int key()     { return dark ? 0xFF23252A : 0xFFFFFFFF; }
    static int keyDown() { return dark ? 0xFF2E3137 : 0xFFE9E9E9; }
    static int hint()  { return dark ? 0xFF6F6E6B : 0xFFBDBDBD; }
    static int soft()  { return dark ? 0xFF2A2118 : 0xFFFFE6CF; }
    static int field() { return dark ? 0xFF202227 : 0xFFF3F3F3; }
}
