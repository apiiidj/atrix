/*
 * This file is part of Atrix (GPL-3.0).
 */
package dev.atrix.core.keybind;

import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/**
 * Touche (clavier ou souris) associée à une action.
 *
 * <p>Un keybind est <b>optionnel</b> : par défaut, aucun module n'a de
 * touche. Seule l'ouverture du ClickGUI en possède une (Shift droit),
 * et elle est modifiable dans les paramètres.
 *
 * <p>Le code est stocké tel quel :
 * <ul>
 *   <li>clavier : code GLFW (ex. {@code GLFW_KEY_R = 82}) ;</li>
 *   <li>souris : code GLFW à partir de 1000 (ex. {@code 1002} = bouton 2),
 *       convention qui évite toute collision avec un code clavier.</li>
 * </ul>
 */
public final class Keybind {
    /** Décalage utilisé pour les boutons de souris dans la config. */
    public static final int MOUSE_OFFSET = 1000;

    public enum Action {
        TOGGLE("Bascule"),
        HOLD("Maintenir");

        private final String label;

        Action(String label) {
            this.label = label;
        }

        public String label() {
            return label;
        }
    }

    private final int code;
    private final Action action;

    public Keybind(int code, Action action) {
        this.code = code;
        this.action = action == null ? Action.TOGGLE : action;
    }

    public static Keybind ofKey(int glfwKey) {
        return new Keybind(glfwKey, Action.TOGGLE);
    }

    public static Keybind ofMouse(int mouseButton) {
        return new Keybind(MOUSE_OFFSET + mouseButton, Action.TOGGLE);
    }

    public static Keybind none() {
        return null;
    }

    public int code() {
        return code;
    }

    public Action action() {
        return action;
    }

    public boolean isMouse() {
        return code >= MOUSE_OFFSET;
    }

    public int mouseButton() {
        return code - MOUSE_OFFSET;
    }

    public Keybind withAction(Action newAction) {
        return new Keybind(code, newAction);
    }

    /** Vrai si cette touche correspond à l'événement clavier donné. */
    public boolean matchesKey(int glfwKey) {
        return !isMouse() && code == glfwKey;
    }

    /** Vrai si cette touche correspond à l'événement souris donné. */
    public boolean matchesMouse(int button) {
        return isMouse() && mouseButton() == button;
    }

    /**
     * Nom lisible de la touche, via les traductions vanilla
     * (ex. « Shift droit », « Bouton 4 de la souris »).
     */
    public Component displayName() {
        if (isMouse()) {
            String key = "key.mouse." + (mouseButton() + 1);
            String fallback = "Souris " + (mouseButton() + 1);
            return Component.translatable(key).withFallback(fallback);
        }
        // Les touches GLFW sont exposées par Minecraft via KeyMapping.
        return net.minecraft.client.KeyMapping.createNameSupplier(
                com.mojang.blaze3d.platform.InputConstants.getKey(
                        com.mojang.blaze3d.platform.InputConstants.Type.KEYSYM, code))
                .get();
    }

    public String displayString() {
        return displayName().getString();
    }

    /** Nom court pour les logs et les commandes. */
    public String serializedName() {
        if (isMouse()) {
            return "mouse:" + mouseButton();
        }
        return "key:" + code;
    }

    public JsonObject toJson() {
        JsonObject object = new JsonObject();
        object.add("code", new JsonPrimitive(code));
        object.add("action", new JsonPrimitive(action.name()));
        return object;
    }

    public static Keybind fromJson(JsonObject object) {
        if (object == null || !object.has("code")) {
            return null;
        }
        Action action = Action.TOGGLE;
        if (object.has("action")) {
            try {
                action = Action.valueOf(object.get("action").getAsString());
            } catch (IllegalArgumentException ignored) {
                // Action inconnue : on garde TOGGLE.
            }
        }
        return new Keybind(object.get("code").getAsInt(), action);
    }

    /** Touche par défaut de l'ouverture du menu : Shift droit. */
    public static Keybind defaultMenuKey() {
        return new Keybind(GLFW.GLFW_KEY_RIGHT_SHIFT, Action.TOGGLE);
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof Keybind other && other.code == code;
    }

    @Override
    public int hashCode() {
        return code;
    }

    @Override
    public String toString() {
        return serializedName();
    }
}
