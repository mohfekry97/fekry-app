package com.example

import com.example.data.model.BarterCategory
import com.example.data.model.ListingStatus
import com.example.data.model.SmartMatcher
import com.example.data.model.SwapListing
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun smartMatcher_detectsMutualCategoryAndWishlistMatch() {
        val myListing = SwapListing(
            id = "mine_1",
            ownerId = "user_a",
            title = "سماعة بلوتوث",
            category = BarterCategory.ELECTRONICS.name,
            wantedTitle = "روايات عربية",
            wantedCategory = BarterCategory.BOOKS_MEDIA.name,
            city = "القاهرة",
            status = ListingStatus.AVAILABLE.name
        )
        val otherMutual = SwapListing(
            id = "other_1",
            ownerId = "user_b",
            title = "مجموعة روايات حديثة",
            category = BarterCategory.BOOKS_MEDIA.name,
            wantedTitle = "سماعة لاسلكية",
            wantedCategory = BarterCategory.ELECTRONICS.name,
            city = "القاهرة",
            status = ListingStatus.AVAILABLE.name
        )
        val unrelated = SwapListing(
            id = "other_2",
            ownerId = "user_c",
            title = "كرسي حديقة",
            category = BarterCategory.TOOLS_GARDEN.name,
            wantedTitle = "طاولة",
            wantedCategory = BarterCategory.HOME_FURNITURE.name,
            city = "الإسكندرية",
            status = ListingStatus.AVAILABLE.name
        )

        val matches = SmartMatcher.computeMatches(
            communityListings = listOf(otherMutual, unrelated),
            myListings = listOf(myListing),
            wishlistKeywords = listOf("روايات"),
            currentUserId = "user_a"
        )

        assertEquals(1, matches.size)
        assertEquals("other_1", matches.first().listing.id)
        assertTrue(matches.first().isMutualCategoryMatch)
        assertTrue(matches.first().matchesWishlist)
    }

    @Test
    fun listingAllPhotos_fallsBackToLegacySinglePhoto() {
        val legacy = SwapListing(id = "1", photoBase64 = "abc")
        assertEquals(listOf("abc"), legacy.allPhotos)

        val multi = SwapListing(id = "2", photoBase64 = "abc", photosBase64 = listOf("p1", "p2"))
        assertEquals(listOf("p1", "p2"), multi.allPhotos)
    }
}
