# Phase 0 — Research : Raccourcis clavier compatibles Freeplane

**Feature**: `020-freeplane-keyboard-shortcuts` | **Date**: 2026-11-29

Ce document consolide les décisions techniques nécessaires avant la conception. Chaque décision est reliée à une exigence de [spec.md](spec.md).

---

## R1 — Où intercepter les événements clavier dans Compose Multiplatform 1.7.3

**Décision** : deux portées distinctes.
- **`MAP`** : `Modifier.onPreviewKeyEvent` sur une enveloppe `Box` focusable qui entoure `MindMapCanvasScreen`. Cette enveloppe est le seul ancêtre clavier du canevas et **ne contient aucun champ de texte**.
- **`GLOBAL`** : `Modifier.onKeyEvent` sur la racine (`Scaffold`) des deux UI.

**Rationale** :
- La documentation Kotlin confirme que `onPreviewKeyEvent` descend de la racine vers le composant focalisé, tandis que `onKeyEvent` remonte du composant focalisé vers ses ancêtres. Un ancêtre peut intercepter avant l'enfant avec `preview`, et après l'enfant avec `keyEvent`.
- Les champs de texte Compose (`BasicTextField`, `TextField`, `SearchBar`) consomment les touches d'édition qu'ils gèrent (`Ctrl+C`, `Ctrl+Z`, `Suppr`, `Espace`). En utilisant `onKeyEvent` à la racine, ces touches ne remontent pas : la saisie garde la priorité sans suivi explicite du focus.
- Les touches simples (`Tab`, `F2`, `Suppr`, `Espace`) ne doivent jamais être traitées au niveau racine : `Tab` déclenche la navigation de focus même si `onKeyEvent` le gère. Les placer sur le canevas, qui n'est pas ancêtre des champs de texte, élimine structurellement le risque.
- `Tab` est consommé en `preview` sur le canevas, ce qui empêche aussi la traversée de focus vers la barre supérieure pendant l'édition de la carte.

**Alternatives rejetées** :
- *Tout en `onPreviewKeyEvent` à la racine* : intercepterait `Tab`/`Suppr` dans les champs de texte ; nécessiterait un suivi manuel du focus de chaque champ.
- *Tout via `Activity.dispatchKeyEvent` / `Window(onPreviewKeyEvent)`* : duplique la logique par plateforme, ne permet pas de distinguer facilement le champ focalisé, et rend les tests Compose plus difficiles.
- *Suivi d'un booléen « champ de texte focalisé »* : invasif (une quinzaine de champs à instrumenter), fragile à chaque nouveau champ, et non nécessaire avec la séparation des portées.

**Références** : documentation Kotlin « Keyboard events » (portées composant vs fenêtre) ; documentation Android « Handle keyboard actions » (consommation de `Tab` en preview).

---

## R2 — Priorité entre saisie de texte, dialogues et carte

**Décision** :
1. Un dialogue Compose est une fenêtre séparée : les événements ne remontent pas vers la racine principale. Les raccourcis de carte sont donc naturellement inactifs.
2. `Échap` est traité localement : dans le dialogue (fermeture), dans le champ de recherche (sortie de recherche), puis sur le canevas (retour racine).
3. Les champs de texte consomment leurs touches d'édition avant la racine (`onKeyEvent`).

**Rationale** : répond à FR-015 et FR-016 sans état de focus global. Le comportement découle de l'arbre de focus Compose plutôt que de conditions dispersées.

**Alternatives rejetées** : registre global de `TextInputFocusTracker` (complexité et maintenance), désactivation manuelle des raccourcis à chaque ouverture de dialogue (risque d'oubli).

---

## R3 — Équivalence `Cmd` / `Ctrl` sur macOS

**Décision** : une liaison `ctrl = true` est satisfaite par `isCtrlPressed || isMetaPressed`. Le libellé d'affichage provient de `expect fun primaryModifierLabel(): String` (`⌘` sur macOS, `Ctrl` ailleurs), avec `isMacOs()` pour la référence.

**Rationale** : le code desktop existant (`main.kt`) acceptait déjà `Ctrl` ou `Meta` pour `Ctrl+Z`. Accepter les deux est plus tolérant qu'un basculement strict et correspond à FR-019.

**Alternatives rejetées** : n'accepter que `Cmd` sur macOS (casserait les habitudes Freeplane/Java où `Ctrl` fonctionne) ; n'afficher que `Ctrl` partout (moins clair pour les utilisateurs macOS).

**Implémentation** : `expect/actual` dans `:app` (`androidMain` renvoie `false`/`Ctrl` ; `desktopMain` lit `System.getProperty("os.name")`).

---

## R4 — Répétition automatique de touche

**Décision** : chaque hôte maintient un `MutableSet<Key>` des touches enfoncées. Sur `KeyDown`, si la touche est déjà présente, l'événement est ignoré pour les actions destructives/ouvrantes ; sur `KeyUp`, la touche est retirée. L'ensemble est purgé quand le focus quitte l'hôte.

**Rationale** : l'API commune `KeyEvent` n'expose pas le compteur de répétition de la plateforme. Le suivi `KeyDown`/`KeyUp` est portable Android/Desktop et couvre FR-018. La purge sur perte de focus évite qu'une touche reste « bloquée » après un changement de fenêtre.

**Alternatives rejetées** : `nativeKeyEvent.repeatCount` (spécifique Android, inaccessible en commun) ; throttle temporel (imprécis, dépend du délai système).

---

## R5 — Hissage de l'état de zoom/pan

**Décision** : créer `MindMapViewportState` (`@Stable`) dans `commonMain`, exposant `zoom: Float`, `panOffset: Offset`, `zoomIn()`, `zoomOut()`, `applyGesture()`, `reset()`. `MindMapCanvasScreen` reçoit cet état (paramètre avec valeur par défaut rappelée) au lieu de ses `remember` locaux. Les deux UI le créent et le partagent avec l'hôte de raccourcis.

**Rationale** : les raccourcis `Alt+Haut/Bas` (FR-012) doivent agir sur le même zoom que le pincement. Hisser l'état est la solution Compose idiomatique, testable sans UI, et évite un `ViewModel` dépendant de concepts graphiques. Les bornes existantes (0,25–3,0) et le double-tap de reset sont conservés.

**Alternatives rejetées** : exposer des callbacks `onZoomIn/onZoomOut` depuis le canevas (le parent ne peut pas déclencher un enfant) ; déplacer le zoom dans `MainViewModel` (mélange état de domaine et état d'affichage) ; `SharedFlow` de commandes (sur-dimensionné).

**Pas de zoom clavier** : pas de pas Freeplane documenté pour le zoom (Alt+Haut/Bas n'ont pas de granularité officielle) ; on retient +0,25 / −0,25, documenté dans la référence.

---

## R6 — Copie du texte de nœud en code commun

**Décision** : utiliser `LocalClipboardManager.current.setText(AnnotatedString(text))` dans l'hôte global, avec le texte fourni par `viewModel.getNodeTextForCopy(node)`.

**Rationale** : `LocalClipboardManager` est disponible en `commonMain` dans Compose Multiplatform 1.7.3 (Android et Desktop). Cela unifie le comportement, alors que la copie actuelle n'est branchée que côté Android via l'Activity. Aucune dépendance nouvelle.

**Alternatives rejetées** : `expect/actual` par plateforme (duplication) ; conserver la copie Android uniquement (incohérence desktop, FR-013).

**Note** : l'API `Clipboard` remplace `ClipboardManager` en Compose 1.8+ ; le projet étant en 1.7.3, `LocalClipboardManager` est l'API correcte. Une migration sera à prévoir lors du passage en 1.8.

---

## R7 — Focus du champ de recherche

**Décision** : ajouter `activationId: Long` à `SearchUiState`, incrémenté dans `MainViewModel.search()`. `AppTopBar` crée un `FocusRequester`, l'attache au champ du `SearchBar` et exécute `LaunchedEffect(searchUiState.activationId) { focusRequester.requestFocus() }`.

**Rationale** : `Ctrl+F` doit focaliser le champ même si la recherche est déjà active (l'état `isSearchActive` ne change alors pas). Un identifiant monotone est un signal fiable, testable, et n'ajoute pas de couplage UI/ViewModel.

**Alternatives rejetées** : exposer un `FocusRequester` depuis l'Activity/le parent (plomberie à travers plusieurs couches) ; réinitialiser la requête (perte de la saisie en cours).

---

## R8 — Référence des raccourcis et source de vérité unique

**Décision** : `ShortcutRegistry` est une liste immuable de `ShortcutBinding`. Le matcher et `ShortcutReferenceDialog` la consomment. Le dialogue est ouvert via `DialogType.ShortcutReference` et une entrée de menu `AppTopBarAction.ShortcutReference`.

**Rationale** : garantit SC-006 (aucune omission/divergence) par construction. Le dialogue reste dans le système de dialogues existant, donc il bénéficie de la gestion `Échap` et du style Material 3.

**Alternatives rejetées** : documentation statique séparée (risque de désynchronisation) ; écran dédié de premier niveau (sur-dimensionné pour une liste).

---

## R9 — Suppression des handlers clavier ad hoc existants

**Décision** : supprimer `MainActivity.onKeyDown` (Ctrl+Z) et le `Window(onPreviewKeyEvent)` de `main.kt`. Les deux sont remplacés par l'hôte commun.

**Rationale** : évite un double déclenchement de `Ctrl+Z` (Activity et Compose) et un comportement divergent Desktop/Android. L'hôte Compose consomme l'événement avant l'Activity lorsque le canevas a le focus ; en l'absence de focus Compose, le raccourci n'agit pas, ce qui est acceptable et sûr.

**Alternatives rejetées** : conserver l'Activity comme fallback (double exécution difficile à garantir) ; conserver le handler Desktop (incohérence de portée et de priorités).

---

## R10 — Stratégie de test

**Décision** :
- `commonTest` (Kotest, JUnit 5) : `ShortcutMatcher` (combinaisons, modificateurs, contextes, portées, `Cmd`), `ShortcutRegistry` (unicité, complétude, catégories), `MindMapViewportState` (bornes, pas, reset, geste).
- `androidTest` (Compose UI Test, JUnit 4) : `performKeyInput { pressKey(...) }` sur les hôtes `MAP`/`GLOBAL` pour vérifier les callbacks et la non-propagation dans un `TextField`.
- Desktop : validation manuelle guidée par `quickstart.md` (les tests UI desktop ne sont pas encore configurés dans le projet et leur ajout sort du périmètre).

**Rationale** : la logique critique est pure et testée rapidement en JVM ; les événements Compose sont validés sur la cible où l'infrastructure de test UI existe déjà (`androidTest`). Respecte la constitution (tests non négociables) sans introduire de nouvelle dépendance de test desktop.

**Alternatives rejetées** : ajouter `compose.desktop.uiTestJUnit4` (dépendance et configuration nouvelles, hors périmètre) ; tester uniquement manuellement (insuffisant pour la constitution).

---

## R11 — Sortie de l'application (`Ctrl+Q`)

**Décision** : ajouter `MainViewModel.onExitRequested()` qui déclenche la transition `leaving` existante. Les deux UI conservent leur `LaunchedEffect(leaving)` et leur dialogue de confirmation.

**Rationale** : réutilise le garde-fou « modifications non enregistrées » (FR-014) sans dupliquer la logique de sortie. `leaveApp()` était privé ; l'exposition est minimale.

**Alternatives rejetées** : appeler directement `finish()`/`onExitApplication` (contournerait la confirmation) ; simuler le bouton retour (naviguerait d'abord dans la hiérarchie).

---

## R12 — Fermeture des dialogues par `Échap`

**Décision** : `MainViewModel.dismissCurrentDialog()` traite chaque `DialogType` en appelant son callback existant (`onCancel`, `onDismiss`, `onDismissNodeInspector`) ou `setDialogState(None)` pour les dialogues sans callback. Un `Modifier.onPreviewKeyEvent` sur le contenu de chaque dialogue intercepte `Échap`.

**Rationale** : FR-008/FR-016 exigent une fermeture cohérente. Centraliser dans le ViewModel évite que chaque UI réimplémente les règles ; le handler local garantit la capture même si le dialogue est une fenêtre séparée.

**Alternatives rejetées** : laisser `Dialog(onDismissRequest)` gérer `Échap` (non garanti sur Desktop et incohérent selon les dialogues) ; fermer seulement les dialogues « simples » (comportement imprévisible).

---

## R13 — Périmètre des actions fichier par plateforme

**Décision** : `ShortcutActions` est une interface commune ; `DroidplaneShortcutActions` délègue les actions de domaine au `MainViewModel` et reçoit un `PlatformShortcutActions` (`newMindmap`, `openFile`, `saveFile`, `openHelp`, `exitApp`, `copyText`) construit par chaque UI à partir de ses fonctions existantes (`onBarAction`, `pickAndOpenFile`, `pickAndSaveFile`, `openDemoMap`, `openFileLauncher`) et de `LocalClipboardManager` pour `copyText`.

**Rationale** : les actions fichier dépendent des API de plateforme (SAF Android, `FileDialog` desktop) et ne peuvent pas être communes. Le reste (édition, navigation, recherche, zoom, copie) est partagé. Respecte DIP et évite un `when` de plateforme dans le matcher.

**Alternatives rejetées** : `expect/actual` pour chaque action (duplication inutile) ; déplacer les lanceurs de fichiers dans le ViewModel (fuite de dépendances UI).

---

## Synthèse des inconnues

Aucune inconnue bloquante ne subsiste : toutes les exigences de la spécification sont couvertes par une décision ci-dessus. Les points laissés à l'implémentation (pas de zoom exact, libellé des touches) sont documentés et sans impact sur le comportement attendu.
