package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.BarterCategory
import com.example.data.model.ListingStatus
import com.example.data.model.PeerTrustStats
import com.example.data.model.SwapListing
import com.example.ui.components.BarterItemVisual
import com.example.ui.components.EmptyBarterState
import com.example.ui.components.ListingStatusBadge
import com.example.ui.components.ProductDropdownWithManualField
import com.example.ui.components.TrustRatingBadge
import com.example.ui.components.decodeBase64ToImageBitmap

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ListingDetailScreen(
    listing: SwapListing?,
    myAvailableListings: List<SwapListing>,
    isFavorite: Boolean,
    ownerTrustStats: PeerTrustStats?,
    currentUserId: String,
    isMutating: Boolean,
    onBack: () -> Unit,
    onEdit: (String) -> Unit,
    onToggleFavorite: () -> Unit,
    onProposeSwap: (
        target: SwapListing,
        offeredListings: List<SwapListing>,
        customTitle: String,
        customCategory: BarterCategory,
        note: String
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    var showProposeSheet by remember { mutableStateOf(false) }
    var zoomedPhotoBase64 by remember { mutableStateOf<String?>(null) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text("تفاصيل الغرض") },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع")
                    }
                },
                actions = {
                    if (listing != null) {
                        IconButton(
                            onClick = onToggleFavorite,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("detail_favorite_button")
                        ) {
                            Icon(
                                imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = if (isFavorite) "إزالة من المفضلة" else "إضافة للمفضلة",
                                tint = if (isFavorite) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                            )
                        }
                        if (listing.ownerId == currentUserId && listing.statusEnum != ListingStatus.SWAPPED) {
                            IconButton(
                                onClick = { onEdit(listing.id) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = "تعديل الغرض")
                            }
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        if (listing == null) {
            Box(Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                EmptyBarterState(
                    title = "الغرض غير موجود",
                    subtitle = "ربما تم حذفه أو إتمام مقايضته.",
                    actionLabel = "العودة",
                    onAction = onBack
                )
            }
            return@Scaffold
        }

        val isMine = listing.ownerId == currentUserId
        val photos = listing.allPhotos

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.widthIn(max = 620.dp).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (photos.isEmpty()) {
                    BarterItemVisual(
                        photoBase64 = null,
                        category = listing.categoryEnum,
                        contentDescription = listing.title,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                    )
                } else {
                    val pagerState = rememberPagerState(pageCount = { photos.size })
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(240.dp)
                            .clip(RoundedCornerShape(18.dp))
                    ) {
                        HorizontalPager(
                            state = pagerState,
                            modifier = Modifier.fillMaxSize()
                        ) { page ->
                            val photo = photos[page]
                            BarterItemVisual(
                                photoBase64 = photo,
                                category = listing.categoryEnum,
                                contentDescription = "${listing.title} (${page + 1})",
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clickable { zoomedPhotoBase64 = photo }
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.86f),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ZoomIn,
                                    contentDescription = "تكبير الصورة",
                                    modifier = Modifier.size(15.dp)
                                )
                                if (photos.size > 1) {
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "${pagerState.currentPage + 1} / ${photos.size}",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            }
                        }
                    }
                    if (photos.size > 1) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            repeat(photos.size) { index ->
                                val active = pagerState.currentPage == index
                                Box(
                                    modifier = Modifier
                                        .padding(horizontal = 3.dp)
                                        .size(if (active) 9.dp else 6.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (active) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.outlineVariant
                                        )
                                )
                            }
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ListingStatusBadge(status = listing.statusEnum)
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Text(
                            text = listing.categoryEnum.arabicLabel,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Text(
                            text = listing.conditionEnum.arabicLabel,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                Text(
                    text = listing.title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )

                if (listing.description.isNotBlank()) {
                    Text(
                        text = listing.description,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Dual Have vs Want card
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.SwapHoriz,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "ما يبحث عنه المالك بالمقابل",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                        Text(
                            text = listing.wantedTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "التصنيف المطلوب: ${listing.wantedCategoryEnum?.arabicLabel ?: "أي تصنيف"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                            )
                            if (listing.flexibleSwap) {
                                Text(
                                    text = "• يقبل عروضاً مرنة",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }

                HorizontalDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Person,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = listing.ownerName,
                            style = MaterialTheme.typography.titleSmall
                        )
                        if (ownerTrustStats != null && ownerTrustStats.reviewCount > 0) {
                            TrustRatingBadge(stats = ownerTrustStats, compact = false)
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = listing.city,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Verified,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "${listing.valueTierEnum.arabicLabel} (${listing.valueTierEnum.badgeHint})",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }

                Spacer(Modifier.height(6.dp))

                if (!isMine && listing.statusEnum == ListingStatus.AVAILABLE) {
                    Button(
                        onClick = { showProposeSheet = true },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("propose_swap_button")
                    ) {
                        Icon(Icons.Rounded.SwapHoriz, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("اقترح تبادلاً الآن", style = MaterialTheme.typography.titleMedium)
                    }
                } else if (isMine && listing.statusEnum != ListingStatus.SWAPPED) {
                    OutlinedButton(
                        onClick = { onEdit(listing.id) },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("تعديل هذا الإعلان")
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    if (zoomedPhotoBase64 != null) {
        val bitmap = remember(zoomedPhotoBase64) { decodeBase64ToImageBitmap(zoomedPhotoBase64) }
        if (bitmap != null) {
            Dialog(
                onDismissRequest = { zoomedPhotoBase64 = null },
                properties = DialogProperties(usePlatformDefaultWidth = false)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.92f))
                        .clickable { zoomedPhotoBase64 = null },
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        bitmap = bitmap,
                        contentDescription = "عرض مكبّر للصورة",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    )
                    IconButton(
                        onClick = { zoomedPhotoBase64 = null },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(16.dp)
                            .minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "إغلاق",
                            tint = MaterialTheme.colorScheme.surface
                        )
                    }
                }
            }
        }
    }

    if (showProposeSheet && listing != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var selectedMyListingIds by remember {
            mutableStateOf(
                myAvailableListings.firstOrNull()?.let { setOf(it.id) } ?: emptySet()
            )
        }
        var useCustomOffer by remember { mutableStateOf(myAvailableListings.isEmpty()) }
        var customOfferTitle by remember { mutableStateOf("") }
        var customOfferCategory by remember { mutableStateOf(BarterCategory.ELECTRONICS) }
        var note by remember { mutableStateOf("") }
        var offerError by remember { mutableStateOf<String?>(null) }

        ModalBottomSheet(
            onDismissRequest = { showProposeSheet = false },
            sheetState = sheetState
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "تقديم عرض تبادل على: ${listing.title}",
                    style = MaterialTheme.typography.titleLarge
                )
                Text(
                    text = "المالك يبحث عن: ${listing.wantedTitle}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary
                )

                if (myAvailableListings.isNotEmpty()) {
                    Text(
                        text = "اختر غرضاً أو أكثر من أغراضك المعروضة (حتى 5 أغراض):",
                        style = MaterialTheme.typography.labelLarge
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        myAvailableListings.forEach { myItem ->
                            val selected = !useCustomOffer && myItem.id in selectedMyListingIds
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    useCustomOffer = false
                                    selectedMyListingIds = if (selected) {
                                        selectedMyListingIds - myItem.id
                                    } else if (selectedMyListingIds.size < 5) {
                                        selectedMyListingIds + myItem.id
                                    } else {
                                        selectedMyListingIds
                                    }
                                },
                                label = { Text(myItem.title) },
                                leadingIcon = if (selected) {
                                    { Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                } else null,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                        }
                        FilterChip(
                            selected = useCustomOffer,
                            onClick = { useCustomOffer = true },
                            label = { Text("عرض غرض/خدمة أخرى") },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        )
                    }
                }

                if (useCustomOffer || myAvailableListings.isEmpty()) {
                    Text("تصنيف ما تعرضه:", style = MaterialTheme.typography.labelMedium)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        BarterCategory.entries.forEach { cat ->
                            FilterChip(
                                selected = customOfferCategory == cat,
                                onClick = { customOfferCategory = cat },
                                label = { Text(cat.arabicLabel) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                        }
                    }
                    ProductDropdownWithManualField(
                        value = customOfferTitle,
                        onValueChange = { customOfferTitle = it },
                        category = customOfferCategory,
                        label = "ماذا تعرض بالمقابل؟ *",
                        placeholder = "اختر من القائمة أو اكتب الغرض يدوياً...",
                        maxLength = 100,
                        testTag = "custom_offer_title_input"
                    )
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { if (it.length <= 400) note = it },
                    label = { Text("رسالة سريعة للمالك (اختياري)") },
                    placeholder = { Text("مثال: الغرض بحالة ممتازة ومستعد للمقابلة اليوم...") },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                if (offerError != null) {
                    Text(
                        text = offerError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Button(
                    onClick = {
                        val chosenListings = if (!useCustomOffer) {
                            myAvailableListings.filter { it.id in selectedMyListingIds }
                        } else {
                            emptyList()
                        }
                        val titleToValidate = if (chosenListings.isNotEmpty()) {
                            chosenListings.joinToString(" + ") { it.title }
                        } else {
                            customOfferTitle.trim()
                        }
                        if (titleToValidate.length < 2) {
                            offerError = "يرجى اختيار غرض واحد على الأقل أو كتابة ما تعرضه."
                        } else {
                            offerError = null
                            showProposeSheet = false
                            onProposeSwap(
                                listing,
                                chosenListings,
                                customOfferTitle.trim(),
                                customOfferCategory,
                                note
                            )
                        }
                    },
                    enabled = !isMutating,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("confirm_propose_swap_button")
                ) {
                    if (isMutating) {
                        CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                    } else {
                        Text("إرسال عرض المقايضة")
                    }
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}
