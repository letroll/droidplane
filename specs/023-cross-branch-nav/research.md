# Phase 0 Research: Traversée des branches via le racine au clavier

**Branch**: `023-cross-branch-nav` | **Date**: 2026-12-15

Aucun point technique inconnu bloquant (`NEEDS CLARIFICATION`) : le contexte technique a été intégralement établi lors du diagnostic du bug `keyboard-nav-arrows-inverted` (assessment/fix dans `.specify/bugs/keyboard-nav-arrows-inverted/`). Les décisions ci-dessous consolident l'analyse du code existant.

## D1 — Détection du racine

- **Decision**: un nœud est un racine ssi `MindMapLayoutEngine.resolveBranchDirection(noeud) == BranchDirection.ROOT` (équivalent à `parentNode == null`).
- **Rationale**: `resolveBranchDirection` (ajouté par le correctif `keyboard-nav-arrows-inverted`, présent dans l'arborescence de travail) est déjà la source de vérité unique du côté d'un nœud, partagée entre navigation et rendu. La réutiliser évite toute désynchronisation.
- **Alternatives considered**: `parentNode == null` directement — équivalent mais duplique la notion de « racine » hors du moteur de layout ; rejeté pour cohérence (une seule fonction de résolution du côté).

## D2 — Sélection du « premier enfant d'un côté »

- **Decision**: ajouter au `MindMapLayoutEngine` un accesseur public (ex. `firstLevelChildOnSide(root, side): Node?`) qui applique `partitionFirstLevelChildren` aux enfants du racine et retourne le premier élément de la liste du côté demandé.
- **Rationale**:
  - `partitionFirstLevelChildren` est la règle exacte de l'affichage : positions explicites (`left`/`top_or_left` → gauche ; `right`/`bottom_or_right` → droite) puis équilibrage des enfants sans position (`rightNeeded = (n+1)/2`, les premiers à droite, le reste à gauche) — `MindMapLayoutEngine.kt:190-211`.
  - L'ordre de la liste retournée correspond exactement à l'ordre visuel de la branche (explicites d'abord dans l'ordre documentaire, puis les non assignés) : la sélection tombe sur « celui qui apparaît en premier à l'écran » (intention de FR-004 / SC-003).
  - Coût O(n) par pression de flèche (n = enfants du racine), contre O(n²) si on appelait `resolveBranchDirection` pour chaque enfant.
- **Alternatives considered**:
  1. Filtrer `childNodes` en ordre documentaire via `resolveBranchDirection(enfant) == side` — plus simple en apparence, mais O(n²) et l'ordre peut diverger de l'affichage quand enfants explicites et non assignés se mélangent sur le même côté ; rejeté.
  2. Dupliquer la logique de partition dans `NodeNavigation` — risque de désynchronisation rendu/navigation (c'est exactement la classe de bug `keyboard-nav-arrows-inverted`) ; rejeté (violation DRY/SRP, constitution VI).

## D3 — Racine repliée

- **Decision**: si le racine est replié (`isCollapsed(racine)` via le callback existant alimenté par `collapsedNodeIds`), conserver le comportement actuel : `Flèche droite` → dépliage (`toggleFold`), racine sans enfants → aucune action. La sélection par côté ne s'applique que lorsque le racine est déplié.
- **Rationale**: la spec (edge case « Racine replié ») exige que le comportement de repli existant ne soit pas modifié ; sélectionner un enfant replié (non rendu) contredirait le principe « la navigation ne déplace jamais la sélection sur un nœud invisible ». Le layout actuel ne rend aucun enfant quand `isRootCollapsed` (`MindMapLayoutEngine.kt:96,104`).
- **Alternatives considered**: sélectionner malgré tout le premier enfant du côté — rejeté (nœud invisible, incohérent avec le rendu) ; laisser `navigateToChildren` gérer le racine sans distinction de côté — rejeté (ne realize pas FR-002).

## D4 — Cible vide

- **Decision**: si aucun enfant n'existe du côté indiqué, retourner `NavigationResult(null)` — la sélection reste sur le racine, sans effet de bord (pas de repli vers l'autre branche).
- **Rationale**: sémantique Freeplane et US2/FR-003 de la spec ; un repli automatique vers la branche opposée créerait des déplacements surprises.
- **Alternatives considered**: repli vers le côté non vide — rejeté (contradictoire avec FR-003 et la prévisibilité).

## D5 — Comportement non-racine préservé

- **Decision**: la navigation des nœuds avec parent (y compris les enfants de premier niveau) reste strictement identique à l'état actuel post-`keyboard-nav-arrows-inverted` : branche droite → `Droite` = enfants/déplier, `Gauche` = parent/replier ; branche gauche → inversé.
- **Rationale**: FR-005 de la spec ; les 18 tests existants de `NodeNavigationTest` (dont 6 du correctif de bug) servent de filet de non-régression.
- **Alternatives considered**: aucune — périmètre figé par la spec.

## D6 — Framework de test

- **Decision**: **Kotest** (matchers + JUnit Platform), même fichier `NodeNavigationTest.kt` — migration des 18 tests existants depuis `kotlin.test` (refactor 1:1 mécanique, sémantique identique), nouveaux tests écrits directement en Kotest. Cibles `desktopTest` + `testDebugUnitTest`.
- **Rationale**: confirmation mainteneur (2026-12-15, finding analyze C1) que la clause Kotest de la constitution III (L35) couvre la logique de navigation `:app` — opérations de domaine sur l'arbre `Node` ; cohérence avec le reste du `commonTest` de `:app` qui utilise déjà Kotest (`MindMapLayoutEngineTest`, `MainViewModelTest`, `ContentTabViewModelTest`, …). Dépendances déjà déclarées dans `app/build.gradle.kts` (commonTest : kotest, kotest-assertions, kotest-runner-junit5).
- **Alternatives considered**: conservation de `kotlin.test` (décision initiale) — révisée après confirmation mainteneur que la constitution III s'applique ; amendment de la constitution III pour exempter la navigation — rejeté (affaiblir un principe NON-NEGOTIABLE pour éviter une migration de tests).

## D7 — Textes d'aide (FR-006)

- **Decision**: mettre à jour les 4 chaînes `shortcut_navigate_left` / `shortcut_navigate_right` (EN + FR, `AppRes.kt`) pour décrire le comportement du racine (premier enfant de la branche droite/gauche selon la flèche), en restant concis.
- **Rationale**: la spec exige que l'aide reflète le comportement ; les chaînes actuelles (post-bug-fix) décrivent déjà l'inversion par côté, il manque la clause racine.
- **Alternatives considered**: aide contextuelle dynamique selon le nœud sélectionné — rejetée (hors périmètre, complexité inutile pour uneaide statique de référence).

## Dépendance d'application

Le correctif du bug `keyboard-nav-arrows-inverted` (fichiers modifiés non commités dans l'arborescence de travail) est **prérequis** : `resolveBranchDirection` et l'inversion par côté existent uniquement dans cet arbre. Il doit être commité avant ou en même temps que l'implémentation de cette feature.