/*
 * This file is part of Atrix (GPL-3.0).
 */
package dev.atrix.gui;

import com.google.gson.JsonObject;
import dev.atrix.core.setting.ColorSetting;
import dev.atrix.core.setting.NumberSetting;

/**
 * Thème visuel du client (sombre par défaut).
 *
 * <p>Toutes les couleurs sont ARGB et vivent dans des {@link ColorSetting},
 * ce qui les rend éditables depuis l'écran de réglages et persistées dans la
 * config comme n'importe quel autre réglage.
 */
public final class Theme {
    public static final String NAME = "Sombre";

    private final ColorSetting accent = new ColorSetting("Couleur d'accent", 0xFF7C5CFF);
    private final ColorSetting background = new ColorSetting("Fond des fenêtres", 0xF21A1B22);
    private final ColorSetting backgroundAlt = new ColorSetting("Fond des cartes", 0xF2242530);
    private final ColorSetting text = new ColorSetting("Texte", 0xFFEDEEF2);
    private final ColorSetting textDim = new ColorSetting("Texte secondaire", 0xFF9AA0AE);
    private final ColorSetting danger = new ColorSetting("Erreur / alerte", 0xFFE05555);

    private final NumberSetting opacity = new NumberSetting("Transparence", 0.94, 0.30, 1.0, 0.02, false);
    private final NumberSetting scale = new NumberSetting("Échelle du menu", 1.0, 0.6, 1.6, 0.05, false);
    private final NumberSetting cornerRadius = new NumberSetting("Arrondi des coins", 7.0, 0.0, 16.0, 1.0, true);
    private final NumberSetting animationSpeed = new NumberSetting("Vitesse d'animation", 0.25, 0.05, 0.6, 0.01, false);

    public ColorSetting accentSetting() {
        return accent;
    }

    public ColorSetting backgroundSetting() {
        return background;
    }

    public ColorSetting backgroundAltSetting() {
        return backgroundAlt;
    }

    public ColorSetting textSetting() {
        return text;
    }

    public ColorSetting textDimSetting() {
        return textDim;
    }

    public ColorSetting dangerSetting() {
        return danger;
    }

    public NumberSetting opacitySetting() {
        return opacity;
    }

    public NumberSetting scaleSetting() {
        return scale;
    }

    public NumberSetting cornerRadiusSetting() {
        return cornerRadius;
    }

    public NumberSetting animationSpeedSetting() {
        return animationSpeed;
    }

    // ------------------------------------------------------------------
    //  Accès rapides appliquant l'opacité globale
    // ------------------------------------------------------------------

    public int accent() {
        return ac(accent.getColor());
    }

    public int accent(float alpha) {
        return dev.atrix.util.render.Render2D.withAlpha(ac(accent.getColor()), alpha);
    }

    public int bg() {
        return ac(background.getColor());
    }

    public int bgAlt() {
        return ac(backgroundAlt.getColor());
    }

    public int text() {
        return text.getColor();
    }

    public ColorSetting textSettingPublic() {
        return text;
    }

    public int textDim() {
        return textDim.getColor();
    }

    public int danger() {
        return danger.getColor();
    }

    public double radius() {
        return cornerRadius.getDouble();
    }

    public float scale() {
        return scale.getFloat();
    }

    /** Applique l'opacité globale du thème à une couleur ARGB. */
    private int ac(int color) {
        float themeAlpha = dev.atrix.util.render.Render2D.alpha(color);
        return dev.atrix.util.render.Render2D.withAlpha(color, themeAlpha * opacity.getFloat());
    }

    public void reset() {
        accent.setSilently(accent.getDefaultValue());
        background.setSilently(background.getDefaultValue());
        backgroundAlt.setSilently(backgroundAlt.getDefaultValue());
        text.setSilently(text.getDefaultValue());
        textDim.setSilently(textDim.getDefaultValue());
        danger.setSilently(danger.getDefaultValue());
        opacity.setSilently(opacity.getDefaultValue());
        scale.setSilently(scale.getDefaultValue());
        cornerRadius.setSilently(cornerRadius.getDefaultValue());
        animationSpeed.setSilently(animationSpeed.getDefaultValue());
    }

    public JsonObject saveTo() {
        JsonObject o = new JsonObject();
        o.addProperty("accent", accent.getColor());
        o.addProperty("background", background.getColor());
        o.addProperty("backgroundAlt", backgroundAlt.getColor());
        o.addProperty("text", text.getColor());
        o.addProperty("textDim", textDim.getColor());
        o.addProperty("danger", danger.getColor());
        o.addProperty("opacity", opacity.getDouble());
        o.addProperty("scale", scale.getDouble());
        o.addProperty("cornerRadius", cornerRadius.getDouble());
        o.addProperty("animationSpeed", animationSpeed.getDouble());
        return o;
    }

    public void loadFrom(JsonObject o) {
        if (o == null) {
            return;
        }
        if (o.has("accent")) accent.setSilently(o.get("accent").getAsInt());
        if (o.has("background")) background.setSilently(o.get("background").getAsInt());
        if (o.has("backgroundAlt")) backgroundAlt.setSilently(o.get("backgroundAlt").getAsInt());
        if (o.has("text")) text.setSilently(o.get("text").getAsInt());
        if (o.has("textDim")) textDim.setSilently(o.get("textDim").getAsInt());
        if (o.has("danger")) danger.setSilently(o.get("danger").getAsInt());
        if (o.has("opacity")) opacity.setSilently(o.get("opacity").getAsDouble());
        if (o.has("scale")) scale.setSilently(o.get("scale").getAsDouble());
        if (o.has("cornerRadius")) cornerRadius.setSilently(o.get("cornerRadius").getAsDouble());
        if (o.has("animationSpeed")) animationSpeed.setSilently(o.get("animationSpeed").getAsDouble());
    }
}
