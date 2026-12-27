package com.qualityofcraft;

import java.util.concurrent.ThreadLocalRandom;
import java.util.function.LongSupplier;

/** Times how the menu and the blur behind it come and go. */
final class MenuAnimation {
    static final String[] NAMES = {"instant", "left", "right", "up", "down", "random", "fade", "zoom"};
    static final String[] LABELS = {"Instant", "Slide in left (.75s)", "Slide in right (.75s)",
        "Slide in up (.75s)", "Slide in down (.75s)", "Slide in random (.75s)",
        "Fade in and out (.5s)", "Zoom in and out (.5s)"};
    private static final int SLIDE_MS = 750, FADE_MS = 500;

    static LongSupplier clock = () -> System.nanoTime() / 1_000_000;

    private String kind = "instant";
    private long opened = -1, closing = -1, blurFrom;

    /** Plays the menu's way in from the start. */
    void open() {
        kind = Config.menuAnimation;
        if (kind.equals("random")) kind = NAMES[1 + ThreadLocalRandom.current().nextInt(4)];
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

    /** Starts the way out. False if this animation has none, so the menu should just close. */
    boolean close() {
        if (!goesOut()) return false;
        if (closing < 0) closing = clock.getAsLong();
        return true;
    }

    private boolean goesOut() {
        return Config.menuAnimation.equals("fade") || Config.menuAnimation.equals("zoom");
    }

    boolean isClosing() {
        return closing >= 0;
    }

    boolean isGone() {
        return isClosing() && clock.getAsLong() - closing >= FADE_MS;
    }

    private static float since(long start, int length) {
        return Math.max(0, Math.min(1, (clock.getAsLong() - start) / (float) length));
    }

    /** From 0 (not there) to 1 (in place), slowing down as it arrives. */
    private float shown() {
        if (opened < 0) return 0;
        boolean slides = !kind.equals("fade") && !kind.equals("zoom");
        float left = 1 - since(opened, slides ? SLIDE_MS : FADE_MS);
        float in = 1 - left * left * left;
        if (!isClosing()) return in;
        float out = since(closing, FADE_MS);
        return in * (1 - out * out * out);
    }

    /** How far the menu still is from its place, as a part of the way off the screen. */
    float slideX() {
        return kind.equals("left") ? shown() - 1 : kind.equals("right") ? 1 - shown() : 0;
    }

    float slideY() {
        return kind.equals("up") ? shown() - 1 : kind.equals("down") ? 1 - shown() : 0;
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
        float in = since(blurFrom, FADE_MS);
        return isClosing() ? in * (1 - since(closing, FADE_MS)) : in;
    }
}
