package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material.icons.filled.NotificationImportant
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material.icons.filled.RssFeed
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.Friend
import com.example.data.model.FriendRequest
import com.example.data.model.UserProfile
import com.example.data.model.UserSearchFilter
import com.example.ui.components.EditProfileDialog
import com.example.ui.components.NewPostDialog
import com.example.ui.components.PostCard
import com.example.ui.viewmodel.FeedUiState
import com.example.ui.viewmodel.SocialViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import java.text.SimpleDateFormat
import java.util.Locale

enum class FriendsTab(val title: String, val icon: ImageVector, val testTag: String) {
    FEED("منشورات الأصدقاء", Icons.Default.RssFeed, "tab_friends_feed"),
    MY_FRIENDS("قائمة الأصدقاء", Icons.Default.Group, "tab_my_friends"),
    REQUESTS("طلبات الصداقة", Icons.Default.NotificationImportant, "tab_friend_requests"),
    DISCOVER("البحث عن أصدقاء", Icons.Default.Search, "tab_discover_friends")
}

@Composable
fun FriendsScreen(
    viewModel: SocialViewModel,
    modifier: Modifier = Modifier,
    showFab: Boolean = true,
    onStartChat: ((userId: String, name: String, avatar: String) -> Unit)? = null
) {
    var selectedTab by remember { mutableStateOf(FriendsTab.FEED) }
    val friends by viewModel.friendsList.collectAsState()
    val incomingRequests by viewModel.incomingRequests.collectAsState()
    val sentRequests by viewModel.sentRequests.collectAsState()
    val communityUsers by viewModel.communityUsers.collectAsState()
    val friendsFeedState by viewModel.friendsFeedState.collectAsState()
    val commentsState by viewModel.commentsState.collectAsState()
    val isPublishing by viewModel.isPublishing.collectAsState()

    val searchQuery by viewModel.userSearchQuery.collectAsState()
    val searchFilter by viewModel.userSearchFilter.collectAsState()
    var friendToUnfriend by remember { mutableStateOf<Friend?>(null) }
    var showComposePostDialog by remember { mutableStateOf(false) }

    val auth = Firebase.auth
    val currentUser = auth.currentUser

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("friends_screen"),
        floatingActionButton = {
            if (showFab) {
                FloatingActionButton(
                    onClick = { showComposePostDialog = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    shape = CircleShape,
                    modifier = Modifier.testTag("friends_compose_fab")
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = stringResource(R.string.compose_post_with_friends),
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
        // Top Navigation Tabs for Friendship System
        ScrollableTabRow(
            selectedTabIndex = selectedTab.ordinal,
            edgePadding = 12.dp,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("friends_navigation_tab_row")
        ) {
            FriendsTab.entries.forEach { tab ->
                val isSelected = selectedTab == tab
                Tab(
                    selected = isSelected,
                    onClick = { selectedTab = tab },
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (tab == FriendsTab.REQUESTS && incomingRequests.isNotEmpty()) {
                                BadgedBox(badge = {
                                    Badge(containerColor = MaterialTheme.colorScheme.error) {
                                        Text("${incomingRequests.size}")
                                    }
                                }) {
                                    Icon(
                                        imageVector = tab.icon,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            } else {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = tab.title,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                fontSize = 13.sp
                            )
                        }
                    },
                    modifier = Modifier.testTag(tab.testTag)
                )
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

        // Tab Content
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            when (selectedTab) {
                // Tab 1: Friends Feed
                FriendsTab.FEED -> {
                    FriendsFeedContent(
                        friendsFeedState = friendsFeedState,
                        friendsCount = friends.size,
                        commentsState = commentsState,
                        viewModel = viewModel,
                        onNavigateToDiscover = { selectedTab = FriendsTab.DISCOVER },
                        onComposePost = { showComposePostDialog = true }
                    )
                }

                // Tab 2: My Friends List
                FriendsTab.MY_FRIENDS -> {
                    MyFriendsContent(
                        friends = friends,
                        onUnfriendClick = { friendToUnfriend = it },
                        onNavigateToDiscover = { selectedTab = FriendsTab.DISCOVER },
                        onStartChat = onStartChat
                    )
                }

                // Tab 3: Friend Requests (Incoming & Sent)
                FriendsTab.REQUESTS -> {
                    FriendRequestsContent(
                        incomingRequests = incomingRequests,
                        sentRequests = sentRequests,
                        onAccept = { viewModel.acceptFriendRequest(it) },
                        onReject = { viewModel.rejectFriendRequest(it) }
                    )
                }

                // Tab 4: Discover & Search Friends by name or email
                FriendsTab.DISCOVER -> {
                    DiscoverFriendsContent(
                        users = communityUsers,
                        searchQuery = searchQuery,
                        searchFilter = searchFilter,
                        onSearchChange = { viewModel.setUserSearchQuery(it) },
                        onFilterChange = { viewModel.setUserSearchFilter(it) },
                        onSendRequest = { user ->
                            viewModel.sendFriendRequest(user.userId, user.displayName, user.avatarUrl)
                        },
                        onAcceptRequest = { viewModel.acceptFriendRequest(it) },
                        onRejectRequest = { viewModel.rejectFriendRequest(it) },
                        incomingRequests = incomingRequests,
                        onStartChat = onStartChat
                    )
                }
            }
        }
    }
}

    // Compose Post Dialog
    if (showComposePostDialog) {
        NewPostDialog(
            onDismissRequest = { showComposePostDialog = false },
            onSubmitPost = { content, imageUri, hashtags ->
                viewModel.createPost(content, imageUri, hashtags) {
                    showComposePostDialog = false
                }
            },
            isPublishing = isPublishing,
            authorName = currentUser?.displayName,
            authorPhotoUrl = currentUser?.photoUrl?.toString()
        )
    }

    // Confirmation dialog for unfriending
    friendToUnfriend?.let { friend ->
        AlertDialog(
            onDismissRequest = { friendToUnfriend = null },
            title = { Text(text = "إلغاء الصداقة") },
            text = { Text("هل أنت متأكد من رغبتك في إزالة ${friend.displayName} من قائمة أصدقائك؟") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.removeFriend(friend.friendId)
                        friendToUnfriend = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("confirm_unfriend_button")
                ) {
                    Text("إلغاء الصداقة")
                }
            },
            dismissButton = {
                TextButton(onClick = { friendToUnfriend = null }) {
                    Text("تراجع")
                }
            }
        )
    }
}

/**
 * Interface to display a list of friends' posts supporting text and attached images using LazyColumn.
 */
@Composable
fun FriendsFeedContent(
    friendsFeedState: FeedUiState,
    friendsCount: Int,
    commentsState: Map<String, List<com.example.data.model.Comment>>,
    viewModel: SocialViewModel,
    onNavigateToDiscover: () -> Unit,
    modifier: Modifier = Modifier,
    onComposePost: (() -> Unit)? = null
) {
    AnimatedContent(
        targetState = friendsFeedState,
        contentKey = { state ->
            when (state) {
                is FeedUiState.Loading -> "loading"
                is FeedUiState.Error -> "error"
                is FeedUiState.Success -> when {
                    friendsCount == 0 -> "no_friends"
                    state.posts.isEmpty() -> "empty"
                    else -> "list"
                }
            }
        },
        transitionSpec = {
            (fadeIn(tween(340, easing = FastOutSlowInEasing)) +
                slideInVertically(tween(360, easing = FastOutSlowInEasing)) { it / 18 })
                .togetherWith(fadeOut(tween(220)))
        },
        modifier = modifier,
        label = "friends_feed_transition"
    ) { state ->
        when (state) {
        is FeedUiState.Loading -> {
            com.example.ui.components.PostsSkeletonFeed(modifier = Modifier.fillMaxSize())
        }
        is FeedUiState.Error -> {
            Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Text(text = state.message, color = MaterialTheme.colorScheme.error)
            }
        }
        is FeedUiState.Success -> {
            val posts = state.posts
            if (friendsCount == 0) {
                // Empty state when user has no friends yet
                Column(
                    modifier = modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                        modifier = Modifier.size(72.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Group,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "ليس لديك أصدقاء بعد في المجتمع",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "أرسل طلبات صداقة لتشاهد منشورات وتجارب أصدقائك الفنيين هنا في خطك الزمني.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 13.sp
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    Button(
                        onClick = onNavigateToDiscover,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("add_friends_button")
                    ) {
                        Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("استكشاف وإضافة أصدقاء")
                    }
                }
            } else if (posts.isEmpty()) {
                // Friends exist but no posts yet
                Column(
                    modifier = modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.RssFeed,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "لا توجد منشورات لأصدقائك حتى الآن",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "شارك أنت أول منشور أو شجع أصدقاءك على مشاركة تجاربهم!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (onComposePost != null) {
                        Spacer(modifier = Modifier.height(18.dp))
                        Button(
                            onClick = onComposePost,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("compose_first_post_button")
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("كتابة منشور ومشاركته مع الأصدقاء")
                        }
                    }
                }
            } else {
                // LazyColumn for friends' posts with staggered entrance
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("friends_posts_lazy_column"),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    itemsIndexed(items = posts, key = { _, post -> post.id }) { index, post ->
                        LaunchedEffect(post.id) {
                            viewModel.observeCommentsForPost(post.id)
                        }
                        val commentsForPost = commentsState[post.id] ?: emptyList()

                        com.example.ui.components.AnimatedPostEntrance(
                            itemKey = post.id,
                            index = index,
                            modifier = Modifier.animateItem()
                        ) {
                            PostCard(
                                post = post,
                                comments = commentsForPost,
                                isCommentsLoading = false,
                                onLikeToggle = { p -> viewModel.toggleLike(p) },
                                onAddComment = { p, commentText -> viewModel.addComment(p, commentText) },
                                onReplyComment = { p, commentText, replyId, replyAuthor ->
                                    viewModel.addComment(p, commentText, replyId, replyAuthor)
                                },
                                onHashtagClick = { tag -> viewModel.filterByHashtag(tag) }
                            )
                        }
                    }
                }
            }
        }
    }
    }
}

@Composable
fun MyFriendsContent(
    friends: List<Friend>,
    onUnfriendClick: (Friend) -> Unit,
    onNavigateToDiscover: () -> Unit,
    modifier: Modifier = Modifier,
    onStartChat: ((userId: String, name: String, avatar: String) -> Unit)? = null
) {
    val dateFormat = remember { SimpleDateFormat("d MMMM yyyy", Locale.getDefault()) }

    if (friends.isEmpty()) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Default.Group,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.size(64.dp)
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = stringResource(R.string.no_friends_yet),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = onNavigateToDiscover,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("discover_friends_button")
            ) {
                Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("البحث عن أصدقاء")
            }
        }
    } else {
        LazyColumn(
            modifier = modifier
                .fillMaxSize()
                .testTag("friends_list_lazy_column"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "أصدقاؤك الحاليون (${friends.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    TextButton(
                        onClick = onNavigateToDiscover,
                        modifier = Modifier.testTag("search_more_friends_button")
                    ) {
                        Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("البحث عن أصدقاء", fontSize = 12.sp)
                    }
                }
            }

            items(items = friends, key = { it.friendId }) { friend ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("friend_item_${friend.friendId}"),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (friend.avatarUrl.isNotBlank()) {
                            AsyncImage(
                                model = friend.avatarUrl,
                                contentDescription = null,
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(46.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Person,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = friend.displayName.ifBlank { "مستخدم" },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (friend.since != null) {
                                Text(
                                    text = "صديق منذ: ${dateFormat.format(friend.since)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 11.sp
                                )
                            }
                        }

                        if (onStartChat != null) {
                            IconButton(
                                onClick = {
                                    onStartChat(friend.friendId, friend.displayName, friend.avatarUrl)
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("chat_with_friend_${friend.friendId}")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Chat,
                                    contentDescription = stringResource(R.string.message_friend),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        IconButton(
                            onClick = { onUnfriendClick(friend) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("unfriend_button_${friend.friendId}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.PersonRemove,
                                contentDescription = "إلغاء الصداقة",
                                tint = MaterialTheme.colorScheme.error.copy(alpha = 0.8f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FriendRequestsContent(
    incomingRequests: List<FriendRequest>,
    sentRequests: List<FriendRequest>,
    onAccept: (FriendRequest) -> Unit,
    onReject: (FriendRequest) -> Unit,
    modifier: Modifier = Modifier
) {
    val dateFormat = remember { SimpleDateFormat("d MMMM, h:mm a", Locale.getDefault()) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("friend_requests_lazy_column"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Section 1: Incoming Requests
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "طلبات الصداقة الواردة",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (incomingRequests.isNotEmpty()) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary
                    ) {
                        Text(
                            text = "${incomingRequests.size}",
                            color = MaterialTheme.colorScheme.onPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }

        if (incomingRequests.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                ) {
                    Box(modifier = Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) {
                        Text(
                            text = stringResource(R.string.no_incoming_requests),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(items = incomingRequests, key = { it.id }) { request ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("incoming_request_${request.id}"),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (request.senderAvatarUrl.isNotBlank()) {
                                AsyncImage(
                                    model = request.senderAvatarUrl,
                                    contentDescription = null,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Person,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = request.senderName.ifBlank { "مستخدم" },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                request.createdAt?.let { date ->
                                    Text(
                                        text = dateFormat.format(date),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Accept and Reject buttons
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Accept button
                            Button(
                                onClick = { onAccept(request) },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("accept_request_${request.id}")
                            ) {
                                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("قبول الطلب", fontWeight = FontWeight.Bold)
                            }

                            // Reject button
                            OutlinedButton(
                                onClick = { onReject(request) },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("reject_request_${request.id}")
                            ) {
                                Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("رفض")
                            }
                        }
                    }
                }
            }
        }

        // Section 2: Sent Requests
        item {
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "الطلبات المرسلة",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        if (sentRequests.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                ) {
                    Box(modifier = Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                        Text(
                            text = "لم ترسل أي طلبات صداقة حالياً.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(items = sentRequests, key = { it.id }) { request ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sent_request_${request.id}"),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (request.receiverAvatarUrl.isNotBlank()) {
                            AsyncImage(
                                model = request.receiverAvatarUrl,
                                contentDescription = null,
                                modifier = Modifier.size(40.dp).clip(CircleShape),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.size(20.dp))
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = request.receiverName.ifBlank { "مستخدم" },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "الحالة: ${if (request.status == com.example.data.model.FriendRequestStatus.ACCEPTED) "مقبول ✓" else if (request.status == com.example.data.model.FriendRequestStatus.REJECTED) "مرفوض" else "قيد الانتظار"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (request.status == com.example.data.model.FriendRequestStatus.ACCEPTED) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = if (request.status == com.example.data.model.FriendRequestStatus.ACCEPTED) "تم القبول" else "قيد الانتظار",
                                fontSize = 11.sp,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DiscoverFriendsContent(
    users: List<UserProfile>,
    searchQuery: String,
    searchFilter: UserSearchFilter = UserSearchFilter.ALL,
    onSearchChange: (String) -> Unit,
    onFilterChange: (UserSearchFilter) -> Unit = {},
    onSendRequest: (UserProfile) -> Unit,
    onAcceptRequest: ((FriendRequest) -> Unit)? = null,
    onRejectRequest: ((FriendRequest) -> Unit)? = null,
    incomingRequests: List<FriendRequest> = emptyList(),
    modifier: Modifier = Modifier,
    onStartChat: ((userId: String, name: String, avatar: String) -> Unit)? = null
) {
    val filteredUsers = remember(users, searchQuery, searchFilter) {
        if (searchQuery.isBlank()) {
            users
        } else {
            users.filter { it.matchesQuery(searchQuery, searchFilter) }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("discover_friends_section")
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        // Search Input Card with M3 elevation and design
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            shadowElevation = 1.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(bottom = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "البحث عن مستخدمين لإضافتهم",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                // Search field for user's name or email
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = {
                        Text(
                            text = "ابحث بالاسم أو البريد الإلكتروني…",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "أيقونة البحث",
                            tint = if (searchQuery.isNotBlank()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotBlank()) {
                            IconButton(
                                onClick = { onSearchChange("") },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("clear_user_search_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "مسح البحث",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("user_search_input"),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Search Filter Chips (All, By Name, By Email)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "نطاق البحث:",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 11.sp
                    )

                    FilterChip(
                        selected = searchFilter == UserSearchFilter.ALL,
                        onClick = { onFilterChange(UserSearchFilter.ALL) },
                        label = { Text("الكل", fontSize = 11.sp) },
                        modifier = Modifier.testTag("filter_all_users_chip")
                    )

                    FilterChip(
                        selected = searchFilter == UserSearchFilter.NAME,
                        onClick = { onFilterChange(UserSearchFilter.NAME) },
                        label = { Text("بالاسم", fontSize = 11.sp) },
                        leadingIcon = {
                            Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.size(14.dp))
                        },
                        modifier = Modifier.testTag("filter_by_name_chip")
                    )

                    FilterChip(
                        selected = searchFilter == UserSearchFilter.EMAIL,
                        onClick = { onFilterChange(UserSearchFilter.EMAIL) },
                        label = { Text("بالبريد", fontSize = 11.sp) },
                        leadingIcon = {
                            Icon(Icons.Default.Email, contentDescription = null, modifier = Modifier.size(14.dp))
                        },
                        modifier = Modifier.testTag("filter_by_email_chip")
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Results counter / status header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val countText = if (searchQuery.isNotBlank()) {
                "نتائج البحث عن \"$searchQuery\" (${filteredUsers.size})"
            } else {
                "أعضاء المجتمع المتاحون (${filteredUsers.size})"
            }
            Text(
                text = countText,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (searchQuery.isNotBlank()) {
                TextButton(
                    onClick = { onSearchChange("") },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text("إلغاء التصفية", fontSize = 12.sp)
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        if (filteredUsers.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            modifier = Modifier.size(48.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = if (searchQuery.isNotBlank()) {
                                "لم يتم العثور على أي مستخدم يطابق \"$searchQuery\""
                            } else {
                                "لا يوجد مستخدمون متاحون للاستكشاف حالياً."
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.testTag("empty_search_results_text")
                        )
                        if (searchQuery.isNotBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "تأكد من كتابة الاسم أو عنوان البريد الإلكتروني بدقة.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 12.sp
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            OutlinedButton(
                                onClick = { onSearchChange("") },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.testTag("clear_search_empty_state_button")
                            ) {
                                Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("مسح البحث وعرض الجميع")
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("discover_users_lazy_column"),
                contentPadding = PaddingValues(bottom = 80.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(items = filteredUsers, key = { it.userId }) { user ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("community_user_card_${user.userId}"),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (user.avatarUrl.isNotBlank()) {
                                AsyncImage(
                                    model = user.avatarUrl,
                                    contentDescription = null,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Person,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(26.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = user.displayName.ifBlank { "مستخدم" },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.testTag("user_display_name_${user.userId}")
                                )
                                if (user.email.isNotBlank()) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.Email,
                                            contentDescription = null,
                                            modifier = Modifier.size(12.dp),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = user.email,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontSize = 12.sp,
                                            modifier = Modifier.testTag("user_email_${user.userId}")
                                        )
                                    }
                                }
                                // Search match highlight indicator
                                if (searchQuery.isNotBlank()) {
                                    val matchType = when {
                                        user.displayName.contains(searchQuery, ignoreCase = true) && user.email.contains(searchQuery, ignoreCase = true) -> "تطابق بالاسم والبريد"
                                        user.displayName.contains(searchQuery, ignoreCase = true) -> "تطابق بالاسم"
                                        user.email.contains(searchQuery, ignoreCase = true) -> "تطابق بالبريد"
                                        else -> null
                                    }
                                    if (matchType != null) {
                                        Surface(
                                            shape = RoundedCornerShape(4.dp),
                                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                                            modifier = Modifier.padding(top = 4.dp)
                                        ) {
                                            Text(
                                                text = matchType,
                                                fontSize = 10.sp,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            when {
                                user.isFriend -> {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        if (onStartChat != null) {
                                            IconButton(
                                                onClick = {
                                                    onStartChat(user.userId, user.displayName, user.avatarUrl)
                                                },
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .testTag("chat_with_user_${user.userId}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Filled.Chat,
                                                    contentDescription = stringResource(R.string.message_friend),
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            modifier = Modifier.testTag("friend_badge_${user.userId}")
                                        ) {
                                            Text(
                                                text = "صديق ✓",
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }
                                user.hasPendingSentRequest -> {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier.testTag("pending_sent_badge_${user.userId}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.HourglassEmpty,
                                                contentDescription = null,
                                                modifier = Modifier.size(14.dp),
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "تم الإرسال",
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                fontSize = 12.sp
                                            )
                                        }
                                    }
                                }
                                user.hasPendingIncomingRequest -> {
                                    val matchingReq = incomingRequests.firstOrNull { it.senderId == user.userId }
                                    if (matchingReq != null && onAcceptRequest != null && onRejectRequest != null) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            IconButton(
                                                onClick = { onAcceptRequest(matchingReq) },
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .testTag("accept_request_${matchingReq.id}")
                                            ) {
                                                Icon(Icons.Default.Check, contentDescription = "قبول", tint = MaterialTheme.colorScheme.primary)
                                            }
                                            IconButton(
                                                onClick = { onRejectRequest(matchingReq) },
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .testTag("reject_request_${matchingReq.id}")
                                            ) {
                                                Icon(Icons.Default.Close, contentDescription = "رفض", tint = MaterialTheme.colorScheme.error)
                                            }
                                        }
                                    } else {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = MaterialTheme.colorScheme.tertiaryContainer
                                        ) {
                                            Text(
                                                text = "طلب وارد",
                                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }
                                else -> {
                                    Button(
                                        onClick = { onSendRequest(user) },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.testTag("send_request_${user.userId}")
                                    ) {
                                        Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("إضافة صديق", fontSize = 12.sp)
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

