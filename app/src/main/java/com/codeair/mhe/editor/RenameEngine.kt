package com.codeair.mhe.editor

import com.codeair.mhe.workspace.GlobalSearchEngine
import com.codeair.mhe.workspace.ReplaceTransaction
import java.io.File

/**
 * Milestone 2 — rename undo.
 *
 * The text-based rename entry points (plan/apply) were removed with the
 * editor's "Rename symbol" menu: a text rename cannot distinguish a local
 * variable from a same-named symbol in another scope, and no language
 * server exists to make it scope-aware. Only the undo half survives, so a
 * rename applied before the menu was removed can still be reverted via
 * the editor's "Undo rename" entry.
 */
object RenameEngine {

    /**
     * Undoes a rename transaction. See [GlobalSearchEngine.revertReplace].
     */
    fun undoRename(workspaceDir: File, transaction: ReplaceTransaction): Int =
        GlobalSearchEngine.revertReplace(workspaceDir, transaction)
}
