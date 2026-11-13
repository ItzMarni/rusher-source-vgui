package me.marni.sourcegui.render;

import org.rusherhack.client.api.render.IRenderer2D;

import java.awt.Color;

public record ScrollTrack(double x, double y, double width, double height, VguiStyle style, PixelGrid grid) {
    private static final int SOURCE_TRACK = new Color(155, 155, 155).getRGB();
    private static final int SOURCE_BUTTON = new Color(88, 88, 88).getRGB();
    private static final int SOURCE_HIGHLIGHT = new Color(192, 192, 192).getRGB();
    private static final int SOURCE_SHADOW = new Color(84, 84, 84).getRGB();
    private static final int SOURCE_BUTTON_HIGHLIGHT = new Color(184, 184, 184).getRGB();
    private static final int SOURCE_BUTTON_SHADOW = new Color(53, 53, 53).getRGB();

    public record Thumb(double y, double height) {}

    public ScrollTrack {
        if (style == VguiStyle.VGUI2) {
            x = grid.snap(x);
            y = grid.snap(y);
            width = grid.snap(width);
            height = grid.snap(height);
        }
    }

    private double edge() {
        return style == VguiStyle.CLASSIC ? 1 : grid.units(1);
    }

    private double buttonHeight() {
        return style == VguiStyle.VGUI2 ? Math.min(width, height / 3) : 0;
    }

    private double trackHeight() {
        return Math.max(0, height - buttonHeight() * 2);
    }

    public boolean contains(double mouseX, double mouseY) {
        return Vgui.contains(mouseX, mouseY, x, y, width, height);
    }

    public Thumb thumb(double viewportHeight, double contentHeight, double offset) {
        double trackHeight = trackHeight();
        double desiredHeight = trackHeight * viewportHeight / Math.max(1, contentHeight);
        double thumbHeight = Math.clamp(desiredHeight, Math.min(12, trackHeight), trackHeight);
        if (style == VguiStyle.VGUI2) {
            thumbHeight = Math.clamp(grid.snap(thumbHeight), Math.min(edge(), trackHeight), trackHeight);
        }

        double maxOffset = Math.max(0, contentHeight - viewportHeight);
        double fraction = maxOffset == 0 ? 0 : Math.clamp(offset / maxOffset, 0, 1);
        double thumbY = y + buttonHeight() + fraction * (trackHeight - thumbHeight);

        if (style == VguiStyle.VGUI2) {
            thumbY = grid.snap(thumbY);
        }

        return new Thumb(thumbY, thumbHeight);
    }

    public double offsetAt(double mouseY, double grabOffset, double viewportHeight, double contentHeight) {
        Thumb thumb = thumb(viewportHeight, contentHeight, 0);
        double travel = trackHeight() - thumb.height();
        double position = mouseY - y - buttonHeight() - grabOffset;
        double fraction = travel <= 0 ? 0 : Math.clamp(position / travel, 0, 1);
        return fraction * Math.max(0, contentHeight - viewportHeight);
    }

    public int arrowAt(double mouseY) {
        double buttonHeight = buttonHeight();
        if (buttonHeight == 0 || mouseY < y || mouseY >= y + height) {
            return 0;
        }

        if (mouseY < y + buttonHeight) {
            return -1;
        }

        return mouseY >= y + height - buttonHeight ? 1 : 0;
    }

    public void render(IRenderer2D renderer, double viewportHeight, double contentHeight, double offset) {
        var palette = style.palette();
        Thumb thumb = thumb(viewportHeight, contentHeight, offset);
        if (style == VguiStyle.CLASSIC) {
            style.bevel(renderer, x, y, width, height, palette.hover(), true);
            style.bevel(renderer, x + 1, thumb.y(), width - 2, thumb.height(), palette.thumb(), false);
            return;
        }

        double edge = edge();
        renderer.drawRectangle(x, y, width - edge, height, SOURCE_TRACK);
        renderer.drawRectangle(x + width - edge, y, edge, height, palette.border());
        sourceBevel(renderer, x, thumb.y(), width - edge, thumb.height(), SOURCE_TRACK, SOURCE_HIGHLIGHT, SOURCE_SHADOW);
        renderArrow(renderer, y, true);
        renderArrow(renderer, y + height - buttonHeight(), false);
    }

    private void sourceBevel(IRenderer2D renderer, double left, double top, double width, double height,
            int fill, int highlight, int shadow) {
        double edge = edge();
        renderer.drawRectangle(left, top, width, height, fill);
        renderer.drawRectangle(left, top, width, edge, highlight);
        renderer.drawRectangle(left, top, edge, height, highlight);
        renderer.drawRectangle(left, top + height - edge, width, edge, shadow);
        renderer.drawRectangle(left + width - edge, top, edge, height, shadow);
    }

    private void renderArrow(IRenderer2D renderer, double top, boolean up) {
        double buttonHeight = buttonHeight();
        sourceBevel(renderer, x, top, width - edge(), buttonHeight,
                SOURCE_BUTTON, SOURCE_BUTTON_HIGHLIGHT, SOURCE_BUTTON_SHADOW);

        SourceIcon icon = up ? SourceIcon.ARROW_UP : SourceIcon.ARROW_DOWN;
        double size = buttonHeight * 0.8;
        double iconX = x + (width - edge() - size) / 2;
        double iconY = top + (buttonHeight - size) / 2 + (up ? edge() : -edge());
        icon.draw(renderer, iconX, iconY, size, size, true, style.palette());
    }
}
