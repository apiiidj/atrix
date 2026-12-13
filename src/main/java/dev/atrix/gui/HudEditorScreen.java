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

/** Éditeur de HUD : glisser-déposer des éléments à la souris. */
public class HudEditorScreen extends Screen {
    private final Minecraft mc = Minecraft.getInstance();
    private final Screen parent;
    private HudElement dragging;

    public HudEditorScreen(Screen parent) {
        super(Component.literal("Éditeur de HUD"));
        this.parent = parent;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        Theme theme = AtrixClient.get().theme();
        Render2D.rect(graphics, 0, 0, width, height, 0x88000000);

        // Aperçu de tous les éléments, aligné sur le rendu réel.
        for (HudElement element : HudManager.get().elements()) {
            boolean saved = element.isEnabled();
            element.setEnabled(true);
            Render2D.push(graphics);
            element.render(graphics, theme, element.pixelX(width), element.pixelY(height));
            Render2D.pop(graphics);
            element.setEnabled(saved);
        }

        Render2D.roundedRect(graphics, 8, height - 30, 250, 22, 6, theme.bg());
        Render2D.text(graphics, mc.font,
                "Glisse les éléments · clic droit les masque · Échap termine",
                14, height - 23, theme.text());

        // Surbrillance de l'élément survolé.
        HudElement hovered = elementAt(mouseX, mouseY);
        if (hovered != null) {
            Render2D.roundedOutline(graphics, hovered.pixelX(width) - 2,
                    hovered.pixelY(height) - 2, hovered.getWidth() + 4, hovered.getHeight() + 4,
                    3, theme.accent());
        }
    }

    private HudElement elementAt(double mx, double my) {
        for (HudElement element : HudManager.get().elements()) {
            double ex = element.pixelX(width);
            double ey = element.pixelY(height);
            if (mx >= ex - 2 && mx <= ex + Math.max(element.getWidth(), 20)
                    && my >= ey - 2 && my <= ey + Math.max(element.getHeight(), 12)) {
                return element;
            }
        }
        return null;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        HudElement hit = elementAt(event.x(), event.y());
        if (hit != null) {
            if (event.button() == 1) {
                hit.setEnabled(!hit.isEnabled());
                ConfigManagerMarkDirty();
                return true;
            }
            dragging = hit;
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        if (dragging != null) {
            HudManager.get().moveTo(dragging, event.x(), event.y(), width, height);
            return true;
        }
        return super.mouseDragged(event, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (dragging != null) {
            dragging = null;
            ConfigManagerMarkDirty();
            return true;
        }
        return super.mouseReleased(event);
    }

    private static void ConfigManagerMarkDirty() {
        dev.atrix.core.ConfigManager.getInstance().markDirty();
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == GLFW.GLFW_KEY_ESCAPE) {
            mc.setScreen(parent);
            return true;
        }
        return super.keyPressed(event);
    }
}
