package me.marni.sourcegui.panel.row;

import com.mojang.blaze3d.platform.InputConstants;

import me.marni.sourcegui.panel.SourcePanel;
import me.marni.sourcegui.render.Vgui;

import org.rusherhack.client.api.render.RenderContext;

import java.util.function.Predicate;
import java.util.function.Supplier;

public final class TextRow extends Row {
    private final Supplier<String> getter;
    private final ValueInput input;

    public TextRow(SourcePanel panel, Row parent, String label, Supplier<String> getter, Predicate<String> commit) {
        super(panel, parent, label);
        this.getter = getter;
        input = new ValueInput(getter, commit);
    }

    @Override
    protected double rowHeight() {
        return isVgui2() ? Math.max(22, getFontRenderer().getFontHeight() + 10) : super.rowHeight();
    }

    @Override
    protected void draw(RenderContext context, double mx, double my) {
        var theme = owner.handler().theme();
        double fieldX = isVgui2() ? controlX() : textX();
        double fieldY = isVgui2() ? y + 4 : y + HEIGHT;
        double fieldHeight = isVgui2() ? rowHeight() - 8 : 14;
        double labelWidth = isVgui2() ? fieldX - textX() - 10 : right() - textX();

        Vgui.text(getFontRenderer(), label, textX(), y, labelWidth, rowHeight(), palette().text());
        input.render(getRenderer(), getFontRenderer(), theme.style(), fieldX, fieldY,
                Math.max(1, right() - fieldX), fieldHeight, theme.inputColor(), getter.get());

        if (input.isInvalid() && isHovered(mx, my)) {
            owner.handler().tooltip("Invalid value. Enter to retry, Escape to cancel.");
        }
    }

    @Override
    protected boolean activate(double mx, double my, int button) {
        if (button != InputConstants.MOUSE_BUTTON_LEFT) {
            return false;
        }

        owner.handler().focus(this);
        input.begin();
        return true;
    }

    @Override
    public boolean isEditing() {
        return input.isEditing();
    }

    @Override
    public boolean charTyped(char character) {
        return input.character(character);
    }

    @Override
    public boolean keyTyped(int key, int keycode, int modifiers) {
        return input.key(key, keycode, modifiers);
    }

    @Override
    public void blur() {
        input.blur();
    }

    @Override
    public double getHeight(boolean total) {
        return super.getHeight(total) + (isVgui2() ? 0 : 16);
    }
}
