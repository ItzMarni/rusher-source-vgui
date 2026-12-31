package me.marni.sourcegui.platform;

public final class Input {
    private static final boolean SDL = Platform.isAtLeast("26.3");

    public static final int MOUSE_LEFT = pick(0, 1);
    public static final int MOUSE_RIGHT = pick(1, 3);

    public static final int KEY_ESCAPE = pick(256, 41);
    public static final int KEY_RETURN = pick(257, 40);
    public static final int KEY_TAB = pick(258, 43);
    public static final int KEY_BACKSPACE = pick(259, 42);
    public static final int KEY_DELETE = pick(261, 76);
    public static final int KEY_DOWN = pick(264, 81);
    public static final int KEY_UP = pick(265, 82);
    public static final int KEY_PAGEUP = pick(266, 75);
    public static final int KEY_PAGEDOWN = pick(267, 78);
    public static final int KEY_HOME = pick(268, 74);
    public static final int KEY_END = pick(269, 77);
    public static final int KEY_NUMPADENTER = pick(335, 88);
    public static final int KEY_SPACE = pick(32, 44);

    private static final int MOD_SHIFT = pick(1, 3);
    private static final int MOD_CONTROL = pick(2, 192);

    private Input() {
    }

    public static boolean hasShift(int modifiers) {
        return (modifiers & MOD_SHIFT) != 0;
    }

    public static boolean hasControl(int modifiers) {
        return (modifiers & MOD_CONTROL) != 0;
    }

    private static int pick(int glfw, int sdl) {
        return SDL ? sdl : glfw;
    }
}
