package com.novachat.ui.navigation

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.novachat.state.NovaChatViewModel
import com.novachat.ui.components.CallOverlayView
import com.novachat.ui.components.CreateGroupDialog
import com.novachat.ui.components.FindByHandleDialog
import com.novachat.ui.components.FloatingPillBottomBar
import com.novachat.ui.components.FloatingToastBanner
import com.novachat.ui.components.LightboxOverlayView
import com.novachat.ui.components.MainNavTab
import com.novachat.ui.components.PublishStatusDialog
import com.novachat.ui.components.QrCodeOverlay
import com.novachat.ui.components.StoryViewerOverlay
import com.novachat.ui.screens.CallsScreen
import com.novachat.ui.screens.ChatDetailScreen
import com.novachat.ui.screens.ChatsScreen
import com.novachat.ui.screens.ContactsScreen
import com.novachat.ui.screens.GlobalSearchScreen
import com.novachat.ui.screens.GroupDetailScreen
import com.novachat.ui.screens.MediaScreen
import com.novachat.ui.screens.ProfileHubScreen
import com.novachat.ui.screens.SignupOtpScreen
import com.novachat.ui.screens.StatusScreen
import com.novachat.ui.screens.WelcomeScreen
import com.novachat.ui.theme.NovaMotion
import com.novachat.ui.theme.NovaTheme

object NovaRoutes {
    const val WELCOME = "welcome"
    const val SIGNUP = "signup"
    const val CHATS = "chats"
    const val STATUS = "status"
    const val CHAT_DETAIL = "chat_detail"
    const val GROUP_DETAIL = "group_detail"
    const val GLOBAL_SEARCH = "global_search"
    const val CALLS = "calls"
    const val CONTACTS = "contacts"
    const val MEDIA = "media"
    const val PROFILE = "profile"
}

@Composable
fun NovaChatApp(viewModel: NovaChatViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val startDestination = if (uiState.isAuthenticated) NovaRoutes.CHATS else NovaRoutes.WELCOME
    val currentRoute = navBackStackEntry?.destination?.route ?: startDestination
    val clipboard = LocalClipboardManager.current
    val reduced = NovaTheme.reducedMotion

    val topLevelRoutes = setOf(NovaRoutes.CHATS, NovaRoutes.CALLS, NovaRoutes.CONTACTS, NovaRoutes.PROFILE)

    Box(modifier = Modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = startDestination,
            enterTransition = { fadeIn(NovaMotion.standardTween(reduced)) },
            exitTransition = { fadeOut(NovaMotion.fastTween(reduced)) },
            popEnterTransition = { fadeIn(NovaMotion.standardTween(reduced)) },
            popExitTransition = { fadeOut(NovaMotion.fastTween(reduced)) }
        ) {
            composable(NovaRoutes.WELCOME) {
                WelcomeScreen(
                    uiState = uiState,
                    onEmailChange = viewModel::updateLoginEmail,
                    onPasswordChange = viewModel::updateLoginPassword,
                    onLoginClick = {
                        viewModel.signIn {
                            navController.navigate(NovaRoutes.CHATS) {
                                popUpTo(NovaRoutes.WELCOME) { inclusive = true }
                            }
                        }
                    },
                    onForgotPasswordClick = viewModel::sendPasswordReset,
                    onCreateAccountClick = {
                        viewModel.resetSignupForm()
                        navController.navigate(NovaRoutes.SIGNUP)
                    },
                    onCycleTheme = viewModel::cycleThemeMode
                )
            }

            composable(
                route = NovaRoutes.SIGNUP,
                enterTransition = { slideInHorizontally(NovaMotion.emphasizedTween(reduced)) { it / 4 } + fadeIn(NovaMotion.standardTween(reduced)) },
                popExitTransition = { slideOutHorizontally(NovaMotion.standardTween(reduced)) { it / 4 } + fadeOut(NovaMotion.fastTween(reduced)) }
            ) {
                SignupOtpScreen(
                    uiState = uiState,
                    onBack = { navController.popBackStack() },
                    onNameChange = viewModel::updateSignupName,
                    onHandleChange = viewModel::updateSignupHandle,
                    onEmailChange = viewModel::updateSignupEmail,
                    onPasswordChange = viewModel::updateSignupPassword,
                    onConfirmPasswordChange = viewModel::updateSignupConfirmPassword,
                    onSubmitSignup = {
                        viewModel.submitSignup {
                            navController.navigate(NovaRoutes.CHATS) {
                                popUpTo(NovaRoutes.WELCOME) { inclusive = true }
                            }
                        }
                    }
                )
            }

            composable(NovaRoutes.CHATS) {
                ChatsScreen(
                    uiState = uiState,
                    onOpenChat = { id ->
                        viewModel.openConversation(id)
                        navController.navigate(NovaRoutes.CHAT_DETAIL)
                    },
                    onOpenStatus = { navController.navigate(NovaRoutes.STATUS) },
                    onOpenSearch = { navController.navigate(NovaRoutes.GLOBAL_SEARCH) },
                    onOpenAddByHandle = { viewModel.setAddByHandleDialogOpen(true) },
                    onOpenCreateGroup = { viewModel.setCreateGroupDialogOpen(true) },
                    onCycleTheme = viewModel::cycleThemeMode,
                    onSelectFilter = viewModel::setChatFilter
                )
            }

            composable(NovaRoutes.STATUS) {
                StatusScreen(
                    uiState = uiState,
                    onBack = { navController.popBackStack() },
                    onOpenPublishDialog = { viewModel.setPublishStatusDialogOpen(true) },
                    onOpenStory = viewModel::openStory
                )
            }

            composable(
                route = NovaRoutes.CHAT_DETAIL,
                enterTransition = { slideInHorizontally(NovaMotion.emphasizedTween(reduced)) { it / 4 } + fadeIn(NovaMotion.standardTween(reduced)) },
                popExitTransition = { slideOutHorizontally(NovaMotion.standardTween(reduced)) { it / 4 } + fadeOut(NovaMotion.fastTween(reduced)) }
            ) {
                ChatDetailScreen(
                    uiState = uiState,
                    onBack = { navController.popBackStack() },
                    onOpenGroup = { grpId ->
                        viewModel.openGroup(grpId)
                        navController.navigate(NovaRoutes.GROUP_DETAIL)
                    },
                    onOpenMedia = {
                        viewModel.setMediaTab("Fotos")
                        navController.navigate(NovaRoutes.MEDIA)
                    },
                    onStartCall = { type ->
                        val chat = uiState.activeChat ?: return@ChatDetailScreen
                        val conv = uiState.conversations.firstOrNull { it.id == chat.id }
                        val calleeUid = conv?.participantIds?.firstOrNull { it != uiState.userUid }.orEmpty()
                        viewModel.startCallWithUser(calleeUid, chat.name, chat.avatar, type)
                    },
                    onComposerChange = viewModel::updateComposerText,
                    onSendMessage = viewModel::sendMessage,
                    onSendAttachment = viewModel::sendAttachment,
                    onSendVoice = viewModel::sendVoiceMessage,
                    onSendContact = viewModel::sendContactMessage,
                    onDownloadMedia = viewModel::downloadMediaBytes,
                    onOpenImageLightbox = viewModel::openImageLightbox,
                    onOpenContactChat = { uid ->
                        viewModel.startDirectChatWithUser(uid) {
                            navController.navigate(NovaRoutes.CHAT_DETAIL) {
                                launchSingleTop = true
                            }
                        }
                    },
                    onShowMessage = viewModel::showSnackbar,
                    onToggleMessageActions = viewModel::toggleReactionBar,
                    onReactMessage = viewModel::reactToMessage,
                    onDeleteMessage = viewModel::deleteMessage,
                    onStartReply = viewModel::startReply,
                    onCancelReply = viewModel::cancelReply
                )
            }

            composable(NovaRoutes.GROUP_DETAIL) {
                GroupDetailScreen(
                    uiState = uiState,
                    onBack = { navController.popBackStack() },
                    onToggleMute = viewModel::toggleGroupMute,
                    onSearchInGroup = { name ->
                        viewModel.updateGlobalQuery(name.substringBefore(" "))
                        viewModel.setGlobalScope("Tudo")
                        navController.navigate(NovaRoutes.GLOBAL_SEARCH)
                    },
                    onCallGroup = { type ->
                        val g = uiState.activeGroup ?: return@GroupDetailScreen
                        viewModel.startCallWithUser("", g.name, g.avatar, type)
                    },
                    onOpenMedia = {
                        viewModel.setMediaTab("Links")
                        navController.navigate(NovaRoutes.MEDIA)
                    },
                    onCopyInvite = { link ->
                        clipboard.setText(AnnotatedString(link))
                        viewModel.showSnackbar("Identificador copiado: $link")
                    },
                    onOpenMemberChat = { memberUid ->
                        viewModel.startDirectChatWithUser(memberUid) {
                            navController.navigate(NovaRoutes.CHAT_DETAIL)
                        }
                    }
                )
            }

            composable(NovaRoutes.GLOBAL_SEARCH) {
                GlobalSearchScreen(
                    uiState = uiState,
                    onBack = { navController.popBackStack() },
                    onQueryChange = viewModel::updateGlobalQuery,
                    onSelectScope = viewModel::setGlobalScope,
                    onRemoveRecent = viewModel::removeRecentSearch,
                    onOpenChat = { id ->
                        if (uiState.conversations.any { it.id == id }) {
                            viewModel.openConversation(id)
                            navController.navigate(NovaRoutes.CHAT_DETAIL)
                        } else {
                            viewModel.startDirectChatWithUser(id) {
                                navController.navigate(NovaRoutes.CHAT_DETAIL)
                            }
                        }
                    },
                    onOpenDocs = {
                        viewModel.setMediaTab("Documentos")
                        navController.navigate(NovaRoutes.MEDIA)
                    },
                    onOpenLink = { domain -> viewModel.showSnackbar("Link: $domain") }
                )
            }

            composable(NovaRoutes.CALLS) {
                CallsScreen(
                    uiState = uiState,
                    onSelectFilter = viewModel::setCallFilter,
                    onCreateLink = {
                        val link = "@${uiState.userHandle}"
                        clipboard.setText(AnnotatedString(link))
                        viewModel.showSnackbar("Usuário copiado: $link")
                    },
                    onStartCall = { record ->
                        val raw = uiState.callRecords.firstOrNull { it.id == record.id }
                        val otherUid = raw?.participantIds?.firstOrNull { it != uiState.userUid }.orEmpty()
                        viewModel.startCallWithUser(otherUid, record.name, record.avatar, record.mediaType)
                    }
                )
            }

            composable(NovaRoutes.CONTACTS) {
                ContactsScreen(
                    uiState = uiState,
                    onSearchChange = viewModel::updateContactSearch,
                    onSelectFilter = viewModel::setContactFilter,
                    onOpenAddByHandle = { viewModel.setAddByHandleDialogOpen(true) },
                    onChatContact = { contact ->
                        viewModel.startDirectChatWithUser(contact.id) {
                            navController.navigate(NovaRoutes.CHAT_DETAIL)
                        }
                    },
                    onCallContact = { contact, type ->
                        viewModel.startCallWithUser(contact.id, contact.name, contact.avatar, type)
                    }
                )
            }

            composable(NovaRoutes.MEDIA) {
                MediaScreen(
                    uiState = uiState,
                    onBack = { navController.popBackStack() },
                    onSelectTab = viewModel::setMediaTab,
                    onOpenPhoto = viewModel::openImageLightbox,
                    onDownloadMedia = viewModel::downloadMediaBytes,
                    onOpenLink = { domain -> viewModel.showSnackbar("Link: $domain") },
                    onShowMessage = viewModel::showSnackbar
                )
            }

            composable(NovaRoutes.PROFILE) {
                ProfileHubScreen(
                    uiState = uiState,
                    onOpenQr = { viewModel.setQrSheetOpen(true) },
                    onCyclePresence = viewModel::cycleUserPresence,
                    onCopyHandle = {
                        clipboard.setText(AnnotatedString("@${uiState.userHandle}"))
                        viewModel.showSnackbar("@${uiState.userHandle} copiado!")
                    },
                    onResendVerification = viewModel::resendVerificationEmail,
                    onRefreshVerification = viewModel::refreshEmailVerification,
                    onSelectTheme = viewModel::setThemeMode,
                    onToggleReducedMotion = viewModel::toggleReducedMotion,
                    onSignOut = {
                        viewModel.signOut {
                            navController.navigate(NovaRoutes.WELCOME) {
                                popUpTo(0) { inclusive = true }
                            }
                        }
                    }
                )
            }
        }

        // Unified Floating Pill Navigation Bar (only when authenticated & on top-level tabs)
        if (uiState.isAuthenticated && currentRoute in topLevelRoutes) {
            FloatingPillBottomBar(
                currentRoute = currentRoute,
                unreadCount = uiState.totalUnreadCount,
                onSelectTab = { tab: MainNavTab ->
                    if (currentRoute != tab.route) {
                        navController.navigate(tab.route) {
                            popUpTo(NovaRoutes.CHATS) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }

        // Real Action Dialogs
        if (uiState.addByHandleDialogOpen) {
            FindByHandleDialog(
                onDismiss = { viewModel.setAddByHandleDialogOpen(false) },
                onSubmitHandle = { handle ->
                    viewModel.findAndOpenChatByHandle(handle) {
                        navController.navigate(NovaRoutes.CHAT_DETAIL)
                    }
                }
            )
        }

        if (uiState.createGroupDialogOpen) {
            CreateGroupDialog(
                contacts = uiState.contacts,
                onDismiss = { viewModel.setCreateGroupDialogOpen(false) },
                onCreateGroup = { title, desc, members ->
                    viewModel.createGroup(title, desc, members) {
                        navController.navigate(NovaRoutes.CHAT_DETAIL)
                    }
                }
            )
        }

        if (uiState.publishStatusDialogOpen) {
            PublishStatusDialog(
                onDismiss = { viewModel.setPublishStatusDialogOpen(false) },
                onPublish = viewModel::publishStatus
            )
        }

        // Fullscreen & Sheet Overlays
        if (uiState.qrSheetOpen) {
            QrCodeOverlay(
                handle = uiState.userHandle,
                onDismiss = { viewModel.setQrSheetOpen(false) },
                onShare = {
                    clipboard.setText(AnnotatedString("@${uiState.userHandle}"))
                    viewModel.setQrSheetOpen(false)
                    viewModel.showSnackbar("@${uiState.userHandle} copiado para compartilhar!")
                }
            )
        }

        uiState.activeCall?.let { call ->
            CallOverlayView(
                call = call,
                onToggleMute = viewModel::toggleCallMute,
                onToggleSpeaker = viewModel::toggleCallSpeaker,
                onEndCall = viewModel::endCall
            )
        }

        uiState.activeStoryIndex?.let { storyIdx ->
            StoryViewerOverlay(
                stories = uiState.stories,
                activeIndex = storyIdx,
                onStep = viewModel::stepStory,
                onClose = viewModel::closeStory,
                onReply = viewModel::sendStoryReply
            )
        }

        uiState.lightboxMedia?.let { lb ->
            LightboxOverlayView(
                media = lb,
                onClose = viewModel::closeLightbox,
                onAction = { msg -> viewModel.showSnackbar(msg) }
            )
        }

        FloatingToastBanner(
            message = uiState.snackbarMessage,
            modifier = Modifier.align(Alignment.TopCenter)
        )
    }
}
