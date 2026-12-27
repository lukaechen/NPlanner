package at.lukaechen.nplanner

import androidx.compose.runtime.Composable

/** Logical pager page of the journal; it has no tab and sits left of Today. */
internal const val JOURNAL_PAGE = 4

/** While locked nothing of the journal is loaded or composed: the pager also builds this page next to Today. */
@Composable
internal fun JournalScreen(unlocked: Boolean, onUnlocked: () -> Unit) {
    if (!unlocked) {
        JournalLock(onUnlocked)
        return
    }
    Screen(LocalNdot.current, "Journal", npString(R.string.np_j_lock_title), npString(R.string.np_j_lock_open_sub)) { }
}
