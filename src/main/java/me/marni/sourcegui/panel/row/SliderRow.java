package me.marni.sourcegui.panel.row;

import com.mojang.blaze3d.platform.InputConstants;

import me.marni.sourcegui.panel.SourcePanel;
import me.marni.sourcegui.render.SliderTrack;
import me.marni.sourcegui.render.Vgui;

import org.rusherhack.client.api.render.RenderContext;

import java.math.BigDecimal;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleSupplier;
import java.util.function.Supplier;

public final class SliderRow extends Row {
    private final double min;
    private final double max;
    private final DoubleSupplier getter;
    private final DoubleConsumer setter;
    private final Supplier<String> display;
    private final ValueInput input;

    private boolean dragging;
    private double grabOffset;

    public SliderRow(SourcePanel panel, Row parent, String label, double min, double max, DoubleSupplier getter,
            DoubleConsumer setter, Supplier<String> display) {
        super(panel, parent, label);
        this.min = min;
        this.max = max;
        this.getter = getter;
        this.setter = setter;
        this.display = display;
        input = new ValueInput(() -> BigDecimal.valueOf(getter.getAsDouble()).stripTrailingZeros().toPlainString(), this::commitValue);
    }

    @Override
    protected void draw(RenderContext context, double mx, double my) {
        if (dragging) {
            update(mx);
        }

        var theme = owner.handler().theme();
        if (isVgui2()) {
            Vgui.text(getFontRenderer(), label, textX(), y, controlX() - textX() - 10, rowHeight(), palette().text());
            input.render(getRenderer(), getFontRenderer(), theme.style(), valueX(), y + 4,
                    right() - valueX(), rowHeight() - 8, theme.inputColor(), display.get());

            if (input.isInvalid() && isHovered(mx, my)) {
                owner.handler().tooltip("Enter a number. Escape cancels the edit.");
            }
        } else {
            labelAndValue(display.get(), palette().muted());
        }

        track().render(getRenderer(), fraction(), theme.sliderTicks.getValue());
    }

    @Override
    protected double rowHeight() {
        return isVgui2() ? Math.max(24, getFontRenderer().getFontHeight() + 12) : super.rowHeight();
    }

    private double valueX() {
        double valueWidth = Math.clamp((right() - controlX()) * 0.25, 32, 54);
        return right() - valueWidth;
    }

    private SliderTrack track() {
        var style = owner.handler().theme().style();
        if (isVgui2()) {
            double width = valueX() - controlX() - 8;
            return new SliderTrack(controlX(), y + 3, width, style);
        }

        return new SliderTrack(textX(), y + HEIGHT, right() - textX() - 8, style);
    }

    private double fraction() {
        if (max <= min) {
            return 0;
        }

        return Math.clamp((getter.getAsDouble() - min) / (max - min), 0, 1);
    }

    private void update(double mx) {
        double fraction = track().fractionAt(mx, grabOffset);
        setter.accept(min + fraction * (max - min));
    }

    private boolean commitValue(String text) {
        try {
            double value = Double.parseDouble(text.trim());
            if (!Double.isFinite(value)) {
                return false;
            }

            setter.accept(Math.clamp(value, min, max));
            return true;
        } catch (NumberFormatException exception) {
            return false;
        }
    }

    @Override
    protected boolean activate(double mx, double my, int button) {
        if (button != InputConstants.MOUSE_BUTTON_LEFT) {
            return false;
        }

        if (isVgui2() && Vgui.contains(mx, my, valueX(), y + 4, right() - valueX(), rowHeight() - 8)) {
            owner.handler().focus(this);
            input.begin();
            return true;
        }

        var track = track();
        if (max <= min || !track.contains(mx, my)) {
            return false;
        }

        owner.handler().focus(null);
        double fraction = fraction();
        boolean grabbedThumb = track.overThumb(mx, my, fraction);
        grabOffset = grabbedThumb ? mx - track.thumbX(fraction) : track.thumbWidth() / 2;
        dragging = true;
        owner.handler().dragging(true);

        if (!grabbedThumb) {
            update(mx);
        }

        return true;
    }

    @Override
    public boolean isEditing() {
        return input.isEditing();
    }

    @Override
    public boolean keyTyped(int key, int keycode, int modifiers) {
        return input.key(key, keycode, modifiers);
    }

    @Override
    public boolean charTyped(char character) {
        return input.character(character);
    }

    @Override
    public void blur() {
        input.blur();
    }

    @Override
    public void release() {
        if (dragging) {
            owner.handler().dragging(false);
        }

        dragging = false;
    }

    @Override
    public double getHeight(boolean total) {
        return super.getHeight(total) + (isVgui2() ? 0 : SliderTrack.HEIGHT);
    }
}
