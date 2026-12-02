package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.example.data.model.SwapMessage
import com.example.data.model.SwapProposal
import com.example.data.model.SwapReview
import com.example.data.model.SwapStatus
import com.example.ui.components.EmptyBarterState
import com.example.ui.components.SwapStatusBadge
import com.example.ui.viewmodel.UiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SwapsScreen(
    swapsState: UiState<List<SwapProposal>>,
    currentUserId: String,
    onOpenSwapChat: (String) -> Unit,
    onExploreClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) }

    Column(modifier = modifier.fillMaxSize()) {
        SecondaryTabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("واردة إليّ") }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("عروضي") }
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                text = { Text("السجل") }
            )
        }

        when (swapsState) {
            is UiState.Loading -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> {
                Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    EmptyBarterState(
                        title = "تعذّر تحميل المقايضات",
                        subtitle = swapsState.message
                    )
                }
            }
            is UiState.Success -> {
                val filtered = remember(swapsState.data, selectedTab, currentUserId) {
                    when (selectedTab) {
                        0 -> swapsState.data.filter {
                            it.receiverId == currentUserId &&
                                (it.statusEnum == SwapStatus.PENDING || it.statusEnum == SwapStatus.ACCEPTED)
                        }
                        1 -> swapsState.data.filter {
                            it.initiatorId == currentUserId &&
                                (it.statusEnum == SwapStatus.PENDING || it.statusEnum == SwapStatus.ACCEPTED)
                        }
                        else -> swapsState.data.filter {
                            it.statusEnum in listOf(SwapStatus.COMPLETED, SwapStatus.DECLINED, SwapStatus.CANCELLED)
                        }
                    }
                }

                if (filtered.isEmpty()) {
                    EmptyBarterState(
                        title = when (selectedTab) {
                            0 -> "لا توجد عروض واردة حالياً"
                            1 -> "لم ترسل عروض مقايضة بعد"
                            else -> "سجل المقايضات فارغ"
                        },
                        subtitle = "تصفح الأغراض المتاحة واقترح تبادلاً أو انتظر عروض الأعضاء على أغراضك.",
                        actionLabel = "استكشف الأغراض",
                        onAction = onExploreClick,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 96.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(filtered, key = { it.id }) { swap ->
                            SwapProposalCard(
                                swap = swap,
                                currentUserId = currentUserId,
                                onClick = { onOpenSwapChat(swap.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SwapProposalCard(
    swap: SwapProposal,
    currentUserId: String,
    onClick: () -> Unit
) {
    val isReceiver = swap.receiverId == currentUserId
    val peerName = if (isReceiver) swap.initiatorName else swap.receiverName

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("swap_card_${swap.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isReceiver) "عرض من $peerName" else "عرضك إلى $peerName",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                SwapStatusBadge(status = swap.statusEnum)
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainer
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isReceiver) "يعرض عليك:" else "عرضت:",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = swap.offeredItemTitle,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.SwapHoriz,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary
                    )
                    Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                        Text(
                            text = if (isReceiver) "مقابل غرضك:" else "مقابل:",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = swap.targetListingTitle,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (swap.note.isNotBlank()) {
                Text(
                    text = "\"${swap.note}\"",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Rounded.Forum,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "فتح المحادثة والتفاصيل",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

private val QuickReplyPrompts = listOf(
    "متى يناسبك الموعد؟",
    "هل نقابل في مكان عام؟",
    "هل الغرض متاح للمعاينة؟",
    "ممتاز، تم الاتفاق!"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SwapChatScreen(
    swapState: UiState<SwapProposal?>,
    messagesState: UiState<List<SwapMessage>>,
    reviews: List<SwapReview>,
    currentUserId: String,
    isMutating: Boolean,
    isSending: Boolean,
    onBack: () -> Unit,
    onRespond: (String, Boolean) -> Unit,
    onCancel: (String) -> Unit,
    onConfirmComplete: (SwapProposal) -> Unit,
    onSubmitReview: (SwapProposal, Int, String) -> Unit,
    onSendMessage: (String, () -> Unit) -> Unit,
    modifier: Modifier = Modifier
) {
    var messageInput by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    val messages = (messagesState as? UiState.Success)?.data ?: emptyList()
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .imePadding(),
        topBar = {
            TopAppBar(
                title = {
                    val swap = (swapState as? UiState.Success)?.data
                    val peer = if (swap == null) "تفاصيل المقايضة"
                    else if (swap.receiverId == currentUserId) swap.initiatorName else swap.receiverName
                    Text("محادثة مع $peer", maxLines = 1, overflow = TextOverflow.Ellipsis)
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
        val swap = (swapState as? UiState.Success)?.data
        when (swapState) {
            is UiState.Loading -> {
                Box(Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> {
                Box(Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                    EmptyBarterState(title = "تعذّر تحميل المقايضة", subtitle = swapState.message)
                }
            }
            is UiState.Success -> {
                if (swap == null) {
                    Box(Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                        EmptyBarterState(title = "المقايضة غير موجودة", subtitle = "قد تكون حُذفت أو انتهت.")
                    }
                    return@Scaffold
                }

                val isReceiver = swap.receiverId == currentUserId
                val isInitiator = swap.initiatorId == currentUserId
                val canChat = swap.statusEnum in listOf(SwapStatus.PENDING, SwapStatus.ACCEPTED)

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    // Header Card with Swap details & action buttons
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        tonalElevation = 2.dp,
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
                                Text(
                                    text = "${swap.offeredItemTitle}  ⇄  ${swap.targetListingTitle}",
                                    style = MaterialTheme.typography.titleSmall,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.width(8.dp))
                                SwapStatusBadge(status = swap.statusEnum)
                            }

                            if (swap.statusEnum == SwapStatus.PENDING && isReceiver) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Button(
                                        onClick = { onRespond(swap.id, true) },
                                        enabled = !isMutating,
                                        modifier = Modifier
                                            .weight(1f)
                                            .minimumInteractiveComponentSize()
                                            .testTag("accept_swap_button")
                                    ) {
                                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("قبول التبادل")
                                    }
                                    OutlinedButton(
                                        onClick = { onRespond(swap.id, false) },
                                        enabled = !isMutating,
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                        modifier = Modifier
                                            .weight(1f)
                                            .minimumInteractiveComponentSize()
                                            .testTag("decline_swap_button")
                                    ) {
                                        Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("رفض")
                                    }
                                }
                            } else if (swap.statusEnum == SwapStatus.PENDING && isInitiator) {
                                OutlinedButton(
                                    onClick = { onCancel(swap.id) },
                                    enabled = !isMutating,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                ) {
                                    Text("إلغاء هذا العرض")
                                }
                            } else if (swap.statusEnum == SwapStatus.ACCEPTED) {
                                Button(
                                    onClick = { onConfirmComplete(swap) },
                                    enabled = !isMutating,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.secondary,
                                        contentColor = MaterialTheme.colorScheme.onSecondary
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .testTag("complete_swap_button")
                                ) {
                                    Icon(Icons.Rounded.Handshake, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("تم التسليم — تأكيد إتمام التبادل")
                                }
                            } else if (swap.statusEnum == SwapStatus.COMPLETED) {
                                val existingReview = remember(reviews, swap.id, currentUserId) {
                                    reviews.firstOrNull { it.swapId == swap.id && it.reviewerId == currentUserId }
                                }
                                if (existingReview != null) {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier.padding(12.dp)
                                        ) {
                                            Text(
                                                text = "تم توثيق تقييمك لهذه المقايضة",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                repeat(existingReview.rating.toInt().coerceIn(1, 5)) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Star,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.tertiary,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                } else {
                                    PeerReviewFormCard(
                                        isMutating = isMutating,
                                        onSubmit = { rating, comment ->
                                            onSubmitReview(swap, rating, comment)
                                        }
                                    )
                                }
                            }
                        }
                    }

                    if (canChat) {
                        Surface(
                            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Shield,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "نصيحة أمان: التزم بالمقابلة في مكان عام وافحص الغرض قبل تأكيد الاستلام.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Messages List
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (swap.note.isNotBlank()) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "ملاحظة العرض من ${swap.initiatorName}: ${swap.note}",
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }
                        }
                        if (messages.isEmpty()) {
                            item {
                                Text(
                                    text = "ابدأ المحادثة للاتفاق على تفاصيل المعاينة ومكان التسليم.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(vertical = 20.dp)
                                )
                            }
                        } else {
                            items(messages, key = { it.id }) { msg ->
                                val isMine = msg.senderId == currentUserId
                                Box(
                                    modifier = Modifier.fillMaxWidth(),
                                    contentAlignment = if (isMine) Alignment.CenterEnd else Alignment.CenterStart
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(
                                            topStart = 18.dp,
                                            topEnd = 18.dp,
                                            bottomStart = if (isMine) 18.dp else 4.dp,
                                            bottomEnd = if (isMine) 4.dp else 18.dp
                                        ),
                                        color = if (isMine) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainerHigh
                                        },
                                        modifier = Modifier.widthIn(max = 300.dp)
                                    ) {
                                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                                            if (!isMine) {
                                                Text(
                                                    text = msg.senderName,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                                Spacer(Modifier.height(2.dp))
                                            }
                                            Text(
                                                text = msg.text,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = if (isMine) {
                                                    MaterialTheme.colorScheme.onPrimary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurface
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (canChat) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        ) {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(QuickReplyPrompts) { quickText ->
                                    AssistChip(
                                        onClick = {
                                            if (!isSending) {
                                                onSendMessage(quickText) {}
                                            }
                                        },
                                        label = {
                                            Text(
                                                text = quickText,
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = messageInput,
                                    onValueChange = { if (it.length <= 500) messageInput = it },
                                    placeholder = { Text("اكتب رسالتك...") },
                                    maxLines = 3,
                                    shape = RoundedCornerShape(24.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("chat_message_input")
                                )
                                Surface(
                                    onClick = {
                                        val txt = messageInput.trim()
                                        if (txt.isNotEmpty() && !isSending) {
                                            onSendMessage(txt) { messageInput = "" }
                                        }
                                    },
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .size(50.dp)
                                        .minimumInteractiveComponentSize()
                                        .testTag("send_chat_message_button")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        if (isSending) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(20.dp),
                                                color = MaterialTheme.colorScheme.onPrimary,
                                                strokeWidth = 2.dp
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                                contentDescription = "إرسال",
                                                tint = MaterialTheme.colorScheme.onPrimary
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
    }
}

@Composable
private fun PeerReviewFormCard(
    isMutating: Boolean,
    onSubmit: (rating: Int, comment: String) -> Unit
) {
    var selectedRating by remember { mutableIntStateOf(5) }
    var comment by remember { mutableStateOf("") }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "قيّم تجربتك في هذه المقايضة:",
                style = MaterialTheme.typography.titleSmall
            )
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                for (star in 1..5) {
                    IconButton(
                        onClick = { selectedRating = star },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("review_star_$star")
                    ) {
                        Icon(
                            imageVector = if (star <= selectedRating) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                            contentDescription = "تقييم $star من 5",
                            tint = if (star <= selectedRating) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }
            OutlinedTextField(
                value = comment,
                onValueChange = { if (it.length <= 250) comment = it },
                placeholder = { Text("اكتب تعليقاً قصيراً (اختياري)...") },
                maxLines = 2,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = { onSubmit(selectedRating, comment) },
                enabled = !isMutating,
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("submit_review_button")
            ) {
                Text("إرسال التقييم")
            }
        }
    }
}
