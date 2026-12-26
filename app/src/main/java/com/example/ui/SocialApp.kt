package com.example.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.HomeRepairService
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.NotificationType
import com.example.data.repository.ChatRepository
import com.example.data.repository.FriendRepository
import com.example.data.repository.NotificationRepository
import com.example.data.repository.PostRepository
import com.example.data.repository.SavedCalculationsRepository
import com.example.notifications.NotificationHelper
import com.example.ui.auth.AuthViewModel
import com.example.ui.auth.SignInScreen
import com.example.ui.components.NotificationsModalSheet
import com.example.ui.electrical.ElectricalCalculatorsScreen
import com.example.ui.electrical.ElectricalSymbolsScreen
import com.example.ui.electrical.ElectricalToolsScreen
import com.example.ui.electrical.MyToolboxScreen
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.ElectricalEnergyAuditScreen
import com.example.ui.screens.ElectricalFaultDoctorScreen
import com.example.ui.screens.FeedScreen
import com.example.ui.screens.FriendsScreen
import com.example.ui.screens.GeminiAssistantScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.theme.ElectricAmber
import com.example.ui.viewmodel.GeminiAiViewModel
import com.example.ui.viewmodel.SavedCalculationsViewModel
import com.example.ui.viewmodel.SocialViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

enum class ElectricalAppTab(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val testTag: String
) {
    TOOLS("المعدات", "دليل ومواصفات أدوات الكهرباء", Icons.Default.Build, "tab_tools"),
    CALCULATORS("الحاسبات", "حاسبات قانون أوم وهبوط الجهد", Icons.Default.Calculate, "tab_calculators"),
    SYMBOLS("الرموز والسلامة", "المخططات وقواعد السلامة الـ 10", Icons.Default.Shield, "tab_symbols"),
    TOOLBOX("حقيبتي", "قائمة فحص معدات الفني", Icons.Default.HomeRepairService, "tab_toolbox"),
    COMMUNITY("المجتمع", "منشورات وتجارب فنيي الكهرباء", Icons.Default.Forum, "tab_community"),
    GEMINI("Gemini AI", "مساعد Gemini للاستفسارات وحسابات الدوائر", Icons.Default.AutoAwesome, "tab_gemini"),
    FAULT_DOCTOR("طبيب الأعطال", "تشخيص فني ذكي بالذكاء الاصطناعي", Icons.Default.MedicalServices, "tab_fault_doctor"),
    ENERGY_AUDIT("تدقيق الطاقة", "حساب المكثفات وكفاءة الطاقة", Icons.Default.ElectricBolt, "tab_energy_audit"),
    FRIENDS("الأصدقاء", "منشورات الأصدقاء ونظام الصداقة", Icons.Default.People, "tab_friends"),
    PROFILE("ملفي", "الملف الشخصي ومنشوراتي المشتركة", Icons.Default.Person, "tab_profile"),
    CHAT("المحادثات", "المراسلة الفورية وسجل الدردشة", Icons.AutoMirrored.Filled.Chat, "tab_chat")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SocialApp(
    modifier: Modifier = Modifier,
    authViewModel: AuthViewModel = viewModel(),
    pendingNotificationType: String? = null,
    pendingNotificationTargetId: String? = null,
    onNotificationIntentConsumed: () -> Unit = {},
    isDarkTheme: Boolean = isSystemInDarkTheme(),
    onToggleTheme: (Boolean) -> Unit = {}
) {
    val auth = Firebase.auth
    val context = LocalContext.current
    val currentUser by authViewModel.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    var currentTab by remember { mutableStateOf(ElectricalAppTab.TOOLS) }
    var showNotificationsSheet by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val geminiViewModel: GeminiAiViewModel = viewModel()

    // Attempt silent Credential Manager auto sign-in when returning
    LaunchedEffect(Unit) {
        authViewModel.attemptAutoSignIn(context)
    }

    var hasNotificationPermission by remember {
        mutableStateOf(NotificationHelper.hasNotificationPermission(context))
    }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasNotificationPermission = isGranted
    }

    val user = currentUser

    // Shared authenticated ViewModel managing Posts, Friends, Profile, Notifications, and Chat
    val socialViewModel: SocialViewModel? = if (user != null) {
        viewModel(
            key = user.uid,
            factory = viewModelFactory {
                initializer {
                    val app = checkNotNull(this[APPLICATION_KEY])
                    val databaseId = app.getString(R.string.firestore_database_id)
                    val db = FirebaseFirestore.getInstance(databaseId)
                    val notificationRepository = NotificationRepository(db, auth)
                    val repository = PostRepository(db, auth, notificationRepository)
                    val friendRepository = FriendRepository(db, auth, notificationRepository)
                    val chatRepository = ChatRepository(db, auth, notificationRepository)
                    val vm = SocialViewModel(repository, friendRepository, notificationRepository, chatRepository)
                    vm.syncUserProfile(user)
                    vm
                }
            }
        )
    } else {
        null
    }

    // Dedicated private favorites ViewModel scoped per authenticated user UID
    val savedCalcViewModel: SavedCalculationsViewModel? = if (user != null) {
        viewModel(
            key = "saved_calcs_${user.uid}",
            factory = viewModelFactory {
                initializer {
                    val app = checkNotNull(this[APPLICATION_KEY])
                    val databaseId = app.getString(R.string.firestore_database_id)
                    val db = FirebaseFirestore.getInstance(databaseId)
                    SavedCalculationsViewModel(
                        userId = user.uid,
                        repository = SavedCalculationsRepository(db, auth)
                    )
                }
            }
        )
    } else {
        null
    }

    val notifications = socialViewModel?.notifications?.collectAsState()?.value ?: emptyList()
    val unreadNotificationsCount = socialViewModel?.unreadNotificationsCount?.collectAsState()?.value ?: 0
    val unreadMessagesCount = socialViewModel?.unreadMessagesCount?.collectAsState()?.value ?: 0
    val uiErrorMessage = socialViewModel?.uiErrorMessage?.collectAsState()?.value

    // Show user-friendly Arabic error feedback via Snackbar
    LaunchedEffect(uiErrorMessage) {
        if (!uiErrorMessage.isNullOrBlank() && socialViewModel != null) {
            snackbarHostState.showSnackbar(uiErrorMessage)
            socialViewModel.clearUiError()
        }
    }

    // Prompt notification permission once on Android 13+ when signed in
    LaunchedEffect(user?.uid) {
        if (user != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPermission) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    // Navigate directly when user taps a push notification from the system tray
    LaunchedEffect(pendingNotificationType, pendingNotificationTargetId, user?.uid) {
        if (!pendingNotificationType.isNullOrBlank() && user != null) {
            when (NotificationType.fromString(pendingNotificationType)) {
                NotificationType.FRIEND_REQUEST -> currentTab = ElectricalAppTab.FRIENDS
                NotificationType.NEW_COMMENT -> currentTab = ElectricalAppTab.COMMUNITY
                NotificationType.NEW_MESSAGE -> {
                    currentTab = ElectricalAppTab.CHAT
                    if (!pendingNotificationTargetId.isNullOrBlank()) {
                        socialViewModel?.selectConversation(pendingNotificationTargetId)
                    }
                }
            }
            onNotificationIntentConsumed()
        }
    }

    // Dispatch local system notification banner for newly arriving unread Firestore notifications
    var seenNotificationIds by remember(user?.uid) { mutableStateOf<Set<String>?>(null) }
    LaunchedEffect(notifications, user?.uid) {
        if (user == null) {
            seenNotificationIds = null
            return@LaunchedEffect
        }
        val currentIds = notifications.map { it.id }.toSet()
        val previouslySeen = seenNotificationIds
        if (previouslySeen == null) {
            seenNotificationIds = currentIds
        } else {
            val newlyArrivedUnread = notifications.filter { !it.isRead && !previouslySeen.contains(it.id) }
            newlyArrivedUnread.forEach { notif ->
                NotificationHelper.showNotification(
                    context = context,
                    notificationId = notif.id,
                    type = notif.type,
                    title = notif.title,
                    body = notif.body,
                    targetId = notif.targetId
                )
            }
            seenNotificationIds = previouslySeen + currentIds
        }
    }

    val startChatWith: (String, String, String) -> Unit = { uid, name, avatar ->
        socialViewModel?.openConversationWith(uid, name, avatar)
        currentTab = ElectricalAppTab.CHAT
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        BoxWithConstraints(modifier = modifier.fillMaxSize()) {
            val useNavigationRail = maxWidth >= 600.dp

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                topBar = {
                    TopAppBar(
                        title = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    shape = CircleShape,
                                    color = ElectricAmber,
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.ElectricBolt,
                                            contentDescription = null,
                                            tint = Color.Black,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = stringResource(R.string.app_name),
                                        fontWeight = FontWeight.ExtraBold,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = currentTab.subtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        },
                        actions = {
                            // Gemini AI Quick Access Button
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (currentTab == ElectricalAppTab.GEMINI)
                                    MaterialTheme.colorScheme.primary
                                else
                                    MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier
                                    .padding(end = 4.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { currentTab = ElectricalAppTab.GEMINI }
                                    .minimumInteractiveComponentSize()
                                    .testTag("top_bar_gemini_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AutoAwesome,
                                        contentDescription = "Gemini AI",
                                        tint = if (currentTab == ElectricalAppTab.GEMINI)
                                            MaterialTheme.colorScheme.onPrimary
                                        else
                                            MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Gemini",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (currentTab == ElectricalAppTab.GEMINI)
                                            MaterialTheme.colorScheme.onPrimary
                                        else
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }

                            if (user != null) {
                                // Direct Chat Shortcut with Live Unread Messages Badge
                                IconButton(
                                    onClick = { currentTab = ElectricalAppTab.CHAT },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("top_bar_chat_button")
                                ) {
                                    BadgedBox(
                                        badge = {
                                            if (unreadMessagesCount > 0) {
                                                Badge(
                                                    containerColor = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.testTag("unread_messages_badge")
                                                ) {
                                                    Text(
                                                        text = if (unreadMessagesCount > 99) "99+" else "$unreadMessagesCount",
                                                        fontSize = 10.sp
                                                    )
                                                }
                                            }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.Chat,
                                            contentDescription = stringResource(R.string.chat_title),
                                            tint = if (currentTab == ElectricalAppTab.CHAT) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            }
                                        )
                                    }
                                }

                                // Notifications Bell with Live Unread Badge
                                IconButton(
                                    onClick = { showNotificationsSheet = true },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("notifications_bell_button")
                                ) {
                                    BadgedBox(
                                        badge = {
                                            if (unreadNotificationsCount > 0) {
                                                Badge(
                                                    containerColor = MaterialTheme.colorScheme.error,
                                                    modifier = Modifier.testTag("unread_notifications_badge")
                                                ) {
                                                    Text(
                                                        text = if (unreadNotificationsCount > 99) "99+" else "$unreadNotificationsCount",
                                                        fontSize = 10.sp
                                                    )
                                                }
                                            }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Notifications,
                                            contentDescription = stringResource(R.string.notifications_title),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                if (!user.photoUrl?.toString().isNullOrBlank()) {
                                    IconButton(
                                        onClick = { currentTab = ElectricalAppTab.PROFILE },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("nav_to_profile_avatar")
                                    ) {
                                        AsyncImage(
                                            model = user.photoUrl.toString(),
                                            contentDescription = "الملف الشخصي",
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .testTag("top_bar_profile_avatar")
                                        )
                                    }
                                } else {
                                    IconButton(
                                        onClick = { currentTab = ElectricalAppTab.PROFILE },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("nav_to_profile_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Person,
                                            contentDescription = "الملف الشخصي",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.testTag("top_bar_profile_button")
                                        )
                                    }
                                }

                                IconButton(
                                    onClick = { authViewModel.signOut(context) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("sign_out_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                                        contentDescription = stringResource(R.string.sign_out),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier
                                        .padding(end = 8.dp)
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { currentTab = ElectricalAppTab.COMMUNITY }
                                        .testTag("go_to_signin_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Login,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "تسجيل",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                }
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    )
                },
                bottomBar = {
                    if (!useNavigationRail) {
                        val compactTabs = remember {
                            listOf(
                                ElectricalAppTab.TOOLS,
                                ElectricalAppTab.CALCULATORS,
                                ElectricalAppTab.COMMUNITY,
                                ElectricalAppTab.GEMINI,
                                ElectricalAppTab.FAULT_DOCTOR,
                                ElectricalAppTab.ENERGY_AUDIT,
                                ElectricalAppTab.FRIENDS,
                                ElectricalAppTab.CHAT,
                                ElectricalAppTab.PROFILE
                            )
                        }
                        NavigationBar(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("main_bottom_nav"),
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 6.dp
                        ) {
                            compactTabs.forEach { tab ->
                                val isSelected = currentTab == tab
                                NavigationBarItem(
                                    selected = isSelected,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = tab.icon,
                                            contentDescription = tab.title,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = tab.title,
                                            fontSize = 10.sp,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                                        indicatorColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useNavigationRail) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState())
                                .testTag("main_navigation_rail")
                        ) {
                            ElectricalAppTab.entries.forEach { tab ->
                                val isSelected = currentTab == tab
                                NavigationRailItem(
                                    selected = isSelected,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        if (tab == ElectricalAppTab.CHAT && unreadMessagesCount > 0) {
                                            BadgedBox(badge = {
                                                Badge(containerColor = MaterialTheme.colorScheme.primary) {
                                                    Text(if (unreadMessagesCount > 99) "99+" else "$unreadMessagesCount")
                                                }
                                            }) {
                                                Icon(tab.icon, contentDescription = tab.title)
                                            }
                                        } else {
                                            Icon(tab.icon, contentDescription = tab.title)
                                        }
                                    },
                                    label = {
                                        Text(
                                            text = tab.title,
                                            fontSize = 11.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                                        indicatorColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary
                                    ),
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                        VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 1040.dp)
                        ) {
                            AnimatedContent(
                                targetState = currentTab,
                                transitionSpec = { fadeIn() togetherWith fadeOut() },
                                label = "tab_transition"
                            ) { targetTab ->
                                when (targetTab) {
                                    ElectricalAppTab.TOOLS -> ElectricalToolsScreen()
                                    ElectricalAppTab.CALCULATORS -> ElectricalCalculatorsScreen(
                                        savedCalcViewModel = savedCalcViewModel,
                                        isSignedIn = user != null,
                                        onRequestSignIn = { currentTab = ElectricalAppTab.PROFILE }
                                    )
                                    ElectricalAppTab.SYMBOLS -> ElectricalSymbolsScreen()
                                    ElectricalAppTab.TOOLBOX -> MyToolboxScreen()
                                    ElectricalAppTab.COMMUNITY -> {
                                        if (user != null && socialViewModel != null) {
                                            FeedScreen(
                                                viewModel = socialViewModel,
                                                userPhotoUrl = user.photoUrl?.toString(),
                                                userName = user.displayName,
                                                onSignOut = { authViewModel.signOut(context) },
                                                showTopBar = false,
                                                onStartChat = startChatWith,
                                                isDarkTheme = isDarkTheme,
                                                onToggleTheme = onToggleTheme
                                            )
                                        } else {
                                            SignInScreen(authViewModel = authViewModel)
                                        }
                                    }
                                    ElectricalAppTab.GEMINI -> {
                                        GeminiAssistantScreen(viewModel = geminiViewModel)
                                    }
                                    ElectricalAppTab.FAULT_DOCTOR -> {
                                        ElectricalFaultDoctorScreen(socialViewModel = socialViewModel)
                                    }
                                    ElectricalAppTab.ENERGY_AUDIT -> {
                                        ElectricalEnergyAuditScreen(socialViewModel = socialViewModel)
                                    }
                                    ElectricalAppTab.FRIENDS -> {
                                        if (user != null && socialViewModel != null) {
                                            FriendsScreen(
                                                viewModel = socialViewModel,
                                                onStartChat = startChatWith
                                            )
                                        } else {
                                            SignInScreen(authViewModel = authViewModel)
                                        }
                                    }
                                    ElectricalAppTab.PROFILE -> {
                                        if (user != null && socialViewModel != null) {
                                            ProfileScreen(
                                                viewModel = socialViewModel,
                                                onNavigateToHome = { currentTab = ElectricalAppTab.COMMUNITY },
                                                onSignOut = { authViewModel.signOut(context) },
                                                showTopBar = false,
                                                isDarkTheme = isDarkTheme,
                                                onToggleTheme = onToggleTheme
                                            )
                                        } else {
                                            SignInScreen(authViewModel = authViewModel)
                                        }
                                    }
                                    ElectricalAppTab.CHAT -> {
                                        if (user != null && socialViewModel != null) {
                                            ChatScreen(viewModel = socialViewModel)
                                        } else {
                                            SignInScreen(authViewModel = authViewModel)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Notifications Modal Bottom Sheet
            if (showNotificationsSheet && user != null && socialViewModel != null) {
                NotificationsModalSheet(
                    notifications = notifications,
                    hasNotificationPermission = hasNotificationPermission,
                    onRequestPermission = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    },
                    onNotificationClick = { notification ->
                        if (!notification.isRead) {
                            socialViewModel.markNotificationAsRead(notification.id)
                        }
                        showNotificationsSheet = false
                        when (notification.type) {
                            NotificationType.FRIEND_REQUEST -> currentTab = ElectricalAppTab.FRIENDS
                            NotificationType.NEW_COMMENT -> currentTab = ElectricalAppTab.COMMUNITY
                            NotificationType.NEW_MESSAGE -> {
                                currentTab = ElectricalAppTab.CHAT
                                if (notification.targetId.isNotBlank()) {
                                    socialViewModel.selectConversation(notification.targetId)
                                }
                            }
                        }
                    },
                    onMarkAllRead = { socialViewModel.markAllNotificationsAsRead() },
                    onDeleteNotification = { socialViewModel.deleteNotification(it) },
                    onDismissRequest = { showNotificationsSheet = false }
                )
            }
        }
    }
}
