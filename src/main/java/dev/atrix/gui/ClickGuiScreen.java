/*
 * This file is part of Atrix (GPL-3.0).
 */
package dev.atrix.gui;

import dev.atrix.AtrixClient;
import dev.atrix.core.Category;
import dev.atrix.core.Module;
import dev.atrix.core.event.Events;
import dev.atrix.core.keybind.Keybind;
import dev.atrix.core.keybind.KeybindManager;
import dev.atrix.gui.widget.BindCapture;
import dev.atrix.gui.widget.ModuleCard;
import dev.atrix.util.Animation;
import dev.atrix.util.render.Render2D;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Interface principale (ClickGUI).
 *
 * <p>Organisation : une barre latérale par catégorie, une barre de recherche
 * en haut, une liste de cartes de modules, et un panneau de réglages à droite
 * quand on fait un clic droit sur un module.
 *
 * <p>Le rendu est entièrement custom (primitives vanilla) : coins arrondis,
 * transitions animées, flou d'arrière-plan fourni par le jeu. Aucune texture
 * ni police externe n'est chargée.
 */
public class ClickGuiScreen extends Screen {
    private static final double SIDEBAR_WIDTH = 132;
    private static final double CARD_SPACING = 3;
    private static final double TOP_BAR = 38;

    private final Minecraft mc = Minecraft.getInstance();
    private final Animation openAnimation = new Animation(0f, 0.22f);

    private Category selected = Category.COMBAT;
    private String search = "";
    private boolean searchFocused;

    private Module settingsModule;
    private final SettingsPanel settingsPanel = new SettingsPanel();

    private final List<ModuleCard> cards = new ArrayList<>();
    private double scroll;
    private double listX;
    private double listY;
    private double listWidth;
    private double listHeight;

    /** Message d'avertissement temporaire (conflit de touche, erreur…). */
    private String toast;
    private long toastUntil;
    private Module flashModule;

    /** Boîte de confirmation de remplacement de keybind. */
    private Keybind pendingBind;
    private Module pendingModule;

    public ClickGuiScreen() {
        super(Component.literal("Atrix"));
    }

    /**
     * Sélectionne une catégorie et ouvre les réglages d'un module
     * (utilisé par la commande {@code .toggle} et l'API interne).
     */
    public void focusModule(Module module) {
        if (module == null) {
            return;
        }
        this.selected = module.getCategory();
        this.settingsModule = module;
        this.settingsPanel.reset();
        this.scroll = 0;
    }

    // ------------------------------------------------------------------
    //  Cycle de vie
    // ------------------------------------------------------------------

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    /** Le GUI utilise son propre fond : pas de flou/voile vanilla par-dessus. */
    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        // Flou d'arrière-plan vanilla (léger) pour la lisibilité.
        // Flou d'arrière-plan : fourni par Screen#renderBackground par défaut.
        Render2D.rect(graphics, 0, 0, width, height, 0x66000000);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        float delta = mc.getDeltaTracker().getRealtimeDeltaTicks() / 20f;
        if (delta <= 0 || delta > 0.25f) {
            delta = 1f / 60f;
        }

        openAnimation.set(1f);
        openAnimation.update(delta);

        float scale = AtrixClient.get().theme().scale();
        double panelWidth = Math.min(width * 0.92, 720);
        double panelHeight = Math.min(height * 0.86, 470);
        double px = (width - panelWidth) / 2;
        double py = (height - panelHeight) / 2;

        Render2D.push(graphics);
        // Animation d'ouverture : léger zoom + fondu.
        float anim = openAnimation.get();
        Render2D.translate(graphics, width / 2.0, height / 2.0);
        Render2D.scale(graphics, scale * (0.96f + 0.04f * anim), scale * (0.96f + 0.04f * anim));
        Render2D.translate(graphics, -width / 2.0, -height / 2.0);

        Theme theme = AtrixClient.get().theme();
        drawWindow(graphics, theme, px, py, panelWidth, panelHeight, mouseX, mouseY, delta);

        Render2D.pop(graphics);

        // Toast + boîte de conflit restent hors échelle du menu.
        drawToast(graphics, theme);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    private void drawWindow(GuiGraphics graphics, Theme theme, double px, double py,
                            double pw, double ph, int mouseX, int mouseY, float delta) {
        Render2D.roundedRect(graphics, px, py, pw, ph, theme.radius() + 3, theme.bg());
        Render2D.roundedOutline(graphics, px, py, pw, ph, theme.radius() + 3,
                Render2D.withAlpha(theme.accent(), 0.35f));

        drawTopBar(graphics, theme, px, py, pw, mouseX, mouseY);
        drawSidebar(graphics, theme, px, py, pw, ph, mouseX, mouseY);

        double contentX = px + SIDEBAR_WIDTH + 14;
        double contentY = py + TOP_BAR + 8;
        double contentW = pw - SIDEBAR_WIDTH - 28;
        double contentH = ph - TOP_BAR - 16;

        boolean showSettings = settingsModule != null;
        double cardsWidth = showSettings ? contentW * 0.52 : contentW;

        listX = contentX;
        listY = contentY;
        listWidth = cardsWidth;
        listHeight = contentH;

        drawModuleList(graphics, theme, mouseX, mouseY, delta);

        if (showSettings) {
            double sx = contentX + cardsWidth + 12;
            settingsPanel.setBounds(sx, contentY, contentW - cardsWidth - 12, contentH);
            settingsPanel.render(graphics, theme, mouseX, mouseY, settingsModule, delta);
        }

        drawConflictDialog(graphics, theme);
    }

    // ------------------------------------------------------------------
    //  Barre supérieure
    // ------------------------------------------------------------------

    private void drawTopBar(GuiGraphics graphics, Theme theme, double px, double py, double pw,
                            int mouseX, int mouseY) {
        Render2D.text(graphics, mc.font, "Atrix", px + 16, py + 13, theme.accent());
        String subtitle = dev.atrix.AtrixClient.VERSION + " · 1.21.11";
        Render2D.text(graphics, mc.font, subtitle, px + 16 + mc.font.width("Atrix") + 8,
                py + 13, theme.textDim());

        double searchW = 190;
        double searchX = px + pw - searchW - 46;
        double searchY = py + 8;
        Render2D.roundedRect(graphics, searchX, searchY, searchW, 20, 6,
                Render2D.lerpColor(theme.bgAlt(), theme.accent(0.25f), searchFocused ? 1f : 0f));
        String placeholder = search.isEmpty() ? "Rechercher un module…" : search;
        Render2D.text(graphics, mc.font, placeholder, searchX + 8, searchY + 6,
                search.isEmpty() ? theme.textDim() : theme.text());

        // Bouton de réglages du client (engrenage textuel).
        double gearX = px + pw - 36;
        boolean gearHover = mouseX >= gearX && mouseX <= gearX + 24
                && mouseY >= searchY && mouseY <= searchY + 20;
        Render2D.roundedRect(graphics, gearX, searchY, 24, 20, 6,
                gearHover ? theme.accent(0.8f) : theme.bgAlt());
        Render2D.textCentered(graphics, mc.font, "⚙", gearX + 12, searchY + 6, theme.text());
    }

    // ------------------------------------------------------------------
    //  Barre latérale
    // ------------------------------------------------------------------

    private void drawSidebar(GuiGraphics graphics, Theme theme, double px, double py,
                             double pw, double ph, int mouseX, int mouseY) {
        Render2D.rect(graphics, px + 1, py + TOP_BAR, SIDEBAR_WIDTH, ph - TOP_BAR - 1,
                Render2D.withAlpha(theme.bgAlt(), 0.45f));

        double y = py + TOP_BAR + 10;
        for (Category category : Category.values()) {
            boolean active = category == selected && settingsModule == null;
            boolean hover = mouseX >= px + 8 && mouseX <= px + SIDEBAR_WIDTH - 8
                    && mouseY >= y && mouseY <= y + 22;

            if (active || hover) {
                Render2D.roundedRect(graphics, px + 8, y, SIDEBAR_WIDTH - 16, 22, 5,
                        active ? Render2D.withAlpha(theme.accent(), 0.75f)
                                : Render2D.withAlpha(theme.bgAlt(), 0.9f));
            }
            Render2D.roundedRect(graphics, px + 8, y + 6, 3, 10, 1.5, category.color());
            Render2D.text(graphics, mc.font, category.label(), px + 17, y + 7,
                    active ? 0xFFFFFFFF : theme.text());

            int count = AtrixClient.get().modules().byCategory(category).size();
            Render2D.textRight(graphics, mc.font, String.valueOf(count),
                    px + SIDEBAR_WIDTH - 14, y + 7, theme.textDim());
            y += 25;
        }

        // Favoris.
        double favY = py + ph - 62;
        Render2D.rect(graphics, px + 12, favY - 6, SIDEBAR_WIDTH - 24, 1,
                Render2D.withAlpha(theme.textDim(), 0.3f));
        Render2D.text(graphics, mc.font, "★ Favoris", px + 17, favY + 2, theme.text());
        Render2D.text(graphics, mc.font, "★ clic sur un module", px + 17, favY + 15, theme.textDim());
    }

    // ------------------------------------------------------------------
    //  Liste des modules
    // ------------------------------------------------------------------

    private void drawModuleList(GuiGraphics graphics, Theme theme, int mouseX, int mouseY,
                                float delta) {
        Render2D.roundedRect(graphics, listX, listY, listWidth, listHeight, theme.radius(),
                Render2D.withAlpha(theme.bgAlt(), 0.35f));
        graphics.enableScissor((int) listX, (int) listY, (int) (listX + listWidth),
                (int) (listY + listHeight));

        double rowY = listY + 6 - scroll;
        cards.clear();

        List<Module> modules = search.isEmpty()
                ? AtrixClient.get().modules().byCategory(selected)
                : AtrixClient.get().modules().search(search);

        if (modules.isEmpty()) {
            Render2D.textCentered(graphics, mc.font, "Aucun module", listX + listWidth / 2,
                    listY + 20, theme.textDim());
        }

        double cardX = listX + 6;
        double cardW = listWidth - 12;
        for (Module module : modules) {
            ModuleCard card = new ModuleCard(module);
            card.setBounds(cardX, rowY, cardW);
            if (rowY + ModuleCard.height() >= listY && rowY <= listY + listHeight) {
                card.render(graphics, theme, mouseX, mouseY, this, delta);
            }
            cards.add(card);
            rowY += ModuleCard.height() + CARD_SPACING;
        }

        graphics.disableScissor();

        // Barre de défilement si nécessaire.
        double contentHeight = modules.size() * (ModuleCard.height() + CARD_SPACING) + 12;
        if (contentHeight > listHeight) {
            double ratio = listHeight / contentHeight;
            double barH = Math.max(20, listHeight * ratio);
            double maxScroll = contentHeight - listHeight;
            double barY = listY + (listHeight - barH) * (maxScroll <= 0 ? 0
                    : Math.clamp(scroll / maxScroll, 0.0, 1.0));
            Render2D.roundedRect(graphics, listX + listWidth - 4, barY, 2, barH, 1,
                    theme.accent(0.8f));
        }
    }

    // ------------------------------------------------------------------
    //  Entrées
    // ------------------------------------------------------------------

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mx = event.x();
        double my = event.y();
        int button = event.button();

        // 0) Capture d'un bouton de souris comme keybind.
        if (BindCapture.isCapturing()) {
            Module target = BindCapture.target();
            Keybind resolved = BindCapture.resolveMouse(button);
            BindCapture.stop();
            applyBind(target, resolved);
            return true;
        }

        // 1) Boîte de conflit prioritaire.
        if (pendingBind != null) {
            handleConflictDialogClick(mx, my, button);
            return true;
        }

        Theme theme = AtrixClient.get().theme();
        double scale = theme.scale();
        double px = (width - Math.min(width * 0.92, 720)) / 2;
        double py = (height - Math.min(height * 0.86, 470)) / 2;
        double pw = Math.min(width * 0.92, 720);
        double ph = Math.min(height * 0.86, 470);

        // 2) Barre de recherche / engrenage.
        double searchW = 190;
        double searchX = px + pw - searchW - 46;
        double searchY = py + 8;
        if (my >= searchY && my <= searchY + 20) {
            if (mx >= searchX && mx <= searchX + searchW) {
                searchFocused = true;
                return true;
            }
            if (mx >= px + pw - 36 && mx <= px + pw - 12) {
                mc.setScreen(new SettingsScreen(this));
                return true;
            }
        }
        searchFocused = false;

        // 3) Barre latérale.
        double sy = py + TOP_BAR + 10;
        for (Category category : Category.values()) {
            if (mx >= px + 8 && mx <= px + SIDEBAR_WIDTH - 8 && my >= sy && my <= sy + 22) {
                selected = category;
                settingsModule = null;
                scroll = 0;
                return true;
            }
            sy += 25;
        }

        // 4) Panneau de réglages.
        if (settingsModule != null) {
            if (settingsPanel.mouseClicked(mx, my, button, settingsModule)) {
                return true;
            }
        }

        // 5) Cartes de modules.
        for (ModuleCard card : cards) {
            if (!card.contains(mx, my)) {
                continue;
            }
            Module module = card.module();

            if (button == 0 && card.isBindHovered(mx, my)) {
                BindCapture.start(module);
                return true;
            }
            if (button == 0 && card.isStarHovered(mx, my)) {
                module.setFavorite(!module.isFavorite());
                return true;
            }
            if (button == 1) {
                settingsModule = module;
                settingsPanel.reset();
                return true;
            }
            if (button == 0) {
                module.toggle();
                return true;
            }
        }

        // 6) Clic vide : ferme les réglages.
        if (button == 0) {
            settingsModule = null;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        settingsPanel.mouseReleased();
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        if (settingsModule != null && settingsPanel.mouseDragged(event.x())) {
            return true;
        }
        return super.mouseDragged(event, dragX, dragY);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        if (settingsModule != null && settingsPanel.contains(mouseX, mouseY)) {
            settingsPanel.scroll(vertical * 12);
            return true;
        }
        if (mouseX >= listX && mouseX <= listX + listWidth) {
            List<Module> modules = search.isEmpty()
                    ? AtrixClient.get().modules().byCategory(selected)
                    : AtrixClient.get().modules().search(search);
            double contentHeight = modules.size() * (ModuleCard.height() + CARD_SPACING) + 12;
            double max = Math.max(0, contentHeight - listHeight);
            scroll = Math.clamp(scroll - vertical * 18, 0, max);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontal, vertical);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        int key = event.key();

        // Capture d'un keybind : priorité absolue.
        if (BindCapture.isCapturing()) {
            Module target = BindCapture.target();
            Keybind resolved = BindCapture.resolve(key);
            if (resolved == BindCapture.CLEAR) {
                BindCapture.stop();
                if (target != null) {
                    target.setKeybind(null);
                    showToast("Touche retirée de " + target.getName());
                }
                return true;
            }
            BindCapture.stop();
            if (resolved != null) {
                applyBind(target, resolved);
            }
            return true;
        }

        // Fermeture du GUI avec la touche du menu (exception documentée :
        // même avec un écran ouvert, cette touche ferme le ClickGUI).
        Keybind menuKey = AtrixClient.get().menuKey();
        if (menuKey != null && menuKey.matchesKey(key)) {
            onClose();
            return true;
        }

        if (key == GLFW.GLFW_KEY_ESCAPE) {
            if (settingsModule != null) {
                settingsModule = null;
                return true;
            }
            if (searchFocused && !search.isEmpty()) {
                search = "";
                return true;
            }
            onClose();
            return true;
        }

        if (searchFocused) {
            if (key == GLFW.GLFW_KEY_BACKSPACE) {
                if (!search.isEmpty()) {
                    search = search.substring(0, search.length() - 1);
                }
                return true;
            }
            if (key == GLFW.GLFW_KEY_ENTER) {
                searchFocused = false;
                return true;
            }
        }

        String typed = charFor(key, event.modifiers());
        if (searchFocused && typed != null) {
            search += typed;
            return true;
        }
        return super.keyPressed(event);
    }

    private static String charFor(int key, int modifiers) {
        boolean shift = (modifiers & GLFW.GLFW_MOD_SHIFT) != 0;
        if (key >= GLFW.GLFW_KEY_A && key <= GLFW.GLFW_KEY_Z) {
            char c = (char) ('a' + (key - GLFW.GLFW_KEY_A));
            return shift ? String.valueOf(Character.toUpperCase(c)) : String.valueOf(c);
        }
        if (key >= GLFW.GLFW_KEY_0 && key <= GLFW.GLFW_KEY_9) {
            return String.valueOf((char) ('0' + (key - GLFW.GLFW_KEY_0)));
        }
        if (key == GLFW.GLFW_KEY_SPACE) {
            return " ";
        }
        if (key == GLFW.GLFW_KEY_MINUS) {
            return shift ? "_" : "-";
        }
        return null;
    }

    // ------------------------------------------------------------------
    //  Application d'un keybind + conflits
    // ------------------------------------------------------------------

    /** Applique un keybind, en demandant confirmation en cas de conflit. */
    public void applyBind(Module module, Keybind bind) {
        KeybindManager keybinds = AtrixClient.get().keybinds();
        String owner = keybinds.conflictOwner(bind);
        if (owner != null) {
            pendingBind = bind;
            pendingModule = module;
            return;
        }
        if (module != null) {
            module.setKeybind(bind);
            showToast(module.getName() + " → " + bind.displayString());
        } else {
            AtrixClient.get().setMenuKey(bind);
            showToast("Menu Atrix → " + bind.displayString());
        }
    }

    private void handleConflictDialogClick(double mx, double my, int button) {
        double[] box = conflictDialogBounds();
        double bx = box[0];
        double by = box[1];
        double bw = box[2];
        double bh = box[3];

        // Bouton « Remplacer ».
        if (mx >= bx + 12 && mx <= bx + bw / 2 - 4 && my >= by + bh - 32 && my <= by + bh - 14) {
            Keybind bind = pendingBind;
            Module module = pendingModule;
            Keybind menuKey = AtrixClient.get().menuKey();
            if (menuKey != null && menuKey.equals(bind)) {
                // On échange : le menu garde une touche cochée mais l'ancien
                // propriétaire perd la sienne.
            }
            // Retire la touche à l'ancien propriétaire.
            for (Module other : AtrixClient.get().modules().withKeybind(bind)) {
                other.setKeybind(null);
            }
            pendingBind = null;
            pendingModule = null;
            if (module != null) {
                module.setKeybind(bind);
                showToast(module.getName() + " → " + bind.displayString() + " (remplacé)");
            } else {
                AtrixClient.get().setMenuKey(bind);
                showToast("Menu Atrix → " + bind.displayString());
            }
            return;
        }

        // Bouton « Annuler ».
        if (mx >= bx + bw / 2 + 4 && mx <= bx + bw - 12 && my >= by + bh - 32 && my <= by + bh - 14) {
            pendingBind = null;
            pendingModule = null;
            return;
        }

        // Clic hors de la boîte : on annule.
        if (mx < bx || mx > bx + bw || my < by || my > by + bh) {
            pendingBind = null;
            pendingModule = null;
        }
    }

    private double[] conflictDialogBounds() {
        double bw = 260;
        double bh = 104;
        return new double[]{(width - bw) / 2, (height - bh) / 2, bw, bh};
    }

    private void drawConflictDialog(GuiGraphics graphics, Theme theme) {
        if (pendingBind == null) {
            return;
        }
        double[] b = conflictDialogBounds();
        double bx = b[0];
        double by = b[1];
        double bw = b[2];
        double bh = b[3];

        Render2D.rect(graphics, 0, 0, width, height, 0x99000000);
        Render2D.roundedRect(graphics, bx, by, bw, bh, theme.radius(), theme.bg());
        Render2D.roundedOutline(graphics, bx, by, bw, bh, theme.radius(), theme.danger());

        Render2D.textCentered(graphics, mc.font, "Touche déjà utilisée", bx + bw / 2, by + 14,
                theme.danger());
        String owner = AtrixClient.get().keybinds().conflictOwner(pendingBind);
        String line1 = "« " + pendingBind.displayString() + " » est déjà pris par "
                + (owner == null ? "un autre module" : owner) + ".";
        Render2D.textCentered(graphics, mc.font, Render2D.ellipsize(mc.font, line1, bw - 20),
                bx + bw / 2, by + 32, theme.text());

        String who = pendingModule != null ? pendingModule.getName() : "le menu Atrix";
        Render2D.textCentered(graphics, mc.font,
                Render2D.ellipsize(mc.font, "Remplacer pour " + who + " ?", bw - 20),
                bx + bw / 2, by + 46, theme.textDim());

        Render2D.roundedRect(graphics, bx + 12, by + bh - 32, bw / 2 - 16, 18, 5,
                Render2D.withAlpha(theme.danger(), 0.85f));
        Render2D.textCentered(graphics, mc.font, "Remplacer", bx + 12 + (bw / 2 - 16) / 2,
                by + bh - 27, 0xFFFFFFFF);

        Render2D.roundedRect(graphics, bx + bw / 2 + 4, by + bh - 32, bw / 2 - 16, 18, 5,
                theme.bgAlt());
        Render2D.textCentered(graphics, mc.font, "Annuler", bx + bw / 2 + 4 + (bw / 2 - 16) / 2,
                by + bh - 27, theme.text());
    }

    // ------------------------------------------------------------------
    //  Messages
    // ------------------------------------------------------------------

    public void showToast(String message) {
        this.toast = message;
        this.toastUntil = System.currentTimeMillis() + 2600;
    }

    public boolean isBindConflictFlash(Module module) {
        return flashModule == module && System.currentTimeMillis() < toastUntil;
    }

    private void drawToast(GuiGraphics graphics, Theme theme) {
        if (toast == null || System.currentTimeMillis() > toastUntil) {
            return;
        }
        double w = mc.font.width(toast) + 24;
        double x = (width - w) / 2;
        double y = height - 54;
        Render2D.roundedRect(graphics, x, y, w, 22, 6, theme.bg());
        Render2D.roundedOutline(graphics, x, y, w, 22, 6, theme.accent(0.7f));
        Render2D.textCentered(graphics, mc.font, toast, width / 2.0, y + 7, theme.text());
    }

    @Override
    public void onClose() {
        AtrixClient.get().closeClickGui();
        super.onClose();
    }
}
