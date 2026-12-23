package de.geldmod.client;

import de.geldmod.Design;

/** Startvorlagen, damit niemand vor einer leeren Flaeche sitzt. */
public final class Templates {
    public static int[] create(boolean coin) {
        int w = Design.width(coin), h = Design.height(coin);
        int[] px = new int[w * h];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                if (!Design.inside(coin, x, y)) continue;
                double d = Math.hypot(x - (w - 1) / 2.0, y - (h - 1) / 2.0);
                if (coin) px[y * w + x] = d > 6.5 ? 0xFFB8860B : d > 5.5 ? 0xFFFFE066 : 0xFFF2C12E;
                else px[y * w + x] = x == 0 || y == 0 || x == w - 1 || y == h - 1 ? 0xFF1E5B32
                        : d < 5 ? 0xFFB7E4A8 : 0xFF5FAF6A;
            }
        }
        return px;
    }
}
