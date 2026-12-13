/*
 * This file is part of Atrix (GPL-3.0).
 */
package dev.atrix.gui;

import dev.atrix.AtrixClient;
import dev.atrix.core.ConfigManager;
import dev.atrix.core.keybind.Keybind;
import dev.atrix.gui.widget.BindCapture;
import dev.atrix.util.render.Render2D;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.util.List;

/**
 * Paramètres du client : touche d'ouverture (modifiable), thème, échelle,
 * transparence, HUD, profils rapides et tutoriel.
 */
public class SettingsScreen extends Screen {
    private final Minecraft mc = Minecraft.getInstance();
    private final Screen parent;
    private boolean capturingMenuKey;
    private String status;

    public SettingsScreen(Screen parent) {
        super(Component.literal("Paramètres Atrix"));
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
        double w = 400;
        double h = 300;
        double x = (width - w) / 2;
        double y = (height - h) / 2;

        Render2D.roundedRect(graphics, x, y, w, h, theme.radius() + 2, theme.bg());
        Render2D.roundedOutline(graphics, x, y, w, h, theme.radius() + 2, theme.accent(0.5f));
        Render2D.text(graphics, mc.font, "Paramètres", x + 16, y + 14, theme.accent());

        double cursorY = y + 40;

        // --- Touche d'ouverture ---
        Render2D.text(graphics, mc.font, "Ouvrir le menu", x + 16, cursorY + 4, theme.text());
        String keyLabel = capturingMenuKey ? "Appuie sur une touche…"
                : (AtrixClient.get().menuKey() == null ? "aucune"
                : AtrixClient.get().menuKey().displayString());
        Render2D.roundedRect(graphics, x + w - 170, cursorY, 154, 18, 5,
                capturingMenuKey ? theme.accent(0.9f) : theme.bgAlt());
        Render2D.textCentered(graphics, mc.font,
                Render2D.ellipsize(mc.font, keyLabel, 146), x + w - 93, cursorY + 5, theme.text());
        cursorY += 26;

        // --- Échelle ---
        cursorY = slider(graphics, theme, x, w, cursorY, "Échelle du menu",
                theme.scaleSetting().displayValue(), theme.scaleSetting().progress(), mouseX, mouseY,
                () -> x + w - 170, cursorY, true);
        cursorY += 4;

        // --- Transparence ---
        cursorY = slider(graphics, theme, x, w, cursorY, "Opacité",
                theme.opacitySetting().displayValue(),
                (float) ((theme.opacitySetting().getDouble() - 0.30) / 0.70), mouseX, mouseY,
                () -> x + w - 170, cursorY, true);
        cursorY += 4;

        // --- Accent (pastilles) ---
        Render2D.text(graphics, mc.font, "Couleur d'accent", x + 16, cursorY + 3, theme.text());
        int[] swatches = {0xFF7C5CFF, 0xFF4F9BFF, 0xFF44D6A8, 0xFFE05A5A, 0xFFFFCC55, 0xFFF07AC0};
        for (int i = 0; i < swatches.length; i++) {
            double sx = x + w - 170 + i * 24;
            Render2D.roundedRect(graphics, sx, cursorY, 18, 14, 3, swatches[i]);
            if ((theme.accentSetting().getColor() & 0xFFFFFF) == (swatches[i] & 0xFFFFFF)) {
                Render2D.roundedOutline(graphics, sx - 1, cursorY - 1, 20, 16, 3, 0xFFFFFFFF);
            }
        }
        cursorY += 26;

        // --- Profils rapides ---
        Render2D.text(graphics, mc.font, "Profils rapides", x + 16, cursorY + 3, theme.text());
        for (int i = 0; i < AtrixClient.QUICK_PROFILES.length; i++) {
            String name = AtrixClient.QUICK_PROFILES[i];
            double bx = x + w - 170 + i * 52;
            Render2D.roundedRect(graphics, bx, cursorY, 48, 16, 4, theme.bgAlt());
            Render2D.textCentered(graphics, mc.font, capitalize(name), bx + 24, cursorY + 4,
                    theme.text());
        }
        cursorY += 26;

        // --- Profils sauvegardés ---
        List<String> profiles = ConfigManager.getInstance().listProfiles();
        Render2D.text(graphics, mc.font, "Profils sauvegardés", x + 16, cursorY + 3, theme.text());
        String summary = profiles.isEmpty() ? "aucun (.config save <nom>)"
                : Render2D.ellipsize(mc.font, String.join(", ", profiles), w - 200);
        Render2D.textRight(graphics, mc.font, summary, x + w - 16, cursorY + 3, theme.textDim());
        cursorY += 26;

        // --- HUD + tutoriel ---
        Render2D.roundedRect(graphics, x + 16, cursorY, (w - 40) / 2, 18, 5, theme.bgAlt());
        Render2D.textCentered(graphics, mc.font, "Éditeur de HUD",
                x + 16 + (w - 40) / 4, cursorY + 5, theme.text());
        Render2D.roundedRect(graphics, x + 24 + (w - 40) / 2, cursorY, (w - 40) / 2, 18, 5,
                theme.bgAlt());
        Render2D.textCentered(graphics, mc.font, "Revoir le tutoriel",
                x + 24 + (w - 40) / 2 + (w - 40) / 4, cursorY + 5, theme.text());
        cursorY += 24;

        if (status != null) {
            Render2D.text(graphics, mc.font, status, x + 16, y + h - 46, theme.accent());
        }

        Render2D.textCentered(graphics, mc.font, "Échap pour revenir", width / 2.0, y + h - 18,
                theme.textDim());
    }

    private double slider(GuiGraphics graphics, Theme theme, double x, double w, double y,
                          String label, String value, float progress, int mouseX, int mouseY,
                          java.util.function.Supplier<Double> barX, double cursorY, boolean active) {
        Render2D.text(graphics, mc.font, label, x + 16, y, theme.text());
        Render2D.roundedRect(graphics, x + w - 170, y + 2, 120, 4, 2,
                Render2D.withAlpha(theme.textDim(), 0.3f));
        Render2D.roundedRect(graphics, x + w - 170, y + 2, 120 * Math.clamp(progress, 0f, 1f),
                4, 2, theme.accent());
        Render2D.textRight(graphics, mc.font, value, x + w - 16, y, theme.textDim());
        return y + 14;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double w = 400;
        double h = 300;
        double x = (width - w) / 2;
        double y = (height - h) / 2;
        double cursorY = y + 40;
        Theme theme = AtrixClient.get().theme();

        // Touche d'ouverture.
        if (event.y() >= cursorY && event.y() <= cursorY + 18
                && event.x() >= x + w - 170 && event.x() <= x + w - 16) {
            capturingMenuKey = true;
            return true;
        }
        cursorY += 26;

        // Échelle.
        if (isOnBar(event.x(), event.y(), x + w - 170, cursorY + 2)) {
            theme.scaleSetting().setFromProgress(barProgress(event.x(), x + w - 170));
            return true;
        }
        cursorY += 14 + 4;

        // Opacité (bornes réelles 0.30..1.00).
        if (isOnBar(event.x(), event.y(), x + w - 170, cursorY + 2)) {
            float p = barProgress(event.x(), x + w - 170);
            theme.opacitySetting().set(0.30 + 0.70 * p);
            return true;
        }
        cursorY += 14 + 4;

        // Accent.
        int[] swatches = {0xFF7C5CFF, 0xFF4F9BFF, 0xFF44D6A8, 0xFFE05A5A, 0xFFFFCC55, 0xFFF07AC0};
        for (int i = 0; i < swatches.length; i++) {
            double sx = x + w - 170 + i * 24;
            if (event.x() >= sx && event.x() <= sx + 18 && event.y() >= cursorY
                    && event.y() <= cursorY + 14) {
                theme.accentSetting().set(swatches[i]);
                return true;
            }
        }
        cursorY += 26;

        // Profils rapides.
        for (int i = 0; i < AtrixClient.QUICK_PROFILES.length; i++) {
            double bx = x + w - 170 + i * 52;
            if (event.x() >= bx && event.x() <= bx + 48 && event.y() >= cursorY
                    && event.y() <= cursorY + 16) {
                AtrixClient.get().applyQuickProfile(AtrixClient.QUICK_PROFILES[i]);
                status = "Profil appliqué : " + AtrixClient.QUICK_PROFILES[i];
                return true;
            }
        }
        cursorY += 26;

        // Profils sauvegardés : clic = sauvegarde sous « default ».
        if (event.y() >= cursorY - 4 && event.y() <= cursorY + 14 && event.x() >= x + 16) {
            ConfigManager.getInstance().saveProfile("default");
            status = "Profil « default » sauvegardé.";
            return true;
        }
        cursorY += 26;

        // Éditeur de HUD.
        if (event.y() >= cursorY && event.y() <= cursorY + 18) {
            if (event.x() >= x + 16 && event.x() <= x + 16 + (w - 40) / 2) {
                mc.setScreen(new HudEditorScreen(this));
                return true;
            }
            if (event.x() >= x + 24 + (w - 40) / 2) {
                AtrixClient.get().startOnboarding();
                return true;
            }
        }

        return super.mouseClicked(event, doubleClick);
    }

    private static boolean isOnBar(double mx, double my, double barX, double barY) {
        return mx >= barX - 4 && mx <= barX + 124 && my >= barY - 6 && my <= barY + 10;
    }

    private static float barProgress(double mx, double barX) {
        return (float) Math.clamp((mx - barX) / 120.0, 0.0, 1.0);
    }

    private static String capitalize(String s) {
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (capturingMenuKey && !BindCapture.isCapturing()) {
            int key = event.key();
            if (key == GLFW.GLFW_KEY_ESCAPE) {
                capturingMenuKey = false;
                return true;
            }
            if (key == GLFW.GLFW_KEY_DELETE || key == GLFW.GLFW_KEY_BACKSPACE) {
                AtrixClient.get().setMenuKey(null);
                capturingMenuKey = false;
                status = "Aucune touche : utilisez le bouton Bind d'un module ou .bind.";
                return true;
            }
            Keybind candidate = Keybind.ofKey(key);
            String owner = AtrixClient.get().keybinds().conflictOwner(candidate);
            if (owner != null) {
                status = "Conflit : « " + candidate.displayString() + " » déjà utilisé par " + owner;
                capturingMenuKey = false;
                return true;
            }
            AtrixClient.get().setMenuKey(candidate);
            capturingMenuKey = false;
            status = "Menu → " + candidate.displayString();
            return true;
        }

        if (event.key() == GLFW.GLFW_KEY_ESCAPE) {
            mc.setScreen(parent);
            return true;
        }
        return super.keyPressed(event);
    }
}
