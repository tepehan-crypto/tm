package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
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
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.auth.signOutWithCleanup
import com.example.data.model.CommunityGroup
import com.example.data.repository.CommunityRepository
import com.example.data.repository.SocialRepository
import com.example.ui.components.CommentsBottomSheet
import com.example.ui.components.PostComposerSheet
import com.example.ui.components.ProfileDialog
import com.example.ui.components.TepehanBrandTopBar
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.EventsScreen
import com.example.ui.screens.FeedScreen
import com.example.ui.screens.GroupsScreen
import com.example.ui.screens.HeritageMapScreen
import com.example.ui.screens.MessagesScreen
import com.example.ui.theme.TepehanMedyaTheme
import com.example.ui.viewmodel.TepehanViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

const val ROUTE_FEED = "feed"
const val ROUTE_MAP = "heritage_map"
const val ROUTE_EVENTS = "events"
const val ROUTE_GROUPS = "groups"
const val ROUTE_MESSAGES = "messages"

private data class NavDestinationItem(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val subtitle: String
)

private val navItems = listOf(
    NavDestinationItem(ROUTE_FEED, R.string.nav_feed, Icons.Filled.Home, Icons.Outlined.Home, "Haberler ve Topluluk Akışı"),
    NavDestinationItem(ROUTE_MAP, R.string.nav_map, Icons.Filled.Map, Icons.Outlined.Map, "Tarihi Yerler ve Kültür Haritası"),
    NavDestinationItem(ROUTE_EVENTS, R.string.nav_events, Icons.Filled.Event, Icons.Outlined.Event, "Yaklaşan Buluşma ve Şenlikler"),
    NavDestinationItem(ROUTE_GROUPS, R.string.nav_groups, Icons.Filled.Groups, Icons.Outlined.Groups, "Tepehan Topluluk Grupları"),
    NavDestinationItem(ROUTE_MESSAGES, R.string.nav_messages, Icons.Filled.Forum, Icons.Outlined.Forum, "Hemşehri Sohbetleri")
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TepehanMedyaTheme {
                AppContent()
            }
        }
    }
}

@Composable
fun AppContent() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        val uid = user.uid
        key(uid) {
            TepehanMainShell(
                currentUserId = uid,
                initialDisplayName = user.displayName ?: "Tepehan Üyesi",
                initialEmail = user.email,
                initialPhotoUrl = user.photoUrl?.toString()
            )
        }
    }
}

@Composable
fun TepehanMainShell(
    currentUserId: String,
    initialDisplayName: String,
    initialEmail: String?,
    initialPhotoUrl: String?
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: TepehanViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                TepehanViewModel(
                    socialRepo = SocialRepository(db),
                    communityRepo = CommunityRepository(db),
                    currentUserId = currentUserId,
                    initialDisplayName = initialDisplayName,
                    initialEmail = initialEmail,
                    initialPhotoUrl = initialPhotoUrl
                )
            }
        }
    )

    val postsState by viewModel.postsState.collectAsStateWithLifecycle()
    val likedPostIds by viewModel.likedPostIds.collectAsStateWithLifecycle()
    val profilesState by viewModel.profilesState.collectAsStateWithLifecycle()
    val groupsState by viewModel.groupsState.collectAsStateWithLifecycle()
    val joinedGroupIds by viewModel.joinedGroupIds.collectAsStateWithLifecycle()
    val eventsState by viewModel.eventsState.collectAsStateWithLifecycle()
    val attendingEventIds by viewModel.attendingEventIds.collectAsStateWithLifecycle()
    val conversationsState by viewModel.conversationsState.collectAsStateWithLifecycle()
    val commentsState by viewModel.commentsState.collectAsStateWithLifecycle()
    val groupMessagesState by viewModel.groupMessagesState.collectAsStateWithLifecycle()
    val directMessagesState by viewModel.directMessagesState.collectAsStateWithLifecycle()

    val selectedPostIdForComments by viewModel.selectedPostIdForComments.collectAsStateWithLifecycle()
    val selectedGroupId by viewModel.selectedGroupId.collectAsStateWithLifecycle()
    val selectedConversationId by viewModel.selectedConversationId.collectAsStateWithLifecycle()
    val isSubmitting by viewModel.isSubmitting.collectAsStateWithLifecycle()

    val myProfile = viewModel.currentUserProfile(initialDisplayName, initialPhotoUrl)
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_FEED
    val currentNavItem = navItems.firstOrNull { it.route == currentRoute } ?: navItems.first()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(Unit) {
        viewModel.toastEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    var showComposer by remember { mutableStateOf(false) }
    var composerLocation by remember { mutableStateOf("") }
    var composerCategory by remember { mutableStateOf("genel") }
    var composerGroup by remember { mutableStateOf<CommunityGroup?>(null) }
    var showProfileDialog by remember { mutableStateOf(false) }

    fun openPostComposer(
        initialLocation: String = "",
        initialCategory: String = "genel",
        group: CommunityGroup? = null
    ) {
        composerLocation = initialLocation
        composerCategory = initialCategory
        composerGroup = group
        showComposer = true
    }

    fun navigateToTab(route: String) {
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
            if (useNavRail) {
                NavigationRail {
                    navItems.forEach { item ->
                        val selected = currentRoute == item.route
                        val label = stringResource(item.labelRes)
                        NavigationRailItem(
                            selected = selected,
                            onClick = { navigateToTab(item.route) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                    contentDescription = label
                                )
                            },
                            label = { Text(label) },
                            modifier = Modifier.testTag("nav_${item.route}")
                        )
                    }
                }
            }

            Scaffold(
                contentWindowInsets = WindowInsets.statusBars,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    TepehanBrandTopBar(
                        subtitle = currentNavItem.subtitle,
                        userName = myProfile.displayName,
                        userPhotoUrl = myProfile.photoUrl.ifBlank { initialPhotoUrl },
                        onProfileClick = { showProfileDialog = true }
                    )
                },
                bottomBar = {
                    if (!useNavRail) {
                        NavigationBar(windowInsets = WindowInsets.navigationBars) {
                            navItems.forEach { item ->
                                val selected = currentRoute == item.route
                                val label = stringResource(item.labelRes)
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateToTab(item.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = label
                                        )
                                    },
                                    label = { Text(label, maxLines = 1) },
                                    modifier = Modifier.testTag("nav_${item.route}")
                                )
                            }
                        }
                    }
                },
                floatingActionButton = {
                    if (currentRoute == ROUTE_FEED) {
                        FloatingActionButton(
                            onClick = { openPostComposer() },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.testTag("fab_create_post")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = stringResource(R.string.cd_create_post)
                            )
                        }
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
                        startDestination = ROUTE_FEED
                    ) {
                        composable(ROUTE_FEED) {
                            FeedScreen(
                                postsState = postsState,
                                likedPostIds = likedPostIds,
                                currentUserId = currentUserId,
                                onOpenComposer = { loc, cat -> openPostComposer(loc, cat) },
                                onToggleLike = { viewModel.toggleLike(it) },
                                onOpenComments = { viewModel.openComments(it) },
                                onDeletePost = { viewModel.deletePost(it) }
                            )
                        }
                        composable(ROUTE_MAP) {
                            HeritageMapScreen(
                                onShareAboutPlace = { placeName ->
                                    openPostComposer(
                                        initialLocation = placeName,
                                        initialCategory = "tarih"
                                    )
                                }
                            )
                        }
                        composable(ROUTE_EVENTS) {
                            EventsScreen(
                                eventsState = eventsState,
                                attendingEventIds = attendingEventIds,
                                isSubmitting = isSubmitting,
                                onToggleRsvp = { viewModel.toggleRsvpEvent(it, myProfile.displayName) },
                                onCreateEvent = { title, desc, loc, date, cat, onSuccess ->
                                    viewModel.createEvent(title, desc, loc, date, cat, myProfile.displayName, onSuccess)
                                }
                            )
                        }
                        composable(ROUTE_GROUPS) {
                            GroupsScreen(
                                groupsState = groupsState,
                                joinedGroupIds = joinedGroupIds,
                                selectedGroupId = selectedGroupId,
                                postsState = postsState,
                                likedPostIds = likedPostIds,
                                groupMessagesState = groupMessagesState,
                                currentUserId = currentUserId,
                                isSubmitting = isSubmitting,
                                onSelectGroup = { viewModel.selectGroup(it) },
                                onToggleJoin = { viewModel.toggleJoinGroup(it, myProfile.displayName) },
                                onCreateGroup = { name, desc, cat, onSuccess ->
                                    viewModel.createGroup(name, desc, cat, myProfile.displayName, onSuccess)
                                },
                                onOpenGroupPostComposer = { group ->
                                    openPostComposer(
                                        initialLocation = "Tepehan",
                                        initialCategory = "genel",
                                        group = group
                                    )
                                },
                                onToggleLike = { viewModel.toggleLike(it) },
                                onOpenComments = { viewModel.openComments(it) },
                                onDeletePost = { viewModel.deletePost(it) },
                                onSendGroupMessage = { groupId, text, clear ->
                                    viewModel.sendGroupMessage(groupId, myProfile.displayName, text, clear)
                                }
                            )
                        }
                        composable(ROUTE_MESSAGES) {
                            MessagesScreen(
                                conversationsState = conversationsState,
                                profilesState = profilesState,
                                selectedConversationId = selectedConversationId,
                                directMessagesState = directMessagesState,
                                currentUserId = currentUserId,
                                onSelectConversation = { viewModel.selectConversation(it) },
                                onStartConversationWith = { other ->
                                    viewModel.startConversation(myProfile.displayName, other) {}
                                },
                                onSendDirectMessage = { conv, text, clear ->
                                    viewModel.sendDirectMessage(conv, myProfile.displayName, text, clear)
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showComposer) {
        PostComposerSheet(
            isSubmitting = isSubmitting,
            initialLocationTag = composerLocation,
            initialCategory = composerCategory,
            groupName = composerGroup?.name,
            onDismiss = { showComposer = false },
            onPublish = { content, category, locationTag, photoUri ->
                viewModel.createPost(
                    context = context,
                    authorName = myProfile.displayName,
                    authorPhotoUrl = myProfile.photoUrl.ifBlank { initialPhotoUrl },
                    content = content,
                    category = category,
                    locationTag = locationTag,
                    photoUri = photoUri,
                    groupId = composerGroup?.id,
                    groupName = composerGroup?.name,
                    onSuccess = { showComposer = false }
                )
            }
        )
    }

    selectedPostIdForComments?.let { postId ->
        CommentsBottomSheet(
            commentsState = commentsState,
            isSubmitting = isSubmitting,
            onDismiss = { viewModel.openComments(null) },
            onAddComment = { text, clear ->
                viewModel.addComment(postId, myProfile.displayName, text, clear)
            }
        )
    }

    if (showProfileDialog) {
        ProfileDialog(
            profile = myProfile,
            isSubmitting = isSubmitting,
            onDismiss = { showProfileDialog = false },
            onSave = { name, bio, hometown ->
                viewModel.updateProfile(name, bio, hometown)
                showProfileDialog = false
            },
            onSignOut = {
                showProfileDialog = false
                signOutWithCleanup(credentialManager, scope)
            }
        )
    }
}
