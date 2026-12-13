/*
 * This file is part of Atrix (GPL-3.0).
 */
package dev.atrix.gui.hud;

import dev.atrix.gui.HudElement;
import dev.atrix.gui.Theme;
import dev.atrix.util.render.Render2D;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;

/** Coordonnées du joueur + dimension. */
public class CoordsHud extends HudElement {
    private final Minecraft mc = Minecraft.getInstance();

    public CoordsHud() {
        super("coords", "Coordonnées", 0.01f, 0.90f);
    }

    @Override
    public boolean shouldRender() {
        return super.shouldRender() && mc.player != null;
    }

    @Override
    public void render(GuiGraphics graphics, Theme theme, double x, double y) {
        LocalPlayer player = mc.player;
        if (player == null) {
            return;
        }
        BlockPos pos = player.blockPosition();
        String coords = String.format("XYZ  %d  %d  %d", pos.getX(), pos.getY(), pos.getZ());
        String dim = dimShortName();

        double textW = mc.font.width(coords);
        double dimW = mc.font.width(dim);
        width = Math.max(textW, dimW) + 12;
        height = 30;

        Render2D.roundedRect(graphics, x, y, width, height, theme.radius(), theme.bg());
        Render2D.roundedRect(graphics, x, y, 3, height, 2, theme.accent());
        Render2D.text(graphics, mc.font, coords, x + 8, y + 5, theme.text());
        Render2D.text(graphics, mc.font, dim, x + 8, y + 17, theme.textDim());
    }

    private String dimShortName() {
        if (mc.level == null) {
            return "—";
        }
        // En 1.21.11, Level#dimension() renvoie une ResourceKey dont le
        // toString() (ex. « ResourceKey[minecraft:dimension / minecraft:overworld] »)
        // reste la façon la plus stable d'obtenir un libellé.
        String raw = String.valueOf(mc.level.dimension());
        if (raw.contains("overworld")) {
            return "Overworld";
        }
        if (raw.contains("the_nether")) {
            return "Nether";
        }
        if (raw.contains("the_end")) {
            return "End";
        }
        int slash = raw.lastIndexOf('/');
        return slash >= 0 && slash + 1 < raw.length()
                ? raw.substring(slash + 1).replace("]", "") : raw;
    }
}
