package me.marni.sourcegui.window;

import me.marni.sourcegui.SourceTheme;
import me.marni.sourcegui.platform.Input;
import me.marni.sourcegui.platform.Platform;
import me.marni.sourcegui.render.PixelGrid;
import me.marni.sourcegui.render.SourceIcon;
import me.marni.sourcegui.render.Vgui;
import me.marni.sourcegui.render.WindowChrome;

import org.rusherhack.client.api.RusherHackAPI;
import org.rusherhack.client.api.feature.window.PinnableWindow;
import org.rusherhack.client.api.feature.window.ResizeableWindow;
import org.rusherhack.client.api.feature.window.Window;
import org.rusherhack.client.api.render.RenderContext;
import org.rusherhack.client.api.render.font.IFontRenderer;
import org.rusherhack.client.api.ui.window.WindowHandlerBase;

public final class SourceWindows extends WindowHandlerBase {
    private final SourceTheme theme;
    private final SourceViews views;
    private final SourceControls controls;

    public SourceWindows(SourceTheme theme) {
        this.theme = theme;
        views = new SourceViews(this);
        controls = new SourceControls(theme);
    }

    public SourceTheme theme() {
        return theme;
    }

    public PixelGrid pixelGrid() {
        return new PixelGrid(Platform.get().guiScale() * getScale());
    }

    @Override
    public SourceViews getViewHandler() {
        return views;
    }

    @Override
    public SourceControls getContentHandler() {
        return controls;
    }

    @Override
    public IFontRenderer getFontRenderer() {
        return RusherHackAPI.fonts().getWindowFontRenderer();
    }

    @Override
    public int getFramePadding(WindowSide side) {
        return side == WindowSide.TOP ? Vgui.TITLE_HEIGHT : Vgui.BORDER;
    }

    @Override
    public void renderWindowFrame(Window window, double mouseX, double mouseY) {
        var renderer = getRenderer();
        double x = window.getX();
        double y = window.getY();
        double width = window.getWidth();
        double height = window.getHeight();

        var chrome = new WindowChrome(x, y, width, height);
        int captionButtons = window instanceof PinnableWindow ? 2 : 1;
        int titleColor = window.isFocused() ? Vgui.TITLE_TEXT : theme.palette().border();

        theme.style().frame(renderer, x, y, width, height, theme.frameColor());
        Vgui.text(getFontRenderer(), window.getDisplayName(), x + 7, y + 2,
                chrome.titleWidth(captionButtons), 16, titleColor);
        theme.style().close(renderer, chrome.buttonX(0), chrome.buttonY(), chrome.overButton(0, mouseX, mouseY));

        if (window instanceof PinnableWindow pin) {
            theme.style().captionButton(renderer, SourceIcon.PIN, chrome.buttonX(1), chrome.buttonY(), pin.isPinned(),
                    chrome.overButton(1, mouseX, mouseY));
        }

        if (window instanceof ResizeableWindow) {
            theme.style().resizeGrip(renderer, x + width - 4, y + height - 4);
        }
    }

    @Override
    public void renderElements(RenderContext context, double mouseX, double mouseY) {
        controls.updateTextInput();
        super.renderElements(context, mouseX, mouseY);
        boolean building = getRenderer().isBuilding();

        if (!building) {
            Platform.get().begin(getRenderer(), context, getFontRenderer());
        }

        try {
            controls.renderPopup(mouseX, mouseY, Platform.get().guiWidth() / getScale(),
                    Platform.get().guiHeight() / getScale());
        } finally {
            if (!building) {
                getRenderer().end();
            }
        }
    }

    @Override
    public boolean keyTyped(int key, int keycode, int modifiers) {
        return controls.keyPopup(key) || super.keyTyped(key, keycode, modifiers);
    }

    @Override
    public boolean charTyped(char character) {
        return controls.hasPopup() || super.charTyped(character);
    }

    @Override
    protected boolean consumeMouseClick(double mouseX, double mouseY, int button) {
        if (controls.clickPopup(mouseX, mouseY, button)) {
            return true;
        }

        return super.consumeMouseClick(mouseX, mouseY, button);
    }

    @Override
    protected boolean consumeElementMouseClick(Window window, double mouseX, double mouseY, int button) {
        if (!window.isHovered(mouseX, mouseY)) {
            return false;
        }

        moveElementToTop(window);
        window.setFocused(true);
        double x = window.getX();
        double y = window.getY();
        double width = window.getWidth();
        double height = window.getHeight();

        var chrome = new WindowChrome(x, y, width, height);

        if (button == Input.MOUSE_LEFT) {
            if (chrome.overButton(0, mouseX, mouseY)) {
                window.onClose();

                return true;
            }

            if (window instanceof PinnableWindow pin && chrome.overButton(1, mouseX, mouseY)) {
                pin.setPinned(!pin.isPinned());

                return true;
            }

            if (window instanceof ResizeableWindow resize && chrome.overResizeGrip(mouseX, mouseY)) {
                resize.setResizing(true, mouseX - width, mouseY - height);

                return true;
            }

            if (mouseY < y + Vgui.TITLE_HEIGHT) {
                window.setDragging(true, mouseX - x, mouseY - y);

                return true;
            }
        }

        window.mouseClicked(mouseX, mouseY, button);

        return true;
    }

    @Override
    protected boolean consumeMouseScroll(double mouseX, double mouseY, double delta) {
        if (controls.scrollPopup(mouseX, mouseY, delta)) {
            return true;
        }

        return super.consumeMouseScroll(mouseX, mouseY, delta);
    }

    @Override
    protected boolean consumeElementMouseScroll(Window window, double mouseX, double mouseY, double delta) {
        if (!window.isHovered(mouseX, mouseY)) {
            return false;
        }

        window.mouseScrolled(mouseX, mouseY, delta);

        return true;
    }
}
