package me.marni.sourcegui.panel;

import me.marni.sourcegui.render.Argb;

import org.rusherhack.client.api.setting.ColorSetting;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Keeps changes local until the user chooses Apply or OK. */
public final class ColorEdit {
    public enum Mode {
        SOLID("Solid"),
        RAINBOW("Rainbow"),
        THEME("Theme");

        private final String label;

        Mode(String label) {
            this.label = label;
        }

        public String label() {
            return label;
        }
    }

    private final ColorSetting setting;
    private final List<Mode> modes;

    private float hue;
    private float saturation;
    private float brightness;
    private int alpha;
    private Mode mode;

    public ColorEdit(ColorSetting setting) {
        this.setting = setting;

        Color stored = setting.getRealValue();
        float[] hsv = Color.RGBtoHSB(stored.getRed(), stored.getGreen(), stored.getBlue(), null);

        hue = hsv[0];
        saturation = hsv[1];
        brightness = hsv[2];
        alpha = stored.getAlpha();

        List<Mode> available = new ArrayList<>();
        available.add(Mode.SOLID);

        if (setting.isRainbowAllowed()) {
            available.add(Mode.RAINBOW);
        }

        if (setting.isThemeSyncAllowed()) {
            available.add(Mode.THEME);
        }

        modes = List.copyOf(available);

        if (setting.isThemeSync()) {
            mode = Mode.THEME;
        } else if (setting.isRainbow()) {
            mode = Mode.RAINBOW;
        } else {
            mode = Mode.SOLID;
        }
    }

    public float hue() {
        return hue;
    }

    public float saturation() {
        return saturation;
    }

    public float brightness() {
        return brightness;
    }

    public int alpha() {
        return alpha;
    }

    public boolean alphaAllowed() {
        return setting.isAlphaAllowed();
    }

    public Mode mode() {
        return mode;
    }

    public List<Mode> modes() {
        return modes;
    }

    public Color color() {
        int rgb = Color.HSBtoRGB(hue, saturation, brightness);

        return new Color(Argb.color(alpha, rgb), true);
    }

    public int preview() {
        int rgb = color().getRGB();

        return alphaAllowed() ? rgb : Argb.opaque(rgb);
    }

    public void hue(float value) {
        hue = Math.clamp(value, 0f, 1f);
    }

    public void saturationBrightness(float saturation, float brightness) {
        this.saturation = Math.clamp(saturation, 0f, 1f);
        this.brightness = Math.clamp(brightness, 0f, 1f);
    }

    public void alpha(int value) {
        if (alphaAllowed()) {
            alpha = Math.clamp(value, 0, 255);
        }
    }

    public void mode(Mode mode) {
        if (modes.contains(mode)) {
            this.mode = mode;
        }
    }

    public String hex() {
        int rgb = Argb.transparent(color().getRGB());
        if (alphaAllowed()) {
            return String.format(Locale.ROOT, "%06X%02X", rgb, alpha);
        }

        return String.format(Locale.ROOT, "%06X", rgb);
    }

    public boolean hex(String input) {
        String value = input.trim();

        if (value.startsWith("#")) {
            value = value.substring(1);
        }

        boolean rgbInput = value.matches("[0-9a-fA-F]{6}");
        boolean rgbaInput = alphaAllowed() && value.matches("[0-9a-fA-F]{8}");
        if (!rgbInput && !rgbaInput) {
            return false;
        }

        long parsed = Long.parseLong(value, 16);
        // The field uses RRGGBBAA, packed Minecraft colors use AARRGGBB.
        int rgb = (int) (value.length() == 8 ? parsed >>> 8 : parsed);
        float[] hsv = Color.RGBtoHSB(Argb.red(rgb), Argb.green(rgb), Argb.blue(rgb), null);

        if (hsv[1] > 0) {
            hue = hsv[0];
        }

        if (hsv[2] > 0) {
            saturation = hsv[1];
        }

        brightness = hsv[2];

        if (value.length() == 8) {
            alpha = (int) parsed & 255;
        }

        return true;
    }

    public void apply() {
        setting.setRainbow(mode == Mode.RAINBOW);
        setting.setThemeSync(mode == Mode.THEME);
        setting.setValue(color());
    }
}
