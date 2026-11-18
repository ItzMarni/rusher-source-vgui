package me.marni.sourcegui.panel;

import com.mojang.blaze3d.platform.InputConstants;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import me.marni.sourcegui.panel.row.Row;
import me.marni.sourcegui.render.ScrollTrack;
import me.marni.sourcegui.render.Vgui;
import me.marni.sourcegui.render.VguiStyle;
import me.marni.sourcegui.render.WindowChrome;

import org.rusherhack.client.api.render.RenderContext;
import org.rusherhack.client.api.ui.panel.PanelBase;
import org.rusherhack.core.feature.IFeature;
import org.rusherhack.core.interfaces.IDraggable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

public final class SourcePanel extends PanelBase<Row> implements IDraggable {
    public static final int WIDTH = 180;
    private static final int FOOTER = 12;

    private final SourcePanels source;
    private final List<Row> visibleRows = new ArrayList<>();
    private final List<SettingsSection> settingsSections = new ArrayList<>();

    private boolean collapsed;
    private boolean dragging;
    private boolean draggingScroll;
    private double scrollDragOffset;
    private double dragX;
    private double dragY;
    private double scroll;
    private double pageScroll;
    private PageBounds page;
    private double contentHeight;
    private double bodyLimit = 280;

    SourcePanel(SourcePanels source, String name) {
        super(source, name);
        this.source = source;
    }

    public SourcePanels handler() {
        return source;
    }

    public void bodyLimit(double height) {
        bodyLimit = Math.max(Row.HEIGHT, height);
    }

    record PageBounds(double x, double y, double width, double height) {}

    void showPage(PageBounds bounds) {
        page = bounds;
    }

    private double contentX() {
        return page == null ? getX() + 4 : page.x();
    }

    private double contentY() {
        return page == null ? getY() + Vgui.TITLE_HEIGHT + 2 : page.y();
    }

    private double contentWidth() {
        return page == null ? getWidth() - 8 : page.width();
    }

    private double scrollOffset() {
        return page == null ? scroll : pageScroll;
    }

    private void scrollTo(double value) {
        double offset = Math.clamp(value, 0, Math.max(0, contentHeight - bodyHeight()));
        if (page == null) {
            scroll = offset;
        } else {
            pageScroll = offset;
        }
    }

    @Override
    public Row createFeatureItem(IFeature feature) {
        return Settings.feature(this, feature);
    }

    private void flatten(Row row) {
        if (!row.isVisible()) {
            return;
        }

        visibleRows.add(row);

        if (row.isExpanded()) {
            for (Row child : row.getSubItemList()) {
                flatten(child);
            }
        }
    }

    private void layout() {
        visibleRows.clear();
        settingsSections.clear();

        for (Row row : items) {
            flatten(row);
        }

        contentHeight = visibleRows.stream().mapToDouble(row -> row.getHeight(false)).sum();

        for (Row row : items) {
            if (hasProperties(row)) {
                contentHeight += settingsHeader() + settingsFooter();
            }
        }

        double viewportHeight = bodyHeight();
        scrollTo(scrollOffset());

        double rowY = contentY() - scrollOffset();
        double rowWidth = contentWidth();
        if (contentHeight > viewportHeight) {
            rowWidth -= scrollWidth() + 2;
        }

        for (Row row : items) {
            if (!row.isVisible()) {
                continue;
            }

            row.bounds(contentX(), rowY, rowWidth);
            rowY += row.getHeight(false);

            if (hasProperties(row)) {
                double groupTop = rowY + 2;
                rowY += settingsHeader();

                for (Row child : row.getSubItemList()) {
                    rowY = place(child, contentX() + 6, rowY, rowWidth - 12);
                }

                rowY += settingsFooter();
                double groupHeight = rowY - groupTop - 2;
                settingsSections.add(new SettingsSection(contentX() + 4, groupTop, rowWidth - 8, groupHeight));
            }
        }
    }

    private int settingsHeader() {
        return source.theme().style() == VguiStyle.VGUI2 ? 16 : 20;
    }

    private int settingsFooter() {
        return source.theme().style() == VguiStyle.VGUI2 ? 4 : 6;
    }

    private boolean hasProperties(Row row) {
        return row.isVisible() && row.isExpanded() && row.getSubItemList().stream().anyMatch(Row::isVisible);
    }

    private double place(Row row, double x, double y, double width) {
        if (!row.isVisible()) {
            return y;
        }

        row.bounds(x, y, width);
        y += row.getHeight(false);

        if (row.isExpanded()) {
            for (Row child : row.getSubItemList()) {
                y = place(child, x, y, width);
            }
        }

        return y;
    }

    private record SettingsSection(double x, double y, double width, double height) {}

    private double bodyHeight() {
        if (page != null) {
            return page.height();
        }

        double available = source.screenHeight() - getY() - Vgui.TITLE_HEIGHT - footerHeight() - 8;

        return Math.min(contentHeight, Math.clamp(available, Row.HEIGHT, bodyLimit));
    }

    private double footerHeight() {
        return source.theme().itemCounts.getValue() ? FOOTER : 0;
    }

    @Override
    public void render(RenderContext context, double mouseX, double mouseY) {
        layout();

        if (page != null) {
            renderBody(context, mouseX, mouseY);
            renderScrollbar();
            return;
        }

        renderTitle(mouseX, mouseY);

        if (collapsed) {
            return;
        }

        renderBody(context, mouseX, mouseY);
        renderScrollbar();
        renderItemCount();
    }

    private void renderTitle(double mouseX, double mouseY) {
        var renderer = getRenderer();
        var style = source.theme().style();
        double x = getX();
        double y = getY();
        var chrome = new WindowChrome(x, y, getWidth(), getHeight());
        boolean buttonHovered = chrome.overButton(0, mouseX, mouseY);

        style.frame(renderer, x, y, getWidth(), getHeight(), source.theme().frameColor());
        Vgui.text(getFontRenderer(), getDisplayName(), x + 7, y + 2, getWidth() - 30, 16, Vgui.TITLE_TEXT);
        style.minimize(renderer, chrome.buttonX(0), chrome.buttonY(), collapsed, buttonHovered);
    }

    private void renderBody(RenderContext context, double mouseX, double mouseY) {
        var renderer = getRenderer();
        var style = source.theme().style();
        double x = getX();
        double y = getY() + Vgui.TITLE_HEIGHT;
        double height = bodyHeight();
        double rowMouseY = bodyHovered(mouseX, mouseY) ? mouseY : Double.NEGATIVE_INFINITY;

        if (page == null) {
            style.contentPanel(renderer, x + 3, y, getWidth() - 6, height + 4, source.theme().inputColor(), true);
        }

        renderer.scissorBox(contentX(), contentY(), contentWidth(), height);
        try {
            for (SettingsSection section : settingsSections) {
                style.settingsGroup(renderer, getFontRenderer(), section.x(), section.y(), section.width(), section.height());
            }

            for (Row row : visibleRows) {
                row.render(context, mouseX, rowMouseY);
            }
        } finally {
            renderer.popScissorBox();
        }
    }

    private double scrollWidth() {
        return source.theme().style() == VguiStyle.VGUI2 ? 11 : 8;
    }

    private ScrollTrack scrollbar() {
        double width = scrollWidth();
        return new ScrollTrack(contentX() + contentWidth() - width, contentY(), width,
                bodyHeight(), source.theme().style(), source.pixelGrid());
    }

    private void renderScrollbar() {
        if (contentHeight > bodyHeight()) {
            scrollbar().render(getRenderer(), bodyHeight(), contentHeight, scrollOffset());
        }
    }

    private void renderItemCount() {
        if (!source.theme().itemCounts.getValue()) {
            return;
        }

        double x = getX() + 6;
        double y = getY() + getHeight() - FOOTER - 1;
        Vgui.text(getFontRenderer(), items.size() + " items", x, y, getWidth() - 12, FOOTER, source.theme().palette().muted());
    }

    private boolean bodyHovered(double mouseX, double mouseY) {
        return (page != null || !collapsed) && Vgui.contains(mouseX, mouseY, contentX(), contentY(), contentWidth(), bodyHeight());
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        layout();

        boolean hovered = page == null ? isHovered(mouseX, mouseY) : bodyHovered(mouseX, mouseY);
        if (!hovered) {
            return false;
        }

        if (page == null && mouseY < getY() + Vgui.TITLE_HEIGHT) {
            var chrome = new WindowChrome(getX(), getY(), getWidth(), getHeight());

            if (button == InputConstants.MOUSE_BUTTON_RIGHT || (button == InputConstants.MOUSE_BUTTON_LEFT && chrome.overButton(0, mouseX, mouseY))) {
                collapsed = !collapsed;
                source.focus(null);
            } else if (button == InputConstants.MOUSE_BUTTON_LEFT) {
                dragging = true;
                dragX = mouseX - getX();
                dragY = mouseY - getY();
            }

            return true;
        }

        if (bodyHovered(mouseX, mouseY)) {
            if (button == InputConstants.MOUSE_BUTTON_LEFT && contentHeight > bodyHeight() && scrollbar().contains(mouseX, mouseY)) {
                var scrollbar = scrollbar();
                var thumb = scrollbar.thumb(bodyHeight(), contentHeight, scrollOffset());
                int arrow = scrollbar.arrowAt(mouseY);

                if (arrow != 0) {
                    scrollTo(scrollOffset() + arrow * Row.HEIGHT);
                } else if (mouseY >= thumb.y() && mouseY < thumb.y() + thumb.height()) {
                    draggingScroll = true;
                    scrollDragOffset = mouseY - thumb.y();
                } else {
                    scrollTo(scrollOffset() + Math.copySign(bodyHeight() * 0.8, mouseY - thumb.y()));
                }

                return true;
            }

            for (Row row : visibleRows) {
                if (row.mouseClicked(mouseX, mouseY, button)) {
                    return true;
                }
            }
        }

        return true;
    }

    @Override
    public boolean isHovered(double mouseX, double mouseY) {
        return Vgui.contains(mouseX, mouseY, getX(), getY(), getWidth(), getHeight());
    }

    @Override
    public boolean isDragging() {
        return dragging || draggingScroll;
    }

    @Override
    public void mouseMoved(double mouseX, double mouseY) {
        if (draggingScroll) {
            scrollTo(scrollbar().offsetAt(mouseY, scrollDragOffset, bodyHeight(), contentHeight));

            return;
        }

        if (!dragging || page != null) {
            return;
        }

        setX(Math.clamp(mouseX - dragX, 0, Math.max(0, source.screenWidth() - getWidth())));
        setY(Math.clamp(mouseY - dragY, 0, Math.max(0, source.screenHeight() - Vgui.TITLE_HEIGHT)));
    }

    @Override
    public void mouseReleased(double mouseX, double mouseY, int button) {
        dragging = false;
        draggingScroll = false;

        for (Row row : items) {
            visit(row, Row::release);
        }
    }

    private void visit(Row row, Consumer<Row> action) {
        action.accept(row);

        for (Row child : row.getSubItemList()) {
            visit(child, action);
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (!bodyHovered(mouseX, mouseY)) {
            return false;
        }

        scrollTo(scrollOffset() - delta * Row.HEIGHT * 2);

        return true;
    }

    boolean contains(Row target) {
        return !isHidden() && (page != null || !collapsed) && visibleRows.contains(target);
    }

    boolean exposes(Row target) {
        return contains(target) && target.intersects(contentX(), contentY(), contentWidth(), bodyHeight());
    }

    @Override
    public boolean keyTyped(int key, int keycode, int modifiers) {
        return false;
    }

    @Override
    public boolean charTyped(char character) {
        return false;
    }

    @Override
    public double getWidth() {
        return source.panelWidth();
    }

    @Override
    public double getHeight() {
        return Vgui.TITLE_HEIGHT + (collapsed ? 0 : bodyHeight() + footerHeight() + 4);
    }

    @Override
    public JsonElement serialize() {
        JsonObject json = super.serialize().getAsJsonObject();
        json.addProperty("collapsed", collapsed);
        json.addProperty("scroll", scroll);
        json.addProperty("pageScroll", pageScroll);
        JsonArray expanded = new JsonArray();

        for (Row root : items) {
            visit(root, row -> {
                if (row.isExpanded()) {
                    expanded.add(row.stateKey());
                }
            });
        }

        json.add("expanded", expanded);

        return json;
    }

    @Override
    public boolean deserialize(JsonElement element) {
        if (!super.deserialize(element)) {
            return false;
        }

        JsonObject json = element.getAsJsonObject();

        if (json.has("collapsed")) {
            collapsed = json.get("collapsed").getAsBoolean();
        }

        if (json.has("scroll")) {
            scroll = json.get("scroll").getAsDouble();
        }

        if (json.has("pageScroll")) {
            pageScroll = json.get("pageScroll").getAsDouble();
        }

        if (json.has("expanded")) {
            Set<String> expanded = new HashSet<>();

            for (JsonElement key : json.getAsJsonArray("expanded")) {
                expanded.add(key.getAsString());
            }

            for (Row root : items) {
                visit(root, row -> row.setExpanded(expanded.contains(row.stateKey())));
            }
        }

        return true;
    }
}
