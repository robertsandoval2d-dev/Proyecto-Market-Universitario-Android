package com.market.univpe.feature.chatbot.domain.usecases

import com.market.univpe.feature.auth.domain.models.UserSession
import com.market.univpe.feature.auth.domain.repositories.AuthRepository
import com.market.univpe.feature.auth.domain.usecases.GetCurrentUserIdUseCase
import com.market.univpe.feature.business.domain.models.ProductDraft
import com.market.univpe.feature.chatbot.data.datasources.ChatbotSessionStore
import com.market.univpe.feature.chatbot.data.repositories.ChatbotSessionRepositoryImpl
import com.market.univpe.feature.chatbot.domain.models.BotIntent
import com.market.univpe.feature.chatbot.domain.models.BotReply
import com.market.univpe.feature.chatbot.domain.models.ChatMessage
import com.market.univpe.feature.chatbot.domain.models.ChatRole
import com.market.univpe.feature.chatbot.domain.models.ChatTurn
import com.market.univpe.feature.chatbot.domain.models.ChatbotError
import com.market.univpe.feature.chatbot.domain.models.ChatbotException
import com.market.univpe.feature.chatbot.domain.policy.ChatbotPolicy
import com.market.univpe.feature.chatbot.domain.policy.ChatbotQuotaGuard
import com.market.univpe.feature.chatbot.domain.policy.FakeChatbotUsageRepository
import com.market.univpe.feature.chatbot.domain.policy.ResponseSanitizer
import com.market.univpe.feature.chatbot.domain.repositories.ChatbotRepository
import java.util.TimeZone
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.Calendar

class SendChatMessageUseCaseTest {

    private class FakeAuthRepository(var uid: String?) : AuthRepository {
        override suspend fun loginWithEmail(email: String, password: String): Result<UserSession> = error("no usado")
        override suspend fun signInWithGoogleToken(idToken: String): Result<UserSession> = error("no usado")
        override fun isUserLoggedIn(): Boolean = uid != null
        override fun getCurrentUserId(): String? = uid
        override suspend fun register(email: String, password: String): Result<UserSession> = error("no usado")
        override suspend fun sendEmailVerification(): Result<Boolean> = error("no usado")
        override fun isEmailVerified(): Boolean = true
        override suspend fun sendPasswordResetEmail(email: String): Result<Boolean> = error("no usado")
        override suspend fun reloadUser(): Result<UserSession> = error("no usado")
        override fun logout() = Unit
    }

    private class FakeChatbotRepository : ChatbotRepository {
        var available = true
        val calls = mutableListOf<Triple<List<ChatTurn>, String, ProductDraft?>>()
        var responses = ArrayDeque<Result<BotReply>>()

        override fun isAvailable() = available

        override suspend fun sendMessage(
            history: List<ChatTurn>,
            userText: String,
            draft: ProductDraft?
        ): Result<BotReply> {
            calls += Triple(history, userText, draft)
            val next = responses.removeFirstOrNull() ?: Result.success(BotReply(BotIntent.CHAT, "ok"))
            if (next.exceptionOrNull() is CancellationException) throw next.exceptionOrNull()!!
            return next
        }
    }

    private lateinit var repository: FakeChatbotRepository
    private lateinit var store: ChatbotSessionStore
    private lateinit var usage: FakeChatbotUsageRepository
    private lateinit var guard: ChatbotQuotaGuard
    private lateinit var useCase: SendChatMessageUseCase

    @Before
    fun setUp() {
        repository = FakeChatbotRepository()
        store = ChatbotSessionStore()
        usage = FakeChatbotUsageRepository()
        guard = ChatbotQuotaGuard(usage) { TimeZone.getTimeZone("America/Lima") }
        useCase = SendChatMessageUseCase(
            repository = repository,
            sessionRepository = ChatbotSessionRepositoryImpl(store),
            quotaGuard = guard,
            sanitizer = ResponseSanitizer(),
            getCurrentUserIdUseCase = GetCurrentUserIdUseCase(FakeAuthRepository("u1"))
        )
    }

    private fun fail(error: ChatbotError): Result<BotReply> = Result.failure(ChatbotException(error))

    private fun dailyCount(): Int = (0..1).sumOf { offset ->
        // la clave de fecha depende del reloj real: se consulta hoy y mañana por si cruza medianoche
        val cal = Calendar.getInstance(TimeZone.getTimeZone("America/Lima"))
        cal.add(Calendar.DAY_OF_MONTH, offset)
        val key = (cal.get(Calendar.YEAR) * 10_000 + (cal.get(Calendar.MONTH) + 1) * 100 +
            cal.get(Calendar.DAY_OF_MONTH)).toString()
        usage.getDailyCount("u1", key)
    }

    @Test
    fun `el mensaje en curso viaja una sola vez y no esta en el historial`() = runTest {
        // El ViewModel muestra el mensaje del usuario en la sesión ANTES de llamar al caso de uso...
        store.appendMessage("u1", ChatMessage(role = ChatRole.USER, text = "quiero vender un polo"))
        // ...pero el historial solo contiene turnos confirmados.
        store.commitTurn("u1", "hola", "¡Hola!")

        val result = useCase("quiero vender un polo", activeDraft = null)

        assertTrue(result.isSuccess)
        val (history, text, _) = repository.calls.single()
        assertEquals("quiero vender un polo", text)
        assertEquals(listOf(ChatTurn(ChatRole.USER, "hola"), ChatTurn(ChatRole.ASSISTANT, "¡Hola!")), history)
        assertTrue(history.none { it.text == "quiero vender un polo" })
    }

    @Test
    fun `sanitiza la respuesta del modelo`() = runTest {
        repository.responses += Result.success(BotReply(BotIntent.CHAT, "**Hola**\na\nb\nc\nd"))
        val reply = useCase("hola", null).getOrThrow()
        assertEquals("Hola\na\nb", reply.text)
    }

    @Test
    fun `recorta el texto de entrada al maximo permitido`() = runTest {
        useCase("x".repeat(500), null)
        assertEquals(ChatbotPolicy.INPUT_MAX_CHARS, repository.calls.single().second.length)
    }

    @Test
    fun `reenvia el borrador activo`() = runTest {
        val draft = ProductDraft(name = "Polo")
        useCase("hola", draft)
        assertEquals(draft, repository.calls.single().third)
    }

    @Test
    fun `sin usuario falla con sesion expirada y no consume cuota`() = runTest {
        val noUser = SendChatMessageUseCase(
            repository, ChatbotSessionRepositoryImpl(store), guard, ResponseSanitizer(),
            GetCurrentUserIdUseCase(FakeAuthRepository(null))
        )
        val error = (noUser("hola", null).exceptionOrNull() as ChatbotException).error
        assertEquals(ChatbotError.SessionExpired, error)
        assertTrue(repository.calls.isEmpty())
    }

    @Test
    fun `sin configurar falla sin llamar al backend`() = runTest {
        repository.available = false
        val error = (useCase("hola", null).exceptionOrNull() as ChatbotException).error
        assertEquals(ChatbotError.NotConfigured, error)
        assertTrue(repository.calls.isEmpty())
    }

    @Test
    fun `una llamada exitosa consume cuota`() = runTest {
        useCase("hola", null)
        assertEquals(1, dailyCount())
    }

    @Test
    fun `errores previos al backend devuelven la cuota`() = runTest {
        listOf(ChatbotError.Offline, ChatbotError.SessionExpired, ChatbotError.AppCheckFailed, ChatbotError.RequestTooLarge)
            .forEach { error ->
                repository.responses += fail(error)
                useCase("hola", null)
            }
        assertEquals(0, dailyCount())
    }

    @Test
    fun `timeout, saturacion y respuestas invalidas SI cuentan (consumieron al backend)`() = runTest {
        listOf(ChatbotError.Timeout, ChatbotError.Overloaded, ChatbotError.BadResponse, ChatbotError.Unknown)
            .forEach { error ->
                repository.responses += fail(error)
                useCase("hola", null)
            }
        assertEquals(4, dailyCount())
    }

    @Test
    fun `un 429 del backend bloquea localmente al usuario`() = runTest {
        repository.responses += fail(ChatbotError.RateLimited(retryAfterSeconds = 45, isDaily = false))
        val error = (useCase("hola", null).exceptionOrNull() as ChatbotException).error
        assertTrue(error is ChatbotError.RateLimited)

        val block = useCase.currentBlock()
        assertNotNull(block)
        assertTrue(block!!.retryAfterSeconds in 44..45)

        // El siguiente intento ni siquiera llega al backend
        val second = (useCase("otra vez", null).exceptionOrNull() as ChatbotException).error
        assertTrue(second is ChatbotError.LocalQuotaExceeded)
        assertEquals(1, repository.calls.size)
    }

    @Test
    fun `el limite local por minuto bloquea antes de llamar al backend`() = runTest {
        repeat(ChatbotPolicy.LLM_CALLS_PER_MINUTE) { useCase("hola $it", null) }
        val error = (useCase("una más", null).exceptionOrNull() as ChatbotException).error
        assertTrue(error is ChatbotError.LocalQuotaExceeded)
        assertEquals(ChatbotPolicy.LLM_CALLS_PER_MINUTE, repository.calls.size)
        assertNotNull(useCase.currentBlock())
    }

    @Test
    fun `RequestTooLarge reintenta una vez con el contexto minimo`() = runTest {
        (1..3).forEach { store.commitTurn("u1", "u$it", "a$it") } // 6 mensajes
        repository.responses += fail(ChatbotError.RequestTooLarge)
        repository.responses += Result.success(BotReply(BotIntent.CHAT, "listo"))

        val result = useCase("hola", null)

        assertTrue(result.isSuccess)
        assertEquals(2, repository.calls.size)
        assertEquals(6, repository.calls[0].first.size)
        assertEquals(2, repository.calls[1].first.size)
    }

    @Test
    fun `la cancelacion se propaga y devuelve el permiso de cuota`() = runTest {
        repository.responses += Result.failure(CancellationException("cancelada"))
        var cancelled = false
        try {
            useCase("hola", null)
        } catch (e: CancellationException) {
            cancelled = true
        }
        assertTrue(cancelled)
        assertEquals(0, dailyCount())
        assertNull(useCase.currentBlock())
    }
}
