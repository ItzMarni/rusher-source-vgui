package me.marni.sourcegui.window;

import com.mojang.blaze3d.platform.InputConstants;

import me.marni.sourcegui.render.ScrollTrack;
import me.marni.sourcegui.render.Vgui;
import me.marni.sourcegui.render.VguiStyle;

import org.rusherhack.client.api.ui.window.WindowViewHandlerBase;
import org.rusherhack.client.api.ui.window.view.ListView;
import org.rusherhack.client.api.ui.window.view.RichTextView;
import org.rusherhack.client.api.ui.window.view.ScrollableView;
import org.rusherhack.client.api.ui.window.view.TabbedView;
import org.rusherhack.client.api.ui.window.view.WindowView;

public final class SourceViews extends WindowViewHandlerBase {
    private static final int COLUMN_HEIGHT = 16;
    private static final int SCROLL_WIDTH = 10;

    private final SourceWindows windows;

    SourceViews(SourceWindows windows) {
        super(windows);
        this.windows = windows;
    }

    @Override
    public void handleRenderViewContent(WindowView view, double mouseX, double mouseY) {
        if (view instanceof TabbedView tabs) {
            renderTabs(tabs, mouseX, mouseY);
        } else if (view instanceof ListView<?> list) {
            renderList(list, mouseX, mouseY);
        } else if (view instanceof ScrollableView scroll) {
            renderScroll(scroll, mouseX, mouseY);
        } else {
            super.handleRenderViewContent(view, mouseX, mouseY);
        }
    }

    private double tabWidth(TabbedView tabs, WindowView tab) {
        return windows.theme().style().tabWidth(tabs.getFontRenderer(), tab.getDisplayName(), windows.pixelGrid());
    }

    private void renderTabs(TabbedView tabs, double mouseX, double mouseY) {
        var style = windows.theme().style();
        var choices = tabs.getTabs();
        var grid = windows.pixelGrid();
        double edge = style == VguiStyle.VGUI2 ? grid.units(1) : 1;
        double tabHeight = style.tabHeight(tabs.getFontRenderer());
        double tabGap = style.tabGap(grid);

        if (tabs.getActiveTabView() == null && !choices.isEmpty()) {
            tabs.setActiveTabView(choices.getFirst());
        }

        double gapX = tabs.getX();
        double gapWidth = 0;
        for (WindowView tab : choices) {
            if (tab == tabs.getActiveTabView()) {
                gapX += edge;
                gapWidth = tabWidth(tabs, tab) - edge * 2;
                break;
            }

            gapX += tabWidth(tabs, tab) + tabGap;
        }

        style.tabPage(tabs.getRenderer(), tabs.getX(), tabs.getY() + tabHeight - edge, tabs.getWidth(),
                Math.max(0, tabs.getTabViewHeight() - tabHeight + edge), style.palette().panel(), gapX, gapWidth, grid);
        double x = tabs.getX();
        double activeX = x;

        for (WindowView tab : choices) {
            double width = tabWidth(tabs, tab);
            boolean active = tabs.getActiveTabView() == tab;
            if (active) {
                activeX = x;
            } else {
                double inset = style == VguiStyle.VGUI2 ? grid.units(2) : 2;
                style.tab(tabs.getRenderer(), tabs.getFontRenderer(), tab.getDisplayName(), x,
                        tabs.getY() + inset, width, tabHeight - inset, false, grid);
            }

            x += width + tabGap;
        }

        WindowView active = tabs.getActiveTabView();

        if (active != null) {
            style.tab(tabs.getRenderer(), tabs.getFontRenderer(), active.getDisplayName(), activeX,
                    tabs.getY(), tabWidth(tabs, active), tabHeight, true, grid);
            active.setX(tabs.getX() + 2);
            active.setY(tabs.getY() + tabHeight + 2);
            active.setViewWidth(Math.max(0, tabs.getWidth() - 4));
            active.setViewHeight(Math.max(0, tabs.getTabViewHeight() - tabHeight - 4));
            active.renderContent(mouseX, mouseY, tabs);
        }

        tabs.renderViewContent(mouseX, mouseY);
    }

    private void renderList(ListView<?> list, double mouseX, double mouseY) {
        var style = windows.theme().style();
        style.bevel(list.getRenderer(), list.getX(), list.getY(), list.getWidth(), list.getHeight(),
                windows.theme().inputColor(), true);
        double x = list.getX();

        for (ListView<?>.Column column : list.getColumns()) {
            double width = list.getColumnWidth(column);
            if (style == VguiStyle.CLASSIC) {
                style.button(list.getRenderer(), x, list.getY(), width, COLUMN_HEIGHT, false);
            } else {
                list.getRenderer().drawRectangle(x, list.getY() + COLUMN_HEIGHT - 1, width, 1, style.palette().shadow());
            }

            String suffix = "";

            if (list.getSortColumn() == column) {
                suffix = list.isSortAscending() ? " +" : " -";
            }

            Vgui.text(list.getFontRenderer(), column.getName() + suffix, x + 4, list.getY(), width - 8, COLUMN_HEIGHT,
                    style.palette().text());
            x += width;
        }

        var rows = list.getItemView();
        rows.setX(list.getX());
        rows.setY(list.getY() + COLUMN_HEIGHT);
        rows.setViewWidth(list.getWidth());
        rows.setViewHeight(Math.max(0, list.getHeight() - COLUMN_HEIGHT));
        rows.renderContent(mouseX, mouseY, list);
    }

    private double scrollWidth() {
        return windows.theme().style() == VguiStyle.VGUI2 ? 11 : SCROLL_WIDTH;
    }

    private void renderScroll(ScrollableView view, double mouseX, double mouseY) {
        var style = windows.theme().style();
        if (view instanceof RichTextView) {
            style.bevel(view.getRenderer(), view.getX(), view.getY(), view.getWidth(), view.getHeight(),
                    windows.theme().inputColor(), true);
        }

        view.getScrollbar().update();
        boolean scrolls = view.canScroll();

        if (scrolls && view.isDraggingScrollbarGrip()) {
            double targetOffset = scrollbar(view).offsetAt(mouseY, view.dragDeltaY, view.getHeight(), view.getContentHeight());
            double delta = targetOffset - view.getScrollbar().getScrollOffset();
            view.getScrollbar().scroll(delta, false);
        }

        double width = view.getWidth();

        if (scrolls) {
            view.setViewWidth(Math.max(0, width - scrollWidth() - 2));
        }

        view.getRenderer().scissorBox(view.getX(), view.getY(), view.getWidth(), view.getHeight());

        try {
            view.renderViewContent(mouseX, mouseY);
        } finally {
            view.getRenderer().popScissorBox();
            view.setViewWidth(width);
        }

        if (scrolls) {
            scrollbar(view).render(view.getRenderer(), view.getHeight(), view.getContentHeight(), view.getScrollbar().getScrollOffset());
        }
    }

    private ScrollTrack scrollbar(ScrollableView view) {
        return new ScrollTrack(view.getX() + view.getWidth() - scrollWidth(), view.getY(),
                scrollWidth(), view.getHeight(), windows.theme().style(), windows.pixelGrid());
    }

    @Override
    public boolean handleViewMouseClicked(WindowView view, double mouseX, double mouseY, int button) {
        boolean inside = Vgui.contains(mouseX, mouseY, view.getX(), view.getY(), view.getWidth(), view.getHeight());
        if (!inside) {
            view.unfocus();
            return false;
        }

        if (view instanceof TabbedView tabs) {
            return handleTabClick(tabs, mouseX, mouseY, button);
        }

        if (view instanceof ListView<?> list) {
            return handleListClick(list, mouseX, mouseY, button);
        }

        boolean clickedScrollbar = button == InputConstants.MOUSE_BUTTON_LEFT && mouseX >= view.getX() + view.getWidth() - scrollWidth();
        if (view instanceof ScrollableView scroll && scroll.canScroll() && clickedScrollbar) {
            handleScrollbarClick(scroll, mouseY);
            return true;
        }

        return super.handleViewMouseClicked(view, mouseX, mouseY, button);
    }

    private boolean handleTabClick(TabbedView tabs, double mouseX, double mouseY, int button) {
        double tabX = tabs.getX();
        double tabHeight = windows.theme().style().tabHeight(tabs.getFontRenderer());
        double tabGap = windows.theme().style().tabGap(windows.pixelGrid());
        for (WindowView tab : tabs.getTabs()) {
            double width = tabWidth(tabs, tab);
            boolean hovered = Vgui.contains(mouseX, mouseY, tabX, tabs.getY(), width, tabHeight);

            if (button == InputConstants.MOUSE_BUTTON_LEFT && hovered) {
                WindowView previous = tabs.getActiveTabView();
                if (previous != null) {
                    previous.unfocus();
                }

                tabs.setActiveTabView(tab);
                return true;
            }

            tabX += width + tabGap;
        }

        WindowView active = tabs.getActiveTabView();
        boolean consumed = active != null && active.mouseClicked(mouseX, mouseY, button);
        return super.handleViewMouseClicked(tabs, mouseX, mouseY, button) || consumed;
    }

    private boolean handleListClick(ListView<?> list, double mouseX, double mouseY, int button) {
        double columnX = list.getX();
        for (ListView<?>.Column column : list.getColumns()) {
            double width = list.getColumnWidth(column);
            boolean hovered = Vgui.contains(mouseX, mouseY, columnX, list.getY(), width, COLUMN_HEIGHT);

            if (button == InputConstants.MOUSE_BUTTON_LEFT && hovered) {
                list.sortByColumn(column);
                return true;
            }

            columnX += width;
        }

        return list.getItemView().mouseClicked(mouseX, mouseY, button);
    }

    private void handleScrollbarClick(ScrollableView view, double mouseY) {
        var scrollbar = scrollbar(view);
        int arrow = scrollbar.arrowAt(mouseY);
        if (arrow != 0) {
            view.getScrollbar().scroll(arrow * COLUMN_HEIGHT, false);
            view.getScrollbar().clamp(true, 0, view.getContentHeight() - view.getHeight());
            return;
        }

        var thumb = scrollbar.thumb(view.getHeight(), view.getContentHeight(), view.getScrollbar().getScrollOffset());
        boolean grabbedThumb = mouseY >= thumb.y() && mouseY < thumb.y() + thumb.height();

        if (grabbedThumb) {
            view.setDraggingGrip(true, mouseY - thumb.y());
        } else {
            double pageStep = Math.copySign(view.getHeight() * 0.8, mouseY - thumb.y());
            double maxOffset = view.getContentHeight() - view.getHeight();
            view.getScrollbar().scroll(pageStep, false);
            view.getScrollbar().clamp(true, 0, maxOffset);
        }
    }
}
