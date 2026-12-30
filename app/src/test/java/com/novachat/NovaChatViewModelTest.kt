package com.novachat

import com.novachat.data.AuthSession
import com.novachat.data.CallHistoryRecord
import com.novachat.data.ConversationRecord
import com.novachat.data.MessageRecord
import com.novachat.data.NovaRepository
import com.novachat.data.StatusRecord
import com.novachat.data.UserProfile
import com.novachat.model.ArtKind
import com.novachat.model.CallMediaType
import com.novachat.model.NovaThemeMode
import com.novachat.model.ReplyReference
import com.novachat.model.UserPresence
import com.novachat.security.AuthValidator
import com.novachat.security.PasswordStrength
import com.novachat.state.NovaChatViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class NovaChatViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun authValidatorEnforcesEmailPasswordHandleAndPayloadBounds() {
        // Email
        assertFalse(AuthValidator.validateEmail("invalido").isValid)
        assertFalse(AuthValidator.validateEmail("").isValid)
        assertTrue(AuthValidator.validateEmail("  Daniel@Example.com ").isValid)

        // Reserved and malformed handles
        assertFalse(AuthValidator.validateHandle("ab").isValid)
        assertFalse(AuthValidator.validateHandle("admin").isValid)
        assertFalse(AuthValidator.validateHandle("novachat").isValid)
        assertFalse(AuthValidator.validateHandle("bad handle!").isValid)
        assertTrue(AuthValidator.validateHandle("mota_play.26").isValid)

        // Password strength & policy
        assertFalse(AuthValidator.validatePassword("1234567").isValid)
        assertFalse(AuthValidator.validatePassword("abcdefgh").isValid)
        assertFalse(AuthValidator.validatePassword("12345678").isValid)
        assertTrue(AuthValidator.validatePassword("NovaChat2026").isValid)
        assertEquals(PasswordStrength.STRONG, AuthValidator.passwordStrength("NovaChat#2026"))

        // Message length boundary
        assertFalse(AuthValidator.validateMessageText("   ").isValid)
        assertFalse(AuthValidator.validateMessageText("a".repeat(4001)).isValid)
        assertTrue(AuthValidator.validateMessageText("Olá mundo").isValid)

        // Deterministic 1:1 conversation ID
        assertEquals(
            AuthValidator.directConversationId("uid_b", "uid_a"),
            AuthValidator.directConversationId("uid_a", "uid_b")
        )
    }

    @Test
    fun signUpRejectsWeakInputsAndDuplicateHandlesThenSucceedsAndSignsOutCleanly() = runTest {
        val repo = FakeNovaRepository()
        val vm = NovaChatViewModel(repo)

        // Negative: weak password rejected before hitting backend
        vm.updateSignupName("Daniel Mota")
        vm.updateSignupHandle("motaplay")
        vm.updateSignupEmail("daniel@example.com")
        vm.updateSignupPassword("1234")
        vm.updateSignupConfirmPassword("1234")
        var succeeded = false
        vm.submitSignup { succeeded = true }
        advanceUntilIdle()
        assertFalse(succeeded)
        assertNotNull(vm.uiState.value.signupError)
        assertFalse(vm.uiState.value.isAuthenticated)

        // Negative: handle already taken by existing user ("ana_souza")
        vm.updateSignupHandle("ana_souza")
        vm.updateSignupPassword("NovaChat2026")
        vm.updateSignupConfirmPassword("NovaChat2026")
        vm.submitSignup { succeeded = true }
        advanceUntilIdle()
        assertFalse(succeeded)
        assertTrue(vm.uiState.value.signupError.orEmpty().contains("em uso"))

        // Positive: valid unique handle succeeds
        vm.updateSignupHandle("motaplay")
        vm.submitSignup { succeeded = true }
        advanceUntilIdle()
        assertTrue(succeeded)
        assertTrue(vm.uiState.value.isAuthenticated)
        assertEquals("motaplay", vm.uiState.value.userHandle)
        assertEquals("", vm.uiState.value.signupPassword) // password cleared from RAM

        // Sign out wipes session and preserves theme
        vm.setThemeMode(NovaThemeMode.INK_DARK)
        var signedOut = false
        vm.signOut { signedOut = true }
        assertTrue(signedOut)
        assertFalse(vm.uiState.value.isAuthenticated)
        assertNull(vm.uiState.value.currentUser)
        assertEquals(NovaThemeMode.INK_DARK, vm.uiState.value.themeMode)
    }

    @Test
    fun loginRejectsWrongCredentialsAndAuthenticatesValidUser() = runTest {
        val repo = FakeNovaRepository()
        val vm = NovaChatViewModel(repo)

        vm.updateLoginEmail("ana@novachat.dev")
        vm.updateLoginPassword("SenhaErrada99")
        var loggedIn = false
        vm.signIn { loggedIn = true }
        advanceUntilIdle()
        assertFalse(loggedIn)
        assertNotNull(vm.uiState.value.loginError)

        vm.updateLoginPassword("SenhaForte123")
        vm.signIn { loggedIn = true }
        advanceUntilIdle()
        assertTrue(loggedIn)
        assertTrue(vm.uiState.value.isAuthenticated)
        assertEquals("ana_souza", vm.uiState.value.userHandle)
    }

    @Test
    fun messagingReactionsDeleteGroupsAndStatusWorkEndToEnd() = runTest {
        val repo = FakeNovaRepository()
        val vm = NovaChatViewModel(repo)

        // Sign up user 2
        vm.updateSignupName("Daniel Mota")
        vm.updateSignupHandle("motaplay")
        vm.updateSignupEmail("mota@novachat.dev")
        vm.updateSignupPassword("NovaChat2026")
        vm.updateSignupConfirmPassword("NovaChat2026")
        vm.submitSignup {}
        advanceUntilIdle()

        // Find @ana_souza and start real 1:1 chat
        var chatOpened = false
        vm.findAndOpenChatByHandle("ana_souza") { chatOpened = true }
        advanceUntilIdle()
        assertTrue(chatOpened)
        assertNotNull(vm.uiState.value.activeChat)

        // Send message
        vm.updateComposerText("Olá Ana, agora 100% real no Firebase!")
        vm.sendMessage()
        advanceUntilIdle()
        assertEquals(1, vm.uiState.value.activeMessages.size)
        val msgId = vm.uiState.value.activeMessages.first().id

        // Toggle reaction on & off
        vm.reactToMessage(msgId, "🔥")
        advanceUntilIdle()
        assertEquals("🔥", vm.uiState.value.activeMessages.first().reactions[vm.uiState.value.userUid])
        vm.reactToMessage(msgId, "🔥")
        advanceUntilIdle()
        assertTrue(vm.uiState.value.activeMessages.first().reactions.isEmpty())

        // Delete own message
        vm.deleteMessage(msgId)
        advanceUntilIdle()
        assertTrue(vm.uiState.value.activeMessages.isEmpty())

        // Create real group
        var groupCreated = false
        vm.createGroup("Equipe Android", "Sprint M3", setOf("uid_ana")) { groupCreated = true }
        advanceUntilIdle()
        assertTrue(groupCreated)

        // Publish real status
        vm.publishStatus("NovaChat 2.2 rodando!", ArtKind.STUDIO)
        advanceUntilIdle()
        assertEquals(1, vm.uiState.value.stories.size)
    }

    @Test
    fun richAttachmentMessagingAndMediaProjectionsWork() = runTest {
        val repo = FakeNovaRepository()
        val vm = NovaChatViewModel(repo)

        vm.updateLoginEmail("ana@novachat.dev")
        vm.updateLoginPassword("SenhaForte123")
        vm.signIn {}
        advanceUntilIdle()

        // Create second user & open conversation
        repo.signUp("Daniel Mota", "motaplay", "mota@novachat.dev", "NovaChat2026")
        vm.findAndOpenChatByHandle("motaplay") {}
        advanceUntilIdle()

        // 1. Photo attachment
        vm.sendAttachment(
            com.novachat.data.AttachmentPayload(
                messageType = com.novachat.model.MessageType.IMAGE,
                caption = "Foto da câmera",
                mediaBytes = byteArrayOf(1, 2, 3, 4),
                mediaMime = "image/jpeg",
                mediaFileName = "camera.jpg",
                mediaSizeBytes = 4L
            )
        )
        advanceUntilIdle()
        // 2. Voice audio
        vm.sendVoiceMessage(byteArrayOf(5, 6, 7), 8_000L)
        advanceUntilIdle()
        // 3. Document
        vm.sendAttachment(
            com.novachat.data.AttachmentPayload(
                messageType = com.novachat.model.MessageType.DOCUMENT,
                mediaBytes = byteArrayOf(9, 10),
                mediaMime = "application/pdf",
                mediaFileName = "contrato.pdf",
                mediaSizeBytes = 2048L
            )
        )
        advanceUntilIdle()
        // 4. Video
        vm.sendAttachment(
            com.novachat.data.AttachmentPayload(
                messageType = com.novachat.model.MessageType.VIDEO,
                mediaBytes = byteArrayOf(11, 12, 13),
                mediaThumbBytes = byteArrayOf(14, 15),
                mediaMime = "video/mp4",
                mediaFileName = "clip.mp4",
                mediaSizeBytes = 3_000_000L,
                mediaDurationMs = 15_000L
            )
        )
        advanceUntilIdle()
        // 5. Contact
        vm.sendContactMessage("uid_2", "Daniel Mota", "motaplay", null)
        advanceUntilIdle()

        val state = vm.uiState.value
        assertEquals(5, state.activeMessages.size)
        assertEquals(1, state.photos.size)
        assertEquals(1, state.videos.size)
        assertEquals(1, state.docs.size)
        assertEquals("PDF", state.docs.first().extension)
        assertEquals("0:15", state.videos.first().durationLabel)
        assertEquals("0:08", state.activeChat!!.messages[1].audioDuration)
        assertEquals("Daniel Mota", state.activeChat!!.messages[4].contactName)

        // Filename path-traversal sanitization & media limits
        assertEquals("seguro.pdf", com.novachat.media.NovaMediaHelper.sanitizeFileName("../../etc/seguro.pdf"))
        assertEquals("0:08", com.novachat.media.NovaMediaHelper.formatDuration(8_000L))
        assertEquals(50L * 1024L * 1024L, com.novachat.media.NovaMediaHelper.MAX_IMAGE_INPUT_BYTES)
        assertTrue(com.novachat.media.NovaMediaHelper.formatFileSize(3L * 1024L * 1024L * 1024L).contains("GB"))
    }

    @Test
    fun incomingCallRingingAcceptDeclineAndUnreadNotificationBannerWork() = runTest {
        val repo = FakeNovaRepository()
        val vm = NovaChatViewModel(repo)

        vm.updateLoginEmail("ana@novachat.dev")
        vm.updateLoginPassword("SenhaForte123")
        vm.signIn {}
        advanceUntilIdle()

        // Simulate incoming message from another user in a non-open conversation
        val daniel = repo.signUp("Daniel Mota", "motaplay", "mota@novachat.dev", "NovaChat2026").getOrThrow()
        val convId = repo.getOrCreateDirectConversation(daniel, repo.anaProfile).getOrThrow()
        repo.simulateIncomingConversationMessage(convId, daniel.uid, "Oi Ana, chegou a notificação?")
        testScheduler.runCurrent()

        assertEquals(1, vm.uiState.value.totalUnreadCount)
        assertNotNull(vm.uiState.value.incomingBanner)
        assertEquals("Oi Ana, chegou a notificação?", vm.uiState.value.incomingBanner?.preview)

        // Marking as read directly from notification banner clears unread count & banner
        vm.markBannerRead(convId)
        testScheduler.runCurrent()
        assertEquals(0, vm.uiState.value.totalUnreadCount)
        assertNull(vm.uiState.value.incomingBanner)

        // Quick reply directly from incoming notification banner sends message without opening chat
        repo.simulateIncomingConversationMessage(convId, daniel.uid, "Consegue responder daqui?")
        testScheduler.runCurrent()
        assertNotNull(vm.uiState.value.incomingBanner)
        vm.quickReplyFromBanner(convId, "Sim, respondido direto da notificação!")
        advanceUntilIdle()
        assertNull(vm.uiState.value.incomingBanner)
        assertEquals(0, vm.uiState.value.totalUnreadCount)
        assertTrue(repo.fetchMessagesForBackup(convId).any { it.text == "Sim, respondido direto da notificação!" })

        // Opening the conversation keeps unread count cleared
        vm.openConversation(convId)
        testScheduler.runCurrent()
        assertEquals(0, vm.uiState.value.totalUnreadCount)
        assertNull(vm.uiState.value.incomingBanner)

        // Simulate incoming video call ringing for Ana
        repo.createCall(daniel, repo.anaProfile.uid, repo.anaProfile.displayName, CallMediaType.VIDEO)
        advanceUntilIdle()
        assertNotNull(vm.uiState.value.activeCall)
        assertEquals(com.novachat.model.CallPhase.INCOMING_RINGING, vm.uiState.value.activeCall?.phase)
        assertTrue(vm.uiState.value.activeCall?.isIncoming == true)

        // Declining incoming call clears overlay and updates status
        vm.declineIncomingCall()
        advanceUntilIdle()
        assertNull(vm.uiState.value.activeCall)
    }

    @Test
    fun backupEncryptionPresenceAvatarLikeForwardAndAccountDeletionWork() = runTest {
        // 1. AES-256-GCM backup crypto round-trip & wrong-password rejection
        val payload = "Conversas privadas e mídias do usuário".toByteArray(Charsets.UTF_8)
        val encrypted = com.novachat.security.NovaBackupManager.encryptBytes(payload, "SenhaBackup123")
        assertTrue(encrypted.size > payload.size)
        val decrypted = com.novachat.security.NovaBackupManager.decryptBytes(encrypted, "SenhaBackup123")
        assertTrue(payload.contentEquals(decrypted))
        var wrongPasswordFailed = false
        try {
            com.novachat.security.NovaBackupManager.decryptBytes(encrypted, "SenhaErrada999")
        } catch (_: IllegalStateException) {
            wrongPasswordFailed = true
        }
        assertTrue(wrongPasswordFailed)

        val repo = FakeNovaRepository()
        val bruno = repo.signUp("Bruno Silva", "brunosilva", "bruno@novachat.dev", "NovaChat2026").getOrThrow()
        val carla = repo.signUp("Carla Lima", "carlalima", "carla@novachat.dev", "NovaChat2026").getOrThrow()
        repo.signOut()

        val vm = NovaChatViewModel(repo)
        vm.updateLoginEmail("ana@novachat.dev")
        vm.updateLoginPassword("SenhaForte123")
        vm.signIn {}
        advanceUntilIdle()

        // 2. All 4 presence states work
        vm.setUserPresence(UserPresence.BUSY)
        assertEquals(UserPresence.BUSY, vm.uiState.value.userPresence)
        vm.setUserPresence(UserPresence.UNAVAILABLE)
        assertEquals(UserPresence.UNAVAILABLE, vm.uiState.value.userPresence)
        vm.setUserPresence(UserPresence.OFFLINE)
        assertEquals(UserPresence.OFFLINE, vm.uiState.value.userPresence)
        vm.setUserPresence(UserPresence.ONLINE)
        assertEquals(UserPresence.ONLINE, vm.uiState.value.userPresence)

        // 3. Avatar photo & profile edit (including inline error state + onDone callback)
        vm.updateUserProfile("A", "Bio curta", null, false)
        assertNotNull(vm.uiState.value.profileError)
        vm.clearProfileError()
        assertNull(vm.uiState.value.profileError)

        var profileSavedCallback = false
        val fakeAvatar = byteArrayOf(9, 8, 7, 6)
        vm.updateUserProfile("Ana Paula", "Designer Mobile", fakeAvatar, false) {
            profileSavedCallback = true
        }
        advanceUntilIdle()
        assertTrue(profileSavedCallback)
        assertTrue(!vm.uiState.value.profileSaving)
        assertNull(vm.uiState.value.profileError)
        assertEquals("Ana Paula", vm.uiState.value.userName)
        assertEquals("Designer Mobile", vm.uiState.value.userBio)
        assertTrue(vm.uiState.value.userAvatar.photoBytes?.contentEquals(fakeAvatar) == true)

        // 4. Universal like on photo + forwarding to another chat
        val convBruno = repo.getOrCreateDirectConversation(repo.anaProfile, bruno).getOrThrow()
        val convCarla = repo.getOrCreateDirectConversation(repo.anaProfile, carla).getOrThrow()

        vm.openConversation(convBruno)
        advanceUntilIdle()
        vm.sendAttachment(
            com.novachat.data.AttachmentPayload(
                messageType = com.novachat.model.MessageType.IMAGE,
                caption = "Foto do projeto",
                mediaBytes = byteArrayOf(1, 2, 3, 4),
                mediaMime = "image/jpeg",
                mediaFileName = "projeto.jpg",
                mediaSizeBytes = 4L
            )
        )
        advanceUntilIdle()
        val sentImg = vm.uiState.value.activeChat!!.messages.first()
        vm.toggleLikeMessage(sentImg.id)
        advanceUntilIdle()
        val likedImg = vm.uiState.value.activeChat!!.messages.first()
        assertEquals("❤️", likedImg.reaction)
        assertTrue(likedImg.likedByMe)
        assertEquals(1, likedImg.reactionCount)

        // Forward image to Carla's conversation
        vm.forwardMessageToConversation(convCarla, likedImg)
        advanceUntilIdle()
        val carlaMsgs = repo.fetchMessagesForBackup(convCarla)
        assertEquals(1, carlaMsgs.size)
        assertEquals(com.novachat.model.MessageType.IMAGE, carlaMsgs.first().messageType)

        // 4b. Contextual mute options (anchored menu: Silenciar Para Sempre / Reativar som)
        vm.setConversationMuted(convBruno, true, "Conversa silenciada permanentemente")
        assertTrue(convBruno in vm.uiState.value.mutedChatIds)
        vm.setConversationMuted(convBruno, false, "Notificações reativadas")
        assertTrue(convBruno !in vm.uiState.value.mutedChatIds)

        // 4c. Status Studio: differentiated background + font/align/size/highlight + immediate visibility + delete
        vm.publishStatus(
            caption = "Novo visual do Status!",
            artKind = ArtKind.AURORA,
            fontStyle = com.novachat.model.StatusFontStyle.MANUSCRITA,
            textAlign = com.novachat.model.StatusTextAlign.RIGHT,
            textSize = com.novachat.model.StatusTextSize.LARGE,
            textHighlight = com.novachat.model.StatusTextHighlight.LIGHT_PILL
        )
        advanceUntilIdle()
        assertEquals(1, vm.uiState.value.stories.size)
        val st = vm.uiState.value.stories.first()
        assertEquals(ArtKind.AURORA, st.art)
        assertEquals(com.novachat.model.StatusFontStyle.MANUSCRITA, st.fontStyle)
        assertEquals(com.novachat.model.StatusTextAlign.RIGHT, st.textAlign)
        assertEquals(com.novachat.model.StatusTextSize.LARGE, st.textSize)
        assertEquals(com.novachat.model.StatusTextHighlight.LIGHT_PILL, st.textHighlight)
        assertTrue(st.isMine)
        vm.deleteStatus(st.id)
        advanceUntilIdle()
        assertEquals(0, vm.uiState.value.stories.size)

        // 5. Account deletion rejects wrong password and succeeds with right password
        var deletedCallback = false
        vm.deleteAccount("SenhaIncorreta") { deletedCallback = true }
        advanceUntilIdle()
        assertTrue(!deletedCallback)
        assertTrue(vm.uiState.value.isAuthenticated)

        vm.deleteAccount("SenhaForte123") { deletedCallback = true }
        advanceUntilIdle()
        assertTrue(deletedCallback)
        assertTrue(!vm.uiState.value.isAuthenticated)
    }

    @Test
    fun packOneReadReceiptsTypingEditPinArchiveAndBlockWorkEndToEnd() = runTest {
        val repo = FakeNovaRepository()
        // Create two peer contacts before Ana signs in
        val bruno = repo.signUp("Bruno Lima", "bruno_l", "bruno@novachat.dev", "NovaChat2026").getOrThrow()
        val carla = repo.signUp("Carla Dias", "carla_d", "carla@novachat.dev", "NovaChat2026").getOrThrow()
        repo.signOut()

        val vm = NovaChatViewModel(repo)
        vm.updateLoginEmail("ana@novachat.dev")
        vm.updateLoginPassword("SenhaForte123")
        vm.signIn {}
        advanceUntilIdle()

        // Open two conversations
        vm.findAndOpenChatByHandle("carla_d") {}
        advanceUntilIdle()
        val carlaConvId = vm.uiState.value.activeChatId

        vm.findAndOpenChatByHandle("bruno_l") {}
        advanceUntilIdle()
        val brunoConvId = vm.uiState.value.activeChatId

        // 1. Send message -> initially unread (single check ✓)
        vm.updateComposerText("Primeira versão")
        vm.sendMessage()
        advanceUntilIdle()
        val sentMsg = vm.uiState.value.activeChat!!.messages.first()
        assertFalse(sentMsg.isRead)
        assertFalse(sentMsg.isEdited)

        // Peer reads conversation -> double check ✓✓ becomes true
        repo.markConversationReadRemote(brunoConvId, bruno.uid, sentMsg.createdAtMs + 100L)
        advanceUntilIdle()
        assertTrue(vm.uiState.value.activeChat!!.messages.first().isRead)
        assertTrue(vm.uiState.value.activeChat!!.lastFromMeRead)

        // 2. Typing indicator from peer appears in real time
        repo.setTypingStatus(brunoConvId, bruno.uid, true)
        advanceUntilIdle()
        assertTrue(vm.uiState.value.activeChat!!.typing)
        assertEquals("digitando...", vm.uiState.value.activeChat!!.typingLabel)

        repo.setTypingStatus(brunoConvId, bruno.uid, false)
        advanceUntilIdle()
        assertFalse(vm.uiState.value.activeChat!!.typing)

        // 3. Edit own message -> text updates and isEdited == true
        vm.startEditMessage(vm.uiState.value.activeChat!!.messages.first())
        assertTrue(vm.uiState.value.isEditingMessage)
        vm.updateComposerText("Versão editada com sucesso")
        vm.sendMessage()
        advanceUntilIdle()
        val editedMsg = vm.uiState.value.activeChat!!.messages.first()
        assertEquals("Versão editada com sucesso", editedMsg.text)
        assertTrue(editedMsg.isEdited)
        assertFalse(vm.uiState.value.isEditingMessage)

        // 4. Pin and unpin message
        vm.togglePinMessage(editedMsg)
        advanceUntilIdle()
        assertEquals(editedMsg.id, vm.uiState.value.activeChat!!.pinnedMessageId)
        assertEquals("Versão editada com sucesso", vm.uiState.value.activeChat!!.pinnedMessageText)

        vm.unpinActiveConversationMessage()
        advanceUntilIdle()
        assertNull(vm.uiState.value.activeChat!!.pinnedMessageId)

        // 5. Pin conversation (moves to top) & archive conversation
        vm.togglePinChat(carlaConvId)
        advanceUntilIdle()
        assertEquals(carlaConvId, vm.uiState.value.chats.first().id)
        assertTrue(vm.uiState.value.chats.first().isPinned)

        vm.toggleArchiveChat(carlaConvId)
        advanceUntilIdle()
        assertEquals(1, vm.uiState.value.archivedChatsCount)
        assertFalse(vm.uiState.value.pinnedChatIds.contains(carlaConvId))

        // 6. Block user -> blocks sending messages and starting calls
        vm.toggleBlockUser(bruno.uid, bruno.displayName)
        advanceUntilIdle()
        assertTrue(vm.uiState.value.isActiveDirectChatBlocked)

        val countBeforeBlockedSend = vm.uiState.value.activeMessages.size
        vm.updateComposerText("Não deveria enviar")
        vm.sendMessage()
        advanceUntilIdle()
        assertEquals(countBeforeBlockedSend, vm.uiState.value.activeMessages.size)

        vm.startCallWithUser(bruno.uid, bruno.displayName, vm.uiState.value.activeChat!!.avatar, CallMediaType.VOICE)
        advanceUntilIdle()
        assertNull(vm.uiState.value.activeCall)

        // Unblock user -> sending works again
        vm.toggleBlockUser(bruno.uid, bruno.displayName)
        advanceUntilIdle()
        assertFalse(vm.uiState.value.isActiveDirectChatBlocked)
        vm.updateComposerText("Desbloqueado e funcionando!")
        vm.sendMessage()
        advanceUntilIdle()
        assertEquals(countBeforeBlockedSend + 1, vm.uiState.value.activeMessages.size)
        assertEquals(carla.uid, vm.uiState.value.allUsers.first { it.uid == carla.uid }.uid)
    }

    @Test
    fun packTwoMediaStatusViewersAndGroupManagementWorkEndToEnd() = runTest {
        val repo = FakeNovaRepository()
        val bruno = repo.signUp("Bruno Lima", "bruno_l", "bruno@novachat.dev", "NovaChat2026").getOrThrow()
        val carla = repo.signUp("Carla Dias", "carla_d", "carla@novachat.dev", "NovaChat2026").getOrThrow()
        val diego = repo.signUp("Diego Alves", "diego_a", "diego@novachat.dev", "NovaChat2026").getOrThrow()
        repo.signOut()

        val vm = NovaChatViewModel(repo)
        vm.updateLoginEmail("ana@novachat.dev")
        vm.updateLoginPassword("SenhaForte123")
        vm.signIn {}
        advanceUntilIdle()

        // 1. Publish photo status and video status
        val photoBytes = byteArrayOf(10, 20, 30, 40)
        vm.publishStatus(
            caption = "Foto do pôr do sol",
            artKind = ArtKind.STUDIO,
            mediaType = com.novachat.model.StatusMediaType.IMAGE,
            mediaBytes = photoBytes,
            mediaMime = "image/jpeg"
        )
        advanceUntilIdle()

        val videoBytes = byteArrayOf(1, 2, 3, 4, 5, 6)
        val thumbBytes = byteArrayOf(7, 8, 9)
        vm.publishStatus(
            caption = "Clipe curto",
            artKind = ArtKind.AURORA,
            mediaType = com.novachat.model.StatusMediaType.VIDEO,
            mediaBytes = videoBytes,
            mediaThumbBytes = thumbBytes,
            mediaMime = "video/mp4",
            mediaDurationMs = 12_000L
        )
        advanceUntilIdle()
        assertEquals(2, vm.uiState.value.stories.size)
        val videoStory = vm.uiState.value.stories.first { it.mediaType == com.novachat.model.StatusMediaType.VIDEO }
        val photoStory = vm.uiState.value.stories.first { it.mediaType == com.novachat.model.StatusMediaType.IMAGE }
        assertTrue(photoStory.mediaBytes?.contentEquals(photoBytes) == true)
        assertEquals(12_000L, videoStory.mediaDurationMs)

        // 2. Peer views Ana's photo status -> viewers list updates
        repo.markStatusViewed(photoStory.id, bruno.uid, bruno.displayName)
        advanceUntilIdle()
        val refreshedPhoto = vm.uiState.value.stories.first { it.id == photoStory.id }
        assertEquals(1, refreshedPhoto.viewers.size)
        assertEquals(bruno.uid, refreshedPhoto.viewers.first().uid)
        assertEquals("Bruno Lima", refreshedPhoto.viewers.first().name)

        // 3. Peer publishes a status -> Ana opens it (marks viewed) & sends quick reaction reply
        val brunoStatus = repo.publishStatus(
            me = bruno,
            caption = "Status do Bruno",
            artKind = ArtKind.AURORA
        ).getOrThrow()
        advanceUntilIdle()
        val brunoIdx = vm.uiState.value.stories.indexOfFirst { it.id == brunoStatus.id }
        assertTrue(brunoIdx >= 0)
        vm.openStory(brunoIdx)
        advanceUntilIdle()
        val openedBrunoStatus = vm.uiState.value.stories.first { it.id == brunoStatus.id }
        assertTrue(openedBrunoStatus.viewers.any { it.uid == repo.anaProfile.uid })

        vm.sendStoryReply("🔥")
        advanceUntilIdle()
        val directId = AuthValidator.directConversationId(repo.anaProfile.uid, bruno.uid)
        assertTrue(repo.fetchMessagesForBackup(directId).any { it.text.contains("🔥") })

        // 4. Create group, edit name/description/photo, add member by @handle, promote/demote admin, remove member
        var groupCreated = false
        vm.createGroup("Time Alpha", "Sprint inicial", setOf(bruno.uid)) {
            groupCreated = true
        }
        advanceUntilIdle()
        assertTrue(groupCreated)
        val createdGroupId = vm.uiState.value.activeChatId
        assertTrue(createdGroupId.startsWith("grp_"))
        vm.openGroup(createdGroupId)
        assertTrue(vm.uiState.value.activeGroup?.isMeAdmin == true)

        var editDone = false
        val groupPhoto = byteArrayOf(55, 66, 77)
        vm.updateGroupInfo(createdGroupId, "Time Alpha Pro", "Nova descrição", groupPhoto, false) {
            editDone = true
        }
        advanceUntilIdle()
        assertTrue(editDone)
        assertEquals("Time Alpha Pro", vm.uiState.value.activeGroup?.name)
        assertEquals("Nova descrição", vm.uiState.value.activeGroup?.description)
        assertTrue(vm.uiState.value.activeGroup?.avatar?.photoBytes?.contentEquals(groupPhoto) == true)

        var addedDone = false
        vm.addMembersToGroup(createdGroupId, setOf(carla.uid), "@diego_a") { addedDone = true }
        advanceUntilIdle()
        assertTrue(addedDone)
        assertEquals(4, vm.uiState.value.activeGroup?.members?.size)

        // Promote Bruno to admin (currentlyAdmin = false), then demote Bruno (currentlyAdmin = true)
        vm.toggleMemberAdmin(createdGroupId, bruno.uid, bruno.displayName, currentlyAdmin = false)
        advanceUntilIdle()
        assertTrue(vm.uiState.value.activeGroup?.members?.first { it.id == bruno.uid }?.isAdmin == true)

        vm.toggleMemberAdmin(createdGroupId, bruno.uid, bruno.displayName, currentlyAdmin = true)
        advanceUntilIdle()
        assertFalse(vm.uiState.value.activeGroup?.members?.first { it.id == bruno.uid }?.isAdmin == true)

        // Remove Diego
        vm.removeMemberFromGroup(createdGroupId, diego.uid, diego.displayName)
        advanceUntilIdle()
        assertEquals(3, vm.uiState.value.activeGroup?.members?.size)
        assertFalse(vm.uiState.value.activeGroup?.members?.any { it.id == diego.uid } == true)

        // 5. Ana (sole remaining admin) leaves group -> next member is auto-promoted, Ana no longer sees group
        var leftGroup = false
        vm.leaveGroup(createdGroupId) { leftGroup = true }
        advanceUntilIdle()
        assertTrue(leftGroup)
        assertFalse(vm.uiState.value.chats.any { it.id == createdGroupId })
        val rawGroupAfterLeave = repo.findConversationRaw(createdGroupId)
        assertNotNull(rawGroupAfterLeave)
        assertTrue(rawGroupAfterLeave!!.adminIds.isNotEmpty())
        assertFalse(repo.anaProfile.uid in rawGroupAfterLeave.participantIds)

        // 6. Ana rejoins the group via invite link
        var rejoined = false
        vm.joinGroupByInvite("https://novachat.app/g/$createdGroupId") { rejoined = true }
        advanceUntilIdle()
        assertTrue(rejoined)
        assertEquals(createdGroupId, vm.uiState.value.activeChatId)
        assertTrue(vm.uiState.value.chats.any { it.id == createdGroupId })
    }

    @Test
    fun packThreeAppLockPrivacyAndDisappearingMessagesWorkEndToEnd() = runTest {
        // 1. Cryptographic PIN hashing (PBKDF2-HMAC-SHA256 + unique salt) & format validation
        assertFalse(com.novachat.security.NovaAppLockManager.isValidPinFormat("123"))
        assertFalse(com.novachat.security.NovaAppLockManager.isValidPinFormat("12a4"))
        assertTrue(com.novachat.security.NovaAppLockManager.isValidPinFormat("2580"))
        val digestA = com.novachat.security.NovaAppLockManager.hashPin("2580")
        val digestB = com.novachat.security.NovaAppLockManager.hashPin("2580")
        assertTrue(digestA.saltBase64 != digestB.saltBase64)
        assertTrue(com.novachat.security.NovaAppLockManager.verifyPin("2580", digestA.hashBase64, digestA.saltBase64))
        assertFalse(com.novachat.security.NovaAppLockManager.verifyPin("0000", digestA.hashBase64, digestA.saltBase64))

        val repo = FakeNovaRepository()
        val bruno = repo.signUp("Bruno Lima", "bruno_l", "bruno@novachat.dev", "NovaChat2026").getOrThrow()
        repo.signOut()

        val vm = NovaChatViewModel(repo)
        vm.updateLoginEmail("ana@novachat.dev")
        vm.updateLoginPassword("SenhaForte123")
        vm.signIn {}
        advanceUntilIdle()

        // 2. App Lock enable, validation, auto-lock timeout, anti-brute-force lockout, PIN & biometric unlock, disable
        var lockEnabledDone = false
        vm.enableAppLock("12", "12", true, com.novachat.model.AppLockTimeout.ONE_MIN) { lockEnabledDone = true }
        assertFalse(lockEnabledDone)
        assertNotNull(vm.uiState.value.appLockError)

        vm.enableAppLock("2580", "2581", true, com.novachat.model.AppLockTimeout.ONE_MIN) { lockEnabledDone = true }
        assertFalse(lockEnabledDone)

        vm.enableAppLock("2580", "2580", true, com.novachat.model.AppLockTimeout.ONE_MIN) { lockEnabledDone = true }
        assertTrue(lockEnabledDone)
        assertTrue(vm.uiState.value.appLockEnabled)
        assertFalse(vm.uiState.value.isAppLocked)

        // Short background (< 60s) should NOT lock; >= 60s MUST lock
        vm.onAppBackgrounded(nowMs = 10_000L)
        vm.onAppForegrounded(nowMs = 40_000L)
        assertFalse(vm.uiState.value.isAppLocked)

        vm.onAppBackgrounded(nowMs = 10_000L)
        vm.onAppForegrounded(nowMs = 75_000L)
        assertTrue(vm.uiState.value.isAppLocked)

        // 5 failed PIN attempts trigger 30s lockout
        repeat(5) {
            assertFalse(vm.unlockWithPin("9999", nowMs = 100_000L))
        }
        assertTrue(vm.uiState.value.appLockLockedUntilMs > 100_000L)
        // Even correct PIN is rejected during cooldown
        assertFalse(vm.unlockWithPin("2580", nowMs = 110_000L))
        // After cooldown, correct PIN unlocks cleanly
        assertTrue(vm.unlockWithPin("2580", nowMs = 140_000L))
        assertFalse(vm.uiState.value.isAppLocked)

        // Manual lock + biometric unlock + disable requires correct PIN
        vm.lockAppNow()
        assertTrue(vm.uiState.value.isAppLocked)
        vm.unlockWithBiometricSuccess()
        assertFalse(vm.uiState.value.isAppLocked)

        var disabled = false
        vm.disableAppLock("1111") { disabled = true }
        assertFalse(disabled)
        assertTrue(vm.uiState.value.appLockEnabled)

        vm.disableAppLock("2580") { disabled = true }
        assertTrue(disabled)
        assertFalse(vm.uiState.value.appLockEnabled)

        // 3. Privacy Controls (read receipts, typing indicator, online status, avatar visibility, screenshot block, blocked list)
        vm.findAndOpenChatByHandle("bruno_l") {}
        advanceUntilIdle()
        val convId = vm.uiState.value.activeChatId

        vm.setSendReadReceipts(false)
        vm.setShowTypingIndicator(false)
        vm.setShowOnlineStatus(false)
        vm.setAvatarVisibility(com.novachat.model.AvatarVisibility.NOBODY)
        vm.setBlockScreenshots(true)
        advanceUntilIdle()

        assertFalse(vm.uiState.value.sendReadReceipts)
        assertFalse(vm.uiState.value.showTypingIndicator)
        assertFalse(vm.uiState.value.showOnlineStatus)
        assertEquals(com.novachat.model.AvatarVisibility.NOBODY, vm.uiState.value.avatarVisibility)
        assertTrue(vm.uiState.value.blockScreenshots)
        assertFalse(vm.uiState.value.activeChat!!.online)

        // Typing is suppressed when showTypingIndicator == false
        vm.updateComposerText("Digitando em sigilo")
        advanceUntilIdle()
        assertEquals(0L, repo.findConversationRaw(convId)?.typingBy?.get(repo.anaProfile.uid) ?: 0L)

        // Read checkmarks hidden when sendReadReceipts == false
        vm.sendMessage()
        advanceUntilIdle()
        val sentMsg = vm.uiState.value.activeChat!!.messages.last()
        repo.markConversationReadRemote(convId, bruno.uid, sentMsg.createdAtMs + 500L)
        advanceUntilIdle()
        assertFalse(vm.uiState.value.activeChat!!.messages.last().isRead)

        // Blocked contacts list exposes blocked peer for 1-tap unblock
        vm.toggleBlockUser(bruno.uid, bruno.displayName)
        advanceUntilIdle()
        assertEquals(1, vm.uiState.value.blockedContacts.size)
        assertEquals(bruno.uid, vm.uiState.value.blockedContacts.first().id)
        vm.toggleBlockUser(bruno.uid, bruno.displayName)
        advanceUntilIdle()
        assertTrue(vm.uiState.value.blockedContacts.isEmpty())

        // 4. Disappearing Messages: timer stamps expiresAt and hides already-expired messages
        vm.setDisappearingTimer(convId, com.novachat.model.DisappearingTimer.HOURS_24)
        advanceUntilIdle()
        assertEquals(86_400L, vm.uiState.value.activeChat!!.disappearingSeconds)

        vm.updateComposerText("Mensagem que some em 24h")
        vm.sendMessage()
        advanceUntilIdle()
        val disappearingMsg = vm.uiState.value.activeChat!!.messages.last()
        assertTrue(disappearingMsg.isDisappearing)
        assertTrue(disappearingMsg.expiresAtMs > System.currentTimeMillis())

        // Simulate an already-expired message in the same conversation -> must be filtered out of activeChat.messages
        val visibleBefore = vm.uiState.value.activeChat!!.messages.size
        repo.insertExpiredMessage(convId, bruno, "Mensagem antiga expirada", expiresAtMs = System.currentTimeMillis() - 5_000L)
        advanceUntilIdle()
        assertEquals(visibleBefore, vm.uiState.value.activeChat!!.messages.size)
        assertFalse(vm.uiState.value.activeChat!!.messages.any { it.text == "Mensagem antiga expirada" })
    }

    @Test
    fun packFourPollsStarredMessagesAndAutoDraftsWorkEndToEnd() = runTest {
        val repo = FakeNovaRepository()
        val bruno = repo.signUp("Bruno Lima", "bruno_l", "bruno@novachat.dev", "NovaChat2026").getOrThrow()
        val carla = repo.signUp("Carla Dias", "carla_d", "carla@novachat.dev", "NovaChat2026").getOrThrow()
        repo.signOut()

        val vm = NovaChatViewModel(repo)
        vm.updateLoginEmail("ana@novachat.dev")
        vm.updateLoginPassword("SenhaForte123")
        vm.signIn {}
        advanceUntilIdle()

        vm.findAndOpenChatByHandle("carla_d") {}
        advanceUntilIdle()
        val carlaConvId = vm.uiState.value.activeChatId

        vm.findAndOpenChatByHandle("bruno_l") {}
        advanceUntilIdle()
        val brunoConvId = vm.uiState.value.activeChatId

        // 1. Single-choice poll: create, vote, switch vote, peer vote
        var pollSent = false
        vm.sendPoll("Qual dia da reunião?", listOf("Segunda", "Quarta", "Sexta"), allowMultiple = false) {
            pollSent = true
        }
        advanceUntilIdle()
        assertTrue(pollSent)
        val singlePoll = vm.uiState.value.activeChat!!.messages.last()
        assertEquals(com.novachat.model.MessageType.POLL, singlePoll.type)
        assertEquals(3, singlePoll.pollOptions.size)
        assertEquals(0, singlePoll.pollTotalVotes)

        vm.votePoll(singlePoll.id, optionIndex = 0, allowMultiple = false)
        advanceUntilIdle()
        val afterAnaVote = vm.uiState.value.activeChat!!.messages.last()
        assertEquals(1, afterAnaVote.pollTotalVotes)
        assertTrue(afterAnaVote.pollOptions[0].votedByMe)
        assertEquals(1, afterAnaVote.pollOptions[0].voteCount)

        // Switching vote in single-choice removes previous selection
        vm.votePoll(singlePoll.id, optionIndex = 2, allowMultiple = false)
        advanceUntilIdle()
        val afterSwitch = vm.uiState.value.activeChat!!.messages.last()
        assertFalse(afterSwitch.pollOptions[0].votedByMe)
        assertTrue(afterSwitch.pollOptions[2].votedByMe)

        // Peer votes on option 0 -> 2 voters total, 50%/50%
        repo.votePoll(brunoConvId, singlePoll.id, bruno.uid, optionIndex = 0, allowMultiple = false)
        advanceUntilIdle()
        val afterPeerVote = vm.uiState.value.activeChat!!.messages.last()
        assertEquals(2, afterPeerVote.pollTotalVotes)
        assertEquals(0.5f, afterPeerVote.pollOptions[0].fraction, 0.01f)
        assertEquals(0.5f, afterPeerVote.pollOptions[2].fraction, 0.01f)

        // 2. Multi-choice poll allows selecting 2 options simultaneously
        vm.sendPoll("Quais recursos você mais gostou?", listOf("Enquetes", "Favoritas", "Rascunhos"), allowMultiple = true)
        advanceUntilIdle()
        val multiPoll = vm.uiState.value.activeChat!!.messages.last()
        vm.votePoll(multiPoll.id, optionIndex = 0, allowMultiple = true)
        vm.votePoll(multiPoll.id, optionIndex = 1, allowMultiple = true)
        advanceUntilIdle()
        val afterMulti = vm.uiState.value.activeChat!!.messages.last()
        assertTrue(afterMulti.pollOptions[0].votedByMe)
        assertTrue(afterMulti.pollOptions[1].votedByMe)
        assertFalse(afterMulti.pollOptions[2].votedByMe)

        // 3. Star and unstar messages
        vm.toggleStarMessage(afterMulti)
        assertEquals(1, vm.uiState.value.starredMessages.size)
        assertTrue(vm.uiState.value.activeChat!!.messages.last().isStarred)

        vm.unstarMessage(afterMulti.id)
        assertTrue(vm.uiState.value.starredMessages.isEmpty())
        assertFalse(vm.uiState.value.activeChat!!.messages.last().isStarred)

        // 4. Auto-drafts saved per chat, shown in chat list, restored on return, cleared on send
        vm.updateComposerText("Rascunho importante pro Bruno")
        assertEquals("Rascunho importante pro Bruno", vm.uiState.value.chats.first { it.id == brunoConvId }.draftText)

        vm.openConversation(carlaConvId)
        advanceUntilIdle()
        assertEquals("", vm.uiState.value.composerText)
        assertEquals("Rascunho importante pro Bruno", vm.uiState.value.chats.first { it.id == brunoConvId }.draftText)

        vm.openConversation(brunoConvId)
        advanceUntilIdle()
        assertEquals("Rascunho importante pro Bruno", vm.uiState.value.composerText)

        vm.sendMessage()
        advanceUntilIdle()
        assertNull(vm.uiState.value.chats.first { it.id == brunoConvId }.draftText)
        assertEquals(carla.uid, vm.uiState.value.allUsers.first { it.uid == carla.uid }.uid)
    }

    @Test
    fun statusBatchPostingEnforcesFifteenLimitAndOneMinuteVideoCap() = runTest {
        val repo = FakeNovaRepository()
        val vm = NovaChatViewModel(repo)
        vm.updateLoginEmail("ana@novachat.dev")
        vm.updateLoginPassword("SenhaForte123")
        vm.signIn {}
        advanceUntilIdle()

        // 1. Rejects batch with 16 photos (> 15 max)
        val sixteenPhotos = (1..16).map { idx ->
            com.novachat.model.StatusDraftItem(
                mediaType = com.novachat.model.StatusMediaType.IMAGE,
                caption = "Foto $idx",
                mediaBytes = byteArrayOf(idx.toByte(), 2, 3),
                mediaMime = "image/jpeg"
            )
        }
        vm.publishStatusBatch(sixteenPhotos)
        advanceUntilIdle()
        assertTrue(vm.uiState.value.statusError?.contains("15") == true)
        assertEquals(0, vm.uiState.value.stories.size)

        // 2. Rejects video longer than 1 minute (65s) in batch
        val longVideoBatch = listOf(
            com.novachat.model.StatusDraftItem(
                mediaType = com.novachat.model.StatusMediaType.VIDEO,
                caption = "Vídeo longo demais",
                mediaBytes = byteArrayOf(9, 8, 7),
                mediaThumbBytes = byteArrayOf(1, 2),
                mediaMime = "video/mp4",
                mediaDurationMs = 65_000L
            )
        )
        vm.publishStatusBatch(longVideoBatch)
        advanceUntilIdle()
        assertTrue(vm.uiState.value.statusError?.contains("1 minuto") == true)
        assertEquals(0, vm.uiState.value.stories.size)

        // 3. Accepts 1 single photo post
        val singlePhoto = listOf(
            com.novachat.model.StatusDraftItem(
                mediaType = com.novachat.model.StatusMediaType.IMAGE,
                caption = "Foto única",
                mediaBytes = byteArrayOf(7, 8, 9),
                mediaMime = "image/jpeg"
            )
        )
        vm.publishStatusBatch(singlePhoto)
        advanceUntilIdle()
        assertNull(vm.uiState.value.statusError)
        assertEquals(1, vm.uiState.value.stories.size)

        // 4. Accepts mixed batch of 14 photos + exact 1-minute (60s) video = 15 items
        val validBatch = (1..14).map { idx ->
            com.novachat.model.StatusDraftItem(
                mediaType = com.novachat.model.StatusMediaType.IMAGE,
                caption = "Slide $idx",
                mediaBytes = byteArrayOf(idx.toByte(), 4, 5),
                mediaMime = "image/jpeg"
            )
        } + com.novachat.model.StatusDraftItem(
            mediaType = com.novachat.model.StatusMediaType.VIDEO,
            caption = "Vídeo 1:00",
            mediaBytes = byteArrayOf(1, 2, 3, 4),
            mediaThumbBytes = byteArrayOf(5, 6),
            mediaMime = "video/mp4",
            mediaDurationMs = 60_000L
        )
        vm.publishStatusBatch(validBatch)
        advanceUntilIdle()
        assertNull(vm.uiState.value.statusError)
        assertFalse(vm.uiState.value.statusPublishing)
        assertEquals(16, vm.uiState.value.stories.size)
        assertEquals(15, vm.uiState.value.stories.count { it.mediaType == com.novachat.model.StatusMediaType.IMAGE })
        assertEquals(1, vm.uiState.value.stories.count { it.mediaType == com.novachat.model.StatusMediaType.VIDEO })
    }

    @Test
    fun incomingMessageAlertTriggersOnlyForOtherUsersAndRespectsMuteAndBlock() = runTest {
        val repo = FakeNovaRepository()
        val bruno = repo.signUp("Bruno Lima", "bruno_l", "bruno@novachat.dev", "NovaChat2026").getOrThrow()
        repo.signUp("Carla Dias", "carla_d", "carla@novachat.dev", "NovaChat2026").getOrThrow()
        repo.signOut()

        val vm = NovaChatViewModel(repo)
        vm.updateLoginEmail("ana@novachat.dev")
        vm.updateLoginPassword("SenhaForte123")
        vm.signIn {}
        advanceUntilIdle()

        vm.findAndOpenChatByHandle("bruno_l") {}
        advanceUntilIdle()
        val convId = vm.uiState.value.activeChatId
        assertTrue(convId.isNotBlank())

        // Switch away from Bruno's chat so incoming messages from Bruno should alert Ana
        vm.findAndOpenChatByHandle("carla_d") {}
        advanceUntilIdle()

        // 1. Incoming message from another user triggers alert
        repo.simulateIncomingConversationMessage(convId, bruno.uid, "Oi Ana, tudo bem?")
        runCurrent()
        val alert = vm.uiState.value.incomingBanner
        assertNotNull(alert)
        assertEquals(convId, alert?.conversationId)
        assertEquals("Oi Ana, tudo bem?", alert?.preview)

        // Clear banner
        vm.dismissIncomingBanner()
        assertNull(vm.uiState.value.incomingBanner)

        // 2. Message sent by self does NOT trigger incoming alert
        repo.simulateIncomingConversationMessage(convId, repo.anaProfile.uid, "Minha própria mensagem")
        runCurrent()
        assertNull(vm.uiState.value.incomingBanner)

        // 3. Muted conversation does NOT trigger incoming alert
        vm.setConversationMuted(convId, muted = true, summary = "Silenciada")
        runCurrent()
        repo.simulateIncomingConversationMessage(convId, bruno.uid, "Mensagem silenciada")
        runCurrent()
        assertNull(vm.uiState.value.incomingBanner)

        // 4. Unmute + Block user -> blocked user does NOT trigger incoming alert
        vm.setConversationMuted(convId, muted = false, summary = "Ativada")
        vm.toggleBlockUser(bruno.uid, bruno.displayName)
        runCurrent()
        repo.simulateIncomingConversationMessage(convId, bruno.uid, "Mensagem de bloqueado")
        runCurrent()
        assertNull(vm.uiState.value.incomingBanner)
    }
}

private class FakeNovaRepository : NovaRepository {
    val anaProfile = UserProfile(
        uid = "uid_ana",
        displayName = "Ana Souza",
        handle = "ana_souza",
        email = "ana@novachat.dev",
        bio = "Product Designer",
        presence = UserPresence.ONLINE,
        avatarStartHex = 0xFF4F5BFF,
        avatarEndHex = 0xFF818CF8,
        createdAt = 1_000L,
        lastSeenAt = 1_000L
    )

    private val passwords = mutableMapOf("ana@novachat.dev" to "SenhaForte123")
    private val usersFlow = MutableStateFlow(listOf(anaProfile))
    private val convsFlow = MutableStateFlow<List<ConversationRecord>>(emptyList())
    private val msgsFlow = MutableStateFlow<Map<String, List<MessageRecord>>>(emptyMap())
    private val statusesFlow = MutableStateFlow<List<StatusRecord>>(emptyList())
    private val callsFlow = MutableStateFlow<List<CallHistoryRecord>>(emptyList())
    private val signalsFlow = MutableStateFlow<List<com.novachat.data.CallSignalRecord>>(emptyList())
    private var session: AuthSession? = null

    fun simulateIncomingConversationMessage(convId: String, senderUid: String, text: String) {
        convsFlow.value = convsFlow.value.map { c ->
            if (c.id == convId) {
                c.copy(
                    lastMessageText = text,
                    lastMessageSenderId = senderUid,
                    lastMessageAt = maxOf(c.lastMessageAt + 1_000L, System.currentTimeMillis() + 5_000L)
                )
            } else c
        }
    }

    override fun currentSession(): AuthSession? = session

    override suspend fun signIn(email: String, password: String): Result<UserProfile> {
        val norm = AuthValidator.normalizeEmail(email)
        if (passwords[norm] != password) return Result.failure(IllegalStateException("E-mail ou senha incorretos."))
        val user = usersFlow.value.first { it.email == norm }
        session = AuthSession(user.uid, user.email, true)
        return Result.success(user)
    }

    override suspend fun signUp(displayName: String, handle: String, email: String, password: String): Result<UserProfile> {
        val normEmail = AuthValidator.normalizeEmail(email)
        val normHandle = AuthValidator.sanitizeHandle(handle)
        if (usersFlow.value.any { it.handle == normHandle }) {
            return Result.failure(IllegalStateException("Este @usuario já está em uso."))
        }
        if (passwords.containsKey(normEmail)) {
            return Result.failure(IllegalStateException("Este e-mail já está cadastrado."))
        }
        val profile = UserProfile(
            uid = "uid_${usersFlow.value.size + 1}",
            displayName = displayName.trim(),
            handle = normHandle,
            email = normEmail,
            bio = "Conectado no NovaChat",
            presence = UserPresence.ONLINE,
            avatarStartHex = 0xFF3B47E0,
            avatarEndHex = 0xFF6366F1,
            createdAt = 2_000L,
            lastSeenAt = 2_000L
        )
        passwords[normEmail] = password
        usersFlow.value = usersFlow.value + profile
        session = AuthSession(profile.uid, profile.email, false)
        return Result.success(profile)
    }

    override suspend fun sendPasswordReset(email: String): Result<Unit> = Result.success(Unit)
    override suspend fun resendEmailVerification(): Result<Unit> = Result.success(Unit)
    override suspend fun reloadEmailVerified(): Result<Boolean> = Result.success(session?.isEmailVerified == true)
    override fun signOut() { session = null }

    override suspend fun deleteAccount(password: String): Result<Unit> {
        val active = session ?: return Result.failure(IllegalStateException("Sessão expirada."))
        if (passwords[active.email] != password) {
            return Result.failure(IllegalStateException("Senha incorreta."))
        }
        passwords.remove(active.email)
        usersFlow.value = usersFlow.value.filterNot { it.uid == active.uid }
        session = null
        return Result.success(Unit)
    }

    override fun observeCurrentUser(uid: String): Flow<UserProfile?> = usersFlow.map { l -> l.firstOrNull { it.uid == uid } }
    override fun observeAllUsers(): Flow<List<UserProfile>> = usersFlow
    override suspend fun fetchUsersByIds(uids: Set<String>): List<UserProfile> =
        usersFlow.value.filter { it.uid in uids }
    override suspend fun findUserByHandle(handle: String): Result<UserProfile?> =
        Result.success(usersFlow.value.firstOrNull { it.handle == handle })

    override suspend fun updatePresence(uid: String, presence: UserPresence): Result<Unit> {
        usersFlow.value = usersFlow.value.map { if (it.uid == uid) it.copy(presence = presence) else it }
        return Result.success(Unit)
    }

    override suspend fun updateProfile(
        uid: String,
        displayName: String,
        bio: String,
        avatarPhotoBytes: ByteArray?,
        removeAvatar: Boolean
    ): Result<Unit> {
        usersFlow.value = usersFlow.value.map { u ->
            if (u.uid != uid) u else u.copy(
                displayName = displayName,
                bio = bio,
                avatarPhotoBytes = when {
                    removeAvatar -> null
                    avatarPhotoBytes != null -> avatarPhotoBytes
                    else -> u.avatarPhotoBytes
                }
            )
        }
        return Result.success(Unit)
    }

    override suspend fun updateBlockedUsers(uid: String, blockedUids: Set<String>): Result<Unit> {
        usersFlow.value = usersFlow.value.map { u ->
            if (u.uid != uid) u else u.copy(blockedUids = blockedUids)
        }
        return Result.success(Unit)
    }

    override suspend fun updatePrivacySettings(
        uid: String,
        hideOnlineStatus: Boolean,
        hideReadReceipts: Boolean,
        avatarVisibility: com.novachat.model.AvatarVisibility
    ): Result<Unit> {
        usersFlow.value = usersFlow.value.map { u ->
            if (u.uid != uid) u else u.copy(
                hideOnlineStatus = hideOnlineStatus,
                hideReadReceipts = hideReadReceipts,
                avatarVisibility = avatarVisibility
            )
        }
        return Result.success(Unit)
    }

    override fun observeConversations(uid: String): Flow<List<ConversationRecord>> =
        convsFlow.map { list -> list.filter { uid in it.participantIds } }

    override suspend fun getOrCreateDirectConversation(me: UserProfile, other: UserProfile): Result<String> {
        val id = AuthValidator.directConversationId(me.uid, other.uid)
        if (convsFlow.value.none { it.id == id }) {
            convsFlow.value = convsFlow.value + ConversationRecord(
                id = id, type = "DIRECT", title = "", description = "",
                participantIds = listOf(me.uid, other.uid).sorted(),
                adminIds = emptyList(),
                participantNames = mapOf(me.uid to me.displayName, other.uid to other.displayName),
                participantHandles = mapOf(me.uid to me.handle, other.uid to other.handle),
                lastMessageText = "", lastMessageSenderId = me.uid, lastMessageAt = 3_000L, createdAt = 3_000L
            )
        }
        return Result.success(id)
    }

    override suspend fun createGroupConversation(me: UserProfile, title: String, description: String, members: List<UserProfile>): Result<String> {
        val all = (listOf(me) + members).distinctBy { it.uid }
        val id = "grp_${convsFlow.value.size + 1}"
        convsFlow.value = convsFlow.value + ConversationRecord(
            id = id, type = "GROUP", title = title, description = description,
            participantIds = all.map { it.uid }, adminIds = listOf(me.uid),
            participantNames = all.associate { it.uid to it.displayName },
            participantHandles = all.associate { it.uid to it.handle },
            lastMessageText = "Grupo criado", lastMessageSenderId = me.uid, lastMessageAt = 4_000L, createdAt = 4_000L
        )
        return Result.success(id)
    }

    fun findConversationRaw(conversationId: String): ConversationRecord? =
        convsFlow.value.firstOrNull { it.id == conversationId }

    override suspend fun updateGroupInfo(
        groupId: String,
        title: String,
        description: String,
        avatarPhotoBytes: ByteArray?,
        removeAvatar: Boolean
    ): Result<Unit> {
        convsFlow.value = convsFlow.value.map { c ->
            if (c.id != groupId) c else c.copy(
                title = title.trim(),
                description = description.trim(),
                avatarPhotoBytes = when {
                    removeAvatar -> null
                    avatarPhotoBytes != null -> avatarPhotoBytes
                    else -> c.avatarPhotoBytes
                }
            )
        }
        return Result.success(Unit)
    }

    override suspend fun addGroupMembers(
        groupId: String,
        actorName: String,
        newMembers: List<UserProfile>
    ): Result<Unit> {
        convsFlow.value = convsFlow.value.map { c ->
            if (c.id != groupId) c else {
                val ids = (c.participantIds + newMembers.map { it.uid }).distinct()
                val names = c.participantNames.toMutableMap().apply {
                    newMembers.forEach { put(it.uid, it.displayName) }
                }
                val handles = c.participantHandles.toMutableMap().apply {
                    newMembers.forEach { put(it.uid, it.handle) }
                }
                c.copy(
                    participantIds = ids,
                    participantNames = names,
                    participantHandles = handles,
                    lastMessageText = "$actorName adicionou ${newMembers.size} membro(s)"
                )
            }
        }
        return Result.success(Unit)
    }

    override suspend fun removeGroupMember(
        groupId: String,
        targetUid: String,
        targetName: String
    ): Result<Unit> {
        convsFlow.value = convsFlow.value.map { c ->
            if (c.id != groupId) c else {
                val nextIds = c.participantIds.filterNot { it == targetUid }
                val nextAdmins = c.adminIds.filterNot { it == targetUid }.let { admins ->
                    if (admins.isEmpty() && nextIds.isNotEmpty()) listOf(nextIds.first()) else admins
                }
                c.copy(
                    participantIds = nextIds,
                    adminIds = nextAdmins,
                    participantNames = c.participantNames - targetUid,
                    participantHandles = c.participantHandles - targetUid
                )
            }
        }
        return Result.success(Unit)
    }

    override suspend fun setGroupMemberAdmin(
        groupId: String,
        targetUid: String,
        makeAdmin: Boolean
    ): Result<Unit> {
        convsFlow.value = convsFlow.value.map { c ->
            if (c.id != groupId) c else {
                val nextAdmins = if (makeAdmin) {
                    (c.adminIds + targetUid).distinct()
                } else {
                    c.adminIds.filterNot { it == targetUid }
                }
                c.copy(adminIds = nextAdmins)
            }
        }
        return Result.success(Unit)
    }

    override suspend fun leaveGroup(groupId: String, me: UserProfile): Result<Unit> =
        removeGroupMember(groupId, me.uid, me.displayName)

    override suspend fun joinGroupByCode(me: UserProfile, rawCodeOrLink: String): Result<String> {
        val code = rawCodeOrLink.trim().substringAfterLast("/").trim()
        val found = convsFlow.value.firstOrNull { it.id == code && it.type == "GROUP" }
            ?: return Result.failure(IllegalStateException("Grupo não encontrado."))
        addGroupMembers(found.id, me.displayName, listOf(me))
        return Result.success(found.id)
    }

    override suspend fun markConversationReadRemote(conversationId: String, uid: String, timestampMs: Long): Result<Unit> {
        convsFlow.value = convsFlow.value.map { c ->
            if (c.id != conversationId) c else c.copy(readBy = c.readBy + (uid to timestampMs))
        }
        return Result.success(Unit)
    }

    override suspend fun setTypingStatus(conversationId: String, uid: String, typing: Boolean): Result<Unit> {
        val ts = if (typing) System.currentTimeMillis() else 0L
        convsFlow.value = convsFlow.value.map { c ->
            if (c.id != conversationId) c else c.copy(typingBy = c.typingBy + (uid to ts))
        }
        return Result.success(Unit)
    }

    override suspend fun pinMessage(
        conversationId: String,
        messageId: String?,
        previewText: String?,
        senderName: String?
    ): Result<Unit> {
        convsFlow.value = convsFlow.value.map { c ->
            if (c.id != conversationId) c else c.copy(
                pinnedMessageId = messageId,
                pinnedMessageText = previewText,
                pinnedMessageSender = senderName
            )
        }
        return Result.success(Unit)
    }

    override suspend fun setDisappearingTimer(
        conversationId: String,
        actorUid: String,
        actorName: String,
        seconds: Long
    ): Result<Unit> {
        convsFlow.value = convsFlow.value.map { c ->
            if (c.id != conversationId) c else c.copy(disappearingSeconds = seconds)
        }
        return Result.success(Unit)
    }

    fun insertExpiredMessage(conversationId: String, sender: UserProfile, text: String, expiresAtMs: Long) {
        val cur = msgsFlow.value[conversationId].orEmpty()
        val msg = MessageRecord(
            id = "msg_exp_${cur.size + 1}",
            senderId = sender.uid,
            senderName = sender.displayName,
            text = text,
            expiresAt = expiresAtMs,
            createdAt = 5_000L + cur.size
        )
        msgsFlow.value = msgsFlow.value + (conversationId to (cur + msg))
    }

    override fun observeMessages(conversationId: String): Flow<List<MessageRecord>> =
        msgsFlow.map { it[conversationId].orEmpty() }

    override suspend fun fetchMessagesForBackup(conversationId: String): List<MessageRecord> =
        msgsFlow.value[conversationId].orEmpty()

    override suspend fun sendMessage(
        conversationId: String,
        me: UserProfile,
        text: String,
        replyTo: ReplyReference?,
        expiresAt: Long
    ): Result<Unit> {
        val cur = msgsFlow.value[conversationId].orEmpty()
        val ts = 5_000L + cur.size
        val msg = MessageRecord(
            id = "msg_${cur.size + 1}",
            senderId = me.uid,
            senderName = me.displayName,
            text = text,
            replyToId = replyTo?.messageId,
            replyToSender = replyTo?.senderName,
            replyToPreview = replyTo?.preview,
            expiresAt = expiresAt,
            createdAt = ts
        )
        msgsFlow.value = msgsFlow.value + (conversationId to (cur + msg))
        convsFlow.value = convsFlow.value.map { c ->
            if (c.id != conversationId) c else c.copy(
                lastMessageText = text,
                lastMessageSenderId = me.uid,
                lastMessageAt = ts
            )
        }
        return Result.success(Unit)
    }

    override suspend fun sendAttachmentMessage(
        conversationId: String,
        me: UserProfile,
        payload: com.novachat.data.AttachmentPayload,
        replyTo: ReplyReference?,
        expiresAt: Long
    ): Result<Unit> {
        val cur = msgsFlow.value[conversationId].orEmpty()
        val msg = MessageRecord(
            id = "msg_${cur.size + 1}",
            senderId = me.uid,
            senderName = me.displayName,
            text = payload.caption.ifBlank { payload.mediaFileName ?: payload.contactName ?: "Anexo" },
            messageType = payload.messageType,
            mediaBytes = payload.mediaBytes,
            mediaThumbBytes = payload.mediaThumbBytes,
            mediaMime = payload.mediaMime,
            mediaFileName = payload.mediaFileName,
            mediaSizeBytes = payload.mediaSizeBytes,
            mediaDurationMs = payload.mediaDurationMs,
            contactUid = payload.contactUid,
            contactName = payload.contactName,
            contactHandle = payload.contactHandle,
            contactPhone = payload.contactPhone,
            replyToId = replyTo?.messageId,
            replyToSender = replyTo?.senderName,
            replyToPreview = replyTo?.preview,
            expiresAt = expiresAt,
            createdAt = 5_000L + cur.size
        )
        msgsFlow.value = msgsFlow.value + (conversationId to (cur + msg))
        return Result.success(Unit)
    }

    override suspend fun sendPollMessage(
        conversationId: String,
        me: UserProfile,
        question: String,
        options: List<String>,
        allowMultiple: Boolean,
        expiresAt: Long
    ): Result<Unit> {
        val cur = msgsFlow.value[conversationId].orEmpty()
        val ts = 5_000L + cur.size
        val msg = MessageRecord(
            id = "msg_poll_${cur.size + 1}",
            senderId = me.uid,
            senderName = me.displayName,
            text = question.trim(),
            messageType = com.novachat.model.MessageType.POLL,
            pollOptions = options,
            pollAllowMultiple = allowMultiple,
            pollVotes = emptyMap(),
            expiresAt = expiresAt,
            createdAt = ts
        )
        msgsFlow.value = msgsFlow.value + (conversationId to (cur + msg))
        convsFlow.value = convsFlow.value.map { c ->
            if (c.id != conversationId) c else c.copy(
                lastMessageText = "📊 Enquete: ${question.trim()}",
                lastMessageSenderId = me.uid,
                lastMessageAt = ts
            )
        }
        return Result.success(Unit)
    }

    override suspend fun votePoll(
        conversationId: String,
        messageId: String,
        uid: String,
        optionIndex: Int,
        allowMultiple: Boolean
    ): Result<Unit> {
        val cur = msgsFlow.value[conversationId].orEmpty().map { m ->
            if (m.id != messageId) m else {
                val votes = m.pollVotes.toMutableMap()
                val existing = votes[uid].orEmpty()
                val next = if (allowMultiple) {
                    if (optionIndex in existing) existing.filterNot { it == optionIndex }
                    else (existing + optionIndex).distinct().sorted()
                } else {
                    if (optionIndex in existing) emptyList() else listOf(optionIndex)
                }
                if (next.isEmpty()) votes.remove(uid) else votes[uid] = next
                m.copy(pollVotes = votes)
            }
        }
        msgsFlow.value = msgsFlow.value + (conversationId to cur)
        return Result.success(Unit)
    }

    override suspend fun downloadMessageMedia(conversationId: String, messageId: String, chunkCount: Int): Result<ByteArray> {
        val found = msgsFlow.value[conversationId].orEmpty().firstOrNull { it.id == messageId }?.mediaBytes
            ?: return Result.failure(IllegalStateException("Mídia não encontrada."))
        return Result.success(found)
    }

    override suspend fun toggleReaction(conversationId: String, messageId: String, uid: String, emoji: String): Result<Unit> {
        val cur = msgsFlow.value[conversationId].orEmpty().map { m ->
            if (m.id != messageId) m else {
                val r = m.reactions.toMutableMap()
                if (r[uid] == emoji) r.remove(uid) else r[uid] = emoji
                m.copy(reactions = r)
            }
        }
        msgsFlow.value = msgsFlow.value + (conversationId to cur)
        return Result.success(Unit)
    }

    override suspend fun editMessage(
        conversationId: String,
        messageId: String,
        newText: String,
        updateConversationPreview: Boolean
    ): Result<Unit> {
        val now = System.currentTimeMillis()
        val cur = msgsFlow.value[conversationId].orEmpty().map { m ->
            if (m.id != messageId) m else m.copy(text = newText, editedAt = now)
        }
        msgsFlow.value = msgsFlow.value + (conversationId to cur)
        if (updateConversationPreview) {
            convsFlow.value = convsFlow.value.map { c ->
                if (c.id != conversationId) c else c.copy(lastMessageText = newText)
            }
        }
        return Result.success(Unit)
    }

    override suspend fun deleteMessage(conversationId: String, messageId: String): Result<Unit> {
        val cur = msgsFlow.value[conversationId].orEmpty().filterNot { it.id == messageId }
        msgsFlow.value = msgsFlow.value + (conversationId to cur)
        return Result.success(Unit)
    }

    override fun observeStatuses(): Flow<List<StatusRecord>> = statusesFlow

    override suspend fun publishStatus(
        me: UserProfile,
        caption: String,
        artKind: ArtKind,
        fontStyle: com.novachat.model.StatusFontStyle,
        textAlign: com.novachat.model.StatusTextAlign,
        textSize: com.novachat.model.StatusTextSize,
        textHighlight: com.novachat.model.StatusTextHighlight,
        mediaType: com.novachat.model.StatusMediaType,
        mediaBytes: ByteArray?,
        mediaThumbBytes: ByteArray?,
        mediaMime: String?,
        mediaDurationMs: Long
    ): Result<StatusRecord> {
        val record = StatusRecord(
            id = "st_${statusesFlow.value.size + 1}",
            authorUid = me.uid,
            authorName = me.displayName,
            authorHandle = me.handle,
            caption = caption.trim(),
            artKind = artKind,
            mediaType = mediaType,
            mediaBytes = mediaBytes,
            mediaThumbBytes = mediaThumbBytes,
            mediaChunkCount = if (mediaType == com.novachat.model.StatusMediaType.VIDEO && mediaBytes != null) 1 else 0,
            mediaMime = mediaMime,
            mediaDurationMs = mediaDurationMs,
            fontStyle = fontStyle,
            textAlign = textAlign,
            textSize = textSize,
            textHighlight = textHighlight,
            createdAt = 6_000L + statusesFlow.value.size,
            expiresAt = Long.MAX_VALUE
        )
        statusesFlow.value = listOf(record) + statusesFlow.value
        return Result.success(record)
    }

    override suspend fun downloadStatusMedia(statusId: String, chunkCount: Int): Result<ByteArray> {
        val bytes = statusesFlow.value.firstOrNull { it.id == statusId }?.mediaBytes
            ?: return Result.failure(IllegalStateException("Mídia do status não encontrada."))
        return Result.success(bytes)
    }

    override suspend fun markStatusViewed(statusId: String, viewerUid: String, viewerName: String): Result<Unit> {
        statusesFlow.value = statusesFlow.value.map { s ->
            if (s.id != statusId) s else s.copy(
                viewers = s.viewers + (viewerUid to System.currentTimeMillis()),
                viewerNames = s.viewerNames + (viewerUid to viewerName)
            )
        }
        return Result.success(Unit)
    }

    override suspend fun deleteStatus(statusId: String): Result<Unit> {
        statusesFlow.value = statusesFlow.value.filterNot { it.id == statusId }
        return Result.success(Unit)
    }

    override fun observeCalls(uid: String): Flow<List<CallHistoryRecord>> =
        callsFlow.map { list -> list.filter { uid in it.participantIds } }

    override suspend fun createCall(me: UserProfile, calleeUid: String, calleeName: String, mediaType: CallMediaType): Result<String> {
        val id = "call_${callsFlow.value.size + 1}"
        callsFlow.value = listOf(
            CallHistoryRecord(
                id = id,
                callerUid = me.uid,
                callerName = me.displayName,
                calleeUid = calleeUid,
                calleeName = calleeName,
                participantIds = listOf(me.uid, calleeUid),
                mediaType = mediaType,
                status = "RINGING",
                createdAt = System.currentTimeMillis()
            )
        ) + callsFlow.value
        return Result.success(id)
    }

    override suspend fun updateCallStatus(callId: String, status: String): Result<Unit> {
        callsFlow.value = callsFlow.value.map { if (it.id == callId) it.copy(status = status) else it }
        return Result.success(Unit)
    }

    override suspend fun endCall(callId: String): Result<Unit> = updateCallStatus(callId, "ENDED")

    override fun observeCallSignals(conversationId: String, callId: String): Flow<List<com.novachat.data.CallSignalRecord>> =
        signalsFlow.map { list -> list.filter { it.callId == callId } }

    override suspend fun sendCallSignal(
        conversationId: String,
        me: UserProfile,
        callId: String,
        signalType: String,
        sdp: String?,
        iceMid: String?,
        iceIndex: Int?,
        iceCandidate: String?
    ): Result<Unit> {
        val rec = com.novachat.data.CallSignalRecord(
            id = "sig_${signalsFlow.value.size + 1}",
            callId = callId,
            senderId = me.uid,
            signalType = signalType,
            sdp = sdp,
            iceMid = iceMid,
            iceIndex = iceIndex,
            iceCandidate = iceCandidate
        )
        signalsFlow.value = signalsFlow.value + rec
        return Result.success(Unit)
    }

    override suspend fun cleanupCallSignals(conversationId: String, callId: String, myUid: String) {
        signalsFlow.value = signalsFlow.value.filterNot { it.callId == callId && it.senderId == myUid }
    }
}
