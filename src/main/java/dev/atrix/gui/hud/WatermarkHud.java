/*
 * This file is part of Atrix (GPL-3.0).
 */
package dev.atrix.gui.hud;

import dev.atrix.gui.HudElement;
import dev.atrix.gui.Theme;
import dev.atrix.util.render.Render2D;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/** Signature « Atrix » discrète en haut à gauche. */
public class WatermarkHud extends HudElement {
    private final Minecraft mc = Minecraft.getInstance();

    public WatermarkHud() {
        super("watermark", "Signature Atrix", 0.01f, 0.01f);
    }

    @Override
    public void render(GuiGraphics graphics, Theme theme, double x, double y) {
        String label = "Atrix";
        double textW = mc.font.width(label);
        width = textW + 26;
        height = 15;

        Render2D.roundedRect(graphics, x, y, width, height, 4, theme.bg());
        Render2D.roundedRect(graphics, x, y, 3, height, 2, theme.accent());
        Render2D.text(graphics, mc.font, label, x + 9, y + 4, theme.text());

        String version = "v" + dev.atrix.AtrixClient.VERSION;
        Render2D.text(graphics, mc.font, version, x + 12 + textW, y + 4, theme.textDim());
        width = textW + mc.font.width(version) + 18;
    }
}
