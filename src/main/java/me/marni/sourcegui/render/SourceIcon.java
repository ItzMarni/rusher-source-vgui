package me.marni.sourcegui.render;

import net.minecraft.util.ARGB;

import org.rusherhack.client.api.render.IRenderer2D;
import org.rusherhack.client.api.render.graphic.VectorGraphic;

import java.awt.Color;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

public enum SourceIcon {
    CLOSE("close"),
    MINIMIZE("minimize"),
    RESTORE("restore"),
    PIN("pin"),
    RESIZE("resize"),
    ARROW_UP("arrow-up", 11, Vgui.TEXT, VguiPalette.VGUI2.text()),
    ARROW_DOWN("arrow-down", 11, Vgui.TEXT, VguiPalette.VGUI2.text()),
    ARROW_LEFT("arrow-left", 11, Vgui.TEXT, VguiPalette.VGUI2.text()),
    ARROW_RIGHT("arrow-right", 11, Vgui.TEXT, VguiPalette.VGUI2.text()),
    CHECKBOX("checkbox", 11, Vgui.LIGHT, VguiPalette.VGUI2.border()),
    CHECK("check", 11, Vgui.ACCENT, VguiPalette.VGUI2.text()),
    CHECK_LIGHT("check", 11, Vgui.TEXT, VguiPalette.VGUI2.text()),
    CHECK_DARK("check", 11, new Color(20, 20, 20).getRGB(), new Color(20, 20, 20).getRGB());

    public static final int SIZE = 9;

    private final VectorGraphic normal;
    private final VectorGraphic highlighted;
    private final VectorGraphic neutral;
    private final VectorGraphic neutralHighlighted;

    SourceIcon(String resource) {
        this(resource, SIZE, Vgui.LIGHT, VguiPalette.VGUI2.text());
    }

    SourceIcon(String resource, int size, int color, int neutralColor) {
        String path = "assets/source-vgui/icons/" + resource + ".svg";

        try (var stream = SourceIcon.class.getClassLoader().getResourceAsStream(path)) {
            if (stream == null) {
                throw new IOException("Missing icon: " + path);
            }

            String svg = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
            normal = graphic(svg, size, color, Vgui.SHADOW);
            highlighted = graphic(svg, size, Color.WHITE.getRGB(), Vgui.SHADOW);

            neutral = graphic(svg, size * 4, neutralColor, VguiPalette.VGUI2.shadow());
            neutralHighlighted = graphic(svg, size * 4, Color.WHITE.getRGB(), VguiPalette.VGUI2.shadow());
        } catch (IOException e) {
            throw new IllegalStateException("Cannot load Source VGUI icon: " + path, e);
        }
    }

    private static VectorGraphic graphic(String svg, int size, int foreground, int shadow) throws IOException {
        svg = svg.replace("#889180", String.format(Locale.ROOT, "#%06x", ARGB.transparent(foreground)));
        svg = svg.replace("#282e22", String.format(Locale.ROOT, "#%06x", ARGB.transparent(shadow)));
        return new VectorGraphic(new ByteArrayInputStream(svg.getBytes(StandardCharsets.UTF_8)), size, size);
    }

    public void draw(IRenderer2D renderer, double x, double y, double width, double height,
            boolean highlight, VguiPalette palette) {
        VectorGraphic graphic;
        if (palette == VguiPalette.VGUI2) {
            graphic = highlight ? neutralHighlighted : neutral;
        } else {
            graphic = highlight ? highlighted : normal;
        }

        renderer.drawGraphicRectangle(graphic, x, y, width, height);
    }
}
