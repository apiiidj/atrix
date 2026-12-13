/*
 * This file is part of Atrix (GPL-3.0).
 *
 * Baritone est utilisé comme BIBLIOTHÈQUE (API publique, LGPL-3.0) :
 * aucun code de Baritone n'est copié ni embarqué dans le jar d'Atrix.
 * L'utilisateur installe Baritone séparément ; Atrix fonctionne sans lui.
 */
package dev.atrix.integration;

import dev.atrix.util.Log;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.function.Supplier;

/**
 * Pont unique et isolé vers l'API de Baritone.
 *
 * <p><b>Pourquoi cette classe existe :</b> si Atrix référençait
 * directement {@code baritone.api.*}, le simple chargement de la classe
 * ferait un {@code NoClassDefFoundError} quand Baritone n'est pas installé.
 * Ici, tout passe par réflexion et {@link MethodHandle}, et la présence de
 * Baritone est testée une seule fois.
 *
 * <p>Conséquence : le mod démarre et <b>tous les autres modules
 * fonctionnent</b> sans Baritone ; seuls les modules d'automatisation
 * affichent un message explicite.
 */
public final class BaritoneBridge {
    private static Boolean available;
    private static Object provider;

    private BaritoneBridge() {
    }

    /** Vrai si l'API Baritone est présente au runtime. */
    public static boolean isAvailable() {
        if (available != null) {
            return available;
        }
        try {
            Class<?> api = Class.forName("baritone.api.BaritoneAPI");
            provider = api.getMethod("getProvider").invoke(null);
            available = provider != null;
        } catch (Throwable t) {
            available = false;
            Log.info("Baritone absent : les modules d'automatisation resteront inactifs.");
        }
        return available;
    }

    /** Le {@code IBaritone} principal, ou null. */
    private static Object primary() {
        if (!isAvailable()) {
            return null;
        }
        try {
            Object baritone = provider.getClass().getMethod("getPrimaryBaritone").invoke(provider);
            if (baritone == null) {
                // Fallback : BaritoneProvider#getPrimaryBaritone peut renvoyer
                // null hors-jeu ; on essaye le premier baritone enregistré.
                var list = (java.util.List<?>) provider.getClass().getMethod("getAllBaritones")
                        .invoke(provider);
                if (list != null && !list.isEmpty()) {
                    return list.get(0);
                }
            }
            return baritone;
        } catch (Throwable t) {
            return null;
        }
    }

    private static Object call(Object target, String method, Class<?>[] paramTypes, Object... args) {
        if (target == null) {
            return null;
        }
        try {
            return MethodHandles.publicLookup()
                    .findVirtual(target.getClass(), method, MethodType.methodType(Object.class, paramTypes))
                    .invokeWithArguments(prepend(target, args));
        } catch (Throwable t) {
            return null;
        }
    }

    private static Object[] prepend(Object first, Object[] rest) {
        Object[] all = new Object[rest.length + 1];
        all[0] = first;
        System.arraycopy(rest, 0, all, 1, rest.length);
        return all;
    }

    // ------------------------------------------------------------------
    //  Opérations exposées aux modules
    // ------------------------------------------------------------------

    /** Va à des coordonnées (bloc). */
    public static boolean gotoBlock(int x, int y, int z) {
        Object baritone = primary();
        if (baritone == null) {
            return unavailable();
        }
        try {
            Object process = baritone.getClass().getMethod("getCustomGoalProcess").invoke(baritone);
            Class<?> goalClass = Class.forName("baritone.api.pathing.goals.GoalBlock");
            Class<?> goal = Class.forName("baritone.api.pathing.goals.Goal");
            Object goalInstance = goalClass.getConstructor(int.class, int.class, int.class)
                    .newInstance(x, y, z);
            process.getClass().getMethod("setGoalAndPath", goal).invoke(process, goalInstance);
            return true;
        } catch (Throwable t) {
            Log.error("Échec de Baritone.gotoBlock", t);
            return false;
        }
    }

    /** Mine des blocs par identifiant (ex. « diamond_ore »). */
    public static boolean mine(String... blockNames) {
        Object baritone = primary();
        if (baritone == null) {
            return unavailable();
        }
        try {
            Object process = baritone.getClass().getMethod("getMineProcess").invoke(baritone);
            process.getClass().getMethod("mineByName", int.class, String[].class)
                    .invoke(process, 0, blockNames);
            return true;
        } catch (Throwable t) {
            Log.error("Échec de Baritone.mine", t);
            return false;
        }
    }

    /** Suit une entité correspondant au prédicat (nom de joueur). */
    public static boolean follow(String playerName) {
        Object baritone = primary();
        if (baritone == null) {
            return unavailable();
        }
        try {
            Object process = baritone.getClass().getMethod("getFollowProcess").invoke(baritone);
            // IFollowProcess#follow(Predicate<Entity>) : on construit le
            // prédicat en réflexion pour ne pas lier le type au chargement.
            Object predicate = java.lang.reflect.Proxy.newProxyInstance(
                    BaritoneBridge.class.getClassLoader(),
                    new Class<?>[]{java.util.function.Predicate.class},
                    (proxy, method, args) -> {
                        if (!"test".equals(method.getName())) {
                            return false;
                        }
                        Object entity = args[0];
                        try {
                            Object name = entity.getClass().getMethod("getName").invoke(entity);
                            return String.valueOf(name).contains(playerName);
                        } catch (Throwable t) {
                            return false;
                        }
                    });
            process.getClass().getMethod("follow", java.util.function.Predicate.class)
                    .invoke(process, predicate);
            return true;
        } catch (Throwable t) {
            Log.error("Échec de Baritone.follow", t);
            return false;
        }
    }

    /** Lance une construction depuis un schéma (schematica). */
    public static boolean build(String schematicName) {
        Object baritone = primary();
        if (baritone == null) {
            return unavailable();
        }
        try {
            Object process = baritone.getClass().getMethod("getBuilderProcess").invoke(baritone);
            // L'API exposed est build(name, origin, rotation, mirror) côté
            // versions récentes ; on tente le nom seul en premier.
            for (var m : process.getClass().getMethods()) {
                if (m.getName().equals("build") && m.getParameterCount() == 1
                        && m.getParameterTypes()[0] == String.class) {
                    m.invoke(process, schematicName);
                    return true;
                }
            }
            Log.warn("Signature build(String) introuvable dans cette version de Baritone.");
            return false;
        } catch (Throwable t) {
            Log.error("Échec de Baritone.build", t);
            return false;
        }
    }

    /** Annule tout pathfinding en cours. */
    public static void cancel() {
        Object baritone = primary();
        if (baritone != null) {
            call(baritone, "getPathingBehavior", new Class<?>[]{});
            try {
                Object pathing = baritone.getClass().getMethod("getPathingBehavior").invoke(baritone);
                pathing.getClass().getMethod("cancelEverything").invoke(pathing);
            } catch (Throwable ignored) {
                // Rien à annuler.
            }
        }
    }

    public static boolean isPathing() {
        Object baritone = primary();
        if (baritone == null) {
            return false;
        }
        try {
            Object pathing = baritone.getClass().getMethod("getPathingBehavior").invoke(baritone);
            return (boolean) pathing.getClass().getMethod("isPathing").invoke(pathing);
        } catch (Throwable t) {
            return false;
        }
    }

    /** Envoie une commande texte à Baritone (ex. « stop »). */
    public static void command(String line) {
        Object baritone = primary();
        if (baritone == null) {
            return;
        }
        try {
            Object manager = baritone.getClass().getMethod("getCommandManager").invoke(baritone);
            manager.getClass().getMethod("execute", String.class).invoke(manager, line);
        } catch (Throwable t) {
            Log.warn("Commande Baritone impossible : " + line);
        }
    }

    private static boolean unavailable() {
        Log.warn("Baritone n'est pas installé : action d'automatisation ignorée.");
        return false;
    }

    /** Fournisseur paresseux pour les écrans (évite tout chargement anticipé). */
    public static Supplier<String> statusSupplier() {
        return () -> !isAvailable() ? "Baritone non installé"
                : (isPathing() ? "En déplacement" : "Prêt");
    }
}
