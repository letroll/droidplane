# Quickstart — Validation des raccourcis clavier Freeplane

**Feature**: `020-freeplane-keyboard-shortcuts` | **Date**: 2026-11-29

Guide de validation de bout en bout. Aucun code d'implémentation ici : seuls les prérequis, les commandes et les résultats attendus.

---

## 1. Prérequis

| Élément | Version / condition |
|---|---|
| JDK | 21 (toolchain du projet) |
| Android SDK | API 35, appareil ou émulateur API 26+ |
| Clavier | Physique (desktop) ou connecté (Android : USB, Bluetooth, Chromebook) |
| Carte de test | `example.mm` de démonstration ou toute carte `.mm` avec au moins 3 niveaux et un nœud avec lien |
| Build | `./gradlew` à la racine du dépôt |

---

## 2. Vérifications automatisées

```bash
# Tests purs (matcher, registre, viewport) sur la cible desktop
./gradlew :app:desktopTest

# Tests unitaires Android (JVM)
./gradlew :app:testDebugUnitTest

# Tests d'événements clavier Compose sur appareil/émulateur connecté
./gradlew :app:connectedDebugAndroidTest
```

**Résultat attendu** :
- Tous les tests passent (`BUILD SUCCESSFUL`).
- `ShortcutMatcherTest` couvre les 20 actions, les deux portées et les conditions d'inactivité.
- `ShortcutRegistryTest` vérifie l'unicité `(combinaison, portée)` et la complétude.
- `MindMapViewportStateTest` vérifie les bornes 0,25–3,0.
- `ShortcutHostTest` vérifie `performKeyInput` sur les hôtes `MAP` et `GLOBAL`, y compris la non-propagation dans un `TextField`.

---

## 3. Lancer l'application

```bash
# Desktop
./gradlew :app:run

# Android (appareil connecté)
./gradlew :app:installDebug
adb shell am start -n fr.julien.quievreux.droidplane2/.MainActivity
```

---

## 4. Scénario A — Édition P1 (MVP)

**But** : valider `Tab`, `F2`, `Espace`, `Ctrl+Entrée`, `Suppr`, `Ctrl+Z`.

1. Ouvrir une carte contenant un nœud avec enfants et un nœud avec lien.
2. Cliquer sur un nœud non racine pour le sélectionner (le canevas prend le focus).
3. Appuyer sur `Tab` : le flux « ajouter un nœud enfant » s'ouvre pour ce nœud. Fermer avec `Échap`.
4. Appuyer sur `Insert` : même résultat.
5. Appuyer sur `F2` : l'inspecteur s'ouvre sur l'onglet Contenu. Fermer.
6. Appuyer sur `Espace` : la branche se replie ; appuyer à nouveau : elle se déplie.
7. Sélectionner le nœud avec lien, appuyer sur `Ctrl+Entrée` : le lien s'ouvre (interne, fichier ou URL).
8. Sélectionner un nœud non racine, appuyer sur `Suppr` : la confirmation s'affiche ; annuler.
9. Appuyer sur `Suppr` puis confirmer : le nœud disparaît ; appuyer sur `Ctrl+Z` : le nœud revient.

**Attendu** : chaque action correspond exactement à son équivalent souris/tactile, sans message d'erreur. La carte n'est marquée modifiée que par les actions qui le faisaient déjà.

---

## 5. Scénario B — Fichiers et recherche

1. `Ctrl+F` : le champ de recherche est focalisé, prêt à la saisie.
2. Saisir un terme présent plusieurs fois. `Ctrl+G` : résultat suivant ; `Ctrl+Maj+G` : résultat précédent.
3. `Échap` : la recherche se ferme, le focus revient à la carte (pas de retour à la racine).
4. `Ctrl+N` : nouvelle carte (avec garde-fou si modifications).
5. `Ctrl+O` : sélecteur de fichier (SAF sur Android, `FileDialog` sur desktop).
6. `Ctrl+S` : enregistrement selon le flux existant.
7. `Ctrl+Q` : demande de sortie ; si modifications non enregistrées, la confirmation apparaît.

**Attendu** : aucune boîte de dialogue inattendue, aucun écrasement silencieux.

---

## 6. Scénario C — Navigation, zoom, copie, aide

1. Naviguer dans un nœud enfant (double-clic ou clic).
2. `Alt+Gauche` : retour d'un niveau (même comportement que le bouton retour).
3. `Alt+Haut` / `Alt+Bas` : le zoom varie par pas de 0,25 et s'arrête à 3,0 / 0,25.
4. Double-clic sur le fond : le zoom revient à 1,0 et le pan à zéro.
5. Sélectionner un nœud, `Ctrl+C`, coller dans un éditeur externe : le texte du nœud est présent.
6. `F1` : la carte de démonstration s'ouvre (comportement d'aide existant).
7. Menu « Raccourcis clavier » : la référence s'ouvre, listée par catégorie, avec les libellés de touches de la plateforme.

**Attendu** : sur macOS, les libellés affichent `⌘` et `Cmd+…` fonctionne comme `Ctrl+…`.

---

## 7. Scénario D — Garde-fous (cas limites)

| Test | Manipulation | Attendu |
|---|---|---|
| Saisie de texte | Ouvrir l'inspecteur, focaliser un champ, taper `Tab`, `Suppr`, `Espace`, `F2` | Aucune action de carte ; comportement normal du champ |
| Undo texte | Dans un champ, `Ctrl+Z` | Annulation de la saisie (ou inaction), jamais l'annulation de suppression de nœud |
| Dialogue ouvert | Ouvrir la confirmation de suppression, appuyer sur `Tab`/`Suppr`/`Espace` | Aucune action de carte ; `Échap` ferme le dialogue |
| Recherche active | `Échap` | Sortie de recherche, pas de retour racine |
| Racine sélectionnée | `Suppr` | Aucun effet, aucune confirmation |
| Nœud sans lien | `Ctrl+Entrée` | Aucun effet, aucun message |
| Aucune suppression annulable | `Ctrl+Z` | Aucun effet, aucun message |
| Recherche sans résultat | `Ctrl+G` | Aucun effet |
| Touche maintenue | Maintenir `Suppr` ou `Tab` | Une seule confirmation/un seul dialogue, pas de répétition |
| Aucune carte chargée | Écran de démarrage, `Tab`/`F2` | Aucun effet ; `Ctrl+N`/`Ctrl+O`/`F1` fonctionnent |
| Fenêtre non focalisée | Desktop, cliquer dans une autre fenêtre puis appuyer sur `Ctrl+S` | Aucune action dans Droidplane |
| Touche non liée | `Ctrl+B`, `Ctrl+A` | Comportement par défaut, aucune interception |

---

## 8. Scénario E — Référence et cohérence

1. Ouvrir la référence des raccourcis.
2. Vérifier que chaque ligne correspond au tableau du contrat `contracts/keyboard-shortcuts.md`.
3. Vérifier qu'aucune liaison n'est listée deux fois.
4. Fermer avec `Échap`, avec le bouton, puis par clic extérieur : les trois fonctionnent.

**Attendu** : 100 % des liaisons actives sont listées, sans doublon (SC-006).

---

## 9. Vérification de non-régression

```bash
./gradlew test
./gradlew :app:lint
```

**Attendu** :
- Zéro échec de test.
- Aucune erreur de lint bloquante.
- Les parcours tactiles/pointeur existants (sélection, double-clic, appui long, glisser-déposer, pincement) sont inchangés.

---

## 10. Critères de réussite de la validation

| Critère | Preuve |
|---|---|
| SC-001 | Actions P1 ressenties instantanément (< 100 ms) sur desktop et Android |
| SC-002 | Scénario A réalisé sans pointeur |
| SC-003 | Scénario D : aucune action de carte pendant une saisie |
| SC-004 | `./gradlew test` + parcours tactiles manuels sans régression |
| SC-005 | Scénarios A–C conformes au contrat |
| SC-006 | Scénario E sans omission ni doublon |
| SC-007 | Référence accessible en 2 interactions (menu → « Raccourcis clavier ») |
| SC-008 | Un utilisateur Freeplane réussit les actions P1 du premier coup |
