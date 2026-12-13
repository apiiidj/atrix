/*
 * This file is part of Atrix (GPL-3.0).
 *
 * S'appuie sur l'API publique de Baritone (LGPL-3.0), jamais recopiée.
 */
package dev.atrix.core.modules.automation;

import dev.atrix.AtrixClient;
import dev.atrix.core.Category;
import dev.atrix.core.Module;
import dev.atrix.core.setting.NumberSetting;
import dev.atrix.integration.BaritoneBridge;

/**
 * Déplacement automatique vers des coordonnées via Baritone.
 *
 * <p>Sans Baritone installé, le module s'active mais affiche un message
 * clair et n'agit pas : le reste du client n'est jamais affecté.
 */
public class GoTo extends Module {
    private final NumberSetting x = settings.add(
            new NumberSetting("X", 0, -30_000_000, 30_000_000, 1, true));
    private final NumberSetting y = settings.add(
            new NumberSetting("Y", 64, -64, 320, 1, true));
    private final NumberSetting z = settings.add(
            new NumberSetting("Z", 0, -30_000_000, 30_000_000, 1, true));

    public GoTo() {
        super("goto", "GoTo", Category.AUTOMATION,
                "Demande à Baritone de te conduire aux coordonnées choisies.");
    }

    @Override
    protected void onEnable() {
        if (!BaritoneBridge.isAvailable()) {
            dev.atrix.util.Chat.warn("GoTo : Baritone n'est pas installé.");
            setEnabled(false);
            return;
        }
        boolean ok = BaritoneBridge.gotoBlock(x.getInt(), y.getInt(), z.getInt());
        if (!ok) {
            dev.atrix.util.Chat.warn("GoTo : Baritone a refusé la demande.");
        }
    }

    @Override
    protected void onDisable() {
        BaritoneBridge.cancel();
    }

    /** Point d'entrée pour les commandes (`.goto 100 64 200`). */
    public void pathTo(int bx, int by, int bz) {
        x.setSilently((double) bx);
        y.setSilently((double) by);
        z.setSilently((double) bz);
        if (!isEnabled()) {
            setEnabled(true);
        } else {
            BaritoneBridge.gotoBlock(bx, by, bz);
        }
    }
}
