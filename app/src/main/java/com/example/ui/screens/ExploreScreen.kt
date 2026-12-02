package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items as lazyRowItems
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.BarterCategory
import com.example.data.model.ExploreSortOption
import com.example.data.model.PeerTrustStats
import com.example.data.model.SmartMatchResult
import com.example.data.model.SwapListing
import com.example.data.model.UserProfile
import com.example.ui.components.CategoryFilterRow
import com.example.ui.components.EmptyBarterState
import com.example.ui.components.SwapListingCard
import com.example.ui.viewmodel.UiState

@Composable
fun ExploreScreen(
    communityState: UiState<List<SwapListing>>,
    profile: UserProfile?,
    smartMatches: List<SmartMatchResult>,
    peerTrustMap: Map<String, PeerTrustStats>,
    currentUserId: String,
    searchQuery: String,
    selectedCategory: BarterCategory?,
    onlyMyCity: Boolean,
    onlyFavorites: Boolean,
    sortOption: ExploreSortOption,
    onSearchQueryChange: (String) -> Unit,
    onSelectCategory: (BarterCategory?) -> Unit,
    onToggleOnlyMyCity: () -> Unit,
    onToggleOnlyFavorites: () -> Unit,
    onSelectSortOption: (ExploreSortOption) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onOpenListing: (String) -> Unit,
    onAddListing: () -> Unit,
    onOpenMatches: () -> Unit,
    modifier: Modifier = Modifier
) {
    val smartMatchScoreMap = remember(smartMatches) {
        smartMatches.associate { it.listing.id to it.score }
    }
    val favoriteIds = remember(profile?.favoriteListingIds) {
        profile?.favoriteListingIds?.toSet() ?: emptySet()
    }
    val userCity = profile?.city?.trim().orEmpty()

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val columns = if (maxWidth >= 600.dp) 2 else 1

        when (communityState) {
            is UiState.Loading -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> {
                Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    EmptyBarterState(
                        title = "تعذّر تحميل الإعلانات",
                        subtitle = communityState.message
                    )
                }
            }
            is UiState.Success -> {
                val filtered = remember(
                    communityState.data,
                    searchQuery,
                    selectedCategory,
                    onlyMyCity,
                    onlyFavorites,
                    favoriteIds,
                    sortOption,
                    smartMatchScoreMap,
                    userCity,
                    currentUserId
                ) {
                    val q = searchQuery.trim()
                    val base = communityState.data.filter { item ->
                        val catOk = selectedCategory == null || item.category == selectedCategory.name
                        val cityOk = !onlyMyCity || userCity.isBlank() || item.city.equals(userCity, ignoreCase = true)
                        val favOk = !onlyFavorites || item.id in favoriteIds
                        val queryOk = q.isBlank() ||
                            item.title.contains(q, ignoreCase = true) ||
                            item.wantedTitle.contains(q, ignoreCase = true) ||
                            item.description.contains(q, ignoreCase = true) ||
                            item.categoryEnum.arabicLabel.contains(q, ignoreCase = true) ||
                            item.city.contains(q, ignoreCase = true)
                        catOk && cityOk && favOk && queryOk
                    }
                    when (sortOption) {
                        ExploreSortOption.NEWEST -> base
                        ExploreSortOption.BEST_MATCH -> base.sortedByDescending { smartMatchScoreMap[it.id] ?: 0 }
                        ExploreSortOption.HIGH_VALUE -> base.sortedByDescending { it.valueTierEnum.ordinal }
                    }
                }

                LazyVerticalGrid(
                    columns = GridCells.Fixed(columns),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 96.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item(span = { GridItemSpan(columns) }) {
                        ExploreHeroHeader(
                            availableCount = communityState.data.size,
                            matchCount = smartMatches.size,
                            onOpenMatches = onOpenMatches
                        )
                    }

                    item(span = { GridItemSpan(columns) }) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            CategoryFilterRow(
                                selectedCategory = selectedCategory,
                                onSelectCategory = onSelectCategory
                            )

                            ExploreProductDropdownPicker(
                                selectedCategory = selectedCategory,
                                searchQuery = searchQuery,
                                onSelectProduct = onSearchQueryChange
                            )

                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                item {
                                    FilterChip(
                                        selected = onlyFavorites,
                                        onClick = onToggleOnlyFavorites,
                                        label = { Text("المفضلة (${favoriteIds.size})") },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Rounded.Favorite,
                                                contentDescription = null,
                                                modifier = Modifier.size(17.dp)
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.errorContainer,
                                            selectedLabelColor = MaterialTheme.colorScheme.onErrorContainer,
                                            selectedLeadingIconColor = MaterialTheme.colorScheme.error
                                        ),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("filter_favorites_chip")
                                    )
                                }
                                if (userCity.isNotBlank()) {
                                    item {
                                        FilterChip(
                                            selected = onlyMyCity,
                                            onClick = onToggleOnlyMyCity,
                                            label = { Text("في مدينتي ($userCity)") },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Rounded.LocationOn,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(17.dp)
                                                )
                                            },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                                selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                                            ),
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("filter_my_city_chip")
                                        )
                                    }
                                }
                                lazyRowItems(ExploreSortOption.entries) { option ->
                                    FilterChip(
                                        selected = sortOption == option,
                                        onClick = { onSelectSortOption(option) },
                                        label = { Text(option.arabicLabel) },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Rounded.Sort,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("sort_chip_${option.name.lowercase()}")
                                    )
                                }
                            }
                        }
                    }

                    if (filtered.isEmpty()) {
                        item(span = { GridItemSpan(columns) }) {
                            EmptyBarterState(
                                title = if (communityState.data.isEmpty()) {
                                    "ابدأ أول تبادل في مجتمع تبادلني!"
                                } else if (onlyFavorites) {
                                    "قائمة المفضلة فارغة"
                                } else {
                                    "لا توجد أغراض مطابقة لبحثك"
                                },
                                subtitle = if (communityState.data.isEmpty()) {
                                    "أضف غرضاً لم تعد بحاجة إليه وحدد ما تود استبداله به."
                                } else if (onlyFavorites) {
                                    "اضغط على أيقونة القلب في أي غرض لحفظه والرجوع إليه لاحقاً."
                                } else {
                                    "جرّب تغيير التصنيف أو كلمات البحث، أو أضف غرضك ليراه الآخرون."
                                },
                                actionLabel = "أضف غرضاً الآن",
                                onAction = onAddListing,
                                modifier = Modifier.padding(top = 12.dp)
                            )
                        }
                    } else {
                        items(filtered, key = { it.id }) { listing ->
                            SwapListingCard(
                                listing = listing,
                                isSmartMatch = listing.id in smartMatchScoreMap,
                                isFavorite = listing.id in favoriteIds,
                                onToggleFavorite = { onToggleFavorite(listing.id) },
                                ownerTrustStats = peerTrustMap[listing.ownerId],
                                onClick = { onOpenListing(listing.id) },
                                modifier = Modifier.padding(
                                    horizontal = if (columns == 1) 16.dp else 8.dp
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExploreHeroHeader(
    availableCount: Int,
    matchCount: Int,
    onOpenMatches: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .clip(RoundedCornerShape(24.dp))
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_hero_banner),
            contentDescription = "تبادلني",
            modifier = Modifier
                .fillMaxWidth()
                .height(176.dp),
            contentScale = ContentScale.Crop
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(176.dp)
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.88f),
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                        )
                    )
                )
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(176.dp)
                .padding(18.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "سوق المقايضة الذكي",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onPrimary
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "$availableCount غرض متاح للتبادل الآن",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f)
                )
            }

            if (matchCount > 0) {
                Surface(
                    onClick = onOpenMatches,
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "لديك $matchCount تطابق ذكي — اعرضها",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSecondary
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExploreProductDropdownPicker(
    selectedCategory: BarterCategory?,
    searchQuery: String,
    onSelectProduct: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val products = remember(selectedCategory) {
        if (selectedCategory != null) {
            selectedCategory.popularProducts.map { it to selectedCategory }
        } else {
            BarterCategory.entries.flatMap { cat ->
                cat.popularProducts.map { it to cat }
            }
        }
    }
    val filteredProducts = remember(products, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) products
        else products.filter { (name, _) -> name.contains(q, ignoreCase = true) }.ifEmpty { products }
    }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { next ->
                onSelectProduct(next)
                if (!expanded) expanded = true
            },
            label = {
                Text(
                    if (selectedCategory != null) {
                        "ابحث يدوياً أو اختر من منتجات ${selectedCategory.arabicLabel}"
                    } else {
                        "ابحث يدوياً أو اختر منتجاً من القائمة المنسدلة"
                    }
                )
            },
            placeholder = {
                Text(
                    text = stringResource(R.string.search_placeholder),
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            leadingIcon = {
                Icon(Icons.Rounded.Search, contentDescription = null)
            },
            trailingIcon = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { onSelectProduct("") },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "مسح البحث")
                        }
                    }
                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
            ),
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryEditable, enabled = true)
                .fillMaxWidth()
                .testTag("explore_search_input")
        )

        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            DropdownMenuItem(
                text = { Text("عرض جميع المنتجات") },
                onClick = {
                    onSelectProduct("")
                    expanded = false
                }
            )
            filteredProducts.forEach { (productName, category) ->
                DropdownMenuItem(
                    text = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = category.icon,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Column {
                                Text(productName, style = MaterialTheme.typography.bodyMedium)
                                if (selectedCategory == null) {
                                    Text(
                                        category.arabicLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    },
                    onClick = {
                        onSelectProduct(productName)
                        expanded = false
                    }
                )
            }
        }
    }
}

