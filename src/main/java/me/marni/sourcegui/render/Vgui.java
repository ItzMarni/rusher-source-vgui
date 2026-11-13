package me.marni.sourcegui.render;

import org.rusherhack.client.api.render.IRenderer2D;
import org.rusherhack.client.api.render.font.IFontRenderer;

import java.awt.Color;

public final class Vgui {
    public static final int PANEL = new Color(76, 88, 68).getRGB();
    public static final int CONTROL = new Color(62, 70, 55).getRGB();
    public static final int FIELD = CONTROL;
    public static final int LIGHT = new Color(136, 145, 128).getRGB();
    public static final int SHADOW = new Color(40, 46, 34).getRGB();
    public static final int TITLE_TEXT = Color.WHITE.getRGB();
    public static final int TEXT = new Color(216, 222, 211).getRGB();
    public static final int MUTED = new Color(160, 170, 149).getRGB();
    public static final int HOVER = new Color(90, 106, 80).getRGB();
    public static final int SLIDER_TRACK = new Color(31, 31, 31).getRGB();
    public static final int SLIDER_TICK = new Color(127, 140, 127).getRGB();
    public static final int SELECTION = new Color(149, 136, 49).getRGB();

    public static final int ACCENT = new Color(196, 181, 80).getRGB();
    public static final int ERROR_TEXT = new Color(255, 154, 132).getRGB();
    public static final int TRANSPARENT = new Color(0, 0, 0, 0).getRGB();

    public static final int CHECK_SIZE = 11;
    public static final int DISCLOSURE_SIZE = 9;
    public static final int TITLE_HEIGHT = 20;
    public static final int BORDER = 4;

    private Vgui() {}

    private static void bevel(IRenderer2D renderer, double x, double y, double width, double height, int fill, boolean inset) {
        bevel(renderer, x, y, width, height, fill, inset, VguiPalette.CLASSIC);
    }

    public static void bevel(IRenderer2D renderer, double x, double y, double width, double height,
            int fill, boolean inset, VguiPalette palette) {
        if (width <= 0 || height <= 0) {
            return;
        }

        renderer.drawRectangle(x, y, width, height, fill);

        int top = inset ? palette.shadow() : palette.border();
        int bottom = inset ? palette.border() : palette.shadow();

        renderer.drawRectangle(x, y, width, 1, top);
        renderer.drawRectangle(x, y, 1, height, top);
        renderer.drawRectangle(x, y + height - 1, width, 1, bottom);
        renderer.drawRectangle(x + width - 1, y, 1, height, bottom);
    }

    public static void frame(IRenderer2D renderer, double x, double y, double width, double height, int fill) {
        bevel(renderer, x, y, width, height, fill, false);
        renderer.drawRectangle(x + 1, y + 1, width - 2, 1, HOVER);
        renderer.drawRectangle(x + 1, y + 1, 1, height - 2, HOVER);
        renderer.drawRectangle(x + 1, y + height - 2, width - 2, 1, CONTROL);
        renderer.drawRectangle(x + width - 2, y + 1, 1, height - 2, CONTROL);
    }

    public static void button(IRenderer2D renderer, double x, double y, double width, double height, boolean pressed) {
        bevel(renderer, x, y, width, height, PANEL, pressed);

        if (width < 5 || height < 5) {
            return;
        }

        int upper = pressed ? CONTROL : HOVER;
        int lower = pressed ? HOVER : CONTROL;

        renderer.drawRectangle(x + 1, y + 1, width - 2, 1, upper);
        renderer.drawRectangle(x + 1, y + 1, 1, height - 2, upper);
        renderer.drawRectangle(x + 1, y + height - 2, width - 2, 1, lower);
        renderer.drawRectangle(x + width - 2, y + 1, 1, height - 2, lower);
    }

    public static void tab(IRenderer2D renderer, IFontRenderer font, String label,
            double x, double y, double width, double height, boolean active) {
        renderer.drawRectangle(x + 1, y + 1, width - 2, height - 1, PANEL);
        renderer.drawRectangle(x + 2, y, width - 4, 1, LIGHT);
        renderer.drawRectangle(x + 1, y + 1, 1, 1, LIGHT);
        renderer.drawRectangle(x, y + 2, 1, height - 2, LIGHT);
        renderer.drawRectangle(x + width - 2, y + 1, 1, 1, SHADOW);
        renderer.drawRectangle(x + width - 1, y + 2, 1, height - 2, SHADOW);
        renderer.drawRectangle(x + 1, y + height - 1, width - 2, 1, active ? PANEL : SHADOW);
        centered(font, label, x + 1, y, width - 2, height, active ? TEXT : MUTED);
    }

    public static void settingsGroup(IRenderer2D renderer, IFontRenderer font, double x, double y, double width, double height) {
        renderer.drawRectangle(x, y, width, height, PANEL);

        double borderY = y + 6;
        bevel(renderer, x, borderY, width, height - 6, PANEL, true);

        double labelWidth = Math.min(width - 12, font.getStringWidth("Settings") + 8);
        renderer.drawRectangle(x + 6, y, labelWidth, 12, PANEL);
        text(font, "Settings", x + 10, y, labelWidth - 8, 12, MUTED);
    }

    public static void text(IFontRenderer font, String text, double x, double y, double width, double height, int color) {
        String visibleText = font.trimStringToWidth(text, Math.max(0, width));
        double textY = y + (height - font.getFontHeight()) / 2;
        font.drawString(visibleText, x, textY, color, false);
    }

    public static void centered(IFontRenderer font, String text, double x, double y, double width, double height, int color) {
        String visible = font.trimStringToWidth(text, Math.max(0, width - 4));
        double textX = x + (width - font.getStringWidth(visible)) / 2;
        text(font, visible, textX, y, width, height, color);
    }

    public static void checkbox(IRenderer2D renderer, double x, double y, boolean checked,
            SourceIcon check, int fill, PixelGrid grid, VguiPalette palette) {
        x = grid.snap(x);
        y = grid.snap(y);

        double size = grid.units(grid.extentPixels(CHECK_SIZE));
        double edge = grid.units(grid.strokePixels());

        renderer.drawRectangle(x + edge, y + edge, size - edge * 2, size - edge * 2, fill);
        SourceIcon.CHECKBOX.draw(renderer, x, y, size, size, false, palette);

        if (checked) {
            check.draw(renderer, x, y + edge, size, size, false, palette);
        }
    }

    public static void disclosure(IRenderer2D renderer, double x, double y, boolean open,
            int color, int fill, PixelGrid grid, VguiPalette palette) {
        x = grid.snap(x);
        y = grid.snap(y);

        int sizePixels = grid.extentPixels(DISCLOSURE_SIZE);
        int glyphPixels = grid.extentPixels(5);
        int strokePixels = grid.strokePixels();

        double size = grid.units(sizePixels);
        double stroke = grid.units(strokePixels);
        double glyph = grid.units(glyphPixels);
        double glyphInset = grid.units((sizePixels - glyphPixels) / 2);
        double stemInset = grid.units((sizePixels - strokePixels) / 2);

        renderer.drawRectangle(x, y, size, size, palette.muted());
        renderer.drawRectangle(x + stroke, y + stroke, size - 2 * stroke, size - 2 * stroke, fill);
        renderer.drawRectangle(x + glyphInset, y + stemInset, glyph, stroke, color);

        if (!open) {
            renderer.drawRectangle(x + stemInset, y + glyphInset, stroke, glyph, color);
        }
    }

    public static void checkerboard(IRenderer2D renderer, double x, double y, double width, double height, VguiPalette palette) {
        for (int row = 0; row * 4 < height; row++) {
            for (int column = 0; column * 4 < width; column++) {
                double cellX = x + column * 4;
                double cellY = y + row * 4;
                double cellWidth = Math.min(4, width - column * 4);
                double cellHeight = Math.min(4, height - row * 4);
                int color = (row + column) % 2 == 0 ? palette.checkerLight() : palette.checkerDark();

                renderer.drawRectangle(cellX, cellY, cellWidth, cellHeight, color);
            }
        }
    }

    public static void downArrow(IRenderer2D renderer, double x, double y, int color) {
        for (int i = 0; i < 3; i++) {
            renderer.drawRectangle(x + i, y + i, 5 - i * 2, 1, color);
        }
    }

    public static boolean contains(double mouseX, double mouseY, double x, double y, double width, double height) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }
}
