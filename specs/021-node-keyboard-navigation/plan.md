# Implementation Plan: Navigation et édition des nœuds au clavier

**Branch**: `021-node-keyboard-navigation` | **Date**: 2026-11-29 | **Spec**: [spec.md](spec.md)

**Input**: Feature specification from `specs/021-node-keyboard-navigation/spec.md`

## Summary

Étendre l'expérience clavier introduite par la fonctionnalité 020 (raccourcis Freeplane) pour permettre la **navigation entre nœuds** au clavier (flèches), l'**édition inline du titre** avec focus automatique et validation par `Entrée`/`Maj+Entrée`, et la **navigation clavier dans les dialogues** (tabulation, `Échap`, bouton par défaut). La fonctionnalité réutilise l'infrastructure existante (`ShortcutRegistry`, `ShortcutHost`, `MindMapViewportState`, `MainViewModel`) et ajoute une navigation spatiale dans l'arbre plus un mode d'édition de titre focalisé.

## Technical Context

**Language/Version**: Kotlin 2.2.10, toolchain Java 21, Compose Multiplatform 1.7.3, Material 3 (BOM Android 2024.09.03)

**Primary Dependencies**: `compose.runtime`, `compose.foundation`, `compose.ui` (`androidx.compose.ui.input.key`, `LocalSoftwareKeyboardController`), `compose.material3`, Kotlin Coroutines 1.10.1, Koin 4.0.0 — **aucune nouvelle dépendance**

**Storage**: N/A (aucun changement de format `.mm` ; l'édition de titre réutilise les flux existants de mise à jour de nœud)

**Testing**: Kotest 5.9 + JUnit 5 (`commonTest`) pour la logique de navigation dans l'arbre ; Compose UI Test (JUnit 4, `androidTest`) pour le focus et les événements clavier ; tests manuels Desktop

**Target Platform**: Android 8.0+ (API 26–35) avec clavier physique/Chromebook ; Desktop JVM 21 (Windows, macOS, Linux)

**Project Type**: Application mobile + desktop Kotlin Multiplatform, module `:app`

**Performance Goals**: Résolution d'une navigation en moins de 1 ms ; focus du champ de titre en moins de 100 ms ; aucune allocation lourde sur le thread principal

**Constraints**: Les flèches ne doivent pas se déclencher dans un champ de saisie (sauf le champ de titre en édition) ; `Maj+Entrée` insère un retour à la ligne sans valider ; `Entrée` valide ; la navigation ne traverse pas les descendants d'un nœud replié ; le comportement pointeur/tactile existant reste inchangé

**Scale/Scope**: 4 nouvelles touches de navigation (`Haut`, `Bas`, `Gauche`, `Droite`) en portée `MAP`, 1 mode d'édition de titre, focus automatique, navigation clavier dans les dialogues existants

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| Principe | Pre-Design Check | Post-Design Check | Notes |
|---|---|---|---|
| **I. Modular Separation of Concerns** | ✅ PASS | ✅ PASS | Tout le code reste dans `:app`. Aucune dépendance nouvelle. |
| **II. Unidirectional Data Flow & State Consistency** | ✅ PASS | ✅ PASS | La navigation sélectionne un nœud via `MainViewModel.selectNode`. L'édition de titre appelle les méthodes existantes de mise à jour. L'état d'édition est local à l'UI. |
| **III. Test-Driven Verification** | ✅ PASS | ✅ PASS | Logique de navigation pure testable en `commonTest` ; focus et événements clavier en `androidTest`. |
| **IV. Freeplane Format Compatibility** | ✅ PASS | ✅ PASS | Aucun changement de parsing/sérialisation. L'édition de titre réutilise les flux existants. |
| **V. Performance & Simplicity** | ✅ PASS | ✅ PASS | Navigation O(profondeur) sans allocation ; réutilisation des API Compose. |
| **VI. SOLID & Complexity** | ✅ PASS | ✅ PASS | Séparation navigation / édition / dialogue ; aucune méthode au-delà de 20 branches. |

**Aucune violation** : la section Complexity Tracking reste vide.

## Project Structure

### Documentation (this feature)

```text
specs/021-node-keyboard-navigation/
├── plan.md
├── research.md
├── data-model.md
├── quickstart.md
├── contracts/
│   └── keyboard-navigation.md
└── tasks.md
```

### Source Code (repository root)

```text
app/src/commonMain/kotlin/fr/julien/quievreux/droidplane2/
├── shortcut/
│   ├── ShortcutAction.kt            # Ajout de NAVIGATE_UP/DOWN/LEFT/RIGHT, EDIT_TITLE (modifié)
│   ├── ShortcutRegistry.kt          # Ajout des liaisons flèches + F2 inline (modifié)
│   ├── ShortcutActions.kt           # Branches navigation + édition de titre (modifié)
│   └── NodeNavigation.kt            # Logique pure de déplacement dans l'arbre (nouveau)
├── ui/mindmap/
│   └── MindMapCanvasScreen.kt       # Édition inline du titre, focus (modifié)
├── ui/components/
│   └── AppTopBar.kt                 # inchangé
└── MainViewModel.kt                 # selectNode déjà existant (réutilisé)

app/src/androidTest/java/fr/julien/quievreux/droidplane2/
├── shortcut/ShortcutHostTest.kt      # Tests flèches (modifié)
└── ui/mindmap/NodeTitleEditingTest.kt # Focus + Entrée/Maj+Entrée (nouveau)
```

**Structure Decision**: L'application conserve ses trois modules. La fonctionnalité est confinée à `:app`, réutilisant l'infrastructure clavier de la fonctionnalité 020. `:core` et `:data` ne sont pas modifiés.

## Complexity Tracking

Aucune violation de la constitution ; section sans objet.
