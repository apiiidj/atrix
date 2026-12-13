/*
 * This file is part of Atrix (GPL-3.0).
 *
 * Inspiration : Wurst7 (GPL-3.0) — idée du « Flight ».
 */
package dev.atrix.core.modules.movement;

import dev.atrix.AtrixClient;
import dev.atrix.core.Category;
import dev.atrix.core.Module;
import dev.atrix.core.event.Events;
import dev.atrix.core.setting.EnumSetting;
import dev.atrix.core.setting.NumberSetting;

/**
 * Vol en mode créatif local (« abilities »).
 *
 * <p>Ce module ne triche que si le serveur accepte les capacités vol : sur
 * un serveur survie, il ne fait rien (le jeu ignore les abilities). C'est un
 * choix assumé : aucun contournement de protocole.
 */
public class Flight extends Module {
    private final NumberSetting speed = settings.add(
            new NumberSetting("Vitesse", 1.0, 0.1, 4.0, 0.1, false));
    private final NumberSetting hoverHeight = settings.add(
            new NumberSetting("Hauteur de survol", 0.0, 0.0, 8.0, 0.5, false));
    private final EnumSetting<Mode> mode = settings.add(
            new EnumSetting<>("Mode", Mode.ABILITIES));

    private boolean previousFlying;
    private boolean previousAllowFlying;

    public enum Mode {
        ABILITIES
    }

    public Flight() {
        super("flight", "Flight", Category.MOVEMENT,
                "Active le vol créatif local et règle la vitesse de déplacement.");
    }

    @Override
    protected void onEnable() {
        AtrixClient.get().bus().subscribe(Events.Tick.class, this, this::onTick);
        if (inGame()) {
            previousAllowFlying = mc.player.getAbilities().mayfly;
            previousFlying = mc.player.getAbilities().flying;
            mc.player.getAbilities().mayfly = true;
        }
    }

    @Override
    protected void onDisable() {
        if (inGame()) {
            mc.player.getAbilities().mayfly = previousAllowFlying;
            mc.player.getAbilities().flying = previousFlying;
            mc.player.getAbilities().setFlyingSpeed(0.05f);
        }
    }

    private void onTick(Events.Tick event) {
        if (!event.pre() || !inGame()) {
            return;
        }
        var abilities = mc.player.getAbilities();
        abilities.mayfly = true;
        abilities.setFlyingSpeed(0.05f * speed.getFloat());

        if (mc.options.keyJump.isDown() || hoverHeight.getDouble() <= 0) {
            abilities.flying = true;
        }
        if (mc.options.keyShift.isDown()) {
            abilities.flying = false;
        }
    }
}
