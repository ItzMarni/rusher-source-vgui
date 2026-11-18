package me.marni.sourcegui.panel.row;

import com.mojang.blaze3d.platform.InputConstants;

import me.marni.sourcegui.panel.ChoicePopup;
import me.marni.sourcegui.panel.SourcePanel;
import me.marni.sourcegui.render.Vgui;

import org.rusherhack.client.api.render.RenderContext;

import java.util.List;
import java.util.function.Supplier;

public final class ChoiceRow extends Row {
    private final Supplier<String> getter;
    private final Supplier<List<ChoicePopup.Option>> options;

    public ChoiceRow(SourcePanel panel, Row parent, String label, Supplier<String> getter,
            Supplier<List<ChoicePopup.Option>> options) {
        super(panel, parent, label);

        this.getter = getter;
        this.options = options;
    }

    @Override
    protected double rowHeight() {
        return isVgui2() ? Math.max(22, getFontRenderer().getFontHeight() + 10) : super.rowHeight();
    }

    public ChoicePopup createPopup() {
        return new ChoicePopup(options.get());
    }

    public ChoicePopup.Anchor anchor() {
        double fieldX = isVgui2() ? controlX() : right() - Math.max(24, (right() - textX()) * 0.57);
        double inset = isVgui2() ? 4 : 2;
        return new ChoicePopup.Anchor(fieldX, y + inset, right() - fieldX, rowHeight() - inset * 2);
    }

    @Override
    protected void draw(RenderContext context, double mx, double my) {
        var renderer = getRenderer();
        var font = getFontRenderer();
        var handler = owner.handler();
        var theme = handler.theme();
        var field = anchor();
        double arrowWidth = isVgui2() ? 16 : 11;
        double arrowX = right() - arrowWidth - 1;
        boolean open = handler.isChoiceOpen(this);

        Vgui.text(font, label, textX(), y, field.x() - textX() - 5, rowHeight(), palette().text());
        theme.style().bevel(renderer, field.x(), field.y(), field.width(), field.height(), theme.inputColor(), true);
        Vgui.text(font, getter.get(), field.x() + 3, field.y(), field.width() - arrowWidth - 5, field.height(), palette().text());
        int arrowColor = isVgui2() ? palette().text() : palette().muted();
        theme.style().dropdownButton(renderer, arrowX, field.y() + 1, arrowWidth, field.height() - 2, open, arrowColor);
    }

    @Override
    protected boolean activate(double mx, double my, int button) {
        if (button != InputConstants.MOUSE_BUTTON_LEFT) {
            return false;
        }

        owner.handler().openChoice(this);
        return true;
    }
}
