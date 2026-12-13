/*
 * This file is part of Atrix (GPL-3.0).
 */
package dev.atrix.gui;

import dev.atrix.AtrixClient;
import dev.atrix.util.render.Render2D;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/**
 * Tutoriel de premier lancement, en trois étapes.
 *
 * <p>Étape 1 : présentation. Étape 2 : « Appuie sur Shift droit pour ouvrir
 * le menu ». Étape 3 : binds, profils et HUD. À la fin, on marque
 * l'onboarding comme terminé et on propose d'ouvrir le menu.
 */
public class OnboardingScreen extends Screen {
    private final Minecraft mc = Minecraft.getInstance();
    private final Screen parent;
    private int step;

    public OnboardingScreen(Screen parent) {
        super(Component.literal("Bienvenue dans Atrix"));
        this.parent = parent;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        super.renderBackground(graphics, mouseX, mouseY, delta);
        Render2D.rect(graphics, 0, 0, width, height, 0x99000000);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        Theme theme = AtrixClient.get().theme();
        double w = 420;
        double h = 240;
        double x = (width - w) / 2;
        double y = (height - h) / 2;

        Render2D.roundedRect(graphics, x, y, w, h, theme.radius() + 3, theme.bg());
        Render2D.roundedOutline(graphics, x, y, w, h, theme.radius() + 3, theme.accent(0.6f));

        // Progression.
        for (int i = 0; i < 3; i++) {
            Render2D.roundedRect(graphics, x + 18 + i * 16, y + 18, 12, 3, 1.5,
                    i <= step ? theme.accent() : Render2D.withAlpha(theme.textDim(), 0.35f));
        }

        String title;
        String[] lines;
        switch (step) {
            case 0 -> {
                title = "Bienvenue dans Atrix";
                lines = new String[]{
                        "Un seul mod pour tout : modules, HUD, profils et automatisation.",
                        "Rien n'est activé par défaut, et aucun module n'a de touche.",
                        "Aucune télémétrie, aucun appel réseau : tout reste chez toi."
                };
            }
            case 1 -> {
                title = "Ouvre le menu";
                lines = new String[]{
                        "Appuie sur Shift droit pour ouvrir le menu.",
                        "Tu peux changer cette touche dans les paramètres (⚙).",
                        "Échap ferme le menu. Rien ne se déclenche quand un écran est ouvert."
                };
            }
            default -> {
                title = "Personnalise";
                lines = new String[]{
                        "Clic gauche : activer/désactiver · Clic droit : réglages.",
                        "Bouton « Bind » : assigne une touche (Échap annule, Suppr retire).",
                        "Profils rapides : Survie, Minage, Build — depuis les paramètres."
                };
            }
        }

        Render2D.text(graphics, mc.font, title, x + 18, y + 34, theme.accent());

        double ly = y + 60;
        for (String line : lines) {
            Render2D.text(graphics, mc.font, Render2D.ellipsize(mc.font, line, w - 36),
                    x + 18, ly, theme.text());
            ly += 14;
        }

        // Touche du menu affichée en « keycap ».
        if (step == 1) {
            String key = AtrixClient.get().menuKey() == null ? "non assignée"
                    : AtrixClient.get().menuKey().displayString();
            double kw = mc.font.width(key) + 20;
            double kx = (width - kw) / 2;
            Render2D.roundedRect(graphics, kx, y + 118, kw, 24, 6, theme.bgAlt());
            Render2D.roundedOutline(graphics, kx, y + 118, kw, 24, 6, theme.accent());
            Render2D.textCentered(graphics, mc.font, key, width / 2.0, y + 126, theme.text());
        }

        // Boutons.
        double bw = 110;
        double by = y + h - 40;
        Render2D.roundedRect(graphics, x + w - bw - 18, by, bw, 24, 6, theme.accent(0.9f));
        String next = step < 2 ? "Suivant" : "Terminer";
        Render2D.textCentered(graphics, mc.font, next, x + w - bw / 2 - 18, by + 8, 0xFFFFFFFF);

        if (step > 0) {
            Render2D.roundedRect(graphics, x + 18, by, 90, 24, 6, theme.bgAlt());
            Render2D.textCentered(graphics, mc.font, "Retour", x + 63, by + 8, theme.text());
        }

        Render2D.textCentered(graphics, mc.font, "Passer (Échap)", width / 2.0, y + h - 13,
                theme.textDim());
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double w = 420;
        double h = 240;
        double x = (width - w) / 2;
        double y = (height - h) / 2;
        double bw = 110;
        double by = y + h - 40;

        if (event.x() >= x + w - bw - 18 && event.x() <= x + w - 18
                && event.y() >= by && event.y() <= by + 24) {
            advance();
            return true;
        }
        if (step > 0 && event.x() >= x + 18 && event.x() <= x + 108
                && event.y() >= by && event.y() <= by + 24) {
            step--;
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    private void advance() {
        if (step < 2) {
            step++;
            return;
        }
        AtrixClient.get().setOnboardingDone(true);
        AtrixClient.get().openClickGui();
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == GLFW.GLFW_KEY_ESCAPE) {
            AtrixClient.get().setOnboardingDone(true);
            mc.setScreen(parent);
            return true;
        }
        if (event.key() == GLFW.GLFW_KEY_ENTER || event.key() == GLFW.GLFW_KEY_SPACE) {
            advance();
            return true;
        }
        return super.keyPressed(event);
    }
}
