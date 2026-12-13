# Crédits et licences

Atrix est un projet **GPL-3.0**. Il s'inspire ouvertement de plusieurs clients
open source. Ce fichier détaille **ce qui est réutilisé**, sous quelle licence,
et comment l'attribution est maintenue.

## Résumé des licences

| Projet | Licence | Utilisation dans Atrix |
|---|---|---|
| [Meteor Client](https://github.com/MeteorDevelopment/meteor-client) | **GPL-3.0** | Inspiration architecture (modules/settings/events), idées de modules. Aucun fichier copié. |
| [Wurst7](https://github.com/Wurst-Imperium/Wurst7) | **GPL-3.0** | Inspiration (hacks, Keybind capture, approche RenderType). Méthodes reprises, code réécrit. |
| [Baritone](https://github.com/cabaletta/baritone) | **LGPL-3.0** | **Dépendance externe uniquement** (API publique, jamais recopiée ni embarquée). |
| [Fabric API](https://github.com/FabricMC/fabric-api) | Apache-2.0 | Dépendance de compilation/exécution normale. |
| [Fabric Loom](https://github.com/FabricMC/fabric-loom) | Apache-2.0 | Outil de build. |
| [LiquidBounce](https://github.com/LiquidBounce/LiquidBounce) | GPL-3.0 | Idées d'UX (bind, profils). Aucun code réutilisé. |
| Aristois / autres clients | propriétaires | **Aucun code ni asset utilisé.** |

## Détail par projet

### Meteor Client (GPL-3.0)
- **Ce qui est repris :** concepts d'architecture — un `Module` avec
  catégorie/réglages/état, un registre central, un bus d'événements, un HUD
  composé d'éléments.
- **Ce qui n'est pas repris :** aucun fichier source, aucune classe copiée.
  Les modules Atrix sont écrits pour cette base (API Mojang, Java 21).
- **Attribution :** en-tête « Inspiration : Meteor Client (GPL-3.0) » dans les
  fichiers concernés.
- Licence compatible (GPL-3.0 → GPL-3.0).

### Wurst7 (GPL-3.0)
- **Ce qui est repris :** la méthode de création d'une couche de rendu dédiée
  à partir d'un pipeline vanilla (`RenderSetup` + `RenderType.create`), la
  logique de capture de touche (Bind / Échap / Suppr), et la liste des points
  d'entrée d'access widener.
- **Ce qui n'est pas repris :** aucun fichier copié ; les implémentations sont
  réécrites en style Atrix (noms, structure, commentaires français).
- **Attribution :** en-tête « Inspiration : Wurst7 (GPL-3.0) » dans les
  fichiers concernés (ex. `AtrixRenderTypes`, `Keybind`, modules).
- Licence compatible (GPL-3.0 → GPL-3.0).

### Baritone (LGPL-3.0)
- **Mode d'intégration :** dépendance **externe**. Atrix ne contient aucune
  ligne de Baritone, ne l'embarque pas (pas de jar-in-jar) et ne le modifie
  pas. L'utilisateur installe Baritone lui-même.
- **Pourquoi :** la LGPL-3.0 autorise l'usage en bibliothèque sans contaminer
  tout le programme, à condition de ne pas lier statiquement le code.
- **Implémentation :** `dev/atrix/integration/BaritoneBridge.java` est le seul
  point de contact, via réflexion/MethodHandle sur `baritone.api.*`. Baritone
  est déclaré en `recommends` (jamais `depends`) dans `fabric.mod.json`.
- **Attribution :** crédit explicite dans ce fichier et dans les modules
  d'automatisation, avec un lien vers le dépôt officiel.

## Assets

- Icône `src/main/resources/assets/atrix/icon.png` : générée pour ce projet,
  aucune ressource tierce.
- Aucune police, texture ou son externe : tout le rendu utilise les primitives
  vanilla.

## Règles d'attribution appliquées au projet

1. Le projet entier est GPL-3.0 (`LICENSE`).
2. Chaque fichier porte l'en-tête GPL d'Atrix.
3. Un fichier s'inspirant d'un projet tiers ajoute une ligne
   `Inspiration : <projet> (<licence>)` **en plus** de l'en-tête.
4. Aucune dépendance LGPL n'est embarquée dans le jar.
5. Aucun code provenant d'un projet non compatible GPL n'est utilisé.

Si vous constatez une attribution manquante, ouvrez une issue : elle sera
corrigée.
