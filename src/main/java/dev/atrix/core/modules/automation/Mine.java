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

/** Minage automatisé d'une liste de blocs via Baritone. */
public class Mine extends Module {
    private final StringSetting blocks = settings.add(
            new StringSetting("Blocs", "Liste séparée par des virgules",
                    "diamond_ore,deepslate_diamond_ore,ancient_debris", 512));

    public Mine() {
        super("mine", "Mine", Category.AUTOMATION,
                "Demande à Baritone de miner les blocs listés jusqu'à épuisement.");
    }

    @Override
    protected void onEnable() {
        if (!BaritoneBridge.isAvailable()) {
            Chat.warn("Mine : Baritone n'est pas installé.");
            setEnabled(false);
            return;
        }
        String[] names = blocks.get().split(",");
        for (int i = 0; i < names.length; i++) {
            names[i] = names[i].trim();
        }
        if (names.length == 0 || names[0].isEmpty()) {
            Chat.warn("Mine : aucun bloc configuré.");
            setEnabled(false);
            return;
        }
        BaritoneBridge.mine(names);
    }

    @Override
    protected void onDisable() {
        BaritoneBridge.cancel();
    }

    /** Démarre un minage immédiat pour les commandes. */
    public void mineBlocks(String... ids) {
        blocks.setSilently(String.join(",", ids));
        if (!isEnabled()) {
            setEnabled(true);
        } else {
            BaritoneBridge.mine(ids);
        }
    }
}
