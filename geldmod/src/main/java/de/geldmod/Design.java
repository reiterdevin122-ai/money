package de.geldmod;

/** Masse und Regeln eines Geld-Designs. Pixel sind ARGB, 0 = durchsichtig. */
public final class Design {
    public static final int MAX_VALUE = 1_000_000;
    public static final int MAX_NAME = 24;

    public static int width(boolean coin) { return coin ? 16 : 32; }
    public static int height(boolean coin) { return 16; }

    /** Muenzen sind rund, Scheine rechteckig. */
    public static boolean inside(boolean coin, int x, int y) {
        if (x < 0 || y < 0 || x >= width(coin) || y >= height(coin)) return false;
        if (!coin) return true;
        double dx = x - 7.5, dy = y - 7.5;
        return dx * dx + dy * dy <= 64;
    }
}
