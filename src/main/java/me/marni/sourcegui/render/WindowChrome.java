package me.marni.sourcegui.render;

public record WindowChrome(double x, double y, double width, double height) {
    public static final int BUTTON_SIZE = 13;
    private static final int BUTTON_GAP = 2;

    public double buttonX(int slot) {
        return x + width - Vgui.BORDER - BUTTON_SIZE - slot * (BUTTON_SIZE + BUTTON_GAP);
    }

    public double buttonY() {
        return y + 3;
    }

    public boolean overButton(int slot, double mouseX, double mouseY) {
        return Vgui.contains(mouseX, mouseY, buttonX(slot), buttonY(), BUTTON_SIZE, BUTTON_SIZE);
    }

    public double titleWidth(int buttons) {
        return Math.max(0, buttonX(buttons - 1) - x - 12);
    }

    public boolean overResizeGrip(double mouseX, double mouseY) {
        return Vgui.contains(mouseX, mouseY, x + width - 12, y + height - 12, 12, 12);
    }
}
