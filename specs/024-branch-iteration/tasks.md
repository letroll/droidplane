# Tasks: Itération des branches depuis le racine au clavier

**Input**: Design documents from `specs/024-branch-iteration/`

**Prerequisites**: plan.md ✅, spec.md ✅, research.md ✅, data-model.md ✅, contracts/branch-iteration.md ✅, quickstart.md ✅

**Tests**: INCLUS — exigés explicitement par la spec (SC-004 : « la nouvelle logique est couverte par des tests automatisés ») et par la constitution III (Test-Driven Verification). Framework : **Kotest** (`KStringSpec`, research D6 — même cadre que la 023), cibles `desktopTest` + `testDebugUnitTest`.

**Organization**: tâches groupées par user story ; les tests sont écrits en PREMIER et doivent ÉCHOUER avant l'implémentation.

**Prérequis externe déjà satisfait** : la branche `024-branch-iteration` est stackée sur `023-cross-branch-nav` (`3ae78a9`) — `firstLevelChildOnSide`, `resolveBranchDirection`, `isRoot` et le contract `keyboard-navigation.md` existent dans l'arbre (research.md, « Dépendance d'application »). Vérifié par la baseline T001.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: peut s'exécuter en parallèle (fichiers différents, sans dépendance)
- **[Story]**: user story de rattachement (US1, US2)

---

## Phase 1: Setup (Shared Infrastructure)

**Purpose**: établir la base de régression et vérifier le prérequis 023 avant toute modification

- [X] T001 Établir la baseline de régression : lancer `./gradlew :app:desktopTest` — attendu **211 tests verts** (post-023, dont les 23 de `NodeNavigationTest`) ; consigner le décompte comme référence non-régression (SC-004). Vérifier au passage la présence des API 023 dans l'arbre (`firstLevelChildOnSide`, `resolveBranchDirection`, `isRoot` dans `app/src/commonMain/.../shortcut/NodeNavigation.kt` et `app/src/commonMain/.../ui/mindmap/MindMapLayoutEngine.kt`). Note : `MainViewModelTest.toggleNodeCollapse` est flaky pré-existant (documenté tasks 023 T012 — hors périmètre).

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: accesseur ordonné du moteur de layout — prérequis direct de l'implémentation US1 (research D2)

**⚠️ CRITICAL**: aucune tâche US1 ne peut démarrer avant la fin de cette phase

- [X] T002 [P] Ajouter l'accesseur public ordonné `firstLevelChildrenOnSide(root: Node, side: BranchDirection): List<Node>` dans `app/src/commonMain/kotlin/fr/julien/quievreux/droidplane2/ui/mindmap/MindMapLayoutEngine.kt` : applique `partitionFirstLevelChildren` aux `childNodes` du racine et retourne la liste partitionnée du côté demandé dans l'ordre d'affichage (tête → queue : explicites d'abord dans l'ordre documentaire, puis les non assignés équilibrés avec `rightNeeded = (unassigned.size + 1) / 2`) ; `ROOT` → liste vide. Refactorer `firstLevelChildOnSide` pour déléguer dessus (`firstOrNull()`) sans changer son comportement. Coût O(n), aucune duplication de la règle de partition (research D2, constitution VI — DRY/SRP). Vérifier : `./gradlew :app:desktopTest --tests "*.NodeNavigationTest"` toujours vert (refactor sans changement de comportement).

**Checkpoint**: accesseur ordonné en place, suite verte — l'implémentation US1 peut démarrer.

---

## Phase 3: User Story 1 - Atteindre tout enfant d'une branche depuis le racine (Priority: P1) 🎯 MVP

**Goal**: `Haut`/`Bas` au premier niveau parcourent les enfants de la même branche dans l'ordre d'affichage — racine → `Gauche` → `L1` → `Bas` → `U3` (FR-001, FR-002).

**Independent Test**: carte mixte (enfants explicites des deux côtés + enfants sans position) ; parcours racine → tête de branche → enfants suivants via `Bas`, et inverse via `Haut` (scénario A du quickstart).

### Tests for User Story 1 ⚠️ ÉCRIRE D'ABORD, VÉRIFIER L'ÉCHEC

- [X] T003 [US1] Ajouter les tests échouants du parcours dans la branche dans `app/src/commonTest/kotlin/fr/julien/quievreux/droidplane2/shortcut/NodeNavigationTest.kt` (contract `contracts/branch-iteration.md`), style Kotest existant — carte de référence « carte mixte » : enfants du racine `[L1(position=left), R1(position=right), U1, U2, U3]` → partition affichée droite = `[R1, U1, U2]`, gauche = `[L1, U3]` :
  - `Bas` depuis `L1` → `U3` (deuxième enfant affiché de la branche gauche — FR-001, SC-001) ;
  - `Haut` depuis `U3` → `L1` (nœud affiché juste au-dessus, même branche) ;
  - `Bas` depuis `R1` → `U1` (deuxième enfant de la branche droite — US1 scénario 3) ;
  - mettre à jour `downSelectsNextSibling` conformément à research D5 : restructurer sa carte avec des positions explicites (3 enfants `right`) pour conserver l'intention « suivant dans la branche » (`c2 → Bas → c3`) — la carte actuelle (3 enfants sans position → droite = `[c1, c2]`, gauche = `[c3]`) encode le saut inter-branche que la feature corrige ;
  - conserver tels quels les 4 autres tests Haut/Bas validés par l'audit D5 (`upSelectsPreviousSibling`, `upReturnsNullForFirstSibling`, `downReturnsNullForLastSibling`, `upDownReturnNullAtRoot`) ;
  - mettre à jour le commentaire d'en-tête de la classe pour référencer le contract 024 en plus du contract 023.
  - Lancer `./gradlew :app:desktopTest --tests "*.NodeNavigationTest"` et **confirmer l'échec** des nouveaux tests avant de passer à l'implémentation.

### Implementation for User Story 1

- [X] T004 [US1] Implémenter le parcours dans la branche au premier niveau dans `app/src/commonMain/kotlin/fr/julien/quievreux/droidplane2/shortcut/NodeNavigation.kt` (dépend de T002 + T003) : dans `navigateUp`/`navigateDown`, si `isRoot(selected.parentNode)` (premier niveau — research D3), la liste de parcours est `MindMapLayoutEngine.firstLevelChildrenOnSide(parent, MindMapLayoutEngine.resolveBranchDirection(selected))` (ordre d'affichage) ; sinon elle reste `parent.childNodes` (ordre documentaire = ordre d'affichage aux niveaux ≥ 2 — research D1). Indexer la liste par `id` : `Haut` → index ≤ 0 → `NavigationResult(null)`, sinon `list[index - 1]` ; `Bas` → index < 0 ou ≥ dernier → `NavigationResult(null)`, sinon `list[index + 1]`. `toggleFold` **toujours `null`** (INV-4). **Chemins inchangés** (FR-005) : racine (no-op vertical existant + horizontal 023), niveaux ≥ 2, flèches gauche/droite. Pas de changement de signature publique ; pas de changement dans `ShortcutActions.kt` ni `MainViewModel` (câblage existant suffisant).

- [X] T005 [US1] Vérifier US1 : `./gradlew :app:desktopTest --tests "*.NodeNavigationTest"` puis suite complète `./gradlew :app:desktopTest` — tous verts (nouveaux tests + non-régression).

**Checkpoint**: US1 fonctionnelle — tout enfant de premier niveau atteignable en 1 + (position dans la branche) pressions depuis le racine ; testable indépendamment via le scénario A du quickstart.

---

## Phase 4: User Story 2 - Prévisibilité en bord de branche, sans saut inter-branche (Priority: P2)

**Goal**: en tête/queue de branche, `Haut`/`Bas` laissent la sélection inchangée — pas de bouclage, aucun saut vers l'autre branche (FR-003).

**Independent Test**: carte mixte et carte mono-branche ; les pressions verticales en tête/queue laissent la sélection inchangée et la dernière pression d'une branche ne migre jamais vers l'autre (scénario B du quickstart).

**Note d'implémentation**: le comportement est inhérent à T004 (liste bornée à la branche + index hors limites → `null`) ; cette phase ajoute les tests de cas limites dédiés et la vérification — aucun code de production supplémentaire attendu (même pattern que la 023, T008/T009).

### Tests for User Story 2 ⚠️ ÉCRIRE D'ABORD (ou la non-régression du comportement)

- [X] T006 [US2] Ajouter les tests de cas limites (style Kotest) dans `app/src/commonTest/kotlin/fr/julien/quievreux/droidplane2/shortcut/NodeNavigationTest.kt` (carte mixte de T003) :
  - `Haut` depuis `L1` (tête branche gauche) → `NavigationResult(null)` — pas de bouclage vers la queue (US2 scénario 1) ;
  - `Bas` depuis `U3` (queue branche gauche) → `NavigationResult(null)` — pas de bouclage, pas de saut vers la branche droite (US2 scénario 2) ;
  - `Bas` depuis `U2` (queue branche droite) → `NavigationResult(null)` — **aucun saut vers `U3`** (branche gauche) : c'est le test clé qui échouerait sous l'ancien ordre documentaire (research D5) (US2 scénario 3, SC-002) ;
  - branche à un seul enfant de premier niveau (ex. racine + `[r1(position=right), l1(position=left)]` → droite = `[r1]`, gauche = `[l1]`) : `Haut` et `Bas` depuis `r1` et depuis `l1` → `NavigationResult(null)` (edge case « branche à un seul enfant », data-model).
  - Mêmes fichiers que T003 — séquentiel, pas de parallèle.

- [X] T007 [US2] Vérifier US2 : `./gradlew :app:desktopTest --tests "*.NodeNavigationTest"` puis suite complète `./gradlew :app:desktopTest` — tous verts. Documenter dans la commit note quels tests passaient déjà sous l'ancien comportement (no-ops tête/queue coïncidaient avec l'ordre documentaire) vs ceux qui dépendent de T004 (test de saut inter-branche).

**Checkpoint**: US1 et US2 indépendamment fonctionnelles et testables.

---

## Phase 5: Polish & Cross-Cutting Concerns

**Purpose**: aide utilisateur (FR-006), documentation, validation finale

- [X] T008 [P] Mettre à jour les 4 chaînes d'aide raccourcis dans `app/src/commonMain/kotlin/fr/julien/quievreux/droidplane2/res/AppRes.kt` (`shortcut_navigate_up` EN + FR, `shortcut_navigate_down` EN + FR, lignes ~435-436 et ~481-482) pour décrire le parcours **dans la même branche, dans l'ordre d'affichage** (FR-006, contract § « Aide raccourcis », research D7). Proposition : EN « Previous/Next node in the branch (display order) », FR « Nœud précédent/suivant de la branche (ordre d'affichage) ». Reste concis, ton existant ; formulation exacte libre si elle respecte le sens.

- [X] T009 [P] Mettre à jour `specs/021-node-keyboard-navigation/spec.md` : ajouter après la FR-004 une note de traçabilité indiquant que le premier niveau est aligné sur cette FR par la feature 024 (`specs/024-branch-iteration/spec.md`) — l'implémentation initiale parcourait l'ordre brut des frères (research D8, précédent : note de supersession 023 T011). Aucun texte de la 021 remplacé. Document uniquement.

- [X] T010 Lancer les suites complètes sur les deux cibles : `./gradlew :app:desktopTest` et `./gradlew :app:testDebugUnitTest` — 100 % verts, décompte ≥ baseline T001 + nouveaux tests 024 (211 + ~7 attendu, consigner le décompte réel — SC-004). Note flaky pré-existant : `MainViewModelTest.toggleNodeCollapse`.

- [ ] T011 Exécuter la validation manuelle du quickstart (`./gradlew :app:run`) : scénarios A à E de `specs/024-branch-iteration/quickstart.md` (parcours racine → L1 → U3 et racine → R1 → U1 → U2, bords de branche sans saut inter-branche, cohérence avec l'affichage y compris `U3` équilibré, non-régression niveau ≥ 2 / racine / branche à un enfant, textes d'aide EN/FR). Carte : `/tmp/opencode/feature-023-validation/carte-mixte.mm` (réutilisable de la 023). Cocher SC-001 → SC-003.

---

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (Phase 1)**: immédiat — lecture seule (baseline + vérification prérequis 023).
- **Foundational (Phase 2)**: dépend de T001 — **BLOQUE** US1 (T004 consomme l'accesseur de T002).
- **US1 (Phase 3)**: après Phase 2. Tests (T003, échec attendu) avant implémentation (T004 → T005).
- **US2 (Phase 4)**: après T004 (comportement inhérent à l'implémentation US1) ; tests T006 → vérif T007.
- **Polish (Phase 5)**: T008/T009 en parallèle une fois l'implémentation stabilisée ; T010 puis T011 après toutes les stories.

### Within Each User Story

- Tests écrits et en ÉCHEC avant l'implémentation (T003 avant T004 ; T006 avant vérification T007).
- T002 (accesseur moteur de layout) avant T004 (navigation) — dépendance directe.
- Tâches du même fichier `NodeNavigationTest.kt` (T003, T006) : **séquentielles** — pas de marqueur [P] entre elles.

### Parallel Opportunities

- T002 [P] peut être écrit en parallèle des tests T003 (fichiers différents) — mais l'ordre TDD impose de vérifier l'échec des tests avant de lancer T004.
- T008 [P] et T009 [P] : fichiers différents, parallélisables entre elles et avec la vérification T010.
- US1 et US2 ne peuvent PAS être pleinement parallélisées (US2 dépend du comportement de T004) — séquentiel P1 → P2.

---

## Implementation Strategy

### MVP First (User Story 1 Only)

1. T001 (baseline) — CRITICAL.
2. T002 (accesseur ordonné) ∥ T003 (tests, échec attendu) → T004 → T005.
3. **STOP and VALIDATE**: scénario A du quickstart — racine → `Gauche` → `L1` → `Bas` → `U3`.
4. Démo possible à ce stade (MVP) : `U3` atteignable depuis le racine.

### Incremental Delivery

1. Phase 1 + 2 → fondation prête.
2. US1 → testée indépendamment → MVP (parcours dans la branche).
3. US2 → testée indépendamment (bords de branche, pas de saut inter-branche).
4. Phase 5 → aide FR-006, doc 021, validation complète SC-001 → SC-004.

### Single-developer sequence (chemin critique)

```text
T001 → (T002 ∥ T003) → T004 → T005 → T006 → T007 → (T008 ∥ T009) → T010 → T011
```

---

## Notes

- [P] = fichiers différents, sans dépendance ; [Story] = traçabilité user story.
- Les tests DOIVENT échouer avant implémentation (T003) — constitution III.
- Commiter après chaque phase ou groupe logique.
- S'arrêter à tout checkpoint pour valider la story indépendamment.
- Éviter : toucher aux chemins non-premier-niveau de `NodeNavigation` (FR-005), dupliquer la logique de partition (DRY — utiliser T002), émettre un `toggleFold` depuis Haut/Bas (INV-4), modifier `ShortcutActions.kt`/`MainViewModel` (câblage existant suffisant), modifier le contract 023 (étendu, pas remplacé).