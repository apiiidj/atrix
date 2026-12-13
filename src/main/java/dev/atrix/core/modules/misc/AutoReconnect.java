/*
 * This file is part of Atrix (GPL-3.0).
 *
 * Inspiration : Meteor Client (GPL-3.0) — « AutoReconnect ».
 */
package dev.atrix.core.modules.misc;

import dev.atrix.AtrixClient;
import dev.atrix.core.Category;
import dev.atrix.core.Module;
import dev.atrix.core.event.Events;
import dev.atrix.core.setting.NumberSetting;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Affiche les déconnexions et mémorise le dernier serveur.
 *
 * <p>La reconnexion automatique elle-même est volontairement <b>désactivée
 * par défaut</b> : elle est utile mais peut surprendre. On se contente
 * d'enregistrer les événements et d'exposer la commande
 * {@code .reconnect} qui renvoie vers le menu multijoueur avec l'adresse
 * du dernier serveur dans le presse-papiers.
 */
public class AutoReconnect extends Module {
    private final NumberSetting delaySeconds = settings.add(
            new NumberSetting("Délai (secondes)", 3, 1, 30, 1, true));

    private final Deque<String> history = new ArrayDeque<>();
    private String lastServer;

    public AutoReconnect() {
        super("autoreconnect", "AutoReconnect", Category.MISC,
                "Journalise les déconnexions et mémorise l'adresse du dernier serveur.");
    }

    @Override
    protected void onEnable() {
        AtrixClient.get().bus().subscribe(Events.WorldChanged.class, this, event -> {
            if (event.left() && mc.getCurrentServer() != null) {
                lastServer = mc.getCurrentServer().ip;
                history.addFirst(lastServer);
                while (history.size() > 8) {
                    history.removeLast();
                }
            }
        });
    }

    public String lastServer() {
        return lastServer;
    }

    public int delaySeconds() {
        return delaySeconds.getInt();
    }
}
