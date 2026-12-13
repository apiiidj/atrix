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
        return Component.literal(displayString());
    }

    /**
     * Nom lisible, sans dépendre d'une API de traduction qui peut changer :
     * table des touches courantes + repli « Touche <code> ».
     */
    public String displayString() {
        if (isMouse()) {
            return switch (mouseButton()) {
                case 0 -> "Clic gauche";
                case 1 -> "Clic droit";
                case 2 -> "Clic molette";
                default -> "Souris " + (mouseButton() + 1);
            };
        }
        String name = NAMES.get(code);
        return name != null ? name : "Touche " + code;
    }

    /** Noms français des touches les plus utilisées. */
    private static final java.util.Map<Integer, String> NAMES = new java.util.HashMap<>();

    static {
        NAMES.put(GLFW.GLFW_KEY_RIGHT_SHIFT, "Shift droit");
        NAMES.put(GLFW.GLFW_KEY_LEFT_SHIFT, "Shift gauche");
        NAMES.put(GLFW.GLFW_KEY_LEFT_CONTROL, "Ctrl gauche");
        NAMES.put(GLFW.GLFW_KEY_RIGHT_CONTROL, "Ctrl droit");
        NAMES.put(GLFW.GLFW_KEY_LEFT_ALT, "Alt gauche");
        NAMES.put(GLFW.GLFW_KEY_RIGHT_ALT, "Alt droit");
        NAMES.put(GLFW.GLFW_KEY_TAB, "Tab");
        NAMES.put(GLFW.GLFW_KEY_SPACE, "Espace");
        NAMES.put(GLFW.GLFW_KEY_ENTER, "Entrée");
        NAMES.put(GLFW.GLFW_KEY_BACKSPACE, "Retour arrière");
        NAMES.put(GLFW.GLFW_KEY_DELETE, "Suppr");
        NAMES.put(GLFW.GLFW_KEY_INSERT, "Inser");
        NAMES.put(GLFW.GLFW_KEY_HOME, "Origine");
        NAMES.put(GLFW.GLFW_KEY_END, "Fin");
        NAMES.put(GLFW.GLFW_KEY_PAGE_UP, "Page haut");
        NAMES.put(GLFW.GLFW_KEY_PAGE_DOWN, "Page bas");
        NAMES.put(GLFW.GLFW_KEY_UP, "Flèche haut");
        NAMES.put(GLFW.GLFW_KEY_DOWN, "Flèche bas");
        NAMES.put(GLFW.GLFW_KEY_LEFT, "Flèche gauche");
        NAMES.put(GLFW.GLFW_KEY_RIGHT, "Flèche droite");
        NAMES.put(GLFW.GLFW_KEY_CAPS_LOCK, "Verr. maj.");
        NAMES.put(GLFW.GLFW_KEY_GRAVE_ACCENT, "²");
        NAMES.put(GLFW.GLFW_KEY_MINUS, "-");
        NAMES.put(GLFW.GLFW_KEY_EQUAL, "=");
        NAMES.put(GLFW.GLFW_KEY_LEFT_BRACKET, "[");
        NAMES.put(GLFW.GLFW_KEY_RIGHT_BRACKET, "]");
        NAMES.put(GLFW.GLFW_KEY_SEMICOLON, ";");
        NAMES.put(GLFW.GLFW_KEY_APOSTROPHE, "'");
        NAMES.put(GLFW.GLFW_KEY_COMMA, ",");
        NAMES.put(GLFW.GLFW_KEY_PERIOD, ".");
        NAMES.put(GLFW.GLFW_KEY_SLASH, "/");
        NAMES.put(GLFW.GLFW_KEY_BACKSLASH, "\\");
        NAMES.put(GLFW.GLFW_KEY_F1, "F1");
        NAMES.put(GLFW.GLFW_KEY_F2, "F2");
        NAMES.put(GLFW.GLFW_KEY_F3, "F3");
        NAMES.put(GLFW.GLFW_KEY_F4, "F4");
        NAMES.put(GLFW.GLFW_KEY_F5, "F5");
        NAMES.put(GLFW.GLFW_KEY_F6, "F6");
        NAMES.put(GLFW.GLFW_KEY_F7, "F7");
        NAMES.put(GLFW.GLFW_KEY_F8, "F8");
        NAMES.put(GLFW.GLFW_KEY_F9, "F9");
        NAMES.put(GLFW.GLFW_KEY_F10, "F10");
        NAMES.put(GLFW.GLFW_KEY_F11, "F11");
        NAMES.put(GLFW.GLFW_KEY_F12, "F12");
        for (int i = GLFW.GLFW_KEY_A; i <= GLFW.GLFW_KEY_Z; i++) {
            NAMES.put(i, String.valueOf((char) ('A' + (i - GLFW.GLFW_KEY_A))));
        }
        for (int i = GLFW.GLFW_KEY_0; i <= GLFW.GLFW_KEY_9; i++) {
            NAMES.put(i, String.valueOf((char) ('0' + (i - GLFW.GLFW_KEY_0))));
        }
        for (int i = GLFW.GLFW_KEY_KP_0; i <= GLFW.GLFW_KEY_KP_9; i++) {
            NAMES.put(i, "Pavé " + (i - GLFW.GLFW_KEY_KP_0));
        }
    }

    /** Nom technique pour la sérialisation texte. */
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
