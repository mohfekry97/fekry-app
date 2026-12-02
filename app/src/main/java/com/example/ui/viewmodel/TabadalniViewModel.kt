package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.toFriendlyArabicMessage
import com.example.data.model.BarterCategory
import com.example.data.model.ExploreSortOption
import com.example.data.model.ItemCondition
import com.example.data.model.ListingStatus
import com.example.data.model.PeerTrustStats
import com.example.data.model.SmartMatchResult
import com.example.data.model.SmartMatcher
import com.example.data.model.SwapListing
import com.example.data.model.SwapMessage
import com.example.data.model.SwapProposal
import com.example.data.model.SwapReview
import com.example.data.model.UserProfile
import com.example.data.model.ValueTier
import com.example.data.repository.TabadalniRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

class TabadalniViewModel(
    private val repository: TabadalniRepository,
    val currentUserId: String,
    private val initialDisplayName: String
) : ViewModel() {

    private fun <T> Flow<T>.toUiState(tag: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing $tag", rootError)
                emit(UiState.Error(rootError.toFriendlyArabicMessage()))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val profileState: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId).toUiState("profile")

    val communityListingsState: StateFlow<UiState<List<SwapListing>>> =
        repository.observeCommunityListings().toUiState("communityListings")

    val myListingsState: StateFlow<UiState<List<SwapListing>>> =
        repository.observeMyListings(currentUserId).toUiState("myListings")

    val swapsState: StateFlow<UiState<List<SwapProposal>>> =
        repository.observeMySwaps(currentUserId).toUiState("swaps")

    val reviewsState: StateFlow<UiState<List<SwapReview>>> =
        repository.observePublicReviews().toUiState("reviews")

    val peerTrustMapState: StateFlow<Map<String, PeerTrustStats>> = reviewsState
        .map { state ->
            val reviews = (state as? UiState.Success)?.data ?: emptyList()
            reviews.groupBy { it.revieweeId }.mapValues { (_, list) ->
                PeerTrustStats(
                    averageRating = list.map { it.rating.toDouble() }.average(),
                    reviewCount = list.size
                )
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyMap()
        )

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow<BarterCategory?>(null)
    val selectedCategory: StateFlow<BarterCategory?> = _selectedCategory.asStateFlow()

    private val _onlyMyCity = MutableStateFlow(false)
    val onlyMyCity: StateFlow<Boolean> = _onlyMyCity.asStateFlow()

    private val _onlyFavorites = MutableStateFlow(false)
    val onlyFavorites: StateFlow<Boolean> = _onlyFavorites.asStateFlow()

    private val _sortOption = MutableStateFlow(ExploreSortOption.NEWEST)
    val sortOption: StateFlow<ExploreSortOption> = _sortOption.asStateFlow()

    private val _selectedMatchMyListingId = MutableStateFlow<String?>(null)
    val selectedMatchMyListingId: StateFlow<String?> = _selectedMatchMyListingId.asStateFlow()

    private val _isMutating = MutableStateFlow(false)
    val isMutating: StateFlow<Boolean> = _isMutating.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    val smartMatchesState: StateFlow<List<SmartMatchResult>> = combine(
        communityListingsState,
        myListingsState,
        profileState,
        selectedMatchMyListingId
    ) { commState, myState, profState, selectedId ->
        val community = (commState as? UiState.Success)?.data ?: emptyList()
        val mine = (myState as? UiState.Success)?.data ?: emptyList()
        val keywords = (profState as? UiState.Success)?.data?.wishlistKeywords ?: emptyList()
        SmartMatcher.computeMatches(
            communityListings = community,
            myListings = mine,
            wishlistKeywords = keywords,
            currentUserId = currentUserId,
            selectedMyListingId = selectedId
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyList()
    )

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(currentUserId, initialDisplayName)
        }
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setSelectedCategory(category: BarterCategory?) {
        _selectedCategory.value = category
    }

    fun toggleOnlyMyCity() {
        _onlyMyCity.value = !_onlyMyCity.value
    }

    fun toggleOnlyFavorites() {
        _onlyFavorites.value = !_onlyFavorites.value
    }

    fun setSortOption(option: ExploreSortOption) {
        _sortOption.value = option
    }

    fun selectMatchMyListing(listingId: String?) {
        _selectedMatchMyListingId.value = listingId
    }

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    private fun currentUserName(): String {
        val profileName = (profileState.value as? UiState.Success)?.data?.displayName
        return profileName?.takeIf { it.isNotBlank() } ?: initialDisplayName.ifBlank { "مستخدم تبادلني" }
    }

    fun createListing(
        title: String,
        description: String,
        category: BarterCategory,
        condition: ItemCondition,
        valueTier: ValueTier,
        wantedTitle: String,
        wantedCategory: String,
        flexibleSwap: Boolean,
        city: String,
        photosBase64: List<String>,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.createListing(
                ownerName = currentUserName(),
                title = title,
                description = description,
                category = category,
                condition = condition,
                valueTier = valueTier,
                wantedTitle = wantedTitle,
                wantedCategory = wantedCategory,
                flexibleSwap = flexibleSwap,
                city = city,
                photosBase64 = photosBase64
            )
            _isMutating.value = false
            result.fold(
                onSuccess = {
                    _feedbackMessage.value = "تم نشر غرضك للتبادل بنجاح!"
                    onSuccess()
                },
                onFailure = { err ->
                    _feedbackMessage.value = err.toFriendlyArabicMessage()
                }
            )
        }
    }

    fun updateListing(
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
        photosBase64: List<String>,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.updateListing(
                listingId = listingId,
                title = title,
                description = description,
                category = category,
                condition = condition,
                valueTier = valueTier,
                wantedTitle = wantedTitle,
                wantedCategory = wantedCategory,
                flexibleSwap = flexibleSwap,
                city = city,
                status = status,
                photosBase64 = photosBase64
            )
            _isMutating.value = false
            result.fold(
                onSuccess = {
                    _feedbackMessage.value = "تم تحديث بيانات الغرض"
                    onSuccess()
                },
                onFailure = { err ->
                    _feedbackMessage.value = err.toFriendlyArabicMessage()
                }
            )
        }
    }

    fun updateListingStatus(listingId: String, status: ListingStatus) {
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.updateListingStatus(listingId, status)
            _isMutating.value = false
            result.fold(
                onSuccess = { _feedbackMessage.value = "تم تغيير حالة الغرض إلى: ${status.arabicLabel}" },
                onFailure = { err -> _feedbackMessage.value = err.toFriendlyArabicMessage() }
            )
        }
    }

    fun deleteListing(listingId: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.deleteListing(listingId)
            _isMutating.value = false
            result.fold(
                onSuccess = {
                    _feedbackMessage.value = "تم حذف الغرض"
                    onSuccess()
                },
                onFailure = { err -> _feedbackMessage.value = err.toFriendlyArabicMessage() }
            )
        }
    }

    fun toggleFavorite(listingId: String) {
        val currentFavorites = (profileState.value as? UiState.Success)?.data?.favoriteListingIds ?: emptyList()
        viewModelScope.launch {
            val result = repository.toggleFavoriteListing(currentUserId, listingId, currentFavorites)
            result.fold(
                onSuccess = { added ->
                    _feedbackMessage.value = if (added) "تمت الإضافة إلى المفضلة" else "تمت الإزالة من المفضلة"
                },
                onFailure = { err ->
                    _feedbackMessage.value = err.toFriendlyArabicMessage()
                }
            )
        }
    }

    fun proposeSwap(
        targetListing: SwapListing,
        offeredListings: List<SwapListing>,
        customOfferTitle: String,
        customOfferCategory: BarterCategory,
        note: String,
        onSuccess: (String) -> Unit
    ) {
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.proposeSwap(
                initiatorName = currentUserName(),
                targetListing = targetListing,
                offeredListings = offeredListings,
                customOfferTitle = customOfferTitle,
                customOfferCategory = customOfferCategory,
                note = note
            )
            _isMutating.value = false
            result.fold(
                onSuccess = { swapId ->
                    _feedbackMessage.value = "تم إرسال عرض المقايضة بنجاح!"
                    onSuccess(swapId)
                },
                onFailure = { err ->
                    _feedbackMessage.value = err.toFriendlyArabicMessage()
                }
            )
        }
    }

    fun respondToSwap(swapId: String, accept: Boolean) {
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.respondToSwap(swapId, accept)
            _isMutating.value = false
            result.fold(
                onSuccess = {
                    _feedbackMessage.value = if (accept) "تمت الموافقة على عرض المقايضة!" else "تم رفض العرض"
                },
                onFailure = { err -> _feedbackMessage.value = err.toFriendlyArabicMessage() }
            )
        }
    }

    fun cancelSwap(swapId: String) {
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.cancelSwap(swapId)
            _isMutating.value = false
            result.fold(
                onSuccess = { _feedbackMessage.value = "تم إلغاء عرض المقايضة" },
                onFailure = { err -> _feedbackMessage.value = err.toFriendlyArabicMessage() }
            )
        }
    }

    fun confirmSwapCompletion(swap: SwapProposal) {
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.confirmSwapCompletion(swap)
            _isMutating.value = false
            result.fold(
                onSuccess = { _feedbackMessage.value = "مبارك! تم توثيق إتمام المقايضة بنجاح" },
                onFailure = { err -> _feedbackMessage.value = err.toFriendlyArabicMessage() }
            )
        }
    }

    fun submitReview(swap: SwapProposal, rating: Int, comment: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.submitSwapReview(
                swap = swap,
                reviewerName = currentUserName(),
                rating = rating,
                comment = comment
            )
            _isMutating.value = false
            result.fold(
                onSuccess = {
                    _feedbackMessage.value = "شكراً لك! تم توثيق تقييمك للمقايضة"
                    onSuccess()
                },
                onFailure = { err -> _feedbackMessage.value = err.toFriendlyArabicMessage() }
            )
        }
    }

    fun updateProfile(
        displayName: String,
        city: String,
        bio: String,
        wishlistKeywords: List<String>,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.updateUserProfile(
                userId = currentUserId,
                displayName = displayName,
                city = city,
                bio = bio,
                wishlistKeywords = wishlistKeywords
            )
            _isMutating.value = false
            result.fold(
                onSuccess = {
                    _feedbackMessage.value = "تم حفظ بيانات حسابك"
                    onSuccess()
                },
                onFailure = { err -> _feedbackMessage.value = err.toFriendlyArabicMessage() }
            )
        }
    }

    fun addWishlistKeyword(keyword: String) {
        val clean = keyword.trim()
        if (clean.length < 2) return
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        val updated = (profile.wishlistKeywords + clean).distinct().take(15)
        updateProfile(profile.displayName, profile.city, profile.bio, updated)
    }

    fun removeWishlistKeyword(keyword: String) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        val updated = profile.wishlistKeywords.filterNot { it == keyword }
        updateProfile(profile.displayName, profile.city, profile.bio, updated)
    }

    private companion object {
        const val TAG = "TabadalniVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}

class SwapChatViewModel(
    private val repository: TabadalniRepository,
    private val swapId: String,
    private val currentUserId: String
) : ViewModel() {

    val swapState: StateFlow<UiState<SwapProposal?>> = repository.observeSwap(swapId)
        .map<SwapProposal?, UiState<SwapProposal?>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w("SwapChatVM", "Error observing swap", rootError)
            emit(UiState.Error(rootError.toFriendlyArabicMessage()))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val messagesState: StateFlow<UiState<List<SwapMessage>>> = repository.observeSwapMessages(swapId)
        .map<List<SwapMessage>, UiState<List<SwapMessage>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w("SwapChatVM", "Error observing messages", rootError)
            emit(UiState.Error(rootError.toFriendlyArabicMessage()))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    private val _isSending = MutableStateFlow(false)
    val isSending: StateFlow<Boolean> = _isSending.asStateFlow()

    private val _chatError = MutableStateFlow<String?>(null)
    val chatError: StateFlow<String?> = _chatError.asStateFlow()

    fun sendMessage(senderName: String, text: String, onSent: () -> Unit) {
        val swap = (swapState.value as? UiState.Success)?.data ?: return
        if (text.isBlank()) return
        viewModelScope.launch {
            _isSending.value = true
            val result = repository.sendSwapMessage(swap, senderName, text)
            _isSending.value = false
            result.fold(
                onSuccess = { onSent() },
                onFailure = { err -> _chatError.value = err.toFriendlyArabicMessage() }
            )
        }
    }

    fun clearError() {
        _chatError.value = null
    }
}
