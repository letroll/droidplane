# Feature Specification: Raccourcis clavier compatibles Freeplane

**Feature Branch**: `020-freeplane-keyboard-shortcuts`

**Created**: 2026-11-29

**Status**: Draft

**Input**: User description: "j'aimerai à présent que tu reprends les raccourcis clavier du logiciel freeplane pour les associer aux actions déjà possible dans droidplane"

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Édition des nœuds au clavier avec les réflexes Freeplane (Priority: P1) 🎯 MVP

Un utilisateur habitué à Freeplane ouvre une carte mentale sur un appareil équipé d'un clavier physique (ordinateur de bureau ou tablette/Chromebook Android) et souhaite créer, modifier, plier et supprimer des nœuds sans quitter le clavier, en utilisant exactement les mêmes touches que dans Freeplane.

**Why this priority**: C'est le cœur de la demande : retrouver les gestes d'édition les plus fréquents (ajouter un enfant, éditer, supprimer, plier, annuler, suivre un lien) sans réapprendre un nouveau schéma de raccourcis. Sans cela, la fonctionnalité n'apporte aucune valeur.

**Independent Test**: Ouvrir une carte mentale, sélectionner un nœud, puis exécuter successivement `Tab`, `F2`, `Échap`, `Espace`, `Ctrl+Entrée`, `Ctrl+Z` et `Suppr` en vérifiant à chaque fois que l'action attendue se produit, sans utiliser la souris ni l'écran tactile.

**Acceptance Scenarios**:

1. **Given** un nœud sélectionné dans une carte ouverte, **When** l'utilisateur appuie sur `Tab` ou `Insert`, **Then** le flux existant de création d'un nœud enfant s'ouvre pour ce nœud.
2. **Given** un nœud sélectionné, **When** l'utilisateur appuie sur `F2`, **Then** l'inspecteur de propriétés du nœud s'ouvre sur l'onglet de contenu.
3. **Given** un nœud sélectionné disposant d'enfants, **When** l'utilisateur appuie sur `Espace`, **Then** le nœud est replié s'il était déplié, ou déplié s'il était replié.
4. **Given** un nœud sélectionné disposant d'un lien, **When** l'utilisateur appuie sur `Ctrl+Entrée`, **Then** le lien est ouvert selon le comportement existant (lien interne, fichier relatif ou URL).
5. **Given** un nœud non racine sélectionné, **When** l'utilisateur appuie sur `Suppr`, **Then** la boîte de confirmation de suppression existante s'affiche avant toute suppression.
6. **Given** une suppression vient d'être effectuée, **When** l'utilisateur appuie sur `Ctrl+Z`, **Then** la suppression est annulée comme via l'action « Annuler » existante.

---

### User Story 2 - Fichiers et recherche pilotés au clavier (Priority: P2)

Un utilisateur travaillant au clavier souhaite enchaîner les opérations de haut niveau — créer une carte, ouvrir un fichier, enregistrer, rechercher du texte et passer d'un résultat à l'autre — sans revenir à la barre d'outils ni au menu.

**Why this priority**: Ces raccourcis sont universels dans Freeplane et dans la plupart des applications de bureau ; ils complètent l'édition et évitent les allers-retours entre clavier et pointeur. Ils ne bloquent toutefois pas l'usage quotidien de la carte, d'où la priorité P2.

**Independent Test**: Depuis une carte ouverte, exécuter `Ctrl+F`, saisir une requête, valider avec `Ctrl+G` puis `Ctrl+Maj+G`, quitter la recherche avec `Échap`, puis vérifier `Ctrl+N`, `Ctrl+O` et `Ctrl+S` en confirmant que chaque action correspond exactement à son équivalent de la barre supérieure.

**Acceptance Scenarios**:

1. **Given** une carte ouverte, **When** l'utilisateur appuie sur `Ctrl+F`, **Then** le champ de recherche existant est activé et prêt à recevoir la saisie.
2. **Given** une recherche active avec plusieurs résultats, **When** l'utilisateur appuie sur `Ctrl+G`, **Then** le résultat suivant est sélectionné ; `Ctrl+Maj+G` sélectionne le résultat précédent.
3. **Given** une recherche active, **When** l'utilisateur appuie sur `Échap`, **Then** la recherche est quittée et le focus revient à la carte.
4. **Given** une carte ouverte, **When** l'utilisateur appuie sur `Ctrl+N`, `Ctrl+O` ou `Ctrl+S`, **Then** les actions « Nouvelle carte », « Ouvrir » et « Enregistrer » se déclenchent avec leurs garde-fous existants (confirmation d'écrasement, choix du fichier, modifications non enregistrées).

---

### User Story 3 - Navigation, zoom, copie et découverte des raccourcis (Priority: P3)

Un utilisateur souhaite se déplacer dans la hiérarchie, ajuster le zoom, copier le texte d'un nœud et consulter la liste des raccourcis disponibles, toujours avec les touches Freeplane, y compris sur macOS où la touche `Cmd` remplace `Ctrl`.

**Why this priority**: Ces raccourcis améliorent le confort et la parité avec Freeplane, mais l'application reste pleinement utilisable sans eux. La référence des raccourcis rend la fonctionnalité découvrable et évite que les utilisateurs doivent deviner les touches.

**Independent Test**: Naviguer dans une branche avec `Alt+Gauche`, zoomer avec `Alt+Haut` puis `Alt+Bas`, copier un nœud avec `Ctrl+C`, et ouvrir la référence des raccourcis depuis l'aide de l'application pour vérifier que chaque touche annoncée produit bien l'action décrite.

**Acceptance Scenarios**:

1. **Given** un utilisateur ayant navigué dans un nœud enfant, **When** il appuie sur `Alt+Gauche`, **Then** il remonte d'un niveau, comme avec le bouton retour existant.
2. **Given** la carte affichée, **When** l'utilisateur appuie sur `Alt+Haut` ou `Alt+Bas`, **Then** le zoom de la carte augmente ou diminue dans les limites déjà autorisées par le pincement.
3. **Given** un nœud sélectionné, **When** l'utilisateur appuie sur `Ctrl+C`, **Then** le texte du nœud est copié dans le presse-papiers de la plateforme.
4. **Given** un utilisateur sur macOS, **When** il utilise `Cmd` à la place de `Ctrl` sur n'importe quel raccourci `Ctrl`, **Then** l'action se déclenche de la même manière.
5. **Given** l'écran principal, **When** l'utilisateur ouvre l'aide, **Then** une référence listant tous les raccourcis actifs et l'action associée est accessible.

---

### Edge Cases

- **Saisie de texte active** (champ de recherche, inspecteur de nœud, dialogue d'ajout, éditeur de texte riche) : aucune touche simple (`Tab`, `Suppr`, `Espace`, `F2`) ne doit déclencher une action de carte ; la saisie et les comportements natifs du champ (déplacement du focus, suppression de caractères) restent prioritaires.
- **Dialogue modal ouvert** : les raccourcis d'édition de la carte sont suspendus ; `Échap` ferme le dialogue selon les règles existantes du dialogue, sans modifier la carte.
- **Aucune carte chargée** (écran de démarrage ou liste des fichiers récents) : les raccourcis d'édition et de navigation sont sans effet ; seuls les raccourcis globaux pertinents (ouverture, nouvelle carte, aide) restent disponibles.
- **Aucun nœud sélectionné** : les actions nécessitant une sélection (édition, suppression, pliage, ouverture de lien) sont sans effet ; l'ajout d'enfant cible le nœud actuellement affiché, comme le bouton d'action existant.
- **Nœud racine sélectionné** : `Suppr` est sans effet (la racine ne peut pas être supprimée), tandis que `F2`, `Espace` et `Tab` restent disponibles.
- **Nœud sans lien** : `Ctrl+Entrée` ne produit aucune erreur et aucune navigation.
- **Aucune suppression annulable** : `Ctrl+Z` ne produit ni erreur ni message ; il ne fait rien.
- **Recherche vide ou sans résultat** : `Ctrl+G` et `Ctrl+Maj+G` sont sans effet.
- **Répétition automatique de touche** (maintien d'une touche) : les actions destructives ou ouvrant un dialogue (suppression, édition, ajout) ne doivent pas se répéter à chaque répétition de la touche.
- **Composition IME en cours** : les raccourcis sont ignorés tant que la composition n'est pas terminée.
- **Fenêtre non focalisée** (bureau multi-fenêtres) : les raccourcis ne s'appliquent qu'à la fenêtre active.
- **Clavier physique connecté ou déconnecté à chaud** (Android) : les raccourcis deviennent actifs ou inactifs sans redémarrage de l'application.
- **Conflit avec les habitudes de la plateforme** (par exemple `Ctrl+S` dans un champ de texte) : le raccourci global reste prioritaire uniquement s'il n'entre pas en conflit avec une saisie en cours ; en cas de doute, la saisie l'emporte.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: Le système DOIT reconnaître les raccourcis clavier par défaut de Freeplane 1.13 listés dans le tableau de correspondance ci-dessous lorsqu'un clavier physique est utilisé, sur toutes les plateformes prises en charge (Android avec clavier externe, Windows, macOS, Linux).
- **FR-002**: `Tab` et `Insert` DOIVENT déclencher l'action existante « Ajouter un nœud enfant » pour le nœud sélectionné, en réutilisant le flux de création actuel (dialogue ou inspecteur).
- **FR-003**: `F2` DOIT ouvrir l'inspecteur de propriétés du nœud sélectionné sur l'onglet de contenu, à l'identique de l'action « Propriétés ».
- **FR-004**: `Suppr` DOIT déclencher le flux existant de suppression du nœud sélectionné, confirmation incluse, et DOIT être sans effet sur le nœud racine.
- **FR-005**: `Ctrl+Z` DOIT déclencher l'action existante « Annuler la suppression » lorsqu'elle est disponible, et rester sans effet sinon.
- **FR-006**: `Ctrl+Entrée` DOIT ouvrir le lien du nœud sélectionné selon le comportement existant (lien interne, fichier relatif ou URL), et rester sans effet si le nœud n'a pas de lien.
- **FR-007**: `Espace` DOIT basculer l'état replié/déplié du nœud sélectionné, avec la même persistance que l'action de pliage existante.
- **FR-008**: `Échap` DOIT, par ordre de priorité : fermer le dialogue modal actif s'il y en a un, quitter la recherche si elle est active, sinon revenir au nœud racine.
- **FR-009**: `Ctrl+F` DOIT activer le champ de recherche existant ; `Ctrl+G` DOIT passer au résultat suivant ; `Ctrl+Maj+G` DOIT passer au résultat précédent.
- **FR-010**: `Ctrl+N`, `Ctrl+O` et `Ctrl+S` DOIVENT déclencher respectivement les actions « Nouvelle carte », « Ouvrir » et « Enregistrer » existantes, avec leurs confirmations et garde-fous inchangés.
- **FR-011**: `Alt+Gauche` DOIT remonter d'un niveau dans la hiérarchie, à l'identique du bouton retour existant.
- **FR-012**: `Alt+Haut` et `Alt+Bas` DOIVENT augmenter et diminuer le zoom de la carte dans les limites déjà appliquées au geste de pincement.
- **FR-013**: `Ctrl+C` DOIT copier le texte du nœud sélectionné dans le presse-papiers de la plateforme, là où l'action de copie existe déjà.
- **FR-014**: `F1` DOIT ouvrir l'aide existante (carte de démonstration) et `Ctrl+Q` DOIT demander la fermeture de l'application en respectant la confirmation des modifications non enregistrées.
- **FR-015**: Les raccourcis à touche simple (`Tab`, `Insert`, `F2`, `Suppr`, `Espace`, `Échap`) NE DOIVENT PAS se déclencher lorsque le focus est dans un champ de saisie ou pendant une composition IME ; les raccourcis avec modificateur ne doivent agir que si le champ de saisie ne les consomme pas.
- **FR-016**: Lorsqu'un dialogue modal est ouvert, les raccourcis d'édition de la carte DOIVENT être suspendus, à l'exception des touches gérées par le dialogue lui-même (`Échap`, validation).
- **FR-017**: Les raccourcis NE DOIVENT s'appliquer qu'à la fenêtre ayant le focus.
- **FR-018**: La répétition automatique d'une touche NE DOIT PAS répéter une action destructive ou ouvrante (suppression, édition, ajout d'enfant, ouverture de lien).
- **FR-019**: Sur macOS, `Cmd` DOIT être accepté comme équivalent de `Ctrl` pour tous les raccourcis à base de `Ctrl`.
- **FR-020**: Une référence des raccourcis actifs, indiquant la touche et l'action associée, DOIT être accessible depuis la zone d'aide de l'application.
- **FR-021**: Les interactions existantes au pointeur et au tactile DOIVENT rester inchangées ; les raccourcis ne remplacent aucune action existante.
- **FR-022**: Un raccourci NE DOIT marquer la carte comme modifiée que si l'action sous-jacente le fait déjà ; les raccourcis sans effet ne doivent produire ni modification, ni message d'erreur.
- **FR-023**: Les touches non mappées DOIVENT conserver leur comportement par défaut et ne pas être interceptées par la carte.

### Tableau de correspondance Freeplane → Droidplane

| Raccourci Freeplane | Action Freeplane | Action Droidplane existante | Priorité |
|---------------------|------------------|-----------------------------|----------|
| `Tab` / `Insert` | Nouveau nœud enfant | Ajouter un nœud enfant | P1 |
| `F2` | Éditer le cœur du nœud | Ouvrir l'inspecteur (onglet Contenu) | P1 |
| `Suppr` | Supprimer le nœud | Supprimer le nœud (avec confirmation) | P1 |
| `Ctrl+Z` | Annuler | Annuler la suppression | P1 |
| `Ctrl+Entrée` | Suivre le lien | Ouvrir le lien du nœud | P1 |
| `Espace` | Replier / déplier | Replier / déplier le nœud | P1 |
| `Ctrl+F` | Rechercher | Activer la recherche | P2 |
| `Ctrl+G` | Résultat suivant | Résultat de recherche suivant | P2 |
| `Ctrl+Maj+G` | — (extension Droidplane) | Résultat de recherche précédent | P2 |
| `Ctrl+N` | Nouvelle carte | Nouvelle carte mentale | P2 |
| `Ctrl+O` | Ouvrir une carte | Ouvrir un fichier | P2 |
| `Ctrl+S` | Enregistrer | Enregistrer | P2 |
| `Échap` | Aller à la racine | Quitter la recherche, sinon revenir à la racine | P2 |
| `Alt+Gauche` | Retour dans la chaîne de sélection | Remonter d'un niveau (retour) | P3 |
| `Alt+Haut` / `Alt+Bas` | Zoom avant / arrière | Zoom avant / arrière de la carte | P3 |
| `Ctrl+C` | Copier le nœud | Copier le texte du nœud | P3 |
| `F1` | Documentation | Aide (carte de démonstration) | P3 |
| `Ctrl+Q` | Quitter | Quitter avec garde-fou des modifications | P3 |

### Key Entities

- **Raccourci (liaison clavier)** : combinaison d'une touche et de modificateurs (`Ctrl`, `Maj`, `Alt`, `Cmd`), associée à une action existante, avec un contexte d'activation (vue carte, champ de saisie, dialogue, aucune carte).
- **Action existante** : commande déjà proposée par Droidplane (nouvelle carte, ouvrir, enregistrer, recherche et navigation dans les résultats, ajout d'enfant, inspecteur, suppression, annulation de suppression, ouverture de lien, pliage, retour, zoom, copie, aide, sortie).
- **Contexte d'entrée** : état de l'interface déterminant quels raccourcis sont actifs (carte au premier plan, saisie de texte, dialogue modal, écran de démarrage).
- **Référence des raccourcis** : liste consultable des liaisons actives et de leur action, présentée dans l'aide de l'application.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: 100 % des raccourcis de priorité P1 déclenchent leur action en moins de 100 ms après l'appui sur un appareil de milieu de gamme équipé d'un clavier physique.
- **SC-002**: Un utilisateur connaissant Freeplane peut créer cinq nœuds, en éditer un, plier une branche, annuler une suppression et supprimer un nœud sans jamais utiliser le pointeur ni l'écran tactile.
- **SC-003**: 0 action de carte est déclenchée accidentellement lors de la saisie de texte, sur l'ensemble des scénarios de test (recherche, inspecteur, dialogues, texte riche).
- **SC-004**: 100 % des parcours existants au pointeur et au tactile restent fonctionnels sans régression après l'ajout des raccourcis.
- **SC-005**: 100 % des raccourcis documentés dans le tableau de correspondance produisent l'action annoncée, sur chaque plateforme prise en charge.
- **SC-006**: La référence des raccourcis affiche 100 % des raccourcis actifs, sans omission ni doublon.
- **SC-007**: Un nouvel utilisateur trouve la référence des raccourcis en deux interactions maximum depuis l'écran principal.
- **SC-008**: Un utilisateur de Freeplane réussit au premier essai au moins 90 % des actions P1 en utilisant uniquement les touches qu'il connaît déjà.

## Assumptions

- Seuls les claviers physiques (intégrés ou connectés en Bluetooth/USB) sont concernés ; le clavier virtuel Android n'est pas modifié et les raccourcis ne s'affichent pas dans celui-ci.
- Les liaisons sont fixes pour cette itération, alignées sur les valeurs par défaut de Freeplane 1.13 ; aucun écran de personnalisation ou de remappage n'est inclus.
- Le périmètre se limite aux actions déjà présentes dans Droidplane : la création de nœud frère (`Entrée` dans Freeplane), la sélection multiple, le formatage de texte, le déplacement de nœuds au clavier et le rétablissement (redo) ne sont pas ajoutés.
- Les conflits entre une habitude Freeplane et le comportement actuel de Droidplane sont tranchés en faveur du comportement existant de Droidplane (par exemple `Ctrl+Z` reste limité à l'annulation d'une suppression).
- La référence des raccourcis est accessible depuis la zone d'aide existante ; elle n'exige pas de nouvel écran de premier niveau.
- Les limites de zoom existantes (25 % à 300 %) s'appliquent aux raccourcis de zoom.
- La gestion clavier est assurée de manière cohérente sur Android, Windows, macOS et Linux ; macOS utilise `Cmd` en équivalent de `Ctrl`.
- Les utilisateurs disposent d'un clavier dont les touches `Tab`, `Insert`, `Suppr`, `F1`, `F2` et les modificateurs sont disponibles ; les claviers compacts sans touche `Insert` peuvent utiliser `Tab` comme alternative.

## Hors périmètre (cette itération)

- Personnalisation ou remappage des raccourcis par l'utilisateur.
- Raccourcis pour les actions non encore implémentées dans Droidplane (nœud frère, sélection multiple, copier/coller de branches, mise en forme, déplacement de nœuds au clavier, redo).
- Prise en charge des gestes de pavé tactile ou des raccourcis système du système d'exploitation.
- Modification du clavier virtuel Android ou ajout d'une barre de touches rapides sur mobile.
