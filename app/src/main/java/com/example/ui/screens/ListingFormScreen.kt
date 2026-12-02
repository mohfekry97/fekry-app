package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.BarterCategory
import com.example.data.model.ItemCondition
import com.example.data.model.ListingStatus
import com.example.data.model.SwapListing
import com.example.data.model.ValueTier
import com.example.ui.components.BarterItemVisual
import com.example.ui.components.ProductDropdownWithManualField
import com.example.ui.components.compressBitmapToBase64
import com.example.ui.components.compressUriToBase64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ListingFormScreen(
    existingListing: SwapListing?,
    defaultCity: String,
    isMutating: Boolean,
    onBack: () -> Unit,
    onSaveCreate: (
        title: String,
        description: String,
        category: BarterCategory,
        condition: ItemCondition,
        valueTier: ValueTier,
        wantedTitle: String,
        wantedCategory: String,
        flexibleSwap: Boolean,
        city: String,
        photosBase64: List<String>
    ) -> Unit,
    onSaveUpdate: (
        listingId: String,
        title: String,
        description: String,
        category: BarterCategory,
        condition: ItemCondition,
        valueTier: ValueTier,
        wantedTitle: String,
        wantedCategory: String,
        flexibleSwap: Boolean,
        city: String,
        status: ListingStatus,
        photosBase64: List<String>
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isEditing = existingListing != null

    var title by remember(existingListing) { mutableStateOf(existingListing?.title ?: "") }
    var description by remember(existingListing) { mutableStateOf(existingListing?.description ?: "") }
    var category by remember(existingListing) {
        mutableStateOf(existingListing?.categoryEnum ?: BarterCategory.ELECTRONICS)
    }
    var condition by remember(existingListing) {
        mutableStateOf(existingListing?.conditionEnum ?: ItemCondition.LIKE_NEW)
    }
    var valueTier by remember(existingListing) {
        mutableStateOf(existingListing?.valueTierEnum ?: ValueTier.MEDIUM)
    }
    var wantedTitle by remember(existingListing) { mutableStateOf(existingListing?.wantedTitle ?: "") }
    var wantedCategory by remember(existingListing) {
        mutableStateOf(existingListing?.wantedCategory ?: "ALL")
    }
    var flexibleSwap by remember(existingListing) {
        mutableStateOf(existingListing?.flexibleSwap ?: true)
    }
    var city by remember(existingListing, defaultCity) {
        mutableStateOf(existingListing?.city ?: defaultCity.ifBlank { "القاهرة" })
    }
    var photosBase64 by remember(existingListing) {
        mutableStateOf(existingListing?.allPhotos ?: emptyList())
    }
    var validationError by remember { mutableStateOf<String?>(null) }

    val multiPhotoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 4)
    ) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                val encodedList = withContext(Dispatchers.IO) {
                    uris.mapNotNull { uri -> compressUriToBase64(context, uri) }
                }
                if (encodedList.isNotEmpty()) {
                    photosBase64 = (photosBase64 + encodedList).take(4)
                    validationError = null
                } else {
                    validationError = "تعذّر ضغط الصور المختارة، جرّب صوراً أخرى."
                }
            }
        }
    }

    val cameraPreviewLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) {
            scope.launch {
                val encoded = withContext(Dispatchers.IO) { compressBitmapToBase64(bitmap) }
                if (encoded != null) {
                    photosBase64 = (photosBase64 + encoded).take(4)
                    validationError = null
                } else {
                    validationError = "تعذّر معالجة الصورة الملتقطة."
                }
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(if (isEditing) "تعديل الغرض" else "أضف غرضاً للتبادل")
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Multi-Photo Picker + Zero-Permission Camera section (up to 4 photos)
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "صور الغرض (${photosBase64.size}/4)",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "أضف حتى 4 صور واضحة لزيادة الثقة وسرعة المقايضة",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (photosBase64.isEmpty()) {
                            BarterItemVisual(
                                photoBase64 = null,
                                category = category,
                                contentDescription = "معاينة صورة الغرض",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(110.dp)
                            )
                        } else {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                itemsIndexed(photosBase64) { index, encoded ->
                                    Box(modifier = Modifier.size(96.dp)) {
                                        BarterItemVisual(
                                            photoBase64 = encoded,
                                            category = category,
                                            contentDescription = "صورة الغرض ${index + 1}",
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        Surface(
                                            onClick = {
                                                photosBase64 = photosBase64.toMutableList().apply {
                                                    removeAt(index)
                                                }
                                            },
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.errorContainer,
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(4.dp)
                                                .minimumInteractiveComponentSize()
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier.size(26.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Close,
                                                    contentDescription = "حذف الصورة",
                                                    tint = MaterialTheme.colorScheme.onErrorContainer,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    multiPhotoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                enabled = photosBase64.size < 4,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("pick_gallery_photos_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AddPhotoAlternate,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("من المعرض")
                            }
                            OutlinedButton(
                                onClick = { cameraPreviewLauncher.launch(null) },
                                enabled = photosBase64.size < 4,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("capture_camera_photo_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CameraAlt,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("التقاط صورة")
                            }
                        }
                    }
                }

                Text(
                    text = "1. ماذا لديك للتبادل؟",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )

                Text("التصنيف:", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BarterCategory.entries.forEach { cat ->
                        val selected = category == cat
                        FilterChip(
                            selected = selected,
                            onClick = { category = cat },
                            label = { Text(cat.arabicLabel) },
                            leadingIcon = {
                                Icon(cat.icon, contentDescription = null, modifier = Modifier.size(17.dp))
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        )
                    }
                }

                ProductDropdownWithManualField(
                    value = title,
                    onValueChange = { title = it },
                    category = category,
                    label = "اسم الغرض أو المهارة *",
                    placeholder = "اختر من القائمة أو اكتب الغرض يدوياً...",
                    maxLength = 80,
                    testTag = "listing_title_input"
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { if (it.length <= 600) description = it },
                    label = { Text("وصف مختصر وحالة الاستخدام") },
                    placeholder = { Text("اذكر المواصفات، الملحقات، أو سبب عدم الحاجة إليه...") },
                    minLines = 3,
                    maxLines = 5,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("listing_description_input")
                )

                Text("الحالة:", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ItemCondition.entries.forEach { cond ->
                        FilterChip(
                            selected = condition == cond,
                            onClick = { condition = cond },
                            label = { Text(cond.arabicLabel) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        )
                    }
                }

                Text("الفئة التقديرية للقيمة:", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ValueTier.entries.forEach { tier ->
                        FilterChip(
                            selected = valueTier == tier,
                            onClick = { valueTier = tier },
                            label = { Text(tier.arabicLabel) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        )
                    }
                }

                OutlinedTextField(
                    value = city,
                    onValueChange = { if (it.length <= 60) city = it },
                    label = { Text("المدينة / الحي *") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("listing_city_input")
                )

                Spacer(Modifier.height(4.dp))

                // Section 2: Wanted in exchange
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.SwapHoriz,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "2. ماذا تحتاج بالمقابل؟",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }

                        Text("تصنيف المطلوب (لتسهيل المطابقة الذكية):", style = MaterialTheme.typography.labelLarge)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(
                                selected = wantedCategory == "ALL",
                                onClick = { wantedCategory = "ALL" },
                                label = { Text("أي تصنيف") },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                            BarterCategory.entries.forEach { cat ->
                                FilterChip(
                                    selected = wantedCategory == cat.name,
                                    onClick = { wantedCategory = cat.name },
                                    label = { Text(cat.arabicLabel) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                )
                            }
                        }

                        val wantedCatEnum = remember(wantedCategory) {
                            if (wantedCategory == "ALL") null
                            else BarterCategory.entries.firstOrNull { it.name == wantedCategory }
                        }

                        ProductDropdownWithManualField(
                            value = wantedTitle,
                            onValueChange = { wantedTitle = it },
                            category = wantedCatEnum,
                            label = "الغرض أو الخدمة المطلوبة *",
                            placeholder = "اختر من القائمة أو اكتب ما تحتاجه يدوياً...",
                            maxLength = 120,
                            testTag = "listing_wanted_input"
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { flexibleSwap = !flexibleSwap },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("أقبل عروض مقايضة مرنة", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "استقبل مقترحات بأغراض أخرى غير المذكورة",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(checked = flexibleSwap, onCheckedChange = { flexibleSwap = it })
                        }
                    }
                }

                if (validationError != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = validationError!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                Button(
                    onClick = {
                        val cleanTitle = title.trim()
                        val cleanWanted = wantedTitle.trim()
                        val cleanCity = city.trim()
                        when {
                            cleanTitle.length < 2 -> validationError = "يرجى كتابة اسم الغرض (حرفان على الأقل)."
                            cleanWanted.length < 2 -> validationError = "يرجى تحديد ما تبحث عنه بالمقابل."
                            cleanCity.isEmpty() -> validationError = "يرجى كتابة اسم المدينة."
                            else -> {
                                validationError = null
                                if (existingListing != null) {
                                    onSaveUpdate(
                                        existingListing.id,
                                        cleanTitle,
                                        description,
                                        category,
                                        condition,
                                        valueTier,
                                        cleanWanted,
                                        wantedCategory,
                                        flexibleSwap,
                                        cleanCity,
                                        existingListing.statusEnum,
                                        photosBase64
                                    )
                                } else {
                                    onSaveCreate(
                                        cleanTitle,
                                        description,
                                        category,
                                        condition,
                                        valueTier,
                                        cleanWanted,
                                        wantedCategory,
                                        flexibleSwap,
                                        cleanCity,
                                        photosBase64
                                    )
                                }
                            }
                        }
                    },
                    enabled = !isMutating,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("save_listing_button")
                ) {
                    if (isMutating) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(Icons.Rounded.Check, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(if (isEditing) "حفظ التعديلات" else "نشر للتبادل الآن")
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}
