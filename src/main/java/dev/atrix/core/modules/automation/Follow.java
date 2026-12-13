/*
 * This file is part of Atrix (GPL-3.0).
 *
 * S'appuie sur l'API publique de Baritone (LGPL-3.0), jamais recopiée.
 */
package dev.atrix.core.modules.automation;

import dev.atrix.core.Category;
import dev.atrix.core.Module;
import dev.atrix.core.setting.StringSetting;
import dev.atrix.integration.BaritoneBridge;
import dev.atrix.util.Chat;

/** Suivi automatique d'un joueur via Baritone. */
public class Follow extends Module {
    private final StringSetting target = settings.add(
            new StringSetting("Joueur", "Nom (fragment) du joueur à suivre",
                    "Steve", 32));

    public Follow() {
        super("follow", "Follow", Category.AUTOMATION,
                "Demande à Baritone de suivre un joueur en continu.");
    }

    @Override
    protected void onEnable() {
        if (!BaritoneBridge.isAvailable()) {
            Chat.warn("Follow : Baritone n'est pas installé.");
            setEnabled(false);
            return;
        }
        if (!BaritoneBridge.follow(target.get())) {
            Chat.warn("Follow : impossible de lancer le suivi.");
        }
    }

    @Override
    protected void onDisable() {
        BaritoneBridge.cancel();
    }

    public void followPlayer(String name) {
        target.setSilently(name);
        if (!isEnabled()) {
            setEnabled(true);
        } else {
            BaritoneBridge.follow(name);
        }
    }
}
