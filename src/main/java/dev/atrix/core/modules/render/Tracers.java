/*
 * This file is part of Atrix (GPL-3.0).
 *
 * Inspiration : Meteor Client (GPL-3.0) — tracés vers les entités.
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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Lignes partant de la caméra vers les entités proches. */
public class Tracers extends Module {
    private final NumberSetting range = settings.add(
            new NumberSetting("Portée", 96.0, 16.0, 256.0, 2.0, true));
    private final BoolSetting players = settings.add(new BoolSetting("Joueurs", true));
    private final ColorSetting color = settings.add(
            new ColorSetting("Couleur", 0xFF7C5CFF));

    public Tracers() {
        super("tracers", "Tracers", Category.RENDER,
                "Trace une ligne depuis la caméra vers chaque joueur visible.");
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
        for (Entity entity : mc.level.entitiesForRendering()) {
            if (!(entity instanceof Player) || entity == mc.player || !players.getBool()) {
                continue;
            }
            if (cam.distanceToSqr(entity.position()) > Math.pow(range.getDouble(), 2)) {
                continue;
            }
            Vec3 feet = entity.getBoundingBox().getCenter().subtract(cam);
            Render3D.drawLine(event.matrices(), event.consumers(), Vec3.ZERO, feet,
                    color.getColor(), false);
        }
    }
}
