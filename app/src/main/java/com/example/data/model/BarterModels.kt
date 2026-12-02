package com.example.data.model

import androidx.annotation.Keep
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Chair
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.ChildFriendly
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.ui.graphics.vector.ImageVector
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class BarterCategory(
    val arabicLabel: String,
    val subtitle: String,
    val icon: ImageVector,
    val popularProducts: List<String>
) {
    ELECTRONICS(
        arabicLabel = "إلكترونيات",
        subtitle = "هواتف، سماعات، أجهزة",
        icon = Icons.Rounded.Devices,
        popularProducts = listOf(
            "هاتف ذكي",
            "سماعة بلوتوث",
            "لابتوب",
            "ساعة ذكية",
            "جهاز لوحي (تابلت)",
            "كاميرا تصوير",
            "جهاز ألعاب (بلايستيشن)",
            "شاشة كمبيوتر",
            "طابعة",
            "شاحن متنقل (باور بانك)",
            "ماوس وكيبورد",
            "راوتر إنترنت"
        )
    ),
    HOME_FURNITURE(
        arabicLabel = "أثاث ومنزل",
        subtitle = "ديكور، مطبخ، إضاءة",
        icon = Icons.Rounded.Chair,
        popularProducts = listOf(
            "طاولة قهوة",
            "كرسي مكتب",
            "مصباح إضاءة / أباجورة",
            "سجادة",
            "ماكينة قهوة",
            "خلاط / محضر طعام",
            "طقم أواني طبخ",
            "وحدة تخزين / مكتبة",
            "مكواة ملابس",
            "مرآة ديكور",
            "نباتات منزلية وأصص",
            "مكنسة كهربائية"
        )
    ),
    FASHION(
        arabicLabel = "أزياء وإكسسوار",
        subtitle = "ملابس، ساعات، حقائب",
        icon = Icons.Rounded.Checkroom,
        popularProducts = listOf(
            "ساعة يد",
            "حقيبة ظهر / يد",
            "نظارة شمسية",
            "حذاء رياضي",
            "جاكيت / معطف",
            "عطر أصلي",
            "طقم إكسسوارات",
            "ملابس رسمية",
            "حزام جلدي",
            "قبعة / وشاح"
        )
    ),
    BOOKS_MEDIA(
        arabicLabel = "كتب وهوايات",
        subtitle = "روايات، موسيقى، ألعاب",
        icon = Icons.Rounded.AutoStories,
        popularProducts = listOf(
            "روايات عربية وعالمية",
            "كتب تطوير ذات",
            "مراجع علمية وتقنية",
            "قصص مصورة (مانجا)",
            "جيتار / آلة موسيقية",
            "لعبة شطرنج / ألعاب لوحية",
            "أحجية (بزل)",
            "أدوات رسم ولوحات فنية"
        )
    ),
    SPORTS_FITNESS(
        arabicLabel = "رياضة ولياقة",
        subtitle = "دراجات، أوزان، تخييم",
        icon = Icons.Rounded.FitnessCenter,
        popularProducts = listOf(
            "دراجة هوائية",
            "أوزان ودمبلز",
            "سجادة تمارين ويوجا",
            "حذاء جري",
            "مضرب تنس / بادل",
            "كرة قدم / سلة",
            "خيمة ومعدات تخييم",
            "سكوتر",
            "حقيبة نادي رياضي"
        )
    ),
    KIDS_FAMILY(
        arabicLabel = "أطفال وعائلة",
        subtitle = "ألعاب، عربات، دراسة",
        icon = Icons.Rounded.ChildFriendly,
        popularProducts = listOf(
            "عربة أطفال",
            "كرسي سيارة للأطفال",
            "دراجة أطفال",
            "ألعاب تعليمية وتركيب",
            "سرير أطفال",
            "حقيبة مدرسية",
            "قصص أطفال",
            "سكوتر أطفال"
        )
    ),
    TOOLS_GARDEN(
        arabicLabel = "عدد وأدوات",
        subtitle = "صيانة، زراعة، يدويات",
        icon = Icons.Rounded.Build,
        popularProducts = listOf(
            "مثقاب كهربائي (شنيور)",
            "صندوق عدة متكامل",
            "سلم منزلي",
            "أدوات زراعة وحدائق",
            "طقم مفكات ومفاتيح",
            "أدوات صيانة إلكترونيات",
            "مستلزمات أشغال يدوية"
        )
    ),
    SKILLS_SERVICES(
        arabicLabel = "مهارات وخدمات",
        subtitle = "تصميم، برمجة، دروس",
        icon = Icons.Rounded.Handshake,
        popularProducts = listOf(
            "تصميم جرافيك وشعارات",
            "برمجة وتطوير مواقع وتطبيقات",
            "دروس خصوصية (لغات / رياضيات)",
            "ترجمة وكتابة محتوى",
            "مونتاج فيديو وتصوير",
            "صيانة كمبيوتر وهواتف",
            "استشارات تسويقية",
            "تصميم داخلي وديكور"
        )
    );

    companion object {
        fun fromWire(raw: String?): BarterCategory =
            entries.firstOrNull { it.name == raw } ?: ELECTRONICS
    }
}

enum class ItemCondition(val arabicLabel: String) {
    NEW_UNUSED("جديد لم يُستخدم"),
    LIKE_NEW("بحالة ممتازة"),
    GOOD("جيد جداً"),
    FAIR("مستعمل مقبول"),
    SERVICE("خدمة / مهارة");

    companion object {
        fun fromWire(raw: String?): ItemCondition =
            entries.firstOrNull { it.name == raw } ?: GOOD
    }
}

enum class ValueTier(val arabicLabel: String, val badgeHint: String) {
    BUDGET("فئة اقتصادية", "تبادل سريع"),
    MEDIUM("فئة متوسطة", "قيمة متوازنة"),
    HIGH("قيمة عالية", "تبادل مميز");

    companion object {
        fun fromWire(raw: String?): ValueTier =
            entries.firstOrNull { it.name == raw } ?: MEDIUM
    }
}

enum class ListingStatus(val arabicLabel: String) {
    AVAILABLE("متاح للتبادل"),
    RESERVED("محجوز مؤقتاً"),
    SWAPPED("تم التبادل");

    companion object {
        fun fromWire(raw: String?): ListingStatus =
            entries.firstOrNull { it.name == raw } ?: AVAILABLE
    }
}

enum class SwapStatus(val arabicLabel: String) {
    PENDING("بانتظار الرد"),
    ACCEPTED("تمت الموافقة"),
    DECLINED("مرفوض"),
    COMPLETED("تبادل مكتمل"),
    CANCELLED("ملغى");

    companion object {
        fun fromWire(raw: String?): SwapStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val city: String = "",
    val bio: String = "",
    val wishlistKeywords: List<String> = emptyList(),
    val favoriteListingIds: List<String> = emptyList(),
    val completedSwapsCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SwapListing(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val ownerName: String = "",
    val title: String = "",
    val description: String = "",
    val category: String = BarterCategory.ELECTRONICS.name,
    val condition: String = ItemCondition.GOOD.name,
    val valueTier: String = ValueTier.MEDIUM.name,
    val wantedTitle: String = "",
    val wantedCategory: String = "ALL",
    val flexibleSwap: Boolean = true,
    val city: String = "",
    val status: String = ListingStatus.AVAILABLE.name,
    val photoBase64: String? = null,
    val photosBase64: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val categoryEnum: BarterCategory get() = BarterCategory.fromWire(category)
    val conditionEnum: ItemCondition get() = ItemCondition.fromWire(condition)
    val valueTierEnum: ValueTier get() = ValueTier.fromWire(valueTier)
    val statusEnum: ListingStatus get() = ListingStatus.fromWire(status)
    val wantedCategoryEnum: BarterCategory? get() =
        if (wantedCategory == "ALL") null else BarterCategory.entries.firstOrNull { it.name == wantedCategory }
    val allPhotos: List<String> get() = photosBase64.ifEmpty { listOfNotNull(photoBase64) }
}

@Keep
@IgnoreExtraProperties
data class SwapProposal(
    @DocumentId val id: String = "",
    val initiatorId: String = "",
    val initiatorName: String = "",
    val receiverId: String = "",
    val receiverName: String = "",
    val participantUids: List<String> = emptyList(),
    val targetListingId: String = "",
    val targetListingTitle: String = "",
    val targetListingCategory: String = BarterCategory.ELECTRONICS.name,
    val offeredListingId: String = "",
    val offeredListingIds: List<String> = emptyList(),
    val offeredItemTitle: String = "",
    val offeredItemCategory: String = BarterCategory.ELECTRONICS.name,
    val note: String = "",
    val status: String = SwapStatus.PENDING.name,
    val initiatorConfirmed: Boolean = false,
    val receiverConfirmed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val statusEnum: SwapStatus get() = SwapStatus.fromWire(status)
    val targetCategoryEnum: BarterCategory get() = BarterCategory.fromWire(targetListingCategory)
    val offeredCategoryEnum: BarterCategory get() = BarterCategory.fromWire(offeredItemCategory)
    val effectiveOfferedListingIds: List<String> get() =
        offeredListingIds.ifEmpty { if (offeredListingId.isNotBlank()) listOf(offeredListingId) else emptyList() }
}

@Keep
@IgnoreExtraProperties
data class SwapMessage(
    @DocumentId val id: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val participantUids: List<String> = emptyList(),
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SwapReview(
    @DocumentId val id: String = "",
    val swapId: String = "",
    val reviewerId: String = "",
    val reviewerName: String = "",
    val revieweeId: String = "",
    val rating: Long = 5L,
    val comment: String = "",
    val publicReview: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class PeerTrustStats(
    val averageRating: Double,
    val reviewCount: Int
)

enum class ExploreSortOption(val arabicLabel: String) {
    NEWEST("الأحدث"),
    BEST_MATCH("الأعلى تطابقاً"),
    HIGH_VALUE("الأعلى قيمة")
}

data class SmartMatchResult(
    val listing: SwapListing,
    val matchedMyListing: SwapListing?,
    val isMutualCategoryMatch: Boolean,
    val matchesWishlist: Boolean,
    val matchReason: String,
    val score: Int
)

object SmartMatcher {
    private fun textsOverlap(query: String, target: String): Boolean {
        val q = query.trim().lowercase()
        val t = target.trim().lowercase()
        if (q.length < 2 || t.length < 2) return false
        if (t.contains(q) || q.contains(t)) return true
        val qTokens = q.split(Regex("[\\s،,/()]+")).filter { it.length >= 3 }
        return qTokens.any { token -> t.contains(token) }
    }

    fun computeMatches(
        communityListings: List<SwapListing>,
        myListings: List<SwapListing>,
        wishlistKeywords: List<String>,
        currentUserId: String,
        selectedMyListingId: String? = null
    ): List<SmartMatchResult> {
        val activeMine = myListings
            .filter { it.statusEnum == ListingStatus.AVAILABLE }
            .let { list ->
                if (selectedMyListingId != null) list.filter { it.id == selectedMyListingId } else list
            }
        val normalizedKeywords = wishlistKeywords.map { it.trim().lowercase() }.filter { it.length >= 2 }

        return communityListings
            .filter { it.ownerId != currentUserId && it.statusEnum == ListingStatus.AVAILABLE }
            .mapNotNull { candidate ->
                var bestScore = 0
                var bestMyListing: SwapListing? = null
                var mutual = false
                var wishlistHit = false
                val reasons = mutableListOf<String>()

                for (mine in activeMine) {
                    var pairScore = 0
                    val theyWantMine = candidate.wantedCategory == "ALL" ||
                        candidate.wantedCategory == mine.category ||
                        textsOverlap(candidate.wantedTitle, mine.title)
                    val iWantTheirs = mine.wantedCategory == "ALL" ||
                        mine.wantedCategory == candidate.category ||
                        textsOverlap(mine.wantedTitle, candidate.title)

                    if (theyWantMine && iWantTheirs) {
                        pairScore += 70
                        mutual = true
                    } else if (theyWantMine) {
                        pairScore += 40
                    } else if (iWantTheirs) {
                        pairScore += 30
                    }

                    if (textsOverlap(candidate.wantedTitle, mine.title) && textsOverlap(mine.wantedTitle, candidate.title)) {
                        pairScore += 25
                    }

                    if (mine.city.isNotBlank() && mine.city.equals(candidate.city, ignoreCase = true)) {
                        pairScore += 15
                    }

                    if (pairScore > bestScore) {
                        bestScore = pairScore
                        bestMyListing = mine
                    }
                }

                val candidateText = "${candidate.title} ${candidate.description} ${candidate.categoryEnum.arabicLabel}".lowercase()
                if (normalizedKeywords.any { textsOverlap(it, candidateText) }) {
                    bestScore += 45
                    wishlistHit = true
                }

                if (bestScore <= 0) return@mapNotNull null

                if (mutual && bestMyListing != null) {
                    reasons.add("تطابق متبادل مع \"${bestMyListing.title}\"")
                } else if (bestMyListing != null) {
                    reasons.add("مناسب للتبادل مع \"${bestMyListing.title}\"")
                }
                if (wishlistHit) {
                    reasons.add("يطابق قائمة ما تبحث عنه")
                }

                SmartMatchResult(
                    listing = candidate,
                    matchedMyListing = bestMyListing,
                    isMutualCategoryMatch = mutual,
                    matchesWishlist = wishlistHit,
                    matchReason = reasons.joinToString(" • "),
                    score = bestScore
                )
            }
            .sortedByDescending { it.score }
    }
}
