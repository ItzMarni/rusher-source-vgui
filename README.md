# Source VGUI

GoldSrc and Half-Life 2-style themes for RusherHack on Minecraft **1.21.11, 26.2, 26.3, 26.4 and 26.4.1**. One jar works on all of them.

| | Separate panels | One tabbed window |
|---|---|---|
| **GoldSrc VGUI** | ![Dragging GoldSrc panels](docs/goldsrc-panels.gif) | ![GoldSrc sliders and tabs](docs/goldsrc-window.gif) |
| **Source VGUI2** | ![Picking a dropdown option with the arrow keys](docs/vgui2-panels.gif) | ![Typing a hex color and using the color picker](docs/vgui2-window.gif) |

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

Code that touches Minecraft lives in `bridge/<version>/`, everything else in `src/` is shared.
The 26.3 bridge also covers 26.4 and 26.4.1. To add a version, put it in `minecraft_versions` in `gradle.properties`
and in the compile-only list in `settings.gradle`. Write a new bridge only if that fails to compile.
