# Source VGUI

GoldSrc and Half-Life 2-style themes for RusherHack on Minecraft **26.3**.

## Install

1. Add `-Drusherhack.enablePlugins=true` to your Minecraft JVM arguments.
2. Put `source-vgui-xxx.jar` in `rusherhack/plugins/`.
3. Select **GoldSrc VGUI** or **Source VGUI2** for ClickGUI and Windows in the theme settings.

To update, replace the old jar and run `*reload`.
**Layout -> MenuLayout** switches between separate panels and one tabbed window.
Enable **CustomColors** for your own colors.

## Build

With JDK 25, run `./gradlew build` (`gradlew.bat build` on Windows).
The plugin jar goes in `build/libs/`.
