package me.marni.sourcegui.render;

import java.awt.Color;

public record VguiPalette(int panel, int input, int control, int menu, int thumb, int border, int shadow,
        int text, int muted, int hover, int selection, int selectionText, int accent, int enabledText,
        int sliderTick, int checkerLight, int checkerDark, int dimTint) {

    private static final int SOURCE_ACCENT = new Color(255, 156, 0).getRGB();

    public static final VguiPalette CLASSIC = new VguiPalette(
            Vgui.PANEL,
            Vgui.FIELD,
            Vgui.PANEL,
            Vgui.FIELD,
            Vgui.PANEL,
            Vgui.LIGHT,
            Vgui.SHADOW,
            Vgui.TEXT,
            Vgui.MUTED,
            Vgui.HOVER,
            Vgui.SELECTION,
            Vgui.TITLE_TEXT,
            Vgui.ACCENT,
            Vgui.ACCENT,
            Vgui.SLIDER_TICK,
            new Color(137, 144, 128).getRGB(), // checkerboard light
            new Color(82, 89, 75).getRGB(), // checkerboard dark
            new Color(14, 16, 12).getRGB()); // background dimming

    public static final VguiPalette VGUI2 = new VguiPalette(
            new Color(128, 128, 128, 208).getRGB(), // panel
            new Color(0, 0, 0, 70).getRGB(), // input
            Vgui.TRANSPARENT, // control
            Color.GRAY.getRGB(), // menu
            new Color(104, 104, 104).getRGB(), // slider knob
            new Color(187, 187, 187).getRGB(), // border
            new Color(64, 64, 64).getRGB(), // shadow
            new Color(216, 216, 216).getRGB(), // text
            new Color(173, 173, 173).getRGB(), // muted text
            new Color(127, 127, 127, 32).getRGB(), // hover
            SOURCE_ACCENT, // selection
            new Color(32, 32, 32).getRGB(), // selected text
            SOURCE_ACCENT,
            new Color(240, 240, 240).getRGB(), // enabled text
            new Color(170, 170, 170).getRGB(), // slider tick
            new Color(136, 136, 136).getRGB(), // checkerboard light
            new Color(82, 82, 82).getRGB(), // checkerboard dark
            new Color(14, 14, 14).getRGB()); // background dimming
}
