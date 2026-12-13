/*
 * This file is part of Atrix (GPL-3.0).
 *
 * Approche inspirée de Wurst7 (GPL-3.0) : construire une RenderType dédiée à
 * partir d'un pipeline vanilla, plutôt que de modifier le pipeline du jeu.
 * Aucun code n'est copié : seule la méthode (RenderSetup + RenderType.create)
 * est reprise, et l'access widener expose la fabrique package-private.
 */
package dev.atrix.util.render;

import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.LayeringTransform;
import net.minecraft.client.renderer.rendertype.OutputTarget;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;

/** Couches de rendu d'Atrix : lignes colorées dans le monde. */
public final class AtrixRenderTypes {
    /**
     * Lignes épaisses, test de profondeur actif (ESP « normal »).
     * Le pipeline vanilla {@code LINES} fournit un shader de lignes colorées
     * fonctionnant sans ressource externe.
     */
    public static final RenderType LINES = RenderType.create("atrix:lines",
            RenderSetup.builder(RenderPipelines.LINES)
                    .setLayeringTransform(LayeringTransform.VIEW_OFFSET_Z_LAYERING)
                    .setOutputTarget(OutputTarget.ITEM_ENTITY_TARGET)
                    .createRenderSetup());

    private AtrixRenderTypes() {
    }

    /**
     * Retourne la couche à utiliser.
     *
     * <p>{@code throughWalls} est conservé dans la signature : la variante
     * « sans test de profondeur » demande un pipeline dédié, prévu en v2
     * (voir docs/ARCHITECTURE.md). En attendant, on renvoie la même couche
     * plutôt que de casser le rendu.
     */
    public static RenderType lines(boolean throughWalls) {
        return LINES;
    }

    /** Identifiant utilitaire pour les pipelines custom futurs. */
    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath("atrix", path);
    }
}
