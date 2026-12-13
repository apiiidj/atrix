/*
 * This file is part of Atrix (GPL-3.0).
 */
package dev.atrix.gui;

import com.google.gson.JsonObject;
import dev.atrix.AtrixClient;
import dev.atrix.gui.hud.CoordsHud;
import dev.atrix.gui.hud.FpsHud;
import dev.atrix.gui.hud.ModuleListHud;
import dev.atrix.gui.hud.PingHud;
import dev.atrix.gui.hud.WatermarkHud;
import dev.atrix.util.render.Render2D;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

import java.util.ArrayList;
import java.util.List;

/** Gestionnaire du HUD : liste d'éléments, rendu, édition et persistance. */
public final class HudManager {
    private static final HudManager INSTANCE = new HudManager();

    private final Minecraft mc = Minecraft.getInstance();
    private final List<HudElement> elements = new ArrayList<>();

    private HudManager() {
        elements.add(new WatermarkHud());
        elements.add(new ModuleListHud());
        elements.add(new CoordsHud());
        elements.add(new FpsHud());
        elements.add(new PingHud());
    }

    public static HudManager get() {
        return INSTANCE;
    }

    public List<HudElement> elements() {
        return elements;
    }

    /** Rendu complet du HUD (appelé depuis la couche Fabric). */
    public void render(GuiGraphics graphics) {
        if (mc.player == null || mc.level == null || mc.options.hideGui) {
            return;
        }
        Theme theme = AtrixClient.get().theme();

        // Échelle du HUD : on suit les préférences de GUI du joueur.
        double scale = mc.getWindow().getGuiScale();
        int width = (int) Math.ceil(mc.getWindow().getWidth() / scale);
        int height = (int) Math.ceil(mc.getWindow().getHeight() / scale);

        for (HudElement element : elements) {
            if (!element.shouldRender()) {
                continue;
            }
            double x = element.pixelX(width);
            double y = element.pixelY(height);
            Render2D.push(graphics);
            element.render(graphics, theme, x, y);
            Render2D.pop(graphics);
        }
    }

    /** Applique un déplacement en coordonnées écran (utilisé par l'éditeur). */
    public void moveTo(HudElement element, double mouseX, double mouseY,
                       int screenWidth, int screenHeight) {
        float nx = (float) Math.clamp(mouseX / screenWidth, 0.0, 1.0);
        float ny = (float) Math.clamp(mouseY / screenHeight, 0.0, 1.0);
        element.setNormalized(nx, ny);
    }

    public void resetPositions() {
        float[][] defaults = {
                {0.01f, 0.01f},   // watermark
                {0.01f, 0.06f},   // module list
                {0.01f, 0.90f},   // coords
                {0.90f, 0.01f},   // fps
                {0.90f, 0.05f}    // ping
        };
        for (int i = 0; i < elements.size() && i < defaults.length; i++) {
            elements.get(i).setNormalized(defaults[i][0], defaults[i][1]);
            elements.get(i).setEnabled(true);
        }
    }

    public JsonObject saveTo() {
        JsonObject o = new JsonObject();
        for (HudElement element : elements) {
            o.add(element.getId(), element.saveTo());
        }
        return o;
    }

    public void loadFrom(JsonObject o) {
        if (o == null) {
            return;
        }
        for (HudElement element : elements) {
            if (o.has(element.getId()) && o.get(element.getId()).isJsonObject()) {
                element.loadFrom(o.getAsJsonObject(element.getId()));
            }
        }
    }
}
