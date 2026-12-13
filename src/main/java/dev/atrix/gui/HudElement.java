/*
 * This file is part of Atrix (GPL-3.0).
 */
package dev.atrix.gui;

import net.minecraft.client.gui.GuiGraphics;

/**
 * Élément de HUD déplaçable.
 *
 * <p>La position est exprimée en <b>coordonnées normalisées</b>
 * (0..1 par rapport à la taille de l'écran) : le HUD survit donc aux
 * changements de résolution, de taille de GUI ou de plein écran.
 */
public abstract class HudElement {
    private final String id;
    private final String name;
    private float x;
    private float y;
    private boolean enabled = true;

    /** Taille mesurée au dernier rendu (utilisée par l'éditeur). */
    protected double width;
    protected double height;

    protected HudElement(String id, String name, float x, float y) {
        this.id = id;
        this.name = name;
        this.x = x;
        this.y = y;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public float normalizedX() {
        return x;
    }

    public float normalizedY() {
        return y;
    }

    public void setNormalized(float nx, float ny) {
        this.x = Math.clamp(nx, 0.0f, 1.0f);
        this.y = Math.clamp(ny, 0.0f, 1.0f);
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public double getWidth() {
        return width;
    }

    public double getHeight() {
        return height;
    }

    /** Position en pixels pour une taille d'écran donnée. */
    public double pixelX(int screenWidth) {
        return Math.round(x * screenWidth);
    }

    public double pixelY(int screenHeight) {
        return Math.round(y * screenHeight);
    }

    /** Dessine l'élément ; les sous-classes mettent à jour width/height. */
    public abstract void render(GuiGraphics graphics, Theme theme, double x, double y);

    /** Vrai si l'élément a des données à afficher (monde connecté…). */
    public boolean shouldRender() {
        return enabled;
    }

    public com.google.gson.JsonObject saveTo() {
        com.google.gson.JsonObject o = new com.google.gson.JsonObject();
        o.addProperty("x", x);
        o.addProperty("y", y);
        o.addProperty("enabled", enabled);
        return o;
    }

    public void loadFrom(com.google.gson.JsonObject o) {
        if (o == null) {
            return;
        }
        if (o.has("x")) x = o.get("x").getAsFloat();
        if (o.has("y")) y = o.get("y").getAsFloat();
        if (o.has("enabled")) enabled = o.get("enabled").getAsBoolean();
    }
}
