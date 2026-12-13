/*
 * This file is part of Atrix (GPL-3.0).
 */
package dev.atrix.core.setting;

import com.google.gson.JsonElement;

/** Interrupteur oui/non. */
public class BoolSetting extends Setting<Boolean> {
    public BoolSetting(String name, String description, boolean defaultValue) {
        super(name, description, defaultValue);
    }

    public BoolSetting(String name, boolean defaultValue) {
        this(name, "", defaultValue);
    }

    public boolean getBool() {
        return value;
    }

    public void toggle() {
        set(!value);
    }

    @Override
    public String displayValue() {
        return value ? "ON" : "OFF";
    }

    @Override
    public JsonElement toJson() {
        return json(value);
    }

    @Override
    public void fromJson(JsonElement json) {
        if (hasValue(json) && json.getAsJsonPrimitive().isBoolean()) {
            setSilently(json.getAsBoolean());
        }
    }
}
