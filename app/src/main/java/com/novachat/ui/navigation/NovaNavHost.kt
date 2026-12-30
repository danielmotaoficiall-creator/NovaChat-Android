package com.novachat.ui.navigation

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.novachat.model.AvatarStyle
import com.novachat.model.CallMediaType
import com.novachat.state.NovaChatViewModel
import com.novachat.ui.components.CreateGroupDialog
import com.novachat.ui.components.FindByHandleDialog
import com.novachat.ui.components.FloatingPillBottomBar
import com.novachat.ui.components.FloatingToastBanner
import com.novachat.ui.components.IncomingMessageBanner
import com.novachat.ui.components.LightboxOverlayView
import com.novachat.ui.components.MainNavTab
import com.novachat.ui.components.NovaTelegramDrawerSheet
import com.novachat.ui.components.PublishStatusDialog
import com.novachat.ui.components.QrCodeOverlay
import com.novachat.ui.components.RealCallOverlayView
import com.novachat.ui.components.StoryViewerOverlay
import kotlinx.coroutines.launch
import com.novachat.ui.screens.CallsScreen
import com.novachat.ui.screens.ChatDetailScreen
import com.novachat.ui.screens.ChatsScreen
import com.novachat.ui.screens.ContactDetailScreen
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
    const val CONTACT_DETAIL = "contact_detail"
    const val GROUP_DETAIL = "group_detail"
    const val GLOBAL_SEARCH = "global_search"
    const val CALLS = "calls"
    const val CONTACTS = "contacts"
    const val MEDIA = "media"
    const val PROFILE = "profile"
}

private data class PendingOutgoingCall(
    val calleeUid: String,
    val calleeName: String,
    val avatar: AvatarStyle,
    val mediaType: CallMediaType
)

@Composable
fun NovaChatApp(viewModel: NovaChatViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val webRtcState by viewModel.webRtcState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val startDestination = if (uiState.isAuthenticated) NovaRoutes.CHATS else NovaRoutes.WELCOME
    val currentRoute = navBackStackEntry?.destination?.route ?: startDestination
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val reduced = NovaTheme.reducedMotion

    var pendingCall by remember { mutableStateOf<PendingOutgoingCall?>(null) }
    var pendingAcceptIncoming by remember { mutableStateOf(false) }
    var showStarredMessagesDialog by remember { mutableStateOf(false) }

    val callPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val audioOk = results[Manifest.permission.RECORD_AUDIO] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        val needCamera = pendingCall?.mediaType == CallMediaType.VIDEO ||
            (pendingAcceptIncoming && uiState.activeCall?.mediaType == CallMediaType.VIDEO)
        val cameraOk = !needCamera || results[Manifest.permission.CAMERA] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED

        val out = pendingCall
        val acceptIn = pendingAcceptIncoming
        pendingCall = null
        pendingAcceptIncoming = false

        if (!audioOk || !cameraOk) {
            viewModel.showSnackbar(
                if (needCamera) "Permita microfone e câmera para realizar chamada de vídeo."
                else "Permita o microfone para realizar chamada de voz."
            )
            return@rememberLauncherForActivityResult
        }

        if (acceptIn) {
            viewModel.acceptIncomingCall()
        } else if (out != null) {
            viewModel.startCallWithUser(out.calleeUid, out.calleeName, out.avatar, out.mediaType)
        }
    }

    fun startCallWithPermissions(calleeUid: String, calleeName: String, avatar: AvatarStyle, mediaType: CallMediaType) {
        val required = if (mediaType == CallMediaType.VIDEO) {
            arrayOf(Manifest.permission.RECORD_AUDIO, Manifest.permission.CAMERA)
        } else {
            arrayOf(Manifest.permission.RECORD_AUDIO)
        }
        val missing = required.filter {
            ContextCompat.checkSelfPermission(context, it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isEmpty()) {
            viewModel.startCallWithUser(calleeUid, calleeName, avatar, mediaType)
        } else {
            pendingAcceptIncoming = false
            pendingCall = PendingOutgoingCall(calleeUid, calleeName, avatar, mediaType)
            callPermissionLauncher.launch(missing.toTypedArray())
        }
    }

    fun acceptIncomingWithPermissions() {
        val active = uiState.activeCall ?: return
        val required = if (active.mediaType == CallMediaType.VIDEO) {
            arrayOf(Manifest.permission.RECORD_AUDIO, Manifest.permission.CAMERA)
        } else {
            arrayOf(Manifest.permission.RECORD_AUDIO)
        }
        val missing = required.filter {
            ContextCompat.checkSelfPermission(context, it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isEmpty()) {
            viewModel.acceptIncomingCall()
        } else {
            pendingCall = null
            pendingAcceptIncoming = true
            callPermissionLauncher.launch(missing.toTypedArray())
        }
    }

    LaunchedEffect(uiState.pendingOpenChatId, uiState.isAuthenticated) {
        val targetId = uiState.pendingOpenChatId
        if (uiState.isAuthenticated && !targetId.isNullOrBlank()) {
            viewModel.consumePendingOpenChat()
            navController.navigate(NovaRoutes.CHAT_DETAIL) {
                launchSingleTop = true
            }
        }
    }

    val topLevelRoutes = setOf(NovaRoutes.CHATS, NovaRoutes.CALLS, NovaRoutes.CONTACTS, NovaRoutes.PROFILE)
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val drawerScope = rememberCoroutineScope()
    val drawerEnabled = uiState.isAuthenticated &&
        currentRoute in topLevelRoutes &&
        !uiState.isAppLocked &&
        uiState.activeStoryIndex == null &&
        !uiState.publishStatusDialogOpen

    fun navigateTopTab(route: String) {
        if (currentRoute != route) {
            navController.navigate(route) {
                popUpTo(NovaRoutes.CHATS) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = drawerEnabled,
        drawerContent = {
            if (uiState.isAuthenticated) {
                NovaTelegramDrawerSheet(
                    uiState = uiState,
                    onCloseDrawer = { drawerScope.launch { drawerState.close() } },
                    onCycleTheme = viewModel::cycleThemeMode,
                    onOpenQr = { viewModel.setQrSheetOpen(true) },
                    onOpenProfile = { navigateTopTab(NovaRoutes.PROFILE) },
                    onOpenCreateGroup = { viewModel.setCreateGroupDialogOpen(true) },
                    onOpenJoinGroup = { viewModel.setJoinGroupDialogOpen(true) },
                    onOpenContacts = { navigateTopTab(NovaRoutes.CONTACTS) },
                    onOpenCalls = { navigateTopTab(NovaRoutes.CALLS) },
                    onOpenStarredMessages = { showStarredMessagesDialog = true },
                    onOpenStatus = { navController.navigate(NovaRoutes.STATUS) },
                    onOpenArchivedChats = {
                        viewModel.setShowArchivedChats(true)
                        navigateTopTab(NovaRoutes.CHATS)
                    }
                )
            }
        }
    ) {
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
                    onOpenDrawer = { drawerScope.launch { drawerState.open() } },
                    onOpenChat = { id ->
                        viewModel.openConversation(id)
                        navController.navigate(NovaRoutes.CHAT_DETAIL)
                    },
                    onOpenStatus = { navController.navigate(NovaRoutes.STATUS) },
                    onOpenStory = viewModel::openStory,
                    onOpenSearch = { navController.navigate(NovaRoutes.GLOBAL_SEARCH) },
                    onOpenAddByHandle = { viewModel.setAddByHandleDialogOpen(true) },
                    onOpenCreateGroup = { viewModel.setCreateGroupDialogOpen(true) },
                    onOpenJoinGroup = { viewModel.setJoinGroupDialogOpen(true) },
                    onOpenStarredMessages = { showStarredMessagesDialog = true },
                    onCycleTheme = viewModel::cycleThemeMode,
                    onSelectFilter = viewModel::setChatFilter,
                    onToggleShowArchived = viewModel::setShowArchivedChats,
                    onTogglePinChat = viewModel::togglePinChat,
                    onToggleArchiveChat = viewModel::toggleArchiveChat,
                    onSetMuteChat = viewModel::setConversationMuted,
                    onMarkChatRead = viewModel::markChatAsReadManually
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
                    onLeaveChat = viewModel::leaveActiveConversation,
                    onOpenGroup = { grpId ->
                        viewModel.openGroup(grpId)
                        navController.navigate(NovaRoutes.GROUP_DETAIL)
                    },
                    onOpenContactDetail = {
                        navController.navigate(NovaRoutes.CONTACT_DETAIL)
                    },
                    onOpenMedia = {
                        viewModel.setMediaTab("Fotos")
                        navController.navigate(NovaRoutes.MEDIA)
                    },
                    onSetMuteOption = viewModel::setConversationMuted,
                    onToggleBlockUser = viewModel::toggleBlockUser,
                    onSetDisappearingTimer = viewModel::setDisappearingTimer,
                    onSendPoll = viewModel::sendPoll,
                    onVotePoll = viewModel::votePoll,
                    onToggleStarMessage = viewModel::toggleStarMessage,
                    onStartCall = { type ->
                        val chat = uiState.activeChat ?: return@ChatDetailScreen
                        val conv = uiState.conversations.firstOrNull { it.id == chat.id }
                        if (conv?.type == "GROUP") {
                            viewModel.showSnackbar("Chamadas em tempo real funcionam em conversas individuais.")
                            return@ChatDetailScreen
                        }
                        val calleeUid = conv?.participantIds?.firstOrNull { it != uiState.userUid }.orEmpty()
                        startCallWithPermissions(calleeUid, chat.name, chat.avatar, type)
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
                    onLikeMessage = viewModel::toggleLikeMessage,
                    onReactMessage = viewModel::reactToMessage,
                    onStartEditMessage = viewModel::startEditMessage,
                    onCancelEditMessage = viewModel::cancelEditMessage,
                    onTogglePinMessage = viewModel::togglePinMessage,
                    onUnpinMessage = viewModel::unpinActiveConversationMessage,
                    onForwardMessage = viewModel::forwardMessageToConversation,
                    onDeleteMessage = viewModel::deleteMessage,
                    onStartReply = viewModel::startReply,
                    onCancelReply = viewModel::cancelReply
                )
            }

            composable(
                route = NovaRoutes.CONTACT_DETAIL,
                enterTransition = { slideInHorizontally(NovaMotion.emphasizedTween(reduced)) { it / 4 } + fadeIn(NovaMotion.standardTween(reduced)) },
                popExitTransition = { slideOutHorizontally(NovaMotion.standardTween(reduced)) { it / 4 } + fadeOut(NovaMotion.fastTween(reduced)) }
            ) {
                ContactDetailScreen(
                    uiState = uiState,
                    onBack = { navController.popBackStack() },
                    onOpenMessage = { navController.popBackStack() },
                    onSetMuteOption = viewModel::setConversationMuted,
                    onStartCall = { type ->
                        val chat = uiState.activeChat ?: return@ContactDetailScreen
                        val conv = uiState.conversations.firstOrNull { it.id == chat.id }
                        val calleeUid = conv?.participantIds?.firstOrNull { it != uiState.userUid }.orEmpty()
                        startCallWithPermissions(calleeUid, chat.name, chat.avatar, type)
                    },
                    onOpenMedia = {
                        viewModel.setMediaTab("Fotos")
                        navController.navigate(NovaRoutes.MEDIA)
                    },
                    onSearchInChat = { name ->
                        viewModel.updateGlobalQuery(name.substringBefore(" "))
                        viewModel.setGlobalScope("Tudo")
                        navController.navigate(NovaRoutes.GLOBAL_SEARCH)
                    },
                    onCopyHandle = { handleText ->
                        clipboard.setText(AnnotatedString(handleText))
                        viewModel.showSnackbar("$handleText copiado!")
                    },
                    onOpenAvatarLightbox = viewModel::openImageLightbox,
                    onToggleBlockUser = viewModel::toggleBlockUser
                )
            }

            composable(NovaRoutes.GROUP_DETAIL) {
                GroupDetailScreen(
                    uiState = uiState,
                    onBack = { navController.popBackStack() },
                    onSetMuteOption = viewModel::setConversationMuted,
                    onSearchInGroup = { name ->
                        viewModel.updateGlobalQuery(name.substringBefore(" "))
                        viewModel.setGlobalScope("Tudo")
                        navController.navigate(NovaRoutes.GLOBAL_SEARCH)
                    },
                    onCallGroup = { _ ->
                        viewModel.showSnackbar("Selecione um membro abaixo para iniciar chamada de voz ou vídeo.")
                    },
                    onOpenMedia = {
                        viewModel.setMediaTab("Fotos")
                        navController.navigate(NovaRoutes.MEDIA)
                    },
                    onCopyInvite = { link ->
                        clipboard.setText(AnnotatedString(link))
                        viewModel.showSnackbar("Link de convite copiado!")
                    },
                    onOpenMemberChat = { memberUid ->
                        viewModel.startDirectChatWithUser(memberUid) {
                            navController.navigate(NovaRoutes.CHAT_DETAIL)
                        }
                    },
                    onUpdateGroupInfo = viewModel::updateGroupInfo,
                    onAddMembers = viewModel::addMembersToGroup,
                    onRemoveMember = viewModel::removeMemberFromGroup,
                    onToggleMemberAdmin = viewModel::toggleMemberAdmin,
                    onLeaveGroup = { grpId ->
                        viewModel.leaveGroup(grpId) {
                            navController.navigate(NovaRoutes.CHATS) {
                                popUpTo(NovaRoutes.CHATS) { inclusive = true }
                            }
                        }
                    },
                    onSetDisappearingTimer = viewModel::setDisappearingTimer,
                    onShowMessage = viewModel::showSnackbar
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
                    onOpenDrawer = { drawerScope.launch { drawerState.open() } },
                    onSelectFilter = viewModel::setCallFilter,
                    onCreateLink = {
                        val link = "@${uiState.userHandle}"
                        clipboard.setText(AnnotatedString(link))
                        viewModel.showSnackbar("Usuário copiado: $link")
                    },
                    onStartCall = { record ->
                        val raw = uiState.callRecords.firstOrNull { it.id == record.id }
                        val otherUid = raw?.participantIds?.firstOrNull { it != uiState.userUid }.orEmpty()
                        startCallWithPermissions(otherUid, record.name, record.avatar, record.mediaType)
                    }
                )
            }

            composable(NovaRoutes.CONTACTS) {
                ContactsScreen(
                    uiState = uiState,
                    onOpenDrawer = { drawerScope.launch { drawerState.open() } },
                    onSearchChange = viewModel::updateContactSearch,
                    onSelectFilter = viewModel::setContactFilter,
                    onOpenAddByHandle = { viewModel.setAddByHandleDialogOpen(true) },
                    onChatContact = { contact ->
                        viewModel.startDirectChatWithUser(contact.id) {
                            navController.navigate(NovaRoutes.CHAT_DETAIL)
                        }
                    },
                    onCallContact = { contact, type ->
                        startCallWithPermissions(contact.id, contact.name, contact.avatar, type)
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
                    onOpenDrawer = { drawerScope.launch { drawerState.open() } },
                    onOpenQr = { viewModel.setQrSheetOpen(true) },
                    onSelectPresence = viewModel::setUserPresence,
                    onUpdateProfile = viewModel::updateUserProfile,
                    onClearProfileError = viewModel::clearProfileError,
                    onExportBackup = { uri, pass, onDone ->
                        viewModel.exportBackup(context, uri, pass, onDone)
                    },
                    onRestoreBackup = { uri, pass, onDone ->
                        viewModel.restoreBackup(context, uri, pass, onDone)
                    },
                    onCopyHandle = {
                        clipboard.setText(AnnotatedString("@${uiState.userHandle}"))
                        viewModel.showSnackbar("@${uiState.userHandle} copiado!")
                    },
                    onResendVerification = viewModel::resendVerificationEmail,
                    onRefreshVerification = viewModel::refreshEmailVerification,
                    onSelectTheme = viewModel::setThemeMode,
                    onToggleReducedMotion = viewModel::toggleReducedMotion,
                    onEnableAppLock = viewModel::enableAppLock,
                    onDisableAppLock = viewModel::disableAppLock,
                    onUpdateAppLockSettings = viewModel::updateAppLockSettings,
                    onLockAppNow = viewModel::lockAppNow,
                    onClearAppLockError = viewModel::clearAppLockError,
                    onSetSendReadReceipts = viewModel::setSendReadReceipts,
                    onSetShowTypingIndicator = viewModel::setShowTypingIndicator,
                    onSetShowOnlineStatus = viewModel::setShowOnlineStatus,
                    onSetAvatarVisibility = viewModel::setAvatarVisibility,
                    onSetBlockScreenshots = viewModel::setBlockScreenshots,
                    onToggleBlockUser = viewModel::toggleBlockUser,
                    onOpenStarredMessages = { showStarredMessagesDialog = true },
                    onShowMessage = viewModel::showSnackbar,
                    onSignOut = {
                        viewModel.signOut {
                            navController.navigate(NovaRoutes.WELCOME) {
                                popUpTo(0) { inclusive = true }
                            }
                        }
                    },
                    onDeleteAccount = { password ->
                        viewModel.deleteAccount(password) {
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

        if (uiState.joinGroupDialogOpen) {
            com.novachat.ui.components.JoinGroupByLinkDialog(
                isBusy = uiState.groupActionBusy,
                onDismiss = { viewModel.setJoinGroupDialogOpen(false) },
                onJoin = { code ->
                    viewModel.joinGroupByInvite(code) {
                        navController.navigate(NovaRoutes.CHAT_DETAIL)
                    }
                }
            )
        }

        if (showStarredMessagesDialog) {
            com.novachat.ui.components.StarredMessagesDialog(
                items = uiState.starredMessages,
                onOpenChat = { convId ->
                    viewModel.openConversation(convId)
                    navController.navigate(NovaRoutes.CHAT_DETAIL) {
                        launchSingleTop = true
                    }
                },
                onCopyText = { txt ->
                    clipboard.setText(AnnotatedString(txt))
                    viewModel.showSnackbar("Mensagem copiada!")
                },
                onUnstar = viewModel::unstarMessage,
                onDismiss = { showStarredMessagesDialog = false }
            )
        }

        if (uiState.publishStatusDialogOpen) {
            com.novachat.ui.components.StatusComposerOverlay(
                isPublishing = uiState.statusPublishing,
                publishProgress = uiState.statusPublishProgress,
                errorMessage = uiState.statusError,
                onClearError = viewModel::clearStatusError,
                onDismiss = { viewModel.setPublishStatusDialogOpen(false) },
                onPublish = viewModel::publishStatus,
                onPublishBatch = viewModel::publishStatusBatch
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
            RealCallOverlayView(
                call = call,
                webRtcState = webRtcState,
                onAcceptCall = { acceptIncomingWithPermissions() },
                onDeclineCall = viewModel::declineIncomingCall,
                onToggleMute = viewModel::toggleCallMute,
                onToggleSpeaker = viewModel::toggleCallSpeaker,
                onToggleCamera = viewModel::toggleCallCamera,
                onSwitchCamera = viewModel::switchCallCamera,
                onEndCall = viewModel::endCall
            )
        }

        uiState.activeStoryIndex?.let { storyIdx ->
            StoryViewerOverlay(
                stories = uiState.stories,
                activeIndex = storyIdx,
                loadingMediaStatusId = uiState.loadingStatusMediaId,
                onStep = viewModel::stepStory,
                onClose = viewModel::closeStory,
                onReply = viewModel::sendStoryReply,
                onDelete = viewModel::deleteStatus,
                onDownloadStatusMedia = viewModel::downloadStatusMedia
            )
        }

        uiState.lightboxMedia?.let { lb ->
            LightboxOverlayView(
                media = lb,
                onClose = viewModel::closeLightbox,
                onAction = { msg -> viewModel.showSnackbar(msg) }
            )
        }

        IncomingMessageBanner(
            senderName = uiState.incomingBanner?.senderName,
            preview = uiState.incomingBanner?.preview,
            avatar = uiState.incomingBanner?.avatar,
            onOpenChat = {
                val convId = uiState.incomingBanner?.conversationId ?: return@IncomingMessageBanner
                viewModel.dismissIncomingBanner()
                viewModel.openConversation(convId)
                navController.navigate(NovaRoutes.CHAT_DETAIL) {
                    launchSingleTop = true
                }
            },
            onMarkRead = {
                val convId = uiState.incomingBanner?.conversationId ?: return@IncomingMessageBanner
                viewModel.markBannerRead(convId)
            },
            onQuickReply = { replyText ->
                val convId = uiState.incomingBanner?.conversationId ?: return@IncomingMessageBanner
                viewModel.quickReplyFromBanner(convId, replyText)
            },
            onPauseAutoDismiss = viewModel::pauseIncomingBannerTimeout,
            onDismiss = viewModel::dismissIncomingBanner,
            modifier = Modifier.align(Alignment.TopCenter)
        )

        FloatingToastBanner(
            message = if (uiState.incomingBanner == null) uiState.snackbarMessage else null,
            modifier = Modifier.align(Alignment.TopCenter)
        )

        if (uiState.isAuthenticated && uiState.isAppLocked) {
            com.novachat.ui.components.AppLockOverlay(
                userName = uiState.userName,
                biometricEnabled = uiState.appLockBiometricEnabled,
                errorMessage = uiState.appLockError,
                onClearError = viewModel::clearAppLockError,
                onSubmitPin = viewModel::unlockWithPin,
                onBiometricUnlocked = viewModel::unlockWithBiometricSuccess
            )
        }
    }
    }
}
