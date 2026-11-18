package me.marni.sourcegui.panel.row;

import com.mojang.blaze3d.platform.InputConstants;

import me.marni.sourcegui.render.Vgui;
import me.marni.sourcegui.render.VguiStyle;

import net.minecraft.client.Minecraft;

import org.rusherhack.client.api.render.IRenderer2D;
import org.rusherhack.client.api.render.font.IFontRenderer;
import org.rusherhack.client.api.utils.objects.TextField;

import java.util.function.Predicate;
import java.util.function.Supplier;

final class ValueInput {
    private final Supplier<String> getter;
    private final Predicate<String> commit;
    private final TextField input = new TextField();

    private boolean editing;
    private boolean invalid;

    ValueInput(Supplier<String> getter, Predicate<String> commit) {
        this.getter = getter;
        this.commit = commit;
    }

    boolean isEditing() {
        return editing;
    }

    boolean isInvalid() {
        return invalid;
    }

    void begin() {
        if (editing) {
            return;
        }

        input.reset();
        input.insertText(getter.get());
        input.setHighlightPos(0);
        setEditing(true);
        invalid = false;
    }

    private void setEditing(boolean editing) {
        this.editing = editing;
        Minecraft.getInstance().textInputManager().onTextInputFocusChange(this, editing);
    }

    void render(IRenderer2D renderer, IFontRenderer font, VguiStyle style,
            double x, double y, double width, double height, int fill, String display) {
        if (editing) {
            Minecraft.getInstance().textInputManager().startTextInput(this);
        }

        int textColor = invalid ? Vgui.ERROR_TEXT : style.palette().text();
        style.textField(renderer, font, editing ? input : null, display, x, y, width, height, fill, textColor);
    }

    boolean character(char character) {
        if (!editing || Character.isISOControl(character)) {
            return false;
        }

        invalid = false;
        return input.charTyped(character);
    }

    boolean key(int key, int keycode, int modifiers) {
        if (!editing) {
            return false;
        }

        if (key == InputConstants.KEY_ESCAPE) {
            setEditing(false);
            invalid = false;
        } else if (key == InputConstants.KEY_RETURN || key == InputConstants.KEY_NUMPADENTER || key == InputConstants.KEY_TAB) {
            invalid = !commit.test(input.getDisplayText());
            setEditing(invalid);
            if (key == InputConstants.KEY_TAB && !invalid) {
                return false;
            }
        } else {
            input.keyTyped(key, keycode, modifiers);
        }

        return true;
    }

    void blur() {
        if (editing && !invalid) {
            commit.test(input.getDisplayText());
        }

        setEditing(false);
        invalid = false;
    }
}
