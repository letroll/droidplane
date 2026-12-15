# Feature Specification: Itération des branches depuis le racine au clavier

**Feature Branch**: `024-branch-iteration`

**Created**: 2026-12-15

**Status**: Draft

**Input**: User description: « sur la carte mixte je n'arrive pas à accéder au node U3 depuis le node racine en utilisant la flèche de gauche… J'aimerais pouvoir » — aujourd'hui `Flèche gauche` depuis le racine ne donne que le premier enfant de la branche (tête de la partition, ex. `L1`), et `Flèche bas` depuis `L1` saute sur la branche opposée (`R1`, ordre documentaire) au lieu du nœud affiché juste en dessous (`U3`). L'utilisateur veut atteindre n'importe quel enfant d'une branche depuis le racine, au clavier.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Atteindre tout enfant d'une branche depuis le racine (Priority: P1) 🎯 MVP

Un utilisateur navigue au clavier dans une carte mentale dont le racine porte plusieurs enfants par branche. Il veut pouvoir sélectionner n'importe lequel de ces enfants depuis le racine, sans pointeur : une pression horizontale amène sur le premier enfant de la branche (comportement feature 023), puis les pressions verticales `Flèche haut`/`Flèche bas` parcourent les enfants de cette branche **dans l'ordre où ils sont affichés à l'écran**.

Exemple (carte mixte : branche gauche = [`L1`, `U3`], branche droite = [`R1`, `U1`, `U2`]) : sélection sur le racine → `Flèche gauche` → `L1` → `Flèche bas` → `U3` (le nœud affiché juste en dessous dans la branche gauche).

**Why this priority**: C'est la demande explicite de l'utilisateur : sans itération verticale dans la branche, les enfants non-têtes d'une branche (ex. `U3`, deuxième enfant gauche équilibré automatiquement) sont inaccessibles depuis le racine au clavier — `Flèche bas` depuis `L1` retombe aujourd'hui sur `R1` (branche opposée) au lieu de `U3`.

**Independent Test**: Testable avec une carte mixte (enfants explicites des deux côtés + enfants sans position) : vérifier le parcours racine → tête de branche → enfants suivants via `Flèche bas`, et le parcours inverse via `Flèche haut`, sans utiliser le pointeur.

**Acceptance Scenarios**:

1. **Given** une carte dont la branche gauche contient au moins deux enfants de premier niveau (ex. `L1` explicite puis `U3` équilibré), **When** la sélection est sur le racine, l'utilisateur appuie successivement sur `Flèche gauche` puis `Flèche bas`, **Then** la sélection se déplace sur le racine → premier enfant gauche → deuxième enfant gauche (`U3`).
2. **Given** la sélection sur le deuxième enfant d'une branche (`U3`), **When** l'utilisateur appuie sur `Flèche haut`, **Then** la sélection se déplace sur le nœud affiché juste au-dessus dans la même branche (`L1`).
3. **Given** la sélection sur la tête de la branche droite (`R1`), **When** l'utilisateur appuie sur `Flèche bas`, **Then** la sélection se déplace sur le deuxième enfant affiché de la branche droite (`U1`), et non sur un enfant de la branche gauche.

---

### User Story 2 - Prévisibilité en bord de branche, sans saut inter-branche (Priority: P2)

Lorsque la sélection est sur le premier ou le dernier enfant affiché d'une branche, les pressions verticales en bord de branche ne doivent rien changer : pas de bouclage, et surtout aucun saut vers un enfant de l'autre branche. Le franchissement d'une branche à l'autre reste de la compétence du racine (feature 023).

**Why this priority**: Garantit la prévisibilité et la cohérence avec l'affichage (le saut actuel `L1` → `Bas` → `R1` traverse visuellement la carte d'une branche à l'autre) ; vérifiable indépendamment du parcours P1 avec des cartes à une ou deux branches.

**Independent Test**: Carte mixte et carte mono-branche ; vérifier que les pressions verticales en tête/queue de branche laissent la sélection inchangée, et que la dernière pression d'une branche ne migre jamais vers l'autre branche.

**Acceptance Scenarios**:

1. **Given** la sélection sur la tête d'une branche (`L1`), **When** l'utilisateur appuie sur `Flèche haut`, **Then** la sélection reste sur `L1` (pas de bouclage vers la queue).
2. **Given** la sélection sur la queue d'une branche (`U3`, branche gauche), **When** l'utilisateur appuie sur `Flèche bas`, **Then** la sélection reste sur `U3` (pas de bouclage, pas de saut vers la branche droite).
3. **Given** la sélection sur la queue de la branche droite (`U2`), **When** l'utilisateur appuie sur `Flèche bas`, **Then** la sélection reste sur `U2` (aucun saut inter-branche).

---

### Edge Cases

- **Nœuds profonds (niveau ≥ 2)** : inchangés — les frères d'un nœud de niveau ≥ 2 appartiennent tous à la même branche, l'ordre documentaire y coïncide avec l'ordre d'affichage (à vérifier en phase plan, cf. Assumptions) ; seul le premier niveau est concerné.
- **`Flèche haut`/`Flèche bas` sur le racine** : toujours no-op (hors périmètre, comportement existant préservé — feature 023).
- **Flèches gauche/droite depuis le racine** : inchangées (feature 023 : tête de la branche de la flèche, no-op si côté vide).
- **Branche à un seul enfant de premier niveau** : `Flèche haut`/`Flèche bas` depuis cet enfant = no-op (tête et queue à la fois).
- **Carte entièrement sur un seul côté** (tous les enfants d'un côté) : le parcours vertical couvre tous les enfants dans l'ordre d'affichage, soit l'ordre documentaire — aucune régression visible.
- **Enfant de premier niveau replié** : le parcourir verticalement ne le déplie pas ; le repli/dépli reste l'affaire des commandes dédiées et des flèches horizontales (comportement existant inchangé). La traversée verticale n'est pas bloquée par l'état replié des frères (comportement existant).
- **Enfants sans côté explicite (équilibrage automatique)** : inclus au parcours comme tout enfant du côté où l'affichage les place (même partition que le rendu).
- **Champ de saisie focalisé** : la navigation fléchée ne se déclenche pas (garde existante de la feature 021, préservée).

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: Sur un enfant de premier niveau du racine, `Flèche haut` et `Flèche bas` DOIVENT déplacer la sélection vers l'enfant précédent/suivant **de la même branche**, dans l'ordre d'affichage de la carte (conformément à la FR-004 de la feature 021 : « dans l'ordre d'affichage, sans bouclage »).
- **FR-002**: Tout enfant de premier niveau DOIT être atteignable depuis le racine au clavier : une pression horizontale vers le côté de la branche (tête de la branche, feature 023), puis un nombre de pressions verticales égal à sa position dans cette branche.
- **FR-003**: En tête ou en queue d'une branche, `Flèche haut`/`Flèche bas` DOIVENT laisser la sélection inchangée : pas de bouclage, et aucun saut vers un enfant de l'autre branche au premier niveau (le franchissement inter-branche reste via le racine, feature 023).
- **FR-004**: L'ordre de parcours vertical au premier niveau DOIT être dérivé de la même source de partition que le rendu de la carte (positions explicites + équilibrage automatique des enfants sans position), afin que la navigation corresponde à ce que voit l'utilisateur.
- **FR-005**: Le comportement des nœuds de niveau ≥ 2, celui du racine (horizontal selon la feature 023, vertical no-op), et la garde « champ de saisie focalisé » NE DOIVENT PAS être modifiés.
- **FR-006**: L'aide des raccourcis clavier DOIT décrire `Flèche haut`/`Flèche bas` sans ambiguïté au premier niveau (parcours dans la branche, ordre d'affichage), en anglais et en français.

### Key Entities *(include if feature involves data)*

- **Branche (côté gauche/droite)** : appartenance de chaque enfant de premier niveau à la moitié gauche ou droite de la carte, dérivée des données existantes du nœud (position) et des règles d'équilibrage de l'affichage (même partition que la feature 023) ; aucune donnée nouvelle n'est persistée.
- **Ordre de parcours vertical** : séquence des enfants de premier niveau d'une branche dans l'ordre d'affichage (tête → queue) ; entité dérivée, recalculée depuis l'arbre et les règles de partition existantes.
- **Sélection clavier** : nœud actuellement mis en évidence par la navigation au clavier.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: Sur une carte mixte (enfants explicites des deux côtés + enfants équilibrés automatiquement), 100 % des enfants de premier niveau sont atteignables depuis le racine en au plus 1 + (position dans la branche) pressions de flèche, dans les deux branches.
- **SC-002**: 0 saut inter-branche au premier niveau : 100 % des pressions verticales depuis un enfant de premier niveau restent dans sa branche ou laissent la sélection inchangée (bord de branche).
- **SC-003**: 100 % des pressions verticales sélectionnent le nœud affiché immédiatement au-dessus/au-dessous dans la même branche (cohérence avec le rendu, y compris pour les enfants équilibrés automatiquement).
- **SC-004**: Les suites de tests des features 021 et 023 restent passées à 100 % (aucune régression) et la nouvelle logique est couverte par des tests automatisés.

## Assumptions

- Cette fonctionnalité étend la feature 023 (`specs/023-cross-branch-nav/spec.md`) : la branche `024-branch-iteration` est stackée sur la branche 023 et réutilise la partition des enfants de premier niveau comme source de vérité unique des côtés et de l'ordre d'affichage.
- **Écart de conformité 021 identifié** : la FR-004 de 021 exige déjà que `Flèche haut`/`Flèche bas` sélectionnent le frère précédent/suivant « dans l'ordre d'affichage, sans bouclage », mais l'implémentation actuelle parcourt l'ordre brut (documentaire) des frères du racine. L'écart n'est visible que sur les cartes mêlant les deux côtés au premier niveau (l'ordre brut croise alors les branches, ex. `L1` → `Bas` → `R1`). Cette feature aligne l'implémentation du premier niveau sur la FR-004 de 021 — aucun texte de 021 n'est remplacé ; une note de traçabilité sur cet écart sera ajoutée à la spec 021 en phase plan/tasks.
- **Mécanisme retenu** : itération verticale dans la branche (ordre d'affichage). Alternative écartée : le « cyclage » par pressions répétées de la même flèche horizontale depuis le racine — incompatible avec la sémantique établie `Gauche` sur une branche gauche = aller vers les enfants (FR-003 de 021, sémantique Freeplane) ; le cyclage imposerait de redéfinir cette sémantique ou un état d'aperçu, hors périmètre.
- Pas de bouclage en bord de branche (FR-004 de 021 « sans bouclage » préservée).
- Au niveau ≥ 2, l'ordre documentaire est supposé identique à l'ordre d'affichage dans la branche (les enfants d'un nœud de niveau ≥ 2 appartiennent tous à la même branche) ; cette hypothèse sera vérifiée en phase plan (research) avant implémentation.
- Aucune donnée nouvelle n'est persistée : l'ordre de parcours est dérivé de l'arbre existant et des règles de partition du moteur de layout.
- Périmètre : uniquement les enfants de premier niveau et les flèches haut/bas ; la navigation au pointeur, les flèches gauche/droite et le racine sont inchangés.
- La fonctionnalité s'applique sur toutes les plateformes avec clavier (ordinateur, Android avec clavier physique), la logique de navigation étant partagée.