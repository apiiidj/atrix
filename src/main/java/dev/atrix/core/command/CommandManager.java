/*
 * This file is part of Atrix (GPL-3.0).
 */
package dev.atrix.core.command;

import dev.atrix.AtrixClient;
import dev.atrix.core.ConfigManager;
import dev.atrix.core.Module;
import dev.atrix.core.event.EventBus;
import dev.atrix.core.event.Events;
import dev.atrix.core.modules.automation.Follow;
import dev.atrix.core.modules.automation.GoTo;
import dev.atrix.core.modules.automation.Mine;
import dev.atrix.integration.BaritoneBridge;
import dev.atrix.util.Chat;
import net.minecraft.client.KeyMapping;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * Commandes client, préfixées par un point (« .config », « .bind »…).
 *
 * <p>Le préfixe point est intercepté dans le {@link CommandInterceptor}
 * (mixin sur {@code ChatScreen}) : le message <b>ne part jamais</b> sur le
 * réseau. C'est la convention des clients de ce type (Wurst, Meteor).
 */
public final class CommandManager {
    private boolean interceptNext;

    public void register(EventBus bus) {
        bus.subscribe(Events.ChatSend.class, this, event -> {
            if (interceptNext) {
                interceptNext = false;
                event.cancel();
            }
        });
    }

    /** Appelé par le mixin avant l'envoi d'un message de chat. */
    public boolean handle(String raw) {
        if (raw == null || !raw.startsWith(".") || raw.length() < 2) {
            return false;
        }
        String[] parts = raw.substring(1).trim().split("\\s+");
        if (parts.length == 0 || parts[0].isEmpty()) {
            return false;
        }
        String command = parts[0].toLowerCase(Locale.ROOT);
        String[] args = Arrays.copyOfRange(parts, 1, parts.length);

        try {
            switch (command) {
                case "config", "cfg" -> config(args);
                case "bind" -> bind(args);
                case "unbind" -> unbind(args);
                case "toggle", "t" -> toggle(args);
                case "goto" -> gotoCmd(args);
                case "mine" -> mineCmd(args);
                case "follow" -> followCmd(args);
                case "stop" -> {
                    BaritoneBridge.cancel();
                    Chat.info("Pathfinding annulé.");
                }
                case "hud" -> AtrixClient.get().openClickGui();
                case "help", "aide" -> help();
                default -> Chat.warn("Commande inconnue : ." + command + " (essaye .help)");
            }
        } catch (Exception e) {
            Chat.warn("Erreur d'exécution : " + e.getMessage());
        }
        return true;
    }

    // ------------------------------------------------------------------
    //  Commandes
    // ------------------------------------------------------------------

    private void config(String[] args) {
        ConfigManager cfg = ConfigManager.getInstance();
        if (args.length == 0) {
            Chat.info("Utilisation : .config save|load|list|delete|reset <nom>");
            return;
        }
        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "save" -> {
                String name = args.length > 1 ? args[1] : "default";
                Chat.info(cfg.saveProfile(name) ? "Profil sauvegardé : " + name
                        : "Échec de la sauvegarde.");
            }
            case "load" -> {
                String name = args.length > 1 ? args[1] : "default";
                Chat.info(cfg.loadProfile(name) ? "Profil chargé : " + name
                        : "Profil introuvable : " + name);
            }
            case "list" -> Chat.info("Profils : " + String.join(", ", cfg.listProfiles()));
            case "delete" -> {
                if (args.length > 1) {
                    Chat.info(cfg.deleteProfile(args[1]) ? "Profil supprimé." : "Profil introuvable.");
                }
            }
            case "reset" -> {
                cfg.resetAll();
                Chat.info("Configuration réinitialisée.");
            }
            case "reload" -> {
                cfg.load();
                Chat.info("Configuration rechargée.");
            }
            default -> Chat.info("Sous-commande inconnue : " + args[0]);
        }
    }

    private void bind(String[] args) {
        if (args.length < 2) {
            Chat.info("Utilisation : .bind <module> <touche>");
            return;
        }
        Module module = AtrixClient.get().modules().byName(args[0]);
        if (module == null) {
            Chat.warn("Module introuvable : " + args[0]);
            return;
        }
        KeyMapping[] dummy = new KeyMapping[0];
        // Nom de touche : on accepte un code numérique ou un nom GLFW.
        int code = parseKey(args[1]);
        if (code == -1) {
            Chat.warn("Touche inconnue : " + args[1]);
            return;
        }
        var bind = dev.atrix.core.keybind.Keybind.ofKey(code);
        String owner = AtrixClient.get().keybinds().conflictOwner(bind);
        if (owner != null && !owner.contains(module.getName())) {
            Chat.warn("Conflit : « " + bind.displayString() + " » déjà pris par " + owner + ".");
        }
        module.setKeybind(bind);
        Chat.success(module.getName() + " → " + bind.displayString());
    }

    private void unbind(String[] args) {
        if (args.length == 0) {
            return;
        }
        Module module = AtrixClient.get().modules().byName(args[0]);
        if (module == null) {
            Chat.warn("Module introuvable : " + args[0]);
            return;
        }
        module.setKeybind(null);
        Chat.info("Touche retirée de " + module.getName());
    }

    private void toggle(String[] args) {
        if (args.length == 0) {
            Chat.info("Utilisation : .toggle <module>");
            return;
        }
        Module module = AtrixClient.get().modules().byName(args[0]);
        if (module == null) {
            Chat.warn("Module introuvable : " + args[0]);
            return;
        }
        module.toggle();
        Chat.info(module.getName() + " : " + (module.isEnabled() ? "activé" : "désactivé"));
    }

    private void gotoCmd(String[] args) {
        if (args.length < 3) {
            Chat.info("Utilisation : .goto <x> <y> <z>");
            return;
        }
        GoTo goTo = (GoTo) AtrixClient.get().modules().byId("goto");
        goTo.pathTo(Integer.parseInt(args[0]), Integer.parseInt(args[1]),
                Integer.parseInt(args[2]));
        Chat.info("GoTo : destination " + args[0] + " " + args[1] + " " + args[2]);
    }

    private void mineCmd(String[] args) {
        if (args.length == 0) {
            Chat.info("Utilisation : .mine <bloc> [bloc…]");
            return;
        }
        Mine mine = (Mine) AtrixClient.get().modules().byId("mine");
        mine.mineBlocks(args);
        Chat.info("Mine : " + String.join(", ", args));
    }

    private void followCmd(String[] args) {
        if (args.length == 0) {
            Chat.info("Utilisation : .follow <joueur>");
            return;
        }
        Follow follow = (Follow) AtrixClient.get().modules().byId("follow");
        follow.followPlayer(args[0]);
        Chat.info("Follow : " + args[0]);
    }

    private void help() {
        Chat.info(".config save|load|list|delete|reset — profils");
        Chat.info(".bind <module> <touche> / .unbind <module>");
        Chat.info(".toggle <module> — active/désactive");
        Chat.info(".goto x y z · .mine bloc · .follow joueur · .stop — Baritone");
        Chat.info(".hud — ouvre le ClickGUI");
    }

    private static int parseKey(String raw) {
        try {
            return Integer.parseInt(raw);
        } catch (NumberFormatException ignored) {
            // Pas un code : on tente un nom GLFW.
        }
        String name = "GLFW_KEY_" + raw.toUpperCase(Locale.ROOT).replace(' ', '_');
        try {
            return org.lwjgl.glfw.GLFW.class.getField(name).getInt(null);
        } catch (ReflectiveOperationException e) {
            return -1;
        }
    }

    public boolean isInterceptNext() {
        return interceptNext;
    }
}
