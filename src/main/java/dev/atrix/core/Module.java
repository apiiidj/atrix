/*
 * This file is part of Atrix (GPL-3.0).
 */
package dev.atrix.core;

import com.google.gson.JsonObject;
import dev.atrix.core.keybind.Keybind;
import dev.atrix.core.setting.Settings;
import dev.atrix.util.Animation;
import dev.atrix.util.Log;
import net.minecraft.client.Minecraft;

/**
 * Classe de base de tous les modules.
 *
 * <p>Un module est d'abord un <b>état</b> (activé ou non) et un
 * <b>ensemble de réglages</b>. Le comportement se déclare en s'abonnant au
 * {@link dev.atrix.core.event.EventBus} dans {@link #onEnable()} : le bus
 * ignore automatiquement les handlers d'un module désactivé, ce qui évite
 * tout oubli de désabonnement.
 */
public abstract class Module {
    protected static final Minecraft mc = Minecraft.getInstance();

    private final String id;
    private final String name;
    private final Category category;
    private final String description;
    /** Réglages du module (protégé : les sous-classes y ajoutent les leurs). */
    protected final Settings settings = new Settings();

    private boolean enabled;
    /** Animation 0..1 pilotant le toggle dans le ClickGUI. */
    private final Animation animation = new Animation(0f, 0.25f);

    private Keybind keybind;
    private boolean favorite;

    protected Module(String id, String name, Category category, String description) {
        this.id = id;
        this.name = name;
        this.category = category;
        this.description = description;
    }

    // ------------------------------------------------------------------
    //  Identité
    // ------------------------------------------------------------------

    /** Identifiant stable utilisé dans les configs et les commandes. */
    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public Category getCategory() {
        return category;
    }

    public String getDescription() {
        return description;
    }

    public Settings getSettings() {
        return settings;
    }

    public Keybind getKeybind() {
        return keybind;
    }

    public void setKeybind(Keybind keybind) {
        this.keybind = keybind;
        ConfigManager.getInstance().markDirty();
    }

    public boolean isFavorite() {
        return favorite;
    }

    public void setFavorite(boolean favorite) {
        this.favorite = favorite;
        ConfigManager.getInstance().markDirty();
    }

    // ------------------------------------------------------------------
    //  État
    // ------------------------------------------------------------------

    public boolean isEnabled() {
        return enabled;
    }

    public Animation getAnimation() {
        return animation;
    }

    /** Active ou désactive le module. Idempotent. */
    public final void setEnabled(boolean state) {
        if (this.enabled == state) {
            return;
        }
        this.enabled = state;
        animation.set(state ? 1f : 0f);

        try {
            if (state) {
                onEnable();
                Log.debug("Module activé : " + id);
            } else {
                onDisable();
                Log.debug("Module désactivé : " + id);
            }
        } catch (Throwable t) {
            // Un module défectueux ne doit pas faire planter le jeu.
            Log.error("Erreur lors du changement d'état du module " + id, t);
            this.enabled = false;
        }

        ConfigManager.getInstance().markDirty();
    }

    public final void toggle() {
        setEnabled(!enabled);
    }

    /** Appelé à l'activation. Les sous-classes s'abonnent ici. */
    protected void onEnable() {
    }

    /** Appelé à la désactivation (le bus nettoie ses abonnements tout seul). */
    protected void onDisable() {
    }

    /** Vrai si le module peut tourner maintenant (monde + joueur présents). */
    protected boolean inGame() {
        return mc.player != null && mc.level != null;
    }

    // ------------------------------------------------------------------
    //  (Dé)sérialisation
    // ------------------------------------------------------------------

    public JsonObject saveState() {
        JsonObject object = new JsonObject();
        object.addProperty("enabled", enabled);
        object.addProperty("favorite", favorite);
        if (keybind != null) {
            object.add("keybind", keybind.toJson());
        }
        object.add("settings", settings.toJson());
        return object;
    }

    /**
     * Charge l'état. L'activation passe bien par {@link #setEnabled(boolean)}
     * pour que {@code onEnable()} soit exécuté (abonnements reconstruits).
     */
    public void loadState(JsonObject object) {
        if (object == null) {
            return;
        }
        if (object.has("favorite")) {
            favorite = object.get("favorite").getAsBoolean();
        }
        if (object.has("keybind") && object.get("keybind").isJsonObject()) {
            keybind = Keybind.fromJson(object.getAsJsonObject("keybind"));
        }
        if (object.has("settings") && object.get("settings").isJsonObject()) {
            settings.fromJson(object.getAsJsonObject("settings"));
        }
        if (object.has("enabled") && object.get("enabled").getAsBoolean()) {
            setEnabled(true);
        }
    }

    /** Remet les réglages à leurs valeurs par défaut (garde l'état activé). */
    public void resetSettings() {
        settings.resetAll();
        ConfigManager.getInstance().markDirty();
    }
}
