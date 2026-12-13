/*
 * This file is part of Atrix (GPL-3.0).
 */
package dev.atrix.gui.hud;

import dev.atrix.gui.HudElement;
import dev.atrix.gui.Theme;
import dev.atrix.util.render.Render2D;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/** Compteur de FPS et mémoire indicative. */
public class FpsHud extends HudElement {
    private final Minecraft mc = Minecraft.getInstance();

    public FpsHud() {
        super("fps", "FPS", 0.90f, 0.01f);
    }

    @Override
    public void render(GuiGraphics graphics, Theme theme, double x, double y) {
        int fps = mc.getFps();
        String label = fps + " FPS";
        double textW = mc.font.width(label);
        width = textW + 14;
        height = 14;

        // Aligné à droite de l'ancre : x est la position du coin gauche.
        Render2D.roundedRect(graphics, x, y, width, height, 4, theme.bg());
        int color = fps >= 60 ? theme.text() : (fps >= 30 ? 0xFFE0C05A : theme.danger());
        Render2D.text(graphics, mc.font, label, x + 7, y + 3, color);
    }
}
