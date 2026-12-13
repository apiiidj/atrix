# Audit des dépendances — Minecraft 1.21.11 / Fabric

> Relevé effectué le 13 décembre 2026, directement sur les dépôts officiels
> (branches, `gradle.properties`, licences) via l'API GitHub. Toutes les
> versions ci-dessous sont **fixées** dans `gradle.properties` au moment du build.

## 1. Contexte 1.21.11 (important)

D'après l'annonce officielle Fabric du 5 décembre 2025 :

- **1.21.11 est la dernière version obfusquée de Minecraft.**
- Après 1.21.11 (à partir de **26.1**), Mojang publie le jeu **non obfusqué** :
  **Yarn et Intermediary s'arrêtent définitivement à 1.21.11**.
- Conséquence directe : pour un projet neuf sur 1.21.11, il est recommandé de
  partir sur les **mappings officiels Mojang** (`officialMojangMappings()`),
  ce qui rend la migration vers 26.x quasi gratuite. C'est aussi le choix de
  Wurst7 sur sa branche 1.21.11.
- Loom minimum pour 1.21.11 : **1.14** (dernière version stable : 1.19).

**Décision du projet : mappings officiels Mojang + Loom 1.19 + Gradle 9.x.**
(Yarn 1.21.11+build.6 existe encore si on veut revenir en arrière : c'est une
simple ligne à changer, aucun code métier n'en dépend.)

## 2. État des trois projets de référence

### Meteor Client — `MeteorDevelopment/meteor-client`, branche `1.21.11`

| Élément | Valeur sur la branche `1.21.11` |
|---|---|
| Support 1.21.11 | **Oui**, branche dédiée à jour |
| Minecraft | `1.21.11` |
| Mappings | Yarn `1.21.11+build.3` |
| Fabric Loader | `0.18.2` |
| Fabric API | `0.140.0+1.21.11` |
| Loom / Gradle | `1.14-SNAPSHOT` / Gradle `9.2.0` |
| Licence | **GPL-3.0** |
| Particularité | dépend de **son propre fork de Baritone** (`MeteorDevelopment/baritone`, branche `1.21.11`) en `modCompileOnly`, artifact `meteordevelopment:baritone:1.21.10-SNAPSHOT` |
| Compat testée | Sodium `mc1.21.11-0.8.7`, Lithium `mc1.21.11-0.21.3`, Iris `1.10.2+1.21.11` |

Enseignements retenus : architecture modules/settings/events, séparation
`Addon`/`Systems`, HUD par arbre de composants, et surtout **Baritone en
compileOnly + garde de classe** (sinon `NoClassDefFoundError` si absent).

### Wurst7 — `Wurst-Imperium/Wurst7`, branche `1.21.11`

| Élément | Valeur sur la branche `1.21.11` |
|---|---|
| Support 1.21.11 | **Oui** (version `v7.58-MC1.21.11`) |
| Minecraft | `1.21.11` |
| Mappings | **`officialMojangMappings()`** |
| Fabric Loader | `0.20.1` |
| Fabric API | `0.141.7+1.21.11` |
| Loom / Gradle | `1.19-SNAPSHOT` / Gradle `9.9.3` |
| Licence | **GPL-3.0** |
| Compat testée | Sodium `mc1.21.11-0.8.15-fabric`, Lootr, Cloth Config |

C'est la configuration **la plus récente et la plus proche de la nôtre** :
c'est donc notre référence de versions. Wurst utilise en plus un
`accesswidener` (nécessaire pour certains mixins) et des game tests.

### Baritone — `cabaletta/baritone`, branche `1.21.11`

| Élément | Valeur sur la branche `1.21.11` |
|---|---|
| Support 1.21.11 | **Oui** (`mod_version=1.17.0`, `java_version=21`) |
| Loader Fabric | `0.18.5` |
| Build system | Unimined (multi-loaders : fabric, forge, neoforge, tweaker) |
| Licence | **LGPL-3.0** |
| API | module `src/api/java` → paquet `baritone.api` : `BaritoneAPI`, `IBaritone`, `IBaritoneProvider`, `Settings`, `pathing`, `process`, `selection`, `command` |

Points d'entrée utiles pour l'intégration :
`BaritoneAPI.getProvider().getPrimaryBaritone()` → `IPathingBehavior`
(`pathingBehavior`), `ICustomGoalProcess`, `IGetToBlockProcess`,
`IMineProcess`, `IBuilderProcess`, `IFollowProcess`, `ICommandManager`.
`IBaritone` expose aussi `getPlayerContext()`, `getCustomGoalProcess()`, etc.

**Stratégie d'intégration retenue :** dépendance `compileOnly` sur l'API
Baritone (aucune copie de code), chargement 100 % paresseux derrière une
classe `BaritoneBridge` isolée, et `recommends` (jamais `depends`) dans
`fabric.mod.json` : le mod démarre et tous les autres modules fonctionnent
même sans Baritone.

## 3. Chaîne d'outils retenue pour ce projet

| Composant | Version | Justification |
|---|---|---|
| Minecraft | `1.21.11` | cible demandée |
| Java | `21` (Temurin, toolchain) | exigé par 1.21.11 |
| Fabric Loader | `0.20.1` | dernière stable (19/10/2026) |
| Fabric API | `0.141.7+1.21.11` | dernière de la ligne 1.21.11 |
| Mappings | `officialMojangMappings()` | pérenne (Yarn s'arrête après 1.21.11) |
| Loom | `1.19-SNAPSHOT` | ≥ 1.14 requis ; config validée par Wurst7 sur 1.21.11 |
| Gradle | `9.8.2` (wrapper committé) | compatible Loom 1.19 |
| Mod Menu | optionnel, `compileOnly` | bouton de config, pas une dépendance dure |
| Sodium / Iris | `compileOnly` si besoin | compat rendu, jamais requis |

## 4. Licences — ce qu'on peut réutiliser

| Projet | Licence | Réutilisation de code ? |
|---|---|---|
| Meteor Client | GPL-3.0 | **Compatible** avec un projet GPL-3.0, à condition de conserver les en-têtes et de créditer |
| Wurst7 | GPL-3.0 | **Compatible** aux mêmes conditions |
| Baritone | **LGPL-3.0** | Utilisable **comme bibliothèque** (on ne recopie rien, on appelle l'API). Attention : la LGPL interdit d'inliner le code dans un binaire sans repasser le tout en LGPL — d'où l'intégration par API externe, jamais par copier-coller |
| Fabric API | Apache-2.0 | Usage normal, aucune contrainte sur notre code |

Conséquences concrètes appliquées au projet :

1. Le projet est sous **GPL-3.0** (`LICENSE`).
2. **`CREDITS.md`** crédite chaque projet source, avec licence et nature de
   l'inspiration (idées/algorithmes vs. code).
3. Chaque fichier reprenant du code (même partiellement) garde l'en-tête
   de copyright d'origine **en plus** du nôtre.
4. Baritone n'est **jamais** recopié ni embarqué (jar-in-jar interdit sans
   passer tout le projet en LGPL) : il reste une dépendance externe, appelée
   par API/réflexion.
5. Aucun code d'un projet à licence non compatible n'est utilisé.

## 5. Contrainte d'environnement de build

L'agent de développement n'a **pas** d'accès aux dépôts Maven
(`maven.fabricmc.net`, Maven Central, Modrinth…) : uniquement GitHub est
joignable. **Toute compilation se fait donc via GitHub Actions**, ce qui
correspond exactement à la contrainte « pas de compilation locale ».
C'est aussi ce qui garantit que le `build.yml` est réellement fonctionnel :
il est la seule voie de validation.
