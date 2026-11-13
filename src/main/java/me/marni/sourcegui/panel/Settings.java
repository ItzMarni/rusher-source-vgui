package me.marni.sourcegui.panel;

import me.marni.sourcegui.panel.row.ChoiceRow;
import me.marni.sourcegui.panel.row.ColorRow;
import me.marni.sourcegui.panel.row.KeyRow;
import me.marni.sourcegui.panel.row.Row;
import me.marni.sourcegui.panel.row.SliderRow;
import me.marni.sourcegui.panel.row.TextRow;
import me.marni.sourcegui.panel.row.ToggleRow;

import org.rusherhack.client.api.RusherHackAPI;
import org.rusherhack.client.api.feature.module.Module;
import org.rusherhack.client.api.setting.BindSetting;
import org.rusherhack.client.api.setting.ColorSetting;
import org.rusherhack.core.bind.IBindable;
import org.rusherhack.core.feature.IFeature;
import org.rusherhack.core.feature.IFeatureConfigurable;
import org.rusherhack.core.interfaces.INamed;
import org.rusherhack.core.interfaces.IToggleable;
import org.rusherhack.core.setting.BooleanSetting;
import org.rusherhack.core.setting.EnumSetting;
import org.rusherhack.core.setting.ListSetting;
import org.rusherhack.core.setting.NullSetting;
import org.rusherhack.core.setting.NumberSetting;
import org.rusherhack.core.setting.OptionSetting;
import org.rusherhack.core.setting.Setting;
import org.rusherhack.core.setting.StringSetting;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

final class Settings {
    private Settings() {}

    static Row feature(SourcePanel panel, IFeature feature) {
        Row root;

        if (feature instanceof IToggleable toggle) {
            root = new ToggleRow(panel, null, feature.getDisplayName(), toggle::isToggled, toggle::setToggled);
        } else {
            root = new Row(panel, null, feature.getDisplayName());
        }

        root.setDescription(feature.getDescription());
        root.setReference(feature.getName());

        if (feature instanceof IFeatureConfigurable configurable) {
            for (Setting<?> setting : configurable.getSettings()) {
                root.addSubItem(setting(panel, root, setting));
            }
        }

        if (feature instanceof IBindable bindable) {
            var binds = RusherHackAPI.getBindManager();
            var keybind = new KeyRow(panel, root, "Keybind", () -> binds.getBind(bindable),
                    key -> binds.setBind(bindable, key));

            root.addSubItem(keybind);
        }

        if (feature instanceof Module module) {
            root.addSubItem(new ToggleRow(panel, root, "Drawn", module::isDrawn, module::setDrawn));
        }

        return root;
    }

    private static Row setting(SourcePanel panel, Row parent, Setting<?> setting) {
        String name = setting.getDisplayName();
        Row row;

        if (setting instanceof BooleanSetting bool) {
            row = new ToggleRow(panel, parent, name, bool::getValue, bool::setValue);
        } else if (setting instanceof NumberSetting<?> number) {
            double min = number.getMinimum().doubleValue();
            double max = number.getMaximum().doubleValue();

            row = new SliderRow(panel, parent, name, min, max, () -> number.getValue().doubleValue(),
                    value -> number.setValue(value, true, true), number::getDisplayValue);
        } else if (setting instanceof EnumSetting<?> choice) {
            Supplier<List<ChoicePopup.Option>> options = () -> choices(Arrays.asList(choice.getOptions(true)),
                    choice.getDisplayValue(), value -> choice.parseValue(value, true), Function.identity());

            row = new ChoiceRow(panel, parent, name, choice::getDisplayValue, options);
        } else if (setting instanceof OptionSetting<?> choice) {
            row = option(panel, parent, choice);
        } else if (setting instanceof StringSetting text && !text.getOptions().isEmpty()) {
            Supplier<List<ChoicePopup.Option>> options = () -> choices(new ArrayList<>(text.getOptions()),
                    text.getValue(), text::setValue, Function.identity());

            row = new ChoiceRow(panel, parent, name, text::getDisplayValue, options);
        } else if (setting instanceof BindSetting bind) {
            row = new KeyRow(panel, parent, name, bind::getValue, bind::setValue);
        } else if (setting instanceof ColorSetting color) {
            row = new ColorRow(panel, parent, color);
        } else if (setting instanceof ListSetting<?> list) {
            row = list(panel, parent, list);
        } else if (setting instanceof NullSetting) {
            row = new Row(panel, parent, name);
        } else {
            row = new TextRow(panel, parent, name, setting::getDisplayValue,
                    value -> setting.parseValue(value, true) != null);
        }

        row.setDescription(setting.getDescription());
        row.setReference(setting.getName());
        row.setVisibleWhen(() -> !setting.isHidden());

        for (Setting<?> child : setting.getSubSettings()) {
            row.addSubItem(setting(panel, row, child));
        }

        return row;
    }

    private static <T> Row option(SourcePanel panel, Row parent, OptionSetting<T> choice) {
        Supplier<List<ChoicePopup.Option>> options = () -> choices(choice.getOptions(), choice.getValue(),
                choice::setValue, Settings::optionLabel);

        return new ChoiceRow(panel, parent, choice.getDisplayName(), choice::getDisplayValue, options);
    }

    private static String optionLabel(Object value) {
        if (value instanceof INamed named) {
            return named.getDisplayName();
        }

        return String.valueOf(value);
    }

    private static <T> List<ChoicePopup.Option> choices(List<T> options, T selected, Consumer<T> setter,
            Function<T, String> label) {
        List<ChoicePopup.Option> entries = new ArrayList<>();

        for (T value : options) {
            entries.add(new ChoicePopup.Option(label.apply(value), Objects.equals(value, selected),
                    () -> setter.accept(value)));
        }

        return entries;
    }

    private static <T> Row list(SourcePanel panel, Row parent, ListSetting<T> list) {
        Row group;

        if (list.isToggleable()) {
            group = new ToggleRow(panel, parent, list.getDisplayName(), list::isToggled, list::setToggled);
        } else {
            group = new Row(panel, parent, list.getDisplayName());
        }

        TextRow entries = new TextRow(panel, group, "Entries", () -> listText(list), value -> replaceList(list, value));
        entries.setDescription("Comma-separated IDs, e.g. minecraft:stone, minecraft:obsidian. Enter saves, escape cancels.");

        group.addSubItem(entries);
        return group;
    }

    private static <T> String listText(ListSetting<T> list) {
        List<String> values = new ArrayList<>();

        for (T item : list) {
            var json = list.serializeElement(item);
            String value = json.isJsonPrimitive() ? json.getAsString() : list.getElementDisplayName(item);

            values.add(value);
        }

        return String.join(", ", values);
    }

    private static <T> boolean replaceList(ListSetting<T> list, String value) {
        List<T> values = new ArrayList<>();

        if (!value.isBlank()) {
            for (String token : value.split(",", -1)) {
                T item = list.parseElement(token.trim());

                if (item == null) {
                    return false;
                }

                values.add(item);
            }
        }

        list.clear();
        values.forEach(list::add);
        return true;
    }
}
