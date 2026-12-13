/*
 * This file is part of Atrix (GPL-3.0).
 *
 * Inspiration : Meteor Client (GPL-3.0) et Wurst7 (GPL-3.0), réécrit pour
 * l'architecture Atrix. Aucun code copié tel quel.
 */
package dev.atrix.core.modules.combat;

import dev.atrix.AtrixClient;
import dev.atrix.core.Category;
import dev.atrix.core.Module;
import dev.atrix.core.event.Events;
import dev.atrix.core.setting.BoolSetting;
import dev.atrix.core.setting.EnumSetting;
import dev.atrix.core.setting.NumberSetting;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.List;

/**
 * Attaque automatiquement l'entité hostile la plus proche.
 *
 * <p>Volontairement simple et déterministe : une cible à la fois, portée
 * et cooldown réglables, attaque uniquement si l'ennemi est visible
 * (option). Aucune rotation forcée n'est envoyée par défaut, pour rester
 * discret et éviter de casser le visuel.
 */
public class KillAura extends Module {
    private final NumberSetting range = settings.add(
            new NumberSetting("Portée", 3.0, 1.0, 6.0, 0.1, false));
    private final NumberSetting cooldown = settings.add(
            new NumberSetting("Cooldown (tick)", 12, 1, 40, 1, true));
    private final BoolSetting players = settings.add(
            new BoolSetting("Cibler les joueurs", false));
    private final BoolSetting monsters = settings.add(
            new BoolSetting("Cibler les monstres", true));
    private final BoolSetting onlyVisible = settings.add(
            new BoolSetting("Seulement visibles", true));
    private final EnumSetting<Mode> mode = settings.add(
            new EnumSetting<>("Mode", Mode.SINGLE));

    private int tickCounter;
    private LivingEntity target;

    public enum Mode {
        SINGLE, ALL
    }

    public KillAura() {
        super("killaura", "KillAura", Category.COMBAT,
                "Attaque automatiquement l'entité hostile la plus proche dans la portée.");
    }

    @Override
    protected void onEnable() {
        AtrixClient.get().bus().subscribe(Events.Tick.class, this, this::onTick);
        tickCounter = 0;
    }

    private void onTick(Events.Tick event) {
        if (!event.pre() || !inGame()) {
            return;
        }

        if (++tickCounter < cooldown.getInt()) {
            return;
        }

        if (!(mode.get() == Mode.SINGLE && target != null && isValid(target))) {
            target = findTarget();
        }

        if (target == null) {
            return;
        }

        tickCounter = 0;
        if (mc.gameMode == null) {
            return;
        }
        mc.gameMode.attack(mc.player, target);
        mc.player.swing(InteractionHand.MAIN_HAND);
    }

    private boolean isValid(LivingEntity entity) {
        return entity.isAlive()
                && mc.player != null
                && mc.player.distanceTo(entity) <= range.getDouble()
                && (!onlyVisible.getBool() || mc.player.hasLineOfSight(entity));
    }

    private LivingEntity findTarget() {
        if (mc.player == null || mc.level == null) {
            return null;
        }
        Vec3 eye = mc.player.getEyePosition();
        List<Entity> candidates = mc.level.getEntities(mc.player,
                mc.player.getBoundingBox().inflate(range.getDouble()));

        return candidates.stream()
                .filter(e -> e instanceof LivingEntity)
                .map(e -> (LivingEntity) e)
                .filter(this::isValid)
                .filter(e -> e != mc.player)
                .filter(e -> {
                    if (e instanceof Player p) {
                        return players.getBool() && !p.isCreative() && !p.isSpectator();
                    }
                    if (e instanceof Mob m) {
                        return monsters.getBool() || m instanceof Enemy;
                    }
                    return false;
                })
                .min(Comparator.comparingDouble(e -> e.distanceToSqr(eye)))
                .orElse(null);
    }
}
