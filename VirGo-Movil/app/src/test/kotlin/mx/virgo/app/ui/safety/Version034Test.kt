package mx.virgo.app.ui.safety

import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import kotlinx.coroutines.runBlocking
import mx.virgo.app.session.FakeSessionTokenStore
import mx.virgo.app.session.SessionEndReason
import mx.virgo.app.session.SessionRepository
import mx.virgo.app.ui.account.AccountNotice
import mx.virgo.app.ui.account.AccountSettingsViewModel
import mx.virgo.app.ui.messages.ChatRequest
import mx.virgo.app.ui.messages.ChatRequests
import mx.virgo.app.ui.messages.InboxStatus
import mx.virgo.app.ui.messages.MessagesActions
import mx.virgo.app.ui.messages.MessagesContent
import mx.virgo.app.ui.messages.MessagesUiState
import mx.virgo.app.ui.messages.MessagesViewModel
import mx.virgo.app.ui.messages.ThreadState
import mx.virgo.core.common.AppError
import mx.virgo.core.common.AppResult
import mx.virgo.core.designsystem.theme.VirGoTheme
import mx.virgo.core.domain.ConversationTarget
import mx.virgo.core.domain.GetQuotesUseCase
import mx.virgo.core.domain.ReportReason
import mx.virgo.core.domain.ReportTarget
import mx.virgo.core.testing.FakeConversationsRepository
import mx.virgo.core.testing.FakeQuotesRepository
import mx.virgo.core.testing.FakeSafetyRepository
import mx.virgo.core.testing.MainDispatcherRule
import mx.virgo.core.testing.sampleAuthSession
import mx.virgo.core.testing.sampleConversation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

/** `062` y `063`: chat con proveedores, bandeja del proveedor, denunciar, bloquear y ajustes de cuenta. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w320dp-h800dp")
class Version034Test {
    @get:Rule
    val compose = createComposeRule()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val conversations = FakeConversationsRepository()
    private val quotes = FakeQuotesRepository()
    private val safety = FakeSafetyRepository()
    private val chatRequests = ChatRequests()
    private val session =
        SessionRepository(FakeSessionTokenStore(), Clock.fixed(Instant.parse("2026-11-25T00:00:00Z"), ZoneOffset.UTC))

    private fun messages() =
        MessagesViewModel(conversations, GetQuotesUseCase(quotes), session, chatRequests = chatRequests)

    private fun signIn(role: String) =
        runBlocking {
            val auth = sampleAuthSession()
            session.establish(auth.copy(user = auth.user.copy(role = role)))
        }

    @Test
    fun messageFromAProviderDetailStartsAProviderChat() {
        val vm = messages()
        chatRequests.request(ChatRequest(ConversationTarget.PROVIDER, "p-1", "DJ Fiesta"))
        val composing = vm.state.value.composing
        assertTrue(composing?.fixed == true)
        assertEquals(ConversationTarget.PROVIDER, composing?.target)
        assertNull(chatRequests.requests.value)

        vm.changeInput("Hola, ¿tienen el 20 libre?")
        vm.send()

        assertEquals("p-1" to "Hola, ¿tienen el 20 libre?", conversations.started.single())
        assertEquals(ConversationTarget.PROVIDER, conversations.startedTargets.single())
        assertEquals(
            "c-p-1",
            vm.state.value.thread
                ?.conversation
                ?.id,
        )
    }

    @Test
    fun aProviderIsAHostAndDoesNotStartConversations() {
        signIn("provider")
        val vm = messages()
        assertTrue(vm.state.value.isOwner)
        assertTrue(vm.state.value.isProvider)
        chatRequests.request(ChatRequest(ConversationTarget.PROVIDER, "p-1", "DJ Fiesta"))
        assertNull(vm.state.value.composing)
    }

    @Test
    fun providerInboxHasNoNewMessageButtonAndProviderText() {
        compose.setContent {
            VirGoTheme {
                MessagesContent(
                    MessagesUiState(status = InboxStatus.READY, isOwner = true, isProvider = true),
                    MessagesActions(),
                )
            }
        }
        compose.onNodeWithText("Aquí verás los mensajes de los clientes que te escriban.").assertIsDisplayed()
        assertTrue(
            compose
                .onAllNodes(
                    androidx.compose.ui.test
                        .hasText("Nuevo mensaje"),
                ).fetchSemanticsNodes()
                .isEmpty(),
        )
    }

    @Test
    fun aBlockedSendShowsWhy() {
        conversations.sendFailure = AppResult.Failure(AppError.Forbidden)
        val vm = messages()
        vm.open(sampleConversation())
        vm.changeInput("Hola")
        vm.send()
        assertTrue(vm.state.value.blocked)
        vm.changeInput("Hola de nuevo")
        assertFalse(vm.state.value.blocked)
    }

    @Test
    fun threadOffersReportAndBlockForTheOtherPerson() {
        val seen = mutableListOf<SafetySubject>()
        val conversation = sampleConversation().copy(otherUserId = "u-9")
        compose.setContent {
            VirGoTheme {
                CompositionLocalProvider(
                    LocalSafetyActions provides { subject ->
                        seen += subject
                        Text("Denunciar")
                    },
                ) {
                    MessagesContent(
                        MessagesUiState(thread = ThreadState(conversation, loading = false)),
                        MessagesActions(),
                    )
                }
            }
        }
        compose.onNodeWithText("Denunciar").assertIsDisplayed()
        assertEquals(SafetySubject(ReportTarget.USER, "u-9", blockUserId = "u-9"), seen.last())
    }

    @Test
    fun reportNeedsAReasonAndBlockNeedsAPerson() {
        val vm = SafetyViewModel(safety, session)
        val subject = SafetySubject(ReportTarget.REVIEW, "r-1")
        vm.open(SafetyDialog.REPORT)
        vm.report(subject)
        assertTrue(safety.reports.isEmpty())

        vm.reason(ReportReason.HARASSMENT)
        vm.details("Insulta al dueño")
        vm.report(subject)
        assertEquals(Triple(ReportTarget.REVIEW, "r-1", ReportReason.HARASSMENT), safety.reports.single())
        assertEquals(SafetyResult.REPORTED, vm.state.value.result)
        assertNull(vm.state.value.dialog)

        vm.block(subject)
        assertTrue(safety.blockedIds.isEmpty())
        vm.block(SafetySubject(ReportTarget.USER, "u-9", blockUserId = "u-9"))
        assertEquals(listOf("u-9"), safety.blockedIds)
        assertEquals(SafetyResult.BLOCKED, vm.state.value.result)
    }

    @Test
    fun failedReportSaysSo() {
        safety.failure = AppResult.Failure(AppError.Network)
        val vm = SafetyViewModel(safety, session)
        vm.open(SafetyDialog.REPORT)
        vm.reason(ReportReason.SPAM)
        vm.report(SafetySubject(ReportTarget.PROVIDER, "p-1"))
        assertEquals(SafetyResult.FAILED, vm.state.value.result)
    }

    @Test
    fun editingTheProfileValidatesAndSaves() {
        val vm = AccountSettingsViewModel(safety, session)
        var saved = 0
        vm.openProfile("Ana", "+524421234567")
        vm.name("   ")
        vm.saveProfile { saved++ }
        assertEquals(AccountNotice.NAME_INVALID, vm.state.value.notice)

        vm.name(" Ana Pérez ")
        vm.saveProfile { saved++ }
        assertEquals(1, saved)
        assertEquals("Ana Pérez", safety.profile.name)
        assertEquals(AccountNotice.SAVED, vm.state.value.notice)
        assertNull(vm.state.value.dialog)
    }

    @Test
    fun changingThePasswordEndsTheSession() {
        signIn("client")
        val vm = AccountSettingsViewModel(safety, session)
        vm.openPassword()
        vm.currentPassword("Actual-123")
        vm.newPassword("corta")
        vm.changePassword()
        assertEquals(AccountNotice.PASSWORD_INVALID, vm.state.value.notice)

        vm.newPassword("Nueva-segura-1")
        vm.changePassword()
        assertEquals("Actual-123" to "Nueva-segura-1", safety.passwordChanges.single())
        assertEquals(SessionEndReason.PASSWORD_CHANGED, session.state.value.endReason)
    }

    @Test
    fun wrongCurrentPasswordAndLockoutAreShown() {
        val vm = AccountSettingsViewModel(safety, session)
        vm.openPassword()
        vm.currentPassword("Mala-1234")
        vm.newPassword("Nueva-segura-1")
        safety.failure = AppResult.Failure(AppError.Validation(mapOf("currentPassword" to listOf("x"))))
        vm.changePassword()
        assertEquals(AccountNotice.PASSWORD_WRONG, vm.state.value.notice)

        safety.failure = AppResult.Failure(AppError.RateLimited)
        vm.changePassword()
        assertEquals(AccountNotice.PASSWORD_LOCKED, vm.state.value.notice)
    }

    @Test
    fun blockedPeopleCanBeUnblocked() {
        safety.blockedIds += "u-1"
        val vm = AccountSettingsViewModel(safety, session)
        vm.openBlocked()
        assertEquals(
            listOf("u-1"),
            vm.state.value.blocked
                .map { it.userId },
        )
        vm.unblock("u-1")
        assertTrue(
            vm.state.value.blocked
                .isEmpty(),
        )
        assertTrue(safety.blockedIds.isEmpty())
    }
}
