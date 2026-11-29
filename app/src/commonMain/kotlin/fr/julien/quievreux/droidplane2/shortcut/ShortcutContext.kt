package fr.julien.quievreux.droidplane2.shortcut

/**
 * Instantané immuable de l'état nécessaire pour activer ou non une liaison.
 *
 * Le contexte ne stocke aucun objet [fr.julien.quievreux.droidplane2.data.model.Node] :
 * uniquement des booléens dérivés, légers et testables.
 */
data class ShortcutContext(
    val hasMap: Boolean = false,
    val hasSelection: Boolean = false,
    val selectedNodeIsRoot: Boolean = false,
    val selectedNodeHasLink: Boolean = false,
    val canUndoDelete: Boolean = false,
    val isSearchActive: Boolean = false,
    val isDialogOpen: Boolean = false,
)
