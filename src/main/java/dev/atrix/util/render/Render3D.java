/*
 * This file is part of Atrix (GPL-3.0).
 *
 * Inspiration : Wurst7 (GPL-3.0) pour l'approche « RenderType + VertexConsumer
 * via MultiBufferSource » et Meteor (GPL-3.0) pour la découpe des boîtes.
 */
package dev.atrix.util.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Primitives 3D (lignes et boîtes) dessinées avec les buffers du jeu.
 *
 * <p>Choix techniques :
 * <ul>
 *   <li>on écrit dans un {@link MultiBufferSource} fourni par l'événement
 *       Fabric, donc jamais d'appel OpenGL direct ;</li>
 *   <li>les coordonnées sont relatives à la caméra : aucun décalage de
 *       précision à grande distance ;</li>
 *   <li>les lignes sont émises en paires de sommets (mode LINES).</li>
 * </ul>
 */
public final class Render3D {
    private Render3D() {
    }

    /** Position de la caméra (origine du repère de rendu). */
    public static Vec3 cameraPos() {
        var camera = Minecraft.getInstance().gameRenderer.getMainCamera();
        return camera == null ? Vec3.ZERO : camera.position();
    }

    /**
     * Couche de lignes utilisée.
     *
     * <p>1.21.11 a remplacé {@code RenderType.lines()} par des pipelines de
     * rendu déclaratifs. On s'appuie sur le buffer de debug du jeu
     * ({@code debugLineStrip}/{@code debugLine}) qui est justement conçu pour
     * les lignes colorées, reste compatible Sodium et ne demande aucune
     * ressource externe.
     *
     * <p>Le paramètre {@code throughWalls} est conservé dans l'API : la
     * variante « sans test de profondeur » nécessite un pipeline dédié, prévu
     * pour la v2 (voir docs/ARCHITECTURE.md).
     */
    private static RenderType lineType(boolean throughWalls) {
        // Rempli à l'initialisation par AtrixRenderTypes (une seule source de
        // vérité pour les couches de rendu).
        return dev.atrix.util.render.AtrixRenderTypes.lines(throughWalls);
    }

    /** Boîte filaire. */
    public static void drawBox(PoseStack matrices, MultiBufferSource consumers,
                               AABB box, int color, boolean throughWalls) {
        RenderType type = lineType(throughWalls);
        if (type == null || consumers == null) {
            return;
        }
        VertexConsumer buffer = consumers.getBuffer(type);
        PoseStack.Pose pose = matrices.last();

        double x1 = box.minX;
        double y1 = box.minY;
        double z1 = box.minZ;
        double x2 = box.maxX;
        double y2 = box.maxY;
        double z2 = box.maxZ;

        // 12 arêtes du cube.
        line(pose, buffer, x1, y1, z1, x2, y1, z1, color);
        line(pose, buffer, x2, y1, z1, x2, y1, z2, color);
        line(pose, buffer, x2, y1, z2, x1, y1, z2, color);
        line(pose, buffer, x1, y1, z2, x1, y1, z1, color);

        line(pose, buffer, x1, y2, z1, x2, y2, z1, color);
        line(pose, buffer, x2, y2, z1, x2, y2, z2, color);
        line(pose, buffer, x2, y2, z2, x1, y2, z2, color);
        line(pose, buffer, x1, y2, z2, x1, y2, z1, color);

        line(pose, buffer, x1, y1, z1, x1, y2, z1, color);
        line(pose, buffer, x2, y1, z1, x2, y2, z1, color);
        line(pose, buffer, x2, y1, z2, x2, y2, z2, color);
        line(pose, buffer, x1, y1, z2, x1, y2, z2, color);
    }

    /** Ligne simple. */
    public static void drawLine(PoseStack matrices, MultiBufferSource consumers,
                                Vec3 from, Vec3 to, int color, boolean throughWalls) {
        RenderType type = lineType(throughWalls);
        if (type == null || consumers == null) {
            return;
        }
        VertexConsumer buffer = consumers.getBuffer(type);
        PoseStack.Pose pose = matrices.last();
        line(pose, buffer, from.x, from.y, from.z, to.x, to.y, to.z, color);
    }

    private static void line(PoseStack.Pose pose, VertexConsumer buffer,
                             double x1, double y1, double z1,
                             double x2, double y2, double z2, int color) {
        float nx = (float) (x2 - x1);
        float ny = (float) (y2 - y1);
        float nz = (float) (z2 - z1);
        Vector3f normal = new Vector3f(nx, ny, nz).normalize();

        // Format attendu par le buffer de debug : position, couleur, normale.
        buffer.addVertex(pose, (float) x1, (float) y1, (float) z1)
                .setColor(color).setNormal(pose, normal).setLineWidth(2.0f);
        buffer.addVertex(pose, (float) x2, (float) y2, (float) z2)
                .setColor(color).setNormal(pose, normal).setLineWidth(2.0f);
    }
}
