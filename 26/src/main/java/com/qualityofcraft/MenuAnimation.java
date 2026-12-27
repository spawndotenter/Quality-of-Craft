package com.qualityofcraft;

import java.util.function.LongSupplier;

/** Times how the menu and the blur behind it come and go. */
final class MenuAnimation {
    static final String[] NAMES = {"instant", "fade", "zoom"};
    static final String[] LABELS = {"Instant", "Fade", "Zoom"};
    static final int MIN_MS = 100, MAX_MS = 3000, STEP_MS = 100;

    static LongSupplier clock = () -> System.nanoTime() / 1_000_000;

    private String in = "instant", out = "instant";
    private long opened = -1, closing = -1, blurFrom;
    private boolean preview; // closing only to show what it looks like

    /** Plays the menu's way in from the start. */
    void open() {
        in = Config.openAnimation;
        opened = clock.getAsLong();
        closing = -1;
        preview = false;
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
        if (isClosing()) return true;
        endPreview();
        out = Config.closeAnimation;
        if (out.equals("instant")) return false;
        closing = clock.getAsLong();
        return true;
    }

    /** Shows the way out, after which the menu is simply back. */
    void previewClose() {
        endPreview();
        preview = onClose();
    }

    void endPreview() {
        if (!preview) return;
        preview = false;
        closing = -1;
        in = "instant";
    }

    /** Really on its way out, so clicks and keys no longer count. */
    boolean isClosing() {
        return closing >= 0 && !preview;
    }

    /** True once the menu should be taken off the screen. */
    boolean isGone() {
        if (closing < 0 || since(closing, Config.closeMs) < 1) return false;
        if (!preview) return true;
        endPreview();
        return false;
    }

    private static float since(long start, int length) {
        return Math.max(0, Math.min(1, (clock.getAsLong() - start) / (float) length));
    }

    /** From 0 (not there) to 1 (in place), counting only the ways in and out of this kind. */
    private float shown(String kind) {
        float shown = 1;
        if (in.equals(kind)) {
            float left = 1 - since(opened, Config.openMs);
            shown = 1 - left * left * left; // slows down as it arrives
        }
        if (closing >= 0 && out.equals(kind)) {
            float gone = since(closing, Config.closeMs);
            shown *= 1 - gone * gone * gone;
        }
        return shown;
    }

    float zoom() {
        return Math.max(0.01f, shown("zoom"));
    }

    float alpha() {
        return shown("fade");
    }

    /** From 0 (sharp) to 1 (fully blurred). */
    float blur() {
        if (!Config.blur) return 0;
        if (!Config.blurFade) return 1;
        if (opened < 0) return 0;
        float shown = since(blurFrom, Config.blurMs);
        return isClosing() ? shown * (1 - since(closing, Config.closeMs)) : shown;
    }
}
