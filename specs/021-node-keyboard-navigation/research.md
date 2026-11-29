# Phase 0 — Research : Navigation et édition des nœuds au clavier

**Feature**: `021-node-keyboard-navigation` | **Date**: 2026-11-29

## R1 — Navigation spatiale dans l'arbre

**Décision** : ajouter une fonction pure `NodeNavigation` qui, étant donné le nœud sélectionné et l'état replié de ses ancêtres, calcule le nœud cible pour chaque flèche :
- `Right` : premier enfant si déplié, sinon déplier le nœud courant.
- `Left` : parent si le nœud est un enfant, sinon replier le nœud courant s'il a des enfants.
- `Up`/`Down` : frère précédent/suivant dans l'ordre d'affichage (`childNodes` du parent), sans bouclage.

**Rationale** : logique pure testable sans Compose. Respecte l'état replié (descendants non sélectionnables). Réutilise `Node`/`childNodes` existants.

**Alternatives rejetées** : calculer dans le ViewModel (mélange domaine/UI), utiliser un index linéaire de tous les nœuds visibles (plus complexe, dépend de l'état de pliage global).

## R2 — Édition inline du titre

**Décision** : réutiliser le champ de saisie existant du canevas (ou de l'inspecteur) et ajouter un mode `editingTitle`. Au démarrage de l'édition (`F2` ou ajout enfant), focaliser le champ et placer le curseur à la fin du texte. `Entrée` valide, `Maj+Entrée` insère un retour à la ligne (champ multi-ligne), `Échap` annule.

**Rationale** : l'ajout d'enfant existe déjà (`ContextMenuAction.AddChildNode` ouvre un dialogue/inspecteur). Le focus automatique à la fin est une demande explicite. Compose `BasicTextField` avec `KeyboardOptions`/`KeyboardActions` gère `Entrée` ; `Maj+Entrée` est détecté via `KeyEvent` pour insérer `\n` au lieu de valider.

**Alternatives rejetées** : créer un nouvel éditeur dédié (duplication) ; valider sur `FocusLost` (comportement imprévisible sur mobile).

## R3 — Navigation clavier dans les dialogues

**Décision** : les dialogues Compose standard (`AlertDialog`, `Dialog`) fournissent déjà la navigation `Tab`/flèches entre champs et boutons. Ajouter un handler `onPreviewKeyEvent` sur le contenu pour capturer `Échap` et appeler `onDismiss`/`onCancel` si le dialogue est fermable. `Entrée` active le bouton par défaut via le mécanisme Compose (`defaultButton`/`confirmButton` avec `Modifier.defaultButton()` ou focus initial).

**Rationale** : réutilise les composants existants ; pas de réimplémentation de la navigation de focus. `Échap` est déjà centralisé via `dismissCurrentDialog()` (fonctionnalité 020).

**Alternatives rejetées** : réimplémenter un gestionnaire de focus global (invasif).

## R4 — Focus à la fin du titre

**Décision** : utiliser `TextFieldValue` avec `selection = TextRange(text.length)` et `FocusRequester.requestFocus()` dans un `LaunchedEffect(editingTitle)`.

**Rationale** : API Compose idiomatique, testable. Le placement du curseur à la fin est explicite.

## R5 — Interaction avec la fonctionnalité 020

**Décision** : étendre `ShortcutAction` avec `NAVIGATE_UP/DOWN/LEFT/RIGHT` et `EDIT_TITLE` (ou réutiliser `EDIT_NODE` pour F2). Les flèches sont ajoutées en portée `MAP` avec condition `hasMap && hasSelection` (et pour `Left`/`Right`, pas de contrainte supplémentaire). `F2` garde sa liaison existante (`EDIT_NODE` → inspecteur) mais l'exécuteur peut aussi démarrer l'édition inline selon le contexte.

**Rationale** : évite de casser la fonctionnalité 020. La navigation fléchée est nouvelle et indépendante.

**Alternatives rejetées** : remplacer `EDIT_NODE` par `EDIT_TITLE` (casserait le comportement inspecteur).

## Synthèse

Aucune inconnue bloquante. La fonctionnalité s'appuie sur l'infrastructure existante et ajoute une logique de navigation pure plus un mode d'édition focalisé.
