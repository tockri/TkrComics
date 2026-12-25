package tk.tkr.tkrcomics.ui.settings

import android.net.Uri
import android.provider.DocumentsContract
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import tk.tkr.tkrcomics.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(root: Uri?, onChangeRoot: () -> Unit, onBack: () -> Unit, modifier: Modifier = Modifier) {
    BackHandler(onBack = onBack)
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(painterResource(R.drawable.ic_arrow_back), stringResource(R.string.back))
                    }
                },
            )
        },
    ) { innerPadding ->
        Row(
            modifier = Modifier.padding(innerPadding).fillMaxWidth().padding(24.dp),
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
            Button(onClick = onChangeRoot) { Text(stringResource(R.string.settings_root_change)) }
        }
    }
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
