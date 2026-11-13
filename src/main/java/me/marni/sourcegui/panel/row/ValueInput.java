package me.marni.sourcegui.panel.row;

import me.marni.sourcegui.render.Vgui;
import me.marni.sourcegui.render.VguiStyle;

import org.lwjgl.glfw.GLFW;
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
        editing = true;
        invalid = false;
    }

    void render(IRenderer2D renderer, IFontRenderer font, VguiStyle style,
            double x, double y, double width, double height, int fill, String display) {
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

    boolean key(int key, int scanCode, int modifiers) {
        if (!editing) {
            return false;
        }

        if (key == GLFW.GLFW_KEY_ESCAPE) {
            editing = false;
            invalid = false;
        } else if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER || key == GLFW.GLFW_KEY_TAB) {
            invalid = !commit.test(input.getDisplayText());
            editing = invalid;
            if (key == GLFW.GLFW_KEY_TAB && !invalid) {
                return false;
            }
        } else {
            input.keyTyped(key, scanCode, modifiers);
        }

        return true;
    }

    void blur() {
        if (editing && !invalid) {
            commit.test(input.getDisplayText());
        }

        editing = false;
        invalid = false;
    }
}
