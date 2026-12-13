# Atrix — client utilitaire tout-en-un pour Minecraft 1.21.11 (Fabric)

Atrix réunit dans **un seul mod** les idées des meilleurs clients open source :
les modules de **Meteor Client**, les « hacks » de **Wurst7**, le pathfinding
de **Baritone**, et quelques bonnes idées d'autres clients (LiquidBounce,
Aristois…). Le tout dans une architecture unifiée — pas trois mods collés
ensemble — et sous licence **GPL-3.0**.

> **Pas de compilation locale nécessaire** : le `.jar` est produit par GitHub
> Actions. Voir « Récupérer le .jar » plus bas.

---

## 1. Ce que fait Atrix

| Catégorie | Modules livrés |
|---|---|
| **Combat** | KillAura |
| **Mouvement** | Sprint, NoFall, Flight |
| **Rendu** | ESP (joueurs/mobs), Tracers, Xray, Fullbright |
| **Monde** | Nuker, AutoMine, AutoTool |
| **Joueur** | AutoEat, FastPlace |
| **Automatisation** | GoTo, Mine, Follow *(via Baritone)* |
| **Divers** | AutoReconnect |

Plus le **noyau** : ClickGUI animé, HUD déplaçable, keybinds avec détection de
conflits, thème, profils JSON, commandes `.config`, tutoriel de premier
lancement.

## 2. Récupérer le .jar

Deux chemins, au choix :

1. **Onglet Actions → Artifacts** (builds de toutes les branches)
   `https://github.com/apiiidj/atrix/actions`
   → dernier run « Build » ✅ → section *Artifacts* → **atrix-jar**.
2. **Onglet Releases** (builds taggées)
   Pousser un tag `v1.0.0` déclenche la création d'une Release avec le `.jar`
   attaché :
   ```bash
   git tag v1.0.0 && git push origin v1.0.0
   ```

Le fichier utile est `atrix-<version>.jar`. Les variantes `-sources.jar` et
`-dev.jar` sont exclues de l'artefact (ce sont des artefacts de développement).

## 3. Installation

1. Installer **Fabric Loader** pour Minecraft **1.21.11** (Java 21 requis).
2. Placer dans `.minecraft/mods/` :
   - `atrix-1.0.0.jar`
   - `fabric-api-0.141.7+1.21.11.jar` ([Fabric API](https://modrinth.com/mod/fabric-api/versions))
   - *(optionnel)* `baritone-api-fabric-1.21.11.jar` pour les modules
     d'automatisation ([Baritone](https://github.com/cabaletta/baritone))
3. Lancer le profil Fabric. **Appuie sur `Shift droit`** pour ouvrir le menu.

Atrix **démarre sans Baritone** : les modules Automatisation affichent alors un
message clair dans le chat et restent inactifs, tout le reste fonctionne.

## 4. Utilisation

### Interface
- `Shift droit` : ouvrir/fermer le menu (modifiable dans ⚙ Paramètres).
- **Clic gauche** sur un module : activer/désactiver.
- **Clic droit** : ses réglages (sliders, couleurs, listes de blocs…).
- **★** : mettre en favori.
- **Bind** : assigner une touche → appuie sur la touche voulue.
  - `Échap` annule, `Suppr` / `Retour arrière` retire la touche.
  - Touches clavier **et boutons de souris** (y compris 4 et 5).
  - Si la touche est déjà prise, une boîte propose **Remplacer** ou **Annuler**.
- Barre de recherche en haut, onglets par catégorie à gauche.

### Règles de keybinds (garanties)
- **Aucun module n'a de touche par défaut.**
- Seule exception : `Shift droit` ouvre le menu, et elle est modifiable.
- Aucun keybind ne se déclenche quand un écran est ouvert (chat, inventaire,
  pause, champ texte). Exception : `Shift droit` **ferme** le ClickGUI.
- Les touches vanilla (sprint, sneak, saut, attaque…) ne sont **jamais**
  consommées : Atrix observe, il ne confisque pas les contrôles.
- Les keybinds sont sauvegardés dans la config et inclus dans les profils.

### Commandes (préfixe `.`, jamais envoyées au serveur)
```
.config save|load|list|delete|reset|reload [nom]
.bind <module> <touche>        .unbind <module>
.toggle <module>
.goto <x> <y> <z>              .mine <bloc> [bloc…]
.follow <joueur>               .stop
.hud                           .help
```

### Profils rapides
Depuis ⚙ Paramètres : **Survie**, **Minage**, **Build** (jeux de modules
cohérents), plus les profils JSON nommés.

### Configuration
```
.minecraft/config/atrix/config.json      # modules, thème, HUD, keybinds
.minecraft/config/atrix/profiles/*.json  # profils nommés
```
Écriture atomique + sauvegarde différée (~0,75 s). Un fichier illisible ou une
valeur inconnue ne casse jamais le lancement : on repart des valeurs par défaut.

## 5. Compilation (via GitHub Actions uniquement)

Le dépôt est prêt à compiler sans configuration locale. À chaque `push`, la
CI lance `./gradlew build` et publie le jar.

```bash
# Optionnel : relancer la CI à la main
gh workflow run build.yml

# Suivre le résultat
gh run list --limit 5
gh run view <id>
```

Le workflow (`.github/workflows/build.yml`) :
- déclencheurs `push`, `pull_request`, `workflow_dispatch` (+ tags `v*`) ;
- `ubuntu-latest`, **JDK 25 pour Gradle** (exigé par Loom 1.19) et **JDK 21
  pour la cible du mod** via toolchain Gradle ;
- `gradle/actions/setup-gradle` avec cache ;
- `chmod +x gradlew` puis `./gradlew build` ;
- upload de `build/libs/*.jar` en excluant `-sources` et `-dev` ;
- job **release** sur tag `v*` avec `contents: write` et le jar attaché.

En cas d'échec, le workflow extrait automatiquement les erreurs Gradle/javac en
annotations lisibles (`.github/scripts/report_errors.py`), pour diagnostiquer
sans accès aux logs bruts.

## 6. Versions (fixées dans `gradle.properties`)

| Composant | Version |
|---|---|
| Minecraft | `1.21.11` |
| Fabric Loader | `0.20.1` |
| Fabric API | `0.141.7+1.21.11` |
| Mappings | officiels Mojang (`officialMojangMappings`) |
| Loom | `1.19-SNAPSHOT` |
| Gradle | `9.8.2` (wrapper committé) |
| Java | 21 (toolchain) |

1.21.11 est la **dernière version obfusquée** : Yarn/Intermediary s'arrêtent là.
D'où le choix des mappings Mojang, qui rend la migration vers 26.x quasi
gratuite (détails dans [`docs/AUDIT.md`](docs/AUDIT.md)).

## 7. Compatibilité

- **Fabric API** : HUD via `HudElementRegistry`, rendu monde via
  `WorldRenderEvents` (API officielle, pas de mixin dans le pipeline).
- **Sodium / Iris** : aucun mixin dans leur code ; le rendu 3D utilise des
  `RenderType` standard et les buffers du jeu. Xray en mode Fullbright est
  volontairement non intrusif pour ne pas casser le rendu des chunks.
- **Mod Menu** : optionnel (suggéré, jamais requis).
- **Baritone** : `recommends` dans `fabric.mod.json`, chargé par réflexion
  dans `BaritoneBridge` — aucun `NoClassDefFoundError` s'il est absent.

## 8. Qualité & vie privée

- **Aucune télémétrie, aucun appel réseau, aucune mise à jour automatique.**
  Vérifiable : `grep -rn "java.net\|HttpClient\|URL(" src/` ne renvoie rien.
- Aucun code obfusqué, sources livrées, suppression des `-sources`/`-dev` de
  l'artefact de release uniquement.
- Erreurs isolées aux frontières : un module défectueux est logué, jamais
  fatal pour le jeu.
- Commentaires et libellés en français.

## 9. Arborescence

```
docs/AUDIT.md · docs/ARCHITECTURE.md     # audit des dépôts + architecture
CREDITS.md                               # crédits et licences
LICENSE                                  # GNU GPL-3.0
src/main/java/dev/atrix/
  AtrixClient.java                       # entrypoint client
  core/     Module, Category, ModuleManager, ConfigManager, EventBus
            setting/ (bool, nombre, enum, couleur, blocs, texte)
            keybind/ (Keybind, KeybindManager) · command/
  gui/      ClickGuiScreen, SettingsPanel, Theme, HudManager, HUD, éditeurs
  modules/  combat · movement · render · world · player · automation · misc
  integration/BaritoneBridge.java        # seul point de contact avec Baritone
  util/     render/ (Render2D, Render3D, AtrixRenderTypes) · Animation · Chat
  mixin/    KeyboardHandler, MouseHandler, ChatScreen (3 mixins, ciblés)
```

## 10. Licence

GPL-3.0 — voir [`LICENSE`](LICENSE) et [`CREDITS.md`](CREDITS.md).

Meteor Client et Wurst7 sont GPL-3.0 (compatibles, avec attribution) ;
Baritone est LGPL-3.0 et n'est **jamais** recopié ni embarqué : il est appelé
comme bibliothèque externe via son API publique.

## 11. Limitations connues (documentées honnêtement)

- **Xray** : la géométrie des chunks est assemblée en amont du rendu en
  1.21.11 ; la v1 met en évidence les minerais (vision nocturne locale + liste
  de blocs d'intérêt) plutôt que de filtrer les sections, pour ne pas casser
  Sodium. Le filtrage par couches de rendu est prévu en v2.
- **ESP « à travers les murs »** : l'option existe mais utilise la couche
  lignes avec test de profondeur. Un pipeline sans test de profondeur est prévu
  en v2 (`AtrixRenderTypes` est déjà le point d'extension prévu).
- **AutoReconnect** : journalise et mémorise le dernier serveur ; la
  reconnexion automatique n'est pas déclenchée sans action de l'utilisateur.
- **Flight / NoFall** : limités à ce que le serveur accepte (aucun
  contournement de protocole, aucun envoi de paquets falsifiés).
