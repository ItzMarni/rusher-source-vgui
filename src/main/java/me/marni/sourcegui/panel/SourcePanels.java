package me.marni.sourcegui.panel;

import com.mojang.blaze3d.platform.InputConstants;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import me.marni.sourcegui.SourceTheme;
import me.marni.sourcegui.panel.row.ChoiceRow;
import me.marni.sourcegui.panel.row.ColorRow;
import me.marni.sourcegui.panel.row.KeyRow;
import me.marni.sourcegui.panel.row.Row;
import me.marni.sourcegui.render.PixelGrid;
import me.marni.sourcegui.render.Vgui;
import me.marni.sourcegui.render.VguiStyle;

import net.minecraft.util.ARGB;

import org.rusherhack.client.api.RusherHackAPI;
import org.rusherhack.client.api.feature.module.IModule;
import org.rusherhack.client.api.feature.module.ModuleCategory;
import org.rusherhack.client.api.render.RenderContext;
import org.rusherhack.client.api.ui.panel.PanelHandlerBase;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public final class SourcePanels extends PanelHandlerBase<SourcePanel> {
    private final SourceTheme theme;
    private final SourceMenu menu = new SourceMenu(this);
    private boolean windowLayoutApplied;

    private Row focused;
    private ChoiceRow popupOwner;
    private ChoicePopup popup;
    private ColorRow colorOwner;
    private ColorDialog colorDialog;

    private boolean dragging;
    private float appliedScale = 1;
    private int dragPanelWidth = SourcePanel.WIDTH;
    private String tooltip = "";

    public SourcePanels(SourceTheme theme) {
        super(false);

        this.theme = theme;
    }

    public SourceTheme theme() {
        return theme;
    }

    private boolean windowLayout() {
        return theme.menuLayout.getValue() == SourceTheme.MenuLayout.WINDOW;
    }

    @Override
    protected boolean isEnabled(SourcePanel panel) {
        return super.isEnabled(panel) && (!windowLayout() || menu.isActive(panel));
    }

    @Override
    public boolean isHovered(double mouseX, double mouseY) {
        return windowLayout() ? menu.contains(mouseX, mouseY) : super.isHovered(mouseX, mouseY);
    }

    void closeMenu() {
        focus(null);
        releaseMouse();

        var screen = mc.gui.screen();
        if (screen != null) {
            screen.onClose();
        }
    }

    private void releaseMouse() {
        menu.release();
        for (SourcePanel panel : panels) {
            panel.mouseReleased(0, 0, InputConstants.MOUSE_BUTTON_LEFT);
        }
    }

    public int panelWidth() {
        return dragging ? dragPanelWidth : theme.panelWidth.getValue();
    }

    public PixelGrid pixelGrid() {
        return new PixelGrid(mc.getWindow().getGuiScale() * getScale());
    }

    public double screenWidth() {
        return mc.getWindow().getGuiScaledWidth() / getScale();
    }

    public double screenHeight() {
        return mc.getWindow().getGuiScaledHeight() / getScale();
    }

    public void tooltip(String value) {
        tooltip = value;
    }

    public void focus(Row next) {
        closeChoice();
        closeColor();

        if (focused != null && focused != next) {
            focused.blur();
        }

        focused = next;
    }

    public void openChoice(ChoiceRow row) {
        focus(null);
        ChoicePopup next = row.createPopup();

        if (!next.isOpen()) {
            return;
        }

        popupOwner = row;
        popup = next;
        layoutChoice();
    }

    public boolean isChoiceOpen(ChoiceRow row) {
        return popupOwner == row && popup != null && popup.isOpen();
    }

    public boolean hasOpenChoice() {
        return popup != null && popup.isOpen();
    }

    public boolean hasOpenOverlay() {
        boolean colorOpen = colorDialog != null && colorDialog.isOpen();
        return hasOpenChoice() || colorOpen;
    }

    public void openColor(ColorRow row) {
        focus(null);
        colorOwner = row;
        colorDialog = row.createDialog();
        colorDialog.layout(screenWidth(), screenHeight());
    }

    private void closeColor() {
        if (colorDialog != null) {
            colorDialog.close();
        }

        colorDialog = null;
        colorOwner = null;
    }

    private void layoutChoice() {
        popup.layout(popupOwner.anchor(), screenWidth(), screenHeight(), getFontRenderer(), theme.style());
    }

    private void closeChoice() {
        if (popup != null) {
            popup.close();
        }

        popup = null;
        popupOwner = null;
    }

    public void dragging(boolean value) {
        if (value && !dragging) {
            dragPanelWidth = panelWidth();
        }

        dragging = value;
    }

    @Override
    public SourcePanel createPanel(String name) {
        return new SourcePanel(this, name);
    }

    @Override
    public void initialize() {
        focus(null);
        panels.clear();

        initializeModulePanels();

        menu.initialize(panels);
    }

    private void initializeModulePanels() {
        for (ModuleCategory category : ModuleCategory.getCategories()) {
            List<IModule> modules = new ArrayList<>();
            for (IModule module : RusherHackAPI.getModuleManager().getFeatures()) {
                if (!module.isHidden() && module.getCategory() == category) {
                    modules.add(module);
                }
            }

            if (modules.isEmpty()) {
                continue;
            }

            modules.sort(Comparator.comparing(module -> module.getDisplayName().toLowerCase(Locale.ROOT)));
            SourcePanel panel = createPanel(category.getName());
            modules.forEach(panel::addItem);
            addPanel(panel);
        }
    }

    @Override
    public void setDefaultPositions() {
        menu.resetPosition();
        int columns = Math.max(1, (int) ((screenWidth() - 16) / (panelWidth() + 8)));
        int rows = Math.max(1, (int) Math.ceil(panels.size() / (double) columns));
        double cellHeight = Math.max(60, (screenHeight() - 52) / rows);

        for (int index = 0; index < panels.size(); index++) {
            SourcePanel panel = panels.get(index);
            int column = index % columns;
            int row = index / columns;
            panel.setX(8 + column * (panelWidth() + 8));
            panel.setY(28 + row * cellHeight);
            panel.bodyLimit(cellHeight - Vgui.TITLE_HEIGHT - 20);
        }

        positionsInitialized = true;
    }

    @Override
    public float getScale() {
        return super.getScale() * appliedScale;
    }

    @Override
    public void render(RenderContext context, double mouseX, double mouseY) {
        releaseInactiveDrag();

        if (!dragging) {
            appliedScale = Math.clamp(theme.scale.getValue(), 0.75f, 1.5f);
        }

        if (!positionsInitialized) {
            setDefaultPositions();
        }

        updateLayout();

        if (focused != null && panels.stream().noneMatch(panel -> isEnabled(panel) && panel.contains(focused))) {
            focus(null);
        }

        super.render(context, mouseX, mouseY);
    }

    private void updateLayout() {
        boolean window = windowLayout();
        if (window != windowLayoutApplied) {
            focus(null);
            menu.release();
            for (SourcePanel panel : panels) {
                panel.mouseReleased(0, 0, InputConstants.MOUSE_BUTTON_LEFT);
                panel.showPage(null);
            }

            windowLayoutApplied = window;
        }

        if (window) {
            menu.layout();
        } else {
            constrainPanels();
        }
    }

    private void releaseInactiveDrag() {
        boolean colorDragging = colorDialog != null && colorDialog.isDragging();
        if (!dragging && !colorDragging) {
            return;
        }

        if (!mc.mouseHandler.isLeftPressed()) {
            releaseMouse();

            if (colorDialog != null) {
                colorDialog.release();
            }
        }
    }

    private void constrainPanels() {
        int columns = Math.max(1, (int) ((screenWidth() - 16) / (panelWidth() + 8)));
        int rows = Math.max(1, (int) Math.ceil(panels.size() / (double) columns));
        double maxX = Math.max(0, screenWidth() - panelWidth());
        double maxY = Math.max(0, screenHeight() - Vgui.TITLE_HEIGHT);
        double bodyLimit = Math.max(60, (screenHeight() - 52) / rows) - Vgui.TITLE_HEIGHT - 20;

        for (SourcePanel panel : panels) {
            panel.setX(Math.clamp(panel.getX(), 0, maxX));
            panel.setY(Math.clamp(panel.getY(), 0, maxY));
            panel.bodyLimit(bodyLimit);
        }
    }

    @Override
    public void renderElements(RenderContext context, double mouseX, double mouseY) {
        var renderer = getRenderer();
        boolean building = renderer.isBuilding();

        if (!building) {
            renderer.begin(context.graphics(), getFontRenderer());
        }

        try {
            tooltip = "";
            renderBackground();
            renderPanels(context, mouseX, mouseY);
            renderChoicePopup(mouseX, mouseY);
            renderColorDialog(mouseX, mouseY);
            renderTooltip(mouseX, mouseY);
        } finally {
            if (!building) {
                renderer.end();
            }
        }
    }

    private void renderBackground() {
        var renderer = getRenderer();
        int dimAlpha = Math.round(theme.backgroundDim.getValue() * 255f / 100);
        int dimColor = ARGB.color(dimAlpha, theme.palette().dimTint());

        renderer.drawRectangle(0, 0, screenWidth(), screenHeight(), dimColor);
    }

    private void renderPanels(RenderContext context, double mouseX, double mouseY) {
        if (windowLayout()) {
            double menuMouseY = hasOpenOverlay() ? Double.NEGATIVE_INFINITY : mouseY;
            menu.render(context, mouseX, menuMouseY);
            return;
        }

        SourcePanel hoveredPanel = null;
        for (SourcePanel panel : panels) {
            if (!panel.isHidden() && panel.isHovered(mouseX, mouseY)) {
                hoveredPanel = panel;
            }
        }

        for (SourcePanel panel : panels) {
            if (panel.isHidden()) {
                continue;
            }

            boolean receivesHover = !hasOpenOverlay() && panel == hoveredPanel;
            double panelMouseY = receivesHover ? mouseY : Double.NEGATIVE_INFINITY;
            panel.render(context, mouseX, panelMouseY);
        }
    }

    private void renderChoicePopup(double mouseX, double mouseY) {
        if (popup == null) {
            return;
        }

        if (panels.stream().noneMatch(panel -> isEnabled(panel) && panel.exposes(popupOwner))) {
            closeChoice();
            return;
        }

        layoutChoice();
        popup.render(getRenderer(), getFontRenderer(), mouseX, mouseY, theme.menuColor(), theme.style());
    }

    private void renderColorDialog(double mouseX, double mouseY) {
        if (colorDialog == null) {
            return;
        }

        if (panels.stream().noneMatch(panel -> isEnabled(panel) && panel.exposes(colorOwner))) {
            closeColor();
            return;
        }

        colorDialog.layout(screenWidth(), screenHeight());
        colorDialog.render(getRenderer(), getFontRenderer(), mouseX, mouseY,
                theme.frameColor(), theme.inputColor(), theme.style());
    }

    private void renderTooltip(double mouseX, double mouseY) {
        if (!theme.tooltips.getValue() || hasOpenOverlay() || tooltip.isBlank()) {
            return;
        }

        var font = getFontRenderer();
        double width = Math.min(250, font.getStringWidth(tooltip) + 12);
        int lineCount = font.splitString(tooltip, width - 12).size();
        double height = lineCount * (font.getFontHeight() + 2) + 8;
        double maxX = Math.max(2, screenWidth() - width - 2);
        double maxY = Math.max(2, screenHeight() - height - 2);
        double x = Math.clamp(mouseX + 12, 2, maxX);
        double y = Math.clamp(mouseY + 15, 2, maxY);

        boolean vgui2 = theme.style() == VguiStyle.VGUI2;
        int fill = vgui2 ? theme.accent() : theme.inputColor();
        int textColor = vgui2 ? theme.palette().selectionText() : theme.palette().text();
        theme.style().bevel(getRenderer(), x, y, width, height, fill, false);
        font.drawWrappedText(tooltip, x + 6, y + 4, textColor, false, width - 12, 2);
    }

    @Override
    protected boolean consumeMouseClick(double mouseX, double mouseY, int button) {
        if (colorDialog != null) {
            colorDialog.click(mouseX, mouseY, button);

            if (!colorDialog.isOpen()) {
                closeColor();
            }

            return true;
        }

        if (popup != null) {
            popup.click(mouseX, mouseY, button);
            closeChoice();

            return true;
        }

        if (focused instanceof KeyRow key && key.captureMouse(button)) {
            return true;
        }

        if (focused != null && !focused.isHovered(mouseX, mouseY)) {
            focus(null);
        }

        return windowLayout() ? menu.click(mouseX, mouseY, button) : super.consumeMouseClick(mouseX, mouseY, button);
    }

    @Override
    protected boolean consumeMouseScroll(double mouseX, double mouseY, double delta) {
        if (colorDialog != null) {
            if (colorDialog.contains(mouseX, mouseY)) {
                colorDialog.scroll(delta);
            }

            return true;
        }

        if (popup != null) {
            if (popup.contains(mouseX, mouseY)) {
                popup.scroll(delta);
            } else {
                closeChoice();
            }

            return true;
        }

        return windowLayout() ? menu.scroll(mouseX, mouseY, delta) : super.consumeMouseScroll(mouseX, mouseY, delta);
    }

    @Override
    public boolean keyTyped(int key, int keycode, int modifiers) {
        if (colorDialog != null) {
            colorDialog.key(key, keycode, modifiers);

            if (!colorDialog.isOpen()) {
                closeColor();
            }

            return true;
        }

        if (popup != null) {
            popup.key(key);

            if (!popup.isOpen()) {
                closeChoice();
            }

            return true;
        }

        if (focused != null && focused.keyTyped(key, keycode, modifiers)) {
            return true;
        }

        if (windowLayout() && menu.key(key, modifiers)) {
            return true;
        }

        if (key == InputConstants.KEY_ESCAPE) {
            releaseMouse();
            focus(null);
        }

        return false;
    }

    @Override
    public boolean charTyped(char character) {
        if (colorDialog != null) {
            colorDialog.character(character);

            return true;
        }

        if (popup != null) {
            return true;
        }

        return focused != null && focused.charTyped(character);
    }

    @Override
    protected void consumeMouseMove(double mouseX, double mouseY) {
        if (windowLayout()) {
            menu.move(mouseX, mouseY);
        } else {
            super.consumeMouseMove(mouseX, mouseY);
        }
    }

    @Override
    protected void consumeMouseRelease(double mouseX, double mouseY, int button) {
        if (button == InputConstants.MOUSE_BUTTON_LEFT) {
            menu.release();
        }

        if (colorDialog != null && button == InputConstants.MOUSE_BUTTON_LEFT) {
            colorDialog.release();
        }

        super.consumeMouseRelease(mouseX, mouseY, button);
    }

    @Override
    public JsonElement serialize() {
        var json = super.serialize().getAsJsonArray();
        json.add(menu.serialize());

        return json;
    }

    @Override
    public boolean deserialize(JsonElement json) {
        if (!super.deserialize(json)) {
            return false;
        }

        for (JsonElement entry : json.getAsJsonArray()) {
            if (entry instanceof JsonObject object && object.has("name")
                    && SourceMenu.CONFIG_NAME.equals(object.get("name").getAsString())) {
                menu.deserialize(object);
                break;
            }
        }

        return true;
    }
}
