/*
 * This file is part of Atrix (GPL-3.0).
 *
 * Inspiration : Meteor Client (GPL-3.0) — « AutoEat ».
 */
package dev.atrix.core.modules.player;

import dev.atrix.AtrixClient;
import dev.atrix.core.Category;
import dev.atrix.core.Module;
import dev.atrix.core.event.Events;
import dev.atrix.core.setting.NumberSetting;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Mange automatiquement quand la faim descend sous un seuil.
 *
 * <p>Pour un usage raisonnable, on ne mange que des aliments sûrs (pas de
 * chair de zombie, pas de seau de lait) et on ne touche pas à la barre
 * rapide : l'aliment est utilisé depuis l'inventaire si besoin.
 */
public class AutoEat extends Module {
    private final NumberSetting hungerThreshold = settings.add(
            new NumberSetting("Seuil de faim", 14, 2, 19, 1, true));

    private int eatCooldown;

    public AutoEat() {
        super("autoeat", "AutoEat", Category.PLAYER,
                "Mange automatiquement quand la faim descend sous le seuil choisi.");
    }

    @Override
    protected void onEnable() {
        AtrixClient.get().bus().subscribe(Events.Tick.class, this, this::onTick);
        eatCooldown = 0;
    }

    private void onTick(Events.Tick event) {
        if (!event.pre() || !inGame()) {
            return;
        }
        if (eatCooldown > 0) {
            eatCooldown--;
            return;
        }
        if (mc.player.getFoodData().getFoodLevel() > hungerThreshold.getInt()) {
            return;
        }
        if (!mc.player.getMainHandItem().isEmpty()) {
            return;
        }

        int slot = findFoodSlot();
        if (slot < 0) {
            return;
        }
        Inventory inventory = mc.player.getInventory();
        int previous = inventory.getSelectedSlot();
        inventory.setSelectedSlot(slot);
        mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);
        eatCooldown = 8;
        // On laisse le jeu terminer l'animation puis on revient.
        inventory.setSelectedSlot(previous);
    }

    private int findFoodSlot() {
        Inventory inventory = mc.player.getInventory();
        for (int i = 0; i < 9; i++) {
            ItemStack stack = inventory.getItem(i);
            if (isSafeFood(stack)) {
                return i;
            }
        }
        return -1;
    }

    private boolean isSafeFood(ItemStack stack) {
        return stack.is(Items.BREAD) || stack.is(Items.COOKED_BEEF)
                || stack.is(Items.COOKED_PORKCHOP) || stack.is(Items.COOKED_CHICKEN)
                || stack.is(Items.COOKED_MUTTON) || stack.is(Items.COOKED_COD)
                || stack.is(Items.GOLDEN_CARROT) || stack.is(Items.APPLE)
                || stack.is(Items.BAKED_POTATO) || stack.is(Items.CARROT);
    }
}
