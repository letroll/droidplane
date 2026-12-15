# Feature Specification: Traversée des branches via le racine au clavier

**Feature Branch**: `023-cross-branch-nav`

**Created**: 2026-12-15

**Status**: Draft

**Input**: User description: "concernant le déplacement dans les nodes au clavier, lorsqu'étant sur un enfant du node racine, il doit être possible de passer au node racine avec les flèches puis à un enfant sur une branche oposé"

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Traverser d'une branche à l'autre via le racine (Priority: P1) 🎯 MVP

Un utilisateur navigue au clavier dans une carte mentale dont le racine porte des enfants sur les deux branches (gauche et droite). Étant sur un enfant de l'une des branches, il veut pouvoir revenir au racine d'un seul appui de flèche, puis atteindre d'un second appui un enfant de la branche opposée, sans jamais utiliser le pointeur.

Exemple : sélection sur un enfant de la branche gauche → `Flèche droite` amène la sélection sur le racine → `Flèche droite` amène la sélection sur le premier enfant de la branche droite. Symétriquement depuis un enfant de la branche droite avec `Flèche gauche`.

**Why this priority**: C'est le cœur de la demande : sans ce parcours, l'utilisateur ne peut pas atteindre fiablement la branche opposée au clavier. Une fois au racine, la flèche actuelle peut retomber sur un enfant de la même branche d'origine (premier enfant dans l'ordre brut de la carte), forçant des allers-retours.

**Independent Test**: Testable avec une carte comportant au moins un enfant de chaque branche : vérifier les deux parcours (gauche → racine → droite et droite → racine → gauche) en deux appuis chacun.

**Acceptance Scenarios**:

1. **Given** une carte dont le racine a des enfants sur les deux branches, **When** la sélection est sur un enfant de la branche gauche et l'utilisateur appuie sur `Flèche droite`, **Then** la sélection se déplace sur le racine.
2. **Given** la sélection sur le racine (issue du scénario précédent), **When** l'utilisateur appuie de nouveau sur `Flèche droite`, **Then** la sélection se déplace sur le premier enfant de la branche droite.
3. **Given** une carte dont le racine a des enfants sur les deux branches, **When** la sélection est sur un enfant de la branche droite et l'utilisateur appuie successivement sur `Flèche gauche`, **Then** la première pression amène la sélection sur le racine, la seconde sur le premier enfant de la branche gauche.

---

### User Story 2 - Comportement prévisible quand la branche cible est vide (Priority: P2)

Lorsque le racine n'a aucun enfant du côté indiqué par la flèche pressée (par exemple tous les enfants sont à droite et l'utilisateur, sélection sur le racine, appuie sur `Flèche gauche`), la sélection ne doit pas bouger : l'utilisateur reste sur le racine, sans effet de bord ni déplacement vers l'autre branche.

**Why this priority**: Garantit la prévisibilité de la navigation et évite les déplacements surprises ; vérifiable indépendamment du parcours P1 avec une carte à une seule branche.

**Independent Test**: Carte dont le racine n'a que des enfants d'une seule branche (et carte sans enfant) ; vérifier que la flèche vers le côté vide laisse la sélection sur le racine.

**Acceptance Scenarios**:

1. **Given** un racine dont tous les enfants sont sur la branche droite, **When** la sélection est sur le racine et l'utilisateur appuie sur `Flèche gauche`, **Then** la sélection reste sur le racine.
2. **Given** un racine sans aucun enfant, **When** l'utilisateur appuie sur `Flèche gauche` ou `Flèche droite`, **Then** la sélection reste sur le racine.

---

### Edge Cases

- **Enfants sans côté explicite (équilibrage automatique)** : un enfant de premier niveau sans position attribuée est rangé à gauche ou à droite par les règles d'équilibrage existantes de l'affichage ; la navigation doit le considérer du côté où il est effectivement affiché.
- **Ordre des enfants d'une même branche** : le « premier enfant » d'une branche est le premier dans l'ordre d'affichage de la carte parmi les enfants de ce côté — celui qui apparaît en premier à l'écran dans cette branche (tête de la liste partitionnée par le moteur de layout, cf. research D2).
- **Enfant de premier niveau replié** : le sélectionner ne le déplie pas ; le dépliage reste l'affaire des commandes dédiées (comportement existant inchangé).
- **Racine replié** : le comportement de repli/dépli existant du racine n'est pas modifié par cette fonctionnalité.
- **Nœuds profonds (niveau ≥ 2)** : inchangés — seuls le racine et la marche enfant → racine sont concernés.
- **`Flèche haut`/`Flèche bas` sur le racine** : hors périmètre, comportement existant conservé.
- **Champ de saisie focalisé** : la navigation fléchée ne se déclenche pas (garde existante de la feature 021, préservée).

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: Lorsque la sélection est sur un enfant de premier niveau du racine, une seule pression de flèche DOIT déplacer la sélection sur le racine : `Flèche droite` depuis un enfant de la branche gauche, `Flèche gauche` depuis un enfant de la branche droite.
- **FR-002**: Lorsque la sélection est sur le racine, `Flèche droite` DOIT sélectionner le premier enfant de la branche droite et `Flèche gauche` DOIT sélectionner le premier enfant de la branche gauche, dans l'ordre d'affichage de la carte (tête de la liste partitionnée par le moteur de layout, cf. research D2).
- **FR-003**: Si le racine n'a aucun enfant du côté indiqué par la flèche pressée, la pression DOIT laisser la sélection inchangée (reste sur le racine), sans effet de bord.
- **FR-004**: Le côté (gauche/droite) de chaque enfant de premier niveau DOIT être déterminé de façon identique à l'affichage de la carte (positions explicites des nœuds + équilibrage automatique des enfants sans position), afin que la navigation corresponde à ce que voit l'utilisateur.
- **FR-005**: La navigation des nœuds autres que le racine (descendants de niveau ≥ 2) NE DOIT PAS être modifiée : le comportement établi par la navigation clavier existante (feature 021) et sa sensibilité au côté (correctif du bug `keyboard-nav-arrows-inverted`) est préservé.
- **FR-006**: L'aide des raccourcis clavier DOIT décrire le comportement des flèches gauche/droite sur le racine (premier enfant de la branche droite / de la branche gauche selon la flèche).

### Key Entities *(include if feature involves data)*

- **Carte mentale (arborescence)** : ensemble hiérarchique de nœuds ; le racine est le nœud sans parent.
- **Branche (côté gauche/droite)** : appartenance de chaque enfant de premier niveau à la moitié gauche ou droite de la carte, dérivée des données existantes du nœud (position) et des règles d'équilibrage de l'affichage ; aucune donnée nouvelle n'est persistée.
- **Sélection clavier** : nœud actuellement mis en évidence par la navigation au clavier.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: Sur une carte avec des enfants des deux branches, le parcours complet « enfant → racine → enfant de la branche opposée » s'effectue en exactement 2 pressions de flèche dans 100 % des essais, dans les deux sens (gauche → droite et droite → gauche).
- **SC-002**: Sur une carte sans enfant du côté ciblé, 100 % des pressions de flèche depuis le racine laissent la sélection inchangée (aucun déplacement inattendu).
- **SC-003**: Le nœud sélectionné après une pression de flèche depuis le racine appartient toujours à la branche indiquée par la flèche (100 % de correspondance avec l'affichage, y compris pour les enfants équilibrés automatiquement).
- **SC-004**: La suite de tests de navigation clavier existante reste passée à 100 % (aucune régression) et la nouvelle logique est couverte par des tests automatisés.

## Assumptions

- Cette fonctionnalité étend la feature 021 (`specs/021-node-keyboard-navigation/spec.md`) et présuppose le correctif du bug `keyboard-nav-arrows-inverted` (flèches sensibles au côté), déjà appliqué dans l'arborescence de travail.
- Les FR-002/FR-003 de la spec 021 (comportement du racine : premier enfant dans l'ordre brut ; `Flèche gauche` sans effet sur le racine) sont remplacées, pour le racine, par les FR-002/FR-003 de cette spécification.
- « Premier enfant d'une branche » = premier dans l'ordre d'affichage de la carte parmi les enfants de ce côté (tête de la liste partitionnée par le moteur de layout, cf. research D2).
- Sémantique Freeplane conservée : pas de repli vers la branche opposée lorsque le côté ciblé est vide (la sélection reste sur le racine).
- Aucune donnée nouvelle n'est persistée : le côté des enfants de premier niveau est dérivé des attributs existants et des règles d'équilibrage existantes de l'affichage.
- Périmètre : uniquement les flèches gauche/droite, le racine et les enfants de premier niveau ; `Flèche haut`/`bas`, la navigation au pointeur et les nœuds profonds sont inchangés.
- La fonctionnalité s'applique sur toutes les plateformes avec clavier (ordinateur, Android avec clavier physique), la logique de navigation étant partagée.