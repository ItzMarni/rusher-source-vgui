package me.marni.sourcegui;

import me.marni.sourcegui.render.VguiStyle;

import org.rusherhack.client.api.RusherHackAPI;
import org.rusherhack.client.api.plugin.Plugin;

public final class SourcePlugin extends Plugin {
    @Override
    public void onLoad() {
        var themes = RusherHackAPI.getThemeManager();
        themes.registerTheme(new SourceTheme("GoldSrc VGUI", "Olive GoldSrc menus and windows", VguiStyle.CLASSIC));
        themes.registerTheme(new SourceTheme("Source VGUI2", "Gray Half-Life 2 menus and windows", VguiStyle.VGUI2));
        getLogger().info("Source VGUI loaded");
    }

    @Override
    public void onUnload() {
        getLogger().info("Source VGUI unloaded");
    }
}
