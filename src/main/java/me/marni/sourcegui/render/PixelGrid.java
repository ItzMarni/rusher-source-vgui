package me.marni.sourcegui.render;

/** Converts GUI units to screen pixels, including Minecraft and theme scaling. */
public record PixelGrid(double scale) {
    public PixelGrid {
        if (!Double.isFinite(scale) || scale <= 0) {
            throw new IllegalArgumentException("Invalid pixel scale");
        }
    }

    public double snap(double coordinate) {
        return Math.round(coordinate * scale) / scale;
    }

    public int strokePixels() {
        return Math.max(1, (int) Math.round(scale));
    }

    public int extentPixels(double units) {
        int pixels = Math.max(strokePixels(), (int) Math.round(units * scale));

        if ((pixels & 1) != (strokePixels() & 1)) {
            pixels++;
        }

        return pixels;
    }

    public double units(int pixels) {
        return pixels / scale;
    }
}
