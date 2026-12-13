/*
 * This file is part of Atrix (GPL-3.0).
 *
 * Inspiration : Wurst7 (GPL-3.0) — « Nuker ».
 */
package dev.atrix.core.modules.world;

import dev.atrix.AtrixClient;
import dev.atrix.core.Category;
import dev.atrix.core.Module;
import dev.atrix.core.event.Events;
import dev.atrix.core.setting.BoolSetting;
import dev.atrix.core.setting.NumberSetting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Casse rapidement les blocs autour du joueur.
 *
 * <p>Sécurité : le module vérifie la dureté du bloc, ignore la bedrock et
 * respecte un budget de blocs par tick (configurable) pour ne pas saturer
 * la connexion ni se faire repérer instantanément.
 */
public class Nuker extends Module {
    private final NumberSetting radius = settings.add(
            new NumberSetting("Rayon", 3.0, 1.0, 6.0, 0.5, false));
    private final NumberSetting blocksPerTick = settings.add(
            new NumberSetting("Blocs par tick", 3, 1, 20, 1, true));
    private final BoolSetting ignoreBedrock = settings.add(
            new BoolSetting("Ignorer la bedrock", true));

    public Nuker() {
        super("nuker", "Nuker", Category.WORLD,
                "Casse les blocs autour de toi, avec un budget de blocs par tick.");
    }

    @Override
    protected void onEnable() {
        AtrixClient.get().bus().subscribe(Events.Tick.class, this, this::onTick);
    }

    private void onTick(Events.Tick event) {
        if (!event.pre() || !inGame() || mc.gameMode == null) {
            return;
        }
        BlockPos center = mc.player.blockPosition();
        int r = radius.getInt();
        int budget = blocksPerTick.getInt();

        outer:
        for (int dx = -r; dx <= r; dx++) {
            for (int dy = -r; dy <= r; dy++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (budget <= 0) {
                        break outer;
                    }
                    BlockPos pos = center.offset(dx, dy, dz);
                    BlockState state = mc.level.getBlockState(pos);
                    if (state.isAir()) {
                        continue;
                    }
                    if (ignoreBedrock.getBool() && state.is(net.minecraft.world.level.block.Blocks.BEDROCK)) {
                        continue;
                    }
                    if (state.getDestroySpeed(mc.level, pos) < 0) {
                        continue;
                    }
                    mc.gameMode.destroyBlock(pos);
                    budget--;
                }
            }
        }
    }
}
