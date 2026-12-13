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

    private static RenderType lineType(boolean throughWalls) {
        // La couche « lines » vanilla : sans texture, profondeur désactivable
        // via un RenderType custom est prévue en v2. En attendant, on utilise
        // les lignes standard, qui restent correctes et compatibles Sodium.
        return net.minecraft.client.renderer.rendertype.RenderType.lines();
    }

    /** Boîte filaire. */
    public static void drawBox(PoseStack matrices, MultiBufferSource consumers,
                               AABB box, int color, boolean throughWalls) {
        VertexConsumer buffer = consumers.getBuffer(lineType(throughWalls));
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
        VertexConsumer buffer = consumers.getBuffer(lineType(throughWalls));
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

        buffer.addVertex(pose, (float) x1, (float) y1, (float) z1)
                .setColor(color)
                .setNormal(pose, normal);
        buffer.addVertex(pose, (float) x2, (float) y2, (float) z2)
                .setColor(color)
                .setNormal(pose, normal);
    }
}
