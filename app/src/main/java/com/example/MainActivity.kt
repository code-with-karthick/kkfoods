package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.DeliveryDining
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.KkFoodsRepository
import com.example.ui.KkFoodsViewModel
import com.example.ui.components.AiOrderChatbotSheet
import com.example.ui.components.PulsingAiChatFab
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CustomerPortalScreen
import com.example.ui.screens.CustomerProfileScreen
import com.example.ui.screens.MaduraiSplashScreen
import com.example.ui.screens.signOutUser
import com.example.ui.theme.KkFoodsTheme
import com.example.ui.theme.KkOrangePrimary
import com.example.ui.theme.KkOrangeSoftContainer
import com.example.ui.theme.KkPureWhite
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent BEFORE UI or ViewModels.
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            KkFoodsTheme {
                KkFoodsRootApp()
            }
        }
    }
}

@Composable
private fun KkFoodsRootApp() {
    var showSplash by remember { mutableStateOf(true) }
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    AnimatedContent(
        targetState = when {
            showSplash -> "splash"
            currentUser == null -> "auth"
            else -> "app_${currentUser!!.uid}"
        },
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "root_screen_transition",
    ) { screen ->
        when {
            screen == "splash" -> MaduraiSplashScreen(onFinished = { showSplash = false })
            screen == "auth" || currentUser == null -> AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
            else -> {
                val uid = currentUser!!.uid
                key(uid) {
                    CustomerKkFoodsShell(currentUserId = uid)
                }
            }
        }
    }
}

private enum class CustomerTab(val label: String) {
    MENU("Menu"),
    ORDERS("Orders"),
    PROFILE("Profile"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CustomerKkFoodsShell(currentUserId: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: KkFoodsViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                KkFoodsViewModel(KkFoodsRepository(context.applicationContext))
            }
        },
    )

    val bannerMessage by viewModel.bannerMessage.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var activeTab by remember { mutableStateOf(CustomerTab.MENU) }
    var showAiChat by remember { mutableStateOf(false) }

    LaunchedEffect(bannerMessage) {
        val msg = bannerMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearBanner()
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = KkPureWhite,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                ),
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = CircleShape,
                            color = KkOrangePrimary,
                            modifier = Modifier.size(34.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.DeliveryDining,
                                    contentDescription = "KK Foods",
                                    tint = KkPureWhite,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "KK Foods",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = KkOrangePrimary,
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { signOutUser(credentialManager, scope) },
                        modifier = Modifier.testTag("sign_out_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = "Sign out",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = KkPureWhite,
                tonalElevation = 6.dp,
            ) {
                CustomerTab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = activeTab == tab,
                        onClick = { activeTab = tab },
                        icon = {
                            val icon = when (tab) {
                                CustomerTab.MENU -> Icons.Rounded.Restaurant
                                CustomerTab.ORDERS -> Icons.Rounded.ReceiptLong
                                CustomerTab.PROFILE -> Icons.Rounded.Person
                            }
                            Icon(icon, contentDescription = tab.label)
                        },
                        label = { Text(tab.label) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = KkOrangePrimary,
                            selectedTextColor = KkOrangePrimary,
                            indicatorColor = KkOrangeSoftContainer,
                        ),
                        modifier = Modifier.testTag("nav_${tab.name.lowercase()}"),
                    )
                }
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            when (activeTab) {
                CustomerTab.MENU, CustomerTab.ORDERS -> CustomerPortalScreen(
                    viewModel = viewModel,
                    showOrdersTab = activeTab == CustomerTab.ORDERS,
                    onToggleOrdersTab = { orders ->
                        activeTab = if (orders) CustomerTab.ORDERS else CustomerTab.MENU
                    },
                )
                CustomerTab.PROFILE -> CustomerProfileScreen(
                    viewModel = viewModel,
                    onSignOut = { signOutUser(credentialManager, scope) },
                )
            }

            // Pulsing Floating AI Chatbot button (bottom-right after login)
            PulsingAiChatFab(
                onClick = { showAiChat = true },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = 14.dp),
            )
        }
    }

    if (showAiChat) {
        AiOrderChatbotSheet(
            viewModel = viewModel,
            onDismiss = { showAiChat = false },
        )
    }
}
