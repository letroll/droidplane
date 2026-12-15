# Feature Specification: Navigation et édition des nœuds au clavier

**Feature Branch**: `021-node-keyboard-navigation`

**Created**: 2026-11-29

**Status**: Draft

**Input**: User description: "l'utilisateur doit pouvoir ce déplacer dans les nodes au clavier comme dans freeplane. De même la touche f2 permet d'éditer le titre du node en cours, l'ajout ou le démarrage de l'édition amène la saisie du titre en focus, à la fin de celui-ci. Les boutons des dialogues doivent être aussi navigable et un click sur échape le ferme s'il est fermable. Enfin dans l'édition d'un node shift+entrer permet de saisie à la ligne et un entrer de valider l'ajout ou l'édition du node."

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Navigation entre nœuds au clavier (Priority: P1) 🎯 MVP

Un utilisateur navigue dans l'arborescence d'une carte mentale uniquement au clavier, comme dans Freeplane, sans utiliser le pointeur. Les touches fléchées déplacent la sélection entre le parent, les enfants et les frères/sœurs, en respectant l'état replié/déplié.

**Why this priority**: Sans navigation au clavier, l'édition clavier reste incomplète : l'utilisateur doit revenir au pointeur pour changer de nœud. C'est le socle de l'expérience Freeplane.

**Independent Test**: Ouvrir une carte à plusieurs niveaux, sélectionner la racine, puis naviguer avec les flèches jusqu'à un nœud profond et revenir, sans utiliser le pointeur.

**Acceptance Scenarios**:

1. **Given** un nœud sélectionné disposant d'enfants dépliés, **When** l'utilisateur appuie sur `Flèche droite`, **Then** le premier enfant est sélectionné (ou le nœud est déplié s'il était replié).
2. **Given** un nœud enfant sélectionné, **When** l'utilisateur appuie sur `Flèche gauche`, **Then** le parent est sélectionné (ou le nœud est replié s'il était déplié avec des enfants).
3. **Given** un nœud sélectionné, **When** l'utilisateur appuie sur `Flèche haut` ou `Flèche bas`, **Then** le frère précédent ou suivant est sélectionné, en respectant l'ordre d'affichage.
4. **Given** le dernier frère sélectionné, **When** l'utilisateur appuie sur `Flèche bas`, **Then** la sélection ne change pas (pas de bouclage).
5. **Given** un nœud replié, **When** l'utilisateur navigue avec les flèches, **Then** ses descendants ne sont pas sélectionnables tant qu'il reste replié.

---

### User Story 2 - Édition du titre au clavier avec focus et validation (Priority: P1)

Un utilisateur édite le titre d'un nœud (ajout d'un enfant ou édition d'un nœud existant) au clavier. La saisie du titre prend le focus automatiquement, le curseur est placé à la fin du texte existant, `Entrée` valide l'ajout/édition et `Maj+Entrée` insère un retour à la ligne dans le titre.

**Why this priority**: L'édition du titre est l'action la plus fréquente ; l'absence de focus automatique et de validation par `Entrée` bloque le flux clavier complet.

**Independent Test**: Ajouter un nœud enfant avec `Tab`, taper un titre multi-ligne avec `Maj+Entrée`, puis valider avec `Entrée` ; vérifier que le nœud est créé avec le titre attendu.

**Acceptance Scenarios**:

1. **Given** un nœud sélectionné, **When** l'utilisateur appuie sur `F2`, **Then** l'édition du titre du nœud démarre et le champ de saisie prend le focus avec le curseur à la fin du texte existant.
2. **Given** un nœud sélectionné, **When** l'utilisateur appuie sur `Tab` ou `Insert`, **Then** la création d'un nœud enfant démarre et le champ de saisie du titre prend le focus (vide) prêt à recevoir la saisie.
3. **Given** le champ de saisie du titre est focalisé, **When** l'utilisateur appuie sur `Maj+Entrée`, **Then** un retour à la ligne est inséré dans le titre sans valider.
4. **Given** le champ de saisie du titre est focalisé, **When** l'utilisateur appuie sur `Entrée` (sans `Maj`), **Then** l'ajout ou l'édition est validé et le nœud est créé/mis à jour.
5. **Given** le champ de saisie du titre est vide, **When** l'utilisateur appuie sur `Entrée`, **Then** l'ajout/édition est annulé (pas de nœud vide créé), comme le comportement existant.
6. **Given** le champ de saisie du titre est focalisé, **When** l'utilisateur appuie sur `Échap`, **Then** l'édition est annulée sans modification.

---

### User Story 3 - Navigation clavier dans les dialogues (Priority: P2)

Un utilisateur navigue entre les boutons et champs d'un dialogue avec le clavier (`Tab`, flèches selon le composant) et ferme le dialogue avec `Échap` lorsqu'il est fermable, sans utiliser le pointeur.

**Why this priority**: Complète l'expérience clavier : les dialogues sont le dernier point de friction qui force l'usage du pointeur.

**Independent Test**: Ouvrir le dialogue de suppression, naviguer au clavier jusqu'au bouton « Annuler », puis rouvrir et fermer avec `Échap`.

**Acceptance Scenarios**:

1. **Given** un dialogue modal ouvert avec plusieurs boutons, **When** l'utilisateur appuie sur `Tab`, **Then** le focus passe au bouton/champ suivant selon l'ordre de tabulation naturel.
2. **Given** un dialogue fermable, **When** l'utilisateur appuie sur `Échap`, **Then** le dialogue se ferme en honorant son callback d'annulation.
3. **Given** un dialogue non fermable (ex. dialogue bloquant), **When** l'utilisateur appuie sur `Échap`, **Then** rien ne se passe.
4. **Given** un dialogue avec un bouton par défaut, **When** l'utilisateur appuie sur `Entrée`, **Then** le bouton par défaut est activé (validation).

---

### Edge Cases

- **Nœud racine**: la navigation `Flèche gauche` depuis la racine ne fait rien (pas de parent).
- **Nœud sans frère**: `Flèche haut`/`bas` ne fait rien.
- **Nœud replié avec focus enfant impossible**: la sélection reste sur le nœud replié.
- **Titre multi-ligne**: `Maj+Entrée` insère un retour à la ligne ; le titre peut contenir des sauts de ligne.
- **Saisie vide puis `Entrée`**: annulation, pas de création de nœud vide.
- **Composition IME en cours**: `Entrée` ne valide pas tant que la composition n'est pas terminée.
- **Dialogue non fermable**: `Échap` sans effet.
- **Focus initial**: lors de l'ouverture d'un dialogue, le focus est placé sur le premier champ/bouton pertinent.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: Le système DOIT permettre de déplacer la sélection entre nœuds avec les touches fléchées (`Haut`, `Bas`, `Gauche`, `Droite`), à l'identique de la navigation Freeplane, lorsqu'une carte est chargée et qu'aucun champ de saisie n'a le focus.
- **FR-002**: Sur le racine et sur les nœuds d'une branche droite du racine, `Flèche droite` DOIT sélectionner le premier enfant déplié du nœud courant, ou déplier le nœud s'il est replié avec des enfants. Sur les nœuds d'une branche gauche du racine, `Flèche droite` DOIT sélectionner le parent.
- **FR-003**: Sur le racine et sur les nœuds d'une branche droite du racine, `Flèche gauche` DOIT sélectionner le parent du nœud courant, ou replier le nœud s'il est déplié avec des enfants. Sur les nœuds d'une branche gauche du racine, `Flèche gauche` DOIT sélectionner le premier enfant déplié du nœud courant, ou déplier le nœud s'il est replié avec des enfants.

> **Note de supplantation (feature 023, 2026-12-15)** : les clauses « Sur le racine … » de FR-002/FR-003 sont supplantées pour le racine par la feature 023 (`specs/023-cross-branch-nav/spec.md`, FR-002/FR-003) : depuis le racine déplié, `Flèche droite` sélectionne le premier enfant de la branche droite et `Flèche gauche` le premier enfant de la branche gauche (ordre d'affichage, cohérent avec le rendu) ; un côté vide laisse la sélection inchangée ; racine replié, comportement de dépliage existant préservé. Le comportement des nœuds non-racines défini par FR-002/FR-003 (y compris l'inversion des branches gauches) reste inchangé.
- **FR-004**: `Flèche haut` et `Flèche bas` DOIVENT sélectionner le frère précédent/suivant dans l'ordre d'affichage, sans bouclage.

> **Note de traçabilité (feature 024, 2026-12-15)** : au premier niveau (enfants du racine), le parcours `Haut`/`Bas` est aligné sur cette FR par la feature 024 (`specs/024-branch-iteration/spec.md`, FR-001) : l'implémentation initiale parcourait l'ordre brut des frères (`parent.childNodes`), ce qui pouvait sauter d'une branche à l'autre quand la partition d'affichage (positions explicites + équilibrage) diffère de l'ordre documentaire. Le parcours utilise désormais la liste partitionnée du côté du nœud sélectionné — le même ordre que le rendu. Aux niveaux ≥ 2, l'ordre documentaire coïncide avec l'ordre d'affichage : comportement inchangé.
- **FR-005**: La navigation fléchée NE DOIT PAS traverser les descendants d'un nœud replié.
- **FR-006**: `F2` DOIT démarrer l'édition du titre du nœud sélectionné (champ de saisie focalisé, curseur à la fin du texte existant).
- **FR-007**: Le démarrage d'un ajout de nœud enfant (`Tab`/`Insert`) ou d'une édition (`F2`) DOIT placer le focus sur le champ de saisie du titre, curseur à la fin du texte existant (ou vide pour un nouveau nœud).
- **FR-008**: Dans le champ de saisie du titre, `Maj+Entrée` DOIT insérer un retour à la ligne sans valider.
- **FR-009**: Dans le champ de saisie du titre, `Entrée` (sans `Maj`) DOIT valider l'ajout ou l'édition et créer/mettre à jour le nœud.
- **FR-010**: Si le titre est vide lors de la validation par `Entrée`, l'ajout/édition DOIT être annulé (pas de nœud vide), conformément au comportement existant.
- **FR-011**: `Échap` dans le champ de saisie du titre DOIT annuler l'édition sans modification.
- **FR-012**: Les dialogues modaux DOIVENT être navigables au clavier (`Tab` entre champs/boutons selon l'ordre naturel).
- **FR-013**: `Échap` DOIT fermer un dialogue fermable en honorant son callback d'annulation/fermeture.
- **FR-014**: `Échap` NE DOIT RIEN faire sur un dialogue non fermable.
- **FR-015**: `Entrée` DOIT activer le bouton par défaut d'un dialogue lorsqu'il en a un.
- **FR-016**: La navigation fléchée et l'édition de titre NE DOIVENT PAS se déclencher lorsqu'un champ de saisie a le focus (sauf le champ de titre en cours d'édition pour `Maj+Entrée`/`Entrée`/`Échap`).
- **FR-017**: La navigation au clavier NE DOIT marquer la carte comme modifiée que si l'action sous-jacente le fait déjà.
- **FR-018**: Les touches non mappées DOIVENT conserver leur comportement par défaut.

### Key Entities

- **Nœud sélectionné** : le nœud courant sur lequel portent la navigation et l'édition.
- **Champ de titre** : champ de saisie inline ou dans l'inspecteur utilisé pour éditer le titre d'un nœud.
- **Dialogue modal** : fenêtre superposée avec champs et boutons, navigable au clavier.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: Un utilisateur peut naviguer jusqu'à un nœud à 3 niveaux de profondeur et en revenir sans utiliser le pointeur.
- **SC-002**: L'édition d'un titre (ajout ou modification) peut être complétée entièrement au clavier, y compris les titres multi-lignes.
- **SC-003**: 100 % des dialogues fermables se ferment avec `Échap`.
- **SC-004**: Le focus est placé sur le champ de titre dans les 100 ms suivant le démarrage d'un ajout ou d'une édition.
- **SC-005**: Aucune régression des interactions pointeur/tactile existantes.

## Assumptions

- La navigation au clavier s'appuie sur les structures d'arbre déjà présentes (parent, enfants, ordre d'affichage).
- L'édition du titre peut être inline (sur le canevas) ou dans l'inspecteur existant ; le focus automatique s'applique dans les deux cas.
- Les dialogues utilisent les composants Compose standard, qui fournissent déjà la navigation `Tab` ; `Échap` est géré explicitement.
- `Maj+Entrée` pour le retour à la ligne suppose que le champ de saisie supporte le multi-ligne (contrainte connue).
- Cette fonctionnalité complète la précédente (020) sans la remplacer : les raccourcis existants restent valides.
