# Bug Verification: Navigation clavier — flèches gauche/droite inversées sur les branches à gauche du racine

- **Slug**: keyboard-nav-arrows-inverted
- **Tested**: 2026-12-15
- **Assessment**: ./assessment.md
- **Fix**: ./fix.md
- **Result**: verified

## Summary

Le bug se reproduisait bien avec le code d'avant le correctif (démonstration exécutable : 6 comportements inversés sur branches gauches, exactement le symptôme rapporté) et il est éliminé par le correctif (14/14 comportements conformes sur les classes de production compilées). Aucune régression : 206 tests verts sur les cibles desktop **et** Android. La reproduction manuelle en session GUI n'a pas été effectuée (elle est couverte par son équivalent automatisé — voir Residual Risks).

## Checks Performed

| Check | Command / Action | Result | Notes |
|-------|------------------|--------|-------|
| Bug reproduit AVANT le correctif (preuve HEAD) | `git show HEAD:...NodeNavigation.kt` compilé séparément, puis `repro.kts` exécuté avec ces classes en tête de classpath | fail (attendu) | 6/14 checks en échec : sur branche gauche, `Droite` → enfant et `Gauche` → parent, soit exactement l'inversion rapportée |
| Reproduction APRÈS le correctif (équivalent automatisé des scénarios de l'assessment) | `kotlinc -script repro.kts -cp app/data production classes` | pass | 14/14 : branche gauche explicite (`position="left"`), descendants, équilibrage automatique des enfants sans position, racine inchangée |
| New / updated tests | `./gradlew :app:desktopTest --tests "...NodeNavigationTest" --tests "...MindMapLayoutEngineTest"` | pass | 18/18 (dont 6 nouveaux) + 13/13 layout |
| Regression suite desktop | `./gradlew :app:desktopTest --rerun` | pass | 206 tests, 0 failure, 0 error (19 classes, résultats frais 2026-12-14 23:57:29) |
| Regression suite Android | `./gradlew :app:testDebugUnitTest` | pass | 206 tests, 0 failure, 0 error — le correctif étant en `commonMain`, validé sur les deux cibles |
| Lint / type-check Android | `./gradlew :app:compileDebugKotlinAndroid` | pass | compilation = vérification de types ; aucun linter (detekt/ktlint/spotless) configuré dans le projet |
| Reproduction manuelle GUI | session desktop interactive | skipped | nécessite une session GUI ; l'équivalent automatisé au niveau des classes de production a été exécuté à la place (voir Residual Risks) |

Artéfact de vérification : `repro.kts` (ce répertoire) — script Kotlin exécutable qui construit les arbres de test de l'assessment et interroge directement `NodeNavigation.navigate` et `MindMapLayoutEngine.resolveBranchDirection` des classes compilées.

## Output Excerpts

**Code d'avant le correctif (HEAD) — bug reproduit, symptômes exacts du rapport :**

```text
FAIL | Droite sur 'left' -> parent | obtenu=g1 attendu=root
FAIL | Gauche sur 'left' -> premier enfant | obtenu=root attendu=g1
FAIL | Droite sur 'c' -> parent | obtenu=c1 attendu=root2
FAIL | Gauche sur 'c' -> enfant | obtenu=root2 attendu=c1
REPRO ÉCHEC : 6 comportement(s) non conforme(s).
```

**Code corrigé — comportement attendu (sémantique Freeplane) :**

```text
PASS | côté de 'left' | obtenu=LEFT attendu=LEFT
PASS | Droite sur 'left' -> parent | obtenu=root attendu=root
PASS | Gauche sur 'left' -> premier enfant | obtenu=g1 attendu=g1
PASS | côté de 'c' (3e non assigné -> gauche) | obtenu=LEFT attendu=LEFT
REPRO OK : tous les comportements vérifiés sont conformes au correctif (0 échec).
```

**Suites de régression (desktop et Android) :**

```text
tests=206 failures=0 errors=0
<testsuite name="NodeNavigationTest[desktop]" tests="18" skipped="0" failures="0" errors="0"
<testsuite name="...MindMapLayoutEngineTest[desktop]" tests="13" skipped="0" failures="0" errors="0"
```

## Residual Risks

- **Session GUI non exercée** : les étapes manuelles de l'assessment (lancer l'app, sélectionner un nœud, appuyer sur les flèches) n'ont pas été rejouées dans une fenêtre interactive. La reproduction a été effectuée comme équivalent automatisé direct sur les classes de production compilées (`repro.kts`), y compris dans le sens inverse (code HEAD d'avant correctif → bug reproduit). Le câblage événement clavier (`ShortcutHost` → `ShortcutActions` → `NodeNavigation`) n'a pas été modifié par le correctif (aucun diff) et la suite complète passe sur les deux cibles ; le risque résiduel qu'une inversion existe aussi dans ce câblage est estimé très faible, l'assessment ayant déjà écarté les mappages `KEYCODE_DPAD_*` bruts.
- **Vérification manuelle recommandée avant clôture** (sans bloquer) : carte desktop avec branche gauche obtenue par drag & drop, et carte avec enfants non assignés équilibrés automatiquement ; idem sur Android.
- `navigateUp`/`navigateDown` utilisent toujours l'ordre brut de `childNodes` (question hors périmètre, déjà signalée dans l'assessment et les follow-ups de `fix.md`).

## Recommendation

**Clôturer le bug — vérifié.** La cause racine identifiée par l'assessment (`NodeNavigation.kt` : correspondance flèches inconditionnelle) est confirmée par la démonstration sur le code HEAD (bug reproduit à l'identique), le correctif élimine le symptôme sur les deux scénarios de l'assessment (branche gauche explicite et équilibrage automatique), les 6 nouveaux tests pinent le comportement, et aucune régression n'apparaît sur 206 tests en desktop comme en Android. Une validation manuelle rapide en GUI reste recommandée en fin de chaîne mais n'invalide pas le verdict.