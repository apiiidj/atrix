/*
 * This file is part of Atrix (GPL-3.0).
 */
package dev.atrix.gui;

import dev.atrix.core.Module;
import dev.atrix.core.setting.BlockListSetting;
import dev.atrix.core.setting.BoolSetting;
import dev.atrix.core.setting.ColorSetting;
import dev.atrix.core.setting.EnumSetting;
import dev.atrix.core.setting.NumberSetting;
import dev.atrix.core.setting.Setting;
import dev.atrix.core.setting.StringSetting;
import dev.atrix.gui.widget.BindCapture;
import dev.atrix.util.render.Render2D;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

import java.util.ArrayList;
import java.util.List;

/**
 * Panneau de réglages d'un module (ouvert au clic droit).
 *
 * <p>Chaque type de setting a son widget : interrupteur pour les booléens,
 * slider pour les nombres, cyclage pour les énumérations, pastilles pour les
 * couleurs, résumé + liste pour les blocs.
 */
public final class SettingsPanel {
    private static final int[] SWATCHES = {
            0xFF7C5CFF, 0xFF4F9BFF, 0xFF44D6A8, 0xFFE0C05A,
            0xFFE05A5A, 0xFFF07AC0, 0xFFFFFFFF, 0xFF000000
    };

    private double x;
    private double y;
    private double width;
    private double height;
    private double scroll;

    private NumberSetting dragging;

    public void setBounds(double x, double y, double width, double height) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
    }

    public void reset() {
        scroll = 0;
        dragging = null;
    }

    public void scroll(double amount) {
        scroll = Math.clamp(scroll + amount, 0, 4000);
    }

    public boolean contains(double mx, double my) {
        return mx >= x && mx <= x + width && my >= y && my <= y + height;
    }

    // ------------------------------------------------------------------
    //  Rendu
    // ------------------------------------------------------------------

    public void render(GuiGraphics graphics, Theme theme, double mouseX, double mouseY,
                       Module module, float delta) {
        Minecraft mc = Minecraft.getInstance();
        Render2D.roundedRect(graphics, x, y, width, height, theme.radius(),
                Render2D.withAlpha(theme.bgAlt(), 0.55f));
        graphics.enableScissor((int) x, (int) y, (int) (x + width), (int) (y + height));

        double cursorY = y + 8 - scroll;

        // En-tête : nom + description + état.
        Render2D.text(graphics, mc.font, module.getName(), x + 10, cursorY, theme.text());
        boolean on = module.isEnabled();
        Render2D.roundedRect(graphics, x + width - 46, cursorY - 2, 36, 12, 6,
                on ? theme.accent(0.9f) : Render2D.withAlpha(theme.textDim(), 0.3f));
        Render2D.textCentered(graphics, mc.font, on ? "ON" : "OFF", x + width - 28, cursorY + 1,
                0xFFFFFFFF);
        cursorY += 14;

        List<String> wrapped = wrap(mc, module.getDescription(), width - 20);
        for (String line : wrapped) {
            Render2D.text(graphics, mc.font, line, x + 10, cursorY, theme.textDim());
            cursorY += 10;
        }
        cursorY += 4;

        // Keybind du module.
        Render2D.roundedRect(graphics, x + 10, cursorY, width - 20, 20, 5,
                Render2D.withAlpha(theme.bg(), 0.9f));
        String bindText = BindCapture.isCapturing() && BindCapture.target() == module
                ? "Appuie sur une touche… (Échap annule, Suppr retire)"
                : "Bind : " + (module.getKeybind() == null ? "aucune" : module.getKeybind().displayString());
        Render2D.text(graphics, mc.font,
                Render2D.ellipsize(mc.font, bindText, width - 36), x + 16, cursorY + 6,
                theme.text());
        cursorY += 26;

        Render2D.rect(graphics, x + 10, cursorY, width - 20, 1,
                Render2D.withAlpha(theme.textDim(), 0.25f));
        cursorY += 8;

        for (Setting<?> setting : module.getSettings().visible()) {
            cursorY = renderSetting(graphics, theme, mc, setting, cursorY, mouseX, mouseY);
            cursorY += 4;
        }

        // Pied : favori + réinitialiser.
        cursorY += 4;
        Render2D.roundedRect(graphics, x + 10, cursorY, (width - 24) / 2, 18, 5, theme.bg());
        Render2D.textCentered(graphics, mc.font, module.isFavorite() ? "★ Favori" : "☆ Favori",
                x + 10 + (width - 24) / 4, cursorY + 5,
                module.isFavorite() ? 0xFFFFCC55 : theme.textDim());
        Render2D.roundedRect(graphics, x + 10 + (width - 24) / 2 + 4, cursorY,
                (width - 24) / 2, 18, 5, theme.bg());
        Render2D.textCentered(graphics, mc.font, "Réinitialiser",
                x + 10 + (width - 24) / 2 + 4 + (width - 24) / 4, cursorY + 5, theme.textDim());

        graphics.disableScissor();
    }

    private double renderSetting(GuiGraphics graphics, Theme theme, Minecraft mc, Setting<?> setting,
                                 double cursorY, double mouseX, double mouseY) {
        if (setting instanceof BoolSetting bool) {
            Render2D.text(graphics, mc.font, setting.getName(), x + 12, cursorY + 2, theme.text());
            double tw = width - 46;
            Render2D.toggle(graphics, x + tw, cursorY, 26, 13, bool.get() ? 1f : 0f,
                    Render2D.withAlpha(theme.textDim(), 0.35f), theme.accent());
            return cursorY + 16;
        }

        if (setting instanceof NumberSetting number) {
            Render2D.text(graphics, mc.font, setting.getName(), x + 12, cursorY, theme.text());
            Render2D.textRight(graphics, mc.font, number.displayValue(), x + width - 12,
                    cursorY, theme.accent());
            double barY = cursorY + 13;
            Render2D.progressBar(graphics, x + 12, barY, width - 24, 4, number.progress(),
                    Render2D.withAlpha(theme.textDim(), 0.3f), theme.accent());
            double knobX = x + 12 + (width - 24) * number.progress();
            Render2D.roundedRect(graphics, knobX - 3, barY - 2.5, 6, 9, 3, 0xFFFFFFFF);
            return cursorY + 24;
        }

        if (setting instanceof EnumSetting<?> en) {
            Render2D.text(graphics, mc.font, setting.getName(), x + 12, cursorY + 2, theme.text());
            String label = Render2D.ellipsize(mc.font, en.displayValue(), width - 130);
            Render2D.roundedRect(graphics, x + width - 110, cursorY, 98, 15, 4,
                    Render2D.withAlpha(theme.accent(), 0.25f));
            Render2D.textCentered(graphics, mc.font, label, x + width - 61, cursorY + 4, theme.text());
            return cursorY + 19;
        }

        if (setting instanceof ColorSetting color) {
            Render2D.text(graphics, mc.font, setting.getName(), x + 12, cursorY + 1, theme.text());
            double sw = 15;
            double startX = x + width - 12 - SWATCHES.length * (sw + 4);
            for (int i = 0; i < SWATCHES.length; i++) {
                double sx = startX + i * (sw + 4);
                Render2D.roundedRect(graphics, sx, cursorY, sw, sw, 3, SWATCHES[i]);
                if ((color.getColor() & 0xFFFFFF) == (SWATCHES[i] & 0xFFFFFF)) {
                    Render2D.roundedOutline(graphics, sx - 1, cursorY - 1, sw + 2, sw + 2, 3,
                            0xFFFFFFFF);
                }
            }
            return cursorY + 20;
        }

        if (setting instanceof BlockListSetting blocks) {
            Render2D.text(graphics, mc.font, setting.getName(), x + 12, cursorY, theme.text());
            Render2D.textRight(graphics, mc.font, blocks.displayValue(), x + width - 12,
                    cursorY, theme.accent());
            Render2D.text(graphics, mc.font,
                    Render2D.ellipsize(mc.font, blocks.namesPreview(), width - 24),
                    x + 12, cursorY + 11, theme.textDim());
            return cursorY + 24;
        }

        if (setting instanceof StringSetting string) {
            Render2D.text(graphics, mc.font, setting.getName(), x + 12, cursorY, theme.text());
            Render2D.roundedRect(graphics, x + 12, cursorY + 12, width - 24, 15, 4, theme.bg());
            Render2D.text(graphics, mc.font,
                    Render2D.ellipsize(mc.font, string.get(), width - 34), x + 17, cursorY + 16,
                    theme.textDim());
            return cursorY + 31;
        }

        Render2D.text(graphics, mc.font, setting.getName() + " : " + setting.displayValue(),
                x + 12, cursorY, theme.textDim());
        return cursorY + 13;
    }

    // ------------------------------------------------------------------
    //  Entrées
    // ------------------------------------------------------------------

    /** @return vrai si le clic a été consommé par le panneau */
    public boolean mouseClicked(double mx, double my, int button, Module module) {
        if (!contains(mx, my)) {
            return false;
        }

        double cursorY = y + 8 - scroll;

        // En-tête + description.
        Module ignored = module;
        cursorY += 14;
        Minecraft mc = Minecraft.getInstance();
        cursorY += wrap(mc, module.getDescription(), width - 20).size() * 10;
        cursorY += 4;

        // Bouton Bind.
        if (mx >= x + 10 && mx <= x + width - 10 && my >= cursorY && my <= cursorY + 20) {
            BindCapture.start(module);
            return true;
        }
        cursorY += 26 + 8;

        for (Setting<?> setting : module.getSettings().visible()) {
            if (setting instanceof BoolSetting bool) {
                if (my >= cursorY && my <= cursorY + 16) {
                    bool.toggle();
                    return true;
                }
                cursorY += 16 + 4;
            } else if (setting instanceof NumberSetting number) {
                if (my >= cursorY + 9 && my <= cursorY + 22) {
                    dragging = number;
                    number.setFromProgress((float) ((mx - (x + 12)) / (width - 24)));
                    return true;
                }
                if (my >= cursorY && my <= cursorY + 24) {
                    number.setFromProgress((float) ((mx - (x + 12)) / (width - 24)));
                    return true;
                }
                cursorY += 24 + 4;
            } else if (setting instanceof EnumSetting<?> en) {
                if (my >= cursorY && my <= cursorY + 19) {
                    en.cycle(button == 1 ? -1 : 1);
                    return true;
                }
                cursorY += 19 + 4;
            } else if (setting instanceof ColorSetting color) {
                if (my >= cursorY && my <= cursorY + 20) {
                    double sw = 15;
                    double startX = x + width - 12 - SWATCHES.length * (sw + 4);
                    for (int i = 0; i < SWATCHES.length; i++) {
                        double sx = startX + i * (sw + 4);
                        if (mx >= sx && mx <= sx + sw) {
                            color.set((color.getColor() & 0xFF000000) | (SWATCHES[i] & 0xFFFFFF));
                            return true;
                        }
                    }
                }
                cursorY += 20 + 4;
            } else if (setting instanceof BlockListSetting) {
                cursorY += 24 + 4;
            } else if (setting instanceof StringSetting) {
                cursorY += 31 + 4;
            } else {
                cursorY += 13 + 4;
            }
        }

        // Pied : favori / réinitialiser.
        cursorY += 4;
        if (my >= cursorY && my <= cursorY + 18) {
            if (mx <= x + width / 2) {
                module.setFavorite(!module.isFavorite());
            } else {
                module.resetSettings();
            }
            return true;
        }

        return true;
    }

    public boolean mouseDragged(double mx) {
        if (dragging != null) {
            dragging.setFromProgress((float) ((mx - (x + 12)) / (width - 24)));
            return true;
        }
        return false;
    }

    public void mouseReleased() {
        dragging = null;
    }

    /** Découpe un texte en lignes tenant dans {@code maxWidth}. */
    private static List<String> wrap(Minecraft mc, String text, double maxWidth) {
        List<String> lines = new ArrayList<>();
        if (text == null || text.isEmpty()) {
            return lines;
        }
        StringBuilder current = new StringBuilder();
        for (String word : text.split(" ")) {
            String candidate = current.isEmpty() ? word : current + " " + word;
            if (mc.font.width(candidate) > maxWidth && !current.isEmpty()) {
                lines.add(current.toString());
                current = new StringBuilder(word);
            } else {
                current = new StringBuilder(candidate);
            }
        }
        if (!current.isEmpty()) {
            lines.add(current.toString());
        }
        return lines;
    }
}
