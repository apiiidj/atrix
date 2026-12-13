# Vérifications avant livraison

Ce que la CI garantit, ce qui a été vérifié à la main, et ce qui ne peut pas
l'être sans lancer le jeu.

## ✅ Automatisé (à chaque push)

| Vérification | Où |
|---|---|
| Compilation complète (`./gradlew build`) | GitHub Actions, job « Compiler » |
| Production du jar (`build/libs/atrix-1.0.0.jar`, ≈ 160 Ko) | artefact `atrix-jar` |
| Remap Loom + mixins valides (refmap générée à la compilation) | tâche `compileJava`/`remapJar` |
| Absence d'appels réseau | `grep -rn "java.net\|HttpClient\|URL(" src/` → aucun résultat |
| Versions fixées, aucun réglage local | `gradle.properties` |

## ✅ Vérifié manuellement dans le code (revue)

- **Démarrage sans Baritone** : `BaritoneBridge` teste la présence de
  `baritone.api.BaritoneAPI` dans un `static` et n'expose que des appels
  réflexifs ; aucun autre fichier n'importe un type Baritone → impossible de
  provoquer un `NoClassDefFoundError`.
- **Aucun keybind par défaut** : `Module.keybind` vaut `null` à la
  construction ; seule `AtrixClient.menuKey` est initialisée à `Shift droit`.
- **Aucun déclenchement quand un écran est ouvert** : `KeybindManager.blocked()`
  filtre tout sauf le ClickGUI, et *Échap* est réservé au jeu.
- **Aucune touche vanilla consommée** : les mixins `KeyboardHandlerMixin` et
  `MouseHandlerMixin` injectent en `HEAD` **sans annuler** ; ils se contentent
  de publier l'événement.
- **Conflit de keybind** : `KeybindManager.conflictOwner()` renvoie le nom du
  propriétaire ; le ClickGUI ouvre une boîte « Remplacer / Annuler » et retire
  la touche à l'ancien propriétaire en cas de confirmation.
- **Sécurité des modules** : `Module.setEnabled` attrape toute exception,
  logue et repasse le module à l'état désactivé. Le bus fait de même par
  handler. Un module ne peut donc pas faire tomber le jeu.
- **Persistance tolérante** : toute valeur JSON invalide est ignorée
  (`Setting.fromJson`), un fichier illisible repart des valeurs d'usine.

## ⚠️ Non vérifiable dans cet environnement

- **Lancement du jeu réel** (le sandbox n'a pas d'accès aux dépôts Maven ni de
  client Minecraft ; aucun affichage graphique). La compilation est donc la
  seule validation automatisable ici, conformément à la consigne « pas de
  compilation locale ».
- **Ouverture effective du ClickGUI à l'écran**, rendu visuel, animations :
  dépendent du lancement du jeu.

### Checklist de test en jeu (5 minutes)

1. Installer le jar + Fabric API (+ Baritone optionnel) et lancer 1.21.11.
2. Le tutoriel s'ouvre au premier lancement ; l'étape 2 affiche
   « Appuie sur Shift droit pour ouvrir le menu ».
3. `Shift droit` → le ClickGUI s'ouvre, `Shift droit` à nouveau → il se ferme.
4. Clic gauche sur *Sprint* → le module s'active (toggle animé, HUD « Modules
   actifs » mis à jour). Le désactiver.
5. Bouton **Bind** sur *Sprint* → appuyer sur `K` → « Sprint → K ».
   Ré-appuyer sur **Bind** → `Échap` annule ; `Suppr` retire la touche.
6. Bind `K` sur *NoFall* → boîte « Touche déjà utilisée » → **Remplacer**
   (vérifier que Sprint perd la touche) puis **Annuler** dans un second essai.
7. Ouvrir le chat, taper `K` : rien ne doit se déclencher. `Échap` ferme le chat.
8. Taper `.help`, puis `.config save test` puis `.config list`.
9. Réglages ⚙ : changer la touche d'ouverture, l'échelle, l'accent ; fermer et
   relancer le jeu → les réglages persistent.
10. Sans Baritone : activer *GoTo* → message « Baritone n'est pas installé »
    et le module reste inactif ; les autres modules fonctionnent toujours.

## Journal des erreurs CI corrigées

| # | Erreur | Cause | Correctif |
|---|---|---|---|
| 1 | `Dependency requires at least JVM runtime version 25` | Loom 1.19 exige Java 25 côté Gradle | JDK 25 pour Gradle + toolchain 21 pour le mod |
| 2 | `Received status code 429 from server: Too Many Requests` | Maven Central limite les IP des runners | miroir `maven-central.storage-download.googleapis.com` + 3 tentatives |
| 3 | `settings has private access in Module` | champ privé | passé en `protected` |
| 4 | `Object cannot be converted to CAP#1` | capture de wildcard sur `Setting<?>` | helper générique + cast explicite |
| 5 | `method withFallback(String)` / `getKey(Type,int)` | API de traduction absente en 1.21.11 | `Keybind.displayString()` maison (table FR) |
| 6 | `RenderType.lines()` / `debugLine()` inexistants | refonte du pipeline de rendu 1.21.11 | `RenderSetup` + `RenderType.create` sur `RenderPipelines.LINES`, exposé par l'access widener |
| 7 | `dimension().location()` inexistant | `ResourceKey` en 1.21.11 | `ResourceKey#toString()` |
| 8 | `blurredBackground(float)` inexistant | API GUI modifiée | `super.renderBackground(...)` + voile |
| 9 | `rightClickDelay has private access` | champ privé | réécriture de FastPlace sur `MultiPlayerGameMode#useItemOn` |
