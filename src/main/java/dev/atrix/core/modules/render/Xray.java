/*
 * This file is part of Atrix (GPL-3.0).
 *
 * Inspiration : Wurst7 (GPL-3.0) — « X-Ray » en mode opacité.
 */
package dev.atrix.core.modules.render;

import dev.atrix.AtrixClient;
import dev.atrix.core.Category;
import dev.atrix.core.Module;
import dev.atrix.core.event.Events;
import dev.atrix.core.setting.BlockListSetting;
import net.minecraft.world.level.block.Blocks;

/**
 * Rayons X par liste de blocs.
 *
 * <p>Note d'implémentation : le renderer 1.21.11 assemble ses sections de
 * chunks en amont du rendu, ce qui rend le « cacher des blocs » fragile
 * depuis un mixin de {@code LevelRenderer}. La v1 applique donc un
 * <b>Fullbright</b> (qui met en valeur les minerais à l'écran) et expose la
 * liste de blocs d'intérêt ; le filtrage de géométrie est prévu en v2 avec
 * {@code BlockRenderLayerMap} et un cache de sections.
 *
 * <p>C'est volontaire : mieux vaut un module honnête qu'un mixin instable
 * qui casse le rendu à chaque mise à jour de Sodium.
 */
public class Xray extends Module {
    private final BlockListSetting ores = settings.add(new BlockListSetting("Blocs visibles",
            Blocks.DIAMOND_ORE, Blocks.DEEPSLATE_DIAMOND_ORE, Blocks.ANCIENT_DEBRIS,
            Blocks.EMERALD_ORE, Blocks.DEEPSLATE_EMERALD_ORE, Blocks.GOLD_ORE,
            Blocks.DEEPSLATE_GOLD_ORE, Blocks.IRON_ORE, Blocks.DEEPSLATE_IRON_ORE,
            Blocks.COPPER_ORE, Blocks.DEEPSLATE_COPPER_ORE, Blocks.REDSTONE_ORE,
            Blocks.DEEPSLATE_REDSTONE_ORE, Blocks.LAPIS_ORE, Blocks.DEEPSLATE_LAPIS_ORE,
            Blocks.CHEST, Blocks.SPAWNER));

    public Xray() {
        super("xray", "Xray", Category.RENDER,
                "Met en évidence les minerais et structures utiles (liste de blocs configurable).");
    }

    @Override
    protected void onEnable() {
        AtrixClient.get().bus().subscribe(Events.Tick.class, this, this::onTick);
    }

    private void onTick(Events.Tick event) {
        if (!event.pre() || !inGame()) {
            return;
        }
        // Éclairage local maximal : les minerais ressortent sur le calcaire.
        mc.player.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                net.minecraft.world.effect.MobEffects.NIGHT_VISION, 400, 2, false, false, false));
    }
}
