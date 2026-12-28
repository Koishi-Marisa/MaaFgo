package com.aliothmoon.maafw.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.aliothmoon.maafw.MaaDispatchers
import com.aliothmoon.maafw.R
import com.aliothmoon.maafw.theme.MaaDesignTokens
import com.aliothmoon.maafw.util.LauncherApps
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withContext
import timber.log.Timber

/**
 * 已安装应用选择器：搜索并返回包名。
 *
 * 后台启动游戏和任务里的“自定义包名”共用；调用方只关心选中的包名。
 */
@Composable
fun InstalledAppPicker(
    onDismiss: () -> Unit,
    onPick: (LauncherApps.App) -> Unit,
) {
    val context = LocalContext.current.applicationContext
    var query by rememberSaveable { mutableStateOf("") }
    val apps by produceState<List<LauncherApps.App>?>(initialValue = null) {
        value = try {
            withContext(MaaDispatchers.IO) {
                LauncherApps.load(context).filter { it.packageName != context.packageName }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Timber.w(e, "load launcher apps failed")
            emptyList()
        }
    }

    MaaModalSheet(onDismiss = onDismiss) { modifier ->
        Column(modifier) {
            MaaSheetHeader(
                title = stringResource(R.string.game_open_pick_app),
                onClose = onDismiss,
            )
            ITextField(
                value = query,
                onValueChange = { query = it },
                placeholder = stringResource(R.string.game_open_app_search),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(MaaDesignTokens.Spacing.sm))
            val installed = apps
            if (installed == null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = MaaDesignTokens.Spacing.md),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(MaaDesignTokens.IconSize.sm),
                        strokeWidth = MaaDesignTokens.Border.spinner,
                    )
                    Spacer(Modifier.width(MaaDesignTokens.Spacing.md))
                    Text(
                        text = stringResource(R.string.common_loading),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                val keyword = query.trim()
                val filtered = installed.filter {
                    keyword.isEmpty() ||
                        it.label.contains(keyword, ignoreCase = true) ||
                        it.packageName.contains(keyword, ignoreCase = true)
                }
                if (filtered.isEmpty()) {
                    Text(
                        text = stringResource(R.string.game_open_app_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = MaaDesignTokens.Spacing.md),
                    )
                } else {
                    val shape = RoundedCornerShape(MaaDesignTokens.CornerRadius.inner)
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentPadding = PaddingValues(bottom = MaaDesignTokens.Spacing.md),
                    ) {
                        items(filtered, key = { it.packageName }) { app ->
                            MaaAppListItem(
                                label = app.label,
                                packageName = app.packageName,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .maaClickable(shape = shape) { onPick(app) },
                            )
                        }
                    }
                }
            }
        }
    }
}
