/*
 * This file is part of Atrix.
 *
 * Atrix is free software: you can redistribute it and/or modify it under the
 * terms of the GNU General Public License as published by the Free Software
 * Foundation, either version 3 of the License, or (at your option) any later
 * version.
 *
 * Atrix is distributed in the hope that it will be useful, but WITHOUT ANY
 * WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS
 * FOR A PARTICULAR PURPOSE. See the GNU General Public License for more
 * details.
 *
 * You should have received a copy of the GNU General Public License along with
 * Atrix. If not, see <https://www.gnu.org/licenses/>.
 */
package dev.atrix.util.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import org.joml.Matrix3x2fStack;

/**
 * Boîte à outils de dessin 2D (GUI et HUD).
 *
 * <p>Points d'attention pour 1.21.11 :
 * <ul>
 *   <li>{@link GuiGraphics#pose()} renvoie une pile de matrices <b>2D</b>
 *       ({@link Matrix3x2fStack}) : les opérations sont
 *       {@code pushMatrix()}, {@code popMatrix()},
 *       {@code translate(x, y)} et {@code scale(sx, sy)}.</li>
 *   <li>Après chaque modification de la pile, il faut appeler
 *       {@code guiGraphics.guiRenderState.up()} pour que les rectangles
 *       suivants soient projetés avec la nouvelle transformation.</li>
 *   <li>{@link GuiGraphics#fill(int, int, int, int, int)} attend des entiers
 *       et une couleur ARGB.</li>
 * </ul>
 *
 * <p>Aucune ressource externe : tout est dessiné avec les primitives
 * vanilla, ce qui garantit la compatibilité Sodium/Iris et évite de charger
 * une police ou une texture supplémentaires.
 */
public final class Render2D {
    private Render2D() {
    }

    // ------------------------------------------------------------------
    //  Couleurs
    // ------------------------------------------------------------------

    /** Compose une couleur ARGB à partir de composantes 0..255. */
    public static int rgba(int r, int g, int b, int a) {
        return (a & 0xFF) << 24 | (r & 0xFF) << 16 | (g & 0xFF) << 8 | (b & 0xFF);
    }

    /** Compose une couleur ARGB depuis RGB et une opacité 0..1. */
    public static int argb(int rgb, float alpha) {
        int a = Math.round(Math.clamp(alpha, 0.0f, 1.0f) * 255.0f);
        return (a << 24) | (rgb & 0x00FFFFFF);
    }

    /** Change l'opacité d'une couleur ARGB existante. */
    public static int withAlpha(int color, float alpha) {
        return argb(color, alpha);
    }

    /** Mélange linéaire entre deux couleurs ARGB. */
    public static int lerpColor(int from, int to, float t) {
        t = Math.clamp(t, 0.0f, 1.0f);
        int a = (int) (((from >>> 24) & 0xFF) + (((to >>> 24) & 0xFF) - ((from >>> 24) & 0xFF)) * t);
        int r = (int) (((from >>> 16) & 0xFF) + (((to >>> 16) & 0xFF) - ((from >>> 16) & 0xFF)) * t);
        int g = (int) (((from >>> 8) & 0xFF) + (((to >>> 8) & 0xFF) - ((from >>> 8) & 0xFF)) * t);
        int b = (int) ((from & 0xFF) + ((to & 0xFF) - (from & 0xFF)) * t);
        return a << 24 | r << 16 | g << 8 | b;
    }

    /** Extrait l'opacité 0..1 d'une couleur ARGB. */
    public static float alpha(int color) {
        return ((color >>> 24) & 0xFF) / 255.0f;
    }

    // ------------------------------------------------------------------
    //  Primitives
    // ------------------------------------------------------------------

    public static void rect(GuiGraphics g, double x, double y, double w, double h, int color) {
        g.fill((int) Math.round(x), (int) Math.round(y),
                (int) Math.round(x + w), (int) Math.round(y + h), color);
    }

    /**
     * Rectangle à coins arrondis.
     *
     * <p>Implémentation par lignes horizontales : on scanne chaque rangée de
     * pixels et on calcule son retrait par rapport au rayon. C'est plus
     * simple (et largement suffisant) qu'une triangulation, sans shader ni
     * texture — donc compatible avec n'importe quel pack de rendu.
     */
    public static void roundedRect(GuiGraphics g, double x, double y, double w, double h,
                                   double radius, int color) {
        if (w <= 0 || h <= 0) {
            return;
        }

        int ix = (int) Math.round(x);
        int iy = (int) Math.round(y);
        int iw = (int) Math.round(w);
        int ih = (int) Math.round(h);
        double r = Math.clamp(radius, 0.0, Math.min(iw, ih) / 2.0);

        if (r < 0.75) {
            g.fill(ix, iy, ix + iw, iy + ih, color);
            return;
        }

        // Partie centrale pleine.
        g.fill(ix, iy + (int) r, ix + iw, iy + ih - (int) r, color);

        // Lignes supérieures et inférieures, avec retrait circulaire.
        for (int row = 0; row < (int) Math.ceil(r); row++) {
            double dy = r - row - 0.5;
            double inset = r - Math.sqrt(Math.max(0.0, r * r - dy * dy));
            int x1 = ix + (int) Math.round(inset);
            int x2 = ix + iw - (int) Math.round(inset);
            if (x2 > x1) {
                g.fill(x1, iy + row, x2, iy + row + 1, color);
                g.fill(x1, iy + ih - row - 1, x2, iy + ih - row, color);
            }
        }
    }

    /** Contour d'un rectangle arrondi (1 px). */
    public static void roundedOutline(GuiGraphics g, double x, double y, double w, double h,
                                      double radius, int color) {
        roundedRect(g, x, y, w, 1, radius, color);
        roundedRect(g, x, y + h - 1, w, 1, radius, color);
        rect(g, x, y + radius, 1, Math.max(0, h - radius * 2), color);
        rect(g, x + w - 1, y + radius, 1, Math.max(0, h - radius * 2), color);
    }

    /** Dégradé vertical entre deux couleurs ARGB. */
    public static void verticalGradient(GuiGraphics g, double x, double y, double w, double h,
                                        int top, int bottom) {
        g.fillGradient((int) Math.round(x), (int) Math.round(y),
                (int) Math.round(x + w), (int) Math.round(y + h), top, bottom);
    }

    /** Petit "toggle" style iOS, animé par {@code progress} (0..1). */
    public static void toggle(GuiGraphics g, double x, double y, double w, double h,
                              float progress, int offColor, int onColor) {
        int bg = lerpColor(offColor, onColor, progress);
        roundedRect(g, x, y, w, h, h / 2.0, bg);

        double knob = h - 2;
        double knobX = x + 1 + (w - knob - 2) * Math.clamp(progress, 0.0f, 1.0f);
        roundedRect(g, knobX, y + 1, knob, knob, knob / 2.0, 0xFFFFFFFF);
    }

    /** Barre de progression fine (sliders, ping, etc.). */
    public static void progressBar(GuiGraphics g, double x, double y, double w, double h,
                                   float progress, int track, int fill) {
        roundedRect(g, x, y, w, h, h / 2.0, track);
        double filled = w * Math.clamp(progress, 0.0f, 1.0f);
        if (filled > 0.5) {
            roundedRect(g, x, y, filled, h, h / 2.0, fill);
        }
    }

    // ------------------------------------------------------------------
    //  Texte
    // ------------------------------------------------------------------

    public static int textWidth(Font font, String text) {
        return font.width(text);
    }

    public static void text(GuiGraphics g, Font font, String text, double x, double y, int color) {
        g.drawString(font, text, (int) Math.round(x), (int) Math.round(y), color, false);
    }

    public static void textShadow(GuiGraphics g, Font font, String text, double x, double y, int color) {
        g.drawString(font, text, (int) Math.round(x), (int) Math.round(y), color, true);
    }

    public static void textCentered(GuiGraphics g, Font font, String text, double cx, double y, int color) {
        g.drawCenteredString(font, Component.literal(text),
                (int) Math.round(cx), (int) Math.round(y), color);
    }

    public static void textRight(GuiGraphics g, Font font, String text, double right, double y, int color) {
        text(g, font, text, right - font.width(text), y, color);
    }

    /** Texte tronqué avec « … » s'il dépasse {@code maxWidth}. */
    public static String ellipsize(Font font, String text, double maxWidth) {
        if (font.width(text) <= maxWidth) {
            return text;
        }
        String dots = "…";
        int dotsWidth = font.width(dots);
        StringBuilder out = new StringBuilder();
        int width = 0;
        for (char c : text.toCharArray()) {
            int cw = font.width(String.valueOf(c));
            if (width + cw + dotsWidth > maxWidth) {
                break;
            }
            out.append(c);
            width += cw;
        }
        return out + dots;
    }

    // ------------------------------------------------------------------
    //  Transformations
    // ------------------------------------------------------------------

    public static void push(GuiGraphics g) {
        g.pose().pushMatrix();
    }

    public static void pop(GuiGraphics g) {
        g.pose().popMatrix();
        g.guiRenderState.up();
    }

    public static void translate(GuiGraphics g, double x, double y) {
        g.pose().translate((float) x, (float) y);
        g.guiRenderState.up();
    }

    public static void scale(GuiGraphics g, float sx, float sy) {
        g.pose().scale(sx, sy);
        g.guiRenderState.up();
    }

    /** Raccourci de compatibilité : la pile 2D est aussi un {@link PoseStack}-like. */
    public static Matrix3x2fStack pose(GuiGraphics g) {
        return g.pose();
    }
}
