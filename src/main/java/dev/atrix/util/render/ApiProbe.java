/*
 * This file is part of Atrix (GPL-3.0).
 *
 * SONDE TEMPORAIRE : sert uniquement à faire afficher par le compilateur les
 * signatures réellement disponibles pour les lignes en 1.21.11. Sera supprimée
 * dès que le rendu 3D définitif est codé.
 */
package dev.atrix.util.render;

import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;

final class ApiProbe {
    private ApiProbe() {
    }

    static Object probeDebugLine() {
        return RenderType.debugLine();
    }

    static Object probeDebugLineStrip() {
        return RenderType.debugLineStrip(1.0);
    }

    static Object probeRenderTypesLines() {
        return net.minecraft.client.renderer.rendertype.RenderTypes.debugLine();
    }

    static Object probePipelinesLines() {
        return RenderPipelines.LINES;
    }

    static Object probePipelinesDebugLines() {
        return RenderPipelines.DEBUG_LINES;
    }

    static Object probePipelinesRendertypeLines() {
        return RenderPipelines.RENDERTYPE_LINES;
    }

    static Object probeCreate() {
        RenderSetup setup = RenderSetup.builder(RenderPipelines.DEBUG_LINES).createRenderSetup();
        return RenderType.create("atrix:probe", setup);
    }

    static Identifier probeIdentifier() {
        return Identifier.fromNamespaceAndPath("atrix", "probe");
    }
}
