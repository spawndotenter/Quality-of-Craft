package com.qualityofcraft;

/** What each part of the menu is colored: first in the legacy look, then in the bright one that matches the icon. */
enum Shade {
    ACCENT(0xFFFF8AE6, 0xFFFF8AE6),      // borders and handles
    ON(0xFFFF8AE6, 0xFFFF4FCB),          // switched on or picked
    OFF(0xFFFFFFFF, 0xFFFFFFFF),
    CHOSEN(0xFFFFFFFF, 0xFFC02A97),      // border of the chosen one
    PANEL(0xFF3A1F3C, 0xFFF4C4FF),       // behind the tabs
    STREAK(0, 0xFFEDADFC),               // the icon's scribbles
    CONTENT(0xFF261328, 0xD8FCEBFF),     // behind everything else, letting the streaks through
    FIELD(0xFF261328, 0xFFFFFFFF),       // text boxes and empty check boxes
    TAB(0xFF2F1931, 0xFFF9DCFF),
    TAB_HOVER(0xFF4D2A50, 0xFFFDEFFF),
    TAB_CHOSEN(0xFF261328, 0xFFFFFFFF),
    ROW(0xFF2F1931, 0xFFF3C9FD),
    ROW_HOVER(0xFF3A1F3C, 0xFFEDB4FA),
    GROOVE(0xFF4D2A50, 0xFFE9B3F5),      // scroll track and gear buttons
    BUTTON(0xFF3A1F3C, 0xFFFFF7FF),
    BUTTON_HOVER(0xFF6A3466, 0xFFFFCBF3),
    INK(0xFFFFFFFF, 0xFF5E1A54),         // text
    INK_SOFT(0xFFFFE6F9, 0xFF7A2F6E),
    INK_MUTED(0xFFC795BF, 0xFF95508A);

    private final int legacy, bright;

    Shade(int legacy, int bright) {
        this.legacy = legacy;
        this.bright = bright;
    }

    /** In the color picked in the Theme tab. */
    int get() {
        return Theme.color(plain());
    }

    /** In the usual pink. */
    int plain() {
        return Config.legacyMenu ? legacy : bright;
    }
}
