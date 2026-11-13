package me.marni.sourcegui;

import me.marni.sourcegui.panel.SourcePanels;
import me.marni.sourcegui.render.SourceIcon;
import me.marni.sourcegui.render.VguiPalette;
import me.marni.sourcegui.render.VguiStyle;
import me.marni.sourcegui.window.SourceWindows;

import org.rusherhack.client.api.setting.ColorSetting;
import org.rusherhack.client.api.ui.theme.ThemeBase;
import org.rusherhack.core.setting.BooleanSetting;
import org.rusherhack.core.setting.EnumSetting;
import org.rusherhack.core.setting.NullSetting;
import org.rusherhack.core.setting.NumberSetting;

import java.awt.Color;

public final class SourceTheme extends ThemeBase {
    public enum MenuLayout {
        PANELS,
        WINDOW
    }

    public enum Checkmarks {
        SOURCE,
        LIGHT,
        DARK
    }

    public final BooleanSetting customColors = new BooleanSetting("CustomColors", "Override the style's frame, input, and accent colors", false);
    public final ColorSetting frameColor;
    public final ColorSetting inputColor;
    public final EnumSetting<Checkmarks> checkmarks = new EnumSetting<>("Checkmarks", "Style default, light, or dark Marlett checks", Checkmarks.SOURCE);
    public final BooleanSetting highlightEnabled = new BooleanSetting("HighlightEnabled", "Highlight enabled labels with the style's selected text color", true);

    public final EnumSetting<MenuLayout> menuLayout;
    public final NumberSetting<Integer> panelWidth = new NumberSetting<>("PanelWidth", "Category panel width", 180, 150, 260).incremental(5);
    public final NumberSetting<Integer> backgroundDim = new NumberSetting<>("BackgroundDim", "Darken the game behind the ClickGUI, in percent", 47, 0, 85).incremental(1);
    public final BooleanSetting tooltips = new BooleanSetting("Tooltips", "Show setting descriptions", true);
    public final BooleanSetting itemCounts = new BooleanSetting("ItemCounts", "Show category item counts", true);
    public final BooleanSetting sliderTicks = new BooleanSetting("SliderTicks", "Show number-slider tick marks", true);

    public final NumberSetting<Float> scale = new NumberSetting<>("Scale", "ClickGUI size", 1f, 0.75f, 1.5f).incremental(0.05);

    private final VguiStyle style;
    private final SourcePanels panels;
    private final SourceWindows windows;

    public SourceTheme(String name, String description, VguiStyle style) {
        super(name, description, new Color(style.palette().accent(), true));
        this.style = style;
        frameColor = opaque("FrameColor", "Category and window frame backgrounds", palette().panel());
        inputColor = opaque("InputColor", "Recessed fields and list backgrounds", palette().input());

        MenuLayout defaultLayout = style == VguiStyle.VGUI2 ? MenuLayout.WINDOW : MenuLayout.PANELS;
        menuLayout = new EnumSetting<>("MenuLayout", "Separate category panels or one tabbed options window", defaultLayout);
        panels = new SourcePanels(this);
        windows = new SourceWindows(this);

        var appearance = new NullSetting("Appearance", "Source colors and controls");
        appearance.addSubSettings(customColors, frameColor, inputColor, checkmarks, highlightEnabled);
        frameColor.setVisibility(customColors::getValue);
        inputColor.setVisibility(customColors::getValue);
        getColorSetting().setVisibility(customColors::getValue);

        var layout = new NullSetting("Layout", "Panel layout and display options");
        layout.addSubSettings(menuLayout, panelWidth, backgroundDim, tooltips, itemCounts, sliderTicks);

        registerSettings(appearance, layout, scale);
    }

    private static ColorSetting opaque(String name, String description, int color) {
        return new ColorSetting(name, description, color)
                .setAlphaAllowed(false)
                .setRainbowAllowed(false)
                .setThemeSyncAllowed(false);
    }

    public VguiStyle style() {
        return style;
    }

    public VguiPalette palette() {
        return style().palette();
    }

    public SourceIcon checkmark() {
        return switch (checkmarks.getValue()) {
            case SOURCE -> SourceIcon.CHECK;
            case LIGHT -> SourceIcon.CHECK_LIGHT;
            case DARK -> SourceIcon.CHECK_DARK;
        };
    }

    public int enabledText() {
        if (!highlightEnabled.getValue()) {
            return palette().text();
        }

        return customColors.getValue() ? accent() : palette().enabledText();
    }

    public int frameColor() {
        return customColors.getValue() ? frameColor.getValueRGB() : palette().panel();
    }

    public int inputColor() {
        return customColors.getValue() ? inputColor.getValueRGB() : palette().input();
    }

    public int menuColor() {
        return customColors.getValue() ? inputColor.getValueRGB() : palette().menu();
    }

    public int accent() {
        return customColors.getValue() ? getColorSetting().getValueRGB() : palette().accent();
    }

    @Override
    public Color getPrimaryColor() {
        return new Color(accent(), true);
    }

    @Override
    public SourcePanels getClickGuiHandler() {
        return panels;
    }

    @Override
    public SourceWindows getWindowHandler() {
        return windows;
    }
}
