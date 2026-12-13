/*
 * This file is part of Atrix (GPL-3.0).
 */
package dev.atrix.core.keybind;

import dev.atrix.AtrixClient;
import dev.atrix.core.Module;
import dev.atrix.core.event.EventBus;
import dev.atrix.core.event.Events;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import org.lwjgl.glfw.GLFW;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Traitement des keybinds.
 *
 * <p>Règles de sécurité appliquées ici, centralisées en un seul endroit :
 * <ol>
 *   <li>Les touches ne sonnent que si <b>aucun écran n'est ouvert</b>
 *       (chat, inventaire, pause, champ de texte…) ; l'unique exception est
 *       la touche du menu, qui peut <b>fermer</b> le ClickGUI.</li>
 *   <li>Aucun événement de touche n'est annulé : les contrôles vanilla
 *       (sprint, sneak, saut, attaque…) continuent de fonctionner à
 *       l'identique. On observe, on ne confisque pas.</li>
 *   <li>Un module en mode {@link Keybind.Action#HOLD} se coupe au
 *       relâchement.</li>
 * </ol>
 */
public final class KeybindManager {
    private final Minecraft mc = Minecraft.getInstance();
    private final Set<Module> held = new HashSet<>();

    public void register(EventBus bus) {
        bus.subscribe(Events.Key.class, this, this::onKey);
        bus.subscribe(Events.Mouse.class, this, this::onMouse);
    }

    /** Écran bloquant les keybinds (tous sauf le ClickGUI, qui est géré à part). */
    private boolean blocked() {
        Screen screen = mc.screen;
        return screen != null && !(screen instanceof dev.atrix.gui.ClickGuiScreen);
    }

    private void onKey(Events.Key event) {
        int key = event.key;

        // 1) La touche du menu fonctionne toujours (ouvrir ET fermer).
        Keybind menuKey = AtrixClient.get().menuKey();
        if (menuKey != null && !menuKey.isMouse() && menuKey.matchesKey(key)) {
            if (event.isPress()) {
                AtrixClient.get().toggleClickGui();
            }
            return;
        }

        // 2) Aucun autre keybind quand un écran est ouvert.
        if (blocked()) {
            return;
        }

        // 3) Échap est réservé à Minecraft (fermeture d'écran / pause).
        if (key == GLFW.GLFW_KEY_ESCAPE) {
            return;
        }

        dispatch(menuKey, event.isPress(), event.isRelease(), true, key);
    }

    private void onMouse(Events.Mouse event) {
        if (blocked()) {
            return;
        }
        Keybind menuKey = AtrixClient.get().menuKey();
        if (menuKey != null && menuKey.isMouse() && menuKey.mouseButton() == event.button
                && event.isPress()) {
            // Un clic droit/maintenir de la souris sur le menu : on laisse au jeu.
            return;
        }
        dispatch(menuKey, event.isPress(), event.action == GLFW.GLFW_RELEASE, false, event.button);
    }

    private void dispatch(Keybind menuKey, boolean press, boolean release,
                          boolean keyboard, int code) {
        if (!press && !release) {
            return;
        }

        for (Module module : AtrixClient.get().modules().all()) {
            Keybind bind = module.getKeybind();
            if (bind == null || bind == menuKey) {
                continue;
            }
            boolean matches = keyboard ? bind.matchesKey(code) : bind.matchesMouse(code);
            if (!matches) {
                continue;
            }

            if (bind.action() == Keybind.Action.HOLD) {
                if (press) {
                    module.setEnabled(true);
                    held.add(module);
                } else if (held.remove(module)) {
                    module.setEnabled(false);
                }
            } else if (press) {
                module.toggle();
            }
        }
    }

    /** Vrai si la touche est déjà prise (par un module ou par le menu). */
    public String conflictOwner(Keybind candidate) {
        Keybind menuKey = AtrixClient.get().menuKey();
        if (menuKey != null && menuKey.equals(candidate)) {
            return "le menu Atrix";
        }
        List<Module> owners = AtrixClient.get().modules().withKeybind(candidate);
        if (!owners.isEmpty()) {
            return "le module " + owners.get(0).getName();
        }
        return null;
    }

    /** Coupe tous les modules maintenus (changement de monde, écran…). */
    public void releaseAll() {
        for (Module module : held) {
            module.setEnabled(false);
        }
        held.clear();
    }
}
