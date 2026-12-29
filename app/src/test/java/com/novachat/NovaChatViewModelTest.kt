package com.novachat

import com.novachat.model.CallMediaType
import com.novachat.model.NovaThemeMode
import com.novachat.model.UserPresence
import com.novachat.state.NovaChatViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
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
    fun defaultThemeIsLightsOutAndCyclesAcrossAllThreeThemes() = runTest {
        val vm = NovaChatViewModel()
        assertEquals(NovaThemeMode.LIGHTS_OUT, vm.uiState.value.themeMode)

        vm.cycleThemeMode()
        assertEquals(NovaThemeMode.INK_DARK, vm.uiState.value.themeMode)

        vm.cycleThemeMode()
        assertEquals(NovaThemeMode.WARM_CERAMIC, vm.uiState.value.themeMode)

        vm.cycleThemeMode()
        assertEquals(NovaThemeMode.LIGHTS_OUT, vm.uiState.value.themeMode)
    }

    @Test
    fun signupHandleValidationBlocksShortHandlesAndSanitizesSymbols() = runTest {
        val vm = NovaChatViewModel()
        vm.updateSignupHandle("ab!@#")
        assertEquals("ab", vm.uiState.value.signupHandle)
        assertFalse(vm.uiState.value.isSignupHandleValid)
        assertFalse(vm.advanceToOtpStep())
        assertEquals(1, vm.uiState.value.signupStep)

        vm.updateSignupHandle("mota_dev")
        assertTrue(vm.uiState.value.isSignupHandleValid)
        assertTrue(vm.advanceToOtpStep())
        assertEquals(2, vm.uiState.value.signupStep)
    }

    @Test
    fun signupOtpRejectsIncompleteAndCompletesAfterAutofill() = runTest {
        val vm = NovaChatViewModel()
        vm.advanceToOtpStep()

        // Negative: non-digit and out-of-bounds ignored
        vm.updateOtpDigit(0, "a")
        vm.updateOtpDigit(99, "5")
        assertFalse(vm.uiState.value.isSignupOtpComplete)

        var completed = false
        vm.confirmSignupOtp { completed = true }
        advanceUntilIdle()
        assertFalse(completed)

        // Positive: autofill & confirm
        vm.autofillDemoOtp()
        assertTrue(vm.uiState.value.isSignupOtpComplete)
        vm.confirmSignupOtp { completed = true }
        advanceUntilIdle()
        assertTrue(completed)
    }

    @Test
    fun sendMessageIgnoresBlankInputAndAppendsTrimmedMessage() = runTest {
        val vm = NovaChatViewModel()
        val initialCount = vm.uiState.value.activeChat.messages.size

        // Negative: blank whitespace should not send
        vm.updateComposerText("   ")
        vm.sendMessage(simulateReply = false)
        assertEquals(initialCount, vm.uiState.value.activeChat.messages.size)

        // Positive: valid message appended and composer cleared
        vm.updateComposerText("  Teste NovaChat OLED  ")
        vm.sendMessage(simulateReply = false)
        val updatedMessages = vm.uiState.value.activeChat.messages
        assertEquals(initialCount + 1, updatedMessages.size)
        assertEquals("Teste NovaChat OLED", updatedMessages.last().text)
        assertEquals("", vm.uiState.value.composerText)
    }

    @Test
    fun reactToMessageTogglesEmojiOnAndOff() = runTest {
        val vm = NovaChatViewModel()
        val targetId = "m2"

        vm.reactToMessage(targetId, "🔥")
        assertEquals("🔥", vm.uiState.value.activeChat.messages.first { it.id == targetId }.reaction)

        vm.reactToMessage(targetId, "🔥")
        assertNull(vm.uiState.value.activeChat.messages.first { it.id == targetId }.reaction)
    }

    @Test
    fun openChatClearsUnreadAndFallsBackSafelyOnUnknownId() = runTest {
        val vm = NovaChatViewModel()
        assertTrue(vm.uiState.value.chats.first { it.id == "familia" }.unreadCount > 0)

        vm.openChat("familia")
        assertEquals("familia", vm.uiState.value.activeChatId)
        assertEquals(0, vm.uiState.value.chats.first { it.id == "familia" }.unreadCount)

        // Boundary: unknown chat ID falls back to first chat
        vm.openChat("inexistente_id")
        assertEquals(vm.uiState.value.chats.first().id, vm.uiState.value.activeChatId)
    }

    @Test
    fun groupMuteAndStoriesAndCallOverlayBehaveDeterministically() = runTest {
        val vm = NovaChatViewModel()

        assertFalse(vm.uiState.value.mutedChatIds.contains("familia"))
        vm.toggleGroupMute("familia")
        assertTrue(vm.uiState.value.mutedChatIds.contains("familia"))
        vm.toggleGroupMute("familia")
        assertFalse(vm.uiState.value.mutedChatIds.contains("familia"))

        val beforeStories = vm.uiState.value.stories.size
        vm.publishQuickStory()
        assertEquals(beforeStories + 1, vm.uiState.value.stories.size)
        vm.openStory(0)
        assertEquals(0, vm.uiState.value.activeStoryIndex)
        assertTrue(vm.uiState.value.stories[0].seen)
        vm.stepStory(-1) // boundary before 0 closes viewer
        assertNull(vm.uiState.value.activeStoryIndex)

        val chat = vm.uiState.value.activeChat
        vm.startCall(chat.name, chat.avatar, CallMediaType.VIDEO)
        assertNotNull(vm.uiState.value.activeCall)
        vm.toggleCallMute()
        assertTrue(vm.uiState.value.activeCall!!.muted)
        vm.endCall()
        assertNull(vm.uiState.value.activeCall)

        assertEquals(UserPresence.ONLINE, vm.uiState.value.userPresence)
        vm.cycleUserPresence()
        assertEquals(UserPresence.FOCUSED, vm.uiState.value.userPresence)
    }
}
