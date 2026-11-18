package me.marni.sourcegui.panel;

import com.google.gson.JsonObject;
import com.mojang.blaze3d.platform.InputConstants;

import me.marni.sourcegui.render.SourceIcon;
import me.marni.sourcegui.render.Vgui;
import me.marni.sourcegui.render.VguiStyle;
import me.marni.sourcegui.render.WindowChrome;

import net.minecraft.client.input.KeyEvent;

import org.rusherhack.client.api.render.RenderContext;

import java.util.ArrayList;
import java.util.List;

final class SourceMenu {
    static final String CONFIG_NAME = "source_vgui_options_window";

    private static final int MARGIN = 6;
    private static final int PAGE_PADDING = 18;
    private static final int FOOTER_HEIGHT = 34;
    private static final int CLOSE_WIDTH = 64;
    private static final int CLOSE_HEIGHT = 18;
    private static final int TAB_SCROLL_BUTTON = 14;

    private final SourcePanels source;
    private final List<SourcePanel> categories = new ArrayList<>();
    private final List<Tab> tabs = new ArrayList<>();

    private SourcePanel active;
    private double x = Double.NaN;
    private double y = Double.NaN;
    private double width;
    private double height;
    private double preferredWidth = 480;
    private double preferredHeight = 380;
    private double pageTop;
    private double tabLeft;
    private double tabRight;
    private double tabTop;
    private double tabHeight;
    private double tabContentWidth;
    private double tabScroll;
    private double lastTabViewportWidth;
    private boolean revealActiveTab = true;
    private boolean tabsOverflow;
    private boolean moving;
    private boolean resizing;
    private double dragX;
    private double dragY;

    private record Tab(SourcePanel panel, double x, double y, double width, double height) {
        boolean contains(double mouseX, double mouseY) {
            return Vgui.contains(mouseX, mouseY, x, y, width, height);
        }
    }

    SourceMenu(SourcePanels source) {
        this.source = source;
    }

    void initialize(List<SourcePanel> panels) {
        categories.clear();
        categories.addAll(panels);
        active = null;
        tabScroll = 0;
        revealActiveTab = true;
    }

    void resetPosition() {
        x = Double.NaN;
        y = Double.NaN;
        preferredWidth = 480;
        preferredHeight = 380;
        revealActiveTab = true;
    }

    boolean contains(double mouseX, double mouseY) {
        return Vgui.contains(mouseX, mouseY, x, y, width, height);
    }

    boolean isActive(SourcePanel panel) {
        return panel == active && !panel.isHidden();
    }

    private double titleHeight() {
        return Math.max(24, source.getFontRenderer().getFontHeight() + 14);
    }

    void layout() {
        width = Math.min(preferredWidth, Math.max(80, source.screenWidth() - 16));
        height = Math.min(preferredHeight, Math.max(100, source.screenHeight() - 16));

        if (!Double.isFinite(x) || !Double.isFinite(y)) {
            x = (source.screenWidth() - width) / 2;
            y = (source.screenHeight() - height) / 2;
        }

        x = Math.clamp(x, 0, Math.max(0, source.screenWidth() - width));
        y = Math.clamp(y, 0, Math.max(0, source.screenHeight() - height));

        if (active == null || active.isHidden()) {
            active = categories.stream().filter(panel -> !panel.isHidden()).findFirst().orElse(null);
            revealActiveTab = true;
        }

        layoutTabs();
        double topPadding = source.theme().style() == VguiStyle.VGUI2 ? 10 : PAGE_PADDING;
        double pageHeight = Math.max(1, y + height - FOOTER_HEIGHT - pageTop - 6);
        var bounds = new SourcePanel.PageBounds(x + MARGIN + PAGE_PADDING, pageTop + topPadding,
                Math.max(1, width - (MARGIN + PAGE_PADDING) * 2), Math.max(1, pageHeight - topPadding - PAGE_PADDING));

        for (SourcePanel panel : categories) {
            panel.showPage(panel == active ? bounds : null);
        }
    }

    private void layoutTabs() {
        if (source.theme().style() == VguiStyle.CLASSIC) {
            layoutClassicTabs();
            return;
        }

        tabs.clear();
        tabLeft = x + MARGIN;
        tabRight = x + width - MARGIN;
        tabTop = y + titleHeight();
        tabHeight = source.theme().style().tabHeight(source.getFontRenderer());
        double tabGap = source.theme().style().tabGap(source.pixelGrid());
        double offset = 0;
        Tab selected = null;
        for (SourcePanel panel : categories) {
            if (panel.isHidden()) {
                continue;
            }

            double tabWidth = tabWidth(panel);
            Tab tab = new Tab(panel, offset, tabTop, tabWidth, tabHeight);
            tabs.add(tab);
            if (panel == active) {
                selected = tab;
            }

            offset += tabWidth + tabGap;
        }

        tabContentWidth = Math.max(0, offset - tabGap);
        tabsOverflow = tabContentWidth > tabRight - tabLeft;
        if (tabsOverflow) {
            tabRight -= TAB_SCROLL_BUTTON * 2 + 3;
        }

        double viewportWidth = tabRight - tabLeft;
        if (viewportWidth != lastTabViewportWidth) {
            revealActiveTab = true;
            lastTabViewportWidth = viewportWidth;
        }

        // Only selection and resize should scroll the active tab into view.
        if (revealActiveTab && selected != null) {
            tabScroll = Math.min(tabScroll, selected.x());
            tabScroll = Math.max(tabScroll, selected.x() + selected.width() - viewportWidth);
        }

        tabScroll = Math.clamp(tabScroll, 0, Math.max(0, tabContentWidth - viewportWidth));
        revealActiveTab = false;
        tabs.replaceAll(tab -> new Tab(tab.panel(), tabLeft + tab.x() - tabScroll, tab.y(), tab.width(), tab.height()));

        pageTop = tabTop + tabHeight - source.pixelGrid().units(1);
    }

    private double tabWidth(SourcePanel panel) {
        return source.theme().style().tabWidth(source.getFontRenderer(), panel.getDisplayName(), source.pixelGrid());
    }

    private void layoutClassicTabs() {
        tabs.clear();
        double left = x + MARGIN;
        double right = x + width - MARGIN;
        double tabX = left;
        double tabY = y + titleHeight();
        double tabHeight = Math.max(18, source.getFontRenderer().getFontHeight() + 8);

        for (SourcePanel panel : categories) {
            if (panel.isHidden()) {
                continue;
            }

            double labelWidth = source.getFontRenderer().getStringWidth(panel.getDisplayName()) + 18;
            double tabWidth = Math.min(labelWidth, right - left);
            if (tabX > left && tabX + tabWidth > right) {
                tabX = left;
                tabY += tabHeight + 2;
            }

            tabs.add(new Tab(panel, tabX, tabY, tabWidth, tabHeight));
            tabX += tabWidth + 1;
        }

        // Keep the selected tab next to its page when categories wrap to another row.
        double lastRow = tabY;
        Tab selected = tabs.stream().filter(tab -> tab.panel() == active).findFirst().orElse(null);
        if (selected != null && selected.y() != lastRow) {
            double selectedRow = selected.y();
            tabs.replaceAll(tab -> {
                double row = tab.y();
                if (row == selectedRow) {
                    row = lastRow;
                } else if (row == lastRow) {
                    row = selectedRow;
                }

                return new Tab(tab.panel(), tab.x(), row, tab.width(), tab.height());
            });
        }

        pageTop = lastRow + tabHeight - 1;
    }

    void render(RenderContext context, double mouseX, double mouseY) {
        var theme = source.theme();
        var renderer = source.getRenderer();
        var font = source.getFontRenderer();
        var style = theme.style();
        var chrome = new WindowChrome(x, y, width, height);

        style.frame(renderer, x, y, width, height, theme.frameColor());
        Vgui.text(font, "OPTIONS", x + MARGIN + 6, y + 2, chrome.titleWidth(1) - MARGIN - 6, titleHeight() - 4, Vgui.TITLE_TEXT);
        style.close(renderer, chrome.buttonX(0), chrome.buttonY(), chrome.overButton(0, mouseX, mouseY));

        Tab selected = tabs.stream().filter(tab -> tab.panel() == active).findFirst().orElse(null);
        renderPageBorder(selected);
        renderTabs(selected, mouseX, mouseY);

        if (active != null) {
            active.render(context, mouseX, mouseY);
        }

        renderFooter(mouseX, mouseY);
        style.resizeGrip(renderer, x + width - 3, y + height - 3);
    }

    private void renderPageBorder(Tab selected) {
        var theme = source.theme();
        var style = theme.style();
        double edge = style == VguiStyle.VGUI2 ? source.pixelGrid().units(1) : 1;
        double gapX = selected == null ? x + MARGIN : selected.x() + edge;
        double gapEnd = selected == null ? gapX : selected.x() + selected.width() - edge;
        if (style == VguiStyle.VGUI2) {
            gapX = Math.clamp(gapX, tabLeft, tabRight);
            gapEnd = Math.clamp(gapEnd, gapX, tabRight);
        }

        double pageHeight = Math.max(1, y + height - FOOTER_HEIGHT - pageTop);
        style.tabPage(source.getRenderer(), x + MARGIN, pageTop, width - MARGIN * 2,
                pageHeight, theme.frameColor(), gapX, gapEnd - gapX, source.pixelGrid());
    }

    private void renderFooter(double mouseX, double mouseY) {
        var theme = source.theme();
        var style = theme.style();
        var renderer = source.getRenderer();
        var font = source.getFontRenderer();
        double closeX = x + width - MARGIN - CLOSE_WIDTH;
        double closeY = y + height - 9 - CLOSE_HEIGHT;
        boolean closeHovered = Vgui.contains(mouseX, mouseY, closeX, closeY, CLOSE_WIDTH, CLOSE_HEIGHT);
        style.button(renderer, closeX, closeY, CLOSE_WIDTH, CLOSE_HEIGHT, false);
        Vgui.centered(font, "OK", closeX, closeY, CLOSE_WIDTH, CLOSE_HEIGHT, closeHovered ? Vgui.TITLE_TEXT : theme.palette().text());
        if (active != null && theme.itemCounts.getValue()) {
            String count = active.getItemList().size() + " items";
            Vgui.text(font, count, x + MARGIN + 6, closeY, width - MARGIN * 2 - CLOSE_WIDTH - 8,
                    CLOSE_HEIGHT, theme.palette().muted());
        }
    }

    private void renderTabs(Tab selected, double mouseX, double mouseY) {
        boolean vgui2 = source.theme().style() == VguiStyle.VGUI2;
        var renderer = source.getRenderer();
        if (vgui2) {
            renderer.scissorBox(tabLeft, tabTop, tabRight - tabLeft, tabHeight);
        }

        try {
            for (Tab tab : tabs) {
                if (tab != selected) {
                    renderTab(tab, false);
                }
            }

            if (selected != null) {
                renderTab(selected, true);
            }
        } finally {
            if (vgui2) {
                renderer.popScissorBox();
            }
        }

        if (vgui2 && tabsOverflow) {
            renderTabScrollButton(-1, mouseX, mouseY);
            renderTabScrollButton(1, mouseX, mouseY);
        }
    }

    private void renderTab(Tab tab, boolean selected) {
        var style = source.theme().style();
        double inactiveInset = style == VguiStyle.VGUI2 ? source.pixelGrid().units(2) : 2;
        double inset = selected ? 0 : inactiveInset;
        style.tab(source.getRenderer(), source.getFontRenderer(), tab.panel().getDisplayName(),
                tab.x(), tab.y() + inset, tab.width(), tab.height() - inset, selected, source.pixelGrid());
    }

    private double tabScrollButtonX(int direction) {
        return tabRight + 2 + (direction > 0 ? TAB_SCROLL_BUTTON + 1 : 0);
    }

    private boolean overTabScrollButton(int direction, double mouseX, double mouseY) {
        return Vgui.contains(mouseX, mouseY, tabScrollButtonX(direction), tabTop + 2, TAB_SCROLL_BUTTON, tabHeight - 2);
    }

    private void renderTabScrollButton(int direction, double mouseX, double mouseY) {
        var style = source.theme().style();
        double buttonX = tabScrollButtonX(direction);
        double buttonY = tabTop + 2;
        double buttonHeight = tabHeight - 2;
        style.button(source.getRenderer(), buttonX, buttonY, TAB_SCROLL_BUTTON, buttonHeight, false);
        SourceIcon arrow = direction < 0 ? SourceIcon.ARROW_LEFT : SourceIcon.ARROW_RIGHT;
        arrow.draw(source.getRenderer(), buttonX + (TAB_SCROLL_BUTTON - 11) / 2.0,
                buttonY + (buttonHeight - 11) / 2, 11, 11, overTabScrollButton(direction, mouseX, mouseY), style.palette());
    }

    private boolean overTabStrip(double mouseX, double mouseY) {
        return Vgui.contains(mouseX, mouseY, tabLeft, tabTop, width - MARGIN * 2, tabHeight);
    }

    private void scrollTabs(double delta) {
        tabScroll = Math.clamp(tabScroll + delta, 0, Math.max(0, tabContentWidth - (tabRight - tabLeft)));
        layoutTabs();
    }

    boolean click(double mouseX, double mouseY, int button) {
        layout();
        if (!Vgui.contains(mouseX, mouseY, x, y, width, height)) {
            return false;
        }

        var chrome = new WindowChrome(x, y, width, height);
        double closeX = x + width - MARGIN - CLOSE_WIDTH;
        double closeY = y + height - 9 - CLOSE_HEIGHT;
        boolean closeClicked = chrome.overButton(0, mouseX, mouseY)
                || Vgui.contains(mouseX, mouseY, closeX, closeY, CLOSE_WIDTH, CLOSE_HEIGHT);

        if (button == InputConstants.MOUSE_BUTTON_LEFT && closeClicked) {
            source.closeMenu();
            return true;
        }

        if (button == InputConstants.MOUSE_BUTTON_LEFT && chrome.overResizeGrip(mouseX, mouseY)) {
            resizing = true;
            dragX = mouseX - x - width;
            dragY = mouseY - y - height;
            source.dragging(true);
            return true;
        }

        if (button == InputConstants.MOUSE_BUTTON_LEFT && mouseY < y + titleHeight()) {
            moving = true;
            dragX = mouseX - x;
            dragY = mouseY - y;
            source.dragging(true);
            return true;
        }

        if (source.theme().style() == VguiStyle.VGUI2 && overTabStrip(mouseX, mouseY)) {
            if (button == InputConstants.MOUSE_BUTTON_LEFT && tabsOverflow) {
                for (int direction : new int[]{-1, 1}) {
                    if (overTabScrollButton(direction, mouseX, mouseY)) {
                        scrollTabs(direction * (tabRight - tabLeft) / 2);
                        return true;
                    }
                }
            }

            if (mouseX >= tabRight) {
                return true;
            }
        }

        boolean overTabs = source.theme().style() == VguiStyle.CLASSIC
                || Vgui.contains(mouseX, mouseY, tabLeft, tabTop, tabRight - tabLeft, tabHeight);
        if (overTabs) {
            for (Tab tab : tabs) {
                if (button == InputConstants.MOUSE_BUTTON_LEFT && tab.contains(mouseX, mouseY)) {
                    select(tab.panel());
                    return true;
                }
            }
        }

        if (active != null) {
            active.mouseClicked(mouseX, mouseY, button);
        }

        return true;
    }

    private void select(SourcePanel panel) {
        if (active == panel) {
            return;
        }

        source.focus(null);
        if (active != null) {
            active.mouseReleased(0, 0, InputConstants.MOUSE_BUTTON_LEFT);
        }

        active = panel;
        revealActiveTab = true;
        layout();
    }

    void move(double mouseX, double mouseY) {
        if (moving) {
            x = mouseX - dragX;
            y = mouseY - dragY;
            layout();
        } else if (resizing) {
            preferredWidth = Math.max(300, mouseX - x - dragX);
            preferredHeight = Math.max(220, mouseY - y - dragY);
            layout();
        } else if (active != null) {
            active.mouseMoved(mouseX, mouseY);
        }
    }

    void release() {
        if (moving || resizing) {
            source.dragging(false);
        }

        moving = false;
        resizing = false;
    }

    boolean scroll(double mouseX, double mouseY, double delta) {
        if (source.theme().style() == VguiStyle.VGUI2 && overTabStrip(mouseX, mouseY)) {
            scrollTabs(-delta * 40);
            return true;
        }

        return active != null && active.mouseScrolled(mouseX, mouseY, delta);
    }

    boolean key(int key, int modifiers) {
        KeyEvent event = new KeyEvent(key, 0, modifiers);
        if (key != InputConstants.KEY_TAB || !event.hasControlDown() || tabs.isEmpty()) {
            return false;
        }

        int current = 0;
        for (int index = 0; index < tabs.size(); index++) {
            if (tabs.get(index).panel() == active) {
                current = index;
                break;
            }
        }

        int direction = event.hasShiftDown() ? -1 : 1;
        select(tabs.get(Math.floorMod(current + direction, tabs.size())).panel());
        return true;
    }

    JsonObject serialize() {
        JsonObject json = new JsonObject();
        json.addProperty("name", CONFIG_NAME);
        if (Double.isFinite(x) && Double.isFinite(y)) {
            json.addProperty("x", x);
            json.addProperty("y", y);
        }

        json.addProperty("width", preferredWidth);
        json.addProperty("height", preferredHeight);
        if (active != null) {
            json.addProperty("category", active.getName());
        }

        return json;
    }

    void deserialize(JsonObject json) {
        if (json.has("x") && json.has("y")) {
            x = json.get("x").getAsDouble();
            y = json.get("y").getAsDouble();
        }

        if (json.has("width") && json.has("height")) {
            double savedWidth = json.get("width").getAsDouble();
            double savedHeight = json.get("height").getAsDouble();
            preferredWidth = Double.isFinite(savedWidth) ? Math.max(300, savedWidth) : 480;
            preferredHeight = Double.isFinite(savedHeight) ? Math.max(220, savedHeight) : 380;
        }

        if (json.has("category")) {
            String category = json.get("category").getAsString();
            active = categories.stream().filter(panel -> panel.getName().equalsIgnoreCase(category)).findFirst().orElse(null);
            revealActiveTab = true;
        }
    }
}
