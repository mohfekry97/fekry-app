package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PauseCircleOutline
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ListingStatus
import com.example.data.model.SwapListing
import com.example.ui.components.BarterItemVisual
import com.example.ui.components.EmptyBarterState
import com.example.ui.components.ListingStatusBadge
import com.example.ui.viewmodel.UiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyItemsScreen(
    myListingsState: UiState<List<SwapListing>>,
    onOpenListing: (String) -> Unit,
    onEditListing: (String) -> Unit,
    onToggleReserve: (SwapListing) -> Unit,
    onDeleteListing: (String) -> Unit,
    onAddListing: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var pendingDelete by remember { mutableStateOf<SwapListing?>(null) }

    Column(modifier = modifier.fillMaxSize()) {
        SecondaryTabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("المتاح والمحجوز") }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("تم تبادلها") }
            )
        }

        when (myListingsState) {
            is UiState.Loading -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> {
                Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    EmptyBarterState(
                        title = "تعذّر تحميل أغراضك",
                        subtitle = myListingsState.message
                    )
                }
            }
            is UiState.Success -> {
                val filtered = remember(myListingsState.data, selectedTab) {
                    if (selectedTab == 0) {
                        myListingsState.data.filter { it.statusEnum != ListingStatus.SWAPPED }
                    } else {
                        myListingsState.data.filter { it.statusEnum == ListingStatus.SWAPPED }
                    }
                }

                if (filtered.isEmpty()) {
                    EmptyBarterState(
                        title = if (selectedTab == 0) "لم تضف أغراضاً للتبادل بعد" else "لا توجد أغراض مُتبادلة بعد",
                        subtitle = if (selectedTab == 0) {
                            "شارك الأغراض التي لم تعد تستخدمها أو مهاراتك لتبدأ استقبال عروض المقايضة."
                        } else {
                            "ستظهر هنا الأغراض التي أتممت مقايضتها بنجاح."
                        },
                        actionLabel = if (selectedTab == 0) "أضف غرضك الأول" else null,
                        onAction = if (selectedTab == 0) onAddListing else null,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 96.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(filtered, key = { it.id }) { item ->
                            MyListingRowCard(
                                listing = item,
                                onOpen = { onOpenListing(item.id) },
                                onEdit = { onEditListing(item.id) },
                                onToggleReserve = { onToggleReserve(item) },
                                onRequestDelete = { pendingDelete = item }
                            )
                        }
                    }
                }
            }
        }
    }

    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("حذف الغرض؟") },
            text = { Text("سيتم حذف \"${target.title}\" نهائياً من قائمة أغراضك.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteListing(target.id)
                        pendingDelete = null
                    }
                ) {
                    Text("حذف", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text("إلغاء")
                }
            }
        )
    }
}

@Composable
private fun MyListingRowCard(
    listing: SwapListing,
    onOpen: () -> Unit,
    onEdit: () -> Unit,
    onToggleReserve: () -> Unit,
    onRequestDelete: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onOpen)
            .testTag("my_listing_${listing.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BarterItemVisual(
                photoBase64 = listing.photoBase64,
                category = listing.categoryEnum,
                contentDescription = listing.title,
                modifier = Modifier.size(82.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ListingStatusBadge(status = listing.statusEnum)
                    Text(
                        text = listing.categoryEnum.arabicLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = listing.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "مقابل: ${listing.wantedTitle}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (listing.statusEnum != ListingStatus.SWAPPED) {
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        IconButton(
                            onClick = onEdit,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "تعديل",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(
                            onClick = onToggleReserve,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = if (listing.statusEnum == ListingStatus.AVAILABLE) {
                                    Icons.Rounded.PauseCircleOutline
                                } else {
                                    Icons.Rounded.PlayCircleOutline
                                },
                                contentDescription = if (listing.statusEnum == ListingStatus.AVAILABLE) "إيقاف مؤقت" else "إتاحة",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = onRequestDelete,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "حذف",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }
    }
}
