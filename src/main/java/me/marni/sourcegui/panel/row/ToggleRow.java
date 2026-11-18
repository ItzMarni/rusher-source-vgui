package me.marni.sourcegui.panel.row;

import com.mojang.blaze3d.platform.InputConstants;

import me.marni.sourcegui.panel.SourcePanel;
import me.marni.sourcegui.render.Vgui;

import org.rusherhack.client.api.render.RenderContext;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

public final class ToggleRow extends Row {
    private final BooleanSupplier getter;
    private final Consumer<Boolean> setter;

    public ToggleRow(SourcePanel panel, Row parent, String label, BooleanSupplier getter, Consumer<Boolean> setter) {
        super(panel, parent, label);

        this.getter = getter;
        this.setter = setter;
    }

    @Override
    protected void draw(RenderContext context, double mx, double my) {
        var theme = owner.handler().theme();
        boolean enabled = getter.getAsBoolean();
        int textColor = enabled ? theme.enabledText() : palette().text();
        double labelX = textX() + 15;

        double checkY = isVgui2() ? Math.floor(y + (rowHeight() - Vgui.CHECK_SIZE) / 2) : y + 3;
        theme.style().checkbox(getRenderer(), textX(), checkY, enabled, theme.checkmark(), theme.inputColor(), pixelGrid());
        Vgui.text(getFontRenderer(), label, labelX, y, right() - labelX, rowHeight(), textColor);
    }

    @Override
    protected boolean activate(double mx, double my, int button) {
        if (button != InputConstants.MOUSE_BUTTON_LEFT) {
            return false;
        }

        setter.accept(!getter.getAsBoolean());
        return true;
    }
}
