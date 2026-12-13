/*
 * This file is part of Atrix (GPL-3.0).
 *
 * Inspiration : Wurst7 (GPL-3.0) — « Fullbright ».
 */
package dev.atrix.core.modules.render;

import dev.atrix.AtrixClient;
import dev.atrix.core.Category;
import dev.atrix.core.Module;
import dev.atrix.core.event.Events;
import dev.atrix.core.setting.NumberSetting;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

/**
 * Éclaire la scène sans shader : applique un effet de vision nocturne local
 * (invisible dans l'inventaire) et restaure l'état à la désactivation.
 */
public class Fullbright extends Module {
    private final NumberSetting strength = settings.add(
            new NumberSetting("Intensité", 1.0, 0.2, 1.0, 0.1, false));

    private MobEffectInstance previous;

    public Fullbright() {
        super("fullbright", "Fullbright", Category.RENDER,
                "Éclaire la scène en appliquant une vision nocturne locale.");
    }

    @Override
    protected void onEnable() {
        AtrixClient.get().bus().subscribe(Events.Tick.class, this, this::onTick);
    }

    @Override
    protected void onDisable() {
        if (inGame()) {
            mc.player.removeEffect(MobEffects.NIGHT_VISION);
        }
    }

    private void onTick(Events.Tick event) {
        if (!event.pre() || !inGame()) {
            return;
        }
        MobEffectInstance effect = new MobEffectInstance(MobEffects.NIGHT_VISION, 400,
                (int) (strength.getDouble() * 2), false, false, false);
        mc.player.addEffect(effect);
    }
}
