package me.marni.sourcegui.platform;

import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.Version;
import net.fabricmc.loader.api.VersionParsingException;

import org.rusherhack.client.api.render.IRenderer2D;
import org.rusherhack.client.api.render.RenderContext;
import org.rusherhack.client.api.render.font.IFontRenderer;

public interface Platform {
    static Platform get() {
        return Holder.INSTANCE;
    }

    static boolean isAtLeast(String minecraftVersion) {
        Version current = FabricLoader.getInstance().getModContainer("minecraft").orElseThrow().getMetadata().getVersion();

        try {
            return current.compareTo(Version.parse(minecraftVersion)) >= 0;
        } catch (VersionParsingException e) {
            throw new IllegalArgumentException(e);
        }
    }

    double guiScale();

    int guiWidth();

    int guiHeight();

    boolean isLeftMouseDown();

    void closeScreen();

    boolean isWindowsScreenOpen();

    void setTextInput(Object owner, boolean active);

    void begin(IRenderer2D renderer, RenderContext context, IFontRenderer font);

    final class Holder {
        private static final Platform INSTANCE = load();

        private Holder() {
        }

        private static Platform load() {
            String bridge;
            if (isAtLeast("26.3")) {
                bridge = "v26_3";
            } else if (isAtLeast("26.2")) {
                bridge = "v26_2";
            } else {
                bridge = "v1_21_11";
            }

            try {
                return (Platform) Class.forName("me.marni.sourcegui.platform." + bridge + ".Bridge")
                        .getDeclaredConstructor().newInstance();
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("Cannot load Minecraft bridge " + bridge, e);
            }
        }
    }
}
