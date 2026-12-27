package com.qualityofcraft;

import java.util.function.LongSupplier;

/** Times how the menu and the blur behind it come and go. */
final class MenuAnimation {
    static final String[] NAMES = {"instant", "fade", "zoom"};
    static final String[] LABELS = {"Instant", "Fade in and out (.5s)", "Zoom in and out (.5s)"};
    private static final int LENGTH = 500; // ms

    static LongSupplier clock = () -> System.nanoTime() / 1_000_000;

    private String kind = "instant";
    private long opened = -1, closing = -1, blurFrom;

    /** Plays the menu's way in from the start. */
    void open() {
        kind = Config.menuAnimation;
        opened = clock.getAsLong();
    }

    /** Starts on the first frame, so a slow one can't skip the animation. */
    void start() {
        if (opened >= 0) return;
        open();
        openBlur();
    }

    void openBlur() {
        blurFrom = clock.getAsLong();
    }

    /** Starts the way out. False if it's instant, so the menu should just close. */
    boolean close() {
        if (kind.equals("instant")) return false;
        if (closing < 0) closing = clock.getAsLong();
        return true;
    }

    boolean isClosing() {
        return closing >= 0;
    }

    boolean isGone() {
        return isClosing() && clock.getAsLong() - closing >= LENGTH;
    }

    private static float since(long start) {
        return Math.max(0, Math.min(1, (clock.getAsLong() - start) / (float) LENGTH));
    }

    /** From 0 (not there) to 1 (in place), slowing down as it arrives. */
    private float shown() {
        if (opened < 0) return 0;
        float left = 1 - since(opened);
        float in = 1 - left * left * left;
        if (!isClosing()) return in;
        float out = since(closing);
        return in * (1 - out * out * out);
    }

    float zoom() {
        return kind.equals("zoom") ? Math.max(0.01f, shown()) : 1;
    }

    float alpha() {
        return kind.equals("fade") ? shown() : 1;
    }

    /** From 0 (sharp) to 1 (fully blurred). */
    float blur() {
        if (!Config.blur) return 0;
        if (!Config.blurFade) return 1;
        if (opened < 0) return 0;
        float in = since(blurFrom);
        return isClosing() ? in * (1 - since(closing)) : in;
    }
}
