package me.marni.sourcegui.platform.v26_3;

import me.marni.sourcegui.platform.Platform;

import net.minecraft.client.Minecraft;

import org.lwjgl.sdl.SDLMouse;
import org.rusherhack.client.api.RusherHackAPI;
import org.rusherhack.client.api.render.IRenderer2D;
import org.rusherhack.client.api.render.RenderContext;
import org.rusherhack.client.api.render.font.IFontRenderer;

public final class Bridge implements Platform {
    private final Minecraft mc = Minecraft.getInstance();

    @Override
    public double guiScale() {
        return mc.getWindow().getGuiScale();
    }

    @Override
    public int guiWidth() {
        return mc.getWindow().getGuiScaledWidth();
    }

    @Override
    public int guiHeight() {
        return mc.getWindow().getGuiScaledHeight();
    }

    @Override
    public boolean isLeftMouseDown() {
        return (SDLMouse.SDL_GetMouseState(null, null) & SDLMouse.SDL_BUTTON_LMASK) != 0;
    }

    @Override
    public void closeScreen() {
        var screen = mc.gui.screen();
        if (screen != null) {
            screen.onClose();
        }
    }

    @Override
    public boolean isWindowsScreenOpen() {
        return mc.gui.screen() == RusherHackAPI.getThemeManager().getWindowsScreen();
    }

    @Override
    public void setTextInput(Object owner, boolean active) {
        mc.textInputManager().onTextInputFocusChange(owner, active);
    }

    @Override
    public void begin(IRenderer2D renderer, RenderContext context, IFontRenderer font) {
        renderer.begin(context.graphics(), font);
    }
}
