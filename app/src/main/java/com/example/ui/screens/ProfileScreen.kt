package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.Post
import com.example.data.model.UserProfile
import com.example.ui.components.AnimatedPostEntrance
import com.example.ui.components.EditProfileDialog
import com.example.ui.components.NewPostDialog
import com.example.ui.components.PostCard
import com.example.ui.components.PostSkeletonCard
import com.example.ui.components.rememberShimmerBrush
import com.example.ui.viewmodel.FeedUiState
import com.example.ui.viewmodel.SocialViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Full Profile Screen for a global social experience displaying an atmospheric hero cover,
 * overlapping profile avatar, editorial bio card, animated activity statistics,
 * filterable posts list (All / Photos gallery / Most Popular), and Firebase profile editing.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    viewModel: SocialViewModel,
    modifier: Modifier = Modifier,
    onNavigateToHome: () -> Unit = {},
    onSignOut: () -> Unit = {},
    showTopBar: Boolean = true,
    isDarkTheme: Boolean = isSystemInDarkTheme(),
    onToggleTheme: (Boolean) -> Unit = {}
) {
    BackHandler {
        onNavigateToHome()
    }

    val currentUserProfile by viewModel.currentUserProfile.collectAsState()
    val userSharedPostsState by viewModel.userSharedPostsState.collectAsState()
    val selectedHashtag by viewModel.selectedHashtag.collectAsState()
    val stats by viewModel.profileStats.collectAsState()
    val commentsState by viewModel.commentsState.collectAsState()
    val isUpdatingProfile by viewModel.isUpdatingProfile.collectAsState()
    val isPublishing by viewModel.isPublishing.collectAsState()

    var showEditProfileDialog by remember { mutableStateOf(false) }
    var editProfileError by remember { mutableStateOf<String?>(null) }
    var showNewPostDialog by remember { mutableStateOf(false) }
    var postToDelete by remember { mutableStateOf<Post?>(null) }
    var previewMediaPost by remember { mutableStateOf<Post?>(null) }
    var selectedPostFilter by remember { mutableStateOf(ProfilePostFilter.ALL) }

    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current

    val auth = Firebase.auth
    var currentUser by remember { mutableStateOf(auth.currentUser) }

    DisposableEffect(auth) {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUser = firebaseAuth.currentUser
        }
        auth.addAuthStateListener(listener)
        onDispose {
            auth.removeAuthStateListener(listener)
        }
    }

    // Fallback to Firebase Auth metadata until Firestore profile document arrives
    val displayName = currentUserProfile?.displayName?.ifBlank { currentUser?.displayName }
        ?: currentUser?.displayName ?: "فني كهرباء"
    val avatarUrl = currentUserProfile?.avatarUrl?.ifBlank { currentUser?.photoUrl?.toString() }
        ?: currentUser?.photoUrl?.toString() ?: ""
    val coverUrl = currentUserProfile?.coverUrl ?: ""
    val bio = currentUserProfile?.bio ?: ""
    val email = currentUserProfile?.email?.ifBlank { currentUser?.email }
        ?: currentUser?.email ?: ""
    val joinedDateText = remember(currentUserProfile?.createdAt, currentUser?.metadata?.creationTimestamp) {
        val date = currentUserProfile?.createdAt
            ?: currentUser?.metadata?.creationTimestamp?.takeIf { it > 0L }?.let { Date(it) }
        date?.let { SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(it) }
    }

    val shareProfileAction: () -> Unit = {
        val shareBody = context.getString(
            R.string.profile_share_template,
            displayName,
            bio.ifBlank { context.getString(R.string.technician_badge) },
            stats.postsCount
        )
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, displayName)
            putExtra(Intent.EXTRA_TEXT, shareBody)
        }
        context.startActivity(
            Intent.createChooser(sendIntent, context.getString(R.string.share_profile_chooser))
        )
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("profile_screen"),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            if (showTopBar) {
                TopAppBar(
                    title = {
                        Text(
                            text = stringResource(R.string.profile_title),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = onNavigateToHome,
                            modifier = Modifier.testTag("profile_back_to_feed_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.back_to_feed),
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = {
                                editProfileError = null
                                showEditProfileDialog = true
                            },
                            modifier = Modifier.testTag("top_bar_edit_profile_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = stringResource(R.string.edit_profile_title),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(
                            onClick = onSignOut,
                            modifier = Modifier.testTag("profile_sign_out_button")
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
                modifier = Modifier.testTag("profile_compose_fab")
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = stringResource(R.string.new_post),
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
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .testTag("user_profile_content_list"),
                contentPadding = PaddingValues(bottom = 96.dp)
            ) {
                // 1. Full-bleed Atmospheric Profile Hero
                item(key = "profile_header_card") {
                    UserProfileComponent(
                        displayName = displayName,
                        avatarUrl = avatarUrl,
                        coverUrl = coverUrl,
                        bio = bio,
                        email = email,
                        joinedDateText = joinedDateText,
                        stats = stats,
                        onEditProfileClick = {
                            editProfileError = null
                            showEditProfileDialog = true
                        },
                        onNavigateToHome = onNavigateToHome,
                        onShareProfileClick = shareProfileAction
                    )
                }

                // 1.5. Dark / Light Appearance Toggle Card
                item(key = "profile_theme_card") {
                    ThemePreferenceCard(
                        isDarkTheme = isDarkTheme,
                        onToggleTheme = onToggleTheme,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                    )
                }

                // 2. Section Header
                item(key = "shared_posts_section_header") {
                    SharedPostsHeader(
                        postsCount = stats.postsCount,
                        onNewPostClick = { showNewPostDialog = true }
                    )
                }

                // 3. Active Hashtag Filter Banner (when filtering by a hashtag)
                if (!selectedHashtag.isNullOrBlank()) {
                    item(key = "active_hashtag_banner") {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 12.dp, end = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Tag,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "${stringResource(R.string.filter_active_tag)} #$selectedHashtag",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                                IconButton(
                                    onClick = { viewModel.clearHashtagFilter() },
                                    modifier = Modifier.testTag("profile_clear_hashtag_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = stringResource(R.string.clear_filter),
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // 4. Filter Tabs & Posts Content
                when (val state = userSharedPostsState) {
                    is FeedUiState.Loading -> {
                        item(key = "posts_loading") {
                            val shimmerBrush = rememberShimmerBrush()
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 8.dp)
                                    .testTag("posts_loading_indicator"),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                PostSkeletonCard(
                                    showImagePlaceholder = true,
                                    shimmerBrush = shimmerBrush
                                )
                                PostSkeletonCard(
                                    showImagePlaceholder = false,
                                    shimmerBrush = shimmerBrush
                                )
                            }
                        }
                    }

                    is FeedUiState.Error -> {
                        item(key = "posts_error") {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.errorContainer
                                )
                            ) {
                                Text(
                                    text = state.message,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(16.dp),
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }

                    is FeedUiState.Success -> {
                        val allUserPosts = state.posts
                        val mediaPosts = allUserPosts.filter { it.imageUri.isNotBlank() }

                        item(key = "profile_posts_tabs") {
                            ProfilePostsTabs(
                                selectedFilter = selectedPostFilter,
                                onFilterSelected = { selectedPostFilter = it },
                                mediaCount = mediaPosts.size
                            )
                        }

                        when (selectedPostFilter) {
                            ProfilePostFilter.MEDIA -> {
                                if (mediaPosts.isEmpty()) {
                                    item(key = "media_empty") {
                                        EmptySharedPostsCard(
                                            onComposePost = { showNewPostDialog = true },
                                            isMediaFilter = true,
                                            modifier = Modifier.padding(
                                                horizontal = 16.dp,
                                                vertical = 8.dp
                                            )
                                        )
                                    }
                                } else {
                                    val chunkedRows = mediaPosts.chunked(2)
                                    itemsIndexed(
                                        items = chunkedRows,
                                        key = { idx, row -> "media_row_${idx}_${row.first().id}" }
                                    ) { rowIdx, rowPosts ->
                                        AnimatedPostEntrance(
                                            itemKey = "media_row_${rowPosts.first().id}",
                                            index = rowIdx,
                                            modifier = Modifier.animateItem()
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 16.dp, vertical = 5.dp),
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                rowPosts.forEach { post ->
                                                    ProfileMediaTile(
                                                        post = post,
                                                        onClick = { previewMediaPost = post },
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                }
                                                if (rowPosts.size == 1) {
                                                    Spacer(modifier = Modifier.weight(1f))
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            ProfilePostFilter.ALL,
                            ProfilePostFilter.POPULAR -> {
                                val displayedPosts = if (selectedPostFilter == ProfilePostFilter.POPULAR) {
                                    allUserPosts.sortedByDescending { it.likesCount + it.commentsCount }
                                } else {
                                    allUserPosts
                                }

                                if (displayedPosts.isEmpty()) {
                                    item(key = "posts_empty") {
                                        EmptySharedPostsCard(
                                            onComposePost = { showNewPostDialog = true },
                                            modifier = Modifier.padding(
                                                horizontal = 16.dp,
                                                vertical = 8.dp
                                            )
                                        )
                                    }
                                } else {
                                    itemsIndexed(
                                        items = displayedPosts,
                                        key = { _, post -> "${selectedPostFilter.name}_${post.id}" }
                                    ) { index, post ->
                                        val isTopPost = selectedPostFilter == ProfilePostFilter.POPULAR &&
                                            index == 0 &&
                                            (post.likesCount + post.commentsCount) > 0

                                        AnimatedPostEntrance(
                                            itemKey = "${selectedPostFilter.name}_${post.id}",
                                            index = index,
                                            modifier = Modifier.animateItem()
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 16.dp, vertical = 4.dp)
                                            ) {
                                                LaunchedEffect(post.id) {
                                                    viewModel.observeCommentsForPost(post.id)
                                                }

                                                ProfilePostActionStrip(
                                                    postId = post.id,
                                                    isTopPost = isTopPost,
                                                    onDeleteClick = { postToDelete = post }
                                                )

                                                PostCard(
                                                    post = post,
                                                    comments = commentsState[post.id] ?: emptyList(),
                                                    isCommentsLoading = false,
                                                    onLikeToggle = { p -> viewModel.toggleLike(p) },
                                                    onAddComment = { p, content ->
                                                        viewModel.addComment(p, content)
                                                    },
                                                    onReplyComment = { p, content, replyId, replyAuthor ->
                                                        viewModel.addComment(p, content, replyId, replyAuthor)
                                                    },
                                                    onHashtagClick = { tag -> viewModel.filterByHashtag(tag) },
                                                    modifier = Modifier.fillMaxWidth()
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

    // Dialog for Editing Profile (Avatar, Cover, Name, Bio) backed by Firebase
    if (showEditProfileDialog) {
        val currentProfileObj = currentUserProfile ?: UserProfile(
            userId = currentUser?.uid ?: "",
            displayName = displayName,
            email = email,
            avatarUrl = avatarUrl,
            coverUrl = coverUrl,
            bio = bio
        )
        EditProfileDialog(
            currentProfile = currentProfileObj,
            onDismissRequest = {
                editProfileError = null
                showEditProfileDialog = false
            },
            onSaveProfile = { newName, newAvatar, newBio, newCover ->
                editProfileError = null
                viewModel.updateUserProfile(
                    displayName = newName,
                    avatarUrl = newAvatar,
                    bio = newBio,
                    coverUrl = newCover,
                    onSuccess = {
                        showEditProfileDialog = false
                        coroutineScope.launch {
                            snackbarHostState.showSnackbar(
                                context.getString(R.string.profile_updated_success)
                            )
                        }
                    },
                    onError = { err ->
                        editProfileError = err.ifBlank {
                            context.getString(R.string.profile_update_error)
                        }
                    }
                )
            },
            isSaving = isUpdatingProfile,
            saveError = editProfileError
        )
    }

    // Dialog for Composing New Shared Post
    if (showNewPostDialog) {
        NewPostDialog(
            onDismissRequest = { showNewPostDialog = false },
            onSubmitPost = { content, imageUri, hashtags ->
                viewModel.createPost(content, imageUri, hashtags) {
                    showNewPostDialog = false
                }
            },
            isPublishing = isPublishing,
            authorName = displayName,
            authorPhotoUrl = avatarUrl
        )
    }

    // Full-view preview when tapping a photo tile in Media tab
    previewMediaPost?.let { mediaPost ->
        ProfileMediaPreviewDialog(
            post = mediaPost,
            onDismiss = { previewMediaPost = null },
            onDelete = { postToDelete = mediaPost }
        )
    }

    // Confirmation Dialog for Deleting Post
    postToDelete?.let { post ->
        AlertDialog(
            onDismissRequest = { postToDelete = null },
            icon = {
                Icon(
                    imageVector = Icons.Default.DeleteOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = { Text(text = stringResource(R.string.delete_post_title)) },
            text = { Text(text = stringResource(R.string.delete_post_confirmation)) },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deletePost(post.id) {
                            postToDelete = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("confirm_delete_post_button")
                ) {
                    Text(stringResource(R.string.delete))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { postToDelete = null },
                    modifier = Modifier.testTag("cancel_delete_post_button")
                ) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}
