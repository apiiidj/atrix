/*
 * This file is part of Atrix (GPL-3.0).
 *
 * Inspiration : Wurst7 (GPL-3.0) — idée du « AutoSprint » permanent.
 */
package dev.atrix.core.modules.movement;

import dev.atrix.AtrixClient;
import dev.atrix.core.Category;
import dev.atrix.core.Module;
import dev.atrix.core.event.Events;
import dev.atrix.core.setting.BoolSetting;

/**
 * Maintient le sprint dès qu'on avance (comme le sprint « toujours » de
 * Wurst, mais sans toucher aux contrôles vanilla).
 */
public class Sprint extends Module {
    private final BoolSetting onlyWhenMoving = settings.add(
            new BoolSetting("Seulement en mouvement", true));

    public Sprint() {
        super("sprint", "Sprint", Category.MOVEMENT,
                "Garde le sprint actif automatiquement en avançant.");
    }

    @Override
    protected void onEnable() {
        AtrixClient.get().bus().subscribe(Events.Tick.class, this, this::onTick);
    }

    private void onTick(Events.Tick event) {
        if (!event.pre() || !inGame()) {
            return;
        }
        boolean moving = mc.player.input.getMoveVector().lengthSquared() > 0.001f;
        if (onlyWhenMoving.getBool() && !moving) {
            return;
        }
        // On laisse le jeu gérer la faim : setSprinting est refusé si épuisé.
        if (mc.player.getFoodData().getFoodLevel() > 6 || mc.player.getAbilities().mayfly) {
            mc.player.setSprinting(true);
        }
    }
}
