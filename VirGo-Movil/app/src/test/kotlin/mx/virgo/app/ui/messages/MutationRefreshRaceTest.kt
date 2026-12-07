package mx.virgo.app.ui.messages

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import mx.virgo.app.session.FakeSessionTokenStore
import mx.virgo.app.session.SessionRepository
import mx.virgo.app.ui.ownerrequests.AnswerForm
import mx.virgo.app.ui.ownerrequests.OwnerRequestsViewModel
import mx.virgo.core.common.AppResult
import mx.virgo.core.domain.ConversationsRepository
import mx.virgo.core.domain.GetQuoteUseCase
import mx.virgo.core.domain.GetQuotesUseCase
import mx.virgo.core.domain.Message
import mx.virgo.core.domain.Quote
import mx.virgo.core.domain.QuoteAnswer
import mx.virgo.core.domain.QuoteStatus
import mx.virgo.core.domain.QuotesRepository
import mx.virgo.core.domain.RespondQuoteUseCase
import mx.virgo.core.testing.FakeConversationsRepository
import mx.virgo.core.testing.FakeQuotesRepository
import mx.virgo.core.testing.MainDispatcherRule
import mx.virgo.core.testing.sampleConversation
import mx.virgo.core.testing.sampleQuote
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MutationRefreshRaceTest {
    @get:Rule
    val main = MainDispatcherRule()

    private fun messages(repository: ConversationsRepository) =
        MessagesViewModel(
            repository,
            GetQuotesUseCase(FakeQuotesRepository()),
            SessionRepository(FakeSessionTokenStore()),
        )

    private fun requests(repository: QuotesRepository) =
        OwnerRequestsViewModel(
            GetQuotesUseCase(repository),
            GetQuoteUseCase(repository),
            RespondQuoteUseCase(repository),
            SessionRepository(FakeSessionTokenStore()),
        )

    @Test
    fun sendMergesIntoRefreshedThreadAndKeepsInputTypedDuringSend() =
        runTest {
            val fake = FakeConversationsRepository()
            val sendGate = CompletableDeferred<Unit>()
            val revalidateGate = CompletableDeferred<Unit>()
            var reads = 0
            val repository =
                object : ConversationsRepository by fake {
                    override suspend fun messages(conversationId: String): AppResult<List<Message>> {
                        reads++
                        if (reads == 3) revalidateGate.await()
                        return fake.messages(conversationId)
                    }

                    override suspend fun send(
                        conversationId: String,
                        text: String,
                    ): AppResult<Message> {
                        sendGate.await()
                        return fake.send(conversationId, text)
                    }
                }
            val vm = messages(repository)
            vm.open(sampleConversation())
            vm.changeInput("Mensaje enviado")
            vm.send()
            fake.messages["c-1"] = mutableListOf(Message("remote", "Respuesta reciente", null, false))
            vm.refresh()
            vm.changeInput("Nuevo borrador")
            sendGate.complete(Unit)
            runCurrent()
            assertEquals(
                listOf("Respuesta reciente", "Mensaje enviado"),
                vm.state.value.thread
                    ?.messages
                    ?.map { it.text },
            )
            assertEquals("Nuevo borrador", vm.state.value.input)
            assertFalse(vm.state.value.sending)
            revalidateGate.complete(Unit)
            runCurrent()
            assertEquals(
                2,
                vm.state.value.thread
                    ?.messages
                    ?.size,
            )
            vm.refreshController.stop()
        }

    @Test
    fun readStartedBeforeSendCannotEraseConfirmedMessageAndPollingContinues() =
        runTest {
            val fake = FakeConversationsRepository()
            val staleGate = CompletableDeferred<Unit>()
            var reads = 0
            val repository =
                object : ConversationsRepository by fake {
                    override suspend fun messages(conversationId: String): AppResult<List<Message>> {
                        reads++
                        val snapshot = fake.messages(conversationId)
                        if (reads == 2) withContext(NonCancellable) { staleGate.await() }
                        return snapshot
                    }
                }
            val vm = messages(repository)
            vm.open(sampleConversation())
            val observer = launch { vm.refreshController.observe(true, vm::refresh) }
            runCurrent()
            vm.refresh()
            vm.changeInput("Mensaje confirmado")
            vm.send()
            assertEquals(
                listOf("Mensaje confirmado"),
                vm.state.value.thread
                    ?.messages
                    ?.map { it.text },
            )
            staleGate.complete(Unit)
            runCurrent()
            assertEquals(
                listOf("Mensaje confirmado"),
                vm.state.value.thread
                    ?.messages
                    ?.map { it.text },
            )
            val beforeTick = reads
            advanceTimeBy(10_000)
            runCurrent()
            assertEquals(beforeTick + 1, reads)
            observer.cancel()
            runCurrent()
            vm.refreshController.stop()
        }

    @Test
    fun lateSendCannotReopenPreviousThreadOrEraseNewComposer() =
        runTest {
            val fake = FakeConversationsRepository()
            val gate = CompletableDeferred<Unit>()
            val repository =
                object : ConversationsRepository by fake {
                    override suspend fun send(
                        conversationId: String,
                        text: String,
                    ): AppResult<Message> {
                        gate.await()
                        return fake.send(conversationId, text)
                    }
                }
            val vm = messages(repository)
            vm.open(sampleConversation())
            vm.changeInput("Anterior")
            vm.send()
            vm.open(sampleConversation().copy(id = "other"))
            vm.changeInput("Borrador del otro hilo")
            gate.complete(Unit)
            runCurrent()
            assertEquals(
                "other",
                vm.state.value.thread
                    ?.conversation
                    ?.id,
            )
            assertTrue(
                vm.state.value.thread!!
                    .messages
                    .isEmpty(),
            )
            assertEquals("Borrador del otro hilo", vm.state.value.input)
            assertFalse(vm.state.value.sending)
            vm.refreshController.stop()
        }

    @Test
    fun readStartedBeforeAnswerCannotRestoreSentStatusAndPollingContinues() =
        runTest {
            val fake = FakeQuotesRepository().apply { quotes += sampleQuote() }
            val staleGate = CompletableDeferred<Unit>()
            val answerGate = CompletableDeferred<Unit>()
            var reads = 0
            val repository =
                object : QuotesRepository by fake {
                    override suspend fun get(id: String): AppResult<Quote> {
                        reads++
                        val snapshot = fake.get(id)
                        if (reads == 2) withContext(NonCancellable) { staleGate.await() }
                        return snapshot
                    }

                    override suspend fun respond(
                        id: String,
                        answer: QuoteAnswer,
                    ): AppResult<Quote> {
                        answerGate.await()
                        return fake.respond(id, answer)
                    }
                }
            val vm = requests(repository)
            vm.open(sampleQuote().id)
            val observer = launch { vm.refreshController.observe(true, vm::refresh) }
            runCurrent()
            vm.updateForm(AnswerForm("100", "10", "Respuesta"))
            vm.send()
            vm.refresh()
            answerGate.complete(Unit)
            runCurrent()
            staleGate.complete(Unit)
            runCurrent()
            assertEquals(
                QuoteStatus.ANSWERED,
                vm.state.value.detail
                    ?.quote
                    ?.status,
            )
            assertEquals(
                QuoteStatus.ANSWERED,
                vm.state.value.quotes
                    .single()
                    .status,
            )
            assertTrue(
                vm.state.value.detail!!
                    .justAnswered,
            )
            vm.send()
            assertEquals(1, fake.answers.size)
            val beforeTick = reads
            advanceTimeBy(10_000)
            runCurrent()
            assertEquals(beforeTick + 1, reads)
            assertEquals(
                QuoteStatus.ANSWERED,
                vm.state.value.detail
                    ?.quote
                    ?.status,
            )
            observer.cancel()
            runCurrent()
            vm.refreshController.stop()
        }
}
