/*
 * This file is part of Atrix (GPL-3.0).
 *
 * Inspiration : Wurst7 (GPL-3.0) — « AutoMine ».
 */
package dev.atrix.core.modules.world;

import dev.atrix.AtrixClient;
import dev.atrix.core.Category;
import dev.atrix.core.Module;
import dev.atrix.core.event.Events;
import dev.atrix.core.setting.NumberSetting;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * Mine en continu le bloc visé, jusqu'à le casser puis passer au suivant.
 *
 * <p>Différence avec {@link Nuker} : on respecte la visée du joueur, donc
 * le comportement reste très proche du minage normal.
 */
public class AutoMine extends Module {
    private final NumberSetting delay = settings.add(
            new NumberSetting("Délai (tick)", 2, 1, 20, 1, true));

    private BlockPos current;
    private int timer;

    public AutoMine() {
        super("automine", "AutoMine", Category.WORLD,
                "Mine automatiquement le bloc visé sans avoir à maintenir le clic.");
    }

    @Override
    protected void onEnable() {
        AtrixClient.get().bus().subscribe(Events.Tick.class, this, this::onTick);
        current = null;
    }

    @Override
    protected void onDisable() {
        if (inGame() && mc.gameMode != null) {
            mc.gameMode.stopDestroyBlock();
        }
        current = null;
    }

    private void onTick(Events.Tick event) {
        if (!event.pre() || !inGame() || mc.gameMode == null) {
            return;
        }

        if (!(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) {
            if (current != null) {
                mc.gameMode.stopDestroyBlock();
                current = null;
            }
            return;
        }

        BlockPos pos = hit.getBlockPos();
        BlockState state = mc.level.getBlockState(pos);
        if (state.isAir()) {
            mc.gameMode.stopDestroyBlock();
            current = null;
            return;
        }

        if (!pos.equals(current)) {
            current = pos;
            timer = 0;
        }
        if (++timer < delay.getInt()) {
            return;
        }
        timer = 0;

        if (mc.gameMode.continueDestroyBlock(pos, hit.getDirection())) {
            mc.player.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        }
    }
}
