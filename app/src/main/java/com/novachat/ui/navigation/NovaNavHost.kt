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
import com.novachat.ui.components.FloatingPillBottomBar
import com.novachat.ui.components.FloatingToastBanner
import com.novachat.ui.components.LightboxOverlayView
import com.novachat.ui.components.MainNavTab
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
    val currentRoute = navBackStackEntry?.destination?.route ?: NovaRoutes.WELCOME
    val clipboard = LocalClipboardManager.current
    val reduced = NovaTheme.reducedMotion

    val topLevelRoutes = setOf(NovaRoutes.CHATS, NovaRoutes.CALLS, NovaRoutes.CONTACTS, NovaRoutes.PROFILE)

    Box(modifier = Modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = NovaRoutes.WELCOME,
            enterTransition = { fadeIn(NovaMotion.standardTween(reduced)) },
            exitTransition = { fadeOut(NovaMotion.fastTween(reduced)) },
            popEnterTransition = { fadeIn(NovaMotion.standardTween(reduced)) },
            popExitTransition = { fadeOut(NovaMotion.fastTween(reduced)) }
        ) {
            composable(NovaRoutes.WELCOME) {
                WelcomeScreen(
                    uiState = uiState,
                    onLoginClick = {
                        viewModel.performWelcomeLogin {
                            navController.navigate(NovaRoutes.CHATS) {
                                popUpTo(NovaRoutes.WELCOME) { inclusive = true }
                            }
                        }
                    },
                    onCreateAccountClick = {
                        viewModel.resetSignup()
                        navController.navigate(NovaRoutes.SIGNUP)
                    },
                    onGuestClick = {
                        navController.navigate(NovaRoutes.CHATS) {
                            popUpTo(NovaRoutes.WELCOME) { inclusive = true }
                        }
                        viewModel.showSnackbar("Modo convidado ativado")
                    },
                    onCycleTheme = { viewModel.cycleThemeMode() }
                )
            }

            composable(
                route = NovaRoutes.SIGNUP,
                enterTransition = { slideInHorizontally(NovaMotion.emphasizedTween(reduced)) { it / 4 } + fadeIn(NovaMotion.standardTween(reduced)) },
                popExitTransition = { slideOutHorizontally(NovaMotion.standardTween(reduced)) { it / 4 } + fadeOut(NovaMotion.fastTween(reduced)) }
            ) {
                SignupOtpScreen(
                    uiState = uiState,
                    onBack = {
                        if (uiState.signupStep == 2) viewModel.backToSignupStep1()
                        else navController.popBackStack()
                    },
                    onNameChange = viewModel::updateSignupName,
                    onHandleChange = viewModel::updateSignupHandle,
                    onPhoneChange = viewModel::updateSignupPhone,
                    onNextStep = { viewModel.advanceToOtpStep() },
                    onOtpDigitChange = viewModel::updateOtpDigit,
                    onAutofillOtp = viewModel::autofillDemoOtp,
                    onConfirmOtp = {
                        viewModel.confirmSignupOtp {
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
                        viewModel.openChat(id)
                        navController.navigate(NovaRoutes.CHAT_DETAIL)
                    },
                    onOpenStatus = { navController.navigate(NovaRoutes.STATUS) },
                    onOpenSearch = { navController.navigate(NovaRoutes.GLOBAL_SEARCH) },
                    onOpenContacts = {
                        navController.navigate(NovaRoutes.CONTACTS) {
                            popUpTo(NovaRoutes.CHATS) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onCycleTheme = viewModel::cycleThemeMode,
                    onSelectFilter = viewModel::setChatFilter
                )
            }

            composable(NovaRoutes.STATUS) {
                StatusScreen(
                    uiState = uiState,
                    onBack = { navController.popBackStack() },
                    onPublishQuickStory = viewModel::publishQuickStory,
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
                    onOpenMedia = { navController.navigate(NovaRoutes.MEDIA) },
                    onStartCall = { type ->
                        val chat = uiState.activeChat
                        viewModel.startCall(chat.name, chat.avatar, type)
                    },
                    onComposerChange = viewModel::updateComposerText,
                    onSendMessage = { viewModel.sendMessage(simulateReply = true) },
                    onRecordHint = { viewModel.showSnackbar("Segure para gravar nota de voz HD") },
                    onToggleMessageActions = viewModel::toggleReactionBar,
                    onReactMessage = viewModel::reactToMessage,
                    onStartReply = viewModel::startReply,
                    onCancelReply = viewModel::cancelReply,
                    onToggleAudio = viewModel::toggleAudioPlayback,
                    onOpenPhotoLightbox = viewModel::openLightbox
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
                        val g = uiState.activeGroup
                        viewModel.startCall(g.name, g.avatar, type)
                    },
                    onOpenMedia = { navController.navigate(NovaRoutes.MEDIA) },
                    onCopyInvite = { link ->
                        clipboard.setText(AnnotatedString(link))
                        viewModel.showSnackbar("Link copiado: $link")
                    },
                    onOpenLightbox = viewModel::openLightbox,
                    onOpenMemberChat = { memberId ->
                        viewModel.openChat(memberId)
                        navController.navigate(NovaRoutes.CHAT_DETAIL)
                    },
                    onFeedback = viewModel::showSnackbar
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
                        viewModel.openChat(id)
                        navController.navigate(NovaRoutes.CHAT_DETAIL)
                    },
                    onOpenDocs = {
                        viewModel.setMediaTab("Documentos")
                        navController.navigate(NovaRoutes.MEDIA)
                    },
                    onOpenLink = { domain -> viewModel.showSnackbar("Abrindo $domain") }
                )
            }

            composable(NovaRoutes.CALLS) {
                CallsScreen(
                    uiState = uiState,
                    onSelectFilter = viewModel::setCallFilter,
                    onCreateLink = {
                        val link = "novachat.app/c/9x4k"
                        clipboard.setText(AnnotatedString(link))
                        viewModel.showSnackbar("Link de chamada copiado: $link")
                    },
                    onStartCall = { record ->
                        viewModel.startCall(record.name, record.avatar, record.mediaType)
                    }
                )
            }

            composable(NovaRoutes.CONTACTS) {
                ContactsScreen(
                    uiState = uiState,
                    onSearchChange = viewModel::updateContactSearch,
                    onSelectFilter = viewModel::setContactFilter,
                    onInviteNew = { viewModel.showSnackbar("Convite de contato pronto para compartilhar") },
                    onChatContact = { contact ->
                        viewModel.openChat(contact.id)
                        navController.navigate(NovaRoutes.CHAT_DETAIL)
                    },
                    onCallContact = { contact, type ->
                        viewModel.startCall(contact.name, contact.avatar, type)
                    }
                )
            }

            composable(NovaRoutes.MEDIA) {
                MediaScreen(
                    uiState = uiState,
                    onBack = { navController.popBackStack() },
                    onSelectTab = viewModel::setMediaTab,
                    onOpenLightbox = viewModel::openLightbox,
                    onDownloadDoc = { name -> viewModel.showSnackbar("Baixando $name...") }
                )
            }

            composable(NovaRoutes.PROFILE) {
                ProfileHubScreen(
                    uiState = uiState,
                    onOpenQr = { viewModel.setQrSheetOpen(true) },
                    onCyclePresence = viewModel::cycleUserPresence,
                    onCopyPhone = {
                        clipboard.setText(AnnotatedString(uiState.userPhone))
                        viewModel.showSnackbar("Número copiado para a área de transferência")
                    },
                    onSelectTheme = viewModel::setThemeMode,
                    onToggleReducedMotion = viewModel::toggleReducedMotion,
                    onSettingTap = { title -> viewModel.showSnackbar("$title configurado") }
                )
            }
        }

        // Unified Floating Pill Navigation Bar (only on the 4 top-level destinations)
        if (currentRoute in topLevelRoutes) {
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

        // Fullscreen & Sheet Overlays
        if (uiState.qrSheetOpen) {
            QrCodeOverlay(
                handle = uiState.userHandle,
                onDismiss = { viewModel.setQrSheetOpen(false) },
                onShare = {
                    viewModel.setQrSheetOpen(false)
                    viewModel.showSnackbar("QR Code compartilhado!")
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
