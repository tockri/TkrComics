package tk.tkr.tkrcomics.book

import android.graphics.Bitmap
import android.graphics.drawable.AnimatedImageDrawable

/** 読み込んだページ。動く画像なら [animation] だけを持つ。どちらも null なら、画像が壊れている。 */
data class PageImage(val index: Int, val bitmap: Bitmap?, val animation: AnimatedImageDrawable? = null)
