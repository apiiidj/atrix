/*
 * This file is part of Atrix (GPL-3.0).
 *
 * Approche inspirée de Wurst7 (GPL-3.0) : construire une RenderType dédiée
 * à partir d'un pipeline vanilla, plutôt que de modifier le pipeline du jeu.
 */
package dev.atrix.util.render;

import net.minecraft.client.renderer.rendertype.RenderType;

/** Couches de rendu d'Atrix (lignes et remplissages). */
public final class AtrixRenderTypes {
    private AtrixRenderTypes() {
    }

    public static RenderType lines(boolean throughWalls) {
        return null;
    }
}
