# Architecture — Atrix Client

Atrix est **un seul mod Fabric** qui unifie les idées de Meteor, Wurst et
Baritone dans un noyau commun. Objectif : un client utilitaire lisible,
composé d'un noyau solide et de modules déclaratifs — pas trois bases de code
recollées.

```
                          ┌───────────────────────────┐
                          │   AtrixClient (entrypoint)│
                          │  onInitializeClient()     │
                          └────────────┬──────────────┘
                                       │
        ┌──────────────────────────────┼──────────────────────────────┐
        │                              │                              │
┌───────▼────────┐          ┌──────────▼─────────┐          ┌─────────▼────────┐
│  ModuleManager │          │   EventBus (bus)   │          │  ConfigManager   │
│  registre +    │◄────────►│  tick / render /   │          │  JSON, profils,  │
│  catégories    │          │  packet / input    │          │  keybinds        │
└───────┬────────┘          └──────────┬─────────┘          └─────────┬────────┘
        │                              │                              │
        │                     ┌────────▼─────────┐                    │
        │                     │  Mixins (hooks)  │                    │
        │                     └────────┬─────────┘                    │
┌───────▼──────────────────────────────▼──────────────────────────────▼────────┐
│                       Modules (7 catégories)                                  │
│  Combat · Mouvement · Rendu · Monde · Joueur · Automatisation · Divers        │
└───────────────────────────────────────┬──────────────────────────────────────┘
                                        │ (uniquement pour Automatisation)
                              ┌─────────▼──────────┐
                              │  BaritoneBridge    │  compileOnly + lazy
                              │  baritone.api.*    │  (classe isolée)
                              └────────────────────┘
```

## 1. Noyau

### 1.1 `Module` (classe abstraite)

Champs : `name` (nom affiché), `id` (stable, utilisé en config), `category`,
`description`, `enabled`, `keybind` (`Keybind` nullable), `settings`.
Cycle de vie : `onEnable()` / `onDisable()` / `onTick()` + écouteurs du bus.
Règles :

- `setEnabled(boolean)` est **le seul** point d'entrée ; il déclenche
  `onEnable`/`onDisable`, l'animation du GUI et la sauvegarde différée.
- Chaque module déclare ses `Setting` dans un `Settings` conteneur ;
  un setting modifié marque la config « dirty » (sauvegarde debounced).
- **Tout module s'active sans crash** : garde `mc.player == null`,
  `mc.world == null`, `mc.currentScreen != null` gérée centralement dans le
  bus pour les appels de tick, et chaque module reste défensif.

### 1.2 `Category`

`COMBAT`, `MOVEMENT`, `RENDER`, `WORLD`, `PLAYER`, `AUTOMATION`, `MISC`
— chacune avec libellé français, couleur d'accent par défaut et icône.

### 1.3 `ModuleManager`

Instancie tous les modules, les indexe par catégorie et par id, expose
`getModules()`, `getByCategory()`, `getByName()` (pour les commandes).
Un module ne s'enregistre jamais tout seul par réflexion : **liste explicite**
(compatible obfuscation/Graal, pas de coût au démarrage).

### 1.4 `EventBus`

Bus synchrone minimal, typé, sans allocation par événement :

- `TickEvent(phase)` — pré/post tick client
- `Render2DEvent(contexte de dessin, delta)` — HUD et GUI
- `Render3DEvent` — ESP / tracés dans le monde
- `PacketEvent.Send/Receive` — (via mixin réseau)
- `KeyEvent` / `MouseEvent` — dispatch des keybinds
- `ScreenOpenEvent`, `WorldJoinEvent`, `PlayerUpdateEvent`

Abonnements : interface `Listener<T>` + `Class<T>` (pas de dépendance
externe). Les modules abonnés sont désabonnés à la désactivation quand
l'événement ne doit tourner que module actif (ex. ESP).
Un garde-fou global ignore les événements de jeu quand un écran est ouvert,
sauf ceux explicitement marqués `alwaysReceive`.

### 1.5 `Setting` typés

Hiérarchie : `Setting<T>` (nom, description, valeur par défaut, valeur
courante, visibilité conditionnelle `visibleWhen`) avec implémentations :

| Type | Implémentation | GUI |
|---|---|---|
| booléen | `BoolSetting` | toggle animé |
| nombre | `NumberSetting` (min, max, pas, décimaux) | slider |
| énumération | `EnumSetting<E>` | liste déroulante |
| couleur | `ColorSetting` (ARGB + alpha) | sélecteur + presets |
| liste de blocs | `BlockListSetting` | puces multicolores + recherche |
| texte | `StringSetting` | champ texte |
| keybind (au niveau module) | `Keybind` | bouton « Bind » |

Persistance : chaque setting sait s'écrire/lire en JSON (`toJson`/`fromJson`)
avec repli sur la valeur par défaut en cas de donnée invalide ou de
setting supprimé (configs anciennes tolérées).

## 2. Keybinds

### 2.1 Modèle

`Keybind` = `type` (CLAVIER / SOURIS), `code`, `action` (TOGGLE / HOLD),
`modifiers` (aucun par défaut). Aucun keybind assigné par défaut, **sauf**
`Shift droit` (`GLFW_KEY_RIGHT_SHIFT`) pour ouvrir/fermer le ClickGUI.

### 2.2 Saisie (« Bind »)

Bouton **Bind** sur chaque carte de module dans le ClickGUI :

1. clic → le bouton passe en écoute (« Appuie sur une touche… ») ;
2. `Échap` annule, `Suppr` / `Retour arrière` retire la touche ;
3. le prochain `keyPressed` ou `mousePressed` (boutons 3+ inclus) est capturé ;
4. **conflit** : si la touche est déjà utilisée (autre module, ou keybind
   d'ouverture du GUI), une boîte de dialogue claire s'affiche
   (« Shift droit est déjà utilisé par Ouvrir l'interface ») avec
   **Remplacer / Annuler**.

L'écoute est un état explicite (`BindCapture`) : tant qu'il est actif,
l'écran consomme les entrées et **rien** ne se déclenche ailleurs.

### 2.3 Déclenchement

- Les keybinds ne se déclenchent **que** si `mc.currentScreen == null`
  (donc jamais dans le chat, l'inventaire, le menu pause ou un champ texte).
  Exception unique et documentée : `Shift droit` **ferme** le ClickGUI.
- Les touches vanilla (sprint, sneak, attaque…) ne sont jamais consommées :
  on observe, on n'annule pas — sinon on casserait les contrôles du jeu.
- Un module `HOLD` se désactive automatiquement au relâchement.

### 2.4 Persistance

Les keybinds vivent dans le même JSON que le module concerné, donc ils sont
**inclus automatiquement** dans les profils.

## 3. Interface

### 3.1 ClickGUI

- Fenêtre par catégorie (7 panneaux), titre, drapeau déplaçable, fermeture.
- **Barre de recherche** en haut : filtre instantané sur nom/description.
- Clic gauche sur un module = activer/désactiver (animation du toggle).
- Clic droit = panneau de réglages (settings typés + bouton Bind).
- **Animations** : ouverture (scale + fade), hover, toggles, accordéons —
  interpolation en temps réel (`frame delta`), jamais d'états figés.
- **Rendu** : coins arrondis (helper de rectangles arrondis multi-segments),
  **flou d'arrière-plan** via `Screen.renderBackground` de 1.21 (blur vanilla),
  police vanilla à taille contrôlée (aucune police externe à charger).
- **Thème** : sombre par défaut ; couleur d'accent, opacité, échelle du GUI,
  rayon des coins — modifiables et sauvegardés.
- **Favoris** : étoile par module, section « Favoris » en tête.
- **Profils rapides** : boutons « Survie », « Minage », « Build » qui
  activent un jeu de modules prédéfini (et le profil de config associé).

### 3.2 HUD (`HudManager`)

Éléments = composants indépendants, **déplaçables à la souris** via un écran
d'édition (glisser + grille d'alignement) :

`ModuleList` (actifs, triés), `Coords` (+ dimension), `Fps`, `Ping`,
`Armor`, `Effects`, `Watermark`, `TargetInfo`. Chaque élément : position
normalisée (0..1) → redimensionnement de fenêtre sans casse, visibilité
individuelle, couleur d'accent du thème.

### 3.3 Premier lancement

Si aucune config n'existe : **écran de bienvenue** en 3 étapes
(1. concept, 2. « Appuie sur **Shift droit** pour ouvrir le menu », 3. binds
et profils) → écrit un marqueur `onboarded: true`. Accessible ensuite depuis
les paramètres.

### 3.4 Paramètres du client

Écran dédié : touche d'ouverture du GUI (**modifiable**, Shift droit par
défaut) + détection de conflit, thème, échelle, transparence, HUD, profils,
relancer le tutoriel.

## 4. Configuration

```
.minecraft/config/atrix/
├── config.json      # settings de tous les modules + keybinds + thème + HUD
├── profiles/
│   ├── survie.json
│   ├── minage.json
│   └── build.json
└── state.json       # module activé ou non au dernier arrêt (option)
```

- Écriture **atomique** (fichier temporaire + move) et **debounced**
  (500 ms après la dernière modification) pour ne pas marteler le disque.
- Chargement tolérant : toute valeur inconnue/invalide est ignorée, jamais
  d'exception remontée au joueur.
- Commande **`.config`** (espace de noms client, aucun paquet envoyé au
  serveur) : `.config save [nom]`, `.config load <nom>`, `.config list`,
  `.config delete <nom>`, `.config reset`, `.config reload`.
  Plus `.bind <module> <touche>` et `.toggle <module>` pour le confort.

## 5. Modules par catégorie (périmètre de la v1)

Le socle est livré d'abord, puis les modules par vagues. Chaque module est
autonome et désactivable ; les plus risqués (combat, mouvement) sont
volontairement simples et déterministes.

**Combat** — `KillAura` (ciblage, portée, cooldown, multi-cibles),
`AutoTotem`, `Criticals`, `Velocity` (anti-knockback), `AutoArmor`, `Reach`.

**Mouvement** — `Sprint`, `Step`, `NoFall`, `Flight`, `Speed`, `Spider`,
`Scaffold` (pose de blocs), `SafeWalk`, `AntiVoid`.

**Rendu** — `ESP` (joueurs/mobs/items, boîtes, tracés), `StorageESP`,
`Tracers`, `Xray` (Opacity + liste de blocs), `Fullbright`, `Nametags`,
`HoleESP`, `Freecam`, `Trajectories`, `NoRender` (météo, overlays),
`TunnelESP`.

**Monde** — `Nuker` (filtres bloc/liquide/entité), `AutoMine` (Wurst-like :
casse la cible visée), `AutoTool`, `FastBreak`, `Timer`, `NoWeather`,
`Scaffold`-adjacent (`Tower`).

**Joueur** — `AutoEat`, `AutoFish`, `ChestStealer`, `InventoryManager`,
`FastPlace`, `AntiAFK`, `AutoRespawn`, `MiddleClick`, `AutoSign`.

**Automatisation** (Baritone) — `GoTo`, `Mine` (veine/flux), `Follow`,
`Build` (schematica), `Elytra`, `Farm`, `Explore` — **tous délèguent à
l'API Baritone** ; sans Baritone installé, ils affichent un message clair et
restent inertes, le reste du client fonctionne.

**Divers** — `ClickGUI`, `HudEditor`, `Notifications`, `ChatPrefix`,
`AutoReconnect`, `PacketLogger` (local), `AntiCrash` (limites de paquets).

> Chaque module porte une en-tête indiquant sa provenance : `// Inspiration :
> Meteor Client (GPL-3.0)` ou `// Inspiration : Wurst7 (GPL-3.0)`.

## 6. Baritone : intégration sans copie

- Dépendance `compileOnly` (+ `modCompileOnly` si un artefact Fabric est
  disponible), **aucun jar-in-jar** : l'utilisateur installe Baritone
  lui-même.
- `fabric.mod.json` : Baritone en `recommends`, jamais `depends`.
- **Une seule** classe touche `baritone.api.*` : `BaritoneBridge`.
  Elle est chargée paresseusement (`Class.forName` sur elle-même ou
  `Supplier`), teste la présence de `baritone.api.BaritoneAPI` dans un bloc
  `static` et expose `AVAILABLE`. Aucune autre classe n'importe un type
  Baritone → impossible de casser le chargement du mod.
- Opérations exposées : `goto(x,y,z)`, `gotoBlock(...)`, `mine(...)`,
  `follow(joueur)`, `build(schematic)`, `cancel()`, `isPathing()`,
  `setSetting(nom, valeur)`, `status()`.
- Si l'API Baritone change, seul `BaritoneBridge` est à ajuster.

## 7. Mixins & compatibilité

Mixins **minimaux et ciblés**, tous documentés en français :

| Mixin | Cible | But |
|---|---|---|
| `MinecraftClientMixin` | `MinecraftClient#tick` | tick du bus, garde « écran ouvert » |
| `KeyboardMixin` | `Keyboard#onKey` | capture des touches (jamais d'annulation des touches vanilla) |
| `MouseMixin` | `Mouse#onMouseButton` | boutons souris supplémentaires |
| `InGameHudMixin` | `InGameHud#render` | rendu HUD 2D |
| `WorldRendererMixin` | `WorldRenderer` | rendu 3D (ESP/tracés) |
| `ClientPlayNetworkHandlerMixin` | paquets | événements Send/Receive |
| `GameRendererMixin` | `getFov`/rendu | Freecam, Zoom (si activé) |
| `BlockRenderLayerMapMixin` | couches de rendu | Xray (opacité) |

Compatibilité :

- **Fabric API** : HUD via `HudRenderCallback` quand c'est possible
  (événement officiel), sinon mixin → toujours un seul chemin actif.
- **Sodium / Iris** : aucun mixin dans leur code. Le rendu 3D passe par
  `VertexConsumerProvider`/buffers vanilla, compatible Sodium ; Xray
  privilégie l'approche « couche de rendu + liste de blocs » plutôt que le
  remplacement de chunks, donc sans conflit direct.
- Aucune transformation de classe d'un autre mod, **aucun agent**, aucun
  bytecode runtime.

## 8. Arborescence du dépôt

```
atrix/
├── .github/workflows/build.yml     # CI : build + release sur tag v*
├── gradle/wrapper/ + gradlew(.bat) # wrapper committé
├── gradle.properties               # TOUTES les versions fixées ici
├── settings.gradle, build.gradle   # Loom 1.19, Java 21
├── LICENSE (GPL-3.0) · CREDITS.md · README.md
├── docs/AUDIT.md · docs/ARCHITECTURE.md
└── src/main/
    ├── java/dev/atrix/
    │   ├── AtrixClient.java              # entrypoint client
    │   ├── core/    (Module, Category, ModuleManager, EventBus, events,
    │   │             settings/, config/, keybind/, command/)
    │   ├── gui/     (ClickGuiScreen, panels, widgets, theme, hud/,
    │   │             OnboardingScreen, SettingsScreen)
    │   ├── modules/ (combat/ movement/ render/ world/ player/
    │   │             automation/ misc/)
    │   ├── integration/BaritoneBridge.java
    │   └── util/    (Render2D, MathUtil, PlayerUtil, InventoryUtil…)
    └── resources/
        ├── fabric.mod.json, atrix.mixins.json, atrix.accesswidener
        ├── assets/atrix/icon.png
        └── lang/en_us.json, fr_fr.json
```

## 9. Qualité & garde-fous

- **Zéro télémétrie, zéro requête réseau** : le mod n'ouvre aucune connexion
  (pas d'HTTP, pas de webhook, pas de mise à jour auto). Vérifiable par
  `grep -r "java.net\|HttpClient\|URL(" src/`.
- Pas d'obfuscation, pas de proguard, sources livrées.
- Commentaires et identifiants en français, style homogène.
- Erreurs attrapées aux frontières (tick de module, chargement de config)
  pour transformer un bug de module en simple log, jamais en crash du jeu.
- Tests de démarrage décrits dans le README (checklist manuelle) et
  compilation validée par la CI à chaque push.

## 10. CI (GitHub Actions)

`build.yml` : `push`, `pull_request`, `workflow_dispatch` → JDK 21 Temurin,
`gradle/actions/setup-gradle` (cache), `chmod +x gradlew`, `./gradlew build`,
upload de l'artefact `build/libs/*.jar` **en excluant** `-sources` et `-dev`.
Job `release` déclenché par un tag `v*` : `contents: write`, création de la
Release avec le jar attaché. Le README explique les deux chemins de
récupération (Actions → Artifacts, et Releases).

## 11. Plan d'exécution (petits commits)

1. `docs:` audit + architecture *(présent)*
2. `chore:` Gradle/Loom/wrapper + `fabric.mod.json` + CI → **build vert à vide**
3. `feat(core):` Module/Category/settings/EventBus/keybinds/config
4. `feat(gui):` thème, ClickGUI, Bind avec conflits, HUD, onboarding
5. `feat(modules):` vagues Combat → Mouvement → Rendu → Monde → Joueur → Divers
6. `feat(baritone):` bridge + modules Automatisation
7. `polish:` README, CREDITS, commandes, vérifications

À chaque étape : ce qui marche / ce qui reste, et correction des logs CI
jusqu'au vert.
