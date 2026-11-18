package me.marni.sourcegui.panel;

import com.mojang.blaze3d.platform.InputConstants;

import me.marni.sourcegui.render.Vgui;
import me.marni.sourcegui.render.VguiPalette;
import me.marni.sourcegui.render.VguiStyle;

import org.rusherhack.client.api.render.IRenderer2D;
import org.rusherhack.client.api.render.font.IFontRenderer;

import java.util.List;

public final class ChoicePopup {
    public record Option(String label, boolean selected, Runnable select) {}

    public record Anchor(double x, double y, double width, double height) {}

    private static final int MAX_VISIBLE_OPTIONS = 12;
    private static final int SCREEN_MARGIN = 2;

    private final List<Option> options;

    private int highlightedIndex;
    private int firstVisibleIndex;
    private int visibleCount;
    private boolean open;

    private double x;
    private double y;
    private double width;
    private double rowHeight = 17;
    private double lastMouseX = Double.NaN;
    private double lastMouseY = Double.NaN;

    public ChoicePopup(List<Option> options) {
        this.options = List.copyOf(options);
        open = !options.isEmpty();

        for (int index = 0; index < options.size(); index++) {
            if (options.get(index).selected()) {
                highlightedIndex = index;
                break;
            }
        }
    }

    public boolean isOpen() {
        return open;
    }

    public void close() {
        open = false;
    }

    public void layout(Anchor anchor, double screenWidth, double screenHeight, IFontRenderer font, VguiStyle style) {
        double height = Math.max(style == VguiStyle.VGUI2 ? 20 : 17, font.getFontHeight() + 6);
        layout(anchor, screenWidth, screenHeight, font, height);
    }

    public void layout(Anchor anchor, double screenWidth, double screenHeight, IFontRenderer font, double rowHeight) {
        this.rowHeight = rowHeight;

        double desiredWidth = anchor.width();
        for (Option option : options) {
            desiredWidth = Math.max(desiredWidth, font.getStringWidth(option.label()) + 14);
        }

        width = Math.clamp(desiredWidth, 1, screenWidth - SCREEN_MARGIN * 2);
        double maxX = Math.max(SCREEN_MARGIN, screenWidth - width - SCREEN_MARGIN);
        x = Math.clamp(anchor.x(), SCREEN_MARGIN, maxX);

        double spaceBelow = screenHeight - anchor.y() - anchor.height() - 4;
        double spaceAbove = anchor.y() - 4;
        int rowsBelow = Math.max(0, (int) (spaceBelow / rowHeight));
        int rowsAbove = Math.max(0, (int) (spaceAbove / rowHeight));
        boolean opensUp = rowsBelow < Math.min(options.size(), 8) && rowsAbove > rowsBelow;

        int availableRows = opensUp ? rowsAbove : rowsBelow;
        int desiredRows = Math.clamp(availableRows, 1, MAX_VISIBLE_OPTIONS);
        visibleCount = Math.min(options.size(), desiredRows);

        double desiredY = opensUp ? anchor.y() - height() : anchor.y() + anchor.height();
        double maxY = Math.max(SCREEN_MARGIN, screenHeight - height() - SCREEN_MARGIN);
        y = Math.clamp(desiredY, SCREEN_MARGIN, maxY);

        revealHighlight();
    }

    private double height() {
        return visibleCount * rowHeight + 2;
    }

    private int maxFirstVisibleIndex() {
        return Math.max(0, options.size() - visibleCount);
    }

    public boolean contains(double mouseX, double mouseY) {
        return open && Vgui.contains(mouseX, mouseY, x, y, width, height());
    }

    private int optionAt(double mouseX, double mouseY) {
        double contentHeight = visibleCount * rowHeight;
        if (!Vgui.contains(mouseX, mouseY, x + 1, y + 1, width - 2, contentHeight)) {
            return -1;
        }

        int row = (int) ((mouseY - y - 1) / rowHeight);
        return firstVisibleIndex + row;
    }

    public void render(IRenderer2D renderer, IFontRenderer font, double mouseX, double mouseY, int fill, VguiStyle style) {
        if (!open) {
            return;
        }

        updateHoveredOption(mouseX, mouseY);
        style.bevel(renderer, x, y, width, height(), fill, false);
        renderOptions(renderer, font, style.palette());
        renderScrollIndicators(renderer, style.palette());
    }

    private void updateHoveredOption(double mouseX, double mouseY) {
        if (mouseX == lastMouseX && mouseY == lastMouseY) {
            return;
        }

        int hoveredIndex = optionAt(mouseX, mouseY);
        if (hoveredIndex >= 0) {
            highlightedIndex = hoveredIndex;
        }

        lastMouseX = mouseX;
        lastMouseY = mouseY;
    }

    private void renderOptions(IRenderer2D renderer, IFontRenderer font, VguiPalette palette) {
        for (int row = 0; row < visibleCount; row++) {
            int index = firstVisibleIndex + row;
            double rowY = y + 1 + row * rowHeight;
            boolean highlighted = index == highlightedIndex;
            int textColor = highlighted ? palette.selectionText() : palette.text();

            if (highlighted) {
                renderer.drawRectangle(x + 1, rowY, width - 2, rowHeight, palette.selection());
            }

            Vgui.text(font, options.get(index).label(), x + 5, rowY, width - 13, rowHeight, textColor);
        }
    }

    private void renderScrollIndicators(IRenderer2D renderer, VguiPalette palette) {
        if (firstVisibleIndex > 0) {
            renderer.drawRectangle(x + width - 5, y + 3, 2, 2, palette.border());
        }

        if (firstVisibleIndex + visibleCount < options.size()) {
            renderer.drawRectangle(x + width - 5, y + height() - 5, 2, 2, palette.border());
        }
    }

    public void click(double mouseX, double mouseY, int button) {
        int index = optionAt(mouseX, mouseY);
        close();

        if (button == InputConstants.MOUSE_BUTTON_LEFT && index >= 0) {
            options.get(index).select().run();
        }
    }

    public void scroll(double delta) {
        if (!open || delta == 0) {
            return;
        }

        int direction = (int) Math.signum(delta);
        firstVisibleIndex = Math.clamp(firstVisibleIndex - direction, 0, maxFirstVisibleIndex());
        highlightedIndex = Math.clamp(highlightedIndex, firstVisibleIndex, firstVisibleIndex + visibleCount - 1);
        lastMouseX = Double.NaN;
        lastMouseY = Double.NaN;
    }

    public void key(int key) {
        if (!open) {
            return;
        }

        int lastIndex = options.size() - 1;
        switch (key) {
            case InputConstants.KEY_ESCAPE, InputConstants.KEY_TAB -> close();
            case InputConstants.KEY_RETURN, InputConstants.KEY_NUMPADENTER, InputConstants.KEY_SPACE -> {
                close();
                options.get(highlightedIndex).select().run();
            }
            case InputConstants.KEY_UP -> highlightedIndex = Math.max(0, highlightedIndex - 1);
            case InputConstants.KEY_DOWN -> highlightedIndex = Math.min(lastIndex, highlightedIndex + 1);
            case InputConstants.KEY_HOME -> highlightedIndex = 0;
            case InputConstants.KEY_END -> highlightedIndex = lastIndex;
            case InputConstants.KEY_PAGEUP -> highlightedIndex = Math.max(0, highlightedIndex - visibleCount);
            case InputConstants.KEY_PAGEDOWN -> highlightedIndex = Math.min(lastIndex, highlightedIndex + visibleCount);
            default -> {}
        }

        revealHighlight();
    }

    private void revealHighlight() {
        if (visibleCount == 0) {
            return;
        }

        if (highlightedIndex < firstVisibleIndex) {
            firstVisibleIndex = highlightedIndex;
        }

        if (highlightedIndex >= firstVisibleIndex + visibleCount) {
            firstVisibleIndex = highlightedIndex - visibleCount + 1;
        }

        firstVisibleIndex = Math.clamp(firstVisibleIndex, 0, maxFirstVisibleIndex());
    }
}
