/*
 * This file is part of Atrix (GPL-3.0).
 */
package dev.atrix.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Registre central des modules.
 *
 * <p>Enregistrement <b>explicite</b> (pas de réflexion au démarrage) : plus
 * rapide, compatible obfuscation et facile à débugger. L'index par catégorie
 * alimente les onglets du ClickGUI.
 */
public final class ModuleManager {
    private final List<Module> modules = new ArrayList<>();
    private final Map<String, Module> byId = new HashMap<>();
    private final Map<Category, List<Module>> byCategory = new EnumMap<>(Category.class);

    public ModuleManager() {
        for (Category category : Category.values()) {
            byCategory.put(category, new ArrayList<>());
        }
    }

    /** Enregistre un module. L'identifiant doit être unique. */
    public <T extends Module> T register(T module) {
        if (byId.containsKey(module.getId())) {
            throw new IllegalStateException("Identifiant de module en double : " + module.getId());
        }
        modules.add(module);
        byId.put(module.getId(), module);
        byCategory.get(module.getCategory()).add(module);
        return module;
    }

    public List<Module> all() {
        return Collections.unmodifiableList(modules);
    }

    public List<Module> byCategory(Category category) {
        return Collections.unmodifiableList(byCategory.get(category));
    }

    public Module byId(String id) {
        return byId.get(id.toLowerCase(Locale.ROOT));
    }

    /** Recherche par identifiant ou par nom affiché. */
    public Module byName(String name) {
        Module direct = byId(name.toLowerCase(Locale.ROOT));
        if (direct != null) {
            return direct;
        }
        for (Module module : modules) {
            if (module.getName().equalsIgnoreCase(name)) {
                return module;
            }
        }
        return null;
    }

    /** Modules dont le nom/identifiant/description contient {@code query}. */
    public List<Module> search(String query) {
        String q = query.toLowerCase(Locale.ROOT).trim();
        List<Module> out = new ArrayList<>();
        if (q.isEmpty()) {
            out.addAll(modules);
            return out;
        }
        for (Module module : modules) {
            if (module.getName().toLowerCase(Locale.ROOT).contains(q)
                    || module.getId().contains(q)
                    || module.getDescription().toLowerCase(Locale.ROOT).contains(q)) {
                out.add(module);
            }
        }
        return out;
    }

    public List<Module> enabled() {
        List<Module> out = new ArrayList<>();
        for (Module module : modules) {
            if (module.isEnabled()) {
                out.add(module);
            }
        }
        return out;
    }

    public List<Module> favorites() {
        List<Module> out = new ArrayList<>();
        for (Module module : modules) {
            if (module.isFavorite()) {
                out.add(module);
            }
        }
        return out;
    }

    /** Modules ayant un keybind donné (détection de conflit). */
    public List<Module> withKeybind(dev.atrix.core.keybind.Keybind keybind) {
        List<Module> out = new ArrayList<>();
        if (keybind == null) {
            return out;
        }
        for (Module module : modules) {
            if (keybind.equals(module.getKeybind())) {
                out.add(module);
            }
        }
        return out;
    }

    public int count() {
        return modules.size();
    }

    public int enabledCount() {
        return enabled().size();
    }
}
