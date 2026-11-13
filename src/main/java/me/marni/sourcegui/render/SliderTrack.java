package me.marni.sourcegui.render;

import org.rusherhack.client.api.render.IRenderer2D;

public record SliderTrack(double x, double y, double width, VguiStyle style) {
    public static final int HEIGHT = 24;
    private static final int TICKS = 10;

    public double thumbWidth() {
        return style == VguiStyle.VGUI2 ? 6 : 8;
    }

    private double thumbHeight() {
        return style == VguiStyle.VGUI2 ? 12 : 16;
    }

    private double thumbY() {
        return y + 10 - thumbHeight() / 2;
    }

    private double trackWidth() {
        return Math.max(thumbWidth() + 1, width);
    }

    private double travel() {
        return trackWidth() - thumbWidth();
    }

    public double thumbX(double fraction) {
        return Math.floor(x + Math.clamp(fraction, 0, 1) * travel());
    }

    public boolean overThumb(double mouseX, double mouseY, double fraction) {
        return Vgui.contains(mouseX, mouseY, thumbX(fraction), thumbY(), thumbWidth(), thumbHeight());
    }

    public boolean contains(double mouseX, double mouseY) {
        return Vgui.contains(mouseX, mouseY, x, y, trackWidth(), HEIGHT);
    }

    public double fractionAt(double mouseX, double grabOffset) {
        return Math.clamp((mouseX - x - grabOffset) / travel(), 0, 1);
    }

    public void render(IRenderer2D renderer, double fraction, boolean ticks) {
        style.bevel(renderer, x, y + 8, trackWidth(), 4, Vgui.SLIDER_TRACK, true);

        for (int tick = 0; ticks && tick <= TICKS; tick++) {
            double tickX = Math.floor(x + thumbWidth() / 2 + travel() * tick / TICKS);
            renderer.drawRectangle(tickX, y + 16, 1, 5, style.palette().sliderTick());
        }

        style.sliderThumb(renderer, thumbX(fraction), thumbY(), thumbWidth(), thumbHeight());
    }
}
