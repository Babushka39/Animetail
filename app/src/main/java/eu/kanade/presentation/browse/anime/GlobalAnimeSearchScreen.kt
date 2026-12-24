package eu.kanade.presentation.browse.anime

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import eu.kanade.presentation.browse.GlobalSearchErrorResultItem
import eu.kanade.presentation.browse.GlobalSearchLoadingResultItem
import eu.kanade.presentation.browse.GlobalSearchResultItem
import eu.kanade.presentation.browse.anime.components.GlobalAnimeSearchCardRow
import eu.kanade.presentation.browse.anime.components.GlobalAnimeSearchToolbar
import eu.kanade.presentation.browse.components.SearchSuggestions
import eu.kanade.presentation.browse.components.hasMoreSuggestions
import eu.kanade.presentation.browse.components.searchSuggestions
import eu.kanade.tachiyomi.animesource.AnimeSource
import eu.kanade.tachiyomi.ui.browse.anime.source.globalsearch.AnimeSearchItemResult
import eu.kanade.tachiyomi.ui.browse.anime.source.globalsearch.AnimeSearchViewModel
import eu.kanade.tachiyomi.ui.browse.anime.source.globalsearch.AnimeSourceFilter
import eu.kanade.tachiyomi.util.system.LocaleHelper
import tachiyomi.domain.entries.anime.model.Anime
import tachiyomi.presentation.core.components.material.PullRefresh
import tachiyomi.presentation.core.components.material.Scaffold

@Composable
fun GlobalAnimeSearchScreen(
    state: AnimeSearchViewModel.State,
    navigateUp: () -> Unit,
    onChangeSearchQuery: (String?) -> Unit,
    onSearch: (String) -> Unit,
    onChangeSearchFilter: (AnimeSourceFilter) -> Unit,
    onToggleResults: () -> Unit,
    onRefresh: () -> Unit,
    getAnime: @Composable (Anime) -> State<Anime>,
    onClickSource: (AnimeSource) -> Unit,
    onClickItem: (Anime) -> Unit,
    onLongClickItem: (Anime) -> Unit,
    searchHistory: List<String>,
    onDeleteHistory: (String) -> Unit,
    onClearHistory: () -> Unit,
) {
    var showSuggestions by remember { mutableStateOf(state.searchQuery.isNullOrEmpty()) }
    var historyExpanded by remember { mutableStateOf(false) }
    val suggestions = remember(searchHistory, state.searchQuery, historyExpanded) {
        searchSuggestions(searchHistory, state.searchQuery.orEmpty(), historyExpanded)
    }

    Scaffold(
        topBar = { scrollBehavior ->
            GlobalAnimeSearchToolbar(
                searchQuery = state.searchQuery,
                progress = state.progress,
                total = state.total,
                navigateUp = navigateUp,
                onChangeSearchQuery = {
                    showSuggestions = true
                    onChangeSearchQuery(it)
                },
                onSearch = {
                    showSuggestions = false
                    onSearch(it)
                },
                sourceFilter = state.sourceFilter,
                onChangeSearchFilter = onChangeSearchFilter,
                onlyShowHasResults = state.onlyShowHasResults,
                onToggleResults = onToggleResults,
                onRefresh = onRefresh,
                scrollBehavior = scrollBehavior,
            )
        },
    ) { paddingValues ->
        if (showSuggestions && suggestions.isNotEmpty()) {
            SearchSuggestions(
                suggestions = suggestions,
                contentPadding = paddingValues,
                onClick = {
                    onChangeSearchQuery(it)
                    showSuggestions = false
                    onSearch(it)
                },
                onFill = { onChangeSearchQuery(it) },
                onDelete = onDeleteHistory,
                showMore = hasMoreSuggestions(searchHistory, state.searchQuery.orEmpty(), historyExpanded),
                onShowMore = { historyExpanded = true },
                showClearAll = historyExpanded && state.searchQuery.isNullOrBlank(),
                onClearAll = {
                    historyExpanded = false
                    onClearHistory()
                },
            )
        } else {
            GlobalSearchContent(
                items = state.filteredItems,
                isRefreshing = state.isRefreshing,
                canRefresh = state.total > 0,
                onRefresh = onRefresh,
                contentPadding = paddingValues,
                getAnime = getAnime,
                onClickSource = onClickSource,
                onClickItem = onClickItem,
                onLongClickItem = onLongClickItem,
            )
        }
    }
}

@Composable
internal fun GlobalSearchContent(
    items: Map<AnimeSource, AnimeSearchItemResult>,
    isRefreshing: Boolean,
    canRefresh: Boolean,
    onRefresh: () -> Unit,
    contentPadding: PaddingValues,
    getAnime: @Composable (Anime) -> State<Anime>,
    onClickSource: (AnimeSource) -> Unit,
    onClickItem: (Anime) -> Unit,
    onLongClickItem: (Anime) -> Unit,
    fromSourceId: Long? = null,
) {
    PullRefresh(
        refreshing = isRefreshing,
        enabled = canRefresh,
        onRefresh = onRefresh,
        indicatorPadding = contentPadding,
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = contentPadding,
        ) {
            items.forEach { (source, result) ->
                item(key = source.id) {
                    GlobalSearchResultItem(
                        title = fromSourceId?.let {
                            "▶ ${source.name}".takeIf { source.id == fromSourceId }
                        } ?: source.name,
                        subtitle = LocaleHelper.getLocalizedDisplayName(source.lang),
                        onClick = { onClickSource(source) },
                        modifier = Modifier.animateItem(),
                    ) {
                        when (result) {
                            AnimeSearchItemResult.Loading -> {
                                GlobalSearchLoadingResultItem()
                            }

                            is AnimeSearchItemResult.Success -> {
                                GlobalAnimeSearchCardRow(
                                    titles = result.result,
                                    getAnime = getAnime,
                                    onClick = onClickItem,
                                    onLongClick = onLongClickItem,
                                )
                            }

                            is AnimeSearchItemResult.Error -> {
                                GlobalSearchErrorResultItem(message = result.throwable.message)
                            }
                        }
                    }
                }
            }
        }
    }
}
