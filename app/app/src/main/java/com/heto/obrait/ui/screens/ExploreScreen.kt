@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.heto.obrait.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.heto.obrait.net.ExploreData
import com.heto.obrait.net.Track
import com.heto.obrait.ui.Load
import com.heto.obrait.ui.rememberLoad
import com.heto.obrait.ui.components.*
import com.heto.obrait.ui.icons.ObraitIcons

@Composable
fun ExploreScreen(
    load: suspend () -> ExploreData,
    coverUrl: (Track) -> String?,
    onOpenTrack: (Track) -> Unit,
    onSearch: () -> Unit,
) {
    val (state, retry) = rememberLoad { load() }

    LazyColumn(
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        item {
            TopAppBar(
                title = { Text("استكشف", style = MaterialTheme.typography.headlineMedium) },
                actions = { IconButton(onClick = onSearch) { Icon(ObraitIcons.Search, "بحث") } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        }
        when (val s = state) {
            is Load.Loading -> {
                item { RowSkeleton() }
                item { Spacer(Modifier.height(16.dp)) }
                repeat(4) { item { ShimmerBox(Modifier.fillMaxWidth().height(60.dp).padding(horizontal = 16.dp, vertical = 4.dp), 14) } }
            }
            is Load.Err -> item { ErrorNotice(s.message, retry) }
            is Load.Ok -> {
                val d = s.value
                if (d.fresh.isNotEmpty()) {
                    item { SectionHeader("وصل حديثًا") }
                    item {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(d.fresh, key = { it.id }) { t -> TrackCard(t, coverUrl(t), { onOpenTrack(t) }) }
                        }
                    }
                }
                if (d.charts.isNotEmpty()) {
                    item { Spacer(Modifier.height(12.dp)) }
                    item { SectionHeader("الأكثر استماعًا") }
                    itemsIndexed(d.charts, key = { _, t -> "chart-${t.id}" }) { i, t ->
                        Row(Modifier.padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "${i + 1}",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.width(32.dp),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            )
                            Box(Modifier.weight(1f)) { TrackRow(t, coverUrl(t), { onOpenTrack(t) }) }
                        }
                    }
                }
                if (d.fresh.isEmpty() && d.charts.isEmpty()) {
                    item {
                        Text(
                            "مفيش حاجة هنا لسه",
                            Modifier.padding(24.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}
