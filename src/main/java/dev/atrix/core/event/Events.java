/*
 * This file is part of Atrix (GPL-3.0).
 */
package dev.atrix.core.event;

/**
 * Événements échangés sur le {@link EventBus}.
 *
 * <p>Ce sont de simples porteurs de données (pas d'héritage complexe) : le
 * bus les distribue par type exact à leurs abonnés. Les événements marqués
 * {@link Cancellable} peuvent être annulés par un handler (utilisé par les
 * mixins, jamais pour bloquer une touche vanilla).
 */
public final class Events {
    private Events() {
    }

    /** Début / fin de tick client. */
    public record Tick(boolean pre) {
    }

    /** Rendu 2D par-dessus le HUD (delta en secondes depuis la frame précédente). */
    public record Render2D(net.minecraft.client.gui.GuiGraphics graphics,
                           float deltaSeconds) {
    }

    /** Rendu 3D dans le monde (ESP, tracés). */
    public record Render3D(com.mojang.blaze3d.vertex.PoseStack matrices,
                           net.minecraft.client.renderer.MultiBufferSource consumers) {
    }

    /** Message de chat sur le point d'être envoyé au serveur (annulable). */
    public static final class ChatSend {
        public final String message;
        private boolean cancelled;

        public ChatSend(String message) {
            this.message = message;
        }

        public void cancel() {
            this.cancelled = true;
        }

        public boolean isCancelled() {
            return cancelled;
        }
    }

    /** Appui sur une touche clavier (GLFW). */
    public static final class Key {
        public final int key;
        public final int scancode;
        public final int action;   // GLFW_PRESS / RELEASE / REPEAT
        public final int modifiers;

        public Key(int key, int scancode, int action, int modifiers) {
            this.key = key;
            this.scancode = scancode;
            this.action = action;
            this.modifiers = modifiers;
        }

        public boolean isPress() {
            return action == org.lwjgl.glfw.GLFW.GLFW_PRESS;
        }

        public boolean isRelease() {
            return action == org.lwjgl.glfw.GLFW.GLFW_RELEASE;
        }
    }

    /** Appui sur un bouton de souris (boutons 3+ inclus). */
    public static final class Mouse {
        public final int button;
        public final int action;

        public Mouse(int button, int action) {
            this.button = button;
            this.action = action;
        }

        public boolean isPress() {
            return action == org.lwjgl.glfw.GLFW.GLFW_PRESS;
        }
    }

    /** Écran courant modifié (ouverture/fermeture de chat, pause, GUI…). */
    public record ScreenChanged(net.minecraft.client.gui.screens.Screen previous,
                                net.minecraft.client.gui.screens.Screen current) {
    }

    /** Le joueur a rejoint un monde ; {@code left} vrai à la déconnexion. */
    public record WorldChanged(boolean left) {
    }

    /** Le joueur a changé de dimension. */
    public record DimensionChanged() {
    }

    /** Message reçu dans le chat. */
    public record ChatReceived(net.minecraft.network.chat.Component message) {
    }
}
