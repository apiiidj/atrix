/*
 * This file is part of Atrix (GPL-3.0).
 */
package dev.atrix.core.event;

import dev.atrix.core.Module;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Bus d'événements synchrone et minimaliste.
 *
 * <p>Chaque abonnement mémorise son propriétaire : quand le propriétaire est
 * un {@link Module} désactivé, le handler n'est simplement pas appelé. Cela
 * évite aux modules d'avoir à gérer leur propre désabonnement et garantit
 * qu'un module coupé ne consomme rien.
 *
 * <p>La distribution itère une copie du tableau d'abonnés : un handler peut
 * donc (se) désabonner sans provoquer de {@code ConcurrentModificationException}.
 */
public final class EventBus {
    private record Subscription(Object owner, Consumer<Object> handler) {
    }

    private final Map<Class<?>, List<Subscription>> subscriptions = new HashMap<>();

    /** Abonne un handler à un type d'événement. */
    @SuppressWarnings("unchecked")
    public <T> void subscribe(Class<T> type, Object owner, Consumer<T> handler) {
        subscriptions.computeIfAbsent(type, k -> new ArrayList<>())
                .add(new Subscription(owner, (Consumer<Object>) handler));
    }

    /** Retire tous les abonnements d'un propriétaire. */
    public void unsubscribeAll(Object owner) {
        for (List<Subscription> list : subscriptions.values()) {
            list.removeIf(s -> s.owner == owner);
        }
    }

    /** Publie un événement auprès de tous les abonnés actifs. */
    @SuppressWarnings("unchecked")
    public <T> T post(T event) {
        List<Subscription> list = subscriptions.get(event.getClass());
        if (list == null || list.isEmpty()) {
            return event;
        }

        // Copie défensive : on autorise les modifications pendant le dispatch.
        Subscription[] snapshot = list.toArray(new Subscription[0]);
        for (Subscription sub : snapshot) {
            if (sub.owner instanceof Module module && !module.isEnabled()) {
                continue;
            }
            try {
                ((Consumer<T>) sub.handler).accept(event);
            } catch (Throwable t) {
                // Un module défectueux ne doit jamais faire tomber le jeu.
                dev.atrix.util.Log.error("Erreur dans un écouteur de "
                        + event.getClass().getSimpleName(), t);
            }
        }
        return event;
    }

    public int subscriptionCount() {
        return subscriptions.values().stream().mapToInt(List::size).sum();
    }
}
