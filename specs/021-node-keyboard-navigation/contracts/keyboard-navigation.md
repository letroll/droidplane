# Contrat — Navigation et édition des nœuds au clavier

**Feature**: `021-node-keyboard-navigation` | **Date**: 2026-11-29

## 1. Navigation par flèches (portée `MAP`, carte chargée, nœud sélectionné)

| Touche | Action | Condition |
|---|---|---|
| `Flèche droite` | Sélectionner le premier enfant déplié, ou déplier le nœud | Nœud avec enfants |
| `Flèche gauche` | Sélectionner le parent, ou replier le nœud | Nœud avec parent ou enfants |
| `Flèche haut` | Frère précédent | Nœud non premier frère |
| `Flèche bas` | Frère suivant | Nœud non dernier frère |

Aucune liaison ne s'active dans un champ de saisie (sauf titre en édition).

## 2. Édition du titre

| Touche | Contexte | Action |
|---|---|---|
| `F2` | Nœud sélectionné | Démarrer l'édition du titre (focus à la fin) |
| `Tab`/`Insert` | Nœud sélectionné | Démarrer l'ajout d'un enfant (focus titre vide) |
| `Entrée` | Champ de titre focalisé | Valider l'ajout/édition |
| `Maj+Entrée` | Champ de titre focalisé | Insérer un retour à la ligne |
| `Échap` | Champ de titre focalisé | Annuler l'édition |

Si le titre est vide à la validation, l'opération est annulée (pas de nœud vide).

## 3. Dialogues

| Touche | Action |
|---|---|
| `Tab` | Naviguer entre champs/boutons |
| `Échap` | Fermer si fermable (callback d'annulation honoré) |
| `Entrée` | Activer le bouton par défaut |

Un dialogue non fermable ignore `Échap`.
