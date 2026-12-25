package tk.tkr.tkrcomics.ui.settings

import tk.tkr.tkrcomics.library.BookOrder

/** 設定の操作。 */
data class SettingsActions(val changeRoot: () -> Unit, val changeBookOrder: (BookOrder) -> Unit, val back: () -> Unit)
