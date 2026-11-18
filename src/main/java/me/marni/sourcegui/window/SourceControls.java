package me.marni.sourcegui.window;

import com.mojang.blaze3d.platform.InputConstants;

import me.marni.sourcegui.SourceTheme;
import me.marni.sourcegui.panel.ChoicePopup;
import me.marni.sourcegui.render.Vgui;

import net.minecraft.client.Minecraft;

import org.rusherhack.client.api.RusherHackAPI;
import org.rusherhack.client.api.ui.window.WindowContentHandlerBase;
import org.rusherhack.client.api.ui.window.content.ListItemContent;
import org.rusherhack.client.api.ui.window.content.WindowContent;
import org.rusherhack.client.api.ui.window.content.component.ButtonComponent;
import org.rusherhack.client.api.ui.window.content.component.CheckBoxComponent;
import org.rusherhack.client.api.ui.window.content.component.ComboBoxComponent;
import org.rusherhack.client.api.ui.window.content.component.TextFieldComponent;
import org.rusherhack.client.api.ui.window.view.ListView;
import org.rusherhack.client.api.ui.window.view.WindowView;

public final class SourceControls extends WindowContentHandlerBase {
    private final SourceTheme theme;

    private ComboBoxComponent popupOwner;
    private ChoicePopup popup;
    private TextFieldComponent textInputOwner;

    SourceControls(SourceTheme theme) {
        this.theme = theme;
    }

    @Override
    public void renderButton(ButtonComponent button, double mouseX, double mouseY, WindowView view) {
        var palette = theme.palette();
        boolean enabled = button.isEnabled();
        double offset = button.isPressed() ? 1 : 0;
        int textColor;

        if (!enabled) {
            textColor = palette.muted();
        } else if (button.isHovered(mouseX, mouseY)) {
            textColor = Vgui.TITLE_TEXT;
        } else {
            textColor = palette.text();
        }

        theme.style().button(button.getRenderer(), button.getX(), button.getY(), button.getWidth(), button.getHeight(),
                button.isPressed());
        Vgui.centered(button.getFontRenderer(), button.getName(), button.getX() + offset, button.getY() + offset,
                button.getWidth(), button.getHeight(), textColor);
    }

    @Override
    public void renderCheckBox(CheckBoxComponent box, double mouseX, double mouseY, WindowView view) {
        double size = box.getSize();
        theme.style().checkbox(box.getRenderer(), box.getX(), box.getY() + (size - Vgui.CHECK_SIZE) / 2, box.getValue(),
                theme.checkmark(), theme.inputColor(), theme.getWindowHandler().pixelGrid());
        Vgui.text(box.getFontRenderer(), box.getLabel(), box.getX() + size + 2, box.getY(),
                Math.max(0, box.getWidth() - size - 2), size, box.getValue() ? theme.enabledText() : theme.palette().text());
    }

    @Override
    public void renderTextField(TextFieldComponent field, double mouseX, double mouseY, WindowView view) {
        if (acceptsTextInput(field)) {
            var input = Minecraft.getInstance().textInputManager();
            if (textInputOwner != null && textInputOwner != field) {
                input.stopTextInput(textInputOwner);
            }

            textInputOwner = field;
            input.startTextInput(field);
        }

        theme.style().bevel(field.getRenderer(), field.getX(), field.getY(), field.getWidth(), field.getHeight(),
                theme.inputColor(), true);
        field.renderContent(mouseX, mouseY, view);
    }

    private boolean acceptsTextInput(TextFieldComponent field) {
        return field.isFocused() && field.getWindow().isFocused() && !field.getWindow().isHidden()
                && Minecraft.getInstance().gui.screen() == RusherHackAPI.getThemeManager().getWindowsScreen();
    }

    void updateTextInput() {
        if (textInputOwner != null && !acceptsTextInput(textInputOwner)) {
            Minecraft.getInstance().textInputManager().stopTextInput(textInputOwner);
            textInputOwner = null;
        }
    }

    @Override
    public void renderComboBox(ComboBoxComponent box, double mouseX, double mouseY, WindowView view) {
        var palette = theme.palette();
        var renderer = box.getRenderer();
        double x = box.getX();
        double y = box.getY();
        double width = box.getWidth();
        double height = box.getHeight();

        theme.style().bevel(renderer, x, y, width, height, theme.inputColor(), true);
        Vgui.text(box.getFontRenderer(), box.getSelected(), x + 3, y, width - 18, height, palette.text());
        theme.style().dropdownButton(renderer, x + width - 13, y + 1, 12, height - 2, box.isOpen(), palette.text());
    }

    @Override
    public boolean handleMouseClicked(WindowContent content, double mouseX, double mouseY, int button, WindowView view) {
        if (content instanceof ComboBoxComponent box) {
            if (button == InputConstants.MOUSE_BUTTON_LEFT && box.isHovered(mouseX, mouseY)) {
                boolean opening = !box.isOpen();
                closePopup();
                if (opening && !box.getOptions().isEmpty()) {
                    popupOwner = box;
                    var options = box.getOptions().stream()
                            .map(option -> new ChoicePopup.Option(option, option.equals(box.getSelected()),
                                    () -> box.setSelected(option)))
                            .toList();
                    popup = new ChoicePopup(options);
                    box.setOpen(true);
                }

                return true;
            }

            return false;
        }

        return super.handleMouseClicked(content, mouseX, mouseY, button, view);
    }

    @Override
    public void renderListItem(ListItemContent item, double mouseX, double mouseY, WindowView view) {
        var palette = theme.palette();
        if (item.isSelected() || item.isHovered(mouseX, mouseY)) {
            item.getRenderer().drawRectangle(item.getX(), item.getY(), item.getWidth(), item.getHeight(),
                    item.isSelected() ? palette.selection() : palette.hover());
        }

        ListView<?> list = item.getListView();
        double x = item.getX();

        for (ListView<?>.Column column : list.getColumns()) {
            double width = list.getColumnWidth(column);
            Vgui.text(item.getFontRenderer(), item.getAsString(column), x + 3, item.getY(), width - 6, item.getHeight(),
                    item.isSelected() ? palette.selectionText() : palette.text());
            x += width;
        }
    }

    boolean hasPopup() {
        if (popupOwner == null) {
            return false;
        }

        if (!popupOwner.isOpen() || popupOwner.getWindow().isHidden() || !popupOwner.getWindow().isFocused()) {
            closePopup();
            return false;
        }

        return true;
    }

    private void closePopup() {
        if (popupOwner != null) {
            popupOwner.setOpen(false);
        }

        popupOwner = null;
        popup = null;
    }

    void renderPopup(double mouseX, double mouseY, double screenWidth, double screenHeight) {
        if (!hasPopup()) {
            return;
        }

        var anchor = new ChoicePopup.Anchor(popupOwner.getX(), popupOwner.getY(), popupOwner.getWidth(), popupOwner.getHeight());
        popup.layout(anchor, screenWidth, screenHeight, popupOwner.getFontRenderer(), popupOwner.getHeight());
        popup.render(popupOwner.getRenderer(), popupOwner.getFontRenderer(), mouseX, mouseY, theme.menuColor(), theme.style());
    }

    boolean clickPopup(double mouseX, double mouseY, int button) {
        if (!hasPopup()) {
            return false;
        }

        if (popup.contains(mouseX, mouseY)) {
            popup.click(mouseX, mouseY, button);
            closePopup();
            return true;
        }

        if (!popupOwner.isHovered(mouseX, mouseY)) {
            closePopup();
        }

        return false;
    }

    boolean scrollPopup(double mouseX, double mouseY, double delta) {
        if (!hasPopup() || !popup.contains(mouseX, mouseY)) {
            return false;
        }

        popup.scroll(delta);
        return true;
    }

    boolean keyPopup(int key) {
        if (!hasPopup()) {
            return false;
        }

        popup.key(key);
        if (!popup.isOpen()) {
            closePopup();
        }

        return true;
    }
}
