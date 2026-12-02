package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.auth.attemptAutoSignIn
import com.example.data.auth.authStateFlow
import com.example.data.auth.signOutUser
import com.example.data.model.ListingStatus
import com.example.data.model.SwapStatus
import com.example.data.repository.TabadalniRepository
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.ListingDetailScreen
import com.example.ui.screens.ListingFormScreen
import com.example.ui.screens.MatchesScreen
import com.example.ui.screens.MyItemsScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SwapChatScreen
import com.example.ui.screens.SwapsScreen
import com.example.ui.theme.TabadalniTheme
import com.example.ui.viewmodel.SwapChatViewModel
import com.example.ui.viewmodel.TabadalniViewModel
import com.example.ui.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

object Routes {
    const val EXPLORE = "explore"
    const val MATCHES = "matches"
    const val MY_ITEMS = "my_items"
    const val SWAPS = "swaps"
    const val PROFILE = "profile"
    const val LISTING_FORM = "listing_form"
    const val LISTING_DETAIL = "listing_detail"
    const val SWAP_CHAT = "swap_chat"
}

private data class TopDestination(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val TopDestinations = listOf(
    TopDestination(Routes.EXPLORE, R.string.nav_explore, Icons.Rounded.Explore, Icons.Outlined.Explore),
    TopDestination(Routes.MATCHES, R.string.nav_matches, Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome),
    TopDestination(Routes.MY_ITEMS, R.string.nav_my_items, Icons.Rounded.Inventory2, Icons.Outlined.Inventory2),
    TopDestination(Routes.SWAPS, R.string.nav_swaps, Icons.Rounded.SwapHoriz, Icons.Outlined.SwapHoriz),
    TopDestination(Routes.PROFILE, R.string.nav_profile, Icons.Rounded.Person, Icons.Outlined.Person)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TabadalniTheme {
                AppContent()
            }
        }
    }
}

@Composable
fun AppContent() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val currentUser by Firebase.auth.authStateFlow()
        .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

    LaunchedEffect(Unit) {
        if (Firebase.auth.currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {},
                onUnauthenticated = {},
                scope = scope
            )
        }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = {})
    } else {
        key(user.uid) {
            AuthenticatedTabadalniShell(
                user = user,
                onSignOut = {
                    signOutUser(credentialManager = credentialManager, scope = scope)
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedTabadalniShell(
    user: FirebaseUser,
    onSignOut: () -> Unit
) {
    val uid = user.uid
    val initialName = user.displayName ?: "مستخدم تبادلني"

    val viewModel: TabadalniViewModel = viewModel(
        key = uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                TabadalniViewModel(
                    repository = TabadalniRepository(db),
                    currentUserId = uid,
                    initialDisplayName = initialName
                )
            }
        }
    )

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val isTopLevelRoute = TopDestinations.any { it.route == currentRoute }

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val communityState by viewModel.communityListingsState.collectAsStateWithLifecycle()
    val myListingsState by viewModel.myListingsState.collectAsStateWithLifecycle()
    val swapsState by viewModel.swapsState.collectAsStateWithLifecycle()
    val reviewsState by viewModel.reviewsState.collectAsStateWithLifecycle()
    val peerTrustMap by viewModel.peerTrustMapState.collectAsStateWithLifecycle()
    val smartMatches by viewModel.smartMatchesState.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val onlyMyCity by viewModel.onlyMyCity.collectAsStateWithLifecycle()
    val onlyFavorites by viewModel.onlyFavorites.collectAsStateWithLifecycle()
    val sortOption by viewModel.sortOption.collectAsStateWithLifecycle()
    val selectedMatchMyListingId by viewModel.selectedMatchMyListingId.collectAsStateWithLifecycle()
    val isMutating by viewModel.isMutating.collectAsStateWithLifecycle()
    val feedbackMessage by viewModel.feedbackMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(feedbackMessage) {
        val msg = feedbackMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFeedback()
        }
    }

    val pendingIncomingCount = remember(swapsState, uid) {
        ((swapsState as? UiState.Success)?.data ?: emptyList())
            .count { it.receiverId == uid && it.statusEnum == SwapStatus.PENDING }
    }

    val navigateToTop: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useNavRail && isTopLevelRoute) {
                NavigationRail(
                    modifier = Modifier
                        .fillMaxHeight()
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                ) {
                    TopDestinations.forEach { dest ->
                        val selected = currentRoute == dest.route
                        val label = stringResource(dest.labelRes)
                        NavigationRailItem(
                            selected = selected,
                            onClick = { navigateToTop(dest.route) },
                            icon = {
                                NavIconWithOptionalBadge(
                                    icon = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                    label = label,
                                    badgeCount = when (dest.route) {
                                        Routes.SWAPS -> pendingIncomingCount
                                        Routes.MATCHES -> smartMatches.size
                                        else -> 0
                                    }
                                )
                            },
                            label = { Text(label) },
                            modifier = Modifier.testTag("nav_${dest.route}")
                        )
                    }
                }
            }

            Scaffold(
                modifier = Modifier.weight(1f),
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    if (isTopLevelRoute) {
                        val title = when (currentRoute) {
                            Routes.MATCHES -> stringResource(R.string.nav_matches)
                            Routes.MY_ITEMS -> stringResource(R.string.nav_my_items)
                            Routes.SWAPS -> stringResource(R.string.nav_swaps)
                            Routes.PROFILE -> stringResource(R.string.nav_profile)
                            else -> stringResource(R.string.app_name)
                        }
                        CenterAlignedTopAppBar(
                            title = {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        )
                    }
                },
                bottomBar = {
                    if (!useNavRail && isTopLevelRoute) {
                        NavigationBar(
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            TopDestinations.forEach { dest ->
                                val selected = currentRoute == dest.route
                                val label = stringResource(dest.labelRes)
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateToTop(dest.route) },
                                    icon = {
                                        NavIconWithOptionalBadge(
                                            icon = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            label = label,
                                            badgeCount = when (dest.route) {
                                                Routes.SWAPS -> pendingIncomingCount
                                                Routes.MATCHES -> smartMatches.size
                                                else -> 0
                                            }
                                        )
                                    },
                                    label = { Text(label, maxLines = 1) },
                                    modifier = Modifier.testTag("nav_${dest.route}")
                                )
                            }
                        }
                    }
                },
                floatingActionButton = {
                    if (currentRoute == Routes.EXPLORE || currentRoute == Routes.MY_ITEMS) {
                        ExtendedFloatingActionButton(
                            onClick = { navController.navigate(Routes.LISTING_FORM) },
                            icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                            text = { Text(stringResource(R.string.add_listing)) },
                            containerColor = MaterialTheme.colorScheme.secondary,
                            contentColor = MaterialTheme.colorScheme.onSecondary,
                            modifier = Modifier.testTag("fab_add_listing")
                        )
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = Routes.EXPLORE
                    ) {
                        composable(Routes.EXPLORE) {
                            ExploreScreen(
                                communityState = communityState,
                                profile = (profileState as? UiState.Success)?.data,
                                smartMatches = smartMatches,
                                peerTrustMap = peerTrustMap,
                                currentUserId = uid,
                                searchQuery = searchQuery,
                                selectedCategory = selectedCategory,
                                onlyMyCity = onlyMyCity,
                                onlyFavorites = onlyFavorites,
                                sortOption = sortOption,
                                onSearchQueryChange = viewModel::setSearchQuery,
                                onSelectCategory = viewModel::setSelectedCategory,
                                onToggleOnlyMyCity = viewModel::toggleOnlyMyCity,
                                onToggleOnlyFavorites = viewModel::toggleOnlyFavorites,
                                onSelectSortOption = viewModel::setSortOption,
                                onToggleFavorite = viewModel::toggleFavorite,
                                onOpenListing = { id -> navController.navigate("${Routes.LISTING_DETAIL}/$id") },
                                onAddListing = { navController.navigate(Routes.LISTING_FORM) },
                                onOpenMatches = { navigateToTop(Routes.MATCHES) }
                            )
                        }

                        composable(Routes.MATCHES) {
                            MatchesScreen(
                                smartMatches = smartMatches,
                                myListingsState = myListingsState,
                                profile = (profileState as? UiState.Success)?.data,
                                selectedMyListingId = selectedMatchMyListingId,
                                onSelectMyListing = viewModel::selectMatchMyListing,
                                onAddWishlistKeyword = viewModel::addWishlistKeyword,
                                onRemoveWishlistKeyword = viewModel::removeWishlistKeyword,
                                onOpenListing = { id -> navController.navigate("${Routes.LISTING_DETAIL}/$id") },
                                onAddListing = { navController.navigate(Routes.LISTING_FORM) }
                            )
                        }

                        composable(Routes.MY_ITEMS) {
                            MyItemsScreen(
                                myListingsState = myListingsState,
                                onOpenListing = { id -> navController.navigate("${Routes.LISTING_DETAIL}/$id") },
                                onEditListing = { id -> navController.navigate("${Routes.LISTING_FORM}?listingId=$id") },
                                onToggleReserve = { item ->
                                    val next = if (item.statusEnum == ListingStatus.AVAILABLE) {
                                        ListingStatus.RESERVED
                                    } else {
                                        ListingStatus.AVAILABLE
                                    }
                                    viewModel.updateListingStatus(item.id, next)
                                },
                                onDeleteListing = { id -> viewModel.deleteListing(id) },
                                onAddListing = { navController.navigate(Routes.LISTING_FORM) }
                            )
                        }

                        composable(Routes.SWAPS) {
                            SwapsScreen(
                                swapsState = swapsState,
                                currentUserId = uid,
                                onOpenSwapChat = { swapId -> navController.navigate("${Routes.SWAP_CHAT}/$swapId") },
                                onExploreClick = { navigateToTop(Routes.EXPLORE) }
                            )
                        }

                        composable(Routes.PROFILE) {
                            val allReviews = (reviewsState as? UiState.Success)?.data ?: emptyList()
                            val myReceivedReviews = remember(allReviews, uid) {
                                allReviews.filter { it.revieweeId == uid }
                            }
                            ProfileScreen(
                                profileState = profileState,
                                myListingsState = myListingsState,
                                trustStats = peerTrustMap[uid],
                                receivedReviews = myReceivedReviews,
                                userEmail = user.email,
                                isMutating = isMutating,
                                onSaveProfile = { name, city, bio, wishlist ->
                                    viewModel.updateProfile(name, city, bio, wishlist)
                                },
                                onSignOut = onSignOut
                            )
                        }

                        composable(
                            route = "${Routes.LISTING_FORM}?listingId={listingId}",
                            arguments = listOf(
                                navArgument("listingId") {
                                    type = NavType.StringType
                                    nullable = true
                                    defaultValue = null
                                }
                            )
                        ) { backStackEntry ->
                            val listingId = backStackEntry.arguments?.getString("listingId")
                            val myListings = (myListingsState as? UiState.Success)?.data ?: emptyList()
                            val existing = if (listingId != null) myListings.firstOrNull { it.id == listingId } else null
                            val defaultCity = (profileState as? UiState.Success)?.data?.city ?: "القاهرة"

                            ListingFormScreen(
                                existingListing = existing,
                                defaultCity = defaultCity,
                                isMutating = isMutating,
                                onBack = { navController.popBackStack() },
                                onSaveCreate = { title, desc, cat, cond, tier, wanted, wantedCat, flex, city, photos ->
                                    viewModel.createListing(
                                        title = title,
                                        description = desc,
                                        category = cat,
                                        condition = cond,
                                        valueTier = tier,
                                        wantedTitle = wanted,
                                        wantedCategory = wantedCat,
                                        flexibleSwap = flex,
                                        city = city,
                                        photosBase64 = photos,
                                        onSuccess = { navController.popBackStack() }
                                    )
                                },
                                onSaveUpdate = { id, title, desc, cat, cond, tier, wanted, wantedCat, flex, city, status, photos ->
                                    viewModel.updateListing(
                                        listingId = id,
                                        title = title,
                                        description = desc,
                                        category = cat,
                                        condition = cond,
                                        valueTier = tier,
                                        wantedTitle = wanted,
                                        wantedCategory = wantedCat,
                                        flexibleSwap = flex,
                                        city = city,
                                        status = status,
                                        photosBase64 = photos,
                                        onSuccess = { navController.popBackStack() }
                                    )
                                }
                            )
                        }

                        composable(
                            route = "${Routes.LISTING_DETAIL}/{listingId}",
                            arguments = listOf(navArgument("listingId") { type = NavType.StringType })
                        ) { backStackEntry ->
                            val listingId = backStackEntry.arguments?.getString("listingId").orEmpty()
                            val community = (communityState as? UiState.Success)?.data ?: emptyList()
                            val mine = (myListingsState as? UiState.Success)?.data ?: emptyList()
                            val listing = (mine + community).firstOrNull { it.id == listingId }
                            val myAvailable = mine.filter { it.statusEnum == ListingStatus.AVAILABLE }
                            val favoriteIds = (profileState as? UiState.Success)?.data?.favoriteListingIds ?: emptyList()

                            ListingDetailScreen(
                                listing = listing,
                                myAvailableListings = myAvailable,
                                isFavorite = listingId in favoriteIds,
                                ownerTrustStats = listing?.let { peerTrustMap[it.ownerId] },
                                currentUserId = uid,
                                isMutating = isMutating,
                                onBack = { navController.popBackStack() },
                                onEdit = { id -> navController.navigate("${Routes.LISTING_FORM}?listingId=$id") },
                                onToggleFavorite = { viewModel.toggleFavorite(listingId) },
                                onProposeSwap = { target, offeredList, customTitle, customCat, note ->
                                    viewModel.proposeSwap(
                                        targetListing = target,
                                        offeredListings = offeredList,
                                        customOfferTitle = customTitle,
                                        customOfferCategory = customCat,
                                        note = note,
                                        onSuccess = { swapId ->
                                            navController.navigate("${Routes.SWAP_CHAT}/$swapId")
                                        }
                                    )
                                }
                            )
                        }

                        composable(
                            route = "${Routes.SWAP_CHAT}/{swapId}",
                            arguments = listOf(navArgument("swapId") { type = NavType.StringType })
                        ) { backStackEntry ->
                            val swapId = backStackEntry.arguments?.getString("swapId").orEmpty()
                            val chatViewModel: SwapChatViewModel = viewModel(
                                key = "${uid}_$swapId",
                                factory = viewModelFactory {
                                    initializer {
                                        val app = checkNotNull(this[APPLICATION_KEY])
                                        val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                                        SwapChatViewModel(
                                            repository = TabadalniRepository(db),
                                            swapId = swapId,
                                            currentUserId = uid
                                        )
                                    }
                                }
                            )
                            val swapChatState by chatViewModel.swapState.collectAsStateWithLifecycle()
                            val messagesState by chatViewModel.messagesState.collectAsStateWithLifecycle()
                            val isSending by chatViewModel.isSending.collectAsStateWithLifecycle()
                            val senderName = (profileState as? UiState.Success)?.data?.displayName ?: initialName
                            val allReviews = (reviewsState as? UiState.Success)?.data ?: emptyList()

                            SwapChatScreen(
                                swapState = swapChatState,
                                messagesState = messagesState,
                                reviews = allReviews,
                                currentUserId = uid,
                                isMutating = isMutating,
                                isSending = isSending,
                                onBack = { navController.popBackStack() },
                                onRespond = viewModel::respondToSwap,
                                onCancel = viewModel::cancelSwap,
                                onConfirmComplete = viewModel::confirmSwapCompletion,
                                onSubmitReview = { swap, rating, comment ->
                                    viewModel.submitReview(swap, rating, comment)
                                },
                                onSendMessage = { text, onSent ->
                                    chatViewModel.sendMessage(senderName, text, onSent)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NavIconWithOptionalBadge(
    icon: ImageVector,
    label: String,
    badgeCount: Int
) {
    if (badgeCount > 0) {
        BadgedBox(
            badge = {
                Badge {
                    Text(if (badgeCount > 9) "+9" else "$badgeCount")
                }
            }
        ) {
            Icon(imageVector = icon, contentDescription = label)
        }
    } else {
        Icon(imageVector = icon, contentDescription = label)
    }
}
