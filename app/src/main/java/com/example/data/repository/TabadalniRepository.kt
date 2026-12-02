package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.BarterCategory
import com.example.data.model.ItemCondition
import com.example.data.model.ListingStatus
import com.example.data.model.SwapListing
import com.example.data.model.SwapMessage
import com.example.data.model.SwapProposal
import com.example.data.model.SwapReview
import com.example.data.model.SwapStatus
import com.example.data.model.UserProfile
import com.example.data.model.ValueTier
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class TabadalniRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("يجب تسجيل الدخول بحساب Google أولاً.")

    private fun <T> Flow<T>.logAndRethrowFirestoreErrors(
        expectedUid: String,
        op: OperationType,
        path: String
    ): Flow<T> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
        throw error
    }

    // region User Profile
    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "جلسة المستخدم تغيرت." }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logAndRethrowFirestoreErrors(uid, OperationType.GET, path)
        )
    }

    suspend fun ensureUserProfile(userId: String, defaultDisplayName: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "معرف المستخدم غير متطابق." }
            val docRef = db.collection("users").document(uid)
            val existingSnap = docRef.get().await()
            if (!existingSnap.exists()) {
                val safeName = defaultDisplayName.trim().ifBlank { "مستخدم تبادلني" }.take(60)
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "city" to "القاهرة",
                    "bio" to "",
                    "wishlistKeywords" to emptyList<String>(),
                    "favoriteListingIds" to emptyList<String>(),
                    "completedSwapsCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUserProfile(
        userId: String,
        displayName: String,
        city: String,
        bio: String,
        wishlistKeywords: List<String>
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "معرف المستخدم غير متطابق." }
            val trimmedName = displayName.trim()
            require(trimmedName.length in 1..60) { "الاسم يجب أن يكون بين 1 و 60 حرفاً" }
            val trimmedCity = city.trim().take(60)
            val trimmedBio = bio.trim().take(250)
            val cleanKeywords = wishlistKeywords.map { it.trim() }.filter { it.isNotEmpty() }.distinct().take(15)

            db.collection("users").document(uid).update(
                mapOf(
                    "displayName" to trimmedName,
                    "city" to trimmedCity,
                    "bio" to trimmedBio,
                    "wishlistKeywords" to cleanKeywords,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleFavoriteListing(
        userId: String,
        listingId: String,
        currentFavorites: List<String>
    ): Result<Boolean> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "معرف المستخدم غير متطابق." }
            require(listingId.isNotBlank()) { "معرف الغرض غير صالح" }
            val isAdding = listingId !in currentFavorites
            val updatedFavorites = if (isAdding) {
                (currentFavorites + listingId).distinct().takeLast(50)
            } else {
                currentFavorites.filterNot { it == listingId }.distinct().take(50)
            }
            db.collection("users").document(uid).update(
                mapOf(
                    "favoriteListingIds" to updatedFavorites,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(isAdding)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
    // endregion

    // region Listings
    fun observeCommunityListings(): Flow<List<SwapListing>> = flow {
        val uid = requireUserId()
        val path = "listings"
        emitAll(
            db.collection("listings")
                .whereEqualTo("status", ListingStatus.AVAILABLE.name)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(SwapListing::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrowFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeMyListings(userId: String): Flow<List<SwapListing>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "جلسة المستخدم تغيرت." }
        val path = "listings"
        emitAll(
            db.collection("listings")
                .whereEqualTo("ownerId", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(SwapListing::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrowFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeListing(listingId: String): Flow<SwapListing?> = flow {
        val uid = requireUserId()
        require(listingId.isNotBlank()) { "معرف الغرض فارغ" }
        val path = "listings/$listingId"
        emitAll(
            db.collection("listings").document(listingId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(SwapListing::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .logAndRethrowFirestoreErrors(uid, OperationType.GET, path)
        )
    }

    suspend fun createListing(
        ownerName: String,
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
    ): Result<String> {
        var docPath = "listings"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim()
            val cleanWanted = wantedTitle.trim()
            val cleanCity = city.trim().ifBlank { "القاهرة" }
            val cleanOwnerName = ownerName.trim().ifBlank { "مستخدم تبادلني" }.take(60)
            val cleanPhotos = photosBase64.filter { it.isNotBlank() }.take(4)
            require(cleanTitle.length in 2..80) { "عنوان الغرض يجب أن يكون بين حرفين و 80 حرفاً" }
            require(cleanWanted.length in 2..120) { "المطلوب بالمقابل يجب أن يكون بين حرفين و 120 حرفاً" }
            require(cleanCity.length in 1..60) { "المدينة يجب ألا تتجاوز 60 حرفاً" }
            cleanPhotos.forEach { photo ->
                require(photo.length <= 90_000) { "حجم إحدى الصور كبير جداً" }
            }

            val docRef = db.collection("listings").document()
            docPath = docRef.path

            val payload = mapOf(
                "ownerId" to uid,
                "ownerName" to cleanOwnerName,
                "title" to cleanTitle,
                "description" to description.trim().take(600),
                "category" to category.name,
                "condition" to condition.name,
                "valueTier" to valueTier.name,
                "wantedTitle" to cleanWanted,
                "wantedCategory" to wantedCategory,
                "flexibleSwap" to flexibleSwap,
                "city" to cleanCity.take(60),
                "status" to ListingStatus.AVAILABLE.name,
                "photoBase64" to cleanPhotos.firstOrNull(),
                "photosBase64" to cleanPhotos,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>

            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateListing(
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
    ): Result<Unit> {
        val docPath = "listings/$listingId"
        return try {
            requireUserId()
            require(listingId.isNotBlank()) { "معرف الغرض غير صالح" }
            val cleanTitle = title.trim()
            val cleanWanted = wantedTitle.trim()
            val cleanCity = city.trim().ifBlank { "القاهرة" }
            val cleanPhotos = photosBase64.filter { it.isNotBlank() }.take(4)
            require(cleanTitle.length in 2..80) { "عنوان الغرض يجب أن يكون بين حرفين و 80 حرفاً" }
            require(cleanWanted.length in 2..120) { "المطلوب بالمقابل يجب أن يكون بين حرفين و 120 حرفاً" }
            cleanPhotos.forEach { photo ->
                require(photo.length <= 90_000) { "حجم إحدى الصور كبير جداً" }
            }

            db.collection("listings").document(listingId).update(
                mapOf(
                    "title" to cleanTitle,
                    "description" to description.trim().take(600),
                    "category" to category.name,
                    "condition" to condition.name,
                    "valueTier" to valueTier.name,
                    "wantedTitle" to cleanWanted,
                    "wantedCategory" to wantedCategory,
                    "flexibleSwap" to flexibleSwap,
                    "city" to cleanCity.take(60),
                    "status" to status.name,
                    "photoBase64" to (cleanPhotos.firstOrNull() ?: FieldValue.delete()),
                    "photosBase64" to cleanPhotos,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateListingStatus(listingId: String, status: ListingStatus): Result<Unit> {
        val docPath = "listings/$listingId"
        return try {
            requireUserId()
            require(listingId.isNotBlank()) { "معرف الغرض غير صالح" }
            db.collection("listings").document(listingId).update(
                mapOf(
                    "status" to status.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteListing(listingId: String): Result<Unit> {
        val docPath = "listings/$listingId"
        return try {
            requireUserId()
            require(listingId.isNotBlank()) { "معرف الغرض غير صالح" }
            db.collection("listings").document(listingId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
    // endregion

    // region Swaps & Messages
    fun observeMySwaps(userId: String): Flow<List<SwapProposal>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "جلسة المستخدم تغيرت." }
        val path = "swaps"
        emitAll(
            db.collection("swaps")
                .whereArrayContains("participantUids", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(SwapProposal::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrowFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeSwap(swapId: String): Flow<SwapProposal?> = flow {
        val uid = requireUserId()
        require(swapId.isNotBlank()) { "معرف المقايضة غير صالح" }
        val path = "swaps/$swapId"
        emitAll(
            db.collection("swaps").document(swapId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(SwapProposal::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .logAndRethrowFirestoreErrors(uid, OperationType.GET, path)
        )
    }

    suspend fun proposeSwap(
        initiatorName: String,
        targetListing: SwapListing,
        offeredListings: List<SwapListing>,
        customOfferTitle: String,
        customOfferCategory: BarterCategory,
        note: String
    ): Result<String> {
        var docPath = "swaps"
        return try {
            val uid = requireUserId()
            require(targetListing.id.isNotBlank()) { "الإعلان المطلوب غير صالح" }
            require(targetListing.ownerId != uid) { "لا يمكنك تقديم عرض مقايضة على غرضك الخاص" }

            val cleanOffered = offeredListings.distinctBy { it.id }.take(5)
            val offeredTitle = if (cleanOffered.isNotEmpty()) {
                cleanOffered.joinToString(" + ") { it.title.trim() }.take(160)
            } else {
                customOfferTitle.trim().take(160)
            }
            val offeredCat = cleanOffered.firstOrNull()?.category ?: customOfferCategory.name
            require(offeredTitle.length in 2..160) { "اسم الغرض المعروض يجب أن يكون بين حرفين و 160 حرفاً" }

            val docRef = db.collection("swaps").document()
            docPath = docRef.path

            val payload = mapOf(
                "initiatorId" to uid,
                "initiatorName" to initiatorName.trim().ifBlank { "مبادل" }.take(60),
                "receiverId" to targetListing.ownerId,
                "receiverName" to targetListing.ownerName.trim().ifBlank { "مبادل" }.take(60),
                "participantUids" to listOf(uid, targetListing.ownerId),
                "targetListingId" to targetListing.id,
                "targetListingTitle" to targetListing.title.take(100),
                "targetListingCategory" to targetListing.category,
                "offeredListingId" to (cleanOffered.firstOrNull()?.id ?: ""),
                "offeredListingIds" to cleanOffered.map { it.id },
                "offeredItemTitle" to offeredTitle,
                "offeredItemCategory" to offeredCat,
                "note" to note.trim().take(400),
                "status" to SwapStatus.PENDING.name,
                "initiatorConfirmed" to false,
                "receiverConfirmed" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun respondToSwap(swapId: String, accept: Boolean): Result<Unit> {
        val docPath = "swaps/$swapId"
        return try {
            requireUserId()
            require(swapId.isNotBlank()) { "معرف المقايضة غير صالح" }
            val nextStatus = if (accept) SwapStatus.ACCEPTED.name else SwapStatus.DECLINED.name
            db.collection("swaps").document(swapId).update(
                mapOf(
                    "status" to nextStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun cancelSwap(swapId: String): Result<Unit> {
        val docPath = "swaps/$swapId"
        return try {
            requireUserId()
            require(swapId.isNotBlank()) { "معرف المقايضة غير صالح" }
            db.collection("swaps").document(swapId).update(
                mapOf(
                    "status" to SwapStatus.CANCELLED.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun confirmSwapCompletion(swap: SwapProposal): Result<Unit> {
        val docPath = "swaps/${swap.id}"
        return try {
            val uid = requireUserId()
            require(swap.id.isNotBlank()) { "معرف المقايضة غير صالح" }
            val isInitiator = uid == swap.initiatorId
            val isReceiver = uid == swap.receiverId
            require(isInitiator || isReceiver) { "لست طرفاً في هذه المقايضة" }

            val updates = mutableMapOf<String, Any>(
                "status" to SwapStatus.COMPLETED.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isInitiator) {
                updates["initiatorConfirmed"] = true
            } else {
                updates["receiverConfirmed"] = true
            }

            db.collection("swaps").document(swap.id).update(updates).await()

            // Increment own completed swaps counter safely
            db.collection("users").document(uid).update(
                mapOf(
                    "completedSwapsCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            // If user owns the target listing or offered listing, mark theirs as SWAPPED
            if (isReceiver && swap.targetListingId.isNotBlank()) {
                runCatching {
                    db.collection("listings").document(swap.targetListingId).update(
                        mapOf(
                            "status" to ListingStatus.SWAPPED.name,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            if (isInitiator && swap.effectiveOfferedListingIds.isNotEmpty()) {
                for (offeredId in swap.effectiveOfferedListingIds) {
                    runCatching {
                        db.collection("listings").document(offeredId).update(
                            mapOf(
                                "status" to ListingStatus.SWAPPED.name,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    fun observeSwapMessages(swapId: String): Flow<List<SwapMessage>> = flow {
        val uid = requireUserId()
        require(swapId.isNotBlank()) { "معرف المقايضة غير صالح" }
        val path = "swaps/$swapId/messages"
        emitAll(
            db.collection("swaps").document(swapId).collection("messages")
                .whereArrayContains("participantUids", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(SwapMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrowFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun sendSwapMessage(swap: SwapProposal, senderName: String, text: String): Result<Unit> {
        var docPath = "swaps/${swap.id}/messages"
        return try {
            val uid = requireUserId()
            require(swap.id.isNotBlank()) { "معرف المقايضة غير صالح" }
            val cleanText = text.trim()
            require(cleanText.length in 1..500) { "الرسالة يجب أن تكون بين 1 و 500 حرف" }
            val msgRef = db.collection("swaps").document(swap.id).collection("messages").document()
            docPath = msgRef.path
            val payload = mapOf(
                "senderId" to uid,
                "senderName" to senderName.trim().ifBlank { "مبادل" }.take(60),
                "participantUids" to swap.participantUids,
                "text" to cleanText,
                "createdAt" to FieldValue.serverTimestamp()
            )
            msgRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }
    // endregion

    // region Peer Reviews
    fun observePublicReviews(): Flow<List<SwapReview>> = flow {
        val uid = requireUserId()
        val path = "reviews"
        emitAll(
            db.collection("reviews")
                .whereEqualTo("publicReview", true)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(SwapReview::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrowFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun submitSwapReview(
        swap: SwapProposal,
        reviewerName: String,
        rating: Int,
        comment: String
    ): Result<Unit> {
        var docPath = "reviews"
        return try {
            val uid = requireUserId()
            require(swap.id.isNotBlank()) { "معرف المقايضة غير صالح" }
            require(swap.statusEnum == SwapStatus.COMPLETED) { "التقييم متاح فقط بعد إتمام المقايضة" }
            require(uid == swap.initiatorId || uid == swap.receiverId) { "لست طرفاً في هذه المقايضة" }
            require(rating in 1..5) { "التقييم يجب أن يكون بين 1 و 5 نجوم" }

            val revieweeId = if (uid == swap.initiatorId) swap.receiverId else swap.initiatorId
            val reviewId = "${swap.id}_$uid"
            val docRef = db.collection("reviews").document(reviewId)
            docPath = docRef.path

            val payload = mapOf(
                "swapId" to swap.id,
                "reviewerId" to uid,
                "reviewerName" to reviewerName.trim().ifBlank { "مبادل" }.take(60),
                "revieweeId" to revieweeId,
                "rating" to rating.toLong(),
                "comment" to comment.trim().take(250),
                "publicReview" to true,
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }
    // endregion
}
