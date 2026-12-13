/*
 * This file is part of Atrix (GPL-3.0).
 */
package dev.atrix.core;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.atrix.AtrixClient;
import dev.atrix.core.keybind.Keybind;
import dev.atrix.core.setting.ColorSetting;
import dev.atrix.core.setting.NumberSetting;
import dev.atrix.gui.HudManager;
import dev.atrix.util.Log;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/**
 * Persistance de la configuration (JSON, local, sans réseau).
 *
 * <p>Arborescence :
 * <pre>
 * config/atrix/
 *   ├── config.json          # état global (modules, thème, HUD, keybinds)
 *   ├── profiles/&lt;nom&gt;.json  # profils nommés (« survie », « minage »…)
 *   └── state.json           # divers (tutoriel vu, dernier profil…)
 * </pre>
 *
 * <p>Les écritures sont <b>atomiques</b> (fichier temporaire + déplacement)
 * et <b>retardées</b> de {@link #SAVE_DELAY_MS} pour ne pas marteler le
 * disque quand on glisse un slider.
 */
public final class ConfigManager {
    private static final ConfigManager INSTANCE = new ConfigManager();
    private static final long SAVE_DELAY_MS = 750L;

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private Path configDir;
    private Path profilesDir;
    private boolean dirty;
    private long lastChange;
    private String activeProfile = "default";

    private ConfigManager() {
    }

    public static ConfigManager getInstance() {
        return INSTANCE;
    }

    // ------------------------------------------------------------------
    //  Chemins
    // ------------------------------------------------------------------

    public Path dir() {
        if (configDir == null) {
            configDir = FabricLoader.getInstance().getConfigDir().resolve("atrix");
            profilesDir = configDir.resolve("profiles");
        }
        return configDir;
    }

    public Path profilesDir() {
        dir();
        return profilesDir;
    }

    public Path mainFile() {
        return dir().resolve("config.json");
    }

    public Path stateFile() {
        return dir().resolve("state.json");
    }

    public Path profileFile(String name) {
        return profilesDir().resolve(sanitize(name) + ".json");
    }

    public String activeProfile() {
        return activeProfile;
    }

    private static String sanitize(String name) {
        String clean = name.toLowerCase(java.util.Locale.ROOT)
                .replaceAll("[^a-z0-9_-]", "_");
        return clean.isBlank() ? "default" : clean;
    }

    // ------------------------------------------------------------------
    //  Sauvegarde différée
    // ------------------------------------------------------------------

    /** Signale un changement : la sauvegarde partira dans ~0,75 s. */
    public void markDirty() {
        this.dirty = true;
        this.lastChange = System.currentTimeMillis();
    }

    /** À appeler à chaque tick client : écrit la config si nécessaire. */
    public void tick() {
        if (dirty && System.currentTimeMillis() - lastChange > SAVE_DELAY_MS) {
            dirty = false;
            save();
        }
    }

    /** Force l'écriture immédiate (arrêt du jeu, commande .config save). */
    public void saveNow() {
        dirty = false;
        save();
    }

    // ------------------------------------------------------------------
    //  Chargement / sauvegarde
    // ------------------------------------------------------------------

    public void load() {
        try {
            Files.createDirectories(profilesDir());
            if (!Files.exists(mainFile())) {
                AtrixClient.get().markFirstLaunch();
                return;
            }
            String raw = Files.readString(mainFile(), StandardCharsets.UTF_8);
            JsonObject root = JsonParser.parseString(raw).getAsJsonObject();
            apply(root);
            if (root.has("activeProfile")) {
                activeProfile = root.get("activeProfile").getAsString();
            }
            Log.info("Configuration chargée (" + raw.length() + " octets).");
        } catch (Throwable t) {
            Log.error("Configuration illisible : démarrage avec les valeurs par défaut.", t);
            AtrixClient.get().markFirstLaunch();
        }
    }

    /** Applique un objet JSON complet à tout le client. */
    public void apply(JsonObject root) {
        if (root.has("modules") && root.get("modules").isJsonObject()) {
            JsonObject modules = root.getAsJsonObject("modules");
            for (Module module : AtrixClient.get().modules().all()) {
                if (modules.has(module.getId()) && modules.get(module.getId()).isJsonObject()) {
                    module.loadState(modules.getAsJsonObject(module.getId()));
                }
            }
        }
        if (root.has("theme")) {
            AtrixClient.get().theme().loadFrom(root.getAsJsonObject("theme"));
        }
        if (root.has("hud")) {
            HudManager.get().loadFrom(root.getAsJsonObject("hud"));
        }
        if (root.has("menuKey")) {
            JsonObject obj = root.getAsJsonObject("menuKey");
            Keybind bind = Keybind.fromJson(obj);
            if (bind != null) {
                AtrixClient.get().setMenuKey(bind);
            }
        }
        if (root.has("onboardingDone")) {
            AtrixClient.get().setOnboardingDone(root.get("onboardingDone").getAsBoolean());
        }
    }

    private void save() {
        try {
            Files.createDirectories(profilesDir());
            JsonObject root = snapshot();
            writeAtomic(mainFile(), GSON.toJson(root));
        } catch (Throwable t) {
            Log.error("Impossible d'écrire la configuration.", t);
        }
    }

    /** Construit l'objet JSON complet (utilisé aussi pour les profils). */
    public JsonObject snapshot() {
        JsonObject root = new JsonObject();
        root.addProperty("version", 1);
        root.addProperty("activeProfile", activeProfile);
        root.addProperty("onboardingDone", AtrixClient.get().isOnboardingDone());

        JsonObject modules = new JsonObject();
        for (Module module : AtrixClient.get().modules().all()) {
            modules.add(module.getId(), module.saveState());
        }
        root.add("modules", modules);
        root.add("theme", AtrixClient.get().theme().saveTo());
        root.add("hud", HudManager.get().saveTo());
        if (AtrixClient.get().menuKey() != null) {
            root.add("menuKey", AtrixClient.get().menuKey().toJson());
        }
        return root;
    }

    private static void writeAtomic(Path target, String content) throws IOException {
        Path tmp = target.resolveSibling(target.getFileName() + ".tmp");
        Files.writeString(tmp, content, StandardCharsets.UTF_8);
        try {
            Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException atomicUnsupported) {
            Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    // ------------------------------------------------------------------
    //  Profils
    // ------------------------------------------------------------------

    public List<String> listProfiles() {
        List<String> names = new ArrayList<>();
        try (Stream<Path> stream = Files.list(profilesDir())) {
            stream.filter(p -> p.getFileName().toString().endsWith(".json"))
                    .forEach(p -> {
                        String file = p.getFileName().toString();
                        names.add(file.substring(0, file.length() - 5));
                    });
        } catch (IOException e) {
            // Dossier absent : liste vide, ce n'est pas une erreur.
        }
        names.sort(String::compareTo);
        return names;
    }

    /** Sauvegarde l'état courant comme profil nommé. */
    public boolean saveProfile(String name) {
        try {
            Files.createDirectories(profilesDir());
            writeAtomic(profileFile(name), GSON.toJson(snapshot()));
            Log.info("Profil sauvegardé : " + sanitize(name));
            return true;
        } catch (Throwable t) {
            Log.error("Sauvegarde du profil impossible : " + name, t);
            return false;
        }
    }

    /** Charge un profil nommé. */
    public boolean loadProfile(String name) {
        try {
            Path file = profileFile(name);
            if (!Files.exists(file)) {
                return false;
            }
            JsonObject root = JsonParser.parseString(
                    Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
            apply(root);
            activeProfile = sanitize(name);
            markDirty();
            return true;
        } catch (Throwable t) {
            Log.error("Chargement du profil impossible : " + name, t);
            return false;
        }
    }

    public boolean deleteProfile(String name) {
        try {
            return Files.deleteIfExists(profileFile(name));
        } catch (IOException e) {
            return false;
        }
    }

    /** Réinitialise réglages, keybinds, HUD et thème aux valeurs d'usine. */
    public void resetAll() {
        for (Module module : AtrixClient.get().modules().all()) {
            module.setEnabled(false);
            module.setKeybind(null);
            module.setFavorite(false);
            module.resetSettings();
        }
        AtrixClient.get().theme().reset();
        HudManager.get().resetPositions();
        AtrixClient.get().setMenuKey(Keybind.defaultMenuKey());
        saveNow();
    }

    /** Utilitaire : thème par défaut pour la couleur d'accent. */
    public static int defaultAccent() {
        return 0xFF7C5CFF;
    }

    // Accesseurs typés utilisés par les écrans de réglages du client.
    public ColorSetting accentSetting() {
        return AtrixClient.get().theme().accentSetting();
    }

    public NumberSetting scaleSetting() {
        return AtrixClient.get().theme().scaleSetting();
    }
}
