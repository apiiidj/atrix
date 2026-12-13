/*
 * This file is part of Atrix (GPL-3.0).
 */
package dev.atrix.core.setting;

import com.google.gson.JsonElement;

/** Chaîne de caractères libre. */
public class StringSetting extends Setting<String> {
    private final int maxLength;

    public StringSetting(String name, String description, String defaultValue, int maxLength) {
        super(name, description, defaultValue == null ? "" : defaultValue);
        this.maxLength = maxLength;
    }

    public StringSetting(String name, String defaultValue, int maxLength) {
        this(name, "", defaultValue, maxLength);
    }

    @Override
    public void set(String newValue) {
        if (newValue == null) {
            return;
        }
        super.set(maxLength > 0 && newValue.length() > maxLength
                ? newValue.substring(0, maxLength) : newValue);
    }

    @Override
    public String displayValue() {
        return value;
    }

    @Override
    public JsonElement toJson() {
        return json(value);
    }

    @Override
    public void fromJson(JsonElement json) {
        if (hasValue(json) && json.getAsJsonPrimitive().isString()) {
            setSilently(json.getAsString());
        }
    }
}
