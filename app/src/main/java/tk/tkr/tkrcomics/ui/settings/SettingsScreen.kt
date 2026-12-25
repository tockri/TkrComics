package tk.tkr.tkrcomics.ui.settings

import android.net.Uri
import android.provider.DocumentsContract
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import tk.tkr.tkrcomics.R
import tk.tkr.tkrcomics.library.BookOrder

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(root: Uri?, bookOrder: BookOrder, actions: SettingsActions, modifier: Modifier = Modifier) {
    BackHandler(onBack = actions.back)
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings)) },
                navigationIcon = {
                    IconButton(onClick = actions.back) {
                        Icon(painterResource(R.drawable.ic_arrow_back), stringResource(R.string.back))
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier.padding(innerPadding).fillMaxWidth().padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(32.dp),
        ) {
            RootSetting(root, actions.changeRoot)
            BookOrderSetting(bookOrder, actions.changeBookOrder)
        }
    }
}

@Composable
private fun RootSetting(root: Uri?, onChange: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(24.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(R.string.settings_root), style = MaterialTheme.typography.titleMedium)
            Text(root?.let { rootLabel(it) } ?: stringResource(R.string.settings_root_none))
            Text(
                text = stringResource(R.string.settings_root_help),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Button(onClick = onChange) { Text(stringResource(R.string.settings_root_change)) }
    }
}

@Composable
private fun BookOrderSetting(selected: BookOrder, onChange: (BookOrder) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().selectableGroup()) {
        Text(stringResource(R.string.settings_order), style = MaterialTheme.typography.titleMedium)
        BookOrder.entries.forEach { order ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .selectable(order == selected, role = Role.RadioButton, onClick = { onChange(order) })
                    .padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioButton(selected = order == selected, onClick = null)
                Text(stringResource(order.label))
            }
        }
    }
}

private val BookOrder.label: Int
    get() = when (this) {
        BookOrder.NAME -> R.string.settings_order_name
        BookOrder.MODIFIED -> R.string.settings_order_modified
    }

/** 端末のストレージのIDは「ボリューム:パス」の形をしている。 */
@Composable
@ReadOnlyComposable
private fun rootLabel(root: Uri): String {
    val id = DocumentsContract.getTreeDocumentId(root)
    val path = id.substringAfter(':')
    return when {
        root.authority != "com.android.externalstorage.documents" -> id
        id.startsWith("primary:") -> stringResource(R.string.settings_volume_internal, path)
        else -> stringResource(R.string.settings_volume_sd, path)
    }
}
