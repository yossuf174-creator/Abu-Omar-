package com.example.ui.electrical

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ElectricalServices
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SettingsInputComponent
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.electrical.ElectricalSymbol
import com.example.data.model.electrical.ExtendedSymbolsCatalog
import com.example.data.model.electrical.SchematicDiagram
import com.example.data.model.electrical.SymbolCategory
import com.example.data.model.electrical.SymbolsLibraryCatalog
import com.example.ui.theme.ElectricAmber
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.SafetyGreen
import com.example.ui.theme.SafetyOrange

private enum class LibraryViewMode {
    SYMBOLS,
    SCHEMATICS,
    STANDARDS
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SymbolsLibrarySection(
    modifier: Modifier = Modifier
) {
    val allSymbols = remember { SymbolsLibraryCatalog.allSymbols }
    val allDiagrams = remember { SymbolsLibraryCatalog.schematicDiagrams }
    val standardsCount = remember { ExtendedSymbolsCatalog.standardComparisons.size }

    var viewMode by remember { mutableStateOf(LibraryViewMode.SYMBOLS) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<SymbolCategory?>(null) }
    var showFavoritesOnly by remember { mutableStateOf(false) }
    var isGridMode by remember { mutableStateOf(false) }
    var favoriteIds by remember { mutableStateOf(setOf<String>()) }
    var selectedSymbol by remember { mutableStateOf<ElectricalSymbol?>(null) }
    var zoomedDiagram by remember { mutableStateOf<SchematicDiagram?>(null) }

    val filteredSymbols = remember(searchQuery, selectedCategory, showFavoritesOnly, favoriteIds) {
        val q = searchQuery.trim().lowercase()
        allSymbols.filter { symbol ->
            val matchesCat = selectedCategory == null || symbol.category == selectedCategory
            val matchesFav = !showFavoritesOnly || symbol.id in favoriteIds
            val matchesQuery = q.isEmpty() ||
                symbol.nameAr.lowercase().contains(q) ||
                symbol.nameEn.lowercase().contains(q) ||
                symbol.standardCode.lowercase().contains(q) ||
                symbol.description.lowercase().contains(q) ||
                symbol.practicalUse.lowercase().contains(q)
            matchesCat && matchesFav && matchesQuery
        }
    }

    val filteredDiagrams = remember(searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) allDiagrams
        else allDiagrams.filter { d ->
            d.titleAr.lowercase().contains(q) ||
                d.titleEn.lowercase().contains(q) ||
                d.summary.lowercase().contains(q)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("symbols_library_section")
    ) {
        // Mode Switcher Pills: Symbols vs Complete Schematics vs IEC/ANSI Standards
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LibraryModeButton(
                label = "${stringResource(R.string.symbols_tab_label)} (${allSymbols.size})",
                icon = Icons.Default.MenuBook,
                selected = viewMode == LibraryViewMode.SYMBOLS,
                onClick = { viewMode = LibraryViewMode.SYMBOLS },
                modifier = Modifier
                    .weight(1f)
                    .testTag("library_mode_symbols")
            )
            LibraryModeButton(
                label = "${stringResource(R.string.schematics_tab_label)} (${allDiagrams.size})",
                icon = Icons.Default.AccountTree,
                selected = viewMode == LibraryViewMode.SCHEMATICS,
                onClick = { viewMode = LibraryViewMode.SCHEMATICS },
                modifier = Modifier
                    .weight(1f)
                    .testTag("library_mode_schematics")
            )
            LibraryModeButton(
                label = stringResource(R.string.standards_tab_label),
                icon = Icons.Default.CompareArrows,
                selected = viewMode == LibraryViewMode.STANDARDS,
                onClick = { viewMode = LibraryViewMode.STANDARDS },
                modifier = Modifier
                    .weight(0.86f)
                    .testTag("library_mode_standards")
            )
        }

        // Real-time Search Field + Grid/List Toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = {
                    Text(
                        text = stringResource(
                            when (viewMode) {
                                LibraryViewMode.SYMBOLS -> R.string.symbols_search_hint
                                LibraryViewMode.SCHEMATICS -> R.string.schematics_search_hint
                                LibraryViewMode.STANDARDS -> R.string.symbols_search_hint
                            }
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                leadingIcon = {
                    Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(20.dp))
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = stringResource(R.string.clear_filter),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("symbols_search_input")
            )

            if (viewMode == LibraryViewMode.SYMBOLS) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isGridMode) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                    modifier = Modifier.size(48.dp)
                ) {
                    IconButton(
                        onClick = { isGridMode = !isGridMode },
                        modifier = Modifier.testTag("symbols_view_toggle")
                    ) {
                        Icon(
                            imageVector = if (isGridMode) Icons.Default.ViewAgenda else Icons.Default.GridView,
                            contentDescription = stringResource(if (isGridMode) R.string.ref_view_list else R.string.ref_view_grid),
                            tint = if (isGridMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        AnimatedContent(
            targetState = viewMode,
            transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(150)) },
            label = "symbols_mode_content"
        ) { mode ->
            when (mode) {
                LibraryViewMode.SYMBOLS -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item(key = "hero_banner") {
                            ReferenceHeroBanner(
                                symbolCount = allSymbols.size,
                                diagramCount = allDiagrams.size,
                                standardsCount = standardsCount
                            )
                        }

                        // Category Filter Strip
                        item(key = "category_strip") {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(bottom = 4.dp)
                            ) {
                                item {
                                    FilterChip(
                                        selected = selectedCategory == null && !showFavoritesOnly,
                                        onClick = {
                                            selectedCategory = null
                                            showFavoritesOnly = false
                                        },
                                        label = { Text("الكل (${allSymbols.size})", fontSize = 12.sp) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    )
                                }
                                item {
                                    FilterChip(
                                        selected = showFavoritesOnly,
                                        onClick = { showFavoritesOnly = !showFavoritesOnly },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = if (showFavoritesOnly) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        },
                                        label = { Text("${stringResource(R.string.saved_symbols)} (${favoriteIds.size})", fontSize = 12.sp) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = ElectricAmber.copy(alpha = 0.2f)
                                        ),
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    )
                                }
                                items(SymbolCategory.entries) { category ->
                                    val count = allSymbols.count { it.category == category }
                                    FilterChip(
                                        selected = selectedCategory == category,
                                        onClick = {
                                            selectedCategory = if (selectedCategory == category) null else category
                                            showFavoritesOnly = false
                                        },
                                        label = { Text("${category.titleAr} ($count)", fontSize = 12.sp) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    )
                                }
                            }
                        }

                        if (filteredSymbols.isEmpty()) {
                            item(key = "empty_symbols") {
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 24.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(24.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Icon(
                                            Icons.Default.Search,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(36.dp)
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = stringResource(R.string.no_symbols_match),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        } else if (isGridMode) {
                            val pairs = filteredSymbols.chunked(2)
                            items(pairs, key = { row -> row.joinToString("_") { it.id } }) { rowItems ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    rowItems.forEach { symbol ->
                                        SymbolGalleryGridCard(
                                            symbol = symbol,
                                            accent = symbolCategoryColor(symbol.category),
                                            isFavorite = symbol.id in favoriteIds,
                                            onToggleFavorite = {
                                                favoriteIds = if (symbol.id in favoriteIds) {
                                                    favoriteIds - symbol.id
                                                } else {
                                                    favoriteIds + symbol.id
                                                }
                                            },
                                            onClick = { selectedSymbol = symbol },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    if (rowItems.size == 1) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        } else {
                            items(filteredSymbols, key = { it.id }) { symbol ->
                                EngineeringSymbolLibraryCard(
                                    symbol = symbol,
                                    isFavorite = symbol.id in favoriteIds,
                                    onToggleFavorite = {
                                        favoriteIds = if (symbol.id in favoriteIds) {
                                            favoriteIds - symbol.id
                                        } else {
                                            favoriteIds + symbol.id
                                        }
                                    },
                                    onClick = { selectedSymbol = symbol }
                                )
                            }
                        }
                    }
                }

                LibraryViewMode.SCHEMATICS -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item(key = "panel_plate") {
                            PanelArchitecturePlate()
                        }
                        item(key = "legend_bar") {
                            WireLegendBar()
                        }
                        items(filteredDiagrams, key = { it.id }) { diagram ->
                            SchematicDiagramCard(
                                diagram = diagram,
                                onSymbolTap = { symId ->
                                    selectedSymbol = SymbolsLibraryCatalog.findById(symId)
                                },
                                onZoomTap = { zoomedDiagram = diagram }
                            )
                        }
                    }
                }

                LibraryViewMode.STANDARDS -> {
                    StandardsComparisonSection(searchQuery = searchQuery)
                }
            }
        }
    }

    zoomedDiagram?.let { diagram ->
        SchematicZoomDialog(
            diagram = diagram,
            onDismiss = { zoomedDiagram = null }
        )
    }

    // Detailed Symbol Inspection Modal Bottom Sheet
    selectedSymbol?.let { symbol ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { selectedSymbol = null },
            sheetState = sheetState,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            SymbolDetailSheetContent(
                symbol = symbol,
                isFavorite = symbol.id in favoriteIds,
                onToggleFavorite = {
                    favoriteIds = if (symbol.id in favoriteIds) {
                        favoriteIds - symbol.id
                    } else {
                        favoriteIds + symbol.id
                    }
                },
                onClose = { selectedSymbol = null }
            )
        }
    }
}

@Composable
private fun LibraryModeButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            1.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
        ),
        modifier = modifier
            .height(48.dp)
            .clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun symbolCategoryColor(category: SymbolCategory): Color = when (category) {
    SymbolCategory.SWITCHES_BREAKERS -> ElectricBlue
    SymbolCategory.PROTECTION_EARTH -> SafetyOrange
    SymbolCategory.LOADS_MOTORS -> ElectricAmber
    SymbolCategory.COMPONENTS -> SafetyGreen
    SymbolCategory.ELECTRONICS -> ElectricCyan
    SymbolCategory.SOURCES_METERS -> MaterialTheme.colorScheme.primary
    SymbolCategory.PANELS_SCHEMATICS -> MaterialTheme.colorScheme.tertiary
}

@Composable
private fun EngineeringSymbolLibraryCard(
    symbol: ElectricalSymbol,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onClick: () -> Unit
) {
    val accent = symbolCategoryColor(symbol.category)
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("symbol_card_${symbol.id}")
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Blueprint Symbol Tile
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = accent.copy(alpha = 0.09f),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.28f)),
                modifier = Modifier.size(66.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    EngineeringSymbolCanvas(
                        symbolType = symbol.symbolType,
                        modifier = Modifier.size(56.dp),
                        showBlueprintGrid = true,
                        accentColor = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = accent.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = symbol.standardCode,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = accent,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        if (symbol.ansiCode.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                            ) {
                                Text(
                                    text = symbol.ansiCode,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                            contentDescription = stringResource(R.string.saved_symbols),
                            tint = if (isFavorite) ElectricAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Text(
                    text = symbol.nameAr,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = symbol.nameEn,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = symbol.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 18.sp
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SymbolDetailSheetContent(
    symbol: ElectricalSymbol,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val accent = symbolCategoryColor(symbol.category)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Large Blueprint Preview Card
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = accent.copy(alpha = 0.08f),
            border = BorderStroke(1.25.dp, accent.copy(alpha = 0.35f)),
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                EngineeringSymbolCanvas(
                    symbolType = symbol.symbolType,
                    modifier = Modifier.size(120.dp),
                    showBlueprintGrid = true,
                    accentColor = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
                    ) {
                        Text(
                            text = symbol.standardCode,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = accent,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    if (symbol.ansiCode.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.92f)
                        ) {
                            Text(
                                text = symbol.ansiCode,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }

        // Title + Bookmark
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = symbol.nameAr,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${symbol.nameEn} · ${symbol.category.titleAr}",
                    style = MaterialTheme.typography.bodySmall,
                    color = accent,
                    fontWeight = FontWeight.SemiBold
                )
            }
            IconButton(onClick = onToggleFavorite) {
                Icon(
                    imageVector = if (isFavorite) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                    contentDescription = stringResource(R.string.saved_symbols),
                    tint = if (isFavorite) ElectricAmber else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (symbol.keySpecs.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                symbol.keySpecs.forEach { spec ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = accent.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = spec,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = accent,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        DetailInfoBlock(
            title = stringResource(R.string.symbol_description_label),
            body = symbol.description,
            icon = Icons.Default.Info,
            tint = MaterialTheme.colorScheme.primary
        )

        if (symbol.terminals.isNotBlank()) {
            DetailInfoBlock(
                title = stringResource(R.string.symbol_terminals_label),
                body = symbol.terminals,
                icon = Icons.Default.SettingsInputComponent,
                tint = ElectricBlue
            )
        }

        DetailInfoBlock(
            title = stringResource(R.string.symbol_practical_label),
            body = symbol.practicalUse,
            icon = Icons.Default.ElectricalServices,
            tint = SafetyGreen
        )

        if (symbol.wiringNotes.isNotBlank()) {
            DetailInfoBlock(
                title = stringResource(R.string.symbol_wiring_tip_label),
                body = symbol.wiringNotes,
                icon = Icons.Default.MenuBook,
                tint = ElectricCyan
            )
        }

        if (symbol.commonMistake.isNotBlank()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = SafetyOrange.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, SafetyOrange.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = null,
                        tint = SafetyOrange,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.symbol_mistake_label),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = SafetyOrange
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = symbol.commonMistake,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            lineHeight = 20.sp
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = {
                    val text = buildString {
                        appendLine("${symbol.nameAr} (${symbol.nameEn})")
                        appendLine("المعيار: ${symbol.standardCode}")
                        appendLine("الوصف: ${symbol.description}")
                        if (symbol.terminals.isNotBlank()) appendLine("الأطراف: ${symbol.terminals}")
                        appendLine("الاستخدام: ${symbol.practicalUse}")
                        if (symbol.wiringNotes.isNotBlank()) appendLine("ملاحظة: ${symbol.wiringNotes}")
                    }
                    val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cb.setPrimaryClip(ClipData.newPlainText(symbol.nameEn, text))
                    Toast.makeText(context, R.string.symbol_copied_toast, Toast.LENGTH_SHORT).show()
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
            ) {
                Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.copy_symbol_info), fontWeight = FontWeight.Bold)
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier
                    .height(48.dp)
                    .clickable(onClick = onClose)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 20.dp)
                ) {
                    Text(stringResource(R.string.close), fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun DetailInfoBlock(
    title: String,
    body: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Surface(
                shape = CircleShape,
                color = tint.copy(alpha = 0.14f),
                modifier = Modifier.size(30.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = tint
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    lineHeight = 20.sp
                )
            }
        }
    }
}

@Composable
private fun WireLegendBar() {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            LegendDot("فاز L", SafetyOrange)
            LegendDot("نيوترال N", ElectricBlue)
            LegendDot("تحكم / راجع", ElectricAmber)
            LegendDot("أرضي PE", SafetyGreen)
        }
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Surface(shape = CircleShape, color = color, modifier = Modifier.size(10.dp)) {}
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SchematicDiagramCard(
    diagram: SchematicDiagram,
    onSymbolTap: (String) -> Unit,
    onZoomTap: () -> Unit
) {
    var expanded by remember { mutableStateOf(true) }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("schematic_card_${diagram.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = diagram.titleAr,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${diagram.titleEn} · ${diagram.standardRef}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onZoomTap)
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    SchematicDiagramCanvas(
                        diagramType = diagram.diagramType,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(144.dp)
                            .padding(8.dp)
                    )
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .size(32.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.ZoomIn,
                                contentDescription = stringResource(R.string.ref_open_fullscreen),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = diagram.summary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 19.sp
            )

            AnimatedVisibility(
                visible = expanded,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column(
                    modifier = Modifier.padding(top = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    Text(
                        text = stringResource(R.string.schematic_steps_label),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    diagram.steps.forEachIndexed { idx, step ->
                        Text(
                            text = "${idx + 1}. $step",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            lineHeight = 19.sp
                        )
                    }

                    Text(
                        text = stringResource(R.string.schematic_symbols_used_label),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        diagram.symbolIds.forEach { symId ->
                            val sym = SymbolsLibraryCatalog.findById(symId)
                            if (sym != null) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clickable { onSymbolTap(symId) }
                                ) {
                                    Text(
                                        text = sym.nameAr,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
