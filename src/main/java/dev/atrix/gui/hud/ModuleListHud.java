/*
 * This file is part of Atrix (GPL-3.0).
 */
package dev.atrix.gui.hud;

import dev.atrix.AtrixClient;
import dev.atrix.core.Module;
import dev.atrix.gui.HudElement;
import dev.atrix.gui.Theme;
import dev.atrix.util.render.Render2D;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Liste des modules actifs, triée par largeur décroissante. */
public class ModuleListHud extends HudElement {
    private final Minecraft mc = Minecraft.getInstance();

    public ModuleListHud() {
        super("module_list", "Modules actifs", 0.01f, 0.06f);
    }

    @Override
    public void render(GuiGraphics graphics, Theme theme, double x, double y) {
        List<Module> active = new ArrayList<>(AtrixClient.get().modules().enabled());
        if (active.isEmpty()) {
            width = 0;
            height = 0;
            return;
        }
        active.sort(Comparator.comparingInt((Module m) -> mc.font.width(m.getName())).reversed());

        double rowHeight = 13;
        double padding = 4;
        width = 0;
        for (Module module : active) {
            width = Math.max(width, mc.font.width(module.getName()) + padding * 3);
        }
        width += 4;
        height = active.size() * rowHeight + padding * 2;

        Render2D.roundedRect(graphics, x, y, width, height, theme.radius(), theme.bg());

        double cursorY = y + padding;
        for (Module module : active) {
            float anim = module.getAnimation().get();
            Render2D.text(graphics, mc.font, module.getName(), x + padding + 3, cursorY + 3,
                    Render2D.lerpColor(theme.textDim(), theme.text(), anim));

            // Barre d'accent à gauche de chaque ligne.
            Render2D.rect(graphics, x, cursorY - 0.5, 2, rowHeight,
                    Render2D.withAlpha(theme.accent(), 0.35f + 0.35f * anim));
            cursorY += rowHeight;
        }
    }
}
