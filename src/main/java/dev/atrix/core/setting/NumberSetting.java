/*
 * This file is part of Atrix (GPL-3.0).
 */
package dev.atrix.core.setting;

import com.google.gson.JsonElement;

/** Nombre à virgule avec bornes et pas (affiché en slider). */
public class NumberSetting extends Setting<Double> {
    private final double min;
    private final double max;
    private final double step;
    private final boolean integer;

    public NumberSetting(String name, String description, double defaultValue,
                         double min, double max, double step, boolean integer) {
        super(name, description, defaultValue);
        this.min = min;
        this.max = max;
        this.step = step;
        this.integer = integer;
        this.value = clampTo(defaultValue);
    }

    public NumberSetting(String name, double defaultValue, double min, double max,
                         double step, boolean integer) {
        this(name, "", defaultValue, min, max, step, integer);
    }

    public double getDouble() {
        return value;
    }

    public int getInt() {
        return (int) Math.round(value);
    }

    public float getFloat() {
        return value.floatValue();
    }

    public double getMin() {
        return min;
    }

    public double getMax() {
        return max;
    }

    public double getStep() {
        return step;
    }

    public boolean isInteger() {
        return integer;
    }

    @Override
    public void set(Double newValue) {
        if (newValue == null) {
            return;
        }
        super.set(clampTo(newValue));
    }

    @Override
    public void setSilently(Double newValue) {
        super.setSilently(clampTo(newValue));
    }

    private double clampTo(double v) {
        double clamped = Math.clamp(v, min, max);
        if (step > 0) {
            clamped = Math.round(clamped / step) * step;
        }
        // Évite les 0.30000000000000004 dans les configs et l'interface.
        return Math.round(clamped * 1_000_000.0) / 1_000_000.0;
    }

    /** Position 0..1 de la valeur courante (pour le slider). */
    public float progress() {
        if (max - min <= 0) {
            return 0;
        }
        return (float) ((value - min) / (max - min));
    }

    public void setFromProgress(float p) {
        set(min + (max - min) * Math.clamp(p, 0.0f, 1.0f));
    }

    @Override
    public String displayValue() {
        return integer ? String.valueOf(getInt()) : trim(value);
    }

    private static String trim(double v) {
        if (v == Math.rint(v)) {
            return String.valueOf((long) v);
        }
        return String.format(java.util.Locale.ROOT, "%.2f", v);
    }

    @Override
    public JsonElement toJson() {
        return json(value);
    }

    @Override
    public void fromJson(JsonElement json) {
        if (hasValue(json) && json.getAsJsonPrimitive().isNumber()) {
            setSilently(json.getAsDouble());
        }
    }
}
