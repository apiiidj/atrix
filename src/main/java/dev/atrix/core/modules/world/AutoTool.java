/*
 * This file is part of Atrix (GPL-3.0).
 *
 * Inspiration : Wurst7 (GPL-3.0) — « AutoTool ».
 */
package dev.atrix.core.modules.world;

import dev.atrix.AtrixClient;
import dev.atrix.core.Category;
import dev.atrix.core.Module;
import dev.atrix.core.event.Events;
import dev.atrix.core.setting.BoolSetting;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * Sélectionne automatiquement le meilleur outil pour le bloc visé.
 *
 * <p>Compare la vitesse de destruction de chaque item de la barre rapide et
 * bascule sur le meilleur ; l'item précédent est restauré dès que la cible
 * change de « famille » d'outil.
 */
public class AutoTool extends Module {
    private final BoolSetting revertSlot = settings.add(
            new BoolSetting("Revenir à la fin", false));

    private int originalSlot = -1;
    private int bestSlot = -1;

    public AutoTool() {
        super("autotool", "AutoTool", Category.WORLD,
                "Équipe le meilleur outil disponible pour le bloc visé.");
    }

    @Override
    protected void onEnable() {
        AtrixClient.get().bus().subscribe(Events.Tick.class, this, this::onTick);
        originalSlot = -1;
        bestSlot = -1;
    }

    @Override
    protected void onDisable() {
        if (inGame() && originalSlot >= 0) {
            mc.player.getInventory().setSelectedSlot(originalSlot);
        }
        originalSlot = -1;
    }

    private void onTick(Events.Tick event) {
        if (!event.pre() || !inGame()) {
            return;
        }

        if (!(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) {
            return;
        }
        BlockState state = mc.level.getBlockState(hit.getBlockPos());
        if (state.isAir()) {
            return;
        }

        Inventory inventory = mc.player.getInventory();
        int slot = findBestSlot(state);
        if (slot >= 0 && slot != inventory.getSelectedSlot()) {
            if (originalSlot < 0) {
                originalSlot = inventory.getSelectedSlot();
            }
            inventory.setSelectedSlot(slot);
            bestSlot = slot;
        } else if (revertSlot.getBool() && originalSlot >= 0 && bestSlot < 0) {
            inventory.setSelectedSlot(originalSlot);
            originalSlot = -1;
        }
    }

    private int findBestSlot(BlockState state) {
        Inventory inventory = mc.player.getInventory();
        int best = -1;
        float bestSpeed = 1.0f;
        for (int i = 0; i < 9; i++) {
            ItemStack stack = inventory.getItem(i);
            float speed = stack.getDestroySpeed(state);
            if (speed > bestSpeed) {
                bestSpeed = speed;
                best = i;
            }
        }
        return best;
    }
}
