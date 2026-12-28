package com.qualityofcraft;

import com.mojang.blaze3d.Blaze3D;
import java.net.URI;

/** Opens a page in your browser. 26.3 moved this. */
final class Browser {
    private Browser() {}

    static void open(URI page) {
        Blaze3D.openUri(page);
    }
}
