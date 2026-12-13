/*
 * This file is part of Atrix (GPL-3.0).
 */
package dev.atrix.core.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonPrimitive;

import java.util.List;

/**
 * Réglage typé d'un module (ou du client).
 *
 * <p>Chaque setting sait se sérialiser en JSON et se relire, avec repli sur
 * la valeur par défaut si la donnée est absente ou invalide : les vieilles
 * configurations ne cassent donc jamais le chargement.
 *
 * @param <T> type de la valeur
 */
public abstract class Setting<T> {
    private final String name;
    private final String description;
    private final T defaultValue;
    protected T value;

    /** Condition d'affichage dans le GUI (null = toujours visible). */
    private java.util.function.BooleanSupplier visibleSupplier;
    private Runnable onChange;

    protected Setting(String name, String description, T defaultValue) {
        this.name = name;
        this.description = description;
        this.defaultValue = defaultValue;
        this.value = defaultValue;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public T getDefaultValue() {
        return defaultValue;
    }

    public T get() {
        return value;
    }

    /** Modifie la valeur en silence (chargement de config). */
    public void setSilently(T value) {
        if (value != null) {
            this.value = value;
        }
    }

    /** Modifie la valeur et notifie (action utilisateur). */
    public void set(T value) {
        if (value == null || value.equals(this.value)) {
            return;
        }
        this.value = value;
        fireChanged();
    }

    public void reset() {
        set(defaultValue);
    }

    public Setting<T> visibleWhen(java.util.function.BooleanSupplier supplier) {
        this.visibleSupplier = supplier;
        return this;
    }

    public Setting<T> onChange(Runnable callback) {
        this.onChange = callback;
        return this;
    }

    public boolean isVisible() {
        return visibleSupplier == null || visibleSupplier.getAsBoolean();
    }

    protected void fireChanged() {
        if (onChange != null) {
            onChange.run();
        }
        dev.atrix.core.ConfigManager.getInstance().markDirty();
    }

    /** Représentation lisible pour l'interface. */
    public abstract String displayValue();

    public abstract JsonElement toJson();

    public abstract void fromJson(JsonElement json);

    // ------------------------------------------------------------------
    //  Aides de (dé)sérialisation
    // ------------------------------------------------------------------

    protected static JsonElement json(boolean b) {
        return new JsonPrimitive(b);
    }

    protected static JsonElement json(Number n) {
        return new JsonPrimitive(n);
    }

    protected static JsonElement json(String s) {
        return s == null ? JsonNull.INSTANCE : new JsonPrimitive(s);
    }

    protected static boolean hasValue(JsonElement json) {
        return json != null && !json.isJsonNull();
    }
}
