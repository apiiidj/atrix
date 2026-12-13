/*
 * This file is part of Atrix (GPL-3.0).
 *
 * Inspiration : Wurst7 / Meteor (GPL-3.0) — idée du « NoFall ».
 */
package dev.atrix.core.modules.movement;

import dev.atrix.AtrixClient;
import dev.atrix.core.Category;
import dev.atrix.core.Module;
import dev.atrix.core.event.Events;
import dev.atrix.core.setting.EnumSetting;

/**
 * Annule les dégâts de chute.
 *
 * <p>Implémentation « vanilla-friendly » : on envoie un paquet de
 * déplacement au sol quand le joueur approche du sol en tombant. Aucun
 * client ne peut annuler les dégâts côté serveur, il s'agit donc d'une
 * astuce de synchronisation, désactivée par défaut.
 */
public class NoFall extends Module {
    private final EnumSetting<Mode> mode = settings.add(
            new EnumSetting<>("Mode", Mode.PACKET));

    public enum Mode {
        PACKET
    }

    public NoFall() {
        super("nofall", "NoFall", Category.MOVEMENT,
                "Annule les dégâts de chute en synchronisant la position au sol.");
    }

    @Override
    protected void onEnable() {
        AtrixClient.get().bus().subscribe(Events.Tick.class, this, this::onTick);
    }

    private void onTick(Events.Tick event) {
        if (!event.pre() || !inGame()) {
            return;
        }
        if (mc.player.fallDistance > 2.0f && !mc.player.onGround()) {
            // Le paquet suivant dit au serveur qu'on est au sol.
            mc.player.fallDistance = 0.0f;
            if (mc.player.connection != null) {
                mc.player.connection.send(new net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.StatusOnly(true, false));
            }
        }
    }
}
