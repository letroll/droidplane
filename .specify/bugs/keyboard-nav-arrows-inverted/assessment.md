# Bug Assessment: Navigation clavier — flèches gauche/droite inversées sur les branches à gauche du racine

- **Slug**: keyboard-nav-arrows-inverted
- **Created**: 2026-12-14
- **Source**: pasted text (aucune URL fournie)
- **Verdict**: valid
- **Severity**: medium

## Report (verbatim or summarized)

Texte collé par l'utilisateur (français) :

> « la navigation au clavier parmi les nodes sur ordinateur ne fonctionne pas correctement lors l'on ai sur une branche placé à gauche du node racine. Les flèches droites et gauche voient leur fonctionnement inversé »

Pas d'URL ni de stack trace. Aucune politique de fetch URL à appliquer.

## Symptom

Lorsque le nœud sélectionné se trouve sur une branche placée à **gauche** du nœud racine, les flèches **gauche/droite** du clavier envoient la sélection dans le sens visuel opposé : `Droite` déplace vers les enfants (qui sont dessinés à gauche), `Gauche` déplace vers le parent (qui est à droite). Attendu (sémantique Freeplane) : sur une branche gauche, `Gauche` → vers les enfants, `Droite` → vers le parent.

## Reproduction

1. Ouvrir une carte mentale comportant un enfant de premier niveau placé à gauche du racine (`POSITION="left"` / `"top_or_left"`, ou équilibré automatiquement à gauche par `partitionFirstLevelChildren`).
2. Sélectionner ce nœud (ou un descendant de cette branche).
3. Appuyer sur `Flèche droite` → la sélection va au premier enfant, visible **à gauche** du nœud (inversé par rapport à l'attente).
4. Appuyer sur `Flèche gauche` → la sélection va au parent, visible **à droite** du nœud (inversé).

[NEEDS CLARIFICATION : le nœud a-t-il été explicitement placé à gauche (drag & drop) ou par équilibrage automatique ? Le bug se reproduit-il aussi sur Android (le code est partagé dans `commonMain`, donc probablement oui) ?]

## Suspected Code Paths

- `app/src/commonMain/kotlin/fr/julien/quievreux/droidplane2/shortcut/NodeNavigation.kt:46-62` — **site du bug** : `navigateRight` → toujours le premier enfant (ou déplie si replié) ; `navigateLeft` → toujours le parent. Aucun notion du côté du nœud par rapport au racine.
- `app/src/commonMain/kotlin/fr/julien/quievreux/droidplane2/shortcut/ShortcutActions.kt:109-119` — `NAVIGATE_LEFT`/`NAVIGATE_RIGHT` appellent `NodeNavigation.navigate(...)` sans aucun contexte de côté (`withSelectedNode` ne transmet que le `Node`).
- `app/src/commonMain/kotlin/fr/julien/quievreux/droidplane2/ui/mindmap/MindMapLayoutEngine.kt:165-188` — `partitionFirstLevelChildren` : détermine le côté via `Node.position` (`"left"`/`"top_or_left"` → gauche ; `"right"`/`"bottom_or_right"` → droite ; les non assignés sont équilibrés, la moitié supérieure à droite).
- `app/src/commonMain/kotlin/fr/julien/quievreux/droidplane2/ui/mindmap/MindMapLayoutEngine.kt:225-229` — preuve géométrique : les enfants d'une branche `LEFT` sont placés à `parentLayout.x - …`, c'est-à-dire à **gauche** de leur parent ; la direction se propage à toute la sous-arborescence.
- `data/src/commonMain/kotlin/fr/julien/quievreux/droidplane2/data/model/Node.kt:57` — champ `position: String?` disponible sur le modèle (parsé du XML Freeplane, `NodeUtilsDefaultImpl.kt:178,209`).
- `app/src/commonMain/kotlin/fr/julien/quievreux/droidplane2/ui/mindmap/MindMapCanvasScreen.kt:65-72` — le layout (avec `branchDirection` par nœud) est calculé dans un `remember` **local** à l'écran ; il n'est jamais exposé aux shortcut actions.

## Root Cause Hypothesis

**Confiance : haute.** La navigation clavier (`NodeNavigation`) est une logique pure « arbre uniquement » qui implémente globalement la convention des branches droites : `Droite` = aller vers les enfants / déplier, `Gauche` = aller au parent. Or le moteur de layout place les enfants d'une branche gauche plus à gauche que leur parent. Pour un nœud d'une branche gauche, la sémantique Freeplane attendue est donc inversée (Gauche → enfants, Droite → parent), ce que le code ne fait jamais. L'information de côté existe déjà (`Node.position`, ou `MindMapNodeLayout.branchDirection`) mais n'atteint jamais la logique de navigation. Bug introduit avec la feature 021 (`81beb0f`) ; le correctif antérieur `4a37e9d` (voir `.specify/bugs/keyboard-nav-collapse-children/`) avait simplifié `navigateLeft` sans traiter ce cas.

## Proposed Remediation

**Preferred** : rendre la navigation sensible au côté. Faire déterminer le côté du nœud sélectionné par rapport au racine, et inverser la affectation des flèches quand le nœud est sur une branche gauche. Deux sources possibles pour le côté :

1. **Réutiliser le layout existant** : exposer le `branchDirection` de `MindMapNodeLayout` (calculé par `MindMapLayoutEngine`) aux shortcut actions — par exemple en le passant via le `MainViewModel` (qui connaît déjà `selectedNodeId` et `collapsedNodeIds`) ou via un callback depuis `MindMapCanvasScreen`. Avantage : cohérence exacte avec le rendu, y compris l'équilibrage automatique des enfants sans `position`. Inconvénient : aujourd'hui le layout est piégé dans un `remember` local à `MindMapCanvasScreen` (lignes 65-72), il faut donc le remonter.
2. **Recalculer le côté depuis l'arbre** : remonter jusqu'au racine, retrouver l'ancêtre de premier niveau, et répliquer la logique de `partitionFirstLevelChildren` (attribut `position` + équilibrage des non assignés). Avantage : pur et testable sans UI. Inconvénient : duplication de la logique de layout, risque de divergence si celui-ci évolue.

Dans les deux cas, dans `navigateRight`/`navigateLeft` : si le côté est `LEFT`, permuter les cibles (Droite → parent, Gauche → premier enfant, avec la gestion « déplier si replié » conservée pour la direction vers les enfants). Le nœud racine (côté `ROOT`) conserve le comportement actuel.

**Alternatives** :
- Laisser le comportement actuel et ne documenter que la convention droite — rejeté : contredit le rapport utilisateur et la sémantique Freeplane que le projet imite.
- Corriger uniquement via un raccourci alternatif — rejeté : masque le bug au lieu de le corriger.

**Files likely to change** :
- `app/src/commonMain/kotlin/fr/julien/quievreux/droidplane2/shortcut/NodeNavigation.kt` (cœur du correctif)
- `app/src/commonMain/kotlin/fr/julien/quievreux/droidplane2/shortcut/ShortcutActions.kt` (transmission du côté)
- `app/src/commonMain/kotlin/fr/julien/quievreux/droidplane2/ui/mindmap/MindMapCanvasScreen.kt` et/ou `MainViewModel.kt` (exposer le côté/branchDirection)
- `app/src/commonTest/kotlin/fr/julien/quievreux/droidplane2/shortcut/NodeNavigationTest.kt` (tests)
- `specs/021-node-keyboard-navigation/spec.md` (FR-002/FR-003 codent le comportement actuel, lignes 83-84)
- `app/src/commonMain/.../res/AppRes.kt` (lignes 437-438 et 483-484 : textes d'aide EN/FR des flèches)

**Tests to add or update**:
- Nœud sur branche gauche : `Droite` → parent ; `Gauche` → premier enfant (enfant déplié) ou déplie le nœud s'il est replié.
- Nœud sur branche droite : comportement inchangé (non-régression, couvre les tests existants).
- Nœud racine : `Gauche`/`Droite` sans effet (inchangé).
- Enfant de premier niveau sans `position` équilibré automatiquement à gauche (si option 2) : même inversion.
- Mettre à jour `NodeNavigationTest.kt` dont tous les cas codent la convention droite seule sans `position`.

## Risks & Considerations

- **Divergence layout/navigation** : si le côté est recalculé séparément du moteur de layout (option 2), un changement de `partitionFirstLevelChildren` pourrait désynchroniser rendu et navigation. Préférer réutiliser le layout (option 1) ou extraire la logique de partition dans une fonction partagée.
- **Navigation Haut/Bas non couverte** : `navigateUp`/`navigateDown` parcourent `parent.childNodes` dans l'ordre brut, pas l'ordre visuel issu de la partition gauche/droite ; sur une carte mixte, le déplacement vertical peut surprendre. Hors périmètre de ce bug mais à signaler.
- **Spec et textes d'aide à jour** : FR-002/FR-003 de `specs/021-node-keyboard-navigation/spec.md` et les chaînes d'aide `AppRes.kt` décrivent la convention actuelle ; sans mise à jour, le correctif semblera régresser la spec.
- **Antériorité** : le correctif `4a37e9d` (`.specify/bugs/keyboard-nav-collapse-children/`) a déjà modifié `navigateLeft` ; ne pas régresser ce comportement (aller au parent plutôt que replier) sur les branches droites.
- **Portée multiplateforme** : la logique étant dans `commonMain`, le bug affecte aussi Android ; le correctif corrige les deux plateformes d'un coup.

## Open Questions

- [NEEDS CLARIFICATION: le bug se reproduit-il également sur Android, ou uniquement desktop ?]
- [NEEDS CLARIFICATION: sur une branche gauche, que doit faire `Gauche` quand le nœud est replié — déplier (comme Freeplane) ou rester sur place ?]
- [NEEDS CLARIFICATION: faut-il aussi aligner l'ordre visuel de `Haut/Bas` (partition gauche/droite) ou traiter séparément ?]