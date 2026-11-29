# Implementation Plan: Raccourcis clavier compatibles Freeplane

**Branch**: `020-freeplane-keyboard-shortcuts` | **Date**: 2026-11-29 | **Spec**: [spec.md](spec.md)

**Input**: Feature specification from `specs/020-freeplane-keyboard-shortcuts/spec.md`

## Summary

Ajouter une couche de raccourcis clavier commune aux cibles Android et Desktop de `:app`, alignée sur les touches par défaut de Freeplane 1.13 et limitée aux actions déjà existantes de Droidplane. L'approche repose sur : (1) un **registre de liaisons** unique (source de vérité partagée par le moteur de raccourcis et l'écran de référence), (2) un **matcher pur** testable qui résout une combinaison de touches en action selon un contexte (carte chargée, nœud sélectionné, recherche active, dialogue ouvert), (3) deux **hôtes Compose** distincts — touches simples sur le canevas de carte via `onPreviewKeyEvent` (le canevas n'étant jamais ancêtre d'un champ de texte), touches globales au niveau racine via `onKeyEvent` (les champs de texte consomment d'abord leurs propres touches) — et (4) l'**hissage de l'état de zoom/pan** du canevas dans un `MindMapViewportState` observable pour permettre `Alt+Haut/Bas`. Aucune nouvelle dépendance, aucun changement du format `.mm` ni des modules `:core`/`:data`.

## Technical Context

**Language/Version**: Kotlin 2.2.10, toolchain Java 21, Compose Multiplatform 1.7.3, Material 3 (BOM Android 2024.09.03)

**Primary Dependencies**: `compose.runtime`, `compose.foundation`, `compose.ui` (`androidx.compose.ui.input.key`, `LocalClipboardManager`), `compose.material3`, `androidx.activity.compose`, Kotlin Coroutines 1.10.1, Koin 4.0.0 — **aucune nouvelle dépendance**

**Storage**: N/A (les raccourcis ne modifient aucun format de fichier ; les actions sous-jacentes conservent la persistance existante)

**Testing**: Kotest 5.9 + JUnit 5 (`commonTest`) pour le matcher, le registre et l'état de viewport ; Compose UI Test (JUnit 4, `androidTest`) pour les événements clavier réels ; tests manuels desktop (Windows/macOS/Linux)

**Target Platform**: Android 8.0+ (API 26–35) avec clavier physique/Chromebook ; Desktop JVM 21 (Windows, macOS, Linux)

**Project Type**: Application mobile + desktop Kotlin Multiplatform, module `:app`

**Performance Goals**: Résolution d'un raccourci en moins de 1 ms (parcours d'une liste d'environ 18 liaisons) ; aucune allocation lourde ni I/O sur le thread principal ; réponse perçue < 100 ms

**Constraints**: Les raccourcis à touche simple ne doivent jamais se déclencher dans un champ de texte ni pendant une composition IME ; la répétition automatique ne doit pas répéter les actions destructives ; `Cmd` équivaut à `Ctrl` sur macOS ; le comportement tactile/pointeur existant reste inchangé

**Scale/Scope**: Environ 18 liaisons réparties en 2 portées (`MAP`, `GLOBAL`) et 5 catégories ; 10 fichiers communs nouveaux (dont 1 `expect`), 2 fichiers `actual`, 7 fichiers existants modifiés, 4 fichiers de tests

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| Principe | Pre-Design Check | Post-Design Check | Notes |
|---|---|---|---|
| **I. Modular Separation of Concerns** | ✅ PASS | ✅ PASS | Tout le code de raccourcis vit dans `:app` (présentation). Aucune dépendance nouvelle vers `:core`/`:data`, aucune fuite de logique UI dans `:data`. |
| **II. Unidirectional Data Flow & State Consistency** | ✅ PASS | ✅ PASS | Chaque raccourci appelle une intention existante de `MainViewModel` (`selectNode`, `toggleNodeCollapse`, `onDeleteNode`, `searchNext`, etc.). L'état de viewport est un état d'affichage local, non partagé avec le domaine. |
| **III. Test-Driven Verification (NON-NEGOTIABLE)** | ✅ PASS | ✅ PASS | Le matcher, le registre et `MindMapViewportState` sont purs et couverts en `commonTest` (Kotest). Les événements clavier Compose sont couverts en `androidTest` (Compose UI Test). Les parcours tactiles existants restent couverts. |
| **IV. Freeplane Format Compatibility & Data Integrity** | ✅ PASS | ✅ PASS | Aucun changement de parsing/sérialisation `.mm`. Les raccourcis réutilisent les flux de sauvegarde, suppression et pliage existants ; `Ctrl+Z` reste l'annulation de suppression existante. |
| **V. Performance, Large Map Responsiveness & Simplicity** | ✅ PASS | ✅ PASS | Matcher O(n) sur une liste constante, sans allocation par frappe ; aucune I/O ; réutilisation des API Compose officielles (YAGNI, pas de bibliothèque de hotkeys). |
| **VI. SOLID Principles & Cyclomatic Complexity** | ✅ PASS | ✅ PASS | Séparation registre / matcher / exécuteur / hôte UI (SRP), actions derrière une interface `ShortcutActions` (DIP), aucune méthode au-delà de 20 branches. |

**Aucune violation** : la section Complexity Tracking reste vide.

## Project Structure

### Documentation (this feature)

```text
specs/020-freeplane-keyboard-shortcuts/
├── plan.md                          # Ce fichier
├── research.md                      # Phase 0 : décisions de routage clavier et d'architecture
├── data-model.md                    # Phase 1 : entités, règles de validation, transitions
├── quickstart.md                    # Phase 1 : scénarios de validation exécutables
├── contracts/
│   └── keyboard-shortcuts.md        # Phase 1 : contrat utilisateur des liaisons et précédences
├── checklists/
│   └── requirements.md              # Contrôle qualité de la spécification
└── tasks.md                         # Phase 2 (généré par /speckit.tasks)
```

### Source Code (repository root)

```text
app/src/commonMain/kotlin/fr/julien/quievreux/droidplane2/
├── shortcut/
│   ├── ShortcutAction.kt            # Enum des actions adressables (nouveau)
│   ├── ShortcutBinding.kt           # KeyCombination, ShortcutScope, ShortcutCategory, ShortcutBinding (nouveau)
│   ├── ShortcutContext.kt           # Contexte d'activation (carte, sélection, recherche, dialogue) (nouveau)
│   ├── ShortcutRegistry.kt          # Registre unique des liaisons Freeplane → actions (nouveau)
│   ├── ShortcutMatcher.kt           # Résolution pure touche + modificateurs + contexte → action (nouveau)
│   ├── ShortcutActions.kt           # Interface d'exécution + implémentation ViewModel/plateforme (nouveau)
│   ├── ShortcutHost.kt              # Hôtes Compose MAP (preview) et GLOBAL (bubble), anti-répétition (nouveau)
│   └── PrimaryModifier.kt           # expect fun primaryModifierLabel()/isMacOs() (nouveau)
├── ui/mindmap/
│   ├── MindMapViewportState.kt      # État zoom/pan hissé, testable (nouveau)
│   └── MindMapCanvasScreen.kt       # Consomme MindMapViewportState (modifié)
├── ui/components/AppTopBar.kt       # Focus recherche + entrée « Raccourcis clavier » (modifié)
├── ui/dialog/ShortcutReferenceDialog.kt  # Référence générée depuis le registre (nouveau)
├── MainUiState.kt                   # activationId de recherche + DialogType.ShortcutReference (modifié)
└── MainViewModel.kt                 # onExitRequested(), dismissCurrentDialog(), activation recherche (modifié)

app/src/androidMain/kotlin/fr/julien/quievreux/droidplane2/
├── MainActivity.kt                  # Hôtes de raccourcis, actions plateforme, suppression du onKeyDown Ctrl+Z (modifié)
└── shortcut/PrimaryModifier.android.kt   # actual (nouveau)

app/src/desktopMain/kotlin/fr/julien/quievreux/droidplane2/
├── main.kt                          # Suppression du handler Ctrl+Z de Window (modifié)
├── ui/DesktopDroidplaneApp.kt       # Hôtes de raccourcis, actions plateforme, dialogue de référence (modifié)
└── shortcut/PrimaryModifier.desktop.kt   # actual (nouveau)

app/src/commonTest/kotlin/fr/julien/quievreux/droidplane2/shortcut/
├── ShortcutMatcherTest.kt           # Mapping, modificateurs, contextes, portées (nouveau)
├── ShortcutRegistryTest.kt          # Unicité, complétude, libellés (nouveau)
└── MindMapViewportStateTest.kt      # Bornes de zoom, reset, gestes (nouveau)

app/src/androidTest/java/fr/julien/quievreux/droidplane2/shortcut/
└── ShortcutHostTest.kt              # performKeyInput sur les hôtes MAP/GLOBAL (nouveau)
```

**Structure Decision**: L'application conserve ses trois modules existants. La fonctionnalité est entièrement confinée à `:app` : logique pure et UI dans `commonMain`, liaisons de plateforme dans `androidMain`/`desktopMain`. `:core` et `:data` ne sont pas modifiés.

## Design Decisions (résumé — détails dans research.md)

1. **Deux portées de touches, pas une seule** :
   - `MAP` : touches simples et combinaisons agissant sur le nœud (`Tab`, `Insert`, `F2`, `Suppr`, `Espace`, `Ctrl+Entrée`, `Ctrl+Z`, `Alt+Gauche`, `Alt+Haut/Bas`, `Échap`) interceptées par `Modifier.onPreviewKeyEvent` sur l'enveloppe focusable du canevas. Ce sous-arbre ne contient aucun champ de texte : les touches simples ne peuvent donc jamais perturber une saisie.
   - `GLOBAL` : commandes applicatives (`Ctrl+N/O/S/F/G`, `Ctrl+Maj+G`, `Ctrl+C`, `F1`, `Ctrl+Q`, `Échap` de secours) interceptées par `Modifier.onKeyEvent` à la racine du `Scaffold`, donc **après** le composant focalisé : un champ de texte qui consomme `Ctrl+C` ou `Ctrl+Z` garde la main.

2. **Anti-répétition** : un ensemble de touches actuellement enfoncées (`KeyDown` sans `KeyUp`) est maintenu par hôte ; les actions destructives ou ouvrantes (`Suppr`, `F2`, `Tab`/`Insert`, `Ctrl+Entrée`, `Ctrl+N/O`) ignorent une seconde frappe tant que la touche n'a pas été relâchée.

3. **macOS** : une liaison déclarée avec `ctrl = true` correspond à `Ctrl` **ou** `Cmd` (`isCtrlPressed || isMetaPressed`), comme le fait déjà `main.kt`. Le libellé affiché dans la référence passe par `expect fun primaryModifierLabel()` (`⌘` sur macOS, `Ctrl` ailleurs).

4. **Zoom** : `zoom` et `panOffset` quittent l'état local de `MindMapCanvasScreen` pour `MindMapViewportState` (`@Stable`, `mutableFloatStateOf`), créé dans chaque UI et partagé avec l'hôte de raccourcis. Les bornes 0,25–3,0 et le double-tap de réinitialisation sont conservés ; le pas clavier est de 0,25.

5. **Recherche** : `SearchUiState` reçoit un `activationId: Long` incrémenté à chaque `search()`. `AppTopBar` observe cet identifiant et appelle `FocusRequester.requestFocus()` sur le champ, ce qui couvre `Ctrl+F` même lorsque la recherche est déjà active.

6. **Échap** : `MainViewModel.dismissCurrentDialog()` centralise la fermeture (appel des callbacks `onCancel`/`onDismiss` existants) ; l'ordre est dialogue → recherche → racine.

7. **Sortie** : `MainViewModel.onExitRequested()` rend publique la transition `leaving` existante ; les deux UI conservent leur confirmation de modifications non enregistrées.

8. **Référence** : `DialogType.ShortcutReference` + `ShortcutReferenceDialog` généré depuis `ShortcutRegistry`, accessible depuis le menu de la barre supérieure. Une seule source de vérité évite toute divergence entre les touches actives et la documentation affichée.

## Risks & Mitigations

| Risque | Impact | Mitigation |
|---|---|---|
| `Tab` déclenche aussi la navigation de focus Compose | Ajout d'enfant involontaire | `onPreviewKeyEvent` sur le canevas consomme l'événement (`return true`) avant le système de focus |
| Un champ de texte perd `Ctrl+Z` au profit de l'annulation de suppression | Perte de l'undo texte | `Ctrl+Z` est dans la portée `MAP` uniquement : jamais actif quand un champ a le focus |
| `KeyUp` manqué après changement de focus | Touche considérée comme encore enfoncée | Purge de l'ensemble sur `onFocusChanged { !it.isFocused }` |
| Dialogues Compose Desktop non fermés par `Échap` | `Échap` sans effet | Handler `onPreviewKeyEvent` explicite dans le contenu des dialogues |
| Divergence Android/Desktop | Comportement incohérent | Matcher et registre communs ; seules les actions fichier/aide/sortie sont fournies par chaque plateforme |
| Conflit avec `BackHandler` Android | Double navigation | `Échap` n'est pas mappé sur le back système ; `Alt+Gauche` appelle directement `navigateUp()` |

## Complexity Tracking

Aucune violation de la constitution ; section sans objet.
