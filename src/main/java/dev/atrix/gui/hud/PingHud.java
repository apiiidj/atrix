/*
 * This file is part of Atrix (GPL-3.0).
 */
package dev.atrix.gui.hud;

import dev.atrix.gui.HudElement;
import dev.atrix.gui.Theme;
import dev.atrix.util.render.Render2D;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.PlayerInfo;

/** Latence réseau vers le serveur courant. */
public class PingHud extends HudElement {
    private final Minecraft mc = Minecraft.getInstance();

    public PingHud() {
        super("ping", "Ping", 0.90f, 0.05f);
    }

    @Override
    public boolean shouldRender() {
        return super.shouldRender() && mc.getConnection() != null && mc.player != null;
    }

    @Override
    public void render(GuiGraphics graphics, Theme theme, double x, double y) {
        int ping = currentPing();
        String label = ping + " ms";
        double textW = mc.font.width(label);
        width = textW + 14;
        height = 14;

        Render2D.roundedRect(graphics, x, y, width, height, 4, theme.bg());
        int color = ping < 80 ? theme.text() : (ping < 160 ? 0xFFE0C05A : theme.danger());
        Render2D.text(graphics, mc.font, label, x + 7, y + 3, color);
    }

    private int currentPing() {
        if (mc.player == null || mc.getConnection() == null) {
            return 0;
        }
        PlayerInfo info = mc.getConnection().getPlayerInfo(mc.player.getUUID());
        return info == null ? 0 : info.getLatency();
    }
}
