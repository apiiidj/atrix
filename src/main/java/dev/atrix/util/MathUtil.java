/*
 * This file is part of Atrix (GPL-3.0).
 */
package dev.atrix.util;

import net.minecraft.util.Mth;

/** Petites aides mathématiques partagées. */
public final class MathUtil {
    private MathUtil() {
    }

    public static double lerp(double a, double b, double t) {
        return a + (b - a) * t;
    }

    public static float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }

    /** Ramène un angle en degrés dans [-180, 180]. */
    public static float wrapDegrees(float angle) {
        return Mth.wrapDegrees(angle);
    }

    /** Différence angulaire la plus courte entre deux caps (degrés). */
    public static float angleDifference(float from, float to) {
        return Mth.wrapDegrees(to - from);
    }

    /** Interpolation angulaire en tenant compte du tour le plus court. */
    public static float lerpAngle(float from, float to, float t) {
        return from + angleDifference(from, to) * t;
    }

    public static double clamp(double v, double min, double max) {
        return Math.clamp(v, min, max);
    }

    public static float clamp(float v, float min, float max) {
        return Math.clamp(v, min, max);
    }

    public static int clamp(int v, int min, int max) {
        return Math.clamp(v, min, max);
    }

    /** Arrondit une valeur au pas donné (sliders). */
    public static double roundToStep(double value, double step) {
        if (step <= 0) {
            return value;
        }
        return Math.round(value / step) * step;
    }
}
