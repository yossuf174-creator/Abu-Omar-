package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import androidx.compose.foundation.border
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.RssFeed
import androidx.compose.material.icons.filled.Search
import com.example.ui.components.CreatePostBottomSheet
import com.example.ui.components.NewPostDialog
import com.example.ui.components.PostCard
import com.example.ui.screens.DiscoverFriendsContent
import com.example.ui.screens.FriendsFeedContent
import com.example.ui.screens.FriendsScreen
import com.example.ui.components.AnimatedPostEntrance
import com.example.ui.components.PostsSkeletonFeed
import com.example.ui.viewmodel.FeedUiState
import com.example.ui.viewmodel.SocialViewModel
import kotlinx.coroutines.launch

enum class CommunityFeedView {
    ALL_POSTS,
    FRIENDS_POSTS,
    FRIENDS_MANAGEMENT,
    SEARCH_USERS,
    MY_PROFILE
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedScreen(
    viewModel: SocialViewModel,
    userPhotoUrl: String?,
    userName: String?,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
    showTopBar: Boolean = false,
    onStartChat: ((userId: String, name: String, avatar: String) -> Unit)? = null,
    isDarkTheme: Boolean = isSystemInDarkTheme(),
    onToggleTheme: (Boolean) -> Unit = {}
) {
    val feedState by viewModel.feedState.collectAsState()
    val selectedHashtag by viewModel.selectedHashtag.collectAsState()
    val isPublishing by viewModel.isPublishing.collectAsState()
    val commentsState by viewModel.commentsState.collectAsState()

    var showCreatePostSheet by remember { mutableStateOf(false) }
    var showNewPostDialog by remember { mutableStateOf(false) }
    var currentFeedView by remember { mutableStateOf(CommunityFeedView.ALL_POSTS) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val coroutineScope = rememberCoroutineScope()

    // Handle back button when viewing profile or other views to return to home feed
    BackHandler(enabled = currentFeedView != CommunityFeedView.ALL_POSTS) {
        currentFeedView = CommunityFeedView.ALL_POSTS
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            if (showTopBar) {
                TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = stringResource(R.string.app_name),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                },
                actions = {
                    if (!userPhotoUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = userPhotoUrl,
                            contentDescription = "الملف الشخصي",
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .clickable { currentFeedView = CommunityFeedView.MY_PROFILE }
                                .testTag("nav_to_profile_avatar")
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    IconButton(
                        onClick = onSignOut,
                        modifier = Modifier.testTag("sign_out_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                            contentDescription = stringResource(R.string.sign_out),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
            }
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showNewPostDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = CircleShape,
                modifier = Modifier.testTag("create_post_fab")
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = stringResource(R.string.compose_post_with_friends),
                    modifier = Modifier.size(28.dp)
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 780.dp)
            ) {
            // Quick New Post Prompt Card
            Card(
                onClick = { showNewPostDialog = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .testTag("create_post_card"),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                ),
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (!userPhotoUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = userPhotoUrl,
                            contentDescription = "الملف الشخصي",
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .clickable { currentFeedView = CommunityFeedView.MY_PROFILE }
                                .testTag("quick_post_profile_avatar")
                        )
                    } else {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier
                                .size(36.dp)
                                .clickable { currentFeedView = CommunityFeedView.MY_PROFILE }
                                .testTag("quick_post_profile_avatar")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Person,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .background(
                                MaterialTheme.colorScheme.surface,
                                RoundedCornerShape(20.dp)
                            )
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = "اكتب منشوراً جديداً أو شارك صورة...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = { showNewPostDialog = true },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Default.AddPhotoAlternate,
                            contentDescription = "إضافة صورة",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
            // Active Hashtag Filter Banner (satisfies Request 6)
            AnimatedVisibility(visible = !selectedHashtag.isNullOrBlank()) {
                selectedHashtag?.let { tag ->
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("hashtag_filter_banner")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Tag,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "${stringResource(R.string.filter_active_tag)} #$tag",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }

                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .clickable { viewModel.clearHashtagFilter() }
                                    .testTag("clear_hashtag_filter_button")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.clear_filter),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Feed Mode Switcher (All Posts vs Friends Posts vs Friendship Management vs Search Users)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = currentFeedView == CommunityFeedView.ALL_POSTS,
                    onClick = { currentFeedView = CommunityFeedView.ALL_POSTS },
                    label = { Text("جميع المنشورات", fontSize = 12.sp) },
                    leadingIcon = {
                        Icon(Icons.Default.RssFeed, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    modifier = Modifier.testTag("tab_all_posts")
                )

                FilterChip(
                    selected = currentFeedView == CommunityFeedView.FRIENDS_POSTS,
                    onClick = { currentFeedView = CommunityFeedView.FRIENDS_POSTS },
                    label = { Text("منشورات الأصدقاء", fontSize = 12.sp) },
                    leadingIcon = {
                        Icon(Icons.Default.Group, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    modifier = Modifier.testTag("tab_friends_posts")
                )

                FilterChip(
                    selected = currentFeedView == CommunityFeedView.FRIENDS_MANAGEMENT,
                    onClick = { currentFeedView = CommunityFeedView.FRIENDS_MANAGEMENT },
                    label = {
                        val incomingReqs by viewModel.incomingRequests.collectAsState()
                        if (incomingReqs.isNotEmpty()) {
                            Text("الطلبات (${incomingReqs.size})", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        } else {
                            Text("إدارة الأصدقاء", fontSize = 12.sp)
                        }
                    },
                    leadingIcon = {
                        Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    modifier = Modifier.testTag("tab_manage_friends")
                )

                FilterChip(
                    selected = currentFeedView == CommunityFeedView.SEARCH_USERS,
                    onClick = { currentFeedView = CommunityFeedView.SEARCH_USERS },
                    label = { Text("البحث عن مستخدمين", fontSize = 12.sp) },
                    leadingIcon = {
                        Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    modifier = Modifier.testTag("tab_search_users")
                )

                FilterChip(
                    selected = currentFeedView == CommunityFeedView.MY_PROFILE,
                    onClick = { currentFeedView = CommunityFeedView.MY_PROFILE },
                    label = { Text("ملفي الشخصي", fontSize = 12.sp) },
                    leadingIcon = {
                        Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    modifier = Modifier.testTag("tab_profile")
                )
            }

            when (currentFeedView) {
                CommunityFeedView.ALL_POSTS -> {
                    // Feed Content with smooth skeleton -> posts transition
                    AnimatedContent(
                        targetState = feedState,
                        contentKey = { state ->
                            when (state) {
                                is FeedUiState.Loading -> "loading"
                                is FeedUiState.Error -> "error"
                                is FeedUiState.Success -> if (state.posts.isEmpty()) "empty" else "list"
                            }
                        },
                        transitionSpec = {
                            (fadeIn(tween(340, easing = FastOutSlowInEasing)) +
                                slideInVertically(tween(360, easing = FastOutSlowInEasing)) { it / 18 })
                                .togetherWith(fadeOut(tween(220)))
                        },
                        label = "feed_state_transition"
                    ) { state ->
                        when (state) {
                            is FeedUiState.Loading -> {
                                PostsSkeletonFeed(modifier = Modifier.fillMaxSize())
                            }

                            is FeedUiState.Error -> {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = state.message,
                                        color = MaterialTheme.colorScheme.error,
                                        style = MaterialTheme.typography.bodyLarge
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Button(onClick = { viewModel.clearHashtagFilter() }) {
                                        Text(stringResource(R.string.retry))
                                    }
                                }
                            }

                            is FeedUiState.Success -> {
                                val posts = state.posts
                                if (posts.isEmpty()) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(32.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = if (selectedHashtag != null) {
                                                stringResource(R.string.empty_tag_feed)
                                            } else {
                                                stringResource(R.string.empty_feed_message)
                                            },
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                } else {
                                    // LazyColumn for Feed Posts with staggered entrance
                                    LazyColumn(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .testTag("posts_lazy_column"),
                                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 88.dp),
                                        verticalArrangement = Arrangement.spacedBy(16.dp)
                                    ) {
                                        itemsIndexed(items = posts, key = { _, post -> post.id }) { index, post ->
                                            // Observe comments for this post
                                            LaunchedEffect(post.id) {
                                                viewModel.observeCommentsForPost(post.id)
                                            }

                                            val commentsForPost = commentsState[post.id] ?: emptyList()

                                            AnimatedPostEntrance(
                                                itemKey = post.id,
                                                index = index,
                                                modifier = Modifier.animateItem()
                                            ) {
                                                PostCard(
                                                    post = post,
                                                    comments = commentsForPost,
                                                    isCommentsLoading = false,
                                                    onLikeToggle = { p ->
                                                        viewModel.toggleLike(p)
                                                    },
                                                    onAddComment = { p, commentText ->
                                                        viewModel.addComment(p, commentText)
                                                    },
                                                    onReplyComment = { p, commentText, replyId, replyAuthor ->
                                                        viewModel.addComment(p, commentText, replyId, replyAuthor)
                                                    },
                                                    onHashtagClick = { tag ->
                                                        viewModel.filterByHashtag(tag)
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                CommunityFeedView.FRIENDS_POSTS -> {
                    val friendsFeedState by viewModel.friendsFeedState.collectAsState()
                    val friendsList by viewModel.friendsList.collectAsState()
                    FriendsFeedContent(
                        friendsFeedState = friendsFeedState,
                        friendsCount = friendsList.size,
                        commentsState = commentsState,
                        viewModel = viewModel,
                        onNavigateToDiscover = { currentFeedView = CommunityFeedView.FRIENDS_MANAGEMENT },
                        onComposePost = { showNewPostDialog = true }
                    )
                }

                CommunityFeedView.FRIENDS_MANAGEMENT -> {
                    FriendsScreen(
                        viewModel = viewModel,
                        showFab = false,
                        onStartChat = onStartChat
                    )
                }

                CommunityFeedView.SEARCH_USERS -> {
                    val communityUsers by viewModel.communityUsers.collectAsState()
                    val searchQuery by viewModel.userSearchQuery.collectAsState()
                    val searchFilter by viewModel.userSearchFilter.collectAsState()
                    val incomingRequests by viewModel.incomingRequests.collectAsState()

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

                CommunityFeedView.MY_PROFILE -> {
                    ProfileScreen(
                        viewModel = viewModel,
                        onNavigateToHome = { currentFeedView = CommunityFeedView.ALL_POSTS },
                        onSignOut = onSignOut,
                        showTopBar = false,
                        isDarkTheme = isDarkTheme,
                        onToggleTheme = onToggleTheme
                    )
                }
            }
            }
        }

        // New Post Input Dialog (satisfies Request: 'New Post' input dialog)
        if (showNewPostDialog) {
            NewPostDialog(
                onDismissRequest = { showNewPostDialog = false },
                onSubmitPost = { content, imageUri, hashtags ->
                    viewModel.createPost(content, imageUri, hashtags) {
                        showNewPostDialog = false
                    }
                },
                isPublishing = isPublishing,
                authorName = userName,
                authorPhotoUrl = userPhotoUrl
            )
        }

        // Create Post Sheet (alternative bottom sheet)
        if (showCreatePostSheet) {
            CreatePostBottomSheet(
                sheetState = sheetState,
                onDismissRequest = { showCreatePostSheet = false },
                onSubmitPost = { content, imageUri, hashtags ->
                    viewModel.createPost(content, imageUri, hashtags) {
                        coroutineScope.launch {
                            sheetState.hide()
                            showCreatePostSheet = false
                        }
                    }
                },
                isPublishing = isPublishing
            )
        }
    }
}
