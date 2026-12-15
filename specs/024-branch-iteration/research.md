# Phase 0 Research: Itération des branches depuis le racine au clavier

**Branch**: `024-branch-iteration` | **Date**: 2026-12-15

Aucun point technique inconnu bloquant (`NEEDS CLARIFICATION`) : le contexte technique a été établi par la feature 023 (même logique, même partition) et par lecture directe du code existant (`NodeNavigation.kt`, `MindMapLayoutEngine.kt`, `NodeNavigationTest.kt`). Les décisions ci-dessous consolident cette analyse.

## D1 — Ordre d'affichage aux niveaux ≥ 2 = ordre documentaire (périmètre limité au 1er niveau)

- **Decision**: le parcours vertical des nœuds de niveau ≥ 2 conserve l'ordre documentaire (`parent.childNodes`) — il ne change pas. Seul le premier niveau (enfants du racine) est concerné par la feature.
- **Rationale**: vérifié dans le code — `partitionFirstLevelChildren` n'est appelée qu'une seule fois, sur `rootNode.childNodes` (`MindMapLayoutEngine.kt:106`) ; `layoutBranches` dispose les enfants **de haut en bas dans l'ordre de la liste reçue**, et sa récursion passe `child.childNodes.toList()` en ordre documentaire sans tenir compte de `POSITION` (`MindMapLayoutEngine.kt:317-320`). Par conséquent, aux niveaux ≥ 2 tous les frères partagent la même branche et l'ordre documentaire coïncide avec l'ordre d'affichage : l'hypothèse de la spec est confirmée, aucun écart de conformité 021 au-delà du premier niveau.
- **Alternatives considered**: router tout niveau vers la partition — impossible/sans objet (la partition n'existe qu'au premier niveau) et coûteux ; rejeté (YAGNI, principe V).

## D2 — Source de vérité de l'ordre de parcours : accesseur ordonné du moteur de layout

- **Decision**: ajouter au `MindMapLayoutEngine` un accesseur public ordonné — `firstLevelChildrenOnSide(root, side): List<Node>` — retournant la liste partitionnée complète du côté demandé (tête → queue = ordre d'affichage). `firstLevelChildOnSide` (023) délègue dessus (`firstOrNull()`), sans duplication.
- **Rationale**:
  - `partitionFirstLevelChildren` est la règle exacte de l'affichage (positions explicites puis équilibrage `rightNeeded = (n+1)/2`) — `MindMapLayoutEngine.kt:208-231` ; la liste retournée est exactement l'ordre visuel de la branche (explicites d'abord dans l'ordre documentaire, puis les non assignés équilibrés).
  - C'est l'extension naturelle de l'INV-1 de la 023 (cohérence rendu/navigation, source de vérité unique) : la navigation verticale selectionne « le nœud affiché juste au-dessus/au-dessous » (FR-004, SC-003).
  - Coût O(n) par pression (n = enfants du racine), identique à la navigation racine de la 023.
- **Alternatives considered**:
  1. Filtrer `childNodes` en ordre documentaire via `resolveBranchDirection(enfant) == side` — O(n²) et l'ordre peut diverger de l'affichage quand enfants explicites et non assignés se mélangent sur le même côté (même raisonnement que D2 de la 023) ; rejeté.
  2. Dupliquer la logique de partition dans `NodeNavigation` — risque de désynchronisation rendu/navigation (classe de bug `keyboard-nav-arrows-inverted`) ; rejeté (DRY/SRP, principe VI).

## D3 — Détection du « premier niveau » dans navigateUp/navigateDown

- **Decision**: dans `navigateUp`/`navigateDown`, si `selected.parentNode` est le racine (`isRoot(parent)` — déjà disponible dans `NodeNavigation`), la liste de parcours est `firstLevelChildrenOnSide(parent, côté de selected)` ; sinon (niveau ≥ 2), la liste reste `parent.childNodes` (ordre documentaire = ordre d'affichage, D1). Le côté de `selected` est résolu par `resolveBranchDirection` (source de vérité existante).
- **Rationale**: la partition n'est définie que pour les enfants du racine ; « premier niveau » ⇔ « parent = racine ». Aucune signature publique ne change (`navigate(selected, direction, isCollapsed)` conserve sa forme — le repli n'entre pas dans le parcours vertical, D4).
- **Alternatives considered**: `resolveBranchDirection(selected) != ROOT` seul — ne distingue pas un enfant de premier niveau d'un nœud profond ; rejeté. Paramétrage externe de l'ordre (injection) — sur-conception pour un seul appelant ; rejeté (principe V).

## D4 — Bords de branche, bouclage et état replié

- **Decision**: en tête de branche, `Haut` = no-op ; en queue, `Bas` = no-op ; jamais de bouclage ni de saut vers l'autre branche (FR-003, SC-002). L'état replié des frères ne bloque pas la traversée verticale (comportement existant — `navigateUp`/`navigateDown` n'ont jamais consulté `isCollapsed`) et le parcours vertical n'émet jamais de `toggleFold`.
- **Rationale**: FR-004 de la 021 (« sans bouclage ») et edge case de la spec (« la traversée verticale n'est pas bloquée par l'état replié des frères — comportement existant ») ; le franchissement inter-branche reste de la compétence du racine (023).
- **Alternatives considered**: bouclage tête ↔ queue — rejeté (contredit 021 FR-004) ; enchaînement de branche en branche (gauche → droite) — rejeté (FR-003 : le franchissement passe par le racine, 2 pressions, 023).

## D5 — Mise à jour des tests Haut/Bas existants

- **Decision**: auditer les 5 tests Haut/Bas existants de `NodeNavigationTest` face à la partition ; mettre à jour `downSelectsNextSibling`, les quatre autres restent validaux (résultat inchangé). Précédent : T004 de la 023 (tests racine mis à jour avec commentaire de traçabilité).
- **Rationale** (cartes et partitions vérifiées une par une) :
  - `upSelectsPreviousSibling` — racine + [c1, c2, c3] sans position → droite = [c1, c2], gauche = [c3] ; `c2 → Haut → c1` : identique dans les deux ordres. **Conservé.**
  - `upReturnsNullForFirstSibling` — [c1, c2] → droite = [c1], gauche = [c2] ; `c1 → Haut → null` (tête de droite). **Conservé.**
  - `downSelectsNextSibling` — [c1, c2, c3] → droite = [c1, c2], gauche = [c3] ; `c2 → Bas → c3` encode le saut inter-branche que la feature corrige : `c2` est la queue de la branche droite, le résultat devient `null`. **À mettre à jour** (restructurer la carte avec des positions explicites pour conserver l'intention « suivant dans la branche », et/additionner un test de queue de branche → no-op sans saut).
  - `downReturnsNullForLastSibling` — [c1, c2] → droite = [c1], gauche = [c2] ; `c2 → Bas → null` (c2 seule à gauche, tête et queue). **Conservé.**
  - `upDownReturnNullAtRoot` — inchangé (racine hors périmètre vertical). **Conservé.**
- **Alternatives considered**: réécrire toute la section Haut/Bas — rejeté (la majorité des tests restent validaux ; minimalisme, principe V).

## D6 — Framework de test

- **Decision**: **Kotest** (`KStringSpec`, matchers), même fichier `NodeNavigationTest.kt` ; cibles `:app:desktopTest` + `:app:testDebugUnitTest` (baseline post-023 : 211 tests par cible).
- **Rationale**: constitution III (clause Kotest couvrant la logique de navigation `:app`, confirmation mainteneur 2026-12-15 — D6 de la 023) ; le fichier est déjà migré vers Kotest par la 023 (T004).
- **Alternatives considered**: aucune — cadre établi par la 023.

## D7 — Textes d'aide (FR-006)

- **Decision**: mettre à jour les 4 chaînes `shortcut_navigate_up` / `shortcut_navigate_down` (EN + FR, `AppRes.kt`) pour décrire le parcours **dans la même branche, dans l'ordre d'affichage** — formulation exacte figée en phase tasks. Proposition : EN « Previous/Next node in the branch (display order) », FR « Nœud précédent/suivant de la branche (ordre d'affichage) ».
- **Rationale**: la spec exige que l'aide décrit `Haut`/`Bas` sans ambiguïté au premier niveau ; la formulation « dans la branche » reste exacte aussi au niveau ≥ 2 (les frères y partagent tous la même branche, D1). Les chaînes actuelles (« Previous/Next sibling », « Frère précédent/suivant ») sont trop ambiguës : elles laissent croire au parcours documentaire brut.
- **Alternatives considered**: aide contextuelle dynamique selon le niveau du nœud sélectionné — rejetée (hors périmètre, complexité inutile pour une aide statique de référence ; même rejet que D7 de la 023).

## D8 — Note de traçabilité dans la spec 021

- **Decision**: ajouter après la FR-004 de `specs/021-node-keyboard-navigation/spec.md` une note indiquant que le premier niveau est aligné sur cette FR par la feature 024 (l'implémentation initiale parcourait l'ordre brut des frères). Aucun texte de la 021 n'est remplacé.
- **Rationale**: exigence de la spec 024 (Assumptions) ; précédent : note de supersession ajoutée à la 021 par la 023 (T011).
- **Alternatives considered**: aucune — périmètre documentaire fixé par la spec.

## Dépendance d'application

La branche `024-branch-iteration` est **stackée sur `023-cross-branch-nav`** (`3ae78a9`) : elle réutilise `firstLevelChildOnSide`, `resolveBranchDirection`, `isRoot` et le contract `keyboard-navigation.md` de la 023. La 024 ne doit pas être mergée avant la 023 (ou doit l'inclure). La validation manuelle T013 de la 023 (en cours) reste valable sur cette branche — code applicatif inchangé à ce stade.