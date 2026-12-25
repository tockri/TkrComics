package tk.tkr.tkrcomics.ui.viewer

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import tk.tkr.tkrcomics.R
import tk.tkr.tkrcomics.book.PageImage
import kotlin.math.roundToInt

object ViewerTags {
    const val VIEWER = "viewer"
}

/** 左右の端でページを送る領域の、画面幅に対する割合。 */
private const val EDGE = 0.2f

/** ページを送るのに必要な、スワイプの長さ。 */
private val SwipeDistance = 48.dp

/** ビューアの操作。 */
data class ViewerActions(
    val next: () -> Unit,
    val previous: () -> Unit,
    val shift: (Int) -> Unit,
    val jumpTo: (Int) -> Unit,
    val resize: (IntSize) -> Unit,
    val close: () -> Unit,
)

@Composable
fun ViewerScreen(state: ViewerState, actions: ViewerActions, modifier: Modifier = Modifier) {
    var menuVisible by rememberSaveable { mutableStateOf(false) }
    val currentActions by rememberUpdatedState(actions)
    FullScreenEffect(backGestureEnabled = menuVisible)
    BackHandler(onBack = actions.close)
    Box(
        modifier
            .fillMaxSize()
            .background(Color.Black)
            .onSizeChanged { currentActions.resize(it) }
            .testTag(ViewerTags.VIEWER)
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    when {
                        offset.x > size.width * (1 - EDGE) -> currentActions.previous()
                        offset.x < size.width * EDGE -> currentActions.next()
                        else -> menuVisible = !menuVisible
                    }
                }
            }
            .pageSwipe(
                // メニューの表示中も検出は続ける。やめると、スワイプがタップとして扱われる
                onNext = { if (!menuVisible) currentActions.next() },
                onPrevious = { if (!menuVisible) currentActions.previous() },
            ),
    ) {
        when (state) {
            is ViewerState.Loading -> Unit

            is ViewerState.Failed -> Column(
                modifier = Modifier.align(Alignment.Center).padding(32.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(stringResource(R.string.viewer_unavailable), color = Color.White)
                Button(onClick = actions.close) { Text(stringResource(R.string.viewer_to_shelf)) }
            }

            is ViewerState.Reading -> Spread(state.pages)
        }
        if (menuVisible) ViewerMenu(state, actions)
    }
}

/** 右から左へ読むので、右へのスワイプで次のページを引き出す。 */
private fun Modifier.pageSwipe(onNext: () -> Unit, onPrevious: () -> Unit) = pointerInput(Unit) {
    var distance = 0f
    detectHorizontalDragGestures(
        onDragStart = { distance = 0f },
        onDragEnd = {
            when {
                distance >= SwipeDistance.toPx() -> onNext()
                distance <= -SwipeDistance.toPx() -> onPrevious()
            }
        },
    ) { change, amount ->
        change.consume()
        distance += amount
    }
}

/**
 * ビューアを表示している間だけ、システムのバーを隠す。
 *
 * [backGestureEnabled] なら、バーを隠したままでも画面の端からのスワイプで「戻る」ができる。
 */
@Composable
private fun FullScreenEffect(backGestureEnabled: Boolean) {
    val view = LocalView.current
    DisposableEffect(view) {
        val window = (view.context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        controller?.hide(WindowInsetsCompat.Type.systemBars())
        onDispose { controller?.show(WindowInsetsCompat.Type.systemBars()) }
    }
    LaunchedEffect(view, backGestureEnabled) {
        val window = (view.context as? Activity)?.window ?: return@LaunchedEffect
        WindowCompat.getInsetsController(window, view).systemBarsBehavior = if (backGestureEnabled) {
            WindowInsetsControllerCompat.BEHAVIOR_DEFAULT
        } else {
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
    }
}

/** 2枚なら、先のページを右に置き、中央で合わせる。 */
@Composable
private fun Spread(pages: List<PageImage>, modifier: Modifier = Modifier) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Row(modifier.fillMaxSize()) {
            pages.forEachIndexed { position, page ->
                val alignment = when {
                    pages.size == 1 -> Alignment.Center
                    position == 0 -> Alignment.CenterEnd
                    else -> Alignment.CenterStart
                }
                Page(page, alignment, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun Page(page: PageImage, alignment: Alignment, modifier: Modifier = Modifier) {
    val label = stringResource(R.string.viewer_page, page.index + 1)
    if (page.animation != null) {
        Image(
            painter = remember(page) { AnimationPainter(page.animation) },
            contentDescription = label,
            modifier = modifier.fillMaxHeight(),
            alignment = alignment,
        )
    } else if (page.bitmap == null) {
        Box(modifier.fillMaxHeight(), contentAlignment = Alignment.Center) {
            Text(stringResource(R.string.viewer_page_unavailable, page.index + 1), color = Color.White)
        }
    } else {
        Image(
            bitmap = remember(page) { page.bitmap.asImageBitmap() },
            contentDescription = label,
            modifier = modifier.fillMaxHeight(),
            alignment = alignment,
            filterQuality = FilterQuality.Medium,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ViewerMenu(state: ViewerState, actions: ViewerActions, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
        TopAppBar(
            title = { Text(state.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            navigationIcon = {
                IconButton(onClick = actions.close) {
                    Icon(painterResource(R.drawable.ic_arrow_back), stringResource(R.string.viewer_to_shelf))
                }
            },
        )
        if (state is ViewerState.Reading) {
            Surface(Modifier.fillMaxWidth().pointerInput(Unit) { detectTapGestures {} }) {
                PageControls(
                    state,
                    actions,
                    Modifier.navigationBarsPadding().padding(horizontal = 24.dp, vertical = 12.dp),
                )
            }
        }
    }
}

@Composable
private fun PageControls(state: ViewerState.Reading, actions: ViewerActions, modifier: Modifier = Modifier) {
    val lastPage = state.pageCount - 1
    val sliderLabel = stringResource(R.string.viewer_slider)
    var position by remember(state.page) { mutableFloatStateOf(state.page.toFloat()) }
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(stringResource(R.string.viewer_position, position.roundToInt() + 1, state.pageCount))
        // ページをめくる向きに合わせて、右端を最初のページにする
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Slider(
                value = position,
                onValueChange = { position = it },
                modifier = Modifier.semantics { contentDescription = sliderLabel },
                enabled = lastPage > 0,
                valueRange = 0f..lastPage.coerceAtLeast(1).toFloat(),
                onValueChangeFinished = { actions.jumpTo(position.roundToInt()) },
            )
        }
        if (state.twoPages) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                OutlinedButton(onClick = { actions.shift(1) }) {
                    Text(stringResource(R.string.viewer_shift_forward))
                }
                OutlinedButton(onClick = { actions.shift(-1) }) {
                    Text(stringResource(R.string.viewer_shift_backward))
                }
            }
        }
    }
}
