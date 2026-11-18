package me.marni.sourcegui.panel.row;

import com.mojang.blaze3d.platform.InputConstants;

import me.marni.sourcegui.panel.ColorDialog;
import me.marni.sourcegui.panel.SourcePanel;
import me.marni.sourcegui.render.Vgui;

import org.rusherhack.client.api.render.RenderContext;
import org.rusherhack.client.api.setting.ColorSetting;

public final class ColorRow extends Row {
    private final ColorSetting color;

    public ColorRow(SourcePanel panel, Row parent, ColorSetting color) {
        super(panel, parent, color.getDisplayName());

        this.color = color;
    }

    @Override
    protected double rowHeight() {
        return isVgui2() ? Math.max(22, getFontRenderer().getFontHeight() + 10) : super.rowHeight();
    }

    @Override
    protected void draw(RenderContext context, double mx, double my) {
        double swatchX = isVgui2() ? controlX() : right() - 32;
        double swatchY = isVgui2() ? y + 5 : y + 3;
        double swatchHeight = isVgui2() ? rowHeight() - 10 : 11;
        Vgui.text(getFontRenderer(), label, textX(), y, swatchX - textX() - 6, rowHeight(), palette().text());
        owner.handler().theme().style().colorSwatch(getRenderer(), swatchX, swatchY, 32, swatchHeight, color.getValueRGB());
    }

    public ColorDialog createDialog() {
        return new ColorDialog(color);
    }

    @Override
    protected boolean activate(double mx, double my, int button) {
        if (button != InputConstants.MOUSE_BUTTON_LEFT && button != InputConstants.MOUSE_BUTTON_RIGHT) {
            return false;
        }

        owner.handler().openColor(this);
        return true;
    }
}
