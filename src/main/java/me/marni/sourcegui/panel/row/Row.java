package me.marni.sourcegui.panel.row;

import com.mojang.blaze3d.platform.InputConstants;

import me.marni.sourcegui.panel.SourcePanel;
import me.marni.sourcegui.render.PixelGrid;
import me.marni.sourcegui.render.Vgui;
import me.marni.sourcegui.render.VguiPalette;
import me.marni.sourcegui.render.VguiStyle;

import org.rusherhack.client.api.render.IRenderer2D;
import org.rusherhack.client.api.render.RenderContext;
import org.rusherhack.client.api.render.font.IFontRenderer;
import org.rusherhack.client.api.ui.panel.PanelItemBase;

import java.util.function.BooleanSupplier;

public class Row extends PanelItemBase<Row> {
    public static final int HEIGHT = 17;

    protected final SourcePanel owner;
    protected final String label;

    protected double x;
    protected double y;
    protected double width;

    private boolean expanded;
    private String reference;
    private String description = "";
    private BooleanSupplier visible = () -> true;

    public Row(SourcePanel owner, Row parent, String label) {
        super(owner, parent);

        this.owner = owner;
        this.label = label;
        this.reference = label;
    }

    public String stateKey() {
        return parent == null ? reference : parent.stateKey() + "/" + reference;
    }

    public void setReference(String reference) {
        this.reference = reference;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public void setVisibleWhen(BooleanSupplier visible) {
        this.visible = visible;
    }

    public boolean isExpanded() {
        return expanded;
    }

    public void setExpanded(boolean expanded) {
        this.expanded = expanded;
    }

    public void bounds(double x, double y, double width) {
        this.x = x;
        this.y = y;
        this.width = width;
    }

    public boolean intersects(double left, double top, double w, double h) {
        return x < left + w && x + width > left && y < top + h && y + getHeight(false) > top;
    }

    public int depth() {
        return parent == null ? 0 : parent.depth() + 1;
    }

    protected boolean isVgui2() {
        return owner.handler().theme().style() == VguiStyle.VGUI2;
    }

    protected double rowHeight() {
        return isVgui2() ? Math.max(HEIGHT, getFontRenderer().getFontHeight() + 6) : HEIGHT;
    }

    protected double controlX() {
        return textX() + (right() - textX()) * 0.4;
    }

    protected double textX() {
        return x + 5 + Math.min(depth(), 5) * 7;
    }

    protected double right() {
        return x + width - (subItems.isEmpty() ? 5 : 17);
    }

    public boolean isEditing() {
        return false;
    }

    public void blur() {}

    public void release() {}

    @Override
    public void render(RenderContext context, double mx, double my) {
        if (isHovered(mx, my, false)) {
            if (!isVgui2()) {
                getRenderer().drawRectangle(x, y, width, getHeight(false), palette().hover());
            }

            owner.handler().tooltip(description);
        }

        draw(context, mx, my);

        if (!subItems.isEmpty()) {
            var theme = owner.handler().theme();
            theme.style().disclosure(getRenderer(), disclosureX(), disclosureY(), expanded, theme.inputColor(), pixelGrid());
        }
    }

    protected void draw(RenderContext context, double mx, double my) {
        Vgui.text(getFontRenderer(), label, textX(), y, right() - textX(), rowHeight(), palette().text());
    }

    protected void labelAndValue(String value, int color) {
        double labelX = textX();
        double availableWidth = Math.max(0, right() - labelX);
        double valueWidth = Math.min(availableWidth * 0.48, getFontRenderer().getStringWidth(value));
        double labelWidth = availableWidth - valueWidth - 7;
        double valueX = right() - valueWidth;

        Vgui.text(getFontRenderer(), label, labelX, y, labelWidth, rowHeight(), palette().text());
        Vgui.text(getFontRenderer(), value, valueX, y, valueWidth, rowHeight(), color);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (!isHovered(mx, my, false)) {
            return false;
        }

        if (!subItems.isEmpty()) {
            boolean clickedExpandButton = button == InputConstants.MOUSE_BUTTON_LEFT && Vgui.contains(mx, my, disclosureX() - 1, y,
                    Vgui.DISCLOSURE_SIZE + 2, rowHeight());

            if (button == InputConstants.MOUSE_BUTTON_RIGHT || clickedExpandButton) {
                expanded = !expanded;
                owner.handler().focus(null);
                return true;
            }
        }

        return activate(mx, my, button);
    }

    protected boolean activate(double mx, double my, int button) {
        if (button == InputConstants.MOUSE_BUTTON_LEFT && !subItems.isEmpty()) {
            expanded = !expanded;
            return true;
        }

        return false;
    }

    protected VguiPalette palette() {
        return owner.handler().theme().palette();
    }

    protected PixelGrid pixelGrid() {
        return owner.handler().pixelGrid();
    }

    private double disclosureX() {
        return Math.floor(x + width - Vgui.DISCLOSURE_SIZE - 3);
    }

    private double disclosureY() {
        return Math.floor(y + (rowHeight() - Vgui.DISCLOSURE_SIZE) / 2.0);
    }

    @Override
    public void mouseReleased(double mx, double my, int button) {
        release();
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
    public boolean isHovered(double mx, double my, boolean total) {
        return Vgui.contains(mx, my, x, y, width, getHeight(total));
    }

    @Override
    public double getWidth() {
        return width;
    }

    @Override
    public double getHeight(boolean total) {
        double height = rowHeight();

        if (total && expanded) {
            for (Row row : subItems) {
                if (row.isVisible()) {
                    height += row.getHeight(true);
                }
            }
        }

        return height;
    }

    @Override
    public boolean isVisible() {
        return visible.getAsBoolean();
    }

    @Override
    public IRenderer2D getRenderer() {
        return owner.getRenderer();
    }

    @Override
    public IFontRenderer getFontRenderer() {
        return owner.getFontRenderer();
    }
}
