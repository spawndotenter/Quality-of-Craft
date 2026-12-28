package com.qualityofcraft;

import java.net.URI;
import net.minecraft.util.Util;

/** Opens a page in your browser. 26.3 moved this. */
final class Browser {
    private Browser() {}

    static void open(URI page) {
        Util.getPlatform().openUri(page);
    }
}
