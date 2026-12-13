/*
 * This file is part of Atrix (GPL-3.0).
 */
package dev.atrix.core.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;

/** Conteneur ordonné de settings d'un module (ordre = ordre d'affichage). */
public final class Settings {
    private final List<Setting<?>> settings = new ArrayList<>();

    /** Enregistre un setting et le renvoie (pratique pour les initialisations). */
    public <T extends Setting<?>> T add(T setting) {
        settings.add(setting);
        return setting;
    }

    public List<Setting<?>> all() {
        return settings;
    }

    public List<Setting<?>> visible() {
        List<Setting<?>> out = new ArrayList<>();
        for (Setting<?> s : settings) {
            if (s.isVisible()) {
                out.add(s);
            }
        }
        return out;
    }

    public Setting<?> byName(String name) {
        for (Setting<?> s : settings) {
            if (s.getName().equalsIgnoreCase(name)) {
                return s;
            }
        }
        return null;
    }

    public JsonObject toJson() {
        JsonObject object = new JsonObject();
        for (Setting<?> s : settings) {
            object.add(s.getName(), s.toJson());
        }
        return object;
    }

    public void fromJson(JsonObject object) {
        if (object == null) {
            return;
        }
        for (Setting<?> s : settings) {
            JsonElement element = object.get(s.getName());
            if (element != null) {
                try {
                    applyTo(s, element);
                } catch (Throwable t) {
                    dev.atrix.util.Log.warn("Setting invalide : " + s.getName());
                }
            }
        }
    }

    /** Petit utilitaire pour appeler {@code fromJson} sur un {@code Setting<?>}. */
    private static <T> void applyTo(Setting<T> setting, JsonElement element) {
        // Cast nécessaire : le type exact est inconnu au point d'appel.
        @SuppressWarnings("unchecked")
        Setting<Object> raw = (Setting<Object>) setting;
        raw.fromJson(element);
    }

    public void resetAll() {
        for (Setting<?> s : settings) {
            resetOne(s);
        }
    }

    private static <T> void resetOne(Setting<T> setting) {
        setting.setSilently(setting.getDefaultValue());
    }
}
