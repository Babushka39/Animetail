package eu.kanade.presentation.browse.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.NorthWest
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource

private const val EMPTY_QUERY_LIMIT = 3
private const val TYPED_QUERY_LIMIT = 5

fun searchSuggestions(history: List<String>, query: String, expanded: Boolean = false): List<String> {
    val q = query.trim()
    if (q.isEmpty()) return if (expanded) history else history.take(EMPTY_QUERY_LIMIT)
    return history
        .filter { it.contains(q, ignoreCase = true) && !it.equals(q, ignoreCase = true) }
        .sortedBy { !it.startsWith(q, ignoreCase = true) }
        .take(TYPED_QUERY_LIMIT)
}

fun hasMoreSuggestions(history: List<String>, query: String, expanded: Boolean): Boolean {
    return query.isBlank() && !expanded && history.size > EMPTY_QUERY_LIMIT
}

@Composable
fun SearchSuggestions(
    suggestions: List<String>,
    contentPadding: PaddingValues,
    onClick: (String) -> Unit,
    onFill: (String) -> Unit,
    onDelete: (String) -> Unit,
    showMore: Boolean,
    onShowMore: () -> Unit,
    showClearAll: Boolean,
    onClearAll: () -> Unit,
) {
    LazyColumn(contentPadding = contentPadding) {
        items(suggestions, key = { it }) { text ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onClick(text) }
                    .padding(start = 16.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Outlined.History,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = text,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                IconButton(onClick = { onFill(text) }) {
                    Icon(imageVector = Icons.Outlined.NorthWest, contentDescription = null)
                }
                IconButton(onClick = { onDelete(text) }) {
                    Icon(imageVector = Icons.Outlined.Close, contentDescription = null)
                }
            }
        }
        if (showMore) {
            item(key = "show_more") {
                Text(
                    text = stringResource(TLMR.strings.search_history_show_more),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onShowMore)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                )
            }
        }
        if (showClearAll) {
            item(key = "clear_all") {
                Text(
                    text = stringResource(TLMR.strings.search_history_clear_all),
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onClearAll)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                )
            }
        }
    }
}
