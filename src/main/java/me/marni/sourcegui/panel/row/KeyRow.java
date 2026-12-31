package me.marni.sourcegui.panel.row;

import me.marni.sourcegui.panel.SourcePanel;
import me.marni.sourcegui.platform.Input;

import org.rusherhack.client.api.RusherHackAPI;
import org.rusherhack.client.api.render.RenderContext;
import org.rusherhack.core.bind.key.IKey;
import org.rusherhack.core.bind.key.NullKey;

import java.util.function.Consumer;
import java.util.function.Supplier;

public final class KeyRow extends Row {
    private final Supplier<IKey> getter;
    private final Consumer<IKey> setter;

    private boolean listening;

    public KeyRow(SourcePanel panel, Row parent, String label, Supplier<IKey> getter, Consumer<IKey> setter) {
        super(panel, parent, label);

        this.getter = getter;
        this.setter = setter;

        setDescription("Click, then press any key or mouse button. Press Delete to clear or Escape to cancel.");
    }

    @Override
    protected void draw(RenderContext context, double mx, double my) {
        IKey key = getter.get();
        String value;

        if (listening) {
            value = "Press a key...";
        } else if (key == null || key instanceof NullKey) {
            value = "None";
        } else {
            value = key.getDisplayLabel();
        }

        int color = listening ? owner.handler().theme().accent() : palette().muted();
        labelAndValue(value, color);
    }

    @Override
    protected boolean activate(double mx, double my, int button) {
        if (button != Input.MOUSE_LEFT) {
            return false;
        }

        owner.handler().focus(this);
        listening = true;
        return true;
    }

    public boolean captureMouse(int button) {
        if (!listening) {
            return false;
        }

        setter.accept(RusherHackAPI.getBindManager().createMouseKey(button));
        listening = false;
        return true;
    }

    @Override
    public boolean isEditing() {
        return listening;
    }

    @Override
    public boolean keyTyped(int key, int keycode, int modifiers) {
        if (!listening) {
            return false;
        }

        if (key == Input.KEY_DELETE || key == Input.KEY_BACKSPACE) {
            setter.accept(NullKey.INSTANCE);
        } else if (key != Input.KEY_ESCAPE) {
            setter.accept(RusherHackAPI.getBindManager().createKeyboardKey(key));
        }

        listening = false;
        return true;
    }

    @Override
    public void blur() {
        listening = false;
    }
}
