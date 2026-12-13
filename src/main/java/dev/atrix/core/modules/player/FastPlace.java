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
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * Pose les blocs plus vite que le délai vanilla.
 *
 * <p>Plutôt que de modifier un champ interne du jeu (fragile et intrusif),
 * le module déclenche lui-même l'utilisation de l'objet avec son propre
 * intervalle en ticks, en s'appuyant sur {@code MultiPlayerGameMode}.
 */
public class FastPlace extends Module {
    private final NumberSetting delay = settings.add(
            new NumberSetting("Délai (tick)", 2, 1, 4, 1, true));

    private int timer;

    public FastPlace() {
        super("fastplace", "FastPlace", Category.PLAYER,
                "Pose les blocs plus vite en réduisant le délai entre deux placements.");
    }

    @Override
    protected void onEnable() {
        AtrixClient.get().bus().subscribe(Events.Tick.class, this, this::onTick);
        timer = 0;
    }

    private void onTick(Events.Tick event) {
        if (!event.pre() || !inGame() || mc.gameMode == null) {
            return;
        }
        if (!mc.options.keyUse.isDown()) {
            timer = 0;
            return;
        }
        if (++timer < delay.getInt()) {
            return;
        }
        timer = 0;

        if (!(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) {
            return;
        }
        if (mc.player.getMainHandItem().isEmpty()) {
            return;
        }
        var result = mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, hit);
        if (result.consumesAction()) {
            mc.player.swing(InteractionHand.MAIN_HAND);
        }
    }
}
