package me.marni.sourcegui.render;

public final class Argb {
    private Argb() {
    }

    public static int color(int alpha, int rgb) {
        return alpha << 24 | transparent(rgb);
    }

    public static int opaque(int color) {
        return color | 0xFF000000;
    }

    public static int transparent(int color) {
        return color & 0xFFFFFF;
    }

    public static int red(int color) {
        return color >> 16 & 0xFF;
    }

    public static int green(int color) {
        return color >> 8 & 0xFF;
    }

    public static int blue(int color) {
        return color & 0xFF;
    }
}
