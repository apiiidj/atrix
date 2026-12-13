/*
 * This file is part of Atrix (GPL-3.0).
 */
package dev.atrix.core.setting;

import com.google.gson.JsonElement;

import java.util.Arrays;
import java.util.List;

/** Choix unique dans une énumération. */
public class EnumSetting<E extends Enum<E>> extends Setting<E> {
    private final List<E> options;

    public EnumSetting(String name, String description, E defaultValue) {
        super(name, description, defaultValue);
        this.options = Arrays.asList(defaultValue.getDeclaringClass().getEnumConstants());
    }

    public EnumSetting(String name, E defaultValue) {
        this(name, "", defaultValue);
    }

    public List<E> getOptions() {
        return options;
    }

    public void cycle(int direction) {
        int index = options.indexOf(value);
        int next = Math.floorMod(index + direction, options.size());
        set(options.get(next));
    }

    /** Libellé affiché (remplace les « _ » par des espaces). */
    public String label(E e) {
        String raw = e.name().toLowerCase(java.util.Locale.ROOT).replace('_', ' ');
        return Character.toUpperCase(raw.charAt(0)) + raw.substring(1);
    }

    @Override
    public String displayValue() {
        return label(value);
    }

    @Override
    public JsonElement toJson() {
        return json(value.name());
    }

    @Override
    public void fromJson(JsonElement json) {
        if (!hasValue(json) || !json.getAsJsonPrimitive().isString()) {
            return;
        }
        String name = json.getAsString();
        for (E option : options) {
            if (option.name().equalsIgnoreCase(name)) {
                setSilently(option);
                return;
            }
        }
        // Valeur inconnue : on garde la valeur par défaut.
    }
}
