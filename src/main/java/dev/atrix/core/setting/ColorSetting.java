/*
 * This file is part of Atrix (GPL-3.0).
 */
package dev.atrix.core.setting;

import com.google.gson.JsonElement;

/** Couleur ARGB (avec alpha). */
public class ColorSetting extends Setting<Integer> {
    public ColorSetting(String name, String description, int defaultArgb) {
        super(name, description, defaultArgb);
    }

    public ColorSetting(String name, int defaultArgb) {
        this(name, "", defaultArgb);
    }

    public int getColor() {
        return value;
    }

    public int r() {
        return (value >>> 16) & 0xFF;
    }

    public int g() {
        return (value >>> 8) & 0xFF;
    }

    public int b() {
        return value & 0xFF;
    }

    public int a() {
        return (value >>> 24) & 0xFF;
    }

    public void setChannels(int r, int g, int b, int a) {
        set((Math.clamp(a, 0, 255) << 24) | (Math.clamp(r, 0, 255) << 16)
                | (Math.clamp(g, 0, 255) << 8) | Math.clamp(b, 0, 255));
    }

    public void setR(int r) {
        setChannels(r, g(), b(), a());
    }

    public void setG(int g) {
        setChannels(r(), g, b(), a());
    }

    public void setB(int b) {
        setChannels(r(), g(), b, a());
    }

    public void setA(int a) {
        setChannels(r(), g(), b(), a);
    }

    @Override
    public String displayValue() {
        return String.format("#%06X", value & 0xFFFFFF);
    }

    @Override
    public JsonElement toJson() {
        return json(value);
    }

    @Override
    public void fromJson(JsonElement json) {
        if (hasValue(json) && json.getAsJsonPrimitive().isNumber()) {
            setSilently(json.getAsInt());
        }
    }
}
