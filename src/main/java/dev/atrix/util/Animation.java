/*
 * This file is part of Atrix (GPL-3.0).
 */
package dev.atrix.util;

/**
 * Animation d'interpolation simple, utilisée partout dans l'interface
 * (ouverture du GUI, hover, toggles, accordéons).
 *
 * <p>Le principe : chaque animation possède une valeur « cible » et une
 * valeur courante qui s'en rapproche progressivement. Le facteur de lissage
 * est calculé à partir du temps réel écoulé, ce qui rend l'animation
 * indépendante du framerate.
 */
public final class Animation {
    private float value;
    private float target;
    private float speed;

    /** @param speed vitesse de rapprochement (0..1 par seconde, 0.15 ≈ fluide) */
    public Animation(float initial, float speed) {
        this.value = initial;
        this.target = initial;
        this.speed = speed;
    }

    public Animation(float initial) {
        this(initial, 0.18f);
    }

    public float get() {
        return value;
    }

    public float target() {
        return target;
    }

    public boolean isFinished() {
        return Math.abs(target - value) < 0.001f;
    }

    public void set(float target) {
        this.target = target;
    }

    public void snap(float v) {
        this.value = v;
        this.target = v;
    }

    /**
     * Avance l'animation.
     *
     * @param deltaSeconds temps écoulé depuis la dernière frame, en secondes
     */
    public float update(float deltaSeconds) {
        // Facteur indépendant du framerate : 1 - (1 - speed)^(dt * 60)
        float frame = Math.clamp(deltaSeconds * 60.0f, 0.0f, 3.0f);
        float factor = 1.0f - (float) Math.pow(1.0f - Math.clamp(speed, 0.01f, 0.99f), frame);
        value += (target - value) * factor;
        if (Math.abs(target - value) < 0.0005f) {
            value = target;
        }
        return value;
    }

    /** Version avec un pas de temps fixe de 1/60 s (pratique dans les écrans). */
    public float update() {
        return update(1.0f / 60.0f);
    }
}
