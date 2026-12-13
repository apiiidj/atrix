/*
 * This file is part of Atrix (GPL-3.0).
 */
package dev.atrix.gui.widget;

import dev.atrix.core.Module;
import dev.atrix.core.keybind.Keybind;

/**
 * État de capture d'une touche, partagé par tous les écrans.
 *
 * <p>Tant qu'une capture est active, les écrans consomment les entrées et
 * <b>aucun keybind ne se déclenche</b> (le {@code KeybindManager} ignore tout
 * pendant qu'un écran est ouvert, et le ClickGUI est protégé par le drapeau
 * ci-dessous). Cela garantit qu'on ne déclenche pas un module en assignant sa
 * touche.
 */
public final class BindCapture {
    private BindCapture() {
    }

    /** Cible : un module, ou {@code null} pour ouvrir le menu (réglages). */
    private static Module target;
    private static boolean capturing;

    public static boolean isCapturing() {
        return capturing;
    }

    public static Module target() {
        return target;
    }

    public static void start(Module module) {
        target = module;
        capturing = true;
    }

    public static void stop() {
        capturing = false;
        target = null;
    }

    /**
     * Décide quoi faire de la touche capturée.
     *
     * @return null si rien n'est appliqué (Échap / annulation), sinon le
     *         keybind à appliquer
     */
    public static Keybind resolve(int code) {
        if (code == org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE) {
            stop();
            return null;
        }
        if (code == org.lwjgl.glfw.GLFW.GLFW_KEY_DELETE
                || code == org.lwjgl.glfw.GLFW.GLFW_KEY_BACKSPACE) {
            // Suppr / Retour arrière : retire la touche (le module reste
            // sans keybind). On renvoie null et l'appelant efface le bind.
            return CLEAR;
        }
        return Keybind.ofKey(code);
    }

    public static Keybind resolveMouse(int button) {
        return Keybind.ofMouse(button);
    }

    /** Marqueur interne « effacer le keybind ». */
    public static final Keybind CLEAR = Keybind.ofKey(-1);
}
