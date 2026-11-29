# Contrat d'interface — Raccourcis clavier

**Feature**: `020-freeplane-keyboard-shortcuts` | **Version du contrat**: 1.0 | **Date**: 2026-11-29

Ce contrat décrit le comportement **observable par l'utilisateur** des raccourcis clavier. Il fait foi pour l'implémentation, les tests et la référence intégrée à l'aide. Toute divergence doit être traitée comme un défaut.

---

## 1. Portée du contrat

- S'applique aux builds **Android** (clavier physique, Chromebook, clavier Bluetooth/USB) et **Desktop** (Windows, macOS, Linux).
- Ne s'applique pas au clavier virtuel Android.
- Les actions ciblées sont **exclusivement** des actions déjà disponibles dans Droidplane.

---

## 2. Table de liaisons

Légende : `Ctrl` = `Ctrl` sur Windows/Linux, `Ctrl` ou `Cmd` sur macOS. `Maj` = touche Shift. `—` = non lié.

### 2.1 Fichiers (portée `GLOBAL`)

| Touche | Action | Condition d'activation | Freeplane |
|---|---|---|---|
| `Ctrl+N` | Nouvelle carte mentale | Toujours | `Ctrl+N` |
| `Ctrl+O` | Ouvrir un fichier `.mm` | Toujours | `Ctrl+O` |
| `Ctrl+S` | Enregistrer | Toujours | `Ctrl+S` |
| `Ctrl+Q` | Quitter (confirmation si modifications) | Toujours | `Ctrl+Q` |
| `F1` | Aide (carte de démonstration) | Toujours | `F1` |

### 2.2 Édition du nœud (portée `MAP`)

| Touche | Action | Condition d'activation | Freeplane |
|---|---|---|---|
| `Tab` | Ajouter un nœud enfant | Carte chargée | `Tab` |
| `Insert` | Ajouter un nœud enfant | Carte chargée | `Insert` |
| `F2` | Ouvrir l'inspecteur (onglet Contenu) | Nœud sélectionné | `F2` |
| `Suppr` | Supprimer le nœud (confirmation) | Nœud sélectionné et non racine | `Del` |
| `Ctrl+Z` | Annuler la dernière suppression | Suppression annulable disponible | `Ctrl+Z` |
| `Ctrl+Entrée` | Ouvrir le lien du nœud | Nœud sélectionné avec lien | `Ctrl+Enter` |
| `Espace` | Replier / déplier le nœud | Nœud sélectionné | `Space` |
| `Ctrl+C` | Copier le texte du nœud | Nœud sélectionné | `Ctrl+C` |

### 2.3 Recherche (portée `GLOBAL`)

| Touche | Action | Condition d'activation | Freeplane |
|---|---|---|---|
| `Ctrl+F` | Activer et focaliser la recherche | Toujours | `Ctrl+F` |
| `Ctrl+G` | Résultat suivant | Recherche active | `Ctrl+G` |
| `Ctrl+Maj+G` | Résultat précédent | Recherche active | — (extension Droidplane) |

### 2.4 Navigation et affichage

| Touche | Action | Portée | Condition | Freeplane |
|---|---|---|---|---|
| `Alt+Gauche` | Remonter d'un niveau (retour) | `MAP` | Carte chargée et navigation possible | `Alt+Left` |
| `Alt+Haut` | Zoom avant (+0,25, max 3,0) | `MAP` | Carte chargée | `Alt+Up` |
| `Alt+Bas` | Zoom arrière (−0,25, min 0,25) | `MAP` | Carte chargée | `Alt+Down` |
| `Échap` | Fermer dialogue → quitter recherche → racine | `MAP` + `GLOBAL` | Selon priorité §3 | `Esc` |

### 2.5 Aide et découverte

| Touche / action | Résultat | Portée |
|---|---|---|
| Menu « Raccourcis clavier » | Ouvre la référence générée depuis le registre | UI |
| `F1` | Ouvre l'aide existante (démo) | `GLOBAL` |

---

## 3. Précédence des événements

À chaque appui, l'ordre suivant s'applique. Le premier traitement qui reconnaît la touche consomme l'événement.

```text
1. Composition IME en cours                → aucune action de carte
2. Champ de texte focalisé                 → le champ traite la touche en premier
   (y compris Ctrl+C, Ctrl+Z, Suppr, Tab, Espace)
3. Dialogue modal focalisé                 → Échap ferme le dialogue ; autres touches au dialogue
4. Hôte MAP (canevas focalisé)             → touches simples et combinaisons de nœud
5. Hôte GLOBAL (racine)                    → commandes applicatives non consommées
6. Comportement par défaut de la plateforme
```

**Règles associées** :
- Un champ de texte qui consomme une touche empêche toute action de carte (FR-015).
- `Tab` sur le canevas est consommé et ne déplace pas le focus vers la barre supérieure.
- Une touche non liée n'est jamais consommée (FR-023).
- La répétition automatique d'une touche liée à une action destructive/ouvrante est ignorée jusqu'au relâchement (FR-018).

---

## 4. Comportement par plateforme

| Aspect | Android | Desktop |
|---|---|---|
| Livraison des événements | `AndroidComposeView` → focus Compose | Fenêtre Compose → focus Compose |
| Clavier physique | Requis ; clavier virtuel ignoré | Toujours actif |
| Modificateur principal | `Ctrl` | `Ctrl` (Windows/Linux), `Ctrl` ou `Cmd` (macOS) |
| Sortie | `Ctrl+Q` → dialogue de confirmation si nécessaire, puis `finish()` | `Ctrl+Q` → dialogue de confirmation si nécessaire, puis fermeture de la fenêtre |
| Fichiers | SAF (`openFileLauncher`, `saveFileLauncher`) | `FileDialog` AWT |
| Presse-papiers | `LocalClipboardManager` | `LocalClipboardManager` (AWT) |

---

## 5. États et transitions

### 5.1 `Échap`

| État courant | Résultat |
|---|---|
| Dialogue ouvert | Dialogue fermé (callback `onCancel`/`onDismiss` honoré) |
| Recherche active | Recherche quittée, requête effacée, focus rendu à la carte |
| Carte affichée, aucun dialogue/recherche | Retour au nœud racine |
| Aucune carte | Aucun effet |

### 5.2 Conditions d'inactivité

| Situation | Liaisons inactives |
|---|---|
| Aucune carte chargée | Toutes les liaisons `MAP` |
| Aucun nœud sélectionné | `F2`, `Suppr`, `Espace`, `Ctrl+Entrée`, `Ctrl+C`, `Alt+Gauche` |
| Nœud racine sélectionné | `Suppr` |
| Nœud sans lien | `Ctrl+Entrée` |
| Aucune suppression annulable | `Ctrl+Z` |
| Recherche inactive | `Ctrl+G`, `Ctrl+Maj+G` |

Une liaison inactive est **silencieuse** : aucun message, aucune modification, aucun marquage « non enregistré ».

---

## 6. Référence intégrée

- Accessible depuis le menu de la barre supérieure (« Raccourcis clavier »).
- Contenu : catégorie, combinaison affichée selon la plateforme, description de l'action.
- Source : `ShortcutRegistry` (aucune liste dupliquée).
- Fermeture : bouton, clic extérieur, `Échap`.

---

## 7. Contrat interne (extension)

Toute nouvelle action liée à un raccourci doit :

1. Ajouter une valeur à `ShortcutAction` et une branche exhaustive dans `DroidplaneShortcutActions`.
2. Ajouter une `ShortcutBinding` dans `ShortcutRegistry` avec sa portée et sa condition.
3. Ajouter un test dans `ShortcutMatcherTest` (match + condition) et, si l'action est nouvelle, un test d'exécution.
4. Vérifier l'unicité de `(combination, scope)`.
5. Mettre à jour ce contrat et la référence si le comportement utilisateur change.

**Interdits** :
- Déclarer une touche simple en portée `GLOBAL`.
- Intercepter une touche dans un champ de texte.
- Ajouter une action métier qui n'existe pas déjà dans l'application.
- Modifier le fichier `.mm` depuis un raccourci sans passer par les flux existants.

---

## 8. Critères de conformité

| ID | Critère | Vérification |
|---|---|---|
| CT-01 | Toutes les liaisons P1 du tableau existent et sont actives dans les conditions annoncées | `ShortcutRegistryTest` + test manuel |
| CT-02 | Aucune touche simple n'est déclarée en `GLOBAL` | `ShortcutRegistryTest` |
| CT-03 | Aucune collision `(combinaison, portée)` | `ShortcutRegistryTest` |
| CT-04 | `Ctrl` et `Cmd` produisent la même action sur macOS | `ShortcutMatcherTest` |
| CT-05 | Une saisie de texte ne déclenche aucune action de carte | `ShortcutHostTest` (Compose) |
| CT-06 | Une liaison inactive ne produit ni action ni message | `ShortcutMatcherTest` + test manuel |
| CT-07 | La référence liste 100 % des liaisons actives | `ShortcutRegistryTest` |
| CT-08 | Les actions tactiles/pointeur existantes restent inchangées | Suite de tests existante + test manuel |
