/*
 * This file is part of Atrix (GPL-3.0).
 *
 * Inspiration : Meteor Client (GPL-3.0) et Wurst7 (GPL-3.0) — ESP boîtes/tracés.
 */
package dev.atrix.core.modules.render;

import dev.atrix.AtrixClient;
import dev.atrix.core.Category;
import dev.atrix.core.Module;
import dev.atrix.core.event.Events;
import dev.atrix.core.setting.BoolSetting;
import dev.atrix.core.setting.ColorSetting;
import dev.atrix.core.setting.NumberSetting;
import dev.atrix.util.render.Render3D;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Affiche des boîtes autour des entités à travers les murs.
 *
 * <p>Le rendu 3D passe par le gestionnaire de buffers du jeu
 * ({@code MultiBufferSource}) : aucune écriture OpenGL directe, donc
 * compatible Sodium/Iris et transparent pour les shaders.
 */
public class ESP extends Module {
    private final NumberSetting range = settings.add(
            new NumberSetting("Portée", 64.0, 8.0, 256.0, 2.0, true));
    private final BoolSetting players = settings.add(
            new BoolSetting("Joueurs", true));
    private final BoolSetting mobs = settings.add(
            new BoolSetting("Mobs", false));
    private final BoolSetting throughWalls = settings.add(
            new BoolSetting("À travers les murs", true));
    private final ColorSetting playerColor = settings.add(
            new ColorSetting("Couleur joueurs", 0xFFFF5C5C));
    private final ColorSetting mobColor = settings.add(
            new ColorSetting("Couleur mobs", 0xFFFFB45C));

    public ESP() {
        super("esp", "ESP", Category.RENDER,
                "Dessine une boîte autour des joueurs et des mobs, même à travers les murs.");
    }

    @Override
    protected void onEnable() {
        AtrixClient.get().bus().subscribe(Events.Render3D.class, this, this::onRender);
    }

    private void onRender(Events.Render3D event) {
        if (!inGame()) {
            return;
        }
        Vec3 cam = Render3D.cameraPos();
        double maxDist = range.getDouble();

        for (Entity entity : mc.level.entitiesForRendering()) {
            if (entity == mc.player || !(entity instanceof LivingEntity living)) {
                continue;
            }
            boolean isPlayer = entity instanceof Player;
            if (isPlayer && !players.getBool()) {
                continue;
            }
            if (!isPlayer && !mobs.getBool()) {
                continue;
            }
            if (cam.distanceToSqr(entity.position()) > maxDist * maxDist) {
                continue;
            }

            int color = isPlayer ? playerColor.getColor() : mobColor.getColor();
            AABB box = living.getBoundingBox().move(-cam.x, -cam.y, -cam.z);
            Render3D.drawBox(event.matrices(), event.consumers(), box, color,
                    throughWalls.getBool());
        }
    }
}
