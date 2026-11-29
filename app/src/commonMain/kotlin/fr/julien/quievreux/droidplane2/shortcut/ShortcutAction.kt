package fr.julien.quievreux.droidplane2.shortcut

/**
 * Actions adressables par un raccourci clavier.
 *
 * Chaque valeur correspond à une action **déjà existante** dans Droidplane :
 * aucune action métier nouvelle n'est introduite par les raccourcis.
 */
enum class ShortcutAction {
    NEW_MINDMAP,
    OPEN_FILE,
    SAVE_FILE,
    EXIT_APP,
    HELP,
    ADD_CHILD,
    EDIT_NODE,
    DELETE_NODE,
    UNDO_DELETE,
    OPEN_LINK,
    TOGGLE_FOLD,
    COPY_NODE_TEXT,
    SEARCH,
    SEARCH_NEXT,
    SEARCH_PREVIOUS,
    ESCAPE,
    NAVIGATE_BACK,
    ZOOM_IN,
    ZOOM_OUT,
    NAVIGATE_UP,
    NAVIGATE_DOWN,
    NAVIGATE_LEFT,
    NAVIGATE_RIGHT,
    EDIT_TITLE,
    ;

    /**
     * Vrai pour les actions destructives ou qui ouvrent un dialogue : la
     * répétition automatique de la touche est ignorée jusqu'au relâchement.
     */
    val ignoresAutoRepeat: Boolean
        get() = when (this) {
            ADD_CHILD,
            EDIT_NODE,
            DELETE_NODE,
            OPEN_LINK,
            NEW_MINDMAP,
            OPEN_FILE,
            EXIT_APP,
            HELP,
            EDIT_TITLE,
                    -> true

            else -> false
        }
}
