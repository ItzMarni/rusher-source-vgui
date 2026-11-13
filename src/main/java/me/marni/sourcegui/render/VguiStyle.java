package me.marni.sourcegui.render;

import org.rusherhack.client.api.render.IRenderer2D;
import org.rusherhack.client.api.render.font.IFontRenderer;
import org.rusherhack.client.api.utils.objects.TextField;

public enum VguiStyle {
    CLASSIC(VguiPalette.CLASSIC),
    VGUI2(VguiPalette.VGUI2);

    private static final double FRAME_RADIUS = 4;
    private static final double TAB_PADDING = 4;

    private final VguiPalette palette;

    VguiStyle(VguiPalette palette) {
        this.palette = palette;
    }

    public VguiPalette palette() {
        return palette;
    }

    public double tabWidth(IFontRenderer font, String label, PixelGrid grid) {
        double labelWidth = font.getStringWidth(label);
        if (this == CLASSIC) {
            return labelWidth + 18;
        }

        return Math.ceil((labelWidth + TAB_PADDING * 2) * grid.scale()) / grid.scale();
    }

    public double tabHeight(IFontRenderer font) {
        return this == CLASSIC ? 18 : Math.max(17, font.getFontHeight() + 7);
    }

    public double tabGap(PixelGrid grid) {
        return this == CLASSIC ? 1 : grid.units(1);
    }

    public void frame(IRenderer2D renderer, double x, double y, double width, double height, int fill) {
        if (this == CLASSIC) {
            Vgui.frame(renderer, x, y, width, height, fill);
            return;
        }

        renderer.drawRoundedRectangle(x, y, width, height, FRAME_RADIUS, fill);
    }

    public void bevel(IRenderer2D renderer, double x, double y, double width, double height, int fill, boolean inset) {
        Vgui.bevel(renderer, x, y, width, height, fill, inset, palette);
    }

    public void contentPanel(IRenderer2D renderer, double x, double y, double width, double height, int fill, boolean inset) {
        int background = this == CLASSIC ? fill : Vgui.TRANSPARENT;
        bevel(renderer, x, y, width, height, background, inset);
    }

    public void tabPage(IRenderer2D renderer, double x, double y, double width, double height,
            int fill, double activeX, double activeWidth, PixelGrid grid) {
        if (this == CLASSIC) {
            contentPanel(renderer, x, y, width, height, fill, false);
            return;
        }

        double right = grid.snap(x + width);
        double bottom = grid.snap(y + height);
        x = grid.snap(x);
        y = grid.snap(y);
        double edge = grid.units(1);
        double gapStart = Math.clamp(grid.snap(activeX), x, right);
        double gapEnd = Math.clamp(grid.snap(activeX + activeWidth), gapStart, right);

        renderer.drawRectangle(x, y, gapStart - x, edge, palette.border());
        renderer.drawRectangle(gapEnd, y, right - gapEnd, edge, palette.border());
        renderer.drawRectangle(x, y, edge, bottom - y, palette.border());
        renderer.drawRectangle(right - edge, y, edge, bottom - y, palette.shadow());
        renderer.drawRectangle(x, bottom - edge, right - x, edge, palette.shadow());
    }

    public void sliderThumb(IRenderer2D renderer, double x, double y, double width, double height) {
        if (this == CLASSIC) {
            button(renderer, x, y, width, height, false);
        } else {
            bevel(renderer, x, y, width, height, palette.thumb(), false);
        }
    }

    public void button(IRenderer2D renderer, double x, double y, double width, double height, boolean pressed) {
        if (this == CLASSIC) {
            Vgui.button(renderer, x, y, width, height, pressed);
            return;
        }

        int fill = pressed ? palette.input() : palette.control();
        bevel(renderer, x, y, width, height, fill, pressed);
    }

    public void dropdownButton(IRenderer2D renderer, double x, double y, double width, double height, boolean open, int arrowColor) {
        if (this == CLASSIC) {
            button(renderer, x, y, width, height, open);
            double arrowX = Math.floor(x + (width - 5) / 2);
            double arrowY = Math.floor(y + (height - 3) / 2);
            Vgui.downArrow(renderer, arrowX, arrowY, arrowColor);
            return;
        }

        double size = Math.min(11, Math.min(width, height));
        double arrowX = x + (width - size) / 2;
        double arrowY = y + (height - size) / 2;
        SourceIcon.ARROW_DOWN.draw(renderer, arrowX, arrowY, size, size, open, palette);
    }

    public void tab(IRenderer2D renderer, IFontRenderer font, String label,
            double x, double y, double width, double height, boolean active, PixelGrid grid) {
        if (this == CLASSIC) {
            Vgui.tab(renderer, font, label, x, y, width, height, active);
            return;
        }

        double right = grid.snap(x + width);
        double bottom = grid.snap(y + height);
        x = grid.snap(x);
        y = grid.snap(y);
        double edge = grid.units(1);

        renderer.drawRectangle(x + edge, y, right - x - edge * 2, edge, palette.border());
        renderer.drawRectangle(x, y + edge, edge, bottom - y - edge, palette.border());
        renderer.drawRectangle(right - edge, y + edge, edge, bottom - y - edge, palette.shadow());

        if (!active) {
            renderer.drawRectangle(x + edge, bottom - edge, right - x - edge * 2, edge, palette.shadow());
        }

        // Tab widths include the label, so don't trim it again after snapping.
        double textY = y + (bottom - y - font.getFontHeight()) / 2;
        font.drawString(label, x + TAB_PADDING, textY, active ? Vgui.TITLE_TEXT : palette.text(), false);
    }

    public void settingsGroup(IRenderer2D renderer, IFontRenderer font,
            double x, double y, double width, double height) {
        if (this == CLASSIC) {
            Vgui.settingsGroup(renderer, font, x, y, width, height);
            return;
        }

        double borderY = y + 6;
        double labelWidth = Math.min(width - 12, font.getStringWidth("Settings") + 8);
        double labelEnd = x + 6 + labelWidth;

        // Leave a gap in the border for the group label.
        renderer.drawRectangle(x, borderY, 6, 1, palette.shadow());
        renderer.drawRectangle(labelEnd, borderY, Math.max(0, x + width - labelEnd), 1, palette.shadow());
        renderer.drawRectangle(x, borderY, 1, height - 6, palette.shadow());
        renderer.drawRectangle(x + width - 1, borderY, 1, height - 6, palette.border());
        renderer.drawRectangle(x, y + height - 1, width, 1, palette.border());
        Vgui.text(font, "Settings", x + 10, y, labelWidth - 8, 12, palette.muted());
    }

    public void checkbox(IRenderer2D renderer, double x, double y, boolean checked,
            SourceIcon check, int fill, PixelGrid grid) {
        Vgui.checkbox(renderer, x, y, checked, check, fill, grid, palette);
    }

    /** Pass a null editor to display a value without a selection or text cursor. */
    public void textField(IRenderer2D renderer, IFontRenderer font, TextField editor, String value,
            double x, double y, double width, double height, int fill, int textColor) {
        bevel(renderer, x, y, width, height, fill, true);

        String text = editor == null ? value : editor.getDisplayText();
        String selected = editor == null ? "" : editor.getHighlighted();
        double cursor = editor == null ? 0 : font.getStringWidth(text.substring(0, editor.getCursorPosition()));
        double offset = Math.max(0, cursor - width + 6);
        double textX = x + 3 - offset;
        double selectionX = textX;

        renderer.scissorBox(x + 1, y + 1, Math.max(0, width - 2), Math.max(0, height - 2));
        try {
            if (!selected.isEmpty()) {
                selectionX += font.getStringWidth(text.substring(0, editor.getHighlightStartPos()));
                renderer.drawRectangle(selectionX, y + 1, font.getStringWidth(selected), height - 2, palette.selection());
            }

            Vgui.text(font, text, textX, y, width + offset - 6, height, textColor);

            if (!selected.isEmpty()) {
                Vgui.text(font, selected, selectionX, y, width + offset, height, palette.selectionText());
            }

            if (editor != null && System.currentTimeMillis() % 1000 < 500) {
                int cursorColor = this == CLASSIC ? palette.accent() : palette.text();
                renderer.drawRectangle(textX + cursor, y + 2, 1, height - 4, cursorColor);
            }
        } finally {
            renderer.popScissorBox();
        }
    }

    public void disclosure(IRenderer2D renderer, double x, double y, boolean open, int fill, PixelGrid grid) {
        Vgui.disclosure(renderer, x, y, open, palette.text(), fill, grid, palette);
    }

    public void colorSwatch(IRenderer2D renderer, double x, double y, double width, double height, int color) {
        bevel(renderer, x, y, width, height, palette.input(), true);
        checkerboard(renderer, x + 1, y + 1, width - 2, height - 2);
        renderer.drawRectangle(x + 1, y + 1, width - 2, height - 2, color);
    }

    public void checkerboard(IRenderer2D renderer, double x, double y, double width, double height) {
        Vgui.checkerboard(renderer, x, y, width, height, palette);
    }

    public void close(IRenderer2D renderer, double x, double y, boolean hovered) {
        captionButton(renderer, SourceIcon.CLOSE, x, y, false, hovered);
    }

    public void minimize(IRenderer2D renderer, double x, double y, boolean collapsed, boolean hovered) {
        SourceIcon icon = collapsed ? SourceIcon.RESTORE : SourceIcon.MINIMIZE;
        captionButton(renderer, icon, x, y, false, hovered);
    }

    public void captionButton(IRenderer2D renderer, SourceIcon icon,
            double x, double y, boolean pressed, boolean hovered) {
        if (this == CLASSIC) {
            button(renderer, x, y, WindowChrome.BUTTON_SIZE, WindowChrome.BUTTON_SIZE, pressed);
        }

        int offset = pressed ? 3 : 2;
        icon.draw(renderer, x + offset, y + offset, SourceIcon.SIZE, SourceIcon.SIZE, hovered || pressed, palette);
    }

    public void resizeGrip(IRenderer2D renderer, double x, double y) {
        double size = SourceIcon.SIZE;
        SourceIcon.RESIZE.draw(renderer, x - size + 1, y - size + 1, size, size, false, palette);
    }
}
