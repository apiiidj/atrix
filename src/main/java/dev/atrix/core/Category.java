/*
 * This file is part of Atrix (GPL-3.0).
 */
package dev.atrix.core;

/** Catégories de modules, affichées comme onglets dans le ClickGUI. */
public enum Category {
    COMBAT("Combat", 0xFFE05A5A),
    MOVEMENT("Mouvement", 0xFF5AD0E0),
    RENDER("Rendu", 0xFF8A6CF0),
    WORLD("Monde", 0xFF6BE07A),
    PLAYER("Joueur", 0xFFF0B45A),
    AUTOMATION("Automatisation", 0xFF4F9BFF),
    MISC("Divers", 0xFF9AA4B2);

    private final String label;
    private final int color;

    Category(String label, int color) {
        this.label = label;
        this.color = color;
    }

    public String label() {
        return label;
    }

    /** Couleur d'accent par défaut de la catégorie. */
    public int color() {
        return color;
    }
}
