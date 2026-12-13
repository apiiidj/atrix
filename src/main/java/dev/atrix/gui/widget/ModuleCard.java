/*
 * This file is part of Atrix (GPL-3.0).
 */
package dev.atrix.gui.widget;

import dev.atrix.core.Module;
import dev.atrix.gui.ClickGuiScreen;
import dev.atrix.gui.Theme;
import dev.atrix.util.Animation;
import dev.atrix.util.render.Render2D;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Carte d'un module dans le ClickGUI.
 *
 * <p>Interactions :
 * <ul>
 *   <li>clic gauche : activer / désactiver ;</li>
 *   <li>clic droit : ouvrir les réglages du module ;</li>
 *   <li>bouton ★ : favori ;</li>
 *   <li>bouton « Bind » : capture de touche (voir {@link BindCapture}).</li>
 * </ul>
 */
public final class ModuleCard {
    public static final double HEIGHT = 24;

    private final Module module;
    private final Animation hover = new Animation(0f, 0.3f);
    private final Animation toggle = new Animation(0f, 0.3f);

    private double x;
    private double y;
    private double width;

    public ModuleCard(Module module) {
        this.module = module;
        this.toggle.snap(module.isEnabled() ? 1 : 0);
    }

    public Module module() {
        return module;
    }

    public double y() {
        return y;
    }

    public void setBounds(double x, double y, double width) {
        this.x = x;
        this.y = y;
        this.width = width;
    }

    public boolean contains(double mx, double my) {
        return mx >= x && mx <= x + width && my >= y && my <= y + HEIGHT;
    }

    public boolean isBindHovered(double mx, double my) {
        return mx >= bindX() && mx <= bindX() + bindWidth()
                && my >= y + 5 && my <= y + 18;
    }

    public boolean isStarHovered(double mx, double my) {
        double sx = x + width - 16;
        return mx >= sx && mx <= sx + 11 && my >= y + 6 && my <= y + 17;
    }

    private double bindX() {
        return isCapturing() ? x + 44 : x + width - 62;
    }

    private double bindWidth() {
        return 42;
    }

    private boolean isCapturing() {
        return BindCapture.isCapturing() && BindCapture.target() == module;
    }

    public void render(GuiGraphics graphics, Theme theme, double mouseX, double mouseY,
                       ClickGuiScreen parent, float delta) {
        Minecraft mc = Minecraft.getInstance();
        hover.set(contains(mouseX, mouseY) ? 1f : 0f);
        toggle.set(module.isEnabled() ? 1f : 0f);
        hover.update(delta);
        toggle.update(delta);

        float hv = hover.get();
        float tv = toggle.get();

        // Fond de carte, éclairci au survol.
        int base = Render2D.lerpColor(theme.bg(), theme.bgAlt(), hv * 0.85f);
        if (module.isEnabled()) {
            base = Render2D.lerpColor(base, Render2D.withAlpha(theme.accent(), 0.22f), tv);
        }
        Render2D.roundedRect(graphics, x, y, width, HEIGHT, theme.radius(), base);

        // Barre d'accent à gauche quand le module est actif.
        if (tv > 0.01f) {
            Render2D.roundedRect(graphics, x, y + HEIGHT * (1 - tv) / 2, 3,
                    HEIGHT * tv, 2, theme.accent());
        }

        String label = Render2D.ellipsize(mc.font, module.getName(), width - 110);
        int labelColor = Render2D.lerpColor(theme.textDim(), theme.text(), tv);
        Render2D.text(graphics, mc.font, label, x + 10, y + 8, labelColor);

        // Favori.
        double starX = x + width - 16;
        Render2D.text(graphics, mc.font, module.isFavorite() ? "★" : "☆", starX, y + 7,
                module.isFavorite() ? 0xFFFFCC55 : theme.textDim());

        // Bouton Bind.
        boolean capturing = isCapturing();
        double bx = bindX();
        int bindBg = capturing ? theme.accent(0.85f)
                : Render2D.lerpColor(theme.bg(), theme.accent(), 0.18f);
        Render2D.roundedRect(graphics, bx, y + 5, bindWidth(), 14, 4, bindBg);

        String bindLabel;
        int bindColor = theme.text();
        if (capturing) {
            bindLabel = "…";
            bindColor = 0xFFFFFFFF;
        } else if (module.getKeybind() != null) {
            bindLabel = Render2D.ellipsize(mc.font, module.getKeybind().displayString(), 38);
        } else {
            bindLabel = "Bind";
            bindColor = theme.textDim();
        }
        Render2D.textCentered(graphics, mc.font, bindLabel, bx + bindWidth() / 2, y + 8, bindColor);

        // Indicateur si l'état n'a pas pu être appliqué (module sans support).
        if (parent != null && parent.isBindConflictFlash(module)) {
            Render2D.roundedOutline(graphics, x - 1, y - 1, width + 2, HEIGHT + 2, theme.radius(),
                    theme.danger());
        }
    }

    /** Hauteur nécessaire pour la carte (identique pour toutes). */
    public static double height() {
        return HEIGHT;
    }
}
