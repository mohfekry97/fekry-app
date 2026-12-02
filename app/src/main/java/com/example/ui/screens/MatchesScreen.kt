package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.BarterCategory
import com.example.data.model.ListingStatus
import com.example.data.model.SmartMatchResult
import com.example.data.model.SwapListing
import com.example.data.model.UserProfile
import com.example.ui.components.EmptyBarterState
import com.example.ui.components.ProductDropdownWithManualField
import com.example.ui.components.SwapListingCard
import com.example.ui.viewmodel.UiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MatchesScreen(
    smartMatches: List<SmartMatchResult>,
    myListingsState: UiState<List<SwapListing>>,
    profile: UserProfile?,
    selectedMyListingId: String?,
    onSelectMyListing: (String?) -> Unit,
    onAddWishlistKeyword: (String) -> Unit,
    onRemoveWishlistKeyword: (String) -> Unit,
    onOpenListing: (String) -> Unit,
    onAddListing: () -> Unit,
    modifier: Modifier = Modifier
) {
    var keywordInput by remember { mutableStateOf("") }
    var wishlistCategory by remember { mutableStateOf<BarterCategory?>(null) }
    val activeMine = remember(myListingsState) {
        ((myListingsState as? UiState.Success)?.data ?: emptyList())
            .filter { it.statusEnum == ListingStatus.AVAILABLE }
    }
    val keywords = profile?.wishlistKeywords ?: emptyList()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "محرك المطابقة التبادلية",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "يقارن التطبيق ما تعرضه في أغراضك وقائمة ما تبحث عنه مع طلبات المستخدمين لإيجاد أنسب صفقات التبادل.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                    )
                }
            }
        }

        // Wishlist ISO quick manager
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "قائمة المطلوب (أشياء أبحث عنها)",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(8.dp))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        item {
                            FilterChip(
                                selected = wishlistCategory == null,
                                onClick = { wishlistCategory = null },
                                label = { Text("كل التصنيفات") },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                        }
                        items(BarterCategory.entries) { cat ->
                            FilterChip(
                                selected = wishlistCategory == cat,
                                onClick = { wishlistCategory = if (wishlistCategory == cat) null else cat },
                                label = { Text(cat.arabicLabel) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ProductDropdownWithManualField(
                            value = keywordInput,
                            onValueChange = { keywordInput = it },
                            category = wishlistCategory,
                            label = "أضف منتجاً تبحث عنه",
                            placeholder = "اختر من القائمة أو اكتب يدوياً...",
                            maxLength = 60,
                            testTag = "wishlist_keyword_input",
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            onClick = {
                                if (keywordInput.trim().length >= 2) {
                                    onAddWishlistKeyword(keywordInput)
                                    keywordInput = ""
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .padding(top = 8.dp)
                                .size(52.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("add_wishlist_keyword_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "إضافة للكلمات المطلوبة",
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }

                    if (keywords.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            keywords.forEach { word ->
                                InputChip(
                                    selected = true,
                                    onClick = { onRemoveWishlistKeyword(word) },
                                    label = { Text(word) },
                                    trailingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "حذف $word",
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Filter by my offered item
        if (activeMine.isNotEmpty()) {
            item {
                Column {
                    Text(
                        text = "طابق باستخدام غرض محدد:",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item {
                            FilterChip(
                                selected = selectedMyListingId == null,
                                onClick = { onSelectMyListing(null) },
                                label = { Text("كل أغراضي") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                        }
                        items(activeMine, key = { it.id }) { myItem ->
                            FilterChip(
                                selected = selectedMyListingId == myItem.id,
                                onClick = {
                                    onSelectMyListing(if (selectedMyListingId == myItem.id) null else myItem.id)
                                },
                                label = { Text(myItem.title) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                        }
                    }
                }
            }
        }

        if (smartMatches.isEmpty()) {
            item {
                EmptyBarterState(
                    title = "لا توجد تطابقات حالياً",
                    subtitle = if (activeMine.isEmpty() && keywords.isEmpty()) {
                        "أضف غرضاً لديك للتبادل أو أضف كلمات للأشياء التي تبحث عنها لنعرض لك أفضل التطابقات."
                    } else {
                        "لم نجد تطابقاً مطابقاً الآن، جرّب إضافة كلمات بحث أخرى في قائمة المطلوب."
                    },
                    actionLabel = if (activeMine.isEmpty()) "أضف غرضك الأول" else null,
                    onAction = if (activeMine.isEmpty()) onAddListing else null
                )
            }
        } else {
            items(smartMatches, key = { it.listing.id }) { match ->
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    SwapListingCard(
                        listing = match.listing,
                        isSmartMatch = true,
                        matchLabel = if (match.isMutualCategoryMatch) "تطابق متبادل ✨" else "مناسب لك",
                        onClick = { onOpenListing(match.listing.id) }
                    )
                    if (match.matchReason.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = match.matchReason,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                    }
                }
            }
        }
    }
}
