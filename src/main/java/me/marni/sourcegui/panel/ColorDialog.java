package me.marni.sourcegui.panel;

import com.mojang.blaze3d.platform.InputConstants;

import me.marni.sourcegui.render.Vgui;
import me.marni.sourcegui.render.VguiStyle;
import me.marni.sourcegui.render.WindowChrome;

import net.minecraft.client.Minecraft;
import net.minecraft.util.ARGB;

import org.rusherhack.client.api.render.IRenderer2D;
import org.rusherhack.client.api.render.font.IFontRenderer;
import org.rusherhack.client.api.setting.ColorSetting;
import org.rusherhack.client.api.utils.objects.TextField;

import java.awt.Color;

public final class ColorDialog {
    private enum Drag {
        NONE,
        COLOR,
        HUE,
        ALPHA
    }

    private enum Action {
        OK("OK"),
        CANCEL("Cancel"),
        APPLY("Apply");

        private final String label;

        Action(String label) {
            this.label = label;
        }
    }

    private record Bounds(double x, double y, double width, double height) {
        boolean contains(double mouseX, double mouseY) {
            return Vgui.contains(mouseX, mouseY, x, y, width, height);
        }

        double fractionX(double mouseX) {
            return Math.clamp((mouseX - x) / Math.max(1, width - 1), 0, 1);
        }

        double fractionY(double mouseY) {
            return Math.clamp((mouseY - y) / Math.max(1, height - 1), 0, 1);
        }
    }

    private static final int WIDTH = 266;
    private static final int HEIGHT = 234;

    private final String title;
    private final ColorEdit edit;
    private final TextField hexInput = new TextField(null, 9);

    private int appliedColor;
    private boolean open = true;
    private boolean editingHex;
    private boolean invalidHex;
    private Drag drag = Drag.NONE;
    private double x;
    private double y;
    private double width = WIDTH;
    private double height = HEIGHT;
    private double scroll;

    public ColorDialog(ColorSetting setting) {
        title = setting.getDisplayName();
        edit = new ColorEdit(setting);
        appliedColor = edit.preview();
        syncHex();
    }

    public boolean isOpen() {
        return open;
    }

    public boolean isDragging() {
        return drag != Drag.NONE;
    }

    public void close() {
        setHexEditing(false);
        open = false;
        release();
    }

    public void release() {
        drag = Drag.NONE;
    }

    public void layout(double screenWidth, double screenHeight) {
        double desiredHeight = Math.min(HEIGHT, contentHeight() + 50);
        width = Math.clamp(screenWidth - 4, 150, WIDTH);
        height = Math.clamp(desiredHeight, 80, screenHeight - 4);
        x = Math.max(0, Math.floor((screenWidth - width) / 2));
        y = Math.max(0, Math.floor((screenHeight - height) / 2));

        clampScroll();
    }

    public boolean contains(double mouseX, double mouseY) {
        return Vgui.contains(mouseX, mouseY, x, y, width, height);
    }

    private double contentY() {
        return y + 26 - scroll;
    }

    private double bodyHeight() {
        return height - 50;
    }

    private int contentHeight() {
        return edit.modes().size() > 1 ? 184 : 156;
    }

    private double leftWidth() {
        return width - 106;
    }

    private Bounds planeBounds() {
        return new Bounds(x + 12, contentY() + 12, width - 124, 82);
    }

    private Bounds hueBounds() {
        Bounds colorPlane = planeBounds();
        return new Bounds(colorPlane.x + colorPlane.width + 8, colorPlane.y, 10, colorPlane.height);
    }

    private Bounds hexBounds() {
        return new Bounds(x + 44, contentY() + 104, leftWidth() - 32, 17);
    }

    private Bounds opacityBounds() {
        return new Bounds(x + 12, contentY() + 141, leftWidth(), 11);
    }

    private Bounds modeBounds(int index) {
        double gap = 4;
        int count = edit.modes().size();
        double buttonWidth = (width - 24 - gap * (count - 1)) / count;
        double buttonX = x + 12 + index * (buttonWidth + gap);
        return new Bounds(buttonX, contentY() + 160, buttonWidth, 17);
    }

    private Bounds actionBounds(Action action) {
        double buttonWidth = (width - 36) / 3;
        double buttonX = x + 12 + action.ordinal() * (buttonWidth + 6);
        return new Bounds(buttonX, y + height - 24, buttonWidth, 18);
    }

    public void render(IRenderer2D renderer, IFontRenderer font, double mouseX, double mouseY,
            int frameColor, int inputColor, VguiStyle style) {
        if (!open) {
            return;
        }

        if (editingHex) {
            Minecraft.getInstance().textInputManager().startTextInput(this);
        }

        updateDrag(mouseX, mouseY);
        renderFrame(renderer, font, mouseX, mouseY, frameColor, style);

        renderer.scissorBox(x + 4, y + 22, width - 8, bodyHeight());
        try {
            renderBody(renderer, font, inputColor, style);
        } finally {
            renderer.popScissorBox();
        }

        renderActions(renderer, font, mouseX, mouseY, style);
        renderScrollbar(renderer, style);
    }

    private void renderFrame(IRenderer2D renderer, IFontRenderer font, double mouseX, double mouseY,
            int frameColor, VguiStyle style) {
        var chrome = new WindowChrome(x, y, width, height);
        boolean closeHovered = chrome.overButton(0, mouseX, mouseY);

        style.frame(renderer, x, y, width, height, frameColor);
        Vgui.text(font, title, x + 7, y + 2, chrome.titleWidth(1), 16, Vgui.TITLE_TEXT);
        style.close(renderer, chrome.buttonX(0), chrome.buttonY(), closeHovered);
    }

    private void renderBody(IRenderer2D renderer, IFontRenderer font, int inputColor, VguiStyle style) {
        renderColorPlane(renderer, font, style);
        renderHueBar(renderer, style);
        renderPreviews(renderer, font, style);
        renderHex(renderer, font, inputColor, style);
        renderOpacity(renderer, font, style);
        renderModes(renderer, font, style);
    }

    private void renderColorPlane(IRenderer2D renderer, IFontRenderer font, VguiStyle style) {
        var palette = style.palette();
        Bounds bounds = planeBounds();
        String hint = "Base color";
        int hintColor = invalidHex ? Vgui.ERROR_TEXT : palette.muted();

        if (invalidHex) {
            hint = edit.alphaAllowed() ? "Use 6 or 8 hex digits" : "Use 6 hex digits";
        }

        Vgui.text(font, hint, bounds.x, contentY() - 1, leftWidth(), 12, hintColor);
        style.bevel(renderer, bounds.x - 1, bounds.y - 1, bounds.width + 2, bounds.height + 2, palette.input(), true);

        int hueColor = Color.HSBtoRGB(edit.hue(), 1, 1);
        renderer.drawGradientRectangle(bounds.x, bounds.y, bounds.x + bounds.width, bounds.y,
                bounds.width, bounds.height, Color.WHITE.getRGB(), hueColor);
        renderer.drawGradientRectangle(bounds.x, bounds.y, bounds.x, bounds.y + bounds.height,
                bounds.width, bounds.height, Vgui.TRANSPARENT, Color.BLACK.getRGB());

        double markerX = bounds.x + edit.saturation() * (bounds.width - 1);
        double markerY = bounds.y + (1 - edit.brightness()) * (bounds.height - 1);
        double markerLeft = Math.clamp(markerX - 2, bounds.x, bounds.x + bounds.width - 5);
        double markerTop = Math.clamp(markerY - 2, bounds.y, bounds.y + bounds.height - 5);

        style.bevel(renderer, markerLeft, markerTop, 5, 5, Vgui.TRANSPARENT, true);
    }

    private void renderHueBar(IRenderer2D renderer, VguiStyle style) {
        var palette = style.palette();
        Bounds bounds = hueBounds();
        style.bevel(renderer, bounds.x - 1, bounds.y - 1, bounds.width + 2, bounds.height + 2, palette.input(), true);

        for (int segment = 0; segment < 6; segment++) {
            double top = bounds.y + bounds.height * segment / 6;
            double bottom = bounds.y + bounds.height * (segment + 1) / 6;
            int topColor = Color.HSBtoRGB(segment / 6f, 1, 1);
            int bottomColor = Color.HSBtoRGB((segment + 1) / 6f, 1, 1);

            renderer.drawGradientRectangle(bounds.x, top, bounds.x, bottom, bounds.width, bottom - top, topColor, bottomColor);
        }

        double markerY = bounds.y + edit.hue() * (bounds.height - 1);
        renderer.drawRectangle(bounds.x - 2, markerY - 1, bounds.width + 4, 3, palette.shadow());
        renderer.drawRectangle(bounds.x - 2, markerY, bounds.width + 4, 1, Vgui.TITLE_TEXT);
    }

    private void renderPreviews(IRenderer2D renderer, IFontRenderer font, VguiStyle style) {
        var palette = style.palette();
        double previewX = x + width - 80;
        Vgui.text(font, "New", previewX, contentY(), 68, 12, palette.muted());
        style.colorSwatch(renderer, previewX, contentY() + 12, 68, 24, edit.preview());
        Vgui.text(font, "Current", previewX, contentY() + 40, 68, 12, palette.muted());
        style.colorSwatch(renderer, previewX, contentY() + 52, 68, 24, appliedColor);

        Color color = edit.color();
        String[] channels = {
            "R   " + color.getRed(),
            "G   " + color.getGreen(),
            "B   " + color.getBlue()
        };

        for (int index = 0; index < channels.length; index++) {
            Vgui.text(font, channels[index], previewX, contentY() + 88 + index * 13, 68, 13, palette.text());
        }
    }

    private void renderHex(IRenderer2D renderer, IFontRenderer font, int inputColor, VguiStyle style) {
        var palette = style.palette();
        Bounds bounds = hexBounds();
        String label = edit.alphaAllowed() ? "RGBA" : "RGB";
        int textColor = invalidHex ? Vgui.ERROR_TEXT : palette.text();

        Vgui.text(font, label, x + 12, contentY() + 104, 30, 17, palette.muted());
        style.textField(renderer, font, editingHex ? hexInput : null, edit.hex(),
                bounds.x, bounds.y, bounds.width, bounds.height, inputColor, textColor);
    }

    private void renderOpacity(IRenderer2D renderer, IFontRenderer font, VguiStyle style) {
        var palette = style.palette();
        if (!edit.alphaAllowed()) {
            Vgui.text(font, "Opaque color", x + 12, contentY() + 135, leftWidth(), 16, palette.muted());
            return;
        }

        Bounds bounds = opacityBounds();
        String percent = Math.round(edit.alpha() * 100 / 255f) + "%";
        int rgb = ARGB.transparent(edit.color().getRGB());

        Vgui.text(font, "Opacity", bounds.x, contentY() + 127, leftWidth() - 38, 12, palette.muted());
        Vgui.text(font, percent, bounds.x + leftWidth() - 36, contentY() + 127, 36, 12, palette.text());
        style.bevel(renderer, bounds.x - 1, bounds.y - 1, bounds.width + 2, bounds.height + 2, palette.input(), true);
        style.checkerboard(renderer, bounds.x, bounds.y, bounds.width, bounds.height);
        renderer.drawGradientRectangle(bounds.x, bounds.y, bounds.x + bounds.width, bounds.y,
                bounds.width, bounds.height, rgb, ARGB.opaque(rgb));

        double markerX = bounds.x + (bounds.width - 1) * edit.alpha() / 255;
        renderer.drawRectangle(markerX - 1, bounds.y, 3, bounds.height, palette.shadow());
        renderer.drawRectangle(markerX, bounds.y, 1, bounds.height, Vgui.TITLE_TEXT);
    }

    private void renderModes(IRenderer2D renderer, IFontRenderer font, VguiStyle style) {
        var modes = edit.modes();
        if (modes.size() <= 1) {
            return;
        }

        for (int index = 0; index < modes.size(); index++) {
            Bounds bounds = modeBounds(index);
            ColorEdit.Mode mode = modes.get(index);
            boolean selected = edit.mode() == mode;
            int textColor = selected ? Vgui.TITLE_TEXT : style.palette().text();

            style.button(renderer, bounds.x, bounds.y, bounds.width, bounds.height, selected);
            Vgui.centered(font, mode.label(), bounds.x, bounds.y, bounds.width, bounds.height, textColor);
        }
    }

    private void renderActions(IRenderer2D renderer, IFontRenderer font, double mouseX, double mouseY, VguiStyle style) {
        for (Action action : Action.values()) {
            Bounds bounds = actionBounds(action);
            int textColor = bounds.contains(mouseX, mouseY) ? Vgui.TITLE_TEXT : style.palette().text();

            style.button(renderer, bounds.x, bounds.y, bounds.width, bounds.height, false);
            Vgui.centered(font, action.label, bounds.x, bounds.y, bounds.width, bounds.height, textColor);
        }
    }

    private void renderScrollbar(IRenderer2D renderer, VguiStyle style) {
        var palette = style.palette();
        double viewportHeight = bodyHeight();
        double totalHeight = contentHeight();
        if (totalHeight <= viewportHeight) {
            return;
        }

        double thumbHeight = viewportHeight * viewportHeight / totalHeight;
        double thumbY = y + 22 + scroll / (totalHeight - viewportHeight) * (viewportHeight - thumbHeight);
        double trackX = x + width - 7;

        renderer.drawRectangle(trackX, y + 22, 2, viewportHeight, palette.input());
        renderer.drawRectangle(trackX, thumbY, 2, thumbHeight, palette.border());
    }

    public void click(double mouseX, double mouseY, int button) {
        if (!open) {
            return;
        }

        release();
        if (!contains(mouseX, mouseY)) {
            close();
            return;
        }

        if (button != InputConstants.MOUSE_BUTTON_LEFT || handleActionClick(mouseX, mouseY)) {
            return;
        }

        if (!Vgui.contains(mouseX, mouseY, x + 4, y + 22, width - 8, bodyHeight())) {
            return;
        }

        if (hexBounds().contains(mouseX, mouseY)) {
            if (!editingHex) {
                startHexEditing();
            }
            return;
        }

        if (startDrag(mouseX, mouseY) || !finishHex()) {
            return;
        }

        var modes = edit.modes();
        for (int index = 0; index < modes.size(); index++) {
            if (modeBounds(index).contains(mouseX, mouseY)) {
                edit.mode(modes.get(index));
            }
        }
    }

    private boolean handleActionClick(double mouseX, double mouseY) {
        var chrome = new WindowChrome(x, y, width, height);
        if (chrome.overButton(0, mouseX, mouseY) || actionBounds(Action.CANCEL).contains(mouseX, mouseY)) {
            close();
            return true;
        }

        boolean clickedOk = actionBounds(Action.OK).contains(mouseX, mouseY);
        boolean clickedApply = actionBounds(Action.APPLY).contains(mouseX, mouseY);
        if (!clickedOk && !clickedApply) {
            return false;
        }

        if (finishHex()) {
            edit.apply();
            appliedColor = edit.preview();

            if (clickedOk) {
                close();
            }
        }

        return true;
    }

    private void startHexEditing() {
        syncHex();
        setHexEditing(true);
        hexInput.setHighlightPos(0);
    }

    private void setHexEditing(boolean editing) {
        editingHex = editing;
        Minecraft.getInstance().textInputManager().onTextInputFocusChange(this, editing);
    }

    private boolean startDrag(double mouseX, double mouseY) {
        if (planeBounds().contains(mouseX, mouseY)) {
            drag = Drag.COLOR;
        } else if (hueBounds().contains(mouseX, mouseY)) {
            drag = Drag.HUE;
        } else if (edit.alphaAllowed() && opacityBounds().contains(mouseX, mouseY)) {
            drag = Drag.ALPHA;
        }

        if (!isDragging()) {
            return false;
        }

        setHexEditing(false);
        invalidHex = false;
        updateDrag(mouseX, mouseY);
        return true;
    }

    private void updateDrag(double mouseX, double mouseY) {
        switch (drag) {
            case COLOR -> {
                Bounds bounds = planeBounds();
                float saturation = (float) bounds.fractionX(mouseX);
                float brightness = 1 - (float) bounds.fractionY(mouseY);
                edit.saturationBrightness(saturation, brightness);
            }
            case HUE -> edit.hue((float) hueBounds().fractionY(mouseY));
            case ALPHA -> edit.alpha((int) Math.round(opacityBounds().fractionX(mouseX) * 255));
            default -> {
                return;
            }
        }

        syncHex();
    }

    private void syncHex() {
        hexInput.reset();
        hexInput.insertText(edit.hex());
    }

    private boolean finishHex() {
        if (!editingHex) {
            return true;
        }

        invalidHex = !edit.hex(hexInput.getDisplayText());

        if (invalidHex) {
            return false;
        }

        setHexEditing(false);
        syncHex();

        return true;
    }

    public void key(int key, int keycode, int modifiers) {
        if (key == InputConstants.KEY_ESCAPE) {
            close();

            return;
        }

        if (key == InputConstants.KEY_RETURN || key == InputConstants.KEY_NUMPADENTER) {
            if (editingHex) {
                finishHex();
            } else {
                edit.apply();
                close();
            }

            return;
        }

        if (key == InputConstants.KEY_TAB) {
            if (editingHex) {
                finishHex();
            } else {
                startHexEditing();
            }

            return;
        }

        if (editingHex) {
            invalidHex = false;
            hexInput.keyTyped(key, keycode, modifiers);
        }
    }

    public void character(char value) {
        if (editingHex && !Character.isISOControl(value)) {
            invalidHex = false;
            hexInput.charTyped(value);
        }
    }

    public void scroll(double delta) {
        release();
        scroll -= delta * 20;
        clampScroll();
    }

    private void clampScroll() {
        scroll = Math.clamp(scroll, 0, Math.max(0, contentHeight() - bodyHeight()));
    }
}
