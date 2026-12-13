/*
 * This file is part of Atrix.
 *
 * Atrix is free software: you can redistribute it and/or modify it under the
 * terms of the GNU General Public License as published by the Free Software
 * Foundation, either version 3 of the License, or (at your option) any later
 * version.
 *
 * Atrix is distributed in the hope that it will be useful, but WITHOUT ANY
 * WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS
 * FOR A PARTICULAR PURPOSE. See the GNU General Public License for more
 * details.
 *
 * You should have received a copy of the GNU General Public License along with
 * Atrix. If not, see <https://www.gnu.org/licenses/>.
 */
package dev.atrix;

import dev.atrix.core.Category;
import dev.atrix.core.ConfigManager;
import dev.atrix.core.Module;
import dev.atrix.core.ModuleManager;
import dev.atrix.core.command.CommandManager;
import dev.atrix.core.event.EventBus;
import dev.atrix.core.event.Events;
import dev.atrix.core.keybind.Keybind;
import dev.atrix.core.keybind.KeybindManager;
import dev.atrix.core.modules.combat.KillAura;
import dev.atrix.core.modules.misc.AutoReconnect;
import dev.atrix.core.modules.movement.Flight;
import dev.atrix.core.modules.movement.NoFall;
import dev.atrix.core.modules.movement.Sprint;
import dev.atrix.core.modules.player.AutoEat;
import dev.atrix.core.modules.player.FastPlace;
import dev.atrix.core.modules.render.ESP;
import dev.atrix.core.modules.render.Fullbright;
import dev.atrix.core.modules.render.Tracers;
import dev.atrix.core.modules.render.Xray;
import dev.atrix.core.modules.world.AutoMine;
import dev.atrix.core.modules.world.AutoTool;
import dev.atrix.core.modules.world.Nuker;
import dev.atrix.core.modules.automation.Follow;
import dev.atrix.core.modules.automation.GoTo;
import dev.atrix.core.modules.automation.Mine;
import dev.atrix.gui.ClickGuiScreen;
import dev.atrix.gui.HudManager;
import dev.atrix.gui.OnboardingScreen;
import dev.atrix.gui.Theme;
import dev.atrix.integration.BaritoneBridge;
import dev.atrix.util.Log;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

/**
 * Point d'entrée client du mod (déclaré dans {@code fabric.mod.json}).
 *
 * <p>Ordre d'initialisation soigné : bus → modules → config → événements
 * Fabric → HUD. La configuration est chargée <b>avant</b> d'activer les
 * modules, sinon les réglages seraient écrasés par les valeurs par défaut.
 */
public final class AtrixClient implements ClientModInitializer {
    public static final String VERSION = "1.0.0";
    public static final String MOD_ID = "atrix";

    private static AtrixClient instance;

    private final EventBus bus = new EventBus();
    private final ModuleManager modules = new ModuleManager();
    private final KeybindManager keybinds = new KeybindManager();
    private final CommandManager commands = new CommandManager();
    private final Theme theme = new Theme();

    private Keybind menuKey = Keybind.defaultMenuKey();
    private ClickGuiScreen clickGui;
    private boolean onboardingDone;
    private boolean firstLaunch;
    private long lastTickMs = System.currentTimeMillis();

    public static AtrixClient get() {
        return instance;
    }

    // ------------------------------------------------------------------
    //  Initialisation
    // ------------------------------------------------------------------

    @Override
    public void onInitializeClient() {
        instance = this;
        Log.info("Démarrage d'Atrix " + VERSION + " (Minecraft 1.21.11)");

        registerModules();
        keybinds.register(bus);
        commands.register(bus);

        // Chargement de la config (peut marquer firstLaunch).
        ConfigManager.getInstance().load();

        // Événements Fabric : tick client + rendu HUD + rendu 3D.
        ClientTickEvents.END_CLIENT_TICK.register(client -> onClientTick());

        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(MOD_ID, "hud"),
                (graphics, tickCounter) -> HudManager.get().render(graphics));

        // Rendu 3D : événement officiel Fabric (compatible Sodium/Iris), donc
        // aucun mixin dans le pipeline de rendu.
        WorldRenderEvents.AFTER_ENTITIES.register(context ->
                bus.post(new Events.Render3D(context.matrices(), context.consumers())));

        // Tutoriel au premier lancement (une fois le jeu prêt).
        if (firstLaunch && !onboardingDone) {
            ClientTickEvents.END_CLIENT_TICK.register(new FirstLaunchHook());
        }

        Log.info("Atrix prêt : " + modules.count() + " modules, baritone="
                + BaritoneBridge.isAvailable());
    }

    /** Liste explicite des modules (pas de réflexion : démarrage prévisible). */
    private void registerModules() {
        // Combat
        modules.register(new KillAura());

        // Mouvement
        modules.register(new Sprint());
        modules.register(new NoFall());
        modules.register(new Flight());

        // Rendu
        modules.register(new ESP());
        modules.register(new Tracers());
        modules.register(new Xray());
        modules.register(new Fullbright());

        // Monde
        modules.register(new Nuker());
        modules.register(new AutoMine());
        modules.register(new AutoTool());

        // Joueur
        modules.register(new AutoEat());
        modules.register(new FastPlace());

        // Automatisation (Baritone)
        modules.register(new GoTo());
        modules.register(new Mine());
        modules.register(new Follow());

        // Divers
        modules.register(new AutoReconnect());
    }

    private void onClientTick() {
        long now = System.currentTimeMillis();
        float delta = (now - lastTickMs) / 1000f;
        lastTickMs = now;
        if (delta <= 0 || delta > 0.5f) {
            delta = 0.05f;
        }

        bus.post(new Events.Tick(true));

        // Animations des modules (une fois par tick, suffisant et peu coûteux).
        for (Module module : modules.all()) {
            module.getAnimation().update(delta);
        }

        ConfigManager.getInstance().tick();
        bus.post(new Events.Tick(false));
    }

    // ------------------------------------------------------------------
    //  ClickGUI
    // ------------------------------------------------------------------

    /** Ouvre ou ferme le ClickGUI (appelé par la touche du menu). */
    public void toggleClickGui() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof ClickGuiScreen) {
            closeClickGui();
            return;
        }
        if (mc.screen != null) {
            // Un autre écran est ouvert : on ne vole pas le focus.
            return;
        }
        openClickGui();
    }

    public void openClickGui() {
        Minecraft mc = Minecraft.getInstance();
        if (clickGui == null) {
            clickGui = new ClickGuiScreen();
        }
        mc.setScreen(clickGui);
    }

    public void closeClickGui() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof ClickGuiScreen) {
            mc.setScreen(null);
        }
    }

    public ClickGuiScreen clickGui() {
        return clickGui;
    }

    // ------------------------------------------------------------------
    //  Accès
    // ------------------------------------------------------------------

    public EventBus bus() {
        return bus;
    }

    public ModuleManager modules() {
        return modules;
    }

    public KeybindManager keybinds() {
        return keybinds;
    }

    public CommandManager commands() {
        return commands;
    }

    public Theme theme() {
        return theme;
    }

    public Keybind menuKey() {
        return menuKey;
    }

    public void setMenuKey(Keybind key) {
        this.menuKey = key;
        ConfigManager.getInstance().markDirty();
    }

    public boolean isOnboardingDone() {
        return onboardingDone;
    }

    public void setOnboardingDone(boolean done) {
        this.onboardingDone = done;
        ConfigManager.getInstance().markDirty();
    }

    public void markFirstLaunch() {
        this.firstLaunch = true;
    }

    public Category[] categories() {
        return Category.values();
    }

    /** Affiche le tutoriel de bienvenue. */
    public void startOnboarding() {
        Minecraft.getInstance().setScreen(new OnboardingScreen(null));
    }

    /** Ouvre le ClickGUI sur un module précis (utilisé par les commandes). */
    public void openClickGuiFor(Module module) {
        openClickGui();
        if (clickGui != null) {
            clickGui.focusModule(module);
        }
    }

    /** Profils rapides affichés dans les paramètres. */
    public static final String[] QUICK_PROFILES = {"survie", "minage", "build"};

    /** Applique un profil rapide (active un jeu de modules cohérent). */
    public void applyQuickProfile(String name) {
        for (Module module : modules.all()) {
            module.setEnabled(false);
        }
        String[] ids = switch (name.toLowerCase(java.util.Locale.ROOT)) {
            case "survie" -> new String[]{"sprint", "autoeat", "esp", "autotool", "autoreconnect"};
            case "minage" -> new String[]{"sprint", "nuker", "autotool", "fullbright", "esp"};
            case "build" -> new String[]{"sprint", "fastplace", "autotool", "fullbright"};
            default -> new String[0];
        };
        for (String id : ids) {
            Module module = modules.byId(id);
            if (module != null) {
                module.setEnabled(true);
            }
        }
        dev.atrix.util.Chat.info("Profil appliqué : " + name);
    }

    /** Hook d'un seul tick pour ouvrir le tutoriel au bon moment. */
    private final class FirstLaunchHook implements ClientTickEvents.EndTick {
        private int ticks;

        @Override
        public void onEndTick(Minecraft client) {
            if (++ticks < 20 || client.screen != null) {
                return;
            }
            if (!onboardingDone) {
                startOnboarding();
                firstLaunch = false;
            }
        }
    }
}
