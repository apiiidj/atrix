/*
 * This file is part of Atrix (GPL-3.0).
 *
 * Inspiration : Meteor Client / Wurst7 (GPL-3.0) — « FastPlace ».
 */
package dev.atrix.core.modules.player;

import dev.atrix.AtrixClient;
import dev.atrix.core.Category;
import dev.atrix.core.Module;
import dev.atrix.core.event.Events;
import dev.atrix.core.setting.NumberSetting;

/**
 * Réduit le délai entre deux placements de blocs.
 *
 * <p>On agit sur le compteur vanilla {@code rightClickDelay} : le
 * placement reste celui du jeu (pas de paquet inventé), seule la cadence
 * change. La valeur minimale 1 tick évite les envois en rafale.
 */
public class FastPlace extends Module {
    private final NumberSetting delay = settings.add(
            new NumberSetting("Délai (tick)", 1, 1, 4, 1, true));

    public FastPlace() {
        super("fastplace", "FastPlace", Category.PLAYER,
                "Pose les blocs plus vite en réduisant le délai de clic droit.");
    }

    @Override
    protected void onEnable() {
        AtrixClient.get().bus().subscribe(Events.Tick.class, this, this::onTick);
    }

    private void onTick(Events.Tick event) {
        if (!event.pre() || !inGame()) {
            return;
        }
        if (mc.rightClickDelay > delay.getInt()) {
            mc.rightClickDelay = delay.getInt();
        }
    }
}
